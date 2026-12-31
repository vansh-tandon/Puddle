package com.maverick.puddle.widget

import android.appwidget.AppWidgetManager
import android.content.Intent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class WidgetManifestTest {

    private val manifest = File("src/main/AndroidManifest.xml").readText()

    private val receivers = Regex("""<receiver.*?</receiver>""", RegexOption.DOT_MATCHES_ALL).findAll(manifest).map { it.value }.toList()

    private val actionsInManifest: Set<String> =
        Regex("""<action android:name="([^"]+)"""").findAll(receivers.first()).map { it.groupValues[1] }.toSet()

    @Test
    fun `one receiver handles every pet`() {
        assertEquals(1, receivers.size)
        assertTrue(receivers.single().contains("""android:name=".widget.${PuddleWidgetProvider::class.java.simpleName}""""))
        assertTrue(receivers.single().contains("""android:resource="@xml/puddle_widget_info""""))
    }

    @Test
    fun `the manifest lists exactly the system events the provider handles`() {
        val handledByTheProvider = setOf(
            AppWidgetManager.ACTION_APPWIDGET_UPDATE,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
        )

        assertEquals(handledByTheProvider, actionsInManifest)
    }

    @Test
    fun `the provider is not exported, so other apps cannot send fake taps`() {
        assertTrue(receivers.all { it.contains("""android:exported="false"""") })
    }

    @Test
    fun `the app's own actions are private and are not listed in the manifest`() {
        assertTrue(PetRenderer.ACTION_PET_TAPPED !in actionsInManifest)
        assertTrue(PuddleWidgetProvider.ACTION_WIDGET_PINNED !in actionsInManifest)
    }

    // Android shows this layout on every widget during an app update, whatever its pet.
    @Test
    fun `the starting layout shows no pet`() {
        val widgetInfo = File("src/main/res/xml/puddle_widget_info.xml").readText()
        val startingLayout = Regex("""android:initialLayout="@layout/(\w+)"""").find(widgetInfo)!!.groupValues[1]

        assertTrue("@drawable/" !in File("src/main/res/layout/$startingLayout.xml").readText())
    }

    @Test
    fun `the provider still has the name placed widgets know`() {
        assertEquals("com.maverick.puddle.widget.PuddleWidgetProvider", PuddleWidgetProvider::class.java.name)
    }
}
