package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.SoundEffects
import com.example.game.GameEngine
import com.example.model.CutsceneCategory
import com.example.model.EventCutsceneData
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun EventCutsceneOverlay(
    cutscene: EventCutsceneData,
    turboMode: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val totalDurationSec = if (turboMode) 0.78f else 1.85f
    var elapsedSec by remember(cutscene.id) { mutableFloatStateOf(0f) }
    val density = LocalDensity.current

    LaunchedEffect(cutscene.id, turboMode) {
        SoundEffects.playCardFlipWhoosh()
        var soundPlayed = false
        var lastNanos = 0L
        while (elapsedSec < totalDurationSec) {
            withFrameNanos { now ->
                val dt = if (lastNanos == 0L) 0.016f else ((now - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                lastNanos = now
                elapsedSec += dt
            }
            val revealPoint = totalDurationSec * 0.28f
            if (!soundPlayed && elapsedSec >= revealPoint) {
                soundPlayed = true
                when (cutscene.category) {
                    CutsceneCategory.PAYDAY_GOLD,
                    CutsceneCategory.LIFE_WINDFALL -> SoundEffects.playPaydayChime()
                    CutsceneCategory.MARRIAGE,
                    CutsceneCategory.FAMILY_KID,
                    CutsceneCategory.FAMILY_PET,
                    CutsceneCategory.NIGHT_SCHOOL -> SoundEffects.playMilestoneFanfare()
                    CutsceneCategory.STOCK_MARKET -> SoundEffects.playEventPop(cutscene.cashDelta >= 0)
                    CutsceneCategory.TAX_OR_LOAN,
                    CutsceneCategory.CAR_REPAIR,
                    CutsceneCategory.LIFE_BILL -> SoundEffects.playAlertBuzzer()
                }
            }
        }
        onDismiss()
    }

    val p = (elapsedSec / totalDurationSec).coerceIn(0f, 1f)
    // Draw from bottom deck (0..0.28), flip 0 -> 180 deg (0.12..0.44), vignette plays (0.35..1.0)
    val drawPhase = (p / 0.28f).coerceIn(0f, 1f)
    val smoothDraw = 1f - (1f - drawPhase) * (1f - drawPhase) * (1f - drawPhase)
    val flipPhase = ((p - 0.12f) / 0.30f).coerceIn(0f, 1f)
    val flipEase = 0.5f - 0.5f * cos(flipPhase * PI.toFloat())
    val flipDeg = flipEase * 180f
    val sceneProgress = ((p - 0.34f) / 0.66f).coerceIn(0f, 1f)
    val sheenProgress = ((p - 0.32f) / 0.34f).coerceIn(0f, 1f)

    val (accentColor, headerLabel) = when (cutscene.category) {
        CutsceneCategory.PAYDAY_GOLD -> Color(0xFF16A34A) to "PAYDAY BONUS!"
        CutsceneCategory.LIFE_WINDFALL -> Color(0xFF10B981) to "LUCKY BREAK!"
        CutsceneCategory.TAX_OR_LOAN -> Color(0xFFDC2626) to "TAXES & BILLS"
        CutsceneCategory.CAR_REPAIR -> Color(0xFFEA580C) to "PIT STOP REPAIR"
        CutsceneCategory.LIFE_BILL -> Color(0xFFD97706) to "UNEXPECTED COST"
        CutsceneCategory.MARRIAGE -> Color(0xFFEC4899) to "WEDDING BELLS!"
        CutsceneCategory.FAMILY_KID -> Color(0xFFEC4899) to "FAMILY MILESTONE!"
        CutsceneCategory.FAMILY_PET -> Color(0xFFF59E0B) to "FURRY FRIEND!"
        CutsceneCategory.STOCK_MARKET -> Color(0xFF4F46E5) to "MARKET REPORT"
        CutsceneCategory.NIGHT_SCHOOL -> Color(0xFF0891B2) to "GRADUATION BOOST!"
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xA60F172A))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                if (p > 0.35f) onDismiss()
            }
            .testTag("event_cutscene_overlay")
    ) {
        val hPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)
        val deckTravelY = (1f - smoothDraw) * (hPx * 0.34f)
        val cardScale = 0.42f + 0.58f * smoothDraw

        // Bottom-center Styled 3D Card Deck Stack
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(bottom = 18.dp)
                .alpha((1f - (p - 0.6f).coerceAtLeast(0f) * 1.4f).coerceIn(0.35f, 1f))
        ) {
            // Deck depth layers
            for (layer in 3 downTo 1) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (layer % 2 == 0) Color(0xFF1E3A8A) else Color(0xFFE2E8F0),
                    border = BorderStroke(1.5.dp, Color.White),
                    modifier = Modifier
                        .offset(y = (layer * 3).dp, x = (layer * 1.5f).dp)
                        .size(width = 112.dp, height = 66.dp)
                ) {}
            }
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color(0xFF1D4ED8),
                border = BorderStroke(2.dp, Color.White),
                shadowElevation = 8.dp,
                modifier = Modifier.size(width = 112.dp, height = 66.dp)
            ) {
                Column(
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxSize()
                ) {
                    ColorfulTileLogo(tileSize = 18.dp)
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = "EVENT DECK",
                        color = Color(0xFFFDE047),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }

        // Drawn & Flipping 3D Card in Center
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .align(Alignment.Center)
                .offset { IntOffset(0, deckTravelY.roundToInt()) }
                .graphicsLayer {
                    scaleX = cardScale
                    scaleY = cardScale
                    cameraDistance = 14f * density.density
                }
                .padding(horizontal = 24.dp)
        ) {
            if (flipDeg <= 90f) {
                // Card Back Face (0 -> 90 deg)
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = Color(0xFF1D4ED8),
                    border = BorderStroke(4.dp, Color.White),
                    shadowElevation = 18.dp,
                    modifier = Modifier
                        .size(width = 300.dp, height = 340.dp)
                        .graphicsLayer {
                            rotationY = flipDeg
                            cameraDistance = 14f * density.density
                        }
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(Color(0xFF1E3A8A), Color(0xFF2563EB), Color(0xFF0EA5E9))
                                )
                            )
                            .padding(18.dp)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .fillMaxSize()
                                .border(2.5.dp, Color(0xFFFDE047), RoundedCornerShape(20.dp))
                                .padding(16.dp)
                        ) {
                            ColorfulTileLogo(tileSize = 36.dp)
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = "ROAD OF FORTUNE",
                                color = Color.White,
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "DRAWING CARD...",
                                color = Color(0xFFBAE6FD),
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            } else {
                // Card Front Face (90 -> 180 deg, mapped from -90 -> 0 deg so text is crisp and unmirrored)
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = Color(0xF2FFFFFF),
                    border = BorderStroke(3.5.dp, Color.White),
                    shadowElevation = 22.dp,
                    modifier = Modifier
                        .size(width = 310.dp, height = 360.dp)
                        .graphicsLayer {
                            rotationY = flipDeg - 180f
                            cameraDistance = 14f * density.density
                        }
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(8.dp)
                                .clip(RoundedCornerShape(22.dp))
                                .border(3.dp, accentColor, RoundedCornerShape(22.dp))
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(Color(0xFAFFFFFF), Color(0xEEF4F8FF))
                                    )
                                )
                                .padding(14.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = accentColor,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = headerLabel,
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(vertical = 5.dp)
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            // Tailored 1.5-second Animated Vignette Canvas
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(148.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(accentColor.copy(alpha = 0.08f))
                                    .border(1.5.dp, accentColor.copy(alpha = 0.25f), RoundedCornerShape(16.dp))
                            ) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    drawEventVignette(
                                        category = cutscene.category,
                                        progress = sceneProgress
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Text(
                                text = cutscene.title,
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = Color(0xFF0F172A),
                                textAlign = TextAlign.Center,
                                maxLines = 2
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = cutscene.subtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFF475569),
                                textAlign = TextAlign.Center,
                                maxLines = 2
                            )
                            Spacer(modifier = Modifier.weight(1f))

                            if (cutscene.cashDelta != 0) {
                                val positive = cutscene.cashDelta > 0
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (positive) Color(0xFFDCFCE7) else Color(0xFFFEE2E2),
                                    border = BorderStroke(
                                        1.5.dp,
                                        if (positive) Color(0xFF16A34A) else Color(0xFFDC2626)
                                    )
                                ) {
                                    Text(
                                        text = if (positive) {
                                            "+${GameEngine.formatMoney(cutscene.cashDelta)}"
                                        } else {
                                            GameEngine.formatMoney(cutscene.cashDelta)
                                        },
                                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                        color = if (positive) Color(0xFF15803D) else Color(0xFFB91C1C),
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }

                        // Specular light sheen sweeping diagonally across revealed card face
                        if (sheenProgress in 0.01f..0.99f) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val sheenX = -size.width * 0.4f + size.width * 1.8f * sheenProgress
                                drawLine(
                                    brush = Brush.linearGradient(
                                        colors = listOf(
                                            Color.Transparent,
                                            Color.White.copy(alpha = 0.55f),
                                            Color.Transparent
                                        ),
                                        start = Offset(sheenX - 60f, 0f),
                                        end = Offset(sheenX + 60f, size.height)
                                    ),
                                    start = Offset(sheenX - 80f, 0f),
                                    end = Offset(sheenX + 80f, size.height),
                                    strokeWidth = 90f
                                )
                            }
                        }
                    }
                }
            }
        }

        // Skip / Fast button (bottom-right above nav bar)
        Button(
            onClick = onDismiss,
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1D4ED8)),
            shape = CircleShape,
            border = BorderStroke(2.dp, Color.White),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(end = 18.dp, bottom = 22.dp)
                .testTag("skip_cutscene_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.FastForward,
                contentDescription = "Skip cutscene",
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = if (turboMode) "FAST" else "SKIP",
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}

