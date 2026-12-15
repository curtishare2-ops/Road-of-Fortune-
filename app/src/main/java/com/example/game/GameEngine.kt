package com.example.game

import com.example.model.BotPersonality
import com.example.model.CareerOption
import com.example.model.CutsceneCategory
import com.example.model.HouseOption
import com.example.model.LifeEventCard
import com.example.model.PathChoice
import com.example.model.PendingDecision
import com.example.model.PlayerState
import com.example.model.TileType
import kotlin.random.Random

data class StepResult(
    val updatedPlayer: PlayerState,
    val visitedTiles: List<Int>,
    val paydaysCollected: Int,
    val taxPaid: Int,
    val landedTileType: TileType,
    val retirementBonus: Int,
    val pendingDecision: PendingDecision?,
    val logMessage: String
)

object GameEngine {

    fun classifyLifeEventCutscene(card: LifeEventCard): CutsceneCategory {
        val text = "${card.title} ${card.description}".lowercase()
        return when {
            "car" in text || "tune-up" in text || "speeding" in text || "repair" in text || "tire" in text ->
                CutsceneCategory.CAR_REPAIR
            "medical" in text || "dental" in text || "root canal" in text || "hospital" in text || "clinic" in text ->
                CutsceneCategory.MEDICAL
            "tax" in text || "loan" in text || "bill" in text ->
                CutsceneCategory.TAX_OR_LOAN
            card.isGood && card.cashDelta >= 35_000 ->
                CutsceneCategory.PAYDAY_GOLD
            card.isGood ->
                CutsceneCategory.LIFE_WINDFALL
            else ->
                CutsceneCategory.LIFE_BILL
        }
    }

    fun formatMoney(amount: Int): String {
        val absVal = kotlin.math.abs(amount)
        val formatted = "%,d".format(absVal)
        return if (amount < 0) "-$$formatted" else "$$formatted"
    }

    fun calculateTaxDue(player: PlayerState): Int {
        val sal = player.salary
        val isVolatileAthlete = player.careerTitle.contains("Athlete", ignoreCase = true)
        return when {
            sal >= 100_000 -> 30_000
            isVolatileAthlete -> 28_000
            sal >= 80_000 -> 22_000
            sal >= 60_000 -> 16_000
            sal > 0 -> 10_000
            else -> 5_000
        }
    }

    fun applyStartPathChoice(player: PlayerState, choice: PathChoice): Pair<PlayerState, String> {
        return if (choice == PathChoice.COLLEGE) {
            val updated = player.copy(
                pathChoice = PathChoice.COLLEGE.name,
                loanDebt = player.loanDebt + RoadOfFortuneBoard.COLLEGE_STUDENT_LOAN,
                careerTitle = "College Student",
                salary = 0
            )
            updated to "${player.name} chose College (+${formatMoney(RoadOfFortuneBoard.COLLEGE_STUDENT_LOAN)} student loan) for high-salary degrees!"
        } else {
            val updated = player.copy(
                pathChoice = PathChoice.CAREER.name,
                careerTitle = "Job Seeker"
            )
            updated to "${player.name} chose the Career Fast-Track (no student loan)!"
        }
    }

