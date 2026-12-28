package com.maverick.puddle.shared.config

import com.maverick.puddle.shared.pet.PetReaction
import kotlinx.datetime.LocalTime

data class BehaviourConfig(
    val sleep: SleepWindow,
    val treatsEnabled: Boolean,
    val tapReactions: List<PetReaction>,
)

// from == until means the pet never sleeps.
data class SleepWindow(
    val from: LocalTime,
    val until: LocalTime,
)
