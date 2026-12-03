package com.example.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Original geometric vector brand emblem for VIDYORA AI:
 * A luminous open study tome fused with an AI four-point neural spark.
 */
@Composable
fun VidyoraVectorLogo(
    size: Dp = 44.dp,
    darkSurface: Boolean = false
) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        val bgBrush = if (darkSurface) {
            Brush.linearGradient(listOf(Color(0xFF1E2942), Color(0xFF0F1626)))
        } else {
            Brush.linearGradient(listOf(RoyalIndigo, ElectricViolet))
        }
        drawRoundRect(
            brush = bgBrush,
            cornerRadius = CornerRadius(w * 0.28f, w * 0.28f),
            size = Size(w, h)
        )

        // Open book wings
        val bookStroke = Stroke(width = w * 0.065f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val leftPage = Path().apply {
            moveTo(w * 0.50f, h * 0.72f)
            lineTo(w * 0.22f, h * 0.65f)
            lineTo(w * 0.22f, h * 0.34f)
            lineTo(w * 0.50f, h * 0.42f)
            close()
        }
        val rightPage = Path().apply {
            moveTo(w * 0.50f, h * 0.72f)
            lineTo(w * 0.78f, h * 0.65f)
            lineTo(w * 0.78f, h * 0.34f)
            lineTo(w * 0.50f, h * 0.42f)
            close()
        }
        drawPath(leftPage, color = Color.White.copy(alpha = 0.20f))
        drawPath(rightPage, color = Color.White.copy(alpha = 0.28f))
        drawPath(leftPage, color = Color.White, style = bookStroke)
        drawPath(rightPage, color = Color.White, style = bookStroke)

        // Neural AI star spark at center-top
        val cx = w * 0.50f
        val cy = h * 0.38f
        val rOuter = w * 0.17f
        val rInner = w * 0.055f
        val star = Path().apply {
            moveTo(cx, cy - rOuter)
            lineTo(cx + rInner, cy - rInner)
            lineTo(cx + rOuter, cy)
            lineTo(cx + rInner, cy + rInner)
            lineTo(cx, cy + rOuter)
            lineTo(cx - rInner, cy + rInner)
            lineTo(cx - rOuter, cy)
            lineTo(cx - rInner, cy - rInner)
            close()
        }
        val sparkColor = if (darkSurface) LuxuryEmerald else Color(0xFF6EE7B7)
        drawPath(star, color = sparkColor)
        drawCircle(color = Color.White, radius = w * 0.035f, center = Offset(cx, cy))
    }
}

val VidyoraCardShape = RoundedCornerShape(20.dp)
val VidyoraChipShape = RoundedCornerShape(14.dp)

@Composable
fun learnCardColors() = CardDefaults.cardColors(
    containerColor = MaterialTheme.colorScheme.surface,
    contentColor = MaterialTheme.colorScheme.onSurface
)

@Composable
fun learnCardBorder() = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))

@Composable
fun glassCardColors() = CardDefaults.cardColors(
    containerColor = ObsidianCard.copy(alpha = 0.88f),
    contentColor = LuxuryTextPrimary
)

@Composable
fun glassCardBorder(accent: Color = GlassStroke) = BorderStroke(1.dp, accent.copy(alpha = 0.55f))
