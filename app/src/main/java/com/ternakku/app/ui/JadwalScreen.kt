@file:OptIn(ExperimentalMaterial3Api::class)

package com.ternakku.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ternakku.app.AppViewModel
import com.ternakku.app.Fmt
import com.ternakku.app.data.JadwalDetail

@Composable
fun JadwalItem(
    j: JadwalDetail,
    onDone: () -> Unit,
    onDelete: () -> Unit,
    showTernak: Boolean = true
) {
    val today = Fmt.today()
    val label = when {
        j.status == "Selesai" -> "Selesai"
        j.tanggal < today -> "Terlambat"
        j.tanggal == today -> "Hari ini"
        else -> "Terjadwal"
    }
    var confirmDelete by remember { mutableStateOf(false) }

    ElevatedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(j.namaVaksin, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    if (showTernak) Text("Ternak: ${j.kodeTernak} (${j.jenisTernak})")
                    Text(Fmt.tanggalIndo(j.tanggal), color = Color.Gray)
                }
                StatusChip(label)
            }
            if (j.catatan.isNotBlank()) Text("Catatan: ${j.catatan}", style = MaterialTheme.typography.bodySmall)
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (j.status != "Selesai") {
                    Button(onClick = onDone) {
                        Icon(Icons.Default.Check, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Tandai Sudah Divaksin")
                    }
                }
                Spacer(Modifier.weight(1f))
                IconButton(onClick = { confirmDelete = true }) {
                    Icon(Icons.Default.Delete, contentDescription = "Hapus jadwal")
                }
            }
        }
    }
    if (confirmDelete) {
        ConfirmDialog("Hapus jadwal", "Hapus jadwal vaksinasi ini?", onDelete) { confirmDelete = false }
    }
}

@Composable
fun JadwalScreen(vm: AppViewModel) {
    val jadwal by vm.jadwal.collectAsState()
    var tab by remember { mutableStateOf(0) }
    var showForm by remember { mutableStateOf(false) }

    val today = Fmt.today()
    val akanDatang = jadwal.filter { it.status == "Terjadwal" && it.tanggal > today }
    val hariIni = jadwal.filter { it.status == "Terjadwal" && it.tanggal == today }
    val terlambat = jadwal.filter { it.status == "Terjadwal" && it.tanggal < today }
    val selesai = jadwal.filter { it.status == "Selesai" }.sortedByDescending { it.tanggal }

    val tabs = listOf(
        "Akan Datang (${akanDatang.size})",
        "Hari Ini (${hariIni.size})",
        "Terlambat (${terlambat.size})",
        "Selesai (${selesai.size})"
    )
    val list = when (tab) {
        0 -> akanDatang
        1 -> hariIni
        2 -> terlambat
        else -> selesai
    }

    Scaffold(
        topBar = { AppTopBar("Jadwal Vaksinasi") },
        floatingActionButton = {
            FloatingActionButton(onClick = { showForm = true }) {
                Icon(Icons.Default.Add, contentDescription = "Tambah jadwal")
            }
        }
    ) { pad ->
        Column(Modifier.padding(pad)) {
            ScrollableTabRow(selectedTabIndex = tab, edgePadding = 0.dp) {
                tabs.forEachIndexed { i, t ->
                    Tab(selected = tab == i, onClick = { tab = i }, text = { Text(t, maxLines = 1) })
                }
            }
            if (list.isEmpty()) {
                EmptyState("Tidak ada jadwal pada kategori ini.")
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(list, key = { it.id }) { j ->
                        JadwalItem(j, onDone = { vm.tandaiSelesai(j) }, onDelete = { vm.hapusJadwal(j.id) })
                    }
                }
            }
        }
    }
    if (showForm) JadwalDialog(vm, fixedTernakId = null) { showForm = false }
}

/** Dialog tambah jadwal. Bila fixedTernakId diisi, jadwal dibuat untuk ternak tersebut saja. */
@Composable
fun JadwalDialog(vm: AppViewModel, fixedTernakId: Long?, onDismiss: () -> Unit) {
    val ternak by vm.ternak.collectAsState()
    val kandang by vm.kandang.collectAsState()
    val vaksin by vm.vaksin.collectAsState()
    val aktif = ternak.filter { it.status != "Dijual" && it.status != "Mati" }

    var mode by remember { mutableStateOf("Per Ternak") }
    var ternakSel by remember { mutableStateOf("") }
    var kandangSel by remember { mutableStateOf("") }
    var vaksinSel by remember { mutableStateOf("") }
    var tanggal by remember { mutableStateOf(Fmt.today()) }
    var catatan by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Jadwalkan Vaksinasi") },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (fixedTernakId == null) {
                    Dropdown("Target", listOf("Per Ternak", "Per Kandang"), mode, { mode = it })
                    if (mode == "Per Ternak") {
                        Dropdown("Ternak", aktif.map { it.kode }, ternakSel, { ternakSel = it })
                    } else {
                        Dropdown("Kandang", kandang.map { it.nama }, kandangSel, { kandangSel = it })
                    }
                }
                Dropdown("Vaksin", vaksin.map { it.nama }, vaksinSel, { vaksinSel = it })
                DateButton("Tanggal", tanggal, { tanggal = it })
                Field("Catatan (opsional)", catatan, { catatan = it })
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val v = vaksin.find { it.nama == vaksinSel }
                val ids: List<Long> = when {
                    fixedTernakId != null -> listOf(fixedTernakId)
                    mode == "Per Ternak" -> listOfNotNull(aktif.find { it.kode == ternakSel }?.id)
                    else -> {
                        val k = kandang.find { it.nama == kandangSel }
                        if (k == null) emptyList() else aktif.filter { it.kandangId == k.id }.map { it.id }
                    }
                }
                when {
                    v == null -> error = "Pilih vaksin"
                    fixedTernakId == null && mode == "Per Ternak" && ids.isEmpty() -> error = "Pilih ternak"
                    fixedTernakId == null && mode == "Per Kandang" && kandangSel.isBlank() -> error = "Pilih kandang"
                    ids.isEmpty() -> error = "Tidak ada ternak aktif di kandang tersebut"
                    else -> {
                        vm.tambahJadwal(ids, v.id, tanggal, catatan.trim())
                        onDismiss()
                    }
                }
            }) { Text("Simpan") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}
