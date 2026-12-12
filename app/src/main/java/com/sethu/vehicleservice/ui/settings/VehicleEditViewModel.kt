package com.sethu.vehicleservice.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sethu.vehicleservice.data.Vehicle
import com.sethu.vehicleservice.data.VehicleRepository
import com.sethu.vehicleservice.data.VehicleType
import com.sethu.vehicleservice.domain.KmValidator
import com.sethu.vehicleservice.util.Formats
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class VehicleForm(
    val name: String = "",
    val type: VehicleType = VehicleType.BIKE,
    val numberPlate: String = "",
    val kmText: String = "0",
    val color: String = "Black",
    val oilKm: String = Vehicle.DEFAULT_OIL_KM.toString(),
    val oilMonths: String = Vehicle.DEFAULT_OIL_MONTHS.toString(),
    val serviceKm: String = Vehicle.DEFAULT_SERVICE_KM.toString(),
    val serviceMonths: String = Vehicle.DEFAULT_SERVICE_MONTHS.toString(),
)

data class VehicleFormErrors(
    val name: String? = null,
    val km: String? = null,
    val oilKm: String? = null,
    val oilMonths: String? = null,
    val serviceKm: String? = null,
    val serviceMonths: String? = null,
) {
    val any get() = listOf(name, km, oilKm, oilMonths, serviceKm, serviceMonths).any { it != null }
}

data class VehicleEditUiState(
    val loading: Boolean = true,
    val isEdit: Boolean = false,
    val form: VehicleForm = VehicleForm(),
    val errors: VehicleFormErrors = VehicleFormErrors(),
    val recordCount: Int = 0,
    val finished: Boolean = false,
    val deleted: Boolean = false,
    val message: String? = null,
)

class VehicleEditViewModel(private val repository: VehicleRepository, private val vehicleId: Long) : ViewModel() {
    private val _state = MutableStateFlow(VehicleEditUiState())
    val state: StateFlow<VehicleEditUiState> = _state.asStateFlow()
    private var original: Vehicle? = null

    init {
        viewModelScope.launch {
            val v = if (vehicleId > 0) repository.getVehicle(vehicleId) else null
            original = v
            if (v == null) {
                _state.update { it.copy(loading = false) }
            } else {
                _state.update {
                    it.copy(
                        loading = false,
                        isEdit = true,
                        recordCount = repository.getRecordsFor(v.id).size,
                        form = VehicleForm(
                            name = v.name,
                            type = v.type,
                            numberPlate = v.numberPlate,
                            kmText = v.currentKm.toString(),
                            color = v.color,
                            oilKm = v.oilKmInterval.toString(),
                            oilMonths = v.oilMonthInterval.toString(),
                            serviceKm = v.serviceKmInterval.toString(),
                            serviceMonths = v.serviceMonthInterval.toString(),
                        ),
                    )
                }
            }
        }
    }

    fun update(block: (VehicleForm) -> VehicleForm) =
        _state.update { it.copy(form = block(it.form), errors = VehicleFormErrors()) }

    fun digits(text: String, max: Int = 7) = text.filter { it.isDigit() }.take(max)

    fun messageShown() = _state.update { it.copy(message = null) }

    private fun checkInterval(text: String, max: Int, unit: String): String? {
        val n = text.toIntOrNull()
        return when {
            text.isBlank() -> "Please enter a number (0 turns it off)."
            n == null || n < 0 -> "Please enter a valid number."
            n > max -> "Please enter $max $unit or less."
            else -> null
        }
    }

    fun save() {
        val f = _state.value.form
        val km = f.kmText.toIntOrNull()
        val errors = VehicleFormErrors(
            name = if (f.name.isBlank()) "Please enter a name for the vehicle." else null,
            km = when {
                f.kmText.isBlank() -> "Please enter the current km (use 0 if not known)."
                km == null || km < 0 -> "Please enter a valid number, like 12500."
                km > KmValidator.MAX_KM -> "That km looks too big. Please check it."
                else -> null
            },
            oilKm = checkInterval(f.oilKm, 100_000, "km"),
            oilMonths = checkInterval(f.oilMonths, 60, "months"),
            serviceKm = checkInterval(f.serviceKm, 100_000, "km"),
            serviceMonths = checkInterval(f.serviceMonths, 60, "months"),
        )
        if (errors.any) {
            _state.update { it.copy(errors = errors, message = "Please fix the highlighted fields.") }
            return
        }
        viewModelScope.launch {
            try {
                val old = original
                if (old != null) {
                    val maxRecord = repository.maxRecordKm(old.id) ?: 0
                    if (km!! < maxRecord) {
                        val msg = "Km can't be less than your latest service record (${Formats.km(maxRecord)})."
                        _state.update { it.copy(errors = errors.copy(km = msg), message = msg) }
                        return@launch
                    }
                }
                val vehicle = Vehicle(
                    id = old?.id ?: 0,
                    name = f.name.trim(),
                    type = f.type,
                    numberPlate = f.numberPlate.trim().uppercase(),
                    currentKm = km!!,
                    color = f.color,
                    oilKmInterval = f.oilKm.toInt(),
                    oilMonthInterval = f.oilMonths.toInt(),
                    serviceKmInterval = f.serviceKm.toInt(),
                    serviceMonthInterval = f.serviceMonths.toInt(),
                    createdAt = old?.createdAt ?: System.currentTimeMillis(),
                )
                if (old != null) repository.updateVehicle(vehicle) else repository.addVehicle(vehicle)
                _state.update { it.copy(finished = true) }
            } catch (e: Exception) {
                _state.update { it.copy(message = "Sorry, the vehicle could not be saved. Please try again.") }
            }
        }
    }

    fun delete() {
        val v = original ?: return
        viewModelScope.launch {
            try {
                repository.deleteVehicle(v)
                _state.update { it.copy(deleted = true) }
            } catch (e: Exception) {
                _state.update { it.copy(message = "Sorry, the vehicle could not be deleted. Please try again.") }
            }
        }
    }
}
