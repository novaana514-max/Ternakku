@file:OptIn(ExperimentalMaterial3Api::class)

package com.ternakku.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.ternakku.app.AppViewModel
import com.ternakku.app.Fmt
import com.ternakku.app.data.RiwayatKesehatan
import com.ternakku.app.data.Ternak

// ============================================================
// Daftar ternak + cari + filter
// ============================================================
@Composable
fun TernakListScreen(vm: AppViewModel, onOpen: (Long) -> Unit, onAdd: () -> Unit) {
    val ternak by vm.ternak.collectAsState()
    val kandang by vm.kandang.collectAsState()

    var q by remember { mutableStateOf("") }
    var fJenis by remember { mutableStateOf("Semua") }
    var fStatus by remember { mutableStateOf("Semua") }
    var fKandang by remember { mutableStateOf("Semua") }

    val kMap = kandang.associate { it.id to it.nama }
    val list = ternak.filter { t ->
        (q.isBlank() || t.kode.contains(q, true) || t.jenis.contains(q, true) || t.ras.contains(q, true)) &&
            (fJenis == "Semua" || t.jenis == fJenis) &&
            (fStatus == "Semua" || t.status == fStatus) &&
            (fKandang == "Semua" || kMap[t.kandangId] == fKandang)
    }

    Scaffold(
        topBar = { AppTopBar("Data Ternak") },
        floatingActionButton = {
            FloatingActionButton(onClick = onAdd) {
                Icon(Icons.Default.Add, contentDescription = "Tambah ternak")
            }
        }
    ) { pad ->
        Column(Modifier.padding(pad)) {
            OutlinedTextField(
                value = q,
                onValueChange = { q = it },
                label = { Text("Cari kode / jenis / ras") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 12.dp, top = 8.dp)
            )
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Dropdown("Jenis", listOf("Semua") + JENIS_TERNAK, fJenis, { fJenis = it }, Modifier.weight(1f))
                Dropdown("Status", listOf("Semua") + STATUS_TERNAK, fStatus, { fStatus = it }, Modifier.weight(1f))
            }
            Dropdown(
                "Kandang",
                listOf("Semua") + kandang.map { it.nama },
                fKandang,
                { fKandang = it },
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
            )
            if (list.isEmpty()) {
                EmptyState(
                    if (ternak.isEmpty()) "Belum ada data ternak.\nTekan tombol + untuk menambah."
                    else "Tidak ada ternak yang cocok dengan pencarian/filter."
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(list, key = { it.id }) { t ->
                        Card(onClick = { onOpen(t.id) }, modifier = Modifier.fillMaxWidth()) {
                            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(t.kode, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text("${t.jenis}${if (t.ras.isNotBlank()) " - " + t.ras else ""} | ${t.jenisKelamin}")
                                    Text(
                                        "Umur ${Fmt.umur(t.tanggalLahir)} | ${kMap[t.kandangId] ?: "Tanpa kandang"}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.Gray
                                    )
                                }
                                StatusChip(t.status)
                            }
                        }
                    }
                }
            }
        }
    }
}

