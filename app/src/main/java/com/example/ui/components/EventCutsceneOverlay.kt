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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import kotlin.math.cos
import kotlin.math.roundToInt

@Composable
fun EventCutsceneOverlay(
    cutscene: EventCutsceneData,
    turboMode: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val totalDurationSec = if (turboMode) 1.45f else 4.0f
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
            val revealPoint = totalDurationSec * 0.22f
            if (!soundPlayed && elapsedSec >= revealPoint) {
                soundPlayed = true
                when (cutscene.category) {
                    CutsceneCategory.PAYDAY_GOLD,
                    CutsceneCategory.LIFE_WINDFALL -> SoundEffects.playPaydayChime()
                    CutsceneCategory.MARRIAGE,
                    CutsceneCategory.FAMILY_KID,
                    CutsceneCategory.FAMILY_PET,
                    CutsceneCategory.BUY_HOUSE,
                    CutsceneCategory.CAREER_PICK,
                    CutsceneCategory.NIGHT_SCHOOL -> SoundEffects.playMilestoneFanfare()
                    CutsceneCategory.STOCK_MARKET -> SoundEffects.playEventPop(cutscene.cashDelta >= 0)
                    CutsceneCategory.MEDICAL,
                    CutsceneCategory.TAX_OR_LOAN,
                    CutsceneCategory.CAR_REPAIR,
                    CutsceneCategory.LIFE_BILL -> SoundEffects.playAlertBuzzer()
                }
            }
        }
        onDismiss()
    }

    val p = (elapsedSec / totalDurationSec).coerceIn(0f, 1f)
    // Draw from bottom deck (0..0.18), flip 0 -> 180 deg (0.08..0.30), readable artwork & reveal (0.24..1.0)
    val drawPhase = (p / 0.18f).coerceIn(0f, 1f)
    val smoothDraw = 1f - (1f - drawPhase) * (1f - drawPhase) * (1f - drawPhase)
    val flipPhase = ((p - 0.08f) / 0.22f).coerceIn(0f, 1f)
    val flipEase = 0.5f - 0.5f * cos(flipPhase * PI.toFloat())
    val flipDeg = flipEase * 180f
    val sceneProgress = ((p - 0.24f) / 0.76f).coerceIn(0f, 1f)
    val sheenProgress = ((p - 0.24f) / 0.22f).coerceIn(0f, 1f)
    val canContinue = p > 0.26f

    val (accentColor, headerLabel) = when (cutscene.category) {
        CutsceneCategory.PAYDAY_GOLD -> Color(0xFF16A34A) to "PAYDAY BONUS!"
        CutsceneCategory.LIFE_WINDFALL -> Color(0xFF10B981) to "LUCKY BREAK!"
        CutsceneCategory.MEDICAL -> Color(0xFFDC2626) to "MEDICAL CARE"
        CutsceneCategory.TAX_OR_LOAN -> Color(0xFFDC2626) to "TAXES & BILLS"
        CutsceneCategory.CAR_REPAIR -> Color(0xFFEA580C) to "PIT STOP REPAIR"
        CutsceneCategory.BUY_HOUSE -> Color(0xFFF97316) to "NEW PROPERTY!"
        CutsceneCategory.CAREER_PICK -> Color(0xFF2563EB) to "NEW CAREER!"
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
                if (canContinue) onDismiss()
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
                        .size(width = 304.dp, height = 384.dp)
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
                // Card Front Face (90 -> 180 deg)
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = Color(0xF6FFFFFF),
                    border = BorderStroke(3.5.dp, Color.White),
                    shadowElevation = 22.dp,
                    modifier = Modifier
                        .size(width = 316.dp, height = 408.dp)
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

                            // Custom Vector Outcome Artwork Canvas
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(150.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(accentColor.copy(alpha = 0.08f))
                                    .border(1.5.dp, accentColor.copy(alpha = 0.25f), RoundedCornerShape(16.dp))
                            ) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    drawEventOutcomeArtwork(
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
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                        color = if (positive) Color(0xFF15803D) else Color(0xFFB91C1C),
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                            }

                            Button(
                                onClick = onDismiss,
                                colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("continue_cutscene_button")
                            ) {
                                Text("Continue", fontWeight = FontWeight.ExtraBold)
                            }
                        }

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
