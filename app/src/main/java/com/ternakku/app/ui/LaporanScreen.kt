@file:OptIn(ExperimentalMaterial3Api::class)

package com.ternakku.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.ternakku.app.AppViewModel
import com.ternakku.app.Fmt

@Composable
fun LaporanScreen(vm: AppViewModel, onBack: () -> Unit) {
    val ternak by vm.ternak.collectAsState()
    val jadwal by vm.jadwal.collectAsState()

    val aktif = ternak.filter { it.status != "Dijual" && it.status != "Mati" }
    val perJenis = aktif.groupingBy { it.jenis }.eachCount().toList().sortedByDescending { it.second }
    val perStatus = STATUS_TERNAK.map { s -> s to ternak.count { it.status == s } }
    val maxJenis = perJenis.maxOfOrNull { it.second } ?: 0
    val maxStatus = perStatus.maxOfOrNull { it.second } ?: 0
    val sakit = ternak.filter { it.status == "Sakit" }
    val today = Fmt.today()
    val selesai = jadwal.filter { it.status == "Selesai" }.sortedByDescending { it.tanggal }
    val terjadwal = jadwal.count { it.status == "Terjadwal" }
    val terlambat = jadwal.count { it.status == "Terjadwal" && it.tanggal < today }

    Scaffold(topBar = { AppTopBar("Laporan", onBack) }) { pad ->
        Column(
            Modifier
                .padding(pad)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    SectionHeader("Ringkasan")
                    InfoRow("Ternak aktif", "${aktif.size} ekor")
                    InfoRow("Total tercatat", "${ternak.size} ekor")
                    InfoRow("Vaksinasi selesai", "${selesai.size} kali")
                    InfoRow("Jadwal menunggu", "$terjadwal")
                    InfoRow("Jadwal terlambat", "$terlambat")
                }
            }

            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    SectionHeader("Jumlah Ternak per Jenis (aktif)")
                    if (perJenis.isEmpty()) Text("Belum ada data.", color = Color.Gray)
                    perJenis.forEach { (j, n) -> BarRow(j, n, maxJenis) }
                }
            }

            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    SectionHeader("Jumlah Ternak per Status")
                    perStatus.forEach { (s, n) -> BarRow(s, n, maxStatus) }
                }
            }

            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    SectionHeader("Ternak Sakit (${sakit.size})")
                    if (sakit.isEmpty()) Text("Tidak ada ternak sakit.", color = Color.Gray)
                    sakit.forEach { Text("${it.kode} - ${it.jenis}") }
                }
            }

            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    SectionHeader("Riwayat Vaksinasi Selesai")
                    if (selesai.isEmpty()) Text("Belum ada vaksinasi yang selesai.", color = Color.Gray)
                    selesai.take(30).forEach {
                        Row(Modifier.fillMaxWidth()) {
                            Text(Fmt.tanggalIndo(it.tanggal), modifier = Modifier.weight(0.35f), color = Color.Gray)
                            Text("${it.kodeTernak} - ${it.namaVaksin}", modifier = Modifier.weight(0.65f))
                        }
                    }
                }
            }
        }
    }
}
