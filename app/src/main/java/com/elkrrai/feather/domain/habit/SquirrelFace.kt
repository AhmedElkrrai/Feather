package com.elkrrai.feather.domain.habit

import java.time.LocalDate
import kotlin.random.Random

/**
 * The faces the squirrel button wears. Who can be on it follows the story: him from the start, her once she has
 * appeared in it, the little ones once they have. [needsWeeks] is how many met weeks that takes.
 */
enum class SquirrelFace(val needsWeeks: Int) {
    HIM_ACORN(0), HIM_SURPRISED(0), HIM_CHEER(0), HIM_STICK(0), HIM_LEAF(0), HIM_TONGUE(0), HIM_LAUGH(0),
    HER_SMILE(HER_WEEKS), HER_SURPRISED(HER_WEEKS), HER_HAPPY(HER_WEEKS),
    BOY(LITTLE_WEEKS), GIRL(LITTLE_WEEKS), BOY_JUMP(LITTLE_WEEKS), GIRL_LAUGH(LITTLE_WEEKS),
}

/** She appears in chapter 3 of the story, the little ones in chapter 8. */
private val HER_WEEKS get() = storyWeeksFor(2)
private val LITTLE_WEEKS get() = storyWeeksFor(7)

/**
 * The face for [date]: the same all day, never the same two days running, and every face that can be on the button
 * once before any comes round again, in an order that changes each round.
 */
fun squirrelFaceFor(date: LocalDate, bestWeeksMet: Int): SquirrelFace {
    val faces = SquirrelFace.entries.filter { it.needsWeeks <= bestWeeksMet }
    val day = date.toEpochDay()
    val round = Math.floorDiv(day, faces.size.toLong())
    fun order(of: Long) = faces.shuffled(Random(of))
    val today = order(round).toMutableList()
    // a round must not open with the face the last one closed on
    if (today.first() == order(round - 1).last()) today[0] = today[1].also { today[1] = today[0] }
    return today[Math.floorMod(day, faces.size.toLong()).toInt()]
}
