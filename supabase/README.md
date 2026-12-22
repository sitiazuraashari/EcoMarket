# Data tambahan barang

Jalankan `migrations/202612210001_product_details.sql` melalui SQL Editor pada proyek Supabase yang sudah digunakan aplikasi. Migrasi ini menambahkan `foto_urls` (array JSON) dan `catatan_cacat` pada `mobile.barang`, tanpa menghapus data lama. Skrip belum dijalankan ke server oleh perubahan kode ini.

Di **Katalog → Tambah/Edit Barang**, isi maksimal delapan tautan foto HTTPS (satu per baris) dan catatan cacat. Foto harus dapat diakses oleh aplikasi. Pengunggahan berkas dari galeri perangkat belum termasuk; form menerima tautan foto yang sudah diunggah. Detail barang menampilkan foto yang bisa digeser, kondisi, serta catatan cacat. Data yang belum diisi ditandai belum tersedia.

Filter rentang harga, kondisi dari data barang, dan urutan harga tersedia di beranda dan kedua tab katalog. Filter diterapkan bersama kata pencarian dan kategori. Reset pada dialog hanya mereset harga/kondisi/urutan; pencarian dan kategori tetap dipertahankan. Tab Daur Ulang kini menggunakan barang kategori `Daur Ulang` dari server, bukan daftar contoh.

Favorit dapat ditambahkan ke keranjang tanpa menghapus favorit. Penghapusan favorit menyediakan tombol **Urungkan** pada Snackbar. Database lokal versi 3, 4, dan 5 dimigrasikan ke versi 6 tanpa menghapus favorit, keranjang, atau riwayat yang sudah ada. Checkout baru memakai Supabase; riwayat lama tetap tersimpan di perangkat.

## Verifikasi

- `gradlew.bat :app:assembleDebug :app:testDebugUnitTest --offline`
- Dengan emulator aktif: `gradlew.bat :app:connectedDebugAndroidTest --offline`
- Tes unit mencakup kombinasi filter, batas harga inklusif, harga kosong/tidak valid, dan pengurutan numerik.
- Tes perangkat mencakup migrasi versi 3 dan 4, pelestarian data, hapus/pulihkan favorit, penambahan ke keranjang, detail kondisi/cacat, serta validasi dan reset dialog filter.

## Pesanan, ulasan, reputasi, dan notifikasi

File `migrations/202612210002_orders_reviews_notifications.sql` disiapkan berdasarkan struktur schema `mobile` yang diberikan pengguna dan diuji di PostgreSQL lokal melalui PGlite. Pengguna sudah menjalankannya dan mengirim hasil berisi kelima tabel/view pada 22 Desember 2026. Checkout, daftar/detail pesanan, ulasan, reputasi, dan notifikasi Android kini memakai API tersebut. Pengujian Android menggunakan respons API contoh; transaksi pada akun Supabase asli belum diuji oleh agen.

### Menjalankan di Supabase

1. Buka file SQL tersebut dan salin seluruh isinya, termasuk `begin` sampai query pemeriksaan paling akhir.
2. Buka SQL Editor di proyek Supabase yang sama dengan aplikasi, buat query baru, dan jalankan sebagai `postgres`.
3. Hasil akhir harus menampilkan lima nama: `notifikasi`, `pesanan`, `reputasi_penjual`, `riwayat_status_pesanan`, dan `ulasan`. `reputasi_penjual` adalah view, sedangkan empat lainnya tabel.

Jalankan satu kali. Jika muncul error, kirim pesan error lengkap untuk diperiksa; jangan menghapus tabel agar skrip dapat diulang. Pembuatan struktur dilakukan dalam satu transaksi. Skrip sengaja berhenti jika nama tabel/fungsi sudah digunakan, agar tidak menimpa struktur yang berbeda. Tidak ada perubahan data atau policy tabel barang, pengguna, maupun chat yang sudah ada.

