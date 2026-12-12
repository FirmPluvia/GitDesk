package starx.app.gitdesk.ui.components

import android.graphics.RenderEffect as AndroidRenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.content.Context
import android.os.Build
import android.os.PowerManager
import androidx.annotation.RequiresApi
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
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
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import org.intellij.lang.annotations.Language
import starx.app.gitdesk.domain.model.LiquidGlassMode
import starx.app.gitdesk.domain.model.LiquidGlassStyle
import starx.app.gitdesk.ui.theme.LocalIsDarkTheme
import starx.app.gitdesk.ui.theme.LocalIsMiuixStyle
import starx.app.gitdesk.ui.theme.LocalLiquidGlassStyle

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
uniform float2 uOrigin;
uniform float2 uGlassSize;
uniform float2 uTexSize;
uniform float uCornerRadius;
uniform float uRefractStrength;
uniform float uDispersion;
uniform float uVibrancy;
uniform float uSpecularStrength;
uniform float2 uPillCenter;
uniform float2 uPillSize;
uniform float uPillBoost;

float sdRoundedBox(float2 p, float2 b, float r) {
    float2 q = abs(p) - b + r;
    return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - r;
}

float2 sdRoundedBoxNormal(float2 p, float2 b, float r) {
    float eps = 1.0;
    float dx = sdRoundedBox(p + float2(eps, 0.0), b, r) - sdRoundedBox(p - float2(eps, 0.0), b, r);
    float dy = sdRoundedBox(p + float2(0.0, eps), b, r) - sdRoundedBox(p - float2(0.0, eps), b, r);
    float2 g = float2(dx, dy);
    float len = length(g);
    return len > 0.0001 ? (g / len) : float2(0.0, 0.0);
}

