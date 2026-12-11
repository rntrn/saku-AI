# Desain UI

Tema gelap, bahasa Indonesia. Prinsipnya: selalu tunjukkan apa yang sedang terjadi,
karena di HP kelas menengah jawaban butuh beberapa detik.
Angka SUHU adalah suhu baterai, karena Android tidak memberi aplikasi suhu CPU.

## Layar

| Layar | Isi | Status |
|---|---|---|
| Sambutan | Logo, tiga keunggulan, tombol Mulai | Selesai |
| Kenali HP | Chip, RAM, jatah AI, sisa penyimpanan, kelas AI, isian manual | Scan asli |
| Usulan model | Model saran, pilihan lain, progres unduh | Unduhan simulasi |
| Chat | Statistik, gelembung, Markdown (judul/bold/list), blok kode + Salin, Think, lampiran file, foto (kamera/galeri, hanya untuk model yang bagian fotonya terpasang), mikrofon, baca keras, Kirim/Stop | Tersambung ke mesin |
| Riwayat chat | Daftar percakapan tersimpan, buka lagi atau hapus | Tersambung ke mesin |
| Daftar model | Semua model dan labelnya | Hanya baca |
| Pengaturan | Thread, konteks, temperature, batas suhu | Tersambung ke mesin |
| Uji mesin | Pilih file GGUF, thread, jawaban, kecepatan | Alat pengembangan, tidak ada di desain |

| Daftar model | Pengaturan |
|:---:|:---:|
| <img src="images/model.png" width="220" alt="Daftar model"> | <img src="images/pengaturan.png" width="220" alt="Pengaturan"> |

## Warna

Didefinisikan di `ui/theme/Theme.kt`.

| Nama | Hex | Pakai |
|---|---|---|
| Background | `#0D1126` | Latar |
| Card | `#161B36` | Kartu |
| Tile | `#1F2547` | Kotak di dalam kartu |
| Line | `#2A315C` | Garis tepi |
| Text | `#EEF0FF` | Teks utama |
| Cyan | `#46C8F0` | Kecepatan baca, kelas AI |
| Violet | `#7C6CF2` | Pilihan aktif, pesan pengguna |
| Coral | `#FF8F66` | Tombol Stop |
| Amber | `#FFB547` | Suhu, label Berat |
| Green | `#4ADE9A` | Label Cocok |

Tombol utama memakai gradasi `#3FB7EC → #7C6CF2 → #F0836A`.

## Tipografi

Desain memakai **Plus Jakarta Sans** (teks biasa) dan **JetBrains Mono** (kode, statistik),
diunduh dari [Google Fonts](https://github.com/google/fonts) (lisensi SIL OFL, lihat `licenses/`)
sebagai font variabel di `res/font/`, dibaca lewat `Saku.Sans` dan `Saku.Mono` di `Theme.kt`.
