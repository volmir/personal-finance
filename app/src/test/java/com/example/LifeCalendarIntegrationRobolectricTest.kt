package com.example

import android.app.Application
import android.content.Context
import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.CalculatedMetrics
import com.example.domain.LifeCalendarCalculator
import com.example.domain.LifeCalendarResult
import com.example.ui.FinanceApp
import com.example.ui.MainViewModel
import com.example.util.localization.StringsRu
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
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

    private val strings = StringsRu

    @Test
    fun `only the FIRE flame opens the calendar and both back actions restore FIRE`() {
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

        for (tab in listOf("input", "metrics", "scores")) {
            composeRule.onNodeWithTag("nav_item_$tab").performClick()
            flame().assert(SemanticsMatcher.keyNotDefined(SemanticsActions.OnClick))
            composeRule.onNodeWithTag("life_calendar").assertDoesNotExist()
        }
        composeRule.onNodeWithTag("nav_item_fire").performClick()
        composeRule.onNodeWithTag("fire_subtab_base").assertIsSelected()
        val scrollDistance = with(composeRule.density) { 64.dp.toPx() }
        fireList().performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, scrollDistance) }
        val basePosition = scrollPosition()
        assertTrue(basePosition > 0f)
        val baseMarker = projectedMarker(viewModel, viewModel.metrics.value)

        flame().assert(hasClickAction()).performClick()
        composeRule.onNodeWithText(strings.lifeCalendarTitle).assertIsDisplayed()
        composeRule.onNodeWithText(strings.lifeCalendarHorizon(80, 4160)).assertIsDisplayed()
        assertTrue(gridDescription().contains(baseMarker))
        composeRule.onNodeWithTag("life_calendar_simulation_badge").assertDoesNotExist()
        composeRule.onNodeWithTag("bottom_nav_bar").assertDoesNotExist()

        composeRule.onNodeWithContentDescription(strings.lifeCalendarBack).performClick()
        composeRule.onNodeWithTag("life_calendar").assertDoesNotExist()
        composeRule.onNodeWithTag("nav_item_fire").assertIsSelected()
        composeRule.onNodeWithTag("fire_subtab_base").assertIsSelected()
        assertEquals(basePosition, scrollPosition(), 0f)

        fireList().performScrollToIndex(0)
        composeRule.onNodeWithTag("fire_subtab_simulation").performClick()
        fireList().performScrollToNode(hasTestTag("switch_pos_relocation"))
        composeRule.onNodeWithTag("switch_pos_relocation").performScrollTo().assertIsDisplayed().performClick().assertIsOn()
        val simulationPosition = scrollPosition()
        assertTrue(simulationPosition > 0f)
        val simulatedMarker = projectedMarker(viewModel, viewModel.simulatedMetrics.value)
        assertNotEquals(baseMarker, simulatedMarker)

        flame().performClick()
        composeRule.onNodeWithTag("life_calendar_simulation_badge").assertIsDisplayed()
        assertTrue(gridDescription().contains(simulatedMarker))

        composeRule.runOnIdle { viewModel.resetSimulation() }
        composeRule.onNodeWithTag("life_calendar_simulation_badge").assertDoesNotExist()
        assertTrue(gridDescription().contains(baseMarker))

        composeRule.runOnIdle { viewModel.toggleScenario("pos_relocation") }
        val activeSimulation = viewModel.fireSimulation.value
        assertTrue(activeSimulation.isSimulating)
        assertTrue(gridDescription().contains(simulatedMarker))
        composeRule.runOnIdle { composeRule.activity.onBackPressedDispatcher.onBackPressed() }
        composeRule.onNodeWithTag("life_calendar").assertDoesNotExist()
        composeRule.onNodeWithTag("nav_item_fire").assertIsSelected()
        assertEquals(simulationPosition, scrollPosition(), 0f)
        assertEquals(activeSimulation, viewModel.fireSimulation.value)
        assertEquals(savedInput, viewModel.inputData.value)

        fireList().performScrollToIndex(0)
        composeRule.onNodeWithTag("fire_subtab_simulation").assertIsSelected()
        composeRule.onNodeWithTag("fire_subtab_base").performClick()
        flame().performClick()
        assertTrue(gridDescription().contains(baseMarker))
        composeRule.onNodeWithTag("life_calendar_simulation_badge").assertDoesNotExist()

        composeRule.runOnIdle {
            today = LocalDate.of(2036, 8, 25)
            viewModel.updateInputData { it.copy(birthDate = "1980-01-01", lifeExpectancy = 100) }
            viewModel.refresh()
        }
        composeRule.onNodeWithText(strings.lifeCalendarHorizon(100, 5200)).assertIsDisplayed()
        assertTrue(gridDescription().contains("${strings.lifeCalendarToday} ≈ ${strings.lifeCalendarAge(57)}"))
        composeRule.onNodeWithContentDescription(strings.lifeCalendarBack).performClick()
        composeRule.onNodeWithTag("nav_item_fire").assertIsSelected()
        assertEquals(savedInput.copy(birthDate = "1980-01-01", lifeExpectancy = 100), viewModel.inputData.value)
    }

    private fun flame() = composeRule.onNodeWithTag("topbar_flame_icon")
    private fun fireList() = composeRule.onNode(hasScrollToIndexAction())
    private fun scrollPosition() = fireList().fetchSemanticsNode()
        .config[SemanticsProperties.VerticalScrollAxisRange].value()

    private fun gridDescription() = composeRule.onNodeWithTag("life_calendar_cells").fetchSemanticsNode()
        .config[SemanticsProperties.ContentDescription].single()

    private fun projectedMarker(viewModel: MainViewModel, metrics: CalculatedMetrics): String {
        val input = viewModel.inputData.value
        val calendar = LifeCalendarCalculator.calculate(
            input.birthDate, input.lifeExpectancy, viewModel.currentDate(), metrics.fireStatus, metrics.yearsToRetirement
        ) as LifeCalendarResult.Available
        return strings.lifeCalendarFireAt(requireNotNull(calendar.fireAge))
    }
}
