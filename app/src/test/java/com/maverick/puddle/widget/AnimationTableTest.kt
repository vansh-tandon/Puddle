package com.maverick.puddle.widget

import com.maverick.puddle.R
import com.maverick.puddle.data.AndroidTimingValidation
import com.maverick.puddle.data.ConfigLoad
import com.maverick.puddle.data.ConfigLoader
import com.maverick.puddle.data.PuddleConfigReader
import com.maverick.puddle.shared.pet.PetActivity
import com.maverick.puddle.shared.pet.PetReaction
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

    /** The frame images a layout shows, in order. */
    private fun framesIn(animation: Animation): List<String> =
        Regex("""android:src="@drawable/(\w+)"""").findAll(layoutFile(animation)).map { it.groupValues[1] }.toList()

    private val timing =
        (PuddleConfigReader.read(File("src/main/assets/${ConfigLoader.BUNDLED_CONFIG_FILE}").readText()) as ConfigLoad.Loaded).config.timing

    /** Every animation, with its name and the speed the bundled config gives it. */
    private val allAnimations: List<Triple<String, Animation, Int>> =
        PetActivity.entries.map { Triple(it.name, AnimationTable.of(it), timing.frameMillis.of(it)) } +
            PetReaction.entries.map { Triple(it.name, AnimationTable.of(it), timing.frameMillis.of(it)) }

    // ---- Every animation ----------------------------------------------------------------

    @Test
    fun `each animation has its own layout`() {
        val layouts = allAnimations.map { (_, animation, _) -> animation.layout }

        assertEquals(layouts.size, layouts.toSet().size)
    }

    @Test
    fun `the table's frame counts match the frames in the layout file`() {
        for ((name, animation, _) in allAnimations) {
            assertEquals("frames plus padding for $name", animation.frames + animation.paddingFrames, framesIn(animation).size)
        }
    }

    @Test
    fun `each layout's starting speed matches the config`() {
        // Android shows a layout before the app can run, so the layout file must carry
        // the same speed as the config file.
        for ((name, animation, configSpeed) in allAnimations) {
            val startingSpeed = Regex("""android:flipInterval="(\d+)"""").find(layoutFile(animation))?.groupValues?.get(1)?.toInt()

            assertEquals("starting speed for $name", configSpeed, startingSpeed)
        }
    }

    @Test
    fun `each layout has the two views the renderer relies on, and starts by itself`() {
        for ((name, animation, _) in allAnimations) {
            val layout = layoutFile(animation)

            assertTrue("pet_root in $name", layout.contains("""android:id="@+id/pet_root""""))
            assertTrue("pet_frames in $name", layout.contains("""android:id="@+id/pet_frames""""))
            assertTrue("autoStart in $name", layout.contains("""android:autoStart="true""""))
        }
    }

    // ---- Reactions -----------------------------------------------------------------------

    @Test
    fun `resting animations have no padding, and reactions do`() {
        for (activity in PetActivity.entries) assertEquals("$activity", 0, AnimationTable.of(activity).paddingFrames)
        for (reaction in PetReaction.entries) assertTrue("$reaction", AnimationTable.of(reaction).paddingFrames > 0)
    }

    @Test
    fun `a reaction's padding repeats the first frame of the resting animation it returns to`() {
        // This is what makes the return to resting invisible.
        for (reaction in PetReaction.entries) {
            val animation = AnimationTable.of(reaction)
            val returnsTo = if (reaction == PetReaction.Grumpy) PetActivity.Sleeping else PetActivity.Idle
            val restingPose = framesIn(AnimationTable.of(returnsTo)).first()

            val padding = framesIn(animation).takeLast(animation.paddingFrames)

            assertEquals("padding for $reaction", List(animation.paddingFrames) { restingPose }, padding)
        }
    }

    @Test
    fun `the padding outlasts the return margin, with room to spare`() {
        // Measured on test devices: the return lands up to 55 ms late. The padding must still
        // be showing then.
        for (reaction in PetReaction.entries) {
            val paddingMillis = AnimationTable.of(reaction).paddingFrames * timing.frameMillis.of(reaction)

            assertTrue("padding for $reaction is $paddingMillis ms", paddingMillis >= 300)
            assertTrue("padding for $reaction is $paddingMillis ms", paddingMillis >= timing.returnMarginMillis + 200)
        }
    }

    @Test
    fun `no reaction can hold the tap handler too long, even at the slowest speed the config allows`() {
        val slowestFrame = AndroidTimingValidation.reactionFrameRange.last
        val longestMargin = AndroidTimingValidation.returnMarginRange.last

        for (reaction in PetReaction.entries) {
            val worstCase = AnimationTable.holdMillis(ReactionScene(reaction, slowestFrame, longestMargin))

            assertTrue("$reaction could hold the handler for $worstCase ms", worstCase <= AnimationTable.MAX_HOLD_MILLIS)
        }
    }

    @Test
    fun `the wait is the reaction's own frames plus the margin, without the padding`() {
        val bounce = ReactionScene(PetReaction.Bounce, frameMillis = 125, returnMarginMillis = 100)

        assertEquals(8 * 125 + 100L, AnimationTable.holdMillis(bounce))
    }
}
