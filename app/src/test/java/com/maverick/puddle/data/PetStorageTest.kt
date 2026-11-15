package com.maverick.puddle.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.maverick.puddle.shared.pet.PetMemory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.IOException

class PetStorageTest {

    @get:Rule
    val folder = TemporaryFolder()

    // DataStore requires this file extension.
    private fun newFile(): File = File(folder.root, "pet_memory.preferences_pb")

    private val memory = PetMemory(lastTreatDay = LocalDate(2026, 11, 14), streak = 3, playfulCount = 7)

    // ---- Against real DataStore, on a temporary file -----------------------------------

    @Test
    fun `saved memory is loaded back`() = runTest {
        val storage = PetStorage(petMemoryDataStore(newFile()))

        assertTrue(storage.save(memory))

        assertEquals(MemoryLoad.Loaded(memory), storage.load())
    }

    @Test
    fun `memory without a treat day is loaded back`() = runTest {
        val storage = PetStorage(petMemoryDataStore(newFile()))
        val neverTreated = PetMemory(lastTreatDay = null, streak = 0, playfulCount = 2)

        storage.save(neverTreated)

        assertEquals(MemoryLoad.Loaded(neverTreated), storage.load())
    }

    @Test
    fun `saving again replaces what was saved before`() = runTest {
        val storage = PetStorage(petMemoryDataStore(newFile()))

        storage.save(memory)
        storage.save(memory.copy(lastTreatDay = null, streak = 0))

        assertEquals(MemoryLoad.Loaded(PetMemory(lastTreatDay = null, streak = 0, playfulCount = 7)), storage.load())
    }

    @Test
    fun `a new pet has nothing saved`() = runTest {
        val storage = PetStorage(petMemoryDataStore(newFile()))

        assertEquals(MemoryLoad.NothingSaved, storage.load())
    }

    @Test
    fun `a corrupt file is reset, and saving works again`() = runTest {
        val file = newFile().apply { writeBytes(byteArrayOf(0x13, 0x37, 0x7F, 0x00, 0x42)) }
        val storage = PetStorage(petMemoryDataStore(file))

        assertEquals(MemoryLoad.NothingSaved, storage.load())

        assertTrue(storage.save(memory))
        assertEquals(MemoryLoad.Loaded(memory), storage.load())
    }

    @Test
    fun `a saved day that cannot be read back becomes no treat day`() = runTest {
        val dataStore = petMemoryDataStore(newFile())
        val storage = PetStorage(dataStore)
        storage.save(memory)
        dataStore.edit { it[stringPreferencesKey("last_treat_day")] = "not a date" }

        assertEquals(MemoryLoad.Loaded(memory.copy(lastTreatDay = null)), storage.load())
    }

    // ---- When the disk fails -------------------------------------------------------------

    @Test
    fun `a read that fails is reported as failed, and nothing is written`() = runTest {
        val broken = BrokenDataStore()
        val storage = PetStorage(broken)

        assertEquals(MemoryLoad.Failed, storage.load())
        assertEquals(0, broken.writeAttempts)
    }

    @Test
    fun `a write that fails is reported, not thrown`() = runTest {
        val storage = PetStorage(BrokenDataStore())

        assertFalse(storage.save(memory))
    }
}

/** A DataStore whose disk is unavailable: every read and every write fails. */
private class BrokenDataStore : DataStore<Preferences> {
    var writeAttempts = 0

    override val data: Flow<Preferences> = flow { throw IOException("disk unavailable") }

    override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences {
        writeAttempts++
        throw IOException("disk unavailable")
    }
}
