package com.sethu.vehicleservice.ui.record

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sethu.vehicleservice.data.ServiceRecord
import com.sethu.vehicleservice.data.ServiceType
import com.sethu.vehicleservice.data.Vehicle
import com.sethu.vehicleservice.data.VehicleRepository
import com.sethu.vehicleservice.domain.KmValidator
import com.sethu.vehicleservice.util.Formats
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

val PART_SUGGESTIONS = listOf(
    "Engine oil", "Brake shoe", "Brake pad", "Chain sprocket kit", "Battery", "Front tyre", "Rear tyre",
    "Clutch plate", "Air filter", "Spark plug", "Clutch cable", "Accelerator cable", "Headlight bulb", "Mirror",
)

data class RecordForm(
    val vehicleId: Long? = null,
    val type: ServiceType = ServiceType.OIL_CHANGE,
    val date: LocalDate = LocalDate.now(),
    val kmText: String = "",
    val parts: List<String> = emptyList(),
    val partInput: String = "",
    val costText: String = "",
    val shop: String = "",
    val notes: String = "",
)

data class RecordErrors(
    val vehicle: String? = null,
    val km: String? = null,
    val parts: String? = null,
    val cost: String? = null,
) {
    val any: Boolean get() = vehicle != null || km != null || parts != null || cost != null
}

data class RecordEditUiState(
    val loading: Boolean = true,
    val isEdit: Boolean = false,
    val notFound: Boolean = false,
    val vehicles: List<Vehicle> = emptyList(),
    val form: RecordForm = RecordForm(),
    val errors: RecordErrors = RecordErrors(),
    val kmHint: String? = null,
    val saving: Boolean = false,
    val finished: Boolean = false,
    val message: String? = null,
)

