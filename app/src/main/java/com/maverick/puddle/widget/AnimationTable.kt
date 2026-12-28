package com.maverick.puddle.widget

import androidx.annotation.LayoutRes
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

    fun of(pet: Pet, activity: PetActivity): Animation = when (activity) {
        PetActivity.Idle -> Animation(pet.layouts.idle, frames = 12)
        PetActivity.Sleeping -> Animation(pet.layouts.sleeping, frames = 4)
    }

    fun of(pet: Pet, reaction: PetReaction): Animation = when (reaction) {
        PetReaction.Bounce -> Animation(pet.layouts.bounce, frames = 8, paddingFrames = 8)
        PetReaction.Wobble -> Animation(pet.layouts.wobble, frames = 8, paddingFrames = 8)
        PetReaction.Spin -> Animation(pet.layouts.spin, frames = 8, paddingFrames = 8)
        PetReaction.Treat -> Animation(pet.layouts.treat, frames = 10, paddingFrames = 8)
        PetReaction.Grumpy -> Animation(pet.layouts.grumpy, frames = 6, paddingFrames = 8)
    }

    fun holdMillis(pet: Pet, scene: ReactionScene): Long =
        of(pet, scene.reaction).frames.toLong() * scene.frameMillis + scene.returnMarginMillis
}
