package com.example

import com.example.game.GameEngine
import com.example.game.RoadOfFortuneBoard
import com.example.model.BotPersonality
import com.example.model.PathChoice
import com.example.model.PendingDecision
import com.example.model.PlayerState
import com.example.model.TileType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GameEngineUnitTest {

    @Test
    fun expanded490TileBoardBranchesMergeAtTile61() {
        assertEquals(490, RoadOfFortuneBoard.tiles.size)
        assertEquals(61, RoadOfFortuneBoard.MERGE_TILE)
        assertEquals(36, RoadOfFortuneBoard.COLLEGE_END_TILE)
        assertEquals(60, RoadOfFortuneBoard.CAREER_END_TILE)
        assertEquals(489, RoadOfFortuneBoard.RETIREMENT_TILE)

        assertEquals(
            RoadOfFortuneBoard.MERGE_TILE,
            RoadOfFortuneBoard.nextTileIndex(RoadOfFortuneBoard.COLLEGE_END_TILE, PathChoice.COLLEGE)
        )
        assertEquals(
            RoadOfFortuneBoard.MERGE_TILE,
            RoadOfFortuneBoard.nextTileIndex(RoadOfFortuneBoard.CAREER_END_TILE, PathChoice.CAREER)
        )
        // Payday tiles should be spaced every 14 tiles along the main highway
        assertEquals(TileType.PAYDAY, RoadOfFortuneBoard.getTile(61).type)
        assertEquals(TileType.PAYDAY, RoadOfFortuneBoard.getTile(75).type)
        assertEquals(TileType.PAYDAY, RoadOfFortuneBoard.getTile(89).type)
    }

    @Test
    fun collegeLoanPaydaysAndProportionalTaxesMatchClassicScale() {
        val freshDriver = PlayerState(id = "p1", name = "Tester", cash = 20_000)
        val (collegeStudent, _) = GameEngine.applyStartPathChoice(freshDriver, PathChoice.COLLEGE)
        assertEquals(50_000, collegeStudent.loanDebt)
        assertEquals(20_000, collegeStudent.cash)

        // Start career branch -> stop at tile 39 (STOP_CAREER)
        val careerStart = PlayerState(
            id = "p2",
            name = "FastTrack",
            pathChoice = PathChoice.CAREER.name,
            tileIndex = 37,
            cash = 20_000,
            salary = 60_000,
            careerTitle = "Salesperson"
        )
        val stopResult = GameEngine.advancePlayer(careerStart, spin = 5, finishedCountSoFar = 0)
        assertEquals(39, stopResult.updatedPlayer.tileIndex)
        assertTrue(stopResult.pendingDecision is PendingDecision.ChooseCareer)

        // Exact salary Payday: tile 73 + spin 5 passes tile 75 (Payday)
        val earner = careerStart.copy(tileIndex = 73, salary = 80_000, careerTitle = "Software Engineer")
        val paydayResult = GameEngine.advancePlayer(earner, spin = 5, finishedCountSoFar = 0)
        assertEquals(1, paydayResult.paydaysCollected)
        assertEquals(20_000 + 80_000, paydayResult.updatedPlayer.cash)

        // Proportional tax brackets ($10K - $30K)
        assertEquals(30_000, GameEngine.calculateTaxDue(earner.copy(salary = 120_000, careerTitle = "Neurosurgeon")))
        assertEquals(22_000, GameEngine.calculateTaxDue(earner.copy(salary = 80_000, careerTitle = "Software Engineer")))
        assertEquals(16_000, GameEngine.calculateTaxDue(earner.copy(salary = 60_000, careerTitle = "Salesperson")))
        assertEquals(10_000, GameEngine.calculateTaxDue(earner.copy(salary = 50_000, careerTitle = "Teacher")))
    }

    @Test
    fun stockInvestmentNightSchoolAndTieredHousingWithMortgages() {
        val investor = PlayerState(id = "s1", cash = 40_000, salary = 70_000)
        val (richInvestor, _) = GameEngine.applyStockInvestment(investor, invest = true, spin = 9)
        assertEquals(75_000, richInvestor.cash)

        val (raisedPlayer, _) = GameEngine.applyNightSchool(richInvestor, enroll = true)
        assertEquals(55_000, raisedPlayer.cash)
        assertEquals(90_000, raisedPlayer.salary)

        // Buying $140K Townhouse Loft with $55K cash auto-adds $100K bank mortgage ($50K increments)
        val townhouse = RoadOfFortuneBoard.starterHouses.last()
        val (homeOwner, _) = GameEngine.applyHousePurchase(raisedPlayer, townhouse)
        assertEquals("Townhouse Loft", homeOwner.houseName)
        assertEquals(175_000, homeOwner.houseValue)
        assertEquals(100_000, homeOwner.loanDebt)
        assertEquals(15_000, homeOwner.cash)
        // Net worth = cash(15k) + houseValue(175k) - loanDebt(100k) = 90k
        assertEquals(90_000, homeOwner.totalNetWorth)
    }

    @Test
    fun botPersonalitiesDifferentiatePathAndHousing() {
        assertEquals(PathChoice.COLLEGE, GameEngine.chooseBotStartPath(BotPersonality.CAREER_CLIMBER))
        assertEquals(PathChoice.CAREER, GameEngine.chooseBotStartPath(BotPersonality.SAFE_SAVER))

        val safeBot = PlayerState(
            id = "b1",
            bot = true,
            botPersonality = BotPersonality.SAFE_SAVER.name,
            cash = 70_000
        )
        // Safe saver avoids Starter Homes when cash - 20k < $80K
        assertNull(GameEngine.chooseBotHouse(safeBot, RoadOfFortuneBoard.starterHouses))

        val riskBot = PlayerState(
            id = "b2",
            bot = true,
            botPersonality = BotPersonality.RISK_TAKER.name,
            cash = 420_000
        )
        // Risk taker splurges on top Luxury Estate when within buying + credit reach
        assertEquals("Beverly Grand Estate", GameEngine.chooseBotHouse(riskBot, RoadOfFortuneBoard.luxuryHouses)?.name)
    }

    @Test
    fun lifeEventCutsceneClassifierMapsCategories() {
        assertEquals(
            com.example.model.CutsceneCategory.CAR_REPAIR,
            GameEngine.classifyLifeEventCutscene(
                com.example.model.LifeEventCard("Hybrid Tune-Up", "Scheduled car maintenance", -10_000)
            )
        )
        assertEquals(
            com.example.model.CutsceneCategory.PAYDAY_GOLD,
            GameEngine.classifyLifeEventCutscene(
                com.example.model.LifeEventCard("Found Buried Treasure!", "Collector buys antique", 80_000)
            )
        )
        assertEquals(
            com.example.model.CutsceneCategory.MEDICAL,
            GameEngine.classifyLifeEventCutscene(
                com.example.model.LifeEventCard("Medical Co-Pay", "Routine hospital bill", -12_000)
            )
        )
        assertEquals(
            com.example.model.CutsceneCategory.TAX_OR_LOAN,
            GameEngine.classifyLifeEventCutscene(
                com.example.model.LifeEventCard("Property Tax Notice", "Butler County assessment", -15_000)
            )
        )
    }

    @Test
    fun hamiltonMapAndDistrictLabelsParseCleanly() {
        assertEquals(com.example.model.GameMap.HAMILTON_OH, com.example.model.GameMap.fromRaw(null))
        assertEquals(com.example.model.GameMap.HAMILTON_OH, com.example.model.GameMap.fromRaw("UNKNOWN"))
        assertEquals(com.example.model.GameMap.NEW_YORK, com.example.model.GameMap.fromRaw("NEW_YORK"))
        assertTrue(com.example.model.GameMap.HAMILTON_OH.unlocked)
        assertEquals("Butler County Courthouse • Great Miami River • High St. Strip", com.example.model.GameMap.HAMILTON_OH.subtitle)
        assertEquals("Lindenwald Estates", RoadOfFortuneBoard.getTile(RoadOfFortuneBoard.RETIREMENT_TILE).title)
        assertEquals("Courthouse & High St.", RoadOfFortuneBoard.getTile(180).stage.label)
    }

    @Test
    fun familySpinAdoptsDogAndCatAndSplineRouteFollowsBranch() {
        val basePlayer = PlayerState(id = "f1", name = "Driver", pathChoice = PathChoice.COLLEGE.name)

        val (withDog, _) = GameEngine.applyFamilySpin(basePlayer, spin = 2)
        assertTrue(withDog.hasPet)
        assertEquals("DOG", withDog.petType)

        val (withCat, _) = GameEngine.applyFamilySpin(basePlayer, spin = 3)
        assertTrue(withCat.hasPet)
        assertEquals("CAT", withCat.petType)

        // Verify College branch route steps continuously across COLLEGE_END_TILE -> MERGE_TILE
        val bridgeRoute = RoadOfFortuneBoard.buildTileRoute(34, 63, PathChoice.COLLEGE)
        assertEquals(listOf(34, 35, 36, 61, 62, 63), bridgeRoute)

        val midSample = RoadOfFortuneBoard.sampleRouteTransform(bridgeRoute, 2.5f)
        val t36 = RoadOfFortuneBoard.getTile(36)
        val t61 = RoadOfFortuneBoard.getTile(61)
        assertTrue(midSample.x in minOf(t36.worldX, t61.worldX) - 60f..maxOf(t36.worldX, t61.worldX) + 60f)
        assertTrue(midSample.z in minOf(t36.worldZ, t61.worldZ) - 60f..maxOf(t36.worldZ, t61.worldZ) + 60f)
    }
}
