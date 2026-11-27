package com.example.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GreetingTest {
    @Test
    fun greetsWithLevel() {
        assertEquals("Hello Ann, you are gold", Greeting("Ann").message(120))
    }

    @Test
    fun vipNeedsManyPoints() {
        assertTrue(Greeting("Ann").isVip(5000))
        assertFalse(Greeting("Ann").isVip(10))
        assertFalse(Greeting("").isVip(5000))
    }
}
