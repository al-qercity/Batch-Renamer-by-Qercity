package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AppTheme

/**
 * Handcrafted vector logo mark: two stacked rounded file cards,
 * front one vibrant yellow, bold black text cursor across it,
 * and a small crisp arrow indicating change. Zero text inside the mark.
 */
@Composable
fun BrandLogoMark(
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    contentDescription: String? = "Batch Renamer logo"
) {
    val palette = AppTheme.palette
    val backCardColor = if (palette.isDark) Color(0xFFF5F5F2) else Color(0xFF1A1A18)
    val backLineColor = if (palette.isDark) Color(0xFFAFAEA2) else Color(0xFF5D5D56)
    val frontCardColor = palette.yellow
    val strokeColor = Color(0xFF111110)

    Canvas(
        modifier = modifier
            .size(size)
            .then(
                if (contentDescription != null) {
                    Modifier.semantics { this.contentDescription = contentDescription }
                } else {
                    Modifier
                }
            )
    ) {
        val w = this.size.width
        val h = this.size.height
        val s = w / 108f

        // Back rounded file card
        drawRoundRect(
            color = backCardColor,
            topLeft = Offset(12f * s, 10f * s),
            size = Size(58f * s, 68f * s),
            cornerRadius = CornerRadius(11f * s, 11f * s)
        )

        // Subtle file detail strokes on the exposed top-left corner of back card
        drawLine(
            color = backLineColor,
            start = Offset(23f * s, 26f * s),
            end = Offset(49f * s, 26f * s),
            strokeWidth = 4.6f * s,
            cap = StrokeCap.Round
        )
        drawLine(
            color = backLineColor,
            start = Offset(23f * s, 38f * s),
            end = Offset(34f * s, 38f * s),
            strokeWidth = 4.6f * s,
            cap = StrokeCap.Round
        )

        // Soft shadow lip beneath front card
        drawRoundRect(
            color = Color(0x36000000),
            topLeft = Offset(34f * s, 28f * s),
            size = Size(60f * s, 69f * s),
            cornerRadius = CornerRadius(11f * s, 11f * s)
        )

        // Front rounded file card (yellow)
        drawRoundRect(
            color = frontCardColor,
            topLeft = Offset(36f * s, 27f * s),
            size = Size(60f * s, 69f * s),
            cornerRadius = CornerRadius(11f * s, 11f * s)
        )
        drawRoundRect(
            color = strokeColor,
            topLeft = Offset(36f * s, 27f * s),
            size = Size(60f * s, 69f * s),
            cornerRadius = CornerRadius(11f * s, 11f * s),
            style = Stroke(width = 3.2f * s)
        )

        // Bold black text cursor (I-beam) across the yellow card
        val cursorX = 56f * s
        drawLine(
            color = strokeColor,
            start = Offset(cursorX - 7f * s, 43f * s),
            end = Offset(cursorX + 7f * s, 43f * s),
            strokeWidth = 6f * s,
            cap = StrokeCap.Round
        )
        drawLine(
            color = strokeColor,
            start = Offset(cursorX, 43f * s),
            end = Offset(cursorX, 80f * s),
            strokeWidth = 6f * s,
            cap = StrokeCap.Round
        )
        drawLine(
            color = strokeColor,
            start = Offset(cursorX - 7f * s, 80f * s),
            end = Offset(cursorX + 7f * s, 80f * s),
            strokeWidth = 6f * s,
            cap = StrokeCap.Round
        )

        // Small bold arrow showing change
        val arrowY = 61.5f * s
        drawLine(
            color = strokeColor,
            start = Offset(69f * s, arrowY),
            end = Offset(84f * s, arrowY),
            strokeWidth = 5.4f * s,
            cap = StrokeCap.Round
        )
        val head = Path().apply {
            moveTo(77f * s, arrowY - 7.5f * s)
            lineTo(85f * s, arrowY)
            lineTo(77f * s, arrowY + 7.5f * s)
        }
        drawPath(
            path = head,
            color = strokeColor,
            style = Stroke(width = 5.2f * s, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

/**
 * Hand-drawn stacked card empty state illustration for the Rename, History, and Search views.
 */
@Composable
fun StackedFilesIllustration(
    modifier: Modifier = Modifier,
    size: Dp = 116.dp,
    variant: IllustrationVariant = IllustrationVariant.Files
) {
    val palette = AppTheme.palette
    val backFill = palette.surface
    val midFill = palette.surfaceInset
    val yellowFill = palette.yellow
    val ink = palette.ink
    val onYellow = palette.onYellow

    Canvas(modifier = modifier.size(size)) {
        val s = this.size.width / 120f

        // Soft ambient circular disk behind cards
        drawCircle(
            color = if (palette.isDark) Color(0xFF1F1F1B) else Color(0xFFEBEBE3),
            radius = 50f * s,
            center = Offset(60f * s, 60f * s)
        )

        when (variant) {
            IllustrationVariant.Files -> {
                // Back card
                drawRoundRect(
                    color = midFill,
                    topLeft = Offset(20f * s, 26f * s),
                    size = Size(50f * s, 58f * s),
                    cornerRadius = CornerRadius(10f * s, 10f * s)
                )
                drawRoundRect(
                    color = ink.copy(alpha = 0.14f),
                    topLeft = Offset(20f * s, 26f * s),
                    size = Size(50f * s, 58f * s),
                    cornerRadius = CornerRadius(10f * s, 10f * s),
                    style = Stroke(width = 1.6f * s)
                )
                // Middle card
                drawRoundRect(
                    color = backFill,
                    topLeft = Offset(34f * s, 32f * s),
                    size = Size(50f * s, 58f * s),
                    cornerRadius = CornerRadius(10f * s, 10f * s)
                )
                drawRoundRect(
                    color = ink.copy(alpha = 0.22f),
                    topLeft = Offset(34f * s, 32f * s),
                    size = Size(50f * s, 58f * s),
                    cornerRadius = CornerRadius(10f * s, 10f * s),
                    style = Stroke(width = 1.8f * s)
                )
                // Front yellow card
                drawRoundRect(
                    color = yellowFill,
                    topLeft = Offset(50f * s, 38f * s),
                    size = Size(50f * s, 58f * s),
                    cornerRadius = CornerRadius(10f * s, 10f * s)
                )
                drawRoundRect(
                    color = onYellow,
                    topLeft = Offset(50f * s, 38f * s),
                    size = Size(50f * s, 58f * s),
                    cornerRadius = CornerRadius(10f * s, 10f * s),
                    style = Stroke(width = 2.4f * s)
                )
                // Cursor + arrow glyph
                drawLine(
                    color = onYellow,
                    start = Offset(66f * s, 52f * s),
                    end = Offset(66f * s, 82f * s),
                    strokeWidth = 4.2f * s,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = onYellow,
                    start = Offset(61f * s, 52f * s),
                    end = Offset(71f * s, 52f * s),
                    strokeWidth = 4f * s,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = onYellow,
                    start = Offset(61f * s, 82f * s),
                    end = Offset(71f * s, 82f * s),
                    strokeWidth = 4f * s,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = onYellow,
                    start = Offset(76f * s, 67f * s),
                    end = Offset(89f * s, 67f * s),
                    strokeWidth = 3.8f * s,
                    cap = StrokeCap.Round
                )
                val arrow = Path().apply {
                    moveTo(83f * s, 61f * s)
                    lineTo(89.5f * s, 67f * s)
                    lineTo(83f * s, 73f * s)
                }
                drawPath(
                    arrow,
                    onYellow,
                    style = Stroke(width = 3.8f * s, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }

            IllustrationVariant.History -> {
                // Timeline card
                drawRoundRect(
                    color = backFill,
                    topLeft = Offset(22f * s, 28f * s),
                    size = Size(76f * s, 66f * s),
                    cornerRadius = CornerRadius(12f * s, 12f * s)
                )
                drawRoundRect(
                    color = ink.copy(alpha = 0.2f),
                    topLeft = Offset(22f * s, 28f * s),
                    size = Size(76f * s, 66f * s),
                    cornerRadius = CornerRadius(12f * s, 12f * s),
                    style = Stroke(width = 2f * s)
                )
                // Yellow badge circle at corner
                drawCircle(
                    color = yellowFill,
                    radius = 18f * s,
                    center = Offset(86f * s, 38f * s)
                )
                drawCircle(
                    color = onYellow,
                    radius = 18f * s,
                    center = Offset(86f * s, 38f * s),
                    style = Stroke(width = 2.4f * s)
                )
                // Undo arc inside badge
                val arc = Path().apply {
                    moveTo(92f * s, 39f * s)
                    cubicTo(92f * s, 32f * s, 82f * s, 32f * s, 80f * s, 38f * s)
                }
                drawPath(
                    arc,
                    onYellow,
                    style = Stroke(width = 3.2f * s, cap = StrokeCap.Round)
                )
                drawLine(
                    color = onYellow,
                    start = Offset(78f * s, 34f * s),
                    end = Offset(80f * s, 39f * s),
                    strokeWidth = 3f * s,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = onYellow,
                    start = Offset(85f * s, 39f * s),
                    end = Offset(80f * s, 39f * s),
                    strokeWidth = 3f * s,
                    cap = StrokeCap.Round
                )
                // Row lines
                drawLine(ink.copy(0.28f), Offset(34f * s, 50f * s), Offset(64f * s, 50f * s), 4f * s, cap = StrokeCap.Round)
                drawLine(ink.copy(0.2f), Offset(34f * s, 64f * s), Offset(82f * s, 64f * s), 4f * s, cap = StrokeCap.Round)
                drawLine(ink.copy(0.2f), Offset(34f * s, 78f * s), Offset(72f * s, 78f * s), 4f * s, cap = StrokeCap.Round)
            }

            IllustrationVariant.Search -> {
                drawRoundRect(
                    color = backFill,
                    topLeft = Offset(24f * s, 30f * s),
                    size = Size(54f * s, 62f * s),
                    cornerRadius = CornerRadius(10f * s, 10f * s)
                )
                drawCircle(
                    color = yellowFill,
                    radius = 20f * s,
                    center = Offset(70f * s, 58f * s)
                )
                drawCircle(
                    color = onYellow,
                    radius = 20f * s,
                    center = Offset(70f * s, 58f * s),
                    style = Stroke(width = 3.2f * s)
                )
                drawLine(
                    color = onYellow,
                    start = Offset(84f * s, 72f * s),
                    end = Offset(98f * s, 86f * s),
                    strokeWidth = 6f * s,
                    cap = StrokeCap.Round
                )
            }
        }
    }
}

enum class IllustrationVariant {
    Files,
    History,
    Search
}
