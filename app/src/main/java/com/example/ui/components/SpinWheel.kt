package com.example.ui.components

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.audio.SoundEffects
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.random.Random

private val brightWheelColors = listOf(
    Color(0xFFF43F5E), // 1 Coral Red
    Color(0xFFFB923C), // 2 Tangerine
    Color(0xFFFACC15), // 3 Sunny Yellow
    Color(0xFF22C55E), // 4 Bright Emerald
    Color(0xFF14B8A6), // 5 Turquoise
    Color(0xFF0EA5E9), // 6 Sky Blue
    Color(0xFF6366F1), // 7 Indigo
    Color(0xFFA855F7), // 8 Vivid Purple
    Color(0xFFEC4899), // 9 Hot Pink
    Color(0xFF06B6D4)  // 10 Aqua
)

@Composable
fun SpinWheel(
    enabled: Boolean,
    isSpinning: Boolean,
    onSpinStarted: () -> Unit,
    onSpinResult: (Int) -> Unit,
    modifier: Modifier = Modifier,
    wheelSize: Dp = 220.dp,
    ctaLabel: String = "SPIN",
    turboMode: Boolean = false
) {
    val context = LocalContext.current
    val rotation = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    var lastWedgeTick by remember { mutableIntStateOf(-1) }

    val fredokaTypeface = remember(context) {
        ResourcesCompat.getFont(context, R.font.fredoka)
            ?: Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }

    val numberPaint = remember(fredokaTypeface) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.rgb(15, 23, 42)
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(fredokaTypeface, Typeface.BOLD)
            isSubpixelText = true
        }
    }

    fun triggerSpin() {
        if (!enabled || isSpinning) return
        onSpinStarted()
        val winningNumber = Random.nextInt(1, 11)
        val sliceAngle = 36f
        val wedgeIndex = winningNumber - 1
        val targetAngleMod = ((360f - wedgeIndex * sliceAngle) % 360f + 360f) % 360f
        val jitter = Random.nextFloat() * 14f - 7f
        val currentMod = ((rotation.value % 360f) + 360f) % 360f
        val deltaMod = ((targetAngleMod - currentMod) % 360f + 360f) % 360f
        val spinLaps = if (turboMode) 3 else 5
        val targetRotation = rotation.value + spinLaps * 360f + deltaMod + jitter

        scope.launch {
            rotation.animateTo(
                targetValue = targetRotation,
                animationSpec = tween(
                    durationMillis = if (turboMode) 650 else 2100,
                    easing = CubicBezierEasing(0.10f, 0.88f, 0.20f, 1.0f)
                )
            ) {
                val currentTick = floor((value + 18f) / 36f).toInt()
                if (currentTick != lastWedgeTick) {
                    lastWedgeTick = currentTick
                    SoundEffects.playWheelTick()
                }
            }
            onSpinResult(winningNumber)
        }
    }

    val wheelScale by animateFloatAsState(
        targetValue = if (isSpinning) 1.06f else 1.0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "wheelSpinScale"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(wheelSize)
                .graphicsLayer {
                    scaleX = wheelScale
                    scaleY = wheelScale
                }
                .testTag("spin_wheel_button")
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val baseRadius = minOf(cx, cy) * 0.94f
                val rainbowRadius = baseRadius * 0.84f
                val whiteRingOuter = baseRadius * 0.77f
                val innerHub = baseRadius * 0.43f

                // Soft Elevation Drop Shadow
                drawCircle(
                    color = Color(0x300F172A),
                    radius = baseRadius,
                    center = Offset(cx, cy + baseRadius * 0.055f)
                )

                // Bright Glossy Crimson-Red Sculpted Bezel (matching Game of Life 2 spinner icon!)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFF87171), Color(0xFFEF4444), Color(0xFFDC2626)),
                        center = Offset(cx - baseRadius * 0.22f, cy - baseRadius * 0.22f),
                        radius = baseRadius * 1.25f
                    ),
                    radius = baseRadius,
                    center = Offset(cx, cy)
                )
                drawCircle(
                    color = Color.White,
                    radius = baseRadius * 0.985f,
                    center = Offset(cx, cy),
                    style = Stroke(width = baseRadius * 0.045f)
                )

                // Clean Crisp White Backing Ring under Wedges
                drawCircle(
                    color = Color.White,
                    radius = rainbowRadius + baseRadius * 0.03f,
                    center = Offset(cx, cy)
                )

                // Spinning Vivid Rainbow Wedges + Crisp White Number Ring
                rotate(degrees = rotation.value, pivot = Offset(cx, cy)) {
                    val sliceAngle = 36f
                    for (i in 0 until 10) {
                        val startAngle = -90f - sliceAngle / 2f + i * sliceAngle
                        drawArc(
                            color = brightWheelColors[i],
                            startAngle = startAngle,
                            sweepAngle = sliceAngle,
                            useCenter = true,
                            topLeft = Offset(cx - rainbowRadius, cy - rainbowRadius),
                            size = Size(rainbowRadius * 2f, rainbowRadius * 2f)
                        )
                        drawArc(
                            color = Color.White,
                            startAngle = startAngle,
                            sweepAngle = sliceAngle,
                            useCenter = true,
                            topLeft = Offset(cx - rainbowRadius, cy - rainbowRadius),
                            size = Size(rainbowRadius * 2f, rainbowRadius * 2f),
                            style = Stroke(width = baseRadius * 0.024f, join = StrokeJoin.Round)
                        )

                        // Bright White Number Ring Band
                        val numBandRadius = whiteRingOuter * 0.80f
                        drawArc(
                            color = Color.White.copy(alpha = 0.96f),
                            startAngle = startAngle + 1.4f,
                            sweepAngle = sliceAngle - 2.8f,
                            useCenter = false,
                            topLeft = Offset(cx - numBandRadius, cy - numBandRadius),
                            size = Size(numBandRadius * 2f, numBandRadius * 2f),
                            style = Stroke(width = (whiteRingOuter - innerHub) * 0.72f)
                        )

                        // Rounded Fredoka Number
                        val midRad = Math.toRadians((startAngle + sliceAngle / 2f).toDouble())
                        val tx = cx + (numBandRadius * cos(midRad)).toFloat()
                        val ty = cy + (numBandRadius * sin(midRad)).toFloat()
                        numberPaint.textSize = rainbowRadius * 0.24f
                        drawContext.canvas.nativeCanvas.drawText(
                            "${i + 1}",
                            tx,
                            ty + numberPaint.textSize * 0.35f,
                            numberPaint
                        )

                        // Glossy Gold Rim Peg
                        val pegRad = Math.toRadians(startAngle.toDouble())
                        val pegR = baseRadius * 0.885f
                        drawCircle(
                            color = Color(0xFFFEF08A),
                            radius = baseRadius * 0.036f,
                            center = Offset(
                                cx + (pegR * cos(pegRad)).toFloat(),
                                cy + (pegR * sin(pegRad)).toFloat()
                            )
                        )
                    }

                    // Crisp Inner Glossy Disc
                    drawCircle(
                        color = Color(0xFFF8FAFC),
                        radius = innerHub,
                        center = Offset(cx, cy)
                    )
                    for (slot in 0 until 10) {
                        val angleRad = Math.toRadians((slot * 36f).toDouble())
                        drawLine(
                            color = Color(0xFFCBD5E1),
                            start = Offset(
                                cx + (innerHub * 0.56f * cos(angleRad)).toFloat(),
                                cy + (innerHub * 0.56f * sin(angleRad)).toFloat()
                            ),
                            end = Offset(
                                cx + (innerHub * 0.88f * cos(angleRad)).toFloat(),
                                cy + (innerHub * 0.88f * sin(angleRad)).toFloat()
                            ),
                            strokeWidth = baseRadius * 0.02f
                        )
                    }
                }

                // Bright Cobalt-Blue & White Top Pointer Clapper
                val pointerPath = Path().apply {
                    moveTo(cx - baseRadius * 0.13f, cy - baseRadius * 1.04f)
                    lineTo(cx + baseRadius * 0.13f, cy - baseRadius * 1.04f)
                    lineTo(cx, cy - rainbowRadius * 0.80f)
                    close()
                }
                drawPath(pointerPath, Color(0xFF2563EB))
                drawPath(pointerPath, Color.White, style = Stroke(width = baseRadius * 0.030f, join = StrokeJoin.Round))
            }

            // Modern Glossy White Center Button
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(wheelSize * 0.35f)
                    .shadow(8.dp, CircleShape)
                    .clip(CircleShape)
                    .background(
                        brush = Brush.verticalGradient(
                            colors = if (enabled && !isSpinning) {
                                listOf(Color.White, Color(0xFFEFF6FF))
                            } else {
                                listOf(Color(0xFFF1F5F9), Color(0xFFE2E8F0))
                            }
                        )
                    )
                    .border(
                        width = 2.5.dp,
                        color = if (enabled && !isSpinning) Color(0xFF2563EB) else Color(0xFFCBD5E1),
                        shape = CircleShape
                    )
                    .clickable(
                        enabled = enabled && !isSpinning,
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { triggerSpin() }
                    )
            ) {
                Text(
                    text = if (isSpinning) "..." else ctaLabel,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.sp
                    ),
                    color = if (enabled && !isSpinning) Color(0xFF059669) else Color(0xFF64748B)
                )
            }
        }
    }
}
