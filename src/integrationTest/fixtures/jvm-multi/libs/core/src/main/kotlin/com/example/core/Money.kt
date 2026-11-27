package com.example.core

data class Money(val cents: Long) {
    operator fun plus(other: Money): Money = Money(cents + other.cents)

    fun isZero(): Boolean = cents == 0L
}

fun percentOf(money: Money, percent: Int): Money = Money(money.cents * percent / 100)

fun format(money: Money): String = "${money.cents / 100}.${(money.cents % 100).toString().padStart(2, '0')}"
