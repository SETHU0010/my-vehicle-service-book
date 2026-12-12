package com.sethu.vehicleservice.reminders

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.sethu.vehicleservice.VehicleServiceApp
import com.sethu.vehicleservice.domain.DueCalculator
import java.time.LocalDate

/** Runs once a day and shows a notification if any oil change or service is due soon or overdue. */
class DueReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        return try {
            val container = (applicationContext as VehicleServiceApp).container
            val settings = container.settings.settings.value
            if (!settings.dueNotifications) return Result.success()
            val alerts = DueCalculator.alerts(
                vehicles = container.repository.getVehicles(),
                records = container.repository.getAllRecords(),
                today = LocalDate.now(),
                soonKm = settings.soonKm,
                soonDays = settings.soonDays,
            )
            NotificationHelper.showDue(applicationContext, alerts.map { it.message })
            Result.success()
        } catch (e: Exception) {
            Result.retry()
        }
    }
}

/** Runs every 7 days to remind the user to enter the latest km. */
class KmReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val container = (applicationContext as VehicleServiceApp).container
        if (container.settings.settings.value.kmReminder && container.repository.getVehicles().isNotEmpty()) {
            NotificationHelper.showKmReminder(applicationContext)
        }
        return Result.success()
    }
}
