# PDF Scanner v2.4 (Android) by Andrian

Aplikasi Android untuk **scan, konversi, dan olah PDF**. Tanpa batas scan, tanpa iklan. APK dibangun otomatis oleh GitHub Actions.

## 0. Tampilan baru (v2.1)
- **Home:** header gradasi, tombol besar *Scan Sekarang*, 6 ubin pintas, daftar *File Terbaru*.
- **Bar bawah:** Home, File, tombol kamera di tengah (scan cepat), Tools, Setting.
- **File:** pencarian, folder/kategori, menu ⋮ per file (Alat PDF, bagikan, cetak, pindah, ganti nama, hapus).
- **Tools:** semua fitur dikelompokkan (Buat PDF, Konversi, Olah PDF). Alat yang butuh PDF akan meminta Anda memilih file dari aplikasi atau dari penyimpanan.
- **Setting:** tema (sistem/gelap/terang), ukuran kertas (A4/Letter), kualitas foto, cadangan Google Drive, server konversi, tanda tangan.
- Ikon memakai emoji agar proyek tetap ringan. Halaman crop/filter/preview scan memakai layar bawaan Google ML Kit.

**Baru di v2.4 (redesign ikon + 6 tema)**
- **Sistem ikon "Premium Minimalist Duotone"** berbasis vektor (path SVG digambar langsung oleh Compose), jadi tajam di semua ukuran layar dan ringan (tanpa bitmap, tanpa emoji). 27 ikon: Scan Kamera, Scan KTP/ID, Foto→PDF, Office→PDF, Gabung, OCR, File/Folder, Edit, Kompres, Pisah, Proteksi, Bagikan, Pengaturan, Riwayat, Cetak, Word, Excel, Gambar, Cari, Watermark, Perjelas, ikon PDF, serta navigasi (Home, Tools, Scan), mata, dan menu.
- Komponen yang dipakai ulang: `DuoIcon` (menggambar ikon dengan 2 warna: *ink* mengikuti tema, *accent* warna khas tiap fitur) dan `ThemedIcon` (otomatis memakai tema aktif).
- **6 tema:** Dark Blue (Elegan), Dark Black (Modern), Forest Green (Refresh), Warm Brown (Hangat), Light Clean (Bersih), Graphite Grey (Netral). Pilih di Setting → Tema aplikasi. Warna aksen tiap ikon disesuaikan dengan tema agar tetap kontras dan tidak seragam biru.
- **Logo PDF Scanner di kiri atas dan ikon launcher tidak diubah** (tetap berkas `logo_app.png` dan `ic_launcher_fg.png`).
- Mengubah ikon: edit `tools/icons_spec.py`, jalankan `python3 tools/icons_spec.py --preview`; berkas `DuoIcons.kt` dibuat otomatis dan pratinjau PNG disimpan di `/tmp`.
- Latar belakang dashboard kini: *Ikuti tema* atau foto sendiri.
- Belum ada: pilihan bahasa dan jenis huruf yang tampak di mockup.

**Baru di v2.3 (desain referensi kedua)**
- Ikon aplikasi (launcher, adaptive icon) dan logo di header memakai gambar kamera + PDF dari Anda.
- Tampilan terang bergaya kartu putih dengan bayangan lembut, judul "PDF **Scanner**" berwarna, bagian *Fitur Utama* dan *File Terbaru* dengan penanda biru, tombol *Mulai Scan*, bar bawah mengambang dengan tombol scan besar di tengah.
- Ilustrasi pada kartu *Scan Sekarang* (`hero_scan.png`) dibuat oleh `tools/gen_icons.py`.
- Mode tampilan kini dipilih lewat 6 tema (lihat v2.4).
- Baris file punya tombol cepat: lihat (mata), bagikan, dan menu ⋮.

**Baru di v2.2**
- Logo baru (dokumen PDF di atas pemindai) dan tulisan "by Andrian" di header; teks subjudul dihapus, ukuran font disesuaikan.
- **Latar belakang dashboard** bisa diganti: Biru malam, Ungu, Hijau, Merah marun, Polos, atau **foto dari galeri** (Setting → Tampilan).
- **Mode kamera** (Setting → Kamera): *Scanner Google* (ada tombol Manual/Auto capture di layar kamera itu sendiri, Google tidak menyediakan cara mematikannya dari aplikasi lain) atau **Kamera manual** (tanpa auto capture sama sekali; foto diambil satu per satu lalu dijadikan PDF, dengan opsi perjelas otomatis). Kamera manual tidak punya crop otomatis.
- Perbaikan: teks judul di Home yang terbaca gelap pada tema gelap.

## 1. Fitur

