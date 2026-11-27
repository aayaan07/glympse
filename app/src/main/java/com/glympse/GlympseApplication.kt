package com.glympse

import android.app.Application
import com.glympse.data.local.AppPreferencesManager
import com.glympse.data.local.GlympseDatabase
import com.glympse.data.notification.BudgetNotificationHelper
import com.glympse.data.repository.ExpenseRepository
import com.glympse.data.sms.SmsBackgroundScheduler
import com.glympse.data.sms.SmsInboxScanner

class GlympseApplication : Application() {
    val database: GlympseDatabase by lazy {
        GlympseDatabase.getInstance(this)
    }

    val preferencesManager: AppPreferencesManager by lazy {
        AppPreferencesManager.getInstance(this)
    }

    val repository: ExpenseRepository by lazy {
        ExpenseRepository(database.ledgerDao(), this)
    }

    val inboxScanner: SmsInboxScanner by lazy {
        SmsInboxScanner(this, repository)
    }

    override fun onCreate() {
        super.onCreate()
        BudgetNotificationHelper.ensureChannel(this)
        SmsBackgroundScheduler.syncSchedule(this)
    }
}