    fun advancePlayer(
        player: PlayerState,
        spin: Int,
        finishedCountSoFar: Int,
        random: Random = Random.Default
    ): StepResult {
        if (player.finished) {
            return StepResult(
                updatedPlayer = player,
                visitedTiles = emptyList(),
                paydaysCollected = 0,
                taxPaid = 0,
                landedTileType = TileType.RETIREMENT,
                retirementBonus = 0,
                pendingDecision = null,
                logMessage = "${player.name} is relaxing at Retirement Estates."
            )
        }

        var current = player
        var currentIdx = player.tileIndex
        val visited = mutableListOf<Int>()
        var paydays = 0
        var taxPaid = 0
        var stoppedEarly = false

        for (step in 1..spin) {
            val nextIdx = RoadOfFortuneBoard.nextTileIndex(currentIdx, current.pathChoiceEnum)
            if (nextIdx == currentIdx) break
            currentIdx = nextIdx
            visited += currentIdx
            val tile = RoadOfFortuneBoard.getTile(currentIdx)

            // Collect exact career salary every time passing OR landing on Green Payday
            if (tile.type == TileType.PAYDAY && current.salary > 0) {
                paydays += 1
                current = current.copy(cash = current.cash + current.salary)
            }

            if (isMandatoryStop(tile.type)) {
                stoppedEarly = step < spin
                break
            }
        }

        current = current.copy(tileIndex = currentIdx)
        val landedTile = RoadOfFortuneBoard.getTile(currentIdx)
        var retirementBonus = 0
        var pendingDecision: PendingDecision? = null
        val bannerParts = mutableListOf<String>()

        bannerParts += "${player.name} spun $spin"
        if (paydays > 0) {
            val totalEarned = paydays * current.salary
            bannerParts += "collected ${formatMoney(totalEarned)} Payday"
        }

        when (landedTile.type) {
            TileType.STOP_CAREER -> {
                val isDegree = currentIdx == RoadOfFortuneBoard.COLLEGE_END_TILE ||
                    current.pathChoiceEnum == PathChoice.COLLEGE
                val pool = if (isDegree) RoadOfFortuneBoard.collegeCareers else RoadOfFortuneBoard.tradeCareers
                val options = pool.shuffled(random).take(3)
                pendingDecision = PendingDecision.ChooseCareer(options, isDegree)
                bannerParts += if (currentIdx == RoadOfFortuneBoard.COLLEGE_END_TILE) {
                    "graduated & picks a degree career!"
                } else {
                    "picks a career!"
                }
            }

            TileType.STOP_MARRIAGE -> {
                pendingDecision = PendingDecision.MarriageStop
                bannerParts += "stopped at Wedding Chapel!"
            }

            TileType.STOP_HOUSE -> {
                val options = RoadOfFortuneBoard.housesForTile(currentIdx)
                val tierLabel = RoadOfFortuneBoard.housingTierLabel(currentIdx)
                pendingDecision = PendingDecision.BuyHouseStop(options, tierLabel)
                bannerParts += "arrived at ${landedTile.title}!"
            }

            TileType.STOP_FAMILY -> {
                pendingDecision = PendingDecision.FamilySpinStop
                bannerParts += "reached Family & Pet Park!"
            }

            TileType.RETIREMENT -> {
                val order = finishedCountSoFar + 1
                retirementBonus = when (order) {
                    1 -> 80_000
                    2 -> 50_000
                    3 -> 30_000
                    else -> 15_000
                }
                current = current.copy(
                    finished = true,
                    finishOrder = order,
                    cash = current.cash + retirementBonus
                )
                bannerParts += "retired #${order} (+${formatMoney(retirementBonus)})!"
            }

            TileType.TAXES_DUE -> {
                val tax = calculateTaxDue(current)
                taxPaid = tax
                current = current.copy(cash = current.cash - tax)
                bannerParts += "paid ${formatMoney(tax)} in Taxes Due"
            }

            TileType.STOCK_INVEST -> {
                pendingDecision = PendingDecision.StockInvestChoice(stakeCost = 20_000)
                bannerParts += "reached Market Exchange!"
            }

            TileType.NIGHT_SCHOOL -> {
                pendingDecision = PendingDecision.NightSchoolChoice(tuitionCost = 20_000, raiseAmount = 20_000)
                bannerParts += "can enroll in Night School!"
            }

            TileType.LIFE_EVENT -> {
                val card = RoadOfFortuneBoard.lifeEventCards.random(random)
                pendingDecision = PendingDecision.LifeEventReveal(card)
                bannerParts += "drew '${card.title}'"
            }

            TileType.PAYDAY -> {
                if (current.salary == 0) {
                    val stipend = 10_000
                    current = current.copy(cash = current.cash + stipend)
                    bannerParts += "earned $10,000 campus grant"
                }
            }

            TileType.START -> Unit
        }

        if (stoppedEarly && landedTile.type != TileType.RETIREMENT) {
            bannerParts += "(STOP space)"
        }

        return StepResult(
            updatedPlayer = current,
            visitedTiles = visited,
            paydaysCollected = paydays,
            taxPaid = taxPaid,
            landedTileType = landedTile.type,
            retirementBonus = retirementBonus,
            pendingDecision = pendingDecision,
            logMessage = bannerParts.joinToString(" • ")
        )
    }

