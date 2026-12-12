package starx.app.gitdesk

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import java.util.Locale
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import starx.app.gitdesk.data.local.IncomingIntentBus
import starx.app.gitdesk.data.local.CustomTranslationStorage
import starx.app.gitdesk.data.local.UiPreferencesStorage
import starx.app.gitdesk.ui.components.LocalAllowSheetSwipeDismiss
import starx.app.gitdesk.ui.components.LocalEnablePredictiveBack
import starx.app.gitdesk.ui.i18n.I18nCatalog
import starx.app.gitdesk.ui.i18n.LocalStrings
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

    @Inject
    lateinit var customTranslationStorage: CustomTranslationStorage

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        incomingIntentBus.handleIntent(intent)
        setContent {
            val uiConfig by uiPreferencesStorage.config.collectAsStateWithLifecycle()
            val customOverrides by customTranslationStorage.overrides.collectAsStateWithLifecycle()
            val systemIsChinese = remember { Locale.getDefault().language.startsWith("zh", ignoreCase = true) }
            val appStrings = remember(uiConfig.appLanguage, uiConfig.fullChineseTerms, customOverrides, systemIsChinese) {
                I18nCatalog.resolve(
                    language = uiConfig.appLanguage,
                    fullChineseTerms = uiConfig.fullChineseTerms,
                    customOverrides = customOverrides,
                    systemIsChinese = systemIsChinese
                )
            }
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
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                    window.isNavigationBarContrastEnforced = false
                }
                onDispose {}
            }

            GitDeskTheme(
                themeMode = uiConfig.themeMode,
                themeStyle = uiConfig.themeStyle,
                dynamicColor = uiConfig.dynamicColor,
                liquidGlassMode = uiConfig.liquidGlassMode,
                liquidGlassStyle = uiConfig.liquidGlassStyle
            ) {
                CompositionLocalProvider(
                    LocalStrings provides appStrings,
                    LocalAllowSheetSwipeDismiss provides uiConfig.allowSheetSwipeToDismiss,
                    LocalEnablePredictiveBack provides uiConfig.enablePredictiveBack
                ) {
                    BackHandler(enabled = !uiConfig.enablePredictiveBack) {
                        finish()
                    }
                    GitDeskRoot()
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        incomingIntentBus.handleIntent(intent)
    }
}
