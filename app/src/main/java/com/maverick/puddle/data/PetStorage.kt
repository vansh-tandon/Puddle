package com.maverick.puddle.data

import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.maverick.puddle.shared.pet.PetMemory
import com.maverick.puddle.widget.Pet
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

    suspend fun load(pet: Pet): MemoryLoad {
        val keys = Keys(pet)
        val saved = read() ?: return MemoryLoad.Failed
        // The streak is written on every save, so a missing one means nothing was ever saved.
        val streak = saved[keys.streak] ?: return MemoryLoad.NothingSaved
        return MemoryLoad.Loaded(
            PetMemory(
                lastTreatDay = saved[keys.lastTreatDay]?.let(::parseDay),
                streak = streak,
                playfulCount = saved[keys.playfulCount] ?: 0,
            ),
        )
    }

    suspend fun save(pet: Pet, memory: PetMemory): Boolean {
        val keys = Keys(pet)
        val lastTreatDay = memory.lastTreatDay
        return write { saved ->
            if (lastTreatDay != null) {
                saved[keys.lastTreatDay] = lastTreatDay.toString()
            } else {
                saved.remove(keys.lastTreatDay)
            }
            saved[keys.streak] = memory.streak
            saved[keys.playfulCount] = memory.playfulCount
        }
    }

    suspend fun widgetPets(widgetIds: IntArray): Map<Int, Pet>? {
        val saved = read() ?: return null
        return widgetIds.associateWith { Pet.named(saved[widgetPetKey(it)]) ?: Pet.Puddle }
    }

    suspend fun saveWidgetPet(widgetId: Int, pet: Pet): Boolean =
        write { it[widgetPetKey(widgetId)] = pet.name }

    suspend fun forgetWidgets(widgetIds: IntArray): Boolean =
        write { saved -> widgetIds.forEach { saved.remove(widgetPetKey(it)) } }

    suspend fun moveWidgets(oldIds: IntArray, newIds: IntArray): Boolean =
        write { saved ->
            // Old and new IDs can overlap.
            val petNames = oldIds.map { saved[widgetPetKey(it)] }
            oldIds.forEach { saved.remove(widgetPetKey(it)) }
            newIds.zip(petNames).forEach { (newId, petName) ->
                if (petName != null) saved[widgetPetKey(newId)] = petName else saved.remove(widgetPetKey(newId))
            }
        }

    private suspend fun read(): Preferences? =
        try {
            dataStore.data.first()
        } catch (e: IOException) {
            null
        }

    private suspend fun write(change: (MutablePreferences) -> Unit): Boolean =
        try {
            dataStore.edit { change(it) }
            true
        } catch (e: IOException) {
            false
        }

    private fun widgetPetKey(widgetId: Int) = stringPreferencesKey("widget_${widgetId}_pet")

    private fun parseDay(text: String): LocalDate? =
        try {
            LocalDate.parse(text)
        } catch (e: IllegalArgumentException) {
            null
        }

    private class Keys(pet: Pet) {
        val lastTreatDay = stringPreferencesKey("${pet.storagePrefix}last_treat_day")
        val streak = intPreferencesKey("${pet.storagePrefix}streak")
        val playfulCount = intPreferencesKey("${pet.storagePrefix}playful_count")
    }
}

fun petMemoryDataStore(file: File): DataStore<Preferences> =
    PreferenceDataStoreFactory.create(
        corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
        produceFile = { file },
    )
