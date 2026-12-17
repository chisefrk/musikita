/*
 * Musikita Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.shared.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Musikita claymorphism tokens, ported from the original Musikita design
 * (musikita-preview/src/index.css). Inflated soft-clay surfaces: light
 * catches the top-left inner edge, shadow pools at the bottom-right inner
 * edge, over a 145 degree body gradient with a soft drop shadow.
 */
object MusikitaClay {
    val Accent = Color(0xFFA8E63A)
    val LimeLight = Color(0xFFC8F56A)
    val LimeDark = Color(0xFF8FD11F)
    val OnLime = Color(0xFF22300A)

    val ClayTop = Color(0xFF2E2E2E)
    val ClayMid = Color(0xFF242424)
    val ClayBottom = Color(0xFF1D1D1D)
    val SoftTop = Color(0xFF2A2A2A)
    val SoftMid = Color(0xFF222222)
    val SoftBottom = Color(0xFF1C1C1C)
    val InsetTop = Color(0xFF1A1A1A)
    val InsetBottom = Color(0xFF161616)

    val CardRadius = 24.dp
    val LargeRadius = 28.dp
}

enum class MusikitaClayVariant {
    CLAY,
    SOFT,
    INSET,
    LIME,
}

private data class ClayPaint(
    val body: List<Color>,
    val highlight: Color,
    val innerShadow: Color,
    val dropShadow: Color,
)

private fun clayPaint(
    variant: MusikitaClayVariant,
    dark: Boolean,
): ClayPaint =
    when (variant) {
        MusikitaClayVariant.LIME -> {
            ClayPaint(
                body = listOf(MusikitaClay.LimeLight, MusikitaClay.Accent, MusikitaClay.LimeDark),
                highlight = Color.White.copy(alpha = 0.55f),
                innerShadow = Color(0xFF5A820A).copy(alpha = 0.45f),
                dropShadow = Color.Black.copy(alpha = 0.4f),
            )
        }

        MusikitaClayVariant.INSET -> {
            if (dark) {
                ClayPaint(
                    body = listOf(MusikitaClay.InsetTop, MusikitaClay.InsetBottom),
                    highlight = Color.White.copy(alpha = 0.08f),
                    innerShadow = Color.Black.copy(alpha = 0.65f),
                    dropShadow = Color.Black.copy(alpha = 0.3f),
                )
            } else {
                ClayPaint(
                    body = listOf(Color(0xFFE6E6DA), Color(0xFFDEDECF)),
                    highlight = Color.White.copy(alpha = 0.7f),
                    innerShadow = Color.Black.copy(alpha = 0.14f),
                    dropShadow = Color.Black.copy(alpha = 0.12f),
                )
            }
        }

        MusikitaClayVariant.SOFT -> {
            if (dark) {
                ClayPaint(
                    body = listOf(MusikitaClay.SoftTop, MusikitaClay.SoftMid, MusikitaClay.SoftBottom),
                    highlight = Color.White.copy(alpha = 0.14f),
                    innerShadow = Color.Black.copy(alpha = 0.5f),
                    dropShadow = Color.Black.copy(alpha = 0.42f),
                )
            } else {
                ClayPaint(
                    body = listOf(Color(0xFFF7F7F0), Color(0xFFEDEDE2), Color(0xFFE2E2D6)),
                    highlight = Color.White.copy(alpha = 0.8f),
                    innerShadow = Color.Black.copy(alpha = 0.14f),
                    dropShadow = Color.Black.copy(alpha = 0.14f),
                )
            }
        }

        MusikitaClayVariant.CLAY -> {
            if (dark) {
                ClayPaint(
                    body = listOf(MusikitaClay.ClayTop, MusikitaClay.ClayMid, MusikitaClay.ClayBottom),
                    highlight = Color.White.copy(alpha = 0.17f),
                    innerShadow = Color.Black.copy(alpha = 0.55f),
                    dropShadow = Color.Black.copy(alpha = 0.5f),
                )
            } else {
                ClayPaint(
                    body = listOf(Color.White, Color(0xFFF2F2EA), Color(0xFFE4E4DA)),
                    highlight = Color.White.copy(alpha = 0.9f),
                    innerShadow = Color.Black.copy(alpha = 0.16f),
                    dropShadow = Color.Black.copy(alpha = 0.16f),
                )
            }
        }
    }

