package com.sethu.vehicleservice.data

import android.content.Context
import android.net.Uri
import com.sethu.vehicleservice.util.Formats
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

data class BackupData(val vehicles: List<Vehicle>, val records: List<ServiceRecord>)

class BackupManager(context: Context, private val repository: VehicleRepository) {
    private val resolver = context.applicationContext.contentResolver

    /** Writes all data as JSON. Returns the number of service records saved. */
    suspend fun exportJson(uri: Uri): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val vehicles = repository.getVehicles()
            val records = repository.getAllRecords()
            val root = JSONObject()
                .put("app", "My Vehicle Service Book")
                .put("formatVersion", FORMAT_VERSION)
                .put("exportedAt", System.currentTimeMillis())
                .put("vehicles", JSONArray().apply { vehicles.forEach { put(vehicleToJson(it)) } })
                .put("records", JSONArray().apply { records.forEach { put(recordToJson(it)) } })
            val stream = resolver.openOutputStream(uri) ?: error("Could not open file")
            stream.bufferedWriter(Charsets.UTF_8).use { it.write(root.toString(2)) }
            records.size
        }
    }

    /** Reads and checks a backup file without changing anything. */
    suspend fun readBackup(uri: Uri): Result<BackupData> = withContext(Dispatchers.IO) {
        runCatching {
            val text = (resolver.openInputStream(uri) ?: error("Could not open file"))
                .bufferedReader(Charsets.UTF_8).use { it.readText() }
            parse(text)
        }
    }

    suspend fun importData(data: BackupData, replace: Boolean): Pair<Int, Int> =
        repository.importBackup(data.vehicles, data.records, replace)

    /** Writes service history as CSV. Returns the number of rows written. */
    suspend fun exportCsv(uri: Uri): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val vehicles = repository.getVehicles().associateBy { it.id }
            val records = repository.getAllRecords()
            val sb = StringBuilder()
            sb.append('﻿') // BOM so Excel shows the ₹ sign correctly
            sb.append(listOf("Vehicle", "Number plate", "Service type", "Date", "Km", "Parts", "Cost (Rs)", "Shop / mechanic", "Notes")
                .joinToString(",") { csv(it) }).append("\r\n")
            for (r in records) {
                val v = vehicles[r.vehicleId]
                sb.append(
                    listOf(
                        v?.name.orEmpty(),
                        v?.numberPlate.orEmpty(),
                        r.type.label,
                        Formats.date(r.date),
                        r.km.toString(),
                        r.parts.joinToString("; "),
                        Formats.plainAmount(r.cost),
                        r.shop,
                        r.notes,
                    ).joinToString(",") { csv(it) },
                ).append("\r\n")
            }
            val stream = resolver.openOutputStream(uri) ?: error("Could not open file")
            stream.bufferedWriter(Charsets.UTF_8).use { it.write(sb.toString()) }
            records.size
        }
    }

    private fun csv(value: String): String {
        val needsQuotes = value.any { it == ',' || it == '"' || it == '\n' || it == '\r' }
        val escaped = value.replace("\"", "\"\"")
        return if (needsQuotes) "\"$escaped\"" else escaped
    }

    private fun vehicleToJson(v: Vehicle) = JSONObject()
        .put("id", v.id)
        .put("name", v.name)
        .put("type", v.type.name)
        .put("numberPlate", v.numberPlate)
        .put("currentKm", v.currentKm)
        .put("color", v.color)
        .put("oilKmInterval", v.oilKmInterval)
        .put("oilMonthInterval", v.oilMonthInterval)
        .put("serviceKmInterval", v.serviceKmInterval)
        .put("serviceMonthInterval", v.serviceMonthInterval)
        .put("createdAt", v.createdAt)

    private fun recordToJson(r: ServiceRecord) = JSONObject()
        .put("id", r.id)
        .put("vehicleId", r.vehicleId)
        .put("type", r.type.name)
        .put("date", r.date.toString())
        .put("km", r.km)
        .put("parts", JSONArray(r.parts))
        .put("cost", r.cost)
        .put("shop", r.shop)
        .put("notes", r.notes)

    private fun parse(text: String): BackupData {
        val root = JSONObject(text)
        require(root.has("vehicles")) { "Not a backup file" }
        val vArr = root.getJSONArray("vehicles")
        val vehicles = (0 until vArr.length()).map { i ->
            val o = vArr.getJSONObject(i)
            Vehicle(
                id = o.getLong("id"),
                name = o.optString("name").ifBlank { "Vehicle" },
                type = VehicleType.fromName(o.optString("type")),
                numberPlate = o.optString("numberPlate"),
                currentKm = o.optInt("currentKm", 0).coerceAtLeast(0),
                color = o.optString("color").ifBlank { "Black" },
                oilKmInterval = o.optInt("oilKmInterval", Vehicle.DEFAULT_OIL_KM),
                oilMonthInterval = o.optInt("oilMonthInterval", Vehicle.DEFAULT_OIL_MONTHS),
                serviceKmInterval = o.optInt("serviceKmInterval", Vehicle.DEFAULT_SERVICE_KM),
                serviceMonthInterval = o.optInt("serviceMonthInterval", Vehicle.DEFAULT_SERVICE_MONTHS),
                createdAt = o.optLong("createdAt", System.currentTimeMillis()),
            )
        }
        val rArr = root.optJSONArray("records") ?: JSONArray()
        val records = (0 until rArr.length()).map { i ->
            val o = rArr.getJSONObject(i)
            val partsArr = o.optJSONArray("parts") ?: JSONArray()
            ServiceRecord(
                id = o.optLong("id", 0),
                vehicleId = o.getLong("vehicleId"),
                type = ServiceType.fromName(o.optString("type")),
                date = LocalDate.parse(o.getString("date")),
                km = o.getInt("km").coerceAtLeast(0),
                parts = (0 until partsArr.length()).map { partsArr.getString(it) }.filter { it.isNotBlank() },
                cost = o.optDouble("cost", 0.0).takeIf { !it.isNaN() } ?: 0.0,
                shop = o.optString("shop"),
                notes = o.optString("notes"),
            )
        }
        return BackupData(vehicles, records)
    }

    private companion object {
        const val FORMAT_VERSION = 1
    }
}
