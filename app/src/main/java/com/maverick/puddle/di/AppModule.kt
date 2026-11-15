package com.maverick.puddle.di

import com.maverick.puddle.data.ConfigLoader
import com.maverick.puddle.data.ConfigSource
import com.maverick.puddle.widget.PetInteractor
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

/** Everything the Android app can hand out to the classes that need it. */
val appModule = module {
    singleOf(::ConfigLoader) { bind<ConfigSource>() }
    singleOf(::PetInteractor)
}
