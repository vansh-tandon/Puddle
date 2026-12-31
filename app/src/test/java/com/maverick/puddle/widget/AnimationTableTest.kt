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

class AnimationTableTest {

    private fun layoutFile(animation: Animation): String {
        val name = R.layout::class.java.fields.first { it.getInt(null) == animation.layout }.name
        return File("src/main/res/layout/$name.xml").readText()
    }

    private fun framesIn(animation: Animation): List<String> =
        Regex("""android:src="@drawable/(\w+)"""").findAll(layoutFile(animation)).map { it.groupValues[1] }.toList()

    private val timing =
        (PuddleConfigReader.read(File("src/main/assets/${ConfigLoader.BUNDLED_CONFIG_FILE}").readText()) as ConfigLoad.Loaded).config.timing

    private val allAnimations: List<Triple<String, Animation, Int>> =
        Pet.entries.flatMap { pet ->
            PetActivity.entries.map { Triple("$pet $it", AnimationTable.of(pet, it), timing.frameMillis.of(it)) } +
                PetReaction.entries.map { Triple("$pet $it", AnimationTable.of(pet, it), timing.frameMillis.of(it)) }
        }

    private val allReactions: List<Pair<Pet, PetReaction>> =
        Pet.entries.flatMap { pet -> PetReaction.entries.map { pet to it } }

    @Test
    fun `each animation has its own layout`() {
        val layouts = allAnimations.map { (_, animation, _) -> animation.layout }

        assertEquals(layouts.size, layouts.toSet().size)
    }

    @Test
    fun `every pet plays the same frames as Puddle, drawn as itself`() {
        for (pet in Pet.entries - Pet.Puddle) {
            val asThisPet = "pet_${pet.name.lowercase()}_"

            for (activity in PetActivity.entries) {
                val puddles = framesIn(AnimationTable.of(Pet.Puddle, activity))
                assertEquals("$pet $activity", puddles.map { it.replaceFirst("pet_", asThisPet) }, framesIn(AnimationTable.of(pet, activity)))
            }
            for (reaction in PetReaction.entries) {
                val puddles = framesIn(AnimationTable.of(Pet.Puddle, reaction))
                assertEquals("$pet $reaction", puddles.map { it.replaceFirst("pet_", asThisPet) }, framesIn(AnimationTable.of(pet, reaction)))
            }
        }
    }

    @Test
    fun `each pet's portrait is the first frame of its own idle animation`() {
        for (pet in Pet.entries) {
            val portrait = R.drawable::class.java.fields.first { it.getInt(null) == pet.portrait }.name

            assertEquals("$pet", framesIn(AnimationTable.of(pet, PetActivity.Idle)).first(), portrait)
        }
    }

    @Test
    fun `each pet has its own name in the app`() {
        for (pet in Pet.entries) {
            val displayName = R.string::class.java.fields.first { it.getInt(null) == pet.displayName }.name

            assertEquals("$pet", "pet_${pet.name.lowercase()}", displayName)
        }
    }

    @Test
    fun `every layout is read out as its own pet`() {
        for (pet in Pet.entries) {
            val label = if (pet == Pet.Puddle) "widget_content_description" else "${pet.name.lowercase()}_content_description"
            val layouts = PetActivity.entries.map { AnimationTable.of(pet, it) } + PetReaction.entries.map { AnimationTable.of(pet, it) }

            for (animation in layouts) {
                assertTrue("$pet", layoutFile(animation).contains("""android:contentDescription="@string/$label""""))
            }
        }
    }

    @Test
    fun `the table's frame counts match the frames in the layout file`() {
        for ((name, animation, _) in allAnimations) {
            assertEquals("frames plus padding for $name", animation.frames + animation.paddingFrames, framesIn(animation).size)
        }
    }

    @Test
    fun `each layout's starting speed matches the config`() {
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

    @Test
    fun `resting animations have no padding, and reactions do`() {
        for (activity in PetActivity.entries) assertEquals("$activity", 0, AnimationTable.of(Pet.Puddle, activity).paddingFrames)
        for (reaction in PetReaction.entries) assertTrue("$reaction", AnimationTable.of(Pet.Puddle, reaction).paddingFrames > 0)
    }

    @Test
    fun `a reaction's padding repeats the first frame of the resting animation it returns to`() {
        for ((pet, reaction) in allReactions) {
            val animation = AnimationTable.of(pet, reaction)
            val returnsTo = if (reaction == PetReaction.Grumpy) PetActivity.Sleeping else PetActivity.Idle
            val restingPose = framesIn(AnimationTable.of(pet, returnsTo)).first()

            val padding = framesIn(animation).takeLast(animation.paddingFrames)

            assertEquals("padding for $pet $reaction", List(animation.paddingFrames) { restingPose }, padding)
        }
    }

    @Test
    fun `the padding outlasts the return margin, with room to spare`() {
        for (reaction in PetReaction.entries) {
            val paddingMillis = AnimationTable.of(Pet.Puddle, reaction).paddingFrames * timing.frameMillis.of(reaction)

            assertTrue("padding for $reaction is $paddingMillis ms", paddingMillis >= 300)
            assertTrue("padding for $reaction is $paddingMillis ms", paddingMillis >= timing.returnMarginMillis + 200)
        }
    }

    @Test
    fun `no reaction can hold the tap handler too long, even at the slowest speed the config allows`() {
        val slowestFrame = AndroidTimingValidation.reactionFrameRange.last
        val longestMargin = AndroidTimingValidation.returnMarginRange.last

        for (reaction in PetReaction.entries) {
            val worstCase = AnimationTable.holdMillis(Pet.Puddle, ReactionScene(reaction, slowestFrame, longestMargin))

            assertTrue("$reaction could hold the handler for $worstCase ms", worstCase <= AnimationTable.MAX_HOLD_MILLIS)
        }
    }

    @Test
    fun `the wait is the reaction's own frames plus the margin, without the padding`() {
        val bounce = ReactionScene(PetReaction.Bounce, frameMillis = 125, returnMarginMillis = 100)

        assertEquals(8 * 125 + 100L, AnimationTable.holdMillis(Pet.Puddle, bounce))
    }
}
