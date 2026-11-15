package com.maverick.puddle.widget

import com.maverick.puddle.data.PuddleConfigReader
import com.maverick.puddle.shared.pet.PetActivity
import kotlinx.datetime.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PetInteractorTest {

    // Sleeps 22:00 to 07:00. Idle plays at 250 ms per frame, sleeping at 600.
    private val configText = """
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

    private fun interactorWith(text: String) = PetInteractor { PuddleConfigReader.read(text) }

    private fun november14(hour: Int) = LocalDateTime(2026, 11, 14, hour, 0)

    @Test
    fun `during the day the pet is idle, at the idle speed from the config`() {
        val scene = interactorWith(configText).restingScene(november14(hour = 12))

        assertEquals(RestingScene(PetActivity.Idle, frameMillis = 250), scene)
    }

    @Test
    fun `at night the pet is sleeping, at the sleeping speed from the config`() {
        val scene = interactorWith(configText).restingScene(november14(hour = 23))

        assertEquals(RestingScene(PetActivity.Sleeping, frameMillis = 600), scene)
    }

    @Test
    fun `the config is read again each time, so a changed config is picked up`() {
        var text = configText
        val interactor = PetInteractor { PuddleConfigReader.read(text) }
        assertEquals(PetActivity.Idle, interactor.restingScene(november14(hour = 12))?.activity)

        text = configText.replace("22:00", "11:00").replace("07:00", "13:00") // now sleeps at midday

        assertEquals(PetActivity.Sleeping, interactor.restingScene(november14(hour = 12))?.activity)
    }

    @Test
    fun `a rejected config gives no scene`() {
        val badBehaviour = interactorWith(configText.replace("22:00", "25:00"))
        val badTiming = interactorWith(configText.replace(""""bounce": 125""", """"bounce": 900"""))

        assertNull(badBehaviour.restingScene(november14(hour = 12)))
        assertNull(badTiming.restingScene(november14(hour = 12)))
    }
}
