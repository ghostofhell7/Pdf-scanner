# PDF Scanner (Android)

Aplikasi Android untuk mengubah **kamera, foto, dokumen Word (.docx) dan Excel (.xlsx)** menjadi **PDF yang rapi**. Tanpa batas scan, tanpa langganan, tanpa iklan. APK dibangun otomatis oleh **GitHub Actions**, jadi Anda tidak wajib memasang Android Studio.

---

## 1. Fitur

| Fitur | Cara kerja |
|---|---|
| 📷 Scan kamera | Memakai Google ML Kit Document Scanner: deteksi tepi otomatis, crop, luruskan perspektif, filter (hitam-putih/warna), hapus bayangan, banyak halaman, impor dari galeri |
| 🖼️ Foto → PDF | Pilih banyak foto sekaligus. Satu foto = satu halaman A4 (otomatis portrait/landscape), orientasi EXIF dikoreksi, ukuran dioptimalkan |
| 📄 Word → PDF | Membaca .docx: judul (Heading), tebal/miring, ukuran huruf, rata teks, daftar berpoin, tabel. Paragraf panjang otomatis pindah halaman |
| 📊 Excel → PDF | Membaca .xlsx: semua sheet, tabel dengan garis, header tebal, lebar kolom otomatis, halaman landscape bila kolom banyak |
| 🔤 OCR | Salin teks dari foto/tangkapan layar (ML Kit, jalan offline) |
| 🗂️ Riwayat | Daftar semua PDF, urut terbaru |
| 📤 Bagikan | WhatsApp, email, Drive, dll. |
| 🖨️ Cetak | Lewat layanan cetak Android (printer Wi-Fi/USB/Mopria) |
| 💾 Simpan ke Download | Disalin ke `Download/PDF Scanner` agar mudah dicari di aplikasi Files |
| ✏️ Ganti nama / 🗑️ Hapus | Dari menu ⋮ pada tiap file |
| 🌗 Mode gelap | Mengikuti pengaturan sistem |

Persyaratan HP: Android 10 atau lebih baru (minSdk 29), ada Google Play Services (dibutuhkan fitur scan kamera dan OCR).

---

## 2. Cara tercepat: build di GitHub (tanpa Android Studio)

### Langkah 1. Buat akun dan repositori
1. Daftar di https://github.com (gratis).
2. Klik **+ → New repository**. Nama: `pdf-scanner`. Pilih **Public** (Actions gratis tanpa batas untuk repo publik; repo Private punya kuota bulanan gratis). Jangan centang README. Klik **Create repository**.

### Langkah 2. Unggah proyek
Ekstrak file ZIP proyek ini terlebih dahulu.

**Opsi A, lewat browser (PC):**
1. Di halaman repositori kosong klik **uploading an existing file**.
2. Seret **isi** folder `PDFScanner` (folder `app`, `.github`, file `build.gradle.kts`, `settings.gradle.kts`, `gradle.properties`, `.gitignore`, `README.md`) ke halaman.
3. Tunggu selesai, klik **Commit changes**.
4. Pastikan folder `.github/workflows/build.yml` ikut terunggah. Jika tidak (folder berawalan titik kadang tidak terseret), klik **Add file → Create new file**, ketik nama `.github/workflows/build.yml` (garis miring otomatis membuat folder), tempel isi file `build.yml`, lalu commit.

**Opsi B, lewat Git (disarankan, paling rapi):**
```bash
cd PDFScanner
git init
git add .
git commit -m "Versi pertama"
git branch -M main
git remote add origin https://github.com/USERNAME/pdf-scanner.git
git push -u origin main
```
Saat diminta password, pakai **Personal Access Token** (GitHub → Settings → Developer settings → Personal access tokens → Tokens (classic) → centang `repo` dan `workflow`).

**Opsi C, dari HP:** pakai aplikasi *Termux* lalu jalankan perintah Opsi B, atau buat file satu per satu lewat **Add file → Create new file** di web GitHub (ketik path lengkap, mis. `app/src/main/java/com/example/pdfscanner/Store.kt`).

