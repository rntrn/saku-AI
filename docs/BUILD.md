# Panduan build

Panduan ini untuk Windows. Android Studio juga bisa dipakai: buka folder proyek lalu jalankan.

## Yang dibutuhkan

| Komponen | Versi |
|---|---|
| JDK | 17 |
| Android SDK Platform | 37.2 |
| Build Tools | 37.0.0 |
| NDK | r30 (30.0.16248370) |
| CMake | 3.31.6 |
| Gradle | 9.9.3 (lewat wrapper) |

Versi pustaka ada di [`gradle/libs.versions.toml`](../gradle/libs.versions.toml).

## Kode llama.cpp

llama.cpp adalah submodule Git. Bila folder `app/src/main/cpp/llama.cpp` kosong:

```powershell
git submodule update --init --depth 1
```

Build native pertama memakan beberapa menit.

## Menyiapkan alat

`build.ps1` mencari alat di `D:\Android`:

```text
D:\Android\
├── jdk\<folder JDK 17>\
└── sdk\          Android SDK
```

Lokasi lain: setel variabel `SAKUAI_TOOLS`.

Beri tahu Gradle letak SDK lewat file `local.properties` di folder proyek (tidak masuk Git):

```properties
sdk.dir=D\:\Android\sdk
```

## Perintah

Build APK debug:

```powershell
.\build.ps1
```

Unit test:

```powershell
.\build.ps1 testDebugUnitTest
```

## Pasang ke HP

1. Di HP: Setelan → Tentang ponsel → ketuk **Nomor build** 7 kali.
2. Aktifkan **USB debugging** di Opsi pengembang.
3. Sambungkan kabel dan izinkan komputer ini.
4. Jalankan:

```powershell
D:\Android\sdk\platform-tools\adb.exe install -r app\build\outputs\apk\debug\app-debug.apk
```

## Rilis

Satu perintah, dijalankan di PC yang menandatangani rilis sebelumnya (kunci debug berbeda
per PC; APK dari PC lain tidak bisa meng-update aplikasi yang sudah terpasang):

```powershell
.\scripts\release.ps1
```

Urutannya: git harus bersih → `git pull` → test unit → build APK → GitHub Release
`vX.Y.Z` (APK `saku-ai-vX.Y.Z.apk`, teks dari bagian versi itu di `CHANGELOG.md`) →
`main` dimajukan ke branch yang dirilis. Berhenti tanpa publikasi bila ada test gagal,
versi sudah pernah dirilis, atau CHANGELOG belum punya bagian versinya.
`-DryRun` hanya test dan build.

## Masalah umum

| Gejala | Sebab dan solusi |
|---|---|
| `Unable to establish loopback connection` | Java gagal membuat socket di folder temp. `build.ps1` memakai folder temp sendiri. |
| `Plugin ... was not found`, padahal internet jalan | Java tidak mempercayai sertifikat jaringan. `build.ps1` memakai daftar sertifikat Windows. |
| `requires ... compile against version 37.1 or later` | Pasang SDK Platform 37.2. |
| `running scripts is disabled` | Jalankan `powershell -ExecutionPolicy Bypass -File .\build.ps1`. |
