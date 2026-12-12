package com.sethu.vehicleservice.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sethu.vehicleservice.data.VehicleType
import com.sethu.vehicleservice.ui.common.BackTopBar
import com.sethu.vehicleservice.ui.common.BigButton
import com.sethu.vehicleservice.ui.common.BigOutlinedButton
import com.sethu.vehicleservice.ui.common.ConfirmDialog
import com.sethu.vehicleservice.ui.common.SectionTitle
import com.sethu.vehicleservice.ui.common.VehicleColors
import com.sethu.vehicleservice.ui.common.vehicleIcon

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VehicleEditScreen(viewModel: VehicleEditViewModel, onDone: () -> Unit, onDeleted: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var confirmDelete by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(state.finished) { if (state.finished) onDone() }
    LaunchedEffect(state.deleted) { if (state.deleted) onDeleted() }
    LaunchedEffect(state.message) {
        state.message?.let { snackbar.showSnackbar(it); viewModel.messageShown() }
    }

    Scaffold(
        topBar = {
            BackTopBar(if (state.isEdit) "Edit vehicle" else "Add vehicle", onDone) {
                if (state.isEdit) {
                    IconButton(onClick = { confirmDelete = true }) { Icon(Icons.Filled.Delete, contentDescription = "Delete vehicle") }
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        if (state.loading) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            return@Scaffold
        }
        val f = state.form
        val e = state.errors
        Column(
            Modifier.fillMaxSize().padding(padding).imePadding().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedTextField(
                value = f.name,
                onValueChange = { v -> viewModel.update { it.copy(name = v.take(40)) } },
                label = { Text("Vehicle name (e.g. Bajaj Pulsar 150)") },
                singleLine = true,
                isError = e.name != null,
                supportingText = { e.name?.let { Text(it) } },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
                modifier = Modifier.fillMaxWidth(),
            )
            SectionTitle("Type")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                VehicleType.entries.forEach { t ->
                    FilterChip(
                        selected = f.type == t,
                        onClick = { viewModel.update { it.copy(type = t) } },
                        label = { Text(t.label, modifier = Modifier.padding(vertical = 10.dp)) },
                        leadingIcon = { Icon(vehicleIcon(t), contentDescription = null, modifier = Modifier.size(FilterChipDefaults.IconSize)) },
                    )
                }
            }
            OutlinedTextField(
                value = f.numberPlate,
                onValueChange = { v -> viewModel.update { it.copy(numberPlate = v.uppercase().take(15)) } },
                label = { Text("Number plate (e.g. TN 01 AB 1234)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters, imeAction = ImeAction.Next),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = f.kmText,
                onValueChange = { v -> viewModel.update { it.copy(kmText = viewModel.digits(v, 8)) } },
                label = { Text("Current odometer km") },
                singleLine = true,
                isError = e.km != null,
                supportingText = { e.km?.let { Text(it) } },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                modifier = Modifier.fillMaxWidth(),
            )
            SectionTitle("Color")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                VehicleColors.forEach { (name, color) ->
                    FilterChip(
                        selected = f.color.equals(name, ignoreCase = true),
                        onClick = { viewModel.update { it.copy(color = name) } },
                        label = { Text(name) },
                        leadingIcon = {
                            Box(
                                Modifier.size(18.dp).background(color, CircleShape)
                                    .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape),
                            )
                        },
                    )
                }
            }

            SectionTitle("Oil change reminder")
            Text(
                "Remind me after this many km or months, whichever comes first. Use 0 to turn one off.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            IntervalRow(
                kmValue = f.oilKm, kmError = e.oilKm, onKm = { v -> viewModel.update { it.copy(oilKm = viewModel.digits(v, 6)) } },
                monthValue = f.oilMonths, monthError = e.oilMonths, onMonth = { v -> viewModel.update { it.copy(oilMonths = viewModel.digits(v, 2)) } },
            )
            SectionTitle("General service reminder")
            IntervalRow(
                kmValue = f.serviceKm, kmError = e.serviceKm, onKm = { v -> viewModel.update { it.copy(serviceKm = viewModel.digits(v, 6)) } },
                monthValue = f.serviceMonths, monthError = e.serviceMonths, onMonth = { v -> viewModel.update { it.copy(serviceMonths = viewModel.digits(v, 2)) } },
            )

            BigButton(
                text = if (state.isEdit) "Save changes" else "Save vehicle",
                icon = Icons.Filled.Check,
                onClick = viewModel::save,
                modifier = Modifier.fillMaxWidth(),
            )
            if (state.isEdit) {
                BigOutlinedButton(
                    text = "Delete this vehicle",
                    icon = Icons.Filled.Delete,
                    danger = true,
                    onClick = { confirmDelete = true },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (confirmDelete) {
        ConfirmDialog(
            title = "Delete ${state.form.name.ifBlank { "this vehicle" }}?",
            message = if (state.recordCount > 0) {
                "This vehicle and its ${state.recordCount} service records will be removed for good. This can't be undone."
            } else {
                "This vehicle will be removed for good. This can't be undone."
            },
            confirmText = "Delete",
            onConfirm = viewModel::delete,
            onDismiss = { confirmDelete = false },
        )
    }
}

@Composable
private fun IntervalRow(
    kmValue: String,
    kmError: String?,
    onKm: (String) -> Unit,
    monthValue: String,
    monthError: String?,
    onMonth: (String) -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedTextField(
            value = kmValue,
            onValueChange = onKm,
            label = { Text("Every km") },
            suffix = { Text("km") },
            singleLine = true,
            isError = kmError != null,
            supportingText = { kmError?.let { Text(it) } },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
            modifier = Modifier.weight(1f),
        )
        OutlinedTextField(
            value = monthValue,
            onValueChange = onMonth,
            label = { Text("Or months") },
            suffix = { Text("months") },
            singleLine = true,
            isError = monthError != null,
            supportingText = { monthError?.let { Text(it) } },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
            modifier = Modifier.weight(1f),
        )
    }
}
