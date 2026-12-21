package com.brunothesatellite.idlesteprpg.engine

import kotlinx.serialization.Serializable
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** Gardien du palier 481–500 figé dans l'instantané de fin. */
@Serializable
data class EndingGuardianSnapshot(
    var floor: Int = 0,
    var wins: Int = 0,
    var attempts: Int = 0
)

/** Bilan complet figé au moment de la victoire au palier 500. */
@Serializable
data class EndingSnapshot(
    var schema: Int = 1,
    var capturedAt: Long = 0L,
    var saveVersion: Int = SAVE_VERSION,
    var days: Int = 1,
    var floor: Int = Balance.Target.ENDGAME_FINAL_FLOOR,
    var level: Int = 1,
    var steps: Int = 0,
    var kills: Int = 0,
    var guardiansDefeated: Int = 0,
    var streak: Int = 0,
    var biomes: Int = 0,
    var maxHp: Int = 0,
    var atk: Int = 0,
    var vit: Double = 0.0,
    var crit: Int = 0,
    var regen: Double = 0.0,
    var ferveur: Int = 0,
    var normalWins: Int = 0,
    var normalFights: Int = 0,
    var bossWins: Int = 0,
    var bossFights: Int = 0,
    var finalBossAttempts: Int = 0,
    var finalBossWins: Int = 0,
    var firstTryWins: Int = 0,
    var firstTryTotal: Int = 0,
    var combatMs: Long = 0L,
    var combatCount: Int = 0,
    var elitesKilled: Int = 0,
    var chestsOpened: Int = 0,
    var huntsCompleted: Int = 0,
    var specialsResolved: Int = 0,
    var retreats: Int = 0,
    var goldEarned: Int = 0,
    var creaturesFound: Int = 0,
    var creaturesTotal: Int = 0,
    var codexGuardiansFound: Int = 0,
    var codexGuardiansTotal: Int = 0,
    var setsCompleted: Int = 0,
    var setsTotal: Int = 0,
    var gold: Int = 0,
    var shards: Int = 0,
    var rations: Int = 0,
    var legendaryDrops: Int = 0,
    var maxFusionLevel: Int = 0,
    var upgradesTotal: Int = 0,
    var campLevels: Int = 0,
    var equipment: List<Item> = emptyList(),
    var guardians: List<EndingGuardianSnapshot> = emptyList(),
    var achievements: Map<String, Long> = emptyMap(),
    var achievementProgress: Map<String, Int> = emptyMap(),
    var oathsCompleted: Int = 0,
    var oathsCompletedById: Map<String, Int> = emptyMap(),
    var perfectDays: Int = 0
) {
    val oathsTrackedTotal: Int get() = oathsCompletedById.values.sum()
    val oathsDetailTracked: Boolean get() = oathsCompletedById.isNotEmpty()
    val oathsPartialHistory: Boolean get() = oathsDetailTracked && oathsTrackedTotal < oathsCompleted
    val averageCombatSeconds: Double
        get() = if (combatCount > 0) combatMs / 1000.0 / combatCount else 0.0
    val speed: Double get() = vit * (1.0 + 0.004 * ferveur)
}

object EndingSnapshotBuilder {

    /**
     * Construit un bilan figé à partir de l'état courant. Utilisé à la victoire
     * (via [captureIfNeeded]) et comme repli pour l'aperçu debug.
     */
    fun build(
        state: GameState,
        today: LocalDate = LocalDate.now(),
        capturedAt: Long = System.currentTimeMillis()
    ): EndingSnapshot {
        val telemetry = state.telemetry
        val stats = statsOf(state)
        val days = runCatching {
            ChronoUnit.DAYS.between(LocalDate.parse(state.historyStart), today).toInt() + 1
        }.getOrDefault(1).coerceAtLeast(1)
        val mobs = allMobTemplates()
        val bosses = allBossTemplates()
        val derivedFirstTry = telemetry.bossAttempts
            .filter { (floor, attempts) -> attempts == 1 && (telemetry.bossWinsByFloor[floor] ?: 0) > 0 }
            .keys
        val firstTryFloors = telemetry.bossFirstTryFloors + derivedFirstTry
        val distinctFloorWins = telemetry.bossWinsByFloor.count { it.value > 0 }
        val guardians = (481..Balance.Target.ENDGAME_FINAL_FLOOR).map { floor ->
            EndingGuardianSnapshot(
                floor = floor,
                wins = telemetry.bossWinsByFloor[floor] ?: 0,
                attempts = telemetry.bossAttempts[floor] ?: 0
            )
        }
        return EndingSnapshot(
            capturedAt = capturedAt,
            saveVersion = SAVE_VERSION,
            days = days,
            floor = state.floor.coerceAtMost(Balance.Target.ENDGAME_FINAL_FLOOR),
            level = state.level,
            steps = state.totalSteps,
            kills = state.kills,
            guardiansDefeated = state.bosses,
            streak = state.streak,
            biomes = BIOMES.count { state.floor >= it.fromFloor },
            maxHp = stats.maxHp,
            atk = stats.atk,
            vit = stats.vit,
            crit = stats.crit,
            regen = stats.regen,
            ferveur = state.ferveur,
            normalWins = telemetry.normalWins,
            normalFights = telemetry.normalFights,
            bossWins = telemetry.bossWins,
            bossFights = telemetry.bossFights,
            finalBossAttempts = telemetry.bossAttempts[Balance.Target.ENDGAME_FINAL_FLOOR] ?: 0,
            finalBossWins = telemetry.bossWinsByFloor[Balance.Target.ENDGAME_FINAL_FLOOR] ?: 0,
            firstTryWins = firstTryFloors.size,
            firstTryTotal = distinctFloorWins,
            combatMs = telemetry.combatMs,
            combatCount = telemetry.combatCount,
            elitesKilled = state.elitesKilled,
            chestsOpened = state.chestsOpened,
            huntsCompleted = state.huntsCompleted,
            specialsResolved = state.specialsResolved,
            retreats = state.retreats,
            goldEarned = state.goldEarned,
            creaturesFound = mobs.count { (state.bestiary[it.id] ?: 0) > 0 },
            creaturesTotal = mobs.size,
            codexGuardiansFound = bosses.count { (state.bossKills[it.id] ?: 0) > 0 },
            codexGuardiansTotal = bosses.size,
            setsCompleted = ITEM_SETS.count { discoveredSetSlots(state, it).size >= 6 },
            setsTotal = ITEM_SETS.size,
            gold = state.gold,
            shards = state.shards,
            rations = state.rations,
            legendaryDrops = state.legendaryDrops,
            maxFusionLevel = state.maxFusionLevel,
            upgradesTotal = state.upgradesTotal,
            campLevels = state.upgrades.blade + state.upgrades.breath + state.upgrades.swift,
            equipment = state.equipment.toList(),
            guardians = guardians,
            achievements = state.achievements.filterKeys { it in Achievements.byId },
            achievementProgress = Achievements.ALL.associate { def ->
                def.id to Achievements.progress(def, state).coerceAtLeast(0)
            },
            oathsCompleted = state.oathsCompleted,
            oathsCompletedById = state.oathsCompletedById.toMap(),
            perfectDays = state.perfectDays
        )
    }

    /** Capture l'instantané une seule fois, quand la fin devient visible. */
    fun captureIfNeeded(
        state: GameState,
        today: LocalDate = LocalDate.now(),
        now: Long = System.currentTimeMillis()
    ): Boolean {
        if (!state.endingPending || state.endingSnapshot != null) return false
        state.endingSnapshot = build(state, today = today, capturedAt = now)
        return true
    }
}
