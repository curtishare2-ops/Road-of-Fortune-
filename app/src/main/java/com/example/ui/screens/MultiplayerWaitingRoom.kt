package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.BotPersonality
import com.example.model.CarColor
import com.example.model.DriverGender
import com.example.model.GameMap
import com.example.model.GameRoom
import com.example.model.HairStyle
import com.example.model.RoomStatus
import com.example.model.SkinTone
import com.example.ui.components.CarTokenCanvas
import com.example.ui.components.MapSelectorCard
import com.example.ui.components.TokenCustomizer
import com.example.viewmodel.MultiplayerLocalState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

@Composable
fun MultiplayerWaitingRoomContent(
    activeRoom: GameRoom,
    currentUserId: String,
    localState: MultiplayerLocalState,
    snackbarHostState: SnackbarHostState,
    scope: CoroutineScope,
    onUpdateOwnToken: (GameRoom, CarColor, DriverGender, HairStyle, SkinTone) -> Unit,
    onSelectMap: (GameRoom, GameMap) -> Unit,
    onAddBot: (GameRoom, BotPersonality) -> Unit,
    onRemoveBot: (GameRoom, String) -> Unit,
    onStartMatch: (GameRoom) -> Unit,
    onToggleFastBot: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    val isHost = activeRoom.hostId == currentUserId
    val me = activeRoom.players.firstOrNull { it.id == currentUserId }
    val takenByOthers = activeRoom.players
        .filter { it.id != currentUserId }
        .map { it.carColorEnum }
        .toSet()

    // Room Code Banner
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(16.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "SHARE ROOM CODE",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Text(
                    text = activeRoom.roomCode,
                    style = MaterialTheme.typography.headlineLarge.copy(
                        letterSpacing = 4.sp,
                        fontWeight = FontWeight.ExtraBold
                    ),
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
            FilledTonalButton(
                onClick = {
                    clipboard.setText(AnnotatedString(activeRoom.roomCode))
                    scope.launch {
                        snackbarHostState.showSnackbar("Copied room code ${activeRoom.roomCode}")
                    }
                },
                modifier = Modifier.testTag("copy_room_code_button")
            ) {
                Icon(imageVector = Icons.Rounded.ContentCopy, contentDescription = "Copy")
                Spacer(modifier = Modifier.width(6.dp))
                Text("Copy")
            }
        }
    }

    Spacer(modifier = Modifier.height(14.dp))

    MapSelectorCard(
        selectedMap = activeRoom.selectedMapEnum,
        enabled = isHost && activeRoom.statusEnum == RoomStatus.WAITING,
        onMapSelected = { newMap -> onSelectMap(activeRoom, newMap) }
    )

    Spacer(modifier = Modifier.height(14.dp))

    Text("Players (${activeRoom.players.size}/4)", style = MaterialTheme.typography.titleLarge)
    Spacer(modifier = Modifier.height(8.dp))
    activeRoom.players.forEach { player ->
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.5.dp, player.carColorEnum.primaryColor),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(12.dp)
            ) {
                CarTokenCanvas(player = player, size = 50.dp)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = player.name + if (player.id == currentUserId) " (You)" else "",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = buildString {
                            append(player.carColorEnum.displayName)
                            if (player.id == activeRoom.hostId) append(" • Host")
                            if (player.bot) append(" • ${player.personalityEnum.displayName}")
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (isHost && player.bot) {
                    IconButton(onClick = { onRemoveBot(activeRoom, player.id) }) {
                        Icon(imageVector = Icons.Rounded.Close, contentDescription = "Remove bot")
                    }
                }
            }
        }
    }

    if (isHost && activeRoom.players.size < 4 && activeRoom.statusEnum == RoomStatus.WAITING) {
        Spacer(modifier = Modifier.height(10.dp))
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.SmartToy,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Fill Empty Seat with AI Bot", style = MaterialTheme.typography.titleMedium)
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    listOf(
                        BotPersonality.RISK_TAKER,
                        BotPersonality.SAFE_SAVER,
                        BotPersonality.CAREER_CLIMBER
                    ).forEach { personality ->
                        OutlinedButton(
                            onClick = { onAddBot(activeRoom, personality) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(text = personality.displayName, maxLines = 1, fontSize = 11.sp)
                        }
                    }
                }
            }
        }
    }

    if (me != null) {
        Spacer(modifier = Modifier.height(14.dp))
        Text("Pick Your Non-Conflicting Car", style = MaterialTheme.typography.titleLarge)
        Spacer(modifier = Modifier.height(8.dp))
        TokenCustomizer(
            selectedColor = me.carColorEnum,
            selectedGender = me.driverGenderEnum,
            selectedHair = me.hairStyleEnum,
            selectedSkin = me.skinToneEnum,
            lockedColors = takenByOthers,
            onColorSelected = { newColor ->
                onUpdateOwnToken(activeRoom, newColor, me.driverGenderEnum, me.hairStyleEnum, me.skinToneEnum)
            },
            onGenderSelected = { newGender ->
                onUpdateOwnToken(activeRoom, me.carColorEnum, newGender, me.hairStyleEnum, me.skinToneEnum)
            },
            onHairSelected = { newHair ->
                onUpdateOwnToken(activeRoom, me.carColorEnum, me.driverGenderEnum, newHair, me.skinToneEnum)
            },
            onSkinSelected = { newSkin ->
                onUpdateOwnToken(activeRoom, me.carColorEnum, me.driverGenderEnum, me.hairStyleEnum, newSkin)
            }
        )
    }

    Spacer(modifier = Modifier.height(14.dp))

    if (isHost) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp)
        ) {
            Icon(imageVector = Icons.Rounded.Speed, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Fast Bot Speed (1.5s)", modifier = Modifier.weight(1f))
            Switch(
                checked = localState.fastBotSpeed,
                onCheckedChange = { onToggleFastBot() }
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Button(
            onClick = { onStartMatch(activeRoom) },
            enabled = activeRoom.players.size >= 2 && !localState.isBusy,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .testTag("start_multiplayer_button")
        ) {
            Icon(imageVector = Icons.Rounded.PlayArrow, contentDescription = null)
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                if (activeRoom.players.size < 2) "Need 2+ Players (Add Friend or Bot)"
                else "Start Online Match!",
                style = MaterialTheme.typography.titleMedium
            )
        }
    } else {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.secondaryContainer,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Waiting for host to start on ${activeRoom.selectedMapEnum.displayName}...",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.padding(16.dp)
            )
        }
    }
}