### Langkah 3. Jalankan build
1. Buka tab **Actions** di repositori. Jika ada tombol "I understand my workflows, enable them", klik.
2. Build jalan otomatis setiap push ke `main` (sekitar 4–8 menit). Atau klik **Build APK → Run workflow** untuk menjalankan manual.
3. Tanda centang hijau ✅ berarti berhasil. Gagal ❌: lihat bagian "Mengatasi masalah".

### Langkah 4. Unduh dan pasang APK
1. Klik build yang berhasil, gulir ke bawah ke bagian **Artifacts**, unduh **PDFScanner-APK** (berbentuk ZIP).
2. Ekstrak, dapat `PDFScanner.apk`, pindahkan ke HP.
3. Buka APK. Jika diminta, izinkan **Install dari sumber tidak dikenal** untuk aplikasi pembuka (Files/Chrome). Jika Play Protect memperingatkan, pilih **Install anyway** (ini APK buatan sendiri yang ditandatangani kunci debug).

### Membuat rilis dengan tautan unduhan tetap
```bash
git tag v1.0
git push origin v1.0
```
Workflow otomatis membuat **Release** di tab Releases dengan file APK. Anda bisa membagikan tautannya ke siapa saja.

---

## 3. Cara alternatif: Android Studio
1. Pasang Android Studio (Koala atau lebih baru), JDK 17 sudah termasuk.
2. **File → Open** → pilih folder `PDFScanner`. Tunggu Gradle sync.
3. Colok HP (aktifkan **Opsi Pengembang → USB debugging**) atau pakai emulator **yang memakai Google Play** (scanner butuh Play Services).
4. Klik ▶ Run. APK ada di `app/build/outputs/apk/debug/`.

---

## 4. Cara memakai aplikasi
1. **Scan kamera:** ketuk *Scan dengan Kamera*, bidik dokumen, aplikasi mendeteksi tepi. Setelah foto, atur crop, pilih filter, putar, tambah halaman, lalu **Simpan**. PDF muncul di Riwayat.
2. **Foto → PDF:** ketuk *Foto dari Galeri*, pilih beberapa foto (urutan sesuai pemilihan), PDF langsung dibuat.
3. **Word/Excel → PDF:** ketuk *Word / Excel → PDF* lalu pilih file .docx atau .xlsx dari penyimpanan, Drive, atau WhatsApp (via Files). Nama PDF mengikuti nama dokumen.
4. **OCR:** ketuk *Salin Teks dari Foto*, pilih foto, tekan **Salin**.
5. Ketuk file di riwayat untuk membuka. **Bagikan** langsung, atau menu ⋮ untuk Cetak / Simpan ke Download / Ganti nama / Hapus.

---

## 5. Struktur proyek
```
PDFScanner/
├── .github/workflows/build.yml     ← build APK otomatis di GitHub
├── build.gradle.kts, settings.gradle.kts, gradle.properties
└── app/
    ├── build.gradle.kts            ← dependensi (Compose, ML Kit)
    └── src/main/
        ├── AndroidManifest.xml
        ├── res/ (ikon, file_paths.xml untuk FileProvider)
        └── java/com/example/pdfscanner/
            ├── MainActivity.kt     ← tampilan (Jetpack Compose) dan alur kerja
            ├── Converters.kt       ← foto/Word/Excel → PDF
            └── Store.kt            ← simpan file, bagikan, cetak, ganti nama
```

Cara kerja konversi Word/Excel: file .docx dan .xlsx sebenarnya arsip ZIP berisi XML. `Converters.kt` membuka ZIP, membaca XML, lalu menggambar teks dan tabel ke halaman PDF memakai `PdfDocument` bawaan Android dan `StaticLayout`. Tidak ada server, jadi **offline dan privat**.

---

## 6. Batasan yang perlu Anda tahu (jujur)
Konversi Word/Excel ini dibuat sendiri di dalam HP, bukan mesin Microsoft Office/LibreOffice, sehingga:
- **Belum didukung:** gambar dalam dokumen, header/footer, nomor halaman, kotak teks, rumus persamaan, grafik Excel, sel yang digabung (merge), warna sel/teks, ukuran kertas khusus, format lama `.doc` dan `.xls` (simpan ulang sebagai .docx/.xlsx).
- **Excel:** tanggal tampil sebagai angka serial, persentase/mata uang tampil sebagai angka biasa. Sheet dengan lebih dari ±15 kolom akan berhuruf kecil.
- Tata letak Word yang rumit bisa berbeda dari aslinya.

