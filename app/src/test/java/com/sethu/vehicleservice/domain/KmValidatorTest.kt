package com.sethu.vehicleservice.domain

import com.sethu.vehicleservice.data.ServiceRecord
import com.sethu.vehicleservice.data.ServiceType
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class KmValidatorTest {
    private val records = listOf(
        ServiceRecord(id = 1, vehicleId = 1, type = ServiceType.OIL_CHANGE, date = LocalDate.of(2026, 1, 10), km = 10_000),
        ServiceRecord(id = 2, vehicleId = 1, type = ServiceType.GENERAL_SERVICE, date = LocalDate.of(2026, 4, 10), km = 12_000),
    )

    @Test
    fun newerRecordWithHigherKm_isOk() {
        assertNull(KmValidator.validate(12_500, LocalDate.of(2026, 5, 1), records))
    }

    @Test
    fun newerRecordWithLowerKm_isRejected() {
        assertNotNull(KmValidator.validate(11_000, LocalDate.of(2026, 5, 1), records))
    }

    @Test
    fun recordInBetween_mustFitBetweenNeighbours() {
        assertNull(KmValidator.validate(11_000, LocalDate.of(2026, 2, 1), records))
        assertNotNull(KmValidator.validate(12_500, LocalDate.of(2026, 2, 1), records))
    }

    @Test
    fun firstRecord_anyKmIsOk() {
        assertNull(KmValidator.validate(0, LocalDate.of(2026, 5, 1), emptyList()))
    }

    @Test
    fun tooLargeOrNegative_isRejected() {
        assertNotNull(KmValidator.validate(KmValidator.MAX_KM + 1, LocalDate.of(2026, 5, 1), emptyList()))
        assertNotNull(KmValidator.validate(-1, LocalDate.of(2026, 5, 1), emptyList()))
    }
}
