package com.brunothesatellite.idlesteprpg.engine

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class OathEngineTest {

    private fun stateAt(floor: Int = 10): GameState = GameState(floor = floor)

    @Test
    fun poolHas24DefinitionsAcross8Families() {
        assertEquals(24, OathEngine.ALL.size)
        assertEquals(24, OathEngine.ALL.map { it.id }.toSet().size)
        assertEquals(8, OathEngine.ALL.map { it.family }.toSet().size)
        OathEngine.ALL.groupBy { it.family }.forEach { (_, defs) ->
            assertEquals(3, defs.size)
        }
    }

    @Test
    fun drawIsDeterministicAndUsesDistinctFamilies() {
        val state = stateAt()
        val date = LocalDate.of(2026, 12, 3)

        val first = OathEngine.draw(state, date)
        val second = OathEngine.draw(state, date)

        assertEquals(first.map { it.id }, second.map { it.id })
        assertEquals(3, first.size)
        assertEquals(3, first.map { OathEngine.def(it.id)!!.family }.toSet().size)
        assertTrue(
            first.any {
                val family = OathEngine.def(it.id)!!.family
                family == OathFamily.WALK || family == OathFamily.CHESTS
            }
        )
    }

    @Test
    fun drawAvoidsThePreviousExactTrio() {
        val state = stateAt()
        var previous = emptyList<String>()
        var date = LocalDate.of(2026, 12, 1)

        repeat(20) {
            state.oaths = OathsState(selected = previous.map { OathProgress(it) })
            val trio = OathEngine.draw(state, date)
            assertNotEquals(previous.sorted(), trio.map { it.id }.sorted())
            previous = trio.map { it.id }
            date = date.plusDays(1)
        }
    }

    @Test
    fun targetsScaleByFloorBand() {
        val steps = OathEngine.def("oath_steps_3k")!!
        assertEquals(3_000, OathEngine.scaledTarget(steps, 1))
        assertEquals(3_300, OathEngine.scaledTarget(steps, 50))
        assertEquals(3_600, OathEngine.scaledTarget(steps, 200))
        assertEquals(3_750, OathEngine.scaledTarget(steps, 500))

        val earned = OathEngine.def("oath_gold_500")!!
        assertEquals(500, OathEngine.scaledTarget(earned, 1))
        assertEquals(750, OathEngine.scaledTarget(earned, 50))
        assertEquals(1_000, OathEngine.scaledTarget(earned, 200))
        assertEquals(1_250, OathEngine.scaledTarget(earned, 500))

        val spent = OathEngine.def("oath_gold_spend_300")!!
        assertEquals(300, OathEngine.scaledTarget(spent, 1))
        assertEquals(750, OathEngine.scaledTarget(spent, 500))
    }

    @Test
    fun progressReadsTheDailyCounters() {
        val state = GameState(
            stepsToday = 11,
            floorsGainedToday = 12,
            bossesToday = 13,
            huntsToday = 14,
            elitesToday = 15,
            chestsToday = 16,
            fusionsToday = 17,
            upgradesToday = 18,
            restsToday = 19,
            goldEarnedToday = 20,
            goldSpentToday = 21,
            specialsToday = 22,
            creaturesDiscoveredToday = 23,
            setPiecesFoundToday = 24
        )

        assertEquals(11, OathEngine.progress(OathEngine.def("oath_steps_3k")!!, state))
        assertEquals(12, OathEngine.progress(OathEngine.def("oath_floor_1")!!, state))
        assertEquals(13, OathEngine.progress(OathEngine.def("oath_boss_1")!!, state))
        assertEquals(14, OathEngine.progress(OathEngine.def("oath_hunt_1")!!, state))
        assertEquals(15, OathEngine.progress(OathEngine.def("oath_elite_3")!!, state))
        assertEquals(16, OathEngine.progress(OathEngine.def("oath_chest_1")!!, state))
        assertEquals(17, OathEngine.progress(OathEngine.def("oath_fusion_1")!!, state))
        assertEquals(18, OathEngine.progress(OathEngine.def("oath_upgrade_1")!!, state))
        assertEquals(19, OathEngine.progress(OathEngine.def("oath_rest_1")!!, state))
        assertEquals(20, OathEngine.progress(OathEngine.def("oath_gold_500")!!, state))
        assertEquals(21, OathEngine.progress(OathEngine.def("oath_gold_spend_300")!!, state))
        assertEquals(22, OathEngine.progress(OathEngine.def("oath_special_1")!!, state))
        assertEquals(23, OathEngine.progress(OathEngine.def("oath_creature_1")!!, state))
        assertEquals(24, OathEngine.progress(OathEngine.def("oath_set_1")!!, state))
    }

    @Test
    fun ensureKeepsTheTrioAndRenewsItTheNextDay() {
        val state = stateAt()
        val dayOne = LocalDate.of(2026, 12, 3)
        val dayTwo = dayOne.plusDays(1)

        OathEngine.ensure(state, dayOne)
        val trio = state.oaths.selected.map { it.id }
        assertEquals(dayOne.toString(), state.oaths.date)

        OathEngine.ensure(state, dayOne)
        assertEquals(trio, state.oaths.selected.map { it.id })

        OathEngine.ensure(state, dayTwo)
        assertEquals(dayTwo.toString(), state.oaths.date)
        assertEquals(3, state.oaths.selected.size)
        assertTrue(state.oaths.selected.none { it.claimed })
        assertEquals(trio, state.oaths.previousIds)
    }

    @Test
    fun legacyClaimsSurviveTheMigration() {
        val state = GameState(day = "2026-11-16", stepsToday = 2_400)
        state.oaths = OathsState(
            stepsClaimed = true,
            stepsTarget = 2_500
        )

        OathEngine.ensure(state, LocalDate.of(2026, 11, 16))

        assertEquals(3, state.oaths.selected.size)
        val steps = state.oaths.selected.first { it.id == "oath_steps_3k" }
        assertEquals(2_500, steps.target)
        assertTrue(steps.claimed)
    }

    @Test
    fun specialOathGuaranteesAnEncounter() {
        val state = stateAt()
        val date = (0..365)
            .map { LocalDate.of(2026, 1, 1).plusDays(it.toLong()) }
            .first { day ->
                OathEngine.draw(state, day).any { it.id == "oath_special_1" }
            }

        state.oaths = OathsState()
        OathEngine.ensure(state, date)

        assertTrue(state.oaths.specialGuaranteed)
    }

    @Test
    fun distanceOathIsNotOfferedAtTheFloorCap() {
        val state = stateAt(floor = 498)
        val floorThree = OathEngine.def("oath_floor_3")!!
        assertFalse(OathEngine.isEligible(state, floorThree, 3))

        val floorTwo = OathEngine.def("oath_floor_2")!!
        assertTrue(OathEngine.isEligible(state, floorTwo, 2))
    }

    @Test
    fun legacySaveJsonDecodesAndKeepsTodayClaims() {
        val text = """{"version":12,"day":"2026-11-16","stepsToday":2400,"oaths":{"stepsClaimed":true,"stepsTarget":2500}}"""
        val state = Json { ignoreUnknownKeys = true; encodeDefaults = true }
            .decodeFromString<GameState>(text)

        assertEquals(12, state.version)
        assertEquals(2_500, state.oaths.stepsTarget)
        assertEquals("", state.oaths.date)
        assertTrue(state.oaths.selected.isEmpty())

        GameEngine.migrate(state)
        OathEngine.ensure(state, LocalDate.of(2026, 11, 16))

        assertEquals("2026-11-16", state.oaths.date)
        val steps = state.oaths.selected.first { it.id == "oath_steps_3k" }
        assertEquals(2_500, steps.target)
        assertTrue(steps.claimed)
    }

    @Test
    fun sixtyDaySimulationKeepsEveryDayPlayable() {
        val state = GameState(floor = 10)
        var date = LocalDate.of(2026, 1, 1)
        var previous = emptyList<String>()
        val families = mutableMapOf<OathFamily, Int>()
        val ids = mutableMapOf<String, Int>()

        repeat(60) { day ->
            state.floor = when {
                day >= 40 -> 440
                day >= 20 -> 250
                else -> 10
            }
            OathEngine.ensure(state, date)
            val selected = state.oaths.selected
            val defs = selected.map { OathEngine.def(it.id)!! }

            assertEquals(3, selected.size)
            assertEquals(3, defs.map { it.family }.toSet().size)
            assertTrue(defs.any { it.family == OathFamily.WALK || it.family == OathFamily.CHESTS })
            if (previous.isNotEmpty()) {
                assertNotEquals(previous.sorted(), selected.map { it.id }.sorted())
            }
            selected.forEach { progress ->
                val def = OathEngine.def(progress.id)!!
                assertTrue(progress.target > 0)
                assertEquals(OathEngine.scaledTarget(def, state.floor), progress.target)
                assertTrue(OathEngine.isEligible(state, def, progress.target))
            }
            defs.forEach { families[it.family] = (families[it.family] ?: 0) + 1 }
            selected.forEach { ids[it.id] = (ids[it.id] ?: 0) + 1 }
            previous = selected.map { it.id }
            date = date.plusDays(1)
        }

        assertEquals(OathFamily.entries.toSet(), families.keys)
        assertTrue(ids.size >= 12)
    }

    @Test
    fun rewardsFollowTheFamilyTable() {
        assertEquals(OathReward(120, 1, xp = 120), OathEngine.rewardFor(OathFamily.WALK))
        assertEquals(OathReward(220, 2, xp = 220), OathEngine.rewardFor(OathFamily.GUARDIANS))
        assertEquals(0.25, OathEngine.rewardFor(OathFamily.CHESTS).itemChance, 0.0001)
    }

    @Test
    fun rewardForComputesXpFromPlayerLevelWithoutChangingGoldOrShards() {
        val floor = 300
        val reward = OathEngine.rewardFor(OathFamily.GUARDIANS, floor, 150)
        assertEquals(1_870, reward.gold)
        assertEquals(2, reward.shards)
        assertEquals(oathXp(220, floor, 150), reward.xp)
        assertTrue(reward.xp > 1_870)

        val higher = OathEngine.rewardFor(OathFamily.GUARDIANS, floor, 160)
        assertTrue(higher.xp > reward.xp)
        assertEquals(reward.gold, higher.gold)
        assertEquals(reward.shards, higher.shards)
    }

    @Test
    fun checkOathsCreditsRewardXpAndKeepsGoldShardsAndCounters() {
        val state = GameState(
            day = "2026-11-16",
            floor = 300,
            level = 100,
            stepsToday = 3_000,
            gold = 10,
            shards = 5
        )
        state.oaths = OathsState(
            date = "2026-11-16",
            selected = listOf(OathProgress("oath_steps_3k", 3_000, 3_000, false))
        )
        val reward = OathEngine.rewardFor(OathFamily.WALK, state.floor, state.level)

        GameEngine.checkOaths(state)

        assertEquals(reward.xp, state.xp)
        assertEquals(100, state.level)
        assertEquals(10 + reward.gold, state.gold)
        assertEquals(reward.gold, state.goldEarned)
        assertEquals(reward.gold, state.goldEarnedToday)
        assertEquals(5 + reward.shards, state.shards)
        assertEquals(1, state.oathsCompleted)
        assertEquals(1, state.oathsCompletedById["oath_steps_3k"])
        assertTrue(state.oaths.selected.single().claimed)
    }
}
