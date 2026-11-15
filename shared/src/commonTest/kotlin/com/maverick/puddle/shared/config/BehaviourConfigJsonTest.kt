package com.maverick.puddle.shared.config

import com.maverick.puddle.shared.pet.PetReaction
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class BehaviourConfigJsonTest {

    private val validText = """
        {
          "schemaVersion": 1,
          "behaviour": {
            "sleep": { "from": "22:00", "until": "07:00" },
            "treat": { "enabled": true },
            "tapReactions": ["bounce", "wobble", "spin"]
          }
        }
    """.trimIndent()

    private val validConfig = BehaviourConfig(
        sleep = SleepWindow(from = LocalTime(22, 0), until = LocalTime(7, 0)),
        treatsEnabled = true,
        tapReactions = listOf(PetReaction.Bounce, PetReaction.Wobble, PetReaction.Spin),
    )

    private fun problemIn(text: String): ConfigProblem? =
        (BehaviourConfigJson.parse(text) as? ParsedBehaviourConfig.Failure)?.problem

    // ---- Reading a good file ------------------------------------------------------------

    @Test
    fun readsAValidConfig() {
        assertEquals(ParsedBehaviourConfig.Success(validConfig), BehaviourConfigJson.parse(validText))
    }

    @Test
    fun ignoresSectionsAndKeysItDoesNotKnow() {
        val withExtras = """
            {
              "schemaVersion": 1,
              "comment": "anything",
              "behaviour": {
                "sleep": { "from": "22:00", "until": "07:00", "note": "night" },
                "treat": { "enabled": true },
                "tapReactions": ["bounce", "wobble", "spin"]
              },
              "android": { "returnMarginMillis": 100 }
            }
        """.trimIndent()

        assertEquals(ParsedBehaviourConfig.Success(validConfig), BehaviourConfigJson.parse(withExtras))
    }

    @Test
    fun readsEveryKnownReactionName() {
        val allNames = validText.replace(
            """["bounce", "wobble", "spin"]""",
            """["spin", "bounce", "wobble", "treat", "grumpy"]""",
        )

        val parsed = BehaviourConfigJson.parse(allNames) as ParsedBehaviourConfig.Success

        assertEquals(
            listOf(PetReaction.Spin, PetReaction.Bounce, PetReaction.Wobble, PetReaction.Treat, PetReaction.Grumpy),
            parsed.config.tapReactions,
        )
    }

    // ---- Text that cannot be read -------------------------------------------------------

    @Test
    fun rejectsTextThatIsNotJson() {
        assertEquals(ConfigProblem.MalformedJson, problemIn("not json at all"))
        assertEquals(ConfigProblem.MalformedJson, problemIn(""))
    }

    @Test
    fun rejectsAMissingKeyBecauseNothingHasADefault() {
        val missing = listOf(
            validText.replace(""""schemaVersion": 1,""", ""),
            validText.replace(""""sleep": { "from": "22:00", "until": "07:00" },""", ""),
            validText.replace(""""from": "22:00", """, ""),
            validText.replace(""""treat": { "enabled": true },""", ""),
            validText.replace(""""enabled": true""", ""),
            validText.replace(",\n    \"tapReactions\": [\"bounce\", \"wobble\", \"spin\"]", ""),
        )

        for (text in missing) {
            assertNotEquals(validText, text, "this case removed nothing, so it tests nothing")
            assertEquals(ConfigProblem.MalformedJson, problemIn(text), "should be rejected:\n$text")
        }
    }

    @Test
    fun rejectsAValueOfTheWrongType() {
        assertEquals(ConfigProblem.MalformedJson, problemIn(validText.replace(""""enabled": true""", """"enabled": "yes"""")))
        assertEquals(ConfigProblem.MalformedJson, problemIn(validText.replace("""["bounce", "wobble", "spin"]""", """"bounce"""")))
    }

    // ---- Text that reads, but holds a bad value -----------------------------------------

    @Test
    fun rejectsASchemaVersionItDoesNotUnderstand() {
        assertEquals(ConfigProblem.UnsupportedSchemaVersion, problemIn(validText.replace(""""schemaVersion": 1""", """"schemaVersion": 2""")))
        assertEquals(ConfigProblem.UnsupportedSchemaVersion, problemIn(validText.replace(""""schemaVersion": 1""", """"schemaVersion": 0""")))
    }

    @Test
    fun rejectsASleepTimeThatIsNotHoursAndMinutes() {
        val badTimes = listOf("25:00", "22:60", "7:00", "22:00:30", "2200", "noon", "")

        for (time in badTimes) {
            assertEquals(ConfigProblem.InvalidSleepTime, problemIn(validText.replace("22:00", time)), "from = \"$time\"")
            assertEquals(ConfigProblem.InvalidSleepTime, problemIn(validText.replace("07:00", time)), "until = \"$time\"")
        }
    }

    @Test
    fun rejectsAReactionNameItDoesNotKnow() {
        assertEquals(ConfigProblem.UnknownReaction, problemIn(validText.replace("wobble", "dance")))
        assertEquals(ConfigProblem.UnknownReaction, problemIn(validText.replace("wobble", "Wobble")))
    }
}
