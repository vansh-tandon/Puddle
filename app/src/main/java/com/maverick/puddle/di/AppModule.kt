package com.maverick.puddle.di

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import com.maverick.puddle.data.ConfigLoader
import com.maverick.puddle.data.ConfigSource
import com.maverick.puddle.data.PetStorage
import com.maverick.puddle.data.petMemoryDataStore
import com.maverick.puddle.widget.PetInteractor
import com.maverick.puddle.widget.TapGate
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

/** Everything the Android app can hand out to the classes that need it. */
val appModule = module {
    // The config file that ships in the app.
    singleOf(::ConfigLoader) { bind<ConfigSource>() }

    // The pet's memory. There must be only one DataStore for the file, so it is a single.
    single<DataStore<Preferences>> { petMemoryDataStore(androidContext().preferencesDataStoreFile("pet_memory")) }
    singleOf(::PetStorage)

    // The tap gate remembers when the last reaction ended, so it must outlive one event.
    singleOf(::TapGate)

    singleOf(::PetInteractor)
}
