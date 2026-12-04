package com.brunothesatellite.idlesteprpg

import com.brunothesatellite.idlesteprpg.engine.AchievementCategory
import com.brunothesatellite.idlesteprpg.engine.Achievements
import com.brunothesatellite.idlesteprpg.engine.BalanceTelemetry
import com.brunothesatellite.idlesteprpg.engine.GameState
import com.brunothesatellite.idlesteprpg.ui.achievementCategoryRowsHtml
import com.brunothesatellite.idlesteprpg.ui.achievementTableRowsHtml
import com.brunothesatellite.idlesteprpg.ui.capstoneTableRowsHtml
import com.brunothesatellite.idlesteprpg.ui.endingPreviewState
import com.brunothesatellite.idlesteprpg.ui.endingSummary
import com.brunothesatellite.idlesteprpg.ui.escapeHtml
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class EndingTest {

    @Test
    fun summaryCountsFinalSave() {
        val state = GameState(
            floor = 501,
            level = 100,
            totalSteps = 1_284_000,
            kills = 3_482,
            bosses = 124,
            historyStart = "2026-11-01",
            streak = 11,
            telemetry = BalanceTelemetry(
                normalFights = 3_412,
                normalWins = 3_356,
                bossFights = 151,
                bossWins = 124,
                combatCount = 3_563,
                combatMs = 136_819_200L,
                bossAttempts = mapOf(500 to 3),
                bossWinsByFloor = mapOf(500 to 1)
            )
        )

        val summary = endingSummary(state, LocalDate.of(2026, 11, 24))

        assertEquals(500, summary.floors)
        assertEquals(48, summary.biomes)
        assertEquals(24, summary.days)
        assertEquals(1_284_000, summary.steps)
        assertEquals(3_412, summary.normalFights)
        assertEquals(3_356, summary.normalWins)
        assertEquals(3, summary.finalBossAttempts)
        assertEquals(1, summary.finalBossWins)
        assertEquals(38.4, summary.averageCombatSeconds, 0.01)
        assertTrue(summary.creaturesTotal > summary.creaturesFound)
        assertTrue(summary.guardiansTotal >= 20)
    }

    @Test
    fun emptySaveHasSafeDefaults() {
        val summary = endingSummary(GameState(historyStart = ""), LocalDate.of(2026, 11, 24))

        assertEquals(1, summary.floors)
        assertEquals(1, summary.days)
        assertEquals(0.0, summary.averageCombatSeconds, 0.0)
        assertEquals(0, summary.setsCompleted)
    }

    @Test
    fun summaryCountsAchievementsAndCategories() {
        val state = GameState(
            achievements = mapOf(
                "ach_floor_10" to 0L,
                "ach_floor_500" to 123L
            )
        )

        val summary = endingSummary(state, LocalDate.of(2026, 11, 24))

        assertEquals(2, summary.achievementsUnlocked)
        assertEquals(120, summary.achievementsTotal)
        assertEquals(1, summary.capstonesUnlocked)
        assertEquals(12, summary.capstonesTotal)
        assertEquals(120, summary.achievementCategories.sumOf { it.total })
        assertEquals(2, summary.achievementCategories.sumOf { it.unlocked })
        assertEquals(
            2,
            summary.achievementCategories.first { it.category == AchievementCategory.FLOOR }.unlocked
        )
    }

    @Test
    fun emptySaveHasNoAchievement() {
        val summary = endingSummary(GameState(historyStart = ""), LocalDate.of(2026, 11, 24))
        val rows = achievementTableRowsHtml(GameState(), "fr", "Verrouillé")

        assertEquals(0, summary.achievementsUnlocked)
        assertEquals(120, summary.achievementsTotal)
        assertEquals(0, summary.capstonesUnlocked)
        assertEquals(120, rows.split("<tr").size - 1)
        assertTrue(rows.contains("Verrouillé"))
        assertTrue(rows.contains("???"))
    }

    @Test
    fun achievementRowsShowDatesBackfillCriterionAndSecrets() {
        val state = GameState(
            achievements = mapOf(
                "ach_floor_10" to 0L,
                "ach_floor_500" to 123L
            )
        )
        val rows = achievementTableRowsHtml(state, "fr", "Verrouillé")
        val capstones = capstoneTableRowsHtml(state, "fr", "Verrouillé")
        val categories = achievementCategoryRowsHtml(state, "fr")

        assertTrue(rows.contains("Palier 10"))
        assertTrue(rows.contains("Acquis avant le suivi"))
        assertTrue(rows.contains("Palier 500"))
        assertTrue(rows.contains("Verrouillé"))
        assertTrue(rows.contains("???"))
        assertFalse(rows.contains("Maître des ensembles"))
        assertTrue(capstones.contains("Palier 500"))
        assertTrue(capstones.contains("Verrouillé"))
        assertTrue(capstones.contains("???"))
        assertFalse(capstones.contains("Maître des ensembles"))
        assertTrue(categories.contains("Marche"))
        assertTrue(categories.contains("2 /"))
    }

    @Test
    fun allAchievementsUnlockedRevealSecretsAndCapstones() {
        val state = GameState(achievements = Achievements.ALL.associate { it.id to 0L })
        val summary = endingSummary(state, LocalDate.of(2026, 11, 24))
        val rows = achievementTableRowsHtml(state, "en", "Locked")

        assertEquals(120, summary.achievementsUnlocked)
        assertEquals(12, summary.capstonesUnlocked)
        assertFalse(rows.contains("???"))
        assertTrue(rows.contains(Achievements.ALL.first { it.id == "ach_secret_all_sets" }.titleEn))
    }

    @Test
    fun htmlEscapingCoversSpecialCharacters() {
        assertEquals(
            "A &amp; B &lt; C &gt; &quot;D&quot;",
            escapeHtml("A & B < C > \"D\"")
        )
    }

    @Test
    fun previewFillsFinalCountersWithoutTouchingTheSave() {
        val state = GameState(level = 1, floor = 1)
        val preview = endingPreviewState(state)

        assertEquals(501, preview.floor)
        assertEquals(200, preview.level)
        assertEquals(20, preview.telemetry.bossAttempts.size)
        assertEquals(3, preview.telemetry.bossAttempts[500])
        assertEquals(1, preview.telemetry.bossWinsByFloor[500])
        assertEquals(1, state.floor)
        assertEquals(1, state.level)
    }

    @Test
    fun endingPreviewTargetsFloor500() {
        val preview = endingPreviewState(GameState())
        assertEquals(501, preview.floor)
        assertTrue(preview.telemetry.bossAttempts.containsKey(500))
        assertEquals(1, preview.telemetry.bossWinsByFloor[500])
    }

}
