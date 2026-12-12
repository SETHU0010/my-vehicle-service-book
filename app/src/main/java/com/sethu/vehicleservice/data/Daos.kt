package com.sethu.vehicleservice.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface VehicleDao {
    @Query("SELECT * FROM vehicles ORDER BY id")
    fun observeAll(): Flow<List<Vehicle>>

    @Query("SELECT * FROM vehicles ORDER BY id")
    suspend fun getAll(): List<Vehicle>

    @Query("SELECT * FROM vehicles WHERE id = :id")
    fun observe(id: Long): Flow<Vehicle?>

    @Query("SELECT * FROM vehicles WHERE id = :id")
    suspend fun get(id: Long): Vehicle?

    @Insert
    suspend fun insert(vehicle: Vehicle): Long

    @Update
    suspend fun update(vehicle: Vehicle)

    @Delete
    suspend fun delete(vehicle: Vehicle)

    @Query("UPDATE vehicles SET currentKm = :km WHERE id = :id")
    suspend fun updateKm(id: Long, km: Int)

    @Query("DELETE FROM vehicles")
    suspend fun deleteAll()
}

@Dao
interface ServiceRecordDao {
    @Query("SELECT * FROM service_records ORDER BY date DESC, km DESC, id DESC")
    fun observeAll(): Flow<List<ServiceRecord>>

    @Query("SELECT * FROM service_records ORDER BY date DESC, km DESC, id DESC")
    suspend fun getAll(): List<ServiceRecord>

    @Query("SELECT * FROM service_records WHERE vehicleId = :vehicleId ORDER BY date DESC, km DESC, id DESC")
    fun observeForVehicle(vehicleId: Long): Flow<List<ServiceRecord>>

    @Query("SELECT * FROM service_records WHERE vehicleId = :vehicleId ORDER BY date DESC, km DESC, id DESC")
    suspend fun getForVehicle(vehicleId: Long): List<ServiceRecord>

    @Query("SELECT * FROM service_records WHERE id = :id")
    suspend fun get(id: Long): ServiceRecord?

    @Query("SELECT MAX(km) FROM service_records WHERE vehicleId = :vehicleId")
    suspend fun maxKm(vehicleId: Long): Int?

    @Insert
    suspend fun insert(record: ServiceRecord): Long

    @Update
    suspend fun update(record: ServiceRecord)

    @Delete
    suspend fun delete(record: ServiceRecord)

    @Query("DELETE FROM service_records")
    suspend fun deleteAll()
}
