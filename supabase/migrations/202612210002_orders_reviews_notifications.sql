-- EcoMarket: jalankan SELURUH file satu kali di Supabase SQL Editor sebagai postgres.
-- Sesuai checkout saat ini: satu barang bekas (satu unit) per pesanan.
-- Tidak menghapus data lama atau mengubah policy tabel barang/pengguna/chat.
-- Notifikasi di dalam aplikasi; belum termasuk FCM atau push notification.
-- Perlu PostgreSQL 15+ (Supabase). Jangan expose schema ecomarket_private.
begin;

-- Sengaja tanpa IF NOT EXISTS: jika nama tabel sudah dipakai, seluruh perubahan
-- dibatalkan, bukan diam-diam memakai struktur yang berbeda.
create schema if not exists ecomarket_private;
revoke all on schema ecomarket_private from public, anon, authenticated;
grant usage on schema ecomarket_private to authenticated;

create table mobile.pesanan (
    id uuid primary key default gen_random_uuid(),
    request_id uuid not null,
    barang_id bigint references mobile.barang(id) on delete set null,
    pembeli_id uuid not null references auth.users(id),
    penjual_id uuid not null references auth.users(id),
    nama_barang text not null,
    harga numeric(14,2) not null check (harga > 0 and harga <> 'NaN'::numeric),
    nama_penerima text not null check (char_length(btrim(nama_penerima)) between 1 and 120),
    telepon text not null check (char_length(btrim(telepon)) between 1 and 30),
    alamat text not null check (char_length(btrim(alamat)) between 1 and 1000),
    status text not null default 'menunggu_konfirmasi'
        check (status in ('menunggu_konfirmasi', 'diproses', 'dikirim', 'selesai', 'dibatalkan')),
    resi text check (char_length(resi) <= 120),
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now(),
    selesai_at timestamptz,
    unique (pembeli_id, request_id),
    check (pembeli_id <> penjual_id)
);

-- Barang bekas hanya boleh dimiliki satu pesanan yang tidak dibatalkan.
-- Pesanan selesai tetap menahan barang agar tidak terjual dua kali.
create unique index pesanan_satu_barang on mobile.pesanan(barang_id)
    where status <> 'dibatalkan' and barang_id is not null;
create index pesanan_pembeli_waktu on mobile.pesanan(pembeli_id, created_at desc);
create index pesanan_penjual_waktu on mobile.pesanan(penjual_id, created_at desc);

create table mobile.riwayat_status_pesanan (
    id uuid primary key default gen_random_uuid(),
    pesanan_id uuid not null references mobile.pesanan(id),
    status_lama text,
    status_baru text not null,
    pelaku_id uuid not null references auth.users(id),
    created_at timestamptz not null default now()
);
create index riwayat_status_pesanan_waktu on mobile.riwayat_status_pesanan(pesanan_id, created_at);

create table mobile.ulasan (
    id uuid primary key default gen_random_uuid(),
    pesanan_id uuid not null unique references mobile.pesanan(id),
    penjual_id uuid not null references auth.users(id),
    pembeli_id uuid not null references auth.users(id),
    rating smallint not null check (rating between 1 and 5),
    komentar text not null default '' check (char_length(komentar) <= 2000),
    created_at timestamptz not null default now(),
    check (pembeli_id <> penjual_id)
);
create index ulasan_penjual on mobile.ulasan(penjual_id, created_at desc);

create table mobile.notifikasi (
    id uuid primary key default gen_random_uuid(),
    penerima_id uuid not null references auth.users(id),
    pesanan_id uuid not null references mobile.pesanan(id),
    jenis text not null check (jenis in ('pesanan', 'ulasan')),
    judul text not null,
    isi text not null,
    dibaca_at timestamptz,
    created_at timestamptz not null default now()
);
create index notifikasi_penerima_waktu on mobile.notifikasi(penerima_id, created_at desc);

alter table mobile.pesanan enable row level security;
alter table mobile.riwayat_status_pesanan enable row level security;
alter table mobile.ulasan enable row level security;
alter table mobile.notifikasi enable row level security;

