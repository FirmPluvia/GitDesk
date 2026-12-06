package starx.app.gitdesk

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import starx.app.gitdesk.data.local.IncomingIntentBus
import starx.app.gitdesk.data.local.UiPreferencesStorage
import starx.app.gitdesk.domain.model.ThemeMode
import starx.app.gitdesk.ui.navigation.GitDeskRoot
import starx.app.gitdesk.ui.theme.GitDeskTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var uiPreferencesStorage: UiPreferencesStorage

    @Inject
    lateinit var incomingIntentBus: IncomingIntentBus

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        incomingIntentBus.handleIntent(intent)
        setContent {
            val uiConfig by uiPreferencesStorage.config.collectAsStateWithLifecycle()
            val systemDark = isSystemInDarkTheme()
            val isDark = when (uiConfig.themeMode) {
                ThemeMode.SYSTEM -> systemDark
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            DisposableEffect(isDark) {
                enableEdgeToEdge(
                    statusBarStyle = if (isDark) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    },
                    navigationBarStyle = if (isDark) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    }
                )
                onDispose {}
            }

            GitDeskTheme(
                themeMode = uiConfig.themeMode,
                themeStyle = uiConfig.themeStyle,
                dynamicColor = uiConfig.dynamicColor
            ) {
                GitDeskRoot()
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        incomingIntentBus.handleIntent(intent)
    }
}
