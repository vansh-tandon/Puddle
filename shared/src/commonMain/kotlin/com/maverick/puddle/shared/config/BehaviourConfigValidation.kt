package com.maverick.puddle.shared.config

import com.maverick.puddle.shared.pet.PetReaction

enum class ConfigProblem {
    MalformedJson,
    UnsupportedSchemaVersion,
    InvalidSleepTime,
    UnknownReaction,
    NoTapReactions,
    NonPlayfulTapReaction,
}

object BehaviourConfigValidation {

    private val playfulReactions = setOf(PetReaction.Bounce, PetReaction.Wobble, PetReaction.Spin)

    fun problemWith(config: BehaviourConfig): ConfigProblem? = when {
        config.tapReactions.isEmpty() -> ConfigProblem.NoTapReactions
        config.tapReactions.any { it !in playfulReactions } -> ConfigProblem.NonPlayfulTapReaction
        else -> null
    }
}
