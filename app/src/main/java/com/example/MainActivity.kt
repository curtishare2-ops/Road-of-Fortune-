package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.audio.BackgroundMusic
import com.example.data.GameRepository
import com.example.data.attemptAutoSignIn
import com.example.data.onGoogleSignInClicked
import com.example.model.RoomStatus
import com.example.ui.screens.GameBoardScaffold
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MultiplayerLobbyScreen
import com.example.ui.screens.PodiumScreen
import com.example.ui.screens.SoloSetupScreen
import com.example.ui.theme.RoadOfFortuneTheme
import com.example.viewmodel.MultiplayerViewModel
import com.example.viewmodel.SoloGameViewModel
import com.example.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private enum class AppScreen {
    HOME,
    SOLO_SETUP,
    SOLO_GAME,
    MULTIPLAYER
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            RoadOfFortuneTheme {
                RoadOfFortuneApp()
            }
        }
    }
}

@Composable
fun RoadOfFortuneApp() {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var currentScreen by remember { mutableStateOf(AppScreen.HOME) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> BackgroundMusic.onAppForeground()
                Lifecycle.Event.ON_PAUSE -> BackgroundMusic.onAppBackground()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = { currentUser = Firebase.auth.currentUser },
            onUnauthenticated = { currentUser = Firebase.auth.currentUser },
            scope = scope
        )
    }

    val soloViewModel: SoloGameViewModel = viewModel()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        if (event.changes.any { it.pressed }) {
                            BackgroundMusic.ensureStartedOnFirstInteraction()
                        }
                    }
                }
            }
    ) {
        when (currentScreen) {
        AppScreen.HOME -> {
            val user = currentUser
            if (user == null) {
                HomeScreen(
                    currentUser = null,
                    userStats = null,
                    onPlaySoloClicked = { currentScreen = AppScreen.SOLO_SETUP },
                    onEnterMultiplayerClicked = { currentScreen = AppScreen.MULTIPLAYER },
                    onAuthChanged = { currentUser = Firebase.auth.currentUser }
                )
            } else {
                key(user.uid) {
                    val mpViewModel: MultiplayerViewModel = viewModel(
                        key = user.uid,
                        factory = viewModelFactory {
                            initializer {
                                val app = checkNotNull(this[APPLICATION_KEY])
                                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                                MultiplayerViewModel(
                                    repository = GameRepository(db),
                                    currentUserId = user.uid,
                                    displayNameOrEmail(user)
                                )
                            }
                        }
                    )
                    val statsState by mpViewModel.userStats.collectAsStateWithLifecycle()
                    val stats = (statsState as? UiState.Success)?.data
                    HomeScreen(
                        currentUser = user,
                        userStats = stats,
                        onPlaySoloClicked = { currentScreen = AppScreen.SOLO_SETUP },
                        onEnterMultiplayerClicked = { currentScreen = AppScreen.MULTIPLAYER },
                        onAuthChanged = { currentUser = Firebase.auth.currentUser }
                    )
                }
            }
        }

        AppScreen.SOLO_SETUP -> {
            SoloSetupScreen(
                onBack = { currentScreen = AppScreen.HOME },
                onStartMatch = { name, color, gender, hair, skin, bots, fastBots, selectedMap ->
                    soloViewModel.startNewSoloMatch(
                        humanName = name,
                        carColor = color,
                        driverGender = gender,
                        hairStyle = hair,
                        skinTone = skin,
                        botPersonalities = bots,
                        fastBotSpeed = fastBots,
                        selectedMap = selectedMap
                    )
                    currentScreen = AppScreen.SOLO_GAME
                }
            )
        }

        AppScreen.SOLO_GAME -> {
            val soloState by soloViewModel.uiState.collectAsStateWithLifecycle()
            if (soloState.isGameFinished) {
                PodiumScreen(
                    players = soloState.players,
                    onPlayAgain = { currentScreen = AppScreen.SOLO_SETUP },
                    onBackHome = { currentScreen = AppScreen.HOME }
                )
            } else {
                val active = soloState.activePlayer
                GameBoardScaffold(
                    title = "Solo Road Trip",
                    selectedMap = soloState.selectedMap,
                    players = soloState.players,
                    currentTurnIndex = soloState.currentTurnIndex,
                    lastSpin = soloState.lastSpin,
                    lastActionBanner = soloState.lastActionBanner,
                    logs = soloState.logs,
                    pendingDecision = soloState.pendingDecision,
                    activeCutscene = soloState.activeCutscene,
                    canSpinNow = soloState.isHumanTurn && !soloState.isMoving && !soloState.isBotThinking,
                    isSpinning = soloState.isSpinning,
                    isTurnAnimating = soloState.isSpinning || soloState.isMoving,
                    waitingLabel = if (soloState.isBotThinking) "${active?.name ?: "Bot"} Thinking..." else "Moving...",
                    fastBotSpeed = soloState.fastBotSpeed,
                    fastSpinTurbo = soloState.fastSpinTurbo,
                    isMuted = soloState.isMuted,
                    isMusicMuted = soloState.isMusicMuted,
                    musicVolume = soloState.musicVolume,
                    confettiBurstId = soloState.confettiBurstId,
                    onBack = { currentScreen = AppScreen.HOME },
                    onToggleFastBot = { soloViewModel.toggleFastBotSpeed() },
                    onToggleTurbo = { soloViewModel.toggleTurboSpin() },
                    onToggleMute = { soloViewModel.toggleMute() },
                    onToggleMusicMute = { soloViewModel.toggleMusicMute() },
                    onMusicVolumeChange = { vol -> soloViewModel.setMusicVolume(vol) },
                    onDismissCutscene = { soloViewModel.dismissCutscene() },
                    onSpinStarted = { soloViewModel.onSpinStarted() },
                    onSpinResult = { spin -> soloViewModel.onSpinResult(spin) },
                    onChooseStartPath = { choice -> soloViewModel.chooseStartPath(choice) },
                    onChooseCareer = { career -> soloViewModel.resolveCareerChoice(career) },
                    onMarriageSpinResult = { gift -> soloViewModel.resolveMarriageSpin(gift) },
                    onChooseHouse = { house -> soloViewModel.resolveHousePurchase(house) },
                    onFamilySpinResult = { spin -> soloViewModel.resolveFamilySpin(spin) },
                    onAcknowledgeEvent = { soloViewModel.resolveLifeEvent() },
                    onChooseStockInvest = { invest, spin -> soloViewModel.resolveStockChoice(invest, spin) },
                    onChooseNightSchool = { enroll -> soloViewModel.resolveNightSchool(enroll) },
                    onPlayerArrived = { playerId, tileIdx -> soloViewModel.onPlayerArrived(playerId, tileIdx) }
                )
            }
        }

        AppScreen.MULTIPLAYER -> {
            val user = currentUser
            if (user == null) {
                AuthRequiredFallbackScreen(
                    onAuthSuccess = { currentUser = Firebase.auth.currentUser },
                    onBack = { currentScreen = AppScreen.HOME }
                )
            } else {
                key(user.uid) {
                    val mpViewModel: MultiplayerViewModel = viewModel(
                        key = user.uid,
                        factory = viewModelFactory {
                            initializer {
                                val app = checkNotNull(this[APPLICATION_KEY])
                                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                                MultiplayerViewModel(
                                    repository = GameRepository(db),
                                    currentUserId = user.uid,
                                    displayNameOrEmail(user)
                                )
                            }
                        }
                    )
                    MultiplayerCoordinator(
                        viewModel = mpViewModel,
                        onBackHome = { currentScreen = AppScreen.HOME }
                    )
                }
            }
        }
    }
    }
}

