package com.example.ui.components

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.example.game.RoadOfFortuneBoard
import com.example.model.PlayerState
import com.example.ui.threed.Camera3D
import com.example.ui.threed.Scene3DCollector
import com.example.ui.threed.Vec3
import com.example.ui.threed.emitCar3D
import com.example.ui.threed.emitWorld3D
import com.example.ui.threed.projectCarBadgeOffset
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

private enum class CameraMode {
    AUTO_FOLLOW,
    OVERVIEW,
    FREE
}

@Composable
fun GameBoardCanvas(
    players: List<PlayerState>,
    activePlayerIndex: Int,
    modifier: Modifier = Modifier,
    fastMode: Boolean = false,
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
    var camDistance by remember { mutableFloatStateOf(490f) }
    var camPitch by remember { mutableFloatStateOf(42f) }
    var camYaw by remember { mutableFloatStateOf(-24f) }

    LaunchedEffect(activeTile.index, cameraMode) {
        when (cameraMode) {
            CameraMode.AUTO_FOLLOW -> {
                camTargetX = activeTile.worldX
                camTargetY = activeTile.worldY
                camTargetZ = activeTile.worldZ
                camDistance = 490f
                camPitch = 42f
                camYaw = -24f
            }
            CameraMode.OVERVIEW -> {
                camTargetX = 0f
                camTargetY = 0f
                camTargetZ = -40f
                camDistance = 2380f
                camPitch = 70f
                camYaw = -14f
            }
            CameraMode.FREE -> Unit
        }
    }

    val animCamX by animateFloatAsState(
        targetValue = camTargetX,
        animationSpec = spring(stiffness = 220f, dampingRatio = 0.88f),
        label = "cam3d_x"
    )
    val animCamY by animateFloatAsState(
        targetValue = camTargetY,
        animationSpec = spring(stiffness = 220f, dampingRatio = 0.88f),
        label = "cam3d_y"
    )
    val animCamZ by animateFloatAsState(
        targetValue = camTargetZ,
        animationSpec = spring(stiffness = 220f, dampingRatio = 0.88f),
        label = "cam3d_z"
    )
    val animDist by animateFloatAsState(
        targetValue = camDistance,
        animationSpec = spring(stiffness = 210f, dampingRatio = 0.88f),
        label = "cam3d_dist"
    )
    val animPitch by animateFloatAsState(
        targetValue = camPitch,
        animationSpec = spring(stiffness = 210f, dampingRatio = 0.88f),
        label = "cam3d_pitch"
    )
    val animYaw by animateFloatAsState(
        targetValue = camYaw,
        animationSpec = spring(stiffness = 210f, dampingRatio = 0.88f),
        label = "cam3d_yaw"
    )

    // Smoothly interpolate each player's 3D world position and road yaw
    val carStiffness = if (fastMode) 520f else 320f
    val animatedCarStates = players.map { player ->
        val tile = RoadOfFortuneBoard.getTile(player.tileIndex)
        val sameTilePlayers = players.filter { it.tileIndex == player.tileIndex }
        val slotIdx = sameTilePlayers.indexOfFirst { it.id == player.id }.coerceAtLeast(0)
        val lateralOffset = if (sameTilePlayers.size <= 1) 0f else ((slotIdx - (sameTilePlayers.size - 1) * 0.5f) * 20f)
        val targetX = tile.worldX + cos(tile.yawRad) * lateralOffset
        val targetZ = tile.worldZ - sin(tile.yawRad) * lateralOffset
        val targetY = tile.worldY + 5.5f

        val ax by animateFloatAsState(
            targetValue = targetX,
            animationSpec = spring(stiffness = carStiffness, dampingRatio = 0.82f),
            label = "car3d_x_${player.id}"
        )
        val ay by animateFloatAsState(
            targetValue = targetY,
            animationSpec = spring(stiffness = carStiffness, dampingRatio = 0.82f),
            label = "car3d_y_${player.id}"
        )
        val az by animateFloatAsState(
            targetValue = targetZ,
            animationSpec = spring(stiffness = carStiffness, dampingRatio = 0.82f),
            label = "car3d_z_${player.id}"
        )

        val dx = targetX - ax
        val dz = targetZ - az
        val distRemaining = hypot(dx, dz)
        val travelYaw = if (distRemaining > 2f) {
            atan2(dx.toDouble(), dz.toDouble()).toFloat()
        } else {
            tile.yawRad
        }
        val travelDist = hypot(ax, az)
        val wheelSpin = if (distRemaining > 1.5f) travelDist * 0.22f else 0f
        val bounceY = if (distRemaining > 2f) abs(sin(travelDist * 0.14f)) * 3.8f else 0f

        AnimatedCar3D(
            player = player,
            worldPos = Vec3(ax, ay, az),
            yawRad = travelYaw,
            wheelSpinRad = wheelSpin,
            bounceY = bounceY
        )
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
        val camera = remember(animCamX, animCamY, animCamZ, animYaw, animPitch, animDist, focalLength) {
            Camera3D(
                target = Vec3(animCamX, animCamY, animCamZ),
                yawDeg = animYaw,
                pitchDeg = animPitch,
                distance = animDist,
                focalLength = focalLength
            )
        }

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
            collector.emitWorld3D(activeTileIndex = activeTile.index, fastMode = fastMode)
            animatedCarStates.forEachIndexed { idx, car ->
                collector.emitCar3D(
                    worldPos = car.worldPos,
                    yawRad = car.yawRad,
                    player = car.player,
                    wheelSpinRad = car.wheelSpinRad,
                    bounceY = car.bounceY,
                    isHighlighted = idx == activePlayerIndex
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
        if (cameraMode != CameraMode.OVERVIEW || animDist < 1500f) {
            animatedCarStates.forEachIndexed { idx, car ->
                val badgePos = projectCarBadgeOffset(
                    camera = camera,
                    worldPos = car.worldPos,
                    bounceY = car.bounceY,
                    halfW = halfW,
                    halfH = halfH
                )
                if (badgePos != null && badgePos.y > topClearancePx * 0.65f && badgePos.y < viewportH - 36f) {
                    val isCurrent = idx == activePlayerIndex
                    Surface(
                        color = if (isCurrent) car.player.carColorEnum.primaryColor else Color(0xEB0F172A),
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
                            text = car.player.name.take(10),
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }

        // Bottom-Left Hexagonal 3D Camera Controls (Bird's-Eye Overview & Follow Active Car)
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
                    contentDescription = "Toggle Bird's-Eye Overview",
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }

            HexagonalActionBadge(
                onClick = {
                    cameraMode = CameraMode.AUTO_FOLLOW
                    camTargetX = activeTile.worldX
                    camTargetY = activeTile.worldY
                    camTargetZ = activeTile.worldZ
                    camDistance = 490f
                    camPitch = 42f
                    camYaw = -24f
                },
                fillColor = if (cameraMode == CameraMode.AUTO_FOLLOW) Color(0xFF2563EB) else Color(0xFF0284C7),
                modifier = Modifier.testTag("recenter_board_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.CenterFocusStrong,
                    contentDescription = "Follow active car",
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

private data class AnimatedCar3D(
    val player: PlayerState,
    val worldPos: Vec3,
    val yawRad: Float,
    val wheelSpinRad: Float,
    val bounceY: Float
)
