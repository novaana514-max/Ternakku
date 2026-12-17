package com.ternakku.app.data

import android.content.Context
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.io.File

/** Seluruh isi "database" dalam satu objek, disimpan sebagai file JSON. */
data class DbData(
    val users: List<User> = emptyList(),
    val kandang: List<Kandang> = emptyList(),
    val ternak: List<Ternak> = emptyList(),
    val vaksin: List<Vaksin> = emptyList(),
    val jadwal: List<JadwalVaksinasi> = emptyList(),
    val riwayat: List<RiwayatKesehatan> = emptyList(),
    val nextId: Long = 1
)

/**
 * Penyimpanan berbasis JSON (library Gson).
 * File: <penyimpanan internal aplikasi>/files/ternakku_data.json
 */
class JsonStore private constructor(ctx: Context) {

    private val file = File(ctx.applicationContext.filesDir, "ternakku_data.json")
    private val gson: Gson = GsonBuilder().setPrettyPrinting().create()
    private val _state = MutableStateFlow(load())
    val state: StateFlow<DbData> = _state

    // ---------- Simpan / muat ----------
    private fun seed(): DbData = DbData(
        kandang = listOf(Kandang(1, "Kandang A", 20, "Belakang rumah")),
        vaksin = listOf(
            Vaksin(2, "Vaksin PMK", "Mencegah Penyakit Mulut dan Kuku", "2 ml", 180),
            Vaksin(3, "Vaksin Antraks", "Mencegah penyakit Antraks", "1 ml", 365),
            Vaksin(4, "Vaksin Brucellosis", "Mencegah keguguran menular pada sapi/kambing", "2 ml", 0),
            Vaksin(5, "Vaksin ND (Tetelo)", "Mencegah Newcastle Disease pada unggas", "0.5 ml", 30)
        ),
        nextId = 6
    )

    private fun load(): DbData {
        val d = try {
            if (file.exists()) gson.fromJson(file.readText(), DbData::class.java) else null
        } catch (e: Exception) {
            null
        }
        return d ?: seed().also { save(it) }
    }

    private fun save(d: DbData) {
        try {
            val tmp = File(file.parentFile, "ternakku_data.json.tmp")
            val json = gson.toJson(d)
            tmp.writeText(json)
            if (!tmp.renameTo(file)) {
                file.writeText(json)
                tmp.delete()
            }
        } catch (e: Exception) {
            // abaikan: data tetap ada di memori
        }
    }

    @Synchronized
    private fun <T> edit(block: (DbData) -> Pair<DbData, T>): T {
        val (baru, hasil) = block(_state.value)
        _state.value = baru
        save(baru)
        return hasil
    }

    /** Ekspor seluruh data (tanpa akun pengguna) dalam format JSON. */
    fun exportJson(): String = gson.toJson(_state.value.copy(users = emptyList(), nextId = 1))

    // ---------- User ----------
    fun insertUser(u: User): User = edit { d ->
        val x = u.copy(id = d.nextId)
        d.copy(users = d.users + x, nextId = d.nextId + 1) to x
    }

    fun findUser(email: String): User? = _state.value.users.find { it.email == email }
    fun getUser(id: Long): User? = _state.value.users.find { it.id == id }

    fun updateUser(u: User) = edit { d ->
        d.copy(users = d.users.map { if (it.id == u.id) u else it }) to Unit
    }

    // ---------- Kandang ----------
    fun saveKandang(k: Kandang) = edit { d ->
        if (k.id == 0L) {
            d.copy(kandang = d.kandang + k.copy(id = d.nextId), nextId = d.nextId + 1) to Unit
        } else {
            d.copy(kandang = d.kandang.map { if (it.id == k.id) k else it }) to Unit
        }
    }

    fun deleteKandang(id: Long) = edit { d ->
        d.copy(
            kandang = d.kandang.filter { it.id != id },
            ternak = d.ternak.map { if (it.kandangId == id) it.copy(kandangId = null) else it }
        ) to Unit
    }

