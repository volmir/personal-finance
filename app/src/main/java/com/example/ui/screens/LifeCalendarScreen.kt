package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.LIFE_CALENDAR_COLUMNS
import com.example.domain.LIFE_CALENDAR_WEEKS_PER_YEAR
import com.example.domain.LifeCalendarFire
import com.example.domain.LifeCalendarResult
import com.example.util.localization.AppStrings
import com.example.util.localization.LocalAppStrings
import kotlin.math.abs
import kotlin.math.roundToInt

private val PanelShape = RoundedCornerShape(16.dp)
private val CellStep = 6.4.dp
private val CellSize = 5.4.dp
private val GridWidth = CellStep * LIFE_CALENDAR_COLUMNS
private val MarkerStyle = TextStyle(
    fontSize = 11.sp, // typography-size-exception: marker size is fixed by the life calendar specification
    lineHeight = 13.sp,
    fontWeight = FontWeight.Bold
)

private class CalendarColors(dark: Boolean) {
    val background = if (dark) Color(0xFF12171B) else Color(0xFFF1F4F3)
    val panel = if (dark) Color(0xFF1C2329) else Color.White
    val text = if (dark) Color(0xFFE8EEF2) else Color(0xFF1B2430)
    val secondary = if (dark) Color(0xFF9AA8B4) else Color(0xFF55606A)
    val lived = if (dark) Color(0xFF5E7183) else Color(0xFF436989)
    val waiting = if (dark) Color(0xFFE08A2E) else Color(0xFFC2620A)
    val fire = if (dark) Color(0xFF5FD4B4) else Color(0xFF0B6B57)
    val neutral = if (dark) Color(0xFF9AA8B4) else Color(0xFF6F7775)
    val today = if (dark) Color.White else text
    val onToday = if (dark) background else Color.White
}

@Composable
fun LifeCalendarScreen(
    result: LifeCalendarResult,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    simulationBadge: String? = null
) {
    val strings = LocalAppStrings.current
    val colors = CalendarColors(MaterialTheme.colorScheme.background.luminance() < 0.5f)
    Column(
        modifier.fillMaxSize().background(colors.background)
            .testTag("life_calendar").verticalScroll(rememberScrollState())
    ) {
        Row(
            Modifier.fillMaxWidth().background(colors.panel).heightIn(min = 56.dp)
                .padding(start = 5.dp, end = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, strings.lifeCalendarBack, tint = colors.text)
            }
            Text(
                strings.lifeCalendarTitle,
                modifier = Modifier.padding(start = 15.dp).semantics { heading() },
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = colors.text
            )
        }

        when (result) {
            LifeCalendarResult.InvalidInput, LifeCalendarResult.HorizonTooShort -> Text(
                if (result == LifeCalendarResult.InvalidInput) strings.lifeCalendarInvalidDate
                else strings.lifeCalendarHorizonTooShort,
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                color = if (result == LifeCalendarResult.InvalidInput) MaterialTheme.colorScheme.error else colors.text,
                textAlign = TextAlign.Center
            )
            is LifeCalendarResult.Available -> LifeCalendarContent(result, colors, simulationBadge)
        }
    }
}

private data class CalendarBand(
    val title: String,
    val detail: String,
    val color: Color,
    val weeks: Int?,
    val roundWeeks: Boolean = false
) {
    fun weekLabel(strings: AppStrings): String {
        if (weeks == null) return strings.metricUnavailableValue
        return if (roundWeeks) {
            val rounded = (weeks + 5) / 10 * 10
            "≈ ${strings.lifeCalendarWeeks(rounded.toLong())}"
        } else {
            strings.lifeCalendarWeeks(weeks.toLong())
        }
    }

    fun ageLabel(strings: AppStrings): String? {
        if (weeks == null) return null
        val age = (weeks.toDouble() / LIFE_CALENDAR_WEEKS_PER_YEAR).roundToInt()
        val label = strings.lifeCalendarAge(age)
        return if (age * LIFE_CALENDAR_WEEKS_PER_YEAR == weeks) label else "≈ $label"
    }
}

private data class CalendarMarker(val row: Int, val label: String, val color: Color)

