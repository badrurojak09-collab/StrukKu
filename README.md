# Struk Toko

Aplikasi Android untuk membuat dan mencetak struk toko sendiri ke printer thermal
Bluetooth 58 mm (misalnya PP8001).

## Isi aplikasi

- Nama toko, alamat, telepon, dan catatan bawah struk diisi manual.
- Nomor transaksi dan nama kasir diisi manual.
- Barang: nama, jumlah, dan harga satuan bisa ditambah dan dihapus.
- Total, uang dibayar, dan kembalian dihitung otomatis.
- Waktu cetak diambil otomatis dari jam HP.
- Pratinjau struk di layar sama dengan hasil cetak (32 karakter per baris).
- Data toko dan pilihan printer disimpan di HP, jadi tidak perlu diisi ulang.

## Cara pakai

1. Pasangkan printer di setelan Bluetooth HP (PIN umum: 0000 atau 1234).
2. Buka aplikasi, isi data toko.
3. Isi barang, jumlah, dan harga.
4. Isi uang dibayar.
5. Tekan **Pilih printer**, pilih nama printer.
6. Tekan **Cetak**.

## Template struk

- Tombol **Template** di kanan atas membuka daftar template.
- Template bisa dibuat, diganti nama, diduplikat, dihapus, dan dipilih sebagai template aktif.
- Editor template: tambah/hapus/urutkan baris, isi teks bebas (boleh multi-baris), pilih rata kiri/tengah/kanan, tebal, garis bawah, atau baris garis pemisah. Perubahan langsung tersimpan.
- **Cetak template aktif** mencetak isi template ke printer. Jumlah cetak tidak dibatasi.
- Struk cepat lama (nama toko, barang, total) tetap ada di layar utama.
- Di Pengaturan ada **Impor template Thermer (.db)**. Template Thermer (tabel `savedlist` dan `savedentries`) diubah menjadi template Struk Toko. Baris gambar (type 3) dilewati dan dicatat. Data lama tidak dihapus.

## Pengaturan dan database

- Tombol **Pengaturan** di kanan atas membuka layar database.
- **Ekspor database (.db)** menyalin database aplikasi ke file `.db`, lalu membuka dialog share Android untuk membagikan atau menyimpan file.
- **Impor database (.db)** membuka pemilih file, memeriksa isi file, lalu mengganti data aplikasi. File yang tidak cocok ditolak dan data lama tetap aman.
- Isi database: data toko, barang, pengaturan printer, dan riwayat cetak. Formatnya database SQLite aplikasi Struk Toko sendiri.

## Build

Butuh JDK 17 dan Android SDK 34.

```bash
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
```

Ubah `local.properties` ke lokasi SDK di komputer Anda.

## Catatan

- Ukuran kertas 58 mm, 32 karakter per baris.
- Perintah cetak memakai ESC/POS lewat Bluetooth SPP.
- Aplikasi ini hanya untuk struk toko sendiri, tanpa logo atau merek pihak lain.
