package com.maverick.puddle.shared.pet

import com.maverick.puddle.shared.config.BehaviourConfig
import com.maverick.puddle.shared.config.SleepWindow
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals

class PetRulesTest {

    // Sleeps 22:00 to 07:00, treats on, playful reactions in the usual order.
    private val config = BehaviourConfig(
        sleep = SleepWindow(from = LocalTime(22, 0), until = LocalTime(7, 0)),
        treatsEnabled = true,
        tapReactions = listOf(PetReaction.Bounce, PetReaction.Wobble, PetReaction.Spin),
    )

    private fun november(day: Int, hour: Int, minute: Int = 0) = LocalDateTime(2026, 11, day, hour, minute)
    private fun november(day: Int) = LocalDate(2026, 11, day)

    /** A pet that already had its treat on the 14th. */
    private val treatedOnThe14th = PetMemory(lastTreatDay = november(14), streak = 3, playfulCount = 0)

    // ---- Resting: idle or sleeping ----------------------------------------------------

    @Test
    fun sleepsInsideAWindowThatCrossesMidnight() {
        assertEquals(PetActivity.Idle, PetRules.activityAt(config, november(14, 21, 59)))
        assertEquals(PetActivity.Sleeping, PetRules.activityAt(config, november(14, 22, 0)))
        assertEquals(PetActivity.Sleeping, PetRules.activityAt(config, november(15, 0, 0)))
        assertEquals(PetActivity.Sleeping, PetRules.activityAt(config, november(15, 6, 59)))
        assertEquals(PetActivity.Idle, PetRules.activityAt(config, november(15, 7, 0)))
    }

    @Test
    fun sleepsInsideAWindowWithinOneDay() {
        val napper = config.copy(sleep = SleepWindow(LocalTime(13, 0), LocalTime(15, 0)))

        assertEquals(PetActivity.Idle, PetRules.activityAt(napper, november(14, 12, 59)))
        assertEquals(PetActivity.Sleeping, PetRules.activityAt(napper, november(14, 13, 0)))
        assertEquals(PetActivity.Sleeping, PetRules.activityAt(napper, november(14, 14, 59)))
        assertEquals(PetActivity.Idle, PetRules.activityAt(napper, november(14, 15, 0)))
    }

    @Test
    fun neverSleepsWhenTheWindowStartsAndEndsAtTheSameTime() {
        val sleepless = config.copy(sleep = SleepWindow(LocalTime(7, 0), LocalTime(7, 0)))

        assertEquals(PetActivity.Idle, PetRules.activityAt(sleepless, november(14, 3, 0)))
        assertEquals(PetActivity.Idle, PetRules.activityAt(sleepless, november(14, 7, 0)))
        assertEquals(PetActivity.Idle, PetRules.activityAt(sleepless, november(14, 23, 0)))
    }

    // ---- Pet day ------------------------------------------------------------------------

    @Test
    fun petDayStartsAtTheWakeTime() {
        assertEquals(november(14), PetRules.petDayAt(config, november(15, 6, 30)))
        assertEquals(november(15), PetRules.petDayAt(config, november(15, 7, 0)))
        assertEquals(november(15), PetRules.petDayAt(config, november(15, 23, 59)))
        assertEquals(november(15), PetRules.petDayAt(config, november(16, 0, 30)))
    }

    // ---- Tap: asleep --------------------------------------------------------------------

    @Test
    fun tapWhileAsleepIsGrumpyAndChangesNothing() {
        val outcome = PetRules.onTap(config, treatedOnThe14th, november(15, 2, 0))

        assertEquals(PetReaction.Grumpy, outcome.reaction)
        assertEquals(treatedOnThe14th, outcome.memory)
    }

    @Test
    fun aGrumpyTapDoesNotUseUpTheTreat() {
        val night = PetRules.onTap(config, treatedOnThe14th, november(15, 2, 0))
        val morning = PetRules.onTap(config, night.memory, november(15, 8, 0))

        assertEquals(PetReaction.Treat, morning.reaction)
    }

    // ---- Tap: treat ---------------------------------------------------------------------

    @Test
    fun firstTapEverIsATreatAndStartsTheStreak() {
        val outcome = PetRules.onTap(config, PetMemory(), november(14, 9, 0))

        assertEquals(PetReaction.Treat, outcome.reaction)
        assertEquals(PetMemory(lastTreatDay = november(14), streak = 1, playfulCount = 0), outcome.memory)
    }

    @Test
    fun secondTapOfThePetDayIsNotATreat() {
        val outcome = PetRules.onTap(config, treatedOnThe14th, november(14, 15, 0))

        assertEquals(PetReaction.Bounce, outcome.reaction)
        assertEquals(treatedOnThe14th.copy(playfulCount = 1), outcome.memory)
    }

