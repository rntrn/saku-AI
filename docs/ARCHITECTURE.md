# Arsitektur

## Lapisan

```mermaid
flowchart TD
    UI["UI (Jetpack Compose)"] --> VM["ViewModel (StateFlow)"]
    VM --> DOMAIN["domain: aturan bisnis tanpa Android"]
    VM --> ENGINE["engine: LlmEngine"]
    VM --> DATA["data: katalog, chat, pengaturan"]
    VM --> DEVICE["device: ModelAdvisor"]
    ENGINE -.Fase 2.-> LLAMA["llama.cpp lewat JNI"]
    DATA --> STORAGE["Storage HP"]
    DEVICE -.Fase 4.-> ANDROID["Sistem Android"]
```

Lapisan atas boleh memanggil lapisan bawah, tidak sebaliknya. Hanya `engine/` yang boleh menyentuh C++.

## Struktur folder

```text
app/src/main/
├── assets/            models.json, chipsets.json
├── java/com/ald/sakuai/
│   ├── SakuAiApp.kt   titik awal Hilt
│   ├── MainActivity.kt
│   ├── engine/        LlmEngine (antarmuka)
│   ├── device/        ModelAdvisor
│   ├── data/model/    CatalogRepository
│   ├── data/chat/     (Fase 3)
│   ├── data/settings/ (Fase 5)
│   ├── domain/model/  ModelInfo, ChipInfo, DeviceProfile, Fit
│   ├── domain/usecase/(Fase 3)
│   ├── di/            (modul Hilt, bila diperlukan)
│   └── ui/
│       ├── SakuAiNavHost.kt, SetupViewModel.kt, Format.kt
│       ├── components/  tombol, chip, badge, kerangka layar
│       ├── theme/       warna
│       ├── welcome/  scan/  models/  chat/  settings/
└── res/               ikon, logo, tema
app/src/test/          unit test ModelAdvisor
```

## State

Setiap layar menerima state dan callback; layar tidak memegang logika.

| ViewModel | Dipakai oleh | State |
|---|---|---|
| `SetupViewModel` | Kenali HP, Usulan model, Daftar model, judul Chat | profil HP, saran, progres unduh |
| `ChatViewModel` | Chat | pesan, draf, mode Think, sedang menulis |

`SetupViewModel` hidup selama Activity, sehingga semua layar melihat profil HP yang sama.
Belum ada yang disimpan permanen: menutup aplikasi mengembalikan semuanya ke awal.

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

## Rencana alur satu pesan (Fase 2–3)

```mermaid
sequenceDiagram
    participant S as ChatScreen
    participant V as ChatViewModel
    participant E as LlmEngine
    participant C as llama.cpp
    S->>V: kirim teks
    V->>E: generate(prompt)
    E->>C: panggilan JNI
    loop tiap token
        C-->>E: callback
        E-->>V: Flow of Token
        V-->>S: teks bertambah
    end
```

## Keputusan desain

| Keputusan | Alasan |
|---|---|
| Alur bertahap lalu Chat, bukan 4 tab | Mengikuti desain UI. Daftar model dibuka dari nama model, Pengaturan dari ikon di Chat. |
| Saran dari tabel, aturan 50% RAM / 3 tok/s hanya untuk label | Aturan dan tabel tidak selalu sepakat (contoh: 9B butuh 6,3 GB, di atas 50% dari 12 GB). |
| Ambang "Tidak muat" 65% | Asumsi awal; perlu diuji di HP. |
| Memakai llama.cpp yang sudah ada | Lebih matang daripada menulis engine sendiri. |
