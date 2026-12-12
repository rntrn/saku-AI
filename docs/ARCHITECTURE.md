# Arsitektur

## Lapisan

```mermaid
flowchart TD
    UI["UI (Jetpack Compose)"] --> VM["ViewModel (StateFlow)"]
    VM --> DOMAIN["domain: aturan bisnis tanpa Android"]
    VM --> ENGINE["engine: LlmEngine"]
    VM --> DATA["data: katalog, chat, pengaturan"]
    VM --> DEVICE["device: ModelAdvisor"]
    ENGINE --> LLAMA["llama.cpp lewat JNI"]
    DATA --> STORAGE["Storage HP"]
    DEVICE -.Fase 4.-> ANDROID["Sistem Android"]
```

Lapisan atas boleh memanggil lapisan bawah, tidak sebaliknya. Hanya `engine/` yang boleh menyentuh C++.

## Struktur folder

```text
app/src/main/
├── assets/            models.json, chipsets.json
├── cpp/
│   ├── CMakeLists.txt
│   ├── llm_bridge.cpp  satu-satunya kode C++ milik kita
│   └── llama.cpp/      submodule (v1.1.1), jangan diedit
├── java/com/ald/sakuai/
│   ├── SakuAiApp.kt   titik awal Hilt
│   ├── MainActivity.kt
│   ├── engine/        LlmEngine, LlamaEngine, LlamaNative, Utf8Stream, CpuThreads
│   ├── device/        DeviceScanner, ModelAdvisor, DeviceStats
│   ├── data/model/    CatalogRepository, LocalModels, ModelDownloader
│   ├── data/settings/ SettingsRepository, DeviceOverrides
│   ├── data/          DocumentReader, SpeechInput, Speaker
│   ├── data/chat/     Room: ChatDatabase (migrasi ditambah kolom riwayat), ChatRepository
│   ├── data/settings/ (Fase 5)
│   ├── domain/        ChatStore, ThinkSplitter, Markdown, ModelFiles, Heat, ChipMatch, DocumentText
│   ├── domain/model/  ModelInfo, ChipInfo, DeviceProfile, Fit, ChatMessage
│   ├── domain/usecase/SendMessage
│   ├── di/            EngineModule, DataModule
│   └── ui/
│       ├── SakuAiNavHost.kt, SetupViewModel.kt, Format.kt
│       ├── components/  tombol, chip, badge, kerangka layar
│       ├── theme/       warna
│       ├── welcome/  scan/  models/  chat/  settings/  bench/
└── res/               ikon, logo, tema
app/src/test/          unit test saran model, logika chat, helper mesin
```

## State

Setiap layar menerima state dan callback; layar tidak memegang logika.

| ViewModel | Dipakai oleh | State |
|---|---|---|
| `SetupViewModel` | Kenali HP, Usulan model, Daftar model, judul Chat | profil HP, saran, progres unduh |
| `ChatViewModel` | Chat | pesan, draf, mode Think, jawaban mengalir, statistik |
| `EngineTestViewModel` | Uji mesin | file model, thread, jawaban, hasil ukur |

`SetupViewModel` hidup selama Activity, sehingga semua layar melihat profil HP yang sama.
Yang disimpan permanen: percakapan (Room) dan file model yang dipilih. Profil HP belum disimpan.

## Logika saran model

`device/ModelAdvisor` adalah Kotlin murni sehingga bisa dites di PC.

- **Rekomendasi**: tabel RAM × kelas chip (lihat README).
- **Estimasi kecepatan**: `bandwidth × 0,65 ÷ readGb`. Untuk Pova 6 Pro: 17,1 × 0,65 ÷ 2,6 ≈ 4,3 tok/s.
- **Label**:

| Label | Syarat |
|---|---|
| Tidak muat | kebutuhan RAM > 65% RAM HP |
| Berat | kebutuhan RAM > 50% RAM HP, atau < 3 tok/s |
| Cocok | selain itu |

Chip yang tidak dikenal dianggap kelas menengah dengan bandwidth 17,1 GB/s.

## Mesin AI