// ============================================================
// Form tambah / ubah ternak
// ============================================================
@Composable
fun TernakFormScreen(vm: AppViewModel, id: Long, onBack: () -> Unit) {
    val ternak by vm.ternak.collectAsState()
    val kandang by vm.kandang.collectAsState()
    val existing = ternak.find { it.id == id }

    var loaded by remember { mutableStateOf(id == 0L) }
    var kode by remember { mutableStateOf("") }
    var jenis by remember { mutableStateOf(JENIS_TERNAK.first()) }
    var ras by remember { mutableStateOf("") }
    var kelamin by remember { mutableStateOf("Jantan") }
    var tglLahir by remember { mutableStateOf("") }
    var beratText by remember { mutableStateOf("") }
    var kandangNama by remember { mutableStateOf("Tanpa kandang") }
    var status by remember { mutableStateOf("Sehat") }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(existing) {
        if (!loaded && existing != null) {
            kode = existing.kode
            jenis = existing.jenis
            ras = existing.ras
            kelamin = existing.jenisKelamin
            tglLahir = existing.tanggalLahir
            beratText = existing.berat.toString()
            kandangNama = kandang.find { it.id == existing.kandangId }?.nama ?: "Tanpa kandang"
            status = existing.status
            loaded = true
        }
    }

    Scaffold(topBar = { AppTopBar(if (id == 0L) "Tambah Ternak" else "Ubah Ternak", onBack) }) { pad ->
        Column(
            Modifier
                .padding(pad)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Field("Kode / Tag ternak (contoh: SPI-001)", kode, { kode = it })
            Dropdown("Jenis", JENIS_TERNAK, jenis, { jenis = it })
            Field("Ras (opsional)", ras, { ras = it })
            Dropdown("Jenis kelamin", listOf("Jantan", "Betina"), kelamin, { kelamin = it })
            DateButton("Tanggal lahir", tglLahir, { tglLahir = it })
            Field("Berat (kg)", beratText, { beratText = it }, keyboardType = KeyboardType.Decimal)
            Dropdown("Kandang", listOf("Tanpa kandang") + kandang.map { it.nama }, kandangNama, { kandangNama = it })
            Dropdown("Status", STATUS_TERNAK, status, { status = it })
            error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            Button(
                onClick = {
                    val berat = beratText.replace(',', '.').toDoubleOrNull()
                    when {
                        kode.isBlank() -> error = "Kode ternak wajib diisi"
                        tglLahir.isBlank() -> error = "Tanggal lahir wajib diisi"
                        berat == null || berat < 0 -> error = "Berat harus berupa angka"
                        else -> {
                            val t = Ternak(
                                id = id,
                                kode = kode.trim().uppercase(),
                                jenis = jenis,
                                ras = ras.trim(),
                                jenisKelamin = kelamin,
                                tanggalLahir = tglLahir,
                                berat = berat,
                                kandangId = kandang.find { it.nama == kandangNama }?.id,
                                status = status
                            )
                            vm.simpanTernak(t) { err -> if (err == null) onBack() else error = err }
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Simpan") }
        }
    }
}

// ============================================================
// Detail ternak: info, ubah status, jadwal, riwayat kesehatan
// ============================================================
@Composable
fun TernakDetailScreen(vm: AppViewModel, id: Long, onBack: () -> Unit, onEdit: () -> Unit) {
    val ternak by vm.ternak.collectAsState()
    val kandang by vm.kandang.collectAsState()
    val jadwal by vm.jadwal.collectAsState()
    val riwayat by vm.riwayat.collectAsState()

    var showJadwal by remember { mutableStateOf(false) }
    var showRiwayat by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    val t = ternak.find { it.id == id }

    Scaffold(
        topBar = {
            AppTopBar("Detail Ternak", onBack) {
                if (t != null) {
                    IconButton(onClick = onEdit) { Icon(Icons.Default.Edit, contentDescription = "Ubah") }
                    IconButton(onClick = { confirmDelete = true }) {
                        Icon(Icons.Default.Delete, contentDescription = "Hapus")
                    }
                }
            }
        }
    ) { pad ->
        if (t == null) {
            Box(Modifier.padding(pad).fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Data tidak ditemukan", color = Color.Gray)
            }
        } else {
            val jd = jadwal.filter { it.ternakId == id }
            val rw = riwayat.filter { it.ternakId == id }
            LazyColumn(
                Modifier.padding(pad),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    t.kode,
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )
                                StatusChip(t.status)
                            }
                            InfoRow("Jenis", t.jenis)
                            InfoRow("Ras", t.ras.ifBlank { "-" })
                            InfoRow("Jenis kelamin", t.jenisKelamin)
                            InfoRow("Tanggal lahir", Fmt.tanggalIndo(t.tanggalLahir))
                            InfoRow("Umur", Fmt.umur(t.tanggalLahir))
                            InfoRow("Berat", "${t.berat} kg")
                            InfoRow("Kandang", kandang.find { it.id == t.kandangId }?.nama ?: "Tanpa kandang")
                        }
                    }
                }
                item {
                    Dropdown("Ubah status", STATUS_TERNAK, t.status, { vm.ubahStatus(t.id, it) })
                }

                item {
                    SectionHeader("Jadwal Vaksinasi") {
                        TextButton(onClick = { showJadwal = true }) { Text("+ Jadwalkan") }
                    }
                }
                if (jd.isEmpty()) {
                    item { Text("Belum ada jadwal vaksinasi.", color = Color.Gray) }
                } else {
                    items(jd, key = { "j${it.id}" }) { j ->
                        JadwalItem(j, onDone = { vm.tandaiSelesai(j) }, onDelete = { vm.hapusJadwal(j.id) }, showTernak = false)
                    }
                }

                item {
                    SectionHeader("Riwayat Kesehatan") {
                        TextButton(onClick = { showRiwayat = true }) { Text("+ Catat") }
                    }
                }
                if (rw.isEmpty()) {
                    item { Text("Belum ada riwayat kesehatan.", color = Color.Gray) }
                } else {
                    items(rw, key = { "r${it.id}" }) { r ->
                        RiwayatItem(r, onSembuh = { vm.tandaiSembuh(r) }, onDelete = { vm.hapusRiwayat(r.id) })
                    }
                }
            }
        }
    }

    if (showJadwal) JadwalDialog(vm, fixedTernakId = id) { showJadwal = false }
    if (showRiwayat) RiwayatDialog(vm, id) { showRiwayat = false }
    if (confirmDelete && t != null) {
        ConfirmDialog(
            "Hapus ternak",
            "Hapus ${t.kode}? Jadwal vaksinasi dan riwayat kesehatannya ikut terhapus.",
            onConfirm = {
                vm.hapusTernak(t)
                onBack()
            },
            onDismiss = { confirmDelete = false }
        )
    }
}

