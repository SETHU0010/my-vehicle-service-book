package com.sethu.vehicleservice.reminders

import android.Manifest
import android.annotation.SuppressLint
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
import com.sethu.vehicleservice.MainActivity
import com.sethu.vehicleservice.R

object NotificationHelper {
    private const val CHANNEL_DUE = "service_due"
    private const val CHANNEL_KM = "update_km"
    private const val ID_DUE = 1001
    private const val ID_KM = 1002

    fun createChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_DUE, "Service due reminders", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "Tells you when an oil change or service is due"
            },
        )
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_KM, "Update km reminders", NotificationManager.IMPORTANCE_LOW).apply {
                description = "A gentle weekly reminder to enter your latest km"
            },
        )
    }

    fun hasPermission(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    private fun canNotify(context: Context): Boolean =
        hasPermission(context) && NotificationManagerCompat.from(context).areNotificationsEnabled()

    private fun openAppIntent(context: Context): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context, 0, intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }

    @SuppressLint("MissingPermission")
    fun showDue(context: Context, lines: List<String>) {
        if (lines.isEmpty() || !canNotify(context)) return
        val title = if (lines.size == 1) "Service due" else "${lines.size} services due"
        val style = NotificationCompat.InboxStyle().also { s -> lines.take(6).forEach { s.addLine(it) } }
        val notification = NotificationCompat.Builder(context, CHANNEL_DUE)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(lines.first())
            .setStyle(style)
            .setContentIntent(openAppIntent(context))
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        NotificationManagerCompat.from(context).notify(ID_DUE, notification)
    }

    @SuppressLint("MissingPermission")
    fun showKmReminder(context: Context) {
        if (!canNotify(context)) return
        val notification = NotificationCompat.Builder(context, CHANNEL_KM)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Update your vehicle km")
            .setContentText("Open the app and enter the latest km so your reminders stay correct.")
            .setStyle(NotificationCompat.BigTextStyle().bigText("Open the app and enter the latest km so your reminders stay correct."))
            .setContentIntent(openAppIntent(context))
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
        NotificationManagerCompat.from(context).notify(ID_KM, notification)
    }
}
