package com.example.feature

object Scoring {
    fun level(points: Int): String = when {
        points >= 100 -> "gold"
        points >= 50 -> "silver"
        else -> "bronze"
    }

    fun bonus(streak: Int): Int = if (streak > 3) streak * 2 else 0

    fun best(scores: List<Int>): Int? = scores.maxOrNull()
}
