package com.maverick.puddle.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.maverick.puddle.R

object PetRenderer {

    const val ACTION_PET_TAPPED = "com.maverick.puddle.action.PET_TAPPED"

    fun resting(context: Context, pet: Pet, widgetId: Int, scene: RestingScene): RemoteViews =
        petViews(context, widgetId, AnimationTable.of(pet, scene.activity), scene.frameMillis)

    fun reaction(context: Context, pet: Pet, widgetId: Int, scene: ReactionScene): RemoteViews =
        petViews(context, widgetId, AnimationTable.of(pet, scene.reaction), scene.frameMillis)

    private fun petViews(context: Context, widgetId: Int, animation: Animation, frameMillis: Int): RemoteViews =
        RemoteViews(context.packageName, animation.layout).apply {
            setInt(R.id.pet_frames, "setFlipInterval", frameMillis)
            // Reactions take taps too, so a reaction left playing by a lost return can be fixed with a tap.
            setOnClickPendingIntent(R.id.pet_root, tapPendingIntent(context, widgetId))
        }

    internal fun tapIntent(context: Context, widgetId: Int): Intent =
        Intent(context, PuddleWidgetProvider::class.java)
            .setAction(ACTION_PET_TAPPED)
            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)

    internal fun tapPendingIntent(context: Context, widgetId: Int): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            widgetId,
            tapIntent(context, widgetId),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
}
