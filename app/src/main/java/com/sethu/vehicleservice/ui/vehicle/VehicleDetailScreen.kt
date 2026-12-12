package com.sethu.vehicleservice.ui.vehicle

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sethu.vehicleservice.ui.common.BackTopBar
import com.sethu.vehicleservice.ui.common.BigButton
import com.sethu.vehicleservice.ui.common.EmptyState
import com.sethu.vehicleservice.ui.common.InfoRow
import com.sethu.vehicleservice.ui.common.RecordCard
import com.sethu.vehicleservice.ui.common.SectionTitle
import com.sethu.vehicleservice.ui.common.StatusPill
import com.sethu.vehicleservice.ui.common.vehicleColor
import com.sethu.vehicleservice.ui.common.vehicleIcon
import com.sethu.vehicleservice.ui.history.TypeFilterRow
import com.sethu.vehicleservice.ui.home.DueRow
import com.sethu.vehicleservice.util.Formats
import java.time.LocalDate

@Composable
fun VehicleDetailScreen(
    viewModel: VehicleDetailViewModel,
    onBack: () -> Unit,
    onAddRecord: () -> Unit,
    onOpenRecord: (Long) -> Unit,
    onEditVehicle: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val kmError by viewModel.kmError.collectAsStateWithLifecycle()
    var showKmDialog by rememberSaveable { mutableStateOf(false) }
    val vehicle = state.vehicle

    Scaffold(
        topBar = {
            BackTopBar(title = vehicle?.name ?: "Vehicle", onBack = onBack) {
                if (vehicle != null) {
                    IconButton(onClick = onEditVehicle) { Icon(Icons.Filled.Edit, contentDescription = "Edit vehicle") }
                }
            }
        },
        floatingActionButton = {
            if (vehicle != null) {
                ExtendedFloatingActionButton(
                    onClick = onAddRecord,
                    icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                    text = { Text("Add Service") },
                )
            }
        },
    ) { padding ->
        if (state.loading) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            return@Scaffold
        }
        if (vehicle == null) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                EmptyState(Icons.Filled.TwoWheeler, "This vehicle was not found. It may have been deleted.", actionLabel = "Go back", onAction = onBack)
            }
            return@Scaffold
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                Modifier.size(48.dp).background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(vehicleIcon(vehicle.type), contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(Formats.km(vehicle.currentKm), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                Text("Current km", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            state.due?.overall?.let { StatusPill(it) }
                        }
                        Spacer(Modifier.height(8.dp))
                        InfoRow("Type", vehicle.type.label)
                        InfoRow("Number plate", vehicle.numberPlate.ifBlank { "Not added" })
                        Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("Color", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(0.45f))
                            Row(Modifier.weight(0.55f), verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.size(14.dp).background(vehicleColor(vehicle.color), CircleShape))
                                Spacer(Modifier.width(6.dp))
                                Text(vehicle.color, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        BigButton(
                            text = "Update current km",
                            icon = Icons.Filled.Speed,
                            onClick = { viewModel.clearKmError(); showKmDialog = true },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
            state.due?.let { due ->
                item {
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp)) {
                            SectionTitle("Reminders")
                            DueRow("Next oil change", due.oil)
                            HorizontalDivider(Modifier.padding(vertical = 8.dp))
                            DueRow("Next service", due.service)
                        }
                    }
                }
            }
            item {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        SectionTitle("Money spent")
                        InfoRow("All time", Formats.money(state.totalAllTime))
                        InfoRow("This year (${LocalDate.now().year})", Formats.money(state.totalThisYear))
                    }
                }
            }
            item {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        SectionTitle("Parts changed")
                        if (state.parts.isEmpty()) {
                            Text("No parts changed yet.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else {
                            state.parts.forEach { p ->
                                InfoRow(p.name, "${Formats.date(p.date)} at ${Formats.km(p.km)}")
                            }
                        }
                    }
                }
            }
            item { SectionTitle("Service history") }
            if (state.allRecords.isNotEmpty()) {
                item { TypeFilterRow(state.typeFilter, viewModel::setTypeFilter) }
            }
            when {
                state.allRecords.isEmpty() -> item {
                    EmptyState(Icons.AutoMirrored.Filled.ReceiptLong, "No service records yet. Tap + to add one.")
                }
                state.records.isEmpty() -> item {
                    EmptyState(Icons.AutoMirrored.Filled.ReceiptLong, "No records of this type.")
                }
                else -> items(state.records, key = { it.id }) { r ->
                    RecordCard(r, vehicleName = null, onClick = { onOpenRecord(r.id) })
                }
            }
        }
    }

    if (showKmDialog && vehicle != null) {
        UpdateKmDialog(
            initial = vehicle.currentKm,
            error = kmError,
            onDismiss = { showKmDialog = false },
            onSave = { text -> viewModel.updateKm(text) { showKmDialog = false } },
        )
    }
}

@Composable
private fun UpdateKmDialog(initial: Int, error: String?, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var text by remember { mutableStateOf(if (initial > 0) initial.toString() else "") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Update current km") },
        text = {
            Column {
                Text("Look at your odometer and enter the km shown.")
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = text,
                    onValueChange = { v -> text = v.filter { it.isDigit() }.take(8) },
                    label = { Text("Current km") },
                    singleLine = true,
                    isError = error != null,
                    supportingText = { if (error != null) Text(error) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = { TextButton(onClick = { onSave(text) }) { Text("Save", fontWeight = FontWeight.Bold) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
