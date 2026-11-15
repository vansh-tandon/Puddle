package com.maverick.puddle.shared.pet

import kotlinx.datetime.LocalDate

/** What the pet does when nobody is touching it. These animations loop. */
enum class PetActivity {
    Idle,
    Sleeping,
}

/** A short one-off animation played in answer to a tap. */
enum class PetReaction {
    // The playful reactions. A normal tap cycles through these in the configured order.
    Bounce,
    Wobble,
    Spin,

    /** The first tap of a pet day, when treats are enabled. */
    Treat,

    /** A tap while the pet is asleep. */
    Grumpy,
}

/**
 * The few facts the pet remembers between taps.
 *
 * What the pet is doing right now (idle or sleeping) is deliberately not here.
 * It is worked out from the clock every time, so it can never be out of date.
 */
data class PetMemory(
    /** The pet day on which the last treat was given, or null if there has never been one. */
    val lastTreatDay: LocalDate? = null,
    /** How many pet days in a row have had a treat. */
    val streak: Int = 0,
    /** How many playful reactions have been played. Decides which one comes next. */
    val playfulCount: Int = 0,
)

/** The answer to one tap: what to play, and what to remember afterwards. */
data class TapOutcome(
    val reaction: PetReaction,
    val memory: PetMemory,
)
