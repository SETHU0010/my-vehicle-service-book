package com.sethu.vehicleservice.data

import androidx.room.TypeConverter
import java.time.LocalDate

class Converters {
    @TypeConverter
    fun dateToLong(date: LocalDate?): Long? = date?.toEpochDay()

    @TypeConverter
    fun longToDate(value: Long?): LocalDate? = value?.let { LocalDate.ofEpochDay(it) }

    @TypeConverter
    fun partsToString(parts: List<String>?): String = parts.orEmpty().joinToString(SEPARATOR)

    @TypeConverter
    fun stringToParts(value: String?): List<String> =
        if (value.isNullOrEmpty()) emptyList() else value.split(SEPARATOR).filter { it.isNotBlank() }

    private companion object {
        const val SEPARATOR = "\u001F"
    }
}
