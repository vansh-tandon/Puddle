package com.maverick.puddle.widget

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.maverick.puddle.R

object PetRenderer {

    const val ACTION_PET_TAPPED = "com.maverick.puddle.action.PET_TAPPED"

    fun resting(context: Context, scene: RestingScene): RemoteViews =
        petViews(context, AnimationTable.of(scene.activity), scene.frameMillis)

    fun reaction(context: Context, scene: ReactionScene): RemoteViews =
        petViews(context, AnimationTable.of(scene.reaction), scene.frameMillis)

    private fun petViews(context: Context, animation: Animation, frameMillis: Int): RemoteViews =
        RemoteViews(context.packageName, animation.layout).apply {
            setInt(R.id.pet_frames, "setFlipInterval", frameMillis)
            // Reactions take taps too, so a reaction left playing by a lost return can be fixed with a tap.
            setOnClickPendingIntent(R.id.pet_root, tapIntent(context))
        }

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
