package com.example.gymloop.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog

/**
 * Full-screen luminous ambient canvas for iOS Liquid Glass.
 * Renders subtle layered radial light orbs behind translucent glass surfaces so
 * glass refraction and depth read clearly on every viewport size.
 */
@Composable
fun LiquidGlassBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    if (!isLiquidGlass()) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
            content = content,
        )
        return
    }

    val palette = LocalLiquidGlassPalette.current
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.backdropBase),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val minDim = size.minDimension.coerceAtLeast(1f)
            // Top-left cool sky aura
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        palette.backdropOrbPrimary.copy(alpha = 0.42f),
                        palette.backdropOrbPrimary.copy(alpha = 0.0f),
                    ),
                    center = Offset(size.width * 0.14f, size.height * 0.10f),
                    radius = minDim * 0.85f,
                ),
                radius = minDim * 0.85f,
                center = Offset(size.width * 0.14f, size.height * 0.10f),
            )
            // Mid-right seafoam mint aura
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        palette.backdropOrbSecondary.copy(alpha = 0.36f),
                        palette.backdropOrbSecondary.copy(alpha = 0.0f),
                    ),
                    center = Offset(size.width * 0.88f, size.height * 0.42f),
                    radius = minDim * 0.78f,
                ),
                radius = minDim * 0.78f,
                center = Offset(size.width * 0.88f, size.height * 0.42f),
            )
            // Bottom-left periwinkle lavender aura
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        palette.backdropOrbTertiary.copy(alpha = 0.34f),
                        palette.backdropOrbTertiary.copy(alpha = 0.0f),
                    ),
                    center = Offset(size.width * 0.24f, size.height * 0.88f),
                    radius = minDim * 0.82f,
                ),
                radius = minDim * 0.82f,
                center = Offset(size.width * 0.24f, size.height * 0.88f),
            )
        }
        content()
    }
}

/**
 * Adaptive card that renders an iOS Liquid Glass translucent panel with specular
 * edge lighting when [DesignStyle.LIQUID_GLASS] is active, and a Material 3 [Card]
 * otherwise.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    elevated: Boolean = false,
    cornerRadius: Dp? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    if (!isLiquidGlass()) {
        val cardModifier = if (onClick != null) modifier.clickable(onClick = onClick) else modifier
        Card(
            modifier = cardModifier,
            colors = CardDefaults.cardColors(
                containerColor = when {
                    selected -> MaterialTheme.colorScheme.primaryContainer
                    elevated -> MaterialTheme.colorScheme.surfaceContainerLowest
                    else -> MaterialTheme.colorScheme.surfaceContainerLow
                },
            ),
            content = content,
        )
        return
    }

    val palette = LocalLiquidGlassPalette.current
    val shape = RoundedCornerShape(cornerRadius ?: palette.cardCornerRadius)
    val fillBrush = when {
        selected -> Brush.verticalGradient(
            colors = listOf(palette.glassSelectedTop, palette.glassSelectedBottom),
        )
        elevated -> Brush.verticalGradient(
            colors = listOf(palette.glassElevatedTop, palette.glassElevatedBottom),
        )
        else -> Brush.verticalGradient(
            colors = listOf(palette.glassFillTop, palette.glassFillBottom),
        )
    }
    val borderBrush = if (selected) {
        Brush.linearGradient(
            colors = listOf(palette.selectedBorderLight, palette.selectedBorderDim),
        )
    } else {
        Brush.linearGradient(
            colors = listOf(palette.specularBorderLight, palette.specularBorderDim),
        )
    }

    val elevation = if (elevated) 14.dp else 8.dp
    val clickableModifier = if (onClick != null) {
        Modifier.clickable(onClick = onClick)
    } else {
        Modifier
    }

    Column(
        modifier = modifier
            .shadow(
                elevation = elevation,
                shape = shape,
                ambientColor = palette.shadowAmbient,
                spotColor = palette.shadowAmbient,
            )
            .clip(shape)
            .background(fillBrush)
            .border(
                width = palette.borderWidth,
                brush = borderBrush,
                shape = shape,
            )
            .then(clickableModifier),
        content = content,
    )
}

/**
 * Translucent glass top bar with a specular bottom hairline.
 */
