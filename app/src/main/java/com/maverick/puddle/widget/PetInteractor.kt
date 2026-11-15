package com.maverick.puddle.widget

import com.maverick.puddle.data.ConfigLoad
import com.maverick.puddle.data.ConfigSource
import com.maverick.puddle.data.PuddleConfig
import com.maverick.puddle.shared.pet.PetActivity
import com.maverick.puddle.shared.pet.PetRules
import kotlinx.datetime.LocalDateTime

/** What the widget shows while nobody is touching the pet. */
data class RestingScene(
    val activity: PetActivity,
    /** How long each frame stays on screen, from the config. */
    val frameMillis: Int,
)

/**
 * Works out what the pet should do. It loads what is needed, asks the shared rules, and
 * hands back the answer. It never touches the widget itself.
 *
 * It is a class of its own, and not part of the widget provider, so that it can be
 * unit-tested: Android creates the provider itself, which makes that class hard to test.
 */
class PetInteractor(private val configSource: ConfigSource) {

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
