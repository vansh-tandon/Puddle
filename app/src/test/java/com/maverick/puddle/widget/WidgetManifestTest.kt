package com.maverick.puddle.widget

import android.appwidget.AppWidgetManager
import android.content.Intent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class WidgetManifestTest {

    private val providerEntry: String = run {
        val manifest = File("src/main/AndroidManifest.xml").readText()
        val start = manifest.indexOf("""android:name=".widget.PuddleWidgetProvider"""")
        assertTrue("the manifest must declare the widget provider", start >= 0)
        manifest.substring(manifest.lastIndexOf("<receiver", start), manifest.indexOf("</receiver>", start))
    }

    private val actionsInManifest: Set<String> =
        Regex("""<action android:name="([^"]+)"""").findAll(providerEntry).map { it.groupValues[1] }.toSet()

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
    fun `the provider is not exported, so other apps cannot send it fake taps`() {
        assertTrue(providerEntry.contains("""android:exported="false""""))
    }

    @Test
    fun `the tap action is private to the app and is not listed in the manifest`() {
        assertTrue(PetRenderer.ACTION_PET_TAPPED !in actionsInManifest)
    }
}
