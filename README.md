# TernakKu - Aplikasi Pencatatan Ternak dan Jadwal Vaksinasi (Android)

Kotlin + Jetpack Compose (Material 3) + penyimpanan JSON (Gson) + WorkManager.

## Cara menjalankan
1. Buka Android Studio (Koala 2024.1 atau lebih baru), pilih **File > Open**, lalu pilih folder `TernakKu` ini.
2. Tunggu **Gradle Sync** selesai (butuh internet, pertama kali agak lama). Jika diminta, setujui "Update Gradle/AGP".
3. Pastikan JDK 17 (Settings > Build Tools > Gradle > Gradle JDK = jbr-17 / Embedded JDK).
4. Pilih emulator (API 26 ke atas) atau HP Android dengan USB debugging, lalu tekan **Run**.

Daftar akun lewat tombol "Belum punya akun? Daftar". Tidak butuh internet saat aplikasi berjalan (database lokal).

## Fitur
1. Login / Register / Profil
2. Dashboard (total, sehat, sakit, sudah divaksin, jadwal terdekat, peringatan terlambat)
3. CRUD Data Ternak (kode, jenis, ras, kelamin, tanggal lahir, berat, kandang, status)
4. Cari dan filter ternak (jenis, status, kandang)
5. CRUD Data Kandang
6. Jadwal Vaksinasi: per ternak atau per kandang; tab Akan Datang / Hari Ini / Terlambat / Selesai
7. Tombol "Tandai Sudah Divaksin": status ternak menjadi "Sudah Divaksin" + booster otomatis (sesuai interval vaksin)
8. Pengingat notifikasi (WorkManager tiap 6 jam, H-1 / hari-H / terlambat) + tombol "Cek Pengingat Sekarang" di Menu
9. Riwayat Kesehatan per ternak (gejala, diagnosa, obat, tanggal sembuh); status otomatis Sakit/Sehat
10. CRUD Data Vaksin/Obat (nama, fungsi, dosis, interval ulang)
11. Laporan (jumlah per jenis/status, ternak sakit, riwayat vaksinasi)

## Struktur
- `data/` : model data + `JsonStore.kt` (database berbasis file JSON, data awal vaksin & 1 kandang contoh)
- `AppViewModel.kt` : logika aplikasi (login, CRUD, tandai vaksin, riwayat)
- `Notifier.kt` : channel notifikasi, ReminderWorker, TernakApp
- `ui/` : layar-layar Compose
- `MainActivity.kt` : navigasi (bottom bar + NavHost)

## Penyimpanan JSON
Semua data disimpan di file `ternakku_data.json` (penyimpanan internal aplikasi) dan bisa diekspor lewat Menu > Ekspor Data (JSON).

## Tabel (koleksi) data
users, kandang, ternak, vaksin, jadwal_vaksinasi, riwayat_kesehatan
(relasi: kandang 1-N ternak, ternak 1-N jadwal_vaksinasi, ternak 1-N riwayat_kesehatan, vaksin 1-N jadwal_vaksinasi)
