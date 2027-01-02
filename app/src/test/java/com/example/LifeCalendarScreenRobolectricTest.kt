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
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.example.data.model.FireStatus
import com.example.domain.LifeCalendarCalculator
import com.example.domain.LifeCalendarResult
import com.example.ui.screens.LifeCalendarScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.util.localization.AppStrings
import com.example.util.localization.LocalAppStrings
import com.example.util.localization.StringsDe
import com.example.util.localization.StringsRu
import java.time.LocalDate
import org.junit.Assert.assertArrayEquals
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
    fun `standard light calendar draws one highlighted square with fixed geometry and localized legend`() {
        val model = calculate(80) as LifeCalendarResult.Available
        show(mutableStateOf(model))
        assertGeometry(360, 80)
        assertMarkersDoNotOverlap()
        assertGridPixels(model, Palette(0xFF8596A8, 0xFFC2620A, 0xFF0B6B57, 0xFF1B2430, 0xFFFFFFFF))

        val grid = normalizeSpaces(description())
        for (text in listOf(
            "80 лет = 4\u00A0160 недель", strings.lifeCalendarExplanation, "Сегодня ≈ 50 лет",
            strings.lifeCalendarFireAt(55), strings.lifeCalendarLivedDetail, "≈ 2\u00A0580 недель",
            strings.lifeCalendarUntilFireDetail, "≈ 280 недель",
            strings.lifeCalendarInFireDetail, "1\u00A0300 недель", "25 лет"
        )) {
            assertTrue(text, grid.contains(normalizeSpaces(text)))
        }
        composeRule.onNodeWithText(strings.lifeCalendarHorizon(80, 4160)).assertIsDisplayed()
        composeRule.onNodeWithText(strings.lifeCalendarInFireDetail).assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "ru-w390dp-h844dp-mdpi")
    fun `light reference viewport fits 80 years without scrolling`() {
        show(mutableStateOf(calculate(80)))
        assertGeometry(390, 80)
        assertFitsViewport()
    }

    @Test
    @Config(qualifiers = "ru-w390dp-h844dp-night-mdpi")
    fun `dark reference palette preserves the same geometry and one current square`() {
        val model = LifeCalendarCalculator.calculate(
            "1992-03-26", 75, LocalDate.of(2026, 8, 25), FireStatus.REACHABLE, 15.58
        ) as LifeCalendarResult.Available
        show(mutableStateOf(model), dark = true)
        assertGeometry(390, 75)
        assertFitsViewport()
        assertGridPixels(model, Palette(0xFF5E7183, 0xFFE08A2E, 0xFF5FD4B4, 0xFFFFFFFF, 0xFF1C2329))
        val grid = normalizeSpaces(description())
        assertTrue(grid.contains("75 лет = 3 900 недель"))
        assertTrue(grid.contains("Сегодня ≈ 34 года"))
        assertTrue(grid.contains("≈ 1 790 недель"))
        assertTrue(grid.contains("≈ 810 недель"))
    }

    @Test
    @Config(qualifiers = "de-w411dp-h800dp-mdpi")
    fun `long FIRE status wraps beside the grid without colliding with today`() {
        show(mutableStateOf(calculate(50, years = 5.36)), labels = StringsDe)
        assertGeometry(411, 50)
        assertMarkersDoNotOverlap()
        val fire = composeRule.onNodeWithTag("life_calendar_fire_marker").getUnclippedBoundsInRoot()
        assertTrue(fire.bottom - fire.top > 13.dp)
        assertTrue(description().contains(StringsDe.lifeCalendarFireBeyond))
    }

    @Test
    fun `short and long horizons keep fixed cells and the calendar scrolls when necessary`() {
        val result = mutableStateOf(calculate(30, birth = "2007-01-01"))
        show(result, fontScale = 1.3f)
        for (age in listOf(30, 60, 90)) {
            composeRule.runOnIdle { result.value = calculate(age, birth = "2007-01-01") }
            assertGeometry(360, age)
        }
        val screen = composeRule.onNodeWithTag("life_calendar").fetchSemanticsNode()
        val scroll = screen.config[SemanticsProperties.VerticalScrollAxisRange]
        assertTrue(scroll.maxValue() > 0f)
        composeRule.onNodeWithTag("life_calendar_legend").performScrollTo().assertIsDisplayed()
        assertTrue(scroll.value() > 0f)
    }

    @Test
    fun `FIRE edge cases and invalid inputs have readable labels`() {
        val result = mutableStateOf(calculate(80, FireStatus.UNREACHABLE))
        var backCount = 0
        show(result, onBack = { backCount++ })
        assertTrue(description().contains(strings.lifeCalendarFutureDetail.trimEnd('.')))
        assertTrue(description().contains("${strings.lifeCalendarUntilFire}, ${strings.lifeCalendarUntilFireDetail}, —"))
        assertTrue(description().contains("${strings.lifeCalendarInFire}, ${strings.lifeCalendarInFireDetail}, —"))
        composeRule.onNodeWithText(strings.lifeCalendarFutureDetail).assertIsDisplayed()
        composeRule.onNodeWithTag("life_calendar_fire_marker").assertDoesNotExist()

        composeRule.runOnIdle { result.value = calculate(80, FireStatus.REACHED_NOW) }
        assertTrue(description().contains(strings.lifeCalendarFireReached))
        assertTrue(description().contains("${strings.lifeCalendarUntilFire}, ${strings.lifeCalendarFireReached}, —"))
        assertMarkersDoNotOverlap()
        assertGridPixels(
            result.value as LifeCalendarResult.Available,
            Palette(0xFF8596A8, 0xFFC2620A, 0xFF0B6B57, 0xFF1B2430, 0xFFFFFFFF)
        )

        composeRule.runOnIdle { result.value = calculate(50, years = 5.36) }
        assertTrue(description().contains(strings.lifeCalendarFireBeyond))
        assertTrue(description().contains("${strings.lifeCalendarUntilEndDetail}, ≈"))
        assertTrue(description().contains("${strings.lifeCalendarInFire}, ${strings.lifeCalendarInFireDetail}, —"))

        composeRule.runOnIdle { result.value = calculate(80, years = 31.0, birth = "1977-08-25") }
        assertTrue(description().contains(strings.lifeCalendarFireAt(80)))
        assertTrue(description().contains("${strings.lifeCalendarInFireDetail}, ${strings.lifeCalendarWeeks(0)}"))

        composeRule.runOnIdle { result.value = calculate(49) }
        composeRule.onNodeWithText(strings.lifeCalendarHorizonTooShort).assertIsDisplayed()
        composeRule.onNodeWithTag("life_calendar_cells").assertDoesNotExist()
        composeRule.onNodeWithContentDescription(strings.lifeCalendarBack).performClick()
        composeRule.runOnIdle { result.value = calculate(80, birth = "2026-08-26") }
        composeRule.onNodeWithText(strings.lifeCalendarInvalidDate).assertIsDisplayed()
        composeRule.onNodeWithTag("life_calendar_cells").assertDoesNotExist()
        composeRule.onNodeWithContentDescription(strings.lifeCalendarBack).performClick()
        composeRule.runOnIdle { assertEquals(2, backCount) }
    }

    private fun calculate(
        age: Int,
        status: FireStatus = FireStatus.REACHABLE,
        years: Double = 5.36,
        birth: String = "1977-01-01"
    ) = LifeCalendarCalculator.calculate(birth, age, today, status, years)

    private fun show(
        result: State<LifeCalendarResult>,
        dark: Boolean = false,
        fontScale: Float = 1f,
        labels: AppStrings = strings,
        onBack: () -> Unit = {}
    ) {
        composeRule.setContent {
            CompositionLocalProvider(
                LocalAppStrings provides labels,
                LocalDensity provides Density(LocalDensity.current.density, fontScale)
            ) {
                MyApplicationTheme(darkTheme = dark, dynamicColor = false) {
                    LifeCalendarScreen(result.value, onBack)
                }
            }
        }
    }

    private fun normalizeSpaces(text: String) = text.replace('\u00A0', ' ').replace('\u202F', ' ')

    private fun description() = composeRule.onNodeWithTag("life_calendar_cells").fetchSemanticsNode()
        .config[SemanticsProperties.ContentDescription].single()

    private fun assertGeometry(viewport: Int, age: Int) {
        val screen = composeRule.onNodeWithTag("life_calendar").getUnclippedBoundsInRoot()
        val grid = composeRule.onNodeWithTag("life_calendar_cells").getUnclippedBoundsInRoot()
        assertEquals(viewport.dp, screen.right - screen.left)
        assertEquals(130.dp, grid.right - grid.left)
        assertEquals((age * 5).dp, grid.bottom - grid.top)
        assertEquals((screen.left.value + screen.right.value) / 2, (grid.left.value + grid.right.value) / 2, 0.5f)
    }

    private fun assertFitsViewport() {
        val screen = composeRule.onNodeWithTag("life_calendar")
        val legend = composeRule.onNodeWithTag("life_calendar_legend")
        assertTrue(legend.getUnclippedBoundsInRoot().bottom <= screen.getUnclippedBoundsInRoot().bottom)
        assertEquals(0f, screen.fetchSemanticsNode().config[SemanticsProperties.VerticalScrollAxisRange].maxValue(), 0f)
    }

    private fun assertMarkersDoNotOverlap() {
        val today = composeRule.onNodeWithTag("life_calendar_today_marker").getUnclippedBoundsInRoot()
        val fire = composeRule.onNodeWithTag("life_calendar_fire_marker").getUnclippedBoundsInRoot()
        assertTrue(today.bottom <= fire.top)
        assertTrue((fire.top + fire.bottom - today.top - today.bottom) / 2 >= 20.dp)
    }

    private data class Palette(val lived: Long, val waiting: Long, val fire: Long, val today: Long, val panel: Long)

    private fun assertGridPixels(model: LifeCalendarResult.Available, colors: Palette) {
        val node = composeRule.onNodeWithTag("life_calendar_cells").fetchSemanticsNode()
        val bounds = node.boundsInRoot
        assertEquals(Rect(bounds.left, bounds.top, bounds.left + 130, bounds.top + model.horizonYears * 5), bounds)
        val image = composeRule.runOnIdle {
            val view = composeRule.activity.findViewById<View>(android.R.id.content)
            Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888).also { view.draw(Canvas(it)) }
        }
        try {
            val left = bounds.left.toInt()
            val top = bounds.top.toInt()
            val boundary = requireNotNull(model.fireBoundaryCell)
            val actual = IntArray(130 * model.horizonYears * 5)
            image.getPixels(actual, 0, 130, left, top, 130, model.horizonYears * 5)
            val expected = IntArray(actual.size) { offset ->
                val x = offset % 130
                val y = offset / 130
                val index = y / 5 * 26 + x / 5
                when {
                    x % 5 == 4 || y % 5 == 4 -> colors.panel
                    index == model.todayCell -> colors.today
                    index < model.todayCell -> colors.lived
                    index < boundary -> colors.waiting
                    else -> colors.fire
                }.toInt()
            }
            assertArrayEquals("Squares, gaps and zone colors", expected, actual)
            assertEquals(16, actual.count { it == colors.today.toInt() })
        } finally {
            image.recycle()
        }
    }
}
