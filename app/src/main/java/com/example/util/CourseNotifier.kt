package com.example.util

import android.Manifest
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
import androidx.core.content.FileProvider
import com.example.MainActivity
import com.example.R
import java.io.File

object CourseNotifier {
  private const val CHANNEL_ID = "ruang_kursus_reminders"
  private const val CHANNEL_NAME = "Jadwal & Status Pembayaran"
  private const val ADMIN_CHANNEL_ID = "ruang_kursus_admin_alerts"
  private const val ADMIN_CHANNEL_NAME = "Notifikasi Admin & Transfer"

  fun ensureChannel(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
      if (nm.getNotificationChannel(CHANNEL_ID) == null) {
        val channel =
          NotificationChannel(CHANNEL_ID, CHANNEL_NAME, NotificationManager.IMPORTANCE_DEFAULT).apply {
            description = "Pengingat jadwal pertemuan hari ini, modul baru, dan status konfirmasi transfer"
          }
        nm.createNotificationChannel(channel)
      }
      if (nm.getNotificationChannel(ADMIN_CHANNEL_ID) == null) {
        val adminChannel =
          NotificationChannel(ADMIN_CHANNEL_ID, ADMIN_CHANNEL_NAME, NotificationManager.IMPORTANCE_HIGH).apply {
            description = "Pemberitahuan konfirmasi transfer siswa dan jadwal mengajar hari ini"
          }
        nm.createNotificationChannel(adminChannel)
      }
    }
  }

  fun hasNotificationPermission(context: Context): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
    return ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
      PackageManager.PERMISSION_GRANTED
  }

  fun notifyStudent(
    context: Context,
    notificationId: Int,
    title: String,
    message: String,
  ) {
    notifyWithChannel(context, CHANNEL_ID, NotificationCompat.PRIORITY_DEFAULT, notificationId, title, message)
  }

  fun notifyAdmin(
    context: Context,
    notificationId: Int,
    title: String,
    message: String,
  ) {
    notifyWithChannel(context, ADMIN_CHANNEL_ID, NotificationCompat.PRIORITY_HIGH, notificationId, title, message)
  }

  private fun notifyWithChannel(
    context: Context,
    channelId: String,
    priority: Int,
    notificationId: Int,
    title: String,
    message: String,
  ) {
    if (!hasNotificationPermission(context)) return
    ensureChannel(context)
    val intent =
      Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
      }
    val pi =
      PendingIntent.getActivity(
        context,
        notificationId,
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )
    val notification =
      NotificationCompat.Builder(context, channelId)
        .setSmallIcon(R.mipmap.ic_launcher_round)
        .setContentTitle(title)
        .setContentText(message)
        .setStyle(NotificationCompat.BigTextStyle().bigText(message))
        .setPriority(priority)
        .setContentIntent(pi)
        .setAutoCancel(true)
        .build()

    runCatching {
      NotificationManagerCompat.from(context).notify(notificationId, notification)
    }
  }

  fun clearTempCaches(context: Context) {
    runCatching {
      File(context.cacheDir, "exports").listFiles()?.forEach { it.delete() }
      context.cacheDir.listFiles()?.forEach { file ->
        if (file.isFile && file.name.startsWith("rk_pdf_") && file.name.endsWith(".pdf")) {
          file.delete()
        }
      }
    }
  }

  fun shareCsv(
    context: Context,
    fileName: String,
    csvContent: String,
    chooserTitle: String,
  ): Boolean {
    return runCatching {
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val cutoffMs = System.currentTimeMillis() - 60 * 60 * 1000L
        exportDir.listFiles()?.forEach { existing ->
          if (existing.isFile && (existing.name == fileName || existing.lastModified() < cutoffMs)) {
            existing.delete()
          }
        }
        val file = File(exportDir, fileName)
        // UTF-8 BOM so Excel opens Indonesian characters cleanly
        file.writeBytes(byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()) + csvContent.toByteArray(Charsets.UTF_8))
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val shareIntent =
          Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, chooserTitle)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
          }
        context.startActivity(Intent.createChooser(shareIntent, chooserTitle))
        true
      }
      .getOrDefault(false)
  }

  fun sharePdf(
    context: Context,
    pdfFile: File,
    chooserTitle: String,
  ): Boolean {
    return runCatching {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", pdfFile)
        val shareIntent =
          Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, chooserTitle)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
          }
        context.startActivity(Intent.createChooser(shareIntent, chooserTitle))
        true
      }
      .getOrDefault(false)
  }
}
