package com.elkrrai.feather.domain.habit

import kotlin.test.Test
import kotlin.test.assertEquals

class SquirrelVisitTest {
    @Test
    fun theSeedAndTheFirstStageHaveNoVisitor() {
        assertEquals(SquirrelVisit.NONE, squirrelVisit(0))
        assertEquals(SquirrelVisit.NONE, squirrelVisit(1))
    }

    @Test
    fun evenStagesFromTwoGetTheSquirrelThatRunsIn() {
        for (stage in listOf(2, 4, 6, 8, 10, 12)) {
            assertEquals(SquirrelVisit.RUNS_IN_AND_BURIES, squirrelVisit(stage), "stage $stage")
        }
    }

    @Test
    fun oddStagesFromThreeGetTheSquirrelThatLooksAround() {
        for (stage in listOf(3, 5, 7, 9, 11, 13)) {
            assertEquals(SquirrelVisit.LOOKS_AROUND_AND_BURIES, squirrelVisit(stage), "stage $stage")
        }
    }
}
