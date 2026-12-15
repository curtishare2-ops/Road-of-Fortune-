package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.BackgroundMusic
import com.example.audio.SoundEffects
import com.example.game.GameEngine
import com.example.game.RoadOfFortuneBoard
import com.example.model.BotPersonality
import com.example.model.CarColor
import com.example.model.CareerOption
import com.example.model.CutsceneCategory
import com.example.model.DriverGender
import com.example.model.EventCutsceneData
import com.example.model.GameMap
import com.example.model.HairStyle
import com.example.model.HouseOption
import com.example.model.PathChoice
import com.example.model.PendingDecision
import com.example.model.PlayerState
import com.example.model.SkinTone
import com.example.model.TileType
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.random.Random

data class SoloGameUiState(
    val selectedMap: GameMap = GameMap.HAMILTON_OH,
    val players: List<PlayerState> = emptyList(),
    val currentTurnIndex: Int = 0,
    val turnNumber: Int = 1,
    val lastSpin: Int = 0,
    val lastActionBanner: String = "Welcome to Hamilton, Ohio! Choose your path to begin.",
    val logs: List<String> = emptyList(),
    val pendingDecision: PendingDecision? = null,
    val activeCutscene: EventCutsceneData? = null,
    val isSpinning: Boolean = false,
    val isMoving: Boolean = false,
    val isBotThinking: Boolean = false,
    val fastBotSpeed: Boolean = false,
    val fastSpinTurbo: Boolean = false,
    val isMuted: Boolean = false,
    val isMusicMuted: Boolean = false,
    val musicVolume: Float = 0.55f,
    val confettiBurstId: Int = 0,
    val isGameFinished: Boolean = false
) {
    val activePlayer: PlayerState? get() = players.getOrNull(currentTurnIndex)
    val isHumanTurn: Boolean get() = activePlayer?.bot == false && !isGameFinished
}

class SoloGameViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(
        SoloGameUiState(
            isMuted = SoundEffects.isMuted,
            isMusicMuted = BackgroundMusic.isMuted,
            musicVolume = BackgroundMusic.volume
        )
    )
    val uiState: StateFlow<SoloGameUiState> = _uiState.asStateFlow()

    private var botTurnJob: Job? = null
    private var nextCutsceneId = 1L
    private var pendingAdvanceAfterCutscene = false
    private var arrivalPlayerId: String? = null
    private var arrivalTileIndex: Int = -1
    private var arrivalSignal: CompletableDeferred<Unit>? = null

    fun startNewSoloMatch(
        humanName: String,
        carColor: CarColor,
        driverGender: DriverGender,
        hairStyle: HairStyle,
        skinTone: SkinTone,
        botPersonalities: List<BotPersonality>,
        fastBotSpeed: Boolean,
        selectedMap: GameMap = GameMap.HAMILTON_OH
    ) {
        botTurnJob?.cancel()
        pendingAdvanceAfterCutscene = false
        val safeName = humanName.trim().ifBlank { "You" }.take(20)
        val players = mutableListOf<PlayerState>()
        players += PlayerState(
            id = "human",
            name = safeName,
            bot = false,
            botPersonality = BotPersonality.NONE.name,
            carColor = carColor.name,
            driverGender = driverGender.name,
            hairStyle = hairStyle.name,
            skinTone = skinTone.name,
            seatIndex = 0
        )

        val remainingColors = CarColor.entries.filter { it != carColor }.toMutableList()
        val botNames = mapOf(
            BotPersonality.RISK_TAKER to "Blaze (Bot)",
            BotPersonality.SAFE_SAVER to "Penny (Bot)",
            BotPersonality.CAREER_CLIMBER to "Morgan (Bot)"
        )
        val botGenders = listOf(DriverGender.MALE, DriverGender.FEMALE)
        val botHairs = HairStyle.entries
        val botSkins = SkinTone.entries

        botPersonalities.take(3).forEachIndexed { idx, personality ->
            val botColor = remainingColors.removeFirstOrNull() ?: CarColor.BLUE
            val baseName = botNames[personality] ?: "Bot ${idx + 1}"
            val uniqueName = if (players.any { it.name == baseName }) "$baseName ${idx + 1}" else baseName
            players += PlayerState(
                id = "bot_${idx + 1}",
                name = uniqueName,
                bot = true,
                botPersonality = personality.name,
                carColor = botColor.name,
                driverGender = botGenders[idx % botGenders.size].name,
                hairStyle = botHairs[(idx + 1) % botHairs.size].name,
                skinTone = botSkins[(idx + 1) % botSkins.size].name,
                seatIndex = idx + 1
            )
        }

        val activeMap = if (selectedMap.unlocked) selectedMap else GameMap.HAMILTON_OH
        _uiState.value = SoloGameUiState(
            selectedMap = activeMap,
            players = players,
            currentTurnIndex = 0,
            turnNumber = 1,
            lastSpin = 0,
            lastActionBanner = "$safeName's turn in ${activeMap.displayName}! Pick College or Career.",
            logs = listOf("Match started in ${activeMap.displayName} with ${players.size} players!"),
            pendingDecision = PendingDecision.ChooseStartPath,
            fastBotSpeed = fastBotSpeed,
            isMuted = SoundEffects.isMuted,
            isMusicMuted = BackgroundMusic.isMuted,
            musicVolume = BackgroundMusic.volume
        )
    }

    fun toggleFastBotSpeed() {
        _uiState.update { it.copy(fastBotSpeed = !it.fastBotSpeed) }
    }

    fun toggleTurboSpin() {
        _uiState.update { it.copy(fastSpinTurbo = !it.fastSpinTurbo) }
    }

    fun toggleMute() {
        SoundEffects.isMuted = !SoundEffects.isMuted
        _uiState.update { it.copy(isMuted = SoundEffects.isMuted) }
    }

    fun toggleMusicMute() {
        BackgroundMusic.ensureStartedOnFirstInteraction()
        BackgroundMusic.setMuted(!BackgroundMusic.isMuted)
        _uiState.update { it.copy(isMusicMuted = BackgroundMusic.isMuted) }
    }

    fun setMusicVolume(volume: Float) {
        BackgroundMusic.ensureStartedOnFirstInteraction()
        BackgroundMusic.setVolume(volume)
        if (BackgroundMusic.isMuted && volume > 0.02f) {
            BackgroundMusic.setMuted(false)
        }
        _uiState.update {
            it.copy(
                musicVolume = BackgroundMusic.volume,
                isMusicMuted = BackgroundMusic.isMuted
            )
        }
    }

    fun dismissCutscene() {
        val state = _uiState.value
        if (state.activeCutscene == null) return
        _uiState.update { it.copy(activeCutscene = null) }
        if (state.pendingDecision is PendingDecision.LifeEventReveal) {
            resolveLifeEvent()
        } else if (pendingAdvanceAfterCutscene) {
            pendingAdvanceAfterCutscene = false
            advanceToNextTurn()
        }
    }

    fun chooseStartPath(choice: PathChoice) {
        val state = _uiState.value
        val active = state.activePlayer ?: return
        if (active.bot) return
        val (updated, msg) = GameEngine.applyStartPathChoice(active, choice)
        SoundEffects.playButtonClick()
        updatePlayerAndBanner(updated, msg, clearDecision = true)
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
        // Safety fallback timeout so a turn never freezes even on rapid dismissal or backgrounding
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
        _uiState.update { it.copy(isSpinning = true) }
    }

    fun onSpinResult(spin: Int) {
        val state = _uiState.value
        val active = state.activePlayer ?: return
        if (active.bot || state.isGameFinished) return

        viewModelScope.launch {
            try {
                _uiState.update {
                    it.copy(
                        isSpinning = false,
                        isMoving = true,
                        lastSpin = spin,
                        lastActionBanner = "${active.name} spun $spin! Driving..."
                    )
                }
                val finishedSoFar = _uiState.value.players.count { it.finished }
                val result = GameEngine.advancePlayer(active, spin, finishedSoFar)
                val destTile = result.updatedPlayer.tileIndex
                val turbo = _uiState.value.fastSpinTurbo

                SoundEffects.playEngineHum(if (turbo) 320 else 650)

                // Update logicalTileIndex to target tile; 3D canvas glides visualProgress along the spline
                replacePlayer(active.copy(tileIndex = destTile))
                awaitVisualArrival(active.id, destTile, result.visitedTiles.size, turboSpeed = turbo)

                // Trigger space landing rewards, card draws & decisions ONLY AFTER car visually arrives
                if (result.paydaysCollected > 0) {
                    SoundEffects.playPaydayChime()
                }
                replacePlayer(result.updatedPlayer)
                val newLogs = (_uiState.value.logs + result.logMessage).takeLast(40)

                val decision = result.pendingDecision
                if (decision is PendingDecision.LifeEventReveal) {
                    val card = decision.card
                    val cutscene = EventCutsceneData(
                        id = nextCutsceneId++,
                        category = GameEngine.classifyLifeEventCutscene(card),
                        title = card.title,
                        subtitle = card.description,
                        cashDelta = card.cashDelta
                    )
                    _uiState.update {
                        it.copy(
                            isMoving = false,
                            lastActionBanner = result.logMessage,
                            logs = newLogs,
                            pendingDecision = decision,
                            activeCutscene = cutscene
                        )
                    }
                } else if (decision != null) {
                    _uiState.update {
                        it.copy(
                            isMoving = false,
                            lastActionBanner = result.logMessage,
                            logs = newLogs,
                            pendingDecision = decision
                        )
                    }
                } else {
                    val burst = if (result.retirementBonus > 0) _uiState.value.confettiBurstId + 1 else _uiState.value.confettiBurstId
                    if (result.retirementBonus > 0) SoundEffects.playMilestoneFanfare()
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
                    _uiState.update {
                        it.copy(
                            isMoving = false,
                            lastActionBanner = result.logMessage,
                            logs = newLogs,
                            confettiBurstId = burst,
                            activeCutscene = cutscene
                        )
                    }
                    if (cutscene != null) {
                        pendingAdvanceAfterCutscene = true
                    } else {
                        advanceToNextTurn()
                    }
                }
            } finally {
                _uiState.update { it.copy(isMoving = false, isSpinning = false) }
            }
        }
    }

    fun resolveCareerChoice(career: CareerOption) {
        val active = _uiState.value.activePlayer ?: return
        val (updated, msg) = GameEngine.applyCareerChoice(active, career)
        SoundEffects.playMilestoneFanfare()
        val cutscene = EventCutsceneData(
            id = nextCutsceneId++,
            category = CutsceneCategory.CAREER_PICK,
            title = career.title,
            subtitle = "New career salary: ${GameEngine.formatMoney(career.salary)} every Payday!",
            cashDelta = career.salary
        )
        commitDecisionWithCutscene(updated, msg, triggerConfetti = true, cutscene = cutscene)
    }

    fun resolveMarriageSpin(giftSpin: Int) {
        val active = _uiState.value.activePlayer ?: return
        val (updated, msg) = GameEngine.applyMarriage(active, giftSpin)
        SoundEffects.playMilestoneFanfare()
        val gift = updated.cash - active.cash
        val cutscene = EventCutsceneData(
            id = nextCutsceneId++,
            category = CutsceneCategory.MARRIAGE,
            title = "Just Married!",
            subtitle = "Spun $giftSpin for wedding gifts & added spouse peg!",
            cashDelta = gift
        )
        commitDecisionWithCutscene(updated, msg, triggerConfetti = true, cutscene = cutscene)
    }

    fun resolveHousePurchase(house: HouseOption?) {
        val active = _uiState.value.activePlayer ?: return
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
            commitDecisionWithCutscene(updated, msg, triggerConfetti = true, cutscene = cutscene)
        } else {
            SoundEffects.playButtonClick()
            commitDecisionAndAdvanceTurn(updated, msg, triggerConfetti = false)
        }
    }

    fun resolveFamilySpin(spin: Int) {
        val active = _uiState.value.activePlayer ?: return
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
        commitDecisionWithCutscene(updated, msg, triggerConfetti = true, cutscene = cutscene)
    }

    fun resolveLifeEvent() {
        val decision = _uiState.value.pendingDecision as? PendingDecision.LifeEventReveal ?: return
        val active = _uiState.value.activePlayer ?: return
        val (updated, msg) = GameEngine.applyLifeEvent(active, decision.card)
        SoundEffects.playEventPop(decision.card.isGood)
        commitDecisionAndAdvanceTurn(updated, msg, triggerConfetti = decision.card.isGood && decision.card.cashDelta >= 25_000)
    }

    fun resolveStockChoice(invest: Boolean, spin: Int) {
        val active = _uiState.value.activePlayer ?: return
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
        commitDecisionWithCutscene(updated, msg, triggerConfetti = delta >= 25_000, cutscene = cutscene)
    }

    fun resolveNightSchool(enroll: Boolean) {
        val active = _uiState.value.activePlayer ?: return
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
            commitDecisionWithCutscene(updated, msg, triggerConfetti = true, cutscene = cutscene)
        } else {
            SoundEffects.playButtonClick()
            commitDecisionAndAdvanceTurn(updated, msg, triggerConfetti = false)
        }
    }

    private fun commitDecisionWithCutscene(
        updated: PlayerState,
        msg: String,
        triggerConfetti: Boolean,
        cutscene: EventCutsceneData
    ) {
        val current = _uiState.value
        val newPlayers = current.players.map { if (it.id == updated.id) updated else it }
        val newLogs = (current.logs + msg).takeLast(40)
        pendingAdvanceAfterCutscene = true
        _uiState.update {
            it.copy(
                players = newPlayers,
                pendingDecision = null,
                lastActionBanner = msg,
                logs = newLogs,
                activeCutscene = cutscene,
                confettiBurstId = if (triggerConfetti) it.confettiBurstId + 1 else it.confettiBurstId
            )
        }
    }

    private fun commitDecisionAndAdvanceTurn(updated: PlayerState, msg: String, triggerConfetti: Boolean) {
        val current = _uiState.value
        val newPlayers = current.players.map { if (it.id == updated.id) updated else it }
        val newLogs = (current.logs + msg).takeLast(40)
        _uiState.update {
            it.copy(
                players = newPlayers,
                pendingDecision = null,
                activeCutscene = null,
                lastActionBanner = msg,
                logs = newLogs,
                confettiBurstId = if (triggerConfetti) it.confettiBurstId + 1 else it.confettiBurstId
            )
        }
        advanceToNextTurn()
    }

    private fun updatePlayerAndBanner(updated: PlayerState, msg: String, clearDecision: Boolean) {
        _uiState.update { state ->
            state.copy(
                players = state.players.map { if (it.id == updated.id) updated else it },
                lastActionBanner = msg,
                logs = (state.logs + msg).takeLast(40),
                pendingDecision = if (clearDecision) null else state.pendingDecision
            )
        }
    }

    private fun replacePlayer(updated: PlayerState) {
        _uiState.update { state ->
            state.copy(players = state.players.map { if (it.id == updated.id) updated else it })
        }
    }

    private fun advanceToNextTurn() {
        val state = _uiState.value
        if (state.players.all { it.finished }) {
            SoundEffects.playMilestoneFanfare()
            _uiState.update {
                it.copy(
                    isGameFinished = true,
                    confettiBurstId = it.confettiBurstId + 1,
                    lastActionBanner = "All players reached Retirement Estates! Tallying Net Worth..."
                )
            }
            return
        }

        val total = state.players.size
        var nextIdx = (state.currentTurnIndex + 1) % total
        var guard = 0
        while (state.players[nextIdx].finished && guard < total) {
            nextIdx = (nextIdx + 1) % total
            guard++
        }

        val nextPlayer = state.players[nextIdx]
        val needsStartPath = !nextPlayer.bot &&
            nextPlayer.tileIndex == RoadOfFortuneBoard.START_TILE &&
            nextPlayer.pathChoiceEnum == PathChoice.UNDECIDED

        _uiState.update {
            it.copy(
                currentTurnIndex = nextIdx,
                turnNumber = it.turnNumber + 1,
                pendingDecision = if (needsStartPath) PendingDecision.ChooseStartPath else null,
                lastActionBanner = if (nextPlayer.bot) {
                    "${nextPlayer.name} (${nextPlayer.personalityEnum.displayName}) is taking their turn..."
                } else {
                    "${nextPlayer.name}'s turn! Spin the wheel!"
                }
            )
        }

        if (nextPlayer.bot) {
            runBotTurn(nextPlayer)
        }
    }

    private fun runBotTurn(bot: PlayerState) {
        botTurnJob?.cancel()
        botTurnJob = viewModelScope.launch {
            try {
                _uiState.update { it.copy(isBotThinking = true) }
                val fast = _uiState.value.fastBotSpeed
                val turbo = _uiState.value.fastSpinTurbo
                val thinkDelay = if (fast) 240L else 700L
                val resolveDelay = if (fast) 320L else 950L
                delay(thinkDelay)

                var workingBot = bot
                if (workingBot.tileIndex == RoadOfFortuneBoard.START_TILE &&
                    workingBot.pathChoiceEnum == PathChoice.UNDECIDED
                ) {
                    val path = GameEngine.chooseBotStartPath(workingBot.personalityEnum)
                    val (updated, pathMsg) = GameEngine.applyStartPathChoice(workingBot, path)
                    workingBot = updated
                    updatePlayerAndBanner(workingBot, pathMsg, clearDecision = false)
                    delay(if (fast) 160L else 480L)
                }

                val spin = Random.nextInt(1, 11)
                val finishedSoFar = _uiState.value.players.count { it.finished }
                val result = GameEngine.advancePlayer(workingBot, spin, finishedSoFar)
                val destTile = result.updatedPlayer.tileIndex

                SoundEffects.playEngineHum(if (fast || turbo) 280 else 560)
                _uiState.update {
                    it.copy(
                        isMoving = true,
                        lastSpin = spin,
                        lastActionBanner = "${workingBot.name} spun $spin! Driving..."
                    )
                }

                replacePlayer(workingBot.copy(tileIndex = destTile))
                awaitVisualArrival(workingBot.id, destTile, result.visitedTiles.size, turboSpeed = fast || turbo)
                _uiState.update { it.copy(isMoving = false) }

                if (result.paydaysCollected > 0) {
                    SoundEffects.playPaydayChime()
                }

                var finalBot = result.updatedPlayer
                var finalMsg = result.logMessage
                var burst = _uiState.value.confettiBurstId

                when (val decision = result.pendingDecision) {
                    is PendingDecision.ChooseCareer -> {
                        val picked = GameEngine.chooseBotCareer(finalBot.personalityEnum, decision.options)
                        val (u, m) = GameEngine.applyCareerChoice(finalBot, picked)
                        finalBot = u
                        finalMsg = "${result.logMessage} -> $m"
                        SoundEffects.playMilestoneFanfare()
                    }
                    PendingDecision.MarriageStop -> {
                        val giftSpin = Random.nextInt(1, 11)
                        val (u, m) = GameEngine.applyMarriage(finalBot, giftSpin)
                        finalBot = u
                        finalMsg = "${result.logMessage} -> $m"
                        SoundEffects.playMilestoneFanfare()
                    }
                    is PendingDecision.BuyHouseStop -> {
                        val house = GameEngine.chooseBotHouse(finalBot, decision.options)
                        val (u, m) = GameEngine.applyHousePurchase(finalBot, house)
                        finalBot = u
                        finalMsg = "${result.logMessage} -> $m"
                        if (house != null) SoundEffects.playMilestoneFanfare()
                    }
                    PendingDecision.FamilySpinStop -> {
                        val fSpin = Random.nextInt(1, 11)
                        val (u, m) = GameEngine.applyFamilySpin(finalBot, fSpin)
                        finalBot = u
                        finalMsg = "${result.logMessage} -> $m"
                        SoundEffects.playMilestoneFanfare()
                    }
                    is PendingDecision.LifeEventReveal -> {
                        val (u, m) = GameEngine.applyLifeEvent(finalBot, decision.card)
                        finalBot = u
                        finalMsg = m
                        SoundEffects.playEventPop(decision.card.isGood)
                    }
                    is PendingDecision.StockInvestChoice -> {
                        val invest = GameEngine.chooseBotStockInvest(finalBot)
                        val mSpin = Random.nextInt(1, 11)
                        val (u, m) = GameEngine.applyStockInvestment(finalBot, invest, mSpin)
                        SoundEffects.playEventPop(u.cash >= finalBot.cash)
                        finalBot = u
                        finalMsg = "${result.logMessage} -> $m"
                    }
                    is PendingDecision.NightSchoolChoice -> {
                        val enroll = GameEngine.chooseBotNightSchool(finalBot)
                        val (u, m) = GameEngine.applyNightSchool(finalBot, enroll)
                        finalBot = u
                        finalMsg = "${result.logMessage} -> $m"
                        if (enroll) SoundEffects.playMilestoneFanfare()
                    }
                    null -> {
                        if (result.retirementBonus > 0) {
                            SoundEffects.playMilestoneFanfare()
                            burst++
                        }
                    }
                    PendingDecision.ChooseStartPath -> Unit
                }

                val updatedPlayers = _uiState.value.players.map { if (it.id == finalBot.id) finalBot else it }
                val updatedLogs = (_uiState.value.logs + finalMsg).takeLast(40)
                _uiState.update {
                    it.copy(
                        players = updatedPlayers,
                        lastActionBanner = finalMsg,
                        logs = updatedLogs,
                        confettiBurstId = burst
                    )
                }

                delay(resolveDelay)
                _uiState.update { it.copy(isBotThinking = false) }
                advanceToNextTurn()
            } finally {
                _uiState.update { it.copy(isBotThinking = false, isMoving = false) }
            }
        }
    }
}
