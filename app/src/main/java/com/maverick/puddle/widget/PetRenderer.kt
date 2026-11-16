package com.maverick.puddle.widget

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.maverick.puddle.R

/**
 * Turns "what the pet is doing" into the views the launcher draws.
 *
 * Each animation has its own layout file. That matters: sending a different layout makes
 * the launcher build it fresh, so the animation starts at its first frame.
 */
object PetRenderer {

    const val ACTION_PET_TAPPED = "com.maverick.puddle.action.PET_TAPPED"

    /** The looping animation shown while nobody is touching the pet. */
    fun resting(context: Context, scene: RestingScene): RemoteViews =
        petViews(context, AnimationTable.of(scene.activity), scene.frameMillis)

    /** The one-off animation shown in answer to a tap. */
    fun reaction(context: Context, scene: ReactionScene): RemoteViews =
        petViews(context, AnimationTable.of(scene.reaction), scene.frameMillis)

    private fun petViews(context: Context, animation: Animation, frameMillis: Int): RemoteViews =
        RemoteViews(context.packageName, animation.layout).apply {
            // The layout file carries a starting speed. This replaces it with the config's.
            setInt(R.id.pet_frames, "setFlipInterval", frameMillis)
            // Every layout answers taps, reactions included. If a return to resting is
            // ever lost, a tap on the stuck reaction still works and puts things right.
            setOnClickPendingIntent(R.id.pet_root, tapIntent(context))
        }

    /** A tap on the pet sends this broadcast back to [PuddleWidgetProvider]. */
    private fun tapIntent(context: Context): PendingIntent {
        val intent = Intent(context, PuddleWidgetProvider::class.java).setAction(ACTION_PET_TAPPED)
        return PendingIntent.getBroadcast(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
