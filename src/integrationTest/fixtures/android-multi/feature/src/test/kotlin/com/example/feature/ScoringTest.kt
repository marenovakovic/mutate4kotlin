package com.example.feature

import org.junit.Assert.assertEquals
import org.junit.Test

class ScoringTest {
    @Test
    fun levelsFollowPoints() {
        assertEquals("gold", Scoring.level(100))
        assertEquals("silver", Scoring.level(50))
        assertEquals("bronze", Scoring.level(49))
    }

    @Test
    fun bonusRewardsLongStreaks() {
        assertEquals(20, Scoring.bonus(10))
        assertEquals(0, Scoring.bonus(1))
    }

    @Test
    fun bestPicksTheHighestScore() {
        assertEquals(9, Scoring.best(listOf(3, 9, 4)))
    }
}
