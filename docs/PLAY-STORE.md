# Google Play: panduan Saku AI

Urutan: **akun → kesiapan → bangun AAB → uji internal → isi toko → uji tertutup → produksi**.
Google Play meminta **AAB** untuk aplikasi baru, bukan APK. APK tetap dipakai untuk rilis GitHub.

## 1. Buat akun developer (sekali untuk semua aplikasi)

Bagian ini harus Anda kerjakan sendiri karena memakai identitas, kartu, dan persetujuan hukum Anda.

**Siapkan:** akun Google, KTP atau paspor, kartu Visa/Mastercard, HP Android, nomor telepon, dan email kontak.

1. Buka <https://play.google.com/console/signup> dan masuk dengan akun Google.
2. Pilih jenis akun:

   | Jenis | Cocok untuk | Konsekuensi |
   |---|---|---|
   | **Pribadi** | Perorangan | Wajib uji tertutup: 12 penguji selama 14 hari berturut-turut |
   | **Organisasi** | Badan usaha dengan nomor D-U-N-S | Tidak wajib uji 12 penguji |

3. Isi **nama developer** (tampil di toko, boleh beda dari nama asli), nama dan alamat sesuai KTP, email, dan telepon.
4. Baca dan setujui perjanjian, lalu bayar **US$25** (sekali seumur akun).
5. Unggah identitas. Pastikan foto terang dan nama persis sama. Verifikasi sekitar 3 hari kerja.
6. Akun pribadi: pasang aplikasi **Play Console** di HP untuk verifikasi perangkat.

> Aktifkan verifikasi 2 langkah di akun Google ini.

## 2. Kesiapan aplikasi

| Hal | Aturan | Status |
|---|---|---|
| Target API | Minimal 36 | Sudah (37) |
| Akses semua file | Hanya untuk aplikasi seperti pengelola file | Sudah: varian `play` tanpa izin ini. Pengguna tetap bisa memilih file `.gguf` sendiri |
| Model "Uncensored" | AI wajib mencegah konten terlarang | Sudah: tidak tampil di varian `play` |
| **Tombol "Laporkan jawaban"** | Aplikasi AI wajib punya cara melaporkan konten buruk tanpa keluar aplikasi | **Belum ada.** Perlu keputusan ke mana laporan dikirim |
| **Kunci unggah** | Bukan kunci debug | **Buat sekali** (langkah 3) |
| **Screenshot asli** | Harus menunjukkan aplikasi yang sekarang | **Belum.** Gambar di `docs/images` dari versi lama |
| Kebijakan privasi | Harus di alamat publik | Draf: [PRIVACY.md](PRIVACY.md). Repo ini publik, jadi tautan GitHub-nya bisa dipakai setelah di-push |

Uji internal bisa dimulai setelah kunci dibuat. Baris tebal lainnya perlu selesai sebelum uji tertutup.

## 3. Bangun AAB

Sekali saja, buat kunci unggah lalu cadangkan folder `keys`:

```powershell
powershell -ExecutionPolicy Bypass -File scripts/create-upload-key.ps1
```

Setiap rilis:

```powershell
powershell -ExecutionPolicy Bypass -File scripts/release-play.ps1
```

Hasil: `dist/saku-ai-v<versi>-play.aab`.

| Berkas | Tugas |
|---|---|
| `app/build.gradle.kts` | Varian `play`, kunci unggah, dan tanda `BuildConfig.PLAY` |
| `app/src/play/AndroidManifest.xml` | Membuang izin akses semua file |
| `CatalogRepository.kt` | Menyembunyikan model Uncensored di varian `play` |
| `ModelParts.kt` | Menyembunyikan kartu "Cari di folder Download" di varian `play` |
| `keys/` | Kunci unggah. **Jangan pernah masuk Git: repo ini publik** |

## 4. Buat aplikasi dan unggah ke uji internal

Uji internal adalah jalur tercepat: tanpa syarat jumlah penguji.

1. Play Console → **Buat aplikasi**. Nama: `Saku AI: Chat AI Offline`, bahasa: Indonesia, jenis: Aplikasi, Gratis.
   Aplikasi yang sudah gratis tidak bisa diubah menjadi berbayar.
2. **Uji dan rilis → Pengujian → Pengujian internal → Buat rilis baru**.
3. Penandatanganan: biarkan **Google membuat kunci** (Play App Signing).
4. Unggah `dist/saku-ai-v<versi>-play.aab`.
5. Isi catatan rilis, lalu **Berikutnya → Simpan dan publikasikan**.
6. Tab **Penguji**: buat daftar email, salin tautan ikut serta, buka di HP Anda, dan pasang dari Play Store.