@Composable
fun GlassTopBar(
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    val palette = LocalLiquidGlassPalette.current
    if (!isLiquidGlass()) {
        Surface(
            modifier = modifier.fillMaxWidth(),
            tonalElevation = 2.dp,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                content = content,
            )
        }
        return
    }

    val shape = RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 10.dp,
                shape = shape,
                ambientColor = palette.shadowAmbient,
                spotColor = palette.shadowAmbient,
            )
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(palette.glassElevatedTop, palette.glassFillBottom),
                ),
            )
            .border(
                width = palette.borderWidth,
                brush = Brush.linearGradient(
                    colors = listOf(palette.specularBorderLight, palette.specularBorderDim),
                ),
                shape = shape,
            ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            content = content,
        )
    }
}

/**
 * Primary action button styled as a luminous iOS Liquid Glass pill when active.
 */
@Composable
fun GlassPrimaryButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
    content: @Composable RowScope.() -> Unit,
) {
    if (!isLiquidGlass()) {
        Button(
            onClick = onClick,
            modifier = modifier,
            enabled = enabled,
            contentPadding = contentPadding,
            content = content,
        )
        return
    }

    val palette = LocalLiquidGlassPalette.current
    Button(
        onClick = onClick,
        modifier = modifier.shadow(
            elevation = if (enabled) 10.dp else 0.dp,
            shape = CircleShape,
            ambientColor = palette.accentBlue.copy(alpha = 0.28f),
            spotColor = palette.accentBlue.copy(alpha = 0.28f),
        ),
        enabled = enabled,
        shape = CircleShape,
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.55f),
                    Color.White.copy(alpha = 0.12f),
                ),
            ),
        ),
        colors = ButtonDefaults.buttonColors(
            containerColor = palette.accentBlue,
            contentColor = Color.White,
            disabledContainerColor = palette.accentBlue.copy(alpha = 0.35f),
            disabledContentColor = Color.White.copy(alpha = 0.7f),
        ),
        contentPadding = contentPadding,
        content = content,
    )
}

/**
 * Secondary frosted pill button for Liquid Glass, falling back to [OutlinedButton] in Material mode.
 */
@Composable
fun GlassSecondaryButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
    content: @Composable RowScope.() -> Unit,
) {
    if (!isLiquidGlass()) {
        OutlinedButton(
            onClick = onClick,
            modifier = modifier,
            enabled = enabled,
            contentPadding = contentPadding,
            content = content,
        )
        return
    }

    val palette = LocalLiquidGlassPalette.current
    OutlinedButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        shape = CircleShape,
        border = BorderStroke(
            width = palette.borderWidth,
            brush = Brush.linearGradient(
                colors = listOf(palette.specularBorderLight, palette.specularBorderDim),
            ),
        ),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = palette.glassElevatedTop.copy(alpha = 0.72f),
            contentColor = palette.inkPrimary,
        ),
        contentPadding = contentPadding,
        content = content,
    )
}

/**
 * Floating pill action button with Liquid Glass rim highlight.
 */
@Composable
fun GlassFloatingActionButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    if (!isLiquidGlass()) {
        FloatingActionButton(
            onClick = onClick,
            modifier = modifier,
            content = content,
        )
        return
    }

    val palette = LocalLiquidGlassPalette.current
    Box(
        modifier = modifier
            .shadow(
                elevation = 16.dp,
                shape = CircleShape,
                ambientColor = palette.accentBlue.copy(alpha = 0.32f),
                spotColor = palette.accentBlue.copy(alpha = 0.32f),
            )
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    colors = listOf(palette.accentBlue, palette.accentBlueDeep),
                ),
            )
            .border(
                width = 1.25.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.72f),
                        Color.White.copy(alpha = 0.18f),
                    ),
                ),
                shape = CircleShape,
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        androidx.compose.material3.LocalContentColor.let {
            androidx.compose.runtime.CompositionLocalProvider(
                it provides Color.White,
            ) {
                content()
            }
        }
    }
}

/**
 * Floating iOS 26 Liquid Glass capsule navigation bar.
 */
