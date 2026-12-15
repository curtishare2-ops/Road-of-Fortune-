package com.example.ui.components

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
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
import com.example.audio.SoundEffects
import com.example.game.GameEngine
import com.example.game.RoadOfFortuneBoard
import com.example.model.GameMap
import com.example.model.PlayerState
import com.example.ui.threed.Camera3D
import com.example.ui.threed.Scene3DCollector
import com.example.ui.threed.Vec3
import com.example.ui.threed.emitCar3D
import com.example.ui.threed.emitWorld3D
import com.example.ui.threed.projectCarBadgeOffset
import com.example.ui.threed.projectFloatingPopupOffset
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin

private enum class CameraMode {
    AUTO_FOLLOW,
    OVERVIEW,
    FREE
}

private class CarMotionState(
    var logicalTileIndex: Int,
    var route: List<Int>,
    var visualProgress: Float,
    var lastTickStep: Int,
    var arrivalNotifiedTile: Int,
    var x: Float,
    var y: Float,
    var z: Float,
    var yawRad: Float,
    var wheelSpinRad: Float = 0f,
    var bounceY: Float = 0f,
    var rollRad: Float = 0f,
    var steerRad: Float = 0f
)

private data class FloatingCashPopup(
    val id: Long,
    val amount: Int,
    val worldPos: Vec3,
    val ageSec: Float = 0f
)