```mermaid
sequenceDiagram
    participant V as ViewModel
    participant E as LlamaEngine
    participant B as llm_bridge.cpp
    V->>E: load(file, thread)
    E->>B: nativeLoad
    V->>E: generate(pertanyaan)
    E->>B: nativeStart (membaca prompt)
    loop sampai selesai atau Stop
        E->>B: nativeNext
        B-->>E: byte satu token
        E-->>V: GenerationEvent.Token
    end
    E-->>V: GenerationEvent.Done (statistik)
```

- **Ditarik, bukan callback.** Kotlin meminta token satu per satu, sehingga pembatalan sederhana.
- **Satu thread, satu kunci.** Semua panggilan native berurutan; hanya `stop()` boleh dari thread lain.
- **Byte, bukan String.** Satu karakter bisa terpotong di antara dua token; `Utf8Stream` menyambungnya.
- **Template chat** diambil dari file model (Jinja milik llama.cpp). Teks pengguna tidak pernah dibaca sebagai token khusus.
- **CPU.** llama.cpp dibangun untuk beberapa tingkat ARM dan memilih yang cocok saat dijalankan.
- **Thread** = jumlah core cepat (Pova 6 Pro: 2).
- **Sampling** sementara tetap: top-k 40, top-p 0,9, temperature 0,7, konteks 4096.
  Jawaban Chat maksimal 1024 token, Uji mesin 256.
- **Belum ada:** input gambar atau suara, KleidiAI, foreground service.

## Model di HP

- **Dipakai di tempatnya:** folder aplikasi, dan folder Download bila diizinkan. Tidak ada salinan baru.
- **Salinan ganda** (nama dan ukuran sama) tampil sekali, dengan tombol untuk menghapus sisanya.
- **Tidak diunduh dua kali:** model katalog dikenali dari ukuran byte yang persis.
- **Unduhan** memakai `DownloadManager` Android, satu per satu. File baru bernama `.gguf` setelah SHA-256 cocok.
- **Ganti model:** yang lama dihapus setelah yang baru selesai, bukan sebelumnya.
- **RAM:** model lebih besar dari 65% RAM ditolak sebelum dimuat, karena Android akan mematikan aplikasi.

## Riwayat chat

- Setiap percakapan punya `chatId`; pesan-pesannya tetap di tabel `messages` yang sama,
  dibedakan lewat kolom itu.
- `ChatDao.summaries()` mengelompokkan per `chatId` dan mengambil pesan pertama sebagai
  cuplikan, jadi daftar riwayat tidak perlu memuat seluruh isi percakapan.
- `ChatViewModel` dipindah ke tingkat `SakuAiNavHost` (sama seperti `ModelsViewModel`),
  supaya layar riwayat bisa memerintahkan percakapan yang sama untuk berpindah `chatId`
  tanpa kehilangan status sedang menulis bila ada.
- Pencarian: `ChatDao.messagesMatching` mencari teks pertanyaan dan jawaban dengan `LIKE`
  (`%` dan `_` di kata kunci di-escape oleh `likePattern`); `ChatStore.searchChats` mengembalikan
  pesan cocok pertama per chat, dan `snippetAround` memotongnya di sekitar kata yang disorot.
  Filter tanggal (`HistoryRange`) memakai `updatedAt` di daftar, tanpa query baru. Skema database
  tidak berubah, jadi tidak ada migrasi. Folder/tag, kunci per chat, dan filter per model sengaja
  ditunda karena butuh migrasi.
- Cadangan: `ChatBackup` menulis semua baris `messages` sebagai JSON (`BackupFile`, format
  `saku-ai-backup` versi 1) ke file yang dipilih lewat Storage Access Framework, jadi tidak perlu
  izin penyimpanan atau login Drive. Memulihkan memakai `planRestore`: chat yang pesan pertamanya
  (waktu, pengirim, teks) sudah ada dilewati; sisanya mendapat `chatId` baru di atas chat yang ada
  dan di atas chat kosong yang sedang terbuka, lalu dimasukkan dalam satu transaksi.
- Draf: `ChatViewModel` menyimpan teks belum terkirim per `chatId` (hanya di memori).
- Bagikan: `ChatExporter` membuat teks (`transcriptText`) atau PDF A4 (`PdfDocument`,
  di `cache/exports/`, lewat FileProvider) lalu membuka share sheet Android. Isi file
  lampiran dan "Pemikiran" tidak ikut; rumus sudah dirapikan `plainMath`.

## Tema dan warna

