// Local PostgreSQL (PGlite), never connects to Supabase or uses real accounts.
// npm install --prefix build/sql-check --no-save --ignore-scripts --package-lock=false @electric-sql/pglite@0.3.14
// node supabase/tests/orders_reviews_notifications.mjs
import assert from 'node:assert/strict';
import { readFile } from 'node:fs/promises';
import { PGlite } from '../../build/sql-check/node_modules/@electric-sql/pglite/dist/index.js';

// Membuat database PostgreSQL lokal sementara untuk menguji SQL tanpa mengakses Supabase sungguhan.
const db = new PGlite();
// Menyiapkan ID akun dan permintaan fiktif untuk skenario penjual, pembeli, dan orang di luar transaksi.
const seller = '10000000-0000-0000-0000-000000000001';
const buyer = '10000000-0000-0000-0000-000000000002';
const outsider = '10000000-0000-0000-0000-000000000003';
const request = '20000000-0000-0000-0000-000000000001';
let assertions = 0;
// Membandingkan hasil aktual dengan nilai yang diharapkan dan menghitung assertion yang lulus.
function equal(actual, expected) { assert.deepEqual(actual, expected); assertions++; }
// Menjalankan query dan mengambil nilai kolom pertama dari baris pertama.
async function scalar(sql, args = []) {
    const result = await db.query(sql, args);
    return Object.values(result.rows[0])[0];
}
// Memastikan query ditolak dengan kode error yang diharapkan.
async function denied(sql, args = [], code) {
    await assert.rejects(db.query(sql, args), err => code ? err.code === code : !!err.code);
    assertions++;
}
// Meniru role dan identitas login tertentu untuk menguji hak akses serta selalu memulihkan role setelahnya.
async function as(user, work, role = 'authenticated') {
    await db.query("select set_config('request.jwt.claim.sub', $1, false)", [user ?? '']);
    await db.exec(role === 'anon' ? 'set role anon' : 'set role authenticated');
    try { return await work(); }
    finally { await db.exec('reset role'); }
}
// Memanggil RPC checkout memakai data penerima fiktif dan ID permintaan yang dapat diulang.
async function order(item, key = request) {
    return scalar('select mobile.buat_pesanan($1, $2, $3, $4, $5)',
        [item, key, 'Pembeli Uji', '08123456789', 'Alamat uji']);
}
// Membaca berkas migrasi yang sama dengan berkas untuk Supabase agar yang diuji adalah SQL aplikasi.
const migration = await readFile(new URL('../migrations/202612210002_orders_reviews_notifications.sql', import.meta.url), 'utf8');

