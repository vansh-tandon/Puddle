package com.maverick.puddle.shared.config

import com.maverick.puddle.shared.pet.PetReaction

/** The one thing that is wrong with a config. A config is rejected at the first problem found. */
enum class ConfigProblem {
    /** The text is not JSON, a key is missing, or a value has the wrong type. */
    MalformedJson,

    /** The file's schema version is not one this app understands. */
    UnsupportedSchemaVersion,

    /** A sleep time is not written as HH:MM, or is not a real time of day. */
    InvalidSleepTime,

    /** A tap reaction has a name this app does not know. */
    UnknownReaction,

    /** The list of tap reactions is empty. */
    NoTapReactions,

    /** A tap reaction is not one of the playful ones (bounce, wobble, spin). */
    NonPlayfulTapReaction,
}

/**
 * Checks a config object, wherever it came from.
 *
 * This is separate from reading JSON on purpose: a config assembled from another source,
 * such as individual Firebase values, goes through exactly the same check.
 */
object BehaviourConfigValidation {

    private val playfulReactions = setOf(PetReaction.Bounce, PetReaction.Wobble, PetReaction.Spin)

    /** Returns what is wrong with [config], or null if it is valid. */
    fun problemWith(config: BehaviourConfig): ConfigProblem? = when {
        config.tapReactions.isEmpty() -> ConfigProblem.NoTapReactions
        config.tapReactions.any { it !in playfulReactions } -> ConfigProblem.NonPlayfulTapReaction
        else -> null
    }
}
