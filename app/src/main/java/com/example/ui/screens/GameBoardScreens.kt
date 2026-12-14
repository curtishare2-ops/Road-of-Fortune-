package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.game.RoadOfFortuneBoard
import com.example.model.CareerOption
import com.example.model.HouseOption
import com.example.model.PathChoice
import com.example.model.PendingDecision
import com.example.model.PlayerState
import com.example.ui.components.ActionBannerBar
import com.example.ui.components.ConfettiOverlay
import com.example.ui.components.GameBoardCanvas
import com.example.ui.components.HexagonalActionBadge
import com.example.ui.components.PendingDecisionDialog
import com.example.ui.components.PlayerHudStrip
import com.example.ui.components.SpinWheel
import com.example.ui.components.TurnHistorySheet

@Composable
fun GameBoardScaffold(
    title: String,
    players: List<PlayerState>,
    currentTurnIndex: Int,
    lastSpin: Int,
    lastActionBanner: String,
    logs: List<String>,
    pendingDecision: PendingDecision?,
    canSpinNow: Boolean,
    isSpinning: Boolean,
    waitingLabel: String,
    fastBotSpeed: Boolean,
    fastSpinTurbo: Boolean,
    isMuted: Boolean,
    confettiBurstId: Int,
    onBack: () -> Unit,
    onToggleFastBot: () -> Unit,
    onToggleTurbo: () -> Unit,
    onToggleMute: () -> Unit,
    onSpinStarted: () -> Unit,
    onSpinResult: (Int) -> Unit,
    onChooseStartPath: (PathChoice) -> Unit,
    onChooseCareer: (CareerOption) -> Unit,
    onMarriageSpinResult: (Int) -> Unit,
    onChooseHouse: (HouseOption?) -> Unit,
    onFamilySpinResult: (Int) -> Unit,
    onAcknowledgeEvent: () -> Unit,
    onChooseStockInvest: (Boolean, Int) -> Unit,
    onChooseNightSchool: (Boolean) -> Unit
) {
    BackHandler { onBack() }

    var showHistory by remember { mutableStateOf(false) }
    val activePlayer = players.getOrNull(currentTurnIndex)

    Box(modifier = Modifier.fillMaxSize()) {
        // Full-Screen Interactive 3D Tabletop World
        GameBoardCanvas(
            players = players,
            activePlayerIndex = currentTurnIndex,
            fastMode = fastSpinTurbo || fastBotSpeed,
            topHudClearance = 152.dp,
            bottomDockClearance = 154.dp,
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
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HexagonalActionBadge(
                        onClick = onBack,
                        size = 44.dp,
                        modifier = Modifier.testTag("game_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Leave match",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Surface(
                        color = Color(0xFF1D4ED8),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.5.dp, Color.White),
                        shadowElevation = 4.dp
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    HexagonalActionBadge(
                        onClick = onToggleTurbo,
                        size = 42.dp,
                        fillColor = if (fastSpinTurbo) Color(0xFFF59E0B) else Color(0xFF1D4ED8),
                        modifier = Modifier.testTag("hud_turbo_toggle")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bolt,
                            contentDescription = "Toggle Turbo Spin animations",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    HexagonalActionBadge(
                        onClick = onToggleFastBot,
                        size = 42.dp,
                        fillColor = if (fastBotSpeed) Color(0xFF10B981) else Color(0xFF1D4ED8),
                        modifier = Modifier.testTag("hud_fast_bot_toggle")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Speed,
                            contentDescription = "Toggle fast bot speed",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    HexagonalActionBadge(
                        onClick = onToggleMute,
                        size = 42.dp,
                        fillColor = if (isMuted) Color(0xFF64748B) else Color(0xFF1D4ED8),
                        modifier = Modifier.testTag("hud_mute_toggle")
                    ) {
                        Icon(
                            imageVector = if (isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = if (isMuted) "Unmute sound" else "Mute sound",
                            tint = Color.White,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    HexagonalActionBadge(
                        onClick = { showHistory = true },
                        size = 42.dp,
                        modifier = Modifier.testTag("hud_history_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = "Turn history log",
                            tint = Color.White,
                            modifier = Modifier.size(19.dp)
                        )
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

        // Bottom-Right Floating White + Royal-Blue Spinner Dock
        Surface(
            shape = RoundedCornerShape(30.dp),
            color = Color.White.copy(alpha = 0.96f),
            border = BorderStroke(3.dp, Color(0xFF2563EB)),
            shadowElevation = 12.dp,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(end = 14.dp, bottom = 14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(start = 16.dp, end = 10.dp, top = 8.dp, bottom = 8.dp)
            ) {
                Column(horizontalAlignment = Alignment.Start) {
                    Text(
                        text = if (canSpinNow) "YOUR TURN!" else waitingLabel,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = if (canSpinNow) Color(0xFF1D4ED8) else Color(0xFF475569)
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
                    enabled = canSpinNow && pendingDecision == null,
                    isSpinning = isSpinning,
                    onSpinStarted = onSpinStarted,
                    onSpinResult = onSpinResult,
                    wheelSize = 114.dp,
                    ctaLabel = if (fastSpinTurbo) "TURBO" else "SPIN",
                    turboMode = fastSpinTurbo
                )
            }
        }

        if (pendingDecision != null && activePlayer != null) {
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

        if (showHistory) {
            TurnHistorySheet(
                logs = logs,
                onDismiss = { showHistory = false }
            )
        }

        ConfettiOverlay(burstId = confettiBurstId)
    }
}
