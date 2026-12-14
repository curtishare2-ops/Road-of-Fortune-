package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import kotlin.math.sin
import kotlin.random.Random

private data class ConfettiPiece(
    val xFraction: Float,
    val startY: Float,
    val speed: Float,
    val sizeDp: Float,
    val color: Color,
    val driftPhase: Float,
    val spinSpeed: Float
)

@Composable
fun ConfettiOverlay(
    burstId: Int,
    modifier: Modifier = Modifier
) {
    if (burstId <= 0) return

    val progress = remember(burstId) { Animatable(0f) }
    val pieces = remember(burstId) {
        val palette = listOf(
            Color(0xFFEF4444),
            Color(0xFFFACC15),
            Color(0xFF10B981),
            Color(0xFF3B82F6),
            Color(0xFFA855F7),
            Color(0xFFF97316),
            Color(0xFFEC4899)
        )
        List(56) {
            ConfettiPiece(
                xFraction = Random.nextFloat(),
                startY = -Random.nextFloat() * 0.25f,
                speed = 0.85f + Random.nextFloat() * 0.7f,
                sizeDp = 6f + Random.nextFloat() * 8f,
                color = palette[it % palette.size],
                driftPhase = Random.nextFloat() * 6.28f,
                spinSpeed = 180f + Random.nextFloat() * 360f
            )
        }
    }

    LaunchedEffect(burstId) {
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 2200, easing = LinearEasing)
        )
    }

    val p = progress.value
    if (p >= 1f) return

    Canvas(modifier = modifier.fillMaxSize()) {
        val alpha = if (p > 0.75f) (1f - p) / 0.25f else 1f
        pieces.forEach { piece ->
            val y = (piece.startY + p * piece.speed * 1.25f) * size.height
            val x = piece.xFraction * size.width + sin(p * 12f + piece.driftPhase) * 28f
            val px = piece.sizeDp.dp.toPx()
            rotate(degrees = p * piece.spinSpeed, pivot = Offset(x, y)) {
                drawRect(
                    color = piece.color.copy(alpha = alpha),
                    topLeft = Offset(x - px / 2f, y - px / 3f),
                    size = Size(px, px * 0.62f)
                )
            }
        }
    }
}
