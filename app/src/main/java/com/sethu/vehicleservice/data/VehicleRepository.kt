package com.sethu.vehicleservice.data

import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow

class VehicleRepository(private val db: AppDatabase) {
    private val vehicleDao = db.vehicleDao()
    private val recordDao = db.serviceRecordDao()

    val vehicles: Flow<List<Vehicle>> = vehicleDao.observeAll()
    val records: Flow<List<ServiceRecord>> = recordDao.observeAll()

    fun vehicle(id: Long): Flow<Vehicle?> = vehicleDao.observe(id)
    fun recordsFor(vehicleId: Long): Flow<List<ServiceRecord>> = recordDao.observeForVehicle(vehicleId)

    suspend fun getVehicles(): List<Vehicle> = vehicleDao.getAll()
    suspend fun getVehicle(id: Long): Vehicle? = vehicleDao.get(id)
    suspend fun getAllRecords(): List<ServiceRecord> = recordDao.getAll()
    suspend fun getRecordsFor(vehicleId: Long): List<ServiceRecord> = recordDao.getForVehicle(vehicleId)
    suspend fun getRecord(id: Long): ServiceRecord? = recordDao.get(id)
    suspend fun maxRecordKm(vehicleId: Long): Int? = recordDao.maxKm(vehicleId)

    suspend fun addVehicle(vehicle: Vehicle): Long = vehicleDao.insert(vehicle.copy(id = 0))
    suspend fun updateVehicle(vehicle: Vehicle) = vehicleDao.update(vehicle)
    suspend fun deleteVehicle(vehicle: Vehicle) = vehicleDao.delete(vehicle)
    suspend fun updateCurrentKm(vehicleId: Long, km: Int) = vehicleDao.updateKm(vehicleId, km)

    /** Saves a record and moves the vehicle's odometer forward if this record has a higher reading. */
    suspend fun saveRecord(record: ServiceRecord): Long = db.withTransaction {
        val id = if (record.id == 0L) {
            recordDao.insert(record)
        } else {
            recordDao.update(record)
            record.id
        }
        val vehicle = vehicleDao.get(record.vehicleId)
        if (vehicle != null && record.km > vehicle.currentKm) {
            vehicleDao.updateKm(vehicle.id, record.km)
        }
        id
    }

    suspend fun deleteRecord(record: ServiceRecord) = recordDao.delete(record)

    suspend fun seedIfNeeded(settings: SettingsRepository) {
        if (settings.seeded) return
        if (vehicleDao.getAll().isEmpty()) {
            listOf(
                Vehicle(name = "Bajaj Pulsar 150", type = VehicleType.BIKE, color = "Black"),
                Vehicle(name = "Bike 2", type = VehicleType.BIKE, color = "Red"),
                Vehicle(name = "Scooty", type = VehicleType.SCOOTY, color = "White"),
            ).forEach { vehicleDao.insert(it) }
        }
        settings.seeded = true
    }

    /** Replaces or merges data from a backup. Returns counts of (vehicles added, records added). */
    suspend fun importBackup(vehicles: List<Vehicle>, records: List<ServiceRecord>, replace: Boolean): Pair<Int, Int> =
        db.withTransaction {
            if (replace) {
                recordDao.deleteAll()
                vehicleDao.deleteAll()
            }
            val existing = vehicleDao.getAll()
            val idMap = mutableMapOf<Long, Long>()
            var vehiclesAdded = 0
            for (v in vehicles) {
                val match = if (replace) null else existing.firstOrNull {
                    it.name.trim().equals(v.name.trim(), ignoreCase = true) &&
                        it.numberPlate.trim().equals(v.numberPlate.trim(), ignoreCase = true)
                }
                if (match != null) {
                    idMap[v.id] = match.id
                    if (v.currentKm > match.currentKm) vehicleDao.updateKm(match.id, v.currentKm)
                } else {
                    idMap[v.id] = vehicleDao.insert(v.copy(id = 0))
                    vehiclesAdded++
                }
            }
            var recordsAdded = 0
            val currentRecords = if (replace) emptyList() else recordDao.getAll()
            for (r in records) {
                val newVehicleId = idMap[r.vehicleId] ?: continue
                val duplicate = currentRecords.any {
                    it.vehicleId == newVehicleId && it.type == r.type && it.date == r.date &&
                        it.km == r.km && it.cost == r.cost
                }
                if (!duplicate) {
                    recordDao.insert(r.copy(id = 0, vehicleId = newVehicleId))
                    recordsAdded++
                    val vehicle = vehicleDao.get(newVehicleId)
                    if (vehicle != null && r.km > vehicle.currentKm) vehicleDao.updateKm(newVehicleId, r.km)
                }
            }
            vehiclesAdded to recordsAdded
        }
}
