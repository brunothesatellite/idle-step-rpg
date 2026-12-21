package com.brunothesatellite.idlesteprpg

import com.brunothesatellite.idlesteprpg.engine.AutoOptimizePolicy
import com.brunothesatellite.idlesteprpg.engine.GameEngine
import com.brunothesatellite.idlesteprpg.engine.GameState
import com.brunothesatellite.idlesteprpg.engine.Item
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class AutoFusionStashTest {

    private fun item(
        id: String,
        slot: String,
        rarity: String,
        level: Int = 10,
        atk: Int = 0,
        hp: Int = 0,
        locked: Boolean = false,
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
        locked = locked,
        setName = setName,
        value = 10
    )

    private fun lockedEquipment(): List<Item> = listOf(
        item("eq_weapon", "weapon", "legendary", atk = 1, locked = true),
        item("eq_head", "head", "legendary", hp = 1, locked = true),
        item("eq_body", "body", "legendary", hp = 1, locked = true),
        item("eq_hands", "hands", "legendary", hp = 1, locked = true),
        item("eq_feet", "feet", "legendary", hp = 1, locked = true),
        item("eq_talisman", "talisman", "legendary", hp = 1, locked = true)
    )

    private fun policy(maxFusions: Int = 8) = AutoOptimizePolicy(
        openChests = false,
        autoHeal = false,
        reserveShards = 0,
        reserveGold = 0,
        maxFusions = maxFusions,
        maxUpgrades = 0,
        maxCampBuys = 0
    )

    @Test
    fun autoFusionDrawsFromStashRestoresMovedItemsAndStopsAtQuota() {
        val lockedFillers = (1..19).map {
            item("locked_$it", "head", "common", locked = true, hp = 1)
        }
        val strongWeapon = item("strong_weapon", "weapon", "legendary", atk = 100, hp = 100)
        val weakWeapon = item("weak_weapon", "weapon", "rare", atk = 1, hp = 1)
        val strongBody = item("strong_body", "body", "legendary", atk = 100, hp = 100)
        val weakBody = item("weak_body", "body", "rare", atk = 1, hp = 1)
        val talismanInv = item("talisman_inv", "talisman", "rare", atk = 10, hp = 10)
        val stashTalismans = listOf(
            item("stash_talisman_1", "talisman", "rare", atk = 12, hp = 12),
            item("stash_talisman_2", "talisman", "rare", atk = 11, hp = 11)
        )
        val futureFeet = (1..3).map { item("future_feet_$it", "feet", "uncommon", hp = 5) }
        val state = GameState().copy(
            floor = 10,
            level = 20,
            day = LocalDate.now().toString(),
            gold = 0,
            shards = 0,
            equipment = lockedEquipment(),
            inventory = lockedFillers + strongWeapon + weakWeapon + strongBody + weakBody + talismanInv,
            stash = stashTalismans + futureFeet
        )

        val result = GameEngine.autoOptimize(state, policy(maxFusions = 1))

        assertEquals(1, result.fusions)
        assertEquals(2, result.stashOut)
        assertEquals(2, result.stashIn)
        assertEquals(2, result.stashRestored)
        assertEquals(24, state.inventory.size)
        assertTrue(state.inventory.any { it.id == weakWeapon.id })
        assertTrue(state.inventory.any { it.id == weakBody.id })
        assertTrue(state.inventory.any { it.slot == "talisman" && it.rarity == "epic" && it.fusionLevel == 1 })
        assertTrue(state.inventory.none { it.id == talismanInv.id || it.id == "stash_talisman_1" || it.id == "stash_talisman_2" })
        assertEquals(futureFeet.map { it.id }.toSet(), state.stash.map { it.id }.toSet())
        assertTrue(
            state.journal.any {
                it.text == "Auto-fusion · 2 repris du coffre, 2 déplacé(s) au coffre, 2 restauré(s) en inventaire"
            }
        )
        assertTrue(state.journal.any { it.text.startsWith("Fusion · ") })
    }

    @Test
    fun autoFusionProtectsBestPieceOfCombinedPoolAndKeepsOlderStashItems() {
        val stashWeapons = listOf(
            item("best_w", "weapon", "rare", atk = 999),
            item("w12", "weapon", "rare", atk = 12),
            item("w11", "weapon", "rare", atk = 11),
            item("w10", "weapon", "rare", atk = 10)
        )
        // 21 objets verrouillés : 3 emplacements libres seulement, donc le coffre
        // (4 objets) n'est pas rapatrié en bloc au début du passage.
        val lockedFillers = (1..21).map {
            item("locked_$it", "head", "common", locked = true, hp = 1)
        }
        val state = GameState().copy(
            floor = 10,
            level = 20,
            day = LocalDate.now().toString(),
            gold = 0,
            shards = 0,
            equipment = lockedEquipment(),
            inventory = lockedFillers,
            stash = stashWeapons
        )

        val result = GameEngine.autoOptimize(state, policy(maxFusions = 1))

        assertEquals(1, result.fusions)
        assertEquals(3, result.stashIn)
        assertEquals(0, result.stashOut)
        assertEquals(0, result.stashRestored)
        assertEquals(listOf("best_w"), state.stash.map { it.id })
        assertEquals(22, state.inventory.size)
        val fused = state.inventory.first { it.rarity == "epic" && it.slot == "weapon" }
        assertEquals("weapon", fused.slot)
        assertEquals("epic", fused.rarity)
        assertEquals(30, fused.atk)
    }

    @Test
    fun autoFusionDoesNotStashProtectedLockedOrCommonItems() {
        val lockedFillers = (1..21).map {
            item("locked_$it", "head", "common", locked = true, hp = 1)
        }
        val commonA = item("common_a", "feet", "common", hp = 2)
        val commonB = item("common_b", "feet", "common", hp = 1)
        val talismanInv = item("talisman_inv", "talisman", "rare", atk = 10)
        val stashTalismans = listOf(
            item("stash_talisman_1", "talisman", "rare", atk = 12),
            item("stash_talisman_2", "talisman", "rare", atk = 11)
        )
        val inventoryBefore = lockedFillers + commonA + commonB + talismanInv
        val stashBefore = stashTalismans
        val state = GameState().copy(
            floor = 10,
            level = 20,
            day = LocalDate.now().toString(),
            gold = 0,
            shards = 0,
            equipment = lockedEquipment(),
            inventory = inventoryBefore,
            stash = stashBefore
        )

        val result = GameEngine.autoOptimize(state, policy(maxFusions = 4))

        assertEquals(0, result.fusions)
        assertEquals(0, result.stashOut)
        assertEquals(0, result.stashIn)
        assertEquals(0, result.stashRestored)
        assertEquals(24, state.inventory.size)
        assertTrue(state.inventory.any { it.id == commonB.id })
        assertEquals(stashBefore.map { it.id }, state.stash.map { it.id })
    }

    @Test
    fun autoFusionDoesNotSendToStashOnceStashLimitReached() {
        val lockedFillers = (1..19).map {
            item("locked_$it", "head", "common", locked = true, hp = 1)
        }
        val strongWeapon = item("strong_weapon", "weapon", "legendary", atk = 100, hp = 100)
        val weakWeapon = item("weak_weapon", "weapon", "rare", atk = 1, hp = 1)
        val strongBody = item("strong_body", "body", "legendary", atk = 100, hp = 100)
        val weakBody = item("weak_body", "body", "rare", atk = 1, hp = 1)
        val talismanInv = item("talisman_inv", "talisman", "rare", atk = 10)
        val stashFillers = (1..498).map {
            item("stash_locked_$it", "head", "common", locked = true, hp = 1)
        }
        val stashTalismans = listOf(
            item("stash_talisman_1", "talisman", "rare", atk = 12),
            item("stash_talisman_2", "talisman", "rare", atk = 11)
        )
        val state = GameState().copy(
            floor = 10,
            level = 20,
            day = LocalDate.now().toString(),
            gold = 0,
            shards = 0,
            equipment = lockedEquipment(),
            inventory = lockedFillers + strongWeapon + weakWeapon + strongBody + weakBody + talismanInv,
            stash = stashFillers + stashTalismans
        )

        val result = GameEngine.autoOptimize(state, policy(maxFusions = 4))

        assertEquals(0, result.fusions)
        assertEquals(0, result.stashOut)
        assertEquals(0, result.stashIn)
        assertEquals(0, result.stashRestored)
        assertEquals(500, state.stash.size)
        assertEquals(24, state.inventory.size)
        assertTrue(state.inventory.any { it.id == weakWeapon.id })
        assertTrue(state.inventory.any { it.id == weakBody.id })
    }

    @Test
    fun autoFusionFusesCompleteInventoryGroupBeforeHigherRarityStashGroup() {
        val invWeapons = listOf(
            item("inv_w1", "weapon", "uncommon", atk = 10),
            item("inv_w2", "weapon", "uncommon", atk = 11),
            item("inv_w3", "weapon", "uncommon", atk = 12)
        )
        // 18 objets verrouillés : 3 emplacements libres, le coffre de 4 objets
        // n'est donc pas rapatrié en bloc avant la fusion.
        val lockedFillers = (1..18).map {
            item("locked_$it", "head", "common", locked = true, hp = 1)
        }
        val stashEpics = (1..4).map { item("stash_epic_$it", "weapon", "epic", atk = 50 + it) }
        val state = GameState().copy(
            floor = 10,
            level = 20,
            day = LocalDate.now().toString(),
            gold = 0,
            shards = 0,
            equipment = lockedEquipment(),
            inventory = lockedFillers + invWeapons,
            stash = stashEpics
        )

        val result = GameEngine.autoOptimize(state, policy(maxFusions = 1))

        assertEquals(1, result.fusions)
        assertEquals(0, result.stashIn)
        assertFalse(state.inventory.any { it.id == "inv_w1" || it.id == "inv_w2" || it.id == "inv_w3" })
        assertTrue(state.inventory.any { it.slot == "weapon" && it.rarity == "rare" })
        assertEquals(4, state.stash.size)
        assertTrue(state.stash.all { it.rarity == "epic" })
    }
}