private fun displayNameOrEmail(user: FirebaseUser): String {
    return user.displayName?.takeIf { it.isNotBlank() }
        ?: user.email?.substringBefore("@")?.takeIf { it.isNotBlank() }
        ?: "Driver"
}

@Composable
private fun MultiplayerCoordinator(
    viewModel: MultiplayerViewModel,
    onBackHome: () -> Unit
) {
    val myRoomsState by viewModel.myRooms.collectAsStateWithLifecycle()
    val activeRoomState by viewModel.activeRoom.collectAsStateWithLifecycle()
    val localState by viewModel.localState.collectAsStateWithLifecycle()

    val activeRoom = (activeRoomState as? UiState.Success)?.data
    when {
        activeRoom != null && activeRoom.statusEnum == RoomStatus.FINISHED -> {
            PodiumScreen(
                players = activeRoom.players,
                onPlayAgain = { viewModel.leaveCurrentRoom(null) },
                onBackHome = {
                    viewModel.leaveCurrentRoom(null)
                    onBackHome()
                }
            )
        }
        activeRoom != null && activeRoom.statusEnum == RoomStatus.PLAYING -> {
            val activePlayer = activeRoom.players.getOrNull(activeRoom.currentTurnIndex)
            val isMyTurn = activePlayer?.id == viewModel.currentUserId
            GameBoardScaffold(
                title = "Room ${activeRoom.roomCode}",
                selectedMap = activeRoom.selectedMapEnum,
                players = activeRoom.players,
                currentTurnIndex = activeRoom.currentTurnIndex,
                lastSpin = activeRoom.lastSpin,
                lastActionBanner = activeRoom.lastActionBanner,
                logs = activeRoom.logs,
                pendingDecision = localState.pendingDecision,
                activeCutscene = localState.activeCutscene,
                canSpinNow = isMyTurn && !localState.isMoving,
                isSpinning = localState.isSpinning,
                isTurnAnimating = localState.isSpinning || localState.isMoving,
                waitingLabel = if (activePlayer?.bot == true) {
                    "${activePlayer.name} Thinking..."
                } else {
                    "Waiting for ${activePlayer?.name ?: "Player"}"
                },
                fastBotSpeed = localState.fastBotSpeed,
                fastSpinTurbo = localState.fastSpinTurbo,
                isMuted = localState.isMuted,
                isMusicMuted = localState.isMusicMuted,
                musicVolume = localState.musicVolume,
                confettiBurstId = localState.confettiBurstId,
                onBack = { viewModel.leaveCurrentRoom(null) },
                onToggleFastBot = { viewModel.toggleFastBotSpeed() },
                onToggleTurbo = { viewModel.toggleTurboSpin() },
                onToggleMute = { viewModel.toggleMute() },
                onToggleMusicMute = { viewModel.toggleMusicMute() },
                onMusicVolumeChange = { vol -> viewModel.setMusicVolume(vol) },
                onDismissCutscene = { viewModel.dismissCutscene(activeRoom) },
                onSpinStarted = { viewModel.onSpinStarted() },
                onSpinResult = { spin -> viewModel.onSpinResult(activeRoom, spin) },
                onChooseStartPath = { choice -> viewModel.chooseStartPath(activeRoom, choice) },
                onChooseCareer = { career -> viewModel.resolveCareerChoice(activeRoom, career) },
                onMarriageSpinResult = { gift -> viewModel.resolveMarriageSpin(activeRoom, gift) },
                onChooseHouse = { house -> viewModel.resolveHousePurchase(activeRoom, house) },
                onFamilySpinResult = { spin -> viewModel.resolveFamilySpin(activeRoom, spin) },
                onAcknowledgeEvent = { viewModel.resolveLifeEvent(activeRoom) },
                onChooseStockInvest = { invest, spin -> viewModel.resolveStockChoice(activeRoom, invest, spin) },
                onChooseNightSchool = { enroll -> viewModel.resolveNightSchool(activeRoom, enroll) },
                onPlayerArrived = { playerId, tileIdx -> viewModel.onPlayerArrived(playerId, tileIdx) }
            )
        }
        else -> {
            MultiplayerLobbyScreen(
                currentUserId = viewModel.currentUserId,
                myRoomsState = myRoomsState,
                activeRoomState = activeRoomState,
                localState = localState,
                onBackToHome = onBackHome,
                onCreateRoom = { color, gender, hair, skin, map ->
                    viewModel.createPrivateRoom(color, gender, hair, skin, map)
                },
                onJoinRoom = { code, color, gender, hair, skin ->
                    viewModel.joinRoomByCode(code, color, gender, hair, skin)
                },
                onOpenExistingRoom = { code -> viewModel.openRoom(code) },
                onUpdateOwnToken = { room, color, gender, hair, skin ->
                    viewModel.updateMyLobbyCustomization(room, color, gender, hair, skin)
                },
                onSelectMap = { room, map -> viewModel.updateSelectedMap(room, map) },
                onAddBot = { room, personality -> viewModel.addBotToLobby(room, personality) },
                onRemoveBot = { room, botId -> viewModel.removeBotFromLobby(room, botId) },
                onStartMatch = { room -> viewModel.startMultiplayerMatch(room) },
                onLeaveRoom = { room -> viewModel.leaveCurrentRoom(room) },
                onToggleFastBot = { viewModel.toggleFastBotSpeed() },
                onClearError = { viewModel.clearError() }
            )
        }
    }
}

@Composable
private fun AuthRequiredFallbackScreen(
    onAuthSuccess: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Surface(modifier = Modifier.fillMaxSize()) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(24.dp)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Google Sign-In Required", style = MaterialTheme.typography.headlineMedium)
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    "Sign in with your Google account to create or join online multiplayer rooms.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = {
                        isLoading = true
                        errorMsg = null
                        onGoogleSignInClicked(
                            context = context,
                            credentialManager = credentialManager,
                            onAuthSuccess = { isLoading = false; onAuthSuccess() },
                            onAuthError = { msg -> isLoading = false; errorMsg = msg },
                            scope = scope,
                            onAuthCancelled = { isLoading = false }
                        )
                    },
                    enabled = !isLoading
                ) {
                    if (isLoading) CircularProgressIndicator() else Text("Sign in with Google")
                }
                if (errorMsg != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(errorMsg!!, color = MaterialTheme.colorScheme.error)
                }
                Spacer(modifier = Modifier.height(10.dp))
                Button(onClick = onBack) {
                    Text("Back to Home")
                }
            }
        }
    }
}