try {
// Membuat schema, role, auth.uid(), dan tabel dasar tiruan yang dibutuhkan migrasi.
    await db.exec(`
        create role anon nologin;
        create role authenticated nologin;
        create schema auth;
        create schema mobile;
        create table auth.users(id uuid primary key);
        create function auth.uid() returns uuid language sql stable as $$
            select nullif(current_setting('request.jwt.claim.sub', true), '')::uuid;
        $$;
        grant usage on schema auth to anon, authenticated;
        create table mobile.barang (
            id bigint primary key, nama_barang text, kategori text, harga numeric,
            kondisi text, deskripsi text, status text, created_at timestamptz,
            gambar text, penjual_id uuid
        );
        create table mobile.pengguna(id bigint primary key, auth_user_id uuid);
        create table mobile.percakapan(id uuid primary key);
        create table mobile.pesan(id uuid primary key);
    `);
// Mengisi akun dan barang uji dengan variasi harga, status, penjual, dan data tidak valid.
    await db.query('insert into auth.users(id) values ($1), ($2), ($3)', [seller, buyer, outsider]);
    await db.query(`insert into mobile.barang(id, nama_barang, harga, status, penjual_id) values
        (1, 'Tas', 150000, 'Tersedia', $1), (2, 'Buku', 25000, 'Tersedia', $1),
        (3, 'Harga rusak', -1, 'Tersedia', $1), (4, 'Terjual', 100, 'Terjual', $1),
        (5, 'Tanpa penjual', 100, 'Tersedia', null), (6, 'NaN', 'NaN', 'Tersedia', $1),
        (7, 'Desimal', 1.001, 'Tersedia', $1), (8, 'Sendiri', 100, 'Tersedia', $2),
        (9, 'Infinity', 'Infinity', 'Tersedia', $1), (10, 'Pembatalan', 100, 'Tersedia', $1)`, [seller, buyer]);

// Menjalankan migrasi dan memastikan data barang awal serta objek transaksi tetap sesuai.
    await db.exec(migration);
    equal(await scalar('select count(*)::int from mobile.barang'), 10);
    equal(await scalar(`select count(*)::int from information_schema.tables
        where table_schema='mobile' and table_name in
        ('pesanan','ulasan','notifikasi','riwayat_status_pesanan','reputasi_penjual')`), 5);
    // The migration must fail rather than overwrite existing tables on repeat.
// Memastikan migrasi yang dijalankan ulang ditolak tanpa menimpa tabel transaksi yang sudah ada.
    await assert.rejects(db.exec(migration), err => err.code === '42P07');
    assertions++;
    await db.exec('rollback');
    equal(await scalar('select count(*)::int from mobile.pesanan'), 0);

// Memastikan pengguna anonim atau sesi tanpa ID tidak dapat membuat pesanan.
    await as(null, async () => {
        await denied('select * from mobile.pesanan', [], '42501');
        await denied('select mobile.buat_pesanan(1, $1, $2, $3, $4)', [request, 'Uji', '08', 'Alamat'], '42501');
    }, 'anon');
    await as(null, async () => {
        await denied('select mobile.buat_pesanan(1, $1, $2, $3, $4)', [request, 'Uji', '08', 'Alamat'], 'P0001');
    });

// Menguji validasi barang, ketepatan harga server, pengiriman ulang, serta larangan perubahan langsung pada tabel.
    let id;
    await as(buyer, async () => {
        for (const item of [3, 4, 5, 6, 7, 8, 9, 999]) {
            await denied('select mobile.buat_pesanan($1, $2, $3, $4, $5)',
                [item, request, 'Uji', '08', 'Alamat'], 'P0001');
        }
        await denied('select mobile.buat_pesanan(1, $1, $2, $3, $4)', [request, '', '08', 'Alamat'], 'P0001');
        id = await order(1);
        equal(await order(1), id);
        equal(await scalar('select harga::text from mobile.pesanan where id=$1', [id]), '150000.00');
        equal(await scalar('select count(*)::int from mobile.pesanan'), 1);
        equal(await scalar('select count(*)::int from mobile.riwayat_status_pesanan'), 1);
        equal(await scalar('select count(*)::int from mobile.notifikasi'), 1);
        await denied('select mobile.buat_pesanan(2, $1, $2, $3, $4)', [request, 'Pembeli Uji', '08123456789', 'Alamat uji'], 'P0001');
        await denied('select mobile.ubah_status_pesanan($1, $2)', [id, 'diproses'], 'P0001');
        await denied('select mobile.ubah_status_pesanan($1, $2)', [id, 'selesai'], 'P0001');
        await denied('select mobile.ubah_status_pesanan($1, null)', [id], 'P0001');
        await denied('select mobile.kirim_ulasan($1, 5, $2)', [id, 'Bagus'], 'P0001');
        await denied('update mobile.pesanan set harga=1 where id=$1', [id], '42501');
        await denied('delete from mobile.pesanan where id=$1', [id], '42501');
        await denied('insert into mobile.ulasan default values', [], '42501');
        await denied('insert into mobile.notifikasi default values', [], '42501');
        await denied('insert into mobile.riwayat_status_pesanan default values', [], '42501');
    });
// Memastikan akun di luar transaksi tidak dapat membaca data privat atau mengubah pesanan.
    await as(outsider, async () => {
        for (const table of ['pesanan', 'riwayat_status_pesanan', 'notifikasi']) {
            equal(await scalar(`select count(*)::int from mobile.${table}`), 0);
        }
        await denied('select mobile.ubah_status_pesanan($1, $2)', [id, 'diproses'], 'P0001');
        await denied('select mobile.kirim_ulasan($1, 5)', [id], 'P0001');
        await denied('select mobile.buat_pesanan(1, $1, $2, $3, $4)', [request, 'Uji', '08', 'Alamat'], 'P0001');
    });
// Menguji alur penjual menerima lalu mengirim barang, serta penolakan tahapan yang tidak diizinkan.
    await as(seller, async () => {
        equal(await scalar('select count(*)::int from mobile.pesanan'), 1);
        await db.query('select mobile.ubah_status_pesanan($1, $2)', [id, 'diproses']);
        await db.query('select mobile.ubah_status_pesanan($1, $2)', [id, 'diproses']);
        equal(await scalar('select count(*)::int from mobile.riwayat_status_pesanan'), 2);
        await denied('select mobile.ubah_status_pesanan($1, $2)', [id, 'selesai'], 'P0001');
        await db.query('select mobile.ubah_status_pesanan($1, $2, $3)', [id, 'dikirim', 'RESI-UJI']);
        await denied('select mobile.ubah_status_pesanan($1, $2)', [id, 'dibatalkan'], 'P0001');
    });
    await as(buyer, async () => {
// Menguji penerimaan barang oleh pembeli serta ulasan yang sah, berulang, dan tidak valid.
        await db.query('select mobile.ubah_status_pesanan($1, $2)', [id, 'selesai']);
        equal(await scalar('select resi from mobile.pesanan where id=$1', [id]), 'RESI-UJI');
        equal(await scalar('select selesai_at is not null from mobile.pesanan where id=$1', [id]), true);
        await denied('select mobile.kirim_ulasan($1, 6)', [id], 'P0001');
        await denied('select mobile.kirim_ulasan($1, null)', [id], 'P0001');
        const review = await scalar('select mobile.kirim_ulasan($1, 5, $2)', [id, 'Bagus']);
        equal(await scalar('select mobile.kirim_ulasan($1, 5, $2)', [id, 'Bagus']), review);
        await denied('select mobile.kirim_ulasan($1, 4, $2)', [id, 'Berubah'], 'P0001');
    });
    await as(outsider, async () => {
// Memastikan ulasan dan agregat reputasi dapat dibaca akun login lain tanpa membuka data pesanan privat.
        equal(await scalar('select count(*)::int from mobile.ulasan'), 1);
        equal(await scalar('select rating_rata_rata::text from mobile.reputasi_penjual'), '5.00');
        equal(await scalar('select jumlah_ulasan::int from mobile.reputasi_penjual'), 1);
        equal(await scalar('select count(*)::int from mobile.pesanan'), 0);
        await denied('select mobile.kirim_ulasan($1, 5)', [id], 'P0001');
    });

// Menguji bahwa hanya penerima yang dapat menandai notifikasinya dibaca dan jumlah riwayat/notifikasi sesuai.
    const note = await scalar('select id from mobile.notifikasi where penerima_id=$1 limit 1', [buyer]);
    await as(outsider, () => db.query('select mobile.tandai_notifikasi_dibaca($1)', [note]));
    equal(await scalar('select dibaca_at is null from mobile.notifikasi where id=$1', [note]), true);
    await as(buyer, () => db.query('select mobile.tandai_notifikasi_dibaca($1)', [note]));
    equal(await scalar('select dibaca_at is not null from mobile.notifikasi where id=$1', [note]), true);
    equal(await scalar('select count(*)::int from mobile.notifikasi where pesanan_id=$1', [id]), 6);
    equal(await scalar('select count(*)::int from mobile.riwayat_status_pesanan where pesanan_id=$1', [id]), 4);

    // Cancellation releases a product; terminal states cannot be reopened.
// Memastikan pembatalan melepas barang untuk pesanan baru tetapi pesanan yang dibatalkan tidak bisa dibuka lagi.
    const canceled = await as(buyer, () => order(2, '20000000-0000-0000-0000-000000000002'));
    await as(buyer, () => db.query('select mobile.ubah_status_pesanan($1, $2)', [canceled, 'dibatalkan']));
    await as(seller, () => denied('select mobile.ubah_status_pesanan($1, $2)', [canceled, 'diproses'], 'P0001'));
    const replacement = await as(outsider, () => order(2));
    assert.notEqual(canceled, replacement); assertions++;
    await as(seller, async () => {
        await db.query('select mobile.ubah_status_pesanan($1, $2)', [replacement, 'diproses']);
        await db.query('select mobile.ubah_status_pesanan($1, $2)', [replacement, 'dibatalkan']);
    });
    // Business records survive a deleted listing and retain the price/name snapshot.
// Memastikan penghapusan iklan tidak menghapus salinan nama/harga pesanan dan ulasan yang sudah tersimpan.
    await db.query('delete from mobile.barang where id=1');
    equal(await scalar('select barang_id from mobile.pesanan where id=$1', [id]), null);
    equal(await scalar('select nama_barang from mobile.pesanan where id=$1', [id]), 'Tas');
    equal(await scalar('select count(*)::int from mobile.ulasan'), 1);

// Menampilkan jumlah pemeriksaan yang berhasil sebagai hasil akhir pengujian SQL.
    console.log(`PASS: ${assertions} assertions (migration, roles/RLS, orders, retry, status, reviews, reputation, notifications).`);
} finally {
// Menutup database lokal setelah pengujian, termasuk ketika sebuah assertion gagal.
    await db.close();
}