/**
 * Applies the Musikita clay surface recipe: 145 degree body gradient,
 * top-left inset highlight, bottom-right inset shadow and a soft drop
 * shadow. [MusikitaClayVariant.INSET] swaps the inner edges so the surface
 * reads as pressed in instead of inflated.
 */
@Composable
fun Modifier.musikitaClay(
    shape: Shape,
    variant: MusikitaClayVariant = MusikitaClayVariant.CLAY,
    elevation: Dp = 8.dp,
): Modifier {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val paint = clayPaint(variant, dark)
    val inset = variant == MusikitaClayVariant.INSET
    return this
        .shadow(
            elevation = elevation,
            shape = shape,
            clip = false,
            ambientColor = paint.dropShadow,
            spotColor = paint.dropShadow,
        ).clip(shape)
        .drawBehind {
            val cornerRadius =
                when (val outline = shape.createOutline(size, layoutDirection, this)) {
                    is Outline.Rounded -> outline.roundRect.topLeftCornerRadius
                    else -> CornerRadius.Zero
                }
            drawRect(
                brush =
                    Brush.linearGradient(
                        colors = paint.body,
                        start = Offset.Zero,
                        end = Offset(size.width, size.height),
                    ),
            )
            val edgeWidth = 3.5.dp.toPx()
            val glowWidth = 10.dp.toPx()
            val topLeftBrush =
                Brush.linearGradient(
                    colors = listOf(if (inset) paint.innerShadow else paint.highlight, Color.Transparent),
                    start = Offset.Zero,
                    end = Offset(size.width * 0.65f, size.height * 0.65f),
                )
            val bottomRightBrush =
                Brush.linearGradient(
                    colors = listOf(Color.Transparent, if (inset) paint.highlight else paint.innerShadow),
                    start = Offset(size.width * 0.35f, size.height * 0.35f),
                    end = Offset(size.width, size.height),
                )
            // Soft inner glow, then the crisp inner edges on top of it.
            drawRoundRect(
                brush = topLeftBrush,
                topLeft = Offset(glowWidth / 2, glowWidth / 2),
                size = Size(size.width - glowWidth, size.height - glowWidth),
                cornerRadius = cornerRadius,
                style = Stroke(width = glowWidth),
                alpha = 0.5f,
            )
            drawRoundRect(
                brush = bottomRightBrush,
                topLeft = Offset(glowWidth / 2, glowWidth / 2),
                size = Size(size.width - glowWidth, size.height - glowWidth),
                cornerRadius = cornerRadius,
                style = Stroke(width = glowWidth),
                alpha = 0.5f,
            )
            drawRoundRect(
                brush = topLeftBrush,
                topLeft = Offset(edgeWidth / 2, edgeWidth / 2),
                size = Size(size.width - edgeWidth, size.height - edgeWidth),
                cornerRadius = cornerRadius,
                style = Stroke(width = edgeWidth),
            )
            drawRoundRect(
                brush = bottomRightBrush,
                topLeft = Offset(edgeWidth / 2, edgeWidth / 2),
                size = Size(size.width - edgeWidth, size.height - edgeWidth),
                cornerRadius = cornerRadius,
                style = Stroke(width = edgeWidth),
            )
        }
}

/**
 * Full-screen clay backdrop: a soft vertical fall from the raised surface
 * tone into the background, with a faint accent glow pooling at the
 * top-left so cards read as inflated clay resting on a lit surface.
 * Colours come from the active scheme, so dynamic schemes keep their own
 * hues and only borrow the depth.
 */
@Composable
fun Modifier.musikitaClayBackground(): Modifier {
    val scheme = MaterialTheme.colorScheme
    return drawBehind {
        drawRect(
            brush =
                Brush.verticalGradient(
                    colors = listOf(scheme.surfaceContainerHigh, scheme.background, scheme.surfaceContainerLowest),
                ),
        )
        drawRect(
            brush =
                Brush.radialGradient(
                    colors = listOf(scheme.primary.copy(alpha = 0.07f), Color.Transparent),
                    center = Offset(size.width * 0.18f, size.height * 0.04f),
                    radius = size.maxDimension * 0.55f,
                ),
        )
    }
}

