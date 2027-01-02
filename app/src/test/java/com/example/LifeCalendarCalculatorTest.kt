package com.example

import com.example.data.model.FireStatus
import com.example.domain.LifeCalendarCalculator
import com.example.domain.LifeCalendarFire
import com.example.domain.LifeCalendarPeriod
import com.example.domain.LifeCalendarResult
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LifeCalendarCalculatorTest {
    private val today = LocalDate.of(2027, 1, 1)

    @Test
    fun `invalid future and unsupported birth dates return an input error`() {
        for (birthDate in listOf("", "2001-02-29", "2027-01-02", "1905-12-31")) {
            assertEquals(
                birthDate,
                LifeCalendarResult.InvalidInput,
                LifeCalendarCalculator.calculate(birthDate, 80, today, FireStatus.REACHED_NOW, 0.0)
            )
        }
    }

    @Test
    fun `leap day birth uses calendar anniversaries for the horizon`() {
        val result = calculate(birthDate = " 2024-02-29 ", lifeExpectancy = 1, date = LocalDate.of(2025, 2, 27))

        assertEquals(LocalDate.of(2025, 2, 28), result.scaleEnd)
        assertEquals(364L, result.lived.days)
        assertEquals(1L, result.neutralFuture?.days)
        assertEquals(25, result.todayCell)
        assertEquals(50, result.livedWeeks)

        val beforeLeapAnniversary = calculate(
            birthDate = "2024-02-29", date = LocalDate.of(2028, 2, 28)
        )
        assertEquals(103, beforeLeapAnniversary.todayCell)
        assertEquals(104, calculate(birthDate = "2024-02-29", date = LocalDate.of(2028, 2, 29)).todayCell)
    }

    @Test
    fun `the horizon must exceed the completed years`() {
        for (date in listOf(today, today.plusDays(1))) {
            assertEquals(
                LifeCalendarResult.HorizonTooShort,
                LifeCalendarCalculator.calculate("1947-01-01", 80, date, FireStatus.REACHED_NOW, 0.0)
            )
        }
    }

    @Test
    fun `reached FIRE starts today with zero wait`() {
        val result = calculate(status = FireStatus.REACHED_NOW, years = null)

        assertEquals(today, result.fireDate)
        assertEquals(LifeCalendarPeriod(today, today), result.untilFire)
        assertEquals(LifeCalendarFire.REACHED, result.fire)
        assertEquals(result.todayCell, result.fireBoundaryCell)
        assertEquals(0, result.untilFireWeeks)
        assertEquals(4_160 - result.livedWeeks, result.inFireWeeks)
        assertEquals(LifeCalendarPeriod(today, result.scaleEnd), result.inFire)
        assertNull(result.neutralFuture)
    }

    @Test
    fun `exactly at scale end the FIRE period is empty and the next day is outside`() {
        val atEnd = calculate(birthDate = "1952-01-01", status = FireStatus.REACHABLE, years = 5.0)
        assertEquals(atEnd.scaleEnd, atEnd.fireDate)
        assertEquals(0L, atEnd.inFire?.days)
        assertEquals(0, atEnd.inFireWeeks)
        assertEquals(80 * 26, atEnd.fireBoundaryCell)
        assertEquals(LifeCalendarFire.PROJECTED, atEnd.fire)

        val outside = calculate(birthDate = "1951-12-31", status = FireStatus.REACHABLE, years = 5.0)
        assertNull(outside.fireDate)
        assertEquals(LifeCalendarFire.BEYOND_HORIZON, outside.fire)
        assertEquals(LifeCalendarPeriod(today, outside.scaleEnd), outside.untilFire)
        assertEquals(4_160 - outside.livedWeeks, outside.untilFireWeeks)
        assertNull(outside.inFireWeeks)
        assertNull(outside.neutralFuture)

        val distant = calculate(status = FireStatus.REACHABLE, years = Double.MAX_VALUE)
        assertEquals(LifeCalendarFire.BEYOND_HORIZON, distant.fire)
    }

    @Test
    fun `missing invalid or unreachable forecasts leave neutral future`() {
        val forecasts = listOf(
            FireStatus.UNREACHABLE to 5.0,
            FireStatus.HORIZON_EXHAUSTED to 5.0,
            FireStatus.INVALID_AGE to 5.0,
            null to null,
            FireStatus.REACHABLE to null,
            FireStatus.REACHABLE to Double.NaN,
            FireStatus.REACHABLE to Double.POSITIVE_INFINITY,
            FireStatus.REACHABLE to -0.01
        )
        for ((status, years) in forecasts) {
            val result = calculate(status = status, years = years)
            assertEquals(LifeCalendarFire.UNAVAILABLE, result.fire)
            assertNull(result.fireBoundaryCell)
            assertNull(result.untilFireWeeks)
            assertNull(result.inFireWeeks)
            assertNull(result.fireDate)
            assertNull(result.untilFire)
            assertNull(result.inFire)
            assertEquals(LifeCalendarPeriod(today, result.scaleEnd), result.neutralFuture)
        }
    }

    @Test
    fun `fractional FIRE years use the next anniversary of today and round half days up`() {
        val leapDay = LocalDate.of(2024, 2, 29)
        val result = calculate(date = leapDay, status = FireStatus.REACHABLE, years = 3.75)
        assertEquals(LocalDate.of(2027, 2, 28).plusDays(275), result.fireDate)

        val halfDay = calculate(date = today.minusYears(1), status = FireStatus.REACHABLE, years = 5.3)
        assertEquals(LocalDate.of(2031, 1, 1).plusDays(110), halfDay.fireDate)
    }

    @Test
    fun `today floors to its cell while projected FIRE uses the nearest boundary`() {
        val birth = "1977-01-01"
        assertEquals(50 * 26, calculate(birthDate = birth, date = today.plusDays(14)).todayCell)
        assertEquals(50 * 26 + 1, calculate(birthDate = birth, date = today.plusDays(15)).todayCell)

        val sevenDays = calculate(birthDate = birth, status = FireStatus.REACHABLE, years = 0.02)
        val eightDays = calculate(birthDate = birth, status = FireStatus.REACHABLE, years = 0.023)
        assertEquals(7L, sevenDays.untilFire?.days)
        assertEquals(sevenDays.todayCell, sevenDays.fireBoundaryCell)
        assertEquals(0, sevenDays.untilFireWeeks)
        assertEquals(8L, eightDays.untilFire?.days)
        assertEquals(eightDays.todayCell + 1, eightDays.fireBoundaryCell)
        assertEquals(2, eightDays.untilFireWeeks)
    }

    @Test
    fun `mockup weeks partition the scale and calendar dates remain consecutive`() {
        val result = calculate(status = FireStatus.REACHABLE, years = 5.40)
        val birth = LocalDate.of(1977, 5, 26)
        val fireDate = LocalDate.of(2032, 5, 26)
        val end = LocalDate.of(2057, 5, 26)

        assertEquals(end, result.scaleEnd)
        assertEquals(LifeCalendarPeriod(birth, today), result.lived)
        assertEquals(LifeCalendarPeriod(today, fireDate), result.untilFire)
        assertEquals(LifeCalendarPeriod(fireDate, end), result.inFire)
        assertEquals(50, result.todayAge)
        assertEquals(55, result.fireAge)
        assertEquals(2_578, result.livedWeeks)
        assertEquals(282, result.untilFireWeeks)
        assertEquals(1_300, result.inFireWeeks)
        assertEquals(4_160, result.livedWeeks + result.untilFireWeeks!! + result.inFireWeeks!!)
        assertNull(result.neutralFuture)
    }

    @Test
    fun `planning horizons have 52 weeks per row and preserve all three periods`() {
        for (horizon in listOf(30, 60, 80, 90)) {
            val result = calculate(
                birthDate = "2007-01-01", lifeExpectancy = horizon, status = FireStatus.REACHABLE, years = 5.0
            )
            assertEquals(horizon, result.horizonYears)
            assertEquals(20 * 52, result.livedWeeks)
            assertEquals(5 * 52, result.untilFireWeeks)
            assertEquals((horizon - 25) * 52, result.inFireWeeks)
        }
    }

    private fun calculate(
        birthDate: String = "1977-05-26",
        lifeExpectancy: Int = 80,
        date: LocalDate = today,
        status: FireStatus? = FireStatus.UNREACHABLE,
        years: Double? = null
    ): LifeCalendarResult.Available =
        LifeCalendarCalculator.calculate(birthDate, lifeExpectancy, date, status, years) as LifeCalendarResult.Available
}