half4 main(float2 fragCoord) {
    float2 localPos = fragCoord - uOrigin;
    float2 halfSize = max(uGlassSize * 0.5, float2(1.0));
    float r = min(uCornerRadius, min(halfSize.x, halfSize.y));
    float2 p = localPos - halfSize;
    float dist = sdRoundedBox(p, halfSize, r);

    // True SDF gradient outward normal for distortion-free capsule refraction
    float2 norm = sdRoundedBoxNormal(p, halfSize, r);

    // Smooth cubic bevel profile along the glass rim
    float rimDepth = max(-dist, 0.0);
    float rimWidth = min(min(halfSize.x, halfSize.y), 38.0);
    float t = clamp(1.0 - (rimDepth / max(rimWidth, 1.0)), 0.0, 1.0);
    float lensCurve = t * t * (3.0 - 2.0 * t);

    float2 totalOffset = -norm * (lensCurve * uRefractStrength);
    float2 dispOffset = norm * (lensCurve * uDispersion);
    float extraSheen = 0.0;

    // Optional secondary droplet lens for active sliding pill
    if (uPillSize.x > 1.0 && uPillSize.y > 1.0) {
        float2 pillHalf = uPillSize * 0.5;
        float pillR = min(pillHalf.x, pillHalf.y);
        float2 pillP = localPos - uPillCenter;
        float pillDist = sdRoundedBox(pillP, pillHalf, pillR);
        if (pillDist < 2.0) {
            float2 pillNorm = sdRoundedBoxNormal(pillP, pillHalf, pillR);
            float pillDepth = max(-pillDist, 0.0);
            float pillRimW = min(pillR, 20.0);
            float pt = clamp(1.0 - (pillDepth / max(pillRimW, 1.0)), 0.0, 1.0);
            float pillCurve = pt * pt * (3.0 - 2.0 * pt);
            float boost = 1.0 + uPillBoost * 0.9;
            totalOffset += -pillNorm * (pillCurve * (uRefractStrength * 0.45) * boost);
            dispOffset += pillNorm * (pillCurve * (uDispersion * 0.65) * boost);
            float pillEdge = smoothstep(4.0, 0.0, pillDepth);
            float pillTop = clamp(dot(pillNorm, normalize(float2(-0.3, -0.95))), 0.0, 1.0);
            extraSheen += (pillEdge * (0.06 + 0.14 * pillTop) + 0.03 * uPillBoost);
        }
    }

    float2 maxCoord = max(uTexSize - float2(1.0), float2(1.0));
    float2 uvR = clamp(fragCoord + totalOffset + dispOffset, float2(0.0), maxCoord);
    float2 uvG = clamp(fragCoord + totalOffset, float2(0.0), maxCoord);
    float2 uvB = clamp(fragCoord + totalOffset - dispOffset, float2(0.0), maxCoord);

    half4 colR = content.eval(uvR);
    half4 colG = content.eval(uvG);
    half4 colB = content.eval(uvB);

    float alpha = float(colG.a);
    float3 rgb = float3(float(colR.r), float(colG.g), float(colB.b));

    // Vibrancy: subtle saturation boost on un-premultiplied color
    if (alpha > 0.001) {
        float3 unpremul = clamp(rgb / alpha, float3(0.0), float3(1.0));
        float luma = dot(unpremul, float3(0.299, 0.587, 0.114));
        float3 vibrant = mix(float3(luma), unpremul, uVibrancy);
        rgb = clamp(vibrant, float3(0.0), float3(1.0)) * alpha;
    }

    // Directional top-left specular + subtle bottom inner bounce
    float2 lightDir = normalize(float2(-0.35, -0.94));
    float topLight = clamp(dot(norm, lightDir), 0.0, 1.0);
    float bottomBounce = clamp(dot(norm, -lightDir), 0.0, 1.0) * 0.35;
    float rimBand = smoothstep(5.0, 0.0, rimDepth);
    float specular = (rimBand * (0.06 + 0.18 * topLight + 0.06 * bottomBounce) * uSpecularStrength + extraSheen) * alpha;

    rgb = clamp(rgb + float3(specular), float3(0.0), float3(alpha));
    return half4(half3(rgb), half(alpha));
}
"""

private data class LiquidGlassOptics(
    val blurDp: Dp,
    val refractDp: Dp,
    val dispersionDp: Dp,
    val vibrancy: Float,
    val specularStrength: Float,
    val darkTintAlpha: Float,
    val lightTintAlpha: Float,
    val fallbackTintAlpha: Float
)

private fun opticsFor(style: LiquidGlassStyle, isDark: Boolean): LiquidGlassOptics = when (style) {
    LiquidGlassStyle.CRYSTAL -> LiquidGlassOptics(
        blurDp = 16.dp,
        refractDp = 17.dp,
        dispersionDp = 3.2.dp,
        vibrancy = if (isDark) 1.24f else 1.20f,
        specularStrength = 1.25f,
        darkTintAlpha = 0.24f,
        lightTintAlpha = 0.28f,
        fallbackTintAlpha = 0.80f
    )
    LiquidGlassStyle.BALANCED -> LiquidGlassOptics(
        blurDp = 20.dp,
        refractDp = 14.dp,
        dispersionDp = 2.4.dp,
        vibrancy = if (isDark) 1.18f else 1.14f,
        specularStrength = 1.0f,
        darkTintAlpha = 0.34f,
        lightTintAlpha = 0.40f,
        fallbackTintAlpha = 0.88f
    )
    LiquidGlassStyle.HIGH_CONTRAST -> LiquidGlassOptics(
        blurDp = 24.dp,
        refractDp = 9.dp,
        dispersionDp = 1.4.dp,
        vibrancy = 1.08f,
        specularStrength = 0.75f,
        darkTintAlpha = 0.56f,
        lightTintAlpha = 0.64f,
        fallbackTintAlpha = 0.94f
    )
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun createLiquidGlassRenderEffect(
    shader: RuntimeShader,
    bleedPx: Float,
    widthPx: Float,
    heightPx: Float,
    cornerRadiusPx: Float,
    blurRadiusPx: Float,
    refractStrengthPx: Float,
    dispersionPx: Float,
    vibrancy: Float,
    specularStrength: Float,
    pillCenterPx: Offset,
    pillSizePx: Size,
    pillBoost: Float
): RenderEffect {
    val texWidth = (widthPx + bleedPx * 2f).coerceAtLeast(1f)
    val texHeight = (heightPx + bleedPx * 2f).coerceAtLeast(1f)
    shader.setFloatUniform("uOrigin", bleedPx, bleedPx)
    shader.setFloatUniform("uGlassSize", widthPx.coerceAtLeast(1f), heightPx.coerceAtLeast(1f))
    shader.setFloatUniform("uTexSize", texWidth, texHeight)
    shader.setFloatUniform("uCornerRadius", cornerRadiusPx.coerceAtLeast(0f))
    shader.setFloatUniform("uRefractStrength", refractStrengthPx)
    shader.setFloatUniform("uDispersion", dispersionPx)
    shader.setFloatUniform("uVibrancy", vibrancy)
    shader.setFloatUniform("uSpecularStrength", specularStrength)
    if (pillCenterPx != Offset.Unspecified && pillSizePx.width > 1f && pillSizePx.height > 1f) {
        shader.setFloatUniform("uPillCenter", pillCenterPx.x, pillCenterPx.y)
        shader.setFloatUniform("uPillSize", pillSizePx.width, pillSizePx.height)
        shader.setFloatUniform("uPillBoost", pillBoost.coerceIn(0f, 1.5f))
    } else {
        shader.setFloatUniform("uPillCenter", 0f, 0f)
        shader.setFloatUniform("uPillSize", 0f, 0f)
        shader.setFloatUniform("uPillBoost", 0f)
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
 * - [LiquidGlassMode.LIQUID] on Android 13+ (API 33+): Bleed-sampled Blur + AGSL SDF gradient lens refraction, vibrancy & specular
 * - [LiquidGlassMode.FROSTED] or Android 12 (API 31-32): Bleed-sampled hardware RenderEffect blur
 * - Android 8-11 (API 26-30): Translucent frosted scrim fallback
 */
@Composable
fun LiquidGlassSurface(
    backdropState: LiquidGlassBackdropState,
    mode: LiquidGlassMode,
    modifier: Modifier = Modifier,
    style: LiquidGlassStyle = LocalLiquidGlassStyle.current,
    cornerRadius: Dp = 28.dp,
    shape: Shape = RoundedCornerShape(cornerRadius),
    blurRadius: Dp? = null,
    elevation: Dp = 10.dp,
    lensCenterPx: Offset = Offset.Unspecified,
    lensSizePx: Size = Size.Zero,
    lensBoost: Float = 0f,
    content: @Composable BoxScope.() -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val isMiuix = LocalIsMiuixStyle.current
    val density = LocalDensity.current
    val context = LocalContext.current
    val isPowerSaveMode = remember(context) {
        (context.getSystemService(Context.POWER_SERVICE) as? PowerManager)?.isPowerSaveMode == true
    }
    val effectiveMode = if (mode == LiquidGlassMode.LIQUID && isPowerSaveMode) {
        LiquidGlassMode.FROSTED
    } else {
        mode
    }
    val optics = remember(style, isDark) { opticsFor(style, isDark) }
    var surfaceOriginInRoot by remember { mutableStateOf(Offset.Zero) }
    var surfaceSize by remember { mutableStateOf(IntSize.Zero) }

    val effectiveBlurDp = blurRadius ?: optics.blurDp
    val blurRadiusPx = with(density) { effectiveBlurDp.toPx() }
    val bleedPxInt = with(density) { (effectiveBlurDp + 4.dp).toPx().roundToInt().coerceAtLeast(0) }
    val bleedPx = bleedPxInt.toFloat()
    val cornerRadiusPx = with(density) { cornerRadius.toPx() }
    val refractStrengthPx = with(density) { optics.refractDp.toPx() }
    val dispersionPx = with(density) { optics.dispersionDp.toPx() }

    val runtimeShader = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            RuntimeShader(LIQUID_GLASS_AGSL)
        } else {
            null
        }
    }

    val composeRenderEffect = remember(
        effectiveMode,
        style,
        isDark,
        surfaceSize,
        bleedPx,
        cornerRadiusPx,
        blurRadiusPx,
        refractStrengthPx,
        dispersionPx,
        lensCenterPx,
        lensSizePx,
        lensBoost
    ) {
        when {
            effectiveMode == LiquidGlassMode.OFF -> null
            effectiveMode == LiquidGlassMode.LIQUID &&
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                runtimeShader != null &&
                surfaceSize.width > 0 &&
                surfaceSize.height > 0 -> {
                createLiquidGlassRenderEffect(
                    shader = runtimeShader,
                    bleedPx = bleedPx,
                    widthPx = surfaceSize.width.toFloat(),
                    heightPx = surfaceSize.height.toFloat(),
                    cornerRadiusPx = cornerRadiusPx,
                    blurRadiusPx = blurRadiusPx,
                    refractStrengthPx = refractStrengthPx,
                    dispersionPx = dispersionPx,
                    vibrancy = optics.vibrancy,
                    specularStrength = optics.specularStrength,
                    pillCenterPx = lensCenterPx,
                    pillSizePx = lensSizePx,
                    pillBoost = lensBoost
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
            val base = if (isMiuix) Color(0xFF1C1C20) else MaterialTheme.colorScheme.surfaceContainer
            base.copy(alpha = optics.darkTintAlpha)
        } else {
            val base = if (isMiuix) Color.White else MaterialTheme.colorScheme.surfaceContainerLowest
            base.copy(alpha = optics.lightTintAlpha)
        }
    } else {
        MaterialTheme.colorScheme.surfaceContainer.copy(alpha = optics.fallbackTintAlpha)
    }

    val rimBrush = remember(isDark, style) {
        val boost = when (style) {
            LiquidGlassStyle.CRYSTAL -> 1.15f
            LiquidGlassStyle.BALANCED -> 1.0f
            LiquidGlassStyle.HIGH_CONTRAST -> 0.8f
        }
        if (isDark) {
            Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = (0.38f * boost).coerceAtMost(0.55f)),
                    Color.White.copy(alpha = (0.08f * boost).coerceAtMost(0.20f)),
                    Color.White.copy(alpha = (0.20f * boost).coerceAtMost(0.32f))
                )
            )
        } else {
            Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = (0.92f * boost).coerceAtMost(1.0f)),
                    Color.White.copy(alpha = (0.32f * boost).coerceAtMost(0.55f)),
                    Color.Black.copy(alpha = 0.09f)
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
                    .layout { measurable, constraints ->
                        val expanded = Constraints.fixed(
                            width = (constraints.maxWidth + bleedPxInt * 2).coerceAtLeast(1),
                            height = (constraints.maxHeight + bleedPxInt * 2).coerceAtLeast(1)
                        )
                        val placeable = measurable.measure(expanded)
                        layout(constraints.maxWidth, constraints.maxHeight) {
                            placeable.place(-bleedPxInt, -bleedPxInt)
                        }
                    }
                    .graphicsLayer {
                        renderEffect = composeRenderEffect
                        clip = true
                    }
                    .drawWithContent {
                        val dx = -(surfaceOriginInRoot.x - bleedPx - backdropState.originInRoot.x)
                        val dy = -(surfaceOriginInRoot.y - bleedPx - backdropState.originInRoot.y)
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

/**
 * Compact floating glass pill button (e.g. scroll-to-top) that seamlessly adapts
 * to [LiquidGlassMode]: uses [LiquidGlassSurface] when enabled, or a clean elevated pill when off.
 */
@Composable
fun LiquidGlassPillButton(
    backdropState: LiquidGlassBackdropState?,
    mode: LiquidGlassMode,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val shape = RoundedCornerShape(22.dp)
    if (mode != LiquidGlassMode.OFF && backdropState != null) {
        LiquidGlassSurface(
            backdropState = backdropState,
            mode = mode,
            cornerRadius = 22.dp,
            shape = shape,
            elevation = 8.dp,
            modifier = modifier.clickable(onClick = onClick)
        ) {
            Box(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center,
                content = content
            )
        }
    } else {
        Box(
            modifier = modifier
                .shadow(elevation = 6.dp, shape = shape, clip = false)
                .clip(shape)
                .background(MaterialTheme.colorScheme.secondaryContainer)
                .clickable(onClick = onClick)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center,
            content = content
        )
    }
}
