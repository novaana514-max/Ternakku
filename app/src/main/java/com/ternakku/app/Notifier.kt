package com.ternakku.app

import android.Manifest
import android.annotation.SuppressLint
import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.ternakku.app.data.JadwalDetail
import com.ternakku.app.data.JsonStore
import java.time.LocalDate
import java.util.concurrent.TimeUnit

object Notifier {
    private const val CHANNEL = "vaksinasi"

    fun createChannel(ctx: Context) {
        val ch = NotificationChannel(
            CHANNEL,
            "Pengingat Vaksinasi",
            NotificationManager.IMPORTANCE_DEFAULT
        )
        ctx.getSystemService(NotificationManager::class.java).createNotificationChannel(ch)
    }

    @SuppressLint("MissingPermission")
    fun show(ctx: Context, items: List<JadwalDetail>) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) return

        val today = LocalDate.now().toString()
        val terlambat = items.count { it.tanggal < today }
        val hariIni = items.count { it.tanggal == today }
        val besok = items.count { it.tanggal > today }
        val bagian = buildList {
            if (terlambat > 0) add("$terlambat terlambat")
            if (hariIni > 0) add("$hariIni hari ini")
            if (besok > 0) add("$besok besok")
        }
        val detail = items.take(3).joinToString("; ") { "${it.kodeTernak}: ${it.namaVaksin}" }

        val pi = PendingIntent.getActivity(
            ctx, 0, Intent(ctx, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE
        )
        val notif = NotificationCompat.Builder(ctx, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("Pengingat vaksinasi: " + bagian.joinToString(", "))
            .setContentText(detail)
            .setStyle(NotificationCompat.BigTextStyle().bigText(detail))
            .setContentIntent(pi)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(ctx).notify(1, notif)
    }
}

class ReminderWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        val store = JsonStore.get(applicationContext)
        val batas = LocalDate.now().plusDays(1).toString() // sampai besok (H-1)
        val items = store.jadwalJatuhTempo(batas)
        if (items.isNotEmpty()) Notifier.show(applicationContext, items)
        return Result.success()
    }
}

class TernakApp : Application() {
    override fun onCreate() {
        super.onCreate()
        Notifier.createChannel(this)
        val request = PeriodicWorkRequestBuilder<ReminderWorker>(6, TimeUnit.HOURS).build()
        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "pengingat_vaksin",
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }
}
