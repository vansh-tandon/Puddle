package com.maverick.puddle.widget

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TapGateTest {

    private val ignoreWindow = 100

    @Test
    fun `the first tap after the app starts gets a reaction`() {
        assertTrue(TapGate().shouldReact(nowMillis = 5_000, ignoreWindowMillis = ignoreWindow))
    }

    @Test
    fun `a tap arriving just after a reaction ended is dropped`() {
        val gate = TapGate().apply { reactionEnded(nowMillis = 10_000) }

        assertFalse(gate.shouldReact(nowMillis = 10_000, ignoreWindowMillis = ignoreWindow))
        assertFalse(gate.shouldReact(nowMillis = 10_013, ignoreWindowMillis = ignoreWindow))
        assertFalse(gate.shouldReact(nowMillis = 10_099, ignoreWindowMillis = ignoreWindow))
    }

    @Test
    fun `a tap arriving once the ignore window has passed gets a reaction`() {
        val gate = TapGate().apply { reactionEnded(nowMillis = 10_000) }

        assertTrue(gate.shouldReact(nowMillis = 10_100, ignoreWindowMillis = ignoreWindow))
        assertTrue(gate.shouldReact(nowMillis = 60_000, ignoreWindowMillis = ignoreWindow))
    }

    @Test
    fun `the window is measured from the most recent reaction`() {
        val gate = TapGate().apply {
            reactionEnded(nowMillis = 10_000)
            reactionEnded(nowMillis = 20_000)
        }

        assertFalse(gate.shouldReact(nowMillis = 20_050, ignoreWindowMillis = ignoreWindow))
        assertTrue(gate.shouldReact(nowMillis = 20_100, ignoreWindowMillis = ignoreWindow))
    }

    @Test
    fun `a window of zero drops nothing`() {
        val gate = TapGate().apply { reactionEnded(nowMillis = 10_000) }

        assertTrue(gate.shouldReact(nowMillis = 10_000, ignoreWindowMillis = 0))
    }
}
