package com.example.ui.components

import android.graphics.Paint
import android.graphics.Typeface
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
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import com.example.game.GameEngine
import com.example.game.RoadOfFortuneBoard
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
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

private enum class CameraMode {
    AUTO_FOLLOW,
    OVERVIEW,
    FREE
}

private class CarMotionState(
    var x: Float,
    var y: Float,
    var z: Float,
    var yawRad: Float,
    var wheelSpinRad: Float = 0f,
    var bounceY: Float = 0f,
    var rollRad: Float = 0f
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
    fastMode: Boolean = false,
    isTurnAnimating: Boolean = false,
    topHudClearance: Dp = 150.dp,
    bottomDockClearance: Dp = 150.dp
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
    var camDistance by remember { mutableFloatStateOf(440f) }
    var camPitch by remember { mutableFloatStateOf(38f) }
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

    // Smooth per-player 3D kinematic states & floating 3D cash popups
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

    // 60fps simulation loop for smooth chase camera lerp, cornering car tilt, wheel spin, water ripples & cash popups
    LaunchedEffect(Unit) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { now ->
                val dt = if (lastNanos == 0L) 0.016f else ((now - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                lastNanos = now
                animTimeSec += dt

                // 1. Update each car's 3D position, tangent yaw, cornering roll, and wheel spin
                val carLerpRate = if (fastMode) 16f else 10f
                val alphaCar = 1f - exp(-carLerpRate * dt)

                players.forEach { player ->
                    val tile = RoadOfFortuneBoard.getTile(player.tileIndex)
                    val sameTilePlayers = players.filter { it.tileIndex == player.tileIndex }
                    val slotIdx = sameTilePlayers.indexOfFirst { it.id == player.id }.coerceAtLeast(0)
                    val lateralOffset = if (sameTilePlayers.size <= 1) 0f else ((slotIdx - (sameTilePlayers.size - 1) * 0.5f) * 20f)
                    val targetX = tile.worldX + cos(tile.yawRad) * lateralOffset
                    val targetZ = tile.worldZ - sin(tile.yawRad) * lateralOffset
                    val targetY = tile.worldY + 5.5f

                    val st = carStates.getOrPut(player.id) {
                        CarMotionState(targetX, targetY, targetZ, tile.yawRad)
                    }

                    val dx = targetX - st.x
                    val dz = targetZ - st.z
                    val distRemaining = hypot(dx, dz)

                    val stepX = dx * alphaCar
                    val stepZ = dz * alphaCar
                    st.x += stepX
                    st.y += (targetY - st.y) * alphaCar
                    st.z += stepZ

                    val targetYaw = if (distRemaining > 3f) {
                        atan2(dx.toDouble(), dz.toDouble()).toFloat()
                    } else {
                        tile.yawRad
                    }
                    val yawDelta = shortestAngleRad(st.yawRad, targetYaw)
                    st.yawRad = wrapRad(st.yawRad + yawDelta * (1f - exp(-11f * dt)))

                    val speed = hypot(stepX, stepZ) / dt
                    if (distRemaining > 1.5f) {
                        st.wheelSpinRad += speed * dt * 0.11f
                        st.bounceY = abs(sin(st.wheelSpinRad * 0.7f)) * 3.6f
                        st.rollRad = (yawDelta * 0.55f).coerceIn(-0.18f, 0.18f)
                    } else {
                        st.bounceY *= (1f - exp(-12f * dt)).let { 1f - it }
                        st.rollRad *= (1f - exp(-10f * dt)).let { 1f - it }
                    }
                }

                // 2. Smooth Chase / Isometric / Overview Camera Tracking
                val activeSt = activePlayer?.let { carStates[it.id] }
                val camAlpha = 1f - exp(-5.8f * dt)
                when (cameraMode) {
                    CameraMode.AUTO_FOLLOW -> {
                        val tx = activeSt?.x ?: activeTile.worldX
                        val ty = activeSt?.y ?: activeTile.worldY
                        val tz = activeSt?.z ?: activeTile.worldZ
                        val carYawDeg = Math.toDegrees((activeSt?.yawRad ?: activeTile.yawRad).toDouble()).toFloat()
                        val targetChaseYaw = carYawDeg + 24f

                        camTargetX += (tx - camTargetX) * camAlpha
                        camTargetY += (ty - camTargetY) * camAlpha
                        camTargetZ += (tz - camTargetZ) * camAlpha
                        camYaw += shortestAngleDeg(camYaw, targetChaseYaw) * (1f - exp(-3.8f * dt))
                        camPitch += (38f - camPitch) * camAlpha
                        camDistance += (445f - camDistance) * camAlpha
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
                    colors = listOf(Color(0xFF0EA5E9), Color(0xFF38BDF8), Color(0xFFBAE6FD))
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
                activeTileIndex = activeTile.index,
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
                    rollRad = st?.rollRad ?: 0f
                )
            }
            collector.flushToCanvas(
                canvas = drawContext.canvas.nativeCanvas,
                fillPaint = fillPaint,
                strokePaint = strokePaint,
                textPaint = labelPaint
            )
        }

        // Crisp Compose floating player name badges anchored right above each 3D car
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
                    Surface(
                        color = if (isCurrent) player.carColorEnum.primaryColor else Color(0xEB0F172A),
                        shape = RoundedCornerShape(10.dp),
                        shadowElevation = 5.dp,
                        modifier = Modifier.offset {
                            IntOffset(
                                (badgePos.x - 36.dp.toPx()).roundToInt(),
                                (badgePos.y - 24.dp.toPx()).roundToInt()
                            )
                        }
                    ) {
                        Text(
                            text = player.name.take(10),
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }

        // Floating 3D Cash Popups (+$80,000 / -$15,000) above the car
        popups.forEach { popup ->
            val progress = (popup.ageSec / 1.75f).coerceIn(0f, 1f)
            val liftY = progress * 58f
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
                    color = if (isPositive) Color(0xFF16A34A) else Color(0xFFDC2626),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(2.dp, Color.White),
                    shadowElevation = 8.dp,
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