    fun applyCareerChoice(player: PlayerState, career: CareerOption): Pair<PlayerState, String> {
        val updated = player.copy(
            careerTitle = career.title,
            salary = career.salary
        )
        return updated to "${player.name} became a ${career.title} (${formatMoney(career.salary)}/payday)!"
    }

    fun applyMarriage(player: PlayerState, giftSpin: Int): Pair<PlayerState, String> {
        val gift = when {
            giftSpin >= 8 -> 25_000
            giftSpin >= 4 -> 15_000
            else -> 10_000
        }
        val updated = player.copy(
            married = true,
            cash = player.cash + gift
        )
        return updated to "${player.name} got married! Spun $giftSpin for ${formatMoney(gift)} in wedding gifts!"
    }

    fun applyHousePurchase(player: PlayerState, house: HouseOption?): Pair<PlayerState, String> {
        if (house == null) {
            val label = player.houseName.ifBlank { "Cozy Rental" }
            val updated = player.copy(houseName = label)
            return updated to "${player.name} kept ${label.lowercase()} and saved cash."
        }

        // Trade in previous home equity if upgrading
        val tradeIn = player.houseValue
        var newCash = player.cash + tradeIn - house.cost
        var newLoanDebt = player.loanDebt
        var bankLoansTaken = 0

        if (newCash < 0) {
            val shortfall = -newCash
            val loanIncrement = RoadOfFortuneBoard.BANK_LOAN_INCREMENT
            bankLoansTaken = (shortfall + loanIncrement - 1) / loanIncrement
            val borrowed = bankLoansTaken * loanIncrement
            newCash += borrowed
            newLoanDebt += borrowed
        }

        val updated = player.copy(
            cash = newCash,
            houseName = house.name,
            houseValue = house.resaleValue,
            loanDebt = newLoanDebt
        )
        val loanNote = if (bankLoansTaken > 0) {
            " (took ${formatMoney(bankLoansTaken * RoadOfFortuneBoard.BANK_LOAN_INCREMENT)} mortgage)"
        } else ""
        val tradeNote = if (tradeIn > 0) " after trading in previous home" else ""
        return updated to "${player.name} bought ${house.name} for ${formatMoney(house.cost)}$tradeNote$loanNote!"
    }

    fun applyFamilySpin(player: PlayerState, spin: Int): Pair<PlayerState, String> {
        return when {
            spin <= 2 -> {
                val updated = player.copy(hasPet = true, petType = "DOG")
                updated to "${player.name} spun $spin and adopted a Golden Pup!"
            }
            spin == 3 -> {
                val updated = player.copy(hasPet = true, petType = "CAT")
                updated to "${player.name} spun $spin and adopted a Ginger Kitty!"
            }
            spin <= 7 -> {
                val updated = player.copy(kidsCount = player.kidsCount + 1)
                updated to "${player.name} spun $spin and welcomed a child peg!"
            }
            else -> {
                val updated = player.copy(kidsCount = player.kidsCount + 2)
                updated to "${player.name} spun $spin — TWINS! Two new child pegs!"
            }
        }
    }

    fun applyLifeEvent(player: PlayerState, card: LifeEventCard): Pair<PlayerState, String> {
        val updated = player.copy(cash = player.cash + card.cashDelta)
        val verb = if (card.isGood) "collected ${formatMoney(card.cashDelta)}" else "paid ${formatMoney(-card.cashDelta)}"
        return updated to "${player.name}: ${card.title} ($verb)"
    }

    fun applyStockInvestment(player: PlayerState, invest: Boolean, spin: Int): Pair<PlayerState, String> {
        if (!invest) {
            val updated = player.copy(cash = player.cash + 10_000)
            return updated to "${player.name} collected a safe $10,000 bond dividend."
        }
        val stake = 20_000
        val payout = when {
            spin >= 8 -> 55_000
            spin >= 4 -> 30_000
            else -> 10_000
        }
        val net = payout - stake
        val updated = player.copy(cash = player.cash + net)
        val summary = if (net >= 0) "+${formatMoney(net)} profit" else "${formatMoney(net)} dip"
        return updated to "${player.name} invested $20,000, spun $spin ($summary)!"
    }

