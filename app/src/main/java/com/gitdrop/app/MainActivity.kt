package com.gitdrop.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gitdrop.app.data.local.UiPreferencesStorage
import com.gitdrop.app.ui.navigation.GitDropRoot
import com.gitdrop.app.ui.theme.GitDropTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var uiPreferencesStorage: UiPreferencesStorage

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val uiConfig by uiPreferencesStorage.config.collectAsStateWithLifecycle()
            GitDropTheme(
                themeMode = uiConfig.themeMode,
                dynamicColor = uiConfig.dynamicColor
            ) {
                GitDropRoot()
            }
        }
    }
}
