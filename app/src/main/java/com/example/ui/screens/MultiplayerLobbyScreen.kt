package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.MeetingRoom
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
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
import com.example.model.GameRoom
import com.example.model.HairStyle
import com.example.model.RoomStatus
import com.example.model.SkinTone
import com.example.ui.components.CarTokenCanvas
import com.example.ui.components.TokenCustomizer
import com.example.viewmodel.MultiplayerLocalState
import com.example.viewmodel.UiState
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MultiplayerLobbyScreen(
    currentUserId: String,
    myRoomsState: UiState<List<GameRoom>>,
    activeRoomState: UiState<GameRoom?>,
    localState: MultiplayerLocalState,
    onBackToHome: () -> Unit,
    onCreateRoom: (CarColor, DriverGender, HairStyle, SkinTone) -> Unit,
    onJoinRoom: (String, CarColor, DriverGender, HairStyle, SkinTone) -> Unit,
    onOpenExistingRoom: (String) -> Unit,
    onUpdateOwnToken: (GameRoom, CarColor, DriverGender, HairStyle, SkinTone) -> Unit,
    onAddBot: (GameRoom, BotPersonality) -> Unit,
    onRemoveBot: (GameRoom, String) -> Unit,
    onStartMatch: (GameRoom) -> Unit,
    onLeaveRoom: (GameRoom?) -> Unit,
    onToggleFastBot: () -> Unit,
    onClearError: () -> Unit
) {
    val activeRoom = (activeRoomState as? UiState.Success)?.data
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current

    var joinCodeInput by remember { mutableStateOf("") }
    var carColor by remember { mutableStateOf(CarColor.BLUE) }
    var gender by remember { mutableStateOf(DriverGender.FEMALE) }
    var hair by remember { mutableStateOf(HairStyle.CLASSIC) }
    var skin by remember { mutableStateOf(SkinTone.WARM) }

    BackHandler {
        if (activeRoom != null) {
            onLeaveRoom(activeRoom)
        } else {
            onBackToHome()
        }
    }

    LaunchedEffect(localState.errorMessage) {
        val msg = localState.errorMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        onClearError()
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        if (activeRoom == null) "Online Multiplayer" else "Room ${activeRoom.roomCode}"
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = {
                            if (activeRoom != null) onLeaveRoom(activeRoom) else onBackToHome()
                        },
                        modifier = Modifier.testTag("multiplayer_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Column(modifier = Modifier.widthIn(max = 600.dp)) {
                if (activeRoom == null) {
                    // Create or Join Room Hub
                    Card(
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("Host a Private Room", style = MaterialTheme.typography.titleLarge)
                            Text(
                                "Generates a 6-character code to share with friends.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(
                                onClick = { onCreateRoom(carColor, gender, hair, skin) },
                                enabled = !localState.isBusy,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 52.dp)
                                    .testTag("create_room_button")
                            ) {
                                if (localState.isBusy) {
                                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                } else {
                                    Icon(imageVector = Icons.Rounded.Add, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Create Private Room", style = MaterialTheme.typography.titleMedium)
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Card(
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("Join Existing Room", style = MaterialTheme.typography.titleLarge)
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = joinCodeInput,
                                    onValueChange = { input ->
                                        val cleaned = input.uppercase().filter { it.isLetterOrDigit() }.take(6)
                                        joinCodeInput = cleaned
                                    },
                                    label = { Text("6-Char Code") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("join_room_code_input")
                                )
                                Button(
                                    onClick = { onJoinRoom(joinCodeInput, carColor, gender, hair, skin) },
                                    enabled = joinCodeInput.length == 6 && !localState.isBusy,
                                    modifier = Modifier
                                        .heightIn(min = 54.dp)
                                        .testTag("join_room_button")
                                ) {
                                    Text("Join")
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Text("Customize Your Default Token", style = MaterialTheme.typography.titleLarge)
                    Spacer(modifier = Modifier.height(8.dp))
                    TokenCustomizer(
                        selectedColor = carColor,
                        selectedGender = gender,
                        selectedHair = hair,
                        selectedSkin = skin,
                        onColorSelected = { carColor = it },
                        onGenderSelected = { gender = it },
                        onHairSelected = { hair = it },
                        onSkinSelected = { skin = it }
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    if (myRoomsState is UiState.Success && myRoomsState.data.isNotEmpty()) {
                        Text("Your Active Rooms", style = MaterialTheme.typography.titleLarge)
                        Spacer(modifier = Modifier.height(8.dp))
                        myRoomsState.data.forEach { room ->
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(14.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.MeetingRoom,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Room ${room.roomCode} • ${room.status}",
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                        Text(
                                            text = "${room.players.size}/4 players",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    FilledTonalButton(
                                        onClick = { onOpenExistingRoom(room.roomCode) },
                                        modifier = Modifier.testTag("reopen_room_${room.roomCode}")
                                    ) {
                                        Text("Open")
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // Inside Active Waiting Lobby
                    val isHost = activeRoom.hostId == currentUserId
                    val me = activeRoom.players.firstOrNull { it.id == currentUserId }
                    val takenByOthers = activeRoom.players
                        .filter { it.id != currentUserId }
                        .map { it.carColorEnum }
                        .toSet()

                    // Room Code Banner
                    Card(
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer
                        ),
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

                    // Seated Players (up to 4)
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
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Remove bot"
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Host Bot Fill Controls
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
                                            Text(
                                                text = personality.displayName,
                                                maxLines = 1,
                                                fontSize = 11.sp
                                            )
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
                                text = "Waiting for host to start the match...",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}
