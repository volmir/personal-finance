package com.example

import android.app.Application
import android.content.Context
import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.example.ui.FinanceApp
import com.example.ui.MainViewModel
import com.example.util.localization.StringsRu
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "ru-rRU-w360dp-h800dp")
class LifeCalendarIntegrationRobolectricTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun `input flame opens life calendar and returns with updated data and saved input`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        app.getSharedPreferences("user_finance_data", Context.MODE_PRIVATE).edit().clear().commit()
        var today = LocalDate.of(2026, 8, 25)
        val viewModel = MainViewModel(app) { today }
        viewModel.dismissSampleDataNotice()
        viewModel.updateInputData {
            it.copy(birthDate = "1977-01-01", lifeExpectancy = 80, monthlyIncome = 12_345.0)
        }
        val savedInput = viewModel.inputData.value
        composeRule.setContent { FinanceApp(viewModel) }

        composeRule.onNodeWithTag("nav_item_input").assertIsSelected()
        composeRule.onNode(hasScrollToIndexAction())
            .performScrollToNode(hasTestTag("input_life_expectancy"))
        composeRule.onNodeWithTag("input_life_expectancy").assertIsDisplayed()
        composeRule.onNodeWithTag("topbar_flame_icon").assert(hasClickAction())

        val strings = StringsRu
        composeRule.onNodeWithTag("topbar_flame_icon").performClick()
        composeRule.onNodeWithTag("life_calendar").assertIsDisplayed()
        composeRule.onNodeWithText(strings.lifeCalendarTitle).assertIsDisplayed()
        composeRule.onNodeWithText(strings.lifeCalendarLivedShare(strings.lifeCalendarPercent(62)))
            .assertIsDisplayed()
        composeRule.onNodeWithText(strings.lifeCalendarScale(80)).assertIsDisplayed()
        composeRule.onNodeWithTag("bottom_nav_bar").assertDoesNotExist()

        composeRule.onNodeWithContentDescription(strings.lifeCalendarBack).performClick()
        composeRule.onNodeWithTag("life_calendar").assertDoesNotExist()
        composeRule.onNodeWithTag("nav_item_input").assertIsSelected()
        composeRule.onNodeWithTag("input_life_expectancy").assertIsDisplayed()
        composeRule.runOnIdle {
            assertEquals(savedInput, viewModel.inputData.value)
        }

        composeRule.runOnIdle {
            viewModel.updateInputData { it.copy(lifeExpectancy = 100) }
        }
        composeRule.onNodeWithTag("topbar_flame_icon").performClick()
        composeRule.onNodeWithText(strings.lifeCalendarLivedShare(strings.lifeCalendarPercent(50)))
            .assertIsDisplayed()
        composeRule.onNodeWithText(strings.lifeCalendarScale(100)).assertIsDisplayed()

        composeRule.runOnIdle {
            composeRule.activity.onBackPressedDispatcher.onBackPressed()
        }
        composeRule.onNodeWithTag("life_calendar").assertDoesNotExist()
        composeRule.onNodeWithTag("nav_item_input").assertIsSelected()

        composeRule.runOnIdle {
            today = LocalDate.of(2036, 8, 25)
            viewModel.updateInputData { it.copy(birthDate = "1980-01-01") }
            viewModel.refresh()
        }
        composeRule.onNodeWithTag("topbar_flame_icon").performClick()
        composeRule.onNodeWithText(strings.lifeCalendarLivedShare(strings.lifeCalendarPercent(57)))
            .assertIsDisplayed()
        composeRule.onNodeWithText(strings.lifeCalendarScale(100)).assertIsDisplayed()

        composeRule.onNodeWithContentDescription(strings.lifeCalendarBack).performClick()
        composeRule.onNodeWithTag("life_calendar").assertDoesNotExist()
        composeRule.onNodeWithTag("nav_item_input").assertIsSelected()
        composeRule.onNodeWithTag("input_life_expectancy").assertIsDisplayed()
        composeRule.runOnIdle {
            assertEquals("1980-01-01", viewModel.inputData.value.birthDate)
            assertEquals(100, viewModel.inputData.value.lifeExpectancy)
            assertEquals(12_345.0, viewModel.inputData.value.monthlyIncome, 0.0)
            assertEquals(savedInput.copy(birthDate = "1980-01-01", lifeExpectancy = 100), viewModel.inputData.value)
        }

        composeRule.onNodeWithTag("nav_item_metrics").performClick()
        composeRule.onNodeWithTag("topbar_flame_icon")
            .assert(SemanticsMatcher.keyNotDefined(SemanticsActions.OnClick))
        composeRule.onNodeWithTag("life_calendar").assertDoesNotExist()
    }
}
