package com.maverick.puddle.di

import android.content.Context
import org.junit.Test
import org.koin.core.annotation.KoinExperimentalAPI
import org.koin.test.verify.verify

class AppModuleTest {

    @OptIn(KoinExperimentalAPI::class)
    @Test
    fun `everything the app module hands out can be built`() {
        appModule.verify(extraTypes = listOf(Context::class))
    }
}