    // ---------- Ternak ----------
    fun findTernakByKode(kode: String): Ternak? = _state.value.ternak.find { it.kode == kode }

    fun saveTernak(t: Ternak) = edit { d ->
        if (t.id == 0L) {
            d.copy(ternak = d.ternak + t.copy(id = d.nextId), nextId = d.nextId + 1) to Unit
        } else {
            d.copy(ternak = d.ternak.map { if (it.id == t.id) t else it }) to Unit
        }
    }

    fun deleteTernak(id: Long) = edit { d ->
        d.copy(
            ternak = d.ternak.filter { it.id != id },
            jadwal = d.jadwal.filter { it.ternakId != id },
            riwayat = d.riwayat.filter { it.ternakId != id }
        ) to Unit
    }

    fun setStatusTernak(id: Long, status: String) = edit { d ->
        d.copy(ternak = d.ternak.map { if (it.id == id) it.copy(status = status) else it }) to Unit
    }

    // ---------- Vaksin ----------
    fun saveVaksin(v: Vaksin) = edit { d ->
        if (v.id == 0L) {
            d.copy(vaksin = d.vaksin + v.copy(id = d.nextId), nextId = d.nextId + 1) to Unit
        } else {
            d.copy(vaksin = d.vaksin.map { if (it.id == v.id) v else it }) to Unit
        }
    }

    fun deleteVaksin(id: Long) = edit { d ->
        d.copy(
            vaksin = d.vaksin.filter { it.id != id },
            jadwal = d.jadwal.filter { it.vaksinId != id }
        ) to Unit
    }

    // ---------- Jadwal vaksinasi ----------
    fun jadwalDetail(d: DbData): List<JadwalDetail> = d.jadwal.mapNotNull { j ->
        val t = d.ternak.find { it.id == j.ternakId } ?: return@mapNotNull null
        val v = d.vaksin.find { it.id == j.vaksinId } ?: return@mapNotNull null
        JadwalDetail(
            j.id, j.ternakId, j.vaksinId, j.tanggal, j.status, j.catatan,
            t.kode, t.jenis, v.nama, v.intervalHari
        )
    }.sortedBy { it.tanggal }

    fun jadwalJatuhTempo(batas: String): List<JadwalDetail> =
        jadwalDetail(_state.value).filter { it.status == "Terjadwal" && it.tanggal <= batas }

    fun insertJadwal(j: JadwalVaksinasi) = edit { d ->
        d.copy(jadwal = d.jadwal + j.copy(id = d.nextId), nextId = d.nextId + 1) to Unit
    }

    fun setStatusJadwal(id: Long, status: String) = edit { d ->
        d.copy(jadwal = d.jadwal.map { if (it.id == id) it.copy(status = status) else it }) to Unit
    }

    fun deleteJadwal(id: Long) = edit { d ->
        d.copy(jadwal = d.jadwal.filter { it.id != id }) to Unit
    }

    // ---------- Riwayat kesehatan ----------
    fun insertRiwayat(r: RiwayatKesehatan) = edit { d ->
        d.copy(riwayat = d.riwayat + r.copy(id = d.nextId), nextId = d.nextId + 1) to Unit
    }

    fun setSembuh(id: Long, tanggal: String) = edit { d ->
        d.copy(riwayat = d.riwayat.map { if (it.id == id) it.copy(tanggalSembuh = tanggal) else it }) to Unit
    }

    fun deleteRiwayat(id: Long) = edit { d ->
        d.copy(riwayat = d.riwayat.filter { it.id != id }) to Unit
    }

    companion object {
        @Volatile
        private var instance: JsonStore? = null

        fun get(context: Context): JsonStore =
            instance ?: synchronized(this) {
                instance ?: JsonStore(context).also { instance = it }
            }
    }
}
