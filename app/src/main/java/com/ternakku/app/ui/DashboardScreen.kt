@file:OptIn(ExperimentalMaterial3Api::class)

package com.ternakku.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ternakku.app.AppViewModel
import com.ternakku.app.Fmt

@Composable
fun DashboardScreen(vm: AppViewModel, goTab: (String) -> Unit) {
    val ternak by vm.ternak.collectAsState()
    val jadwal by vm.jadwal.collectAsState()

    val aktif = ternak.filter { it.status != "Dijual" && it.status != "Mati" }
    val today = Fmt.today()
    val terlambat = jadwal.count { it.status == "Terjadwal" && it.tanggal < today }
    val terdekat = jadwal.filter { it.status == "Terjadwal" }.sortedBy { it.tanggal }.take(5)

    Scaffold(topBar = { AppTopBar("TernakKu") }) { pad ->
        LazyColumn(
            Modifier.padding(pad),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(
                    "Halo, ${vm.currentUser?.nama.orEmpty()}",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatCard("Total Ternak", aktif.size, Color(0xFF424242), Modifier.weight(1f))
                    StatCard("Sehat", aktif.count { it.status == "Sehat" }, statusColor("Sehat"), Modifier.weight(1f))
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatCard("Sakit", aktif.count { it.status == "Sakit" }, statusColor("Sakit"), Modifier.weight(1f))
                    StatCard("Sudah Divaksin", aktif.count { it.status == "Sudah Divaksin" }, statusColor("Sudah Divaksin"), Modifier.weight(1f))
                }
            }
            if (terlambat > 0) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                    ) {
                        Text(
                            "$terlambat jadwal vaksinasi sudah terlambat!",
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            }
            item {
                SectionHeader("Jadwal Vaksinasi Terdekat") {
                    TextButton(onClick = { goTab("jadwal") }) { Text("Lihat semua") }
                }
            }
            if (terdekat.isEmpty()) {
                item { Text("Belum ada jadwal vaksinasi.", color = Color.Gray) }
            } else {
                items(terdekat, key = { it.id }) { j ->
                    JadwalItem(j, onDone = { vm.tandaiSelesai(j) }, onDelete = { vm.hapusJadwal(j.id) })
                }
            }
        }
    }
}
