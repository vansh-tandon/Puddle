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

val appModule = module {
    singleOf(::ConfigLoader) { bind<ConfigSource>() }

    // DataStore allows only one instance per file.
    single<DataStore<Preferences>> { petMemoryDataStore(androidContext().preferencesDataStoreFile("pet_memory")) }
    singleOf(::PetStorage)

    singleOf(::TapGate)

    singleOf(::PetInteractor)
}