**Membuat PDF**
- 📷 Scan kamera (crop otomatis, filter, banyak halaman, impor galeri)
- 🪪 Scan KTP/ID: foto sisi depan lalu belakang, keduanya masuk **1 halaman A4**
- 🖼️ Foto → PDF (banyak foto)
- ✨ Perjelas foto: perbesar bila kecil, putihkan kertas, pertajam teks, jadi PDF
- 📄 Word / Excel / PowerPoint → PDF (docx, xlsx, pptx langsung di HP; doc, xls, ppt lewat server konversi opsional)

**Alat PDF** (tombol **Alat** pada tiap file)
- ✂️ Ambil halaman tertentu (mis. `1-3,5`) atau pisah semua halaman
- 🔗 Gabung beberapa PDF (menu utama)
- 🔒 Kunci dengan kata sandi, 🔓 buka kunci
- 🗜️ Kompres (3 tingkat, menampilkan ukuran sebelum dan sesudah)
- 🔎 Jadikan bisa dicari (OCR): teks tak kasat mata ditaruh di atas gambar scan, sehingga bisa dicari dan disalin dari pembaca PDF
- ✨ Perjelas / upscale dokumen PDF (+ OCR)
- 💧 Watermark teks
- ✍️ Tanda tangan (gambar tanda tangan, tempel di halaman dan posisi pilihan)
- ✏️ Edit PDF: tambah teks (3 ukuran), tanda tangan, tambah gambar/logo, dengan pilihan halaman dan 9 posisi
- 🖼️ PDF → Gambar (JPG) ke Galeri; 📝 PDF → Word (.docx) dan 📊 PDF → Excel (.xlsx) ke Download (halaman hasil scan dibaca dengan OCR)

**Mengelola**
- 📁 Folder/kategori, pindahkan file, pencarian nama file
- ☁️ Cadangan otomatis ke folder pilihan (termasuk folder Google Drive)
- Bagikan, cetak, simpan ke Download, ganti nama, hapus, 🔤 salin teks dari foto

Syarat HP: Android 10+, Google Play Services.

## 2. Cara memperbarui dari versi 1 (lewat HP, tanpa folder)
1. Di repo GitHub, hapus file ZIP lama bila masih ada.
2. **Add file → Upload files → choose your files** → pilih **PDFScanner-v2.zip** → **Commit changes**.
3. Workflow `setup.yml` otomatis mengekstrak ZIP dan membuat APK (±8 menit). Unduh dari **Actions → run terbaru → Artifacts**.
4. **Sekali ini saja:** hapus (uninstall) versi lama di HP lebih dulu, karena versi 1 ditandatangani kunci acak. Mulai versi 2, kunci tetap sehingga update berikutnya bisa langsung menimpa tanpa kehilangan data. PDF di dalam aplikasi ikut terhapus saat uninstall, jadi bagikan/simpan dulu yang penting.

> Kunci debug di proyek ini (`debug.keystore.b64`) bersifat publik di repo Anda. Cukup untuk pemakaian pribadi, tetapi **bukan** untuk rilis ke Play Store (lihat bagian 8).

## 3. Cara memakai fitur baru
- **KTP/ID:** ketuk *Scan KTP/ID*, foto sisi depan, lalu sisi belakang. Hasil: 1 halaman berisi dua sisi.
- **Gabung:** ketuk *Gabung PDF*, centang file sesuai urutan yang diinginkan (nomor tampil), ketuk Gabung.
- **Alat:** ketuk **Alat** pada file, pilih fungsi. Hasil disimpan sebagai file baru dengan akhiran (`-ocr`, `-kecil`, `-ttd`, dst.), file asli tidak berubah.
- **Edit PDF / tanda tangan:** Tools → Edit PDF → pilih file → Tambah teks / Tanda tangan / Tambah gambar → pilih halaman dan posisi. Tanda tangan digambar sekali (Setting → Tanda tangan) lalu dipakai ulang.
- **Folder:** tombol **+ Folder** di atas riwayat. Pilih chip folder untuk menyaring; file baru masuk ke folder yang sedang dipilih. Pindahkan lewat menu ⋮.
- **Cadangan ke Google Drive:** Setting → *Folder cadangan* → pada pemilih file pilih **Drive** (perlu aplikasi Google Drive terpasang) lalu folder tujuan. Sesudah itu setiap PDF baru disalin otomatis; *Cadangkan sekarang* untuk file yang sudah ada.

## 4. Server konversi opsional (untuk .doc/.xls/.ppt dan hasil Word yang persis)
Aplikasi dapat mengirim dokumen ke server **Gotenberg** (LibreOffice di dalam Docker) dan menerima PDF.
```bash
docker run -d -p 3000:3000 gotenberg/gotenberg:8
```
Letakkan di VPS atau layanan hosting container, pasang HTTPS, lalu isi alamatnya di Pengaturan, mis. `https://konversi.contoh.com`. Dokumen Anda dikirim ke server itu, jadi gunakan server milik sendiri untuk dokumen rahasia. Bila server gagal, docx/xlsx/pptx otomatis memakai konverter bawaan.

