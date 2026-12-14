package com.example.ui.components

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.ZoomOutMap
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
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
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.game.RoadOfFortuneBoard
import com.example.model.BoardTile
import com.example.model.PlayerState
import com.example.model.TileType
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private const val WORLD_W = 1200f
private const val WORLD_H = 1560f

@Composable
fun GameBoardCanvas(
    players: List<PlayerState>,
    activePlayerIndex: Int,
    modifier: Modifier = Modifier,
    topHudClearance: Dp = 84.dp,
    bottomDockClearance: Dp = 128.dp
) {
    val tiles = RoadOfFortuneBoard.tiles
    val activePlayer = players.getOrNull(activePlayerIndex)
    val activeTile = activePlayer?.let { RoadOfFortuneBoard.getTile(it.tileIndex) } ?: tiles.first()

    val context = LocalContext.current
    val density = LocalDensity.current
    val topClearancePx = with(density) { topHudClearance.toPx() }
    val dockClearancePx = with(density) { bottomDockClearance.toPx() }

    val fredokaTypeface = remember(context) {
        ResourcesCompat.getFont(context, R.font.fredoka)
            ?: Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }

    val tileLabelPaint = remember(fredokaTypeface) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(fredokaTypeface, Typeface.BOLD)
            isSubpixelText = true
        }
    }

    val logoPaint = remember(fredokaTypeface) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(fredokaTypeface, Typeface.BOLD)
            isSubpixelText = true
        }
    }

    var userZoom by remember { mutableFloatStateOf(0.92f) }
    var camX by remember { mutableFloatStateOf(activeTile.normX * WORLD_W) }
    var camY by remember { mutableFloatStateOf(activeTile.normY * WORLD_H) }
    var autoFollow by remember { mutableStateOf(true) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF0284C7), Color(0xFF0EA5E9), Color(0xFF38BDF8))
                )
            )
    ) {
        val viewportW = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val viewportH = constraints.maxHeight.toFloat().coerceAtLeast(1f)
        val visibleCenterY = topClearancePx + ((viewportH - topClearancePx - dockClearancePx).coerceAtLeast(viewportH * 0.4f)) * 0.5f

        val baseFitScale = (viewportW / 660f).coerceAtLeast(0.52f)
        val targetScale = (baseFitScale * userZoom).coerceIn(baseFitScale * 0.36f, baseFitScale * 2.1f)

        val targetFocusX = activeTile.normX * WORLD_W
        val targetFocusY = activeTile.normY * WORLD_H

        LaunchedEffect(activeTile.index, autoFollow) {
            if (autoFollow) {
                camX = targetFocusX
                camY = targetFocusY
            }
        }

        val animScale by animateFloatAsState(
            targetValue = targetScale,
            animationSpec = spring(stiffness = 260f, dampingRatio = 0.86f),
            label = "board_scale"
        )
        val animCamX by animateFloatAsState(
            targetValue = camX,
            animationSpec = spring(stiffness = 220f, dampingRatio = 0.86f),
            label = "board_cam_x"
        )
        val animCamY by animateFloatAsState(
            targetValue = camY,
            animationSpec = spring(stiffness = 220f, dampingRatio = 0.86f),
            label = "board_cam_y"
        )

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(baseFitScale) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        autoFollow = false
                        val nextZoom = (userZoom * zoom).coerceIn(0.38f, 2.10f)
                        userZoom = nextZoom
                        val currentScale = (baseFitScale * nextZoom).coerceAtLeast(0.32f)
                        camX = (camX - pan.x / currentScale).coerceIn(80f, WORLD_W - 80f)
                        camY = (camY - pan.y / currentScale).coerceIn(80f, WORLD_H - 80f)
                    }
                }
        ) {
            val translateX = viewportW * 0.5f - animCamX * animScale
            val translateY = visibleCenterY - animCamY * animScale

            withTransform({
                translate(left = translateX, top = translateY)
                scale(scaleX = animScale, scaleY = animScale, pivot = Offset.Zero)
            }) {
                // 1. Low-Poly Island Terrain, Ocean Bay, Canyon River & Beaches
                drawLowPolyIslandWorld(WORLD_W, WORLD_H)

                // 2. Classic Centerpiece Rainbow Tile Plaque
                drawCenterBoardLogo(WORLD_W * 0.54f, WORLD_H * 0.72f, logoPaint)

                // 3. 2.5D Isometric Architectural Landmarks (Campus, City, Villa w/ Pool, Lighthouse, Retirement Estate)
                drawIsometricLandmarks(WORLD_W, WORLD_H)

                // 4. White-Curbed Highway Bed & Red Suspension Bridge
                drawSegmentedRoadBed(tiles, WORLD_W, WORLD_H)

                // 5. Tangent-Aligned Segmented Rainbow Tiles + Octagonal STOP Signs
                tiles.forEach { tile ->
                    val angle = computeTileAngleDeg(tiles, tile, WORLD_W, WORLD_H)
                    drawSegmentedBoardTile(
                        tile = tile,
                        angleDeg = angle,
                        w = WORLD_W,
                        h = WORLD_H,
                        isActive = tile.index == activeTile.index,
                        labelPaint = tileLabelPaint
                    )
                }

                // 6. Stylized Red Suspension Bridge Arch over the River Crossing
                drawRedSuspensionBridge(WORLD_W * 0.73f, WORLD_H * 0.285f)

                // 7. Tabletop Card Decks & Floating Milestone Callout Pins
                drawTabletopDeckProps(WORLD_W, WORLD_H, tileLabelPaint)
                drawLandmarkCalloutPins(WORLD_W, WORLD_H, tileLabelPaint)
            }
        }

        // Crisp Native-DPI Animated Car Tokens positioned in exact screen coordinates
        val carScaleFactor = (animScale / baseFitScale).coerceIn(0.55f, 1.45f)
        val carSizeDp = (64f * carScaleFactor).dp
        val carSizePx = with(density) { carSizeDp.toPx() }

        players.forEachIndexed { idx, player ->
            val tile = RoadOfFortuneBoard.getTile(player.tileIndex)
            val animWorldX by animateFloatAsState(
                targetValue = tile.normX * WORLD_W,
                animationSpec = spring(stiffness = 280f, dampingRatio = 0.78f),
                label = "car_wx_${player.id}"
            )
            val animWorldY by animateFloatAsState(
                targetValue = tile.normY * WORLD_H,
                animationSpec = spring(stiffness = 280f, dampingRatio = 0.78f),
                label = "car_wy_${player.id}"
            )

            val sameTilePlayers = players.filter { it.tileIndex == player.tileIndex }
            val slotIndex = sameTilePlayers.indexOfFirst { it.id == player.id }.coerceAtLeast(0)
            val slotX = if (sameTilePlayers.size <= 1) 0f else ((slotIndex % 2) * 2 - 1) * 22f
            val slotY = if (sameTilePlayers.size <= 2) 0f else ((slotIndex / 2) * 2 - 1) * 18f

            val screenX = viewportW * 0.5f + (animWorldX + slotX - animCamX) * animScale
            val screenY = visibleCenterY + (animWorldY + slotY - animCamY) * animScale
            val isCurrent = idx == activePlayerIndex

            if (screenX in -160f..(viewportW + 160f) && screenY in -160f..(viewportH + 160f)) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.offset {
                        IntOffset(
                            (screenX - carSizePx / 2f).roundToInt(),
                            (screenY - carSizePx / 2f).roundToInt()
                        )
                    }
                ) {
                    CarTokenCanvas(
                        player = player,
                        size = carSizeDp,
                        isHighlighted = isCurrent
                    )
                    Surface(
                        color = if (isCurrent) player.carColorEnum.primaryColor else Color(0xF21E293B),
                        shape = RoundedCornerShape(10.dp),
                        shadowElevation = 4.dp,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .offset(y = 10.dp)
                    ) {
                        Text(
                            text = player.name.take(9),
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }

        // Bottom-Left Hexagonal Sky-Blue Camera Controls (matching Game of Life 2 bottom corners!)
        HexagonalActionBadge(
            onClick = {
                if (userZoom < 0.65f) {
                    autoFollow = true
                    userZoom = 0.92f
                    camX = targetFocusX
                    camY = targetFocusY
                } else {
                    autoFollow = false
                    userZoom = 0.45f
                    camX = WORLD_W * 0.50f
                    camY = WORLD_H * 0.50f
                }
            },
            modifier = Modifier
                .align(Alignment.BottomStart)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(start = 14.dp, bottom = 18.dp)
                .testTag("recenter_board_button")
        ) {
            Icon(
                imageVector = if (userZoom < 0.65f) Icons.Rounded.CenterFocusStrong else Icons.Rounded.ZoomOutMap,
                contentDescription = if (userZoom < 0.65f) "Center on active car" else "Zoom out to view full map",
                tint = Color.White,
                modifier = Modifier.size(26.dp)
            )
        }
    }
}

