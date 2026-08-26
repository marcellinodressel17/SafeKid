# Sinkronisasi Model Random Forest melalui Cloud Firestore

## Struktur data

```text
model_training/{modelId}
  metadata model, metrik evaluasi, checksum, jumlah chunk, status
  model_chunks/{00000..n}
    index
    byteCount
    payload (Firestore Blob)

app_config/active_model
  modelId
  updatedAt
```

Model diubah menjadi JSON, dikompresi GZIP, lalu dibagi menjadi chunk 600 KiB.
Perangkat user membaca `app_config/active_model`, mengunduh chunk berdasarkan urutan,
memverifikasi SHA-256, memasang model, dan menyimpan salinan lokal di `filesDir`.

## Langkah Firebase Console

1. Buka Firestore Database > Rules.
2. Salin isi `firestore.rules`, lalu Publish.
3. Pastikan dokumen `users/{uid}` milik admin memiliki field `role = "admin"`.
4. Login sebagai admin dan latih model.
5. Setelah upload selesai, Firestore akan membuat:
   - dokumen baru pada `model_training`;
   - subcollection `model_chunks`;
   - dokumen `app_config/active_model`.
6. Pada perangkat user yang berbeda, login dan buka halaman Prediksi.
   Aplikasi akan mengunduh model aktif sebelum tombol prediksi diaktifkan.

## Skenario uji

1. Admin melatih model pada perangkat A.
2. Pastikan status dokumen model menjadi `ready`.
3. Pastikan `app_config/active_model.modelId` sama dengan ID model tersebut.
4. Instal/login aplikasi pada perangkat B.
5. Buka halaman Prediksi dan tunggu pesan model berhasil diunduh.
6. Tutup paksa aplikasi perangkat B, buka kembali, dan lakukan prediksi tanpa unduh ulang.
7. Admin melatih model baru pada perangkat A.
8. Buka halaman Prediksi pada perangkat B; aplikasi harus mengunduh model ID baru.

## Catatan

- Model lokal terakhir tetap dapat digunakan jika internet gagal setelah model pernah diunduh.
- Model aktif baru ditetapkan setelah seluruh chunk berhasil diunggah.
- Dokumen prediksi menyimpan `modelId` agar hasil dapat ditelusuri ke model yang digunakan.
