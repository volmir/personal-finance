package com.example

import android.app.Application
import android.content.Context
import android.content.Intent
import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.ui.FinanceApp
import com.example.ui.MainViewModel
import com.example.ui.screens.ABOUT_REPOSITORY_URL
import com.example.util.localization.StringsRu
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "ru-w360dp-h800dp")
class AboutIntegrationRobolectricTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val strings = StringsRu

    @Test
    fun `about link sits under disclaimer and both back actions restore FIRE scroll`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        app.getSharedPreferences("user_finance_data", Context.MODE_PRIVATE).edit().clear().commit()
        val viewModel = MainViewModel(app) { LocalDate.of(2026, 11, 6) }
        viewModel.dismissSampleDataNotice()
        composeRule.setContent { FinanceApp(viewModel) }

        composeRule.onNodeWithTag("nav_item_fire").performClick()
        fireList().performScrollToNode(hasTestTag("fire_about_link"))
        val disclaimer = composeRule.onNodeWithTag("fire_disclaimer_card").fetchSemanticsNode().boundsInRoot
        val link = composeRule.onNodeWithTag("fire_about_link").fetchSemanticsNode().boundsInRoot
        assertTrue("link is under the disclaimer card", link.top >= disclaimer.bottom)
        assertTrue("link is on the right side", link.center.x > disclaimer.center.x)
        assertEquals("link aligns with the card right edge", disclaimer.right, link.right, 2f)

        val extraScroll = with(composeRule.density) { 48.dp.toPx() }
        fireList().performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, extraScroll) }
        val basePosition = scrollPosition()
        assertTrue(basePosition > 0f)

        composeRule.onNodeWithTag("fire_about_link").performClick()
        composeRule.onNodeWithTag("about_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_item_fire").assertDoesNotExist()
        composeRule.onNodeWithText(strings.aboutVersion(BuildConfig.VERSION_NAME)).assertIsDisplayed()
        composeRule.onNodeWithTag("about_sources_body").assertDoesNotExist()

        composeRule.onNodeWithContentDescription(strings.aboutBack).performClick()
        composeRule.onNodeWithTag("about_screen").assertDoesNotExist()
        composeRule.onNodeWithTag("nav_item_fire").assertIsSelected()
        assertEquals(basePosition, scrollPosition(), 0f)

        composeRule.onNodeWithTag("fire_about_link").performClick()
        composeRule.onNodeWithTag("about_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("about_sources_toggle").performScrollTo().performClick()
        composeRule.onNodeWithTag("about_sources_body").assertExists()
        composeRule.onNodeWithTag("about_repository_link").performScrollTo().performClick()
        val started = shadowOf(composeRule.activity).nextStartedActivity
        assertEquals(Intent.ACTION_VIEW, started.action)
        assertEquals(ABOUT_REPOSITORY_URL, started.data.toString())

        composeRule.runOnIdle { composeRule.activity.onBackPressedDispatcher.onBackPressed() }
        composeRule.onNodeWithTag("about_screen").assertDoesNotExist()
        composeRule.onNodeWithTag("nav_item_fire").assertIsSelected()
        assertEquals(basePosition, scrollPosition(), 0f)
    }

    private fun fireList() = composeRule.onNode(hasScrollToIndexAction())
    private fun scrollPosition() = fireList().fetchSemanticsNode()
        .config[SemanticsProperties.VerticalScrollAxisRange].value()
}
