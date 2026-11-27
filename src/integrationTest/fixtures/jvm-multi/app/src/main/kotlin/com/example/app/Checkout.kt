package com.example.app

import com.example.core.Money
import com.example.core.percentOf

class Checkout(private val taxPercent: Int) {
    fun total(items: List<Money>): Money {
        val subtotal = items.fold(Money(0)) { sum, item -> sum + item }
        return subtotal + percentOf(subtotal, taxPercent)
    }

    fun isLargeOrder(items: List<Money>): Boolean = items.size >= 10
}
