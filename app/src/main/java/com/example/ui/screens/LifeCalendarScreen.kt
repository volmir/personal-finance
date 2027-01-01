package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.LifeCalendarPeriod
import com.example.domain.LifeCalendarResult
import com.example.util.localization.LocalAppStrings
import java.time.LocalDate
import java.time.temporal.ChronoUnit.DAYS
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.roundToInt

private const val CALENDAR_COLUMNS = 24
private val PanelShape = RoundedCornerShape(14.dp)

@Composable
fun LifeCalendarScreen(
    result: LifeCalendarResult,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val scheme = MaterialTheme.colorScheme
    Column(modifier.fillMaxSize().background(scheme.background).testTag("life_calendar")) {
        Row(
            Modifier.fillMaxWidth().background(scheme.surface),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.lifeCalendarBack)
            }
            Text(
                strings.lifeCalendarTitle,
                modifier = Modifier.padding(start = 6.dp, end = 12.dp).semantics { heading() },
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = scheme.onSurface
            )
        }

        when (result) {
            LifeCalendarResult.InvalidInput -> Column(
                Modifier.fillMaxWidth().padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(strings.lifeCalendarInvalidDate, color = scheme.error, textAlign = TextAlign.Center)
                TextButton(onClick = onBack) { Text(strings.tabInputShort) }
            }
            is LifeCalendarResult.Available -> LifeCalendarContent(result, Modifier.weight(1f))
        }
    }
}

private data class CalendarBand(
    val period: LifeCalendarPeriod,
    val color: Color,
    val title: String,
    val detail: String
)

private data class CalendarMarker(val position: Double, val label: String, val color: Color)

