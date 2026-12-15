package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LocationCity
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.GameMap

@Composable
fun MapSelectorCard(
    selectedMap: GameMap,
    onMapSelected: (GameMap) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(vertical = 16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(horizontal = 16.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.LocationCity,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text("Select City / Board Map", style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = if (enabled) "Choose your 3D world destination" else "Host chooses the active city map",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(GameMap.entries) { map ->
                    val isSelected = selectedMap == map
                    val accent = Color(map.accentColorHex)
                    val interactive = enabled && map.unlocked

                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = if (isSelected) accent.copy(alpha = 0.09f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        border = BorderStroke(
                            width = if (isSelected) 2.4.dp else 1.dp,
                            color = if (isSelected) accent else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .width(204.dp)
                            .alpha(if (map.unlocked) 1f else 0.72f)
                            .clip(RoundedCornerShape(20.dp))
                            .clickable(enabled = interactive) { onMapSelected(map) }
                            .testTag("map_card_${map.name.lowercase()}")
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(82.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(accent.copy(alpha = 0.85f), Color(0xFF0F172A))
                                        )
                                    )
                            ) {
                                MapMiniPreviewCanvas(map = map, accent = accent)

                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (map.unlocked) Color(0xFF16A34A) else Color(0xCC0F172A),
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(6.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        if (!map.unlocked) {
                                            Icon(
                                                imageVector = Icons.Rounded.Lock,
                                                contentDescription = "Locked",
                                                tint = Color(0xFFFDE047),
                                                modifier = Modifier.size(10.dp)
                                            )
                                        }
                                        Text(
                                            text = map.badgeText,
                                            color = Color.White,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                }

                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = "Selected map",
                                        tint = Color(0xFF22C55E),
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(6.dp)
                                            .size(20.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            Text(
                                text = map.displayName,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = map.subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.height(30.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MapMiniPreviewCanvas(map: GameMap, accent: Color) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        // Winding highway ribbon along bottom
        drawPath(
            path = Path().apply {
                moveTo(0f, h * 0.86f)
                cubicTo(w * 0.35f, h * 0.62f, w * 0.62f, h * 0.96f, w, h * 0.72f)
            },
            color = Color(0xFFFACC15),
            style = Stroke(width = 6f, cap = StrokeCap.Round)
        )
        when (map) {
            GameMap.HAMILTON_OH -> {
                // River ribbon + Courthouse copper dome + High St buildings
                drawRect(color = Color(0xFF0EA5E9).copy(alpha = 0.75f), topLeft = Offset(0f, h * 0.64f), size = Size(w, 8f))
                drawRoundRect(color = Color(0xFFE2E8F0), topLeft = Offset(w * 0.36f, h * 0.38f), size = Size(w * 0.28f, h * 0.32f), cornerRadius = CornerRadius(3f, 3f))
                drawArc(color = Color(0xFF10B981), startAngle = 180f, sweepAngle = 180f, useCenter = true, topLeft = Offset(w * 0.42f, h * 0.22f), size = Size(w * 0.16f, h * 0.24f))
                drawRect(color = Color(0xFFB91C1C), topLeft = Offset(w * 0.14f, h * 0.46f), size = Size(w * 0.16f, h * 0.24f))
                drawRect(color = Color(0xFF1D4ED8), topLeft = Offset(w * 0.70f, h * 0.34f), size = Size(w * 0.16f, h * 0.36f))
            }
            GameMap.NEW_YORK -> {
                val heights = listOf(0.45f, 0.72f, 0.56f, 0.82f, 0.48f)
                heights.forEachIndexed { idx, frac ->
                    val bh = h * frac * 0.75f
                    drawRect(
                        color = if (idx % 2 == 0) Color(0xFF64748B) else Color(0xFF94A3B8),
                        topLeft = Offset(w * (0.12f + idx * 0.16f), h * 0.76f - bh),
                        size = Size(w * 0.12f, bh)
                    )
                }
            }
            GameMap.TOKYO_METRO -> {
                drawRect(color = Color(0xFFEC4899).copy(alpha = 0.8f), topLeft = Offset(w * 0.46f, h * 0.20f), size = Size(8f, h * 0.55f))
                drawRect(color = Color(0xFF1E293B), topLeft = Offset(w * 0.20f, h * 0.42f), size = Size(w * 0.18f, h * 0.34f))
                drawRect(color = Color(0xFF38BDF8).copy(alpha = 0.8f), topLeft = Offset(w * 0.64f, h * 0.36f), size = Size(w * 0.18f, h * 0.40f))
            }
            GameMap.COASTAL_RESORT -> {
                drawRect(color = Color(0xFF38BDF8).copy(alpha = 0.65f), topLeft = Offset(0f, h * 0.58f), size = Size(w, h * 0.22f))
                drawCircle(color = accent, radius = 14f, center = Offset(w * 0.75f, h * 0.30f))
                drawRect(color = Color(0xFFFEF3C7), topLeft = Offset(w * 0.22f, h * 0.44f), size = Size(w * 0.24f, h * 0.26f))
            }
        }
    }
}
