package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.GameMap
import com.example.ui.threed.Board3DSceneryCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

@Composable
fun LoadingSplashOverlay(
    visible: Boolean,
    selectedMap: GameMap,
    onLoaded: () -> Unit,
    modifier: Modifier = Modifier
) {
    var progress by remember { mutableFloatStateOf(if (Board3DSceneryCache.isWarmedUp) 1f else 0.08f) }
    var stageIndex by remember { mutableIntStateOf(0) }

    val stages = remember(selectedMap) {
        listOf(
            "Paving 490 ${selectedMap.displayName} tiles...",
            "Raising Butler County Courthouse & High St...",
            "Carving Great Miami River & Riverfront Park...",
            "Lighting streetlights & Hamilton plaza...",
            "Polishing 3D convertibles & launching!"
        )
    }
    val tips = remember {
        listOf(
            "Tip: Stop at Highland Suburbs Realty to grow real estate equity early!",
            "Tip: Use Turbo Mode in the top bar for lightning-fast spins and drives!",
            "Tip: Pinch & drag anywhere on the 3D world to tour downtown Hamilton!"
        )
    }

    LaunchedEffect(visible) {
        if (!visible) return@LaunchedEffect
        for (step in 0..4) {
            stageIndex = step
            withContext(Dispatchers.Default) {
                Board3DSceneryCache.warmUpStep(step)
            }
            val target = (step + 1) / 5f
            while (progress < target) {
                progress = (progress + 0.05f).coerceAtMost(target)
                delay(24L)
            }
            delay(45L)
        }
        progress = 1f
        delay(90L)
        onLoaded()
    }

    AnimatedVisibility(
        visible = visible,
        exit = fadeOut(),
        modifier = modifier
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF0F172A),
                            Color(0xFF1E1B4B),
                            Color(0xFF312E81)
                        )
                    )
                )
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(24.dp)
                .testTag("loading_splash_overlay")
        ) {
            Surface(
                shape = RoundedCornerShape(30.dp),
                color = Color(0x24FFFFFF),
                border = BorderStroke(1.5.dp, Color(0x66FFFFFF)),
                shadowElevation = 18.dp,
                modifier = Modifier.widthIn(max = 460.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(24.dp)
                ) {
                    ColorfulTileLogo(tileSize = 36.dp)
                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = "ROAD OF FORTUNE",
                        color = Color.White,
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Destination: ${selectedMap.displayName}",
                        color = Color(0xFF7DD3FC),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    // Animated Mini Driving Convertible + Spinning Wheel Track
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(64.dp)
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val w = size.width
                            val h = size.height
                            val roadY = h * 0.78f
                            drawRoundRect(
                                color = Color(0x44FFFFFF),
                                topLeft = Offset(0f, roadY),
                                size = Size(w, 6f),
                                cornerRadius = CornerRadius(3f, 3f)
                            )
                            val carX = 28f + (w - 56f) * progress
                            val carY = roadY - 14f
                            // Convertible silhouette
                            drawRoundRect(
                                color = Color(0xFFEF4444),
                                topLeft = Offset(carX - 24f, carY - 12f),
                                size = Size(48f, 16f),
                                cornerRadius = CornerRadius(7f, 7f)
                            )
                            drawRoundRect(
                                color = Color(0xFFBAE6FD),
                                topLeft = Offset(carX - 4f, carY - 21f),
                                size = Size(14f, 10f),
                                cornerRadius = CornerRadius(4f, 4f)
                            )
                            // Spinning alloy wheels
                            val spinDeg = progress * 1080f
                            listOf(-14f, 14f).forEach { wx ->
                                val cx = carX + wx
                                val cy = roadY - 2f
                                drawCircle(color = Color(0xFF0F172A), radius = 7.5f, center = Offset(cx, cy))
                                drawCircle(color = Color(0xFFE2E8F0), radius = 4.5f, center = Offset(cx, cy))
                                rotate(degrees = spinDeg, pivot = Offset(cx, cy)) {
                                    drawLine(Color(0xFF1E293B), Offset(cx - 4f, cy), Offset(cx + 4f, cy), strokeWidth = 1.6f)
                                    drawLine(Color(0xFF1E293B), Offset(cx, cy - 4f), Offset(cx, cy + 4f), strokeWidth = 1.6f)
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    LinearProgressIndicator(
                        progress = { progress },
                        color = Color(0xFF38BDF8),
                        trackColor = Color(0x33FFFFFF),
                        strokeCap = StrokeCap.Round,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(6.dp))
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = stages[stageIndex.coerceIn(0, stages.lastIndex)],
                            color = Color(0xFFE2E8F0),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "${(progress * 100).toInt()}%",
                            color = Color(0xFFFDE047),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0x18FFFFFF),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = tips[(stageIndex / 2) % tips.size],
                            color = Color(0xFFBAE6FD),
                            style = MaterialTheme.typography.bodySmall,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }
    }
}
