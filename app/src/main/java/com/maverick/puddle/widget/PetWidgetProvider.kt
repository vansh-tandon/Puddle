package com.maverick.puddle.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.SystemClock
import android.widget.RemoteViews
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.toKotlinLocalDateTime
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

abstract class PetWidgetProvider : AppWidgetProvider(), KoinComponent {

    private val pet = Pet.entries.first { it.provider == javaClass }
    private val interactor: PetInteractor by inject()

    // Always re-send: after an app update the launcher can still be holding the old version's views.
    override fun onUpdate(context: Context, manager: AppWidgetManager, widgetIds: IntArray) {
        showResting(context)
    }

    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, widgetId: Int, newOptions: Bundle) {
        showResting(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            PetRenderer.ACTION_PET_TAPPED -> onPetTapped(context)

            // Keep in sync with the manifest.
            Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED -> {
                puddleLog.i { "clock changed" }
                showResting(context)
            }

            else -> super.onReceive(context, intent)
        }
    }

    private fun onPetTapped(context: Context) {
        val handlerHeld = goAsync()
        scope.launch {
            try {
                val reaction = interactor.onTap(pet, localNow(), SystemClock.elapsedRealtime()) ?: return@launch

                showOnThisPetsWidgets(context, PetRenderer.reaction(context, pet, reaction))
                delay(AnimationTable.holdMillis(pet, reaction))
                showResting(context)

                interactor.reactionEnded(pet, SystemClock.elapsedRealtime())
            } finally {
                handlerHeld.finish()
            }
        }
    }

    private fun showResting(context: Context) {
        val scene = interactor.restingScene(localNow()) ?: return
        showOnThisPetsWidgets(context, PetRenderer.resting(context, pet, scene))
        puddleLog.i { "$pet resting: ${scene.activity} at ${scene.frameMillis} ms per frame" }
    }

    private fun showOnThisPetsWidgets(context: Context, views: RemoteViews) {
        val manager = AppWidgetManager.getInstance(context)
        val widgetIds = manager.getAppWidgetIds(ComponentName(context, pet.provider))
        manager.updateAppWidget(widgetIds, views)
    }

    private fun localNow(): LocalDateTime = java.time.LocalDateTime.now().toKotlinLocalDateTime()

    private companion object {
        // Lives in the companion because Android creates a new provider for every event.
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    }
}