data class GlassTabItem(
    val id: String,
    val label: String,
    val icon: String,
)

@Composable
fun GlassFloatingTabBar(
    items: List<GlassTabItem>,
    selectedId: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLiquidGlassPalette.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .widthIn(max = 360.dp)
                .fillMaxWidth()
                .shadow(
                    elevation = 18.dp,
                    shape = CircleShape,
                    ambientColor = palette.shadowAmbient,
                    spotColor = palette.shadowAmbient,
                )
                .clip(CircleShape)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(palette.glassCapsuleTop, palette.glassCapsuleBottom),
                    ),
                )
                .border(
                    width = palette.borderWidth,
                    brush = Brush.linearGradient(
                        colors = listOf(palette.specularBorderLight, palette.specularBorderDim),
                    ),
                    shape = CircleShape,
                )
                .padding(6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            items.forEach { item ->
                val isSelected = item.id == selectedId
                val itemModifier = if (isSelected) {
                    Modifier
                        .weight(1f)
                        .clip(CircleShape)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.92f),
                                    Color(0xFFDBEAFE).copy(alpha = 0.72f),
                                ),
                            ),
                        )
                        .border(
                            width = 1.dp,
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color.White,
                                    palette.accentBlue.copy(alpha = 0.25f),
                                ),
                            ),
                            shape = CircleShape,
                        )
                } else {
                    Modifier
                        .weight(1f)
                        .clip(CircleShape)
                }

                Row(
                    modifier = itemModifier
                        .clickable { onSelect(item.id) }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = item.icon,
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = item.label,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (isSelected) palette.accentBlue else palette.inkSecondary,
                    )
                }
            }
        }
    }
}

/**
 * Floating iOS Liquid Glass segmented capsule control.
 */
@Composable
fun GlassSegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLiquidGlassPalette.current
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFFDCE7F7).copy(alpha = 0.65f),
                        Color(0xFFEAF2FC).copy(alpha = 0.55f),
                    ),
                ),
            )
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    colors = listOf(palette.specularBorderLight, palette.specularBorderDim),
                ),
                shape = CircleShape,
            )
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        options.forEachIndexed { index, label ->
            val selected = index == selectedIndex
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(CircleShape)
                    .then(
                        if (selected) {
                            Modifier
                                .shadow(
                                    elevation = 4.dp,
                                    shape = CircleShape,
                                    ambientColor = palette.shadowAmbient,
                                    spotColor = palette.shadowAmbient,
                                )
                                .background(Color.White.copy(alpha = 0.92f))
                                .border(
                                    width = 1.dp,
                                    color = Color.White,
                                    shape = CircleShape,
                                )
                        } else {
                            Modifier
                        },
                    )
                    .clickable { onSelect(index) }
                    .padding(horizontal = 14.dp, vertical = 9.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (selected) palette.accentBlue else palette.inkSecondary,
                )
            }
        }
    }
}

/**
 * Elevated frosted glass modal dialog for Liquid Glass mode.
 */
@Composable
fun GlassDialog(
    onDismissRequest: () -> Unit,
    title: String,
    confirmButton: @Composable () -> Unit,
    dismissButton: @Composable () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val palette = LocalLiquidGlassPalette.current
    val shape: Shape = RoundedCornerShape(palette.dialogCornerRadius)

    Dialog(onDismissRequest = onDismissRequest) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(
                    elevation = 24.dp,
                    shape = shape,
                    ambientColor = palette.shadowAmbient,
                    spotColor = palette.shadowAmbient,
                )
                .clip(shape)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.92f),
                            Color(0xFFEFF6FF).copy(alpha = 0.84f),
                        ),
                    ),
                )
                .border(
                    width = palette.borderWidth,
                    brush = Brush.linearGradient(
                        colors = listOf(palette.specularBorderLight, palette.specularBorderDim),
                    ),
                    shape = shape,
                )
                .padding(22.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = palette.inkPrimary,
            )
            Spacer(modifier = Modifier.height(14.dp))
            content()
            Spacer(modifier = Modifier.height(20.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                dismissButton()
                confirmButton()
            }
        }
    }
}
