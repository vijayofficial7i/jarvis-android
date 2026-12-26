package com.jarvis.assistant

import android.app.Application
import com.jarvis.assistant.core.domain.interfaces.ReminderRepository
import com.jarvis.assistant.core.domain.model.ReminderItem
import com.jarvis.assistant.feature.actions.ReminderAlarmReceiver
import com.jarvis.assistant.feature.actions.ReminderRescheduleProvider

class JarvisApplication : Application(), ReminderRescheduleProvider {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        ReminderAlarmReceiver.ensureChannel(this)
        container = AppContainer(this)
    }

    override fun reminderRepository(): ReminderRepository = container.reminderRepository

    override fun reminderScheduler(): suspend (ReminderItem) -> Boolean = { reminder ->
        container.deviceGateway.scheduleReminderNotification(reminder)
    }
}
