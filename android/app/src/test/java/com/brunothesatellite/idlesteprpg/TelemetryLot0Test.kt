package com.brunothesatellite.idlesteprpg

import com.brunothesatellite.idlesteprpg.engine.Balance
import com.brunothesatellite.idlesteprpg.engine.DayTelemetry
import com.brunothesatellite.idlesteprpg.engine.FightData
import com.brunothesatellite.idlesteprpg.engine.GameEngine
import com.brunothesatellite.idlesteprpg.engine.GameState
import com.brunothesatellite.idlesteprpg.engine.Item
import com.brunothesatellite.idlesteprpg.engine.statCapsOverflow
import com.brunothesatellite.idlesteprpg.engine.statsOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class TelemetryLot0Test {

    private fun freshState(): GameState = GameState().apply {
        floor = 10
        level = 10
        day = LocalDate.now().toString()
        hp = 100.0
    }

    private fun testBossFight(): FightData = FightData(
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

    @Test
    fun addConsumableRecordsExactGainAndBuyRecordsGold() {
        val state = freshState().copy(
            gold = 10_000,
            consumables = emptyMap()
        )
        GameEngine.addConsumable(state, "potion_soin", 2)
        assertEquals(2, state.consumables["potion_soin"])
        val day = state.telemetry.days[state.day]!!
        assertEquals(2, day.consumablesAcquired["potion_soin"])

        assertTrue(GameEngine.buyCampConsumable(state, "elixir_veilleur"))
        val price = GameEngine.campConsumablePrice(state, "elixir_veilleur")
        val updated = state.telemetry.days[state.day]!!
        assertEquals(1, updated.consumablesAcquired["elixir_veilleur"])
        assertEquals(price, updated.goldSpentConsumables)
    }

    @Test
    fun useConsumableSeparatesCombatAndOtherUsage() {
        val state = freshState().copy(
            mode = "boss",
            fight = testBossFight(),
            consumables = mapOf("potion_soin" to 1, "fiole_rage" to 1)
        )
        assertTrue(GameEngine.useConsumable(state, "fiole_rage").good)
        val combatDay = state.telemetry.days[state.day]!!
        assertEquals(1, combatDay.consumablesUsedCombat["fiole_rage"])

        val outState = freshState().copy(consumables = mapOf("potion_soin" to 1))
        outState.hp = 1.0
        assertTrue(GameEngine.useConsumable(outState, "potion_soin").good)
        val outDay = outState.telemetry.days[outState.day]!!
        assertEquals(1, outDay.consumablesUsedOther["potion_soin"])
        assertEquals(0, outDay.consumablesUsedCombat["potion_soin"] ?: 0)
    }

    @Test
    fun fightSampleKeepsAllConsumablesBeyondSix() {
        val state = freshState().copy(
            consumables = mapOf("potion_soin" to 1, "fiole_rage" to 7)
        )
        GameEngine.startFight(state)
        assertEquals("fight", state.mode)
        assertTrue(GameEngine.useConsumable(state, "fiole_rage").good)
        repeat(6) { assertTrue(GameEngine.useConsumable(state, "fiole_rage").good) }
        val fight = state.fight!!
        fight.elapsedMs = 2_000.0
        GameEngine.victory(state, fight)

        val sample = state.telemetry.recentFights.single()
        assertEquals(7, sample.consumableTotal)
        assertEquals(7, sample.consumableBuffCount)
        assertEquals(0, sample.consumableHealCount)
        assertEquals(7, sample.consumableUses["fiole_rage"])
        assertEquals(6, sample.potions.size)
        assertEquals(7, state.telemetry.days[state.day]!!.potions)
    }

    @Test
    fun spellsAreTrackedSeparatelyFromConsumables() {
        val state = freshState().copy(
            floor = 31,
            mode = "boss",
            fight = testBossFight(),
            stepBank = 10_000.0
        )
        assertTrue(GameEngine.castSpell(state, "ice"))
        val fight = state.fight!!
        assertEquals(listOf("ice"), fight.spellsUsed)
        assertEquals(1, state.telemetry.days[state.day]!!.spellsCast["ice"])
        assertEquals(0, state.telemetry.days[state.day]!!.consumablesUsedCombat.values.sum())
    }

    @Test
    fun newTelemetryMarksDaysTrackedWithoutRelabelingLegacyDays() {
        val legacyDay = DayTelemetry(day = "2026-12-15", fights = 10, potions = 2)
        val state = freshState().copy(
            telemetry = com.brunothesatellite.idlesteprpg.engine.BalanceTelemetry(
                days = mapOf("2026-12-15" to legacyDay)
            )
        )
        GameEngine.addConsumable(state, "potion_soin", 1)
        val today = state.telemetry.days[state.day]!!
        assertTrue(today.consumablesTracked)
        assertTrue(!state.telemetry.days["2026-12-15"]!!.consumablesTracked)

        state.day = "2026-12-15"
        GameEngine.addConsumable(state, "potion_soin", 1)
        assertTrue(state.telemetry.days["2026-12-15"]!!.consumablesTracked)
    }

    @Test
    fun statCapsOverflowMentionsWastedStats() {
        val state = freshState().copy(
            floor = 1,
            level = 99,
            equipment = listOf(
                Item(
                    id = "test_crit",
                    name = "Test",
                    slot = "head",
                    rarity = "legendary",
                    icon = "item/helmet4.png",
                    level = 50,
                    critPct = 500,
                    vitPct = 300
                )
            )
        )
        // statsOf reste borné aux caps globaux.
        assertEquals(Balance.Target.CRIT_CAP.toInt(), statsOf(state).crit)
        assertTrue(statsOf(state).vit <= Balance.Target.VIT_CAP)
        val overflow = statCapsOverflow(state)
        assertTrue((overflow["crit"] ?: 0.0) > 5.0)
        assertTrue((overflow["vit"] ?: 0.0) > 0.25)
    }
}
