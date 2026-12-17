package com.ternakku.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.ternakku.app.ui.AuthScreen
import com.ternakku.app.ui.DashboardScreen
import com.ternakku.app.ui.JadwalScreen
import com.ternakku.app.ui.KandangScreen
import com.ternakku.app.ui.LaporanScreen
import com.ternakku.app.ui.MenuScreen
import com.ternakku.app.ui.ProfilScreen
import com.ternakku.app.ui.TernakDetailScreen
import com.ternakku.app.ui.TernakFormScreen
import com.ternakku.app.ui.TernakListScreen
import com.ternakku.app.ui.TernakTheme
import com.ternakku.app.ui.VaksinScreen

class MainActivity : ComponentActivity() {

    private val notifPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        setContent {
            TernakTheme {
                Surface(Modifier.fillMaxSize()) { AppRoot() }
            }
        }
    }
}

@Composable
fun AppRoot() {
    val vm: AppViewModel = viewModel()
    when {
        !vm.authChecked -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        vm.currentUser == null -> AuthScreen(vm)
        else -> MainScaffold(vm)
    }
}

private data class TabItem(val route: String, val label: String, val icon: androidx.compose.ui.graphics.vector.ImageVector)

@Composable
fun MainScaffold(vm: AppViewModel) {
    val nav = rememberNavController()
    val backEntry by nav.currentBackStackEntryAsState()
    val route = backEntry?.destination?.route

    val tabs = listOf(
        TabItem("dashboard", "Beranda", Icons.Default.Home),
        TabItem("ternak", "Ternak", Icons.Default.List),
        TabItem("jadwal", "Jadwal", Icons.Default.DateRange),
        TabItem("menu", "Menu", Icons.Default.Menu)
    )

    fun goTab(r: String) {
        nav.navigate(r) {
            popUpTo("dashboard") { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        bottomBar = {
            if (route in tabs.map { it.route }) {
                NavigationBar {
                    tabs.forEach { tab ->
                        NavigationBarItem(
                            selected = route == tab.route,
                            onClick = { goTab(tab.route) },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label) }
                        )
                    }
                }
            }
        }
    ) { pad ->
        NavHost(nav, startDestination = "dashboard", modifier = Modifier.padding(pad)) {
            composable("dashboard") { DashboardScreen(vm, goTab = { goTab(it) }) }
            composable("ternak") {
                TernakListScreen(
                    vm,
                    onOpen = { nav.navigate("ternak/detail/$it") },
                    onAdd = { nav.navigate("ternak/form/0") }
                )
            }
            composable(
                "ternak/form/{id}",
                arguments = listOf(navArgument("id") { type = NavType.LongType })
            ) { entry ->
                TernakFormScreen(vm, entry.arguments?.getLong("id") ?: 0L, onBack = { nav.popBackStack() })
            }
            composable(
                "ternak/detail/{id}",
                arguments = listOf(navArgument("id") { type = NavType.LongType })
            ) { entry ->
                val id = entry.arguments?.getLong("id") ?: 0L
                TernakDetailScreen(
                    vm, id,
                    onBack = { nav.popBackStack() },
                    onEdit = { nav.navigate("ternak/form/$id") }
                )
            }
            composable("jadwal") { JadwalScreen(vm) }
            composable("menu") { MenuScreen(vm, onNavigate = { nav.navigate(it) }) }
            composable("kandang") { KandangScreen(vm, onBack = { nav.popBackStack() }) }
            composable("vaksin") { VaksinScreen(vm, onBack = { nav.popBackStack() }) }
            composable("laporan") { LaporanScreen(vm, onBack = { nav.popBackStack() }) }
            composable("profil") { ProfilScreen(vm, onBack = { nav.popBackStack() }) }
        }
    }
}
