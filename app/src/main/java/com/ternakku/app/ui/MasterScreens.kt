@file:OptIn(ExperimentalMaterial3Api::class)

package com.ternakku.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.ternakku.app.AppViewModel
import com.ternakku.app.data.Kandang
import com.ternakku.app.data.Vaksin

// ============================================================
// Data Kandang (CRUD)
// ============================================================
@Composable
fun KandangScreen(vm: AppViewModel, onBack: () -> Unit) {
    val kandang by vm.kandang.collectAsState()
    val ternak by vm.ternak.collectAsState()
    var editing by remember { mutableStateOf<Kandang?>(null) }
    var showForm by remember { mutableStateOf(false) }
    var toDelete by remember { mutableStateOf<Kandang?>(null) }

    Scaffold(
        topBar = { AppTopBar("Data Kandang", onBack) },
        floatingActionButton = {
            FloatingActionButton(onClick = {
                editing = null
                showForm = true
            }) { Icon(Icons.Default.Add, contentDescription = "Tambah kandang") }
        }
    ) { pad ->
        if (kandang.isEmpty()) {
            EmptyState("Belum ada kandang.", Modifier.padding(pad))
        } else {
            LazyColumn(
                Modifier.padding(pad),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(kandang, key = { it.id }) { k ->
                    val isi = ternak.count {
                        it.kandangId == k.id && it.status != "Dijual" && it.status != "Mati"
                    }
                    ElevatedCard {
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(k.nama, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text("Lokasi: ${k.lokasi.ifBlank { "-" }}")
                                Text("Terisi $isi dari ${k.kapasitas} ekor", color = Color.Gray)
                            }
                            IconButton(onClick = {
                                editing = k
                                showForm = true
                            }) { Icon(Icons.Default.Edit, contentDescription = "Ubah") }
                            IconButton(onClick = { toDelete = k }) {
                                Icon(Icons.Default.Delete, contentDescription = "Hapus")
                            }
                        }
                    }
                }
            }
        }
    }

    if (showForm) {
        KandangDialog(editing, onDismiss = { showForm = false }) {
            vm.simpanKandang(it)
            showForm = false
        }
    }
    toDelete?.let { k ->
        ConfirmDialog(
            "Hapus kandang",
            "Hapus ${k.nama}? Ternak di dalamnya akan menjadi \"Tanpa kandang\".",
            onConfirm = { vm.hapusKandang(k) },
            onDismiss = { toDelete = null }
        )
    }
}

@Composable
private fun KandangDialog(initial: Kandang?, onDismiss: () -> Unit, onSave: (Kandang) -> Unit) {
    var nama by remember { mutableStateOf(initial?.nama.orEmpty()) }
    var kapasitas by remember { mutableStateOf(initial?.kapasitas?.toString().orEmpty()) }
    var lokasi by remember { mutableStateOf(initial?.lokasi.orEmpty()) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Tambah Kandang" else "Ubah Kandang") },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Field("Nama kandang", nama, { nama = it })
                Field("Kapasitas (ekor)", kapasitas, { kapasitas = it }, keyboardType = KeyboardType.Number)
                Field("Lokasi", lokasi, { lokasi = it })
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val kap = kapasitas.toIntOrNull()
                when {
                    nama.isBlank() -> error = "Nama kandang wajib diisi"
                    kap == null || kap <= 0 -> error = "Kapasitas harus angka lebih dari 0"
                    else -> onSave(Kandang(id = initial?.id ?: 0, nama = nama.trim(), kapasitas = kap, lokasi = lokasi.trim()))
                }
            }) { Text("Simpan") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}

// ============================================================
// Data Vaksin / Obat (CRUD)
// ============================================================
@Composable
fun VaksinScreen(vm: AppViewModel, onBack: () -> Unit) {
    val vaksin by vm.vaksin.collectAsState()
    var editing by remember { mutableStateOf<Vaksin?>(null) }
    var showForm by remember { mutableStateOf(false) }
    var toDelete by remember { mutableStateOf<Vaksin?>(null) }

    Scaffold(
        topBar = { AppTopBar("Data Vaksin dan Obat", onBack) },
        floatingActionButton = {
            FloatingActionButton(onClick = {
                editing = null
                showForm = true
            }) { Icon(Icons.Default.Add, contentDescription = "Tambah vaksin") }
        }
    ) { pad ->
        if (vaksin.isEmpty()) {
            EmptyState("Belum ada data vaksin.", Modifier.padding(pad))
        } else {
            LazyColumn(
                Modifier.padding(pad),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(vaksin, key = { it.id }) { v ->
                    ElevatedCard {
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(v.nama, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(v.fungsi.ifBlank { "-" })
                                Text(
                                    "Dosis ${v.dosis.ifBlank { "-" }} | " +
                                        if (v.intervalHari > 0) "Ulang tiap ${v.intervalHari} hari" else "Tanpa booster",
                                    color = Color.Gray
                                )
                            }
                            IconButton(onClick = {
                                editing = v
                                showForm = true
                            }) { Icon(Icons.Default.Edit, contentDescription = "Ubah") }
                            IconButton(onClick = { toDelete = v }) {
                                Icon(Icons.Default.Delete, contentDescription = "Hapus")
                            }
                        }
                    }
                }
            }
        }
    }

    if (showForm) {
        VaksinDialog(editing, onDismiss = { showForm = false }) {
            vm.simpanVaksin(it)
            showForm = false
        }
    }
    toDelete?.let { v ->
        ConfirmDialog(
            "Hapus vaksin",
            "Hapus ${v.nama}? Jadwal vaksinasi yang memakai vaksin ini ikut terhapus.",
            onConfirm = { vm.hapusVaksin(v) },
            onDismiss = { toDelete = null }
        )
    }
}

@Composable
private fun VaksinDialog(initial: Vaksin?, onDismiss: () -> Unit, onSave: (Vaksin) -> Unit) {
    var nama by remember { mutableStateOf(initial?.nama.orEmpty()) }
    var fungsi by remember { mutableStateOf(initial?.fungsi.orEmpty()) }
    var dosis by remember { mutableStateOf(initial?.dosis.orEmpty()) }
    var interval by remember { mutableStateOf(initial?.intervalHari?.toString() ?: "0") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Tambah Vaksin/Obat" else "Ubah Vaksin/Obat") },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Field("Nama", nama, { nama = it })
                Field("Fungsi", fungsi, { fungsi = it })
                Field("Dosis (contoh: 2 ml)", dosis, { dosis = it })
                Field("Interval pemberian ulang (hari, 0 = tidak ada)", interval, { interval = it }, keyboardType = KeyboardType.Number)
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val iv = interval.toIntOrNull()
                when {
                    nama.isBlank() -> error = "Nama wajib diisi"
                    iv == null || iv < 0 -> error = "Interval harus angka 0 atau lebih"
                    else -> onSave(
                        Vaksin(id = initial?.id ?: 0, nama = nama.trim(), fungsi = fungsi.trim(), dosis = dosis.trim(), intervalHari = iv)
                    )
                }
            }) { Text("Simpan") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}
