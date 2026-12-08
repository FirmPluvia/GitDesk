package starx.app.gitdesk.ui.components

import android.graphics.RenderEffect as AndroidRenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import org.intellij.lang.annotations.Language
import starx.app.gitdesk.domain.model.LiquidGlassMode
import starx.app.gitdesk.ui.theme.LocalIsDarkTheme

@Stable
class LiquidGlassBackdropState internal constructor(
    internal val graphicsLayer: GraphicsLayer
) {
    internal var originInRoot by mutableStateOf(Offset.Zero)
}

@Composable
fun rememberLiquidGlassBackdropState(): LiquidGlassBackdropState {
    val layer = rememberGraphicsLayer()
    return remember(layer) { LiquidGlassBackdropState(layer) }
}

/**
 * Records the underlying composable tree into [state] so floating [LiquidGlassSurface]
 * elements can sample, blur, and refract the content scrolling behind them.
 */
fun Modifier.liquidGlassBackdrop(
    state: LiquidGlassBackdropState,
    backgroundColor: Color = Color.Transparent,
    enabled: Boolean = true
): Modifier {
    if (!enabled) return this
    return this
        .onGloballyPositioned { coords ->
            state.originInRoot = coords.positionInRoot()
        }
        .drawWithContent {
            state.graphicsLayer.record {
                if (backgroundColor.alpha > 0f) {
                    drawRect(backgroundColor)
                }
                this@drawWithContent.drawContent()
            }
            drawLayer(state.graphicsLayer)
        }
}

@Language("AGSL")
private const val LIQUID_GLASS_AGSL = """
uniform shader content;
uniform float2 uSize;
uniform float uCornerRadius;
uniform float uRefractStrength;
uniform float uDispersion;

float sdRoundedBox(float2 p, float2 b, float r) {
    float2 q = abs(p) - b + r;
    return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - r;
}

half4 main(float2 fragCoord) {
    float2 halfSize = max(uSize * 0.5, float2(1.0));
    float r = min(uCornerRadius, min(halfSize.x, halfSize.y));
    float2 p = fragCoord - halfSize;
    float dist = sdRoundedBox(p, halfSize, r);

    // Distance inside the rounded pill from the rim (0 at edge, positive inward)
    float rimDepth = max(-dist, 0.0);
    float rimWidth = min(min(halfSize.x, halfSize.y), 36.0);
    float rimFactor = clamp(1.0 - (rimDepth / max(rimWidth, 1.0)), 0.0, 1.0);
    float lensCurve = rimFactor * rimFactor;

    // Outward normal approximated from centered position
    float2 norm = length(p) > 0.001 ? normalize(p) : float2(0.0, 0.0);

    // Radial refraction + subtle RGB chromatic dispersion near the rim
    float2 baseOffset = -norm * (lensCurve * uRefractStrength);
    float2 dispOffset = norm * (lensCurve * uDispersion);

    float2 maxCoord = max(uSize - float2(1.0), float2(1.0));
    float2 uvR = clamp(fragCoord + baseOffset + dispOffset, float2(0.0), maxCoord);
    float2 uvG = clamp(fragCoord + baseOffset, float2(0.0), maxCoord);
    float2 uvB = clamp(fragCoord + baseOffset - dispOffset, float2(0.0), maxCoord);

    half4 colR = content.eval(uvR);
    half4 colG = content.eval(uvG);
    half4 colB = content.eval(uvB);

    half alpha = colG.a;
    half3 rgb = half3(colR.r, colG.g, colB.b);

    // Subtle specular rim sheen respecting premultiplied alpha
    float edgeHighlight = smoothstep(3.5, 0.0, rimDepth) * 0.12 * alpha;
    rgb = clamp(rgb + half3(edgeHighlight), half3(0.0), half3(alpha));

    return half4(rgb, alpha);
}
"""

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun createLiquidGlassRenderEffect(
    widthPx: Float,
    heightPx: Float,
    cornerRadiusPx: Float,
    blurRadiusPx: Float,
    refractStrengthPx: Float,
    dispersionPx: Float
): RenderEffect {
    val shader = RuntimeShader(LIQUID_GLASS_AGSL).apply {
        setFloatUniform("uSize", widthPx.coerceAtLeast(1f), heightPx.coerceAtLeast(1f))
        setFloatUniform("uCornerRadius", cornerRadiusPx.coerceAtLeast(0f))
        setFloatUniform("uRefractStrength", refractStrengthPx)
        setFloatUniform("uDispersion", dispersionPx)
    }
    val shaderEffect = AndroidRenderEffect.createRuntimeShaderEffect(shader, "content")
    val blurEffect = AndroidRenderEffect.createBlurEffect(
        blurRadiusPx.coerceAtLeast(1f),
        blurRadiusPx.coerceAtLeast(1f),
        Shader.TileMode.CLAMP
    )
    return AndroidRenderEffect.createChainEffect(shaderEffect, blurEffect).asComposeRenderEffect()
}

