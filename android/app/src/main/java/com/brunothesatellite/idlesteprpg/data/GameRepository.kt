package com.brunothesatellite.idlesteprpg.data

import android.content.Context
import com.brunothesatellite.idlesteprpg.engine.GameEngine
import com.brunothesatellite.idlesteprpg.engine.GameState
import com.brunothesatellite.idlesteprpg.engine.Achievements
import com.brunothesatellite.idlesteprpg.engine.AutoOptimizePolicy
import com.brunothesatellite.idlesteprpg.engine.Balance
import com.brunothesatellite.idlesteprpg.engine.BalanceReport
import com.brunothesatellite.idlesteprpg.engine.FightSample
import com.brunothesatellite.idlesteprpg.engine.OfflineReport
import com.brunothesatellite.idlesteprpg.engine.OfflineSim
import com.brunothesatellite.idlesteprpg.engine.ReportStats
import com.brunothesatellite.idlesteprpg.engine.EndingSnapshotBuilder
import com.brunothesatellite.idlesteprpg.engine.SAVE_VERSION
import com.brunothesatellite.idlesteprpg.engine.STEPS_PER_METER
import com.brunothesatellite.idlesteprpg.engine.TELEMETRY_SCHEMA
import com.brunothesatellite.idlesteprpg.engine.deepCopy
import com.brunothesatellite.idlesteprpg.engine.isCombatBuffConsumable
import com.brunothesatellite.idlesteprpg.engine.isHealingConsumable
import com.brunothesatellite.idlesteprpg.engine.statCapsOverflow
import com.brunothesatellite.idlesteprpg.engine.statsOf
import com.brunothesatellite.idlesteprpg.notify.GameNotifications
import com.brunothesatellite.idlesteprpg.widget.MarcheWidgetProvider
import com.brunothesatellite.idlesteprpg.widget.WidgetHero
import com.brunothesatellite.idlesteprpg.ui.USE_LEGACY_PAPER_DOLL
import com.brunothesatellite.idlesteprpg.ui.heroLookLayers
import com.brunothesatellite.idlesteprpg.ui.heroLookLayersNew
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.time.LocalDate
import kotlin.math.roundToInt

private fun sampleConsumables(fight: FightSample): Int =
    if (fight.consumableTotal > 0) {
        fight.consumableTotal
    } else if (fight.potions.isNotEmpty()) {
        fight.potions.size
    } else if (fight.healPotion > 0) {
        1
    } else {
        0
    }

private fun mergeCounts(target: MutableMap<String, Int>, source: Map<String, Int>) {
    source.forEach { (key, value) ->
        target[key] = (target[key] ?: 0) + value
    }
}

data class SaveSummary(
    val level: Int,
    val floor: Int,
    val gold: Int,
    val day: String,
    val items: Int,
    val version: Int
)