-- Hanya baca melalui tabel. Seluruh perubahan melalui fungsi tervalidasi.
revoke all on mobile.pesanan, mobile.riwayat_status_pesanan,
    mobile.ulasan, mobile.notifikasi from public, anon, authenticated;
grant usage on schema mobile to authenticated;
grant select on mobile.pesanan, mobile.riwayat_status_pesanan,
    mobile.ulasan, mobile.notifikasi to authenticated;

create policy pesanan_pihak_terkait on mobile.pesanan for select to authenticated
    using ((select auth.uid()) in (pembeli_id, penjual_id));
create policy riwayat_pihak_terkait on mobile.riwayat_status_pesanan for select to authenticated
    using (exists (select 1 from mobile.pesanan p where p.id = pesanan_id));
-- Ulasan dapat dibaca pengguna login; alamat/telepon tetap hanya di pesanan privat.
create policy ulasan_pengguna_login on mobile.ulasan for select to authenticated using (true);
create policy notifikasi_penerima on mobile.notifikasi for select to authenticated
    using (penerima_id = (select auth.uid()));

create view mobile.reputasi_penjual with (security_invoker = true) as
    select penjual_id, round(avg(rating), 2) as rating_rata_rata,
           count(*) as jumlah_ulasan
    from mobile.ulasan group by penjual_id;
revoke all on mobile.reputasi_penjual from public, anon, authenticated;
grant select on mobile.reputasi_penjual to authenticated;

-- Implementasi berhak tulis berada di schema yang tidak diekspos melalui REST.
-- Identitas selalu dari auth.uid(), harga/penjual selalu diambil dari database.
create function ecomarket_private.buat_pesanan(
    p_barang_id bigint, p_request_id uuid, p_nama_penerima text,
    p_telepon text, p_alamat text
) returns uuid language plpgsql security definer set search_path = '' as $$
declare
    v_user uuid := auth.uid();
    v_barang mobile.barang%rowtype;
    v_order mobile.pesanan%rowtype;
    v_id uuid;
begin
    if v_user is null then raise exception 'Silakan login kembali'; end if;
    if p_request_id is null then raise exception 'ID permintaan wajib diisi'; end if;
    if p_nama_penerima is null or char_length(btrim(p_nama_penerima)) not between 1 and 120
       or p_telepon is null or char_length(btrim(p_telepon)) not between 1 and 30
       or p_alamat is null or char_length(btrim(p_alamat)) not between 1 and 1000 then
        raise exception 'Nama, telepon, atau alamat tidak valid';
    end if;

    -- Serialisasi retry dengan request_id sama, termasuk request barang berbeda.
    perform pg_catalog.pg_advisory_xact_lock(
        pg_catalog.hashtextextended(v_user::text || ':' || p_request_id::text, 0));
    select * into v_order from mobile.pesanan
        where pembeli_id = v_user and request_id = p_request_id;
    if found then
        if v_order.barang_id is distinct from p_barang_id
           or v_order.nama_penerima <> btrim(p_nama_penerima)
           or v_order.telepon <> btrim(p_telepon)
           or v_order.alamat <> btrim(p_alamat) then
            raise exception 'ID permintaan sudah digunakan untuk data berbeda';
        end if;
        return v_order.id;
    end if;

    select * into v_barang from mobile.barang where id = p_barang_id for update;
    if not found then raise exception 'Barang tidak ditemukan'; end if;
    if v_barang.penjual_id is null or v_barang.penjual_id = v_user then
        raise exception 'Penjual tidak valid atau barang milik sendiri';
    end if;
    if not exists (select 1 from auth.users where id = v_barang.penjual_id) then
        raise exception 'Penjual belum terhubung ke akun login';
    end if;
    if lower(btrim(coalesce(v_barang.status, ''))) <> 'tersedia' then
        raise exception 'Barang tidak tersedia';
    end if;
    if v_barang.harga is null or v_barang.harga <= 0
       or v_barang.harga > 999999999999.99 or v_barang.harga = 'NaN'::numeric
       or round(v_barang.harga, 2) <> v_barang.harga then
        raise exception 'Harga barang tidak valid';
    end if;
    if exists (select 1 from mobile.pesanan
               where barang_id = p_barang_id and status <> 'dibatalkan') then
        raise exception 'Barang sudah dipesan atau terjual';
    end if;

    insert into mobile.pesanan(request_id, barang_id, pembeli_id, penjual_id,
        nama_barang, harga, nama_penerima, telepon, alamat)
    values (p_request_id, v_barang.id, v_user, v_barang.penjual_id,
        coalesce(v_barang.nama_barang, 'Barang'), v_barang.harga,
        btrim(p_nama_penerima), btrim(p_telepon), btrim(p_alamat)) returning id into v_id;
    insert into mobile.riwayat_status_pesanan(pesanan_id, status_baru, pelaku_id)
        values (v_id, 'menunggu_konfirmasi', v_user);
    insert into mobile.notifikasi(penerima_id, pesanan_id, jenis, judul, isi) values
        (v_barang.penjual_id, v_id, 'pesanan', 'Pesanan baru', 'Ada pesanan yang menunggu konfirmasi.'),
        (v_user, v_id, 'pesanan', 'Pesanan dibuat', 'Pesananmu menunggu konfirmasi penjual.');
    return v_id;
