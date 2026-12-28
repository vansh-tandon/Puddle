package com.maverick.puddle.widget

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TapGateTest {

    private val ignoreWindow = 100

    @Test
    fun `the first tap after the app starts gets a reaction`() {
        assertTrue(TapGate().shouldReact(Pet.Puddle, nowMillis = 5_000, ignoreWindowMillis = ignoreWindow))
    }

    @Test
    fun `a tap arriving just after a reaction ended is dropped`() {
        val gate = TapGate().apply { reactionEnded(Pet.Puddle, nowMillis = 10_000) }

        assertFalse(gate.shouldReact(Pet.Puddle, nowMillis = 10_000, ignoreWindowMillis = ignoreWindow))
        assertFalse(gate.shouldReact(Pet.Puddle, nowMillis = 10_013, ignoreWindowMillis = ignoreWindow))
        assertFalse(gate.shouldReact(Pet.Puddle, nowMillis = 10_099, ignoreWindowMillis = ignoreWindow))
    }

    @Test
    fun `a tap arriving once the ignore window has passed gets a reaction`() {
        val gate = TapGate().apply { reactionEnded(Pet.Puddle, nowMillis = 10_000) }

        assertTrue(gate.shouldReact(Pet.Puddle, nowMillis = 10_100, ignoreWindowMillis = ignoreWindow))
        assertTrue(gate.shouldReact(Pet.Puddle, nowMillis = 60_000, ignoreWindowMillis = ignoreWindow))
    }

    @Test
    fun `the window is measured from the most recent reaction`() {
        val gate = TapGate().apply {
            reactionEnded(Pet.Puddle, nowMillis = 10_000)
            reactionEnded(Pet.Puddle, nowMillis = 20_000)
        }

        assertFalse(gate.shouldReact(Pet.Puddle, nowMillis = 20_050, ignoreWindowMillis = ignoreWindow))
        assertTrue(gate.shouldReact(Pet.Puddle, nowMillis = 20_150, ignoreWindowMillis = ignoreWindow))
    }

    @Test
    fun `a long run of queued taps is dropped to the end, however long it takes to arrive`() {
        val gate = TapGate().apply { reactionEnded(Pet.Puddle, nowMillis = 10_000) }

        for (arrival in listOf(10_060L, 10_120L, 10_180L)) {
            assertFalse("$arrival", gate.shouldReact(Pet.Puddle, nowMillis = arrival, ignoreWindowMillis = ignoreWindow))
        }
        assertTrue(gate.shouldReact(Pet.Puddle, nowMillis = 10_280, ignoreWindowMillis = ignoreWindow))
    }

    @Test
    fun `a window of zero drops nothing`() {
        val gate = TapGate().apply { reactionEnded(Pet.Puddle, nowMillis = 10_000) }

        assertTrue(gate.shouldReact(Pet.Puddle, nowMillis = 10_000, ignoreWindowMillis = 0))
    }

    @Test
    fun `one pet's reaction ending does not drop a tap on another pet`() {
        val gate = TapGate().apply { reactionEnded(Pet.Puddle, nowMillis = 10_000) }

        assertTrue(gate.shouldReact(Pet.Mint, nowMillis = 10_005, ignoreWindowMillis = ignoreWindow))
        assertFalse(gate.shouldReact(Pet.Puddle, nowMillis = 10_005, ignoreWindowMillis = ignoreWindow))
    }

    @Test
    fun `a queued tap is dropped even when another pet's reaction played in between`() {
        val gate = TapGate().apply {
            reactionEnded(Pet.Puddle, nowMillis = 10_000)
            reactionEnded(Pet.Mint, nowMillis = 11_000)
        }

        assertFalse(gate.shouldReact(Pet.Puddle, nowMillis = 11_005, ignoreWindowMillis = ignoreWindow))
        assertTrue(gate.shouldReact(Pet.Lava, nowMillis = 11_005, ignoreWindowMillis = ignoreWindow))
    }

    @Test
    fun `once the queue has run dry, every pet reacts again`() {
        val gate = TapGate().apply {
            reactionEnded(Pet.Puddle, nowMillis = 10_000)
            reactionEnded(Pet.Mint, nowMillis = 11_000)
        }

        assertTrue(gate.shouldReact(Pet.Puddle, nowMillis = 11_100, ignoreWindowMillis = ignoreWindow))
        assertTrue(gate.shouldReact(Pet.Mint, nowMillis = 11_100, ignoreWindowMillis = ignoreWindow))
    }
}
