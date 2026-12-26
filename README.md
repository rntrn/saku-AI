<div align="center">

<img src="docs/images/logo.png" alt="Logo Saku AI" width="140">

# Saku AI

**AI pintar yang hidup di saku Anda.**
Chat AI di Android yang dirancang untuk berjalan 100% offline.

![Android 12+](https://img.shields.io/badge/Android-12%2B-3FB7EC?logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-2.4-7C6CF2?logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-46C8F0?logo=jetpackcompose&logoColor=white)
![Versi](https://img.shields.io/github/v/release/rntrn/saku-AI?label=versi&color=7C6CF2)

</div>

> [!IMPORTANT]
> Chat, unduhan model, pengaturan, proteksi panas, dan scan HP asli sudah jalan.
> Chat bisa membaca file PDF/Word/teks, menjelaskan sampai 5 foto, bicara dan mendengar
> (termasuk mode suara tanpa sentuh), menyimpan dan mencari percakapan lama, serta
> membagikannya sebagai teks atau PDF. Tampilan bisa gelap atau terang dengan 5 warna aksen.
> Chat dan foto sudah diuji di HP; sebagian fitur lain **belum**. Benchmark pembanding
> (Fase 0) belum dijalankan, lihat [BENCHMARK.md](BENCHMARK.md).
> Perubahan tiap versi ada di [CHANGELOG.md](CHANGELOG.md); APK ada di
> [Releases](https://github.com/rntrn/saku-AI/releases).

## Tampilan

| Sambutan | Kenali HP | Usulan model | Chat |
|:---:|:---:|:---:|:---:|
| <img src="docs/images/sambutan.png" width="200" alt="Layar sambutan"> | <img src="docs/images/kenali-hp.png" width="200" alt="Layar kenali HP"> | <img src="docs/images/usulan-model.png" width="200" alt="Layar usulan model"> | <img src="docs/images/chat.png" width="200" alt="Layar chat"> |

<sub>Dirender dari kode Compose di PC dengan isi contoh, bukan foto dari HP.</sub>

## Gagasan

| | |
|---|---|
| ✈️ **Offline** | Setelah model diunduh, chat tidak butuh sinyal. |
| 🔒 **Privat** | Percakapan disimpan hanya di HP. |
| 📱 **Pas untuk HP Anda** | Satu model serba bisa dipilih dari chip dan RAM. |
| 🧩 **Multi-merek** | Katalog Qwen dan Gemma berupa file data; model baru cukup ditambah satu entri. |

HP acuan pengembangan adalah **Tecno Pova 6 Pro** (Dimensity 6080, RAM 12 GB).

## Alur pemakaian

```mermaid
flowchart LR
    A[Sambutan] --> B[Kenali HP]
    B --> C[Usulan model]
    C -->|unduh dan aktifkan| D[Chat]
    D --> E[Daftar model]
    D --> F[Pengaturan]
```

## Saran model

| RAM | Chip menengah | Chip flagship |
|---|---|---|
| 4 GB | Qwen3.5-0.8B | Qwen3.5-0.8B |
| 6 GB | Qwen3.5-2B | Qwen3.5-2B |
| 8 GB | Qwen3.5-2B | Qwen3.5-4B |
| 12 GB | **Qwen3.5-4B** | Qwen3.5-9B |
| 16 GB+ | Qwen3.5-4B | Qwen3.5-9B |

Semua model memakai kuantisasi Q4. Detailnya ada di [docs/MODELS.md](docs/MODELS.md).

## Mulai cepat

Siapkan JDK 17 dan Android SDK (langkah lengkap di [docs/BUILD.md](docs/BUILD.md)), lalu di PowerShell:

```powershell
git clone --recurse-submodules https://github.com/rntrn/saku-AI.git
```

```powershell
cd saku-AI
```

```powershell
.\build.ps1
```

APK ada di `app\build\outputs\apk\debug\app-debug.apk` (hanya untuk HP ARM 64-bit).

## Bertanya tentang sebuah file

Ketuk ikon dokumen di sebelah tombol Think, lalu pilih filenya.

| Jenis | Didukung |
|---|---|
| PDF | Ya, selama isinya teks (bukan hasil pindaian) |
| Word (.docx) | Ya |
| Teks, Markdown, CSV, JSON, kode | Ya |
| Gambar, PDF hasil pindaian, .doc lama | Belum |

Batas ukuran 20 MB. File yang lebih panjang dari jatah konteks dipotong, dan aplikasi
memberi tahu bahwa hanya bagian awal yang terbaca. Isi file tidak disalin ke mana pun;
yang tersimpan hanya di riwayat chat HP Anda.

## Riwayat chat

Ikon jam di Chat membuka daftar semua percakapan tersimpan, dengan cuplikan pesan
pertama dan waktu terakhir dibalas. Ketuk salah satu untuk membukanya lagi;
"Hapus" membuang percakapan itu permanen dari HP.

Kolom **Cari** di atas daftar mencari kata di semua pertanyaan dan jawaban, bukan hanya judul.
Potongan kalimat yang cocok tampil dengan kata yang disorot. Pilih **Semua / 7 hari / 30 hari**
untuk menyaring menurut waktu.

Teks yang belum terkirim disimpan per chat, jadi tidak hilang saat pindah ke chat lain.

## Aksi cepat

Tombol **Ringkas**, **Terjemahkan**, **Perbaiki tulisan** (dan **Jelaskan foto** bila ada foto)
di atas kolom ketik. Tombol ini hanya mengisi perintah di kolom ketik: teks yang sudah Anda ketik
jadi bahan perintahnya, atau, bila kolom kosong, dokumen/foto yang dilampirkan. Anda tetap yang
menekan kirim.

## Cadangan dan kunci

Menu **⋮** → **Pengaturan & tema** → **Privasi & data**:

- **Cadangkan** menyimpan semua percakapan ke satu file `.json`, di HP atau di Drive lewat
  pemilih file Android. **Pulihkan** membaca file itu di HP baru; hanya chat yang belum ada
  yang ditambahkan, jadi aman dipulihkan dua kali.
- **Kunci aplikasi** meminta sidik jari, wajah, atau kunci layar HP saat Saku AI dibuka, dan
  lagi setelah 30 detik ditinggal. HP harus sudah punya kunci layar.

## Foto

Ikon foto di Chat (muncul bila model punya bagian foto, mis. Gemma 4 E2B atau
Qwen3.5-4B Uncensored) mengambil gambar dari kamera atau galeri, **sampai 5 foto** sekaligus.
Foto dibaca di HP; tidak ada yang diunggah.

## Bagikan chat

Menu **⋮** di Chat → **Bagikan chat sebagai teks** atau **Simpan chat sebagai PDF**.
Keduanya membuka menu bagikan Android (simpan ke Files, kirim ke WhatsApp, dll.). Isi file
lampiran dan "Pemikiran" model tidak ikut.

## Widget

Tahan layar utama → Widget → **Tanya Saku AI**. Satu ketukan membuka Chat dengan keyboard siap.
Widget tidak menjalankan model sendiri, supaya HP tetap ringan.

## Bicara dan dengar

- Tombol mikrofon di Chat mengubah suara jadi teks, memakai pengenal suara bawaan HP.
  Bila HP mendukung pengenalan **tanpa internet**, itu yang dipakai; rekaman tidak pernah
  meninggalkan HP. Kalau tidak, tombol ini menolak sampai Anda menyalakan
  **"Izinkan suara online"** di Pengaturan, karena itu berarti rekaman dikirim ke layanan
  suara bawaan HP (bukan ke Saku AI atau internet di luar HP).
- **"Baca jawaban keras-keras"** di Pengaturan membacakan jawaban model dengan pembaca
  layar bawaan Android; tidak mengunduh suara apa pun.
- **Mode suara tanpa sentuh** (menu ⋮ di Chat): bicara → pesan terkirim sendiri → jawaban
  dibacakan → mikrofon terbuka lagi. Bar Mode suara menunjukkan statusnya dengan warna:
  Mendengarkan, Berpikir, Menjawab, Membacakan. Bila tidak ada suara, mikrofon dibuka lagi
  sampai 2 kali, lalu menunggu Anda mengetuk **Bicara**. Ketuk **Matikan** untuk berhenti.
- Jawaban dan suara baca mengikuti bahasa pertanyaan (Indonesia atau Inggris).

## Mengenali HP

Saku AI membaca kode chip, RAM, dan sisa penyimpanan dari HP, lalu mencocokkannya ke
[daftar chip](app/src/main/assets/chipsets.json).

| Label | Artinya |
|---|---|
| **Terdeteksi** | Chip ada di daftar; angka bandwidth-nya diketahui |
| **Perkiraan** | Chip belum ada di daftar; angkanya ditebak aman dari kecepatan core dan RAM |
| **Manual** | Anda sendiri yang mengisi; koreksi Anda selalu menang |

Setelah satu jawaban cukup panjang selesai, kecepatan nyata HP disimpan dan dipakai
menggantikan perkiraan untuk semua model berikutnya.

## Pengaturan

Menu **⋮** di kanan atas Chat → **Pengaturan & tema**.

| Pilihan | Artinya |
|---|---|
| Tema | Ikuti HP, Ikuti jam (gelap 18.00–06.00), Gelap, atau Terang. |
| Warna aksen | Ungu, Biru, Hijau, Jingga, atau Merah muda. |
| Kunci aplikasi | Sidik jari, wajah, atau kunci layar HP sebelum Saku AI terbuka. |
| Cadangan riwayat | Cadangkan semua chat ke file, atau pulihkan dari file. |
| Baca halaman web | Nyalakan untuk menempelkan tautan atau mencari berita di Chat. |
| Thread CPU | Otomatis memakai core cepat HP. Lebih banyak belum tentu lebih cepat. |
| Panjang konteks | Seberapa banyak percakapan yang diingat. Lebih panjang memakai RAM lebih banyak. |
| Gaya jawaban | Tepat untuk fakta dan kode, Kreatif untuk ide. |
| Batas suhu | Di atas batas, menulis diperlambat; 2 derajat lagi, dijeda sampai HP dingin. |

## Baca halaman web

Menu **⋮** → **Baca halaman web**: tempel tautan artikel atau berita, langsung dibaca dan
dilampirkan ke chat seperti file — tanya apa saja tentangnya, atau pakai aksi cepat **Ringkas**.
Menu **⋮** → **Cari berita**: cari topik lewat Google News, pilih salah satu judul untuk dibaca.

Mati secara baku karena ini satu-satunya bagian chat yang **tidak offline**: setiap kali dipakai,
permintaan dikirim langsung dari HP ke situs itu (dan Google News untuk cari berita), jadi situs
itu tahu HP Anda membukanya. Nyalakan di Pengaturan → **Baca halaman web**.

Halaman yang baru tampil penuh setelah JavaScript berjalan (grafik saham langsung, kebanyakan
toko belanja) tidak terbaca — Saku AI memberi tahu, bukan menebak isinya. Angka apa pun yang
didapat lewat fitur ini sebaiknya tetap dicek ke sumber; ini bukan nasihat investasi.

## Memakai model

- **Belum punya model:** buka aplikasi → Mulai → **Unduh & aktifkan**, atau pilih di layar **Model**.
- **Sudah mengunduh lewat browser:** tekan **Cari di folder Download**. File dipakai di tempatnya, tanpa disalin.
  Ini memerlukan izin Android "akses semua file"; boleh tidak diberikan.
- **Lebih dari satu model:** ketuk nama model di Chat → **Pakai** atau **Hapus**.

Internet hanya dipakai untuk mengunduh model (dari [unsloth](https://huggingface.co/unsloth) di Hugging Face,
diperiksa dengan SHA-256). Chat berjalan offline.

## Peta jalan

- [ ] **Fase 0** — Ukur kecepatan nyata di HP dengan aplikasi yang sudah ada
- [x] **Fase 1** — Kerangka proyek dan layar
- [ ] **Fase 2** — Mesin llama.cpp lewat JNI *(kode selesai dan terbangun, menunggu uji di HP)*
- [ ] **Fase 3** — Chat dengan token mengalir dan riwayat *(kode selesai, menunggu uji di HP)*
- [ ] **Fase 4** — Scan HP asli dan unduh model *(kode selesai, menunggu uji di HP)*
- [ ] **Fase 5** — Pengaturan, mode Think, proteksi panas, ikon *(kode selesai, menunggu uji di HP)*
- [x] **Fase 10** — Jelaskan foto (diuji di HP), sampai 5 foto, jawaban ikut bahasa pertanyaan
- [x] **Fase 11** — Tema gelap/terang + aksen, mode suara, cari riwayat, bagikan chat, widget *(v0.13.0, diuji di HP)*
- [x] **Fase 12** — Aksi cepat, status mode suara, sorot hasil cari, cadangan riwayat, kunci aplikasi *(v0.14.0, diuji di HP)*
- [ ] **Fase 13** — Baca halaman web (tempel tautan, cari berita) *(v0.15.0, menunggu uji di HP)*

Rinciannya di [docs/ROADMAP.md](docs/ROADMAP.md).

## Dokumentasi

| Dokumen | Isi |
|---|---|
| [Arsitektur](docs/ARCHITECTURE.md) | Lapisan, paket, alur data, logika saran model |
| [Panduan build](docs/BUILD.md) | Menyiapkan alat, build, tes, pasang ke HP, masalah umum |
| [Model](docs/MODELS.md) | Katalog, format `models.json` dan `chipsets.json` |
| [Desain UI](docs/UI.md) | Layar, warna, tipografi |
| [Peta jalan](docs/ROADMAP.md) | Fase, kriteria selesai, risiko |
| [Benchmark](docs/BENCHMARK.md) | Hasil ukur di HP (belum ada) |
| [Google Play](docs/PLAY-STORE.md) | Akun developer, varian Play, isi toko, unggah |
| [Kebijakan privasi](docs/PRIVACY.md) | Data yang disimpan dan dikirim |
| [Catatan rilis](CHANGELOG.md) | Isi tiap versi; dipakai sebagai teks rilis GitHub |

## Rilis (satu langkah)

Di PC yang menandatangani rilis sebelumnya (supaya HP bisa update tanpa uninstall):

```powershell
.\scripts\release.ps1
```

Skrip ini: memastikan git bersih → test → build APK → membuat GitHub Release `vX.Y.Z`
dengan APK dan catatan dari [CHANGELOG.md](CHANGELOG.md) → memajukan `main`.
Tidak ada yang dipublikasikan bila satu test pun gagal. Coba tanpa publikasi:
`.\scripts\release.ps1 -DryRun`. Sebelum rilis: naikkan `versionName`/`versionCode` di
`app/build.gradle.kts` dan tulis bagian versinya di CHANGELOG.md.

## Teknologi

Kotlin · Jetpack Compose · Material 3 · Hilt · Coroutines/Flow · kotlinx.serialization · Gradle ·
Room · [llama.cpp](https://github.com/ggml-org/llama.cpp) v1.1.1 (NDK + CMake).
Direncanakan: DataStore, WorkManager, OkHttp.

## Lisensi

Lisensi belum ditentukan.
