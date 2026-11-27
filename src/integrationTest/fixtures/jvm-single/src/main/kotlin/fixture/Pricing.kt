package com.example.pricing

class Basket(private val items: List<Int>) {
    fun first(): Int = items[0]
}

object Pricing {
    fun discount(total: Int): Int = if (total >= 100) total / 10 else 0

    fun shipping(total: Int): Int = if (total > 50) 0 else 5

    fun label(total: Int): String = "Total: " + total

    fun countdown(n: Long): Long {
        var i = 0L
        var steps = 0L
        while (i < n) {
            i++
            steps++
        }
        return steps
    }

    fun head(basket: Basket): Int = basket.first()

    fun unused(x: Int): Int = x * 2
}