@Composable
fun GameBoardCanvas(
    players: List<PlayerState>,
    activePlayerIndex: Int,
    modifier: Modifier = Modifier,
    selectedMap: GameMap = GameMap.HAMILTON_OH,
    fastMode: Boolean = false,
    isTurnAnimating: Boolean = false,
    topHudClearance: Dp = 150.dp,
    bottomDockClearance: Dp = 150.dp,
    onPlayerArrived: (String, Int) -> Unit = { _, _ -> }
) {
    val tiles = RoadOfFortuneBoard.tiles
    val activePlayer = players.getOrNull(activePlayerIndex)
    val activeTile = activePlayer?.let { RoadOfFortuneBoard.getTile(it.tileIndex) } ?: tiles.first()

    val latestPlayers by rememberUpdatedState(players)
    val latestActivePlayer by rememberUpdatedState(activePlayer)
    val latestFastMode by rememberUpdatedState(fastMode)
    val latestOnPlayerArrived by rememberUpdatedState(onPlayerArrived)

    val context = LocalContext.current
    val density = LocalDensity.current
    val topClearancePx = with(density) { topHudClearance.toPx() }
    val dockClearancePx = with(density) { bottomDockClearance.toPx() }

    val fredokaTypeface = remember(context) {
        ResourcesCompat.getFont(context, R.font.fredoka)
            ?: Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }

    val fillPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
        }
    }
    val strokePaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeJoin = Paint.Join.ROUND
            strokeCap = Paint.Cap.ROUND
        }
    }
    val labelPaint = remember(fredokaTypeface) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(fredokaTypeface, Typeface.BOLD)
            isSubpixelText = true
        }
    }

    var cameraMode by remember { mutableStateOf(CameraMode.AUTO_FOLLOW) }
    var camTargetX by remember { mutableFloatStateOf(activeTile.worldX) }
    var camTargetY by remember { mutableFloatStateOf(activeTile.worldY) }
    var camTargetZ by remember { mutableFloatStateOf(activeTile.worldZ) }
    var camDistance by remember { mutableFloatStateOf(435f) }
    var camPitch by remember { mutableFloatStateOf(37f) }
    var camYaw by remember {
        mutableFloatStateOf(Math.toDegrees(activeTile.yawRad.toDouble()).toFloat() + 24f)
    }
    var animTimeSec by remember { mutableFloatStateOf(0f) }

    // Automatically snap back from Overview / Free inspection to Chase Camera when spin or drive begins
    LaunchedEffect(isTurnAnimating) {
        if (isTurnAnimating && cameraMode != CameraMode.AUTO_FOLLOW) {
            cameraMode = CameraMode.AUTO_FOLLOW
        }
    }

    // Smooth per-player 3D spline kinematic states & floating 3D cash popups
    val carStates = remember { mutableStateMapOf<String, CarMotionState>() }
    val previousCash = remember { mutableStateMapOf<String, Int>() }
    val popups = remember { mutableStateListOf<FloatingCashPopup>() }
    var nextPopupId by remember { mutableStateOf(1L) }

    LaunchedEffect(players) {
        players.forEach { p ->
            val prev = previousCash[p.id]
            if (prev != null && prev != p.cash) {
                val delta = p.cash - prev
                val tile = RoadOfFortuneBoard.getTile(p.tileIndex)
                popups += FloatingCashPopup(
                    id = nextPopupId++,
                    amount = delta,
                    worldPos = Vec3(tile.worldX, tile.worldY + 34f, tile.worldZ)
                )
            }
            previousCash[p.id] = p.cash
        }
    }

    // 60fps simulation loop using rememberUpdatedState so live player tileIndex changes always animate
    LaunchedEffect(Unit) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { now ->
                val dt = if (lastNanos == 0L) 0.016f else ((now - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                lastNanos = now
                animTimeSec += dt

                val curPlayers = latestPlayers
                val curActivePlayer = latestActivePlayer
                val isFast = latestFastMode

                // Prune cars that are no longer in the active match
                val activeIds = curPlayers.mapTo(HashSet(curPlayers.size)) { it.id }
                val staleKeys = carStates.keys.filter { it !in activeIds }
                staleKeys.forEach { carStates.remove(it) }

                // 1. Update each car's 3D Catmull-Rom spline motion, wheel spin, suspension bounce, & cornering tilt
                val tilesPerSec = if (isFast) 16.0f else 7.2f
                val alphaSettle = 1f - exp(-12f * dt)

                curPlayers.forEach { player ->
                    val destTile = RoadOfFortuneBoard.getTile(player.tileIndex)
                    val sameTilePlayers = curPlayers.filter { it.tileIndex == player.tileIndex }
                    val slotIdx = sameTilePlayers.indexOfFirst { it.id == player.id }.coerceAtLeast(0)
                    val lateralOffset = if (sameTilePlayers.size <= 1) {
                        0f
                    } else {
                        ((slotIdx - (sameTilePlayers.size - 1) * 0.5f) * 20f)
                    }

                    val parkedX = destTile.worldX + cos(destTile.yawRad) * lateralOffset
                    val parkedZ = destTile.worldZ - sin(destTile.yawRad) * lateralOffset
                    val parkedY = destTile.worldY + 5.5f

                    val st = carStates.getOrPut(player.id) {
                        CarMotionState(
                            logicalTileIndex = player.tileIndex,
                            route = listOf(player.tileIndex),
                            visualProgress = 0f,
                            lastTickStep = 0,
                            arrivalNotifiedTile = player.tileIndex,
                            x = parkedX,
                            y = parkedY,
                            z = parkedZ,
                            yawRad = destTile.yawRad
                        )
                    }

                    if (player.tileIndex != st.logicalTileIndex) {
                        val currentTileOnRoute = st.route.getOrElse(
                            floor(st.visualProgress).toInt().coerceIn(0, (st.route.size - 1).coerceAtLeast(0))
                        ) { st.logicalTileIndex }

                        // If a new match reset the player to tile 0, snap cleanly instead of driving backwards
                        if (player.tileIndex == 0 && currentTileOnRoute > 2) {
                            st.logicalTileIndex = 0
                            st.route = listOf(0)
                            st.visualProgress = 0f
                            st.lastTickStep = 0
                            st.arrivalNotifiedTile = 0
                            st.x = parkedX
                            st.y = parkedY
                            st.z = parkedZ
                            st.yawRad = destTile.yawRad
                            st.bounceY = 0f
                            st.rollRad = 0f
                        } else {
                            val builtRoute = RoadOfFortuneBoard.buildTileRoute(
                                fromTile = currentTileOnRoute,
                                toTile = player.tileIndex,
                                pathChoice = player.pathChoiceEnum
                            )
                            if (builtRoute.size == 2 && abs(builtRoute[1] - builtRoute[0]) > 25) {
                                // Large teleport/resync jump
                                st.logicalTileIndex = player.tileIndex
                                st.route = listOf(player.tileIndex)
                                st.visualProgress = 0f
                                st.lastTickStep = 0
                                st.arrivalNotifiedTile = player.tileIndex
                                st.x = parkedX
                                st.y = parkedY
                                st.z = parkedZ
                                st.yawRad = destTile.yawRad
                                latestOnPlayerArrived(player.id, player.tileIndex)
                            } else {
                                st.logicalTileIndex = player.tileIndex
                                st.route = builtRoute
                                st.visualProgress = 0f
                                st.lastTickStep = 0
                                st.arrivalNotifiedTile = -1
                            }
                        }
                    }

                    val maxProg = (st.route.size - 1).coerceAtLeast(0).toFloat()
                    if (st.visualProgress < maxProg - 0.001f && st.route.size >= 2) {
                        val prevProg = st.visualProgress
                        val nextProg = (prevProg + tilesPerSec * dt).coerceAtMost(maxProg)
                        val deltaProg = nextProg - prevProg
                        st.visualProgress = nextProg

                        val curStep = floor(nextProg).toInt()
                        if (curStep > st.lastTickStep) {
                            st.lastTickStep = curStep
                            SoundEffects.playWheelTick()
                        }

                        val sample = RoadOfFortuneBoard.sampleRouteTransform(st.route, nextProg)
                        val settleFraction = ((nextProg - (maxProg - 0.85f)) / 0.85f).coerceIn(0f, 1f)
                        val drivingLat = lateralOffset * settleFraction
                        val targetX = sample.x + cos(sample.yawRad) * drivingLat
                        val targetZ = sample.z - sin(sample.yawRad) * drivingLat
                        val targetY = sample.y + 5.5f

                        st.x += (targetX - st.x) * (1f - exp(-22f * dt))
                        st.y += (targetY - st.y) * (1f - exp(-22f * dt))
                        st.z += (targetZ - st.z) * (1f - exp(-22f * dt))

                        val yawDelta = shortestAngleRad(st.yawRad, sample.yawRad)
                        st.yawRad = wrapRad(st.yawRad + yawDelta * (1f - exp(-16f * dt)))

                        st.wheelSpinRad += deltaProg * 3.8f
                        st.bounceY = abs(sin(st.wheelSpinRad * 0.85f)) * 3.2f
                        st.rollRad = (yawDelta * 0.65f).coerceIn(-0.18f, 0.18f)
                        st.steerRad = (yawDelta * 1.6f).coerceIn(-0.48f, 0.48f)

                        if (nextProg >= maxProg - 0.001f && st.arrivalNotifiedTile != st.logicalTileIndex) {
                            st.visualProgress = maxProg
                            st.arrivalNotifiedTile = st.logicalTileIndex
                            latestOnPlayerArrived(player.id, st.logicalTileIndex)
                        }
                    } else {
                        // Parked at destination tile
                        st.x += (parkedX - st.x) * alphaSettle
                        st.y += (parkedY - st.y) * alphaSettle
                        st.z += (parkedZ - st.z) * alphaSettle
                        val yawDelta = shortestAngleRad(st.yawRad, destTile.yawRad)
                        st.yawRad = wrapRad(st.yawRad + yawDelta * alphaSettle)
                        st.bounceY *= (1f - alphaSettle)
                        st.rollRad *= (1f - alphaSettle)
                        st.steerRad *= (1f - alphaSettle)

                        if (st.arrivalNotifiedTile != st.logicalTileIndex) {
                            st.arrivalNotifiedTile = st.logicalTileIndex
                            latestOnPlayerArrived(player.id, st.logicalTileIndex)
                        }
                    }
                }

                // 2. Smooth Chase / Overview Camera Tracking
                val activeSt = curActivePlayer?.let { carStates[it.id] }
                val activeFallbackTile = curActivePlayer?.let { RoadOfFortuneBoard.getTile(it.tileIndex) } ?: tiles.first()
                val camAlpha = 1f - exp(-6.2f * dt)
                when (cameraMode) {
                    CameraMode.AUTO_FOLLOW -> {
                        val tx = activeSt?.x ?: activeFallbackTile.worldX
                        val ty = activeSt?.y ?: activeFallbackTile.worldY
                        val tz = activeSt?.z ?: activeFallbackTile.worldZ
                        val carYawDeg = Math.toDegrees((activeSt?.yawRad ?: activeFallbackTile.yawRad).toDouble()).toFloat()
                        val targetChaseYaw = carYawDeg + 22f

                        camTargetX += (tx - camTargetX) * camAlpha
                        camTargetY += (ty - camTargetY) * camAlpha
                        camTargetZ += (tz - camTargetZ) * camAlpha
                        camYaw += shortestAngleDeg(camYaw, targetChaseYaw) * (1f - exp(-4.2f * dt))
                        camPitch += (37f - camPitch) * camAlpha
                        camDistance += (435f - camDistance) * camAlpha
                    }
                    CameraMode.OVERVIEW -> {
                        camTargetX += (0f - camTargetX) * camAlpha
                        camTargetY += (0f - camTargetY) * camAlpha
                        camTargetZ += (-40f - camTargetZ) * camAlpha
                        camYaw += shortestAngleDeg(camYaw, -14f) * camAlpha
                        camPitch += (70f - camPitch) * camAlpha
                        camDistance += (2380f - camDistance) * camAlpha
                    }
                    CameraMode.FREE -> Unit
                }

                // 3. Advance & prune floating 3D cash popups
                for (i in popups.lastIndex downTo 0) {
                    val item = popups[i]
                    val nextAge = item.ageSec + dt
                    if (nextAge >= 1.75f) {
                        popups.removeAt(i)
                    } else {
                        popups[i] = item.copy(ageSec = nextAge)
                    }
                }
            }
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF0284C7), Color(0xFF38BDF8), Color(0xFFE0F2FE))
                )
            )
    ) {
        val viewportW = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val viewportH = constraints.maxHeight.toFloat().coerceAtLeast(1f)
        val openHeight = (viewportH - topClearancePx - dockClearancePx).coerceAtLeast(viewportH * 0.4f)
        val visibleCenterY = topClearancePx + openHeight * 0.5f

        val focalLength = (minOf(viewportW, viewportH) * 1.18f).coerceAtLeast(540f)
        val camera = Camera3D(
            target = Vec3(camTargetX, camTargetY, camTargetZ),
            yawDeg = camYaw,
            pitchDeg = camPitch,
            distance = camDistance,
            focalLength = focalLength
        )

        val halfW = viewportW * 0.5f
        val halfH = visibleCenterY

        // Highlight the exact tile the active car is visually passing over
        val activeCarSt = activePlayer?.let { carStates[it.id] }
        val visualActiveTileIndex = if (activeCarSt != null && activeCarSt.route.isNotEmpty()) {
            val idx = floor(activeCarSt.visualProgress).toInt().coerceIn(0, activeCarSt.route.lastIndex)
            activeCarSt.route[idx]
        } else {
            activeTile.index
        }

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        cameraMode = CameraMode.FREE
                        val nextDist = (camDistance / zoom).coerceIn(250f, 2800f)
                        camDistance = nextDist
                        val panScale = nextDist / 720f
                        val yawRad = Math.toRadians(camYaw.toDouble()).toFloat()
                        val rightX = cos(yawRad)
                        val rightZ = -sin(yawRad)
                        val fwdX = sin(yawRad)
                        val fwdZ = cos(yawRad)
                        camTargetX = (camTargetX - (pan.x * rightX - pan.y * fwdX) * panScale)
                            .coerceIn(-1350f, 1350f)
                        camTargetZ = (camTargetZ - (pan.x * rightZ - pan.y * fwdZ) * panScale)
                            .coerceIn(-1350f, 1350f)
                        camTargetY = RoadOfFortuneBoard.terrainHeight(camTargetX, camTargetZ)
                    }
                }
        ) {
            val collector = Scene3DCollector(camera = camera, halfW = halfW, halfH = halfH)
            collector.emitWorld3D(
                activeTileIndex = visualActiveTileIndex,
                fastMode = fastMode,
                animTimeSec = animTimeSec
            )
            players.forEachIndexed { idx, player ->
                val tile = RoadOfFortuneBoard.getTile(player.tileIndex)
                val st = carStates[player.id]
                val pos = if (st != null) Vec3(st.x, st.y, st.z) else Vec3(tile.worldX, tile.worldY + 5.5f, tile.worldZ)
                collector.emitCar3D(
                    worldPos = pos,
                    yawRad = st?.yawRad ?: tile.yawRad,
                    player = player,
                    wheelSpinRad = st?.wheelSpinRad ?: 0f,
                    bounceY = st?.bounceY ?: 0f,
                    isHighlighted = idx == activePlayerIndex,
                    rollRad = st?.rollRad ?: 0f,
                    steerRad = st?.steerRad ?: 0f,
                    animTimeSec = animTimeSec,
                    playerSeed = idx
                )
            }
            collector.flushToCanvas(
                canvas = drawContext.canvas.nativeCanvas,
                fillPaint = fillPaint,
                strokePaint = strokePaint,
                textPaint = labelPaint
            )
        }

        // Soft Cinema Edge Vignette Overlay for AAA Polish
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.Transparent,
                            Color(0x280F172A)
                        ),
                        radius = maxOf(viewportW, viewportH) * 0.78f
                    )
                )
        )

        // Sleek Frosted Glassmorphism Floating Player Name Badges anchored above each 3D car
        if (cameraMode != CameraMode.OVERVIEW || camDistance < 1500f) {
            players.forEachIndexed { idx, player ->
                val tile = RoadOfFortuneBoard.getTile(player.tileIndex)
                val st = carStates[player.id]
                val pos = if (st != null) Vec3(st.x, st.y, st.z) else Vec3(tile.worldX, tile.worldY + 5.5f, tile.worldZ)
                val badgePos = projectCarBadgeOffset(
                    camera = camera,
                    worldPos = pos,
                    bounceY = st?.bounceY ?: 0f,
                    halfW = halfW,
                    halfH = halfH
                )
                if (badgePos != null && badgePos.y > topClearancePx * 0.65f && badgePos.y < viewportH - 36f) {
                    val isCurrent = idx == activePlayerIndex
                    val scale by animateFloatAsState(
                        targetValue = if (isCurrent) 1.06f else 0.94f,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                        label = "badgeScale"
                    )
                    Surface(
                        color = if (isCurrent) {
                            player.carColorEnum.primaryColor.copy(alpha = 0.88f)
                        } else {
                            Color(0xBA0F172A)
                        },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.2.dp, Color.White.copy(alpha = if (isCurrent) 0.88f else 0.45f)),
                        shadowElevation = 6.dp,
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    (badgePos.x - 36.dp.toPx()).roundToInt(),
                                    (badgePos.y - 24.dp.toPx()).roundToInt()
                                )
                            }
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                            }
                    ) {
                        Text(
                            text = player.name.take(10),
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.5.dp)
                        )
                    }
                }
            }
        }

        // Floating 3D Cash Popups (+$80,000 / -$15,000) above the car
        popups.forEach { popup ->
            val progress = (popup.ageSec / 1.75f).coerceIn(0f, 1f)
            val liftY = progress * 60f
            val alpha = if (progress < 0.7f) 1f else ((1f - progress) / 0.3f).coerceIn(0f, 1f)
            val screenPos = projectFloatingPopupOffset(
                camera = camera,
                worldPos = popup.worldPos,
                liftY = liftY,
                halfW = halfW,
                halfH = halfH
            )
            if (screenPos != null) {
                val isPositive = popup.amount >= 0
                val label = if (isPositive) {
                    "+${GameEngine.formatMoney(popup.amount)}"
                } else {
                    GameEngine.formatMoney(popup.amount)
                }
                Surface(
                    color = if (isPositive) Color(0xE016A34A) else Color(0xE0DC2626),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.8.dp, Color.White.copy(alpha = 0.9f)),
                    shadowElevation = 10.dp,
                    modifier = Modifier
                        .alpha(alpha)
                        .offset {
                            IntOffset(
                                (screenPos.x - 44.dp.toPx()).roundToInt(),
                                (screenPos.y - 18.dp.toPx()).roundToInt()
                            )
                        }
                ) {
                    Text(
                        text = label,
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }

        // Bottom-Left Hexagonal 3D Camera Controls (Free Overview / Map Toggle & Follow Chase Car)
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(start = 14.dp, bottom = 18.dp)
        ) {
            HexagonalActionBadge(
                onClick = {
                    cameraMode = if (cameraMode == CameraMode.OVERVIEW) {
                        CameraMode.AUTO_FOLLOW
                    } else {
                        CameraMode.OVERVIEW
                    }
                },
                fillColor = if (cameraMode == CameraMode.OVERVIEW) Color(0xFF10B981) else Color(0xFF1D4ED8),
                modifier = Modifier.testTag("overview_board_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Map,
                    contentDescription = "Toggle Free Overview / Map",
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }

            HexagonalActionBadge(
                onClick = {
                    cameraMode = CameraMode.AUTO_FOLLOW
                },
                fillColor = if (cameraMode == CameraMode.AUTO_FOLLOW) Color(0xFF2563EB) else Color(0xFF0284C7),
                modifier = Modifier.testTag("recenter_board_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.CenterFocusStrong,
                    contentDescription = "Chase active car",
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

private fun shortestAngleDeg(fromDeg: Float, toDeg: Float): Float {
    var diff = (toDeg - fromDeg) % 360f
    if (diff > 180f) diff -= 360f
    if (diff < -180f) diff += 360f
    return diff
}

private fun shortestAngleRad(fromRad: Float, toRad: Float): Float {
    val twoPi = (2.0 * PI).toFloat()
    var diff = (toRad - fromRad) % twoPi
    if (diff > PI.toFloat()) diff -= twoPi
    if (diff < -PI.toFloat()) diff += twoPi
    return diff
}

private fun wrapRad(angle: Float): Float {
    val twoPi = (2.0 * PI).toFloat()
    var a = angle % twoPi
    if (a > PI.toFloat()) a -= twoPi
    if (a < -PI.toFloat()) a += twoPi
    return a
}
