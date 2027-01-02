package com.example

import com.example.util.localization.AppLanguage
import com.example.util.localization.getAppStrings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AboutLocalizationTest {
    @Test
    fun `about screen copy and version label are localized in all six languages`() {
        val titles = mapOf(
            AppLanguage.RU to "О программе",
            AppLanguage.EN to "About",
            AppLanguage.DE to "Über die App",
            AppLanguage.FR to "À propos",
            AppLanguage.IT to "Informazioni",
            AppLanguage.ES to "Acerca de"
        )
        for (language in AppLanguage.entries) {
            val strings = getAppStrings(language)
            assertEquals(language.code, titles.getValue(language), strings.aboutTitle)
            val version = strings.aboutVersion("9.9.9")
            assertTrue(language.code, version.contains("9.9.9"))
            assertTrue(language.code, version.contains("2023–2027"))
            val copy = listOf(
                strings.aboutIntro,
                strings.aboutMethodologyTitle,
                strings.aboutMethodologyBody,
                strings.aboutDataTitle,
                strings.aboutDataBody,
                strings.aboutCodeLicenseTitle,
                strings.aboutRepositoryLink,
                strings.aboutLicenseLink,
                strings.aboutIdeasTitle,
                strings.aboutSourceCfsText,
                strings.aboutSourceCfsLink,
                strings.aboutSourceFidelityText,
                strings.aboutSourceFidelityLink,
                strings.aboutSourceBookText,
                strings.aboutSourceBookLink
            )
            assertTrue(language.code, copy.all { it.isNotBlank() })
        }
    }
}
