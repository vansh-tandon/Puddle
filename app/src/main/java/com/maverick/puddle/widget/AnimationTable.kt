package com.maverick.puddle.widget

import androidx.annotation.LayoutRes
import com.maverick.puddle.R
import com.maverick.puddle.shared.pet.PetActivity
import com.maverick.puddle.shared.pet.PetReaction

data class Animation(
    @param:LayoutRes val layout: Int,
    val frames: Int,
    val paddingFrames: Int = 0,
)

object AnimationTable {

    // Android kills the app after about 10 s of holding the tap handler; half leaves room for a slow start.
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

    fun holdMillis(scene: ReactionScene): Long =
        of(scene.reaction).frames.toLong() * scene.frameMillis + scene.returnMarginMillis
}
