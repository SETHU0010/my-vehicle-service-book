package com.sethu.vehicleservice.domain

import com.sethu.vehicleservice.data.ServiceRecord
import com.sethu.vehicleservice.data.ServiceType
import com.sethu.vehicleservice.data.Vehicle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class DueCalculatorTest {
    private val today = LocalDate.of(2026, 6, 15)

    private fun calc(
        lastDate: LocalDate? = today.minusMonths(1),
        lastKm: Int? = 10_000,
        kmInterval: Int = 2500,
        months: Int = 3,
        currentKm: Int = 10_500,
    ) = DueCalculator.calculate(lastDate, lastKm, kmInterval, months, currentKm, today, soonKm = 200, soonDays = 7)

    @Test
    fun noRecord_givesNoData() {
        val info = calc(lastDate = null, lastKm = null)
        assertEquals(DueStatus.NO_DATA, info.status)
        assertNull(info.dueKm)
        assertNull(info.dueDate)
    }

    @Test
    fun dueKmAndDate_areCalculatedFromLastRecord() {
        val info = calc(lastDate = LocalDate.of(2026, 5, 15), lastKm = 10_000)
        assertEquals(12_500, info.dueKm)
        assertEquals(LocalDate.of(2026, 8, 15), info.dueDate)
        assertEquals(2_000, info.kmLeft)
        assertEquals(DueStatus.OK, info.status)
    }

    @Test
    fun withinSoonKm_isDueSoon() {
        val info = calc(currentKm = 12_350) // 150 km left
        assertEquals(150, info.kmLeft)
        assertEquals(DueStatus.DUE_SOON, info.status)
    }

    @Test
    fun exactlyAtDueKm_isDueSoonNotOverdue() {
        assertEquals(DueStatus.DUE_SOON, calc(currentKm = 12_500).status)
    }

    @Test
    fun pastDueKm_isOverdue() {
        val info = calc(currentKm = 12_600)
        assertEquals(-100, info.kmLeft)
        assertEquals(DueStatus.OVERDUE, info.status)
    }

    @Test
    fun withinSoonDays_isDueSoon_evenWithManyKmLeft() {
        val info = calc(lastDate = today.minusMonths(3).plusDays(5), currentKm = 10_100)
        assertEquals(5L, info.daysLeft)
        assertEquals(DueStatus.DUE_SOON, info.status)
    }

    @Test
    fun pastDueDate_isOverdue_evenWithManyKmLeft() {
        val info = calc(lastDate = today.minusMonths(4), currentKm = 10_100)
        assertTrue(info.daysLeft!! < 0)
        assertEquals(DueStatus.OVERDUE, info.status)
    }

    @Test
    fun whicheverComesFirst_kmOverdueBeatsDateOk() {
        val info = calc(lastDate = today.minusDays(10), currentKm = 13_000)
        assertTrue(info.daysLeft!! > 7)
        assertEquals(DueStatus.OVERDUE, info.status)
    }

    @Test
    fun zeroInterval_turnsThatLimitOff() {
        val kmOnly = calc(months = 0, lastDate = today.minusYears(2), currentKm = 10_100)
        assertNull(kmOnly.dueDate)
        assertEquals(DueStatus.OK, kmOnly.status)

        val off = calc(kmInterval = 0, months = 0, currentKm = 99_999)
        assertEquals(DueStatus.OK, off.status)
    }

    @Test
    fun engineOilPartChange_countsAsOilChange() {
        val records = listOf(
            ServiceRecord(id = 1, vehicleId = 1, type = ServiceType.OIL_CHANGE, date = LocalDate.of(2026, 1, 1), km = 8_000),
            ServiceRecord(id = 2, vehicleId = 1, type = ServiceType.PART_CHANGE, date = LocalDate.of(2026, 3, 1), km = 9_500, parts = listOf("Brake pad", "engine oil")),
            ServiceRecord(id = 3, vehicleId = 1, type = ServiceType.GENERAL_SERVICE, date = LocalDate.of(2026, 2, 1), km = 9_000),
        )
        assertEquals(2L, DueCalculator.lastOilChange(records)?.id)
        assertEquals(3L, DueCalculator.lastGeneralService(records)?.id)
    }

    @Test
    fun alerts_listOverdueFirst() {
        val vehicle = Vehicle(id = 1, name = "Pulsar", currentKm = 15_200)
        val records = listOf(
            ServiceRecord(id = 1, vehicleId = 1, type = ServiceType.OIL_CHANGE, date = today.minusDays(20), km = 12_500), // overdue by km
            ServiceRecord(id = 2, vehicleId = 1, type = ServiceType.GENERAL_SERVICE, date = today.minusMonths(6).plusDays(3), km = 14_000), // due soon by date
        )
        val alerts = DueCalculator.alerts(listOf(vehicle), records, today, 200, 7)
        assertEquals(2, alerts.size)
        assertEquals(DueStatus.OVERDUE, alerts[0].status)
        assertEquals("Oil change", alerts[0].item)
        assertEquals(DueStatus.DUE_SOON, alerts[1].status)
        assertNotNull(alerts[1].message)
    }

    @Test
    fun worst_picksMoreSevere() {
        assertEquals(DueStatus.OVERDUE, DueCalculator.worst(DueStatus.OK, DueStatus.OVERDUE))
        assertEquals(DueStatus.DUE_SOON, DueCalculator.worst(DueStatus.DUE_SOON, DueStatus.NO_DATA))
    }
}
