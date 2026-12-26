package com.jarvis.assistant.feature.actions

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.jarvis.assistant.core.domain.interfaces.ReminderRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Reschedules active offline reminders after device reboot or app update.
 */
class BootCompletedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED && action != Intent.ACTION_MY_PACKAGE_REPLACED) return

        val pendingResult = goAsync()
        val provider = context.applicationContext as? ReminderRescheduleProvider
        if (provider == null) {
            pendingResult.finish()
            return
        }

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val now = System.currentTimeMillis()
                val reminders = provider.reminderRepository().getActiveReminders()
                val scheduler = provider.reminderScheduler()
                reminders.filter { it.triggerAtMillis > now }.forEach {
                    scheduler(it)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}

interface ReminderRescheduleProvider {
    fun reminderRepository(): ReminderRepository
    fun reminderScheduler(): suspend (com.jarvis.assistant.core.domain.model.ReminderItem) -> Boolean
}
