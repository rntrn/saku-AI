# Peta jalan

Dikerjakan berurutan; tiap fase menghasilkan sesuatu yang bisa dijalankan di HP.

| Fase | Pekerjaan | Status |
|---|---|---|
| 0 | Bandingkan dengan PocketPal AI / ChatterUI untuk kecepatan nyata di BENCHMARK.md | **Belum** |
| 1 | Struktur proyek, layar, navigasi | Selesai, diuji di HP |
| 2 | llama.cpp sebagai submodule, `llm_bridge.cpp`, `LlmEngine` | Selesai, diuji di HP |
| 3 | Chat dengan token mengalir, Stop, statistik, riwayat Room | Selesai, diuji di HP |
| 4 | Unduh dari Hugging Face dengan checksum, pilih/hapus model, `DeviceScanner` | Selesai, belum diuji di HP |
| 5 | Pengaturan, mode Think, proteksi panas | Selesai, belum diuji di HP |
| 6 | Scan HP asli (ganti data contoh Tecno) | Selesai, **belum diuji di HP** |
| 7 | Baca file PDF, Word, teks di Chat | Selesai, PDF diuji di PC, **belum diuji di HP** |
| 8 | Bicara (STT) dan baca jawaban (TTS) | Selesai, **belum diuji di HP** |
| 9 | Riwayat chat: daftar, buka lagi, hapus | Selesai, **belum diuji di HP** |
| 9+ | Font desain asli (Plus Jakarta Sans, JetBrains Mono), rendering Markdown di jawaban | Selesai, **belum diuji di HP** |
| 10 | Jelaskan foto (kamera/galeri) dengan Gemma 4 E2B + mmproj, lewat `mtmd` | Selesai, diuji di HP (1 foto) |
| 10+ | Sampai 5 foto sekaligus; chat bergulir sendiri; jawaban ikut bahasa pertanyaan | Selesai, build + test lolos, **belum diuji di HP** |
| 10++ | Qwen3.5-4B Uncensored (HauhauCS) di katalog, dengan bagian foto; rumus LaTeX tampil sebagai teks rapi | Selesai, build + 32 test lolos, rilis v0.12.0, **belum diuji di HP** |
| 11 | Tema gelap/terang (ikut HP/jam) + 5 warna aksen; mode suara tanpa sentuh; cari di riwayat; bagikan chat (teks/PDF); widget "Tanya Saku AI" | Rilis v0.13.0, diuji di HP: OK |
| 12 | Aksi cepat; mode suara dengan status + coba dengar lagi; sorot kata + filter tanggal di riwayat; cadangkan/pulihkan riwayat; kunci aplikasi (biometrik/kunci layar); draf per chat | Rilis v0.14.0, diuji di HP: OK. Ditunda: tema ikut GPS (butuh izin lokasi), color picker bebas (kontras), multi-tab (satu model di RAM), kunci per chat & filter model (butuh migrasi DB) |
| 13 | Modul "Baca web" (opt-in, mati secara baku, ditandai keluar HP): tempel tautan dibaca & dilampirkan seperti file; cari berita lewat Google News lalu dilampirkan; dipakai bersama aksi cepat Ringkas yang sudah ada | Rilis v0.15.0, **belum diuji di HP**. Dibatasi: halaman ber-JavaScript (ticker saham live, situs belanja SPA) tidak terbaca ambil-HTTP-biasa → ditandai, bukan dikarang; scraping belanja + foto, dan saran beli/jual, sengaja tidak dibuat |
| 13+ | Format `*miring*` diperbaiki; aksi cepat jadi carousel satu tombol; pesan "carikan berita X" / "cari X di internet" / "cari di internet" (ambil topik dari pertanyaan sebelumnya) otomatis buka Cari berita; model dilarang mengaku sudah mencari internet atau menyebut info terkini sebagai fakta pasti; file panjang (PDF dkk) dianalisa semua halaman lewat baca bertahap, bukan cuma bagian awal | Kode selesai (v0.15.3), **menunggu build + uji di HP** |

Di luar desain asli (diminta belakangan): baca file, suara, riwayat chat, font desain,
rendering Markdown, jelaskan foto.

## Risiko

| Risiko | Penanganan |
|---|---|
| HP panas, kecepatan turun | Pantau `PowerManager.getThermalHeadroom()`, kurangi thread |
| Android menutup aplikasi karena RAM | Model + konteks ≤ 6 GB, foreground service saat menulis |
| Arsitektur model belum didukung llama.cpp | Kunci versi yang sudah diuji, siapkan model cadangan |
| Membaca prompt panjang lambat | Konteks default 4K, tampilkan progres |
| File model besar | Unduh hanya lewat Wi-Fi, tampilkan ukuran dulu |
| Estimasi kecepatan meleset | Ukur di Fase 0 dan 2, perbarui katalog |
