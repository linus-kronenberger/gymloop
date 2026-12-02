package com.example.gymloop.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Color and geometry tokens for the iOS Liquid Glass design language.
 */
@Immutable
data class LiquidGlassPalette(
    val backdropBase: Color = Color(0xFFEAF1FA),
    val backdropOrbPrimary: Color = Color(0xFF7CC4FF),
    val backdropOrbSecondary: Color = Color(0xFF9EE7D8),
    val backdropOrbTertiary: Color = Color(0xFFC4B5FD),
    val glassFillTop: Color = Color(0xFFFFFFFF).copy(alpha = 0.74f),
    val glassFillBottom: Color = Color(0xFFF1F7FF).copy(alpha = 0.48f),
    val glassElevatedTop: Color = Color(0xFFFFFFFF).copy(alpha = 0.86f),
    val glassElevatedBottom: Color = Color(0xFFF4F8FF).copy(alpha = 0.66f),
    val glassSelectedTop: Color = Color(0xFFDBEAFE).copy(alpha = 0.82f),
    val glassSelectedBottom: Color = Color(0xFFEFF6FF).copy(alpha = 0.62f),
    val glassCapsuleTop: Color = Color(0xFFFFFFFF).copy(alpha = 0.84f),
    val glassCapsuleBottom: Color = Color(0xFFEBF3FF).copy(alpha = 0.64f),
    val specularBorderLight: Color = Color(0xFFFFFFFF).copy(alpha = 0.94f),
    val specularBorderDim: Color = Color(0xFFBED8FF).copy(alpha = 0.40f),
    val selectedBorderLight: Color = Color(0xFF007AFF).copy(alpha = 0.52f),
    val selectedBorderDim: Color = Color(0xFF60A5FA).copy(alpha = 0.24f),
    val shadowAmbient: Color = Color(0xFF0F294A).copy(alpha = 0.11f),
    val accentBlue: Color = Color(0xFF007AFF),
    val accentBlueDeep: Color = Color(0xFF005EC4),
    val inkPrimary: Color = Color(0xFF0B1324),
    val inkSecondary: Color = Color(0xFF475569),
    val trendBetter: Color = Color(0xFF16A34A),
    val trendSame: Color = Color(0xFFD97706),
    val trendWorse: Color = Color(0xFFDC2626),
    val cardCornerRadius: Dp = 24.dp,
    val dialogCornerRadius: Dp = 28.dp,
    val inputCornerRadius: Dp = 18.dp,
    val borderWidth: Dp = 1.25.dp,
) {
    init {
        require(cardCornerRadius > 0.dp) { "cardCornerRadius must be positive" }
        require(dialogCornerRadius > 0.dp) { "dialogCornerRadius must be positive" }
        require(inputCornerRadius > 0.dp) { "inputCornerRadius must be positive" }
        require(borderWidth > 0.dp) { "borderWidth must be positive" }
        require(glassFillTop.alpha in 0f..1f && glassFillBottom.alpha in 0f..1f) {
            "Glass fill alphas must be within 0..1"
        }
        require(glassElevatedTop.alpha >= glassFillTop.alpha) {
            "Elevated glass must be at least as opaque as regular glass"
        }
    }
}

val DefaultLiquidGlassPalette = LiquidGlassPalette()

val LocalLiquidGlassPalette = staticCompositionLocalOf { DefaultLiquidGlassPalette }

private val LiquidGlassColorScheme = lightColorScheme(
    primary = Color(0xFF007AFF),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCEBFF),
    onPrimaryContainer = Color(0xFF00326B),
    secondary = Color(0xFF3478F6),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE3EEFF),
    onSecondaryContainer = Color(0xFF102A56),
    tertiary = Color(0xFF0EA5A4),
    onTertiary = Color.White,
    background = Color(0xFFEAF1FA),
    onBackground = Color(0xFF0B1324),
    surface = Color(0xFFF5F9FF),
    onSurface = Color(0xFF0B1324),
    surfaceVariant = Color(0xFFE2ECF8),
    onSurfaceVariant = Color(0xFF475569),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF3F8FF),
    surfaceContainer = Color(0xFFEAF2FC),
    outline = Color(0xFF94A3B8),
    outlineVariant = Color(0xFFCBD5E1),
    error = Color(0xFFDC2626),
    onError = Color.White,
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF7F1D1D),
)

private val LiquidGlassShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun GymLoopTheme(
    designStyle: DesignStyle = defaultDesignStyle(),
    liquidGlassPalette: LiquidGlassPalette = DefaultLiquidGlassPalette,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(
        LocalDesignStyle provides designStyle,
        LocalLiquidGlassPalette provides liquidGlassPalette,
    ) {
        if (designStyle == DesignStyle.LIQUID_GLASS) {
            MaterialTheme(
                colorScheme = LiquidGlassColorScheme,
                shapes = LiquidGlassShapes,
                content = content,
            )
        } else {
            MaterialTheme(content = content)
        }
    }
}

@Composable
fun isLiquidGlass(): Boolean = LocalDesignStyle.current == DesignStyle.LIQUID_GLASS
