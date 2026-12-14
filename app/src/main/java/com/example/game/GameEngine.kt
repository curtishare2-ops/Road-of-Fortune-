package com.example.game

import com.example.model.BotPersonality
import com.example.model.CareerOption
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
    val landedTileType: TileType,
    val retirementBonus: Int,
    val pendingDecision: PendingDecision?,
    val logMessage: String
)

object GameEngine {

    fun formatMoney(amount: Int): String {
        val absVal = kotlin.math.abs(amount)
        val formatted = "%,d".format(absVal)
        return if (amount < 0) "-$$formatted" else "$$formatted"
    }

    fun applyStartPathChoice(player: PlayerState, choice: PathChoice): Pair<PlayerState, String> {
        return if (choice == PathChoice.COLLEGE) {
            val updated = player.copy(
                pathChoice = PathChoice.COLLEGE.name,
                cash = player.cash - 20_000,
                careerTitle = "College Student",
                salary = 0
            )
            updated to "${player.name} chose College (-$20,000 tuition) for higher degree salaries!"
        } else {
            val updated = player.copy(
                pathChoice = PathChoice.CAREER.name,
                careerTitle = "Job Seeker"
            )
            updated to "${player.name} chose the Career Fast-Track!"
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
        var stoppedEarly = false

        for (step in 1..spin) {
            val nextIdx = RoadOfFortuneBoard.nextTileIndex(currentIdx, current.pathChoiceEnum)
            if (nextIdx == currentIdx) break
            currentIdx = nextIdx
            visited += currentIdx
            val tile = RoadOfFortuneBoard.getTile(currentIdx)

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
                bannerParts += if (isDegree) "graduated & picks a degree career!" else "picks a career!"
            }

            TileType.STOP_MARRIAGE -> {
                pendingDecision = PendingDecision.MarriageStop
                bannerParts += "stopped at Wedding Chapel!"
            }

            TileType.STOP_HOUSE -> {
                pendingDecision = PendingDecision.BuyHouseStop(RoadOfFortuneBoard.houseOptions)
                bannerParts += "arrived at Dream Real Estate!"
            }

            TileType.STOP_FAMILY -> {
                pendingDecision = PendingDecision.FamilySpinStop
                bannerParts += "reached Family & Pet Park!"
            }

            TileType.RETIREMENT -> {
                val order = finishedCountSoFar + 1
                retirementBonus = when (order) {
                    1 -> 100_000
                    2 -> 60_000
                    3 -> 35_000
                    else -> 20_000
                }
                current = current.copy(
                    finished = true,
                    finishOrder = order,
                    cash = current.cash + retirementBonus
                )
                bannerParts += "retired #${order} (+${formatMoney(retirementBonus)})!"
            }

            TileType.LIFE_EVENT -> {
                val card = RoadOfFortuneBoard.lifeEventCards.random(random)
                pendingDecision = PendingDecision.LifeEventReveal(card)
                bannerParts += "drew '${card.title}'"
            }

            TileType.PAYDAY -> {
                if (current.salary == 0) {
                    // College / pre-career bonus stipend
                    val stipend = 15_000
                    current = current.copy(cash = current.cash + stipend)
                    bannerParts += "earned $15,000 stipend"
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
        return if (house == null) {
            val updated = player.copy(houseName = "Cozy Rental", houseValue = 0)
            updated to "${player.name} decided to keep renting and save cash."
        } else {
            val updated = player.copy(
                cash = player.cash - house.cost,
                houseName = house.name,
                houseValue = house.resaleValue
            )
            updated to "${player.name} bought ${house.name} for ${formatMoney(house.cost)}!"
        }
    }

    fun applyFamilySpin(player: PlayerState, spin: Int): Pair<PlayerState, String> {
        return when {
            spin <= 3 -> {
                val updated = player.copy(hasPet = true)
                updated to "${player.name} spun $spin and adopted an adorable Golden Pup!"
            }
            spin <= 7 -> {
                val updated = player.copy(kidsCount = player.kidsCount + 1)
                updated to "${player.name} spun $spin and welcomed a baby into the backseat!"
            }
            else -> {
                val updated = player.copy(kidsCount = player.kidsCount + 2)
                updated to "${player.name} spun $spin — TWINS! Two new pegs in the backseat!"
            }
        }
    }

    fun applyLifeEvent(player: PlayerState, card: LifeEventCard): Pair<PlayerState, String> {
        val updated = player.copy(cash = player.cash + card.cashDelta)
        val verb = if (card.isGood) "collected ${formatMoney(card.cashDelta)}" else "paid ${formatMoney(-card.cashDelta)}"
        return updated to "${player.name}: ${card.title} ($verb)"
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
            BotPersonality.RISK_TAKER -> options.firstOrNull { it.title.contains("Racer") || it.title.contains("AI") }
                ?: options.maxByOrNull { it.salary } ?: options.first()
            BotPersonality.SAFE_SAVER -> options.sortedByDescending { it.salary }.first()
            BotPersonality.NONE -> options.first()
        }
    }

    fun chooseBotHouse(
        player: PlayerState,
        options: List<HouseOption>
    ): HouseOption? {
        val cash = player.cash
        return when (player.personalityEnum) {
            BotPersonality.RISK_TAKER -> {
                when {
                    cash >= 220_000 -> options.last() // Luxury Villa even on tight margin
                    cash >= 110_000 -> options[1]
                    else -> options.first()
                }
            }
            BotPersonality.SAFE_SAVER -> {
                when {
                    cash >= 390_000 -> options.last()
                    cash >= 230_000 -> options[1]
                    cash >= 120_000 -> options.first()
                    else -> null // Keeps cash buffer!
                }
            }
            BotPersonality.CAREER_CLIMBER -> {
                when {
                    cash >= 310_000 -> options.last()
                    cash >= 165_000 -> options[1]
                    else -> options.first()
                }
            }
            BotPersonality.NONE -> options.firstOrNull()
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
