# Peta jalan

Dikerjakan berurutan; tiap fase menghasilkan sesuatu yang bisa dijalankan di HP.

| Fase | Pekerjaan | Selesai bila | Status |
|---|---|---|---|
| 0 | Pasang PocketPal AI atau ChatterUI, jalankan Qwen3.5-2B dan 4B | Kecepatan nyata tercatat di BENCHMARK.md | Belum |
| 1 | Struktur proyek, layar, navigasi | APK terbangun | Selesai (belum diuji di HP) |
| 2 | llama.cpp sebagai submodule, `llm_bridge.cpp`, implementasi `LlmEngine` | Token tercetak dari model lokal | Kode terbangun, belum diuji di HP |
| 3 | Chat dengan token mengalir, Stop, statistik, riwayat Room | Percakapan tersimpan | Kode terbangun, belum diuji di HP |
| Bicara (STT) dan baca jawaban (TTS) | Kode terbangun, belum diuji di HP |
| Baca file PDF, Word, teks | Kode terbangun, PDF diuji di PC, belum diuji di HP |
| Scan HP asli | Kode terbangun, belum diuji di HP |
| Pengaturan dan proteksi panas | Kode terbangun, belum diuji di HP |
| Unduh, pilih, hapus model | Kode terbangun, belum diuji di HP (DeviceScanner belum dibuat) |
| 4 | `DeviceScanner`, unduh dari Hugging Face dengan checksum | Model terunduh dan aktif | Belum |
| 5 | Pengaturan, mode Think, proteksi panas, font, uji di HP 8 GB | Siap dipakai harian | Belum |

## Risiko

| Risiko | Penanganan |
|---|---|
| HP panas, kecepatan turun | Pantau `PowerManager.getThermalHeadroom()`, kurangi thread |
| Android menutup aplikasi karena RAM | Model + konteks ≤ 6 GB, foreground service saat menulis |
| Arsitektur model belum didukung llama.cpp | Kunci versi yang sudah diuji, siapkan model cadangan |
| Membaca prompt panjang lambat | Konteks default 4K, tampilkan progres |
| File model besar | Unduh hanya lewat Wi-Fi, tampilkan ukuran dulu |
| Estimasi kecepatan meleset | Ukur di Fase 0 dan 2, perbarui katalog |
