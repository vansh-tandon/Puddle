package com.maverick.puddle.shared.pet

import com.maverick.puddle.shared.config.BehaviourConfig
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.minus

object PetRules {

    fun activityAt(config: BehaviourConfig, now: LocalDateTime): PetActivity =
        if (isAsleepAt(config, now)) PetActivity.Sleeping else PetActivity.Idle

    // A pet day starts at the wake time, so 06:30 on the 15th still belongs to the 14th.
    fun petDayAt(config: BehaviourConfig, now: LocalDateTime): LocalDate {
        val hasWokenToday = now.time >= config.sleep.until
        return if (hasWokenToday) now.date else now.date.minus(1, DateTimeUnit.DAY)
    }

    fun onTap(config: BehaviourConfig, memory: PetMemory, now: LocalDateTime): TapOutcome {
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

    // No memory is returned, so nothing gets saved over the real one.
    fun onTapWithoutMemory(config: BehaviourConfig, now: LocalDateTime): PetReaction =
        if (isAsleepAt(config, now)) PetReaction.Grumpy else config.tapReactions.first()

    private fun isAsleepAt(config: BehaviourConfig, now: LocalDateTime): Boolean {
        val (from, until) = config.sleep
        val time = now.time
        return when {
            from == until -> false
            from < until -> time >= from && time < until
            else -> time >= from || time < until
        }
    }

    private fun streakAfterTreat(memory: PetMemory, today: LocalDate): Int {
        val yesterday = today.minus(1, DateTimeUnit.DAY)
        return if (memory.lastTreatDay == yesterday) memory.streak + 1 else 1
    }
}
