package com.maverick.puddle.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PetRendererTest {

    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun aTapGoesToTheProvider_andSaysWhichWidgetWasTapped() {
        val tap = PetRenderer.tapIntent(context, widgetId = 12)

        assertEquals(ComponentName(context, PuddleWidgetProvider::class.java), tap.component)
        assertEquals(PetRenderer.ACTION_PET_TAPPED, tap.action)
        assertEquals(12, tap.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID))
    }

    @Test
    fun twoWidgets_haveSeparateTaps() {
        val first = PetRenderer.tapPendingIntent(context, widgetId = 12)
        val second = PetRenderer.tapPendingIntent(context, widgetId = 13)

        assertNotEquals(first, second)
    }
}
