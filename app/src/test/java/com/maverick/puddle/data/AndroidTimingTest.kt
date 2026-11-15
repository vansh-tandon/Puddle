package com.maverick.puddle.data

import com.maverick.puddle.shared.pet.PetActivity
import com.maverick.puddle.shared.pet.PetReaction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AndroidTimingTest {

    private val valid = AndroidTiming(
        frameMillis = FrameMillis(idle = 250, sleeping = 600, bounce = 125, wobble = 126, spin = 127, treat = 128, grumpy = 150),
        returnMarginMillis = 100,
        ignoreTapsAfterReactionMillis = 100,
    )

    private fun withFrames(change: FrameMillis.() -> FrameMillis) = valid.copy(frameMillis = valid.frameMillis.change())

    // ---- Looking up a frame time ---------------------------------------------------------

    @Test
    fun `every animation has its own frame time`() {
        val frames = valid.frameMillis

        assertEquals(250, frames.of(PetActivity.Idle))
        assertEquals(600, frames.of(PetActivity.Sleeping))
        assertEquals(125, frames.of(PetReaction.Bounce))
        assertEquals(126, frames.of(PetReaction.Wobble))
        assertEquals(127, frames.of(PetReaction.Spin))
        assertEquals(128, frames.of(PetReaction.Treat))
        assertEquals(150, frames.of(PetReaction.Grumpy))
    }

    // ---- Checking the values -------------------------------------------------------------

    @Test
    fun `valid timing has no problem`() {
        assertNull(AndroidTimingValidation.problemWith(valid))
    }

    @Test
    fun `the edges of every range are accepted`() {
        val lowest = AndroidTiming(FrameMillis(50, 50, 50, 50, 50, 50, 50), returnMarginMillis = 0, ignoreTapsAfterReactionMillis = 0)
        val highest = AndroidTiming(FrameMillis(2000, 2000, 400, 400, 400, 400, 400), returnMarginMillis = 1000, ignoreTapsAfterReactionMillis = 2000)

        assertNull(AndroidTimingValidation.problemWith(lowest))
        assertNull(AndroidTimingValidation.problemWith(highest))
    }

    @Test
    fun `a looping animation must be between 50 and 2000 ms per frame`() {
        val tooFastOrSlow = listOf(
            withFrames { copy(idle = 49) },
            withFrames { copy(idle = 2001) },
            withFrames { copy(sleeping = 49) },
            withFrames { copy(sleeping = 2001) },
        )

        for (timing in tooFastOrSlow) {
            assertEquals(timing.toString(), TimingProblem.RestingFrameTimeOutOfRange, AndroidTimingValidation.problemWith(timing))
        }
    }

    @Test
    fun `every reaction must be between 50 and 400 ms per frame`() {
        val tooFastOrSlow = listOf(
            withFrames { copy(bounce = 49) }, withFrames { copy(bounce = 401) },
            withFrames { copy(wobble = 49) }, withFrames { copy(wobble = 401) },
            withFrames { copy(spin = 49) }, withFrames { copy(spin = 401) },
            withFrames { copy(treat = 49) }, withFrames { copy(treat = 401) },
            withFrames { copy(grumpy = 49) }, withFrames { copy(grumpy = 401) },
        )

        for (timing in tooFastOrSlow) {
            assertEquals(timing.toString(), TimingProblem.ReactionFrameTimeOutOfRange, AndroidTimingValidation.problemWith(timing))
        }
    }

    @Test
    fun `the return margin must be between 0 and 1000 ms`() {
        assertEquals(TimingProblem.ReturnMarginOutOfRange, AndroidTimingValidation.problemWith(valid.copy(returnMarginMillis = -1)))
        assertEquals(TimingProblem.ReturnMarginOutOfRange, AndroidTimingValidation.problemWith(valid.copy(returnMarginMillis = 1001)))
    }

    @Test
    fun `the tap-ignore window must be between 0 and 2000 ms`() {
        assertEquals(TimingProblem.IgnoreWindowOutOfRange, AndroidTimingValidation.problemWith(valid.copy(ignoreTapsAfterReactionMillis = -1)))
        assertEquals(TimingProblem.IgnoreWindowOutOfRange, AndroidTimingValidation.problemWith(valid.copy(ignoreTapsAfterReactionMillis = 2001)))
    }

    // ---- Reading the android section -----------------------------------------------------

    @Test
    fun `the android section is read, and other sections are ignored`() {
        val text = """
            {
              "schemaVersion": 1,
              "behaviour": { "anything": true },
              "android": {
                "frameMillis": { "idle": 250, "sleeping": 600, "bounce": 125, "wobble": 126, "spin": 127, "treat": 128, "grumpy": 150 },
                "returnMarginMillis": 100,
                "ignoreTapsAfterReactionMillis": 100
              }
            }
        """.trimIndent()

        assertEquals(valid, AndroidTimingJson.parse(text))
    }

    @Test
    fun `a missing key cannot be read, because nothing has a default`() {
        val complete = """{ "android": { "frameMillis": { "idle": 250, "sleeping": 600, "bounce": 125, "wobble": 126, "spin": 127, "treat": 128, "grumpy": 150 }, "returnMarginMillis": 100, "ignoreTapsAfterReactionMillis": 100 } }"""
        val missing = listOf(
            complete.replace(""""grumpy": 150""", """"other": 150"""),
            complete.replace(""""idle": 250, """, ""),
            complete.replace(""", "returnMarginMillis": 100""", ""),
            complete.replace(""", "ignoreTapsAfterReactionMillis": 100""", ""),
            """{ "schemaVersion": 1 }""",
            "not json",
        )

        assertEquals(valid, AndroidTimingJson.parse(complete))
        for (text in missing) {
            assertNotEquals("this case changed nothing, so it tests nothing", complete, text)
            assertNull("should not be readable: $text", AndroidTimingJson.parse(text))
        }
    }
}
