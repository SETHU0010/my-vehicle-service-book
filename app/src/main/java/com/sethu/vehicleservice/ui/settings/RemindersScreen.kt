package com.sethu.vehicleservice.ui.settings

import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sethu.vehicleservice.AppContainer
import com.sethu.vehicleservice.data.AppSettings
import com.sethu.vehicleservice.data.Vehicle
import com.sethu.vehicleservice.reminders.NotificationHelper
import com.sethu.vehicleservice.ui.common.BigButton
import com.sethu.vehicleservice.ui.common.BackTopBar
import com.sethu.vehicleservice.ui.common.SectionTitle
import com.sethu.vehicleservice.util.Formats
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn

class RemindersViewModel(private val container: AppContainer) : ViewModel() {
    val settings: StateFlow<AppSettings> = container.settings.settings
    val vehicles: StateFlow<List<Vehicle>> =
        container.repository.vehicles.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    fun setDueNotifications(enabled: Boolean) {
        container.settings.setDueNotifications(enabled)
        container.applyReminders()
    }

    fun setKmReminder(enabled: Boolean) {
        container.settings.setKmReminder(enabled)
        container.applyReminders()
    }

    /** Returns an error message, or null when saved. */
    fun saveDueSoon(kmText: String, daysText: String): Pair<String?, String?> {
        val km = kmText.toIntOrNull()
        val days = daysText.toIntOrNull()
        val kmErr = when {
            kmText.isBlank() -> "Please enter a number."
            km == null || km < 0 -> "Please enter a valid number."
            km > 5000 -> "Please enter 5000 or less."
            else -> null
        }
        val dayErr = when {
            daysText.isBlank() -> "Please enter a number."
            days == null || days < 0 -> "Please enter a valid number."
            days > 60 -> "Please enter 60 or less."
            else -> null
        }
        if (kmErr == null && dayErr == null) {
            container.settings.setDueSoon(km!!, days!!)
            _message.value = "Saved"
        }
        return kmErr to dayErr
    }

    fun messageShown() { _message.value = null }
}

@Composable
fun RemindersScreen(viewModel: RemindersViewModel, onBack: () -> Unit, onEditVehicle: (Long) -> Unit) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val vehicles by viewModel.vehicles.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }

    var hasPermission by remember { mutableStateOf(NotificationHelper.hasPermission(context)) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { hasPermission = NotificationHelper.hasPermission(context) }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasPermission = granted
        if (!granted) {
            // The system may not show the dialog again; open the app's notification settings instead.
            runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName),
                )
            }
        }
    }

    var kmText by rememberSaveable(settings.soonKm) { mutableStateOf(settings.soonKm.toString()) }
    var daysText by rememberSaveable(settings.soonDays) { mutableStateOf(settings.soonDays.toString()) }
    var kmErr by remember { mutableStateOf<String?>(null) }
    var dayErr by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(message) { message?.let { snackbar.showSnackbar(it); viewModel.messageShown() } }

    Scaffold(topBar = { BackTopBar("Reminder settings", onBack) }, snackbarHost = { SnackbarHost(snackbar) }) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).imePadding().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasPermission) {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "Notifications are turned off for this app, so reminders can't be shown.",
                            color = MaterialTheme.colorScheme.onErrorContainer,
                        )
                        BigButton(
                            text = "Allow notifications",
                            icon = Icons.Filled.NotificationsActive,
                            onClick = { permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }

            Card(Modifier.fillMaxWidth()) {
                SwitchRow(
                    "Daily service check",
                    "Shows a notification when an oil change or service is due",
                    settings.dueNotifications,
                    viewModel::setDueNotifications,
                )
                HorizontalDivider()
                SwitchRow(
                    "Weekly \"Update your km\" reminder",
                    "A gentle reminder every 7 days to enter your latest km",
                    settings.kmReminder,
                    viewModel::setKmReminder,
                )
            }

            SectionTitle("When is it \"due soon\"?")
            Text(
                "Show orange \"Due soon\" when the service is within this many km or days.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = kmText,
                    onValueChange = { v -> kmText = v.filter { it.isDigit() }.take(5); kmErr = null },
                    label = { Text("Within km") },
                    suffix = { Text("km") },
                    singleLine = true,
                    isError = kmErr != null,
                    supportingText = { kmErr?.let { Text(it) } },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = daysText,
                    onValueChange = { v -> daysText = v.filter { it.isDigit() }.take(3); dayErr = null },
                    label = { Text("Within days") },
                    suffix = { Text("days") },
                    singleLine = true,
                    isError = dayErr != null,
                    supportingText = { dayErr?.let { Text(it) } },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                )
            }
            BigButton(
                text = "Save",
                icon = Icons.Filled.Check,
                onClick = {
                    val (k, d) = viewModel.saveDueSoon(kmText, daysText)
                    kmErr = k
                    dayErr = d
                },
                modifier = Modifier.fillMaxWidth(),
            )

            SectionTitle("Per vehicle")
            if (vehicles.isEmpty()) {
                Text("No vehicles yet. Add one in Manage vehicles.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            vehicles.forEach { v ->
                Card(Modifier.fillMaxWidth().clickable { onEditVehicle(v.id) }) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(v.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("Oil change: ${intervalText(v.oilKmInterval, v.oilMonthInterval)}", style = MaterialTheme.typography.bodyMedium)
                            Text("General service: ${intervalText(v.serviceKmInterval, v.serviceMonthInterval)}", style = MaterialTheme.typography.bodyMedium)
                        }
                        Icon(Icons.Filled.Edit, contentDescription = "Change reminders for ${v.name}")
                    }
                }
            }
        }
    }
}

private fun intervalText(km: Int, months: Int): String {
    val parts = listOfNotNull(
        if (km > 0) "every ${Formats.km(km)}" else null,
        if (months > 0) "every $months ${if (months == 1) "month" else "months"}" else null,
    )
    return if (parts.isEmpty()) "off" else parts.joinToString(" or ")
}

@Composable
private fun SwitchRow(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 72.dp).clickable { onChange(!checked) }.padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
