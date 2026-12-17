package com.brunothesatellite.idlesteprpg

import com.brunothesatellite.idlesteprpg.engine.Balance
import com.brunothesatellite.idlesteprpg.engine.GameEngine
import com.brunothesatellite.idlesteprpg.engine.GameState
import com.brunothesatellite.idlesteprpg.engine.Item
import com.brunothesatellite.idlesteprpg.engine.critPctCapFor
import com.brunothesatellite.idlesteprpg.engine.scaledLootPercentAffix
import com.brunothesatellite.idlesteprpg.engine.statsOf
import com.brunothesatellite.idlesteprpg.engine.vitPctCapFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ItemPercentAffixTest {

    @Test
    fun lootPercentAffixesStayBoundedByRarityCaps() {
        val state = GameState().copy(level = 200, floor = 200, equipment = emptyList())
        repeat(300) {
            val legendary = GameEngine.lootItem(state, 200, "legendary")
            assertTrue(legendary.vitPct in 0..critOrVitCap(legendary, crit = false))
            assertTrue(legendary.critPct in 0..critOrVitCap(legendary, crit = true))
            assertEquals(legendary.critPct, legendary.baseCritPct)
            assertEquals(legendary.vitPct, legendary.baseVitPct)
        }
        repeat(100) {
            val common = GameEngine.lootItem(state, 200, "common")
            assertTrue(common.critPct <= critPctCapFor("common"))
            assertTrue(common.vitPct <= vitPctCapFor("common"))
        }
    }

    private fun critOrVitCap(item: Item, crit: Boolean): Int =
        if (crit) critPctCapFor(item.rarity) else vitPctCapFor(item.rarity)

    @Test
    fun lootPercentAffixCurveTargetsFloorEightyWithoutZeroInflation() {
        assertEquals(0, scaledLootPercentAffix(0, "legendary", 80, crit = true))
        assertEquals(0, scaledLootPercentAffix(0, "legendary", 80, crit = false))
        for (base in 3..5) {
            val crit = scaledLootPercentAffix(base, "legendary", 80, crit = true)
            assertTrue("crit base $base = $crit", crit in 10..Balance.Target.ITEM_CRIT_PCT_CAP)
        }
        for (base in 4..7) {
            val vit = scaledLootPercentAffix(base, "legendary", 80, crit = false)
            assertTrue("vit base $base = $vit", vit in 20..Balance.Target.ITEM_VIT_PCT_CAP)
        }
        assertTrue(
            scaledLootPercentAffix(5, "rare", 80, crit = true) <= critPctCapFor("rare")
        )
    }

    @Test
    fun fusionClampsPercentAffixesToNextRarityCaps() {
        val state = GameState()
        state.inventory = (1..3).map {
            Item(
                "epic_$it", "Lame épique", "weapon", "epic", "item/mace2.png", 3,
                critPct = critPctCapFor("epic"),
                vitPct = vitPctCapFor("epic"),
                baseCritPct = critPctCapFor("epic"),
                baseVitPct = vitPctCapFor("epic")
            )
        }
        val fused = GameEngine.fuseItem(state, "epic_1")
        assertNotNull(fused)
        fused!!
        assertEquals("legendary", fused.rarity)
        assertEquals(critPctCapFor("legendary"), fused.critPct)
        assertEquals(vitPctCapFor("legendary"), fused.vitPct)
        assertEquals(fused.critPct, fused.baseCritPct)
        assertEquals(fused.vitPct, fused.baseVitPct)
    }

    @Test
    fun upgradeStopsPercentAffixesAtRarityCaps() {
        val epic = Item(
            "epic_cap", "Lame épique", "weapon", "epic", "item/mace2.png", 3,
            atk = 20,
            critPct = critPctCapFor("epic"),
            vitPct = vitPctCapFor("epic")
        )
        val next = GameEngine.upgradedItem(epic)
        assertEquals(4, next.level)
        assertEquals(critPctCapFor("epic"), next.critPct)
        assertEquals(vitPctCapFor("epic"), next.vitPct)
        assertEquals(21, next.atk)
    }

    @Test
    fun migrationClampsLegacyInflatedAffixesAndKeepsCapsReachable() {
        val state = GameState().copy(
            floor = 205,
            level = 130,
            upgrades = com.brunothesatellite.idlesteprpg.engine.Upgrades(blade = 43, breath = 46, swift = 30),
            equipment = listOf(
                Item(
                    "legacy_weapon", "Lame", "weapon", "legendary", "item/greatsword3.png", 100,
                    atk = 100, critPct = 400, vitPct = 120,
                    baseCritPct = 400, baseVitPct = 120
                ),
                Item(
                    "legacy_head", "Heaume", "head", "legendary", "item/helmet_art1.png", 100,
                    hp = 1000, critPct = 300, vitPct = 90,
                    baseCritPct = 300, baseVitPct = 90
                ),
                Item(
                    "legacy_body", "Armure", "body", "legendary", "item/gold_dragon_armour.png", 100,
                    hp = 1000, critPct = 80, vitPct = 240,
                    baseCritPct = 80, baseVitPct = 240
                ),
                Item(
                    "legacy_hands", "Pavois", "hands", "legendary", "item/large_shield3.png", 100,
                    hp = 1000, critPct = 160, vitPct = 180,
                    baseCritPct = 160, baseVitPct = 180
                ),
                Item(
                    "legacy_feet", "Bottes", "feet", "legendary", "item/boots4_green.png", 100,
                    hp = 1000, critPct = 50, vitPct = 150,
                    baseCritPct = 50, baseVitPct = 150
                ),
                Item(
                    "legacy_talisman", "Anneau", "talisman", "legendary", "item/ring-regen.png", 100,
                    critPct = 220, vitPct = 140,
                    baseCritPct = 220, baseVitPct = 140
                )
            )
        )
        GameEngine.migrate(state)
        state.equipment.forEach {
            assertTrue(it.critPct <= critPctCapFor("legendary"))
            assertTrue(it.vitPct <= Balance.Target.LEGACY_ITEM_VIT_PCT_CAP)
            assertTrue(it.baseCritPct <= critPctCapFor("legendary"))
            assertTrue(it.baseVitPct <= Balance.Target.LEGACY_ITEM_VIT_PCT_CAP)
        }
        val bySlot = state.equipment.associateBy { it.slot }
        assertEquals(0, bySlot.getValue("weapon").vitPct)
        assertEquals(0, bySlot.getValue("head").vitPct)
        assertEquals(0, bySlot.getValue("body").critPct)
        assertEquals(0, bySlot.getValue("feet").critPct)
        assertEquals(critPctCapFor("legendary"), bySlot.getValue("weapon").critPct)
        assertEquals(Balance.Target.LEGACY_ITEM_VIT_PCT_CAP, bySlot.getValue("body").vitPct)

        val s = statsOf(state)
        assertEquals(Balance.Target.CRIT_CAP.toInt(), s.crit)
        assertEquals(Balance.Target.VIT_CAP, s.vit, 1e-6)

        val snapshot = state.equipment
        GameEngine.migrate(state)
        assertEquals(snapshot, state.equipment)
    }

    @Test
    fun migrationPreservesCapsOfExistingDebugAndReleaseGear() {
        // Valeurs réelles des rapports 23/24 (0.37.12), fortement gonflées.
        val debug = GameState().copy(
            floor = 61,
            level = 81,
            upgrades = com.brunothesatellite.idlesteprpg.engine.Upgrades(blade = 28, breath = 30, swift = 18),
            equipment = listOf(
                Item("hands", "Gants de braise", "hands", "rare", "item/glove1.png", 49, atk = 40, hp = 16, vitPct = 16, critPct = 16, baseVitPct = 1, baseCritPct = 1),
                Item("feet", "Bottes de limier", "feet", "rare", "item/boots2_jackboots.png", 55, atk = 16, hp = 68, vitPct = 43, critPct = 16, baseVitPct = 28, baseCritPct = 1),
                Item("weapon", "Hache gnoll", "weapon", "legendary", "item/hand_axe1.png", 58, atk = 1309, hp = 82, vitPct = 82, critPct = 245, baseVitPct = 50, baseCritPct = 149),
                Item("head", "Masque de gnoll", "head", "legendary", "item/helmet4.png", 74, atk = 36, hp = 2790, vitPct = 36, critPct = 455, baseVitPct = 20, baseCritPct = 279),
                Item("body", "Cotte de glace", "body", "legendary", "item/ice_dragon_armour.png", 82, atk = 79, hp = 5904, vitPct = 261, critPct = 79, baseVitPct = 147, baseCritPct = 41),
                Item("talisman", "Amulette de garde", "talisman", "legendary", "item/i-warding.png", 48, atk = 85, hp = 591, vitPct = 30, critPct = 30, baseVitPct = 10, baseCritPct = 10)
            )
        )
        val release = debug.copy(
            floor = 205,
            level = 130,
            upgrades = com.brunothesatellite.idlesteprpg.engine.Upgrades(blade = 43, breath = 46, swift = 30),
            equipment = listOf(
                Item("feet", "Bottes de mousse", "feet", "epic", "item/boots4_green.png", 48, atk = 15, hp = 45, vitPct = 99, critPct = 15, baseVitPct = 63, baseCritPct = 3),
                Item("head", "Heaume d'art", "head", "legendary", "item/helmet_art1.png", 121, atk = 43, hp = 4542, vitPct = 43, critPct = 817, baseVitPct = 23, baseCritPct = 457),
                Item("hands", "Pavois d'acier", "hands", "legendary", "item/large_shield3.png", 198, atk = 45, hp = 4443, vitPct = 84, critPct = 223, baseVitPct = 46, baseCritPct = 128),
                Item("talisman", "Lanterne des âmes", "talisman", "legendary", "item/misc_lantern.png", 186, atk = 1440, hp = 1688, vitPct = 56, critPct = 376, baseVitPct = 56, baseCritPct = 376),
                Item("body", "Harnois du trône", "body", "legendary", "item/gold_dragon_armour.png", 196, atk = 374, hp = 15614, vitPct = 311, critPct = 58, baseVitPct = 311, baseCritPct = 58),
                Item("weapon", "Lame du trône", "weapon", "legendary", "item/greatsword3.png", 203, atk = 9443, hp = 110, vitPct = 110, critPct = 1415, baseVitPct = 110, baseCritPct = 1415)
            )
        )
        GameEngine.migrate(debug)
        GameEngine.migrate(release)
        assertEquals(Balance.Target.CRIT_CAP.toInt(), statsOf(debug).crit)
        assertEquals(Balance.Target.VIT_CAP, statsOf(debug).vit, 1e-6)
        val debugOverflow = com.brunothesatellite.idlesteprpg.engine.statCapsOverflow(debug)
        assertTrue((debugOverflow["crit"] ?: 0.0) <= 5.0)
        assertTrue((debugOverflow["vit"] ?: 0.0) <= 0.25)
        assertEquals(Balance.Target.CRIT_CAP.toInt(), statsOf(release).crit)
        assertEquals(Balance.Target.VIT_CAP, statsOf(release).vit, 1e-6)
    }

    @Test
    fun migrationClampsSpuriousLegacyAffixesWithoutChangingSlots() {
        val state = GameState().copy(
            equipment = listOf(
                Item(
                    "gloves", "Gants de braise", "hands", "rare", "item/glove1.png", 50,
                    vitPct = 16, critPct = 16, baseVitPct = 1, baseCritPct = 1
                )
            )
        )
        GameEngine.migrate(state)
        val gloves = state.equipment.single()
        assertEquals(0, gloves.vitPct)
        assertEquals(0, gloves.critPct)
        assertEquals(0, gloves.baseVitPct)
        assertEquals(0, gloves.baseCritPct)
    }
}
