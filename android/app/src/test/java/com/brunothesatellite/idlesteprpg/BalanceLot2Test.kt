package com.brunothesatellite.idlesteprpg

import com.brunothesatellite.idlesteprpg.engine.AutoOptimizePolicy
import com.brunothesatellite.idlesteprpg.engine.Balance
import com.brunothesatellite.idlesteprpg.engine.FightData
import com.brunothesatellite.idlesteprpg.engine.GameEngine
import com.brunothesatellite.idlesteprpg.engine.GameState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class BalanceLot2Test {

    private fun boss(modifier: String = "RÉGÉNÉRANT") = FightData(
        enemyName = "Gardien test · $modifier",
        enemyIcon = "mon/sun_demon.png",
        enemyLevel = 51,
        enemyHp = 1_000.0,
        enemyMaxHp = 1_000.0,
        enemyAtk = 10.0,
        enemyIntervalMs = 1_250,
        gold = 1,
        xp = 1,
        isBoss = true,
        modifier = modifier
    )

    @Test
    fun regenerantModifierIsSlightlySofter() {
        assertEquals(1.12, Balance.BOSS_MOD_REGEN_HP, 0.0001)
        assertEquals(0.005, Balance.BOSS_REGEN_RATE, 0.0001)
    }

    @Test
    fun autoRationPressureKeepsThreeQuartersOfHeal() {
        assertEquals(0.75, Balance.Target.AUTO_RATION_PRESSURE_MULT, 0.0001)
    }

    @Test
    fun berserkIsExcludedOnRootsButRapideRemains() {
        val roots = GameEngine.bossModifierPool("roots")
        assertFalse(roots.contains("berserk"))
        assertTrue(roots.contains("rapide"))
        val shield = GameEngine.bossModifierPool("shield")
        assertTrue(shield.contains("berserk"))
    }

    @Test
    fun autoOptimizeRerollsBadModifierAtGateUnderGoldReserve() {
        val state = GameState().copy(
            floor = 50,
            level = 70,
            mode = "gate",
            pendingBoss = boss("RÉGÉNÉRANT"),
            gold = 50_000,
            hp = 100_000.0,
            day = LocalDate.now().toString(),
            inventory = emptyList(),
            equipment = emptyList()
        )
        val cost = GameEngine.bossRerollCost(state)
        GameEngine.autoOptimize(
            state,
            AutoOptimizePolicy(
                openChests = false,
                autoHeal = false,
                reserveShards = 0,
                reserveGold = 200,
                maxFusions = 0,
                maxUpgrades = 0,
                maxCampBuys = 0
            )
        )
        assertTrue(state.bossRerolled)
        assertEquals(50_000 - cost, state.gold)
        assertEquals(1, state.telemetry.autoRerolls)
    }

    @Test
    fun autoOptimizeDoesNotRerollGoodModifier() {
        val state = GameState().copy(
            floor = 50,
            level = 70,
            mode = "gate",
            pendingBoss = boss("BLINDÉ"),
            gold = 50_000,
            hp = 100_000.0,
            day = LocalDate.now().toString(),
            inventory = emptyList(),
            equipment = emptyList()
        )
        GameEngine.autoOptimize(
            state,
            AutoOptimizePolicy(
                openChests = false,
                autoHeal = false,
                reserveShards = 0,
                reserveGold = 200,
                maxFusions = 0,
                maxUpgrades = 0,
                maxCampBuys = 0
            )
        )
        assertFalse(state.bossRerolled)
        assertEquals(50_000, state.gold)
        assertEquals(0, state.telemetry.autoRerolls)
    }
}