class RecordEditViewModel(
    private val repository: VehicleRepository,
    private val recordId: Long,
    private val presetVehicleId: Long,
) : ViewModel() {
    private val _state = MutableStateFlow(RecordEditUiState())
    val state: StateFlow<RecordEditUiState> = _state.asStateFlow()

    private var original: ServiceRecord? = null
    private var kmPrefilled = false

    init {
        viewModelScope.launch {
            val vehicles = repository.getVehicles()
            if (recordId > 0) {
                val record = repository.getRecord(recordId)
                if (record == null) {
                    _state.update { it.copy(loading = false, notFound = true, vehicles = vehicles) }
                    return@launch
                }
                original = record
                _state.update {
                    it.copy(
                        loading = false,
                        isEdit = true,
                        vehicles = vehicles,
                        form = RecordForm(
                            vehicleId = record.vehicleId,
                            type = record.type,
                            date = record.date,
                            kmText = record.km.toString(),
                            parts = record.parts,
                            costText = if (record.cost > 0) Formats.plainAmount(record.cost) else "",
                            shop = record.shop,
                            notes = record.notes,
                        ),
                    )
                }
            } else {
                val vehicle = vehicles.firstOrNull { it.id == presetVehicleId } ?: vehicles.firstOrNull()
                kmPrefilled = vehicle != null && vehicle.currentKm > 0
                _state.update {
                    it.copy(
                        loading = false,
                        vehicles = vehicles,
                        form = RecordForm(
                            vehicleId = vehicle?.id,
                            kmText = if (kmPrefilled) vehicle!!.currentKm.toString() else "",
                        ),
                    )
                }
            }
            refreshHint()
        }
    }

    private fun updateForm(block: (RecordForm) -> RecordForm) = _state.update { it.copy(form = block(it.form)) }

    fun selectVehicle(id: Long) {
        val vehicle = _state.value.vehicles.firstOrNull { it.id == id } ?: return
        updateForm { f ->
            val km = if (!_state.value.isEdit && (kmPrefilled || f.kmText.isBlank())) {
                kmPrefilled = vehicle.currentKm > 0
                if (vehicle.currentKm > 0) vehicle.currentKm.toString() else ""
            } else f.kmText
            f.copy(vehicleId = id, kmText = km)
        }
        _state.update { it.copy(errors = it.errors.copy(vehicle = null, km = null)) }
        refreshHint()
    }

    fun selectType(type: ServiceType) {
        updateForm { it.copy(type = type) }
        _state.update { it.copy(errors = it.errors.copy(parts = null)) }
    }

    fun setDate(date: LocalDate) {
        updateForm { it.copy(date = date) }
        _state.update { it.copy(errors = it.errors.copy(km = null)) }
    }

    fun setKm(text: String) {
        kmPrefilled = false
        updateForm { it.copy(kmText = text.filter { c -> c.isDigit() }.take(8)) }
        _state.update { it.copy(errors = it.errors.copy(km = null)) }
    }

    fun setPartInput(text: String) = updateForm { it.copy(partInput = text.take(60)) }

    fun addPart(name: String = _state.value.form.partInput) {
        val clean = name.trim().replace(Regex("\\s+"), " ")
        if (clean.isEmpty()) return
        updateForm { f ->
            val exists = f.parts.any { it.equals(clean, ignoreCase = true) }
            f.copy(parts = if (exists) f.parts else f.parts + clean, partInput = if (name == f.partInput) "" else f.partInput)
        }
        _state.update { it.copy(errors = it.errors.copy(parts = null)) }
    }

    fun removePart(name: String) = updateForm { f -> f.copy(parts = f.parts - name) }

    fun setCost(text: String) {
        val filtered = buildString {
            var dot = false
            for (c in text) {
                if (c.isDigit()) append(c) else if (c == '.' && !dot) { append(c); dot = true }
            }
        }.take(10)
        updateForm { it.copy(costText = filtered) }
        _state.update { it.copy(errors = it.errors.copy(cost = null)) }
    }

    fun setShop(text: String) = updateForm { it.copy(shop = text.take(80)) }
    fun setNotes(text: String) = updateForm { it.copy(notes = text.take(1000)) }
    fun messageShown() = _state.update { it.copy(message = null) }

    private fun refreshHint() {
        val vehicleId = _state.value.form.vehicleId ?: run { _state.update { it.copy(kmHint = null) }; return }
        viewModelScope.launch {
            val vehicle = repository.getVehicle(vehicleId)
            val last = repository.getRecordsFor(vehicleId).firstOrNull { it.id != original?.id }
            val hint = buildList {
                if (vehicle != null) add("Current km: ${Formats.km(vehicle.currentKm)}")
                if (last != null) add("Last record: ${Formats.km(last.km)} on ${Formats.date(last.date)}")
            }.joinToString("\n").ifBlank { null }
            _state.update { it.copy(kmHint = hint) }
        }
    }

    fun save() {
        val s = _state.value
        if (s.saving) return
        var form = s.form
        if (form.type == ServiceType.PART_CHANGE && form.partInput.isNotBlank()) {
            addPart()
            form = _state.value.form
        }
        val km = form.kmText.trim().toIntOrNull()
        val costValue = form.costText.trim().takeIf { it.isNotEmpty() }?.toDoubleOrNull()
        var errors = RecordErrors(
            vehicle = if (form.vehicleId == null) "Please choose a vehicle." else null,
            km = when {
                form.kmText.isBlank() -> "Please enter the km reading at the time of service."
                km == null -> "Please enter a valid number, like 12500."
                km > KmValidator.MAX_KM -> "That km looks too big. Please check it."
                else -> null
            },
            parts = if (form.type == ServiceType.PART_CHANGE && form.parts.isEmpty()) "Please add at least one part name." else null,
            cost = when {
                form.costText.isBlank() -> null
                costValue == null || costValue < 0 -> "Please enter a valid amount, like 450."
                costValue > 10_000_000 -> "That amount looks too big. Please check it."
                else -> null
            },
        )
        if (errors.any) {
            _state.update { it.copy(errors = errors, message = "Please fix the highlighted fields.") }
            return
        }
        val vehicleId = form.vehicleId!!
        _state.update { it.copy(saving = true) }
        viewModelScope.launch {
            try {
                val others = repository.getRecordsFor(vehicleId).filter { it.id != original?.id }
                val kmError = KmValidator.validate(km!!, form.date, others)
                if (kmError != null) {
                    errors = errors.copy(km = kmError)
                    _state.update { it.copy(errors = errors, saving = false, message = kmError) }
                    return@launch
                }
                repository.saveRecord(
                    ServiceRecord(
                        id = original?.id ?: 0,
                        vehicleId = vehicleId,
                        type = form.type,
                        date = form.date,
                        km = km,
                        parts = if (form.type == ServiceType.PART_CHANGE) form.parts else emptyList(),
                        cost = costValue ?: 0.0,
                        shop = form.shop.trim(),
                        notes = form.notes.trim(),
                    ),
                )
                _state.update { it.copy(saving = false, finished = true) }
            } catch (e: Exception) {
                _state.update { it.copy(saving = false, message = "Sorry, the record could not be saved. Please try again.") }
            }
        }
    }

    fun delete() {
        val record = original ?: return
        viewModelScope.launch {
            try {
                repository.deleteRecord(record)
                _state.update { it.copy(finished = true) }
            } catch (e: Exception) {
                _state.update { it.copy(message = "Sorry, the record could not be deleted. Please try again.") }
            }
        }
    }
}
