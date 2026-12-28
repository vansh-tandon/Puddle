package com.maverick.puddle.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import java.io.IOException

class BrokenDataStore(private val readsWork: Boolean = false) : DataStore<Preferences> {

    var writeAttempts = 0
        private set

    override val data: Flow<Preferences> =
        if (readsWork) flowOf(emptyPreferences()) else flow { throw IOException("disk unavailable") }

    override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences {
        writeAttempts++
        throw IOException("disk unavailable")
    }
}