@RequiresApi(Build.VERSION_CODES.S)
private fun createFrostedBlurRenderEffect(blurRadiusPx: Float): RenderEffect {
    return AndroidRenderEffect.createBlurEffect(
        blurRadiusPx.coerceAtLeast(1f),
        blurRadiusPx.coerceAtLeast(1f),
        Shader.TileMode.CLAMP
    ).asComposeRenderEffect()
}

/**
 * Floating glass container with tiered hardware acceleration:
 * - [LiquidGlassMode.LIQUID] on Android 13+ (API 33+): Blur + AGSL SDF lens refraction & dispersion
 * - [LiquidGlassMode.FROSTED] or Android 12 (API 31-32): Hardware RenderEffect blur
 * - Android 8-11 (API 26-30): Translucent frosted scrim fallback
 */
@Composable
fun LiquidGlassSurface(
    backdropState: LiquidGlassBackdropState,
    mode: LiquidGlassMode,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 28.dp,
    shape: Shape = RoundedCornerShape(cornerRadius),
    blurRadius: Dp = 20.dp,
    elevation: Dp = 10.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val density = LocalDensity.current
    var surfaceOriginInRoot by remember { mutableStateOf(Offset.Zero) }
    var surfaceSize by remember { mutableStateOf(IntSize.Zero) }

    val blurRadiusPx = with(density) { blurRadius.toPx() }
    val cornerRadiusPx = with(density) { cornerRadius.toPx() }
    val refractStrengthPx = with(density) { 14.dp.toPx() }
    val dispersionPx = with(density) { 2.5.dp.toPx() }

    val composeRenderEffect = remember(
        mode,
        surfaceSize,
        cornerRadiusPx,
        blurRadiusPx,
        refractStrengthPx,
        dispersionPx
    ) {
        when {
            mode == LiquidGlassMode.OFF -> null
            mode == LiquidGlassMode.LIQUID &&
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                surfaceSize.width > 0 &&
                surfaceSize.height > 0 -> {
                createLiquidGlassRenderEffect(
                    widthPx = surfaceSize.width.toFloat(),
                    heightPx = surfaceSize.height.toFloat(),
                    cornerRadiusPx = cornerRadiusPx,
                    blurRadiusPx = blurRadiusPx,
                    refractStrengthPx = refractStrengthPx,
                    dispersionPx = dispersionPx
                )
            }
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
                createFrostedBlurRenderEffect(blurRadiusPx)
            }
            else -> null
        }
    }

    val tintColor = if (composeRenderEffect != null) {
        if (isDark) {
            MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.42f)
        } else {
            Color.White.copy(alpha = 0.48f)
        }
    } else {
        if (isDark) {
            MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.88f)
        } else {
            MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.90f)
        }
    }

    val rimBrush = remember(isDark) {
        if (isDark) {
            Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.34f),
                    Color.White.copy(alpha = 0.10f),
                    Color.White.copy(alpha = 0.18f)
                )
            )
        } else {
            Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.85f),
                    Color.White.copy(alpha = 0.30f),
                    Color.Black.copy(alpha = 0.08f)
                )
            )
        }
    }

    Box(
        modifier = modifier
            .onGloballyPositioned { coords ->
                surfaceOriginInRoot = coords.positionInRoot()
                surfaceSize = coords.size
            }
            .shadow(elevation = elevation, shape = shape, clip = false)
            .clip(shape)
    ) {
        if (composeRenderEffect != null) {
            Spacer(
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer {
                        renderEffect = composeRenderEffect
                        clip = true
                    }
                    .drawWithContent {
                        val dx = -(surfaceOriginInRoot.x - backdropState.originInRoot.x)
                        val dy = -(surfaceOriginInRoot.y - backdropState.originInRoot.y)
                        clipRect(
                            left = 0f,
                            top = 0f,
                            right = size.width,
                            bottom = size.height
                        ) {
                            translate(left = dx, top = dy) {
                                drawLayer(backdropState.graphicsLayer)
                            }
                        }
                    }
            )
        }

        Box(
            modifier = Modifier
                .matchParentSize()
                .background(tintColor)
                .border(BorderStroke(1.dp, rimBrush), shape)
        )

        content()
    }
}
