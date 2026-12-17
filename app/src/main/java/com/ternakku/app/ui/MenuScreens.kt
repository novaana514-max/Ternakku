@file:OptIn(ExperimentalMaterial3Api::class)

package com.ternakku.app.ui

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ternakku.app.AppViewModel

@Composable
private fun MenuItem(title: String, subtitle: String, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(subtitle, color = Color.Gray, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
fun MenuScreen(vm: AppViewModel, onNavigate: (String) -> Unit) {
    val ctx = LocalContext.current
    var confirmLogout by remember { mutableStateOf(false) }

    Scaffold(topBar = { AppTopBar("Menu") }) { pad ->
        Column(
            Modifier
                .padding(pad)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text(
                        vm.currentUser?.nama.orEmpty(),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(vm.currentUser?.email.orEmpty(), color = Color.Gray)
                }
            }
            MenuItem("Data Kandang", "Kelola kandang, lokasi, dan kapasitas") { onNavigate("kandang") }
            MenuItem("Data Vaksin dan Obat", "Master vaksin: fungsi, dosis, interval ulang") { onNavigate("vaksin") }
            MenuItem("Laporan", "Rekap ternak, ternak sakit, dan riwayat vaksinasi") { onNavigate("laporan") }
            MenuItem("Profil", "Ubah nama dan nomor HP") { onNavigate("profil") }
            MenuItem("Ekspor Data (JSON)", "Bagikan seluruh data ternak, kandang, vaksin, jadwal, dan riwayat dalam format JSON") {
                val send = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_SUBJECT, "Data TernakKu (JSON)")
                    putExtra(Intent.EXTRA_TEXT, vm.exportJson())
                }
                ctx.startActivity(Intent.createChooser(send, "Ekspor data JSON"))
            }
            MenuItem("Cek Pengingat Sekarang", "Tampilkan notifikasi jadwal vaksin hari ini, besok, dan yang terlambat") {
                vm.jalankanPengingat()
                Toast.makeText(ctx, "Memeriksa jadwal vaksinasi...", Toast.LENGTH_SHORT).show()
            }
            OutlinedButton(onClick = { confirmLogout = true }, modifier = Modifier.fillMaxWidth()) {
                Text("Keluar")
            }
        }
    }
    if (confirmLogout) {
        ConfirmDialog("Keluar", "Keluar dari akun ini?", onConfirm = { vm.logout() }, onDismiss = { confirmLogout = false })
    }
}

@Composable
fun ProfilScreen(vm: AppViewModel, onBack: () -> Unit) {
    val ctx = LocalContext.current
    var nama by remember { mutableStateOf(vm.currentUser?.nama.orEmpty()) }
    var noHp by remember { mutableStateOf(vm.currentUser?.noHp.orEmpty()) }
    var error by remember { mutableStateOf<String?>(null) }

    Scaffold(topBar = { AppTopBar("Profil", onBack) }) { pad ->
        Column(
            Modifier
                .padding(pad)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Field("Email", vm.currentUser?.email.orEmpty(), {}, modifier = Modifier)
            Field("Nama", nama, { nama = it })
            Field("No. HP", noHp, { noHp = it })
            error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            Button(
                onClick = {
                    if (nama.isBlank()) {
                        error = "Nama wajib diisi"
                    } else {
                        vm.updateProfil(nama, noHp)
                        Toast.makeText(ctx, "Profil disimpan", Toast.LENGTH_SHORT).show()
                        onBack()
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Simpan") }
        }
    }
}
