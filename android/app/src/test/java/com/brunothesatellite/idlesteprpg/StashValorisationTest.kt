package com.brunothesatellite.idlesteprpg

import com.brunothesatellite.idlesteprpg.engine.GameEngine
import com.brunothesatellite.idlesteprpg.engine.GameState
import com.brunothesatellite.idlesteprpg.engine.Item
import com.brunothesatellite.idlesteprpg.engine.MAX_SHARDS
import com.brunothesatellite.idlesteprpg.engine.flatReward
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class StashValorisationTest {

    private fun item(
        id: String,
        slot: String = "weapon",
        rarity: String = "rare",
        level: Int = 10,
        atk: Int = 0,
        hp: Int = 0,
        value: Int = 10,
        locked: Boolean = false,
        identified: Boolean = true,
        setName: String = "",
        effect: String = "",
        fusionLevel: Int = 0
    ) = Item(
        id = id,
        name = id,
        slot = slot,
        rarity = rarity,
        icon = if (slot == "hands" && id.contains("shield")) "item/shield1.png" else "item/test.png",
        level = level,
        atk = atk,
        hp = hp,
        value = value,
        locked = locked,
        identified = identified,
        setName = setName,
        effect = effect,
        fusionLevel = fusionLevel
    )

    private fun lockedEquipment(): List<Item> = listOf(
        item("eq_weapon", "weapon", "legendary", atk = 1, locked = true),
        item("eq_head", "head", "legendary", hp = 1, locked = true),
        item("eq_body", "body", "legendary", hp = 1, locked = true),
        item("eq_hands", "hands", "legendary", hp = 1, locked = true),
        item("eq_feet", "feet", "legendary", hp = 1, locked = true),
        item("eq_talisman", "talisman", "legendary", hp = 1, locked = true)
    )

    private fun baseState(
        inventory: List<Item> = emptyList(),
        stash: List<Item> = emptyList(),
        equipment: List<Item> = lockedEquipment(),
        shards: Int = 0,
        gold: Int = 0,
        floor: Int = 10
    ) = GameState().copy(
        floor = floor,
        level = 20,
        day = LocalDate.now().toString(),
        gold = gold,
        shards = shards,
        journal = emptyList(),
        equipment = equipment,
        inventory = inventory,
        stash = stash
    )

    @Test
    fun manualFusionChainsAllTriosFromInventoryAndStashAndPreviewDoesNotMutate() {
        val talismans = (1..9).map { item("t$it", "talisman", "rare", atk = it) }
        val state = baseState(stash = talismans)
        val beforeStashIds = state.stash.map { it.id }

        val preview = GameEngine.previewManualFusion(state)

        assertEquals(4, preview.fusions)
        assertEquals(3, preview.producedByRarity["epic"])
        assertEquals(1, preview.producedByRarity["legendary"])
        assertEquals(4L * flatReward(120, state.floor), preview.valueGained)
        assertEquals(beforeStashIds, state.stash.map { it.id })
        assertEquals(0, state.journal.size)

        val result = GameEngine.fuseDuplicates(state)

        assertEquals(preview.fusions, result.fusions)
        assertEquals(preview.valueGained, result.valueGained)
        assertEquals(1, state.stash.size)
        assertEquals("legendary", state.stash.single().rarity)
        assertEquals("talisman", state.stash.single().slot)
        assertEquals(0, state.inventory.size)
        assertEquals(1, state.journal.count { it.text.startsWith("Fusion groupée · ") })
        assertFalse(state.journal.any { it.text.startsWith("Fusion · ") })
    }

    @Test
    fun manualFusionExcludesSetsLockedUnidentifiedAndLegendaryItems() {
        val items = listOf(
            item("set1", "weapon", "rare", setName = "maree"),
            item("set2", "weapon", "rare", setName = "maree"),
            item("set3", "weapon", "rare", setName = "maree"),
            item("lock1", "head", "rare", locked = true),
            item("lock2", "head", "rare", locked = true),
            item("lock3", "head", "rare", locked = true),
            item("unid1", "feet", "rare", identified = false),
            item("unid2", "feet", "rare", identified = false),
            item("unid3", "feet", "rare", identified = false),
            item("leg1", "body", "legendary", atk = 3),
            item("leg2", "body", "legendary", atk = 2),
            item("leg3", "body", "legendary", atk = 1)
        )
        val state = baseState(stash = items)

        val preview = GameEngine.previewManualFusion(state)

        assertEquals(0, preview.fusions)
        val result = GameEngine.fuseDuplicates(state)
        assertEquals(0, result.fusions)
        assertEquals(items.map { it.id }, state.stash.map { it.id })
        assertEquals(0, state.journal.size)
    }

    @Test
    fun manualFusionUsesInventoryAndStashPoolWithFullInventoryAndSingleJournalEntry() {
        val lockedFillers = (1..19).map { item("locked_$it", "head", "common", hp = 1, locked = true) }
        val strongWeapon = item("strong_weapon", "weapon", "legendary", atk = 100, hp = 100)
        val weakWeapon = item("weak_weapon", "weapon", "rare", atk = 1, hp = 1)
        val strongBody = item("strong_body", "body", "legendary", atk = 100, hp = 100)
        val weakBody = item("weak_body", "body", "rare", atk = 1, hp = 1)
        val talismanInv = item("talisman_inv", "talisman", "rare", atk = 10, hp = 10)
        val futureFeet = listOf(item("future_feet", "feet", "rare", hp = 5))
        val stashTalismans = listOf(
            item("stash_talisman_1", "talisman", "rare", atk = 12, hp = 12),
            item("stash_talisman_2", "talisman", "rare", atk = 11, hp = 11)
        )
        val state = baseState(
            inventory = lockedFillers + strongWeapon + weakWeapon + strongBody + weakBody + talismanInv,
            stash = futureFeet + stashTalismans
        )

        val result = GameEngine.fuseDuplicates(state)

        assertEquals(1, result.fusions)
        assertEquals(24, state.inventory.size)
        assertTrue(state.inventory.any { it.id == "weak_weapon" })
        assertTrue(state.inventory.any { it.id == "weak_body" })
        assertTrue(state.inventory.any { it.slot == "talisman" && it.rarity == "epic" && it.fusionLevel == 1 })
        assertTrue(state.inventory.none { it.id == talismanInv.id || it.id.startsWith("stash_talisman_") })
        assertEquals(listOf("future_feet"), state.stash.map { it.id })
        assertEquals(1, state.journal.size)
        assertTrue(state.journal.single().text.startsWith("Fusion groupée · 1 fusions · 0 légendaires · "))
    }

    @Test
    fun purgeStashProtectsSetsLockedUnidentifiedAndSellsWhenShardsMaxed() {
        val setPiece = item("set_piece", "body", "rare", value = 100, setName = "maree")
        val locked = item("locked", "head", "rare", value = 100, locked = true)
        val unidentified = item("unidentified", "feet", "rare", value = 100, identified = false)
        val normalA = item("normal_a", "weapon", "rare", value = 100)
        val normalB = item("normal_b", "weapon", "epic", value = 200)
        val state = baseState(
            stash = listOf(setPiece, locked, unidentified, normalA, normalB),
            shards = MAX_SHARDS
        )
        val ids = state.stash.map { it.id }.toSet()

        val preview = GameEngine.previewStashPurge(state, ids)
        assertEquals(5, preview.displayedCount)
        assertEquals(2, preview.eligibleCount)
        assertEquals(1, preview.protectedSetCount)
        assertEquals(1, preview.protectedLockedCount)
        assertEquals(1, preview.protectedUnidentifiedCount)
        assertEquals(2, preview.soldCount)
        assertEquals(0, preview.dismantledCount)
        assertEquals(300, preview.goldGained)
        assertEquals(MAX_SHARDS, preview.shardsBefore)
        assertEquals(MAX_SHARDS, preview.shardsAfter)
        assertEquals(0, preview.shardsGained)
        assertEquals(0, preview.remainingFusions)
        assertEquals(5, state.stash.size)

        val result = GameEngine.purgeStash(state, ids)

        assertEquals(preview, result)
        assertEquals(setOf("set_piece", "locked", "unidentified"), state.stash.map { it.id }.toSet())
        assertEquals(300, state.gold)
        assertEquals(MAX_SHARDS, state.shards)
        assertEquals(1, state.journal.count { it.text.startsWith("Coffre purgé · ") })
    }

    @Test
    fun purgeStashDismantlesOptimalSubsetForActualShardsThenMinimalGold() {
        val rareA = item("rare_a", "weapon", "rare", value = 100)
        val rareB = item("rare_b", "weapon", "rare", value = 50)
        val epicC = item("epic_c", "body", "epic", value = 1000)
        val state = baseState(stash = listOf(rareA, rareB, epicC), shards = 20)
        val ids = state.stash.map { it.id }.toSet()

        val preview = GameEngine.previewStashPurge(state, ids)

        assertEquals(2, preview.dismantledCount)
        assertEquals(mapOf("rare" to 2), preview.dismantledByRarity)
        assertEquals(1, preview.soldCount)
        assertEquals(mapOf("epic" to 1), preview.soldByRarity)
        assertEquals(1000, preview.goldGained)
        assertEquals(150, preview.dismantledGoldLost)
        assertEquals(20, preview.shardsBefore)
        assertEquals(MAX_SHARDS, preview.shardsAfter)
        assertEquals(4, preview.shardsGained)

        GameEngine.purgeStash(state, ids)
        assertEquals(emptyList<String>(), state.stash.map { it.id })
        assertEquals(1000, state.gold)
        assertEquals(MAX_SHARDS, state.shards)
    }

    @Test
    fun purgePreviewCountsEachProtectedItemOnce() {
        val lockedSet = item("locked_set", "body", "rare", value = 10, locked = true, setName = "maree")
        val unidentifiedLocked = item("unid_locked", "head", "rare", value = 10, locked = true, identified = false)
        val normal = item("normal", "weapon", "rare", value = 10)
        val state = baseState(stash = listOf(lockedSet, unidentifiedLocked, normal), shards = MAX_SHARDS)
        val ids = state.stash.map { it.id }.toSet()

        val preview = GameEngine.previewStashPurge(state, ids)

        assertEquals(3, preview.displayedCount)
        assertEquals(1, preview.eligibleCount)
        val protectedCount = preview.displayedCount - preview.eligibleCount
        assertEquals(
            protectedCount,
            preview.protectedSetCount + preview.protectedLockedCount + preview.protectedUnidentifiedCount
        )
        assertEquals(0, preview.protectedSetCount)
        assertEquals(1, preview.protectedLockedCount)
        assertEquals(1, preview.protectedUnidentifiedCount)
    }

    @Test
    fun purgeStashHandlesShardCapOvershootWithoutGivingExtraShards() {
        val cheap = item("cheap", "weapon", "rare", value = 100)
        val expensive = item("expensive", "weapon", "rare", value = 300)
        val state = baseState(stash = listOf(cheap, expensive), shards = MAX_SHARDS - 1)
        val ids = state.stash.map { it.id }.toSet()

        val preview = GameEngine.previewStashPurge(state, ids)

        assertEquals(1, preview.dismantledCount)
        assertEquals(1, preview.dismantledByRarity["rare"])
        assertEquals(1, preview.soldCount)
        assertEquals(300, preview.goldGained)
        assertEquals(100, preview.dismantledGoldLost)
        assertEquals(1, preview.shardsGained)
        assertEquals(MAX_SHARDS, preview.shardsAfter)

        GameEngine.purgeStash(state, ids)
        assertEquals(emptyList<String>(), state.stash.map { it.id })
        assertEquals(300, state.gold)
        assertEquals(MAX_SHARDS, state.shards)
    }

    @Test
    fun purgeStashRespectsDisplayedIdsAndReportsRemainingFusions() {
        val trio = listOf(
            item("w1", "weapon", "rare", value = 10),
            item("w2", "weapon", "rare", value = 20),
            item("w3", "weapon", "rare", value = 30)
        )
        val state = baseState(stash = trio, shards = MAX_SHARDS)
        val partialIds = setOf("w1", "w2")

        val partialPreview = GameEngine.previewStashPurge(state, partialIds)
        assertEquals(2, partialPreview.displayedCount)
        assertEquals(2, partialPreview.soldCount)
        assertEquals(30, partialPreview.goldGained)
        assertEquals(0, partialPreview.remainingFusions)

        val fullPreview = GameEngine.previewStashPurge(state, trio.map { it.id }.toSet())
        assertEquals(3, fullPreview.displayedCount)
        assertEquals(1, fullPreview.remainingFusions)

        GameEngine.purgeStash(state, partialIds)
        assertEquals(listOf("w3"), state.stash.map { it.id })
        assertEquals(30, state.gold)
    }

    @Test
    fun setDuplicatesFuseAndPurgeOnlyStashDuplicatesKeepingBestAcrossOwned() {
        val bestMareeTalisman = item("best_dupe", "talisman", "rare", atk = 5000, hp = 5000, value = 500, setName = "maree")
        val mareeDup1 = item("dup1", "talisman", "rare", atk = 1, value = 10, setName = "maree")
        val mareeDup2 = item("dup2", "talisman", "rare", atk = 2, value = 20, setName = "maree")
        val mareeDup3 = item("dup3", "talisman", "rare", atk = 3, value = 30, setName = "maree")
        val mareeEpicDup = item("dup_epic", "talisman", "epic", atk = 4, value = 40, setName = "maree")
        val invBestHead = item("inv_best", "head", "rare", hp = 5000, value = 500, setName = "givre")
        val stashHeadDup = item("stash_head_dup", "head", "rare", hp = 1, value = 50, setName = "givre")
        val state = baseState(
            inventory = listOf(invBestHead),
            stash = listOf(bestMareeTalisman, mareeDup1, mareeDup2, mareeDup3, mareeEpicDup, stashHeadDup),
            shards = MAX_SHARDS
        )
        val preview = GameEngine.previewSetDuplicates(state)

        assertEquals(1, preview.fusion.fusions)
        assertEquals(mapOf("epic" to 1), preview.fusion.producedByRarity)
        assertEquals(flatReward(120, state.floor).toLong(), preview.fusion.valueGained)
        assertEquals(3, preview.soldCount)
        assertEquals(mapOf("epic" to 2, "rare" to 1), preview.soldByRarity)
        assertEquals(0, preview.dismantledCount)
        assertEquals(276, preview.goldGained)
        assertEquals(6, state.stash.size)

        val result = GameEngine.cleanSetDuplicates(state)

        assertEquals(preview.fusion.fusions, result.fusion.fusions)
        assertEquals(preview.soldCount, result.soldCount)
        assertEquals(listOf("inv_best"), state.inventory.map { it.id })
        assertEquals(listOf("best_dupe"), state.stash.map { it.id })
        assertEquals(1, state.journal.count { it.text.startsWith("Doublons de sets · ") })
        assertFalse(state.journal.any { it.text.startsWith("Fusion · ") })
    }

    @Test
    fun setDuplicatesFusedPieceCompetesForBestAndCanBecomeKeptPiece() {
        val rares = (1..4).map { item("maree_w$it", "weapon", "rare", atk = it, value = 10, setName = "maree") }
        val state = baseState(stash = rares, shards = MAX_SHARDS)

        assertTrue(GameEngine.hasSetDuplicateWork(state))

        val result = GameEngine.cleanSetDuplicates(state)

        assertEquals(1, result.fusion.fusions)
        assertEquals(1, result.soldCount)
        assertEquals(1, state.stash.size)
        assertEquals(10, state.gold)
        val kept = state.stash.single()
        assertEquals("maree", kept.setName)
        assertEquals("epic", kept.rarity)
        assertEquals("weapon", kept.slot)
        assertTrue(state.inventory.isEmpty())
        assertFalse(GameEngine.hasSetDuplicateWork(state))
    }

    @Test
    fun setDuplicateWorkIsFalseWithoutDuplicateOrFusableSet() {
        val single = baseState(stash = listOf(item("only_set", "head", "rare", setName = "os")))
        assertFalse(GameEngine.hasSetDuplicateWork(single))

        val twoDifferentSlots = baseState(
            stash = listOf(
                item("os_head", "head", "rare", setName = "os"),
                item("os_feet", "feet", "rare", setName = "os")
            )
        )
        assertFalse(GameEngine.hasSetDuplicateWork(twoDifferentSlots))

        val duplicateInStash = baseState(
            stash = listOf(
                item("os_head_a", "head", "rare", hp = 10, setName = "os"),
                item("os_head_b", "head", "rare", hp = 1, setName = "os")
            )
        )
        assertTrue(GameEngine.hasSetDuplicateWork(duplicateInStash))
    }

    @Test
    fun setDuplicatesKeepBestPieceFromEquipmentAndPurgeOnlyStash() {
        val equipment = lockedEquipment().map { item ->
            if (item.slot == "head") {
                item(id = "eq_set_head", slot = "head", rarity = "rare", level = 20, hp = 5000, setName = "os", locked = false)
            } else {
                item
            }
        }
        val stashDuplicates = (1..4).map {
            item("os_dup_$it", "head", "rare", level = 20, hp = it, setName = "os")
        }
        val state = baseState(stash = stashDuplicates, equipment = equipment, shards = MAX_SHARDS)

        val result = GameEngine.cleanSetDuplicates(state)

        assertEquals(1, result.fusion.fusions)
        assertEquals(2, result.soldCount)
        assertTrue(state.equipment.any { it.id == "eq_set_head" })
        assertTrue(state.equipment.any { it.id == "eq_set_head" && it.hp == 5000 })
        assertTrue(state.stash.isEmpty())
        assertTrue(state.inventory.isEmpty())
        assertFalse(GameEngine.hasSetDuplicateWork(state))
    }

    @Test
    fun fuseItemWithStashUsesStashCopiesAndKeepsInventoryCapped() {
        val lockedFillers = (1..19).map { item("locked_$it", "head", "common", hp = 1, locked = true) }
        val strongWeapon = item("strong_weapon", "weapon", "legendary", atk = 100, hp = 100)
        val weakWeapon = item("weak_weapon", "weapon", "rare", atk = 1, hp = 1)
        val strongBody = item("strong_body", "body", "legendary", atk = 100, hp = 100)
        val weakBody = item("weak_body", "body", "rare", atk = 1, hp = 1)
        val talismanInv = item("talisman_inv", "talisman", "rare", atk = 10, hp = 10)
        val futureFeet = listOf(item("future_feet", "feet", "rare", hp = 5))
        val stashTalismans = listOf(
            item("stash_talisman_1", "talisman", "rare", atk = 12, hp = 12),
            item("stash_talisman_2", "talisman", "rare", atk = 11, hp = 11)
        )
        val state = baseState(
            inventory = lockedFillers + strongWeapon + weakWeapon + strongBody + weakBody + talismanInv,
            stash = futureFeet + stashTalismans
        )

        assertTrue(GameEngine.canFuseWithStash(state, talismanInv))
        val fused = GameEngine.fuseItemWithStash(state, talismanInv.id)

        assertTrue(fused != null)
        assertEquals("epic", fused!!.rarity)
        assertEquals("talisman", fused.slot)
        assertEquals(24, state.inventory.size)
        assertTrue(state.inventory.any { it.id == "weak_weapon" })
        assertTrue(state.inventory.any { it.id == "weak_body" })
        assertTrue(state.inventory.none { it.id == "talisman_inv" || it.id.startsWith("stash_talisman_") })
        assertEquals(listOf("future_feet"), state.stash.map { it.id })
    }

    @Test
    fun fuseItemWithStashCanTargetStashItemAndKeepsAllStashFusionInStash() {
        val stashWeapons = (1..3).map {
            item("stash_w$it", "weapon", "rare", atk = it, hp = it)
        }
        val state = baseState(stash = stashWeapons)
        val target = stashWeapons.first()

        assertTrue(GameEngine.canFuseWithStash(state, target))
        val fused = GameEngine.fuseItemWithStash(state, target.id)

        assertNotNull(fused)
        assertEquals("epic", fused!!.rarity)
        assertEquals("weapon", fused.slot)
        assertTrue(state.inventory.isEmpty())
        assertEquals(listOf("epic"), state.stash.map { it.rarity })
    }

    @Test
    fun manualFusionKeepsResultInInventoryWhenTemporarilyMovedPieceIsConsumed() {
        val lockedFillers = (1..18).map { item("locked_$it", "head", "common", hp = 1, locked = true) }
        val strongWeapon = item("strong_weapon", "weapon", "legendary", atk = 100, hp = 100)
        val epicWeapon = item("epic_inv", "weapon", "epic", atk = 10, hp = 10)
        val rareWeapon = item("rare_inv", "weapon", "rare", atk = 1, hp = 1)
        val strongBody = item("strong_body", "body", "legendary", atk = 1, hp = 100)
        val weakBody1 = item("weak_body_1", "body", "rare", hp = 1)
        val weakBody2 = item("weak_body_2", "body", "rare", hp = 2)
        val state = baseState(
            inventory = lockedFillers + strongWeapon + epicWeapon + rareWeapon + strongBody + weakBody1 + weakBody2,
            stash = listOf(
                item("stash_epic_1", "weapon", "epic", atk = 11, hp = 11),
                item("stash_epic_2", "weapon", "epic", atk = 12, hp = 12),
                item("stash_rare_1", "weapon", "rare", atk = 20, hp = 20),
                item("stash_rare_2", "weapon", "rare", atk = 21, hp = 21)
            )
        )

        val result = GameEngine.fuseDuplicates(state)

        assertEquals(2, result.fusions)
        assertEquals(24, state.inventory.size)
        assertTrue(state.inventory.any { it.slot == "weapon" && it.rarity == "epic" && it.fusionLevel == 1 })
        assertTrue(state.inventory.none { it.id == "epic_inv" || it.id == "rare_inv" })
        assertTrue(state.stash.isEmpty())
    }

    @Test
    fun fusionTrioHelpersAndPotentialCountUseInventoryPlusStashPool() {
        val inv = item("inv_w", "weapon", "rare", atk = 1)
        val stashWeapons = listOf(
            item("s1", "weapon", "rare", atk = 2),
            item("s2", "weapon", "rare", atk = 3),
            item("s3", "weapon", "rare", atk = 4)
        )
        val shieldA = item("shield_a", "hands", "rare", hp = 10)
        val gloves = item("gloves", "hands", "rare", hp = 10)
        val state = baseState(inventory = listOf(inv, shieldA), stash = stashWeapons + gloves)

        val counts = GameEngine.fusionTrioCountsWithStash(state)
        assertEquals(1, counts["inv_w"])
        assertEquals(1, counts["s1"])
        assertTrue("s1" in counts)
        assertEquals(null, counts["shield_a"])
        assertEquals(null, counts["gloves"])
        assertTrue(GameEngine.canFuseWithStash(state, inv))
        assertTrue(GameEngine.canFuseWithStash(state, stashWeapons.first()))
        assertFalse(GameEngine.canFuseWithStash(state, shieldA))
        assertEquals(1, GameEngine.potentialAutoFusionCount(state.inventory + state.stash))
    }
}
