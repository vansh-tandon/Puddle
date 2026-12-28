package com.maverick.puddle.widget

import com.maverick.puddle.data.ConfigLoad
import com.maverick.puddle.data.ConfigSource
import com.maverick.puddle.data.MemoryLoad
import com.maverick.puddle.data.PetStorage
import com.maverick.puddle.data.PuddleConfig
import com.maverick.puddle.shared.pet.PetActivity
import com.maverick.puddle.shared.pet.PetMemory
import com.maverick.puddle.shared.pet.PetReaction
import com.maverick.puddle.shared.pet.PetRules
import kotlinx.datetime.LocalDateTime

data class RestingScene(
    val activity: PetActivity,
    val frameMillis: Int,
)

data class ReactionScene(
    val reaction: PetReaction,
    val frameMillis: Int,
    val returnMarginMillis: Int,
)

class PetInteractor(
    private val configSource: ConfigSource,
    private val storage: PetStorage,
    private val tapGate: TapGate,
) {

    fun restingScene(now: LocalDateTime): RestingScene? {
        val config = usableConfig() ?: return null
        val activity = PetRules.activityAt(config.behaviour, now)
        return RestingScene(activity, config.timing.frameMillis.of(activity))
    }

    suspend fun onTap(pet: Pet, now: LocalDateTime, elapsedMillis: Long): ReactionScene? {
        val config = usableConfig() ?: return null

        // Checked before loading memory, so a queued tap can't use up the day's treat.
        if (!tapGate.shouldReact(pet, elapsedMillis, config.timing.ignoreTapsAfterReactionMillis)) {
            puddleLog.i { "$pet tap dropped: it was queued behind the last reaction" }
            return null
        }

        val reaction = when (val load = storage.load(pet)) {
            is MemoryLoad.Loaded -> decideAndRemember(pet, config, load.memory, now)
            MemoryLoad.NothingSaved -> decideAndRemember(pet, config, PetMemory(), now)
            MemoryLoad.Failed -> {
                // The memory may still be fine on disk, so don't save over it with a guess.
                puddleLog.w { "memory could not be read: plain reaction, nothing saved" }
                PetRules.onTapWithoutMemory(config.behaviour, now)
            }
        }
        puddleLog.i { "$pet tap: $reaction" }
        return ReactionScene(
            reaction = reaction,
            frameMillis = config.timing.frameMillis.of(reaction),
            returnMarginMillis = config.timing.returnMarginMillis,
        )
    }

    fun reactionEnded(pet: Pet, elapsedMillis: Long) {
        tapGate.reactionEnded(pet, elapsedMillis)
    }

    private suspend fun decideAndRemember(
        pet: Pet,
        config: PuddleConfig,
        memory: PetMemory,
        now: LocalDateTime,
    ): PetReaction {
        val outcome = PetRules.onTap(config.behaviour, memory, now)
        if (outcome.memory != memory && !storage.save(pet, outcome.memory)) {
            puddleLog.w { "memory could not be saved" }
        }
        return outcome.reaction
    }

    private fun usableConfig(): PuddleConfig? = when (val load = configSource.load()) {
        is ConfigLoad.Loaded -> load.config
        is ConfigLoad.BehaviourRejected -> {
            puddleLog.e { "config rejected, behaviour section: ${load.problem}" }
            null
        }
        is ConfigLoad.TimingRejected -> {
            puddleLog.e { "config rejected, android section: ${load.problem}" }
            null
        }
    }
}
