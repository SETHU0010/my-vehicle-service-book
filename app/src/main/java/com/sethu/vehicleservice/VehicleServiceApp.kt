package com.sethu.vehicleservice

import android.app.Application
import android.content.Context
import com.sethu.vehicleservice.data.AppDatabase
import com.sethu.vehicleservice.data.BackupManager
import com.sethu.vehicleservice.data.SettingsRepository
import com.sethu.vehicleservice.data.VehicleRepository
import com.sethu.vehicleservice.reminders.NotificationHelper
import com.sethu.vehicleservice.reminders.ReminderScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** Simple manual dependency container shared by the whole app. */
class AppContainer(context: Context) {
    val appContext: Context = context.applicationContext
    val database: AppDatabase = AppDatabase.build(appContext)
    val repository = VehicleRepository(database)
    val settings = SettingsRepository(appContext)
    val backup = BackupManager(appContext, repository)
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    fun applyReminders() = ReminderScheduler.apply(appContext, settings.settings.value)
}

class VehicleServiceApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        NotificationHelper.createChannels(this)
        container.appScope.launch { container.repository.seedIfNeeded(container.settings) }
        container.applyReminders()
    }
}
