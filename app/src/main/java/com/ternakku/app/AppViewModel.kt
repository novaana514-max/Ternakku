package com.ternakku.app

import android.app.Application
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.ternakku.app.data.DbData
import com.ternakku.app.data.JadwalDetail
import com.ternakku.app.data.JadwalVaksinasi
import com.ternakku.app.data.JsonStore
import com.ternakku.app.data.Kandang
import com.ternakku.app.data.RiwayatKesehatan
import com.ternakku.app.data.Ternak
import com.ternakku.app.data.User
import com.ternakku.app.data.Vaksin
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.security.MessageDigest

class AppViewModel(private val app: Application) : AndroidViewModel(app) {

    private val store = JsonStore.get(app)
    private val prefs = app.getSharedPreferences("ternakku", Context.MODE_PRIVATE)

    var currentUser by mutableStateOf<User?>(null)
        private set
    var authChecked by mutableStateOf(false)
        private set

    private fun <T> derived(f: (DbData) -> T): StateFlow<T> =
        store.state.map(f).stateIn(viewModelScope, SharingStarted.Eagerly, f(store.state.value))

    val kandang = derived { d -> d.kandang.sortedBy { it.nama } }
    val ternak = derived { d -> d.ternak.sortedBy { it.kode } }
    val vaksin = derived { d -> d.vaksin.sortedBy { it.nama } }
    val jadwal = derived { d -> store.jadwalDetail(d) }
    val riwayat = derived { d -> d.riwayat.sortedWith(compareByDescending<RiwayatKesehatan> { it.tanggal }.thenByDescending { it.id }) }

    init {
        val id = prefs.getLong("uid", -1L)
        if (id > 0) currentUser = store.getUser(id)
        authChecked = true
    }

    private fun hash(s: String): String =
        MessageDigest.getInstance("SHA-256").digest(s.toByteArray())
            .joinToString("") { "%02x".format(it) }

    // ---------------- Autentikasi ----------------
    fun login(email: String, pass: String, onError: (String) -> Unit) {
        val u = store.findUser(email.trim().lowercase())
        if (u == null || u.passwordHash != hash(pass)) {
            onError("Email atau password salah")
        } else {
            currentUser = u
            prefs.edit().putLong("uid", u.id).apply()
        }
    }

    fun register(nama: String, email: String, pass: String, onError: (String) -> Unit) {
        val e = email.trim().lowercase()
        when {
            nama.isBlank() -> onError("Nama wajib diisi")
            !e.contains("@") -> onError("Format email tidak valid")
            pass.length < 6 -> onError("Password minimal 6 karakter")
            store.findUser(e) != null -> onError("Email sudah terdaftar")
            else -> {
                val u = store.insertUser(User(nama = nama.trim(), email = e, passwordHash = hash(pass)))
                currentUser = u
                prefs.edit().putLong("uid", u.id).apply()
            }
        }
    }

    fun logout() {
        currentUser = null
        prefs.edit().remove("uid").apply()
    }

    fun updateProfil(nama: String, noHp: String) {
        val u = currentUser ?: return
        val baru = u.copy(nama = nama.trim(), noHp = noHp.trim())
        store.updateUser(baru)
        currentUser = baru
    }

    // ---------------- Kandang ----------------
    fun simpanKandang(k: Kandang) = store.saveKandang(k)

    fun hapusKandang(k: Kandang) = store.deleteKandang(k.id)

    // ---------------- Ternak ----------------
    fun simpanTernak(t: Ternak, onDone: (String?) -> Unit) {
        val dup = store.findTernakByKode(t.kode)
        if (dup != null && dup.id != t.id) {
            onDone("Kode ternak sudah dipakai")
            return
        }
        store.saveTernak(t)
        onDone(null)
    }

    fun hapusTernak(t: Ternak) = store.deleteTernak(t.id)

    fun ubahStatus(id: Long, status: String) = store.setStatusTernak(id, status)

    // ---------------- Vaksin ----------------
    fun simpanVaksin(v: Vaksin) = store.saveVaksin(v)

    fun hapusVaksin(v: Vaksin) = store.deleteVaksin(v.id)

    // ---------------- Jadwal vaksinasi ----------------
    fun tambahJadwal(ternakIds: List<Long>, vaksinId: Long, tanggal: String, catatan: String) {
        ternakIds.forEach {
            store.insertJadwal(
                JadwalVaksinasi(
                    ternakId = it,
                    vaksinId = vaksinId,
                    tanggal = tanggal,
                    status = "Terjadwal",
                    catatan = catatan
                )
            )
        }
    }

    /** Tombol "Tandai Sudah Divaksin": status ternak berubah dan booster dijadwalkan otomatis. */
    fun tandaiSelesai(j: JadwalDetail) {
        store.setStatusJadwal(j.id, "Selesai")
        store.setStatusTernak(j.ternakId, "Sudah Divaksin")
        if (j.intervalHari > 0) {
            store.insertJadwal(
                JadwalVaksinasi(
                    ternakId = j.ternakId,
                    vaksinId = j.vaksinId,
                    tanggal = Fmt.tambahHari(Fmt.today(), j.intervalHari.toLong()),
                    status = "Terjadwal",
                    catatan = "Booster otomatis"
                )
            )
        }
    }

    fun hapusJadwal(id: Long) = store.deleteJadwal(id)

    // ---------------- Riwayat kesehatan ----------------
    fun simpanRiwayat(r: RiwayatKesehatan) {
        store.insertRiwayat(r)
        store.setStatusTernak(r.ternakId, if (r.tanggalSembuh.isNullOrBlank()) "Sakit" else "Sehat")
    }

    fun tandaiSembuh(r: RiwayatKesehatan) {
        store.setSembuh(r.id, Fmt.today())
        store.setStatusTernak(r.ternakId, "Sehat")
    }

    fun hapusRiwayat(id: Long) = store.deleteRiwayat(id)

    // ---------------- Pengingat & JSON ----------------
    fun jalankanPengingat() {
        WorkManager.getInstance(app).enqueue(OneTimeWorkRequestBuilder<ReminderWorker>().build())
    }

    fun exportJson(): String = store.exportJson()
}
