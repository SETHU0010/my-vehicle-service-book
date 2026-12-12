package com.sethu.vehicleservice.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sethu.vehicleservice.data.ServiceRecord
import com.sethu.vehicleservice.data.SettingsRepository
import com.sethu.vehicleservice.data.Vehicle
import com.sethu.vehicleservice.data.VehicleRepository
import com.sethu.vehicleservice.domain.DueAlert
import com.sethu.vehicleservice.domain.DueCalculator
import com.sethu.vehicleservice.domain.VehicleDue
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate

data class VehicleCardData(
    val vehicle: Vehicle,
    val due: VehicleDue,
    val lastOil: ServiceRecord?,
    val lastService: ServiceRecord?,
)

data class HomeUiState(
    val loading: Boolean = true,
    val cards: List<VehicleCardData> = emptyList(),
    val alerts: List<DueAlert> = emptyList(),
)

class HomeViewModel(repository: VehicleRepository, settings: SettingsRepository) : ViewModel() {
    val state: StateFlow<HomeUiState> = combine(repository.vehicles, repository.records, settings.settings) { vehicles, records, s ->
        val today = LocalDate.now()
        val byVehicle = records.groupBy { it.vehicleId }
        HomeUiState(
            loading = false,
            cards = vehicles.map { v ->
                val list = byVehicle[v.id].orEmpty()
                VehicleCardData(
                    vehicle = v,
                    due = DueCalculator.vehicleDue(v, list, today, s.soonKm, s.soonDays),
                    lastOil = DueCalculator.lastOilChange(list),
                    lastService = DueCalculator.lastGeneralService(list),
                )
            },
            alerts = DueCalculator.alerts(vehicles, records, today, s.soonKm, s.soonDays),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())
}
