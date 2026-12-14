package com.elkrrai.feather.ui

import android.content.Context
import android.text.format.DateFormat
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.elkrrai.feather.domain.nest.NestStyle
import com.elkrrai.feather.domain.settings.AppSettings
import com.elkrrai.feather.domain.settings.TimeFormat
import com.elkrrai.feather.domain.settings.VoiceLanguage
import com.elkrrai.feather.domain.settings.speechTag
import com.elkrrai.feather.domain.time.FIRST_DAY_OF_WEEK
import java.time.DayOfWeek
import java.util.Locale

/**
 * The display choices from Settings that formatting code needs everywhere: theme colors, the
 * clock format, the first weekday and haptics. They are read where they are used instead of
 * being passed through every screen, notification and widget; the app writes them from the
 * saved settings at start and whenever they change. The values are snapshot state, so screens
 * that read them redraw when they change.
 */
object DisplayPrefs {
    var timeFormat by mutableStateOf(TimeFormat.SYSTEM)
        private set
    /** The language the microphone in quick add listens for. */
    var voiceLanguage by mutableStateOf(VoiceLanguage.EN_US)
        private set
    var voiceRegion by mutableStateOf("")
        private set

    /** What the speech recognizer is asked for: the voice language, in the region chosen in Settings. */
    val voiceTag: String get() = speechTag(voiceLanguage, voiceRegion)
    var dynamicColor by mutableStateOf(false)
        private set
    var pureBlack by mutableStateOf(true)
        private set
    var haptics by mutableStateOf(true)
        private set
    var hideMenuTitles by mutableStateOf(false)
        private set
    /** The squirrel family's button on the Habits tab of Your progress. */
    var squirrelMenu by mutableStateOf(true)
        private set
    var birdAnimations by mutableStateOf(true)
        private set
    var reduceMotion by mutableStateOf(false)
        private set
    var celebrations by mutableStateOf(true)
        private set
    /** The small messages after an action; Undo for a deleted task and failures show whatever this says. */
    var messages by mutableStateOf(false)
        private set
    /** The nest the person chose, for the scenes that show it. */
    var nestStyle by mutableStateOf(NestStyle.BRAIDED)
        private set

    fun update(settings: AppSettings) {
        timeFormat = settings.timeFormat
        voiceLanguage = settings.voiceLanguage
        voiceRegion = settings.voiceRegion
        dynamicColor = settings.dynamicColor
        pureBlack = settings.pureBlack
        haptics = settings.haptics
        hideMenuTitles = settings.hideMenuTitles
        squirrelMenu = settings.squirrelMenu
        birdAnimations = settings.birdAnimations
        reduceMotion = settings.reduceMotion
        nestStyle = settings.nestStyle
        celebrations = settings.celebrations
        messages = settings.messages
    }
}

/** Whether clocks show 24 hours: the user's choice, or the phone's own setting. */
fun use24HourClock(context: Context): Boolean = when (DisplayPrefs.timeFormat) {
    TimeFormat.SYSTEM -> DateFormat.is24HourFormat(context)
    TimeFormat.H12 -> false
    TimeFormat.H24 -> true
}

/** The first day of the week: Saturday, in every language (see [FIRST_DAY_OF_WEEK]). */
@Suppress("UNUSED_PARAMETER")
fun firstDayOfWeek(locale: Locale): DayOfWeek = FIRST_DAY_OF_WEEK
