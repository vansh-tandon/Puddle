package com.maverick.puddle.data

import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.maverick.puddle.shared.pet.PetMemory
import com.maverick.puddle.widget.Pet
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class PetStorageTest {

    @get:Rule
    val folder = TemporaryFolder()

    // DataStore requires the .preferences_pb extension.
    private fun newFile(): File = File(folder.root, "pet_memory.preferences_pb")

    private val memory = PetMemory(lastTreatDay = LocalDate(2026, 11, 14), streak = 3, playfulCount = 7)

    @Test
    fun `saved memory is loaded back`() = runTest {
        val storage = PetStorage(petMemoryDataStore(newFile()))

        assertTrue(storage.save(Pet.Puddle, memory))

        assertEquals(MemoryLoad.Loaded(memory), storage.load(Pet.Puddle))
    }

    @Test
    fun `memory without a treat day is loaded back`() = runTest {
        val storage = PetStorage(petMemoryDataStore(newFile()))
        val neverTreated = PetMemory(lastTreatDay = null, streak = 0, playfulCount = 2)

        storage.save(Pet.Puddle, neverTreated)

        assertEquals(MemoryLoad.Loaded(neverTreated), storage.load(Pet.Puddle))
    }

    @Test
    fun `saving again replaces what was saved before`() = runTest {
        val storage = PetStorage(petMemoryDataStore(newFile()))

        storage.save(Pet.Puddle, memory)
        storage.save(Pet.Puddle, memory.copy(lastTreatDay = null, streak = 0))

        assertEquals(MemoryLoad.Loaded(PetMemory(lastTreatDay = null, streak = 0, playfulCount = 7)), storage.load(Pet.Puddle))
    }

    @Test
    fun `a new pet has nothing saved`() = runTest {
        val storage = PetStorage(petMemoryDataStore(newFile()))

        assertEquals(MemoryLoad.NothingSaved, storage.load(Pet.Puddle))
    }

    @Test
    fun `a corrupt file is reset, and saving works again`() = runTest {
        val file = newFile().apply { writeBytes(byteArrayOf(0x13, 0x37, 0x7F, 0x00, 0x42)) }
        val storage = PetStorage(petMemoryDataStore(file))

        assertEquals(MemoryLoad.NothingSaved, storage.load(Pet.Puddle))

        assertTrue(storage.save(Pet.Puddle, memory))
        assertEquals(MemoryLoad.Loaded(memory), storage.load(Pet.Puddle))
    }

    @Test
    fun `a saved day that cannot be read back becomes no treat day`() = runTest {
        val dataStore = petMemoryDataStore(newFile())
        val storage = PetStorage(dataStore)
        storage.save(Pet.Puddle, memory)
        dataStore.edit { it[stringPreferencesKey("last_treat_day")] = "not a date" }

        assertEquals(MemoryLoad.Loaded(memory.copy(lastTreatDay = null)), storage.load(Pet.Puddle))
    }

    @Test
    fun `each pet has its own memory`() = runTest {
        val storage = PetStorage(petMemoryDataStore(newFile()))
        val memories = Pet.entries.associateWith { memory.copy(streak = 10 + it.ordinal) }

        for ((pet, itsMemory) in memories) storage.save(pet, itsMemory)

        for ((pet, itsMemory) in memories) assertEquals("$pet", MemoryLoad.Loaded(itsMemory), storage.load(pet))
    }

    @Test
    fun `Puddle keeps the memory saved before there were other pets`() = runTest {
        val dataStore = petMemoryDataStore(newFile())
        dataStore.edit {
            it[stringPreferencesKey("last_treat_day")] = "2026-11-14"
            it[intPreferencesKey("streak")] = 3
            it[intPreferencesKey("playful_count")] = 7
        }
        val storage = PetStorage(dataStore)

        assertEquals(MemoryLoad.Loaded(memory), storage.load(Pet.Puddle))
        assertEquals(MemoryLoad.NothingSaved, storage.load(Pet.Mint))
    }

    @Test
    fun `each pet still has the storage prefix its saved memory is under`() {
        val releasedPrefixes = mapOf(Pet.Puddle to "", Pet.Mint to "mint_", Pet.Lava to "lava_", Pet.Biscuit to "biscuit_")

        assertEquals(releasedPrefixes, Pet.entries.associateWith { it.storagePrefix })
    }

    @Test
    fun `a read that fails is reported as failed, and nothing is written`() = runTest {
        val broken = BrokenDataStore()
        val storage = PetStorage(broken)

        assertEquals(MemoryLoad.Failed, storage.load(Pet.Puddle))
        assertEquals(0, broken.writeAttempts)
    }

    @Test
    fun `a write that fails is reported, not thrown`() = runTest {
        val storage = PetStorage(BrokenDataStore())

        assertFalse(storage.save(Pet.Puddle, memory))
    }
}