- `Saku.palette` adalah snapshot state; `Saku.Background`, `Saku.Violet` dan lainnya
  membacanya, jadi semua layar ikut berganti tanpa mengubah tiap pemakaian warna.
  `Saku.Violet` kini berarti "warna aksen".
- `Settings.theme`: Ikuti HP, Ikuti jam (gelap 18.00–06.00, dicek tiap menit), Gelap, Terang.
  `Settings.accent`: Ungu, Biru, Hijau, Jingga, Merah muda. "Kembalikan ke saran otomatis"
  tidak mengubah keduanya.
- `MainActivity` memasang palet sebelum frame pertama (tidak berkedip gelap) dan
  mengganti warna ikon status bar sesuai gelap/terang.
- Tema ikut lokasi (GPS) dan pemilih warna bebas sengaja tidak dibuat: yang pertama butuh izin
  lokasi, yang kedua bisa menghasilkan warna yang tidak terbaca di salah satu tema.

## Baca halaman web

- `WebReader` (data, `@Singleton`) adalah satu-satunya tempat chat memanggil internet selain
  unduh model. Hanya `https://`; HTTP dengan batas ukuran (8 MB) dan timeout 12 detik, bukan
  dengan OkHttp baru supaya dependensi tetap kecil.
- Ekstraksi teks (`WebArticle.kt`, pakai Jsoup) dan parsing RSS (`NewsFeed.kt`, pakai
  `javax.xml.parsers` bawaan JDK, bisa dites tanpa Robolectric) adalah fungsi murni; `WebReader`
  cuma mengambil byte-nya lalu memanggil keduanya.
- Halaman dirapikan lewat `fitArticle` yang memakai `fitDocument` yang sama dengan file biasa:
  hasilnya `Document`, jadi langsung lewat jalur lampiran yang sudah ada (`ChatState.document`,
  budget konteks, aksi cepat Ringkas) tanpa kode baru di `SendMessage`.
- Halaman tanpa teks nyata (butuh JavaScript, seperti grafik saham langsung atau kebanyakan toko
  belanja) melempar pesan yang jelas, bukan mengembalikan teks kosong yang membuat model mengarang.
- Cari berita memakai RSS pencarian Google News (`googleNewsSearchUrl`), bukan menebak HTML hasil
  pencarian: tidak butuh API key, dan tidak mudah diblokir seperti scraping halaman pencarian.
- `Settings.webBrowsing` mati secara baku (sama seperti `onlineSpeech`): ini satu-satunya bagian
  chat yang tidak offline, jadi harus dinyalakan sendiri. Scraping toko belanja (SPA, anti-bot,
  sering melanggar ToS) dan nasihat beli/jual saham sengaja tidak dibuat.
- **Cari otomatis saat diminta**: `newsSearchTopic` (`NewsFeed.kt`, fungsi murni) mengenali pesan
  yang sebenarnya perintah cari, bukan pertanyaan — "cari berita X", "cari X di internet/google",
  atau perintah kosong "cari di internet" yang topiknya diambil dari pertanyaan sebelumnya di chat
  yang sama. `ChatViewModel.onRunButton` mencegat pesan seperti itu sebelum sampai ke model: kalau
  "Baca halaman web" menyala, dialog Cari berita langsung terbuka dan mencari; kalau mati, muncul
  pesan yang menjelaskan cara menyalakannya. Ini menutup celah model mengarang jawaban seolah baru
  mencari, padahal ia tidak pernah benar-benar terhubung ke internet.

## Kunci aplikasi

- `Settings.appLock`; memakai `android.hardware.biometrics.BiometricPrompt` bawaan
  (`BIOMETRIC_WEAK or DEVICE_CREDENTIAL`, API 30+), jadi tanpa library baru dan tanpa PIN
  milik Saku AI sendiri. Menyalakannya mewajibkan HP punya kunci layar dan satu kali buka kunci.
- `LockScreen` menutupi aplikasi sebagai lapisan di atas `SakuAiNavHost`, bukan menggantikannya:
  navigasi, jawaban yang sedang ditulis, dan hasil pemilih file/kamera tidak hilang.
- Terkunci saat aplikasi dibuka dan setelah 30 detik tidak terlihat (`AppLock.GRACE_MILLIS`);
  rotasi dan layar PIN dari prompt itu sendiri tidak dihitung. Ketukan widget saat terkunci
  ditahan sampai terbuka, supaya keyboard tidak muncul di atas layar kunci.
