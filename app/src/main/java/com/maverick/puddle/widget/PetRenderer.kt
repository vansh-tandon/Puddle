package com.maverick.puddle.widget

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.maverick.puddle.R

object PetRenderer {

    const val ACTION_PET_TAPPED = "com.maverick.puddle.action.PET_TAPPED"

    fun resting(context: Context, pet: Pet, scene: RestingScene): RemoteViews =
        petViews(context, pet, AnimationTable.of(pet, scene.activity), scene.frameMillis)

    fun reaction(context: Context, pet: Pet, scene: ReactionScene): RemoteViews =
        petViews(context, pet, AnimationTable.of(pet, scene.reaction), scene.frameMillis)

    private fun petViews(context: Context, pet: Pet, animation: Animation, frameMillis: Int): RemoteViews =
        RemoteViews(context.packageName, animation.layout).apply {
            setInt(R.id.pet_frames, "setFlipInterval", frameMillis)
            // Reactions take taps too, so a reaction left playing by a lost return can be fixed with a tap.
            setOnClickPendingIntent(R.id.pet_root, tapPendingIntent(context, pet))
        }

    internal fun tapIntent(context: Context, pet: Pet): Intent =
        Intent(context, pet.provider).setAction(ACTION_PET_TAPPED)

    private fun tapPendingIntent(context: Context, pet: Pet): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            0,
            tapIntent(context, pet),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
}
