package com.brunothesatellite.idlesteprpg

import com.brunothesatellite.idlesteprpg.engine.AutoOptimizePolicy
import com.brunothesatellite.idlesteprpg.engine.GameEngine
import com.brunothesatellite.idlesteprpg.engine.GameState
import com.brunothesatellite.idlesteprpg.engine.Item
import com.brunothesatellite.idlesteprpg.engine.SHIELD_LOOT
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class AutoOptimizeLot1Test {

    private fun item(
        id: String,
        slot: String,
        rarity: String = "legendary",
        level: Int = 10,
        atk: Int = 0,
        hp: Int = 0,
        vitPct: Int = 0,
        critPct: Int = 0,
        effect: String = "",
        setName: String = ""
    ) = Item(
        id = id,
        name = id,
        slot = slot,
        rarity = rarity,
        icon = "item/test.png",
        level = level,
        atk = atk,
        hp = hp,
        vitPct = vitPct,
        critPct = critPct,
        effect = effect,
        setName = setName,
        value = 100
    )

    @Test
    fun equipBestIgnoresCritOverflowAndChoosesSurvival() {
        val crit = item("crit_head", "head", atk = 10, critPct = 500)
        val survival = item("surv_head", "head", atk = 10, hp = 500, effect = "rempart")
        val state = GameState().copy(
            floor = 1,
            level = 1,
            equipment = emptyList(),
            inventory = listOf(crit, survival)
        )
        GameEngine.equipBest(state)
        assertEquals("surv_head", state.equipment.first { it.slot == "head" }.id)
    }

    @Test
    fun equipBestIgnoresVitOverflowWhenVitCapIsAlreadyReached() {
        val anchor = item("anchor", "body", hp = 100, vitPct = 400)
        val vitBoots = item("vit_boots", "feet", vitPct = 500)
        val hpBoots = item("hp_boots", "feet", hp = 400)
        val state = GameState().copy(
            floor = 100,
            level = 100,
            equipment = listOf(anchor),
            inventory = listOf(vitBoots, hpBoots)
        )
        GameEngine.equipBest(state)
        assertEquals("hp_boots", state.equipment.first { it.slot == "feet" }.id)
    }

    @Test
    fun equipBestCompletesUsefulTwoPieceSet() {
        val setHead = item("set_head", "head", rarity = "epic", hp = 100, setName = "os")
        val setBody = item("set_body", "body", rarity = "epic", hp = 100, setName = "os")
        val plainHead = item("plain_head", "head", hp = 105)
        val plainBody = item("plain_body", "body", hp = 105)
        val state = GameState().copy(
            floor = 1,
            level = 1,
            equipment = emptyList(),
            inventory = listOf(setHead, setBody, plainHead, plainBody)
        )
        GameEngine.equipBest(state)
        assertEquals(2, state.equipment.count { it.setName == "os" })
    }

    @Test
    fun equipBestIsDeterministicAndIdempotent() {
        val b = item("item_b", "head", hp = 200)
        val a = item("item_a", "head", hp = 200)
        val state = GameState().copy(
            floor = 1,
            level = 1,
            equipment = emptyList(),
            inventory = listOf(b, a)
        )
        assertEquals(1, GameEngine.equipBest(state))
        assertEquals("item_a", state.equipment.first { it.slot == "head" }.id)
        assertEquals(0, GameEngine.equipBest(state))
        assertEquals("item_a", state.equipment.first { it.slot == "head" }.id)
    }

    @Test
    fun autoOptimizeNeverEquipsShield() {
        val shield = SHIELD_LOOT.first { it.id == "shield_wood" }
        val state = GameState().copy(
            floor = 10,
            level = 20,
            day = LocalDate.now().toString(),
            equipment = emptyList(),
            inventory = listOf(shield)
        )
        val result = GameEngine.autoOptimize(
            state,
            AutoOptimizePolicy(
                openChests = false,
                autoHeal = false,
                reserveShards = 0,
                maxFusions = 0,
                maxUpgrades = 0,
                maxCampBuys = 0
            )
        )
        assertEquals(0, result.equips)
        assertTrue(state.equipment.none { it.slot == "hands" })
        assertTrue(state.inventory.any { it.id == shield.id })
    }

    @Test
    fun autoOptimizeProtectsBestPieceWhenFusionGroupHasMoreThanThree() {
        val best = item("best_weapon", "weapon", rarity = "rare", atk = 999)
        val w1 = item("w1", "weapon", rarity = "rare", atk = 10)
        val w2 = item("w2", "weapon", rarity = "rare", atk = 11)
        val w3 = item("w3", "weapon", rarity = "rare", atk = 12)
        val state = GameState().copy(
            floor = 10,
            level = 20,
            day = LocalDate.now().toString(),
            gold = 0,
            shards = 0,
            equipment = emptyList(),
            inventory = listOf(best, w1, w2, w3)
        )
        val result = GameEngine.autoOptimize(
            state,
            AutoOptimizePolicy(
                openChests = false,
                autoHeal = false,
                reserveShards = 0,
                reserveGold = 0,
                maxFusions = 1,
                maxUpgrades = 0,
                maxCampBuys = 0
            )
        )
        assertEquals(1, result.fusions)
        val all = state.equipment + state.inventory
        assertTrue("la meilleure pièce ne doit pas être consommée", all.any { it.id == "best_weapon" })
    }

    @Test
    fun autoOptimizeBuysHealingConsumablesUnderGoldReserve() {
        val state = GameState().copy(
            floor = 10,
            level = 20,
            day = LocalDate.now().toString(),
            gold = 50_000,
            hp = 100_000.0,
            consumables = emptyMap(),
            equipment = emptyList(),
            inventory = emptyList()
        )
        val policy = AutoOptimizePolicy(
            openChests = false,
            autoHeal = true,
            reserveShards = 0,
            reserveGold = 200,
            maxFusions = 0,
            maxUpgrades = 0,
            maxCampBuys = 0
        )
        val first = GameEngine.autoOptimize(state, policy)
        assertEquals(2, first.consumableBuys)
        assertEquals(1, state.consumables["potion_soin"])
        assertEquals(1, state.consumables["elixir_veilleur"])

        repeat(4) { GameEngine.autoOptimize(state, policy) }
        assertEquals(5, state.consumables["potion_soin"])
        assertEquals(2, state.consumables["elixir_veilleur"])
        val afterTargets = GameEngine.autoOptimize(state, policy)
        assertEquals(0, afterTargets.consumableBuys)
        assertEquals(7, state.telemetry.autoConsumableBuys)
        assertTrue((state.telemetry.days[state.day]?.goldSpentConsumables ?: 0) > 0)
    }

    @Test
    fun autoOptimizeDoesNotBuyConsumablesWithoutAutoHeal() {
        val state = GameState().copy(
            floor = 10,
            level = 20,
            day = LocalDate.now().toString(),
            gold = 50_000,
            hp = 100_000.0,
            consumables = emptyMap(),
            equipment = emptyList(),
            inventory = emptyList()
        )
        val result = GameEngine.autoOptimize(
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
        assertEquals(0, result.consumableBuys)
        assertTrue(state.consumables.isEmpty())
    }

    @Test
    fun autoOptimizeDoesNotBuyConsumablesUnderReserve() {
        val state = GameState().copy(
            floor = 10,
            level = 20,
            day = LocalDate.now().toString(),
            gold = 150,
            hp = 100_000.0,
            consumables = emptyMap(),
            equipment = emptyList(),
            inventory = emptyList()
        )
        val result = GameEngine.autoOptimize(
            state,
            AutoOptimizePolicy(
                openChests = false,
                autoHeal = true,
                reserveShards = 0,
                reserveGold = 200,
                maxFusions = 0,
                maxUpgrades = 0,
                maxCampBuys = 0
            )
        )
        assertEquals(0, result.consumableBuys)
        assertTrue(state.consumables.isEmpty())
        assertFalse(state.journal.any { it.text.startsWith("Achat auto") })
    }
}