- Bila kunci layar HP dihapus setelah fitur ini menyala, aplikasi terbuka tanpa prompt
  (tidak ada yang bisa diminta), daripada terkunci selamanya.

## Mode suara dan widget

- Mode suara (menu ⋮ di Chat): mikrofon terbuka → kalimat final langsung dikirim →
  jawaban dibacakan → mikrofon terbuka lagi. Layar tetap menyala selama mode ini aktif.
  Bila tidak ada suara terdengar, mikrofon dibuka lagi sampai 2 kali (`SILENT_RETRIES`), lalu
  menunggu tombol **Bicara**. Di mode ini pengenal suara diminta menunggu jeda 2 detik sebelum
  kalimat dianggap selesai (sebagian HP mengabaikan permintaan ini; VAD sendiri belum dibuat).
- Status di bar (`VoicePhase`): Mendengarkan, Berpikir (sebelum kata pertama jawaban),
  Menjawab, Membacakan, Siap, masing-masing dengan warna dan titik berdenyut.
- Aksi cepat (`QuickAction`) hanya mengisi kolom ketik; mengetuk aksi lain mengganti perintah
  sebelumnya (`stripInstruction`), bukan menumpuknya.
- Widget `QuickAskWidget` hanya membuka Chat dengan keyboard siap (`ACTION_QUICK_ASK`).
  Widget tidak menjalankan model sendiri: memuat model 2–3 GB di latar belakang sering
  dimatikan Android dan membuat HP berat.

## Markdown jawaban

- `domain/Markdown.kt` memecah jawaban jadi `Segment.Text`/`Segment.Code` di batas ```` ``` ````.
- `ChatScreen.kt` punya `MarkdownBlock` yang merender tiap `Segment.Text`: baris `#`/`##`/`###`
  jadi judul, `- `/`* ` jadi bullet, sisanya digabung jadi satu paragraf.
- `parseInline` menangani gaya di dalam baris (`**bold**`, `` `kode` ``) lewat `buildAnnotatedString`,
  dipakai di semua jenis baris (judul, bullet, paragraf) supaya konsisten.

## Jelaskan foto

- Model dengan `"image"` di `abilities` dan field `mmproj*` di `models.json` punya "bagian foto"
  (vision encoder). Nama lokalnya diberi awalan nama model (`gemma-4-E2B-it-mmproj-F16.gguf`)
  supaya tidak bertabrakan dengan `mmproj-F16.gguf` milik model lain di folder yang sama.
- `ModelDownloader` menyimpan `stage` (`main`/`mmproj`): setelah model utama selesai dan lolos
  checksum, `ModelsViewModel` langsung mengunduh bagian fotonya dengan mekanisme yang sama.
  Model yang sudah ada sebelum fitur ini mendapat tombol "Unduh bagian foto" di layar Model.
- Model dengan bagian foto saat ini: Gemma 4 E2B (projector `gemma4v`) dan Qwen3.5-4B Uncensored
  dari HauhauCS (projector `qwen3vl_merger`, dicek dari header GGUF-nya). Keduanya didukung `mtmd`
  di submodule. Rekomendasi utama tetap memakai ID tetap di `ModelAdvisor`, jadi model uncensored
  hanya muncul di daftar "lainnya", tidak pernah disarankan otomatis.
- `PhotoReader` mengubah foto apa pun (JPEG/HEIC/WebP) menjadi JPEG sisi maks 1024 px, karena
  llama.cpp hanya membaca JPEG/PNG dan foto penuh hanya membuang RAM.
- Native: `LLAMA_BUILD_MTMD` membangun library `mtmd` dari submodule tanpa mengeditnya.
  `nativeLoadVision` memuat mmproj setelah model; `nativeDescribeImage` membuat prompt satu giliran
  (penanda media + pertanyaan), memecahnya dengan `mtmd_tokenize_from_parts` (teks dari template
  tetap boleh berisi token khusus, teks pengguna tidak), lalu `mtmd_helper_eval_chunks`. Setelah itu
  `nativeNext` menulis jawaban persis seperti chat teks.
