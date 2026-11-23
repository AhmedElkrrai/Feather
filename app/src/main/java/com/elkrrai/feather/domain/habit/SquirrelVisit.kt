package com.elkrrai.feather.domain.habit

/**
 * A squirrel that visits a habit's tree as it grows: one of two little scenes, by the tree's stage.
 * Stages 2, 4, 6, 8, 10 and 12 get the squirrel that runs in and buries an acorn; stages 3, 5, 7, 9, 11 and 13
 * get the one that appears, looks around and buries its acorn. The seed and the first stage have no visitor.
 */
enum class SquirrelVisit { NONE, RUNS_IN_AND_BURIES, LOOKS_AROUND_AND_BURIES }

fun squirrelVisit(stage: Int): SquirrelVisit = when {
    stage < 2 -> SquirrelVisit.NONE
    stage % 2 == 0 -> SquirrelVisit.RUNS_IN_AND_BURIES
    else -> SquirrelVisit.LOOKS_AROUND_AND_BURIES
}
