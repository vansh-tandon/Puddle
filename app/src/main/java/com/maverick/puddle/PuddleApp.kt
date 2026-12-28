package com.maverick.puddle

import android.app.Application
import com.maverick.puddle.di.appModule
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin

class PuddleApp : Application() {

    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidContext(this@PuddleApp)
            modules(appModule)
        }
    }
}