    fun applyNightSchool(player: PlayerState, enroll: Boolean): Pair<PlayerState, String> {
        if (!enroll) {
            return player to "${player.name} skipped Night School to keep cash."
        }
        val tuition = 20_000
        val raise = 20_000
        var newCash = player.cash - tuition
        var newDebt = player.loanDebt
        if (newCash < 0) {
            newCash += RoadOfFortuneBoard.BANK_LOAN_INCREMENT
            newDebt += RoadOfFortuneBoard.BANK_LOAN_INCREMENT
        }
        val newSalary = (player.salary + raise).coerceAtMost(140_000)
        val updated = player.copy(
            cash = newCash,
            loanDebt = newDebt,
            salary = newSalary,
            pathChoice = PathChoice.COLLEGE.name
        )
        return updated to "${player.name} completed Night School (-$20,000) for a +$20,000 raise (${formatMoney(newSalary)}/payday)!"
    }

    // --- Bot Decision Helpers ---

    fun chooseBotStartPath(personality: BotPersonality, random: Random = Random.Default): PathChoice {
        return when (personality) {
            BotPersonality.CAREER_CLIMBER -> PathChoice.COLLEGE
            BotPersonality.SAFE_SAVER -> PathChoice.CAREER
            BotPersonality.RISK_TAKER -> if (random.nextBoolean()) PathChoice.COLLEGE else PathChoice.CAREER
            BotPersonality.NONE -> PathChoice.CAREER
        }
    }

    fun chooseBotCareer(personality: BotPersonality, options: List<CareerOption>): CareerOption {
        return when (personality) {
            BotPersonality.CAREER_CLIMBER -> options.maxByOrNull { it.salary } ?: options.first()
            BotPersonality.RISK_TAKER -> options.firstOrNull { it.title.contains("Athlete") || it.title.contains("Doctor") }
                ?: options.maxByOrNull { it.salary } ?: options.first()
            BotPersonality.SAFE_SAVER -> options.firstOrNull { !it.highTaxVolatility }
                ?: options.maxByOrNull { it.salary } ?: options.first()
            BotPersonality.NONE -> options.first()
        }
    }

    fun chooseBotHouse(
        player: PlayerState,
        options: List<HouseOption>
    ): HouseOption? {
        val buyingPower = player.cash + player.houseValue
        val affordable = options.filter { it.cost <= buyingPower + 100_000 }
        return when (player.personalityEnum) {
            BotPersonality.RISK_TAKER -> {
                options.lastOrNull { it.cost <= buyingPower + 120_000 } ?: options.first()
            }
            BotPersonality.SAFE_SAVER -> {
                options.lastOrNull { it.cost <= buyingPower - 20_000 }
            }
            BotPersonality.CAREER_CLIMBER -> {
                affordable.getOrNull((affordable.size - 1).coerceAtMost(1)) ?: options.firstOrNull()
            }
            BotPersonality.NONE -> options.firstOrNull()
        }
    }

    fun chooseBotStockInvest(player: PlayerState): Boolean {
        return when (player.personalityEnum) {
            BotPersonality.RISK_TAKER -> true
            BotPersonality.CAREER_CLIMBER -> player.cash >= 35_000
            BotPersonality.SAFE_SAVER -> false
            BotPersonality.NONE -> false
        }
    }

    fun chooseBotNightSchool(player: PlayerState): Boolean {
        return when (player.personalityEnum) {
            BotPersonality.CAREER_CLIMBER -> true
            BotPersonality.RISK_TAKER -> player.cash >= 20_000
            BotPersonality.SAFE_SAVER -> player.cash >= 45_000
            BotPersonality.NONE -> false
        }
    }

    private fun isMandatoryStop(type: TileType): Boolean = when (type) {
        TileType.STOP_CAREER,
        TileType.STOP_MARRIAGE,
        TileType.STOP_HOUSE,
        TileType.STOP_FAMILY,
        TileType.RETIREMENT -> true
        else -> false
    }
}
