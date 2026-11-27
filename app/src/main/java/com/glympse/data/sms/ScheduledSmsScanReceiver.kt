package com.glympse.data.sms

import android.Manifest
import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import com.glympse.data.local.AppPreferencesManager
import com.glympse.data.local.BackgroundScanMode
import com.glympse.data.local.GlympseDatabase
import com.glympse.data.repository.ExpenseRepository
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Receiver and Scheduler for Option 2 of Background SMS Scanning:
 * Automatically scans the device SMS inbox twice a day at 10:00 AM and 10:00 PM local time
 * when Background SMS Scan is enabled and set to `TWICE_DAILY_10AM_10PM`.
 */
class ScheduledSmsScanReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val appContext = context.applicationContext
        val action = intent?.action ?: return

        if (action == Intent.ACTION_BOOT_COMPLETED || action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            SmsBackgroundScheduler.syncSchedule(appContext)
            return
        }

        if (action != SmsBackgroundScheduler.ACTION_SCHEDULED_SMS_SCAN) return

        val prefsManager = AppPreferencesManager.getInstance(appContext)
        val prefs = prefsManager.current

        // Reschedule the next 10:00 AM / 10:00 PM slot first
        SmsBackgroundScheduler.syncSchedule(appContext)

        if (!prefs.backgroundSmsScanEnabled || prefs.backgroundScanMode != BackgroundScanMode.TWICE_DAILY_10AM_10PM) {
            return
        }

        val hasReadSms = ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.READ_SMS
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasReadSms) return

        val pendingResult = goAsync()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        scope.launch {
            try {
                val database = GlympseDatabase.getInstance(appContext)
                val repository = ExpenseRepository(database.ledgerDao(), appContext)
                val scanner = SmsInboxScanner(appContext, repository)

                repository.reconcileStoredSmsTransactions()

                val isFirstFullScan = !prefsManager.current.hasCompletedInitialFullScan
                val windowDays = if (isFirstFullScan) null else 7
                scanner.scanInbox(
                    windowDays = windowDays,
                    triggerNotifications = true
                )
                if (isFirstFullScan) {
                    prefsManager.markInitialFullScanCompleted()
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}

@SuppressLint("NewApi")
object SmsBackgroundScheduler {
    const val ACTION_SCHEDULED_SMS_SCAN = "com.glympse.action.SCHEDULED_SMS_SCAN"
    private const val REQUEST_CODE_TWICE_DAILY = 71022

    /**
     * Synchronizes the AlarmManager schedule for the 10:00 AM & 10:00 PM twice-daily SMS scan.
     * Cancels the alarm when Background SMS Scan is disabled or when Option 1 (Real-Time) is selected.
     */
    fun syncSchedule(context: Context) {
        val appContext = context.applicationContext
        val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val prefs = AppPreferencesManager.getInstance(appContext).current

        val intent = Intent(appContext, ScheduledSmsScanReceiver::class.java).apply {
            action = ACTION_SCHEDULED_SMS_SCAN
        }
        val pendingIntent = PendingIntent.getBroadcast(
            appContext,
            REQUEST_CODE_TWICE_DAILY,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        if (!prefs.backgroundSmsScanEnabled || prefs.backgroundScanMode != BackgroundScanMode.TWICE_DAILY_10AM_10PM) {
            alarmManager.cancel(pendingIntent)
            return
        }

        val nextTriggerMillis = computeNext10AmOr10PmMillis()
        runCatching {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                nextTriggerMillis,
                pendingIntent
            )
        }
    }

    /**
     * Computes the epoch milliseconds of the next 10:00 AM or 10:00 PM in the device's local timezone.
     */
    fun computeNext10AmOr10PmMillis(now: ZonedDateTime = ZonedDateTime.now(ZoneId.systemDefault())): Long {
        val zone = now.zone
        val today10Am = now.toLocalDate().atTime(10, 0, 0).atZone(zone)
        val today10Pm = now.toLocalDate().atTime(22, 0, 0).atZone(zone)

        val nextSlot = when {
            now.isBefore(today10Am) -> today10Am
            now.isBefore(today10Pm) -> today10Pm
            else -> now.toLocalDate().plusDays(1).atTime(10, 0, 0).atZone(zone)
        }
        return nextSlot.toInstant().toEpochMilli()
    }
}
