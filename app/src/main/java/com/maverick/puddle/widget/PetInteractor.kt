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

/** What the widget shows while nobody is touching the pet. */
data class RestingScene(
    val activity: PetActivity,
    /** How long each frame stays on screen, from the config. */
    val frameMillis: Int,
)

/** What the widget plays in answer to a tap. */
data class ReactionScene(
    val reaction: PetReaction,
    /** How long each frame stays on screen, from the config. */
    val frameMillis: Int,
    /** Extra wait after the reaction's last frame before returning to resting, from the config. */
    val returnMarginMillis: Int,
)

/**
 * Works out what the pet should do. It loads what is needed, asks the shared rules, saves
 * what must be remembered, and hands back the answer. It never touches the widget itself.
 *
 * It is a class of its own, and not part of the widget provider, so that it can be
 * unit-tested: Android creates the provider itself, which makes that class hard to test.
 */
class PetInteractor(
    private val configSource: ConfigSource,
    private val storage: PetStorage,
    private val tapGate: TapGate,
) {

    /**
     * What the pet is doing at [now] when left alone.
     *
     * Returns null if the config was rejected. That cannot happen with the config file
     * that ships in the app, because a unit test checks it; it is handled so that a bad
     * config from another source could never crash the widget.
     */
    fun restingScene(now: LocalDateTime): RestingScene? {
        val config = usableConfig() ?: return null
        val activity = PetRules.activityAt(config.behaviour, now)
        return RestingScene(activity, config.timing.frameMillis.of(activity))
    }

    /**
     * Answers a tap. Returns the reaction to play, or null if the tap should be ignored.
     *
     * [now] is the local date and time, which the pet's rules need. [elapsedMillis] is
     * the time since boot, which only the tap gate needs.
     */
    suspend fun onTap(now: LocalDateTime, elapsedMillis: Long): ReactionScene? {
        val config = usableConfig() ?: return null

        // A tap that was queued behind the last reaction is dropped before anything is
        // decided, so it cannot use up the day's treat.
        if (!tapGate.shouldReact(elapsedMillis, config.timing.ignoreTapsAfterReactionMillis)) {
            puddleLog.i { "tap dropped: it was queued behind the last reaction" }
            return null
        }

        val reaction = when (val load = storage.load()) {
            is MemoryLoad.Loaded -> decideAndRemember(config, load.memory, now)
            MemoryLoad.NothingSaved -> decideAndRemember(config, PetMemory(), now)
            MemoryLoad.Failed -> {
                // The memory may still be intact on disk. Saving now would overwrite it
                // with a guess, so give a plain answer and save nothing.
                puddleLog.w { "memory could not be read: plain reaction, nothing saved" }
                PetRules.onTapWithoutMemory(config.behaviour, now)
            }
        }
        puddleLog.i { "tap: $reaction" }
        return ReactionScene(
            reaction = reaction,
            frameMillis = config.timing.frameMillis.of(reaction),
            returnMarginMillis = config.timing.returnMarginMillis,
        )
    }

    /** Tells the tap gate that the reaction is over. Call this when the pet is resting again. */
    fun reactionEnded(elapsedMillis: Long) {
        tapGate.reactionEnded(elapsedMillis)
    }

    private suspend fun decideAndRemember(config: PuddleConfig, memory: PetMemory, now: LocalDateTime): PetReaction {
        val outcome = PetRules.onTap(config.behaviour, memory, now)
        if (outcome.memory != memory && !storage.save(outcome.memory)) {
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
