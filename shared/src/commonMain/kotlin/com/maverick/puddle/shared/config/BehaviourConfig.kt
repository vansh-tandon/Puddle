package com.maverick.puddle.shared.config

import com.maverick.puddle.shared.pet.PetReaction
import kotlinx.datetime.LocalTime

/**
 * The values that shape how the pet behaves. None of them is written into the rules.
 *
 * This is plain data. Reading it from JSON and checking it are separate steps, so that
 * any source (a bundled file now, Firebase later) can supply it.
 *
 * The rules expect a config that has passed validation: in particular, [tapReactions]
 * must not be empty.
 */
data class BehaviourConfig(
    val sleep: SleepWindow,
    /** Whether the first tap of a pet day gets the special treat reaction. */
    val treatsEnabled: Boolean,
    /** The playful reactions, in the order they take turns. */
    val tapReactions: List<PetReaction>,
)

/**
 * When the pet sleeps, in the user's local time.
 *
 * The window may cross midnight (22:00 to 07:00). If [from] and [until] are equal,
 * the pet never sleeps. [until] is also the moment a new pet day starts.
 */
data class SleepWindow(
    val from: LocalTime,
    val until: LocalTime,
)
