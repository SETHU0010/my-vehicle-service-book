package com.sethu.vehicleservice.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Construction
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Handyman
import androidx.compose.material.icons.filled.Moped
import androidx.compose.material.icons.filled.OilBarrel
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sethu.vehicleservice.data.ServiceRecord
import com.sethu.vehicleservice.data.ServiceType
import com.sethu.vehicleservice.data.VehicleType
import com.sethu.vehicleservice.domain.DueStatus
import com.sethu.vehicleservice.util.Formats
import java.time.LocalDate

private const val DAY_MS = 86_400_000L

/** Vehicle paint colours offered in the vehicle form. */
val VehicleColors: List<Pair<String, Color>> = listOf(
    "Black" to Color(0xFF212121),
    "White" to Color(0xFFFAFAFA),
    "Silver" to Color(0xFFBDBDBD),
    "Grey" to Color(0xFF757575),
    "Red" to Color(0xFFD32F2F),
    "Blue" to Color(0xFF1976D2),
    "Green" to Color(0xFF388E3C),
    "Yellow" to Color(0xFFFBC02D),
    "Orange" to Color(0xFFF57C00),
    "Brown" to Color(0xFF6D4C41),
    "Purple" to Color(0xFF7B1FA2),
)

fun vehicleColor(name: String): Color =
    VehicleColors.firstOrNull { it.first.equals(name, ignoreCase = true) }?.second ?: Color(0xFF9E9E9E)

fun vehicleIcon(type: VehicleType): ImageVector = when (type) {
    VehicleType.BIKE -> Icons.Filled.TwoWheeler
    VehicleType.SCOOTY -> Icons.Filled.Moped
}

fun serviceIcon(type: ServiceType): ImageVector = when (type) {
    ServiceType.OIL_CHANGE -> Icons.Filled.OilBarrel
    ServiceType.GENERAL_SERVICE -> Icons.Filled.Build
    ServiceType.PART_CHANGE -> Icons.Filled.Handyman
    ServiceType.REPAIR -> Icons.Filled.Construction
    ServiceType.OTHER -> Icons.Filled.Description
}

@Composable
fun isDarkTheme(): Boolean = MaterialTheme.colorScheme.background.luminance() < 0.5f

@Composable
fun statusColor(status: DueStatus): Color {
    val dark = isDarkTheme()
    return when (status) {
        DueStatus.OK -> if (dark) Color(0xFF81C784) else Color(0xFF2E7D32)
        DueStatus.DUE_SOON -> if (dark) Color(0xFFFFB74D) else Color(0xFFE65100)
        DueStatus.OVERDUE -> if (dark) Color(0xFFEF9A9A) else Color(0xFFC62828)
        DueStatus.NO_DATA -> MaterialTheme.colorScheme.outline
    }
}

@Composable
fun StatusPill(status: DueStatus, modifier: Modifier = Modifier) {
    val color = statusColor(status)
    Box(
        modifier = modifier
            .background(color.copy(alpha = 0.15f), RoundedCornerShape(50))
            .border(1.dp, color, RoundedCornerShape(50))
            .padding(horizontal = 12.dp, vertical = 4.dp),
    ) {
        Text(status.label, color = color, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun StatusDot(status: DueStatus, modifier: Modifier = Modifier) {
    Box(modifier.size(12.dp).background(statusColor(status), CircleShape))
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackTopBar(title: String, onBack: () -> Unit, actions: @Composable () -> Unit = {}) {
    TopAppBar(
        title = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        navigationIcon = {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
        },
        actions = { actions() },
    )
}

@Composable
fun EmptyState(
    icon: ImageVector,
    message: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(72.dp), tint = MaterialTheme.colorScheme.outline)
        Text(
            message,
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (actionLabel != null && onAction != null) {
            BigButton(text = actionLabel, onClick = onAction)
        }
    }
}

@Composable
fun BigButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
) {
    Button(onClick = onClick, enabled = enabled, modifier = modifier.height(56.dp)) {
        if (icon != null) {
            Icon(icon, contentDescription = null)
            Spacer(Modifier.width(8.dp))
        }
        Text(text, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun BigOutlinedButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    danger: Boolean = false,
) {
    val color = if (danger) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.height(56.dp),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = color),
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null)
            Spacer(Modifier.width(8.dp))
        }
        Text(text, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun ConfirmDialog(
    title: String,
    message: String,
    confirmText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    danger: Boolean = true,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(message) },
        confirmButton = {
            TextButton(onClick = { onConfirm(); onDismiss() }) {
                Text(
                    confirmText,
                    color = if (danger) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                )
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppDatePickerDialog(initial: LocalDate, onDismiss: () -> Unit, onPick: (LocalDate) -> Unit) {
    val lastSelectable = (LocalDate.now().toEpochDay() + 1) * DAY_MS - 1
    val state = rememberDatePickerState(
        initialSelectedDateMillis = initial.toEpochDay() * DAY_MS,
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long): Boolean = utcTimeMillis <= lastSelectable
            override fun isSelectableYear(year: Int): Boolean = year <= LocalDate.now().year
        },
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                state.selectedDateMillis?.let { onPick(LocalDate.ofEpochDay(Math.floorDiv(it, DAY_MS))) }
                onDismiss()
            }) { Text("OK") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    ) {
        DatePicker(state = state)
    }
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier.padding(top = 8.dp, bottom = 4.dp),
    )
}

@Composable
fun InfoRow(label: String, value: String, modifier: Modifier = Modifier, valueColor: Color = Color.Unspecified) {
    Row(modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.Top) {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(0.45f),
        )
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = valueColor,
            modifier = Modifier.weight(0.55f),
        )
    }
}

@Composable
fun RecordCard(record: ServiceRecord, vehicleName: String?, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Card(modifier = modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.Top) {
            Box(
                Modifier.size(44.dp).background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(serviceIcon(record.type), contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        record.type.label,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                    )
                    if (record.cost > 0) {
                        Text(Formats.money(record.cost), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                }
                if (vehicleName != null) {
                    Text(vehicleName, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                }
                Text(
                    "${Formats.date(record.date)}  •  ${Formats.km(record.km)}",
                    style = MaterialTheme.typography.bodyMedium,
                )
                if (record.parts.isNotEmpty()) {
                    Text("Parts: ${record.parts.joinToString(", ")}", style = MaterialTheme.typography.bodyMedium)
                }
                if (record.shop.isNotBlank()) {
                    Text(
                        "Shop: ${record.shop}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (record.notes.isNotBlank()) {
                    Text(
                        record.notes,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/** Short text like "320 km or 25 days left" / "Overdue by 120 km". */
fun dueRemainingText(kmLeft: Int?, daysLeft: Long?): String {
    val parts = mutableListOf<String>()
    val overdue = mutableListOf<String>()
    if (kmLeft != null) {
        if (kmLeft < 0) overdue += Formats.km(-kmLeft) else parts += Formats.km(kmLeft)
    }
    if (daysLeft != null) {
        when {
            daysLeft < 0 -> overdue += "${-daysLeft} ${if (daysLeft == -1L) "day" else "days"}"
            daysLeft == 0L -> parts += "due today"
            else -> parts += "$daysLeft ${if (daysLeft == 1L) "day" else "days"}"
        }
    }
    return when {
        overdue.isNotEmpty() -> "Overdue by " + overdue.joinToString(" / ")
        "due today" in parts -> "Due today"
        parts.isEmpty() -> ""
        else -> parts.joinToString(" or ") + " left"
    }
}
