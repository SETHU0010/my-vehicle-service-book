package com.sethu.vehicleservice.ui.vehicle

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sethu.vehicleservice.data.ServiceRecord
import com.sethu.vehicleservice.data.ServiceType
import com.sethu.vehicleservice.data.SettingsRepository
import com.sethu.vehicleservice.data.Vehicle
import com.sethu.vehicleservice.data.VehicleRepository
import com.sethu.vehicleservice.domain.DueCalculator
import com.sethu.vehicleservice.domain.KmValidator
import com.sethu.vehicleservice.domain.VehicleDue
import com.sethu.vehicleservice.util.Formats
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

data class PartChange(val name: String, val date: LocalDate, val km: Int)

data class VehicleDetailUiState(
    val loading: Boolean = true,
    val vehicle: Vehicle? = null,
    val due: VehicleDue? = null,
    val allRecords: List<ServiceRecord> = emptyList(),
    val records: List<ServiceRecord> = emptyList(),
    val typeFilter: ServiceType? = null,
    val totalAllTime: Double = 0.0,
    val totalThisYear: Double = 0.0,
    val parts: List<PartChange> = emptyList(),
)

class VehicleDetailViewModel(
    private val repository: VehicleRepository,
    settings: SettingsRepository,
    private val vehicleId: Long,
) : ViewModel() {
    private val typeFilter = MutableStateFlow<ServiceType?>(null)

    private val _kmError = MutableStateFlow<String?>(null)
    val kmError: StateFlow<String?> = _kmError.asStateFlow()

    val state: StateFlow<VehicleDetailUiState> = combine(
        repository.vehicle(vehicleId),
        repository.recordsFor(vehicleId),
        settings.settings,
        typeFilter,
    ) { vehicle, records, s, tf ->
        val year = LocalDate.now().year
        VehicleDetailUiState(
            loading = false,
            vehicle = vehicle,
            due = vehicle?.let { DueCalculator.vehicleDue(it, records, LocalDate.now(), s.soonKm, s.soonDays) },
            allRecords = records,
            records = if (tf == null) records else records.filter { it.type == tf },
            typeFilter = tf,
            totalAllTime = records.sumOf { it.cost },
            totalThisYear = records.filter { it.date.year == year }.sumOf { it.cost },
            parts = records.flatMap { r -> r.parts.map { PartChange(it, r.date, r.km) } },
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), VehicleDetailUiState())

    fun setTypeFilter(type: ServiceType?) { typeFilter.value = type }

    fun clearKmError() { _kmError.value = null }

    /** Returns true through [onSuccess] when the km was saved. */
    fun updateKm(text: String, onSuccess: () -> Unit) {
        val km = text.trim().replace(",", "").toIntOrNull()
        when {
            text.isBlank() -> { _kmError.value = "Please enter the km reading."; return }
            km == null || km < 0 -> { _kmError.value = "Please enter a valid number, like 12500."; return }
            km > KmValidator.MAX_KM -> { _kmError.value = "That km looks too big. Please check it."; return }
        }
        viewModelScope.launch {
            val maxRecord = repository.maxRecordKm(vehicleId) ?: 0
            if (km!! < maxRecord) {
                _kmError.value = "Km can't be less than your latest service record (${Formats.km(maxRecord)})."
            } else {
                repository.updateCurrentKm(vehicleId, km)
                _kmError.value = null
                onSuccess()
            }
        }
    }
}
