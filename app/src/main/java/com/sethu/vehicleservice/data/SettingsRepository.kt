package com.sethu.vehicleservice.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ThemeMode(val label: String) {
    SYSTEM("Follow phone setting"),
    LIGHT("Light"),
    DARK("Dark"),
}

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val soonKm: Int = DEFAULT_SOON_KM,
    val soonDays: Int = DEFAULT_SOON_DAYS,
    val dueNotifications: Boolean = true,
    val kmReminder: Boolean = true,
    val lastBackupMillis: Long = 0L,
) {
    companion object {
        const val DEFAULT_SOON_KM = 200
        const val DEFAULT_SOON_DAYS = 7
    }
}

/** Small key-value settings store backed by SharedPreferences and exposed as a StateFlow. */
class SettingsRepository(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("settings", Context.MODE_PRIVATE)
    private val _settings = MutableStateFlow(read())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    var seeded: Boolean
        get() = prefs.getBoolean(KEY_SEEDED, false)
        set(value) { prefs.edit().putBoolean(KEY_SEEDED, value).apply() }

    var notificationAsked: Boolean
        get() = prefs.getBoolean(KEY_NOTIF_ASKED, false)
        set(value) { prefs.edit().putBoolean(KEY_NOTIF_ASKED, value).apply() }

    private fun read() = AppSettings(
        themeMode = runCatching { ThemeMode.valueOf(prefs.getString(KEY_THEME, ThemeMode.SYSTEM.name)!!) }
            .getOrDefault(ThemeMode.SYSTEM),
        soonKm = prefs.getInt(KEY_SOON_KM, AppSettings.DEFAULT_SOON_KM),
        soonDays = prefs.getInt(KEY_SOON_DAYS, AppSettings.DEFAULT_SOON_DAYS),
        dueNotifications = prefs.getBoolean(KEY_DUE_NOTIF, true),
        kmReminder = prefs.getBoolean(KEY_KM_REMINDER, true),
        lastBackupMillis = prefs.getLong(KEY_LAST_BACKUP, 0L),
    )

    private fun save(block: (AppSettings) -> AppSettings) {
        val updated = block(_settings.value)
        prefs.edit()
            .putString(KEY_THEME, updated.themeMode.name)
            .putInt(KEY_SOON_KM, updated.soonKm)
            .putInt(KEY_SOON_DAYS, updated.soonDays)
            .putBoolean(KEY_DUE_NOTIF, updated.dueNotifications)
            .putBoolean(KEY_KM_REMINDER, updated.kmReminder)
            .putLong(KEY_LAST_BACKUP, updated.lastBackupMillis)
            .apply()
        _settings.value = updated
    }

    fun setThemeMode(mode: ThemeMode) = save { it.copy(themeMode = mode) }
    fun setDueSoon(km: Int, days: Int) = save { it.copy(soonKm = km, soonDays = days) }
    fun setDueNotifications(enabled: Boolean) = save { it.copy(dueNotifications = enabled) }
    fun setKmReminder(enabled: Boolean) = save { it.copy(kmReminder = enabled) }
    fun setLastBackup(millis: Long) = save { it.copy(lastBackupMillis = millis) }

    private companion object {
        const val KEY_THEME = "theme_mode"
        const val KEY_SOON_KM = "soon_km"
        const val KEY_SOON_DAYS = "soon_days"
        const val KEY_DUE_NOTIF = "due_notifications"
        const val KEY_KM_REMINDER = "km_reminder"
        const val KEY_LAST_BACKUP = "last_backup"
        const val KEY_SEEDED = "seeded"
        const val KEY_NOTIF_ASKED = "notification_asked"
    }
}