private fun computeTileAngleDeg(
    tiles: List<BoardTile>,
    tile: BoardTile,
    w: Float,
    h: Float
): Float {
    val prevIdx = when (tile.index) {
        0 -> 0
        11 -> 0
        19 -> 18
        else -> (tile.index - 1).coerceAtLeast(0)
    }
    val nextIdx = when (tile.index) {
        10 -> 19
        18 -> 19
        63 -> 63
        else -> (tile.index + 1).coerceAtMost(63)
    }
    val a = tiles[prevIdx]
    val b = tiles[nextIdx]
    val dx = (b.normX - a.normX) * w
    val dy = (b.normY - a.normY) * h
    return if (dx == 0f && dy == 0f) 0f else Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()
}

private fun DrawScope.drawLowPolyIslandWorld(w: Float, h: Float) {
    // Deep turquoise ocean extending outside board bounds
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF0284C7), Color(0xFF0EA5E9), Color(0xFF22D3EE))
        ),
        topLeft = Offset(-w, -h),
        size = Size(w * 3f, h * 3f)
    )

    // 3D Brown Cliff Drop-Shadow around the Island Continent
    drawRoundRect(
        color = Color(0xFF78350F),
        topLeft = Offset(10f, 22f),
        size = Size(w - 10f, h - 10f),
        cornerRadius = CornerRadius(64f, 64f)
    )

    // Golden Sandy Shoreline Halo
    drawRoundRect(
        color = Color(0xFFFDE68A),
        topLeft = Offset(4f, 6f),
        size = Size(w - 8f, h - 12f),
        cornerRadius = CornerRadius(64f, 64f)
    )

    // Lush Lime-Emerald Island Surface
    drawRoundRect(
        brush = Brush.linearGradient(
            colors = listOf(Color(0xFF65A30D), Color(0xFF84CC16), Color(0xFF4ADE80)),
            start = Offset.Zero,
            end = Offset(w, h)
        ),
        topLeft = Offset(16f, 16f),
        size = Size(w - 32f, h - 32f),
        cornerRadius = CornerRadius(56f, 56f)
    )

    // Faceted Low-Poly Hill Triangles (bright geometric shading like Game of Life 2)
    val hillFacets = listOf(
        Triple(Offset(w * 0.04f, h * 0.04f), Offset(w * 0.42f, h * 0.02f), Offset(w * 0.22f, h * 0.20f)) to Color(0xFFA3E635).copy(alpha = 0.55f),
        Triple(Offset(w * 0.55f, h * 0.03f), Offset(w * 0.96f, h * 0.08f), Offset(w * 0.78f, h * 0.26f)) to Color(0xFF65A30D).copy(alpha = 0.45f),
        Triple(Offset(w * 0.03f, h * 0.34f), Offset(w * 0.35f, h * 0.46f), Offset(w * 0.05f, h * 0.62f)) to Color(0xFFBEF264).copy(alpha = 0.42f),
        Triple(Offset(w * 0.62f, h * 0.44f), Offset(w * 0.96f, h * 0.38f), Offset(w * 0.88f, h * 0.66f)) to Color(0xFF4ADE80).copy(alpha = 0.45f),
        Triple(Offset(w * 0.14f, h * 0.68f), Offset(w * 0.54f, h * 0.76f), Offset(w * 0.32f, h * 0.94f)) to Color(0xFFA3E635).copy(alpha = 0.48f),
        Triple(Offset(w * 0.64f, h * 0.70f), Offset(w * 0.96f, h * 0.78f), Offset(w * 0.82f, h * 0.96f)) to Color(0xFF22C55E).copy(alpha = 0.38f)
    )
    hillFacets.forEach { (pts, col) ->
        val p = Path().apply {
            moveTo(pts.first.x, pts.first.y)
            lineTo(pts.second.x, pts.second.y)
            lineTo(pts.third.x, pts.third.y)
            close()
        }
        drawPath(p, col)
    }

    // Coastal Bay Cutout on Lower-Right (matching Game of Life 2 ocean inlet)
    val bayPath = Path().apply {
        moveTo(w * 0.985f, h * 0.46f)
        cubicTo(w * 0.78f, h * 0.48f, w * 0.74f, h * 0.68f, w * 0.86f, h * 0.84f)
        lineTo(w * 0.985f, h * 0.88f)
        close()
    }
    drawPath(bayPath, Color(0xFFFDE68A), style = Stroke(width = 24f, join = StrokeJoin.Round))
    drawPath(bayPath, Color(0xFF0EA5E9))

    // Winding Canyon River with Warm Earth Cliffs & Sparkling Turquoise Current
    val riverPath = Path().apply {
        moveTo(w * 0.02f, h * 0.22f)
        cubicTo(w * 0.32f, h * 0.14f, w * 0.46f, h * 0.42f, w * 0.78f, h * 0.32f)
        cubicTo(w * 0.92f, h * 0.27f, w * 0.94f, h * 0.50f, w * 0.90f, h * 0.58f)
    }
    drawPath(riverPath, Color(0xFF92400E), style = Stroke(width = 88f, cap = StrokeCap.Round))
    drawPath(riverPath, Color(0xFFFDE68A), style = Stroke(width = 72f, cap = StrokeCap.Round))
    drawPath(riverPath, Color(0xFF0284C7), style = Stroke(width = 56f, cap = StrokeCap.Round))
    drawPath(riverPath, Color(0xFF38BDF8), style = Stroke(width = 34f, cap = StrokeCap.Round))
    drawPath(riverPath, Color(0xFFE0F2FE).copy(alpha = 0.75f), style = Stroke(width = 10f, cap = StrokeCap.Round))

    // Low-Poly Stylized Pine & Round Trees
    val treePoints = listOf(
        0.06f to 0.11f, 0.11f to 0.15f, 0.87f to 0.08f, 0.92f to 0.13f,
        0.05f to 0.51f, 0.11f to 0.55f, 0.76f to 0.62f, 0.30f to 0.80f,
        0.24f to 0.76f, 0.88f to 0.91f, 0.47f to 0.22f, 0.63f to 0.34f,
        0.37f to 0.52f, 0.15f to 0.24f, 0.72f to 0.18f, 0.54f to 0.86f
    )
    treePoints.forEachIndexed { idx, (tx, ty) ->
        val cx = w * tx
        val cy = h * ty
        val r = 17f + (idx % 3) * 5f
        drawCircle(Color(0x2E0F172A), radius = r, center = Offset(cx + 4f, cy + 6f))
        if (idx % 2 == 0) {
            // Crisp conical pine silhouette
            val pine = Path().apply {
                moveTo(cx, cy - r * 1.35f)
                lineTo(cx + r * 0.95f, cy + r * 0.55f)
                lineTo(cx - r * 0.95f, cy + r * 0.55f)
                close()
            }
            drawPath(pine, Color(0xFF15803D))
            drawPath(pine, Color(0xFF4ADE80), style = Stroke(width = 2f, join = StrokeJoin.Round))
        } else {
            drawCircle(Color(0xFF166534), radius = r, center = Offset(cx, cy))
            drawCircle(Color(0xFF22C55E), radius = r * 0.78f, center = Offset(cx - 2f, cy - 3f))
            drawCircle(Color(0xFFA3E635), radius = r * 0.42f, center = Offset(cx - 5f, cy - 5f))
        }
    }
}

