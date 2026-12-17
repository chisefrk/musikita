/*
 * Noctone Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.shared.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.foundation.Canvas
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp

/**
 * Noctone claymorphism tokens, ported from the original clay design.
 * Inflated soft-clay surfaces: light
 * catches the top-left inner edge, shadow pools at the bottom-right inner
 * edge, over a 145 degree body gradient with a soft drop shadow.
 */
object NoctoneClay {
    // Night palette: indigo and plum carry the surfaces, lime is the accent only.
    val Midnight = Color(0xFF0B0A23)
    val Indigo = Color(0xFF23205E)
    val Violet = Color(0xFF6D5DF6)
    val Moonmist = Color(0xFFC7C2FF)

    val Accent = Color(0xFFC6F542)
    val LimeLight = Color(0xFFDFF57A)
    val LimeDark = Color(0xFFA8E63A)
    val OnLime = Color(0xFF22300A)

    val ClayTop = Color(0xFF332C6E)
    val ClayMid = Color(0xFF282257)
    val ClayBottom = Color(0xFF1F1A45)
    val SoftTop = Color(0xFF3B3478)
    val SoftMid = Color(0xFF2E2862)
    val SoftBottom = Color(0xFF241E4F)
    val InsetTop = Color(0xFF17133A)
    val InsetBottom = Color(0xFF120E30)

    val CardRadius = 24.dp
    val LargeRadius = 28.dp
}

enum class NoctoneClayVariant {
    CLAY,
    SOFT,
    INSET,
    LIME,
    INDIGO,
}

private data class ClayPaint(
    val body: List<Color>,
    val highlight: Color,
    val innerShadow: Color,
    val dropShadow: Color,
)