end;
$$;

create function ecomarket_private.ubah_status_pesanan(
    p_pesanan_id uuid, p_status text, p_resi text default null
) returns void language plpgsql security definer set search_path = '' as $$
declare
    v_user uuid := auth.uid();
    v_order mobile.pesanan%rowtype;
    v_allowed boolean := false;
    v_recipient uuid;
begin
    if v_user is null then raise exception 'Silakan login kembali'; end if;
    select * into v_order from mobile.pesanan where id = p_pesanan_id for update;
    if not found or v_user not in (v_order.pembeli_id, v_order.penjual_id) then
        raise exception 'Pesanan tidak ditemukan atau tidak dapat diakses';
    end if;
    -- Retry tidak membuat duplikasi riwayat/notifikasi atau mengganti resi.
    if v_order.status = p_status then return; end if;
    if v_user = v_order.penjual_id then
        v_allowed := (v_order.status = 'menunggu_konfirmasi' and p_status = 'diproses')
            or (v_order.status = 'diproses' and p_status = 'dikirim')
            or (v_order.status in ('menunggu_konfirmasi', 'diproses') and p_status = 'dibatalkan');
        v_recipient := v_order.pembeli_id;
    else
        v_allowed := (v_order.status = 'menunggu_konfirmasi' and p_status = 'dibatalkan')
            or (v_order.status = 'dikirim' and p_status = 'selesai');
        v_recipient := v_order.penjual_id;
    end if;
    if v_allowed is not true then raise exception 'Perubahan status tidak diizinkan'; end if;
    if char_length(p_resi) > 120 then raise exception 'Resi maksimal 120 karakter'; end if;
    update mobile.pesanan set status = p_status, updated_at = now(),
        resi = case when p_status = 'dikirim' then nullif(btrim(p_resi), '') else resi end,
        selesai_at = case when p_status = 'selesai' then now() else selesai_at end
        where id = p_pesanan_id;
    insert into mobile.riwayat_status_pesanan(pesanan_id, status_lama, status_baru, pelaku_id)
        values (p_pesanan_id, v_order.status, p_status, v_user);
    insert into mobile.notifikasi(penerima_id, pesanan_id, jenis, judul, isi)
        values (v_recipient, p_pesanan_id, 'pesanan', 'Status pesanan berubah',
                'Status pesanan: ' || replace(p_status, '_', ' ') || '.');
end;
$$;

create function ecomarket_private.kirim_ulasan(
    p_pesanan_id uuid, p_rating integer, p_komentar text default ''
) returns uuid language plpgsql security definer set search_path = '' as $$
declare
    v_user uuid := auth.uid();
    v_order mobile.pesanan%rowtype;
    v_review mobile.ulasan%rowtype;
    v_id uuid;
