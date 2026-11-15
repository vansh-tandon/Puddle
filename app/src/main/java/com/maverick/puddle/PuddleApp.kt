package com.maverick.puddle

import android.app.Application
import com.maverick.puddle.di.appModule
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin

/**
 * Runs once whenever the app's process starts. That includes when the system wakes the
 * app only to update the widget, so this must stay light.
 */
class PuddleApp : Application() {

    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidContext(this@PuddleApp)
            modules(appModule)
        }
    }
}
