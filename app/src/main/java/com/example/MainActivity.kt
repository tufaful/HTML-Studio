package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.prefs.StudioSettings
import com.example.ui.navigation.HtmlStudioApp
import com.example.ui.theme.HTMLStudioTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as HtmlStudioApplication).container
        setContent {
            val settings by container.preferences.settings.collectAsStateWithLifecycle(
                initialValue = StudioSettings()
            )
            HTMLStudioTheme(
                themeMode = settings.themeMode,
                accentPreset = settings.accentPreset,
                glassTransparency = settings.glassTransparency
            ) {
                HtmlStudioApp(container = container)
            }
        }
    }
}
