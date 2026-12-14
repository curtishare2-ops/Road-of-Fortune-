package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.game.GameEngine
import com.example.model.PlayerState
import com.example.ui.components.CarTokenCanvas
import com.example.ui.components.ConfettiOverlay
import kotlinx.coroutines.delay

@Composable
fun PodiumScreen(
    players: List<PlayerState>,
    onPlayAgain: () -> Unit,
    onBackHome: () -> Unit
) {
    BackHandler { onBackHome() }

    val ranked = remember(players) {
        players.sortedByDescending { it.totalNetWorth }
    }
    var revealPodium by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        delay(120L)
        revealPodium = true
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFFFEF3C7),
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                    )
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 18.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.widthIn(max = 600.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.EmojiEvents,
                    contentDescription = null,
                    tint = Color(0xFFF59E0B),
                    modifier = Modifier.size(56.dp)
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Retirement Estates Podium",
                    style = MaterialTheme.typography.headlineLarge,
                    textAlign = TextAlign.Center
                )
                ranked.firstOrNull()?.let { winner ->
                    Text(
                        text = "${winner.name} wins with ${GameEngine.formatMoney(winner.totalNetWorth)}!",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color(0xFF059669),
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                AnimatedVisibility(
                    visible = revealPodium,
                    enter = fadeIn() + slideInVertically(
                        initialOffsetY = { it / 4 },
                        animationSpec = spring(dampingRatio = 0.72f, stiffness = 240f)
                    )
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        ranked.forEachIndexed { rankIdx, player ->
                            val medalColor = when (rankIdx) {
                                0 -> Color(0xFFFBBF24)
                                1 -> Color(0xFF94A3B8)
                                2 -> Color(0xFFD97706)
                                else -> MaterialTheme.colorScheme.outline
                            }
                            val rankLabel = when (rankIdx) {
                                0 -> "1ST PLACE"
                                1 -> "2ND PLACE"
                                2 -> "3RD PLACE"
                                else -> "${rankIdx + 1}TH PLACE"
                            }

                            Card(
                                shape = RoundedCornerShape(22.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(if (rankIdx == 0) 2.5.dp else 1.dp, medalColor),
                                elevation = CardDefaults.cardElevation(defaultElevation = if (rankIdx == 0) 6.dp else 2.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(14.dp)
                                ) {
                                    CarTokenCanvas(
                                        player = player,
                                        size = 64.dp,
                                        isHighlighted = rankIdx == 0
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Surface(
                                            color = medalColor.copy(alpha = 0.22f),
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Text(
                                                text = rankLabel,
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                                color = if (rankIdx == 0) Color(0xFF92400E) else MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = player.name,
                                            style = MaterialTheme.typography.titleLarge
                                        )
                                        val breakdown = buildString {
                                            append("Cash ${GameEngine.formatMoney(player.cash)} • Home ${GameEngine.formatMoney(player.houseValue)} • Life ${GameEngine.formatMoney(player.familyLifeBonus)}")
                                            if (player.loanDebt > 0) {
                                                append(" • Loan -${GameEngine.formatMoney(player.loanDebt)}")
                                            }
                                        }
                                        Text(
                                            text = breakdown,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = GameEngine.formatMoney(player.totalNetWorth),
                                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                        color = Color(0xFF059669)
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(22.dp))

                Button(
                    onClick = onPlayAgain,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("podium_play_again_button")
                ) {
                    Icon(imageVector = Icons.Rounded.Replay, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Play Again")
                }
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onBackHome,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("podium_home_button")
                ) {
                    Icon(imageVector = Icons.Rounded.Home, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Back to Home")
                }
            }
        }

        ConfettiOverlay(burstId = 1)
    }
}
