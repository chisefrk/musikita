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
    // Night palette: deep navy carries the surfaces, lime is the signature accent only.
    val Midnight = Color(0xFF0B1026)
    val Moonlight = Color(0xFFA8D8FF)
    val MintHush = Color(0xFFB8F1D4)
    val LavenderDusk = Color(0xFFCDB4F0)
    val Starlight = Color(0xFFFFF3D6)

    val Accent = Color(0xFFC6F542)
    val LimeLight = Color(0xFFDFF57A)
    val LimeDark = Color(0xFFA8E63A)
    val OnLime = Color(0xFF22300A)

    val ClayTop = Color(0xFF1E2A52)
    val ClayMid = Color(0xFF182242)
    val ClayBottom = Color(0xFF121A38)
    val SoftTop = Color(0xFF26335E)
    val SoftMid = Color(0xFF1D2850)
    val SoftBottom = Color(0xFF16203F)
    val InsetTop = Color(0xFF0E1531)
    val InsetBottom = Color(0xFF0A0F28)

    val CardRadius = 24.dp
    val LargeRadius = 28.dp
}

enum class NoctoneClayVariant {
    CLAY,
    SOFT,
    INSET,
    LIME,
    MIDNIGHT,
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
        NoctoneClayVariant.MIDNIGHT -> {
            ClayPaint(
                body = listOf(Color(0xFF1B2650), NoctoneClay.Midnight, Color(0xFF070B1C)),
                highlight = NoctoneClay.Moonlight.copy(alpha = 0.28f),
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
                    highlight = NoctoneClay.Moonlight.copy(alpha = 0.12f),
                    innerShadow = Color.Black.copy(alpha = 0.65f),
                    dropShadow = Color.Black.copy(alpha = 0.3f),
                )
            } else {
                ClayPaint(
                    body = listOf(Color(0xFFE3EAF8), Color(0xFFD8E2F4)),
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
                    highlight = NoctoneClay.Moonlight.copy(alpha = 0.18f),
                    innerShadow = Color.Black.copy(alpha = 0.5f),
                    dropShadow = Color.Black.copy(alpha = 0.42f),
                )
            } else {
                ClayPaint(
                    body = listOf(Color(0xFFFBFCFF), Color(0xFFF0F4FF), Color(0xFFE3EBFB)),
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
                    highlight = NoctoneClay.Moonlight.copy(alpha = 0.22f),
                    innerShadow = Color.Black.copy(alpha = 0.55f),
                    dropShadow = Color.Black.copy(alpha = 0.5f),
                )
            } else {
                ClayPaint(
                    body = listOf(Color.White, Color(0xFFF4F7FF), Color(0xFFE6EDFA)),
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
            primaryContainer = Color(0xFF1B2650),
            onPrimaryContainer = NoctoneClay.Starlight,
            inversePrimary = Color(0xFF4A7A12),
            secondary = NoctoneClay.Moonlight,
            onSecondary = Color(0xFF0B1026),
            secondaryContainer = Color(0xFF1E2A52),
            onSecondaryContainer = NoctoneClay.Moonlight,
            tertiary = NoctoneClay.LavenderDusk,
            onTertiary = Color(0xFF241640),
            tertiaryContainer = Color(0xFF2A2350),
            onTertiaryContainer = Color(0xFFF1E9FF),
            background = NoctoneClay.Midnight,
            onBackground = NoctoneClay.Starlight,
            surface = Color(0xFF101736),
            onSurface = NoctoneClay.Starlight,
            surfaceVariant = NoctoneClay.ClayMid,
            onSurfaceVariant = Color(0xFFC9C4E8),
            surfaceTint = NoctoneClay.Moonlight,
            inverseSurface = NoctoneClay.Starlight,
            inverseOnSurface = Color(0xFF101736),
            outline = Color(0xFF4A5588),
            outlineVariant = Color(0xFF26305A),
            surfaceBright = NoctoneClay.SoftTop,
            surfaceDim = Color(0xFF0A0F28),
            surfaceContainerLowest = Color(0xFF060A1E),
            surfaceContainerLow = NoctoneClay.ClayBottom,
            surfaceContainer = NoctoneClay.ClayMid,
            surfaceContainerHigh = NoctoneClay.SoftTop,
            surfaceContainerHighest = NoctoneClay.ClayTop,
        )
    } else {
        copy(
            primary = Color(0xFF2F5AA8),
            onPrimary = Color.White,
            primaryContainer = Color(0xFFDCEBFF),
            onPrimaryContainer = Color(0xFF0B1026),
            inversePrimary = NoctoneClay.Moonlight,
            secondary = Color(0xFF1F7A4D),
            onSecondary = Color.White,
            secondaryContainer = NoctoneClay.MintHush,
            onSecondaryContainer = Color(0xFF0B2A1A),
            tertiary = Color(0xFF6A4FB0),
            onTertiary = Color.White,
            tertiaryContainer = Color(0xFFF0E7FF),
            onTertiaryContainer = Color(0xFF241640),
            background = Color(0xFFF4F7FF),
            onBackground = Color(0xFF0B1026),
            surface = Color(0xFFFBFCFF),
            onSurface = Color(0xFF0B1026),
            surfaceVariant = Color(0xFFE3EAF8),
            onSurfaceVariant = Color(0xFF3D4A6E),
            surfaceTint = NoctoneClay.Moonlight,
            inverseSurface = Color(0xFF0B1026),
            inverseOnSurface = NoctoneClay.Starlight,
            outline = Color(0xFF7E8DB8),
            outlineVariant = Color(0xFFD3DDF2),
            surfaceBright = Color.White,
            surfaceDim = Color(0xFFE3EAF8),
            surfaceContainerLowest = Color.White,
            surfaceContainerLow = Color(0xFFF0F4FF),
            surfaceContainer = Color(0xFFE9EFFF),
            surfaceContainerHigh = Color(0xFFDFE9FF),
            surfaceContainerHighest = Color(0xFFD3E0FA),
        )
    }

/**
 * The Noctone mark, flat: a Moonlight crescent with a Mint Hush ribbon
 * circling it and flowing into a wave that ends in a Starlight sparkle.
 * Drawn on a 108-unit grid so the launcher icon and in-app tiles share
 * one geometry.
 */
@Composable
fun NoctoneMark(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val scale = size.minDimension / 108f
        fun u(value: Float) = value * scale
        // Ribbon segment passing behind the crescent.
        val backRibbon =
            Path().apply {
                moveTo(u(26f), u(44f))
                cubicTo(u(38f), u(34f), u(52f), u(36f), u(59f), u(46f))
            }
        drawPath(backRibbon, color = NoctoneClay.MintHush, style = Stroke(width = u(7f), cap = StrokeCap.Round))
        val crescent =
            Path().apply {
                fillType = PathFillType.EvenOdd
                addOval(Rect(u(16f), u(28f), u(72f), u(84f)))
                addOval(Rect(u(35f), u(23f), u(81f), u(69f)))
            }
        drawPath(crescent, color = NoctoneClay.Moonlight)
        // Ribbon crossing the front of the crescent, then the wave.
        val ribbon =
            Path().apply {
                moveTo(u(15f), u(58f))
                cubicTo(u(28f), u(70f), u(44f), u(74f), u(54f), u(66f))
                cubicTo(u(58f), u(54f), u(62f), u(48f), u(66f), u(56f))
                cubicTo(u(70f), u(66f), u(74f), u(66f), u(78f), u(57f))
                cubicTo(u(81f), u(51f), u(84f), u(51f), u(87f), u(55f))
                lineTo(u(91f), u(56f))
                lineTo(u(87f), u(60f))
                cubicTo(u(83f), u(64f), u(79f), u(63f), u(76f), u(58f))
                cubicTo(u(72f), u(70f), u(66f), u(72f), u(61f), u(63f))
                cubicTo(u(57f), u(56f), u(53f), u(56f), u(49f), u(66f))
                cubicTo(u(40f), u(78f), u(24f), u(74f), u(15f), u(66f))
                close()
            }
        drawPath(ribbon, color = NoctoneClay.MintHush)
        // Starlight sparkle at the ribbon's end.
        val star =
            Path().apply {
                moveTo(u(93f), u(49f))
                lineTo(u(94.6f), u(54.4f))
                lineTo(u(100f), u(56f))
                lineTo(u(94.6f), u(57.6f))
                lineTo(u(93f), u(63f))
                lineTo(u(91.4f), u(57.6f))
                lineTo(u(86f), u(56f))
                lineTo(u(91.4f), u(54.4f))
                close()
            }
        drawPath(star, color = NoctoneClay.Starlight)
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
