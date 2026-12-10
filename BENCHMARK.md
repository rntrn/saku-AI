# Benchmark

Fase 0 dari peta jalan: membandingkan kecepatan Saku AI dengan aplikasi offline lain
yang memakai mesin sama (llama.cpp), supaya angka "tok/s" di Chat bisa dipercaya
sebagai ukuran wajar, bukan cuma klaim sendiri.

Ini **belum bisa saya jalankan dari sini** — perlu HP Anda langsung. Langkahnya:

## 1. Pasang pembanding

Pilih salah satu (atau keduanya) dari Play Store:

- **PocketPal AI** (Zeenode Ltd)
- **ChatterUI** (lewat APK di [GitHub](https://github.com/Vali-98/ChatterUI/releases))

## 2. Pakai model yang sama persis

Supaya adil, unduh/pilih model **GGUF yang sama** di kedua aplikasi — paling mudah
pakai salah satu model yang sudah ada di katalog Saku AI (lihat layar "Model" →
jumlah GB dan nama filenya harus identik). Jangan bandingkan ukuran kuantisasi yang
beda (mis. Q4_K_M vs Q5_K_M), karena itu bukan bandingkan mesinnya.

## 3. Catat tiga angka dari tiap aplikasi

| Yang dicatat | Di mana dilihat di Saku AI |
|---|---|
| Kecepatan baca (tok/s) | Statistik "BACA" di Chat, setelah pertanyaan dikirim |
| Kecepatan tulis (tok/s) | Statistik "TULIS", setelah beberapa kalimat jawaban keluar |
| Suhu HP setelah ±2 menit menulis | Statistik "SUHU" |

Pakai pertanyaan yang sama di ketiga aplikasi (contoh di bawah), dan jangan sentuh
HP selagi menulis supaya suhunya wajar.

**Pertanyaan contoh** (cukup panjang agar kecepatan stabil terukur):
> "Jelaskan proses fotosintesis pada tumbuhan secara detail, termasuk reaksi terang
> dan reaksi gelap, dalam sekitar 300 kata."

## 4. Isi tabel ini dan kirim ke saya

| Aplikasi | Model | BACA (tok/s) | TULIS (tok/s) | SUHU setelah 2 menit |
|---|---|---|---|---|
| Saku AI | | | | |
| PocketPal AI | | | | |
| ChatterUI | | | | |

Kirim hasilnya ke chat ini (tabel di atas, atau tangkapan layar ketiga aplikasi),
nanti saya tulis kesimpulannya di sini dan tandai Fase 0 selesai di `docs/ROADMAP.md`.

## Kenapa angkanya bisa beda meski modelnya sama

- **Threads**: di Pengaturan Saku AI, jumlah thread bisa diatur manual; aplikasi lain
  mungkin memilih jumlah yang berbeda secara otomatis. Samakan dulu kalau mau adil.
- **Context size**: konteks lebih besar (mis. 8K vs 4K) sedikit memperlambat
  pembacaan prompt pendek. Cek di Pengaturan.
- **Proteksi panas**: Saku AI sengaja memperlambat diri sendiri saat baterai panas
  (lihat label "diperlambat, HP hangat"). Ini disengaja, bukan bug — catat suhunya
  juga supaya perbandingan adil.
