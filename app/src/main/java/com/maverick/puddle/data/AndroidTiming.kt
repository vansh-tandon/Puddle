package com.maverick.puddle.data

import com.maverick.puddle.shared.pet.PetActivity
import com.maverick.puddle.shared.pet.PetReaction
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * The timing values the Android widget needs. They come from the `android` section of
 * the config file, and only Android reads them.
 *
 * No field has a default value, so a missing key is an error and no timing value can
 * hide in code.
 */
@Serializable
data class AndroidTiming(
    val frameMillis: FrameMillis,
    /** Extra wait after a reaction's last frame before returning to resting. */
    val returnMarginMillis: Int,
    /** A tap arriving this soon after a reaction ended is dropped as a queued tap. */
    val ignoreTapsAfterReactionMillis: Int,
)

/** How long each frame stays on screen, for every animation. */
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

/** The one thing that is wrong with the Android timing values. */
enum class TimingProblem {
    /** The `android` section is missing, a key is missing, or a value has the wrong type. */
    MalformedJson,

    /** A looping animation's frame time is outside 50 to 2000 ms. */
    RestingFrameTimeOutOfRange,

    /** A reaction's frame time is outside 50 to 400 ms. */
    ReactionFrameTimeOutOfRange,

    /** The return margin is outside 0 to 1000 ms. */
    ReturnMarginOutOfRange,

    /** The tap-ignore window is outside 0 to 2000 ms. */
    IgnoreWindowOutOfRange,
}

/** Reads the `android` section of the config file. Returns null if it cannot be read. */
object AndroidTimingJson {

    private val json = Json { ignoreUnknownKeys = true }

    fun parse(text: String): AndroidTiming? =
        try {
            json.decodeFromString<ConfigFile>(text).android
        } catch (e: IllegalArgumentException) {
            // The JSON library reports every reading failure as a kind of IllegalArgumentException.
            null
        }

    /** The part of the config file this reader cares about. Other sections are ignored. */
    @Serializable
    private data class ConfigFile(val android: AndroidTiming)
}

/** Checks timing values, wherever they came from. */
object AndroidTimingValidation {

    private val restingFrameRange = 50..2000

    // Reactions are capped lower. The app holds the tap handler open for the whole
    // reaction, and Android kills the app if that lasts about ten seconds. At 400 ms per
    // frame, even a twelve-frame reaction stays under five seconds.
    private val reactionFrameRange = 50..400

    private val returnMarginRange = 0..1000
    private val ignoreWindowRange = 0..2000

    /** Returns what is wrong with [timing], or null if it is valid. */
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
