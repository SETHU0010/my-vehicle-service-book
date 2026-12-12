package com.sethu.vehicleservice.ui.settings

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.sethu.vehicleservice.data.AppSettings
import com.sethu.vehicleservice.data.BackupData
import com.sethu.vehicleservice.data.BackupManager
import com.sethu.vehicleservice.data.SettingsRepository
import com.sethu.vehicleservice.ui.common.BigButton
import com.sethu.vehicleservice.ui.common.BigOutlinedButton
import com.sethu.vehicleservice.ui.common.BackTopBar
import com.sethu.vehicleservice.ui.common.SectionTitle
import com.sethu.vehicleservice.util.Formats
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate

class BackupViewModel(private val settings: SettingsRepository, private val backup: BackupManager) : ViewModel() {
    val settingsState: StateFlow<AppSettings> = settings.settings

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    private val _pendingImport = MutableStateFlow<BackupData?>(null)
    val pendingImport: StateFlow<BackupData?> = _pendingImport.asStateFlow()

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private fun work(block: suspend () -> Unit) {
        if (_busy.value) return
        _busy.value = true
        viewModelScope.launch {
            try { block() } finally { _busy.value = false }
        }
    }

    fun exportJson(uri: Uri) = work {
        backup.exportJson(uri)
            .onSuccess { count ->
                settings.setLastBackup(System.currentTimeMillis())
                _message.value = "Backup saved ($count service records)."
            }
            .onFailure { _message.value = "Could not save the backup. Please try again." }
    }

    fun readImport(uri: Uri) = work {
        backup.readBackup(uri)
            .onSuccess { _pendingImport.value = it }
            .onFailure { _message.value = "This file is not a valid backup from this app." }
    }

    fun confirmImport(replace: Boolean) {
        val data = _pendingImport.value ?: return
        _pendingImport.value = null
        work {
            try {
                val (v, r) = backup.importData(data, replace)
                _message.value = if (replace) {
                    "Data restored: $v vehicles and $r service records."
                } else {
                    "Merged: $v new vehicles and $r new service records added."
                }
            } catch (e: Exception) {
                _message.value = "Could not import the backup. Your data was not changed."
            }
        }
    }

    fun cancelImport() { _pendingImport.value = null }

    fun exportCsv(uri: Uri) = work {
        backup.exportCsv(uri)
            .onSuccess { _message.value = "CSV saved ($it service records)." }
            .onFailure { _message.value = "Could not save the CSV file. Please try again." }
    }

    fun messageShown() { _message.value = null }
}

@Composable
fun BackupScreen(viewModel: BackupViewModel, onBack: () -> Unit) {
    val settings by viewModel.settingsState.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    val pending by viewModel.pendingImport.collectAsStateWithLifecycle()
    val busy by viewModel.busy.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        uri?.let(viewModel::exportJson)
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let(viewModel::readImport)
    }
    val csvLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        uri?.let(viewModel::exportCsv)
    }

    LaunchedEffect(message) { message?.let { snackbar.showSnackbar(it); viewModel.messageShown() } }

    Scaffold(topBar = { BackTopBar("Backup & restore", onBack) }, snackbarHost = { SnackbarHost(snackbar) }) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text("Last backup", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        if (settings.lastBackupMillis > 0) Formats.dateTime(settings.lastBackupMillis) else "Never",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        "Your data is only on this phone. Save a backup now and then, and keep it in Google Drive or send it to yourself.",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
            }
            SectionTitle("Backup")
            BigButton(
                text = "Export backup (JSON)",
                icon = Icons.Filled.FileUpload,
                enabled = !busy,
                onClick = { exportLauncher.launch("vehicle-service-backup-${LocalDate.now()}.json") },
                modifier = Modifier.fillMaxWidth(),
            )
            SectionTitle("Restore")
            BigOutlinedButton(
                text = "Import backup (JSON)",
                icon = Icons.Filled.FileDownload,
                onClick = { if (!busy) importLauncher.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) },
                modifier = Modifier.fillMaxWidth(),
            )
            SectionTitle("Spreadsheet")
            BigOutlinedButton(
                text = "Export history (CSV)",
                icon = Icons.Filled.TableChart,
                onClick = { if (!busy) csvLauncher.launch("vehicle-service-history-${LocalDate.now()}.csv") },
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                "The CSV file opens in Excel or Google Sheets.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

    pending?.let { data ->
        AlertDialog(
            onDismissRequest = viewModel::cancelImport,
            title = { Text("Import backup") },
            text = {
                Text(
                    "This backup has ${data.vehicles.size} vehicles and ${data.records.size} service records.\n\n" +
                        "Replace: delete everything in the app now and use only the backup.\n\n" +
                        "Merge: keep your current data and add anything new from the backup.",
                )
            },
            confirmButton = {
                Column(horizontalAlignment = androidx.compose.ui.Alignment.End) {
                    TextButton(onClick = { viewModel.confirmImport(replace = false) }) { Text("Merge", fontWeight = FontWeight.Bold) }
                    TextButton(onClick = { viewModel.confirmImport(replace = true) }) {
                        Text("Replace all data", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                    }
                    TextButton(onClick = viewModel::cancelImport) { Text("Cancel") }
                }
            },
        )
    }
}
