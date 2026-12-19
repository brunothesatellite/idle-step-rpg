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

class LockedEquipmentTest {

    private fun weapon(
        id: String,
        atk: Int,
        locked: Boolean = false,
        level: Int = 10
    ) = Item(
        id = id,
        name = "Arme $id",
        slot = "weapon",
        rarity = "legendary",
        icon = "item/long_sword3.png",
        level = level,
        atk = atk,
        value = 100,
        locked = locked
    )

    private fun head(
        id: String,
        hp: Int,
        locked: Boolean = false
    ) = Item(
        id = id,
        name = "Heaume $id",
        slot = "head",
        rarity = "rare",
        icon = "item/helmet3.png",
        level = 10,
        hp = hp,
        value = 100,
        locked = locked
    )

    @Test
    fun equipWouldReplaceLockedDetectsProtectedSlot() {
        val locked = weapon("locked", atk = 10, locked = true)
        val candidate = weapon("candidate", atk = 999)
        val state = GameState().copy(
            equipment = listOf(locked),
            inventory = listOf(candidate)
        )
        assertTrue(GameEngine.equipWouldReplaceLocked(state, candidate))
        assertFalse(GameEngine.equipWouldReplaceLocked(state, locked))
        assertFalse(GameEngine.equipWouldReplaceLocked(state, head("head", hp = 20)))

        val unlockedState = state.copy(
            equipment = listOf(locked.copy(locked = false))
        )
        assertFalse(GameEngine.equipWouldReplaceLocked(unlockedState, candidate))
    }

    @Test
    fun equipBestKeepsLockedEquippedItemButOptimizesOtherSlots() {
        val lockedWeapon = weapon("locked_weapon", atk = 10, locked = true)
        val weakHead = head("weak_head", hp = 10)
        val strongWeapon = weapon("strong_weapon", atk = 999)
        val strongHead = head("strong_head", hp = 900)
        val state = GameState().copy(
            equipment = listOf(lockedWeapon, weakHead),
            inventory = listOf(strongWeapon, strongHead)
        )

        val swaps = GameEngine.equipBest(state)

        assertEquals(1, swaps)
        assertEquals("locked_weapon", state.equipment.first { it.slot == "weapon" }.id)
        assertTrue(state.equipment.first { it.slot == "weapon" }.locked)
        assertEquals("strong_head", state.equipment.first { it.slot == "head" }.id)
        assertTrue(state.inventory.any { it.id == "strong_weapon" })
    }

    @Test
    fun autoOptimizeNeverReplacesLockedEquippedItem() {
        val lockedWeapon = weapon("locked_weapon", atk = 10, locked = true)
        val strongWeapon = weapon("strong_weapon", atk = 999)
        val state = GameState().copy(
            floor = 10,
            level = 20,
            day = LocalDate.now().toString(),
            equipment = listOf(lockedWeapon),
            inventory = listOf(strongWeapon)
        )

        val result = GameEngine.autoOptimize(
            state,
            AutoOptimizePolicy(
                openChests = false,
                autoHeal = false,
                reserveShards = 0,
                reserveGold = 0,
                maxFusions = 0,
                maxUpgrades = 0,
                maxCampBuys = 0
            )
        )

        assertEquals(0, result.equips)
        assertEquals("locked_weapon", state.equipment.first { it.slot == "weapon" }.id)
        assertTrue(state.inventory.any { it.id == "strong_weapon" })
    }

    @Test
    fun manualEquipCanReplaceLockedItemAndKeepsOldItemLockedInInventory() {
        val lockedWeapon = weapon("locked_weapon", atk = 10, locked = true)
        val strongWeapon = weapon("strong_weapon", atk = 999)
        val state = GameState().copy(
            equipment = listOf(lockedWeapon),
            inventory = listOf(strongWeapon)
        )

        assertTrue(GameEngine.equipItem(state, "strong_weapon"))

        assertEquals("strong_weapon", state.equipment.first { it.slot == "weapon" }.id)
        val old = state.inventory.single { it.id == "locked_weapon" }
        assertTrue(old.locked)
    }
}
