# Perbaikan Model Persisten SafeKid

Perubahan ini membuat model Random Forest hasil pelatihan tetap tersedia setelah aplikasi ditutup, proses Android dihentikan, atau perangkat dimulai ulang.

## Perubahan utama

1. Struktur setiap decision tree dapat diubah menjadi snapshot dan dipulihkan kembali.
2. Seluruh Random Forest disimpan sebagai JSON pada internal storage aplikasi.
3. Model dimuat otomatis melalui `SafeKidApplication` ketika aplikasi mulai berjalan.
4. Confidence pada halaman prediksi menggunakan suara pohon untuk kasus yang sedang diprediksi, bukan rata-rata F1-score model.
5. Pemilihan fitur acak pada setiap node ditambahkan agar implementasi lebih sesuai dengan mekanisme Random Forest.

## File baru

- `ModelSnapshot.kt`
- `ModelStorage.kt`
- `SafeKidApplication.kt`

## File yang diperbarui

- `DecisionTree.kt`
- `RandomForest.kt`
- `ModelManager.kt`
- `LatihModelActivity.kt`
- `PrediksiActivity.kt`
- `AndroidManifest.xml`
- `app/build.gradle`

## Lokasi model pada perangkat

Model aktif disimpan di internal storage aplikasi:

`files/models/active_random_forest.json`

File ini tidak dapat diakses aplikasi lain dan tetap tersedia sampai data aplikasi dihapus atau aplikasi di-uninstall.

## Cara pengujian

1. Login sebagai admin.
2. Pilih dataset dan lakukan pelatihan.
3. Pastikan muncul pesan `Model berhasil dilatih dan disimpan permanen`.
4. Tutup aplikasi dari recent apps.
5. Jalankan aplikasi kembali dan login sebagai user.
6. Lakukan prediksi tanpa melatih model lagi.
7. Uji tambahan: lakukan Force Stop dari pengaturan Android, lalu buka aplikasi kembali dan jalankan prediksi.

## Batasan

Persistensi pada versi ini berlaku pada instalasi/perangkat yang sama. Jika admin melatih model pada perangkat A dan user menjalankan aplikasi pada perangkat B, file model belum otomatis berpindah. Distribusi lintas perangkat memerlukan penyimpanan file model di Firebase Storage dan sinkronisasi model aktif.

## Catatan build

Dependency Gson ditambahkan secara eksplisit pada `app/build.gradle` untuk serialisasi model.
