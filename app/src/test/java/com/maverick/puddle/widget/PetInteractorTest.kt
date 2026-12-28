package com.maverick.puddle.widget

import com.maverick.puddle.data.BrokenDataStore
import com.maverick.puddle.data.ConfigSource
import com.maverick.puddle.data.MemoryLoad
import com.maverick.puddle.data.PetStorage
import com.maverick.puddle.data.PuddleConfigReader
import com.maverick.puddle.data.petMemoryDataStore
import com.maverick.puddle.shared.pet.PetActivity
import com.maverick.puddle.shared.pet.PetMemory
import com.maverick.puddle.shared.pet.PetReaction
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class PetInteractorTest {

    @get:Rule
    val folder = TemporaryFolder()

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

    private val noon = LocalDateTime(2026, 11, 14, 12, 0)
    private val night = LocalDateTime(2026, 11, 14, 23, 0)

    private fun newStorage() = PetStorage(petMemoryDataStore(File(folder.root, "pet_memory.preferences_pb")))

    private fun interactor(storage: PetStorage, text: String = configText) =
        PetInteractor(ConfigSource { PuddleConfigReader.read(text) }, storage, TapGate())

    @Test
    fun `during the day the pet is idle, at the idle speed from the config`() {
        assertEquals(RestingScene(PetActivity.Idle, frameMillis = 250), interactor(newStorage()).restingScene(noon))
    }

    @Test
    fun `at night the pet is sleeping, at the sleeping speed from the config`() {
        assertEquals(RestingScene(PetActivity.Sleeping, frameMillis = 600), interactor(newStorage()).restingScene(night))
    }

    @Test
    fun `a rejected config gives no resting scene`() {
        val badBehaviour = interactor(newStorage(), configText.replace("22:00", "25:00"))

        assertNull(badBehaviour.restingScene(noon))
    }

    @Test
    fun `the first tap of a new pet is a treat, and it is remembered`() = runTest {
        val storage = newStorage()

        val scene = interactor(storage).onTap(Pet.Puddle, noon, elapsedMillis = 10_000)

        assertEquals(ReactionScene(PetReaction.Treat, frameMillis = 125, returnMarginMillis = 100), scene)
        assertEquals(
            MemoryLoad.Loaded(PetMemory(lastTreatDay = LocalDate(2026, 11, 14), streak = 1, playfulCount = 0)),
            storage.load(Pet.Puddle),
        )
    }

    @Test
    fun `later taps are playful and take turns, and the turn is remembered`() = runTest {
        val storage = newStorage()
        val interactor = interactor(storage)
        interactor.onTap(Pet.Puddle, noon, elapsedMillis = 10_000)

        val second = interactor.onTap(Pet.Puddle, noon, elapsedMillis = 20_000)
        val third = interactor.onTap(Pet.Puddle, noon, elapsedMillis = 30_000)

        assertEquals(PetReaction.Bounce, second?.reaction)
        assertEquals(PetReaction.Wobble, third?.reaction)
        assertEquals(2, (storage.load(Pet.Puddle) as MemoryLoad.Loaded).memory.playfulCount)
    }

    @Test
    fun `each pet gets its own treat and takes its own turns`() = runTest {
        val interactor = interactor(newStorage())
        interactor.onTap(Pet.Puddle, noon, elapsedMillis = 10_000)
        interactor.onTap(Pet.Puddle, noon, elapsedMillis = 20_000)

        val mintsFirst = interactor.onTap(Pet.Mint, noon, elapsedMillis = 30_000)
        val mintsSecond = interactor.onTap(Pet.Mint, noon, elapsedMillis = 40_000)

        assertEquals(PetReaction.Treat, mintsFirst?.reaction)
        assertEquals(PetReaction.Bounce, mintsSecond?.reaction)
    }

    @Test
    fun `a tap while asleep is grumpy, at the grumpy speed, and saves nothing`() = runTest {
        val storage = newStorage()

        val scene = interactor(storage).onTap(Pet.Puddle, night, elapsedMillis = 10_000)

        assertEquals(ReactionScene(PetReaction.Grumpy, frameMillis = 150, returnMarginMillis = 100), scene)
        assertEquals(MemoryLoad.NothingSaved, storage.load(Pet.Puddle))
    }

    @Test
    fun `when memory cannot be read, the pet gives a plain reaction and writes nothing`() = runTest {
        val disk = BrokenDataStore()

        val scene = interactor(PetStorage(disk)).onTap(Pet.Puddle, noon, elapsedMillis = 10_000)

        assertEquals(PetReaction.Bounce, scene?.reaction)
        assertEquals(0, disk.writeAttempts)
    }

    @Test
    fun `when memory cannot be read at night, the pet is still grumpy`() = runTest {
        val scene = interactor(PetStorage(BrokenDataStore())).onTap(Pet.Puddle, night, elapsedMillis = 10_000)

        assertEquals(PetReaction.Grumpy, scene?.reaction)
    }

    @Test
    fun `when memory cannot be saved, the reaction still plays`() = runTest {
        val disk = BrokenDataStore(readsWork = true)

        val scene = interactor(PetStorage(disk)).onTap(Pet.Puddle, noon, elapsedMillis = 10_000)

        assertEquals(PetReaction.Treat, scene?.reaction)
        assertEquals(1, disk.writeAttempts)
    }

    @Test
    fun `a tap queued behind the last reaction is dropped, and does not use up the treat`() = runTest {
        val storage = newStorage()
        val interactor = interactor(storage)
        interactor.reactionEnded(Pet.Puddle, elapsedMillis = 10_000)

        val queued = interactor.onTap(Pet.Puddle, noon, elapsedMillis = 10_013)

        assertNull(queued)
        assertEquals(MemoryLoad.NothingSaved, storage.load(Pet.Puddle))

        val afterTheWindow = interactor.onTap(Pet.Puddle, noon, elapsedMillis = 10_113)
        assertEquals(PetReaction.Treat, afterTheWindow?.reaction)
    }

    @Test
    fun `a rejected config ignores the tap and saves nothing`() = runTest {
        val storage = newStorage()
        val badTiming = interactor(storage, configText.replace(""""bounce": 125""", """"bounce": 900"""))

        assertNull(badTiming.onTap(Pet.Puddle, noon, elapsedMillis = 10_000))
        assertEquals(MemoryLoad.NothingSaved, storage.load(Pet.Puddle))
    }
}