private fun DrawScope.drawIsometricLandmarks(w: Float, h: Float) {
    // 1. University Campus (tile 10 neighborhood)
    drawIsometricBuilding(w * 0.41f, h * 0.56f, Color(0xFFE0E7FF), Color(0xFF4F46E5), width = 82f, hasPool = false)
    // 2. City Downtown Towers (mid-board)
    drawCitySkylineCluster(w * 0.63f, h * 0.47f)
    // 3. Dream Real Estate Villa w/ Turquoise Swimming Pool (tile 33)
    drawIsometricBuilding(w * 0.34f, h * 0.35f, Color(0xFFFFFBEB), Color(0xFFF59E0B), width = 84f, hasPool = true)
    // 4. Coastal Red/White Striped Lighthouse on Bay Island
    drawLighthouse(w * 0.89f, h * 0.66f)
    // 5. Retirement Estates Grand Mansion w/ Pool (tile 63)
    drawIsometricBuilding(w * 0.64f, h * 0.068f, Color.White, Color(0xFF7C3AED), width = 104f, hasPool = true)
}

private fun DrawScope.drawCitySkylineCluster(cx: Float, cy: Float) {
    val towers = listOf(
        Triple(Offset(cx - 32f, cy), Size(32f, 44f), Color(0xFF0EA5E9)),
        Triple(Offset(cx, cy - 12f), Size(36f, 58f), Color(0xFF3B82F6)),
        Triple(Offset(cx + 34f, cy + 4f), Size(28f, 38f), Color(0xFF14B8A6))
    )
    towers.forEach { (pos, sz, roofCol) ->
        drawRoundRect(Color(0x2E0F172A), topLeft = pos + Offset(5f, 6f), size = sz, cornerRadius = CornerRadius(6f, 6f))
        drawRoundRect(Color(0xFFF8FAFC), topLeft = pos, size = sz, cornerRadius = CornerRadius(6f, 6f))
        drawRoundRect(roofCol, topLeft = pos, size = Size(sz.width, 14f), cornerRadius = CornerRadius(6f, 6f))
        drawRoundRect(Color(0xFF7DD3FC), topLeft = pos + Offset(6f, 18f), size = Size(sz.width - 12f, 8f), cornerRadius = CornerRadius(2f, 2f))
    }
}

