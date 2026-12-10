<div align="center">

<img src="docs/images/logo.png" alt="Logo Saku AI" width="140">

# Saku AI

**AI pintar yang hidup di saku Anda.**
Chat AI di Android yang dirancang untuk berjalan 100% offline.

![Android 12+](https://img.shields.io/badge/Android-12%2B-3FB7EC?logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-2.4-7C6CF2?logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-46C8F0?logo=jetpackcompose&logoColor=white)
![Status](https://img.shields.io/badge/status-Fase%201%3A%20kerangka-FF8F66)

</div>

> [!IMPORTANT]
> **Proyek ini baru di Fase 1.** Tampilan dan alur sudah bisa dicoba, tetapi **mesin AI belum dipasang**.
> Data HP, unduhan model, jawaban chat, dan angka statistik masih contoh.

## Tampilan

| Sambutan | Kenali HP | Usulan model | Chat |
|:---:|:---:|:---:|:---:|
| <img src="docs/images/sambutan.png" width="200" alt="Layar sambutan"> | <img src="docs/images/kenali-hp.png" width="200" alt="Layar kenali HP"> | <img src="docs/images/usulan-model.png" width="200" alt="Layar usulan model"> | <img src="docs/images/chat.png" width="200" alt="Layar chat"> |

<sub>Dirender dari kode Compose di PC, bukan foto dari HP.</sub>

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
git clone https://github.com/rntrn/saku-AI.git
```

```powershell
cd saku-AI
```

```powershell
.\build.ps1
```

APK ada di `app\build\outputs\apk\debug\app-debug.apk`.

## Peta jalan

- [ ] **Fase 0** — Ukur kecepatan nyata di HP dengan aplikasi yang sudah ada
- [x] **Fase 1** — Kerangka proyek dan layar
- [ ] **Fase 2** — Mesin llama.cpp lewat JNI
- [ ] **Fase 3** — Chat dengan token mengalir dan riwayat
- [ ] **Fase 4** — Scan HP asli dan unduh model
- [ ] **Fase 5** — Pengaturan, mode Think, proteksi panas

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

## Teknologi

Kotlin · Jetpack Compose · Material 3 · Hilt · Coroutines/Flow · kotlinx.serialization · Gradle.
Direncanakan: llama.cpp (NDK + CMake), Room, DataStore, WorkManager, OkHttp.

## Lisensi

Lisensi belum ditentukan.
