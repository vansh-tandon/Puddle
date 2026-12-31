package com.maverick.puddle.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.SdkSuppress
import androidx.test.platform.app.InstrumentationRegistry
import com.maverick.puddle.data.PetStorage
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

@RunWith(AndroidJUnit4::class)
class PuddleWidgetProviderTest {

    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext

    @SdkSuppress(minSdkVersion = 31)
    @Test
    fun thePinCallbackIsMutable_soAndroidCanAddTheWidgetId() {
        for (pet in Pet.entries) assertFalse("$pet", PuddleWidgetProvider.pinnedCallback(context, pet)!!.isImmutable)
    }

    @Test
    fun eachPetHasItsOwnPinCallback() {
        val callbacks = Pet.entries.map { PuddleWidgetProvider.pinnedCallback(context, it) }

        assertEquals(Pet.entries.size, callbacks.toSet().size)
    }

    @Test
    fun whenAWidgetIsPinned_itsPetIsSaved() = runBlocking {
        val storage = GlobalContext.get().get<PetStorage>()
        val widgetId = Int.MAX_VALUE
        val handled = CountDownLatch(1)

        try {
            PuddleWidgetProvider.pinnedCallback(context, Pet.Mint)!!.send(
                context,
                0,
                Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId),
                PendingIntent.OnFinished { _, _, _, _, _ -> handled.countDown() },
                null,
            )

            assertTrue("the callback was not handled in time", handled.await(10, TimeUnit.SECONDS))
            assertEquals(mapOf(widgetId to Pet.Mint), storage.widgetPets(intArrayOf(widgetId)))
        } finally {
            storage.forgetWidgets(intArrayOf(widgetId))
        }
    }
}