private fun DrawScope.drawLighthouse(cx: Float, cy: Float) {
    drawCircle(Color(0xFFA16207), radius = 26f, center = Offset(cx, cy + 12f))
    drawCircle(Color(0xFFFDE68A), radius = 22f, center = Offset(cx, cy + 10f))
    val body = Path().apply {
        moveTo(cx - 10f, cy + 14f)
        lineTo(cx - 6f, cy - 26f)
        lineTo(cx + 6f, cy - 26f)
        lineTo(cx + 10f, cy + 14f)
        close()
    }
    drawPath(body, Color.White)
    drawRect(Color(0xFFEF4444), topLeft = Offset(cx - 7.5f, cy - 12f), size = Size(15f, 9f))
    drawCircle(Color(0xFFFACC15), radius = 7f, center = Offset(cx, cy - 30f))
}

private fun DrawScope.drawIsometricBuilding(
    cx: Float,
    cy: Float,
    wallColor: Color,
    roofColor: Color,
    width: Float,
    hasPool: Boolean
) {
    val height = width * 0.56f
    if (hasPool) {
        drawRoundRect(
            color = Color.White,
            topLeft = Offset(cx - width * 0.45f, cy + height * 0.45f),
            size = Size(width * 0.90f, 22f),
            cornerRadius = CornerRadius(8f, 8f)
        )
        drawRoundRect(
            color = Color(0xFF38BDF8),
            topLeft = Offset(cx - width * 0.39f, cy + height * 0.45f + 4f),
            size = Size(width * 0.78f, 14f),
            cornerRadius = CornerRadius(5f, 5f)
        )
    }
    drawRoundRect(
        color = Color(0x300F172A),
        topLeft = Offset(cx - width / 2f + 5f, cy - height / 2f + 7f),
        size = Size(width, height),
        cornerRadius = CornerRadius(10f, 10f)
    )
    drawRoundRect(
        color = wallColor,
        topLeft = Offset(cx - width / 2f, cy - height / 2f),
        size = Size(width, height),
        cornerRadius = CornerRadius(10f, 10f)
    )
    val roofPath = Path().apply {
        moveTo(cx - width * 0.56f, cy - height * 0.42f)
        lineTo(cx, cy - height * 1.06f)
        lineTo(cx + width * 0.56f, cy - height * 0.42f)
        close()
    }
    drawPath(roofPath, roofColor)
    drawPath(roofPath, Color.White, style = Stroke(width = 2.5f, join = StrokeJoin.Round))
    drawRoundRect(Color(0xFF38BDF8), Offset(cx - width * 0.30f, cy - height * 0.14f), Size(width * 0.20f, height * 0.32f), CornerRadius(3f, 3f))
    drawRoundRect(Color(0xFF38BDF8), Offset(cx + width * 0.10f, cy - height * 0.14f), Size(width * 0.20f, height * 0.32f), CornerRadius(3f, 3f))
}

