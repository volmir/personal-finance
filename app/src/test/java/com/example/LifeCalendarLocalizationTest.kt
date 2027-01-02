package com.example

import com.example.util.localization.AppLanguage
import com.example.util.localization.getAppStrings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LifeCalendarLocalizationTest {
    @Test
    fun `week labels use localized quantity and plural forms`() {
        val expected = mapOf(
            AppLanguage.RU to listOf("0 недель", "1 неделя", "2 недели", "11 недель", "21 неделя", "2 588 недель"),
            AppLanguage.EN to listOf("0 weeks", "1 week", "2 weeks", "11 weeks", "21 weeks", "2,588 weeks"),
            AppLanguage.DE to listOf("0 Wochen", "1 Woche", "2 Wochen", "11 Wochen", "21 Wochen", "2.588 Wochen"),
            AppLanguage.FR to listOf("0 semaine", "1 semaine", "2 semaines", "11 semaines", "21 semaines", "2 588 semaines"),
            AppLanguage.IT to listOf("0 settimane", "1 settimana", "2 settimane", "11 settimane", "21 settimane", "2.588 settimane"),
            AppLanguage.ES to listOf("0 semanas", "1 semana", "2 semanas", "11 semanas", "21 semanas", "2.588 semanas")
        )
        for (language in AppLanguage.entries) {
            val strings = getAppStrings(language)
            val actual = listOf(0L, 1L, 2L, 11L, 21L, 2588L).map { normalizeSpaces(strings.lifeCalendarWeeks(it)) }
            assertEquals(language.code, expected.getValue(language), actual)
        }
    }

    @Test
    fun `composed headings and markers are localized in every language`() {
        val expected = mapOf(
            AppLanguage.RU to listOf("80 лет = 4 160 недель", "Сегодня", "FIRE в 55 лет", "FIRE достигнут", "FIRE за горизонтом"),
            AppLanguage.EN to listOf("80 years = 4,160 weeks", "Today", "FIRE at 55 years", "FIRE reached", "FIRE beyond the horizon"),
            AppLanguage.DE to listOf("80 Jahre = 4.160 Wochen", "Heute", "FIRE mit 55 Jahren", "FIRE erreicht", "FIRE jenseits des Horizonts"),
            AppLanguage.FR to listOf("80 ans = 4 160 semaines", "Aujourd’hui", "FIRE à 55 ans", "FIRE atteint", "FIRE au-delà de l’horizon"),
            AppLanguage.IT to listOf("80 anni = 4.160 settimane", "Oggi", "FIRE a 55 anni", "FIRE raggiunto", "FIRE oltre l’orizzonte"),
            AppLanguage.ES to listOf("80 años = 4.160 semanas", "Hoy", "FIRE a los 55 años", "FIRE alcanzado", "FIRE más allá del horizonte")
        )
        for (language in AppLanguage.entries) {
            val strings = getAppStrings(language)
            val actual = listOf(
                strings.lifeCalendarHorizon(80, 4160),
                strings.lifeCalendarToday,
                strings.lifeCalendarFireAt(55),
                strings.lifeCalendarFireReached,
                strings.lifeCalendarFireBeyond
            ).map(::normalizeSpaces)
            assertEquals(language.code, expected.getValue(language), actual)
            assertTrue(language.code, strings.lifeCalendarInvalidDate.contains(strings.tabInputShort))
        }
        val ru = getAppStrings(AppLanguage.RU)
        assertEquals("81 год", normalizeSpaces(ru.lifeCalendarAge(81)))
        assertEquals("82 года", normalizeSpaces(ru.lifeCalendarAge(82)))
        assertEquals("85 лет", normalizeSpaces(ru.lifeCalendarAge(85)))
    }

    private fun normalizeSpaces(text: String): String = text.replace('\u00A0', ' ').replace('\u202F', ' ')
}
