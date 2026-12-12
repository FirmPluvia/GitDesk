package starx.app.gitdesk.ui.components

import android.graphics.Color as AndroidColor
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.view.Gravity
import android.view.Window
import android.view.WindowManager
import androidx.activity.BackEventCompat
import androidx.activity.compose.BackHandler
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import starx.app.gitdesk.ui.theme.LocalIsDarkTheme

val LocalAllowSheetSwipeDismiss = staticCompositionLocalOf { false }
val LocalEnablePredictiveBack = staticCompositionLocalOf { true }

@Composable
fun rememberPredictiveBackModifier(
    enabled: Boolean = LocalEnablePredictiveBack.current,
    registerFallbackBackHandler: Boolean = true,
    canGoBack: Boolean = true,
    onBack: () -> Unit
): Modifier {
    var progress by remember { mutableFloatStateOf(0f) }
    var swipeEdge by remember { mutableIntStateOf(BackEventCompat.EDGE_LEFT) }

    if (enabled) {
        PredictiveBackHandler(enabled = canGoBack) { backEvents: Flow<BackEventCompat> ->
            try {
                backEvents.collect { event ->
                    progress = event.progress.coerceIn(0f, 1f)
                    swipeEdge = event.swipeEdge
                }
                progress = 0f
                onBack()
            } catch (_: CancellationException) {
                progress = 0f
            }
        }
    } else if (registerFallbackBackHandler) {
        BackHandler(enabled = canGoBack) {
            onBack()
        }
    }

    val density = LocalDensity.current
    val maxShiftPx = with(density) { 40.dp.toPx() }
    return if (progress <= 0f) {
        Modifier
    } else {
        Modifier.graphicsLayer {
            val p = progress
            val scale = 1f - p * 0.14f
            scaleX = scale
            scaleY = scale
            translationX = if (swipeEdge == BackEventCompat.EDGE_LEFT) {
                p * maxShiftPx
            } else {
                -p * maxShiftPx
            }
            alpha = 1f - p * 0.12f
            shape = RoundedCornerShape((p * 28f).dp)
            clip = true
            shadowElevation = p * 24f
        }
    }
}

private fun configureDialogWindow(
    window: Window,
    lightStatusBars: Boolean,
    lightNavigationBars: Boolean,
    fullScreenNoDim: Boolean
) {
    WindowCompat.setDecorFitsSystemWindows(window, false)
    @Suppress("DEPRECATION")
    window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
    @Suppress("DEPRECATION")
    window.clearFlags(
        WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS or
            WindowManager.LayoutParams.FLAG_TRANSLUCENT_NAVIGATION
    )
    window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)
    if (fullScreenNoDim) {
        window.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
        window.addFlags(WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN)
        window.setDimAmount(0f)
        window.setBackgroundDrawable(ColorDrawable(AndroidColor.TRANSPARENT))
        window.setGravity(Gravity.TOP or Gravity.START)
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
            if (fullScreenNoDim) {
                x = 0
                y = 0
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    fitInsetsTypes = 0
                    fitInsetsSides = 0
                }
            }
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
    ViewCompat.requestApplyInsets(window.decorView)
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
    val enablePredictiveBack = LocalEnablePredictiveBack.current
    val isDark = LocalIsDarkTheme.current
    val bgColor = MaterialTheme.colorScheme.background
    val lightContentBars = !isDark && bgColor.luminance() > 0.5f

    if (!allowSwipe) {
        Dialog(
            onDismissRequest = onDismissRequest,
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false,
                dismissOnBackPress = !enablePredictiveBack
            )
        ) {
            ApplyDialogEdgeToEdge(
                lightStatusBars = lightContentBars,
                lightNavigationBars = lightContentBars,
                fullScreenNoDim = true
            )
            val predictiveBackModifier = rememberPredictiveBackModifier(
                enabled = enablePredictiveBack,
                registerFallbackBackHandler = false,
                onBack = onDismissRequest
            )
            Box(modifier = Modifier.fillMaxSize()) {
                Surface(
                    modifier = modifier
                        .fillMaxSize()
                        .then(predictiveBackModifier),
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
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding(),
                content = content
            )
        }
    }
}
