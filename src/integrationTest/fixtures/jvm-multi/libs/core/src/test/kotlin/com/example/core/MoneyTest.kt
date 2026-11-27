package com.example.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class MoneyTest {
    @Test
    fun addsCents() {
        assertEquals(Money(350), Money(100) + Money(250))
    }

    @Test
    fun knowsZero() {
        assertTrue(Money(0).isZero())
        assertFalse(Money(1).isZero())
    }

    @Test
    fun takesPercentages() {
        assertEquals(Money(150), percentOf(Money(1000), 15))
    }

    @Test
    fun formatsCents() {
        assertEquals("12.05", format(Money(1205)))
    }
}
