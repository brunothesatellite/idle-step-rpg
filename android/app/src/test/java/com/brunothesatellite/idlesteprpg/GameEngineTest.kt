package com.brunothesatellite.idlesteprpg

import com.brunothesatellite.idlesteprpg.engine.GameEngine
import com.brunothesatellite.idlesteprpg.engine.GameState
import com.brunothesatellite.idlesteprpg.engine.BalanceReport
import com.brunothesatellite.idlesteprpg.engine.Buff
import com.brunothesatellite.idlesteprpg.engine.AutoOptimizePolicy
import com.brunothesatellite.idlesteprpg.engine.Balance
import com.brunothesatellite.idlesteprpg.engine.ChestData
import com.brunothesatellite.idlesteprpg.engine.FERVEUR_GRACE_MS
import com.brunothesatellite.idlesteprpg.engine.FightData
import com.brunothesatellite.idlesteprpg.engine.GATE_METERS
import com.brunothesatellite.idlesteprpg.engine.FirstSeen
import com.brunothesatellite.idlesteprpg.engine.ForgeOutcome
import com.brunothesatellite.idlesteprpg.engine.INVENTORY_CAP
import com.brunothesatellite.idlesteprpg.engine.Item
import com.brunothesatellite.idlesteprpg.engine.MAX_SHARDS
import com.brunothesatellite.idlesteprpg.engine.MAX_STEPS_PER_DAY
import com.brunothesatellite.idlesteprpg.engine.OfflineReport
import com.brunothesatellite.idlesteprpg.engine.OfflineMode
import com.brunothesatellite.idlesteprpg.engine.OfflinePolicy
import com.brunothesatellite.idlesteprpg.engine.OathProgress
import com.brunothesatellite.idlesteprpg.engine.OathsState
import com.brunothesatellite.idlesteprpg.engine.SAVE_VERSION
import com.brunothesatellite.idlesteprpg.engine.SHIELD_LOOT
import com.brunothesatellite.idlesteprpg.engine.SpecialData
import com.brunothesatellite.idlesteprpg.engine.TenacityState
import com.brunothesatellite.idlesteprpg.engine.Upgrades
import com.brunothesatellite.idlesteprpg.engine.fireTier
import com.brunothesatellite.idlesteprpg.engine.fusionRankLabel
import com.brunothesatellite.idlesteprpg.engine.itemBaseName
import com.brunothesatellite.idlesteprpg.engine.itemNameWithEffect
import com.brunothesatellite.idlesteprpg.engine.bossFor
import com.brunothesatellite.idlesteprpg.engine.lootFloorFor
import com.brunothesatellite.idlesteprpg.engine.oathsFor
import com.brunothesatellite.idlesteprpg.engine.statsOf
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class GameEngineTest {

    @Test
    fun farmModeIsOffByDefault() {
        assertEquals(false, GameState().holdFloor)
    }

    @Test
    fun guardianGateRequiresOneThousandSteps() {
        fun walk(steps: Double): GameState {
            val state = GameState().apply {
                floor = 7
                distance = 0.0
                nextFight = GATE_METERS.toInt()
                stepBank = steps
                mode = "walk"
            }
            GameEngine.tick(state, 20_000.0)
            return state
        }

        val nineHundred = walk(900.0)
        assertEquals("walk", nineHundred.mode)
        assertEquals(90.0, nineHundred.distance, 0.001)

        val thousand = walk(1_000.0)
        assertEquals("gate", thousand.mode)
        assertEquals(GATE_METERS, thousand.distance, 0.001)
        assertNotNull(thousand.pendingBoss)
    }

    @Test
    fun orphanSpecialModeResumesWalking() {
        val state = GameState().apply {
            floor = 8
            mode = "special"
            special = null
            distance = 80.0
            nextFight = 80
            stepBank = 1_000.0
        }
        GameEngine.tick(state, 1_000.0)
        assertEquals("walk", state.mode)
        assertEquals(90, state.nextFight)
        assertTrue(state.distance > 80.0)
    }

    @Test
    fun dayResetClosesPendingSpecialAndResumesWalking() {
        val state = GameState().apply {
            day = LocalDate.now().minusDays(1).toString()
            floor = 8
            mode = "special"
            distance = 80.0
            nextFight = 80
            special = SpecialData(
                type = "source",
                title = "SOURCE CLAIRE",
                text = "Une eau tiède miroite entre les dalles.",
                acceptLabel = "BOIRE · 1 RATION"
            )
        }
        GameEngine.ensureDay(state)
        assertNull(state.special)
        assertEquals("walk", state.mode)
        assertEquals(90, state.nextFight)
    }

    @Test
    fun inconsistentNextFightStopsAtGuardianGate() {
        val state = GameState().apply {
            floor = 11
            distance = 690.0
            nextFight = 999
            stepBank = 100.0
            mode = "walk"
        }
        GameEngine.tick(state, 100.0)
        assertEquals(11, state.floor)
        assertEquals(GATE_METERS, state.distance, 0.01)
        assertEquals("gate", state.mode)
        assertNotNull(state.pendingBoss)
    }

    @Test
    fun holdFloorKeepsFloorAfterBoss() {
        val state = GameState().apply {
            floor = 10
            holdFloor = true
            shards = 0
            rations = 0
            oaths.bossesClaimed = true
        }
        val fight = FightData(
            enemyName = "Roi des Cryptes",
            enemyIcon = "mon/lich.png",
            enemyLevel = 12,
            enemyHp = 1.0,
            enemyMaxHp = 100.0,
            enemyAtk = 0.0,
            enemyIntervalMs = 1250,
            gold = 100,
            xp = 100,
            isBoss = true
        )
        GameEngine.victory(state, fight)
        assertEquals(10, state.floor)
        assertEquals(1, state.shards)
        assertEquals(1, state.rations)
        assertEquals(0.0, state.distance, 0.001)
        assertEquals(10, state.nextFight)
        assertEquals(1, state.bossKills[bossFor(10).id])
        assertEquals("walk", state.mode)
    }

    @Test
    fun normalVictoryKeepsHpForAttrition() {
        val state = GameState().apply {
            floor = 5
            hp = 123.0
            mode = "fight"
        }
        val fight = FightData(
            enemyName = "Rat des cryptes",
            enemyIcon = "mon/rat.png",
            enemyLevel = 5,
            enemyHp = 1.0,
            enemyMaxHp = 100.0,
            enemyAtk = 0.0,
            enemyIntervalMs = 1250,
            gold = 10,
            xp = 0
        )
        GameEngine.victory(state, fight)
        assertEquals(123.0, state.hp, 0.001)
        assertEquals("walk", state.mode)
    }

    @Test
    fun guardianVictorySummaryCapturesLootAndCreditedGains() {
        val state = GameState().apply {
            floor = 11
            holdFloor = false
            shards = 0
            rations = 0
            gold = 0
            xp = 0
            inventory = emptyList()
            stash = emptyList()
            oaths.bossesClaimed = true
        }
        val fight = FightData(
            enemyName = "Roi des Cryptes",
            enemyIcon = "mon/lich.png",
            enemyLevel = 13,
            enemyHp = 1.0,
            enemyMaxHp = 100.0,
            enemyAtk = 0.0,
            enemyIntervalMs = 1250,
            gold = 100,
            xp = 80,
            isBoss = true,
            modifier = "BERSERK"
        )
        val expectedGold = GameEngine.goldGain(state, 100)
        GameEngine.victory(state, fight)

        val summary = state.guardianVictoryQueue.single()
        assertEquals(11, summary.clearedFloor)
        assertEquals(12, summary.resultingFloor)
        assertEquals(13, summary.bossLevel)
        assertEquals("BERSERK", summary.modifier)
        assertEquals(expectedGold, summary.gold)
        assertEquals(80, summary.xp)
        assertEquals(3, summary.shards)
        assertEquals(2, summary.rations)
        assertFalse(summary.farm)
        assertFalse(summary.smited)
        assertFalse(summary.shardsCapped)
        assertFalse(summary.rationsCapped)
        assertTrue(summary.firstVictory)
        assertNotNull(summary.item)
        assertTrue(state.inventory.any { it.id == summary.item?.id })
        assertFalse(summary.itemToStash)
        assertTrue(summary.consumables.isNotEmpty())
        assertEquals(0, summary.milestoneFloor)

        assertTrue(GameEngine.dismissGuardianVictorySummary(state))
        assertTrue(state.guardianVictoryQueue.isEmpty())
        assertFalse(GameEngine.dismissGuardianVictorySummary(state))
    }

    @Test
    fun guardianVictorySummaryMarksFarmCapAndKeepsFloor() {
        val state = GameState().apply {
            floor = 10
            holdFloor = true
            shards = 0
            rations = 0
            farmBossesToday = Balance.Target.FARM_BOSS_REWARD_CAP
            inventory = emptyList()
            stash = emptyList()
            oaths.bossesClaimed = true
        }
        val fight = FightData(
            enemyName = "Roi des Cryptes",
            enemyIcon = "mon/lich.png",
            enemyLevel = 12,
            enemyHp = 1.0,
            enemyMaxHp = 100.0,
            enemyAtk = 0.0,
            enemyIntervalMs = 1250,
            gold = 100,
            xp = 100,
            isBoss = true
        )
        GameEngine.victory(state, fight)

        val summary = state.guardianVictoryQueue.single()
        assertTrue(summary.farm)
        assertTrue(summary.farmRewardCapReached)
        assertEquals(10, summary.clearedFloor)
        assertEquals(10, summary.resultingFloor)
        assertEquals(0, summary.shards)
        assertEquals(0, summary.rations)
        assertNotNull(summary.item)
        assertTrue(summary.consumables.isNotEmpty())
        assertEquals(0, summary.milestoneFloor)
    }

    @Test
    fun smitedGuardianSummaryHasNoLootOrShards() {
        val state = GameState().apply {
            floor = 12
            shards = 0
            rations = 0
            inventory = emptyList()
            stash = emptyList()
            oaths.bossesClaimed = true
        }
        val fight = FightData(
            enemyName = "Roi des Cryptes",
            enemyIcon = "mon/lich.png",
            enemyLevel = 14,
            enemyHp = 0.0,
            enemyMaxHp = 100.0,
            enemyAtk = 0.0,
            enemyIntervalMs = 1250,
            gold = 100,
            xp = 100,
            isBoss = true,
            smiteWin = true
        )
        GameEngine.victory(state, fight)

        val summary = state.guardianVictoryQueue.single()
        assertTrue(summary.smited)
        assertNull(summary.item)
        assertTrue(summary.consumables.isEmpty())
        assertEquals(0, summary.shards)
        assertEquals(0, summary.rations)
        assertEquals(13, summary.resultingFloor)
        assertTrue(summary.gold > 0)
    }

    @Test
    fun finalBossSummaryCarriesMilestoneAndEndingFlagOnce() {
        val state = GameState().apply {
            floor = 500
            shards = 0
            rations = 0
            inventory = emptyList()
            stash = emptyList()
            oaths.bossesClaimed = true
        }
        val fight = FightData(
            enemyName = "L'Âme Première",
            enemyIcon = "mon/cerebov.png",
            enemyLevel = 501,
            enemyHp = 0.0,
            enemyMaxHp = 200_000.0,
            enemyAtk = 600.0,
            enemyIntervalMs = 1250,
            gold = 500,
            xp = 5_000,
            isBoss = true,
            enemyId = "cerebov"
        )
        GameEngine.victory(state, fight)

        val first = state.guardianVictoryQueue.single()
        assertTrue(first.ending)
        assertEquals(500, first.milestoneFloor)
        assertTrue(first.milestoneGold > 0)
        assertTrue(state.endingPending)

        assertTrue(GameEngine.dismissGuardianVictorySummary(state))
        state.endingPending = false
        GameEngine.victory(state, fight.copy())
        val second = state.guardianVictoryQueue.single()
        assertFalse(second.ending)
    }

    @Test
    fun guardianVictoryQueueSurvivesJsonRoundTrip() {
        val state = GameState().apply {
            floor = 11
            inventory = emptyList()
            stash = emptyList()
            oaths.bossesClaimed = true
        }
        GameEngine.victory(
            state,
            FightData(
                enemyName = "Roi des Cryptes",
                enemyIcon = "mon/lich.png",
                enemyLevel = 11,
                enemyHp = 0.0,
                enemyMaxHp = 100.0,
                enemyAtk = 0.0,
                enemyIntervalMs = 1250,
                gold = 100,
                xp = 100,
                isBoss = true
            )
        )
        val json = Json { encodeDefaults = true; ignoreUnknownKeys = true }
        val restored = json.decodeFromString<GameState>(json.encodeToString(state))
        val summary = restored.guardianVictoryQueue.single()
        assertEquals(state.guardianVictoryQueue.single().bossName, summary.bossName)
        assertEquals(state.guardianVictoryQueue.single().item?.id, summary.item?.id)
        assertEquals(state.guardianVictoryQueue.single().consumables, summary.consumables)
    }

    @Test
    fun offlineAbsenceQueuesGuardianSummary() {
        val state = GameState().apply {
            floor = 10
            mode = "boss"
            stepsToday = 100
            stepBank = 1.0
            hp = 10_000.0
            oaths.bossesClaimed = true
            fight = FightData(
                enemyName = "Roi des Cryptes",
                enemyIcon = "mon/lich.png",
                enemyLevel = 12,
                enemyHp = 0.5,
                enemyMaxHp = 100.0,
                enemyAtk = 0.0,
                enemyIntervalMs = 60_000L,
                gold = 100,
                xp = 100,
                isBoss = true,
                heroTimerMs = 0.0,
                enemyTimerMs = 60_000.0
            )
        }
        val beforeBosses = state.bosses
        GameEngine.simulateAbsence(state, elapsedMs = 5_000L)
        assertTrue(state.bosses > beforeBosses)
        assertEquals(1, state.guardianVictoryQueue.size)
        assertEquals(bossFor(10).name, state.guardianVictoryQueue.single().bossName)
    }

    @Test
    fun normalBossVictoryAdvancesFloor() {
        val state = GameState().apply {
            floor = 10
            holdFloor = false
            shards = 0
            oaths.bossesClaimed = true
        }
        val fight = FightData(
            enemyName = "Roi des Cryptes",
            enemyIcon = "mon/lich.png",
            enemyLevel = 12,
            enemyHp = 1.0,
            enemyMaxHp = 100.0,
            enemyAtk = 0.0,
            enemyIntervalMs = 1250,
            gold = 100,
            xp = 100,
            isBoss = true
        )
        GameEngine.victory(state, fight)
        assertEquals(11, state.floor)
        assertEquals(11, state.shards)
        assertEquals(1, state.bossKills[bossFor(10).id])
    }

    @Test
    fun discoveredItemsAreTracked() {
        val state = GameState()
        GameEngine.addLoot(
            state,
            Item("codex_test", "Relique de test · VAMPIRISME", "talisman", "rare", "item/misc_box.png", 1)
        )
        assertEquals(true, "Relique de test" in state.discoveredItems)
    }

    @Test
    fun absenceSimulationConsumesPartOfTheReserve() {
        val state = GameState().apply {
            floor = 1
            level = 50
            hp = 20_000.0
            stepsToday = 20_000
            stepBank = 20_000.0
            mode = "walk"
            oaths.bossesClaimed = true
            upgrades.blade = 40
            upgrades.breath = 40
            upgrades.swift = 40
        }
        val sim = GameEngine.simulateAbsence(state, 10L * 60L * 1000L)
        assertTrue(sim.stepsConsumed > 0)
        assertTrue(sim.remainingBank < 20_000)
        assertTrue(sim.simulatedMs > 0L)
        // Jamais plus de 30 % des pas du jour.
        assertTrue(sim.stepsConsumed <= 6_100)
        assertEquals(sim.stepsConsumed, state.offlineStepsToday)
    }

    @Test
    fun absenceSimulationStopsAtGuardianGateWithoutEngaging() {
        val state = GameState().apply {
            floor = 1
            level = 50
            hp = 20_000.0
            stepsToday = 20_000
            stepBank = 20_000.0
            mode = "walk"
            distance = 80.0
            nextFight = GATE_METERS.toInt()
            oaths.bossesClaimed = true
            upgrades.blade = 40
            upgrades.breath = 40
            upgrades.swift = 40
        }
        val sim = GameEngine.simulateAbsence(state, 10L * 60L * 1000L)
        assertTrue(sim.stoppedOnBoss)
        assertEquals(0, sim.floors)
        assertEquals(0, sim.bosses)
        assertEquals("gate", state.mode)
        assertEquals(1, state.floor)
        assertNotNull(state.pendingBoss)
        assertNull(state.fight)
        assertTrue(sim.stepsConsumed > 0)
        assertTrue("simulatedMs=${sim.simulatedMs}", sim.simulatedMs < 10L * 60L * 1000L)
    }

    @Test
    fun absenceSimulationRespectsTheDailyBudget() {
        // 30 % des pas du jour, indépendamment du stock disponible.
        val reference = GameState().apply { stepsToday = 10_000 }
        assertEquals(3_000, GameEngine.offlineBudget(reference))

        val state = GameState().apply {
            floor = 1
            level = 50
            hp = 20_000.0
            stepsToday = 10_000
            stepBank = 20_000.0
            mode = "walk"
            oaths.bossesClaimed = true
        }
        var total = 0
        repeat(20) {
            total += GameEngine.simulateAbsence(state, 60L * 60L * 1000L).stepsConsumed
        }
        // Plusieurs reprises dans la même journée ne peuvent pas dépasser le quota.
        assertTrue("total consommé: $total", total <= 3_100)
        assertEquals(total, state.offlineStepsToday)
        assertTrue(
            "budget restant: ${GameEngine.offlineBudget(state)}",
            GameEngine.offlineBudget(state) < 3_100
        )
    }

    @Test
    fun absenceSimulationSkipsCamp() {
        val state = GameState().apply {
            stepsToday = 20_000
            stepBank = 20_000.0
            mode = "camp"
        }
        val sim = GameEngine.simulateAbsence(state, 60L * 60L * 1000L)
        assertEquals(true, sim.skippedCamp)
        assertEquals(0, sim.stepsConsumed)
        assertEquals(20_000, sim.remainingBank)
    }

    @Test
    fun offlineReportsMergeIntoOneSummary() {
        val absence = OfflineReport(
            days = 0, steps = 0, distanceMeters = 120, combats = 3,
            gold = 40, floors = 1, kills = 3, minutes = 12,
            stepsConsumed = 1_200, remainingSteps = 800, reason = "absence",
            stoppedOnBoss = true
        )
        val garmin = OfflineReport(
            days = 2, steps = 5_000, distanceMeters = 500,
            reason = "garmin", remainingSteps = 5_800
        )
        val merged = GameEngine.mergeOfflineReports(absence, garmin)!!
        assertEquals(2, merged.days)
        assertEquals(5_000, merged.steps)
        assertEquals(1_200, merged.stepsConsumed)
        assertEquals(3, merged.combats)
        assertEquals("mixed", merged.reason)
        assertEquals(5_800, merged.remainingSteps)
        assertTrue(merged.stoppedOnBoss)
    }

    @Test
    fun offlineReportsSumSimulatedDefeats() {
        val first = OfflineReport(
            days = 0, steps = 0, distanceMeters = 100,
            defeats = 2, defeated = true, reason = "absence"
        )
        val second = OfflineReport(
            days = 1, steps = 500, distanceMeters = 50, reason = "garmin"
        )
        val merged = GameEngine.mergeOfflineReports(first, second)!!
        assertEquals(2, merged.defeats)
        assertEquals(true, merged.defeated)
        assertEquals(1, merged.days)
        assertEquals("mixed", merged.reason)
    }

    @Test
    fun absenceSimulationNeverLeavesAnActiveFight() {
        val state = GameState().apply {
            floor = 5
            level = 10
            stepsToday = 10_000
            stepBank = 10_000.0
            mode = "fight"
            fight = FightData(
                enemyName = "Colosse de test",
                enemyIcon = "x",
                enemyLevel = 10,
                enemyHp = 1_000_000.0,
                enemyMaxHp = 1_000_000.0,
                enemyAtk = 0.0,
                enemyIntervalMs = 60_000L,
                gold = 0,
                xp = 0
            )
        }
        val retreatsBefore = state.retreats
        // Le plafond tombe au milieu du combat : il doit être terminé hors écran.
        val sim = GameEngine.simulateAbsence(state, 60_000L, capMs = 500L)
        assertNull(state.fight)
        assertTrue(state.mode != "fight" && state.mode != "boss")
        assertEquals(1, sim.defeats)
        assertEquals(1, state.retreats - retreatsBefore)
        // La prolongation de combat ne consomme pas de pas.
        assertEquals(0, sim.stepsConsumed)
    }

    @Test
    fun earlyReturnSettlesActiveBossFightWithoutSteps() {
        val state = GameState().apply {
            floor = 10
            level = 10
            day = LocalDate.now().toString()
            mode = "boss"
            stepsToday = 100
            stepBank = 0.0
            hp = 10_000.0
            oaths.bossesClaimed = true
            distance = GATE_METERS
            fight = FightData(
                enemyName = "Roi des Cryptes",
                enemyIcon = "mon/lich.png",
                enemyLevel = 12,
                enemyHp = 0.5,
                enemyMaxHp = 100.0,
                enemyAtk = 0.0,
                enemyIntervalMs = 60_000L,
                gold = 100,
                xp = 100,
                isBoss = true,
                heroTimerMs = 0.0,
                enemyTimerMs = 60_000.0
            )
        }
        val sim = GameEngine.simulateAbsence(state, elapsedMs = 10L * 60L * 1000L)
        assertNull(state.fight)
        assertEquals("walk", state.mode)
        assertEquals(11, state.floor)
        assertEquals(0, sim.stepsConsumed)
        assertEquals(0, state.offlineStepsToday)
        assertEquals(1, sim.bosses)
        assertEquals(1, sim.floors)
        assertTrue(sim.gold > 0)
        assertTrue(sim.combats > 0)
        assertTrue(sim.simulatedMs > 0L)
        assertFalse(sim.stoppedOnBoss)
        assertEquals(1, state.guardianVictoryQueue.size)
        assertTrue(state.recentHits.isEmpty())
    }

    @Test
    fun earlyReturnSettlesActiveBossFightAsDefeat() {
        val state = GameState().apply {
            floor = 10
            level = 1
            day = LocalDate.now().toString()
            mode = "boss"
            stepsToday = 100
            stepBank = 0.0
            hp = 10.0
            distance = GATE_METERS
            fight = FightData(
                enemyName = "Roi des Cryptes",
                enemyIcon = "mon/lich.png",
                enemyLevel = 12,
                enemyHp = 1_000_000.0,
                enemyMaxHp = 1_000_000.0,
                enemyAtk = 1_000_000_000.0,
                enemyIntervalMs = 500L,
                gold = 100,
                xp = 100,
                isBoss = true,
                heroTimerMs = 60_000.0,
                enemyTimerMs = 0.0
            )
        }
        val sim = GameEngine.simulateAbsence(state, elapsedMs = 10L * 60L * 1000L)
        assertNull(state.fight)
        assertEquals("farmWait", state.mode)
        assertNull(state.pendingBoss)
        assertEquals(1, sim.defeats)
        assertTrue(sim.defeated)
        assertEquals(1, state.retreats)
        assertEquals(0, sim.stepsConsumed)
        assertEquals(80.0, state.distance, 0.001)
        assertEquals(90, state.nextFight)
        assertTrue(state.guardianVictoryQueue.isEmpty())
        assertTrue(state.recentHits.isEmpty())
    }

    @Test
    fun earlyReturnSettlesFightEvenWithZeroOfflinePolicy() {
        val state = GameState().apply {
            floor = 5
            level = 10
            day = LocalDate.now().toString()
            mode = "fight"
            stepsToday = 1_000
            stepBank = 1_000.0
            hp = 10_000.0
            fight = FightData(
                enemyName = "Loup",
                enemyIcon = "mon/wolf.png",
                enemyLevel = 5,
                enemyHp = 0.5,
                enemyMaxHp = 100.0,
                enemyAtk = 0.0,
                enemyIntervalMs = 60_000L,
                gold = 10,
                xp = 10,
                heroTimerMs = 0.0,
                enemyTimerMs = 60_000.0
            )
        }
        val sim = GameEngine.simulateAbsence(
            state,
            elapsedMs = 60_000L,
            policy = OfflinePolicy(percent = 0)
        )
        assertNull(state.fight)
        assertEquals("walk", state.mode)
        assertEquals(1_000.0, state.stepBank, 0.001)
        assertEquals(0, sim.stepsConsumed)
        assertEquals(0, state.offlineStepsToday)
        assertEquals(1, sim.kills)
        assertTrue(sim.gold > 0)
    }

    @Test
    fun earlyReturnSettlesFightWithFractionalBank() {
        val state = GameState().apply {
            floor = 5
            level = 10
            day = LocalDate.now().toString()
            mode = "fight"
            stepsToday = 1_000
            stepBank = 0.5
            hp = 10_000.0
            fight = FightData(
                enemyName = "Loup",
                enemyIcon = "mon/wolf.png",
                enemyLevel = 5,
                enemyHp = 0.5,
                enemyMaxHp = 100.0,
                enemyAtk = 0.0,
                enemyIntervalMs = 60_000L,
                gold = 10,
                xp = 10,
                heroTimerMs = 0.0,
                enemyTimerMs = 60_000.0
            )
        }
        val sim = GameEngine.simulateAbsence(state, elapsedMs = 60_000L)
        assertNull(state.fight)
        assertEquals("walk", state.mode)
        assertEquals(0.5, state.stepBank, 0.001)
        assertEquals(0, sim.stepsConsumed)
        assertEquals(1, sim.combats)
    }

    @Test
    fun earlyReturnAtGateReportsStoppedOnBoss() {
        val state = GameState().apply {
            floor = 7
            day = LocalDate.now().toString()
            mode = "gate"
            stepsToday = 1_000
            stepBank = 0.0
            pendingBoss = FightData(
                enemyName = "Gardien",
                enemyIcon = "mon/boss.png",
                enemyLevel = 10,
                enemyHp = 100.0,
                enemyMaxHp = 100.0,
                enemyAtk = 10.0,
                enemyIntervalMs = 900L,
                gold = 10,
                xp = 10,
                isBoss = true
            )
        }
        val sim = GameEngine.simulateAbsence(state, elapsedMs = 10L * 60L * 1000L)
        assertEquals("gate", state.mode)
        assertNotNull(state.pendingBoss)
        assertNull(state.fight)
        assertTrue(sim.stoppedOnBoss)
        assertEquals(0, sim.stepsConsumed)
    }

    @Test
    fun earlyReturnNormalizesOrphanFightMode() {
        val state = GameState().apply {
            floor = 5
            day = LocalDate.now().toString()
            mode = "boss"
            stepsToday = 1_000
            stepBank = 0.0
            fight = null
        }
        val sim = GameEngine.simulateAbsence(state, elapsedMs = 60_000L)
        assertEquals("walk", state.mode)
        assertNull(state.fight)
        assertEquals(0, sim.stepsConsumed)
        assertFalse(sim.stoppedOnBoss)
    }

    @Test
    fun finalBossFightIsRestoredToGateWithoutOfflineResolution() {
        val state = GameState().apply {
            floor = Balance.Target.ENDGAME_FINAL_FLOOR
            level = 100
            day = LocalDate.now().toString()
            mode = "boss"
            stepsToday = 5_000
            stepBank = 5_000.0
            hp = 777.0
            ferveur = 42
            gameClockMs = 12_345L
            distance = GATE_METERS
            fight = FightData(
                enemyName = "L'Âme Première · BLINDÉ",
                enemyIcon = "mon/cerebov.png",
                enemyId = "cerebov",
                enemyLevel = 502,
                enemyHp = 100.0,
                enemyMaxHp = 1_000.0,
                enemyAtk = 25.0,
                enemyIntervalMs = 900L,
                gold = 1_000,
                xp = 1_000,
                isBoss = true,
                modifier = "BLINDÉ",
                ability = "jugement",
                abilityLabel = "Jugement",
                heroTimerMs = 12.0,
                enemyTimerMs = 34.0,
                elapsedMs = 5_000.0,
                pressureTriggered = true,
                pressureStage2 = true,
                burstPending = true,
                finalPhase = 2,
                phase2 = true,
                healCut = 0.3,
                usedRation = true,
                heroHits = 7,
                enemyHits = 4
            )
        }
        val sim = GameEngine.simulateAbsence(state, elapsedMs = 10L * 60L * 1000L)
        assertEquals("gate", state.mode)
        assertNull(state.fight)
        val pending = state.pendingBoss
        assertNotNull(pending)
        assertEquals("L'Âme Première · BLINDÉ", pending!!.enemyName)
        assertEquals("BLINDÉ", pending.modifier)
        assertEquals("jugement", pending.ability)
        assertEquals(502, pending.enemyLevel)
        assertEquals(1_000.0, pending.enemyHp, 0.001)
        assertEquals(1_000.0, pending.enemyMaxHp, 0.001)
        assertEquals(25.0, pending.enemyAtk, 0.001)
        assertEquals(0.0, pending.elapsedMs, 0.001)
        assertEquals(0, pending.finalPhase)
        assertFalse(pending.pressureTriggered)
        assertFalse(pending.burstPending)
        assertFalse(pending.usedRation)
        assertEquals(380.0, pending.heroTimerMs, 0.001)
        assertEquals(900.0, pending.enemyTimerMs, 0.001)
        assertEquals(777.0, state.hp, 0.001)
        assertEquals(42, state.ferveur)
        assertEquals(12_345L, state.gameClockMs)
        assertEquals(0, state.retreats)
        assertEquals(0, state.bosses)
        assertEquals(Balance.Target.ENDGAME_FINAL_FLOOR, state.floor)
        assertFalse(state.endingPending)
        assertFalse(state.endingSeen)
        assertTrue(state.guardianVictoryQueue.isEmpty())
        assertEquals(5_000.0, state.stepBank, 0.001)
        assertEquals(0, sim.stepsConsumed)
        assertEquals(0, state.offlineStepsToday)
        assertEquals(0L, sim.simulatedMs)
        assertTrue(sim.stoppedOnBoss)
        assertFalse(sim.defeated)
        assertEquals(0, sim.bosses)
        assertEquals(0, sim.floors)
    }

    @Test
    fun offlineSimulationLeavesFinalBossFightUntouched() {
        val state = GameState().apply {
            floor = Balance.Target.ENDGAME_FINAL_FLOOR
            day = LocalDate.now().toString()
            mode = "boss"
            stepsToday = 5_000
            stepBank = 0.0
            hp = 777.0
            fight = FightData(
                enemyName = "L'Âme Première",
                enemyIcon = "mon/cerebov.png",
                enemyId = "cerebov",
                enemyLevel = 502,
                enemyHp = 100.0,
                enemyMaxHp = 1_000.0,
                enemyAtk = 25.0,
                enemyIntervalMs = 900L,
                gold = 1_000,
                xp = 1_000,
                isBoss = true
            )
        }
        val sim = GameEngine.simulateOffline(state, maxIterations = 100)
        assertEquals("boss", state.mode)
        assertNotNull(state.fight)
        assertEquals(100.0, state.fight!!.enemyHp, 0.001)
        assertEquals(777.0, state.hp, 0.001)
        assertNull(state.pendingBoss)
        assertEquals(0, sim.combats)
        assertEquals(0, sim.gold)
        assertEquals(0, sim.floors)
        assertEquals(0, sim.kills)
        assertTrue(state.guardianVictoryQueue.isEmpty())
    }

    @Test
    fun offlineSimulationCarriesLootAndDefeatMetrics() {
        val state = GameState().apply {
            floor = 10
            level = 10
            day = LocalDate.now().toString()
            mode = "boss"
            stepsToday = 100
            stepBank = 0.0
            hp = 10_000.0
            oaths.bossesClaimed = true
            fight = FightData(
                enemyName = "Roi des Cryptes",
                enemyIcon = "mon/lich.png",
                enemyLevel = 12,
                enemyHp = 0.5,
                enemyMaxHp = 100.0,
                enemyAtk = 0.0,
                enemyIntervalMs = 60_000L,
                gold = 100,
                xp = 100,
                isBoss = true,
                heroTimerMs = 0.0,
                enemyTimerMs = 60_000.0
            )
        }
        val sim = GameEngine.simulateOffline(state, maxIterations = 100)
        assertNull(state.fight)
        assertEquals(1, sim.bosses)
        assertEquals(1, sim.floors)
        assertTrue(sim.gold > 0)
        assertTrue(sim.lootItems.isNotEmpty())
        assertEquals(1, state.guardianVictoryQueue.size)
    }

    @Test
    fun earlySettlementAppliesDayRollover() {
        val yesterday = LocalDate.now().minusDays(1).toString()
        val state = GameState().apply {
            floor = 5
            level = 10
            day = yesterday
            lastActiveDay = yesterday
            mode = "fight"
            stepsToday = 1_000
            offlineStepsToday = 500
            stepBank = 0.0
            ferveur = 40
            hp = 10_000.0
            fight = FightData(
                enemyName = "Loup",
                enemyIcon = "mon/wolf.png",
                enemyLevel = 5,
                enemyHp = 0.5,
                enemyMaxHp = 100.0,
                enemyAtk = 0.0,
                enemyIntervalMs = 60_000L,
                gold = 10,
                xp = 10,
                heroTimerMs = 0.0,
                enemyTimerMs = 60_000.0
            )
        }
        val sim = GameEngine.simulateAbsence(state, elapsedMs = 60_000L)
        assertEquals(LocalDate.now().toString(), state.day)
        assertEquals(0, state.stepsToday)
        assertEquals(0, state.offlineStepsToday)
        assertEquals(0, state.ferveur)
        assertNull(state.fight)
        assertEquals(0, sim.stepsConsumed)
        assertTrue(sim.kills >= 1)
    }

    @Test
    fun lethalHeroHitPublishesLastHit() {
        val state = GameState().apply {
            floor = 5
            level = 10
            stepsToday = 1_000
            stepBank = 0.0
            hp = 100.0
            mode = "fight"
            fight = FightData(
                enemyName = "Cible",
                enemyIcon = "x",
                enemyLevel = 1,
                enemyHp = 1.0,
                enemyMaxHp = 1.0,
                enemyAtk = 0.0,
                enemyIntervalMs = 60_000L,
                gold = 1,
                xp = 1
            )
        }
        GameEngine.tick(state, 500.0)
        assertNull(state.fight)
        val hit = state.recentHits.last()
        assertNotNull(hit)
        assertEquals(true, hit!!.onEnemy)
        assertTrue(hit.damage >= 1)
    }

    @Test
    fun enemyHitPublishesLastHit() {
        val state = GameState().apply {
            floor = 5
            level = 10
            stepsToday = 1_000
            stepBank = 0.0
            hp = 100.0
            mode = "fight"
            fight = FightData(
                enemyName = "Cible",
                enemyIcon = "x",
                enemyLevel = 1,
                enemyHp = 1_000_000.0,
                enemyMaxHp = 1_000_000.0,
                enemyAtk = 10.0,
                enemyIntervalMs = 60_000L,
                gold = 0,
                xp = 0,
                heroTimerMs = 999_999.0,
                enemyTimerMs = 0.0
            )
        }
        GameEngine.tick(state, 500.0)
        val hit = state.recentHits.last()
        assertNotNull(hit)
        assertEquals(false, hit!!.onEnemy)
        assertTrue(hit.damage >= 1)
    }

    @Test
    fun farmVictoryLogsFarmKillAndHeal() {
        val state = GameState().apply {
            floor = 5
            level = 10
            stepsToday = 1_000
            stepBank = 0.0
            hp = 50.0
            mode = "fight"
            farmKills = 2
            distance = 40.0
            nextFight = 50
            fight = FightData(
                enemyName = "Cible de farm",
                enemyIcon = "x",
                enemyLevel = 1,
                enemyHp = 1.0,
                enemyMaxHp = 1.0,
                enemyAtk = 0.0,
                enemyIntervalMs = 60_000L,
                gold = 1,
                xp = 1,
                farm = true
            )
        }
        GameEngine.tick(state, 500.0)
        assertEquals("walk", state.mode)
        assertEquals(0, state.farmKills)
        assertTrue(state.hp > 50.0)
        assertTrue(state.journal.any { it.text == "Fin du repli — le sentier reprend" })
        assertTrue(
            state.journal.any {
                it.text.startsWith("Farm · Cible de farm") && it.text.contains("PV")
            }
        )
    }

    @Test
    fun bossKillsAreMigratedFromBestiary() {
        val state = GameState().apply {
            version = 2
            floor = 12
            bestiary = mapOf("Roi des Cryptes · RAPIDE" to 2, "Hydre de Lerne" to 1)
        }
        GameEngine.migrate(state)
        assertEquals(2, state.bossKills["lich"])
        assertEquals(1, state.bossKills["lernaean_hydra01"])
        assertEquals(SAVE_VERSION, state.version)
    }

    @Test
    fun victoryRecordsMobFirstEncounter() {
        val state = GameState().apply { floor = 12 }
        val fight = FightData(
            enemyName = "Gobelin",
            enemyIcon = "mon/goblin.png",
            enemyLevel = 12,
            enemyHp = 1.0,
            enemyMaxHp = 1.0,
            enemyAtk = 1.0,
            enemyIntervalMs = 1250,
            gold = 1,
            xp = 1,
            tier = "mid"
        )
        GameEngine.victory(state, fight)
        assertEquals(FirstSeen("catacombs", 12, "mid", 12), state.firstSeen["goblin"])
    }

    @Test
    fun victoryRecordsBossBaseNameAndFirstEncounter() {
        val state = GameState().apply { floor = 30 }
        val fight = FightData(
            enemyName = "Balrug · BLINDÉ",
            enemyIcon = "mon/balrug.png",
            enemyLevel = 32,
            enemyHp = 1.0,
            enemyMaxHp = 1.0,
            enemyAtk = 1.0,
            enemyIntervalMs = 1250,
            gold = 1,
            xp = 1,
            isBoss = true,
            modifier = "BLINDÉ",
            tier = "boss"
        )
        GameEngine.victory(state, fight)
        assertEquals(1, state.bestiary[bossFor(30).id])
        assertTrue(state.bestiary.keys.none { it.contains(" · ") })
        assertEquals(1, state.bossKills[bossFor(30).id])
        assertEquals(FirstSeen("ash", 30, "boss", 32), state.bossFirstSeen[bossFor(30).id])
    }

    @Test
    fun migrateSplitsSharedMobsAndErasesUndiscoveredBiomes() {
        val state = GameState().apply {
            version = 5
            floor = 25
            bestiary = mapOf(
                "Chauve-souris" to 30,
                "Kobold" to 12,
                "Balrug" to 10,
                "Manticore" to 8,
                "Golem de fer" to 6,
                "Bête de glace" to 4
            )
            bossKills = mapOf("Balrug" to 6, "Manticore" to 2, "Golem de fer" to 1)
            firstSeen = mapOf(
                "Chauve-souris" to FirstSeen("crypts", 1, "easy", 1),
                "Manticore" to FirstSeen("ash", 21, "mid", 21),
                "Golem de fer" to FirstSeen("forge", 31, "mid", 31)
            )
        }
        GameEngine.migrate(state)
        assertEquals(SAVE_VERSION, state.version)
        assertEquals(30, state.bestiary["bat"])
        assertEquals(30, state.bestiary["bat_galeries"])
        assertNull(state.bestiary["bat_neiges"])
        assertEquals(12, state.bestiary["kobold"])
        assertNull(state.bestiary["kobold_mineur"])
        assertEquals(4, state.bestiary["balrug_fallen"])
        assertNull(state.bestiary["balrug"])
        assertNull(state.bestiary["manticore"])
        assertEquals(6, state.bestiary["manticore_ember"])
        assertNull(state.bestiary["iron_golem"])
        assertNull(state.bestiary["iron_golem_chipped"])
        assertNull(state.bestiary["iron_golem_workshop"])
        assertNull(state.bestiary["ice_beast"])
        assertEquals("crypts", state.firstSeen["bat"]?.biomeKey)
        assertNull(state.firstSeen["bat_galeries"])
        assertEquals("ash", state.firstSeen["manticore_ember"]?.biomeKey)
        assertNull(state.firstSeen["iron_golem_workshop"])
    }

    @Test
    fun migrateCopiesToDiscoveredLaterBiomes() {
        val state = GameState().apply {
            version = 5
            floor = 45
            bestiary = mapOf("Golem de fer" to 6, "Loup noir" to 9, "Troll de fer" to 4)
            bossKills = mapOf("Golem de fer" to 1)
            firstSeen = mapOf(
                "Golem de fer" to FirstSeen("forge", 31, "mid", 31)
            )
        }
        GameEngine.migrate(state)
        assertEquals(5, state.bestiary["iron_golem_chipped"])
        assertEquals(5, state.bestiary["iron_golem_workshop"])
        assertEquals("forge", state.firstSeen["iron_golem_workshop"]?.biomeKey)
        assertNull(state.firstSeen["iron_golem_chipped"])
        assertEquals(9, state.bestiary["wolf_snow"])
        assertNull(state.bestiary["wolf"])
        assertEquals(4, state.bestiary["iron_troll"])
        assertEquals(4, state.bestiary["iron_troll_molten"])
    }

    @Test
    fun cleanupErasesUndiscoveredMobsOnEveryLoad() {
        val state = GameState().apply {
            version = 6
            floor = 25
            bestiary = mapOf(
                "Bête de glace" to 4,
                "Chauve-souris des neiges" to 3,
                "Chauve-souris" to 5
            )
            firstSeen = mapOf(
                "Bête de glace" to FirstSeen("peaks", 41, "easy", 40)
            )
        }
        GameEngine.migrate(state)
        assertNull(state.bestiary["ice_beast"])
        assertNull(state.bestiary["bat_neiges"])
        assertEquals(5, state.bestiary["bat"])
        assertNull(state.firstSeen["ice_beast"])
    }

    @Test
    fun cleanupErasesBossCountersForUndiscoveredBiomes() {
        val state = GameState().apply {
            version = 6
            floor = 36
            bossKills = mapOf(
                "Seigneur de la Forge" to 2,
                "Dragon de givre" to 2,
                "Dragon d'orage" to 1,
                "Mère des Abysses" to 1,
                "L'Âme Première" to 1
            )
            bossFirstSeen = mapOf(
                "Seigneur de la Forge" to FirstSeen("forge", 31, "boss", 33),
                "Dragon de givre" to FirstSeen("peaks", 41, "boss", 43)
            )
            bestiary = mapOf("Dragon d'orage" to 4, "Seigneur de la Forge" to 2)
        }
        GameEngine.migrate(state)
        assertEquals(2, state.bossKills["iron_giant_lord"])
        assertNull(state.bossKills["ice_dragon"])
        assertNull(state.bossKills["storm_dragon"])
        assertEquals(1, state.bossKills["jormungandr_mother"])
        assertNull(state.bossKills["cerebov"])
        assertNotNull(state.bossFirstSeen["iron_giant_lord"])
        assertNull(state.bossFirstSeen["ice_dragon"])
        assertNull(state.bestiary["storm_dragon"])
    }

    @Test
    fun cleanupKeepsBossCountersForDiscoveredCimes() {
        val state = GameState().apply {
            version = 6
            floor = 45
            bossKills = mapOf("Dragon de givre" to 2, "Dragon d'orage" to 1)
            bossFirstSeen = mapOf(
                "Dragon de givre" to FirstSeen("peaks", 41, "boss", 43)
            )
        }
        GameEngine.migrate(state)
        assertEquals(2, state.bossKills["ice_dragon"])
        assertEquals(1, state.bossKills["storm_dragon"])
        assertNotNull(state.bossFirstSeen["ice_dragon"])
    }

    @Test
    fun migrateMergesBossSuffixesAndBackfillsFirstSeen() {
        val state = GameState().apply {
            version = 4
            bestiary = mapOf("Roi des Cryptes · RAPIDE" to 2, "Gobelin" to 3)
            floor = 20
        }
        GameEngine.migrate(state)
        assertEquals(2, state.bestiary["Roi des Cryptes"])
        assertTrue(state.bestiary.keys.none { it.contains(" · ") })
        assertEquals(FirstSeen("crypts", 1, "boss", 3), state.bossFirstSeen["lich"])
        assertEquals(FirstSeen("catacombs", 11, "easy", 10), state.firstSeen["goblin"])
    }

    @Test
    fun migrateV7ConvertsNamesToStableIds() {
        val state = GameState().apply {
            version = 6
            floor = 45
            bestiary = mapOf(
                "Chauve-souris" to 7,
                "Golem de fer" to 5,
                "Bête de glace" to 2,
                "Balrug" to 3
            )
            bossKills = mapOf("Balrug" to 4, "Dragon de givre" to 2)
            firstSeen = mapOf(
                "Chauve-souris" to FirstSeen("crypts", 3, "easy", 2),
                "Golem de fer" to FirstSeen("forge", 31, "mid", 31)
            )
            bossFirstSeen = mapOf(
                "Balrug" to FirstSeen("ash", 21, "boss", 23)
            )
        }
        GameEngine.migrate(state)
        assertEquals(SAVE_VERSION, state.version)
        assertEquals(7, state.bestiary["bat"])
        assertEquals(5, state.bestiary["iron_golem_chipped"])
        assertEquals(2, state.bestiary["ice_beast"])
        assertEquals(3, state.bestiary["balrug_fallen"])
        assertEquals(4, state.bossKills["balrug"])
        assertEquals(2, state.bossKills["ice_dragon"])
        assertEquals(FirstSeen("crypts", 3, "easy", 2), state.firstSeen["bat"])
        assertEquals(FirstSeen("forge", 31, "mid", 31), state.firstSeen["iron_golem_chipped"])
        assertEquals(FirstSeen("ash", 21, "boss", 23), state.bossFirstSeen["balrug"])
        assertTrue(state.bestiary.keys.none { it == "Chauve-souris" || it == "Golem de fer" })
    }

    @Test
    fun migrateV5ToV7KeepsSplitCounts() {
        val state = GameState().apply {
            version = 5
            floor = 45
            bestiary = mapOf("Chauve-souris" to 30, "Golem de fer" to 6)
            bossKills = mapOf("Golem de fer" to 1)
            firstSeen = mapOf(
                "Chauve-souris" to FirstSeen("crypts", 1, "easy", 1)
            )
        }
        GameEngine.migrate(state)
        assertEquals(30, state.bestiary["bat"])
        assertEquals(30, state.bestiary["bat_galeries"])
        assertEquals(30, state.bestiary["bat_neiges"])
        assertEquals(5, state.bestiary["iron_golem_chipped"])
        assertEquals(5, state.bestiary["iron_golem_workshop"])
    }

    @Test
    fun ingestStepsIsIdempotent() {
        val state = GameState()
        val day = LocalDate.of(2026, 11, 16)
        GameEngine.ingestSteps(state, 500, day)
        assertEquals(500, state.stepsToday)
        assertEquals(500.0, state.stepBank, 0.001)
        assertEquals(10, state.ferveur)

        GameEngine.ingestSteps(state, 500, day)
        assertEquals(500.0, state.stepBank, 0.001)

        GameEngine.ingestSteps(state, 700, day)
        assertEquals(700.0, state.stepBank, 0.001)
        assertEquals(6, state.rations)
    }

    @Test
    fun rebaseAfterSourceChangeDoesNotCreditSteps() {
        val state = GameState()
        val day = LocalDate.of(2026, 11, 16)
        GameEngine.ingestSteps(state, 4000, day)
        val bankBefore = state.stepBank

        // Nouvelle source qui annonce beaucoup plus le même jour.
        GameEngine.rebaseHistory(state, mapOf(day.toString() to 9000), day)
        assertEquals(9000, state.stepsToday)
        assertEquals(bankBefore, state.stepBank, 0.001)

        // Le premier import qui recoupe la base ne crédite rien…
        GameEngine.ingestSteps(state, 9000, day)
        assertEquals(bankBefore, state.stepBank, 0.001)

        // … et seuls les pas suivants comptent.
        GameEngine.ingestSteps(state, 9400, day)
        assertEquals(bankBefore + 400.0, state.stepBank, 0.001)
    }

    @Test
    fun rebaseWithLowerTotalKeepsCurrentProgress() {
        val state = GameState()
        val day = LocalDate.of(2026, 11, 17)
        GameEngine.ingestSteps(state, 6000, day)
        val bankBefore = state.stepBank

        GameEngine.rebaseHistory(state, mapOf(day.toString() to 2000), day)
        assertEquals(6000, state.stepsToday)
        assertEquals(bankBefore, state.stepBank, 0.001)

        GameEngine.ingestSteps(state, 6500, day)
        assertEquals(bankBefore + 500.0, state.stepBank, 0.001)
    }

    @Test
    fun dayChangeResetsDailyCounters() {
        val state = GameState()
        val day1 = LocalDate.of(2026, 11, 16)
        val day2 = LocalDate.of(2026, 11, 17)
        GameEngine.ensureDay(state, day1)
        state.stepsToday = 3200
        state.ferveur = 64
        state.processedSteps = 3200

        GameEngine.ensureDay(state, day2)
        assertEquals(0, state.stepsToday)
        assertEquals(0, state.ferveur)
        assertEquals(0, state.processedSteps)
        assertEquals(day2.toString(), state.day)
    }

    @Test
    fun baseStatsAreCoherent() {
        val state = GameState()
        val stats = statsOf(state)
        assertTrue(stats.maxHp > 0)
        assertTrue(stats.atk > 0)
        assertTrue(stats.vit >= 1.0)
        state.level = 5
        assertTrue(statsOf(state).maxHp > stats.maxHp)
    }

    @Test
    fun firstImportOnlyCountsTodayThenRecoversSinceThatDate() {
        val state = GameState()
        val first = LocalDate.of(2026, 11, 16)
        val initial = GameEngine.ingestHistory(
            state,
            mapOf("2026-11-14" to 4_000, "2026-11-15" to 5_000, "2026-11-16" to 2_500),
            first
        )
        assertNull(initial)
        assertEquals("2026-11-16", state.historyStart)
        assertEquals(2_500, state.stepsToday)
        assertEquals(2_500.0, state.stepBank, 0.001)

        // Deux jours plus tard : la veille manquante est rattrapée, mais jamais
        // les jours antérieurs à la première connexion.
        val report = GameEngine.ingestHistory(
            state,
            mapOf(
                "2026-11-14" to 4_000,
                "2026-11-15" to 5_000,
                "2026-11-16" to 2_500,
                "2026-11-17" to 8_000,
                "2026-11-18" to 300
            ),
            first.plusDays(2)
        )
        assertNotNull(report)
        assertEquals(1, report!!.days)
        assertEquals(8_000, report.steps)
        assertEquals(300, state.stepsToday)
        assertEquals(10_800.0, state.stepBank, 0.001)
    }

    @Test
    fun historyImportIsIdempotentAndReported() {
        val state = GameState()
        val start = LocalDate.of(2026, 11, 14)
        val today = LocalDate.of(2026, 11, 16)
        GameEngine.ingestHistory(state, mapOf("2026-11-14" to 4_000), start)
        state.stepBank = 0.0

        val days = mapOf(
            "2026-11-14" to 4_000,
            "2026-11-15" to 5_000,
            "2026-11-16" to 2_500
        )
        val report = GameEngine.ingestHistory(state, days, today)
        assertNotNull(report)
        assertEquals(1, report!!.days)
        assertEquals(5_000, report.steps)
        assertEquals(2_500, state.stepsToday)
        assertEquals(7_500.0, state.stepBank, 0.001)

        val again = GameEngine.ingestHistory(state, days, today)
        assertNull(again)
        assertEquals(7_500.0, state.stepBank, 0.001)
        assertEquals(0, state.lastAdded)
    }

    @Test
    fun historyImportIsCappedButLedgerAdvances() {
        val state = GameState()
        state.historyStart = "2026-11-01"
        val today = LocalDate.of(2026, 11, 16)
        val days = (1..6).associate {
            "2026-11-${it.toString().padStart(2, '0')}" to 20_000
        }
        val report = GameEngine.ingestHistory(state, days, today)
        assertNotNull(report)
        assertEquals(100_000, report!!.steps)
        assertEquals(100_000.0, state.stepBank, 0.001)

        val again = GameEngine.ingestHistory(state, days, today)
        assertNull(again)
        assertEquals(100_000.0, state.stepBank, 0.001)
    }

    @Test
    fun daysBeforeFirstConnectionAreNeverCounted() {
        val state = GameState()
        state.historyStart = "2026-11-10"
        val today = LocalDate.of(2026, 11, 12)
        val report = GameEngine.ingestHistory(
            state,
            mapOf("2026-11-08" to 30_000, "2026-11-09" to 12_000),
            today
        )
        assertNull(report)
        assertEquals(0, state.stepsToday)
        assertEquals(0.0, state.stepBank, 0.001)
        assertEquals(0, state.stepLedger.size)
    }

    @Test
    fun marathonDayIsImportedWithoutTruncation() {
        val state = GameState()
        state.historyStart = "2026-11-15"
        val today = LocalDate.of(2026, 11, 16)
        val report = GameEngine.ingestHistory(
            state,
            mapOf("2026-11-15" to 45_000),
            today
        )
        assertNotNull(report)
        assertEquals(45_000, report!!.steps)
        assertEquals(45_000.0, state.stepBank, 0.001)
    }

    @Test
    fun dailyStepsAreClamped() {
        val state = GameState()
        val today = LocalDate.of(2026, 11, 16)
        GameEngine.ingestSteps(state, MAX_STEPS_PER_DAY + 25_000, today)
        assertEquals(MAX_STEPS_PER_DAY, state.stepsToday)
    }

    @Test
    fun dailyOathsGrantRewardsAutomatically() {
        val state = GameState()
        val today = LocalDate.of(2026, 11, 16)
        state.oaths = OathsState(
            date = today.toString(),
            selected = listOf(OathProgress("oath_steps_3k", 3_000))
        )
        state.genRations = 24
        state.genShards = 12
        val gold = state.gold
        val shards = state.shards
        GameEngine.ingestSteps(state, 3_000, today)
        assertTrue(state.oaths.selected.single().claimed)
        assertEquals(gold + 120, state.gold)
        assertEquals(shards + 1, state.shards)
        assertEquals(1, state.oathsCompleted)
        assertTrue(state.journal.any { it.text.contains("Serment accompli · 3 000 pas") })
    }

    @Test
    fun dayChangeRenewsOathsAndCounters() {
        val state = GameState()
        val day1 = LocalDate.of(2026, 11, 16)
        val day2 = LocalDate.of(2026, 11, 17)
        state.oaths = OathsState(
            date = day1.toString(),
            selected = listOf(OathProgress("oath_steps_3k", 3_000))
        )
        GameEngine.ingestSteps(state, 3_000, day1)
        assertTrue(state.oaths.selected.single().claimed)
        GameEngine.ensureDay(state, day2)
        assertEquals(day2.toString(), state.oaths.date)
        assertEquals(3, state.oaths.selected.size)
        assertTrue(state.oaths.selected.none { it.claimed })
        assertEquals(0, state.bossesToday)
        assertEquals(0, state.chestsToday)
        assertEquals(3_000, state.stepLedger["2026-11-16"])
    }

    @Test
    fun chestQueueIsLimitedAndExpires() {
        val state = GameState()
        assertTrue(GameEngine.spawnChest(state))
        assertTrue(GameEngine.spawnChest(state))
        assertEquals(1, state.chestQueue.size)
        assertEquals(false, GameEngine.spawnChest(state))

        val first = state.chest!!
        state.chest = first.copy(expiresAt = System.currentTimeMillis() - 1_000)
        GameEngine.expireChests(state)
        assertNotNull(state.chest)
        assertTrue(state.chestQueue.isEmpty())
        assertTrue(state.journal.any { it.text.contains("disparu après 24 h") })
    }

    @Test
    fun ferveurDecaysAfterTwoHoursWithoutSteps() {
        val state = GameState()
        state.ferveur = 20
        state.lastStepAt = System.currentTimeMillis() - 2L * 60L * 60L * 1000L - 10 * 60_000L
        GameEngine.tick(state, 100.0)
        assertTrue(state.ferveur < 20)
    }

    @Test
    fun ferveurDecaysOnRealTimeEvenWhenGameClockIsFrozen() {
        val now = System.currentTimeMillis()
        val state = GameState().apply {
            gameClockMs = 10_000L
            ferveur = 50
            lastStepAt = now - FERVEUR_GRACE_MS - 10 * 60_000L
            ferveurDecayAt = lastStepAt
        }
        GameEngine.tick(state, 100.0)
        assertEquals(10_100L, state.gameClockMs)
        assertTrue(state.ferveur < 50)
    }

    @Test
    fun ferveurConsumablesStampRealTimeWhileTimersUseGameClock() {
        val state = GameState().apply {
            gameClockMs = 10_000L
            hp = 1.0
            ferveur = 0
            consumables = mapOf("herbe_lune" to 1, "champignon_braise" to 1)
        }
        val before = System.currentTimeMillis()
        assertTrue(GameEngine.useConsumable(state, "herbe_lune").good)
        val after = System.currentTimeMillis()
        assertTrue(state.lastStepAt in before..after)
        assertEquals(state.lastStepAt, state.ferveurDecayAt)
        assertEquals(10_000L, state.gameClockMs)

        state.hp = 1.0
        state.lastStepAt = 0L
        state.ferveurDecayAt = 0L
        val before2 = System.currentTimeMillis()
        assertTrue(GameEngine.useConsumable(state, "champignon_braise").good)
        val after2 = System.currentTimeMillis()
        assertTrue(state.lastStepAt in before2..after2)
        assertEquals(state.lastStepAt, state.ferveurDecayAt)
        assertEquals(10_000L, state.gameClockMs)
    }

    @Test
    fun ingestStepsStampsFerveurTimersInRealTime() {
        val state = GameState().apply {
            gameClockMs = 10_000L
            ferveur = 0
        }
        val before = System.currentTimeMillis()
        GameEngine.ingestSteps(state, 500, LocalDate.of(2026, 12, 14))
        val after = System.currentTimeMillis()
        assertEquals(10_000L, state.gameClockMs)
        assertTrue(state.lastStepAt in before..after)
        assertEquals(state.lastStepAt, state.ferveurDecayAt)
        assertTrue(state.ferveur > 0)
    }

    @Test
    fun debugAddStepsStampsFerveurTimersInRealTime() {
        val state = GameState().apply {
            gameClockMs = 10_000L
            ferveur = 0
        }
        val before = System.currentTimeMillis()
        GameEngine.debugAddSteps(state, 500)
        val after = System.currentTimeMillis()
        assertEquals(10_000L, state.gameClockMs)
        assertTrue(state.lastStepAt in before..after)
        assertEquals(state.lastStepAt, state.ferveurDecayAt)
    }

    @Test
    fun equipBestSelectsStrongestPerSlot() {
        val state = GameState()
        val strong = Item(
            id = "strong_weapon",
            name = "Lame de test",
            slot = "weapon",
            rarity = "legendary",
            icon = "item/long_sword3.png",
            level = 10,
            atk = 120,
            effect = "vampirisme",
            value = 999
        )
        state.inventory = state.inventory + strong
        val equippedBefore = state.equipment.first { it.slot == "weapon" }.id
        val swaps = GameEngine.equipBest(state)
        assertTrue(swaps >= 1)
        assertEquals("strong_weapon", state.equipment.first { it.slot == "weapon" }.id)
        assertTrue(state.inventory.any { it.id == equippedBefore })
    }

    @Test
    fun equipBestKeepsManuallyEquippedSlot() {
        val manual = Item(
            id = "manual_weapon",
            name = "Lame manuelle",
            slot = "weapon",
            rarity = "rare",
            icon = "item/long_sword3.png",
            level = 1,
            atk = 5
        )
        val strong = Item(
            id = "strong_weapon",
            name = "Lame forte",
            slot = "weapon",
            rarity = "legendary",
            icon = "item/long_sword3.png",
            level = 10,
            atk = 120
        )
        val state = GameState().copy(
            equipment = listOf(manual),
            inventory = listOf(strong)
        )
        val swaps = GameEngine.equipBest(state, skipSlots = setOf("weapon"))
        assertEquals(0, swaps)
        assertEquals("manual_weapon", state.equipment.first { it.slot == "weapon" }.id)
    }

    @Test
    fun effectStatsAreAggregated() {
        val state = GameState()
        state.equipment = state.equipment.map {
            if (it.slot == "weapon") it.copy(effect = "vampirisme") else it
        } + Item(
            id = "guard",
            name = "Rempart",
            slot = "body",
            rarity = "epic",
            icon = "item/plate1.png",
            level = 5,
            hp = 40,
            effect = "rempart",
            value = 100
        )
        val stats = statsOf(state)
        assertTrue(stats.lifesteal > 0)
        assertTrue(stats.damageReduction > 0)
    }

    @Test
    fun lockedItemsAreNotSoldAndCommonsCanBeBulkSold() {
        val state = GameState()
        state.inventory = listOf(
            Item("common_locked", "Commun verrouillé", "weapon", "common", "item/spear2.png", 1, atk = 2, value = 10, locked = true),
            Item("common_free", "Commun libre", "weapon", "common", "item/spear2.png", 1, atk = 2, value = 12)
        )
        assertEquals(false, GameEngine.sellItem(state, "common_locked"))
        val gold = GameEngine.sellCommons(state)
        assertEquals(12, gold)
        assertTrue(state.inventory.any { it.id == "common_locked" })
        assertTrue(state.inventory.none { it.id == "common_free" })
    }

    @Test
    fun fusionNeedsThreeAndRaisesRarity() {
        val state = GameState()
        state.inventory = (1..3).map {
            Item("rare_$it", "Rare $it", "weapon", "rare", "item/mace2.png", 3, atk = 10 + it, value = 50)
        }
        val fused = GameEngine.fuseItem(state, "rare_1")
        assertNotNull(fused)
        assertEquals("epic", fused!!.rarity)
        assertEquals(32, fused.atk)
        assertEquals(1, state.inventory.size)
        assertEquals(fused.id, state.inventory.first().id)
    }

    @Test
    fun fusionAlwaysKeepsTheOpenedItem() {
        val state = GameState()
        state.inventory = (1..4).map {
            Item("rare_$it", "Rare $it", "weapon", "rare", "item/mace2.png", 3, atk = 10 + it, value = 50)
        }
        val weakest = state.inventory.first { it.id == "rare_1" }
        assertTrue(GameEngine.canFuse(state, weakest))
        val fused = GameEngine.fuseItem(state, "rare_1")
        assertNotNull(fused)
        assertEquals("epic", fused!!.rarity)
        assertTrue(state.inventory.none { it.id == "rare_1" })
        assertEquals(2, state.inventory.size)
    }

    @Test
    fun fusionStoresBaseNameAndRank() {
        val state = GameState()
        state.inventory = (1..3).map {
            Item("rare_$it", "Lame runique", "weapon", "rare", "item/mace2.png", 3, atk = 10, value = 50)
        }
        val once = GameEngine.fuseItem(state, "rare_1")
        assertNotNull(once)
        assertEquals("Lame runique", once!!.name)
        assertEquals(1, once.fusionLevel)
        assertEquals("I", fusionRankLabel(once.fusionLevel))
        assertTrue("Lame runique" in state.discoveredItems)
        assertTrue(state.discoveredItems.none { it.contains("fusionné") })

        state.inventory = state.inventory + listOf(
            Item("epic_2", "Lame runique", "weapon", "epic", "item/mace2.png", 3, atk = 10, value = 50),
            Item("epic_3", "Lame runique", "weapon", "epic", "item/mace2.png", 3, atk = 10, value = 50)
        )
        val twice = GameEngine.fuseItem(state, once.id)
        assertNotNull(twice)
        assertEquals("Lame runique", itemBaseName(twice!!.name))
        assertEquals(itemNameWithEffect("Lame runique", twice.effect), twice.name)
        assertEquals(2, twice.fusionLevel)
        assertEquals("II", fusionRankLabel(twice.fusionLevel))
    }

    @Test
    fun migrateNormalizesLegacyFusedNames() {
        val state = GameState()
        state.inventory = listOf(
            Item(
                "legacy",
                "Lame runique fusionné fusionné",
                "weapon",
                "rare",
                "item/mace2.png",
                3
            )
        )
        state.discoveredItems = listOf("Lame runique fusionné fusionné")
        GameEngine.migrate(state)
        val item = state.inventory.first()
        assertEquals("Lame runique", item.name)
        assertEquals(2, item.fusionLevel)
        assertEquals(listOf("Lame runique"), state.discoveredItems)
    }

    @Test
    fun canFuseRequiresThreeEligibleItems() {
        val state = GameState()
        val item = Item("rare_1", "Rare 1", "weapon", "rare", "item/mace2.png", 3, atk = 10, value = 50)
        state.inventory = listOf(item, item.copy(id = "rare_2"))
        assertEquals(false, GameEngine.canFuse(state, item))
        state.inventory = listOf(item, item.copy(id = "rare_2"), item.copy(id = "rare_3", locked = true))
        assertEquals(false, GameEngine.canFuse(state, item))
        state.inventory = state.inventory + item.copy(id = "rare_4")
        assertTrue(GameEngine.canFuse(state, item))
    }

    @Test
    fun offlinePolicyDefaultsToThirtyPercent() {
        val state = GameState()
        state.stepsToday = 1_000
        assertEquals(300, GameEngine.offlineBudget(state))
        assertEquals(300, OfflinePolicy.Default.budgetFor(1_000))
    }

    @Test
    fun offlinePolicyAbsoluteIsClampedToTheDay() {
        val policy = OfflinePolicy(mode = OfflineMode.STEPS, maxSteps = 1_000)
        val state = GameState()
        state.stepsToday = 5_000
        assertEquals(1_000, GameEngine.offlineBudget(state, policy))
        state.stepsToday = 300
        assertEquals(300, GameEngine.offlineBudget(state, policy))
    }

    @Test
    fun offlinePolicyZeroDisablesProgression() {
        val state = GameState()
        state.stepsToday = 2_000
        state.stepBank = 2_000.0
        val policy = OfflinePolicy(percent = 0)
        assertEquals(0, GameEngine.offlineBudget(state, policy))
        val sim = GameEngine.simulateAbsence(state, 60_000L, policy = policy)
        assertEquals(0, sim.stepsConsumed)
        assertEquals(2_000.0, state.stepBank, 0.001)
    }

    @Test
    fun offlineBudgetStaysDaily() {
        val state = GameState()
        state.stepsToday = 1_000
        state.offlineStepsToday = 250
        assertEquals(50, GameEngine.offlineBudget(state))
    }

    @Test
    fun offlineSimulationUsesTheConfiguredAbsoluteBudget() {
        val state = GameState()
        state.stepsToday = 5_000
        state.stepBank = 5_000.0
        state.mode = "walk"
        val sim = GameEngine.simulateAbsence(
            state,
            elapsedMs = 60_000L,
            policy = OfflinePolicy(mode = OfflineMode.STEPS, maxSteps = 200)
        )
        assertTrue(sim.stepsConsumed in 1..230)
        assertEquals(sim.stepsConsumed, state.offlineStepsToday)
    }

    @Test
    fun dayChangeResetsDailyCountersOnce() {
        val state = GameState()
        state.day = "2026-11-20"
        state.lastActiveDay = "2026-11-20"
        state.stepsToday = 5_000
        state.offlineStepsToday = 900
        state.ferveur = 40
        state.streak = 3

        GameEngine.ensureDay(state, LocalDate.of(2026, 11, 21))

        assertEquals("2026-11-21", state.day)
        assertEquals(0, state.stepsToday)
        assertEquals(0, state.offlineStepsToday)
        assertEquals(0, state.ferveur)
        assertEquals(4, state.streak)
    }

    @Test
    fun backwardDateDoesNotResetTheDay() {
        val state = GameState()
        state.day = "2026-11-21"
        state.lastActiveDay = "2026-11-21"
        state.stepsToday = 5_000
        state.offlineStepsToday = 900
        state.ferveur = 40
        state.streak = 4

        GameEngine.ensureDay(state, LocalDate.of(2026, 11, 20))

        assertEquals("2026-11-21", state.day)
        assertEquals(5_000, state.stepsToday)
        assertEquals(900, state.offlineStepsToday)
        assertEquals(40, state.ferveur)
        assertEquals(4, state.streak)
    }

    @Test
    fun chestWarningUsesTheThreeHourWindow() {
        val now = 1_000_000_000L
        val inside = GameState().apply {
            chest = ChestData(
                "fer", 400,
                goldMin = 10, goldMax = 20,
                expiresAt = now + 2L * 60L * 60L * 1000L
            )
        }
        assertTrue(GameEngine.chestWarnings(inside, now).isNotEmpty())

        val tooEarly = GameState().apply {
            chest = ChestData(
                "fer", 400,
                goldMin = 10, goldMax = 20,
                expiresAt = now + 4L * 60L * 60L * 1000L
            )
        }
        assertTrue(GameEngine.chestWarnings(tooEarly, now).isEmpty())
    }

    @Test
    fun fireTierFollowsBiomesThenCycles() {
        assertEquals(0, fireTier(1))
        assertEquals(0, fireTier(10))
        assertEquals(1, fireTier(11))
        assertEquals(1, fireTier(20))
        assertEquals(6, fireTier(61))
        assertEquals(7, fireTier(71))
        assertEquals(7, fireTier(100))
        assertEquals(2, fireTier(101))
        assertEquals(3, fireTier(999))
    }

    @Test
    fun migrateKeepsPlayerDataAndStampsTheVersion() {
        val state = GameState()
        state.version = 1
        state.gold = 1_234
        state.stepBank = 500.0
        state.inventory = listOf(
            Item("old", "Ancienne", "weapon", "rare", "item/mace2.png", 3, atk = 10, value = 50)
        )

        GameEngine.migrate(state)

        assertEquals(SAVE_VERSION, state.version)
        assertEquals(1_234, state.gold)
        assertEquals(500.0, state.stepBank, 0.001)
        assertEquals(1, state.inventory.size)
    }

    @Test
    fun fullInventoryGoesToCampStash() {
        val state = GameState()
        state.inventory = (1..INVENTORY_CAP).map {
            Item("fill_$it", "Objet $it", "talisman", "common", "item/ring-regen.png", 1, value = 1)
        }
        GameEngine.addLoot(
            state,
            Item("overflow", "Trop-plein", "talisman", "rare", "item/ring-regen.png", 1, value = 20)
        )
        assertEquals(INVENTORY_CAP, state.inventory.size)
        assertEquals(1, state.stash.size)
        val moved = GameEngine.withdrawStash(state)
        assertEquals(0, moved)
    }

    @Test
    fun specialEncounterResolvesStatue() {
        val state = GameState()
        state.gameClockMs = 10_000L
        state.gold = 200
        state.mode = "special"
        state.special = SpecialData(
            type = "statue",
            title = "STATUE",
            text = "Test",
            acceptLabel = "PRIER",
            goldCost = 100,
            rewardText = "+15 ferveur"
        )
        val before = System.currentTimeMillis()
        val outcome = GameEngine.resolveSpecial(state, true)
        val after = System.currentTimeMillis()
        assertTrue(outcome.good)
        assertEquals(100, state.gold)
        assertEquals(15, state.ferveur)
        assertTrue(state.lastStepAt in before..after)
        assertEquals(state.lastStepAt, state.ferveurDecayAt)
        assertEquals(10_000L, state.gameClockMs)
        assertNull(state.special)
        assertEquals("walk", state.mode)
        assertEquals(50, state.xp)
        assertEquals("Ferveur +15 · +1 éclat · +50 XP", outcome.text)
    }

    @Test
    fun specialEncounterResolvesAltarWithoutLevelPercent() {
        val state = GameState().copy(floor = 189, level = 126, shards = 2, mode = "special")
        state.special = SpecialData(
            type = "autel",
            title = "AUTEL DE BRAISE",
            text = "Test",
            acceptLabel = "OFFRIR 2 ÉCLATS",
            shardCost = 2
        )
        val outcome = GameEngine.resolveSpecial(state, true)
        assertTrue(outcome.good)
        assertTrue(outcome.text.startsWith("Offrande acceptée · +"))
        assertTrue(outcome.text.endsWith(" XP"))
        assertTrue(!outcome.text.contains("%"))
        assertTrue(!outcome.text.contains("niveau"))
    }

    @Test
    fun gambleAnnouncesItsResult() {
        val state = GameState()
        state.gold = 200
        state.mode = "special"
        state.special = SpecialData(
            type = "risque",
            title = "COFFRE SCELLÉ",
            text = "Test",
            acceptLabel = "PARIER",
            goldCost = 100,
            rewardText = "300 or ou rien"
        )
        val outcome = GameEngine.resolveSpecial(state, true)
        assertTrue(outcome.text.startsWith("Pari"))
        assertTrue(outcome.text == "Pari gagné · +300 or" || outcome.text == "Pari perdu · −100 or")
        assertNull(state.special)
    }

    @Test
    fun dailyOathsVaryWithTheDate() {
        val seen = (1..40).map { oathsFor(LocalDate.of(2026, 1, 1).plusDays(it.toLong())).stepsTarget }.toSet()
        assertTrue(seen.all { it in setOf(2_500, 3_000, 3_500, 4_000) })
        assertTrue(seen.size > 1)
    }

    @Test
    fun campResetsTheCurrentNormalFight() {
        val state = GameState()
        GameEngine.startFight(state)
        val fight = state.fight!!
        fight.enemyHp = 10.0
        fight.enemyTimerMs = 1.0
        GameEngine.prepareCamp(state)
        assertEquals(fight.enemyMaxHp, state.fight!!.enemyHp, 0.001)
        assertEquals(380.0, state.fight!!.heroTimerMs, 0.001)
        assertTrue(state.journal.any { it.text.contains("combat réinitialisé") })
    }

    @Test
    fun campDoesNotResetGuardianFight() {
        val state = GameState()
        GameEngine.startBoss(state)
        val fight = state.fight!!
        fight.enemyHp = 10.0
        assertFalse(GameEngine.canOpenCamp(state))
        GameEngine.prepareCamp(state)
        assertEquals(10.0, state.fight!!.enemyHp, 0.001)
        assertFalse(state.journal.any { it.text.contains("combat réinitialisé") })
    }

    @Test
    fun gameClockOnlyAdvancesWithTicks() {
        val state = GameState().apply { gameClockMs = 10_000L }
        assertEquals(10_000L, GameEngine.gameNow(state))
        GameEngine.tick(state, 500.0)
        assertEquals(10_500L, state.gameClockMs)
    }

    @Test
    fun gameClockFreezesBuffTimersOutsideTicks() {
        val state = GameState().apply {
            gameClockMs = 10_000L
            buffs = listOf(Buff("atk", 0.10, 12_000L, "RAGE"))
        }
        assertEquals(10_000L, GameEngine.gameNow(state))
        GameEngine.tick(state, 1_000.0)
        assertEquals(11_000L, state.gameClockMs)
        assertEquals(1, state.buffs.size)
        GameEngine.tick(state, 1_500.0)
        assertTrue(state.buffs.isEmpty())
    }

    @Test
    fun healCooldownUsesGameClock() {
        val state = GameState().apply {
            gameClockMs = 50_000L
            hp = 1.0
            consumables = mapOf("potion_soin" to 2)
        }
        GameEngine.startBoss(state)
        assertTrue(GameEngine.useConsumable(state, "potion_soin").good)
        assertEquals(53_000L, state.fight!!.healCooldownUntil)
        assertFalse(GameEngine.useConsumable(state, "potion_soin").good)
        state.gameClockMs += 3_000L
        assertTrue(GameEngine.useConsumable(state, "potion_soin").good)
    }

    @Test
    fun consumablesUsedDuringPauseResumeTimersAfterUnpause() {
        val state = GameState().apply {
            gameClockMs = 50_000L
            hp = 1.0
            consumables = mapOf("potion_soin" to 2, "fiole_rage" to 1, "ecorce_fer" to 1)
        }
        GameEngine.startBoss(state)
        val fight = state.fight!!
        fight.enemyHp = 1_000_000_000.0
        fight.enemyAtk = 0.0
        fight.enemyTimerMs = 1_000_000.0
        fight.specialMs = 1_000_000.0
        assertTrue(GameEngine.useConsumable(state, "potion_soin").good)
        assertTrue(GameEngine.useConsumable(state, "fiole_rage").good)
        assertTrue(GameEngine.useConsumable(state, "ecorce_fer").good)
        assertEquals(53_000L, fight.healCooldownUntil)
        assertEquals(70_000L, state.buffs.first { it.type == "atk" }.expiresAt)
        assertEquals(70_000L, state.buffs.first { it.type == "def" }.expiresAt)

        GameEngine.tick(state, 1_000.0)
        assertEquals(51_000L, state.gameClockMs)
        assertEquals(2_000L, fight.healCooldownUntil - state.gameClockMs)
        assertTrue(state.buffs.any { it.type == "atk" })
        assertTrue(state.buffs.any { it.type == "def" })
        assertFalse(GameEngine.useConsumable(state, "potion_soin").good)

        GameEngine.tick(state, 2_000.0)
        assertEquals(53_000L, state.gameClockMs)
        state.hp = 1.0
        val secondUse = GameEngine.useConsumable(state, "potion_soin")
        assertTrue(secondUse.text, secondUse.good)
        GameEngine.tick(state, 20_000.0)
        assertTrue(state.buffs.isEmpty())
    }

    @Test
    fun migrationInitializesGameClockWithoutRebasingFerveurTimers() {
        val now = System.currentTimeMillis()
        val state = GameState().apply {
            version = 13
            gameClockMs = 0L
            buffs = listOf(Buff("atk", 0.10, now + 60_000L, "RAGE"))
            lastStepAt = now - 60_000L
            ferveurDecayAt = now - 30_000L
        }
        GameEngine.migrate(state)
        assertTrue(state.gameClockMs > 0L)
        assertTrue(state.buffs.single().expiresAt > state.gameClockMs)
        assertEquals(now - 60_000L, state.lastStepAt)
        assertEquals(now - 30_000L, state.ferveurDecayAt)
        assertEquals(SAVE_VERSION, state.version)
    }

    @Test
    fun migrationV14ConvertsFerveurTimersFromGameClockToRealTime() {
        val now = System.currentTimeMillis()
        val gameClock = now - 30 * 60_000L
        val state = GameState().apply {
            version = 14
            gameClockMs = gameClock
            ferveur = 40
            buffs = listOf(Buff("atk", 0.10, gameClock + 20_000L, "RAGE"))
            lastStepAt = gameClock - 60_000L
            ferveurDecayAt = gameClock - 30_000L
        }
        GameEngine.migrate(state)
        assertEquals(16, SAVE_VERSION)
        assertEquals(SAVE_VERSION, state.version)
        assertEquals(gameClock, state.gameClockMs)
        assertEquals(gameClock + 20_000L, state.buffs.single().expiresAt)
        val before = System.currentTimeMillis()
        assertTrue(state.lastStepAt in (now - 60_000L - 2_000L)..before)
        assertTrue(state.ferveurDecayAt in (now - 30_000L - 2_000L)..before)

        // Une seconde migration ne doit pas décaler une deuxième fois.
        val lastStep = state.lastStepAt
        val decay = state.ferveurDecayAt
        GameEngine.migrate(state)
        assertEquals(lastStep, state.lastStepAt)
        assertEquals(decay, state.ferveurDecayAt)
    }

    @Test
    fun offlineSimulationConsumesTheBank() {
        val state = GameState()
        state.stepsToday = 5_000
        state.stepBank = 5_000.0
        state.distance = 0.0
        state.nextFight = 10
        val sim = GameEngine.simulateOffline(state, maxIterations = 200)
        assertTrue(sim.combats >= 0)
        assertTrue(state.stepBank < 5_000.0)
    }

    @Test
    fun streakAndWeeklyStepsAdvance() {
        val state = GameState()
        val day1 = LocalDate.of(2026, 11, 16)
        val day2 = LocalDate.of(2026, 11, 17)
        GameEngine.ensureDay(state, day1)
        GameEngine.ingestSteps(state, 1_000, day1)
        assertEquals(1_000, state.weeklySteps)
        assertEquals(1_000, state.totalSteps)
        GameEngine.ensureDay(state, day2)
        assertEquals(2, state.streak)
    }

    @Test
    fun stepRateIsCappedPerSync() {
        val state = GameState()
        state.lastSync = System.currentTimeMillis()
        state.lastStepAt = state.lastSync
        GameEngine.ingestSteps(state, 12_000, LocalDate.of(2026, 11, 16))
        assertTrue(state.stepBank <= 5_000.0)
    }

    @Test
    fun forgeOperationsWork() {
        val state = GameState()
        state.shards = 12
        state.gold = 10_000
        state.bosses = 1
        state.inventory = listOf(
            Item("forge", "Lame", "weapon", "rare", "item/long_sword3.png", 3, atk = 12, value = 80)
        )
        assertTrue(GameEngine.rerollEffect(state, "forge"))
        val upgradedBefore = state.inventory.first().level
        assertTrue(GameEngine.upgradeItem(state, "forge"))
        assertEquals(upgradedBefore + 1, state.inventory.first().level)
        val shardsBefore = state.shards
        val gained = GameEngine.dismantleItem(state, "forge")
        assertEquals(3, gained)
        assertTrue(state.shards >= shardsBefore)
        assertTrue(state.inventory.isEmpty())
    }

    @Test
    fun unidentifiedItemCannotBeEquipped() {
        val state = GameState()
        val mystery = Item(
            "mystery", "Mystère", "weapon", "epic", "item/mace2.png", 3,
            atk = 50, value = 100, identified = false
        )
        state.inventory = state.inventory + mystery
        assertEquals(false, GameEngine.equipItem(state, "mystery"))
        assertTrue(state.shards > 0)
        assertTrue(GameEngine.identifyItem(state, "mystery"))
        assertTrue(state.inventory.first { it.id == "mystery" }.identified)
    }

    @Test
    fun equippedItemCanBeUpgraded() {
        val state = GameState()
        state.gold = 10_000
        state.shards = 5
        val weapon = Item(
            "worn_mace", "Hache de guerre", "weapon", "rare", "item/mace2.png", 17,
            atk = 40, hp = 24, value = 300
        )
        state.equipment = state.equipment.filter { it.slot != "weapon" } + weapon
        val price = GameEngine.upgradeCost(weapon)

        assertEquals(ForgeOutcome.Success, GameEngine.upgradeItemDetailed(state, "worn_mace"))
        assertEquals(18, state.equipment.first { it.id == "worn_mace" }.level)
        assertEquals(10_000 - price, state.gold)
        assertEquals(4, state.shards)
        assertTrue(GameEngine.findItem(state, "worn_mace") != null)
    }

    @Test
    fun upgradeGrowsEveryStatByAtLeastOne() {
        val axe = Item(
            "worn_mace", "Hache de guerre", "weapon", "epic", "item/hand_axe2.png", 17,
            atk = 36, hp = 2, vitPct = 2, critPct = 6, value = 432
        )
        val next = GameEngine.upgradedItem(axe)
        assertEquals(18, next.level)
        assertEquals(37, next.atk)
        assertEquals(3, next.hp)
        assertEquals(3, next.vitPct)
        assertEquals(7, next.critPct)
        assertEquals(518, next.value)
    }

    @Test
    fun upgradeReportsWhatIsActuallyMissing() {
        val state = GameState()
        state.gold = 0
        state.shards = 0
        state.inventory = listOf(
            Item("poor", "Lame", "weapon", "rare", "item/long_sword3.png", 5, atk = 10, value = 50)
        )

        assertEquals(ForgeOutcome.Missing(170, 1), GameEngine.upgradeItemDetailed(state, "poor"))
        assertEquals(0, state.gold)
        assertEquals(0, state.shards)
        assertEquals(5, state.inventory.first().level)
        assertEquals(ForgeOutcome.NotFound, GameEngine.upgradeItemDetailed(state, "absent"))
    }

    @Test
    fun highLevelSetBonusesAreApplied() {
        val state = GameState()
        state.equipment = state.equipment.map { it.copy(setName = "eternite") }
        val before = statsOf(GameState())
        val after = statsOf(state)
        assertTrue(after.atk > before.atk)
        assertTrue(after.maxHp > before.maxHp)
        assertTrue(after.damageReduction > before.damageReduction)
        assertTrue(after.critDamage > before.critDamage)
    }

    @Test
    fun setBonusesApply() {
        val state = GameState()
        state.equipment = state.equipment.map {
            it.copy(setName = "veilleur")
        }
        val before = statsOf(GameState())
        val after = statsOf(state)
        assertTrue(after.atk > before.atk)
        assertTrue(after.maxHp > before.maxHp)
    }

    @Test
    fun farmGuardianRewardsAreCappedPerDay() {
        val state = GameState().apply {
            floor = 10
            holdFloor = true
            shards = 0
            rations = 0
            farmBossesToday = 4
            oaths.bossesClaimed = true
        }
        fun bossFight() = FightData(
            enemyName = "Roi des Cryptes",
            enemyIcon = "mon/lich.png",
            enemyLevel = 12,
            enemyHp = 1.0,
            enemyMaxHp = 100.0,
            enemyAtk = 0.0,
            enemyIntervalMs = 1250,
            gold = 0,
            xp = 0,
            isBoss = true
        )
        GameEngine.victory(state, bossFight())
        assertEquals(5, state.farmBossesToday)
        assertEquals(1, state.shards)
        assertEquals(1, state.rations)
        GameEngine.victory(state, bossFight())
        assertEquals(5, state.farmBossesToday)
        assertEquals(1, state.shards)
        assertEquals(1, state.rations)
    }

    @Test
    fun farmKillHealsTenPercentOfMaxHp() {
        val state = GameState().apply {
            floor = 5
            level = 10
            hp = 100.0
            mode = "fight"
        }
        val maxHp = statsOf(state).maxHp
        val fight = FightData(
            enemyName = "Cible de farm",
            enemyIcon = "x",
            enemyLevel = 1,
            enemyHp = 1.0,
            enemyMaxHp = 1.0,
            enemyAtk = 0.0,
            enemyIntervalMs = 60_000L,
            gold = 0,
            xp = 0,
            farm = true
        )
        GameEngine.victory(state, fight)
        assertEquals(100.0 + maxHp * 0.10, state.hp, 0.01)
    }

    @Test
    fun guardianGateStopsBeforeBossAndAllowsChoice() {
        val state = GameState().apply {
            floor = 5
            level = 10
            distance = 99.0
            nextFight = GATE_METERS.toInt()
            stepBank = 500.0
            mode = "walk"
        }
        GameEngine.tick(state, 1_000.0)
        assertEquals("gate", state.mode)
        assertEquals(GATE_METERS, state.distance, 0.001)
        assertNotNull(state.pendingBoss)
        assertTrue(GameEngine.engageBoss(state))
        assertEquals("boss", state.mode)
        assertNotNull(state.fight)
    }

    @Test
    fun guardianGateCanReturnToFarm() {
        val state = GameState().apply {
            floor = 5
            level = 10
            distance = 99.0
            nextFight = GATE_METERS.toInt()
            stepBank = 500.0
            mode = "walk"
        }
        GameEngine.tick(state, 1_000.0)
        assertEquals("gate", state.mode)
        assertTrue(GameEngine.farmFromGate(state))
        assertEquals("walk", state.mode)
        assertEquals(0.0, state.distance, 0.001)
        assertTrue(state.holdFloor)
        assertNull(state.pendingBoss)
    }

    @Test
    fun engagingFromFarmKeepsFloorLocked() {
        val state = GameState().apply {
            floor = 5
            level = 10
            distance = 99.0
            nextFight = GATE_METERS.toInt()
            stepBank = 500.0
            mode = "walk"
            holdFloor = true
        }
        GameEngine.tick(state, 1_000.0)
        assertEquals("gate", state.mode)
        assertTrue(GameEngine.engageBoss(state))
        assertEquals("boss", state.mode)
        assertTrue(state.holdFloor)
    }

    @Test
    fun engagingAndAdvancingDisablesFarm() {
        val state = GameState().apply {
            floor = 5
            level = 10
            distance = 99.0
            nextFight = GATE_METERS.toInt()
            stepBank = 500.0
            mode = "walk"
            holdFloor = true
        }
        GameEngine.tick(state, 1_000.0)
        assertEquals("gate", state.mode)
        assertTrue(GameEngine.engageBoss(state, advance = true))
        assertEquals("boss", state.mode)
        assertFalse(state.holdFloor)
    }

    @Test
    fun guardianGateDoesNotRegenerateHp() {
        val state = GameState().apply {
            floor = 5
            level = 10
            distance = GATE_METERS
            nextFight = GATE_METERS.toInt()
            stepBank = 500.0
            mode = "gate"
            day = java.time.LocalDate.now().toString()
            hp = 100.0
        }
        repeat(20) { GameEngine.tick(state, 500.0) }
        assertEquals(100.0, state.hp, 0.01)
    }

    @Test
    fun walkingStillRegeneratesHpWhenNoStepsAreAvailable() {
        val state = GameState().apply {
            floor = 5
            level = 10
            distance = 10.0
            nextFight = 50
            stepBank = 0.0
            mode = "walk"
            day = java.time.LocalDate.now().toString()
            hp = 100.0
        }
        GameEngine.tick(state, 1_000.0)
        assertTrue(state.hp > 100.0)
    }

    @Test
    fun healingConsumableRestoresHpAndIsConsumed() {
        val state = GameState()
        state.hp = 10.0
        state.consumables = mapOf("potion_soin" to 1)
        val outcome = GameEngine.useConsumable(state, "potion_soin")
        assertTrue(outcome.good)
        assertTrue(state.hp > 10.0)
        assertTrue(state.consumables.isEmpty())
    }

    @Test
    fun combatOnlyConsumableIsRejectedOutsideFight() {
        val state = GameState()
        state.consumables = mapOf("fiole_rage" to 1)
        val outcome = GameEngine.useConsumable(state, "fiole_rage")
        assertEquals(false, outcome.good)
        assertEquals(1, state.consumables["fiole_rage"])
    }

    @Test
    fun combatBuffRaisesAttackAndExpires() {
        val state = GameState()
        GameEngine.startBoss(state)
        state.consumables = mapOf("fiole_rage" to 1)
        val before = statsOf(state).atk
        val outcome = GameEngine.useConsumable(state, "fiole_rage")
        assertTrue(outcome.good)
        assertTrue(statsOf(state).atk > before)
        assertTrue(state.buffs.any { it.type == "atk" })
        state.buffs = state.buffs.map { it.copy(expiresAt = 0L) }
        assertEquals(before, statsOf(state).atk)
    }

    @Test
    fun assaultPotionPicksVitOrAtkAtCap() {
        val low = GameState()
        GameEngine.startBoss(low)
        low.consumables = mapOf("potion_hate" to 1)
        GameEngine.useConsumable(low, "potion_hate")
        assertTrue(low.buffs.any { it.type == "vit" })

        val gear = List(6) { index ->
            Item(
                "vit-$index", "Vit", "weapon", "rare",
                "item/long_sword3.png", 1, vitPct = 100
            )
        }
        val high = GameState().copy(equipment = gear)
        assertEquals(4.0, statsOf(high).vit, 0.0001)
        GameEngine.startBoss(high)
        high.consumables = mapOf("potion_hate" to 1)
        GameEngine.useConsumable(high, "potion_hate")
        assertTrue(high.buffs.any { it.type == "atk" })
    }

    @Test
    fun fireBombDamagesTheEnemy() {
        val state = GameState()
        GameEngine.startBoss(state)
        val hpBefore = state.fight!!.enemyHp
        state.consumables = mapOf("bombe_feu" to 1)
        val outcome = GameEngine.useConsumable(state, "bombe_feu")
        assertTrue(outcome.good)
        assertTrue(state.fight == null || state.fight!!.enemyHp < hpBefore)
    }

    @Test
    fun chestLootCanGrantConsumables() {
        val state = GameState()
        state.consumables = emptyMap()
        GameEngine.dropConsumables(state, "chest", forcedCount = 3)
        assertEquals(3, state.consumables.values.sum())
    }

    @Test
    fun fullInventoryKeepsTheBetterLoot() {
        val state = GameState()
        state.inventory = (1..24).map {
            Item("weak_$it", "Vieux bidon $it", "weapon", "common", "item/spear2.png", 1, atk = 1, value = 1)
        }
        val strong = Item(
            "strong", "Lame de test", "weapon", "rare", "item/long_sword3.png", 5,
            atk = 80, value = 120
        )
        GameEngine.addLoot(state, strong)
        assertEquals(24, state.inventory.size)
        assertTrue(state.inventory.any { it.id == "strong" })
        assertEquals(1, state.stash.size)
    }

    @Test
    fun fullInventorySendsTheWorseLootToStash() {
        val state = GameState()
        state.inventory = (1..24).map {
            Item("strong_$it", "Bonne lame $it", "weapon", "rare", "item/long_sword3.png", 5, atk = 80, value = 100)
        }
        val weak = Item(
            "weak", "Vieux bidon", "weapon", "common", "item/spear2.png", 1,
            atk = 1, value = 2
        )
        GameEngine.addLoot(state, weak)
        assertEquals(24, state.inventory.size)
        assertEquals(1, state.stash.size)
        assertEquals("weak", state.stash.first().id)
    }

    @Test
    fun telemetryCountsNormalAndGuardianFights() {
        val state = GameState()
        GameEngine.startFight(state)
        assertEquals(1, state.telemetry.normalFights)
        val fight = state.fight!!
        fight.enemyHp = 0.0
        fight.elapsedMs = 4_000.0
        GameEngine.victory(state, fight)
        assertEquals(1, state.telemetry.normalWins)
        assertEquals(1, state.telemetry.combatCount)
        assertEquals(4_000L, state.telemetry.combatMs)

        state.floor = 81
        state.mode = "walk"
        GameEngine.startBoss(state)
        assertEquals(1, state.telemetry.bossFights)
        assertEquals(1, state.telemetry.bossAttempts[81])
    }

    @Test
    fun finalVictoryOpensEndingOnlyOnce() {
        val state = GameState()
        state.floor = 500
        state.mode = "boss"
        val finalFight = FightData(
            enemyName = "L'Âme Première",
            enemyIcon = "mon/cerebov.png",
            enemyLevel = 501,
            enemyHp = 0.0,
            enemyMaxHp = 200_000.0,
            enemyAtk = 600.0,
            enemyIntervalMs = 1_250L,
            gold = 500,
            xp = 5_000,
            isBoss = true,
            enemyId = "cerebov"
        )
        GameEngine.victory(state, finalFight)
        assertEquals(501, state.floor)
        assertTrue(state.endingSeen)
        assertTrue(state.endingPending)

        state.endingPending = false
        GameEngine.victory(state, finalFight.copy())
        assertEquals(502, state.floor)
        assertEquals(false, state.endingPending)
    }

    @Test
    fun sendToStashRequiresUnlockedInventoryItem() {
        val state = GameState()
        val item = Item("stash_me", "Objet", "weapon", "rare", "item/mace2.png", 1, value = 30)
        state.inventory = listOf(item)
        assertTrue(GameEngine.sendToStash(state, item.id))
        assertTrue(state.inventory.isEmpty())
        assertEquals(1, state.stash.size)
        assertEquals("Objet déplacé au coffre", state.journal.first().text)

        val locked = item.copy(id = "stash_locked", locked = true)
        state.inventory = listOf(locked)
        assertEquals(false, GameEngine.sendToStash(state, locked.id))
        assertEquals(1, state.inventory.size)

        val equipped = item.copy(id = "stash_equipped")
        state.inventory = emptyList()
        state.equipment = state.equipment + equipped
        assertEquals(false, GameEngine.sendToStash(state, equipped.id))
    }

    @Test
    fun takeAllStashRequiresRoomForEverything() {
        val state = GameState()
        state.inventory = (1..22).map {
            Item("fill_$it", "Objet $it", "talisman", "common", "item/ring-regen.png", 1, value = 1)
        }
        state.stash = (1..3).map {
            Item("stash_$it", "Réserve $it", "talisman", "rare", "item/ring-regen.png", 1, value = 20)
        }
        assertEquals(0, GameEngine.withdrawStash(state))
        assertEquals(22, state.inventory.size)
        assertEquals(3, state.stash.size)

        state.inventory = state.inventory.take(21)
        assertEquals(3, GameEngine.withdrawStash(state))
        assertEquals(24, state.inventory.size)
        assertTrue(state.stash.isEmpty())
    }

    @Test
    fun takeFilteredStashOnlyMovesSelectedItems() {
        val state = GameState()
        state.inventory = emptyList()
        state.stash = listOf(
            Item("w1", "Arme 1", "weapon", "rare", "item/mace2.png", 1, value = 10),
            Item("h1", "Tête 1", "head", "rare", "item/helmet3.png", 1, value = 10),
            Item("w2", "Arme 2", "weapon", "rare", "item/mace2.png", 1, value = 10)
        )

        assertEquals(2, GameEngine.withdrawStashItems(state, setOf("w1", "w2")))
        assertEquals(listOf("w1", "w2"), state.inventory.map { it.id })
        assertEquals(listOf("h1"), state.stash.map { it.id })
    }

    @Test
    fun takeFilteredStashIsAllOrNothing() {
        val state = GameState()
        state.inventory = (1..23).map {
            Item("fill_$it", "Objet $it", "talisman", "common", "item/ring-regen.png", 1, value = 1)
        }
        state.stash = listOf(
            Item("w1", "Arme 1", "weapon", "rare", "item/mace2.png", 1, value = 10),
            Item("w2", "Arme 2", "weapon", "rare", "item/mace2.png", 1, value = 10)
        )

        assertEquals(0, GameEngine.withdrawStashItems(state, setOf("w1", "w2")))
        assertEquals(23, state.inventory.size)
        assertEquals(listOf("w1", "w2"), state.stash.map { it.id })
    }

    @Test
    fun stashItemsCanBeSoldOrDismantled() {
        val state = GameState()
        state.gold = 0
        state.shards = 0
        state.stash = listOf(
            Item("sold", "Vendu", "weapon", "rare", "item/mace2.png", 1, value = 50),
            Item("locked", "Verrouillé", "weapon", "rare", "item/mace2.png", 1, value = 60, locked = true),
            Item("epic", "Épique", "weapon", "epic", "item/mace2.png", 1, value = 70)
        )
        assertTrue(GameEngine.sellStashItem(state, "sold"))
        assertEquals(50, state.gold)
        assertEquals(false, GameEngine.sellStashItem(state, "locked"))
        assertEquals(0, GameEngine.dismantleStashItem(state, "locked"))
        assertEquals(6, GameEngine.dismantleStashItem(state, "epic"))
        assertEquals(6, state.shards)
    }

    @Test
    fun salvageShardsMatchRarity() {
        assertEquals(1, GameEngine.salvageShards("common"))
        assertEquals(2, GameEngine.salvageShards("uncommon"))
        assertEquals(3, GameEngine.salvageShards("rare"))
        assertEquals(6, GameEngine.salvageShards("epic"))
        assertEquals(10, GameEngine.salvageShards("legendary"))
    }

    @Test
    fun telemetryCapturesFightSample() {
        val state = GameState()
        state.floor = 9
        state.level = 10
        state.day = "2026-11-25"
        GameEngine.startFight(state)
        val f = state.fight!!
        f.elapsedMs = 4_200.0
        f.damageTaken = 120.0
        f.healRegen = 10.0
        f.heroHits = 7
        f.enemyHits = 3
        GameEngine.victory(state, f)

        val sample = state.telemetry.recentFights.single()
        assertTrue(sample.win)
        assertEquals("normal", sample.kind)
        assertEquals(9, sample.floor)
        assertEquals(4_200L, sample.durationMs)
        assertEquals(120, sample.damageTaken)
        assertEquals(7, sample.heroHits)
        assertEquals(3, sample.enemyHits)
        assertEquals(1, state.telemetry.floorStats[9]?.wins)
        assertEquals(1, state.telemetry.days["2026-11-25"]?.wins)
    }

    @Test
    fun telemetryKeepsOnlyTheLastHundredFights() {
        val state = GameState()
        repeat(105) {
            GameEngine.startFight(state)
            val f = state.fight!!
            f.elapsedMs = 1_000.0
            GameEngine.victory(state, f)
        }
        assertEquals(100, state.telemetry.recentFights.size)
    }

    @Test
    fun telemetryRecordsLevelUps() {
        val state = GameState()
        state.floor = 9
        GameEngine.startFight(state)
        val f = state.fight!!
        f.elapsedMs = 1_000.0
        f.xp = 100_000
        GameEngine.victory(state, f)
        assertTrue(state.telemetry.levelHistory.isNotEmpty())
        assertTrue(state.telemetry.levelHistory.last().level > 1)
    }

    @Test
    fun telemetrySerializesInSaveAndReport() {
        val state = GameState()
        GameEngine.startFight(state)
        val f = state.fight!!
        f.elapsedMs = 1_000.0
        GameEngine.victory(state, f)

        val telemetryJson = Json { encodeDefaults = true }.encodeToString(state.telemetry)
        assertTrue(telemetryJson.contains("recentFights"))
        assertTrue(telemetryJson.contains("floorStats"))
        assertTrue(telemetryJson.contains("levelHistory"))

        val reportJson = Json { encodeDefaults = true }.encodeToString(
            BalanceReport(
                floor = state.floor,
                level = state.level,
                telemetry = state.telemetry
            )
        )
        assertTrue(reportJson.contains("telemetry"))
        assertTrue(reportJson.contains("\"schema\":9"))
        assertTrue(reportJson.contains("normalTtkAvg"))
        assertTrue(reportJson.contains("challengeAlerts"))
        assertTrue(reportJson.contains("consumableStock"))
        assertTrue(reportJson.contains("statCapsOverflow"))
        assertTrue(reportJson.contains("baseStats"))
        assertTrue(reportJson.contains("guardianHpPowerAvg"))
        assertTrue(reportJson.contains("autoHeal"))
        assertTrue(reportJson.contains("autoRerolls"))
        assertTrue(reportJson.contains("autoConsumableBuyBlockedByReserve"))
        assertTrue(reportJson.contains("consumablesTracked"))
    }

    @Test
    fun tenacityStacksOnDefeatAndResetsOnGuardianVictory() {
        val state = GameState().apply {
            floor = 5
            level = 50
            hp = 1.0
            xp = 0
            day = LocalDate.now().toString()
            mode = "fight"
            fight = FightData(
                enemyName = "Colosse de test",
                enemyIcon = "x",
                enemyLevel = 50,
                enemyHp = 1_000_000.0,
                enemyMaxHp = 1_000_000.0,
                enemyAtk = 100_000.0,
                enemyIntervalMs = 1_000L,
                gold = 0,
                xp = 0,
                heroTimerMs = 60_000.0,
                enemyTimerMs = 0.0
            )
        }
        GameEngine.tick(state, 16.0)
        assertEquals(1, state.tenacity.stacks)
        assertEquals(5, state.tenacity.floor)

        state.tenacity = TenacityState(stacks = 3, floor = 5)
        state.hp = statsOf(state).maxHp.toDouble()
        state.pendingBoss = FightData(
            enemyName = "Gardien de test",
            enemyIcon = "x",
            enemyLevel = 5,
            enemyHp = 1.0,
            enemyMaxHp = 100.0,
            enemyAtk = 0.0,
            enemyIntervalMs = 1_000L,
            gold = 10,
            xp = 0,
            isBoss = true,
            elapsedMs = 1_000.0
        )
        GameEngine.startBoss(state)
        state.fight!!.enemyHp = 0.0
        GameEngine.victory(state, state.fight!!)
        assertEquals(0, state.tenacity.stacks)
        assertEquals(6, state.tenacity.floor)
    }

    @Test
    fun tenacityBoostsAttackAndHealth() {
        val state = GameState().apply {
            floor = 5
            level = 10
        }
        val base = statsOf(state)
        state.tenacity = TenacityState(stacks = 3, floor = 5)
        val buffed = statsOf(state)
        assertTrue(buffed.atk > base.atk)
        assertTrue(buffed.maxHp > base.maxHp)
    }

    @Test
    fun lootFloorFollowsHeroLevelWithCap() {
        assertEquals(8, lootFloorFor(6, 18))
        assertEquals(31, lootFloorFor(21, 80))
        assertEquals(21, lootFloorFor(21, 20))
        assertEquals(100, lootFloorFor(100, 98))
        assertEquals(110, lootFloorFor(100, 200))
    }

    @Test
    fun lootUsesHeroLevelForItemLevel() {
        val state = GameState().apply {
            floor = 21
            level = 80
            inventory = emptyList()
            mobsSinceRare = 4
        }
        val fight = FightData(
            enemyName = "Monstre de test",
            enemyIcon = "x",
            enemyLevel = 21,
            enemyHp = 1.0,
            enemyMaxHp = 100.0,
            enemyAtk = 0.0,
            enemyIntervalMs = 1_000L,
            gold = 0,
            xp = 0,
            elapsedMs = 1_000.0
        )
        GameEngine.victory(state, fight)
        assertTrue(state.inventory.any { it.level == 31 })
    }

    @Test
    fun autoOptimizeFusesDuplicatesAndProtectsSetsAndLocks() {
        val state = GameState().apply {
            floor = 10
            level = 20
            gold = 50_000
            shards = 20
            inventory = listOf(
                Item("rare_a", "Rare A", "weapon", "rare", "x", 10, atk = 10),
                Item("rare_b", "Rare B", "weapon", "rare", "x", 10, atk = 12),
                Item("rare_c", "Rare C", "weapon", "rare", "x", 10, atk = 14),
                Item("rare_locked", "Rare verrouillee", "weapon", "rare", "x", 10, atk = 99, locked = true),
                Item("set_a", "Set A", "weapon", "epic", "x", 10, atk = 8, setName = "veilleur"),
                Item("set_b", "Set B", "weapon", "epic", "x", 10, atk = 8, setName = "veilleur"),
                Item("set_c", "Set C", "weapon", "epic", "x", 10, atk = 8, setName = "veilleur")
            )
        }
        val result = GameEngine.autoOptimize(
            state,
            AutoOptimizePolicy(
                openChests = false,
                reserveShards = 6,
                reserveGold = 100,
                maxFusions = 2,
                maxUpgrades = 0,
                maxCampBuys = 0
            )
        )
        assertTrue(result.fusions >= 1)
        assertTrue(state.inventory.any { it.id == "rare_locked" })
        assertEquals(3, state.inventory.count { it.setName == "veilleur" })
        assertTrue(state.equipment.any { it.rarity == "epic" } || state.inventory.any { it.rarity == "epic" })
    }

    @Test
    fun autoOptimizeUpgradesWithReserves() {
        val state = GameState().apply {
            floor = 10
            level = 20
            gold = 50_000
            shards = 20
            inventory = emptyList()
            equipment = equipment.map {
                if (it.slot == "weapon") {
                    it.copy(level = 10, maxLevel = 30, baseAtk = it.atk)
                } else {
                    it
                }
            }
        }
        val result = GameEngine.autoOptimize(
            state,
            AutoOptimizePolicy(
                openChests = false,
                reserveShards = 6,
                reserveGold = 100,
                maxFusions = 0,
                maxUpgrades = 2,
                maxCampBuys = 0
            )
        )
        assertTrue(result.upgrades >= 1)
        assertTrue(state.shards >= 6)
        assertTrue(state.gold >= 0)
        assertTrue(state.equipment.first { it.slot == "weapon" }.level > 10)
    }

    @Test
    fun autoOptimizeHealsWithRations() {
        val state = GameState().apply {
            floor = 10
            level = 20
            hp = 20.0
            rations = 5
            inventory = emptyList()
            day = LocalDate.now().toString()
            freeRestDay = day
            freeRestUses = 3
        }
        val result = GameEngine.autoOptimize(
            state,
            AutoOptimizePolicy(
                openChests = false,
                autoHeal = true,
                maxFusions = 0,
                maxUpgrades = 0,
                maxCampBuys = 0
            )
        )
        assertTrue(result.heals >= 1)
        assertTrue(state.hp > 20.0)
        assertTrue(state.rations < 5)
    }

    @Test
    fun autoOptimizeDoesNotOpenChestAtGuardianGate() {
        val state = GameState().apply {
            mode = "walk"
            distance = 99.999
            nextFight = GATE_METERS.toInt()
            stepBank = 1_000.0
            chest = ChestData(
                type = "bois",
                quota = 1,
                goldMin = 40,
                goldMax = 80,
                rarity = "uncommon",
                expiresAt = System.currentTimeMillis() + 60_000L
            )
        }
        val result = GameEngine.autoOptimize(
            state,
            AutoOptimizePolicy(
                openChests = true,
                autoHeal = false,
                maxFusions = 0,
                maxUpgrades = 0,
                maxCampBuys = 0
            )
        )
        assertEquals(0, result.chests)
        assertEquals("walk", state.mode)
    }

    @Test
    fun autoOptimizeStartsChestWhenEnabled() {
        val state = GameState().apply {
            mode = "walk"
            stepBank = 1_000.0
            chest = ChestData(
                type = "bois",
                quota = 1,
                goldMin = 40,
                goldMax = 80,
                rarity = "uncommon",
                expiresAt = System.currentTimeMillis() + 60_000L
            )
        }
        val result = GameEngine.autoOptimize(
            state,
            AutoOptimizePolicy(
                openChests = true,
                maxFusions = 0,
                maxUpgrades = 0,
                maxCampBuys = 0
            )
        )
        assertEquals(1, result.chests)
        assertEquals("chest", state.mode)
    }

    @Test
    fun finalBossPhasesTriggerAtThresholds() {
        val state = GameState().apply {
            floor = 500
            mode = "boss"
            hp = 100.0
            fight = FightData(
                enemyName = "L'Âme Première",
                enemyIcon = "x",
                enemyLevel = 501,
                enemyHp = 65.0,
                enemyMaxHp = 100.0,
                enemyAtk = 10.0,
                enemyIntervalMs = 60_000L,
                gold = 0,
                xp = 0,
                isBoss = true,
                heroTimerMs = 60_000.0,
                enemyTimerMs = 60_000.0
            )
        }
        GameEngine.tick(state, 16.0)
        assertEquals(1, state.fight!!.finalPhase)
        state.fight!!.enemyHp = 32.0
        GameEngine.tick(state, 16.0)
        assertEquals(2, state.fight!!.finalPhase)
    }

    @Test
    fun chapterBossPhasesTriggerWithoutEndgamePowerSpike() {
        val state = GameState().apply {
            floor = 100
            mode = "boss"
            hp = 100.0
            fight = FightData(
                enemyName = "Asmodée",
                enemyIcon = "x",
                enemyLevel = 101,
                enemyHp = 65.0,
                enemyMaxHp = 100.0,
                enemyAtk = 10.0,
                enemyIntervalMs = 60_000L,
                gold = 0,
                xp = 0,
                isBoss = true,
                pressureTriggered = true,
                pressureStage2 = true,
                healCut = 0.75,
                heroTimerMs = 60_000.0,
                enemyTimerMs = 60_000.0
            )
        }
        GameEngine.tick(state, 16.0)
        assertEquals(1, state.fight!!.finalPhase)
        assertEquals(11.5, state.fight!!.enemyAtk, 1e-9)
        assertTrue(state.journal.any { it.text.contains("Asmodée") })
        state.fight!!.enemyHp = 32.0
        GameEngine.tick(state, 16.0)
        assertEquals(2, state.fight!!.finalPhase)
        assertEquals(13.225, state.fight!!.enemyAtk, 1e-9)
    }

    @Test
    fun finalBossGearScalingRewardsStrongerHeroesWithMoreHp() {
        val weak = GameState().apply {
            floor = 500
            level = 1
            mode = "walk"
        }
        val strong = GameState().apply {
            floor = 500
            level = 100
            mode = "walk"
            equipment = equipment.map {
                if (it.slot == "weapon") it.copy(atk = 50_000, level = 100) else it
            }
        }
        GameEngine.prepareGate(weak)
        GameEngine.prepareGate(strong)
        assertTrue(strong.pendingBoss!!.enemyMaxHp >= weak.pendingBoss!!.enemyMaxHp)
    }

    @Test
    fun rerollBossModifierCostsGoldAndWorksOnce() {
        val state = GameState().apply {
            floor = 10
            level = 20
            gold = 10_000
            mode = "gate"
            pendingBoss = FightData(
                enemyName = "Gardien",
                enemyIcon = "x",
                enemyLevel = 11,
                enemyHp = 100.0,
                enemyMaxHp = 100.0,
                enemyAtk = 10.0,
                enemyIntervalMs = 1_000L,
                gold = 0,
                xp = 0,
                isBoss = true
            )
        }
        assertTrue(GameEngine.rerollBossModifier(state))
        assertTrue(state.bossRerolled)
        assertTrue(state.gold < 10_000)
        assertTrue(!GameEngine.rerollBossModifier(state))
    }

    @Test
    fun campConsumablePurchaseAndRespec() {
        val state = GameState().apply {
            floor = 10
            gold = 5_000
            consumables = emptyMap()
            upgrades = Upgrades(blade = 3, breath = 2, swift = 1)
            campInvested = 1_000
        }
        assertTrue(GameEngine.buyCampConsumable(state, "potion_soin"))
        assertEquals(1, state.consumables["potion_soin"])
        assertTrue(state.gold < 5_000)

        val goldBefore = state.gold
        assertEquals(700, GameEngine.respecCamp(state))
        assertEquals(0, state.upgrades.blade)
        assertEquals(0, state.upgrades.breath)
        assertEquals(0, state.upgrades.swift)
        assertEquals(goldBefore + 700, state.gold)
        assertEquals(0, GameEngine.respecCamp(state))
    }

    @Test
    fun levelGapMultiplierStartsAtFourLevelsAhead() {
        val state = GameState()
        state.floor = 1
        state.level = 1
        assertEquals(1.0, GameEngine.levelGapMultiplier(state), 0.0001)
        state.level = 5
        assertEquals(1.0, GameEngine.levelGapMultiplier(state), 0.0001)
        state.floor = 9
        state.level = 24
        assertEquals(1.15, GameEngine.levelGapMultiplier(state), 0.0001)
        state.floor = 1
        state.level = 100
        assertEquals(1.15, GameEngine.levelGapMultiplier(state), 0.0001)
        state.floor = 100
        state.level = 200
        assertEquals(1.25, GameEngine.levelGapMultiplier(state), 0.0001)
    }

    @Test
    fun earlyFloorCurvePeaksBetweenSixAndEight() {
        assertEquals(1.0, GameEngine.earlyThreatMultiplier(1, 3.0), 0.0001)
        assertEquals(3.0, GameEngine.earlyThreatMultiplier(6, 3.0), 0.0001)
        assertEquals(3.0, GameEngine.earlyThreatMultiplier(8, 3.0), 0.0001)
        assertEquals(2.6667, GameEngine.earlyThreatMultiplier(10, 3.0), 0.0001)
        assertEquals(1.8333, GameEngine.earlyThreatMultiplier(15, 3.0), 0.0001)
        assertEquals(1.0, GameEngine.earlyThreatMultiplier(20, 3.0), 0.0001)
        assertEquals(1.0, GameEngine.earlyThreatMultiplier(25, 3.0), 0.0001)
        assertEquals(2.25, GameEngine.earlyThreatMultiplier(10, 2.5), 0.0001)
    }

    @Test
    fun defeatGrantsQuarterXpAndRecordsLoss() {
        val state = GameState().apply {
            floor = 5
            level = 50
            hp = 1.0
            xp = 0
            day = LocalDate.now().toString()
            mode = "fight"
            fight = FightData(
                enemyName = "Colosse de test",
                enemyIcon = "x",
                enemyLevel = 50,
                enemyHp = 1_000_000.0,
                enemyMaxHp = 1_000_000.0,
                enemyAtk = 100_000.0,
                enemyIntervalMs = 1_000L,
                gold = 50,
                xp = 100,
                heroTimerMs = 60_000.0,
                enemyTimerMs = 0.0
            )
        }
        GameEngine.tick(state, 16.0)
        assertNull(state.fight)
        assertEquals(1, state.retreats)
        assertEquals(25, state.xp)
        assertEquals("farmWait", state.mode)
        assertEquals(1, state.telemetry.floorStats[5]?.losses)
        assertEquals(1, state.telemetry.days[state.day]?.losses)
        val sample = state.telemetry.recentFights.single()
        assertEquals(false, sample.win)
        assertEquals(25, sample.xpGained)
        assertEquals(0, sample.goldGained)
    }

    @Test
    fun bossVictoryCapsRecoveryAtSixtyFivePercent() {
        val state = GameState().apply { floor = 1 }
        state.hp = statsOf(state).maxHp.toDouble()
        val fight = FightData(
            enemyName = "Gardien de test",
            enemyIcon = "x",
            enemyLevel = 1,
            enemyHp = 1.0,
            enemyMaxHp = 100.0,
            enemyAtk = 0.0,
            enemyIntervalMs = 1_000L,
            gold = 10,
            xp = 0,
            isBoss = true,
            elapsedMs = 1_000.0
        )
        state.pendingBoss = fight
        GameEngine.startBoss(state)
        state.fight!!.enemyHp = 0.0
        GameEngine.victory(state, state.fight!!)
        assertEquals(
            statsOf(state).maxHp * 0.65,
            state.hp,
            0.001
        )
    }

    @Test
    fun farmBossVictoryAlsoCapsRecovery() {
        val state = GameState().apply {
            floor = 10
            holdFloor = true
            oaths.bossesClaimed = true
        }
        state.hp = statsOf(state).maxHp.toDouble()
        val fight = FightData(
            enemyName = "Gardien farmé",
            enemyIcon = "x",
            enemyLevel = 12,
            enemyHp = 1.0,
            enemyMaxHp = 100.0,
            enemyAtk = 0.0,
            enemyIntervalMs = 1_000L,
            gold = 10,
            xp = 0,
            isBoss = true,
            elapsedMs = 1_000.0
        )
        state.pendingBoss = fight
        GameEngine.startBoss(state)
        state.fight!!.enemyHp = 0.0
        GameEngine.victory(state, state.fight!!)
        assertEquals(10, state.floor)
        assertEquals(
            statsOf(state).maxHp * 0.65,
            state.hp,
            0.001
        )
    }

    @Test
    fun lifestealIsCappedAtThreePercentMaxHpPerSecond() {
        val state = GameState()
        state.day = LocalDate.now().toString()
        state.equipment = state.equipment.map {
            if (it.slot == "weapon") {
                it.copy(effect = "vampirisme", atk = 200)
            } else {
                it
            }
        }
        val maxHp = statsOf(state).maxHp.toDouble()
        state.hp = maxHp * 0.5
        state.mode = "fight"
        state.fight = FightData(
            enemyName = "Cible",
            enemyIcon = "x",
            enemyLevel = 1,
            enemyHp = 1_000_000.0,
            enemyMaxHp = 1_000_000.0,
            enemyAtk = 0.0,
            enemyIntervalMs = 60_000L,
            gold = 0,
            xp = 0,
            heroTimerMs = 0.0,
            enemyTimerMs = 60_000.0
        )
        GameEngine.tick(state, 1_000.0)
        val fight = state.fight!!
        assertTrue(fight.healLifesteal > 0.0)
        assertTrue(fight.healLifesteal <= maxHp * 0.03 + 0.001)
    }

    @Test
    fun lockedItemsAreNeverDisplaced() {
        val state = GameState()
        state.inventory = (1..24).map {
            Item(
                "locked_$it", "Objet verrouillé $it", "weapon", "common", "item/spear2.png", 1,
                atk = 1, value = 1, locked = true
            )
        }
        val strong = Item(
            "strong", "Lame de test", "weapon", "rare", "item/long_sword3.png", 5,
            atk = 80, value = 120
        )
        GameEngine.addLoot(state, strong)
        assertEquals(24, state.inventory.size)
        assertEquals(1, state.stash.size)
        assertEquals("strong", state.stash.first().id)
        assertTrue(state.inventory.all { it.locked })
    }

    @Test
    fun highVitalityReachesTheTargetAttackFloor() {
        val state = GameState().copy(
            level = 1,
            floor = 1,
            ferveur = 100,
            equipment = List(6) { index ->
                Item(
                    id = "swift-$index",
                    name = "Anneau de hâte",
                    slot = "ring",
                    rarity = "rare",
                    icon = "item/ring2.png",
                    level = 1,
                    vitPct = 100
                )
            }
        )
        assertEquals(4.0, statsOf(state).vit, 0.0001)
        assertEquals(180.0, GameEngine.heroIntervalMs(state), 0.5)
    }

    @Test
    fun equipBestIgnoresShieldsAndKeepsGloves() {
        val shield = SHIELD_LOOT.first { it.id == "tower_scarlet" }
        val state = GameState().copy(inventory = listOf(shield))
        GameEngine.equipBest(state)
        assertEquals("eq_hands", state.equipment.first { it.slot == "hands" }.id)
        assertTrue(state.inventory.any { it.id == shield.id })
    }

    @Test
    fun equipBestKeepsAManuallyEquippedShield() {
        val shield = SHIELD_LOOT.first { it.id == "shield_wood" }
        val gloves = Item("test_gloves", "Gants de test", "hands", "legendary", "item/glove1.png", 1, atk = 99)
        val state = GameState().copy(
            equipment = listOf(shield),
            inventory = listOf(gloves)
        )
        GameEngine.equipBest(state)
        assertEquals(shield.id, state.equipment.first { it.slot == "hands" }.id)
    }

    @Test
    fun fusionNeverMixesGlovesAndShields() {
        val shield = SHIELD_LOOT.first { it.id == "tower_steel" }.copy(rarity = "rare")
        val gloveA = Item("g1", "Gants A", "hands", "rare", "item/glove1.png", 1)
        val gloveB = Item("g2", "Gants B", "hands", "rare", "item/glove2.png", 1)
        val state = GameState().copy(inventory = listOf(shield, gloveA, gloveB))
        assertEquals(listOf(shield.id), GameEngine.fusionGroup(state, shield).map { it.id })

        val shieldB = SHIELD_LOOT.first { it.id == "shield_ember" }.copy(rarity = "rare")
        val shieldC = SHIELD_LOOT.first { it.id == "shield_peaks" }.copy(rarity = "rare")
        val shields = GameState().copy(inventory = listOf(shield, shieldB, shieldC))
        assertEquals(3, GameEngine.fusionGroup(shields, shield).size)
    }


    @Test
    fun dismantleAtShardCapRemovesItemAndExplainsNoGain() {
        val item = Item("cap_item", "Relique de test", "talisman", "rare", "item/misc_box.png", 1)
        val state = GameState().copy(shards = MAX_SHARDS, inventory = listOf(item))
        assertEquals(0, GameEngine.dismantleItem(state, item.id))
        assertTrue(state.inventory.none { it.id == item.id })
        assertTrue(state.journal.first().text.contains("aucun gain"))
    }

    @Test
    fun dismantleStashAtShardCapRemovesItemAndExplainsNoGain() {
        val item = Item("cap_stash", "Relique de test", "talisman", "rare", "item/misc_box.png", 1)
        val state = GameState().copy(shards = MAX_SHARDS, stash = listOf(item))
        assertEquals(0, GameEngine.dismantleStashItem(state, item.id))
        assertTrue(state.stash.none { it.id == item.id })
        assertTrue(state.journal.first().text.contains("aucun gain"))
    }


    @Test
    fun autoFusionIgnoresSetPiecesAndFusesNonSetTriple() {
        val items = listOf(
            Item("a1", "A1", "weapon", "rare", "x", 1, atk = 1),
            Item("a2", "A2", "weapon", "rare", "x", 1, atk = 1),
            Item("a3", "A3", "weapon", "rare", "x", 1, atk = 1),
            Item("set_keep", "Set keep", "weapon", "rare", "x", 1, atk = 1, setName = "veilleur")
        )
        val state = GameState().copy(inventory = items, floor = 30)
        val result = GameEngine.autoOptimize(
            state,
            AutoOptimizePolicy(
                openChests = false,
                reserveGold = 0,
                reserveShards = 0,
                maxFusions = 1,
                maxUpgrades = 0,
                maxCampBuys = 0
            )
        )
        assertEquals(1, result.fusions)
        assertTrue(state.inventory.any { it.id == "set_keep" })
        assertTrue(state.inventory.count { it.id in setOf("a1", "a2", "a3") } <= 1)
    }

    @Test
    fun autoFusionKeepsShieldsAndGlovesSeparate() {
        val twoEach = listOf(
            Item("g1", "G1", "hands", "rare", "item/glove1.png", 1, atk = 1),
            Item("g2", "G2", "hands", "rare", "item/glove1.png", 1, atk = 1),
            Item("s1", "S1", "hands", "rare", "item/shield1.png", 1, hp = 1),
            Item("s2", "S2", "hands", "rare", "item/shield1.png", 1, hp = 1)
        )
        val state = GameState().copy(inventory = twoEach, floor = 30)
        val noFusion = GameEngine.autoOptimize(
            state,
            AutoOptimizePolicy(
                openChests = false,
                reserveGold = 0,
                reserveShards = 0,
                maxFusions = 4,
                maxUpgrades = 0,
                maxCampBuys = 0
            )
        )
        assertEquals(0, noFusion.fusions)

        val withTriple = listOf(
            Item("g1", "G1", "hands", "rare", "item/glove1.png", 1, atk = 1),
            Item("s1", "S1", "hands", "rare", "item/shield1.png", 1, hp = 1),
            Item("s2", "S2", "hands", "rare", "item/shield1.png", 1, hp = 1),
            Item("s3", "S3", "hands", "rare", "item/shield1.png", 1, hp = 1)
        )
        val fusedState = GameState().copy(inventory = withTriple, floor = 30)
        val fused = GameEngine.autoOptimize(
            fusedState,
            AutoOptimizePolicy(
                openChests = false,
                reserveGold = 0,
                reserveShards = 0,
                maxFusions = 4,
                maxUpgrades = 0,
                maxCampBuys = 0
            )
        )
        assertTrue(fused.fusions >= 1)
        assertTrue(fusedState.inventory.any { it.id == "g1" })
    }


    @Test
    fun guardianSpellsHaveExpectedCosts() {
        assertEquals(300, GameEngine.spellCost("ice", 100))
        assertEquals(550, GameEngine.spellCost("fire", 100))
        assertEquals(3_500, GameEngine.spellCost("smite", 100))
    }

    @Test
    fun iceFreezesTheGuardianAndConsumesStepsOnce() {
        val fight = FightData(
            enemyName = "Gardien test",
            enemyIcon = "mon/sun_demon.png",
            enemyLevel = 31,
            enemyHp = 1_000.0,
            enemyMaxHp = 1_000.0,
            enemyAtk = 10.0,
            enemyIntervalMs = 1_250,
            gold = 1,
            xp = 1,
            isBoss = true
        )
        val state = GameState().copy(floor = 31, mode = "boss", fight = fight, stepBank = 10_000.0)
        val cost = GameEngine.spellCost("ice", 31) // 162
        assertTrue(GameEngine.castSpell(state, "ice"))
        assertEquals(4_000.0, state.fight!!.freezeMs, 0.001)
        assertEquals(10_000.0 - cost, state.stepBank, 0.001)
        assertFalse(GameEngine.castSpell(state, "ice"))
    }

    @Test
    fun fireRemovesTwentyPercentAndCannotRepeat() {
        val fight = FightData(
            enemyName = "Gardien test",
            enemyIcon = "mon/sun_demon.png",
            enemyLevel = 31,
            enemyHp = 1_000.0,
            enemyMaxHp = 1_000.0,
            enemyAtk = 10.0,
            enemyIntervalMs = 1_250,
            gold = 1,
            xp = 1,
            isBoss = true
        )
        val state = GameState().copy(floor = 31, mode = "boss", fight = fight, stepBank = 10_000.0)
        assertTrue(GameEngine.castSpell(state, "fire"))
        assertEquals(800.0, state.fight!!.enemyHp, 0.001)
        assertTrue(state.fight!!.fireUsed)
        assertFalse(GameEngine.castSpell(state, "fire"))
    }

    @Test
    fun smiteIsBlockedOnMilestonesAndLimitedPerDay() {
        fun boss(floor: Int): GameState {
            val fight = FightData(
                enemyName = "Gardien test",
                enemyIcon = "mon/sun_demon.png",
                enemyLevel = floor,
                enemyHp = 1_000.0,
                enemyMaxHp = 1_000.0,
                enemyAtk = 10.0,
                enemyIntervalMs = 1_250,
                gold = 1,
                xp = 1,
                isBoss = true
            )
            return GameState().copy(floor = floor, mode = "boss", fight = fight, stepBank = 20_000.0)
        }

        val milestone = boss(30)
        assertFalse(GameEngine.spellAvailable(milestone, "smite"))
        val allowed = boss(31)
        assertTrue(GameEngine.spellAvailable(allowed, "smite"))
        assertTrue(GameEngine.castSpell(allowed, "smite"))
        assertEquals(1, allowed.smitesToday)
        assertTrue(allowed.fight!!.smiteWin)
        assertFalse(GameEngine.spellAvailable(allowed, "smite"))
    }

    @Test
    fun eventSequencesSurviveJsonRoundTrip() {
        val state = GameState().apply {
            eventSeq = 12L
            gateSeq = 11L
            special = SpecialData(
                type = "source",
                title = "SOURCE CLAIRE",
                text = "Une eau tiède miroite entre les dalles.",
                acceptLabel = "BOIRE · 1 RATION",
                seq = 12L
            )
            chest = ChestData(
                type = "bois", quota = 150, goldMin = 40, goldMax = 80, seq = 9L
            )
            guardianVictoryQueue = listOf(
                com.brunothesatellite.idlesteprpg.engine.GuardianVictorySummary(
                    id = 8L, seq = 10L
                )
            )
        }
        val json = Json { encodeDefaults = true; ignoreUnknownKeys = true }
        val restored = json.decodeFromString<GameState>(json.encodeToString(state))
        assertEquals(12L, restored.eventSeq)
        assertEquals(11L, restored.gateSeq)
        assertEquals(12L, restored.special?.seq)
        assertEquals(9L, restored.chest?.seq)
        assertEquals(10L, restored.guardianVictoryQueue.single().seq)
    }

}