private fun DrawScope.drawEventVignette(
    category: CutsceneCategory,
    progress: Float
) {
    val w = size.width
    val h = size.height
    val cx = w * 0.5f
    val cy = h * 0.52f

    when (category) {
        CutsceneCategory.PAYDAY_GOLD,
        CutsceneCategory.LIFE_WINDFALL -> {
            // Bursting confetti ribbons + flying spinning gold coins
            val confettiColors = listOf(
                Color(0xFFEF4444), Color(0xFFFACC15), Color(0xFF22C55E),
                Color(0xFF3B82F6), Color(0xFFEC4899), Color(0xFFF97316)
            )
            for (i in 0 until 16) {
                val angle = (i / 16f) * 2f * PI.toFloat() + 0.2f
                val dist = (22f + (i % 3) * 18f) + progress * (w * 0.40f)
                val px = cx + cos(angle) * dist
                val py = cy + sin(angle) * dist * 0.72f - (1f - progress) * 14f + progress * progress * 24f
                rotate(degrees = progress * 360f + i * 35f, pivot = Offset(px, py)) {
                    drawRect(
                        color = confettiColors[i % confettiColors.size].copy(alpha = (1f - progress * 0.45f)),
                        topLeft = Offset(px - 6f, py - 3f),
                        size = Size(12f, 6f)
                    )
                }
            }
            // Gold coins arcing upward
            for (i in 0 until 7) {
                val spread = (i - 3) * 0.38f
                val arcX = cx + spread * w * 0.24f * (0.4f + progress * 0.8f)
                val arcY = cy + 28f - sin(progress * PI.toFloat()) * (56f + (i % 2) * 20f)
                val coinRx = (15f * abs(cos(progress * 9f + i))).coerceAtLeast(4f)
                drawOval(
                    color = Color(0xFFEAB308),
                    topLeft = Offset(arcX - coinRx, arcY - 15f),
                    size = Size(coinRx * 2f, 30f)
                )
                drawOval(
                    color = Color(0xFFFEF08A),
                    topLeft = Offset(arcX - coinRx * 0.65f, arcY - 10f),
                    size = Size(coinRx * 1.3f, 20f)
                )
            }
        }

        CutsceneCategory.TAX_OR_LOAN,
        CutsceneCategory.LIFE_BILL -> {
            // Dollar bills floating outward + descending red rubber stamp
            for (i in 0 until 6) {
                val dir = if (i % 2 == 0) 1f else -1f
                val bx = cx + dir * (16f + progress * w * 0.30f * (0.6f + (i % 3) * 0.22f))
                val by = cy - 22f + (i - 2.5f) * 16f - progress * 16f
                rotate(degrees = dir * progress * 38f, pivot = Offset(bx, by)) {
                    drawRoundRect(
                        color = Color(0xFF4ADE80).copy(alpha = 1f - progress * 0.4f),
                        topLeft = Offset(bx - 18f, by - 9f),
                        size = Size(36f, 18f),
                        cornerRadius = CornerRadius(4f, 4f)
                    )
                    drawCircle(
                        color = Color(0xFF15803D).copy(alpha = 0.6f),
                        radius = 5f,
                        center = Offset(bx, by)
                    )
                }
            }
            // Slamming red rubber stamp
            val slam = (progress * 2.2f).coerceIn(0f, 1f)
            val stampScale = 1.65f - 0.65f * slam
            val stampY = cy - (1f - slam) * 52f
            rotate(degrees = -12f, pivot = Offset(cx, stampY)) {
                drawRoundRect(
                    color = Color(0xFFDC2626),
                    topLeft = Offset(cx - 56f * stampScale, stampY - 22f * stampScale),
                    size = Size(112f * stampScale, 44f * stampScale),
                    cornerRadius = CornerRadius(8f, 8f),
                    style = Stroke(width = 6f)
                )
                drawLine(
                    color = Color(0xFFDC2626),
                    start = Offset(cx - 42f * stampScale, stampY),
                    end = Offset(cx + 42f * stampScale, stampY),
                    strokeWidth = 6f,
                    cap = StrokeCap.Round
                )
            }
        }

        CutsceneCategory.CAR_REPAIR -> {
            // Bouncing car hood + swinging wrench + orange sparks
            val hoodBounce = abs(sin(progress * 14f)) * 12f
            val hoodY = cy + 16f - hoodBounce
            drawRoundRect(
                color = Color(0xFFEF4444),
                topLeft = Offset(cx - 58f, hoodY - 20f),
                size = Size(116f, 38f),
                cornerRadius = CornerRadius(14f, 14f)
            )
            // Open hood lid angled up
            drawPath(
                path = Path().apply {
                    moveTo(cx - 46f, hoodY - 18f)
                    lineTo(cx - 10f, hoodY - 52f)
                    lineTo(cx + 48f, hoodY - 36f)
                    lineTo(cx + 46f, hoodY - 18f)
                    close()
                },
                color = Color(0xFFF87171)
            )
            // Swinging wrench
            rotate(degrees = sin(progress * 18f) * 32f - 25f, pivot = Offset(cx + 18f, hoodY - 28f)) {
                drawLine(
                    color = Color(0xFF64748B),
                    start = Offset(cx + 18f, hoodY - 28f),
                    end = Offset(cx + 58f, hoodY - 58f),
                    strokeWidth = 10f,
                    cap = StrokeCap.Round
                )
                drawCircle(color = Color(0xFF94A3B8), radius = 11f, center = Offset(cx + 18f, hoodY - 28f))
            }
            // Wrench sparks
            for (i in 0 until 8) {
                val ang = i * (PI.toFloat() / 4f) + progress * 3f
                val sr = 12f + ((progress * 2.5f + i * 0.15f) % 1f) * 44f
                drawCircle(
                    color = if (i % 2 == 0) Color(0xFFFACC15) else Color(0xFFF97316),
                    radius = 4.5f,
                    center = Offset(cx - 8f + cos(ang) * sr, hoodY - 30f + sin(ang) * sr)
                )
            }
        }

        CutsceneCategory.MARRIAGE -> {
            // Interlocking gold rings + floating pink hearts
            val ringSpread = 16f - progress * 4f
            drawCircle(
                color = Color(0xFFEAB308),
                radius = 24f,
                center = Offset(cx - ringSpread, cy + 4f),
                style = Stroke(width = 7f)
            )
            drawCircle(
                color = Color(0xFFFACC15),
                radius = 24f,
                center = Offset(cx + ringSpread, cy + 4f),
                style = Stroke(width = 7f)
            )
            for (i in 0 until 7) {
                val hx = cx + (i - 3) * 28f + sin(progress * 6f + i) * 6f
                val hy = cy + 28f - progress * (76f + (i % 3) * 14f)
                drawMiniHeart(center = Offset(hx, hy), size = 11f, color = Color(0xFFEC4899))
            }
        }

        CutsceneCategory.FAMILY_KID -> {
            // Rolling stroller + floating pastel stars
            val rollX = cx - 44f + progress * 88f
            val rollY = cy + 16f
            drawArc(
                color = Color(0xFFEC4899),
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = true,
                topLeft = Offset(rollX - 28f, rollY - 28f),
                size = Size(56f, 44f)
            )
            drawCircle(color = Color(0xFF0F172A), radius = 9f, center = Offset(rollX - 18f, rollY + 12f))
            drawCircle(color = Color(0xFF0F172A), radius = 9f, center = Offset(rollX + 18f, rollY + 12f))
            for (i in 0 until 6) {
                val sx = cx + (i - 2.5f) * 34f
                val sy = cy - 12f - progress * 38f + sin(progress * 8f + i) * 8f
                drawCircle(
                    color = if (i % 2 == 0) Color(0xFF38BDF8) else Color(0xFFFACC15),
                    radius = 5.5f,
                    center = Offset(sx, sy)
                )
            }
        }

        CutsceneCategory.FAMILY_PET -> {
            // Bouncing golden paw prints
            for (i in 0 until 4) {
                val stepP = ((progress * 1.4f) - i * 0.16f).coerceIn(0f, 1f)
                if (stepP > 0f) {
                    val px = cx - 64f + i * 42f
                    val py = cy + 18f - sin(stepP * PI.toFloat()) * 26f
                    drawCircle(color = Color(0xFFF59E0B), radius = 10f, center = Offset(px, py))
                    drawCircle(color = Color(0xFFF59E0B), radius = 4f, center = Offset(px - 10f, py - 12f))
                    drawCircle(color = Color(0xFFF59E0B), radius = 4f, center = Offset(px, py - 15f))
                    drawCircle(color = Color(0xFFF59E0B), radius = 4f, center = Offset(px + 10f, py - 12f))
                }
            }
        }

        CutsceneCategory.STOCK_MARKET -> {
            // Animated ascending green/indigo market candlestick chart + gold coins
            val heights = listOf(0.28f, 0.42f, 0.35f, 0.58f, 0.72f, 0.90f)
            val barW = 24f
            val startX = cx - (heights.size * 34f) * 0.5f + 5f
            heights.forEachIndexed { idx, targetFrac ->
                val grow = ((progress * 1.35f) - idx * 0.08f).coerceIn(0f, 1f)
                val barH = h * 0.68f * targetFrac * grow
                val bx = startX + idx * 34f
                val by = h * 0.86f - barH
                drawRoundRect(
                    color = if (idx == 2) Color(0xFFF59E0B) else Color(0xFF10B981),
                    topLeft = Offset(bx, by),
                    size = Size(barW, barH),
                    cornerRadius = CornerRadius(6f, 6f)
                )
            }
        }

        CutsceneCategory.NIGHT_SCHOOL -> {
            // Rising graduation mortarboard + golden starbursts
            val lift = sin(progress * PI.toFloat()) * 22f
            val capY = cy - lift
            drawPath(
                path = Path().apply {
                    moveTo(cx, capY - 26f)
                    lineTo(cx + 52f, capY - 6f)
                    lineTo(cx, capY + 14f)
                    lineTo(cx - 52f, capY - 6f)
                    close()
                },
                color = Color(0xFF0F172A)
            )
            drawRoundRect(
                color = Color(0xFF1E293B),
                topLeft = Offset(cx - 26f, capY + 6f),
                size = Size(52f, 20f),
                cornerRadius = CornerRadius(6f, 6f)
            )
            drawLine(
                color = Color(0xFFFACC15),
                start = Offset(cx + 44f, capY - 6f),
                end = Offset(cx + 46f, capY + 28f),
                strokeWidth = 4f
            )
            for (i in 0 until 8) {
                val ang = i * (PI.toFloat() / 4f)
                val dist = 34f + progress * 44f
                drawCircle(
                    color = Color(0xFFFACC15),
                    radius = 5f,
                    center = Offset(cx + cos(ang) * dist, capY + sin(ang) * dist * 0.65f)
                )
            }
        }
    }
}

private fun DrawScope.drawMiniHeart(center: Offset, size: Float, color: Color) {
    val path = Path().apply {
        moveTo(center.x, center.y + size * 0.65f)
        cubicTo(
            center.x - size * 1.15f, center.y,
            center.x - size * 0.7f, center.y - size * 0.9f,
            center.x, center.y - size * 0.25f
        )
        cubicTo(
            center.x + size * 0.7f, center.y - size * 0.9f,
            center.x + size * 1.15f, center.y,
            center.x, center.y + size * 0.65f
        )
        close()
    }
    drawPath(path, color = color)
}