@Composable
private fun LifeCalendarContent(result: LifeCalendarResult.Available, modifier: Modifier) {
    val strings = LocalAppStrings.current
    val scheme = MaterialTheme.colorScheme
    val dark = scheme.background.luminance() < 0.5f
    val panelColor = if (dark) scheme.surfaceVariant else scheme.surface
    val livedColor = if (dark) Color(0xFF91BCE2) else Color(0xFF426989)
    val waitingColor = if (dark) Color(0xFFE9B65E) else Color(0xFFAD721D)
    val fireColor = if (dark) Color(0xFF52D6A9) else Color(0xFF007A56)
    val futureColor = if (dark) Color(0xFFA8B2AF) else Color(0xFF78837F)
    val birth = result.lived.start
    val years = result.scaleEnd.year - birth.year
    val livedDetail = if (result.lived.endExclusive == result.scaleEnd) {
        strings.lifeCalendarFullyLivedDetail
    } else {
        strings.lifeCalendarLivedDetail
    }
    val bands = listOfNotNull(
        CalendarBand(result.lived, livedColor, strings.lifeCalendarLived, livedDetail),
        result.untilFire?.let {
            CalendarBand(it, waitingColor, strings.lifeCalendarUntilFire, strings.lifeCalendarUntilFireDetail)
        },
        result.inFire?.let {
            CalendarBand(it, fireColor, strings.lifeCalendarInFire, strings.lifeCalendarInFireDetail)
        },
        result.neutralFuture?.let {
            CalendarBand(it, futureColor, strings.lifeCalendarFuture, strings.lifeCalendarFutureDetail)
        }
    )
    val markers = listOfNotNull(
        CalendarMarker(calendarPosition(birth, result.lived.endExclusive), strings.lifeCalendarToday, livedColor),
        result.fireDate?.let {
            val position = calendarPosition(birth, it)
            CalendarMarker(position, strings.lifeCalendarFireAt(floor(position).toInt()), fireColor)
        }
    )

    Column(
        modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Surface(Modifier.fillMaxWidth(), shape = PanelShape, color = panelColor) {
            Column(
                Modifier.padding(vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                val percent = strings.lifeCalendarPercent(result.livedPercent)
                val share = strings.lifeCalendarLivedShare(percent)
                Text(
                    buildAnnotatedString {
                        append(share)
                        val start = share.indexOf(percent)
                        if (start >= 0) addStyle(SpanStyle(color = livedColor), start, start + percent.length)
                    },
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Text(
                    strings.lifeCalendarScale(years),
                    style = MaterialTheme.typography.labelSmall.copy(
                        letterSpacing = (-0.1).sp,
                        fontWeight = FontWeight.Normal
                    ),
                    color = scheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }

        Surface(Modifier.fillMaxWidth().weight(1f), shape = PanelShape, color = panelColor) {
            Column(Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                Text(
                    strings.lifeCalendarYears,
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant
                )
                LifeCalendarGrid(birth, years, bands, markers, Modifier.fillMaxSize())
            }
        }

        Surface(Modifier.fillMaxWidth().testTag("life_calendar_legend"), shape = PanelShape, color = panelColor) {
            Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                for (band in bands) LifeCalendarLegendEntry(band)
            }
        }
    }
}

@Composable
private fun LifeCalendarLegendEntry(band: CalendarBand) {
    val weeks = LocalAppStrings.current.lifeCalendarWeeks(band.period.roundedWeeks)
    Row(
        Modifier.fillMaxWidth().clearAndSetSemantics {
            contentDescription = "${band.title}, $weeks. ${band.detail}"
        },
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(Modifier.padding(top = 4.dp).size(9.dp).background(band.color, RoundedCornerShape(2.dp)))
        Column(Modifier.weight(1f)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val style = MaterialTheme.typography.labelLarge
                Text(band.title, Modifier.weight(1f), style = style, fontWeight = FontWeight.Bold)
                Text(weeks, style = style, fontWeight = FontWeight.Bold)
            }
            Text(band.detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** A date's coordinate in rows, measured from the birthday at the start of its year. */
private fun calendarPosition(birth: LocalDate, date: LocalDate): Double {
    var year = date.year - birth.year
    if (date < birth.plusYears(year.toLong())) year--
    val start = birth.plusYears(year.toLong())
    val elapsed = DAYS.between(start, date)
    if (elapsed == 0L) return year.toDouble()
    return year + elapsed.toDouble() / DAYS.between(start, birth.plusYears(year.toLong() + 1))
}

@Composable
private fun LifeCalendarGrid(
    birth: LocalDate,
    years: Int,
    bands: List<CalendarBand>,
    markers: List<CalendarMarker>,
    modifier: Modifier
) {
    val ticks = (1..years).filter { it == 1 || it % 10 == 0 || it == years }
    val axisColor = MaterialTheme.colorScheme.onSurfaceVariant
    Layout(
        modifier = modifier,
        content = {
            LifeCalendarCells(birth, years, bands)
            for (year in ticks) {
                Text(
                    year.toString(),
                    style = MaterialTheme.typography.labelSmall,
                    color = axisColor,
                    modifier = Modifier.clearAndSetSemantics {}
                )
            }
            for (marker in markers) {
                Text(
                    marker.label,
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.sp),
                    color = marker.color,
                    fontWeight = FontWeight.Bold
                )
                Canvas(Modifier) {
                    val inset = 0.5.dp.toPx()
                    drawLine(
                        marker.color,
                        Offset(0f, inset),
                        Offset(size.width, size.height - inset),
                        strokeWidth = 1.dp.toPx()
                    )
                }
            }
        }
    ) { measurables, constraints ->
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        val axis = measurables.drop(1).take(ticks.size).map { it.measure(Constraints()) }
        val gap = 4.dp.roundToPx()
        val leaderWidth = 8.dp.roundToPx()
        val markerChildren = measurables.drop(1 + ticks.size)
        val labels = markers.indices.map { index ->
            markerChildren[2 * index].measure(
                Constraints(
                    maxWidth = width / 3,
                    maxHeight = (height - gap).coerceAtLeast(0) / markers.size
                )
            )
        }
        val axisSpace = (axis.maxOf { it.width } + gap).coerceAtMost(width)
        val markerSpace = (labels.maxOf { it.width } + leaderWidth + 2 * gap).coerceAtMost(width - axisSpace)
        val maxGridWidth = minOf(width / 2, width - axisSpace - markerSpace)
        val step = minOf(maxGridWidth / CALENDAR_COLUMNS.toFloat(), height / years.toFloat())
        val grid = measurables.first().measure(
            Constraints.fixed((step * CALENDAR_COLUMNS).roundToInt(), (step * years).roundToInt())
        )
        val left = ((width - grid.width) / 2).coerceIn(axisSpace, width - grid.width - markerSpace)
        val top = (height - grid.height) / 2
        val markerAnchors = markers.map {
            (top + (it.position / years * grid.height).roundToInt()).coerceIn(0, (height - 1).coerceAtLeast(0))
        }
        val markerTops = labels.mapIndexed { index, label ->
            (markerAnchors[index] - label.height / 2).coerceIn(0, height - label.height)
        }.toMutableList()
        if (labels.size == 2) {
            markerTops[1] = maxOf(markerTops[1], markerTops[0] + labels[0].height + gap)
                .coerceAtMost(height - labels[1].height)
            markerTops[0] = minOf(markerTops[0], markerTops[1] - labels[0].height - gap).coerceAtLeast(0)
        }
        val markerCenters = labels.mapIndexed { index, label -> markerTops[index] + label.height / 2 }
        val leaders = markers.indices.map { index ->
            val distance = abs(markerCenters[index] - markerAnchors[index])
            markerChildren[2 * index + 1].measure(Constraints.fixed(leaderWidth, distance + 1.dp.roundToPx()))
        }

        layout(width, height) {
            grid.place(left, top)
            var previousTickBottom = -gap
            axis.forEachIndexed { index, label ->
                val y = (top + ((ticks[index] - 0.5) / years * grid.height).roundToInt() - label.height / 2)
                    .coerceIn(0, (height - label.height).coerceAtLeast(0))
                if (y >= previousTickBottom + gap) {
                    label.place(left - gap - label.width, y)
                    previousTickBottom = y + label.height
                }
            }
            val leaderLeft = left + grid.width + gap
            labels.forEachIndexed { index, label ->
                val anchor = markerAnchors[index]
                val center = markerCenters[index]
                leaders[index].placeWithLayer(leaderLeft, minOf(anchor, center)) {
                    scaleY = if (anchor > center) -1f else 1f
                }
                label.place(leaderLeft + leaderWidth + gap, markerTops[index])
            }
        }
    }
}

@Composable
private fun LifeCalendarCells(birth: LocalDate, years: Int, bands: List<CalendarBand>) {
    val ranges = bands.map { band ->
        val start = calendarPosition(birth, band.period.start) * CALENDAR_COLUMNS
        val end = calendarPosition(birth, band.period.endExclusive) * CALENDAR_COLUMNS
        Triple(start, end, band.color)
    }
    Canvas(Modifier.testTag("life_calendar_cells")) {
        val cellWidth = size.width / CALENDAR_COLUMNS
        val cellHeight = size.height / years
        val gap = minOf(0.65.dp.toPx(), cellWidth / 4, cellHeight / 4)
        val fillWidth = cellWidth - gap
        val fillHeight = cellHeight - gap

        for (row in 0 until years) {
            for (column in 0 until CALENDAR_COLUMNS) {
                val index = row * CALENDAR_COLUMNS + column
                for ((start, end, color) in ranges) {
                    val from = (start - index).coerceIn(0.0, 1.0).toFloat()
                    val to = (end - index).coerceIn(0.0, 1.0).toFloat()
                    if (to > from) {
                        drawRect(
                            color,
                            Offset(column * cellWidth + from * fillWidth, row * cellHeight),
                            Size((to - from) * fillWidth, fillHeight)
                        )
                    }
                }
            }
        }
    }
}
