package com.brunothesatellite.idlesteprpg.engine

import org.junit.Assert.assertEquals
import org.junit.Test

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
    fun altarXpStartsAtOneHundredEightyAndScalesAfterFifty() {
        assertEquals(180, altarXp(1))
        assertEquals(180, altarXp(50))
        assertEquals(266, altarXp(54))
        assertEquals(1_260, altarXp(100))
        assertEquals(3_420, altarXp(200))
        assertEquals(9_900, altarXp(500))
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
    fun oathGoldUsesTheSameScaleButShardsStayFixed() {
        val walk = OathEngine.rewardFor(OathFamily.WALK, 500)
        assertEquals(1_440, walk.gold)
        assertEquals(1, walk.shards)

        val guardians = OathEngine.rewardFor(OathFamily.GUARDIANS, 500)
        assertEquals(2_640, guardians.gold)
        assertEquals(2, guardians.shards)
    }
}
