package com.maverick.puddle

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.os.Bundle
import android.widget.RemoteViews
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.os.bundleOf
import com.maverick.puddle.setup.SetupContent
import com.maverick.puddle.ui.theme.PuddleTheme
import com.maverick.puddle.widget.Pet
import com.maverick.puddle.widget.PuddleWidgetProvider
import com.maverick.puddle.widget.puddleLog

class MainActivity : ComponentActivity() {

    private var canPinWidget by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PuddleTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    SetupContent(
                        canPinWidget = canPinWidget,
                        onAddWidget = ::askLauncherToAddWidget,
                        modifier = Modifier.padding(innerPadding),
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        canPinWidget = AppWidgetManager.getInstance(this).isRequestPinAppWidgetSupported
    }

    private fun askLauncherToAddWidget(pet: Pet) {
        val widget = ComponentName(this, PuddleWidgetProvider::class.java)
        val preview = bundleOf(AppWidgetManager.EXTRA_APPWIDGET_PREVIEW to RemoteViews(packageName, pet.layouts.idle))
        val accepted = AppWidgetManager.getInstance(this)
            .requestPinAppWidget(widget, preview, PuddleWidgetProvider.pinnedCallback(this, pet))
        puddleLog.i { "asked the launcher to add $pet: accepted=$accepted" }
    }
}