begin
    if v_user is null then raise exception 'Silakan login kembali'; end if;
    if p_rating is null or p_rating not between 1 and 5
       or char_length(coalesce(p_komentar, '')) > 2000 then
        raise exception 'Rating harus 1-5 dan komentar maksimal 2000 karakter';
    end if;
    select * into v_order from mobile.pesanan where id = p_pesanan_id for update;
    if not found or v_order.pembeli_id <> v_user or v_order.status <> 'selesai' then
        raise exception 'Ulasan hanya untuk pesanan sendiri yang sudah selesai';
    end if;
    select * into v_review from mobile.ulasan where pesanan_id = p_pesanan_id;
    if found then
        if v_review.rating = p_rating and v_review.komentar = btrim(coalesce(p_komentar, '')) then
            return v_review.id;
        end if;
        raise exception 'Pesanan ini sudah diberi ulasan';
    end if;
    insert into mobile.ulasan(pesanan_id, pembeli_id, penjual_id, rating, komentar)
        values (p_pesanan_id, v_user, v_order.penjual_id, p_rating, btrim(coalesce(p_komentar, '')))
        returning id into v_id;
    insert into mobile.notifikasi(penerima_id, pesanan_id, jenis, judul, isi)
        values (v_order.penjual_id, p_pesanan_id, 'ulasan', 'Ulasan baru',
                'Pembeli memberikan rating ' || p_rating::text || '/5.');
    return v_id;
end;
$$;

create function ecomarket_private.tandai_notifikasi_dibaca(p_notifikasi_id uuid)
returns void language plpgsql security definer set search_path = '' as $$
begin
    if auth.uid() is null then raise exception 'Silakan login kembali'; end if;
    update mobile.notifikasi set dibaca_at = now()
        where id = p_notifikasi_id and penerima_id = auth.uid() and dibaca_at is null;
end;
$$;

-- Wrapper REST hanya SECURITY INVOKER. Semua helper tetap memvalidasi pengguna.
create function mobile.buat_pesanan(
    p_barang_id bigint, p_request_id uuid, p_nama_penerima text, p_telepon text, p_alamat text
) returns uuid language sql security invoker set search_path = '' as $$
    select ecomarket_private.buat_pesanan(p_barang_id, p_request_id, p_nama_penerima, p_telepon, p_alamat);
$$;
create function mobile.ubah_status_pesanan(p_pesanan_id uuid, p_status text, p_resi text default null)
returns void language sql security invoker set search_path = '' as $$
    select ecomarket_private.ubah_status_pesanan(p_pesanan_id, p_status, p_resi);
$$;
create function mobile.kirim_ulasan(p_pesanan_id uuid, p_rating integer, p_komentar text default '')
returns uuid language sql security invoker set search_path = '' as $$
    select ecomarket_private.kirim_ulasan(p_pesanan_id, p_rating, p_komentar);
$$;
create function mobile.tandai_notifikasi_dibaca(p_notifikasi_id uuid)
returns void language sql security invoker set search_path = '' as $$
    select ecomarket_private.tandai_notifikasi_dibaca(p_notifikasi_id);
$$;

revoke all on function
    mobile.buat_pesanan(bigint, uuid, text, text, text),
    mobile.ubah_status_pesanan(uuid, text, text),
    mobile.kirim_ulasan(uuid, integer, text),
    mobile.tandai_notifikasi_dibaca(uuid),
    ecomarket_private.buat_pesanan(bigint, uuid, text, text, text),
    ecomarket_private.ubah_status_pesanan(uuid, text, text),
    ecomarket_private.kirim_ulasan(uuid, integer, text),
    ecomarket_private.tandai_notifikasi_dibaca(uuid)
    from public, anon, authenticated;
grant execute on function
    mobile.buat_pesanan(bigint, uuid, text, text, text),
    mobile.ubah_status_pesanan(uuid, text, text),
    mobile.kirim_ulasan(uuid, integer, text),
    mobile.tandai_notifikasi_dibaca(uuid),
    ecomarket_private.buat_pesanan(bigint, uuid, text, text, text),
    ecomarket_private.ubah_status_pesanan(uuid, text, text),
    ecomarket_private.kirim_ulasan(uuid, integer, text),
    ecomarket_private.tandai_notifikasi_dibaca(uuid)
    to authenticated;

notify pgrst, 'reload schema';
commit;

-- Hasil akhir yang perlu dikirim setelah Run.
select table_name from information_schema.tables
where table_schema = 'mobile' and table_name in
    ('pesanan', 'riwayat_status_pesanan', 'ulasan', 'notifikasi', 'reputasi_penjual')
order by table_name;
