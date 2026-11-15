package com.maverick.puddle.widget

import androidx.annotation.LayoutRes
import com.maverick.puddle.R
import com.maverick.puddle.shared.pet.PetActivity

/** One animation as the widget plays it. */
data class Animation(
    /** The layout holding this animation's frames. Each animation has its own. */
    @param:LayoutRes val layout: Int,
    /** How many frames the layout holds. A unit test checks this against the layout file. */
    val frames: Int,
)

/**
 * Which layout plays which animation.
 *
 * This sits beside the layouts, and not in the config, because it describes the art
 * itself: it must match the frames in each layout file. Changing art needs a new release
 * of the app, so a config could not change it anyway.
 */
object AnimationTable {

    fun of(activity: PetActivity): Animation = when (activity) {
        PetActivity.Idle -> Animation(R.layout.pet_idle, frames = 12)
        PetActivity.Sleeping -> Animation(R.layout.pet_sleeping, frames = 4)
    }
}