## 5. Batasan jujur
- **Konverter bawaan** (tanpa server): tidak membawa gambar, header/footer, warna, sel gabungan, grafik. PowerPoint hanya teks tiap slide. Tanggal Excel tampil sebagai angka.
- **Kompres / OCR / Perjelas** mengubah halaman menjadi gambar. Setelah kompres, teks tidak bisa dipilih kecuali dijalankan OCR. OCR hanya huruf Latin; tulisan tangan tidak terbaca baik.
- **Perjelas/upscale** memakai pembesaran + penyesuaian cahaya + penajaman (bukan AI). Teks buram parah tidak bisa dipulihkan. Untuk hasil AI, lihat bagian 7.
- **Tanda tangan** berupa gambar yang ditempel, **bukan** tanda tangan digital kriptografis bersertifikat.
- **Kunci PDF** memakai enkripsi standar 128-bit. Kata sandi yang hilang tidak bisa dipulihkan.
- **PDF → Word** menghasilkan teks polos (tanpa tata letak, tabel, atau gambar). **PDF → Excel** memecah tiap baris teks menjadi kolom pada spasi ganda, jadi bagus untuk PDF berisi tabel teks, kurang akurat untuk tata letak rumit atau hasil scan.
- **KTP:** simpan dan bagikan dengan hati-hati. Tambahkan watermark (mis. "Untuk keperluan X, tanggal ...") sebelum mengirim fotokopi KTP.
- Kode ditulis tanpa uji kompilasi di mesin saya; bila build gagal, kirim log error untuk diperbaiki.

## 6. Struktur proyek
```
├── debug.keystore.b64            ← kunci tanda tangan tetap
├── app/src/main/java/com/example/pdfscanner/
│   ├── MainActivity.kt           ← layar (Home/File/Tools/Setting) dan alur kerja
│   ├── Ui.kt                     ← tema, ubin, bar bawah, komponen
│   ├── Converters.kt             ← foto/Word/Excel → PDF
│   ├── PdfTools.kt               ← alat PDF, OCR, perjelas, cadangan, server, KTP, PPTX
│   └── Store.kt                  ← folder, simpan, bagikan, cetak
```
Pustaka: Jetpack Compose, Google ML Kit (scanner dokumen, OCR), PdfBox-Android (gabung/pisah/kunci/watermark/teks), DocumentFile.

## 7. Masukan fitur berbasis cloud
| Kebutuhan | Pilihan | Catatan |
|---|---|---|
| Word/Excel/PPT persis | Gotenberg sendiri (sudah didukung), atau CloudConvert/ConvertAPI | Berbayar/ber-kuota bila API pihak ketiga; perlu kunci API |
| Upscale berbasis AI | Real-ESRGAN lewat Replicate/Hugging Face, atau model TFLite di HP (±17 MB) | Cloud: kirim gambar keluar, ada biaya per gambar. TFLite: offline tapi lambat di HP lama |
| OCR lebih akurat/tulisan tangan/bahasa daerah | Google Cloud Vision atau Document AI | Perlu akun Google Cloud dan kunci API |
| Cadangan | Folder Drive (sudah ada), atau Google Drive API penuh | API penuh butuh OAuth dan sidik jari kunci; kunci tetap v2 memungkinkannya |
| Tanda tangan digital sah | Layanan e-sign (Privy, Peruri, DocuSign) | Berbayar, ada nilai hukum |
Minta saya menambahkan salah satunya bila diperlukan.

## 8. Rilis ke Play Store (opsional)
Buat keystore rilis sendiri (`keytool -genkey -v -keystore rilis.jks -alias kunci -keyalg RSA -keysize 2048 -validity 10000`), simpan sebagai GitHub Secret (jangan commit), ganti nama paket `com.example.pdfscanner`, tambahkan `signingConfigs` rilis, dan bangun `bundleRelease`.

## 9. Mengatasi masalah
| Gejala | Solusi |
|---|---|
| APK gagal terpasang ("App not installed") | Uninstall versi lama dulu (hanya sekali, lihat bagian 2) |
| Actions gagal | Buka langkah merah di log, kirim baris `e:` / `error:` |
| Tombol scan "tidak tersedia" | Perbarui Google Play Services |
| OCR/Kompres lambat | Normal: ±1–3 detik per halaman; dokumen tebal butuh waktu |
| PDF terkunci tidak bisa diolah | Buka kunci dulu |
