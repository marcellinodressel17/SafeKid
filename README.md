# SafeKid

Safe Kid adalah aplikasi mobile yang menggunakan algoritma Random Forest untuk memprediksi kecenderungan anak terpapar konten berbahaya di dunia digital. Aplikasi ini membantu orang tua memahami tingkat risiko paparan konten berbahaya sehingga dapat melakukan tindakan pencegahan sejak dini.

## Teknologi
- Kotlin
- Firebase Authentication & Firestore
- MPAndroidChart

## Setup Firebase (Wajib sebelum build)

Repo ini **tidak menyertakan file `google-services.json`** karena berisi API key rahasia project Firebase. Untuk menjalankan project:

1. Minta file `google-services.json` yang asli ke pemilik project (mahasiswa), **atau**
2. Buat project Firebase sendiri di [Firebase Console](https://console.firebase.google.com/), tambahkan aplikasi Android dengan package name `com.marcellino.safekid`, lalu download `google-services.json` dari sana.
3. Letakkan file tersebut di folder `app/google-services.json` (lihat contoh formatnya di `app/google-services.json.example`).

## Build & Run Secara Lokal (Android Studio)

1. Clone repo ini.
2. Letakkan `google-services.json` sesuai instruksi di atas.
3. Buka project di Android Studio.
4. Sync Gradle, lalu jalankan di emulator/perangkat.

## Build via Docker (Tanpa Android Studio)

Cara ini memudahkan dosen pembimbing/penguji untuk build APK tanpa install Android Studio.

### Prasyarat
- Docker & Docker Compose sudah terpasang.
- File `app/google-services.json` sudah diletakkan (lihat bagian Setup Firebase di atas).

### Langkah build

```bash
docker compose up --build
```

Setelah selesai, file APK hasil build akan tersedia di folder `./output/apk/debug/app-debug.apk` pada komputer host.

### Build ulang tanpa cache

```bash
docker compose build --no-cache
docker compose up
```

## Struktur Project

```
SafeKid/
├── app/                     # Source code utama aplikasi
│   ├── google-services.json.example   # Contoh format konfigurasi Firebase
│   └── src/
├── Dockerfile               # Image untuk build APK via CLI
├── docker-compose.yml       # Konfigurasi Docker Compose
├── firestore.rules          # Security rules Firestore
└── firebase.json
```

## Catatan untuk Dosen Pembimbing/Penguji

Jika ingin menjalankan aplikasi secara penuh (termasuk fitur yang memerlukan Firebase), silakan hubungi mahasiswa untuk mendapatkan file `google-services.json` yang valid, karena file ini sengaja tidak disertakan di repository publik demi keamanan.
