package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.SoundEffects
import com.example.data.GameRepository
import com.example.game.GameEngine
import com.example.game.RoadOfFortuneBoard
import com.example.model.BotPersonality
import com.example.model.CarColor
import com.example.model.CareerOption
import com.example.model.DriverGender
import com.example.model.GameRoom
import com.example.model.HairStyle
import com.example.model.HouseOption
import com.example.model.PathChoice
import com.example.model.PendingDecision
import com.example.model.PlayerState
import com.example.model.RoomStatus
import com.example.model.SkinTone
import com.example.model.UserStats
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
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
    val isSpinning: Boolean = false,
    val isMoving: Boolean = false,
    val fastBotSpeed: Boolean = false,
    val fastSpinTurbo: Boolean = false,
    val isMuted: Boolean = false,
    val confettiBurstId: Int = 0,
    val statsRecordedForRoom: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class MultiplayerViewModel(
    private val repository: GameRepository,
    val currentUserId: String,
    val currentDisplayName: String
) : ViewModel() {

    private val _localState = MutableStateFlow(MultiplayerLocalState(isMuted = SoundEffects.isMuted))
    val localState: StateFlow<MultiplayerLocalState> = _localState.asStateFlow()

    private val _activeRoomCode = MutableStateFlow<String?>(null)
    private var botDriverJob: Job? = null
    private var lastObservedTurnNumber: Int = -1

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

    fun openRoom(roomCode: String) {
        lastObservedTurnNumber = -1
        _activeRoomCode.value = roomCode
        _localState.update { it.copy(activeRoomCode = roomCode, pendingDecision = null, errorMessage = null) }
    }

    fun createPrivateRoom(
        carColor: CarColor,
        driverGender: DriverGender,
        hairStyle: HairStyle,
        skinTone: SkinTone
    ) {
        viewModelScope.launch {
            _localState.update { it.copy(isBusy = true, errorMessage = null) }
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
            repository.createRoom(hostPlayer)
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
        _activeRoomCode.value = null
        _localState.update { it.copy(activeRoomCode = null, pendingDecision = null) }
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

    fun onSpinStarted() {
        _localState.update { it.copy(isSpinning = true) }
    }

    fun onSpinResult(room: GameRoom, spin: Int) {
        val active = room.players.getOrNull(room.currentTurnIndex) ?: return
        if (active.id != currentUserId || room.statusEnum != RoomStatus.PLAYING) return

        viewModelScope.launch {
            _localState.update { it.copy(isSpinning = false, isMoving = true) }
            val finishedSoFar = room.players.count { it.finished }
            val result = GameEngine.advancePlayer(active, spin, finishedSoFar)

            if (result.paydaysCollected > 0) SoundEffects.playPaydayChime()
            if (result.retirementBonus > 0) SoundEffects.playMilestoneFanfare()

            val updatedPlayers = room.players.map { if (it.id == result.updatedPlayer.id) result.updatedPlayer else it }
            val updatedLogs = (room.logs + result.logMessage).takeLast(35)

            if (result.pendingDecision != null) {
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
                _localState.update { it.copy(isMoving = false, pendingDecision = result.pendingDecision) }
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
    }

    fun resolveCareerChoice(room: GameRoom, career: CareerOption) {
        val active = room.players.getOrNull(room.currentTurnIndex) ?: return
        if (active.id != currentUserId) return
        val (updated, msg) = GameEngine.applyCareerChoice(active, career)
        SoundEffects.playMilestoneFanfare()
        finishHumanDecision(room, updated, msg, confetti = true)
    }

    fun resolveMarriageSpin(room: GameRoom, giftSpin: Int) {
        val active = room.players.getOrNull(room.currentTurnIndex) ?: return
        if (active.id != currentUserId) return
        val (updated, msg) = GameEngine.applyMarriage(active, giftSpin)
        SoundEffects.playMilestoneFanfare()
        finishHumanDecision(room, updated, msg, confetti = true)
    }

    fun resolveHousePurchase(room: GameRoom, house: HouseOption?) {
        val active = room.players.getOrNull(room.currentTurnIndex) ?: return
        if (active.id != currentUserId) return
        val (updated, msg) = GameEngine.applyHousePurchase(active, house)
        if (house != null) SoundEffects.playMilestoneFanfare() else SoundEffects.playButtonClick()
        finishHumanDecision(room, updated, msg, confetti = house != null)
    }

    fun resolveFamilySpin(room: GameRoom, spin: Int) {
        val active = room.players.getOrNull(room.currentTurnIndex) ?: return
        if (active.id != currentUserId) return
        val (updated, msg) = GameEngine.applyFamilySpin(active, spin)
        SoundEffects.playMilestoneFanfare()
        finishHumanDecision(room, updated, msg, confetti = true)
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
        val gained = updated.cash >= active.cash
        SoundEffects.playEventPop(gained)
        finishHumanDecision(room, updated, msg, confetti = gained && updated.cash - active.cash >= 25_000)
    }

    fun resolveNightSchool(room: GameRoom, enroll: Boolean) {
        val active = room.players.getOrNull(room.currentTurnIndex) ?: return
        if (active.id != currentUserId) return
        val (updated, msg) = GameEngine.applyNightSchool(active, enroll)
        if (enroll) SoundEffects.playMilestoneFanfare() else SoundEffects.playButtonClick()
        finishHumanDecision(room, updated, msg, confetti = enroll)
    }

    private fun finishHumanDecision(room: GameRoom, updated: PlayerState, msg: String, confetti: Boolean) {
        val updatedPlayers = room.players.map { if (it.id == updated.id) updated else it }
        val updatedLogs = (room.logs + msg).takeLast(35)
        _localState.update {
            it.copy(
                pendingDecision = null,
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
