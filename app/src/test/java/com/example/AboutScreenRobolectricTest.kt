package com.example

import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.ui.screens.ABOUT_BOOK_SOURCE_URL
import com.example.ui.screens.ABOUT_CFS_SOURCE_URL
import com.example.ui.screens.ABOUT_FIDELITY_SOURCE_URL
import com.example.ui.screens.ABOUT_LICENSE_URL
import com.example.ui.screens.ABOUT_REPOSITORY_URL
import com.example.ui.screens.AboutScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.util.localization.AppLanguage
import com.example.util.localization.LocalAppLanguage
import com.example.util.localization.LocalAppStrings
import com.example.util.localization.StringsRu
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "ru-w360dp-h800dp")
class AboutScreenRobolectricTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val strings = StringsRu

    @Test
    fun `about screen shows build version and opens every link externally`() {
        val opened = mutableListOf<String>()
        var backCount = 0
        composeRule.setContent {
            CompositionLocalProvider(
                LocalAppLanguage provides AppLanguage.RU,
                LocalAppStrings provides strings
            ) {
                MyApplicationTheme(darkTheme = false, dynamicColor = false) {
                    AboutScreen(onBack = { backCount++ }, onOpenUrl = { opened += it })
                }
            }
        }

        composeRule.onNodeWithTag("about_screen").assertIsDisplayed()
        composeRule.onNodeWithText(strings.appName).assertIsDisplayed()
        composeRule.onNodeWithTag("about_version")
            .assertIsDisplayed()
            .assertTextEquals(strings.aboutVersion(BuildConfig.VERSION_NAME))
        composeRule.onNodeWithText(strings.aboutIntro).assertIsDisplayed()
        composeRule.onNodeWithText(strings.aboutMethodologyTitle).assertIsDisplayed()
        composeRule.onNodeWithText(strings.aboutMethodologyBody).assertIsDisplayed()
        composeRule.onNodeWithText(strings.aboutDataTitle).assertIsDisplayed()
        composeRule.onNodeWithText(strings.aboutDataBody).assertIsDisplayed()
        composeRule.onNodeWithText(strings.aboutCodeLicenseTitle).assertIsDisplayed()
        composeRule.onNodeWithTag("about_sources_body").assertDoesNotExist()

        composeRule.onNodeWithTag("about_repository_link").performScrollTo().performClick()
        composeRule.onNodeWithTag("about_license_link").performScrollTo().performClick()
        assertEquals(listOf(ABOUT_REPOSITORY_URL, ABOUT_LICENSE_URL), opened)

        composeRule.onNodeWithTag("about_sources_toggle").performScrollTo().assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("about_sources_body").assertExists()
        composeRule.onNodeWithText(strings.aboutSourceCfsText).assertExists()
        composeRule.onNodeWithText(strings.aboutSourceFidelityText).assertExists()
        composeRule.onNodeWithText(strings.aboutSourceBookText).assertExists()

        opened.clear()
        composeRule.onNodeWithTag("about_source_cfs_link").performScrollTo().performClick()
        composeRule.onNodeWithTag("about_source_fidelity_link").performScrollTo().performClick()
        composeRule.onNodeWithTag("about_source_book_link").performScrollTo().performClick()
        assertEquals(
            listOf(ABOUT_CFS_SOURCE_URL, ABOUT_FIDELITY_SOURCE_URL, ABOUT_BOOK_SOURCE_URL),
            opened
        )

        composeRule.onNodeWithContentDescription(strings.aboutBack).performScrollTo().performClick()
        composeRule.runOnIdle { assertEquals(1, backCount) }
    }
}
