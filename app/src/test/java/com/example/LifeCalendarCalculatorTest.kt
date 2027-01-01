package com.example

import com.example.data.model.FireStatus
import com.example.domain.LifeCalendarCalculator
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
        assertEquals(364.0 / 365, result.livedFraction, 0.0)
    }

    @Test
    fun `the whole scale is lived at and after the horizon`() {
        for (date in listOf(today, today.plusDays(1))) {
            val result = calculate(birthDate = "1947-01-01", date = date)

            assertEquals(today, result.scaleEnd)
            assertEquals(today, result.lived.endExclusive)
            assertEquals(1.0, result.livedFraction, 0.0)
            assertEquals(100, result.livedPercent)
            assertNull(result.fireDate)
            assertNull(result.neutralFuture)
        }
    }

    @Test
    fun `reached FIRE starts today with zero wait`() {
        val result = calculate(status = FireStatus.REACHED_NOW, years = null)

        assertEquals(today, result.fireDate)
        assertEquals(LifeCalendarPeriod(today, today), result.untilFire)
        assertEquals(0L, result.untilFire?.roundedWeeks)
        assertEquals(LifeCalendarPeriod(today, result.scaleEnd), result.inFire)
        assertNull(result.neutralFuture)
    }

    @Test
    fun `exactly at scale end the FIRE period is empty and the next day is outside`() {
        val atEnd = calculate(birthDate = "1952-01-01", status = FireStatus.REACHABLE, years = 5.0)
        assertEquals(atEnd.scaleEnd, atEnd.fireDate)
        assertEquals(0L, atEnd.inFire?.days)

        val outside = calculate(birthDate = "1951-12-31", status = FireStatus.REACHABLE, years = 5.0)
        assertNull(outside.fireDate)
        assertEquals(LifeCalendarPeriod(today, outside.scaleEnd), outside.neutralFuture)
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
            FireStatus.REACHABLE to -0.01,
            FireStatus.REACHABLE to Double.MAX_VALUE
        )
        for ((status, years) in forecasts) {
            val result = calculate(status = status, years = years)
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
    fun `legend rounds each period at the boundary between three and four extra days`() {
        val threeDays = calculate(date = today, status = FireStatus.REACHABLE, years = 0.027)
        val fourDays = calculate(date = today, status = FireStatus.REACHABLE, years = 0.03)

        assertEquals(10L, threeDays.untilFire?.days)
        assertEquals(1L, threeDays.untilFire?.roundedWeeks)
        assertEquals(11L, fourDays.untilFire?.days)
        assertEquals(2L, fourDays.untilFire?.roundedWeeks)
    }

    @Test
    fun `approved mockup matches percentage weeks and consecutive calendar dates`() {
        val result = calculate(status = FireStatus.REACHABLE, years = 5.40)
        val birth = LocalDate.of(1977, 5, 26)
        val fireDate = LocalDate.of(2032, 5, 26)
        val end = LocalDate.of(2057, 5, 26)

        assertEquals(end, result.scaleEnd)
        assertEquals(62, result.livedPercent)
        assertEquals(18_117.0 / 29_220, result.livedFraction, 0.0)
        assertEquals(LifeCalendarPeriod(birth, today), result.lived)
        assertEquals(LifeCalendarPeriod(today, fireDate), result.untilFire)
        assertEquals(LifeCalendarPeriod(fireDate, end), result.inFire)
        assertEquals(2_588L, result.lived.roundedWeeks)
        assertEquals(282L, result.untilFire?.roundedWeeks)
        assertEquals(1_304L, result.inFire?.roundedWeeks)
        assertNull(result.neutralFuture)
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
