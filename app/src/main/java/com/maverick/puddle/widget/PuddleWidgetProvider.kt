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

/**
 * The Android side of the widget. Android creates this class and calls it with events.
 *
 * It makes no decisions. It asks [PetInteractor] what the pet should do and asks
 * [PetRenderer] to draw it.
 */
class PuddleWidgetProvider : AppWidgetProvider(), KoinComponent {

    private val interactor: PetInteractor by inject()

    /**
     * Called by the system when a widget is added, every 30 minutes, after the phone
     * restarts and after the app is updated.
     *
     * The views are re-sent every time. After an app update the launcher may still hold
     * views built by the old version, and those only get replaced if we send new ones.
     */
    override fun onUpdate(context: Context, manager: AppWidgetManager, widgetIds: IntArray) {
        showResting(context)
    }

    /**
     * Called by the launcher when the widget is resized or its surroundings change.
     * It is one more chance to make sure the pet is showing the right thing.
     */
    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, widgetId: Int, newOptions: Bundle) {
        showResting(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            PetRenderer.ACTION_PET_TAPPED -> onPetTapped(context)

            // The clock or the time zone changed, so the pet may now be due to sleep or
            // wake. The actions listened for here must also be listed in the manifest.
            Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED -> {
                puddleLog.i { "clock changed" }
                showResting(context)
            }

            else -> super.onReceive(context, intent) // the system's own widget events
        }
    }

    /**
     * Plays a reaction, waits for it to finish, and returns to resting.
     *
     * goAsync() keeps this handler, and so the app, alive until finish() is called.
     * That is what guarantees the return to resting happens. While it is held, Android
     * queues any further taps; [TapGate] drops those when they arrive.
     */
    private fun onPetTapped(context: Context) {
        val handlerHeld = goAsync()
        scope.launch {
            try {
                val reaction = interactor.onTap(localNow(), SystemClock.elapsedRealtime()) ?: return@launch

                showOnAllWidgets(context, PetRenderer.reaction(context, reaction))
                delay(AnimationTable.holdMillis(reaction))
                showResting(context)

                interactor.reactionEnded(SystemClock.elapsedRealtime())
            } finally {
                handlerHeld.finish()
            }
        }
    }

    private fun showResting(context: Context) {
        val scene = interactor.restingScene(localNow()) ?: return // the interactor has logged why
        showOnAllWidgets(context, PetRenderer.resting(context, scene))
        puddleLog.i { "resting: ${scene.activity} at ${scene.frameMillis} ms per frame" }
    }

    /** Every copy of the widget shows the same pet. */
    private fun showOnAllWidgets(context: Context, views: RemoteViews) {
        val manager = AppWidgetManager.getInstance(context)
        val allWidgets = manager.getAppWidgetIds(ComponentName(context, PuddleWidgetProvider::class.java))
        manager.updateAppWidget(allWidgets, views)
    }

    private fun localNow(): LocalDateTime = java.time.LocalDateTime.now().toKotlinLocalDateTime()

    private companion object {
        /** Outlives any single event, because Android creates a new provider for each one. */
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    }
}
