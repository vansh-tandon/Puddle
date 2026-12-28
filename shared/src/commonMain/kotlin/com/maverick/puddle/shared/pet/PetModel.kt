package com.maverick.puddle.shared.pet

import kotlinx.datetime.LocalDate

enum class PetActivity {
    Idle,
    Sleeping,
}

enum class PetReaction {
    Bounce,
    Wobble,
    Spin,
    Treat,
    Grumpy,
}

data class PetMemory(
    val lastTreatDay: LocalDate? = null,
    val streak: Int = 0,
    val playfulCount: Int = 0,
)

data class TapOutcome(
    val reaction: PetReaction,
    val memory: PetMemory,
)
