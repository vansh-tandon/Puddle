package com.maverick.puddle.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.widget.RemoteViews
import androidx.core.app.PendingIntentCompat
import androidx.core.os.bundleOf
import com.maverick.puddle.data.PetStorage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.toKotlinLocalDateTime
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

// Never rename this class: Android remembers placed widgets by its name.
class PuddleWidgetProvider : AppWidgetProvider(), KoinComponent {

    private val interactor: PetInteractor by inject()
    private val storage: PetStorage by inject()

    // Always re-send: after an app update the launcher can still be holding the old version's views.
    override fun onUpdate(context: Context, manager: AppWidgetManager, widgetIds: IntArray) {
        // Not widgetIds: Android's 30-minute update can leave out widgets added since the app was updated.
        handleInBackground { showResting(context, allWidgetIds(context)) }
    }

    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, widgetId: Int, newOptions: Bundle) {
        handleInBackground { showResting(context, intArrayOf(widgetId)) }
    }

    override fun onDeleted(context: Context, widgetIds: IntArray) {
        handleInBackground {
            if (!storage.forgetWidgets(widgetIds)) puddleLog.w { "removed widgets could not be forgotten" }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            PetRenderer.ACTION_PET_TAPPED -> handleInBackground { onPetTapped(context, widgetIdIn(intent)) }

            ACTION_WIDGET_PINNED -> handleInBackground {
                onWidgetPinned(context, widgetIdIn(intent), intent.getStringExtra(EXTRA_PET))
            }

            // Not onRestored: Android calls onUpdate right after it, before the pets have moved to their new IDs.
            AppWidgetManager.ACTION_APPWIDGET_RESTORED -> handleInBackground { onWidgetsRestored(context, intent) }

            // Keep in sync with the manifest.
            Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED -> {
                puddleLog.i { "clock changed" }
                handleInBackground { showResting(context, allWidgetIds(context)) }
            }

            else -> super.onReceive(context, intent)
        }
    }

    // Call at most once per event: a second goAsync() returns null.
    private fun handleInBackground(work: suspend () -> Unit) {
        val handlerHeld = goAsync()
        scope.launch {
            try {
                work()
            } finally {
                handlerHeld.finish()
            }
        }
    }

    private suspend fun onPetTapped(context: Context, tappedWidgetId: Int) {
        val pets = petsOn(allWidgetIds(context)) ?: return
        val pet = pets[tappedWidgetId] ?: return
        val reaction = interactor.onTap(pet, localNow(), SystemClock.elapsedRealtime()) ?: return
        val thisPetsWidgets = pets.filterValues { it == pet }

        show(context, thisPetsWidgets) { widgetId, _ -> PetRenderer.reaction(context, pet, widgetId, reaction) }
        delay(AnimationTable.holdMillis(pet, reaction))
        showResting(context, thisPetsWidgets.keys.toIntArray())

        interactor.reactionEnded(pet, SystemClock.elapsedRealtime())
    }

    private suspend fun onWidgetPinned(context: Context, widgetId: Int, petName: String?) {
        val pet = Pet.named(petName)
        if (pet == null || widgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            puddleLog.w { "pinned widget not saved: widget $widgetId, pet $petName" }
            return
        }
        if (!storage.saveWidgetPet(widgetId, pet)) puddleLog.w { "$pet could not be saved for widget $widgetId" }
        showResting(context, intArrayOf(widgetId))
    }

    private suspend fun onWidgetsRestored(context: Context, intent: Intent) {
        val oldIds = intent.getIntArrayExtra(AppWidgetManager.EXTRA_APPWIDGET_OLD_IDS) ?: return
        val newIds = intent.getIntArrayExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS) ?: return
        val moved = storage.moveWidgets(oldIds, newIds)
        puddleLog.i { "widgets restored: ${oldIds.toList()} are now ${newIds.toList()}, saved=$moved" }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val restoreCompleted = bundleOf(AppWidgetManager.OPTION_APPWIDGET_RESTORE_COMPLETED to true)
            val manager = AppWidgetManager.getInstance(context)
            for (widgetId in newIds) manager.updateAppWidgetOptions(widgetId, restoreCompleted)
        }
        showResting(context, newIds)
    }

    private suspend fun showResting(context: Context, widgetIds: IntArray) {
        val scene = interactor.restingScene(localNow()) ?: return
        val pets = petsOn(widgetIds) ?: return
        show(context, pets) { widgetId, pet -> PetRenderer.resting(context, pet, widgetId, scene) }
        puddleLog.i { "$pets resting: ${scene.activity} at ${scene.frameMillis} ms per frame" }
    }

    private suspend fun petsOn(widgetIds: IntArray): Map<Int, Pet>? {
        val pets = storage.widgetPets(widgetIds)
        if (pets == null) puddleLog.w { "widget pets could not be read: widgets left as they are" }
        return pets
    }

    private fun show(context: Context, pets: Map<Int, Pet>, viewsFor: (widgetId: Int, pet: Pet) -> RemoteViews) {
        val manager = AppWidgetManager.getInstance(context)
        for ((widgetId, pet) in pets) manager.updateAppWidget(widgetId, viewsFor(widgetId, pet))
    }

    private fun allWidgetIds(context: Context): IntArray =
        AppWidgetManager.getInstance(context).getAppWidgetIds(ComponentName(context, PuddleWidgetProvider::class.java))

    private fun widgetIdIn(intent: Intent): Int =
        intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)

    private fun localNow(): LocalDateTime = java.time.LocalDateTime.now().toKotlinLocalDateTime()

    companion object {
        const val ACTION_WIDGET_PINNED = "com.maverick.puddle.action.WIDGET_PINNED"
        private const val EXTRA_PET = "pet"

        // Lives in the companion because Android creates a new provider for every event.
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

        // Mutable, because Android adds the new widget's ID to it.
        fun pinnedCallback(context: Context, pet: Pet): PendingIntent? =
            PendingIntentCompat.getBroadcast(
                context,
                pet.ordinal,
                Intent(context, PuddleWidgetProvider::class.java)
                    .setAction(ACTION_WIDGET_PINNED)
                    .putExtra(EXTRA_PET, pet.name),
                PendingIntent.FLAG_UPDATE_CURRENT,
                true,
            )
    }
}
