package com.example.app

import com.example.core.Money
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CheckoutTest {
    @Test
    fun addsTax() {
        assertEquals(Money(1100), Checkout(10).total(listOf(Money(400), Money(600))))
    }

    @Test
    fun largeOrdersHaveManyItems() {
        assertTrue(Checkout(0).isLargeOrder(List(20) { Money(1) }))
        assertFalse(Checkout(0).isLargeOrder(listOf(Money(1))))
    }
}
