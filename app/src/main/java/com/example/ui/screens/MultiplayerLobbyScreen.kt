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
import androidx.compose.material.icons.rounded.MeetingRoom
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.BotPersonality
import com.example.model.CarColor
import com.example.model.DriverGender
import com.example.model.GameMap
import com.example.model.GameRoom
import com.example.model.HairStyle
import com.example.model.SkinTone
import com.example.ui.components.MapSelectorCard
import com.example.ui.components.TokenCustomizer
import com.example.viewmodel.MultiplayerLocalState
import com.example.viewmodel.UiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MultiplayerLobbyScreen(
    currentUserId: String,
    myRoomsState: UiState<List<GameRoom>>,
    activeRoomState: UiState<GameRoom?>,
    localState: MultiplayerLocalState,
    onBackToHome: () -> Unit,
    onCreateRoom: (CarColor, DriverGender, HairStyle, SkinTone, GameMap) -> Unit,
    onJoinRoom: (String, CarColor, DriverGender, HairStyle, SkinTone) -> Unit,
    onOpenExistingRoom: (String) -> Unit,
    onUpdateOwnToken: (GameRoom, CarColor, DriverGender, HairStyle, SkinTone) -> Unit,
    onSelectMap: (GameRoom, GameMap) -> Unit,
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

    var joinCodeInput by remember { mutableStateOf("") }
    var carColor by remember { mutableStateOf(CarColor.BLUE) }
    var gender by remember { mutableStateOf(DriverGender.FEMALE) }
    var hair by remember { mutableStateOf(HairStyle.CLASSIC) }
    var skin by remember { mutableStateOf(SkinTone.WARM) }
    var selectedMap by remember { mutableStateOf(GameMap.HAMILTON_OH) }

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
                                onClick = { onCreateRoom(carColor, gender, hair, skin, selectedMap) },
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

                    Spacer(modifier = Modifier.height(14.dp))

                    MapSelectorCard(
                        selectedMap = selectedMap,
                        onMapSelected = { selectedMap = it }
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
                    MultiplayerWaitingRoomContent(
                        activeRoom = activeRoom,
                        currentUserId = currentUserId,
                        localState = localState,
                        snackbarHostState = snackbarHostState,
                        scope = scope,
                        onUpdateOwnToken = onUpdateOwnToken,
                        onSelectMap = onSelectMap,
                        onAddBot = onAddBot,
                        onRemoveBot = onRemoveBot,
                        onStartMatch = onStartMatch,
                        onToggleFastBot = onToggleFastBot
                    )
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}
