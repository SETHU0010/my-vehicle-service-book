package com.sethu.vehicleservice.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDate

enum class VehicleType(val label: String) {
    BIKE("Bike"),
    SCOOTY("Scooty");

    companion object {
        fun fromName(name: String?): VehicleType =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) || it.label.equals(name, ignoreCase = true) } ?: BIKE
    }
}

enum class ServiceType(val label: String) {
    OIL_CHANGE("Oil Change"),
    GENERAL_SERVICE("General Service"),
    PART_CHANGE("Accessory or Part Change"),
    REPAIR("Repair"),
    OTHER("Other");

    companion object {
        fun fromName(name: String?): ServiceType =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) || it.label.equals(name, ignoreCase = true) } ?: OTHER
    }
}

@Entity(tableName = "vehicles")
data class Vehicle(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val type: VehicleType = VehicleType.BIKE,
    val numberPlate: String = "",
    val currentKm: Int = 0,
    val color: String = "Black",
    val oilKmInterval: Int = DEFAULT_OIL_KM,
    val oilMonthInterval: Int = DEFAULT_OIL_MONTHS,
    val serviceKmInterval: Int = DEFAULT_SERVICE_KM,
    val serviceMonthInterval: Int = DEFAULT_SERVICE_MONTHS,
    val createdAt: Long = System.currentTimeMillis(),
) {
    companion object {
        const val DEFAULT_OIL_KM = 2500
        const val DEFAULT_OIL_MONTHS = 3
        const val DEFAULT_SERVICE_KM = 5000
        const val DEFAULT_SERVICE_MONTHS = 6
    }
}

@Entity(
    tableName = "service_records",
    foreignKeys = [
        ForeignKey(
            entity = Vehicle::class,
            parentColumns = ["id"],
            childColumns = ["vehicleId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("vehicleId")],
)
data class ServiceRecord(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val vehicleId: Long,
    val type: ServiceType,
    val date: LocalDate,
    val km: Int,
    val parts: List<String> = emptyList(),
    val cost: Double = 0.0,
    val shop: String = "",
    val notes: String = "",
)
