package com.sethu.vehicleservice.ui.history

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.sethu.vehicleservice.data.ServiceRecord
import com.sethu.vehicleservice.data.ServiceType
import com.sethu.vehicleservice.data.Vehicle
import com.sethu.vehicleservice.data.VehicleRepository
import com.sethu.vehicleservice.ui.common.EmptyState
import com.sethu.vehicleservice.ui.common.RecordCard
import com.sethu.vehicleservice.util.Formats
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class HistoryUiState(
    val loading: Boolean = true,
    val vehicles: List<Vehicle> = emptyList(),
    val allCount: Int = 0,
    val records: List<ServiceRecord> = emptyList(),
    val vehicleFilter: Long? = null,
    val typeFilter: ServiceType? = null,
) {
    val total: Double get() = records.sumOf { it.cost }
}

class HistoryViewModel(repository: VehicleRepository) : ViewModel() {
    private val vehicleFilter = MutableStateFlow<Long?>(null)
    private val typeFilter = MutableStateFlow<ServiceType?>(null)

    val state: StateFlow<HistoryUiState> =
        combine(repository.vehicles, repository.records, vehicleFilter, typeFilter) { vehicles, records, vf, tf ->
            val validVf = vf?.takeIf { id -> vehicles.any { it.id == id } }
            HistoryUiState(
                loading = false,
                vehicles = vehicles,
                allCount = records.size,
                records = records.filter { (validVf == null || it.vehicleId == validVf) && (tf == null || it.type == tf) },
                vehicleFilter = validVf,
                typeFilter = tf,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HistoryUiState())

    fun setVehicleFilter(id: Long?) { vehicleFilter.value = id }
    fun setTypeFilter(type: ServiceType?) { typeFilter.value = type }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    viewModel: HistoryViewModel,
    bottomBar: @Composable () -> Unit,
    onAddRecord: () -> Unit,
    onOpenRecord: (Long) -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val names = state.vehicles.associate { it.id to it.name }
    Scaffold(
        topBar = { TopAppBar(title = { Text("Service History") }) },
        bottomBar = bottomBar,
        floatingActionButton = {
            if (state.vehicles.isNotEmpty()) {
                ExtendedFloatingActionButton(
                    onClick = onAddRecord,
                    icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                    text = { Text("Add Service") },
                )
            }
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            if (state.allCount > 0) {
                Row(
                    Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = state.vehicleFilter == null,
                        onClick = { viewModel.setVehicleFilter(null) },
                        label = { Text("All vehicles") },
                    )
                    state.vehicles.forEach { v ->
                        FilterChip(
                            selected = state.vehicleFilter == v.id,
                            onClick = { viewModel.setVehicleFilter(v.id) },
                            label = { Text(v.name) },
                        )
                    }
                }
                TypeFilterRow(state.typeFilter, viewModel::setTypeFilter)
                Text(
                    "${state.records.size} records  •  Total ${Formats.money(state.total)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                )
            }
            when {
                state.loading -> Unit
                state.allCount == 0 -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    EmptyState(
                        icon = Icons.AutoMirrored.Filled.ReceiptLong,
                        message = "No service records yet. Tap + to add one.",
                    )
                }
                state.records.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    EmptyState(icon = Icons.AutoMirrored.Filled.ReceiptLong, message = "No records match this filter.")
                }
                else -> LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(state.records, key = { it.id }) { r ->
                        RecordCard(r, vehicleName = names[r.vehicleId], onClick = { onOpenRecord(r.id) })
                    }
                }
            }
        }
    }
}

@Composable
fun TypeFilterRow(selected: ServiceType?, onSelect: (ServiceType?) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        FilterChip(selected = selected == null, onClick = { onSelect(null) }, label = { Text("All types") })
        ServiceType.entries.forEach { t ->
            FilterChip(selected = selected == t, onClick = { onSelect(t) }, label = { Text(t.label) })
        }
    }
}
