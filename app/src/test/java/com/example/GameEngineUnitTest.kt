package com.example

import com.example.game.GameEngine
import com.example.game.RoadOfFortuneBoard
import com.example.model.BotPersonality
import com.example.model.PathChoice
import com.example.model.PendingDecision
import com.example.model.PlayerState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GameEngineUnitTest {

    @Test
    fun collegeAndCareerBranchesMergeCleanlyAtTile19() {
        assertEquals(64, RoadOfFortuneBoard.tiles.size)
        assertEquals(
            RoadOfFortuneBoard.MERGE_TILE,
            RoadOfFortuneBoard.nextTileIndex(RoadOfFortuneBoard.COLLEGE_END_TILE, PathChoice.COLLEGE)
        )
        assertEquals(
            RoadOfFortuneBoard.MERGE_TILE,
            RoadOfFortuneBoard.nextTileIndex(RoadOfFortuneBoard.CAREER_END_TILE, PathChoice.CAREER)
        )
    }

    @Test
    fun playerStopsOnMandatoryStopSpacesAndCollectsPayday() {
        val player = PlayerState(
            id = "p1",
            name = "Tester",
            pathChoice = PathChoice.CAREER.name,
            tileIndex = 11,
            cash = 25_000,
            salary = 75_000,
            careerTitle = "Executive Chef"
        )
        // Spinning 5 from tile 11 must stop early at tile 12 (STOP_CAREER)
        val stopResult = GameEngine.advancePlayer(player, spin = 5, finishedCountSoFar = 0)
        assertEquals(RoadOfFortuneBoard.CAREER_START_TILE + 1, stopResult.updatedPlayer.tileIndex)
        assertTrue(stopResult.pendingDecision is PendingDecision.ChooseCareer)

        // From tile 12, spinning 4 passes tile 13 (Payday) and lands on 16 (Payday)
        val paydayPlayer = player.copy(tileIndex = 12)
        val paydayResult = GameEngine.advancePlayer(paydayPlayer, spin = 4, finishedCountSoFar = 0)
        assertEquals(2, paydayResult.paydaysCollected)
        assertEquals(25_000 + 150_000, paydayResult.updatedPlayer.cash)
    }

    @Test
    fun botPersonalitiesDifferentiatePathAndHousing() {
        assertEquals(PathChoice.COLLEGE, GameEngine.chooseBotStartPath(BotPersonality.CAREER_CLIMBER))
        assertEquals(PathChoice.CAREER, GameEngine.chooseBotStartPath(BotPersonality.SAFE_SAVER))

        val richSafeBot = PlayerState(
            id = "b1",
            bot = true,
            botPersonality = BotPersonality.SAFE_SAVER.name,
            cash = 100_000
        )
        // Safe saver skips $90K condo when cash is below $120K buffer
        assertEquals(null, GameEngine.chooseBotHouse(richSafeBot, RoadOfFortuneBoard.houseOptions))

        val riskBot = PlayerState(
            id = "b2",
            bot = true,
            botPersonality = BotPersonality.RISK_TAKER.name,
            cash = 230_000
        )
        // Risk taker splurges on Luxury Villa
        assertEquals("Luxury Villa", GameEngine.chooseBotHouse(riskBot, RoadOfFortuneBoard.houseOptions)?.name)
    }
}
