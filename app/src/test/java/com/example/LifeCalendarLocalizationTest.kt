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
            AppLanguage.RU to listOf("Вы прожили 62 %", "80 лет", "Сегодня", "FIRE в 55 лет"),
            AppLanguage.EN to listOf("You’ve lived 62%", "80 years", "Today", "FIRE at 55 years"),
            AppLanguage.DE to listOf("Bereits gelebt: 62 %", "80 Jahre", "Heute", "FIRE mit 55 Jahren"),
            AppLanguage.FR to listOf("Vous avez vécu 62 %", "80 ans", "Aujourd’hui", "FIRE à 55 ans"),
            AppLanguage.IT to listOf("Hai vissuto il 62%", "80 anni", "Oggi", "FIRE a 55 anni"),
            AppLanguage.ES to listOf("Has vivido el 62 %", "80 años", "Hoy", "FIRE a los 55 años")
        )
        for (language in AppLanguage.entries) {
            val strings = getAppStrings(language)
            val (share, age, today, fire) = expected.getValue(language)
            assertEquals(language.code, share, normalizeSpaces(strings.lifeCalendarLivedShare(strings.lifeCalendarPercent(62))))
            assertTrue(language.code, normalizeSpaces(strings.lifeCalendarScale(80)).endsWith(age))
            assertEquals(language.code, today, strings.lifeCalendarToday)
            assertEquals(language.code, fire, normalizeSpaces(strings.lifeCalendarFireAt(55)))
            assertTrue(language.code, strings.lifeCalendarInvalidDate.contains(strings.tabInputShort))
        }
        val ru = getAppStrings(AppLanguage.RU)
        assertEquals("62\u202F%", ru.lifeCalendarPercent(62))
        assertTrue(normalizeSpaces(ru.lifeCalendarScale(81)).endsWith("81 года"))
        assertTrue(normalizeSpaces(ru.lifeCalendarScale(82)).endsWith("82 лет"))
    }

    private fun normalizeSpaces(text: String): String = text.replace('\u00A0', ' ').replace('\u202F', ' ')
}
