package com.brunothesatellite.idlesteprpg.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AchievementsTest {

    @Test
    fun definitionsAreComplete() {
        assertEquals(120, Achievements.ALL.size)
        assertEquals(120, Achievements.ALL.map { it.id }.distinct().size)
        assertEquals(24, Achievements.ALL.count { it.category == AchievementCategory.FLOOR })
        assertEquals(20, Achievements.ALL.count { it.category == AchievementCategory.COMBAT })
        assertEquals(22, Achievements.ALL.count { it.category == AchievementCategory.LOOT })
        assertEquals(22, Achievements.ALL.count { it.category == AchievementCategory.EXPLORE })
        assertEquals(14, Achievements.ALL.count { it.category == AchievementCategory.OATH })
        assertEquals(18, Achievements.ALL.count { it.category == AchievementCategory.SECRET })
        assertEquals(12, Achievements.ALL.count { it.capstone })
        assertEquals(6, Achievements.ALL.count { it.hidden })
        assertTrue(Achievements.ALL.all { it.id.startsWith("ach_") })
        assertEquals(438, Achievements.byId["ach_creatures_430"]?.target)
        assertEquals(201, Achievements.byId["ach_codex_guardians_195"]?.target)
        assertEquals(26, Achievements.byId["ach_secret_all_sets"]?.target)
    }

    @Test
    fun unlockedOnceAndKeepsDate() {
        val state = GameState(achievementsBackfilled = true)
        state.totalSteps = 50_000

        val first = Achievements.check(state, now = 1234L)
        assertTrue(first.contains("ach_steps_50k"))
        assertEquals(1234L, state.achievements["ach_steps_50k"])

        val second = Achievements.check(state, now = 9999L)
        assertFalse(second.contains("ach_steps_50k"))
        assertEquals(1234L, state.achievements["ach_steps_50k"])
    }

    @Test
    fun hiddenSecretUnlocksButStaysHiddenByDefinition() {
        val state = GameState(achievementsBackfilled = true)
        state.chestsOpened = 750

        assertTrue(Achievements.check(state).contains("ach_secret_chests_750"))
        assertTrue(Achievements.byId.getValue("ach_secret_chests_750").hidden)
    }

    @Test
    fun backfillUsesBeforeTrackingSentinel() {
        val state = GameState(totalSteps = 50_000, chestsOpened = 10)
        Achievements.initialize(state, backfill = true)

        assertTrue(state.achievementsBackfilled)
        assertEquals(Achievements.BEFORE_TRACKING, state.achievements["ach_steps_50k"])
        assertEquals(Achievements.BEFORE_TRACKING, state.achievements["ach_chests_10"])
        assertTrue(Achievements.check(state).isEmpty())
    }

    @Test
    fun newGameDoesNotCountStartingGear() {
        val state = GameState()
        Achievements.initialize(state, backfill = false)

        assertTrue(state.raritiesSeen.isEmpty())
        assertTrue(Achievements.check(state).isEmpty())
    }

    @Test
    fun metaUnlocksAfterAllOtherAchievements() {
        val state = GameState(achievementsBackfilled = true)
        state.achievements = Achievements.ALL
            .filter { it.id != Achievements.META_ID }
            .associate { it.id to 1L }

        val unlocked = Achievements.check(state, now = 42L)

        assertTrue(unlocked.contains(Achievements.META_ID))
        assertEquals(42L, state.achievements[Achievements.META_ID])
    }

    @Test
    fun setsCompleteNeedsEverySlot() {
        val state = GameState(achievementsBackfilled = true)
        state.setPiecesDiscovered = mapOf(
            "forge" to listOf("weapon", "head", "body", "hands", "feet", "talisman"),
            "givre" to listOf("weapon", "head")
        )

        val def = Achievements.byId.getValue("ach_sets_complete_1")
        assertEquals(1, Achievements.progress(def, state))
    }

    @Test
    fun campAndLegendaryEquipmentAreDerived() {
        val state = GameState(achievementsBackfilled = true)
        state.upgrades = Upgrades(blade = 4, breath = 3, swift = 3)
        state.equipment = defaultEquipment().map { it.copy(rarity = "legendary") }

        assertEquals(10, Achievements.progress(Achievements.byId.getValue("ach_camp_10"), state))
        assertEquals(6, Achievements.progress(Achievements.byId.getValue("ach_full_legendary"), state))
    }

    @Test
    fun backfillSeedsHuntsFromFirstSeen() {
        val state = GameState()
        state.firstSeen = mapOf(
            "mob_hunt" to FirstSeen("crypts", 1, "easy", 1, source = "hunt")
        )
        Achievements.initialize(state, backfill = true)

        assertEquals(1, state.huntsCompleted)
        assertEquals(Achievements.BEFORE_TRACKING, state.achievements["ach_hunts_1"])
    }

    @Test
    fun checkAddsJournalEntry() {
        val state = GameState(achievementsBackfilled = true)
        state.totalSteps = 50_000

        Achievements.check(state)

        assertTrue(state.journal.first().text.contains("Exploit débloqué"))
        assertEquals("good", state.journal.first().type)
    }

    @Test
    fun oathsAndPerfectDayAreCounted() {
        val state = GameState(achievementsBackfilled = true)
        state.day = "2026-11-16"
        state.oaths = OathsState(
            date = state.day,
            selected = listOf(
                OathProgress("oath_steps_3k", 0),
                OathProgress("oath_boss_1", 0),
                OathProgress("oath_chest_1", 0)
            )
        )

        GameEngine.checkOaths(state)
        assertEquals(3, state.oathsCompleted)
        assertEquals(1, state.perfectDays)

        GameEngine.checkOaths(state)
        assertEquals(3, state.oathsCompleted)
        assertEquals(1, state.perfectDays)
    }

    @Test
    fun stepRecordsFollowDebugSteps() {
        val state = GameState(achievementsBackfilled = true)
        GameEngine.debugAddSteps(state, 10_000)

        assertEquals(10_000, state.maxDailySteps)
        assertEquals(10_000, state.bestWeeklySteps)
    }

    @Test
    fun specialsAndLootFeedTheirCounters() {
        val state = GameState(achievementsBackfilled = true)
        state.special = SpecialData(
            type = "autel",
            title = "Autel",
            text = "Test",
            acceptLabel = "Offrir",
            shardCost = 2
        )
        GameEngine.resolveSpecial(state, accept = false)
        assertEquals(1, state.specialsResolved)
        assertTrue(state.specialTypesSeen.contains("autel"))

        val shield = SHIELD_LOOT.first()
        GameEngine.addLoot(state, shield)
        assertTrue(state.shieldsFound.contains(shield.id))
        assertTrue(state.raritiesSeen.contains(shield.rarity))
    }

    @Test
    fun rationRestResetsTheFloorStreak() {
        val state = GameState(achievementsBackfilled = true)
        state.hp = 1.0
        state.rations = 1
        state.floorsNoRation = 12

        assertTrue(GameEngine.rest(state))
        assertEquals(0, state.floorsNoRation)
    }

    @Test
    fun bossVictoryFlagsAreRecorded() {
        val state = GameState(achievementsBackfilled = true)
        state.floor = 1
        state.level = 10
        state.hp = 1.0
        state.equipment = emptyList()
        state.mode = "boss"
        val fight = FightData(
            enemyName = "Test guardian",
            enemyIcon = "",
            enemyLevel = 20,
            enemyHp = 0.0,
            enemyMaxHp = 100.0,
            enemyAtk = 1.0,
            enemyIntervalMs = 1000L,
            gold = 0,
            xp = 0,
            isBoss = true,
            elapsedMs = 5_000.0,
            startHp = 1.0,
            usedRation = false,
            potionsUsed = emptyList()
        )
        state.fight = fight

        GameEngine.victory(state, fight)

        assertEquals(1, state.bossWinLowHp)
        assertEquals(1, state.bossWinNoPotion)
        assertEquals(1, state.bossWinNoRation)
        assertEquals(1, state.bossWinNoConsumable)
        assertEquals(1, state.bossWinUnderlevel)
        assertTrue(state.bossWinUnder10s)
        assertTrue(state.bossWinNoWeapon)
        assertTrue(state.oneHpWin)
    }
}