private fun DrawScope.drawSegmentedRoadBed(tiles: List<BoardTile>, w: Float, h: Float) {
    fun buildRibbon(indices: List<Int>): Path {
        return Path().apply {
            val first = tiles[indices.first()]
            moveTo(first.normX * w, first.normY * h)
            for (i in 1 until indices.size) {
                val prev = tiles[indices[i - 1]]
                val curr = tiles[indices[i]]
                val mx = (prev.normX + curr.normX) * w / 2f
                val my = (prev.normY + curr.normY) * h / 2f
                quadraticTo(prev.normX * w, prev.normY * h, mx, my)
            }
            val last = tiles[indices.last()]
            lineTo(last.normX * w, last.normY * h)
        }
    }

    val paths = listOf(
        buildRibbon(listOf(0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 19)),
        buildRibbon(listOf(0, 11, 12, 13, 14, 15, 16, 17, 18, 19)),
        buildRibbon((19..63).toList())
    )

    // 1. 3D Elevated Road Shadow
    paths.forEach { p ->
        drawPath(p, Color(0x380F172A), style = Stroke(width = 86f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
    // 2. Crisp Bright White Highway Curb Rails
    paths.forEach { p ->
        drawPath(p, Color.White, style = Stroke(width = 76f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
    // 3. Soft Light-Cream Base Seam
    paths.forEach { p ->
        drawPath(p, Color(0xFFFEF9C3), style = Stroke(width = 62f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

private fun DrawScope.drawSegmentedBoardTile(
    tile: BoardTile,
    angleDeg: Float,
    w: Float,
    h: Float,
    isActive: Boolean,
    labelPaint: Paint
) {
    val cx = tile.normX * w
    val cy = tile.normY * h
    val isStop = tile.type in listOf(
        TileType.STOP_CAREER,
        TileType.STOP_MARRIAGE,
        TileType.STOP_HOUSE,
        TileType.STOP_FAMILY
    )
    val isEndpoint = tile.type == TileType.START || tile.type == TileType.RETIREMENT

    val fillColor = when (tile.type) {
        TileType.START -> Color(0xFF0EA5E9)
        TileType.PAYDAY -> Color(0xFF10B981)
        TileType.LIFE_EVENT -> when (tile.index % 5) {
            0 -> Color(0xFFEC4899) // Pink romance/life
            1 -> Color(0xFF0EA5E9) // Sky blue event
            else -> Color(0xFFFACC15) // Signature sunny yellow
        }
        TileType.STOP_CAREER,
        TileType.STOP_MARRIAGE,
        TileType.STOP_HOUSE,
        TileType.STOP_FAMILY -> Color(0xFFEF4444)
        TileType.RETIREMENT -> Color(0xFF8B5CF6)
    }

    if (isActive) {
        drawCircle(
            color = Color(0xFFFACC15).copy(alpha = 0.55f),
            radius = 54f,
            center = Offset(cx, cy)
        )
    }

    if (isStop || isEndpoint) {
        // Bold Upright Octagonal STOP / Endpoint Plaza Sign
        val r = if (isEndpoint) 44f else 40f
        val octWhite = buildOctagonPath(cx, cy, r + 5f)
        val octFill = buildOctagonPath(cx, cy, r)
        drawPath(octWhite, Color.White)
        drawPath(octFill, fillColor)

        labelPaint.color = android.graphics.Color.WHITE
        labelPaint.textSize = if (isEndpoint) 15f else 14f
        val topLabel = when (tile.type) {
            TileType.START -> "START"
            TileType.RETIREMENT -> "RETIRE"
            else -> "STOP"
        }
        val subLabel = when (tile.type) {
            TileType.STOP_CAREER -> "JOB"
            TileType.STOP_MARRIAGE -> "MARRY"
            TileType.STOP_HOUSE -> "HOME"
            TileType.STOP_FAMILY -> "KIDS"
            TileType.START -> "GO!"
            else -> "WIN!"
        }
        drawContext.canvas.nativeCanvas.drawText(topLabel, cx, cy - 2f, labelPaint)
        labelPaint.textSize = 11f
        drawContext.canvas.nativeCanvas.drawText(subLabel, cx, cy + 14f, labelPaint)
    } else {
        // Tangent-Aligned Seamless Segmented Road Tile Block
        val segW = 68f
        val segH = 54f
        withTransform({
            rotate(degrees = angleDeg, pivot = Offset(cx, cy))
        }) {
            drawRoundRect(
                color = Color.White,
                topLeft = Offset(cx - segW / 2f - 2.5f, cy - segH / 2f - 2.5f),
                size = Size(segW + 5f, segH + 5f),
                cornerRadius = CornerRadius(10f, 10f)
            )
            drawRoundRect(
                color = fillColor,
                topLeft = Offset(cx - segW / 2f, cy - segH / 2f),
                size = Size(segW, segH),
                cornerRadius = CornerRadius(8f, 8f)
            )
        }
        // Keep tile symbol crisp & readable upright
        val symbol = when (tile.type) {
            TileType.PAYDAY -> "PAY$"
            TileType.LIFE_EVENT -> if (tile.index % 5 == 0) "♥" else "★"
            else -> ""
        }
        labelPaint.color = if (fillColor == Color(0xFFFACC15)) android.graphics.Color.rgb(120, 53, 15) else android.graphics.Color.WHITE
        labelPaint.textSize = if (tile.type == TileType.PAYDAY) 13.5f else 18f
        drawContext.canvas.nativeCanvas.drawText(symbol, cx, cy + labelPaint.textSize * 0.35f, labelPaint)
    }
}

private fun buildOctagonPath(cx: Float, cy: Float, radius: Float): Path {
    return Path().apply {
        for (i in 0 until 8) {
            val angle = Math.toRadians(22.5 + i * 45.0)
            val px = cx + (radius * cos(angle)).toFloat()
            val py = cy + (radius * sin(angle)).toFloat()
            if (i == 0) moveTo(px, py) else lineTo(px, py)
        }
        close()
    }
}

private fun DrawScope.drawRedSuspensionBridge(cx: Float, cy: Float) {
    // Signature Bright Red Twin Arch Suspension Bridge (from Image 1!)
    val archPath = Path().apply {
        moveTo(cx - 74f, cy + 28f)
        quadraticTo(cx, cy - 52f, cx + 74f, cy + 28f)
    }
    drawPath(archPath, Color(0x280F172A), style = Stroke(width = 16f, cap = StrokeCap.Round))
    drawPath(archPath, Color(0xFFDC2626), style = Stroke(width = 12f, cap = StrokeCap.Round))
    drawPath(archPath, Color(0xFFFCA5A5), style = Stroke(width = 4f, cap = StrokeCap.Round))
}

private fun DrawScope.drawCenterBoardLogo(cx: Float, cy: Float, logoPaint: Paint) {
    val letters = listOf("R", "O", "A", "D")
    val colors = listOf(Color(0xFFEF4444), Color(0xFFF97316), Color(0xFF22C55E), Color(0xFF2563EB))
    val boxSize = 52f
    val gap = 8f
    val totalW = letters.size * (boxSize + gap) - gap
    val startX = cx - totalW / 2f

    drawRoundRect(Color(0x2E0F172A), Offset(startX - 20f, cy - 42f), Size(totalW + 40f, 114f), CornerRadius(24f, 24f))
    drawRoundRect(Color.White, Offset(startX - 24f, cy - 46f), Size(totalW + 48f, 114f), CornerRadius(24f, 24f))

    letters.forEachIndexed { idx, letter ->
        val bx = startX + idx * (boxSize + gap)
        val by = cy - 32f
        drawRoundRect(colors[idx], Offset(bx, by), Size(boxSize, boxSize), CornerRadius(13f, 13f))
        logoPaint.textSize = 33f
        logoPaint.color = android.graphics.Color.WHITE
        drawContext.canvas.nativeCanvas.drawText(letter, bx + boxSize / 2f, by + boxSize * 0.70f, logoPaint)
    }
    logoPaint.textSize = 19f
    logoPaint.color = android.graphics.Color.rgb(30, 41, 59)
    drawContext.canvas.nativeCanvas.drawText("OF FORTUNE", cx, cy + 50f, logoPaint)
}

private fun DrawScope.drawTabletopDeckProps(w: Float, h: Float, labelPaint: Paint) {
    fun drawCardDeck(x: Float, y: Float, accent: Color, title: String) {
        for (layer in 2 downTo 0) {
            drawRoundRect(Color(0x280F172A), Offset(x + layer * 3f + 3f, y + layer * 3f + 5f), Size(90f, 58f), CornerRadius(12f, 12f))
            drawRoundRect(Color.White, Offset(x + layer * 3f, y + layer * 3f), Size(90f, 58f), CornerRadius(12f, 12f))
        }
        drawRoundRect(accent, Offset(x + 6f, y + 6f), Size(78f, 46f), CornerRadius(8f, 8f), style = Stroke(width = 3f))
        labelPaint.color = android.graphics.Color.rgb(15, 23, 42)
        labelPaint.textSize = 13f
        drawContext.canvas.nativeCanvas.drawText(title, x + 45f, y + 34f, labelPaint)
    }
    drawCardDeck(w * 0.78f, h * 0.73f, Color(0xFF2563EB), "CAREER")
    drawCardDeck(w * 0.05f, h * 0.62f, Color(0xFFF59E0B), "DEEDS")
}

private fun DrawScope.drawLandmarkCalloutPins(w: Float, h: Float, labelPaint: Paint) {
    fun drawPin(cx: Float, cy: Float, borderColor: Color, badgeText: String) {
        val boxS = 54f
        // Pointer Triangle
        val pointer = Path().apply {
            moveTo(cx - 12f, cy - 8f)
            lineTo(cx + 12f, cy - 8f)
            lineTo(cx, cy + 8f)
            close()
        }
        drawPath(pointer, Color.White)
        // Outer white frame
        drawRoundRect(Color(0x300F172A), Offset(cx - boxS / 2f + 3f, cy - boxS - 4f), Size(boxS, boxS), CornerRadius(16f, 16f))
        drawRoundRect(Color.White, Offset(cx - boxS / 2f, cy - boxS - 6f), Size(boxS, boxS), CornerRadius(16f, 16f))
        drawRoundRect(borderColor, Offset(cx - boxS / 2f + 5f, cy - boxS - 1f), Size(boxS - 10f, boxS - 10f), CornerRadius(12f, 12f))
        labelPaint.color = android.graphics.Color.WHITE
        labelPaint.textSize = 13f
        drawContext.canvas.nativeCanvas.drawText(badgeText, cx, cy - boxS * 0.45f, labelPaint)
    }
    drawPin(w * 0.46f, h * 0.54f, Color(0xFF2563EB), "GRAD")
    drawPin(w * 0.88f, h * 0.37f, Color(0xFFEC4899), "LOVE")
    drawPin(w * 0.34f, h * 0.28f, Color(0xFFEF4444), "HOME")
    drawPin(w * 0.54f, h * 0.02f, Color(0xFF8B5CF6), "END")
}
