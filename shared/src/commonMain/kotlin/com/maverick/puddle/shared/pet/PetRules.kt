package com.maverick.puddle.shared.pet

import com.maverick.puddle.shared.config.BehaviourConfig
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.minus

/**
 * Every decision the pet makes lives here.
 *
 * These are pure functions: the same inputs always give the same answer. Nothing is read
 * from the clock, from storage or from a file. Each platform passes in the config, the
 * saved memory and the current local date and time, then shows whatever is decided.
 */
object PetRules {

    /** What the pet is doing at this moment when left alone. */
    fun activityAt(config: BehaviourConfig, now: LocalDateTime): PetActivity =
        if (isAsleepAt(config, now)) PetActivity.Sleeping else PetActivity.Idle

    /**
     * The pet day this moment belongs to.
     *
     * A pet day runs from one wake time to the next, and is named by the calendar date on
     * which it starts. With a wake time of 07:00, 06:30 on the 15th still belongs to the
     * pet day of the 14th.
     */
    fun petDayAt(config: BehaviourConfig, now: LocalDateTime): LocalDate {
        val hasWokenToday = now.time >= config.sleep.until
        return if (hasWokenToday) now.date else now.date.minus(1, DateTimeUnit.DAY)
    }

    /** Decides how the pet answers a tap, and what it remembers afterwards. */
    fun onTap(config: BehaviourConfig, memory: PetMemory, now: LocalDateTime): TapOutcome {
        // A sleeping pet only grumbles. The treat is not used up.
        if (isAsleepAt(config, now)) {
            return TapOutcome(PetReaction.Grumpy, memory)
        }

        val today = petDayAt(config, now)
        val treatIsOwed = config.treatsEnabled && memory.lastTreatDay != today
        if (treatIsOwed) {
            val remembered = memory.copy(lastTreatDay = today, streak = streakAfterTreat(memory, today))
            return TapOutcome(PetReaction.Treat, remembered)
        }

        val reaction = config.tapReactions[memory.playfulCount % config.tapReactions.size]
        return TapOutcome(reaction, memory.copy(playfulCount = memory.playfulCount + 1))
    }

    /**
     * The answer to a tap when the saved memory could not be read.
     *
     * Without memory we cannot know whether a treat is owed or whose turn it is, so the
     * pet gives a plain answer. There is no memory to return, which means nothing gets
     * saved and the real memory is never overwritten by a guess.
     */
    fun onTapWithoutMemory(config: BehaviourConfig, now: LocalDateTime): PetReaction =
        if (isAsleepAt(config, now)) PetReaction.Grumpy else config.tapReactions.first()

    private fun isAsleepAt(config: BehaviourConfig, now: LocalDateTime): Boolean {
        val (from, until) = config.sleep
        val time = now.time
        return when {
            from == until -> false                          // never sleeps
            from < until -> time >= from && time < until    // for example 13:00 to 15:00
            else -> time >= from || time < until            // crosses midnight: 22:00 to 07:00
        }
    }

    /** The streak grows only if the previous treat was on the pet day before this one. */
    private fun streakAfterTreat(memory: PetMemory, today: LocalDate): Int {
        val yesterday = today.minus(1, DateTimeUnit.DAY)
        return if (memory.lastTreatDay == yesterday) memory.streak + 1 else 1
    }
}
