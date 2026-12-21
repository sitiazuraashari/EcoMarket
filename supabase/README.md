# Data tambahan barang

Jalankan `migrations/202612210001_product_details.sql` melalui SQL Editor pada proyek Supabase yang sudah digunakan aplikasi. Migrasi ini menambahkan `foto_urls` (array JSON) dan `catatan_cacat` pada `mobile.barang`, tanpa menghapus data lama. Skrip belum dijalankan ke server oleh perubahan kode ini.

Di **Katalog → Tambah/Edit Barang**, isi maksimal delapan tautan foto HTTPS (satu per baris) dan catatan cacat. Foto harus dapat diakses oleh aplikasi. Pengunggahan berkas dari galeri perangkat belum termasuk; form menerima tautan foto yang sudah diunggah. Detail barang menampilkan foto yang bisa digeser, kondisi, serta catatan cacat. Data yang belum diisi ditandai belum tersedia.

Filter rentang harga, kondisi dari data barang, dan urutan harga tersedia di beranda dan kedua tab katalog. Filter diterapkan bersama kata pencarian dan kategori. Reset pada dialog hanya mereset harga/kondisi/urutan; pencarian dan kategori tetap dipertahankan. Tab Daur Ulang kini menggunakan barang kategori `Daur Ulang` dari server, bukan daftar contoh.

Favorit dapat ditambahkan ke keranjang tanpa menghapus favorit. Penghapusan favorit menyediakan tombol **Urungkan** pada Snackbar. Database lokal versi 3 dan 4 dimigrasikan ke versi 5 tanpa menghapus favorit, keranjang, atau riwayat yang sudah ada. Checkout dan riwayat tetap menggunakan penyimpanan lokal.

## Verifikasi

- `gradlew.bat :app:assembleDebug :app:testDebugUnitTest --offline`
- Dengan emulator aktif: `gradlew.bat :app:connectedDebugAndroidTest --offline`
- Tes unit mencakup kombinasi filter, batas harga inklusif, harga kosong/tidak valid, dan pengurutan numerik.
- Tes perangkat mencakup migrasi versi 3 dan 4, pelestarian data, hapus/pulihkan favorit, penambahan ke keranjang, detail kondisi/cacat, serta validasi dan reset dialog filter.