@Composable
private fun RiwayatItem(r: RiwayatKesehatan, onSembuh: () -> Unit, onDelete: () -> Unit) {
    var confirmDelete by remember { mutableStateOf(false) }
    ElevatedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    Fmt.tanggalIndo(r.tanggal),
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                StatusChip(if (r.tanggalSembuh.isNullOrBlank()) "Sakit" else "Sehat")
            }
            InfoRow("Gejala", r.gejala.ifBlank { "-" })
            InfoRow("Diagnosa", r.diagnosa.ifBlank { "-" })
            InfoRow("Obat", r.obat.ifBlank { "-" })
            InfoRow("Sembuh", Fmt.tanggalIndo(r.tanggalSembuh))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (r.tanggalSembuh.isNullOrBlank()) {
                    OutlinedButton(onClick = onSembuh) { Text("Tandai Sembuh") }
                }
                Spacer(Modifier.weight(1f))
                IconButton(onClick = { confirmDelete = true }) {
                    Icon(Icons.Default.Delete, contentDescription = "Hapus riwayat")
                }
            }
        }
    }
    if (confirmDelete) {
        ConfirmDialog("Hapus riwayat", "Hapus catatan kesehatan ini?", onDelete) { confirmDelete = false }
    }
}

@Composable
private fun RiwayatDialog(vm: AppViewModel, ternakId: Long, onDismiss: () -> Unit) {
    var tanggal by remember { mutableStateOf(Fmt.today()) }
    var gejala by remember { mutableStateOf("") }
    var diagnosa by remember { mutableStateOf("") }
    var obat by remember { mutableStateOf("") }
    var sudahSembuh by remember { mutableStateOf(false) }
    var tglSembuh by remember { mutableStateOf(Fmt.today()) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Catat Riwayat Kesehatan") },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DateButton("Tanggal", tanggal, { tanggal = it })
                Field("Gejala", gejala, { gejala = it })
                Field("Diagnosa", diagnosa, { diagnosa = it })
                Field("Obat yang diberikan", obat, { obat = it })
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = sudahSembuh, onCheckedChange = { sudahSembuh = it })
                    Text("Sudah sembuh")
                }
                if (sudahSembuh) DateButton("Tanggal sembuh", tglSembuh, { tglSembuh = it })
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                Spacer(Modifier.height(2.dp))
                Text(
                    "Status ternak otomatis menjadi " + if (sudahSembuh) "Sehat." else "Sakit.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.Gray
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (gejala.isBlank() && diagnosa.isBlank()) {
                    error = "Isi minimal gejala atau diagnosa"
                } else {
                    vm.simpanRiwayat(
                        RiwayatKesehatan(
                            ternakId = ternakId,
                            tanggal = tanggal,
                            gejala = gejala.trim(),
                            diagnosa = diagnosa.trim(),
                            obat = obat.trim(),
                            tanggalSembuh = if (sudahSembuh) tglSembuh else null
                        )
                    )
                    onDismiss()
                }
            }) { Text("Simpan") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}
