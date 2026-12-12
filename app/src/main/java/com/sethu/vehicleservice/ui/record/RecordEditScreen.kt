package com.sethu.vehicleservice.ui.record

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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SuggestionChip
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sethu.vehicleservice.data.ServiceType
import com.sethu.vehicleservice.ui.common.AppDatePickerDialog
import com.sethu.vehicleservice.ui.common.BackTopBar
import com.sethu.vehicleservice.ui.common.BigButton
import com.sethu.vehicleservice.ui.common.BigOutlinedButton
import com.sethu.vehicleservice.ui.common.ConfirmDialog
import com.sethu.vehicleservice.ui.common.EmptyState
import com.sethu.vehicleservice.ui.common.SectionTitle
import com.sethu.vehicleservice.ui.common.serviceIcon
import com.sethu.vehicleservice.ui.common.vehicleIcon
import com.sethu.vehicleservice.util.Formats

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RecordEditScreen(viewModel: RecordEditViewModel, onDone: () -> Unit, onAddVehicle: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var showDatePicker by rememberSaveable { mutableStateOf(false) }
    var confirmDelete by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(state.finished) { if (state.finished) onDone() }
    LaunchedEffect(state.message) {
        state.message?.let {
            snackbar.showSnackbar(it)
            viewModel.messageShown()
        }
    }

    Scaffold(
        topBar = {
            BackTopBar(title = if (state.isEdit) "Edit Service" else "Add Service", onBack = onDone) {
                if (state.isEdit) {
                    IconButton(onClick = { confirmDelete = true }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Delete record")
                    }
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        when {
            state.loading -> Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            state.notFound -> Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                EmptyState(Icons.AutoMirrored.Filled.ReceiptLong, "This record was not found. It may have been deleted.", actionLabel = "Go back", onAction = onDone)
            }
            state.vehicles.isEmpty() -> Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                EmptyState(Icons.Filled.TwoWheeler, "Please add a vehicle first.", actionLabel = "Add vehicle", onAction = onAddVehicle)
            }
            else -> {
                val form = state.form
                val errors = state.errors
                Column(
                    Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .imePadding()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    SectionTitle("Vehicle")
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        state.vehicles.forEach { v ->
                            FilterChip(
                                selected = form.vehicleId == v.id,
                                onClick = { viewModel.selectVehicle(v.id) },
                                label = { Text(v.name, modifier = Modifier.padding(vertical = 10.dp)) },
                                leadingIcon = { Icon(vehicleIcon(v.type), contentDescription = null, modifier = Modifier.size(FilterChipDefaults.IconSize)) },
                            )
                        }
                    }
                    errors.vehicle?.let { ErrorText(it) }

                    SectionTitle("Service type")
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        ServiceType.entries.forEach { t ->
                            FilterChip(
                                selected = form.type == t,
                                onClick = { viewModel.selectType(t) },
                                label = { Text(t.label, modifier = Modifier.padding(vertical = 10.dp)) },
                                leadingIcon = { Icon(serviceIcon(t), contentDescription = null, modifier = Modifier.size(FilterChipDefaults.IconSize)) },
                            )
                        }
                    }

                    SectionTitle("Date")
                    OutlinedButton(onClick = { showDatePicker = true }, modifier = Modifier.fillMaxWidth().height(56.dp)) {
                        Icon(Icons.Filled.CalendarMonth, contentDescription = null)
                        Spacer(Modifier.size(8.dp))
                        Text(Formats.date(form.date), style = MaterialTheme.typography.titleMedium)
                    }

                    OutlinedTextField(
                        value = form.kmText,
                        onValueChange = viewModel::setKm,
                        label = { Text("Odometer km at service") },
                        singleLine = true,
                        isError = errors.km != null,
                        supportingText = {
                            val text = errors.km ?: state.kmHint
                            if (text != null) Text(text)
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                        modifier = Modifier.fillMaxWidth(),
                    )

                    if (form.type == ServiceType.PART_CHANGE) {
                        SectionTitle("Parts changed")
                        if (form.parts.isNotEmpty()) {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                form.parts.forEach { part ->
                                    InputChip(
                                        selected = true,
                                        onClick = { viewModel.removePart(part) },
                                        label = { Text(part) },
                                        trailingIcon = { Icon(Icons.Filled.Close, contentDescription = "Remove $part", modifier = Modifier.size(18.dp)) },
                                    )
                                }
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = form.partInput,
                                onValueChange = viewModel::setPartInput,
                                label = { Text("Part name") },
                                singleLine = true,
                                isError = errors.parts != null,
                                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                                keyboardActions = KeyboardActions(onDone = { viewModel.addPart() }),
                                modifier = Modifier.weight(1f),
                            )
                            Spacer(Modifier.size(8.dp))
                            FilledTonalButton(onClick = { viewModel.addPart() }, modifier = Modifier.height(56.dp)) {
                                Icon(Icons.Filled.Add, contentDescription = null)
                                Text("Add")
                            }
                        }
                        errors.parts?.let { ErrorText(it) }
                        Text("Quick add:", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PART_SUGGESTIONS.filter { s -> form.parts.none { it.equals(s, ignoreCase = true) } }.forEach { s ->
                                SuggestionChip(onClick = { viewModel.addPart(s) }, label = { Text(s) })
                            }
                        }
                    }

                    OutlinedTextField(
                        value = form.costText,
                        onValueChange = viewModel::setCost,
                        label = { Text("Cost") },
                        prefix = { Text("₹ ") },
                        singleLine = true,
                        isError = errors.cost != null,
                        supportingText = { errors.cost?.let { Text(it) } },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = form.shop,
                        onValueChange = viewModel::setShop,
                        label = { Text("Shop / mechanic name") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = form.notes,
                        onValueChange = viewModel::setNotes,
                        label = { Text("Notes") },
                        minLines = 3,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    BigButton(
                        text = if (state.isEdit) "Save changes" else "Save",
                        icon = Icons.Filled.Check,
                        onClick = viewModel::save,
                        enabled = !state.saving,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (state.isEdit) {
                        BigOutlinedButton(
                            text = "Delete this record",
                            icon = Icons.Filled.Delete,
                            danger = true,
                            onClick = { confirmDelete = true },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    Spacer(Modifier.height(24.dp))
                }
            }
        }
    }

    if (showDatePicker) {
        AppDatePickerDialog(initial = state.form.date, onDismiss = { showDatePicker = false }, onPick = viewModel::setDate)
    }
    if (confirmDelete) {
        ConfirmDialog(
            title = "Delete this record?",
            message = "This service record will be removed for good. This can't be undone.",
            confirmText = "Delete",
            onConfirm = viewModel::delete,
            onDismiss = { confirmDelete = false },
        )
    }
}

@Composable
private fun ErrorText(text: String) {
    Text(text, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
}
