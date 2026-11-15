package com.maverick.puddle.data

import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.maverick.puddle.shared.pet.PetMemory
import kotlinx.coroutines.flow.first
import kotlinx.datetime.LocalDate
import java.io.File
import java.io.IOException

/** What came back when the pet's memory was read. */
sealed interface MemoryLoad {
    data class Loaded(val memory: PetMemory) : MemoryLoad

    /** Nothing has been saved yet. The pet is new. */
    data object NothingSaved : MemoryLoad

    /**
     * The memory could not be read this time. It may still be intact on disk, so the
     * caller must not save over it.
     */
    data object Failed : MemoryLoad
}

/** Saves and loads the pet's memory on Android. */
class PetStorage(private val dataStore: DataStore<Preferences>) {

    suspend fun load(): MemoryLoad {
        val saved = try {
            dataStore.data.first()
        } catch (e: IOException) {
            return MemoryLoad.Failed
        }
        // The streak is written on every save, so its absence means nothing was ever saved.
        val streak = saved[STREAK] ?: return MemoryLoad.NothingSaved
        return MemoryLoad.Loaded(
            PetMemory(
                lastTreatDay = saved[LAST_TREAT_DAY]?.let(::parseDay),
                streak = streak,
                playfulCount = saved[PLAYFUL_COUNT] ?: 0,
            ),
        )
    }

    /** Returns true if the memory was saved, false if writing failed. */
    suspend fun save(memory: PetMemory): Boolean {
        val lastTreatDay = memory.lastTreatDay
        return try {
            dataStore.edit { saved ->
                if (lastTreatDay != null) {
                    saved[LAST_TREAT_DAY] = lastTreatDay.toString() // for example "2026-11-14"
                } else {
                    saved.remove(LAST_TREAT_DAY)
                }
                saved[STREAK] = memory.streak
                saved[PLAYFUL_COUNT] = memory.playfulCount
            }
            true
        } catch (e: IOException) {
            false
        }
    }

    /** A saved day that cannot be read back is treated as "no treat day". */
    private fun parseDay(text: String): LocalDate? =
        try {
            LocalDate.parse(text)
        } catch (e: IllegalArgumentException) {
            null
        }

    private companion object {
        val LAST_TREAT_DAY = stringPreferencesKey("last_treat_day")
        val STREAK = intPreferencesKey("streak")
        val PLAYFUL_COUNT = intPreferencesKey("playful_count")
    }
}

/**
 * Creates the DataStore that holds the pet's memory in [file].
 *
 * Create it once per app process; two instances on the same file is an error.
 *
 * If the file is confirmed corrupt, it is replaced with an empty one. That data was
 * already lost, and without this the pet could never save again.
 */
fun petMemoryDataStore(file: File): DataStore<Preferences> =
    PreferenceDataStoreFactory.create(
        corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
        produceFile = { file },
    )
