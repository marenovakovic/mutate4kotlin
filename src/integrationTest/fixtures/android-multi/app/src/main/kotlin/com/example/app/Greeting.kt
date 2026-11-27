package com.example.app

import com.example.feature.Scoring

class Greeting(private val name: String) {
    fun message(points: Int): String = "Hello $name, you are ${Scoring.level(points)}"

    fun isVip(points: Int): Boolean = points > 1000 && name.isNotEmpty()
}