> Aplikasi dari Play ditandatangani kunci Google, berbeda dari APK GitHub. HP yang memakai APK GitHub
> harus menghapus aplikasi lama dulu. **Data di dalamnya ikut terhapus**, jadi cadangkan lebih dulu.

Di Saku AI, cadangkan lewat **Pengaturan → Privasi & data → Cadangkan**.

## 5. Isi halaman toko

Gambar ada di `docs/play/`. Untuk screenshot:

1. Ambil 4 sampai 6 tangkapan layar di HP: chat, daftar model, foto, mode suara, pengaturan.
2. Simpan di `docs/play/mentah/` dengan nama `1-Judulnya.png`, `2-Judulnya.png`, dan seterusnya.
3. Jalankan `pip install pillow`, lalu `python docs/play/buat_gambar_toko.py`.

| Kolom | Isi |
|---|---|
| Nama (maks. 30) | `Saku AI: Chat AI Offline` |
| Deskripsi singkat (maks. 80) | `Chat AI yang berjalan di HP. Setelah model diunduh, chat tidak perlu internet.` |
| Kategori | Produktivitas |
| Ikon | `icon-512.png` |
| Grafik fitur | `feature-1024x500.png` |

**Deskripsi lengkap:**

```text
Saku AI menjalankan model AI langsung di HP Anda. Unduh model sekali, lalu chat tanpa sinyal.

COCOK UNTUK HP ANDA
- Mengenali chip dan RAM, lalu menyarankan model yang sesuai
- Pilihan model Qwen dan Gemma

YANG BISA DILAKUKAN
- Tanya jawab, meringkas, menerjemahkan, dan memperbaiki tulisan
- Membaca PDF teks, Word, dan file teks
- Menjelaskan foto dengan model yang mendukung
- Bicara dan mendengarkan jawaban

PRIVASI
- Percakapan disimpan di HP
- Kunci aplikasi dengan sidik jari, wajah, atau kunci layar
- Fitur baca halaman web dan suara online memakai internet, dan mati sampai Anda menyalakannya

PERLU DIKETAHUI
- Butuh Android 12 ke atas dan prosesor ARM 64-bit
- Ukuran model sekitar 0,5 sampai 6 GB; sebaiknya unduh lewat Wi-Fi
- Kecepatan bergantung pada HP
- Jawaban AI bisa keliru. Periksa informasi penting.
```

**Konten aplikasi** (jawaban awal; cocokkan dengan perilaku aplikasi saat mengisi):

| Formulir | Jawaban |
|---|---|
| Akses aplikasi | Semua fitur terbuka tanpa login. Beri tahu peninjau: unduh Qwen3.5-0.8B (sekitar 0,5 GB) untuk mencoba chat |
| Iklan | Tidak ada |
| Target usia | 18 tahun ke atas |
| Mikrofon | Input suara, hanya saat pengguna menekan mikrofon atau memakai mode suara |
| Keamanan data | Developer tidak menerima data. Nyatakan bahwa kata kunci berita dan alamat web dikirim ke situs terkait, dan rekaman ke layanan suara HP, hanya bila fiturnya dinyalakan |

## 6. Uji tertutup, lalu produksi

1. **Pengujian tertutup → Buat rilis**, pakai AAB yang sama.
2. Undang minimal 12 orang (undang 15 untuk cadangan). Mereka harus membuka tautan dan tetap ikut 14 hari berturut-turut.
3. Kumpulkan masukan dan catat perbaikan Anda; Google menanyakannya.
4. **Dasbor → Ajukan akses produksi**. Jawab tentang pengujian, aplikasi, dan kesiapan. Peninjauan biasanya sampai 7 hari.
5. Setelah disetujui: **Produksi → Buat rilis → Kirim untuk ditinjau**.

Uji tertutup dan pengajuan ini dijalankan per aplikasi.

## 7. Memperbarui aplikasi

Naikkan `versionCode` dan `versionName` di `app/build.gradle.kts`, jalankan lagi langkah 3, lalu unggah AAB baru.
Play menolak `versionCode` yang sudah pernah dipakai.

## Sumber

- [Daftar akun developer](https://support.google.com/googleplay/android-developer/answer/6112435)
- [Syarat uji untuk akun pribadi](https://support.google.com/googleplay/android-developer/answer/14151465)
- [Target API](https://support.google.com/googleplay/android-developer/answer/11926878)
- [Kebijakan konten AI](https://support.google.com/googleplay/android-developer/answer/13985936)
- [Aturan gambar toko](https://support.google.com/googleplay/android-developer/answer/9866151)
