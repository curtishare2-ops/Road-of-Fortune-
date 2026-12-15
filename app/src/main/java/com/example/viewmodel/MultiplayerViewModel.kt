package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.BackgroundMusic
import com.example.audio.SoundEffects
import com.example.data.GameRepository
import com.example.game.GameEngine
import com.example.game.RoadOfFortuneBoard
import com.example.model.BotPersonality
import com.example.model.CarColor
import com.example.model.CareerOption
import com.example.model.CutsceneCategory
import com.example.model.DriverGender
import com.example.model.EventCutsceneData
import com.example.model.GameMap
import com.example.model.GameRoom
import com.example.model.HairStyle
import com.example.model.HouseOption
import com.example.model.PathChoice
import com.example.model.PendingDecision
import com.example.model.PlayerState
import com.example.model.RoomStatus
import com.example.model.SkinTone
import com.example.model.TileType
import com.example.model.UserStats
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.random.Random

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class MultiplayerLocalState(
    val activeRoomCode: String? = null,
    val isBusy: Boolean = false,
    val errorMessage: String? = null,
    val pendingDecision: PendingDecision? = null,
    val activeCutscene: EventCutsceneData? = null,
    val isSpinning: Boolean = false,
    val isMoving: Boolean = false,
    val fastBotSpeed: Boolean = false,
    val fastSpinTurbo: Boolean = false,
    val isMuted: Boolean = false,
    val isMusicMuted: Boolean = false,
    val musicVolume: Float = 0.55f,
    val confettiBurstId: Int = 0,
    val statsRecordedForRoom: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class MultiplayerViewModel(
    private val repository: GameRepository,
    val currentUserId: String,
    val currentDisplayName: String
) : ViewModel() {

    private val _localState = MutableStateFlow(
        MultiplayerLocalState(
            isMuted = SoundEffects.isMuted,
            isMusicMuted = BackgroundMusic.isMuted,
            musicVolume = BackgroundMusic.volume
        )
    )
    val localState: StateFlow<MultiplayerLocalState> = _localState.asStateFlow()

    private val _activeRoomCode = MutableStateFlow<String?>(null)
    private var botDriverJob: Job? = null
    private var lastObservedTurnNumber: Int = -1
    private var nextCutsceneId: Long = 1L
    private var pendingCutsceneCommit: (() -> Unit)? = null
    private var arrivalPlayerId: String? = null
    private var arrivalTileIndex: Int = -1
    private var arrivalSignal: CompletableDeferred<Unit>? = null

    val userStats: StateFlow<UiState<UserStats?>> = repository.observeUserStats(currentUserId)
        .map<UserStats?, UiState<UserStats?>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing stats", rootError)
            emit(UiState.Error(rootError.message ?: "Failed to load stats"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val myRooms: StateFlow<UiState<List<GameRoom>>> = repository.observeMyRooms(currentUserId)
        .map<List<GameRoom>, UiState<List<GameRoom>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing rooms", rootError)
            emit(UiState.Error(rootError.message ?: "Failed to load rooms"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val activeRoom: StateFlow<UiState<GameRoom?>> = _activeRoomCode
        .flatMapLatest { code ->
            if (code == null) flowOf(UiState.Success(null))
            else repository.observeRoom(code)
                .map<GameRoom?, UiState<GameRoom?>> { room ->
                    if (room != null) handleRoomSnapshotSideEffects(room)
                    UiState.Success(room)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val rootError = firestoreError ?: error
                    Log.w(TAG, "Error observing room $code", rootError)
                    emit(UiState.Error(rootError.message ?: "Failed to sync room"))
                }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Success(null)
        )

    private fun handleRoomSnapshotSideEffects(room: GameRoom) {
        if (room.statusEnum == RoomStatus.PLAYING) {
            if (room.turnNumber != lastObservedTurnNumber) {
                lastObservedTurnNumber = room.turnNumber
                val activePlayer = room.players.getOrNull(room.currentTurnIndex)
                if (activePlayer != null && activePlayer.id == currentUserId &&
                    activePlayer.tileIndex == RoadOfFortuneBoard.START_TILE &&
                    activePlayer.pathChoiceEnum == PathChoice.UNDECIDED &&
                    _localState.value.pendingDecision == null
                ) {
                    _localState.update { it.copy(pendingDecision = PendingDecision.ChooseStartPath) }
                } else if (activePlayer != null && activePlayer.bot && room.hostId == currentUserId) {
                    scheduleHostBotTurn(room, activePlayer)
                }
            }
        } else if (room.statusEnum == RoomStatus.FINISHED) {
            botDriverJob?.cancel()
            if (_localState.value.statsRecordedForRoom != room.roomCode) {
                _localState.update {
                    it.copy(
                        statsRecordedForRoom = room.roomCode,
                        confettiBurstId = it.confettiBurstId + 1
                    )
                }
                SoundEffects.playMilestoneFanfare()
                val sorted = room.players.sortedByDescending { it.totalNetWorth }
                val me = room.players.firstOrNull { it.id == currentUserId }
                if (me != null) {
                    val isWinner = sorted.firstOrNull()?.id == currentUserId
                    viewModelScope.launch {
                        repository.recordCompletedMatch(currentDisplayName, me.totalNetWorth, isWinner)
                    }
                }
            }
        }
    }

    fun clearError() {
        _localState.update { it.copy(errorMessage = null) }
    }

    fun toggleFastBotSpeed() {
        _localState.update { it.copy(fastBotSpeed = !it.fastBotSpeed) }
    }

    fun toggleTurboSpin() {
        _localState.update { it.copy(fastSpinTurbo = !it.fastSpinTurbo) }
    }

    fun toggleMute() {
        SoundEffects.isMuted = !SoundEffects.isMuted
        _localState.update { it.copy(isMuted = SoundEffects.isMuted) }
    }

    fun toggleMusicMute() {
        BackgroundMusic.ensureStartedOnFirstInteraction()
        BackgroundMusic.setMuted(!BackgroundMusic.isMuted)
        _localState.update { it.copy(isMusicMuted = BackgroundMusic.isMuted) }
    }

    fun setMusicVolume(volume: Float) {
        BackgroundMusic.ensureStartedOnFirstInteraction()
        BackgroundMusic.setVolume(volume)
        if (BackgroundMusic.isMuted && volume > 0.02f) {
            BackgroundMusic.setMuted(false)
        }
        _localState.update {
            it.copy(
                musicVolume = BackgroundMusic.volume,
                isMusicMuted = BackgroundMusic.isMuted
            )
        }
    }

    fun dismissCutscene(room: GameRoom?) {
        val state = _localState.value
        if (state.activeCutscene == null) return
        _localState.update { it.copy(activeCutscene = null) }
        if (state.pendingDecision is PendingDecision.LifeEventReveal && room != null) {
            resolveLifeEvent(room)
        } else {
            val action = pendingCutsceneCommit
            pendingCutsceneCommit = null
            action?.invoke()
        }
    }

    fun openRoom(roomCode: String) {
        lastObservedTurnNumber = -1
        pendingCutsceneCommit = null
        _activeRoomCode.value = roomCode
        _localState.update { it.copy(activeRoomCode = roomCode, pendingDecision = null, activeCutscene = null, errorMessage = null) }
    }

    fun createPrivateRoom(
        carColor: CarColor,
        driverGender: DriverGender,
        hairStyle: HairStyle,
        skinTone: SkinTone,
        selectedMap: GameMap = GameMap.HAMILTON_OH
    ) {
        viewModelScope.launch {
            _localState.update { it.copy(isBusy = true, errorMessage = null) }
            val activeMap = if (selectedMap.unlocked) selectedMap else GameMap.HAMILTON_OH
            val hostPlayer = PlayerState(
                id = currentUserId,
                name = currentDisplayName.ifBlank { "Host" }.take(20),
                bot = false,
                botPersonality = BotPersonality.NONE.name,
                carColor = carColor.name,
                driverGender = driverGender.name,
                hairStyle = hairStyle.name,
                skinTone = skinTone.name,
                seatIndex = 0
            )
            repository.createRoom(hostPlayer, activeMap)
                .onSuccess { code ->
                    lastObservedTurnNumber = -1
                    _activeRoomCode.value = code
                    _localState.update { it.copy(isBusy = false, activeRoomCode = code) }
                }
                .onFailure { e ->
                    _localState.update { it.copy(isBusy = false, errorMessage = e.localizedMessage ?: "Failed to create room") }
                }
        }
    }

    fun updateSelectedMap(room: GameRoom, map: GameMap) {
        if (room.hostId != currentUserId || !map.unlocked) return
        viewModelScope.launch {
            repository.updateLobbyMap(
                roomCode = room.roomCode,
                selectedMap = map,
                banner = "Host selected ${map.displayName}!"
            ).onFailure { e ->
                _localState.update { it.copy(errorMessage = e.localizedMessage ?: "Failed to update map") }
            }
        }
    }

    fun joinRoomByCode(
        roomCode: String,
        carColor: CarColor,
        driverGender: DriverGender,
        hairStyle: HairStyle,
        skinTone: SkinTone
    ) {
        viewModelScope.launch {
            _localState.update { it.copy(isBusy = true, errorMessage = null) }
            val player = PlayerState(
                id = currentUserId,
                name = currentDisplayName.ifBlank { "Player" }.take(20),
                bot = false,
                botPersonality = BotPersonality.NONE.name,
                carColor = carColor.name,
                driverGender = driverGender.name,
                hairStyle = hairStyle.name,
                skinTone = skinTone.name
            )
            repository.joinRoom(roomCode, player)
                .onSuccess { code ->
                    lastObservedTurnNumber = -1
                    _activeRoomCode.value = code
                    _localState.update { it.copy(isBusy = false, activeRoomCode = code) }
                }
                .onFailure { e ->
                    _localState.update { it.copy(isBusy = false, errorMessage = e.localizedMessage ?: "Could not join room") }
                }
        }
    }

    fun updateMyLobbyCustomization(
        room: GameRoom,
        carColor: CarColor,
        driverGender: DriverGender,
        hairStyle: HairStyle,
        skinTone: SkinTone
    ) {
        val takenByOthers = room.players.filter { it.id != currentUserId }.map { it.carColorEnum }.toSet()
        if (carColor in takenByOthers) {
            _localState.update { it.copy(errorMessage = "${carColor.displayName} is already taken by another player!") }
            return
        }
        val updatedPlayers = room.players.map {
            if (it.id == currentUserId) {
                it.copy(
                    carColor = carColor.name,
                    driverGender = driverGender.name,
                    hairStyle = hairStyle.name,
                    skinTone = skinTone.name
                )
            } else it
        }
        viewModelScope.launch {
            repository.updateOwnLobbyToken(room.roomCode, updatedPlayers, "$currentDisplayName updated their car!")
                .onFailure { e ->
                    _localState.update { it.copy(errorMessage = e.localizedMessage ?: "Failed to update car") }
                }
        }
    }

    fun addBotToLobby(room: GameRoom, personality: BotPersonality) {
        if (room.hostId != currentUserId || room.players.size >= 4) return
        val takenColors = room.players.map { it.carColorEnum }.toSet()
        val availableColor = CarColor.entries.firstOrNull { it !in takenColors } ?: return
        val botIdx = room.players.count { it.bot } + 1
        val botName = "${personality.displayName} Bot $botIdx"
        val bot = PlayerState(
            id = "bot_${System.currentTimeMillis()}_$botIdx",
            name = botName.take(20),
            bot = true,
            botPersonality = personality.name,
            carColor = availableColor.name,
            driverGender = if (botIdx % 2 == 0) DriverGender.MALE.name else DriverGender.FEMALE.name,
            hairStyle = HairStyle.entries[botIdx % HairStyle.entries.size].name,
            skinTone = SkinTone.entries[botIdx % SkinTone.entries.size].name,
            seatIndex = room.players.size
        )
        val updatedPlayers = room.players + bot
        val updatedLogs = (room.logs + "$botName joined seat ${updatedPlayers.size}").takeLast(30)
        viewModelScope.launch {
            repository.updateLobbyPlayers(
                roomCode = room.roomCode,
                players = updatedPlayers,
                banner = "$botName added to the lobby!",
                logs = updatedLogs
            ).onFailure { e ->
                _localState.update { it.copy(errorMessage = e.localizedMessage ?: "Failed to add bot") }
            }
        }
    }

    fun removeBotFromLobby(room: GameRoom, botId: String) {
        if (room.hostId != currentUserId) return
        val updatedPlayers = room.players.filterNot { it.id == botId }
            .mapIndexed { index, p -> p.copy(seatIndex = index) }
        viewModelScope.launch {
            repository.updateLobbyPlayers(
                roomCode = room.roomCode,
                players = updatedPlayers,
                banner = "Removed bot from lobby",
                logs = room.logs
            )
        }
    }

    fun startMultiplayerMatch(room: GameRoom) {
        if (room.hostId != currentUserId || room.players.size < 2) return
        val firstPlayer = room.players.first()
        val logs = (room.logs + "Match started! ${firstPlayer.name} rolls first.").takeLast(30)
        viewModelScope.launch {
            _localState.update { it.copy(isBusy = true) }
            repository.updateLobbyPlayers(
                roomCode = room.roomCode,
                players = room.players,
                banner = "Match started! ${firstPlayer.name}'s turn!",
                logs = logs,
                status = RoomStatus.PLAYING
            ).onSuccess {
                SoundEffects.playMilestoneFanfare()
                _localState.update { it.copy(isBusy = false) }
            }.onFailure { e ->
                _localState.update { it.copy(isBusy = false, errorMessage = e.localizedMessage ?: "Failed to start") }
            }
        }
    }

    fun leaveCurrentRoom(room: GameRoom?) {
        botDriverJob?.cancel()
        pendingCutsceneCommit = null
        _activeRoomCode.value = null
        _localState.update { it.copy(activeRoomCode = null, pendingDecision = null, activeCutscene = null) }
        if (room != null && room.statusEnum == RoomStatus.WAITING) {
            viewModelScope.launch {
                repository.leaveWaitingRoom(room)
            }
        }
    }

    // --- Real-time Turn Execution ---

    fun chooseStartPath(room: GameRoom, choice: PathChoice) {
        val active = room.players.getOrNull(room.currentTurnIndex) ?: return
        if (active.id != currentUserId) return
        val (updated, msg) = GameEngine.applyStartPathChoice(active, choice)
        SoundEffects.playButtonClick()
        val updatedPlayers = room.players.map { if (it.id == updated.id) updated else it }
        val updatedLogs = (room.logs + msg).takeLast(35)
        _localState.update { it.copy(pendingDecision = null) }
        viewModelScope.launch {
            repository.commitTurnState(
                roomCode = room.roomCode,
                players = updatedPlayers,
                currentTurnIndex = room.currentTurnIndex,
                turnNumber = room.turnNumber,
                lastSpin = room.lastSpin,
                banner = msg,
                logs = updatedLogs,
                status = RoomStatus.PLAYING
            )
        }
    }

    fun onPlayerArrived(playerId: String, tileIndex: Int) {
        if (playerId == arrivalPlayerId && tileIndex == arrivalTileIndex) {
            arrivalSignal?.complete(Unit)
        }
    }

    private suspend fun awaitVisualArrival(playerId: String, targetTile: Int, tileSteps: Int, turboSpeed: Boolean) {
        if (tileSteps <= 0) return
        val deferred = CompletableDeferred<Unit>()
        arrivalPlayerId = playerId
        arrivalTileIndex = targetTile
        arrivalSignal = deferred
        val tilesPerSec = if (turboSpeed) 16.0f else 7.2f
        val expectedMs = ((tileSteps / tilesPerSec) * 1000f).toLong().coerceAtLeast(180L)
        withTimeoutOrNull(expectedMs + 1100L) {
            deferred.await()
        }
        if (arrivalSignal === deferred) {
            arrivalSignal = null
            arrivalPlayerId = null
            arrivalTileIndex = -1
        }
    }

    fun onSpinStarted() {
        BackgroundMusic.ensureStartedOnFirstInteraction()
        _localState.update { it.copy(isSpinning = true) }
    }

    fun onSpinResult(room: GameRoom, spin: Int) {
        val active = room.players.getOrNull(room.currentTurnIndex) ?: return
        if (active.id != currentUserId || room.statusEnum != RoomStatus.PLAYING) return

        viewModelScope.launch {
            try {
                _localState.update { it.copy(isSpinning = false, isMoving = true) }
                val finishedSoFar = room.players.count { it.finished }
                val result = GameEngine.advancePlayer(active, spin, finishedSoFar)
                val destTile = result.updatedPlayer.tileIndex
                val turbo = _localState.value.fastSpinTurbo

                SoundEffects.playEngineHum(if (turbo) 320 else 650)

                // Step 1: commit intermediate tile position so all clients drive along the spline first
                val drivingPlayers = room.players.map {
                    if (it.id == active.id) active.copy(tileIndex = destTile) else it
                }
                repository.commitTurnState(
                    roomCode = room.roomCode,
                    players = drivingPlayers,
                    currentTurnIndex = room.currentTurnIndex,
                    turnNumber = room.turnNumber,
                    lastSpin = spin,
                    banner = "${active.name} spun $spin! Driving...",
                    logs = room.logs,
                    status = RoomStatus.PLAYING
                )

                awaitVisualArrival(active.id, destTile, result.visitedTiles.size, turboSpeed = turbo)

                if (result.paydaysCollected > 0) SoundEffects.playPaydayChime()
                if (result.retirementBonus > 0) SoundEffects.playMilestoneFanfare()

                val updatedPlayers = room.players.map { if (it.id == result.updatedPlayer.id) result.updatedPlayer else it }
                val updatedLogs = (room.logs + result.logMessage).takeLast(35)

                val decision = result.pendingDecision
                if (decision is PendingDecision.LifeEventReveal) {
                    repository.commitTurnState(
                        roomCode = room.roomCode,
                        players = updatedPlayers,
                        currentTurnIndex = room.currentTurnIndex,
                        turnNumber = room.turnNumber,
                        lastSpin = spin,
                        banner = result.logMessage,
                        logs = updatedLogs,
                        status = RoomStatus.PLAYING
                    )
                    val card = decision.card
                    val cutscene = EventCutsceneData(
                        id = nextCutsceneId++,
                        category = GameEngine.classifyLifeEventCutscene(card),
                        title = card.title,
                        subtitle = card.description,
                        cashDelta = card.cashDelta
                    )
                    _localState.update {
                        it.copy(
                            isMoving = false,
                            pendingDecision = decision,
                            activeCutscene = cutscene
                        )
                    }
                } else if (decision != null) {
                    // Commit intermediate movement & wait for human modal selection before advancing turn
                    repository.commitTurnState(
                        roomCode = room.roomCode,
                        players = updatedPlayers,
                        currentTurnIndex = room.currentTurnIndex,
                        turnNumber = room.turnNumber,
                        lastSpin = spin,
                        banner = result.logMessage,
                        logs = updatedLogs,
                        status = RoomStatus.PLAYING
                    )
                    _localState.update { it.copy(isMoving = false, pendingDecision = decision) }
                } else {
                    val cashDelta = result.updatedPlayer.cash - active.cash
                    val cutscene = when {
                        result.retirementBonus > 0 -> EventCutsceneData(
                            id = nextCutsceneId++,
                            category = CutsceneCategory.PAYDAY_GOLD,
                            title = "Retirement Bonus!",
                            subtitle = "Finished #${result.updatedPlayer.finishOrder} at Retirement Estates!",
                            cashDelta = result.retirementBonus
                        )
                        result.taxPaid > 0 -> EventCutsceneData(
                            id = nextCutsceneId++,
                            category = CutsceneCategory.TAX_OR_LOAN,
                            title = "Taxes Due",
                            subtitle = "Annual income tax assessment settled.",
                            cashDelta = -result.taxPaid
                        )
                        result.paydaysCollected > 0 || (result.landedTileType == TileType.PAYDAY && cashDelta > 0) -> EventCutsceneData(
                            id = nextCutsceneId++,
                            category = CutsceneCategory.PAYDAY_GOLD,
                            title = if (result.paydaysCollected > 1) "${result.paydaysCollected}x Payday Streak!" else "Payday Collected!",
                            subtitle = "Salary paycheck deposited into your account.",
                            cashDelta = cashDelta.coerceAtLeast(10_000)
                        )
                        else -> null
                    }
                    if (cutscene != null) {
                        repository.commitTurnState(
                            roomCode = room.roomCode,
                            players = updatedPlayers,
                            currentTurnIndex = room.currentTurnIndex,
                            turnNumber = room.turnNumber,
                            lastSpin = spin,
                            banner = result.logMessage,
                            logs = updatedLogs,
                            status = RoomStatus.PLAYING
                        )
                        pendingCutsceneCommit = {
                            viewModelScope.launch {
                                commitAndAdvanceTurn(room, updatedPlayers, spin, result.logMessage, updatedLogs)
                            }
                        }
                        _localState.update {
                            it.copy(
                                isMoving = false,
                                activeCutscene = cutscene,
                                confettiBurstId = if (result.retirementBonus > 0) it.confettiBurstId + 1 else it.confettiBurstId
                            )
                        }
                    } else {
                        _localState.update {
                            it.copy(
                                isMoving = false,
                                confettiBurstId = if (result.retirementBonus > 0) it.confettiBurstId + 1 else it.confettiBurstId
                            )
                        }
                        commitAndAdvanceTurn(room, updatedPlayers, spin, result.logMessage, updatedLogs)
                    }
                }
            } finally {
                _localState.update { it.copy(isMoving = false, isSpinning = false) }
            }
        }
    }

    fun resolveCareerChoice(room: GameRoom, career: CareerOption) {
        val active = room.players.getOrNull(room.currentTurnIndex) ?: return
        if (active.id != currentUserId) return
        val (updated, msg) = GameEngine.applyCareerChoice(active, career)
        SoundEffects.playMilestoneFanfare()
        val cutscene = EventCutsceneData(
            id = nextCutsceneId++,
            category = CutsceneCategory.CAREER_PICK,
            title = career.title,
            subtitle = "New career salary: ${GameEngine.formatMoney(career.salary)} every Payday!",
            cashDelta = career.salary
        )
        finishHumanDecisionWithCutscene(room, updated, msg, confetti = true, cutscene = cutscene)
    }

    fun resolveMarriageSpin(room: GameRoom, giftSpin: Int) {
        val active = room.players.getOrNull(room.currentTurnIndex) ?: return
        if (active.id != currentUserId) return
        val (updated, msg) = GameEngine.applyMarriage(active, giftSpin)
        SoundEffects.playMilestoneFanfare()
        val cutscene = EventCutsceneData(
            id = nextCutsceneId++,
            category = CutsceneCategory.MARRIAGE,
            title = "Just Married!",
            subtitle = "Spun $giftSpin for wedding gifts & added spouse peg!",
            cashDelta = updated.cash - active.cash
        )
        finishHumanDecisionWithCutscene(room, updated, msg, confetti = true, cutscene = cutscene)
    }

    fun resolveHousePurchase(room: GameRoom, house: HouseOption?) {
        val active = room.players.getOrNull(room.currentTurnIndex) ?: return
        if (active.id != currentUserId) return
        val (updated, msg) = GameEngine.applyHousePurchase(active, house)
        if (house != null) {
            SoundEffects.playMilestoneFanfare()
            val cutscene = EventCutsceneData(
                id = nextCutsceneId++,
                category = CutsceneCategory.BUY_HOUSE,
                title = "Home Purchased: ${house.name}",
                subtitle = "Property value: ${GameEngine.formatMoney(house.resaleValue)} (${house.tagline})",
                cashDelta = -house.cost
            )
            finishHumanDecisionWithCutscene(room, updated, msg, confetti = true, cutscene = cutscene)
        } else {
            SoundEffects.playButtonClick()
            finishHumanDecision(room, updated, msg, confetti = false)
        }
    }

    fun resolveFamilySpin(room: GameRoom, spin: Int) {
        val active = room.players.getOrNull(room.currentTurnIndex) ?: return
        if (active.id != currentUserId) return
        val (updated, msg) = GameEngine.applyFamilySpin(active, spin)
        SoundEffects.playMilestoneFanfare()
        val isPet = updated.hasPet && !active.hasPet
        val cutscene = EventCutsceneData(
            id = nextCutsceneId++,
            category = if (isPet) CutsceneCategory.FAMILY_PET else CutsceneCategory.FAMILY_KID,
            title = if (isPet) "Adopted a Golden Pup!" else if (spin >= 8) "It's Twins!" else "Welcome Baby!",
            subtitle = if (isPet) "Added pet peg & +$10,000 net worth bonus!" else "Added family peg & +$25,000 bonus per child!",
            cashDelta = 0
        )
        finishHumanDecisionWithCutscene(room, updated, msg, confetti = true, cutscene = cutscene)
    }

    fun resolveLifeEvent(room: GameRoom) {
        val decision = _localState.value.pendingDecision as? PendingDecision.LifeEventReveal ?: return
        val active = room.players.getOrNull(room.currentTurnIndex) ?: return
        if (active.id != currentUserId) return
        val (updated, msg) = GameEngine.applyLifeEvent(active, decision.card)
        SoundEffects.playEventPop(decision.card.isGood)
        finishHumanDecision(room, updated, msg, confetti = decision.card.isGood && decision.card.cashDelta >= 25_000)
    }

    fun resolveStockChoice(room: GameRoom, invest: Boolean, spin: Int) {
        val active = room.players.getOrNull(room.currentTurnIndex) ?: return
        if (active.id != currentUserId) return
        val (updated, msg) = GameEngine.applyStockInvestment(active, invest, spin)
        val delta = updated.cash - active.cash
        SoundEffects.playEventPop(delta >= 0)
        val cutscene = EventCutsceneData(
            id = nextCutsceneId++,
            category = CutsceneCategory.STOCK_MARKET,
            title = if (invest) "Stock Market Spin: $spin" else "Safe Bond Dividend",
            subtitle = if (invest) "Portfolio return settled after $20K stake." else "Guaranteed fixed-income payout!",
            cashDelta = delta
        )
        finishHumanDecisionWithCutscene(room, updated, msg, confetti = delta >= 25_000, cutscene = cutscene)
    }

    fun resolveNightSchool(room: GameRoom, enroll: Boolean) {
        val active = room.players.getOrNull(room.currentTurnIndex) ?: return
        if (active.id != currentUserId) return
        val (updated, msg) = GameEngine.applyNightSchool(active, enroll)
        if (enroll) {
            SoundEffects.playMilestoneFanfare()
            val cutscene = EventCutsceneData(
                id = nextCutsceneId++,
                category = CutsceneCategory.NIGHT_SCHOOL,
                title = "Night School Graduate!",
                subtitle = "Earned +$20,000/payday raise (${GameEngine.formatMoney(updated.salary)})!",
                cashDelta = -20_000
            )
            finishHumanDecisionWithCutscene(room, updated, msg, confetti = true, cutscene = cutscene)
        } else {
            SoundEffects.playButtonClick()
            finishHumanDecision(room, updated, msg, confetti = false)
        }
    }

    private fun finishHumanDecisionWithCutscene(
        room: GameRoom,
        updated: PlayerState,
        msg: String,
        confetti: Boolean,
        cutscene: EventCutsceneData
    ) {
        val updatedPlayers = room.players.map { if (it.id == updated.id) updated else it }
        val updatedLogs = (room.logs + msg).takeLast(35)
        pendingCutsceneCommit = {
            viewModelScope.launch {
                commitAndAdvanceTurn(room, updatedPlayers, room.lastSpin, msg, updatedLogs)
            }
        }
        _localState.update {
            it.copy(
                pendingDecision = null,
                activeCutscene = cutscene,
                confettiBurstId = if (confetti) it.confettiBurstId + 1 else it.confettiBurstId
            )
        }
    }

    private fun finishHumanDecision(room: GameRoom, updated: PlayerState, msg: String, confetti: Boolean) {
        val updatedPlayers = room.players.map { if (it.id == updated.id) updated else it }
        val updatedLogs = (room.logs + msg).takeLast(35)
        _localState.update {
            it.copy(
                pendingDecision = null,
                activeCutscene = null,
                confettiBurstId = if (confetti) it.confettiBurstId + 1 else it.confettiBurstId
            )
        }
        viewModelScope.launch {
            commitAndAdvanceTurn(room, updatedPlayers, room.lastSpin, msg, updatedLogs)
        }
    }

    private suspend fun commitAndAdvanceTurn(
        room: GameRoom,
        updatedPlayers: List<PlayerState>,
        lastSpin: Int,
        banner: String,
        logs: List<String>
    ) {
        val allFinished = updatedPlayers.all { it.finished }
        if (allFinished) {
            repository.commitTurnState(
                roomCode = room.roomCode,
                players = updatedPlayers,
                currentTurnIndex = room.currentTurnIndex,
                turnNumber = room.turnNumber + 1,
                lastSpin = lastSpin,
                banner = "All players retired! Final Net Worth tally ready!",
                logs = (logs + "Match complete!").takeLast(35),
                status = RoomStatus.FINISHED
            )
            return
        }

        val total = updatedPlayers.size
        var nextIdx = (room.currentTurnIndex + 1) % total
        var guard = 0
        while (updatedPlayers[nextIdx].finished && guard < total) {
            nextIdx = (nextIdx + 1) % total
            guard++
        }

        repository.commitTurnState(
            roomCode = room.roomCode,
            players = updatedPlayers,
            currentTurnIndex = nextIdx,
            turnNumber = room.turnNumber + 1,
            lastSpin = lastSpin,
            banner = banner,
            logs = logs,
            status = RoomStatus.PLAYING
        )
    }

    private fun scheduleHostBotTurn(room: GameRoom, bot: PlayerState) {
        botDriverJob?.cancel()
        botDriverJob = viewModelScope.launch {
            val fast = _localState.value.fastBotSpeed
            delay(if (fast) 950L else 2100L)

            var workingBot = bot
            if (workingBot.tileIndex == RoadOfFortuneBoard.START_TILE &&
                workingBot.pathChoiceEnum == PathChoice.UNDECIDED
            ) {
                val path = GameEngine.chooseBotStartPath(workingBot.personalityEnum)
                val (u, _) = GameEngine.applyStartPathChoice(workingBot, path)
                workingBot = u
            }

            val spin = Random.nextInt(1, 11)
            val finishedSoFar = room.players.count { it.finished }
            val result = GameEngine.advancePlayer(workingBot, spin, finishedSoFar)
            var finalBot = result.updatedPlayer
            var finalMsg = result.logMessage

            when (val decision = result.pendingDecision) {
                is PendingDecision.ChooseCareer -> {
                    val picked = GameEngine.chooseBotCareer(finalBot.personalityEnum, decision.options)
                    val (u, m) = GameEngine.applyCareerChoice(finalBot, picked)
                    finalBot = u
                    finalMsg = "${result.logMessage} -> $m"
                }
                PendingDecision.MarriageStop -> {
                    val (u, m) = GameEngine.applyMarriage(finalBot, Random.nextInt(1, 11))
                    finalBot = u
                    finalMsg = "${result.logMessage} -> $m"
                }
                is PendingDecision.BuyHouseStop -> {
                    val house = GameEngine.chooseBotHouse(finalBot, decision.options)
                    val (u, m) = GameEngine.applyHousePurchase(finalBot, house)
                    finalBot = u
                    finalMsg = "${result.logMessage} -> $m"
                }
                PendingDecision.FamilySpinStop -> {
                    val (u, m) = GameEngine.applyFamilySpin(finalBot, Random.nextInt(1, 11))
                    finalBot = u
                    finalMsg = "${result.logMessage} -> $m"
                }
                is PendingDecision.LifeEventReveal -> {
                    val (u, m) = GameEngine.applyLifeEvent(finalBot, decision.card)
                    finalBot = u
                    finalMsg = m
                }
                is PendingDecision.StockInvestChoice -> {
                    val invest = GameEngine.chooseBotStockInvest(finalBot)
                    val (u, m) = GameEngine.applyStockInvestment(finalBot, invest, Random.nextInt(1, 11))
                    finalBot = u
                    finalMsg = "${result.logMessage} -> $m"
                }
                is PendingDecision.NightSchoolChoice -> {
                    val enroll = GameEngine.chooseBotNightSchool(finalBot)
                    val (u, m) = GameEngine.applyNightSchool(finalBot, enroll)
                    finalBot = u
                    finalMsg = "${result.logMessage} -> $m"
                }
                else -> Unit
            }

            val updatedPlayers = room.players.map { if (it.id == finalBot.id) finalBot else it }
            val updatedLogs = (room.logs + finalMsg).takeLast(35)
            commitAndAdvanceTurn(room, updatedPlayers, spin, finalMsg, updatedLogs)
        }
    }

    private companion object {
        const val TAG = "MultiplayerVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
