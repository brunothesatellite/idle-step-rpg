package com.brunothesatellite.idlesteprpg

import com.brunothesatellite.idlesteprpg.engine.Balance
import com.brunothesatellite.idlesteprpg.engine.FightData
import com.brunothesatellite.idlesteprpg.engine.GameEngine
import com.brunothesatellite.idlesteprpg.engine.GameState
import com.brunothesatellite.idlesteprpg.engine.autoRationThresholdFor
import com.brunothesatellite.idlesteprpg.engine.maxItemLevelFor
import com.brunothesatellite.idlesteprpg.engine.statsOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GuardianPressureTest {

    private fun bossState(
        enemyHp: Double,
        farm: Boolean = false,
        pressure: Boolean = false,
        healCut: Double = 0.0,
        floor: Int = 90
    ): GameState = GameState().apply {
        day = "2026-12-07"
        this.floor = floor
        level = floor
        mode = "boss"
        fight = FightData(
            enemyName = "Gardien de test",
            enemyIcon = "mon/test.png",
            enemyLevel = floor,
            enemyHp = enemyHp,
            enemyMaxHp = 300.0,
            enemyAtk = 100.0,
            enemyIntervalMs = 1_250,
            gold = 0,
            xp = 0,
            isBoss = true,
            farm = farm,
            heroTimerMs = 1_000_000.0,
            enemyTimerMs = 1_000_000.0,
            specialMs = 1_000_000.0,
            pressureTriggered = pressure,
            healCut = healCut,
            pressureAtMs = if (pressure) 1_000.0 else 0.0
        )
        hp = statsOf(this).maxHp * 0.8
    }

    @Test
    fun pressureTriggersOnceAtTwoThirdsHp() {
        val state = bossState(210.0)
        GameEngine.tick(state, 16.0)
        assertFalse(state.fight!!.pressureTriggered)

        state.fight!!.enemyHp = 199.0
        GameEngine.tick(state, 16.0)

        val fight = state.fight!!
        assertTrue(fight.pressureTriggered)
        assertEquals(100.0 * Balance.Target.BOSS_PRESSURE_ATK_MULT, fight.enemyAtk, 0.001)
        assertEquals(Balance.Target.BOSS_PRESSURE_HEAL_CUT, fight.healCut, 0.001)
        assertTrue(fight.pressureAtMs > 0.0)
        assertTrue(fight.burstPending)
        assertEquals(Balance.Target.BOSS_PRESSURE_BURST_1, fight.burstPct, 0.001)

        GameEngine.tick(state, 16.0)
        assertEquals(100.0 * Balance.Target.BOSS_PRESSURE_ATK_MULT, state.fight!!.enemyAtk, 0.001)
    }

    @Test
    fun pressureRampIsInactiveAtFloorOne() {
        val state = bossState(100.0, floor = 1)
        GameEngine.tick(state, 16.0)
        assertFalse(state.fight!!.pressureTriggered)
        assertEquals(100.0, state.fight!!.enemyAtk, 0.001)
        assertEquals(0.0, state.fight!!.healCut, 0.001)
    }

    @Test
    fun pressureRampIsPartialAtFloor25() {
        val ramp = 24.0 / (Balance.Target.BOSS_PRESSURE_RAMP_END - 1)
        val state = bossState(100.0, floor = 25)
        GameEngine.tick(state, 16.0)
        val fight = state.fight!!
        assertTrue(fight.pressureTriggered)
        assertEquals(
            100.0 * (1.0 + (Balance.Target.BOSS_PRESSURE_ATK_MULT - 1.0) * ramp),
            fight.enemyAtk,
            0.001
        )
        assertEquals(Balance.Target.BOSS_PRESSURE_HEAL_CUT * ramp, fight.healCut, 0.001)
        assertEquals(Balance.Target.BOSS_PRESSURE_BURST_1 * ramp, fight.burstPct, 0.001)
    }

    @Test
    fun pressureRampIsFullAtFloor81() {
        val state = bossState(100.0, floor = 81)
        GameEngine.tick(state, 16.0)
        val fight = state.fight!!
        assertTrue(fight.pressureTriggered)
        assertEquals(100.0 * Balance.Target.BOSS_PRESSURE_ATK_MULT, fight.enemyAtk, 0.001)
        assertEquals(Balance.Target.BOSS_PRESSURE_HEAL_CUT, fight.healCut, 0.001)
        assertEquals(Balance.Target.BOSS_PRESSURE_BURST_1, fight.burstPct, 0.001)
    }

    @Test
    fun pressureRampIsOnlyPartialAtFloor51() {
        val state = bossState(100.0, floor = 51)
        GameEngine.tick(state, 16.0)
        val fight = state.fight!!
        val ramp = 50.0 / (Balance.Target.BOSS_PRESSURE_RAMP_END - 1)
        assertEquals(
            100.0 * (1.0 + (Balance.Target.BOSS_PRESSURE_ATK_MULT - 1.0) * ramp),
            fight.enemyAtk,
            0.001
        )
        assertEquals(Balance.Target.BOSS_PRESSURE_HEAL_CUT * ramp, fight.healCut, 0.001)
    }

    @Test
    fun powerRampFollowsTheSameFloors() {
        val end = Balance.Target.BOSS_POWER_RAMP_END
        assertEquals(0.0, GameEngine.powerRampFor(1), 1e-9)
        assertEquals(24.0 / (end - 1), GameEngine.powerRampFor(25), 1e-9)
        assertEquals(50.0 / (end - 1), GameEngine.powerRampFor(51), 1e-9)
        assertEquals(1.0, GameEngine.powerRampFor(81), 1e-9)
        assertEquals(0.0, GameEngine.powerRampFor(500), 1e-9)
    }

    @Test
    fun finalBossHasFullPressureAndNoPowerRamp() {
        assertEquals(1.0, GameEngine.pressureRampFor(500), 1e-9)
        assertEquals(0.0, GameEngine.powerRampFor(500), 1e-9)
    }

    @Test
    fun secondPressureStageAddsThreat() {
        val state = bossState(100.0, pressure = true, healCut = 0.5)
        val fight = state.fight!!
        fight.enemyAtk = 150.0
        GameEngine.tick(state, 16.0)
        assertTrue(fight.pressureStage2)
        assertEquals(Balance.Target.BOSS_PRESSURE_STAGE2_HEAL_CUT, fight.healCut, 0.001)
        assertEquals(150.0 * Balance.Target.BOSS_PRESSURE_STAGE2_ATK_MULT, fight.enemyAtk, 0.001)
        assertTrue(fight.burstPending)
        assertEquals(Balance.Target.BOSS_PRESSURE_BURST_2, fight.burstPct, 0.001)
    }

    @Test
    fun telegraphedBurstAppliesAfterDelay() {
        val state = bossState(200.0, pressure = true, healCut = 0.5)
        val fight = state.fight!!
        val maxHp = statsOf(state).maxHp
        state.hp = maxHp * 0.5
        fight.burstPending = true
        fight.burstDelayMs = 0.0
        fight.burstPct = Balance.Target.BOSS_PRESSURE_BURST_1
        GameEngine.tick(state, 16.0)
        assertEquals(maxHp * Balance.Target.BOSS_PRESSURE_BURST_1, fight.burstDamage, 1.0)
        assertTrue(state.hp < maxHp * 0.5)
    }

    @Test
    fun pressureDoesNotTriggerForFarm() {
        val state = bossState(100.0, farm = true)
        GameEngine.tick(state, 16.0)
        assertFalse(state.fight!!.pressureTriggered)
        assertEquals(100.0, state.fight!!.enemyAtk, 0.001)
    }

    @Test
    fun newItemCapStopsFusionAboveFloorPlus25() {
        assertEquals(119, maxItemLevelFor(94, 105))
        assertEquals(118, maxItemLevelFor(94, 94))
        assertEquals(26, maxItemLevelFor(1, 21))
        assertEquals(540, maxItemLevelFor(500, 500))
    }

    @Test
    fun pressureHalvesLifestealCap() {
        val state = bossState(100.0, pressure = true, healCut = 0.5)
        val fight = state.fight!!
        fight.lifestealBudget = 1_000_000.0
        GameEngine.tick(state, 16.0)
        val cap = statsOf(state).maxHp * Balance.Target.LIFESTEAL_PER_SECOND_CAP * 0.5
        assertTrue(fight.lifestealBudget <= cap + 0.01)
    }

    @Test
    fun finalBossStage2BurstsWithoutAtkBonus() {
        val state = bossState(140.0, pressure = true, healCut = 0.5, floor = 500)
        val fight = state.fight!!
        fight.enemyAtk = 150.0
        fight.finalPhase = 1
        GameEngine.tick(state, 16.0)
        assertTrue(fight.pressureStage2)
        assertEquals(Balance.Target.BOSS_PRESSURE_STAGE2_HEAL_CUT, fight.healCut, 0.001)
        assertEquals(150.0, fight.enemyAtk, 0.001)
        assertTrue(fight.burstPending)
        assertEquals(Balance.Target.BOSS_PRESSURE_BURST_2, fight.burstPct, 0.001)
    }

    @Test
    fun pressureReducesAutoRationByAQuarter() {
        val state = bossState(100.0, pressure = true, healCut = 0.5)
        val fight = state.fight!!
        state.hp = statsOf(state).maxHp * 0.25
        state.rations = 1
        fight.enemyAtk = 0.0
        fight.enemyTimerMs = 0.0
        fight.heroTimerMs = 1_000_000.0
        fight.specialMs = 1_000_000.0
        GameEngine.tick(state, 16.0)
        val expected = statsOf(state).maxHp * Balance.Target.AUTO_RATION_HEAL *
            Balance.Target.AUTO_RATION_PRESSURE_MULT
        assertEquals(expected, fight.healRation, 1.0)
        assertEquals(0, state.rations)
        assertTrue(fight.usedRation)
    }

    @Test
    fun autoRationWaitsForThirtyPercentOnlyAtFullPressure() {
        assertEquals(0.40, autoRationThresholdFor(80), 1e-9)
        assertEquals(0.30, autoRationThresholdFor(81), 1e-9)
        assertEquals(0.30, autoRationThresholdFor(500), 1e-9)

        fun triggeredAt(floor: Int, fraction: Double): Boolean {
            val state = bossState(100.0, pressure = true, healCut = 0.5, floor = floor)
            val fight = state.fight!!
            state.hp = statsOf(state).maxHp * fraction
            state.rations = 1
            fight.enemyAtk = 0.0
            fight.enemyTimerMs = 0.0
            fight.heroTimerMs = 1_000_000.0
            fight.specialMs = 1_000_000.0
            GameEngine.tick(state, 16.0)
            return fight.usedRation
        }

        assertTrue(triggeredAt(80, 0.35))
        assertFalse(triggeredAt(81, 0.35))
        assertTrue(triggeredAt(81, 0.25))
    }

    @Test
    fun stageTwoPotionHealCutUsesManualCap() {
        val state = bossState(100.0, pressure = true, healCut = 0.75)
        state.hp = statsOf(state).maxHp * 0.5
        state.consumables = mapOf("potion_soin" to 1, "elixir_veilleur" to 1)
        val maxHp = statsOf(state).maxHp
        val healFactor = 1.0 - Balance.Target.POTION_HEAL_CUT_CAP

        val beforePotion = state.hp
        val potion = GameEngine.useConsumable(state, "potion_soin")
        assertTrue(potion.good)
        assertEquals(maxHp * 0.30 * healFactor, state.hp - beforePotion, 1.0)

        state.fight!!.healCooldownUntil = 0L
        state.hp = maxHp * 0.2
        val beforeElixir = state.hp
        val elixir = GameEngine.useConsumable(state, "elixir_veilleur")
        assertTrue(elixir.good)
        assertEquals(maxHp * healFactor, state.hp - beforeElixir, 1.0)
    }

    @Test
    fun bossAbilityDamageIsRecordedInTelemetry() {
        val state = bossState(250.0, pressure = true, healCut = 0.5)
        val fight = state.fight!!
        fight.ability = "pressure"
        fight.specialMs = 0.0
        fight.burstPending = false
        val before = fight.damageTaken
        GameEngine.tick(state, 16.0)
        assertTrue(fight.damageTaken > before)
    }

    @Test
    fun healingConsumablesShareCooldownAndHealCut() {
        val state = bossState(200.0, pressure = true, healCut = 0.5)
        state.hp = statsOf(state).maxHp * 0.5
        state.consumables = mapOf("potion_soin" to 2, "elixir_veilleur" to 1)
        val before = state.hp
        val first = GameEngine.useConsumable(state, "potion_soin")
        assertTrue(first.good)
        assertEquals(
            statsOf(state).maxHp * 0.30 * (1.0 - Balance.Target.POTION_HEAL_CUT_CAP),
            state.hp - before,
            1.0
        )
        assertTrue(state.fight!!.healCooldownUntil > System.currentTimeMillis())

        val second = GameEngine.useConsumable(state, "potion_soin")
        assertFalse(second.good)
        assertEquals(1, state.consumables["potion_soin"])

        state.fight!!.healCooldownUntil = 0L
        state.hp = statsOf(state).maxHp * 0.2
        val elixir = GameEngine.useConsumable(state, "elixir_veilleur")
        assertTrue(elixir.good)
        assertTrue(state.fight!!.elixirCooldownUntil > System.currentTimeMillis())
    }

    @Test
    fun pressureHalvesCombatRegen() {
        val normal = bossState(100.0, pressure = true)
        val cut = bossState(100.0, pressure = true, healCut = 0.5)
        val hp = statsOf(normal).maxHp * 0.5
        normal.hp = hp
        cut.hp = hp

        GameEngine.tick(normal, 1_000.0)
        GameEngine.tick(cut, 1_000.0)

        val normalHeal = normal.hp - hp
        val cutHeal = cut.hp - hp
        assertTrue(normalHeal > 0.0)
        assertEquals(normalHeal * 0.5, cutHeal, 0.5)
    }
}
