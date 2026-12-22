-- Apply in the Supabase SQL editor for the existing mobile schema.
-- Memulai transaksi agar perubahan migrasi diterapkan sebagai satu kesatuan.
begin;
-- Menambah daftar URL foto dalam JSON agar satu barang dapat memiliki beberapa gambar.
alter table mobile.barang add column if not exists foto_urls jsonb not null default '[]'::jsonb;
-- Menambah catatan kekurangan barang tanpa menghapus data produk yang sudah ada.
alter table mobile.barang add column if not exists catatan_cacat text not null default '';
-- Meminta layanan REST Supabase membaca ulang struktur database agar kolom dan fungsi baru dikenali.
notify pgrst, 'reload schema';
-- Menyimpan seluruh perubahan migrasi sebagai satu transaksi setelah semua perintah berhasil.
commit;
