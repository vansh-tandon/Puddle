package com.maverick.puddle.shared.config

import com.maverick.puddle.shared.pet.PetReaction
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class BehaviourConfigValidationTest {

    private val valid = BehaviourConfig(
        sleep = SleepWindow(from = LocalTime(22, 0), until = LocalTime(7, 0)),
        treatsEnabled = true,
        tapReactions = listOf(PetReaction.Bounce, PetReaction.Wobble, PetReaction.Spin),
    )

    @Test
    fun acceptsAValidConfig() {
        assertNull(BehaviourConfigValidation.problemWith(valid))
    }

    @Test
    fun acceptsASinglePlayfulReaction() {
        assertNull(BehaviourConfigValidation.problemWith(valid.copy(tapReactions = listOf(PetReaction.Spin))))
    }

    @Test
    fun acceptsASleepWindowThatNeverSleeps() {
        val sleepless = valid.copy(sleep = SleepWindow(LocalTime(7, 0), LocalTime(7, 0)))

        assertNull(BehaviourConfigValidation.problemWith(sleepless))
    }

    @Test
    fun rejectsAnEmptyListOfTapReactions() {
        assertEquals(ConfigProblem.NoTapReactions, BehaviourConfigValidation.problemWith(valid.copy(tapReactions = emptyList())))
    }

    @Test
    fun rejectsTreatOrGrumpyAsATapReaction() {
        val withTreat = valid.copy(tapReactions = listOf(PetReaction.Bounce, PetReaction.Treat))
        val withGrumpy = valid.copy(tapReactions = listOf(PetReaction.Grumpy))

        assertEquals(ConfigProblem.NonPlayfulTapReaction, BehaviourConfigValidation.problemWith(withTreat))
        assertEquals(ConfigProblem.NonPlayfulTapReaction, BehaviourConfigValidation.problemWith(withGrumpy))
    }

    @Test
    fun aConfigReadFromJsonAlsoGoesThroughThisCheck() {
        // "treat" is a name the reader knows, so reading succeeds. The check then rejects it.
        val text = """
            {
              "schemaVersion": 1,
              "behaviour": {
                "sleep": { "from": "22:00", "until": "07:00" },
                "treat": { "enabled": true },
                "tapReactions": ["bounce", "treat"]
              }
            }
        """.trimIndent()

        val parsed = BehaviourConfigJson.parse(text) as ParsedBehaviourConfig.Success

        assertEquals(ConfigProblem.NonPlayfulTapReaction, BehaviourConfigValidation.problemWith(parsed.config))
    }
}
