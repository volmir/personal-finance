package com.example

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.example.data.model.FireStatus
import com.example.domain.LifeCalendarCalculator
import com.example.domain.LifeCalendarResult
import com.example.ui.screens.LifeCalendarScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.util.localization.LocalAppStrings
import com.example.util.localization.StringsRu
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "ru-w360dp-h800dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class LifeCalendarScreenRobolectricTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val today = LocalDate.of(2026, 8, 25)
    private val strings = StringsRu

    @Test
    fun `standard calendar fits both horizons and keeps close markers readable`() {
        val result = mutableStateOf(calculate(80))
        show(result)
        val screen = composeRule.onNodeWithTag("life_calendar").getUnclippedBoundsInRoot()
        assertEquals(360.dp, screen.right - screen.left)

        for (age in listOf(80, 120)) {
            composeRule.runOnIdle {
                result.value = calculate(age, if (age == 80) FireStatus.REACHABLE else FireStatus.REACHED_NOW)
            }
            val model = result.value as LifeCalendarResult.Available
            val percentage = composeRule.onNodeWithText(
                if (age == 80) "Вы прожили 62\u202F%" else "Вы прожили 41\u202F%"
            )
            val summary = composeRule.onNodeWithText(strings.lifeCalendarScale(age))
            val grid = composeRule.onNodeWithTag("life_calendar_cells")
            val legend = composeRule.onNodeWithTag("life_calendar_legend")
            val gridBounds = grid.getUnclippedBoundsInRoot()
            val legendBounds = legend.getUnclippedBoundsInRoot()
            val todayLabel = composeRule.onNodeWithText("Сегодня")
            val fireLabel = composeRule.onNodeWithText(if (age == 80) "FIRE в 55\u00A0лет" else "FIRE в 49\u00A0лет")
            percentage.assertIsDisplayed()
            summary.assertIsDisplayed()
            val subtitleLayout = mutableListOf<TextLayoutResult>()
            summary.performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(subtitleLayout) }
            assertEquals("Scale subtitle at age $age", 1, subtitleLayout.single().lineCount)
            todayLabel.assertIsDisplayed()
            fireLabel.assertIsDisplayed()
            assertTrue(todayLabel.getUnclippedBoundsInRoot().bottom <= fireLabel.getUnclippedBoundsInRoot().top)
            assertTrue(summary.getUnclippedBoundsInRoot().bottom < gridBounds.top)
            assertTrue(gridBounds.bottom < legendBounds.top)
            assertTrue(legendBounds.bottom <= screen.bottom)
            assertTrue(gridBounds.left > screen.left && gridBounds.right < screen.right)
            assertTrue(gridBounds.bottom > gridBounds.top)
            for ((title, period, detail) in listOf(
                Triple(strings.lifeCalendarLived, model.lived, strings.lifeCalendarLivedDetail),
                Triple(strings.lifeCalendarUntilFire, model.untilFire!!, strings.lifeCalendarUntilFireDetail),
                Triple(strings.lifeCalendarInFire, model.inFire!!, strings.lifeCalendarInFireDetail)
            )) {
                val entry = composeRule.onNodeWithContentDescription(
                    "$title, ${strings.lifeCalendarWeeks(period.roundedWeeks)}. $detail"
                )
                assertTrue(entry.getUnclippedBoundsInRoot().bottom <= legendBounds.bottom)
                entry.assertIsDisplayed()
            }
            val boundsInRoot = grid.fetchSemanticsNode().boundsInRoot
            assertGridPixels(age, boundsInRoot)
        }
        composeRule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange))
            .assertCountEquals(0)
    }

    @Test
    fun `neutral future and invalid date have readable messages and a return action`() {
        val result = mutableStateOf(calculate(80, FireStatus.UNREACHABLE))
        var backCount = 0
        show(result) { backCount++ }
        val model = result.value as LifeCalendarResult.Available
        val weeks = strings.lifeCalendarWeeks(model.neutralFuture!!.roundedWeeks)
        composeRule.onNodeWithContentDescription("Будущее, $weeks. ${strings.lifeCalendarFutureDetail}")
            .assertIsDisplayed()
        composeRule.runOnIdle { result.value = calculate(40) }
        val full = result.value as LifeCalendarResult.Available
        val fullWeeks = strings.lifeCalendarWeeks(full.lived.roundedWeeks)
        composeRule.onNodeWithContentDescription("Прожито, $fullWeeks. От рождения до конца шкалы.")
            .assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Назад").performClick()
        composeRule.runOnIdle { result.value = LifeCalendarResult.InvalidInput }
        composeRule.onNodeWithText(strings.lifeCalendarInvalidDate).assertIsDisplayed()
        composeRule.onNodeWithText("Данные").performClick()
        composeRule.runOnIdle { assertEquals(2, backCount) }
    }

    private fun calculate(age: Int, status: FireStatus = FireStatus.REACHABLE) =
        LifeCalendarCalculator.calculate("1977-01-01", age, today, status, 5.36)

    private fun show(result: State<LifeCalendarResult>, onBack: () -> Unit = {}) {
        composeRule.setContent {
            CompositionLocalProvider(
                LocalAppStrings provides strings,
                LocalDensity provides Density(LocalDensity.current.density, fontScale = 1f)
            ) {
                MyApplicationTheme(darkTheme = false, dynamicColor = false) {
                    LifeCalendarScreen(result.value, onBack)
                }
            }
        }
    }

    private fun capture() = composeRule.runOnIdle {
        val view = composeRule.activity.findViewById<View>(android.R.id.content)
        Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888).also {
            view.draw(Canvas(it))
        }
    }

    private fun assertGridPixels(age: Int, bounds: Rect) {
        val image = capture()
        try {
            val lived = 0xFF426989.toInt()
            val waiting = 0xFFAD721D.toInt()
            val fire = 0xFF007A56.toInt()
            val top = bounds.top.toInt()
            val left = bounds.left.toInt()
            val right = bounds.right.toInt()
            val rowHeight = bounds.height / age
            val columnWidth = bounds.width / 24
            val firstRow = (bounds.top + rowHeight / 2).toInt()
            val row = (left until right).map { image.getPixel(it, firstRow) == lived }
            assertEquals("Visible columns at age $age", 24, countRuns(row))
            val firstColumn = (bounds.left + columnWidth / 2).toInt()
            val gridColors = setOf(lived, waiting, fire)
            val column = (top until bounds.bottom.toInt()).map { image.getPixel(firstColumn, it) in gridColors }
            assertEquals("Visible rows at age $age", age, countRuns(column))
            if (age == 80) {
                assertEquals(waiting, image.getPixel(firstColumn, (top + 52.5 * rowHeight).toInt()))
                // 25 August is inside the 16th cell of the 50th year.
                val splitRow = (top + 49.5 * rowHeight).toInt()
                assertEquals(lived, image.getPixel((left + 15.25 * columnWidth).toInt(), splitRow))
                assertEquals(waiting, image.getPixel((left + 15.70 * columnWidth).toInt(), splitRow))
            }
            assertEquals(fire, image.getPixel(firstColumn, (top + (age - 0.5) * rowHeight).toInt()))
        } finally {
            image.recycle()
        }
    }

    private fun countRuns(pixels: List<Boolean>): Int =
        pixels.indices.count { pixels[it] && (it == 0 || !pixels[it - 1]) }
}
