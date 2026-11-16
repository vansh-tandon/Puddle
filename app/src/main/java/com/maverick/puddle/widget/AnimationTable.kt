package com.maverick.puddle.widget

import androidx.annotation.LayoutRes
import com.maverick.puddle.R
import com.maverick.puddle.shared.pet.PetActivity
import com.maverick.puddle.shared.pet.PetReaction

/** One animation as the widget plays it. */
data class Animation(
    /** The layout holding this animation's frames. Each animation has its own. */
    @param:LayoutRes val layout: Int,
    /** How many frames the animation itself has. */
    val frames: Int,
    /**
     * Reactions only: how many extra frames repeat the resting pose after the reaction.
     * The return to resting lands while these are showing, so it cannot be seen.
     */
    val paddingFrames: Int = 0,
)

/**
 * Which layout plays which animation.
 *
 * This sits beside the layouts, and not in the config, because it describes the art
 * itself: it must match the frames in each layout file, and unit tests check that it
 * does. Changing art needs a new release of the app, so a config could not change it.
 */
object AnimationTable {

    /**
     * The longest the app may hold its tap handler open for one reaction.
     *
     * Android kills an app that holds one for about ten seconds (measured on test devices).
     * Half of that leaves room for a slow start. A unit test checks that no reaction can
     * exceed this at the slowest speed the config allows.
     */
    const val MAX_HOLD_MILLIS = 5_000

    fun of(activity: PetActivity): Animation = when (activity) {
        PetActivity.Idle -> Animation(R.layout.pet_idle, frames = 12)
        PetActivity.Sleeping -> Animation(R.layout.pet_sleeping, frames = 4)
    }

    fun of(reaction: PetReaction): Animation = when (reaction) {
        PetReaction.Bounce -> Animation(R.layout.pet_reaction_bounce, frames = 8, paddingFrames = 8)
        PetReaction.Wobble -> Animation(R.layout.pet_reaction_wobble, frames = 8, paddingFrames = 8)
        PetReaction.Spin -> Animation(R.layout.pet_reaction_spin, frames = 8, paddingFrames = 8)
        PetReaction.Treat -> Animation(R.layout.pet_reaction_treat, frames = 10, paddingFrames = 8)
        PetReaction.Grumpy -> Animation(R.layout.pet_reaction_grumpy, frames = 6, paddingFrames = 8)
    }

    /** How long to wait after showing a reaction before returning to resting. Padding is not counted. */
    fun holdMillis(scene: ReactionScene): Long =
        of(scene.reaction).frames.toLong() * scene.frameMillis + scene.returnMarginMillis
}