@Composable
private fun LifeCalendarContent(
    result: LifeCalendarResult.Available,
    colors: CalendarColors,
    simulationBadge: String?
) {
    val strings = LocalAppStrings.current
    val horizon = strings.lifeCalendarHorizon(
        result.horizonYears, result.horizonYears * LIFE_CALENDAR_WEEKS_PER_YEAR
    )
    val fireLabel = when (result.fire) {
        LifeCalendarFire.PROJECTED -> strings.lifeCalendarFireAt(requireNotNull(result.fireAge))
        LifeCalendarFire.REACHED -> strings.lifeCalendarFireReached
        LifeCalendarFire.BEYOND_HORIZON -> strings.lifeCalendarFireBeyond
        LifeCalendarFire.UNAVAILABLE -> null
    }
    val markers = listOfNotNull(
        CalendarMarker(
            result.todayCell / LIFE_CALENDAR_COLUMNS,
            "${strings.lifeCalendarToday}\n≈ ${strings.lifeCalendarAge(result.todayAge)}",
            colors.today
        ),
        fireLabel?.let {
            CalendarMarker(requireNotNull(result.fireBoundaryCell) / LIFE_CALENDAR_COLUMNS, it, colors.fire)
        }
    )
    val bands = listOf(
        CalendarBand(
            strings.lifeCalendarLived, strings.lifeCalendarLivedDetail, colors.lived, result.livedWeeks,
            roundWeeks = true
        ),
        CalendarBand(
            strings.lifeCalendarUntilFire,
            when (result.fire) {
                LifeCalendarFire.BEYOND_HORIZON -> strings.lifeCalendarUntilEndDetail
                LifeCalendarFire.REACHED -> strings.lifeCalendarFireReached
                else -> strings.lifeCalendarUntilFireDetail
            },
            if (result.fire == LifeCalendarFire.UNAVAILABLE) colors.neutral else colors.waiting,
            result.untilFireWeeks?.takeUnless { result.fire == LifeCalendarFire.REACHED },
            roundWeeks = true
        ),
        CalendarBand(strings.lifeCalendarInFire, strings.lifeCalendarInFireDetail, colors.fire, result.inFireWeeks)
    )
    val futureDetail = strings.lifeCalendarFutureDetail.takeIf { result.fire == LifeCalendarFire.UNAVAILABLE }
    val gridDescription = buildList {
        add(horizon)
        add(strings.lifeCalendarExplanation)
        add(markers.first().label.replace('\n', ' '))
        if (fireLabel != null) add(fireLabel)
        if (futureDetail != null) add(futureDetail)
        for (band in bands) {
            add(listOfNotNull(band.title, band.detail, band.weekLabel(strings), band.ageLabel(strings)).joinToString(", "))
        }
    }.joinToString(". ") { it.trimEnd('.') }

    Column(
        Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(Modifier.fillMaxWidth(), shape = PanelShape, color = colors.panel) {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (simulationBadge != null) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = colors.background,
                        modifier = Modifier.testTag("life_calendar_simulation_badge")
                    ) {
                        Text(
                            text = requireNotNull(simulationBadge),
                            Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            color = colors.text,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Text(
                    horizon,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = colors.text
                )
                Text(
                    strings.lifeCalendarExplanation,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.secondary
                )
            }
        }

        Surface(Modifier.fillMaxWidth(), shape = PanelShape, color = colors.panel) {
            LifeCalendarGrid(result, colors, markers, gridDescription)
        }

        Surface(Modifier.fillMaxWidth().testTag("life_calendar_legend"), shape = PanelShape, color = colors.panel) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                for (band in bands) LifeCalendarLegendEntry(band, colors)
                if (futureDetail != null) {
                    Text(futureDetail, style = MaterialTheme.typography.bodySmall, color = colors.secondary)
                }
            }
        }
    }
}

@Composable
private fun LifeCalendarLegendEntry(band: CalendarBand, colors: CalendarColors) {
    val strings = LocalAppStrings.current
    val titleStyle = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
    val detailStyle = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.sp)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.padding(top = 5.dp, end = 4.dp).size(14.dp).background(band.color, RoundedCornerShape(3.dp)))
        Column(Modifier.weight(1f)) {
            Text(band.title, style = titleStyle, color = colors.text)
            Text(band.detail, style = detailStyle, color = colors.secondary)
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(band.weekLabel(strings), style = titleStyle, color = colors.text)
            band.ageLabel(strings)?.let { Text(it, style = detailStyle, color = colors.secondary) }
        }
    }
}