private fun clayPaint(
    variant: NoctoneClayVariant,
    dark: Boolean,
): ClayPaint =
    when (variant) {
        NoctoneClayVariant.INDIGO -> {
            ClayPaint(
                body = listOf(Color(0xFF37317A), NoctoneClay.Indigo, Color(0xFF17133A)),
                highlight = NoctoneClay.Moonmist.copy(alpha = 0.35f),
                innerShadow = Color.Black.copy(alpha = 0.55f),
                dropShadow = Color.Black.copy(alpha = 0.5f),
            )
        }

        NoctoneClayVariant.LIME -> {
            ClayPaint(
                body = listOf(NoctoneClay.LimeLight, NoctoneClay.Accent, NoctoneClay.LimeDark),
                highlight = Color.White.copy(alpha = 0.55f),
                innerShadow = Color(0xFF5A820A).copy(alpha = 0.45f),
                dropShadow = Color.Black.copy(alpha = 0.4f),
            )
        }

        NoctoneClayVariant.INSET -> {
            if (dark) {
                ClayPaint(
                    body = listOf(NoctoneClay.InsetTop, NoctoneClay.InsetBottom),
                    highlight = NoctoneClay.Moonmist.copy(alpha = 0.12f),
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

        NoctoneClayVariant.SOFT -> {
            if (dark) {
                ClayPaint(
                    body = listOf(NoctoneClay.SoftTop, NoctoneClay.SoftMid, NoctoneClay.SoftBottom),
                    highlight = NoctoneClay.Moonmist.copy(alpha = 0.18f),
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

        NoctoneClayVariant.CLAY -> {
            if (dark) {
                ClayPaint(
                    body = listOf(NoctoneClay.ClayTop, NoctoneClay.ClayMid, NoctoneClay.ClayBottom),
                    highlight = NoctoneClay.Moonmist.copy(alpha = 0.22f),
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
 * Applies the Noctone clay surface recipe: 145 degree body gradient,
 * top-left inset highlight, bottom-right inset shadow and a soft drop
 * shadow. [NoctoneClayVariant.INSET] swaps the inner edges so the surface
 * reads as pressed in instead of inflated.
 */
@Composable
fun Modifier.noctoneClay(
    shape: Shape,
    variant: NoctoneClayVariant = NoctoneClayVariant.CLAY,
    elevation: Dp = 8.dp,
): Modifier {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val paint = clayPaint(variant, dark)
    val inset = variant == NoctoneClayVariant.INSET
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
fun Modifier.noctoneClayBackground(): Modifier {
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
fun Modifier.noctoneClayBall(shape: Shape): Modifier {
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
 * Noctone clay palette over a generated scheme. Applied only on the
 * default seed path; artwork-driven Material You schemes keep their own
 * colours and only borrow the clay surface recipe.
 */
fun ColorScheme.noctoneClay(dark: Boolean): ColorScheme =
    if (dark) {
        copy(
            primary = NoctoneClay.Accent,
            onPrimary = NoctoneClay.OnLime,
            primaryContainer = NoctoneClay.Indigo,
            onPrimaryContainer = NoctoneClay.Moonmist,
            inversePrimary = Color(0xFF4A7A12),
            secondary = NoctoneClay.Violet,
            onSecondary = Color.White,
            secondaryContainer = Color(0xFF2E2A6B),
            onSecondaryContainer = Color(0xFFE3E0FF),
            tertiary = NoctoneClay.Moonmist,
            onTertiary = Color(0xFF23205E),
            tertiaryContainer = Color(0xFF3A3478),
            onTertiaryContainer = Color(0xFFF0EEFF),
            background = NoctoneClay.Midnight,
            onBackground = Color(0xFFF2F0FF),
            surface = Color(0xFF17133A),
            onSurface = Color(0xFFF2F0FF),
            surfaceVariant = NoctoneClay.ClayMid,
            onSurfaceVariant = Color(0xFFCFC9F5),
            surfaceTint = NoctoneClay.Violet,
            inverseSurface = Color(0xFFF2F0FF),
            inverseOnSurface = Color(0xFF17133A),
            outline = Color(0xFF5A5490),
            outlineVariant = Color(0xFF332E66),
            surfaceBright = NoctoneClay.SoftTop,
            surfaceDim = Color(0xFF0D0B2A),
            surfaceContainerLowest = Color(0xFF08071D),
            surfaceContainerLow = NoctoneClay.ClayBottom,
            surfaceContainer = NoctoneClay.ClayMid,
            surfaceContainerHigh = NoctoneClay.SoftTop,
            surfaceContainerHighest = NoctoneClay.ClayTop,
        )
    } else {
        copy(
            primary = Color(0xFF4B3FD1),
            onPrimary = Color.White,
            primaryContainer = Color(0xFFE3E0FF),
            onPrimaryContainer = NoctoneClay.Indigo,
            inversePrimary = NoctoneClay.Moonmist,
            secondary = Color(0xFF5C8A1E),
            onSecondary = Color.White,
            secondaryContainer = Color(0xFFEFF7D2),
            onSecondaryContainer = NoctoneClay.OnLime,
            tertiary = Color(0xFF6D5DF6),
            onTertiary = Color.White,
            tertiaryContainer = Color(0xFFE9E6FF),
            onTertiaryContainer = NoctoneClay.Indigo,
            background = Color(0xFFF5F3FF),
            onBackground = Color(0xFF17133A),
            surface = Color(0xFFFBFAFF),
            onSurface = Color(0xFF17133A),
            surfaceVariant = Color(0xFFE7E3FF),
            onSurfaceVariant = Color(0xFF45406E),
            surfaceTint = NoctoneClay.Violet,
            inverseSurface = Color(0xFF17133A),
            inverseOnSurface = Color(0xFFF2F0FF),
            outline = Color(0xFF8B86B8),
            outlineVariant = Color(0xFFD9D5F5),
            surfaceBright = Color.White,
            surfaceDim = Color(0xFFE7E3FF),
            surfaceContainerLowest = Color.White,
            surfaceContainerLow = Color(0xFFF3F1FF),
            surfaceContainer = Color(0xFFECE9FF),
            surfaceContainerHigh = Color(0xFFE3E0FF),
            surfaceContainerHighest = Color(0xFFD9D5FF),
        )
    }

/**
 * The Noctone mark: a lime crescent cradling a lime dot, with a short
 * sound wave running through the hollow. Drawn on a 108-unit grid so the
 * launcher icon and in-app tiles share one geometry.
 */
@Composable
fun NoctoneMark(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val scale = size.minDimension / 108f
        fun u(value: Float) = value * scale
        val crescent =
            Path().apply {
                fillType = PathFillType.EvenOdd
                addOval(Rect(u(20f), u(28f), u(72f), u(80f)))
                addOval(Rect(u(36f), u(20f), u(84f), u(68f)))
            }
        drawPath(crescent, color = NoctoneClay.Accent)
        drawCircle(color = NoctoneClay.Accent, radius = u(5f), center = Offset(u(76f), u(70f)))
        val wave =
            Path().apply {
                moveTo(u(50f), u(62f))
                cubicTo(u(56f), u(52f), u(60f), u(52f), u(64f), u(62f))
                cubicTo(u(68f), u(72f), u(72f), u(72f), u(76f), u(62f))
                cubicTo(u(79f), u(55f), u(82f), u(55f), u(85f), u(60f))
            }
        drawPath(
            wave,
            color = NoctoneClay.Moonmist,
            style = Stroke(width = u(3.5f), cap = StrokeCap.Round),
        )
    }
}

/**
 * Wordmark text with the final dot in lime. The dot belongs to the
 * wordmark and app_name only; folder and export names stay dotless.
 */
fun noctoneWordmarkText(appName: String): AnnotatedString =
    buildAnnotatedString {
        if (appName.endsWith(".")) {
            append(appName.dropLast(1))
            withStyle(SpanStyle(color = NoctoneClay.Accent)) { append(".") }
        } else {
            append(appName)
        }
    }
