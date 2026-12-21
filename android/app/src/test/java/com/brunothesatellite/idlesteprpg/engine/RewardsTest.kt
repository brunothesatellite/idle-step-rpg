package com.brunothesatellite.idlesteprpg.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.roundToInt

class RewardsTest {

    @Test
    fun rewardScalePreservesEarlyGameAndCapsLateGame() {
        assertEquals(1.0, rewardScale(1), 1e-9)
        assertEquals(1.05, rewardScale(10), 1e-9)
        assertEquals(1.25, rewardScale(50), 1e-9)
        assertEquals(2.5, rewardScale(100), 1e-9)
        assertEquals(5.5, rewardScale(200), 1e-9)
        assertEquals(8.5, rewardScale(300), 1e-9)
        assertEquals(12.0, rewardScale(500), 1e-9)
    }

    @Test
    fun flatRewardFollowsTheScale() {
        assertEquals(120, flatReward(120, 1))
        assertEquals(300, flatReward(120, 100))
        assertEquals(1_440, flatReward(120, 500))
        assertEquals(105, flatReward(100, 10))
        assertEquals(125, flatReward(100, 54))
        assertEquals(375, flatReward(100, 54) * 3)
    }

    @Test
    fun altarXpUsesTwelvePercentOfLevelAndPreservesEarlyGame() {
        assertEquals(180, altarXp(1, 1))
        assertTrue(altarXp(50, 1) > 180)
        val floor = 189
        val level = 126
        val expected = (xpNext(level) * 0.12).roundToInt()
        assertEquals(expected, altarXp(floor, level))
        assertTrue(altarXp(floor, level) > 100_000)
        assertEquals(12, specialXpLevelPercent(altarXp(floor, level), level))
    }

    @Test
    fun statueXpUsesSixPercentOfLevelAndPreservesEarlyGame() {
        assertEquals(50, statueXp(1, 1))
        val floor = 189
        val level = 126
        val expected = (xpNext(level) * 0.06).roundToInt()
        assertEquals(expected, statueXp(floor, level))
        assertTrue(statueXp(floor, level) > 50_000)
        assertEquals(6, specialXpLevelPercent(statueXp(floor, level), level))
    }

    @Test
    fun itemPricesUseTheMobEconomyAtHighFloor() {
        val item = Item(
            id = "test_item",
            name = "Relique",
            slot = "talisman",
            rarity = "rare",
            icon = "item/misc_box.png",
            level = 500,
            value = 2_160
        )

        assertEquals(31_626, GameEngine.normalMobGold(500))
        assertEquals(15_813, GameEngine.itemMerchantPrice(item, 500))
        assertEquals(6_325, GameEngine.itemSaleValue(item, 500))
    }

    @Test
    fun sealedChestStakeUsesHalfNormalMobGoldWithMinimum() {
        assertEquals(100, GameEngine.sealedChestStake(1))
        assertEquals(100, GameEngine.sealedChestStake(20))
        assertEquals(15_813, GameEngine.sealedChestStake(500))
    }

    @Test
    fun oathXpPreservesTheLegacyFloorInEarlyGame() {
        assertEquals(120, oathXp(120, 1, 1))
        assertEquals(220, oathXp(220, 1, 1))
        assertEquals(flatReward(220, 10), oathXp(220, 10, 1))
    }

    @Test
    fun oathXpUsesSixPercentOfLevelAndMobReferenceAtHighLevel() {
        val cases = listOf(300 to 100, 300 to 150, 500 to 150)
        cases.forEach { (floor, level) ->
            val legacy = flatReward(220, floor)
            val fromLevel = (xpNext(level) * 0.06).roundToInt()
            val mobRef = mobXpReward(floor, floor, level, elite = false)
            assertEquals(maxOf(legacy, fromLevel, mobRef), oathXp(220, floor, level))
        }
        assertTrue(oathXp(120, 300, 100) > flatReward(120, 300))
        assertTrue(oathXp(120, 300, 150) > oathXp(120, 300, 100))
        assertEquals(6, specialXpLevelPercent(oathXp(120, 300, 150), 150))
    }

    @Test
    fun oathGoldUsesTheSameScaleButShardsStayFixed() {
        val walk = OathEngine.rewardFor(OathFamily.WALK, 500)
        assertEquals(1_440, walk.gold)
        assertEquals(1, walk.shards)

        val guardians = OathEngine.rewardFor(OathFamily.GUARDIANS, 500)
        assertEquals(2_640, guardians.gold)
        assertEquals(2, guardians.shards)
    }
}
