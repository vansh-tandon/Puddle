package com.maverick.puddle.data

import com.maverick.puddle.shared.pet.PetActivity
import com.maverick.puddle.shared.pet.PetReaction
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class AndroidTiming(
    val frameMillis: FrameMillis,
    val returnMarginMillis: Int,
    val ignoreTapsAfterReactionMillis: Int,
)

@Serializable
data class FrameMillis(
    val idle: Int,
    val sleeping: Int,
    val bounce: Int,
    val wobble: Int,
    val spin: Int,
    val treat: Int,
    val grumpy: Int,
) {
    fun of(activity: PetActivity): Int = when (activity) {
        PetActivity.Idle -> idle
        PetActivity.Sleeping -> sleeping
    }

    fun of(reaction: PetReaction): Int = when (reaction) {
        PetReaction.Bounce -> bounce
        PetReaction.Wobble -> wobble
        PetReaction.Spin -> spin
        PetReaction.Treat -> treat
        PetReaction.Grumpy -> grumpy
    }
}

enum class TimingProblem {
    MalformedJson,

    RestingFrameTimeOutOfRange,

    ReactionFrameTimeOutOfRange,

    ReturnMarginOutOfRange,

    IgnoreWindowOutOfRange,
}

object AndroidTimingJson {

    private val json = Json { ignoreUnknownKeys = true }

    fun parse(text: String): AndroidTiming? =
        try {
            json.decodeFromString<ConfigFile>(text).android
        } catch (e: IllegalArgumentException) {
            null
        }

    @Serializable
    private data class ConfigFile(val android: AndroidTiming)
}

object AndroidTimingValidation {

    val restingFrameRange = 50..2000

    // Lower than resting: Android kills the app if a tap handler is held for about 10 s.
    val reactionFrameRange = 50..400

    val returnMarginRange = 0..1000
    val ignoreWindowRange = 0..2000

    fun problemWith(timing: AndroidTiming): TimingProblem? {
        val frames = timing.frameMillis
        val restingTimes = PetActivity.entries.map(frames::of)
        val reactionTimes = PetReaction.entries.map(frames::of)
        return when {
            restingTimes.any { it !in restingFrameRange } -> TimingProblem.RestingFrameTimeOutOfRange
            reactionTimes.any { it !in reactionFrameRange } -> TimingProblem.ReactionFrameTimeOutOfRange
            timing.returnMarginMillis !in returnMarginRange -> TimingProblem.ReturnMarginOutOfRange
            timing.ignoreTapsAfterReactionMillis !in ignoreWindowRange -> TimingProblem.IgnoreWindowOutOfRange
            else -> null
        }
    }
}
