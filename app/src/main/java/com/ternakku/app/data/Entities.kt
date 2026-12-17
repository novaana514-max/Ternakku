package com.ternakku.app.data

// Model data. Semua data disimpan dalam format JSON (lihat JsonStore.kt).

data class User(
    val id: Long = 0,
    val nama: String,
    val email: String,
    val passwordHash: String,
    val noHp: String = ""
)

data class Kandang(
    val id: Long = 0,
    val nama: String,
    val kapasitas: Int,
    val lokasi: String
)

data class Ternak(
    val id: Long = 0,
    val kode: String,
    val jenis: String,
    val ras: String,
    val jenisKelamin: String,
    val tanggalLahir: String, // format yyyy-MM-dd
    val berat: Double,
    val kandangId: Long?,
    val status: String // Sehat / Sakit / Sudah Divaksin / Dijual / Mati
)

data class Vaksin(
    val id: Long = 0,
    val nama: String,
    val fungsi: String,
    val dosis: String,
    val intervalHari: Int // 0 = tidak ada booster
)

data class JadwalVaksinasi(
    val id: Long = 0,
    val ternakId: Long,
    val vaksinId: Long,
    val tanggal: String, // yyyy-MM-dd
    val status: String, // Terjadwal / Selesai
    val catatan: String = ""
)

data class RiwayatKesehatan(
    val id: Long = 0,
    val ternakId: Long,
    val tanggal: String,
    val gejala: String,
    val diagnosa: String,
    val obat: String,
    val tanggalSembuh: String? = null
)

/** Gabungan jadwal + ternak + vaksin untuk ditampilkan di layar. */
data class JadwalDetail(
    val id: Long,
    val ternakId: Long,
    val vaksinId: Long,
    val tanggal: String,
    val status: String,
    val catatan: String,
    val kodeTernak: String,
    val jenisTernak: String,
    val namaVaksin: String,
    val intervalHari: Int
)
