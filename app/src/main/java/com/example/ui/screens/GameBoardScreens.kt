package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.MusicOff
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.game.RoadOfFortuneBoard
import com.example.model.CareerOption
import com.example.model.EventCutsceneData
import com.example.model.GameMap
import com.example.model.HouseOption
import com.example.model.PathChoice
import com.example.model.PendingDecision
import com.example.model.PlayerState
import com.example.ui.components.ActionBannerBar
import com.example.ui.components.ConfettiOverlay
import com.example.ui.components.EventCutsceneOverlay
import com.example.ui.components.GameBoardCanvas
import com.example.ui.components.HexagonalActionBadge
import com.example.ui.components.LoadingSplashOverlay
import com.example.ui.components.PendingDecisionDialog
import com.example.ui.components.PlayerHudStrip
import com.example.ui.components.SpinWheel
import com.example.ui.components.TurnHistorySheet
import com.example.ui.threed.Board3DSceneryCache
import kotlin.math.roundToInt

@Composable
fun GameBoardScaffold(
    title: String,
    selectedMap: GameMap = GameMap.HAMILTON_OH,
    players: List<PlayerState>,
    currentTurnIndex: Int,
    lastSpin: Int,
    lastActionBanner: String,
    logs: List<String>,
    pendingDecision: PendingDecision?,
    activeCutscene: EventCutsceneData? = null,
    canSpinNow: Boolean,
    isSpinning: Boolean,
    isTurnAnimating: Boolean = false,
    waitingLabel: String,
    fastBotSpeed: Boolean,
    fastSpinTurbo: Boolean,
    isMuted: Boolean,
    isMusicMuted: Boolean = false,
    musicVolume: Float = 0.55f,
    confettiBurstId: Int,
    onBack: () -> Unit,
    onToggleFastBot: () -> Unit,
    onToggleTurbo: () -> Unit,
    onToggleMute: () -> Unit,
    onToggleMusicMute: () -> Unit = {},
    onMusicVolumeChange: (Float) -> Unit = {},
    onDismissCutscene: () -> Unit = {},
    onSpinStarted: () -> Unit,
    onSpinResult: (Int) -> Unit,
    onChooseStartPath: (PathChoice) -> Unit,
    onChooseCareer: (CareerOption) -> Unit,
    onMarriageSpinResult: (Int) -> Unit,
    onChooseHouse: (HouseOption?) -> Unit,
    onFamilySpinResult: (Int) -> Unit,
    onAcknowledgeEvent: () -> Unit,
    onChooseStockInvest: (Boolean, Int) -> Unit,
    onChooseNightSchool: (Boolean) -> Unit,
    onPlayerArrived: (String, Int) -> Unit = { _, _ -> }
) {
    BackHandler { onBack() }

    var showHistory by remember { mutableStateOf(false) }
    var showMusicPopover by remember { mutableStateOf(false) }
    var isBoardReady by remember { mutableStateOf(Board3DSceneryCache.isWarmedUp) }
    val activePlayer = players.getOrNull(currentTurnIndex)

    Box(modifier = Modifier.fillMaxSize()) {
        // Full-Screen Interactive 3D Tabletop World
        GameBoardCanvas(
            players = players,
            activePlayerIndex = currentTurnIndex,
            selectedMap = selectedMap,
            fastMode = fastSpinTurbo || fastBotSpeed,
            isTurnAnimating = isTurnAnimating || isSpinning,
            topHudClearance = 152.dp,
            bottomDockClearance = 154.dp,
            onPlayerArrived = onPlayerArrived,
            modifier = Modifier.fillMaxSize()
        )

        // Floating Top HUD Cluster
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    HexagonalActionBadge(
                        onClick = onBack,
                        size = 40.dp,
                        modifier = Modifier.testTag("game_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Leave match",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Surface(
                        color = Color(0xCC1D4ED8),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.85f)),
                        shadowElevation = 6.dp
                    ) {
                        Text(
                            text = "$title • ${selectedMap.displayName}",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(6.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    HexagonalActionBadge(
                        onClick = onToggleTurbo,
                        size = 38.dp,
                        fillColor = if (fastSpinTurbo) Color(0xFFF59E0B) else Color(0xFF1D4ED8),
                        modifier = Modifier.testTag("hud_turbo_toggle")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bolt,
                            contentDescription = "Toggle Turbo Spin animations",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    HexagonalActionBadge(
                        onClick = onToggleFastBot,
                        size = 38.dp,
                        fillColor = if (fastBotSpeed) Color(0xFF10B981) else Color(0xFF1D4ED8),
                        modifier = Modifier.testTag("hud_fast_bot_toggle")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Speed,
                            contentDescription = "Toggle fast bot speed",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    HexagonalActionBadge(
                        onClick = { showMusicPopover = !showMusicPopover },
                        size = 38.dp,
                        fillColor = if (isMusicMuted) Color(0xFF64748B) else Color(0xFF7C3AED),
                        modifier = Modifier.testTag("hud_music_toggle")
                    ) {
                        Icon(
                            imageVector = if (isMusicMuted) Icons.Rounded.MusicOff else Icons.Rounded.MusicNote,
                            contentDescription = if (isMusicMuted) "Music muted, open music controls" else "Open music volume controls",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    HexagonalActionBadge(
                        onClick = onToggleMute,
                        size = 38.dp,
                        fillColor = if (isMuted) Color(0xFF64748B) else Color(0xFF1D4ED8),
                        modifier = Modifier.testTag("hud_mute_toggle")
                    ) {
                        Icon(
                            imageVector = if (isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = if (isMuted) "Unmute sound effects" else "Mute sound effects",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    HexagonalActionBadge(
                        onClick = { showHistory = true },
                        size = 38.dp,
                        modifier = Modifier.testTag("hud_history_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = "Turn history log",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Compact Frosted Music Mute + Volume Slider Popover
            AnimatedVisibility(visible = showMusicPopover) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color(0xEBFFFFFF),
                    border = BorderStroke(2.dp, Color(0xFF7C3AED).copy(alpha = 0.85f)),
                    shadowElevation = 12.dp,
                    modifier = Modifier
                        .align(Alignment.End)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                        .widthIn(max = 310.dp)
                        .testTag("music_volume_popover")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        IconButton(
                            onClick = onToggleMusicMute,
                            modifier = Modifier
                                .size(38.dp)
                                .testTag("music_popover_mute_button")
                        ) {
                            Icon(
                                imageVector = if (isMusicMuted) Icons.Rounded.MusicOff else Icons.Rounded.MusicNote,
                                contentDescription = if (isMusicMuted) "Unmute background music" else "Mute background music",
                                tint = if (isMusicMuted) Color(0xFF64748B) else Color(0xFF7C3AED)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isMusicMuted) "Music Muted" else "Music Volume ${(musicVolume * 100).roundToInt()}%",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color(0xFF0F172A)
                            )
                            Slider(
                                value = if (isMusicMuted) 0f else musicVolume,
                                onValueChange = onMusicVolumeChange,
                                valueRange = 0f..1f,
                                colors = SliderDefaults.colors(
                                    thumbColor = Color(0xFF7C3AED),
                                    activeTrackColor = Color(0xFF7C3AED)
                                ),
                                modifier = Modifier.testTag("music_volume_slider")
                            )
                        }
                        IconButton(
                            onClick = { showMusicPopover = false },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Close music controls",
                                tint = Color(0xFF475569),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            PlayerHudStrip(
                players = players,
                currentTurnIndex = currentTurnIndex
            )

            ActionBannerBar(
                banner = lastActionBanner,
                lastSpin = lastSpin
            )
        }

        // Bottom-Right Floating Frosted Glassmorphism Spinner Dock with Spring Focus Scale
        val dockReady = canSpinNow && pendingDecision == null && activeCutscene == null
        val dockScale by animateFloatAsState(
            targetValue = if (dockReady) 1.0f else 0.94f,
            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
            label = "spinnerDockScale"
        )
        Surface(
            shape = RoundedCornerShape(30.dp),
            color = Color(0xE8FFFFFF),
            border = BorderStroke(2.5.dp, if (dockReady) Color(0xFF2563EB) else Color(0xFF94A3B8)),
            shadowElevation = 14.dp,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(end = 14.dp, bottom = 14.dp)
                .graphicsLayer {
                    scaleX = dockScale
                    scaleY = dockScale
                }
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(start = 16.dp, end = 10.dp, top = 8.dp, bottom = 8.dp)
            ) {
                Column(horizontalAlignment = Alignment.Start) {
                    Text(
                        text = if (canSpinNow && activeCutscene == null) "YOUR TURN!" else waitingLabel,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = if (canSpinNow && activeCutscene == null) Color(0xFF1D4ED8) else Color(0xFF475569)
                    )
                    if (activePlayer != null) {
                        val activeTile = RoadOfFortuneBoard.getTile(activePlayer.tileIndex)
                        Text(
                            text = "${activeTile.stage.label} • ${activePlayer.tileIndex + 1}/490",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFF64748B)
                        )
                    }
                }
                SpinWheel(
                    enabled = canSpinNow && pendingDecision == null && activeCutscene == null,
                    isSpinning = isSpinning,
                    onSpinStarted = onSpinStarted,
                    onSpinResult = onSpinResult,
                    wheelSize = 114.dp,
                    ctaLabel = if (fastSpinTurbo) "TURBO" else "SPIN",
                    turboMode = fastSpinTurbo
                )
            }
        }

        if (pendingDecision != null && activePlayer != null && activeCutscene == null) {
            PendingDecisionDialog(
                decision = pendingDecision,
                player = activePlayer,
                turboMode = fastSpinTurbo,
                onChooseStartPath = onChooseStartPath,
                onChooseCareer = onChooseCareer,
                onMarriageSpinResult = onMarriageSpinResult,
                onChooseHouse = onChooseHouse,
                onFamilySpinResult = onFamilySpinResult,
                onAcknowledgeEvent = onAcknowledgeEvent,
                onChooseStockInvest = onChooseStockInvest,
                onChooseNightSchool = onChooseNightSchool
            )
        }

        if (activeCutscene != null) {
            EventCutsceneOverlay(
                cutscene = activeCutscene,
                turboMode = fastSpinTurbo,
                onDismiss = onDismissCutscene
            )
        }

        if (showHistory) {
            TurnHistorySheet(
                logs = logs,
                onDismiss = { showHistory = false }
            )
        }

        ConfettiOverlay(burstId = confettiBurstId)

        LoadingSplashOverlay(
            visible = !isBoardReady,
            selectedMap = selectedMap,
            onLoaded = { isBoardReady = true }
        )
    }
}