Schema `mobile` tetap menjadi schema API aplikasi. Jangan masukkan `ecomarket_private` ke Exposed schemas; schema tersebut menyimpan fungsi internal yang memvalidasi perubahan data. Wrapper di `mobile` memanggil fungsi internal sebagai pengguna login. Hak baca tabel dibatasi melalui RLS dan hak tulis langsung tidak diberikan ke aplikasi. Panduan resmi: [RLS](https://supabase.com/docs/guides/database/postgres/row-level-security) dan [database functions](https://supabase.com/docs/guides/database/functions).

### Perilaku dan kontrak API

- Satu barang bekas, satu unit per pesanan, sesuai checkout saat ini. Barang hanya boleh memiliki satu pesanan yang tidak dibatalkan. Harga dan nama barang disalin dari database saat transaksi; penjual diambil dari `barang.penjual_id`, dan pembeli dari akun login Supabase. Penjual harus merujuk akun `auth.users` yang valid.
- Status awal `menunggu_konfirmasi`. Penjual dapat melanjutkan ke `diproses`, lalu `dikirim`. Pembeli mengonfirmasi `selesai` setelah dikirim. Pembeli boleh membatalkan sebelum diproses; penjual boleh membatalkan sebelum dikirim. Status akhir tidak dapat dibuka kembali.
- Fungsi checkout menerima `request_id` UUID yang dibuat sekali untuk satu pengiriman form. Gunakan ID yang sama saat mencoba ulang request yang sama agar tidak membuat pesanan ganda. Menggunakan ID yang sama dengan isi form berbeda akan ditolak.
- Ulasan hanya dapat dibuat pembeli setelah pesanan selesai, sekali per pesanan. Rating 1–5 dan komentar maksimal 2.000 karakter. Reputasi adalah rata-rata rating dan jumlah ulasan, dihitung dari view. Penjual tanpa ulasan tidak memiliki baris di view; UI perlu menampilkan "Belum ada ulasan".
- Notifikasi dibuat otomatis ketika pesanan dibuat, status berubah, atau ulasan masuk. Hanya penerima yang bisa membacanya atau menandainya sudah dibaca. Tahap ini belum mencakup notifikasi chat atau push notification FCM.
- Daftar pesanan/riwayat memakai SELECT dengan RLS. Ulasan/reputasi dapat dibaca pengguna login. Pembeli/penjual saja yang dapat membaca alamat dan telepon dalam pesanan.

| RPC di schema `mobile` | Parameter | Hasil |
| --- | --- | --- |
| `buat_pesanan` | `p_barang_id`, `p_request_id`, `p_nama_penerima`, `p_telepon`, `p_alamat` | UUID pesanan |
| `ubah_status_pesanan` | `p_pesanan_id`, `p_status`, `p_resi` (opsional) | void |
| `kirim_ulasan` | `p_pesanan_id`, `p_rating`, `p_komentar` (opsional) | UUID ulasan |
| `tandai_notifikasi_dibaca` | `p_notifikasi_id` | void |

Panggil melalui `/rest/v1/rpc/<nama_fungsi>` dengan token login dan `Content-Profile: mobile`, mengikuti pola API chat yang sudah ada. Untuk membaca tabel/view, gunakan `Accept-Profile: mobile`.

### Batas integrasi saat ini

Migrasi tidak mengubah kolom `barang.status`; larangan membeli barang yang sudah dipesan/terjual ditegakkan pada pesanan baru. Checkout memuat harga dan status barang terbaru, tetapi katalog belum menampilkan reservasi milik pembeli lain. Jika barang sudah dipesan, server menolak checkout dengan pesan yang ditampilkan aplikasi. Pesanan ini belum mencatat pembayaran, ongkir, refund, atau pesanan berisi beberapa barang. Riwayat Room lama tidak otomatis diunggah karena belum menyimpan ID barang dan akun transaksi yang diperlukan.

### Alur Android

- Buka **Profil → Pesanan saya**. Tab **Pembelian** berisi transaksi sebagai pembeli; tab **Penjualan** berisi pesanan masuk sebagai penjual. Tiap tab memiliki muat ulang, detail pesanan, serta pemuatan halaman berikutnya.
- **Detail pesanan** menampilkan harga aktual transaksi, penerima, alamat, resi (bila diisi), dan perjalanan status. Tombol tindakan mengikuti akun login dan status terbaru. **Beri ulasan** hanya ditampilkan pada pembelian selesai yang belum memiliki ulasan.
- Ikon lonceng di beranda/toolbar dan **Profil → Notifikasi pesanan** membuka daftar notifikasi. Daftar memiliki filter belum dibaca, diperbarui setiap 15 detik saat terbuka pada halaman awal, dan dapat dimuat ulang manual. Membuka notifikasi menandainya sudah dibaca, lalu membuka pesanan terkait. Tidak meminta izin notifikasi sistem karena belum memakai push notification.
- Reputasi dapat dibuka dari detail barang, detail pesanan, atau **Profil → Reputasi saya sebagai penjual**. Rating dan jumlah ulasan berasal dari view Supabase; nilai kosong ditampilkan sebagai belum ada ulasan.
- Keranjang dengan beberapa barang meminta pengguna memilih satu barang untuk checkout. ID barang dipertahankan dari katalog/detail ke favorit dan keranjang. Item lama yang belum memiliki ID harus ditambahkan kembali dari katalog; aplikasi tidak menebak ID dari nama barang.
- Checkout menyimpan ID permintaan beserta form per akun dan barang sebelum mengirim. Saat respons hilang, form dikunci dan percobaan ulang mengirim ID/isi yang sama, termasuk setelah rotasi atau aplikasi dimulai ulang. Penolakan eksplisit server membuka kembali form; keberhasilan membuka detail pesanan dan membersihkan barang terkait dari keranjang. Data permintaan sementara dikecualikan dari backup.
- **Riwayat lama di perangkat** tetap membuka riwayat Room. Data ini tidak dicampur ke pesanan Supabase karena tidak memiliki kepemilikan akun/ID barang yang dapat diverifikasi.

### Uji manual dengan dua akun

1. Login sebagai penjual, pastikan barang memiliki harga positif, status `Tersedia`, dan `penjual_id` milik akun tersebut.
2. Login sebagai pembeli lain, buka barang dari katalog, isi form, lalu konfirmasi checkout. Pastikan pesanan muncul di tab Pembelian.
3. Dengan akun penjual, buka tab Penjualan, terima pesanan, lalu kirim (resi opsional). Pastikan pembeli menerima notifikasi status.
4. Dengan akun pembeli, konfirmasi barang diterima, lalu beri rating dan komentar. Pastikan reputasi penjual dan notifikasi ulasan diperbarui.
5. Pastikan akun lain tidak bisa membaca alamat atau mengubah pesanan tersebut. Coba membuka ulang layar saat koneksi terputus; aplikasi harus menampilkan kegagalan dan opsi muat ulang.

### Pengujian lokal database

Verifikasi Android terakhir: build debug berhasil, 17 tes unit dan 14 tes emulator Android 10 lulus. Tes baru mencakup header/schema RPC, identitas akun pada daftar, payload checkout tanpa harga dari klien, migrasi Room 3/4/5 ke 6, pemulihan permintaan setelah rotasi, aksi penjual, pengiriman ulasan, reputasi, dan pembacaan notifikasi. API pada tes UI diganti dengan respons lokal; tidak ada transaksi contoh yang dibuat di Supabase.

```powershell
.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:connectedDebugAndroidTest --offline
```

Jalankan dari root repository:

```powershell
npm.cmd install --prefix build/sql-check --no-save --ignore-scripts --package-lock=false @electric-sql/pglite@0.3.14
node supabase/tests/orders_reviews_notifications.mjs
```

Hasil terakhir: 61 assertion lulus. Pengujian meliputi migrasi, penolakan pemasangan ulang, RLS pembeli/penjual/pihak lain, larangan perubahan langsung, validasi harga, pengiriman ulang request, urutan status, pembatalan, ulasan, reputasi, serta kepemilikan notifikasi. Database pengujian bersifat sementara, memakai akun contoh, dan tidak terhubung ke Supabase. Uji ini belum memverifikasi policy lama, PostgREST, atau transaksi paralel di server sebenarnya.
