package com.maverick.puddle.data

import com.maverick.puddle.shared.config.BehaviourConfig
import com.maverick.puddle.shared.config.ConfigProblem
import com.maverick.puddle.shared.config.SleepWindow
import com.maverick.puddle.shared.pet.PetReaction
import kotlinx.datetime.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import java.io.File

class PuddleConfigReaderTest {

    private val validText = """
        {
          "schemaVersion": 1,
          "behaviour": {
            "sleep": { "from": "22:00", "until": "07:00" },
            "treat": { "enabled": true },
            "tapReactions": ["bounce", "wobble", "spin"]
          },
          "android": {
            "frameMillis": { "idle": 250, "sleeping": 600, "bounce": 125, "wobble": 125, "spin": 125, "treat": 125, "grumpy": 150 },
            "returnMarginMillis": 100,
            "ignoreTapsAfterReactionMillis": 100
          }
        }
    """.trimIndent()

    private val validConfig = PuddleConfig(
        behaviour = BehaviourConfig(
            sleep = SleepWindow(from = LocalTime(22, 0), until = LocalTime(7, 0)),
            treatsEnabled = true,
            tapReactions = listOf(PetReaction.Bounce, PetReaction.Wobble, PetReaction.Spin),
        ),
        timing = AndroidTiming(
            frameMillis = FrameMillis(idle = 250, sleeping = 600, bounce = 125, wobble = 125, spin = 125, treat = 125, grumpy = 150),
            returnMarginMillis = 100,
            ignoreTapsAfterReactionMillis = 100,
        ),
    )

    /** [validText] with one piece swapped. Fails loudly if the swap matched nothing. */
    private fun validTextWith(old: String, new: String): String {
        val changed = validText.replace(old, new)
        assertNotEquals("this swap changed nothing, so the test would test nothing", validText, changed)
        return changed
    }

    // ---- The file that ships in the app ---------------------------------------------------

    @Test
    fun `the bundled config file is valid`() {
        // Unit tests run from the app module's folder, so this is the real file.
        val bundled = File("src/main/assets/${ConfigLoader.BUNDLED_CONFIG_FILE}").readText()

        assertEquals(ConfigLoad.Loaded(validConfig), PuddleConfigReader.read(bundled))
    }

    // ---- Both halves ------------------------------------------------------------------------

    @Test
    fun `a valid config loads both halves`() {
        assertEquals(ConfigLoad.Loaded(validConfig), PuddleConfigReader.read(validText))
    }

    @Test
    fun `a behaviour half that cannot be read rejects the whole config`() {
        val text = validTextWith("22:00", "25:00")

        assertEquals(ConfigLoad.BehaviourRejected(ConfigProblem.InvalidSleepTime), PuddleConfigReader.read(text))
    }

    @Test
    fun `a behaviour half that reads but fails its check rejects the whole config`() {
        val text = validTextWith("""["bounce", "wobble", "spin"]""", """["bounce", "treat"]""")

        assertEquals(ConfigLoad.BehaviourRejected(ConfigProblem.NonPlayfulTapReaction), PuddleConfigReader.read(text))
    }

    @Test
    fun `a timing half that fails its check rejects the whole config`() {
        val text = validTextWith(""""bounce": 125""", """"bounce": 900""")

        assertEquals(ConfigLoad.TimingRejected(TimingProblem.ReactionFrameTimeOutOfRange), PuddleConfigReader.read(text))
    }

    @Test
    fun `a missing timing value rejects the whole config`() {
        val text = validTextWith(""""returnMarginMillis": 100,""", "")

        assertEquals(ConfigLoad.TimingRejected(TimingProblem.MalformedJson), PuddleConfigReader.read(text))
    }

    @Test
    fun `text that is not a config is rejected`() {
        assertEquals(ConfigLoad.BehaviourRejected(ConfigProblem.MalformedJson), PuddleConfigReader.read("not json"))
    }
}
