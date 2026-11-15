package com.maverick.puddle.widget

import android.content.Context
import android.widget.RemoteViews
import com.maverick.puddle.R

/**
 * Turns "what the pet is doing" into the views the launcher draws.
 *
 * Each animation has its own layout file. That matters: sending a different layout makes
 * the launcher build it fresh, so the animation starts at its first frame.
 */
object PetRenderer {

    /** The looping animation shown while nobody is touching the pet. */
    fun resting(context: Context, scene: RestingScene): RemoteViews =
        RemoteViews(context.packageName, AnimationTable.of(scene.activity).layout).apply {
            // The layout file carries a starting speed. This replaces it with the config's.
            setInt(R.id.pet_frames, "setFlipInterval", scene.frameMillis)
        }
}
