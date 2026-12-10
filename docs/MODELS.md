# Model

Semua angka di bawah adalah **estimasi** dari desain teknis, belum diukur.

| Model | Merek | Gambar | Suara | File Q4 | RAM + konteks 4K | tok/s di Pova 6 Pro | Peran |
|---|---|:---:|:---:|---|---|---|---|
| Qwen3.5-0.8B | Alibaba | ✓ | – | ±0,6 GB | ±1 GB | ±15–20 | Hemat baterai |
| Qwen3.5-2B | Alibaba | ✓ | – | ±1,3 GB | ±2 GB | ±7–9 | Mode cepat |
| **Qwen3.5-4B** | Alibaba | ✓ | – | ±2,6 GB | ±3,3 GB | ±3,5–4,5 | Default |
| Qwen3.5-9B | Alibaba | ✓ | – | ±5,5 GB | ±6,3 GB | ±1,5–2 | Maksimal, lambat |
| Gemma 4 E2B | Google | ✓ | ✓ | belum dicek | belum dicek | ±6–8 | Suara dan cepat |
| Gemma 4 E4B | Google | ✓ | ✓ | belum dicek | belum dicek | ±3–4 | Input suara |

llama.cpp v1.1.1 yang dipakai sudah berisi arsitektur `qwen35` dan `gemma4`.

Qwen4-35B-A3B tidak didukung di HP acuan dan belum ada di katalog.

## `models.json`

Lokasi: `app/src/main/assets/models.json`. Urutan entri menentukan urutan tampil.

| Field | Wajib | Arti |
|---|:---:|---|
| `id` | ✓ | Pengenal unik |
| `name`, `vendor`, `family` | ✓ | Nama tampil, merek, keluarga |
| `readGb` | ✓ | Perkiraan bobot yang dibaca per token; dasar estimasi kecepatan |
| `abilities` | ✓ | `text`, `code`, `image`, `audio` |
| `chatTemplate` | ✓ | Template prompt (`qwen`, `gemma`) |
| `sizeGb`, `ramGb` | | Ukuran file dan kebutuhan RAM |
| `file`, `url`, `sha256` | | Diisi sebelum fitur unduh (Fase 4) |

```json
{ "id": "qwen3.5-4b-q4", "name": "Qwen3.5-4B", "vendor": "Alibaba", "family": "qwen",
  "sizeGb": 2.6, "ramGb": 3.3, "readGb": 2.6,
  "abilities": ["text", "code", "image"], "chatTemplate": "qwen" }
```

Saran otomatis memakai `id` Qwen yang tertulis di `ModelAdvisor`; mengganti `id` itu perlu mengubah kode.

## `chipsets.json`

Berisi `name`, `brand`, `chipClass` (`MID` atau `FLAGSHIP`), dan `bandwidthGbs`.
Hanya angka Dimensity 6080 yang berasal dari desain teknis; sisanya perkiraan dan perlu dicek.
