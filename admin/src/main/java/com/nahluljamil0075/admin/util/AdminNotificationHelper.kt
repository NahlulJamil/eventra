package com.nahluljamil0075.admin.util

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.nahluljamil0075.admin.MainActivity
import com.nahluljamil0075.admin.R

object AdminNotificationHelper {

    private const val CHANNEL_ID = "admin_pengajuan_channel"
    private const val CHANNEL_NAME = "Notifikasi Pengajuan Event"

    const val EXTRA_PENGAJUAN_ID = "EXTRA_PENGAJUAN_ID"

    @SuppressLint("MissingPermission", "POST_NOTIFICATIONS")
    fun showNewSubmissionNotification(
        context: Context,
        title: String,
        applicantName: String,
        pengajuanId: String = ""
    ) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val channel = NotificationChannel(
            CHANNEL_ID,
            CHANNEL_NAME,
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Notifikasi pengajuan event baru dari mahasiswa"
        }
        manager.createNotificationChannel(channel)

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            if (pengajuanId.isNotBlank()) {
                putExtra(EXTRA_PENGAJUAN_ID, pengajuanId)
            }
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            pengajuanId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notificationTitle = "Pengajuan Event Baru! 📋"
        val notificationText = if (applicantName.isNotBlank()) {
            "Event '$title' diajukan oleh $applicantName"
        } else {
            "Event '$title' baru saja diajukan"
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher_round)
            .setContentTitle(notificationTitle)
            .setContentText(notificationText)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ActivityCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        ) {
            try {
                NotificationManagerCompat.from(context)
                    .notify(System.currentTimeMillis().toInt(), notification)
            } catch (_: SecurityException) {
            }
        }
    }
}
