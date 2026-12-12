package com.sethu.vehicleservice.domain

import com.sethu.vehicleservice.data.ServiceRecord
import com.sethu.vehicleservice.data.ServiceType
import com.sethu.vehicleservice.data.Vehicle
import java.time.LocalDate
import java.time.temporal.ChronoUnit

enum class DueStatus(val rank: Int, val label: String) {
    NO_DATA(0, "No record"),
    OK(1, "OK"),
    DUE_SOON(2, "Due soon"),
    OVERDUE(3, "Overdue"),
}

data class DueInfo(
    val lastDate: LocalDate?,
    val lastKm: Int?,
    val dueKm: Int?,
    val dueDate: LocalDate?,
    val kmLeft: Int?,
    val daysLeft: Long?,
    val status: DueStatus,
)

data class VehicleDue(val oil: DueInfo, val service: DueInfo) {
    val overall: DueStatus get() = DueCalculator.worst(oil.status, service.status)
}

data class DueAlert(val vehicle: Vehicle, val item: String, val status: DueStatus) {
    val message: String
        get() = "${vehicle.name}: $item " + if (status == DueStatus.OVERDUE) "is overdue" else "is due soon"
}

object DueCalculator {

    const val ENGINE_OIL_PART = "Engine oil"

    /**
     * Works out when the next service is due. Whichever comes first (km or date) decides the status.
     * An interval of 0 turns that limit off.
     */
    fun calculate(
        lastDate: LocalDate?,
        lastKm: Int?,
        kmInterval: Int,
        monthInterval: Int,
        currentKm: Int,
        today: LocalDate,
        soonKm: Int,
        soonDays: Int,
    ): DueInfo {
        if (lastDate == null || lastKm == null) {
            return DueInfo(null, null, null, null, null, null, DueStatus.NO_DATA)
        }
        val dueKm = if (kmInterval > 0) lastKm + kmInterval else null
        val dueDate = if (monthInterval > 0) lastDate.plusMonths(monthInterval.toLong()) else null
        val kmLeft = dueKm?.let { it - maxOf(currentKm, lastKm) }
        val daysLeft = dueDate?.let { ChronoUnit.DAYS.between(today, it) }
        val status = when {
            dueKm == null && dueDate == null -> DueStatus.OK
            (kmLeft != null && kmLeft < 0) || (daysLeft != null && daysLeft < 0) -> DueStatus.OVERDUE
            (kmLeft != null && kmLeft <= soonKm) || (daysLeft != null && daysLeft <= soonDays) -> DueStatus.DUE_SOON
            else -> DueStatus.OK
        }
        return DueInfo(lastDate, lastKm, dueKm, dueDate, kmLeft, daysLeft, status)
    }

    private val newestFirst = compareBy<ServiceRecord>({ it.date }, { it.km }, { it.id })

    fun isOilChange(record: ServiceRecord): Boolean =
        record.type == ServiceType.OIL_CHANGE ||
            (record.type == ServiceType.PART_CHANGE && record.parts.any { it.trim().equals(ENGINE_OIL_PART, ignoreCase = true) })

    fun lastOilChange(records: List<ServiceRecord>): ServiceRecord? =
        records.filter { isOilChange(it) }.maxWithOrNull(newestFirst)

    fun lastGeneralService(records: List<ServiceRecord>): ServiceRecord? =
        records.filter { it.type == ServiceType.GENERAL_SERVICE }.maxWithOrNull(newestFirst)

    fun vehicleDue(
        vehicle: Vehicle,
        recordsOfVehicle: List<ServiceRecord>,
        today: LocalDate,
        soonKm: Int,
        soonDays: Int,
    ): VehicleDue {
        val oil = lastOilChange(recordsOfVehicle)
        val service = lastGeneralService(recordsOfVehicle)
        return VehicleDue(
            oil = calculate(oil?.date, oil?.km, vehicle.oilKmInterval, vehicle.oilMonthInterval, vehicle.currentKm, today, soonKm, soonDays),
            service = calculate(service?.date, service?.km, vehicle.serviceKmInterval, vehicle.serviceMonthInterval, vehicle.currentKm, today, soonKm, soonDays),
        )
    }

    fun alerts(
        vehicles: List<Vehicle>,
        records: List<ServiceRecord>,
        today: LocalDate,
        soonKm: Int,
        soonDays: Int,
    ): List<DueAlert> {
        val byVehicle = records.groupBy { it.vehicleId }
        return vehicles.flatMap { v ->
            val due = vehicleDue(v, byVehicle[v.id].orEmpty(), today, soonKm, soonDays)
            buildList {
                if (due.oil.status.rank >= DueStatus.DUE_SOON.rank) add(DueAlert(v, "Oil change", due.oil.status))
                if (due.service.status.rank >= DueStatus.DUE_SOON.rank) add(DueAlert(v, "General service", due.service.status))
            }
        }.sortedByDescending { it.status.rank }
    }

    fun worst(a: DueStatus, b: DueStatus): DueStatus = if (a.rank >= b.rank) a else b
}
