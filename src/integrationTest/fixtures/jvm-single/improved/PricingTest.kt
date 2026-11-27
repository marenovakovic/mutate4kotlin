package com.example.pricing

import kotlin.test.Test
import kotlin.test.assertEquals

class PricingTest {
    @Test
    fun discountStartsAtOneHundred() {
        assertEquals(10, Pricing.discount(100))
        assertEquals(0, Pricing.discount(99))
    }

    @Test
    fun shippingIsFreeAboveFifty() {
        assertEquals(0, Pricing.shipping(51))
        assertEquals(5, Pricing.shipping(50))
    }

    @Test
    fun labelShowsTotal() {
        assertEquals("Total: 5", Pricing.label(5))
    }

    @Test
    fun countdownCountsSteps() {
        assertEquals(3L, Pricing.countdown(3))
    }

    @Test
    fun headReadsFirstItem() {
        assertEquals(7, Pricing.head(Basket(listOf(7, 8))))
    }

    @Test
    fun unusedDoubles() {
        assertEquals(6, Pricing.unused(3))
    }
}
