# Catatan rilis

Bagian versi di sini dipakai `scripts/release.ps1` sebagai teks rilis GitHub, jadi setiap
versi baru **wajib** punya bagian `## vX.Y.Z` sebelum dirilis.

## v0.16.0

- **Tema baru "Sakura"**: hitam, gradasi abu-abu, dan pink (gelap maupun terang), termasuk ikon aplikasi, widget, dan layar pembuka. Jadi warna bawaan; warna aksen lain tetap bisa dipilih.
- **Salin pesan** lewat tombol di tiap gelembung chat.
- **Bintangi percakapan** di riwayat, dengan filter Favorit.
- **Terjemahkan foto**: baca teks di foto lalu terjemahkan.
- **Jelaskan langkah** (mode belajar): soal dijawab dengan langkah penyelesaiannya.
- **Bandingkan foto**: muncul saat 2 foto atau lebih dilampirkan.
- **Pengingat dari chat**: ketik "ingatkan aku besok jam 8 soal rapat", muncul sebagai notifikasi. Waktunya perkiraan, butuh izin notifikasi, dan pengingat hilang bila HP dimulai ulang.
- Layar sambutan baru dan nama perusahaan rntrn / PT Ruang Nalar Teknologi.

## v0.15.3

- **File panjang (PDF dkk) dianalisa semua halaman, bukan cuma bagian awal**: sebelumnya file
  yang lebih panjang dari batas sekali baca model cuma bagian awalnya yang dikirim ke model.
  Sekarang file seperti itu dibaca bertahap: dipecah jadi beberapa bagian, tiap bagian diringkas
  sendiri, lalu semua ringkasan digabung jadi satu analisa utuh. Lebih lambat untuk file tebal
  (model jalan berkali-kali, ditandai "Membaca bagian X dari Y…"), tapi mencakup semua halaman.

## v0.15.2

- **Model tidak lagi mengarang "hasil pencarian"**: instruksi sistem sekarang melarang model mengaku sudah mencari atau membuka internet, atau menyebut tanggal/skor/harga/jabatan terkini sebagai fakta pasti (sebelumnya bisa menjawab percaya diri padahal salah/ketinggalan zaman, karena memang tidak pernah benar-benar terhubung ke internet).
- **Cari internet lebih luas, bukan cuma "berita"**: pesan seperti "cari siapa pelatih timnas inggris di internet", "carikan X di google", atau cuma "cari di internet" (topiknya diambil dari pertanyaan sebelumnya di chat yang sama) sekarang langsung membuka Cari berita, bukan dijawab model dari ingatannya sendiri.

## v0.15.1

- **Format jawaban**: `*miring*` (bintang satu) sekarang dirapikan jadi teks miring, bukan tampil apa adanya; `3 * 5` tetap apa adanya karena dikelilingi spasi.
- **Aksi cepat dirombak**: satu tombol kelihatan setiap saat, digeser lewat panah kiri/kanan untuk pilihan lain — bukan baris chip yang makan tempat.
- **Cari berita otomatis**: pesan seperti "carikan berita pajak terkini" atau "cari berita tentang Lionel Messi" langsung membuka Cari berita, bukan dijawab model dari ingatannya sendiri yang mentok di masa lalu. Kalau "Baca halaman web" masih mati, muncul penjelasan singkat cara menyalakannya.
- "Cari berita terkini" ikut jadi salah satu aksi cepat saat "Baca halaman web" menyala.

## v0.15.0

- **Baca halaman web**: tempel tautan artikel, dibaca dan dilampirkan ke chat seperti file (Pengaturan → Baca halaman web, mati secara baku).
- **Cari berita**: cari topik lewat Google News, pilih judul untuk dibaca dan dilampirkan.
- Keduanya memakai aksi cepat **Ringkas** yang sudah ada. Halaman yang perlu JavaScript (grafik saham langsung, toko belanja) ditandai tidak terbaca, bukan ditebak.
- Setiap pemakaian mengirim permintaan langsung dari HP ke situs itu (dan Google News untuk cari berita) — satu-satunya bagian chat yang tidak offline, dan harus dinyalakan sendiri dulu.

## v0.14.0

- **Aksi cepat** di atas kolom ketik: Ringkas, Terjemahkan, Perbaiki tulisan, Jelaskan foto. Mengisi kolom ketik; Anda tetap yang mengirim.
- **Mode suara** lebih jelas: status Mendengarkan / Berpikir / Menjawab / Membacakan dengan warna sendiri, menunggu jeda lebih lama sebelum kalimat dianggap selesai, dan mikrofon dibuka lagi otomatis (2x) bila tidak terdengar apa-apa.
- **Cari riwayat**: potongan kalimat yang cocok ditampilkan dengan kata yang disorot, plus filter Semua / 7 hari / 30 hari.
- **Cadangkan & pulihkan riwayat chat** ke satu file (Pengaturan → Privasi & data). Bisa disimpan ke Drive lewat pemilih file Android. Memulihkan hanya menambah chat yang belum ada.
- **Kunci aplikasi** dengan sidik jari, wajah, atau kunci layar HP; terkunci lagi setelah 30 detik ditinggal. Isi chat tidak tampil di daftar aplikasi terbaru (Android 13+).
- Teks yang belum terkirim tidak hilang saat pindah chat.

## v0.13.0

- **Tema gelap/terang**: Ikuti HP, Ikuti jam (gelap 18.00–06.00), Gelap, atau Terang.
- **5 warna aksen**: Ungu, Biru, Hijau, Jingga, Merah muda (Pengaturan → Tampilan).
- **Mode suara tanpa sentuh** (menu ⋮ di Chat): bicara → terkirim sendiri → jawaban dibacakan → mikrofon terbuka lagi.
- **Cari di riwayat chat**: mencari kata di semua pertanyaan dan jawaban.
- **Bagikan chat** sebagai teks atau PDF.
- **Widget "Tanya Saku AI"** di layar utama: satu ketukan membuka Chat dengan keyboard siap.
- Ikon Pengaturan di Chat pindah ke menu ⋮.

## v0.12.0

- Model **Qwen3.5-4B Uncensored** (HauhauCS) di katalog, lengkap dengan bagian fotonya.
- Rumus LaTeX di jawaban tampil sebagai teks rapi (× ≈ 10¹⁵ a/b), juga saat dibacakan.

## v0.11.0

- Sampai **5 foto** sekaligus dalam satu pertanyaan.
- Chat bergulir sendiri ke pesan terbaru.
- Jawaban dan suara baca mengikuti bahasa pertanyaan (Indonesia/Inggris).

## v0.10.0

- **Jelaskan foto** dari kamera atau galeri dengan Gemma 4 E2B + bagian foto (mmproj).
