package com.maverick.puddle.widget

import android.appwidget.AppWidgetManager
import android.content.Intent
import com.maverick.puddle.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class WidgetManifestTest {

    private val manifest = File("src/main/AndroidManifest.xml").readText()

    private fun providerEntry(pet: Pet): String {
        val start = manifest.indexOf("""android:name=".widget.${pet.provider.simpleName}"""")
        assertTrue("the manifest must declare $pet's widget provider", start >= 0)
        return manifest.substring(manifest.lastIndexOf("<receiver", start), manifest.indexOf("</receiver>", start))
    }

    private fun actionsInManifest(pet: Pet): Set<String> =
        Regex("""<action android:name="([^"]+)"""").findAll(providerEntry(pet)).map { it.groupValues[1] }.toSet()

    @Test
    fun `the manifest lists exactly the system events the providers handle`() {
        val handledByTheProvider = setOf(
            AppWidgetManager.ACTION_APPWIDGET_UPDATE,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
        )

        for (pet in Pet.entries) assertEquals("$pet", handledByTheProvider, actionsInManifest(pet))
    }

    @Test
    fun `every provider in the manifest belongs to a pet`() {
        val declared = Regex("""<receiver\s+android:name="\.widget\.(\w+)"""").findAll(manifest).map { it.groupValues[1] }.toList()

        assertEquals(Pet.entries.map { it.provider.simpleName }, declared)
    }

    @Test
    fun `no provider is exported, so other apps cannot send fake taps`() {
        for (pet in Pet.entries) assertTrue("$pet", providerEntry(pet).contains("""android:exported="false""""))
    }

    @Test
    fun `the tap action is private to the app and is not listed in the manifest`() {
        for (pet in Pet.entries) assertTrue("$pet", PetRenderer.ACTION_PET_TAPPED !in actionsInManifest(pet))
    }

    @Test
    fun `each widget is listed under its pet's name, with its own widget settings`() {
        for (pet in Pet.entries) {
            val name = pet.name.lowercase()
            val displayName = R.string::class.java.fields.first { it.getInt(null) == pet.displayName }.name

            assertEquals("$pet's name in the app", "pet_$name", displayName)
            assertTrue("$pet's label", providerEntry(pet).contains("""android:label="@string/pet_$name""""))
            assertTrue("$pet's settings", providerEntry(pet).contains("""android:resource="@xml/${name}_widget_info""""))
        }
    }

    // Android remembers placed widgets by this name, so changing it breaks them.
    @Test
    fun `each provider still has the name placed widgets know`() {
        val releasedNames = mapOf(
            Pet.Puddle to "com.maverick.puddle.widget.PuddleWidgetProvider",
            Pet.Mint to "com.maverick.puddle.widget.MintWidgetProvider",
            Pet.Lava to "com.maverick.puddle.widget.LavaWidgetProvider",
            Pet.Biscuit to "com.maverick.puddle.widget.BiscuitWidgetProvider",
        )

        assertEquals(releasedNames, Pet.entries.associateWith { it.provider.name })
    }
}
