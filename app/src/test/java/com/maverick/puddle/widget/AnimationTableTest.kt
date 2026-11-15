package com.maverick.puddle.widget

import com.maverick.puddle.R
import com.maverick.puddle.data.ConfigLoad
import com.maverick.puddle.data.ConfigLoader
import com.maverick.puddle.data.PuddleConfigReader
import com.maverick.puddle.shared.pet.PetActivity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * The animation table, the layout files and the config file must agree with each other.
 * Nothing but these tests stops them drifting apart.
 */
class AnimationTableTest {

    // Unit tests run from the app module's folder, so these are the real files.
    private fun layoutFile(animation: Animation): String {
        val name = R.layout::class.java.fields.first { it.getInt(null) == animation.layout }.name
        return File("src/main/res/layout/$name.xml").readText()
    }

    private val bundledConfig =
        (PuddleConfigReader.read(File("src/main/assets/${ConfigLoader.BUNDLED_CONFIG_FILE}").readText()) as ConfigLoad.Loaded).config

    @Test
    fun `each resting animation has its own layout`() {
        val layouts = PetActivity.entries.map { AnimationTable.of(it).layout }

        assertEquals(layouts.size, layouts.toSet().size)
    }

    @Test
    fun `the table's frame count matches the frames in the layout file`() {
        for (activity in PetActivity.entries) {
            val animation = AnimationTable.of(activity)
            val framesInLayout = Regex("<ImageView").findAll(layoutFile(animation)).count()

            assertEquals("frames for $activity", animation.frames, framesInLayout)
        }
    }

    @Test
    fun `each layout's starting speed matches the config`() {
        // Android shows a layout before the app can run, so the layout file must carry
        // the same speed as the config file.
        for (activity in PetActivity.entries) {
            val layout = layoutFile(AnimationTable.of(activity))
            val startingSpeed = Regex("""android:flipInterval="(\d+)"""").find(layout)?.groupValues?.get(1)?.toInt()

            assertEquals("starting speed for $activity", bundledConfig.timing.frameMillis.of(activity), startingSpeed)
        }
    }

    @Test
    fun `each layout has the two views the renderer relies on, and starts by itself`() {
        for (activity in PetActivity.entries) {
            val layout = layoutFile(AnimationTable.of(activity))

            assertTrue("pet_root in $activity", layout.contains("""android:id="@+id/pet_root""""))
            assertTrue("pet_frames in $activity", layout.contains("""android:id="@+id/pet_frames""""))
            assertTrue("autoStart in $activity", layout.contains("""android:autoStart="true""""))
        }
    }
}
