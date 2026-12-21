package com.brunothesatellite.idlesteprpg

import com.brunothesatellite.idlesteprpg.engine.BalanceTelemetry
import com.brunothesatellite.idlesteprpg.engine.EndingSnapshot
import com.brunothesatellite.idlesteprpg.engine.EndingSnapshotBuilder
import com.brunothesatellite.idlesteprpg.engine.GameEngine
import com.brunothesatellite.idlesteprpg.engine.GameState
import com.brunothesatellite.idlesteprpg.engine.Item
import com.brunothesatellite.idlesteprpg.engine.OathProgress
import com.brunothesatellite.idlesteprpg.engine.OathsState
import com.brunothesatellite.idlesteprpg.engine.Upgrades
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class EndingSnapshotTest {

    private val day = LocalDate.of(2026, 12, 21)
    private val capturedAt = 1_796_000_000_000L

    @Test
    fun buildCapturesAllDisplayedValuesAndEquipment() {
        val sword = Item("sword", "Hache de guerre", "weapon", "legendary", "item/axe.png", 12, atk = 120)
        val state = GameState(
            floor = 501,
            level = 200,
            historyStart = "2026-12-01",
            totalSteps = 1_284_000,
            kills = 3_482,
            bosses = 124,
            streak = 11,
            gold = 18_420,
            goldEarned = 184_500,
            shards = 22,
            rations = 3,
            legendaryDrops = 38,
            maxFusionLevel = 4,
            upgradesTotal = 73,
            upgrades = Upgrades(blade = 50, breath = 48, swift = 44),
            elitesKilled = 67,
            chestsOpened = 318,
            huntsCompleted = 18,
            specialsResolved = 41,
            retreats = 7,
            oathsCompleted = 107,
            perfectDays = 29,
            oathsCompletedById = mapOf("oath_steps_3k" to 12, "oath_floor_1" to 9),
            equipment = listOf(sword),
            telemetry = BalanceTelemetry(
                normalFights = 3_412,
                normalWins = 3_356,
                bossFights = 151,
                bossWins = 124,
                combatCount = 3_563,
                combatMs = 136_819_200L,
                bossAttempts = mapOf(500 to 3),
                bossWinsByFloor = mapOf(500 to 1),
                bossFirstTryFloors = emptySet()
            )
        )

        val snapshot = EndingSnapshotBuilder.build(state, today = day, capturedAt = capturedAt)

        assertEquals(21, snapshot.days)
        assertEquals(500, snapshot.floor)
        assertEquals(200, snapshot.level)
        assertEquals(48, snapshot.biomes)
        assertEquals(1_284_000, snapshot.steps)
        assertEquals(3_482, snapshot.kills)
        assertEquals(124, snapshot.guardiansDefeated)
        assertEquals(11, snapshot.streak)
        assertEquals(3_412, snapshot.normalFights)
        assertEquals(3_356, snapshot.normalWins)
        assertEquals(151, snapshot.bossFights)
        assertEquals(124, snapshot.bossWins)
        assertEquals(3, snapshot.finalBossAttempts)
        assertEquals(1, snapshot.finalBossWins)
        assertEquals(136_819_200L, snapshot.combatMs)
        assertEquals(3_563, snapshot.combatCount)
        assertEquals(67, snapshot.elitesKilled)
        assertEquals(318, snapshot.chestsOpened)
        assertEquals(18, snapshot.huntsCompleted)
        assertEquals(41, snapshot.specialsResolved)
        assertEquals(7, snapshot.retreats)
        assertEquals(184_500, snapshot.goldEarned)
        assertEquals(18_420, snapshot.gold)
        assertEquals(22, snapshot.shards)
        assertEquals(3, snapshot.rations)
        assertEquals(38, snapshot.legendaryDrops)
        assertEquals(4, snapshot.maxFusionLevel)
        assertEquals(73, snapshot.upgradesTotal)
        assertEquals(142, snapshot.campLevels)
        assertEquals(listOf(sword), snapshot.equipment)
        assertEquals(20, snapshot.guardians.size)
        assertEquals(3, snapshot.guardians.first { it.floor == 500 }.attempts)
        assertEquals(1, snapshot.guardians.first { it.floor == 500 }.wins)
        assertEquals(107, snapshot.oathsCompleted)
        assertEquals(29, snapshot.perfectDays)
        assertEquals(12, snapshot.oathsCompletedById["oath_steps_3k"])
        assertEquals(capturedAt, snapshot.capturedAt)
        assertEquals(com.brunothesatellite.idlesteprpg.engine.SAVE_VERSION, snapshot.saveVersion)
        assertTrue(snapshot.oathsPartialHistory)
        assertTrue(snapshot.achievementProgress.isNotEmpty())
    }

    @Test
    fun snapshotDoesNotFollowLaterMutations() {
        val state = GameState(
            floor = 501,
            level = 200,
            totalSteps = 1_000_000,
            gold = 1_000,
            oathsCompleted = 4,
            oathsCompletedById = mapOf("oath_steps_3k" to 4)
        )
        val snapshot = EndingSnapshotBuilder.build(state, today = day, capturedAt = capturedAt)

        state.floor = 520
        state.level = 240
        state.totalSteps = 2_000_000
        state.gold = 99_999
        state.oathsCompleted = 20
        state.oathsCompletedById = mapOf("oath_steps_3k" to 20)
        state.equipment = emptyList()

        assertEquals(500, snapshot.floor)
        assertEquals(200, snapshot.level)
        assertEquals(1_000_000, snapshot.steps)
        assertEquals(1_000, snapshot.gold)
        assertEquals(4, snapshot.oathsCompleted)
        assertEquals(4, snapshot.oathsCompletedById["oath_steps_3k"])
    }

    @Test
    fun captureIfNeededOnlyWhileEndingIsPendingAndOnlyOnce() {
        val state = GameState(floor = 501, endingPending = false)
        assertFalse(EndingSnapshotBuilder.captureIfNeeded(state, today = day, now = capturedAt))
        assertNull(state.endingSnapshot)

        state.endingPending = true
        assertTrue(EndingSnapshotBuilder.captureIfNeeded(state, today = day, now = capturedAt))
        val first = state.endingSnapshot
        assertNotNull(first)
        assertEquals(capturedAt, first!!.capturedAt)

        state.level = 250
        assertFalse(EndingSnapshotBuilder.captureIfNeeded(state, today = day, now = capturedAt + 5_000))
        assertEquals(first, state.endingSnapshot)
    }

    @Test
    fun firstTryCounterSurvivesLaterFarmAndLegacyFormulaStillWorks() {
        val state = GameState(
            floor = 501,
            telemetry = BalanceTelemetry(
                bossAttempts = mapOf(1 to 3, 2 to 1, 3 to 1, 4 to 2, 5 to 3),
                bossWinsByFloor = mapOf(1 to 2, 2 to 1, 3 to 1, 4 to 0, 5 to 1),
                bossFirstTryFloors = setOf(1, 5)
            )
        )

        val snapshot = EndingSnapshotBuilder.build(state, today = day, capturedAt = capturedAt)

        // 1 et 5 : premier essai exact malgré des tentatives ultérieures de farm.
        // 2 et 3 : repli ancien (1 tentative, 1 victoire). 4 : aucune victoire.
        assertEquals(4, snapshot.firstTryWins)
        assertEquals(4, snapshot.firstTryTotal)
    }

    @Test
    fun oldSaveWithoutOathDetailIsNotMarkedTracked() {
        val state = GameState(floor = 501, oathsCompleted = 107)
        val snapshot = EndingSnapshotBuilder.build(state, today = day, capturedAt = capturedAt)

        assertFalse(snapshot.oathsDetailTracked)
        assertFalse(snapshot.oathsPartialHistory)
        assertEquals(0, snapshot.oathsTrackedTotal)
    }

    @Test
    fun snapshotRoundTripsThroughJson() {
        val state = GameState(
            floor = 501,
            oathsCompletedById = mapOf("oath_steps_3k" to 2),
            endingSnapshot = EndingSnapshot(capturedAt = capturedAt, level = 200)
        )
        val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
        val encoded = json.encodeToString(state)
        val decoded = json.decodeFromString<GameState>(encoded)

        assertNotNull(decoded.endingSnapshot)
        assertEquals(capturedAt, decoded.endingSnapshot!!.capturedAt)
        assertEquals(200, decoded.endingSnapshot!!.level)
        assertEquals(2, decoded.oathsCompletedById["oath_steps_3k"])
    }

    @Test
    fun checkOathsIncrementsPerOathCounter() {
        val state = GameState(
            day = "2026-12-21",
            floor = 20,
            stepsToday = 5_000
        )
        state.oaths = OathsState(
            date = "2026-12-21",
            selected = listOf(OathProgress("oath_steps_3k", 3_000, 3_000, false))
        )

        GameEngine.checkOaths(state)

        assertEquals(1, state.oathsCompleted)
        assertEquals(1, state.oathsCompletedById["oath_steps_3k"])
    }

    @Test
    fun gameEngineMarksFirstTryAtFirstWinAndKeepsItAfterFarm() {
        val state = GameState(floor = 5)
        GameEngine.startBoss(state)
        val first = state.fight!!
        first.enemyHp = 0.0
        first.elapsedMs = 5_000.0
        GameEngine.victory(state, first)

        assertEquals(1, state.telemetry.bossAttempts[5])
        assertTrue(5 in state.telemetry.bossFirstTryFloors)

        state.holdFloor = true
        state.floor = 5
        state.mode = "gate"
        state.fight = null
        GameEngine.startBoss(state)
        val farm = state.fight!!
        farm.enemyHp = 0.0
        farm.elapsedMs = 5_000.0
        GameEngine.victory(state, farm)

        assertEquals(2, state.telemetry.bossAttempts[5])
        assertTrue(5 in state.telemetry.bossFirstTryFloors)
    }
}
