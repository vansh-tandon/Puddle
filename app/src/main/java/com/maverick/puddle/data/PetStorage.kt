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

sealed interface MemoryLoad {
    data class Loaded(val memory: PetMemory) : MemoryLoad

    data object NothingSaved : MemoryLoad

    data object Failed : MemoryLoad
}

class PetStorage(private val dataStore: DataStore<Preferences>) {

    suspend fun load(): MemoryLoad {
        val saved = try {
            dataStore.data.first()
        } catch (e: IOException) {
            return MemoryLoad.Failed
        }
        // The streak is written on every save, so a missing one means nothing was ever saved.
        val streak = saved[STREAK] ?: return MemoryLoad.NothingSaved
        return MemoryLoad.Loaded(
            PetMemory(
                lastTreatDay = saved[LAST_TREAT_DAY]?.let(::parseDay),
                streak = streak,
                playfulCount = saved[PLAYFUL_COUNT] ?: 0,
            ),
        )
    }

    suspend fun save(memory: PetMemory): Boolean {
        val lastTreatDay = memory.lastTreatDay
        return try {
            dataStore.edit { saved ->
                if (lastTreatDay != null) {
                    saved[LAST_TREAT_DAY] = lastTreatDay.toString()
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

fun petMemoryDataStore(file: File): DataStore<Preferences> =
    PreferenceDataStoreFactory.create(
        corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
        produceFile = { file },
    )
