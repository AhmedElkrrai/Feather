package com.elkrrai.feather.domain.habit

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SquirrelStoryTest {
    @Test
    fun theFirstChapterOpensAtTwoMetWeeksAndTheLastAtThirteen() {
        assertFalse(storyChapterOpen(0, 1))
        assertTrue(storyChapterOpen(0, 2))
        assertFalse(storyChapterOpen(STORY_CHAPTERS - 1, 12))
        assertTrue(storyChapterOpen(STORY_CHAPTERS - 1, 13))
    }

    @Test
    fun itStartsOnTheNewestOpenChapter() {
        assertEquals(0, storyStartChapter(0))
        assertEquals(0, storyStartChapter(2))
        assertEquals(2, storyStartChapter(4))
        assertEquals(STORY_CHAPTERS - 1, storyStartChapter(40))
    }
}
