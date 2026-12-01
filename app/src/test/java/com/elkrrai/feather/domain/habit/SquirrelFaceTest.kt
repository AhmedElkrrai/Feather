package com.elkrrai.feather.domain.habit

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SquirrelFaceTest {
    private val start = LocalDate.of(2026, 12, 1)

    @Test
    fun onlyThoseTheStoryHasReachedAreOnTheButton() {
        val days = (0L until 200).map { start.plusDays(it) }
        assertTrue(days.all { squirrelFaceFor(it, 3).name.startsWith("HIM") })
        assertEquals(10, days.map { squirrelFaceFor(it, 4) }.toSet().size)
        assertEquals(SquirrelFace.entries.size, days.map { squirrelFaceFor(it, 9) }.toSet().size)
    }

    @Test
    fun itNeverRepeatsFromOneDayToTheNext() {
        for (weeks in listOf(0, 4, 9)) {
            for (n in 0L until 400) {
                assertNotEquals(squirrelFaceFor(start.plusDays(n), weeks), squirrelFaceFor(start.plusDays(n + 1), weeks))
            }
        }
    }
}