- Sampai 5 foto per pesan (`SendMessage.MAX_PHOTOS`): satu penanda media per foto, berurutan.
  Sebelum dibaca, `nativeDescribeImage` mengecek posisi token semua foto masih muat di konteks
  (dikurangi ruang jawaban); kalau tidak, kembali `-2` dengan pesan jelas, bukan gagal di tengah.
  Foto dibaca bergantian, jadi RAM puncak hampir sama dengan satu foto; yang bertambah waktunya.
- Batasan sengaja: jawaban foto **tidak** memakai riwayat chat, dan foto tidak disimpan. Pertanyaan
  lanjutan berikutnya hanya melihat teks tanya-jawab sebelumnya, bukan fotonya.
- Gagal memuat mmproj hanya mematikan fitur foto; chat teks tetap jalan.

## Bicara dan dengar

- `SpeechInput` memakai `SpeechRecognizer.createOnDeviceSpeechRecognizer` bila tersedia
  (Android 13+, dan HP-nya sendiri harus mendukungnya), sehingga suara tidak pernah
  meninggalkan HP. Jatuh ke pengenal online hanya bila pengguna menyalakannya sendiri
  di Pengaturan; aplikasi tidak pernah memilih ini secara diam-diam.
- `Speaker` membungkus `TextToSpeech` Android; dipanggil hanya saat jawaban selesai dan
  "Baca jawaban keras-keras" aktif.
- Keduanya memakai suara/pengenal yang sudah ada di HP; tidak ada model suara yang diunduh.
- Bahasa jawaban mengikuti bahasa pertanyaan: `apply_template` di `llm_bridge.cpp` menambahkan
  instruksi sistem itu saat prompt dibuat (tidak disimpan di riwayat, jadi tidak ikut terbuang saat
  riwayat dipangkas; template yang menolak pesan sistem dijalankan tanpa instruksi itu).
  `Speaker` memilih suara Indonesia/Inggris dari kata-kata umum di jawaban.
- Instruksi sistem yang sama meminta rumus ditulis sebagai teks biasa. LaTeX yang tetap muncul
  (`$…$`, `$$…$$`, `\(…\)`, `\[…\]`) diubah `plainMath` (`domain/PlainMath.kt`) sebelum tampil
  dan dibaca: `\times` → ×, `10^{15}` → 10¹⁵, `\frac{a}{b}` → a/b. `$5 dan $10` tetap uang.
- Instruksi sistem yang sama juga melarang model mengaku sudah mencari/membuka internet, atau
  menyebut tanggal/skor/harga/jabatan terkini sebagai fakta pasti — modelnya memang tidak pernah
  terhubung ke internet, jadi kalau dibiarkan ia mengarang jawaban seolah baru mencari (lihat
  "Cari otomatis saat diminta" di bawah untuk jalur yang benar-benar mencari).

## Membaca file

- Teks diambil di `DocumentReader`: PDFBox untuk PDF (semua halaman, bukan cuma yang pertama),
  zip + XML untuk .docx, apa adanya untuk teks.
- Penyusunan prompt ada di `domain/DocumentText.kt`, jadi bisa diuji tanpa HP.
- Isi file disimpan di kolom `attachment` pada tabel pesan, terpisah dari apa yang diketik pengguna,
  sehingga gelembung chat tetap pendek tetapi model masih melihat dokumennya pada pertanyaan lanjutan.
