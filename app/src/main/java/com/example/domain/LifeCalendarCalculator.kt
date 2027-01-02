package com.example.domain

import com.example.data.model.FireStatus
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.temporal.ChronoUnit.DAYS
import kotlin.math.roundToInt

/** Начальная дата включена, конечная исключена. */
data class LifeCalendarPeriod(val start: LocalDate, val endExclusive: LocalDate) {
    val days: Long get() = DAYS.between(start, endExclusive)
}

internal const val LIFE_CALENDAR_COLUMNS = 26
internal const val LIFE_CALENDAR_WEEKS_PER_CELL = 2
internal const val LIFE_CALENDAR_WEEKS_PER_YEAR = LIFE_CALENDAR_COLUMNS * LIFE_CALENDAR_WEEKS_PER_CELL

enum class LifeCalendarFire { PROJECTED, REACHED, BEYOND_HORIZON, UNAVAILABLE }

sealed interface LifeCalendarResult {
    data object InvalidInput : LifeCalendarResult
    data object HorizonTooShort : LifeCalendarResult

    data class Available(
        val scaleEnd: LocalDate,
        val lived: LifeCalendarPeriod,
        val untilFire: LifeCalendarPeriod?,
        val inFire: LifeCalendarPeriod?,
        val neutralFuture: LifeCalendarPeriod?,
        val fire: LifeCalendarFire
    ) : LifeCalendarResult {
        val horizonYears = scaleEnd.year - lived.start.year
        val fireDate: LocalDate? get() = inFire?.start
        private val todayPosition = calendarPosition(lived.start, lived.endExclusive)
        private val firePosition = fireDate?.let { calendarPosition(lived.start, it) }
        val todayAge = todayPosition.roundToInt()
        val fireAge = firePosition?.roundToInt()
        val todayCell = (todayPosition * LIFE_CALENDAR_COLUMNS).toInt()
        val fireBoundaryCell = when (fire) {
            LifeCalendarFire.REACHED -> todayCell
            LifeCalendarFire.BEYOND_HORIZON -> horizonYears * LIFE_CALENDAR_COLUMNS
            else -> firePosition?.let { (it * LIFE_CALENDAR_COLUMNS).roundToInt() }
        }

        val livedWeeks = todayCell * LIFE_CALENDAR_WEEKS_PER_CELL
        val untilFireWeeks = fireBoundaryCell?.let { (it - todayCell) * LIFE_CALENDAR_WEEKS_PER_CELL }
        val inFireWeeks = if (inFire != null) {
            horizonYears * LIFE_CALENDAR_WEEKS_PER_YEAR - livedWeeks - requireNotNull(untilFireWeeks)
        } else {
            null
        }
    }
}

/** Позиция даты внутри года между двумя календарными годовщинами рождения. */
private fun calendarPosition(birth: LocalDate, date: LocalDate): Double {
    var year = date.year - birth.year
    if (date < birth.plusYears(year.toLong())) year--
    val start = birth.plusYears(year.toLong())
    val elapsed = DAYS.between(start, date)
    if (elapsed == 0L) return year.toDouble()
    return year + elapsed.toDouble() / DAYS.between(start, birth.plusYears(year.toLong() + 1))
}

object LifeCalendarCalculator {
    fun calculate(
        birthDate: String,
        lifeExpectancy: Int,
        today: LocalDate,
        fireStatus: FireStatus?,
        yearsToRetirement: Double?
    ): LifeCalendarResult {
        val birth = FinanceCalculator.validateBirthDate(birthDate, today)?.date
            ?: return LifeCalendarResult.InvalidInput
        if (lifeExpectancy <= 0 || lifeExpectancy > LocalDate.MAX.year - birth.year) {
            return LifeCalendarResult.InvalidInput
        }

        val scaleEnd = birth.plusYears(lifeExpectancy.toLong())
        if (today >= scaleEnd) return LifeCalendarResult.HorizonTooShort

        val hasProjection = fireStatus == FireStatus.REACHABLE &&
            yearsToRetirement != null && yearsToRetirement.isFinite() && yearsToRetirement >= 0
        val fireDate = when {
            fireStatus == FireStatus.REACHED_NOW -> today
            hasProjection -> projectedFireDate(today, scaleEnd, requireNotNull(yearsToRetirement))
            else -> null
        }
        val fire = when {
            fireStatus == FireStatus.REACHED_NOW -> LifeCalendarFire.REACHED
            fireDate != null -> LifeCalendarFire.PROJECTED
            hasProjection -> LifeCalendarFire.BEYOND_HORIZON
            else -> LifeCalendarFire.UNAVAILABLE
        }
        val waitingEnd = if (fire == LifeCalendarFire.BEYOND_HORIZON) scaleEnd else fireDate

        return LifeCalendarResult.Available(
            scaleEnd = scaleEnd,
            lived = LifeCalendarPeriod(birth, today),
            untilFire = waitingEnd?.let { LifeCalendarPeriod(today, it) },
            inFire = fireDate?.let { LifeCalendarPeriod(it, scaleEnd) },
            neutralFuture = if (fire == LifeCalendarFire.UNAVAILABLE) LifeCalendarPeriod(today, scaleEnd) else null,
            fire = fire
        )
    }

    private fun projectedFireDate(today: LocalDate, scaleEnd: LocalDate, years: Double): LocalDate? {
        val wholeYears = years.toLong()
        if (wholeYears > scaleEnd.year.toLong() - today.year) return null
        val anniversary = today.plusYears(wholeYears)
        if (anniversary.isAfter(scaleEnd)) return null
        if (years == wholeYears.toDouble()) return anniversary

        if (anniversary.year == LocalDate.MAX.year) return null
        val daysInYear = DAYS.between(anniversary, today.plusYears(wholeYears + 1))
        val fractionalYears = BigDecimal.valueOf(years).subtract(BigDecimal.valueOf(wholeYears))
        val days = fractionalYears.multiply(BigDecimal.valueOf(daysInYear))
            .setScale(0, RoundingMode.HALF_UP).toLong()
        if (days > DAYS.between(anniversary, scaleEnd)) return null
        return anniversary.plusDays(days)
    }
}
