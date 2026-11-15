package com.maverick.puddle.di

import android.content.Context
import org.junit.Test
import org.koin.core.annotation.KoinExperimentalAPI
import org.koin.test.verify.verify

class AppModuleTest {

    @OptIn(KoinExperimentalAPI::class) // Koin still marks its module check as experimental
    @Test
    fun `everything the app module hands out can be built`() {
        // Koin checks that what each class needs is handed out by the module. The one
        // thing that comes from outside is the Context, which Android supplies.
        appModule.verify(extraTypes = listOf(Context::class))
    }
}