Jika butuh hasil **100% sama dengan Word**, ada dua jalan:
1. **Server LibreOffice sendiri** (Gotenberg, gratis, Docker): aplikasi mengirim file ke server `POST /forms/libreoffice/convert` dan menerima PDF. Cocok untuk kantor.
2. **API konversi berbayar** (ConvertAPI, CloudConvert, iLovePDF). Perlu API key dan koneksi internet.

Anda bisa meminta saya menambahkan salah satunya ke proyek ini.

---

## 7. Mengatasi masalah
| Gejala | Solusi |
|---|---|
| Actions gagal: `Could not resolve ...` | Jalankan ulang (**Re-run all jobs**), biasanya gangguan jaringan sementara |
| Actions gagal: `SDK location not found` | Jarang terjadi di GitHub; pastikan memakai `runs-on: ubuntu-latest` |
| Tab Actions kosong | Pastikan `.github/workflows/build.yml` ada di cabang `main`, dan Actions diaktifkan di Settings → Actions |
| Gagal pasang APK "App not installed" | Hapus versi lama, atau pasang ulang; pastikan Android ≥ 10 |
| Tombol scan: "Scanner tidak tersedia" | Perbarui **Google Play Services** dan Play Store; HP tanpa Google tidak didukung |
| PDF Word hanya berisi teks tanpa gambar | Lihat bagian Batasan |
| Folder `.github` tidak terunggah | Buat lewat **Create new file** (lihat Langkah 2A) |

---

## 8. Kustomisasi
- **Ganti nama paket** (wajib jika akan dipublikasikan): ubah `com.example.pdfscanner` di `app/build.gradle.kts` (`namespace`, `applicationId`), nama folder `java/com/example/pdfscanner`, dan baris `package` di tiap file `.kt`.
- **Nama aplikasi:** `android:label` di `AndroidManifest.xml`.
- **Ikon:** ganti `res/drawable/ic_launcher.xml` (atau buat Adaptive Icon lewat Android Studio: klik kanan `res` → New → Image Asset).
- **Ukuran halaman/margin:** `Converters.kt` (595×842 pt = A4; ganti ke 612×792 untuk Letter).
- **Batas halaman scan:** `setPageLimit(50)` di `MainActivity.kt`.
- **Mode scan:** ganti `SCANNER_MODE_FULL` menjadi `SCANNER_MODE_BASE` (tanpa filter) bila ingin lebih ringkas.

## 9. Rilis ke Play Store (opsional)
1. Buat keystore: `keytool -genkey -v -keystore rilis.jks -alias kunci -keyalg RSA -keysize 2048 -validity 10000`.
2. Simpan keystore dan sandi sebagai **GitHub Secrets** (Settings → Secrets and variables → Actions).
3. Tambahkan `signingConfigs` di `app/build.gradle.kts` dan ubah langkah build menjadi `gradle bundleRelease`.
4. Unggah `.aab` ke Google Play Console (biaya pendaftaran developer sekali bayar US$25).
Jangan pernah commit file `.jks` ke repositori.

## 10. Ide pengembangan berikutnya
- **Cetak ke printer thermal Bluetooth** (mis. printer 58 mm seperti RPP02N): perlu perintah ESC/POS lewat Bluetooth SPP, karena printer ini tidak muncul di layanan cetak Android.
- Gabung (merge) dan pisah PDF, kunci PDF dengan kata sandi, kompres PDF.
- Tanda tangan digital dan watermark.
- PDF yang bisa dicari (teks OCR tak kasat mata di atas gambar scan).
- Scan KTP/ID dengan 2 sisi dalam 1 halaman.
- Konversi PDF → Word/gambar, dan konversi `.doc`/`.xls`/`.pptx`.
- Backup otomatis ke Google Drive.
- Folder/kategori dan pencarian di riwayat.

Selamat berkarya! 🚀