class GameRepository(
    private val context: Context,
    private val settings: SettingsStore = SettingsStore(context)
) {

    private val file = File(context.filesDir, "game_state.json")
    private var lastAutoOptimizeAt = 0L
    private val backup = File(context.filesDir, "game_state.bak.json")
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = false
    }
    private val mutex = Mutex()
    private var lastBackupAt = 0L
    private var lastWidgetAt = 0L
    private val _state = MutableStateFlow(load())
    val state: StateFlow<GameState> = _state.asStateFlow()
    private val _achievements = MutableSharedFlow<List<String>>(extraBufferCapacity = 8)
    val achievements: SharedFlow<List<String>> = _achievements.asSharedFlow()

    private fun load(): GameState {
        val loaded = runCatching {
            if (!file.exists()) return@runCatching GameState()
            val text = file.readText()
            val parsed = json.decodeFromString<GameState>(text)
            // Conserve une copie brute avant toute migration : le .bak tournant
            // est écrasé au bout de 10 min, pas cette copie.
            if (parsed.version < SAVE_VERSION) {
                runCatching {
                    val pre = File(context.filesDir, "game_state.pre_migration_v${parsed.version}.json")
                    if (!pre.exists()) pre.writeText(text)
                }
            }
            parsed
        }.getOrElse {
            runCatching {
                if (file.exists()) file.copyTo(File(context.filesDir, "game_state.corrupt.json"), overwrite = true)
            }
            runCatching {
                if (backup.exists()) json.decodeFromString<GameState>(backup.readText()) else null
            }.getOrNull() ?: GameState()
        }
        if (loaded.equipment.isEmpty()) {
            val defaults = GameState()
            loaded.equipment = defaults.equipment
            loaded.inventory = if (loaded.inventory.isEmpty()) defaults.inventory else loaded.inventory
        }
        GameEngine.migrate(loaded)
        val existing = loaded.totalSteps > 0 || loaded.kills > 0 ||
            loaded.bosses > 0 || loaded.day.isNotBlank()
        GameEngine.ensureDay(loaded)
        Achievements.initialize(loaded, backfill = existing)
        EndingSnapshotBuilder.captureIfNeeded(loaded)
        applyAutomation(loaded, force = true)
        if (loaded.lastActiveAt <= 0L) loaded.lastActiveAt = System.currentTimeMillis()
        return loaded
    }

    suspend fun tick(dtMs: Double) {
        lateinit var before: GameState
        lateinit var after: GameState
        var warnings: List<String> = emptyList()
        var unlocked: List<String> = emptyList()
        mutex.withLock {
            before = _state.value
            val s = before.deepCopy()
            GameEngine.tick(s, dtMs)
            applyAutomation(s)
            unlocked = Achievements.check(s)
            EndingSnapshotBuilder.captureIfNeeded(s)
            warnings = GameEngine.chestWarnings(s)
            _state.value = s
            after = s
            val victoryQueued = s.guardianVictoryQueue.size > before.guardianVictoryQueue.size
            if (warnings.isNotEmpty() || victoryQueued) saveLocked(s)
        }
        if (unlocked.isNotEmpty()) _achievements.tryEmit(unlocked)
        GameNotifications.diff(context, before, after)
        warnings.forEach { GameNotifications.chestWarning(context, it) }
    }

    suspend fun mutate(automation: Boolean = true, block: (GameState) -> Unit) {
        lateinit var before: GameState
        lateinit var after: GameState
        var unlocked: List<String> = emptyList()
        mutex.withLock {
            before = _state.value
            val s = before.deepCopy()
            block(s)
            if (automation) applyAutomation(s)
            unlocked = Achievements.check(s)
            EndingSnapshotBuilder.captureIfNeeded(s)
            _state.value = s
            after = s
        }
        if (unlocked.isNotEmpty()) _achievements.tryEmit(unlocked)
        GameNotifications.diff(context, before, after)
        // Un changement d'équipement doit être sauvegardé immédiatement, même
        // si le sprite ne change pas (deux objets visuellement identiques,
        // amélioration d'une pièce équipée, etc.). Le widget, lui, n'est
        // redessiné que si le rendu visuel change.
        val visualChanged = WidgetHero.signature(before) != WidgetHero.signature(after)
        val equipmentChanged =
            WidgetHero.equipmentFingerprint(before) != WidgetHero.equipmentFingerprint(after)
        if (visualChanged || equipmentChanged) {
            withContext(Dispatchers.IO) {
                saveLocked(after)
                syncWidgetLocked(after)
            }
        }
    }

    suspend fun markActive() {
        mutate { it.lastActiveAt = System.currentTimeMillis() }
        save()
    }

    /**
     * Met à jour l'horodatage d'activité sans publier d'état ni écrire sur disque :
     * appelé périodiquement tant que l'application est à l'écran.
     */
    suspend fun touchActive() {
        mutex.withLock {
            _state.value.lastActiveAt = System.currentTimeMillis()
        }
    }

    suspend fun simulateAbsence(elapsedMs: Long): OfflineReport? = withContext(Dispatchers.IO) {
        lateinit var before: GameState
        var report: OfflineReport? = null
        lateinit var after: GameState
        mutex.withLock {
            before = _state.value
            val s = before.deepCopy()
            val existing = s.offlineReport?.takeIf { it.acknowledgedAt == 0L }
            val sim = GameEngine.simulateAbsence(s, elapsedMs, policy = settings.offlinePolicy)
            s.lastActiveAt = System.currentTimeMillis()
            // Rapport systématique dès 2 min : même sans réserve, on explique
            // pourquoi rien n'a avancé.
            if (elapsedMs >= 2L * 60L * 1000L && !sim.skippedCamp) {
                val absence = OfflineReport(
                    days = 0,
                    steps = 0,
                    distanceMeters = (sim.stepsConsumed / STEPS_PER_METER).toInt(),
                    combats = sim.combats,
                    gold = sim.gold,
                    floors = sim.floors,
                    kills = sim.kills,
                    minutes = (elapsedMs / 60_000L).toInt().coerceAtLeast(1),
                    stepsConsumed = sim.stepsConsumed,
                    remainingSteps = sim.remainingBank,
                    bosses = sim.bosses,
                    levels = sim.levels,
                    chests = sim.chests,
                    reason = "absence",
                    special = sim.stoppedOnSpecial,
                    stoppedOnBoss = sim.stoppedOnBoss,
                    defeated = sim.defeated,
                    defeats = sim.defeats,
                    lootItems = sim.lootItems,
                    consumables = sim.consumables,
                    rations = sim.rations,
                    shards = sim.shards
                )
                report = GameEngine.mergeOfflineReports(existing, absence)
                s.offlineReport = report
            } else {
                report = existing
            }
            applyAutomation(s, force = true)
            Achievements.check(s)
            EndingSnapshotBuilder.captureIfNeeded(s)
            _state.value = s
            after = s
            saveLocked(s)
        }
        GameNotifications.diff(context, before, after)
        report
    }

    suspend fun ingestSteps(total: Int, date: LocalDate) {
        ingestHistory(mapOf(date.toString() to total), date)
    }

    /**
     * Recale la base de pas après un changement de source, sans créditer de pas :
     * le premier import de la nouvelle source sert uniquement de référence.
     */
    suspend fun rebaseHistory(days: Map<String, Int>, today: LocalDate) {
        lateinit var before: GameState
        lateinit var after: GameState
        mutex.withLock {
            before = _state.value
            val s = before.deepCopy()
            GameEngine.rebaseHistory(s, days, today)
            _state.value = s
            after = s
            saveLocked(s)
        }
        GameNotifications.diff(context, before, after)
    }

    suspend fun ingestHistory(
        days: Map<String, Int>,
        today: LocalDate,
        simulate: Boolean = true,
        sourceLabel: String = "Garmin",
        publishReport: Boolean = true
    ): OfflineReport? = withContext(Dispatchers.IO) {
        lateinit var before: GameState
        var report: OfflineReport? = null
        lateinit var after: GameState
        var warnings: List<String> = emptyList()
        mutex.withLock {
            before = _state.value
            val s = before.deepCopy()
            val existing = s.offlineReport?.takeIf { it.acknowledgedAt == 0L }
            val previousReport = s.offlineReport
            report = GameEngine.ingestHistory(s, days, today, sourceLabel)
            val rawReport = report
            if (!publishReport) {
                // Import tardif (après le résumé déjà affiché) : on crédite les
                // pas sans rouvrir un second écran ni modifier les chiffres
                // sous les yeux du joueur.
                s.offlineReport = previousReport
                report = null
            } else if (rawReport != null) {
                if (existing != null) {
                    report = GameEngine.mergeOfflineReports(
                        existing,
                        rawReport.copy(reason = "garmin", remainingSteps = s.stepBank.toInt())
                    )
                    s.offlineReport = report
                } else {
                    val sim = if (simulate) {
                        GameEngine.simulateOffline(s, policy = settings.offlinePolicy)
                    } else {
                        OfflineSim(combats = 0, gold = 0, floors = 0, kills = 0)
                    }
                    report = rawReport.copy(
                        combats = sim.combats,
                        gold = sim.gold,
                        floors = sim.floors,
                        kills = sim.kills,
                        bosses = sim.bosses,
                        defeats = sim.defeats,
                        stoppedOnBoss = sim.stoppedOnBoss,
                        defeated = sim.defeated,
                        levels = sim.levels,
                        chests = sim.chests,
                        special = sim.stoppedOnSpecial,
                        lootItems = sim.lootItems,
                        consumables = sim.consumables,
                        rations = sim.rations,
                        shards = sim.shards,
                        reason = "garmin",
                        remainingSteps = s.stepBank.toInt()
                    )
                    s.offlineReport = report
                }
            } else if (existing != null) {
                report = existing.copy(remainingSteps = s.stepBank.toInt())
                s.offlineReport = report
            }
            applyAutomation(s, force = true)
            warnings = GameEngine.chestWarnings(s)
            _state.value = s
            after = s
            saveLocked(s)
        }
        GameNotifications.diff(context, before, after)
        warnings.forEach { GameNotifications.chestWarning(context, it) }
        report
    }

    suspend fun debugAddSteps(steps: Int) {
        lateinit var before: GameState
        lateinit var after: GameState
        mutex.withLock {
            before = _state.value
            val s = before.deepCopy()
            GameEngine.debugAddSteps(s, steps)
            applyAutomation(s, force = true)
            _state.value = s
            after = s
        }
        GameNotifications.diff(context, before, after)
    }

    suspend fun exportJson(): String = withContext(Dispatchers.IO) {
        json.encodeToString(_state.value.deepCopy())
    }

    /** Rapport local d'équilibrage : stats, équipement et télémétrie, sans journal ni inventaire. */
    suspend fun exportBalanceReport(appVersion: String): String = withContext(Dispatchers.IO) {
        val state = _state.value.deepCopy()
        state.telemetry.schema = TELEMETRY_SCHEMA
        val s = statsOf(state)
        val baseS = statsOf(state.copy(buffs = emptyList()))
        val ownedItems = state.equipment + state.inventory + state.stash
        val maxItemLevel = ownedItems.maxOfOrNull { it.level } ?: 0
        val topSlotHp = state.equipment.maxOfOrNull { it.hp } ?: 0
        val lastBosses = state.telemetry.recentFights
            .filter { it.kind == "boss" }
            .takeLast(20)
        val bossWinRate = if (lastBosses.isEmpty()) {
            0.0
        } else {
            lastBosses.count { it.win }.toDouble() / lastBosses.size
        }
        val bossTtk = if (lastBosses.isEmpty()) {
            0.0
        } else {
            lastBosses.map { it.durationMs }.average() / 1000.0
        }
        val last100 = state.telemetry.recentFights.takeLast(100)
        val normalFights = last100.filter { it.kind == "normal" }
        val normalTtk = if (normalFights.isEmpty()) {
            0.0
        } else {
            normalFights.map { it.durationMs }.average() / 1000.0
        }
        val normalHpLoss = if (normalFights.isEmpty()) {
            0.0
        } else {
            normalFights.map { fight ->
                if (fight.maxHp > 0) fight.damageTaken.toDouble() / fight.maxHp else 0.0
            }.average()
        }
        val potionsPer100 = last100.sumOf { fight -> sampleConsumables(fight) }
        val recentDays = state.telemetry.days.entries
            .sortedBy { it.key }
            .takeLast(7)
            .map { it.value }
        // Les jours antérieurs à l'instrumentation enrichie n'ont pas de suivi
        // consommables fiable : ne pas les compter comme couverts.
        val trackedDays = recentDays.filter { it.consumablesTracked }
        val rationsPerDay = if (recentDays.isEmpty()) {
            0.0
        } else {
            recentDays.map { it.rations }.average()
        }
        val acquired7d = mutableMapOf<String, Int>()
        val usedCombat7d = mutableMapOf<String, Int>()
        val usedOther7d = mutableMapOf<String, Int>()
        trackedDays.forEach { day ->
            mergeCounts(acquired7d, day.consumablesAcquired)
            mergeCounts(usedCombat7d, day.consumablesUsedCombat)
            mergeCounts(usedOther7d, day.consumablesUsedOther)
        }
        val consumableStock = state.consumables.filterValues { it > 0 }.toMap()
        val healConsumableStock = consumableStock
            .filterKeys { isHealingConsumable(it) }
            .values
            .sum()
        val combatBuffStock = consumableStock
            .filterKeys { isCombatBuffConsumable(it) }
            .values
            .sum()
        val healStock = healConsumableStock

        val recentBosses = state.telemetry.recentFights.filter { it.kind == "boss" }
        val guardianAttemptsRecent = recentBosses.size
        val guardianConsumablesTotal = recentBosses.sumOf { sampleConsumables(it) }
        val guardianWins = recentBosses.filter { it.win }
        val guardianWinConsumables = guardianWins.sumOf { sampleConsumables(it) }
        val guardianDefeatConsumables = recentBosses
            .filter { !it.win }
            .sumOf { sampleConsumables(it) }
        val guardianConsumablesPerAttemptRecent = if (guardianAttemptsRecent > 0) {
            guardianConsumablesTotal.toDouble() / guardianAttemptsRecent
        } else {
            0.0
        }
        val guardianConsumablesPerWinRecent = if (guardianWins.isNotEmpty()) {
            guardianWinConsumables.toDouble() / guardianWins.size
        } else {
            0.0
        }
        val guardianAttemptsOver2Recent = recentBosses.count { sampleConsumables(it) > 2 }
        val guardianWins0to1ConsumablesRecent = guardianWins.count { sampleConsumables(it) <= 1 }
        val spellsCastRecent = mutableMapOf<String, Int>()
        state.telemetry.recentFights.forEach { fight ->
            fight.spellsUsed.forEach { kind ->
                spellsCastRecent[kind] = (spellsCastRecent[kind] ?: 0) + 1
            }
        }
        val overflow = statCapsOverflow(state)
        val statsWasted = settings.autoOptimize && (
            (overflow["crit"] ?: 0.0) > 5.0 ||
                (overflow["vit"] ?: 0.0) > 0.25 ||
                (overflow["damageReduction"] ?: 0.0) > 0.05 ||
                (overflow["lifesteal"] ?: 0.0) > 0.05 ||
                (overflow["bossDamage"] ?: 0.0) > 0.05 ||
                (overflow["critDamage"] ?: 0.0) > 0.10
            )

        val bossRetriesLast20 = lastBosses.count { !it.win }
        val poweredBosses = lastBosses.filter { it.bossDpsRatio > 0.0 && it.bossHpPower > 0.0 }
        val guardianDpsRatioAvg = if (poweredBosses.isEmpty()) {
            0.0
        } else {
            poweredBosses.map { it.bossDpsRatio }.average()
        }
        val guardianHpPowerAvg = if (poweredBosses.isEmpty()) {
            0.0
        } else {
            poweredBosses.map { it.bossHpPower }.average()
        }
        val guardianEffectiveDpsGainPct = if (poweredBosses.isEmpty()) {
            0.0
        } else {
            poweredBosses.map { ((it.bossDpsRatio / it.bossHpPower) - 1.0) * 100.0 }.average()
        }
        val bossHpEnd = lastBosses.filter { it.win }.map { fight ->
            if (fight.maxHp > 0) fight.hpEnd.toDouble() / fight.maxHp else 0.0
        }
        val avgHpEndBossPct = if (bossHpEnd.isEmpty()) 0.0 else bossHpEnd.average()
        val bossRecentCount = recentBosses.size
        val alerts = buildList {
            if (lastBosses.size >= 5 && bossTtk > 0.0 && bossTtk < 12.0 &&
                state.floor >= 100
            ) {
                add("gardiens trop courts : ${"%.1f".format(bossTtk).replace('.', ',')} s")
            }
            if (lastBosses.size >= 5 && bossWinRate > 0.95) {
                add("gardiens trop faciles : ${(bossWinRate * 100).roundToInt()} %")
            }
            if (lastBosses.size >= 5 && bossWinRate > 0.90 &&
                guardianConsumablesPerAttemptRecent < 0.8
            ) {
                add("gardiens sans pression : ${(bossWinRate * 100).roundToInt()} %")
            }
            if (lastBosses.size >= 5 && bossWinRate < 0.50) {
                add("gardiens trop durs : ${(bossWinRate * 100).roundToInt()} %")
            }
            if (bossRetriesLast20 >= 3) {
                add("retries gardiens élevés : $bossRetriesLast20 / ${lastBosses.size}")
            }
            val totalForRatio = guardianConsumablesTotal
            val highPressure = bossRecentCount >= 5 && (
                guardianConsumablesPerAttemptRecent > 1.3 ||
                    guardianAttemptsOver2Recent.toDouble() / bossRecentCount > 0.25 ||
                    (guardianAttemptsOver2Recent >= 1 && totalForRatio > 0 &&
                        guardianDefeatConsumables.toDouble() / totalForRatio > 0.40)
                )
            if (highPressure) {
                val avg = "%.2f".format(guardianConsumablesPerAttemptRecent).replace('.', ',')
                add("pression consommables élevée : $avg/tentative")
            }
            if (bossRecentCount >= 5 && guardianDefeatConsumables > guardianWinConsumables) {
                add("défaites coûteuses : $guardianDefeatConsumables consommables")
            }
            if (trackedDays.size >= 3 &&
                usedCombat7d.values.sum() > acquired7d.values.sum()
            ) {
                add("dérive consommables : dépenses > revenus (7 j)")
            }
            if (state.bossPity >= Balance.Target.PITY_CAP - 1e-6) {
                add("pitié gardien saturée")
            }
            if (normalFights.size >= 20 && normalTtk > 0.0 && normalTtk < 2.5) {
                add("monstres trop courts : ${"%.1f".format(normalTtk).replace('.', ',')} s")
            }
            if (normalFights.size >= 20 && normalTtk > 4.0) {
                add("monstres trop longs : ${"%.1f".format(normalTtk).replace('.', ',')} s")
            }
            if (normalFights.size >= 20 && normalHpLoss < 0.12) {
                add("attrition faible : ${(normalHpLoss * 100).roundToInt()} % PV/combat")
            }
            if (normalFights.size >= 20 && normalHpLoss > 0.30) {
                add("attrition trop forte : ${(normalHpLoss * 100).roundToInt()} % PV/combat")
            }
            if (state.rations <= 0) {
                add("rations épuisées")
            }
            if (healStock <= 0) {
                add("consommables de soin épuisés")
            }
            if (statsWasted) {
                add("auto-optimisation : stats gaspillées")
            }
            val spellsTotal = spellsCastRecent.values.sum()
            if (last100.size >= 50 && potionsPer100 == 0 && spellsTotal == 0) {
                add("consommables inutilisés : 0 potion sur ${last100.size} combats")
            }
        }
        val challengeAlerts = alerts
        val autoHeal = settings.autoHeal
        val autoReserve = GameEngine.autoConsumableReserve(state, 200)
        val autoBuyBlockedByReserve = settings.autoOptimize && autoHeal &&
            GameEngine.AUTO_HEAL_TARGETS.any { (id, target) ->
                (state.consumables[id] ?: 0) < target &&
                    state.gold - GameEngine.campConsumablePrice(state, id) < autoReserve
            }
        val autoRerollBlockedByReserve = settings.autoOptimize &&
            state.mode == "gate" &&
            !state.bossRerolled &&
            state.pendingBoss?.modifier in setOf("RÉGÉNÉRANT", "BERSERK") &&
            state.gold - GameEngine.bossRerollCost(state) < autoReserve
        val report = BalanceReport(
            generatedAt = System.currentTimeMillis(),
            appVersion = appVersion,
            saveVersion = state.version,
            telemetrySchema = state.telemetry.schema,
            day = state.day,
            floor = state.floor,
            level = state.level,
            xp = state.xp,
            gold = state.gold,
            rations = state.rations,
            shards = state.shards,
            ferveur = state.ferveur,
            totalSteps = state.totalSteps,
            holdFloor = state.holdFloor,
            bossPity = state.bossPity,
            retreats = state.retreats,
            autoOptimize = settings.autoOptimize,
            tenacityMax = state.telemetry.tenacityMax,
            campInvested = state.campInvested,
            maxItemLevel = maxItemLevel,
            maxItemLevelGap = maxItemLevel - state.floor,
            topSlotHpShare = if (s.maxHp > 0) topSlotHp.toDouble() / s.maxHp else 0.0,
            lifestealCapPerSecond = s.maxHp * Balance.Target.LIFESTEAL_PER_SECOND_CAP,
            guardianWinRate20 = bossWinRate,
            guardianTtkAvg = bossTtk,
            guardianDpsRatioAvg = guardianDpsRatioAvg,
            guardianHpPowerAvg = guardianHpPowerAvg,
            guardianEffectiveDpsGainPct = guardianEffectiveDpsGainPct,
            bossRecentCount = lastBosses.size,
            normalTtkAvg = normalTtk,
            normalHpLossPct = normalHpLoss,
            potionsPer100 = potionsPer100,
            rationsPerDay = rationsPerDay,
            bossRetriesLast20 = bossRetriesLast20,
            avgHpEndBossPct = avgHpEndBossPct,
            challengeAlerts = challengeAlerts,
            consumableStock = consumableStock,
            healConsumableStock = healConsumableStock,
            combatBuffStock = combatBuffStock,
            consumablesAcquired7d = acquired7d,
            consumablesUsedCombat7d = usedCombat7d,
            consumablesUsedOther7d = usedOther7d,
            consumablesDaysCovered = trackedDays.size,
            guardianAttemptsRecent = guardianAttemptsRecent,
            guardianConsumablesPerAttemptRecent = guardianConsumablesPerAttemptRecent,
            guardianConsumablesPerWinRecent = guardianConsumablesPerWinRecent,
            guardianAttemptsOver2Recent = guardianAttemptsOver2Recent,
            guardianWins0to1ConsumablesRecent = guardianWins0to1ConsumablesRecent,
            guardianDefeatConsumablesRecent = guardianDefeatConsumables,
            guardianWinConsumablesRecent = guardianWinConsumables,
            spellsCastRecent = spellsCastRecent,
            statCapsOverflow = overflow,
            autoHeal = autoHeal,
            autoConsumableBuys = state.telemetry.autoConsumableBuys,
            autoRerolls = state.telemetry.autoRerolls,
            autoReserveGold = autoReserve,
            autoConsumableBuyBlockedByReserve = autoBuyBlockedByReserve,
            autoRerollBlockedByReserve = autoRerollBlockedByReserve,
            stats = ReportStats(
                atk = s.atk,
                maxHp = s.maxHp,
                vit = s.vit,
                crit = s.crit,
                regen = s.regen,
                lifesteal = s.lifesteal,
                damageReduction = s.damageReduction,
                critDamage = s.critDamage,
                bossDamage = s.bossDamage,
                damageTaken = s.damageTaken,
                power = s.power
            ),
            baseStats = ReportStats(
                atk = baseS.atk,
                maxHp = baseS.maxHp,
                vit = baseS.vit,
                crit = baseS.crit,
                regen = baseS.regen,
                lifesteal = baseS.lifesteal,
                damageReduction = baseS.damageReduction,
                critDamage = baseS.critDamage,
                bossDamage = baseS.bossDamage,
                damageTaken = baseS.damageTaken,
                power = baseS.power
            ),
            equipment = state.equipment,
            upgrades = state.upgrades,
            telemetry = state.telemetry
        )
        json.encodeToString(report)
    }

    suspend fun inspectJson(text: String): SaveSummary? = withContext(Dispatchers.IO) {
        val decoded = runCatching { json.decodeFromString<GameState>(text) }.getOrNull()
            ?: return@withContext null
        if (!isValid(decoded)) return@withContext null
        GameEngine.migrate(decoded)
        SaveSummary(
            level = decoded.level,
            floor = decoded.floor,
            gold = decoded.gold,
            day = decoded.day,
            items = decoded.inventory.size + decoded.stash.size,
            version = decoded.version
        )
    }

    suspend fun importJson(text: String): Boolean = withContext(Dispatchers.IO) {
        val decoded = runCatching { json.decodeFromString<GameState>(text) }.getOrNull()
            ?: return@withContext false
        if (!isValid(decoded)) return@withContext false
        mutex.withLock {
            GameEngine.migrate(decoded)
            val existing = decoded.totalSteps > 0 || decoded.kills > 0 ||
                decoded.bosses > 0 || decoded.day.isNotBlank()
            if (decoded.equipment.isEmpty()) {
                val defaults = GameState()
                decoded.equipment = defaults.equipment
                if (decoded.inventory.isEmpty()) decoded.inventory = defaults.inventory
            }
            GameEngine.ensureDay(decoded)
            Achievements.initialize(decoded, backfill = existing)
            GameEngine.expireChests(decoded)
            _state.value = decoded
            saveLocked(decoded)
        }
        true
    }

    private fun isValid(state: GameState): Boolean {
        if (state.version > SAVE_VERSION) return false
        if (state.level !in 1..2_000) return false
        if (state.floor !in 1..200_000) return false
        if (state.gold < 0 || state.stepsToday < 0 || state.stepBank < 0) return false
        if (state.inventory.size > 500 || state.stash.size > 500) return false
        if (state.day.isNotBlank() && runCatching { LocalDate.parse(state.day) }.isFailure) return false
        val slots = setOf("weapon", "head", "body", "hands", "feet", "talisman")
        if (state.equipment.any { it.slot !in slots }) return false
        if (state.inventory.any { it.slot !in slots }) return false
        return true
    }

    suspend fun maintenance() {
        var warnings: List<String> = emptyList()
        mutex.withLock {
            val s = _state.value.deepCopy()
            GameEngine.expireChests(s)
            warnings = GameEngine.chestWarnings(s)
            _state.value = s
            saveLocked(s)
        }
        warnings.forEach { GameNotifications.chestWarning(context, it) }
    }

    private fun autoSellEnabled(): Boolean =
        context.getSharedPreferences("app_settings", Context.MODE_PRIVATE)
            .getBoolean("auto_sell_commons", false)

    private fun applyAutomation(state: GameState, force: Boolean = false) {
        if (settings.autoOptimize &&
            state.mode != "fight" && state.mode != "boss" &&
            state.mode != "farmWait" && state.mode != "chest" && state.mode != "special"
        ) {
            val now = System.currentTimeMillis()
            if (force || now - lastAutoOptimizeAt >= 1_500L) {
                lastAutoOptimizeAt = now
                GameEngine.autoOptimize(
                    state,
                    AutoOptimizePolicy(
                        enabled = true,
                        openChests = settings.autoOpenChests,
                        autoHeal = settings.autoHeal,
                        skipEquipSlots = settings.manualEquipSlots
                    )
                )
            }
        }
        // La vente passe après la fusion : sinon les communs fusionnables
        // disparaissent avant que l'auto-optimisation puisse les utiliser.
        applyAutoSell(state)
    }

    private fun applyAutoSell(state: GameState) {
        if (!autoSellEnabled()) return
        GameEngine.sellCommons(state)
    }

    suspend fun reset() {
        mutex.withLock {
            val fresh = GameState()
            GameEngine.ensureDay(fresh)
            Achievements.initialize(fresh, backfill = false)
            _state.value = fresh
            saveLocked(fresh)
        }
    }

    suspend fun save() {
        val snapshot = _state.value.deepCopy()
        withContext(Dispatchers.IO) { saveLocked(snapshot) }
    }

    private fun saveLocked(snapshot: GameState) {
        runCatching {
            val now = System.currentTimeMillis()
            if (file.exists() && file.length() > 0 && now - lastBackupAt > 10 * 60_000L) {
                file.copyTo(backup, overwrite = true)
                lastBackupAt = now
            }
            val tmp = File(context.filesDir, "game_state.json.tmp")
            // Écriture complète + fsync du temporaire avant de toucher au fichier
            // courant : une coupure de courant ne laisse jamais un JSON tronqué.
            val payload = json.encodeToString(snapshot).toByteArray(Charsets.UTF_8)
            java.io.FileOutputStream(tmp).use { out ->
                out.write(payload)
                out.flush()
                out.fd.sync()
            }
            // Remplacement atomique. Surtout PAS de file.delete() avant le rename :
            // entre les deux il n'y aurait plus aucune sauvegarde principale et un
            // kill du processus (mise à jour, batterie) ferait repartir du .bak.
            val moved = runCatching {
                java.nio.file.Files.move(
                    tmp.toPath(),
                    file.toPath(),
                    java.nio.file.StandardCopyOption.REPLACE_EXISTING,
                    java.nio.file.StandardCopyOption.ATOMIC_MOVE
                )
            }.isSuccess
            if (!moved) {
                if (!tmp.renameTo(file)) {
                    tmp.copyTo(file, overwrite = true)
                    tmp.delete()
                }
            }
            syncWidgetLocked(snapshot)
        }
    }

    /**
     * Met à jour les données du widget. Le paper doll n'est réécrit que si
     * l'équipement a changé ; le reste suit une fraîcheur de 15 minutes.
     */
    @Synchronized
    private fun syncWidgetLocked(snapshot: GameState, force: Boolean = false) {
        val prefs = context.getSharedPreferences("widget", Context.MODE_PRIVATE)
        val signature = WidgetHero.signature(snapshot)
        val heroChanged = prefs.getString("hero_sig", null) != signature
        val layers = if (USE_LEGACY_PAPER_DOLL) {
            heroLookLayers(snapshot)
        } else {
            heroLookLayersNew(snapshot)
        }
        prefs.edit()
            .putInt("steps", snapshot.stepsToday)
            .putInt("bank", snapshot.stepBank.toInt().coerceAtLeast(0))
            .putInt("level", snapshot.level)
            .putInt("floor", snapshot.floor)
            .putInt("gold", snapshot.gold)
            .putString("hero_layers", layers.joinToString("|"))
            .apply()
        if (heroChanged) {
            // La signature est écrite même si le rendu PNG échoue : le widget
            // saura alors que le PNG en cache ne correspond plus et rendra les
            // couches depuis `hero_layers`.
            prefs.edit().putString("hero_sig", signature).apply()
            if (WidgetHero.render(context, snapshot)) {
                prefs.edit().putString("hero_png_sig", signature).apply()
            }
        }
        val now = System.currentTimeMillis()
        if (force || heroChanged || now - lastWidgetAt > 15 * 60_000L) {
            lastWidgetAt = now
            MarcheWidgetProvider.updateAll(context)
        }
    }

    /** Force une mise à jour du widget (réserve fraîche quand l'app passe en arrière-plan). */
    suspend fun refreshWidget() {
        val snapshot = _state.value.deepCopy()
        withContext(Dispatchers.IO) { syncWidgetLocked(snapshot, force = true) }
    }
}

