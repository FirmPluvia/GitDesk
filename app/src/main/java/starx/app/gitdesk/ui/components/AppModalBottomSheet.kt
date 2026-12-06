package starx.app.gitdesk.ui.components

import android.graphics.Color as AndroidColor
import android.os.Build
import android.view.Window
import android.view.WindowManager
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import starx.app.gitdesk.ui.theme.LocalIsDarkTheme

val LocalAllowSheetSwipeDismiss = staticCompositionLocalOf { false }

private fun configureDialogWindow(
    window: Window,
    lightStatusBars: Boolean,
    lightNavigationBars: Boolean,
    fullScreenNoDim: Boolean
) {
    WindowCompat.setDecorFitsSystemWindows(window, false)
    @Suppress("DEPRECATION")
    window.clearFlags(
        WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS or
            WindowManager.LayoutParams.FLAG_TRANSLUCENT_NAVIGATION
    )
    window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)
    if (fullScreenNoDim) {
        window.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
        window.setDimAmount(0f)
        window.setLayout(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT
        )
    }
    @Suppress("DEPRECATION")
    window.statusBarColor = AndroidColor.TRANSPARENT
    @Suppress("DEPRECATION")
    window.navigationBarColor = AndroidColor.TRANSPARENT
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        @Suppress("DEPRECATION")
        window.isStatusBarContrastEnforced = false
        window.isNavigationBarContrastEnforced = false
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        window.attributes = window.attributes.apply {
            layoutInDisplayCutoutMode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            } else {
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
    }
    val controller = WindowCompat.getInsetsController(window, window.decorView)
    controller.isAppearanceLightStatusBars = lightStatusBars
    controller.isAppearanceLightNavigationBars = lightNavigationBars
}

@Composable
private fun ApplyDialogEdgeToEdge(
    lightStatusBars: Boolean,
    lightNavigationBars: Boolean,
    fullScreenNoDim: Boolean
) {
    val view = LocalView.current
    SideEffect {
        val window = (view.parent as? DialogWindowProvider)?.window ?: return@SideEffect
        configureDialogWindow(window, lightStatusBars, lightNavigationBars, fullScreenNoDim)
    }
    LaunchedEffect(view, lightStatusBars, lightNavigationBars, fullScreenNoDim) {
        val window = (view.parent as? DialogWindowProvider)?.window ?: return@LaunchedEffect
        window.decorView.post {
            configureDialogWindow(window, lightStatusBars, lightNavigationBars, fullScreenNoDim)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppModalBottomSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val allowSwipe = LocalAllowSheetSwipeDismiss.current
    val isDark = LocalIsDarkTheme.current
    val bgColor = MaterialTheme.colorScheme.background
    val lightContentBars = !isDark && bgColor.luminance() > 0.5f

    if (!allowSwipe) {
        Dialog(
            onDismissRequest = onDismissRequest,
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false
            )
        ) {
            ApplyDialogEdgeToEdge(
                lightStatusBars = lightContentBars,
                lightNavigationBars = lightContentBars,
                fullScreenNoDim = true
            )
            Surface(
                modifier = modifier.fillMaxSize(),
                color = bgColor
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .navigationBarsPadding(),
                    content = content
                )
            }
        }
    } else {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = onDismissRequest,
            modifier = modifier,
            sheetState = sheetState,
            containerColor = bgColor,
            dragHandle = null
        ) {
            // ModalBottomSheet sits behind a dark scrim near the status bar,
            // so keep status bar icons light while matching navigation bar to sheet background.
            ApplyDialogEdgeToEdge(
                lightStatusBars = false,
                lightNavigationBars = lightContentBars,
                fullScreenNoDim = false
            )
            content()
        }
    }
}