    @Test
    fun treatOnTheNextPetDayGrowsTheStreak() {
        val outcome = PetRules.onTap(config, treatedOnThe14th, november(15, 8, 0))

        assertEquals(PetReaction.Treat, outcome.reaction)
        assertEquals(treatedOnThe14th.copy(lastTreatDay = november(15), streak = 4), outcome.memory)
    }

    @Test
    fun missingAPetDayRestartsTheStreak() {
        val outcome = PetRules.onTap(config, treatedOnThe14th, november(16, 8, 0))

        assertEquals(PetReaction.Treat, outcome.reaction)
        assertEquals(1, outcome.memory.streak)
    }

    @Test
    fun noSecondTreatJustAfterMidnightWhenThePetIsStillAwake() {
        // Sleeps 01:00 to 08:00, so the pet is awake across midnight.
        val nightOwl = config.copy(sleep = SleepWindow(LocalTime(1, 0), LocalTime(8, 0)))

        val beforeMidnight = PetRules.onTap(nightOwl, PetMemory(), november(14, 23, 50))
        val afterMidnight = PetRules.onTap(nightOwl, beforeMidnight.memory, november(15, 0, 10))

        assertEquals(PetReaction.Treat, beforeMidnight.reaction)
        assertEquals(PetReaction.Bounce, afterMidnight.reaction) // still the pet day of the 14th
    }

    @Test
    fun noTreatsWhenTreatsAreSwitchedOff() {
        val noTreats = config.copy(treatsEnabled = false)

        val outcome = PetRules.onTap(noTreats, PetMemory(), november(14, 9, 0))

        assertEquals(PetReaction.Bounce, outcome.reaction)
        assertEquals(PetMemory(playfulCount = 1), outcome.memory)
    }

    @Test
    fun aClockMovedBackwardsCostsAtMostOneExtraTreat() {
        val treatedInTheFuture = PetMemory(lastTreatDay = november(20), streak = 5)

        val first = PetRules.onTap(config, treatedInTheFuture, november(14, 9, 0))
        val second = PetRules.onTap(config, first.memory, november(14, 9, 5))

        assertEquals(PetReaction.Treat, first.reaction)
        assertEquals(1, first.memory.streak)
        assertEquals(PetReaction.Bounce, second.reaction)
    }

    // ---- Tap: playful reactions ---------------------------------------------------------

    @Test
    fun playfulReactionsTakeTurnsInTheConfiguredOrder() {
        var memory = treatedOnThe14th
        val seen = List(4) {
            val outcome = PetRules.onTap(config, memory, november(14, 12, 0))
            memory = outcome.memory
            outcome.reaction
        }

        assertEquals(listOf(PetReaction.Bounce, PetReaction.Wobble, PetReaction.Spin, PetReaction.Bounce), seen)
    }

    @Test
    fun aDifferentConfiguredOrderIsFollowed() {
        val spinFirst = config.copy(tapReactions = listOf(PetReaction.Spin, PetReaction.Bounce))

        val first = PetRules.onTap(spinFirst, treatedOnThe14th, november(14, 12, 0))
        val second = PetRules.onTap(spinFirst, first.memory, november(14, 12, 1))
        val third = PetRules.onTap(spinFirst, second.memory, november(14, 12, 2))

        assertEquals(listOf(PetReaction.Spin, PetReaction.Bounce, PetReaction.Spin), listOf(first.reaction, second.reaction, third.reaction))
    }

    @Test
    fun treatAndGrumpyTapsDoNotDisturbTheTurnOrder() {
        // Bounce on the 14th, a grumpy tap at night, a treat on the 15th: Wobble is still next.
        val bounce = PetRules.onTap(config, treatedOnThe14th, november(14, 12, 0))
        val grumpy = PetRules.onTap(config, bounce.memory, november(14, 23, 0))
        val treat = PetRules.onTap(config, grumpy.memory, november(15, 9, 0))
        val next = PetRules.onTap(config, treat.memory, november(15, 9, 1))

        assertEquals(PetReaction.Bounce, bounce.reaction)
        assertEquals(PetReaction.Grumpy, grumpy.reaction)
        assertEquals(PetReaction.Treat, treat.reaction)
        assertEquals(PetReaction.Wobble, next.reaction)
    }

    // ---- Tap when memory could not be read ----------------------------------------------

    @Test
    fun withoutMemoryAnAwakePetGivesTheFirstPlayfulReaction() {
        assertEquals(PetReaction.Bounce, PetRules.onTapWithoutMemory(config, november(14, 12, 0)))
    }

    @Test
    fun withoutMemoryASleepingPetIsStillGrumpy() {
        assertEquals(PetReaction.Grumpy, PetRules.onTapWithoutMemory(config, november(15, 2, 0)))
    }
}
