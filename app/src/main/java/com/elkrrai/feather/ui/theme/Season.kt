package com.elkrrai.feather.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import java.time.LocalDate
import java.time.Month
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * The time of year, for one small touch: the leaves in the scenes and on the Today branch turn amber
 * in October and November and blossom pink in spring. It is a static recolor, with no animation.
 */
enum class Season { Autumn, Spring, Other }

fun seasonFor(date: LocalDate): Season = when (date.month) {
    Month.OCTOBER, Month.NOVEMBER -> Season.Autumn
    Month.MARCH, Month.APRIL, Month.MAY -> Season.Spring
    else -> Season.Other
}

/** The snow on the habit trees in winter: a dusting in December and January, heavy in February. */
enum class Snow { Light, Heavy }

/** The snow of [date], or null outside winter. The small leaves elsewhere in the app do not change for it. */
fun snowFor(date: LocalDate): Snow? = when (date.month) {
    Month.DECEMBER, Month.JANUARY -> Snow.Light
    Month.FEBRUARY -> Snow.Heavy
    else -> null
}

@Composable
fun rememberSnow(): Snow? = snowFor(rememberSeasonDate())

/**
 * Debug builds only: shows the app as if it were this month, to look at every season. Null is today. It is set from the
 * debug dialog in Settings and lasts until the app is closed.
 */
object DebugSeason {
    val month = MutableStateFlow<Month?>(null)

    /** The hour of the day (0 up to 24) the summer sky shows, or null for the real one. */
    val hour = MutableStateFlow<Float?>(null)

    /** The week of the autumn moon to show, 1 (a crescent) to 4 (full), or null for the one the habit has earned. */
    val moonWeek = MutableStateFlow<Int?>(null)
}

/** The date the seasons go by: today, or the month a debug build has picked. */
@Composable
private fun rememberSeasonDate(): LocalDate {
    val forced by DebugSeason.month.collectAsState()
    return remember(forced) { forced?.let { LocalDate.now().withDayOfMonth(1).withMonth(it.value) } ?: LocalDate.now() }
}

/** The soft pink of spring blossom. */
private val Blossom = nest(0xE8A0B5)

/** The color of a plain leaf in [season]: green most of the year, amber in autumn, blossom in spring. */
fun FeatherColors.leafColor(season: Season): Color = when (season) {
    Season.Autumn -> amberFill
    Season.Spring -> Blossom
    Season.Other -> listColors[3]
}

/** The season of today's date, worked out once while the screen is shown. */
@Composable
fun rememberSeason(): Season = seasonFor(rememberSeasonDate())
