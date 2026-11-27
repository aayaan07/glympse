package com.glympse.data.sms

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import com.glympse.data.local.AppPreferencesManager
import com.glympse.data.local.BackgroundScanMode
import com.glympse.data.local.GlympseDatabase
import com.glympse.data.repository.ExpenseRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Real-time listener on `android.provider.Telephony.SMS_RECEIVED` (Option 1 of Background SMS Scan).
 * Active when `backgroundSmsScanEnabled` is true and `backgroundScanMode == REALTIME_NEW_SMS`.
 * Concatenates multi-part SMS PDUs per sender and passes each message through
 * the 3-Stage TRAI DLT pipeline into Room SQLite.
 */
class SmsBroadcastReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return

        val appContext = context.applicationContext
        val prefs = AppPreferencesManager.getInstance(appContext).current
        // Only scan on incoming SMS when Background SMS Scan is enabled AND set to Option 1 (Real-time on new SMS)
        if (!prefs.backgroundSmsScanEnabled || prefs.backgroundScanMode != BackgroundScanMode.REALTIME_NEW_SMS) {
            return
        }

        val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent)
        if (messages.isNullOrEmpty()) return

        // Group multi-part SMS messages by originating address
        val groupedBySender = mutableMapOf<String, Pair<StringBuilder, Long>>()
        for (sms in messages) {
            val sender = sms.displayOriginatingAddress ?: sms.originatingAddress ?: continue
            val bodyPart = sms.displayMessageBody ?: sms.messageBody ?: continue
            val timestamp = sms.timestampMillis.takeIf { it > 0L } ?: System.currentTimeMillis()
            val entry = groupedBySender.getOrPut(sender) { StringBuilder() to timestamp }
            entry.first.append(bodyPart)
        }

        if (groupedBySender.isEmpty()) return

        val pendingResult = goAsync()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        scope.launch {
            try {
                val database = GlympseDatabase.getInstance(appContext)
                val repository = ExpenseRepository(database.ledgerDao(), appContext)
                val rules = repository.getRulesMap()

                for ((sender, pair) in groupedBySender) {
                    repository.ingestRawSms(
                        senderAddress = sender,
                        body = pair.first.toString(),
                        timestamp = pair.second,
                        rulesCache = rules,
                        triggerNotifications = true
                    )
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