@Composable
private fun LifeCalendarGrid(
    result: LifeCalendarResult.Available,
    colors: CalendarColors,
    markers: List<CalendarMarker>,
    description: String
) {
    val ticks = 0..result.horizonYears step 10
    Layout(
        modifier = Modifier.fillMaxWidth(),
        content = {
            LifeCalendarCells(result, colors, description)
            for (year in ticks) {
                Text(
                    year.toString(),
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.sp),
                    color = colors.secondary,
                    modifier = Modifier.clearAndSetSemantics {}
                )
            }
            markers.forEachIndexed { index, marker ->
                val labelModifier = Modifier
                    .testTag(if (index == 0) "life_calendar_today_marker" else "life_calendar_fire_marker")
                    .clearAndSetSemantics {}
                if (index == 0) {
                    Text(
                        marker.label,
                        labelModifier.background(colors.today, RoundedCornerShape(9.dp))
                            .padding(horizontal = 8.dp, vertical = 1.dp),
                        style = MarkerStyle,
                        color = colors.onToday
                    )
                } else {
                    Text(marker.label, labelModifier, style = MarkerStyle, color = marker.color)
                }
                Box(Modifier.clipToBounds().drawBehind {
                    val inset = 0.5.dp.toPx()
                    drawLine(
                        marker.color, Offset(0f, inset), Offset(size.width, size.height - inset),
                        strokeWidth = 1.dp.toPx()
                    )
                })
            }
        }
    ) { measurables, constraints ->
        val width = constraints.maxWidth
        val grid = measurables.first().measure(
            Constraints.fixed(GridWidth.roundToPx(), (CellStep * result.horizonYears).roundToPx())
        )
        val left = (width - grid.width) / 2
        val gridRight = left + grid.width
        val leaderWidth = 10.dp.roundToPx()
        val fireGap = 2.dp.roundToPx()
        val axis = measurables.drop(1).take(ticks.count()).map { it.measure(Constraints()) }
        val markerChildren = measurables.drop(1 + axis.size)
        val labels = markers.indices.map { index ->
            val gap = if (index == 0) 0 else fireGap
            val maxWidth = (width - gridRight - leaderWidth - gap - 4.dp.roundToPx()).coerceAtLeast(0)
            markerChildren[2 * index].measure(Constraints(maxWidth = maxWidth))
        }
        val anchors = markers.map {
            ((CellStep * it.row) + CellSize / 2).roundToPx().coerceAtMost(grid.height)
        }
        val centers = anchors.toMutableList()
        if (labels.size == 2) {
            val separation = maxOf(20.dp.roundToPx(), (labels[0].height + labels[1].height + 1) / 2 + fireGap)
            centers[1] = maxOf(centers[1], centers[0] + separation)
        }
        val top = maxOf(
            17.dp.roundToPx(),
            axis.maxOf { it.height } / 2,
            labels.indices.maxOf { labels[it].height / 2 - centers[it] }
        )
        val bottom = maxOf(
            grid.height + 11.dp.roundToPx(),
            grid.height + (axis.maxOf { it.height } + 1) / 2,
            labels.indices.maxOf { centers[it] + (labels[it].height + 1) / 2 } + fireGap
        )
        val leaders = markers.indices.map { index ->
            markerChildren[2 * index + 1].measure(
                Constraints.fixed(leaderWidth, abs(centers[index] - anchors[index]) + 1.dp.roundToPx())
            )
        }

        layout(width, top + bottom) {
            grid.place(left, top)
            axis.forEachIndexed { index, label ->
                val y = (CellStep * (10 * index)).roundToPx()
                label.place(left - 8.dp.roundToPx() - label.width, top + y - label.height / 2)
            }
            labels.forEachIndexed { index, label ->
                val anchor = anchors[index]
                val center = centers[index]
                leaders[index].placeWithLayer(gridRight, top + minOf(anchor, center)) {
                    scaleY = if (anchor > center) -1f else 1f
                }
                val gap = if (index == 0) 0 else fireGap
                label.place(gridRight + leaderWidth + gap, top + center - label.height / 2)
            }
        }
    }
}

@Composable
private fun LifeCalendarCells(
    result: LifeCalendarResult.Available,
    colors: CalendarColors,
    description: String
) {
    val fireBoundary = result.fireBoundaryCell
    Canvas(Modifier.testTag("life_calendar_cells").semantics { contentDescription = description }) {
        val step = CellStep.toPx()
        val side = CellSize.toPx()
        for (row in 0 until result.horizonYears) {
            for (column in 0 until LIFE_CALENDAR_COLUMNS) {
                val index = row * LIFE_CALENDAR_COLUMNS + column
                val color = when {
                    index == result.todayCell -> colors.today
                    index < result.todayCell -> colors.lived
                    fireBoundary == null -> colors.neutral
                    index < fireBoundary -> colors.waiting
                    else -> colors.fire
                }
                drawRect(color, Offset(column * step, row * step), Size(side, side))
            }
        }
    }
}