- Jatah ≈ 3,3 karakter per token, menyisakan ruang untuk jawaban.
- Batas 20 MB, karena file raksasa menghabiskan memori jauh sebelum model sempat membacanya.
- **File yang lebih panjang dari jatah itu tidak dipotong lagi** (`fitDocument` menyimpan teks
  penuh, cuma menandai `truncated` kalau tidak muat sekali baca) — `ChatViewModel.onRunButton`
  melihat tanda itu dan membacanya bertahap lewat `digestLongDocument`: `chunkText`
  (`DocumentText.kt`, fungsi murni) memecah teks jadi beberapa bagian yang muat, tiap bagian
  diringkas sendiri lewat satu panggilan model berdiri sendiri (`runTurn`, tanpa riwayat chat —
  supaya konteksnya tidak ikut membengkak tiap bagian), lalu semua ringkasan digabung jadi satu
  rangkuman yang muat dan dipakai sebagai "isi file" untuk pertanyaan yang sebenarnya. Pertanyaan
  lanjutan di chat yang sama melihat rangkuman gabungan ini (bukan potongan awal mentah), jadi
  tetap mencakup seluruh file. Konsekuensinya: lebih lambat, karena model jalan berkali-kali
  (ditampilkan sebagai "Membaca bagian X dari Y…"); perlindungan panas (lihat "Panas dan
  pengaturan") tetap berlaku di tiap bagian, karena ini bisa makan waktu beberapa menit untuk
  file tebal.

## Mengenali HP

- `Build.SOC_MODEL` memberi kode chip ("MT6835"), bukan nama pasaran; `chipsets.json` menyimpan
  kodenya agar cocok. Pencocokan ada di `domain/ChipMatch.kt` supaya bisa diuji tanpa HP.
- Chip tak dikenal: kelas ditebak dari frekuensi core tercepat dan RAM. Tebakannya sengaja rendah,
  agar aplikasi menyarankan model yang terlalu kecil, bukan yang terlalu lambat.
- Koreksi manual disimpan dan selalu menang atas hasil deteksi.
- RAM dibulatkan ke angka yang diiklankan, karena Android melaporkan sedikit lebih kecil.
- Setelah jawaban ≥ 24 token, kecepatan nyata disimpan sebagai "GB bobot per detik" dan dipakai
  `ModelAdvisor` menggantikan perkiraan bandwidth.

## Panas dan pengaturan

- Suhu diperiksa tiap 5 detik **saat menulis**, dari suhu baterai dan status termal Android.
- Di atas batas: thread dipotong setengah. 2 derajat lebih panas: menulis dijeda, lalu lanjut sendiri.
- Tombol Stop tetap bekerja selama jeda.
- Suhu CPU tidak tersedia untuk aplikasi Android, jadi dipakai suhu baterai. HP yang tidak melaporkannya
  hanya mengandalkan status termal Android.
- Mengubah thread atau panjang konteks berarti model dimuat ulang; temperature tidak.
- Pengaturan disimpan di SharedPreferences, bukan DataStore seperti rencana awal: satu file kecil,
  tanpa dependensi tambahan.

## Alur satu pesan chat

1. `ChatViewModel` memuat file model bila belum termuat.
2. `SendMessage` menyimpan pertanyaan, lalu mengirim riwayat percakapan ke `LlmEngine`.
3. Bila riwayat tidak muat di konteks, pesan paling lama tidak ikut dikirim.
4. `ThinkSplitter` memisahkan pemikiran model dari jawaban; pemikiran tidak dikirim kembali ke model.
5. Jawaban disimpan saat selesai, saat Stop, atau bila layar ditutup di tengah jalan.

Aplikasi menampilkan percakapan terbaru. Percakapan lama tetap tersimpan, tetapi **daftar riwayat belum ada**
karena belum didesain. Teks jawaban hanya mengenali blok kode; huruf tebal dan daftar tampil apa adanya.

## Keputusan desain

| Keputusan | Alasan |
|---|---|
| Alur bertahap lalu Chat, bukan 4 tab | Mengikuti desain UI. Daftar model dibuka dari nama model, Pengaturan dari ikon di Chat. |
| Saran dari tabel, aturan 50% RAM / 3 tok/s hanya untuk label | Aturan dan tabel tidak selalu sepakat (contoh: 9B butuh 6,3 GB, di atas 50% dari 12 GB). |
| Ambang "Tidak muat" 65% | Asumsi awal; perlu diuji di HP. |
| Memakai llama.cpp yang sudah ada | Lebih matang daripada menulis engine sendiri. |

## Font

- `res/font/plus_jakarta_sans.ttf` dan `res/font/jetbrains_mono.ttf` adalah font variabel
  (satu file mencakup semua ketebalan), diambil apa adanya dari repo resmi Google Fonts.
- `Theme.kt` membaca tiap ketebalan lewat `FontVariation.Settings`, jadi tidak perlu
  file terpisah per Regular/SemiBold/Bold/ExtraBold.
- `SakuTheme` menaruh `Saku.Sans` sebagai `LocalTextStyle` default, jadi `Text()` di mana pun
  memakainya tanpa perlu diset satu-satu; blok kode dan statistik memakai `Saku.Mono` secara eksplisit.
