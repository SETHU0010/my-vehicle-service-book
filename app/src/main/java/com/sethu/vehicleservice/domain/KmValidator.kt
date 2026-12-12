package com.sethu.vehicleservice.domain

import com.sethu.vehicleservice.data.ServiceRecord
import com.sethu.vehicleservice.util.Formats
import java.time.LocalDate

object KmValidator {
    const val MAX_KM = 9_999_999

    /**
     * Odometer readings only go up over time. The km must not be lower than any earlier record,
     * and not higher than any later record. Returns a friendly error, or null when it is fine.
     */
    fun validate(km: Int, date: LocalDate, otherRecords: List<ServiceRecord>): String? {
        if (km < 0) return "Km can't be negative."
        if (km > MAX_KM) return "That km looks too big. Please check it."
        val highestBefore = otherRecords.filter { it.date.isBefore(date) }.maxByOrNull { it.km }
        if (highestBefore != null && km < highestBefore.km) {
            return "Km can't be less than your earlier record " +
                "(${Formats.km(highestBefore.km)} on ${Formats.date(highestBefore.date)}). Please check the reading."
        }
        val lowestAfter = otherRecords.filter { it.date.isAfter(date) }.minByOrNull { it.km }
        if (lowestAfter != null && km > lowestAfter.km) {
            return "Km can't be more than your later record " +
                "(${Formats.km(lowestAfter.km)} on ${Formats.date(lowestAfter.date)}). Please check the date or reading."
        }
        return null
    }
}
