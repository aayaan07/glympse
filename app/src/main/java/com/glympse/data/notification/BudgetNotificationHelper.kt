package com.glympse.data.notification

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.glympse.R
import com.glympse.data.local.AppPreferencesManager

object BudgetNotificationHelper {
    private const val CHANNEL_ID = "glympse_budget_alerts_v2"
    private const val CHANNEL_NAME = "Glympse Budget Alerts"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "100% local on-device alerts for 80% and 100% monthly & category budget thresholds"
            }
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            manager?.createNotificationChannel(channel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun notifyBudgetThresholdIfPermitted(
        context: Context,
        title: String,
        message: String,
        notificationId: Int,
        category: String? = null
    ) {
        val prefs = AppPreferencesManager.getInstance(context).current
        if (!prefs.notificationsEnabled || !prefs.notifyBudgetAlerts) return
        postSystemNotification(context, title, message, notificationId)
    }

    fun sendSampleNotification(context: Context): Boolean {
        if (!hasNotificationPermission(context)) return false
        ensureChannel(context)
        val title = "Budget Threshold Alert (85%)"
        val message = "You have used ₹38,250 of your ₹45,000 monthly budget ceiling • ₹6,750 remaining."
        return postSystemNotification(
            context = context,
            title = title,
            message = message,
            notificationId = (System.currentTimeMillis() % 10000).toInt() + 5000
        )
    }

    private fun postSystemNotification(
        context: Context,
        title: String,
        message: String,
        notificationId: Int
    ): Boolean {
        if (!hasNotificationPermission(context)) return false
        ensureChannel(context)
        return runCatching {
            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(title)
                .setContentText(message)
                .setStyle(NotificationCompat.BigTextStyle().bigText(message))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .build()
            NotificationManagerCompat.from(context).notify(notificationId, notification)
            true
        }.getOrDefault(false)
    }
}
