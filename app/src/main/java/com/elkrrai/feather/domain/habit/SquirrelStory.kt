package com.elkrrai.feather.domain.habit

/**
 * The squirrel family's story: twelve chapters, opened by the habit that has met its weekly goal in the most weeks. The first
 * chapter opens at 2 met weeks and the last at 13, one week for each, as the stages of a tree go.
 */
const val STORY_CHAPTERS = 12

/** How many met weeks open the chapter [index] (0 is the first). */
fun storyWeeksFor(index: Int): Int = index + 2

fun storyChapterOpen(index: Int, bestWeeksMet: Int): Boolean = bestWeeksMet >= storyWeeksFor(index)

/** The newest chapter that is open, to start on; the first while none is. */
fun storyStartChapter(bestWeeksMet: Int): Int = (bestWeeksMet - 2).coerceIn(0, STORY_CHAPTERS - 1)
