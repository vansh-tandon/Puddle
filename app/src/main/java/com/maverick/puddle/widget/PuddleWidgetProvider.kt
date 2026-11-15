package com.maverick.puddle.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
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
        showResting(context, manager)
    }

    private fun showResting(context: Context, manager: AppWidgetManager) {
        val scene = interactor.restingScene(localNow()) ?: return // the interactor has logged why
        // Every copy of the widget shows the same pet.
        val allWidgets = manager.getAppWidgetIds(ComponentName(context, PuddleWidgetProvider::class.java))
        manager.updateAppWidget(allWidgets, PetRenderer.resting(context, scene))
        puddleLog.i { "resting: ${scene.activity} at ${scene.frameMillis} ms per frame, on ${allWidgets.size} widget(s)" }
    }

    private fun localNow(): LocalDateTime = java.time.LocalDateTime.now().toKotlinLocalDateTime()
}
