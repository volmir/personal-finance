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
    val roundedWeeks: Long get() = (days + 3) / 7
}

sealed interface LifeCalendarResult {
    data object InvalidInput : LifeCalendarResult

    data class Available(
        val scaleEnd: LocalDate,
        val lived: LifeCalendarPeriod,
        val untilFire: LifeCalendarPeriod?,
        val inFire: LifeCalendarPeriod?,
        val neutralFuture: LifeCalendarPeriod?
    ) : LifeCalendarResult {
        val fireDate: LocalDate? get() = inFire?.start
        val livedFraction: Double get() = lived.days.toDouble() / DAYS.between(lived.start, scaleEnd)
        val livedPercent: Int get() = (livedFraction * 100).roundToInt()
    }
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
        val livedEnd = minOf(today, scaleEnd)
        val fireDate = when {
            today.isAfter(scaleEnd) -> null
            fireStatus == FireStatus.REACHED_NOW -> today
            fireStatus == FireStatus.REACHABLE && yearsToRetirement != null ->
                projectedFireDate(today, scaleEnd, yearsToRetirement)
            else -> null
        }

        return LifeCalendarResult.Available(
            scaleEnd = scaleEnd,
            lived = LifeCalendarPeriod(birth, livedEnd),
            untilFire = fireDate?.let { LifeCalendarPeriod(livedEnd, it) },
            inFire = fireDate?.let { LifeCalendarPeriod(it, scaleEnd) },
            neutralFuture = if (fireDate == null && livedEnd.isBefore(scaleEnd)) {
                LifeCalendarPeriod(livedEnd, scaleEnd)
            } else {
                null
            }
        )
    }

    private fun projectedFireDate(today: LocalDate, scaleEnd: LocalDate, years: Double): LocalDate? {
        if (!years.isFinite() || years < 0) return null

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