/** Radial white knob from the original design (.clay-ball). */
@Composable
fun Modifier.musikitaClayBall(shape: Shape): Modifier {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val dropShadow = Color.Black.copy(alpha = if (dark) 0.55f else 0.25f)
    return this
        .shadow(
            elevation = 4.dp,
            shape = shape,
            clip = false,
            ambientColor = dropShadow,
            spotColor = dropShadow,
        ).clip(shape)
        .drawBehind {
            drawRect(
                brush =
                    Brush.radialGradient(
                        colors = listOf(Color.White, Color(0xFFE8E8E8), Color(0xFFB9B9B9)),
                        center = Offset(size.width * 0.32f, size.height * 0.28f),
                        radius = size.maxDimension * 0.75f,
                    ),
            )
        }
}

/**
 * Musikita clay palette over a generated scheme. Applied only on the
 * default seed path; artwork-driven Material You schemes keep their own
 * colours and only borrow the clay surface recipe.
 */
fun ColorScheme.musikitaClay(dark: Boolean): ColorScheme =
    if (dark) {
        copy(
            primary = MusikitaClay.Accent,
            onPrimary = MusikitaClay.OnLime,
            primaryContainer = Color(0xFF2E4A22),
            onPrimaryContainer = Color(0xFFDFF5B8),
            inversePrimary = Color(0xFF4A7A12),
            secondary = MusikitaClay.LimeDark,
            onSecondary = MusikitaClay.OnLime,
            secondaryContainer = Color(0xFF2E3324),
            onSecondaryContainer = Color(0xFFE4F0C8),
            tertiary = MusikitaClay.LimeLight,
            onTertiary = MusikitaClay.OnLime,
            tertiaryContainer = Color(0xFF3A4426),
            onTertiaryContainer = Color(0xFFEAF7C8),
            background = Color(0xFF101010),
            onBackground = Color(0xFFF2F2ED),
            surface = Color(0xFF1B1B1B),
            onSurface = Color(0xFFF2F2ED),
            surfaceVariant = Color(0xFF2A2A2A),
            onSurfaceVariant = Color(0xFFC9C9C2),
            surfaceTint = MusikitaClay.Accent,
            inverseSurface = Color(0xFFF2F2ED),
            inverseOnSurface = Color(0xFF1B1B1B),
            outline = Color(0xFF55554E),
            outlineVariant = Color(0xFF33332E),
            surfaceBright = MusikitaClay.ClayTop,
            surfaceDim = Color(0xFF121212),
            surfaceContainerLowest = Color(0xFF0D0D0D),
            surfaceContainerLow = MusikitaClay.ClayBottom,
            surfaceContainer = MusikitaClay.ClayMid,
            surfaceContainerHigh = MusikitaClay.SoftTop,
            surfaceContainerHighest = MusikitaClay.ClayTop,
        )
    } else {
        copy(
            primary = Color(0xFF4A7A12),
            onPrimary = Color.White,
            primaryContainer = Color(0xFFD9F2B0),
            onPrimaryContainer = MusikitaClay.OnLime,
            inversePrimary = MusikitaClay.Accent,
            secondary = Color(0xFF5C8A1E),
            onSecondary = Color.White,
            secondaryContainer = Color(0xFFE2EAD2),
            onSecondaryContainer = Color(0xFF2A331C),
            tertiary = Color(0xFF6FA32B),
            onTertiary = Color.White,
            tertiaryContainer = Color(0xFFEAF7C8),
            onTertiaryContainer = Color(0xFF2A331C),
            background = Color(0xFFF4F4EE),
            onBackground = Color(0xFF1D2018),
            surface = Color(0xFFF7F7F0),
            onSurface = Color(0xFF1D2018),
            surfaceVariant = Color(0xFFE4E4DA),
            onSurfaceVariant = Color(0xFF4A4D42),
            surfaceTint = MusikitaClay.Accent,
            inverseSurface = Color(0xFF1D2018),
            inverseOnSurface = Color(0xFFF2F2ED),
            outline = Color(0xFF8A8D7E),
            outlineVariant = Color(0xFFD4D4C6),
            surfaceBright = Color.White,
            surfaceDim = Color(0xFFE4E4DA),
            surfaceContainerLowest = Color.White,
            surfaceContainerLow = Color(0xFFF2F2EA),
            surfaceContainer = Color(0xFFEDEDE2),
            surfaceContainerHigh = Color(0xFFE7E7DB),
            surfaceContainerHighest = Color(0xFFE2E2D6),
        )
    }
