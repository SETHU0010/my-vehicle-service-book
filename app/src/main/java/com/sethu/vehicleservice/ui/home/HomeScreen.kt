package com.sethu.vehicleservice.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sethu.vehicleservice.domain.DueAlert
import com.sethu.vehicleservice.domain.DueInfo
import com.sethu.vehicleservice.domain.DueStatus
import com.sethu.vehicleservice.ui.common.EmptyState
import com.sethu.vehicleservice.ui.common.InfoRow
import com.sethu.vehicleservice.ui.common.StatusPill
import com.sethu.vehicleservice.ui.common.dueRemainingText
import com.sethu.vehicleservice.ui.common.statusColor
import com.sethu.vehicleservice.ui.common.vehicleColor
import com.sethu.vehicleservice.ui.common.vehicleIcon
import com.sethu.vehicleservice.util.Formats

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    bottomBar: @Composable () -> Unit,
    onAddRecord: () -> Unit,
    onOpenVehicle: (Long) -> Unit,
    onAddVehicle: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    Scaffold(
        topBar = { TopAppBar(title = { Text("My Vehicle Service Book") }) },
        bottomBar = bottomBar,
        floatingActionButton = {
            if (state.cards.isNotEmpty()) {
                ExtendedFloatingActionButton(
                    onClick = onAddRecord,
                    icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                    text = { Text("Add Service") },
                )
            }
        },
    ) { padding ->
        when {
            state.loading -> Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            state.cards.isEmpty() -> Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                EmptyState(
                    icon = Icons.Filled.TwoWheeler,
                    message = "No vehicles yet. Add your first vehicle to start.",
                    actionLabel = "Add vehicle",
                    onAction = onAddVehicle,
                )
            }
            else -> LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (state.alerts.isNotEmpty()) {
                    item { WarningBanner(state.alerts) }
                }
                items(state.cards, key = { it.vehicle.id }) { card ->
                    VehicleCard(card, onClick = { onOpenVehicle(card.vehicle.id) })
                }
            }
        }
    }
}

@Composable
private fun WarningBanner(alerts: List<DueAlert>) {
    val overdue = alerts.any { it.status == DueStatus.OVERDUE }
    val color = statusColor(if (overdue) DueStatus.OVERDUE else DueStatus.DUE_SOON)
    Card(
        colors = CardDefaults.cardColors(containerColor = color.copy(alpha = 0.12f)),
        border = BorderStroke(1.5.dp, color),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.Top) {
            Icon(Icons.Filled.Warning, contentDescription = null, tint = color, modifier = Modifier.size(28.dp))
            Spacer(Modifier.width(12.dp))
            Column {
                Text(
                    if (overdue) "Service needed!" else "Service due soon",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = color,
                )
                alerts.forEach { Text("• ${it.message}", style = MaterialTheme.typography.bodyMedium) }
            }
        }
    }
}

@Composable
private fun VehicleCard(card: VehicleCardData, onClick: () -> Unit) {
    val v = card.vehicle
    val overall = card.due.overall
    val borderColor = if (overall == DueStatus.NO_DATA) MaterialTheme.colorScheme.outlineVariant else statusColor(overall)
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        border = BorderStroke(2.dp, borderColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(48.dp).background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(vehicleIcon(v.type), contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(v.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(12.dp).background(vehicleColor(v.color), CircleShape))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            listOf(v.type.label, v.numberPlate.ifBlank { null }).filterNotNull().joinToString("  •  "),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (overall != DueStatus.NO_DATA) StatusPill(overall)
            }
            Spacer(Modifier.height(12.dp))
            Text(
                Formats.km(v.currentKm),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
            )
            Text("Current km", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            HorizontalDivider(Modifier.padding(vertical = 10.dp))
            InfoRow(
                "Last oil change",
                card.lastOil?.let { "${Formats.date(it.date)}\nat ${Formats.km(it.km)}" } ?: "Not added yet",
            )
            DueRow("Next oil change", card.due.oil)
            HorizontalDivider(Modifier.padding(vertical = 10.dp))
            InfoRow(
                "Last general service",
                card.lastService?.let { "${Formats.date(it.date)}\nat ${Formats.km(it.km)}" } ?: "Not added yet",
            )
            DueRow("Next service", card.due.service)
        }
    }
}

@Composable
fun DueRow(label: String, info: DueInfo) {
    val value = when {
        info.status == DueStatus.NO_DATA -> "Add a record to see this"
        info.dueKm == null && info.dueDate == null -> "Reminder is off"
        else -> buildString {
            val bits = listOfNotNull(info.dueKm?.let { "at ${Formats.km(it)}" }, info.dueDate?.let { "by ${Formats.date(it)}" })
            append(bits.joinToString("\nor "))
            val left = dueRemainingText(info.kmLeft, info.daysLeft)
            if (left.isNotEmpty()) append("\n").append(left)
        }
    }
    val color = if (info.status == DueStatus.NO_DATA || info.status == DueStatus.OK) Color.Unspecified else statusColor(info.status)
    InfoRow(label, value, valueColor = color)
}
