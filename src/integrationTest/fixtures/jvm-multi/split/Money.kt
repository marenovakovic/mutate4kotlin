package com.example.core

data class Money(val cents: Long) {
    operator fun plus(other: Money): Money = Money(cents + other.cents)

    fun isZero(): Boolean = cents == 0L
}

fun percentOf(money: Money, percent: Int): Money = Money(money.cents * percent / 100)
