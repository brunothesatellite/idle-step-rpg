package com.brunothesatellite.idlesteprpg.engine

import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient
import java.time.LocalDate
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.random.Random

const val STEPS_PER_METER = 10.0
const val ENCOUNTER_METERS = 10

/** Distance à laquelle le portail du gardien apparaît. */
const val GATE_METERS = Balance.Target.GATE_METERS

/** Marche : pas consommés par seconde, et seuil de passage au rythme lent. */
const val WALK_STEPS_PER_SECOND = 60.0
const val WALK_STEPS_PER_SECOND_SLOW = 30.0
const val WALK_SLOW_THRESHOLD = 600.0

/**
 * Progression hors ligne : part des pas du jour qui peut être consommée par les
 * simulations (reprise + synchro de fond), et durée maximale simulée d'un coup.
 */
const val OFFLINE_BANK_SHARE = 0.30
const val OFFLINE_SIM_MAX_MS = 4L * 60L * 1000L

/**
 * Prolongation maximale d'une simulation qui se termine au milieu d'un combat :
 * on résout ce combat (sans consommer de pas) pour que l'interface n'affiche
 * jamais un combat dont les ticks ont déjà eu lieu hors écran.
 */
const val FIGHT_RESOLVE_MAX_MS = 2L * 60L * 1000L

/** Bornes des réglages avancés d'absence. */
const val OFFLINE_DEFAULT_PERCENT = 30
const val OFFLINE_MAX_PERCENT = 30
const val OFFLINE_DEFAULT_STEPS = 1_000
const val OFFLINE_MAX_STEPS = 5_000

enum class OfflineMode { PERCENT, STEPS }

/**
 * Budget de pas consommable hors ligne, réglé dans les réglages avancés.
 * Le budget reste journalier : [GameEngine.offlineBudget] retire ce qui a déjà
 * été consommé aujourd'hui.
 */
data class OfflinePolicy(
    val mode: OfflineMode = OfflineMode.PERCENT,
    val percent: Int = OFFLINE_DEFAULT_PERCENT,
    val maxSteps: Int = OFFLINE_DEFAULT_STEPS
) {
    /** Budget du jour, borné par les pas réellement comptés aujourd'hui. */
    fun budgetFor(stepsToday: Int): Int {
        val raw = when (mode) {
            OfflineMode.PERCENT ->
                stepsToday * percent.coerceIn(0, OFFLINE_MAX_PERCENT) / 100
            OfflineMode.STEPS -> maxSteps.coerceIn(0, OFFLINE_MAX_STEPS)
        }
        return minOf(raw, stepsToday).coerceAtLeast(0)
    }

    companion object {
        val Default = OfflinePolicy()
    }
}
const val DAY_RESET_HOUR = 0
const val MAX_STEPS_PER_DAY = 60_000
const val HISTORY_DAYS = 7
const val HISTORY_IMPORT_CAP = 100_000
const val CHEST_LIFETIME_MS = 24L * 60L * 60L * 1000L
// Le worker de maintenance passe toutes les 2 h : un préavis de 3 h garantit
// qu'au moins un passage tombe dans la fenêtre avant expiration.
const val CHEST_WARNING_MS = 3L * 60L * 60L * 1000L
const val MAX_PENDING_CHESTS = 2
const val INVENTORY_CAP = 24
const val MAX_SHARDS = Balance.SHARDS_CAP
const val MAX_RATIONS = Balance.Target.RATIONS_CAP
const val FERVEUR_GRACE_MS = 2L * 60L * 60L * 1000L
const val FERVEUR_DECAY_STEP_MS = 180_000.0
const val MAX_STEPS_PER_MINUTE = 250
const val SAVE_VERSION = 16

@Serializable
data class Upgrades(
    var blade: Int = 0,
    var breath: Int = 0,
    var swift: Int = 0
)

/** Bonus de reprise après une défaite sur un palier. */
@Serializable
data class TenacityState(
    var stacks: Int = 0,
    var floor: Int = 0
)

/** Politique d'optimisation automatique, appliquée par la couche données. */
data class AutoOptimizePolicy(
    val enabled: Boolean = true,
    val openChests: Boolean = true,
    val autoHeal: Boolean = true,
    val reserveShards: Int = 6,
    val reserveGold: Int = 200,
    val maxFusions: Int = 8,
    val maxUpgrades: Int = 3,
    val maxCampBuys: Int = 2,
    /** Slots équipés manuellement : l'auto-optimisation ne doit pas les remplacer. */
    val skipEquipSlots: Set<String> = emptySet()
)

/** Résultat d'un passage d'optimisation, pour la télémétrie et les tests. */
data class AutoOptimizeResult(
    val identifications: Int = 0,
    val fusions: Int = 0,
    val upgrades: Int = 0,
    val campBuys: Int = 0,
    val equips: Int = 0,
    val chests: Int = 0,
    val heals: Int = 0,
    val consumableBuys: Int = 0,
    /** Transferts automatiques inventaire → coffre pour libérer de la place. */
    val stashOut: Int = 0,
    /** Reprises du coffre pour compléter un trio de fusion. */
    val stashIn: Int = 0,
    /** Objets déplacés au coffre puis restaurés en inventaire en fin de passage. */
    val stashRestored: Int = 0
) {
    val total: Int
        get() = identifications + fusions + upgrades + campBuys + equips + chests +
            heals + consumableBuys
}

/** Aperçu / résultat de la fusion manuelle de tous les doublons éligibles. */
data class StashFusionPreview(
    val fusions: Int = 0,
    val producedByRarity: Map<String, Int> = emptyMap(),
    val valueGained: Long = 0L,
    val inventoryBefore: Int = 0,
    val inventoryAfter: Int = 0,
    val stashBefore: Int = 0,
    val stashAfter: Int = 0
) {
    val legendaryProduced: Int get() = producedByRarity["legendary"] ?: 0
}

/** Aperçu / résultat de la purge groupée des objets affichés du coffre. */
data class StashPurgePreview(
    val displayedCount: Int = 0,
    val eligibleCount: Int = 0,
    val protectedSetCount: Int = 0,
    val protectedLockedCount: Int = 0,
    val protectedUnidentifiedCount: Int = 0,
    val soldCount: Int = 0,
    val dismantledCount: Int = 0,
    val soldByRarity: Map<String, Int> = emptyMap(),
    val dismantledByRarity: Map<String, Int> = emptyMap(),
    val goldGained: Int = 0,
    val dismantledGoldLost: Int = 0,
    val shardsBefore: Int = 0,
    val shardsAfter: Int = 0,
    val remainingFusions: Int = 0
) {
    val shardsGained: Int get() = shardsAfter - shardsBefore
}

/** Aperçu / résultat de l'action dédiée aux doublons de sets. */
data class SetDuplicatesPreview(
    val fusion: StashFusionPreview = StashFusionPreview(),
    val soldCount: Int = 0,
    val dismantledCount: Int = 0,
    val soldByRarity: Map<String, Int> = emptyMap(),
    val dismantledByRarity: Map<String, Int> = emptyMap(),
    val goldGained: Int = 0,
    val dismantledGoldLost: Int = 0,
    val shardsBefore: Int = 0,
    val shardsAfter: Int = 0
) {
    val shardsGained: Int get() = shardsAfter - shardsBefore
    val hasWork: Boolean get() = fusion.fusions > 0 || soldCount > 0 || dismantledCount > 0
}

@Serializable
data class Item(
    val id: String,
    val name: String,
    val slot: String,
    val rarity: String,
    val icon: String,
    val level: Int,
    val atk: Int = 0,
    val hp: Int = 0,
    val vitPct: Int = 0,
    val critPct: Int = 0,
    val regen: Double = 0.0,
    val value: Int = 0,
    val effect: String = "",
    val locked: Boolean = false,
    val identified: Boolean = true,
    val setName: String = "",
    /** Niveau maximal d'amélioration ; 0 = valeur historique. */
    val maxLevel: Int = 0,
    val baseAtk: Int = 0,
    val baseHp: Int = 0,
    val baseVitPct: Int = 0,
    val baseCritPct: Int = 0,
    /** Nombre de fusions successives ; 0 = objet non fusionné. */
    val fusionLevel: Int = 0
)

const val FUSED_SUFFIX = " fusionné"

/** Sépare un nom d'objet de ses suffixes de fusion successifs. */
fun splitFusedName(value: String): Pair<String, Int> {
    var base = value
    var fused = 0
    while (base.endsWith(FUSED_SUFFIX, ignoreCase = true)) {
        base = base.dropLast(FUSED_SUFFIX.length)
        fused++
    }
    return base to fused
}

/** Nom de base sans suffixe de fusion ni suffixe d'effet. */
fun itemBaseName(value: String): String =
    splitFusedName(value).first.substringBefore(" · ").trim()

/** Nom canonique : base + libellé de l'effet réel de l'objet. */
fun itemNameWithEffect(value: String, effect: String): String {
    val base = itemBaseName(value)
    val label = effectLabel(effect)
    return if (label.isBlank()) base else "$base · $label"
}

/** Niveau de fusion effectif, y compris les anciens noms à suffixes empilés. */
fun fusionLevelOf(item: Item): Int =
    maxOf(item.fusionLevel, splitFusedName(item.name).second)

/** Rang affiché : I à X, puis ×N au-delà. */
fun fusionRankLabel(level: Int): String = when {
    level <= 0 -> ""
    level <= 10 -> listOf(
        "I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X"
    )[level - 1]
    else -> "×$level"
}

@Serializable
data class JournalEntry(
    val text: String,
    val time: String,
    val type: String = "neutral"
)

const val TELEMETRY_SCHEMA = 9
const val TELEMETRY_FIGHTS = 100
const val TELEMETRY_DAYS = 60
const val TELEMETRY_LEVELS = 200
const val TELEMETRY_FLOORS = 200

@Serializable
data class FightSample(
    var at: Long = 0L,
    var floor: Int = 1,
    var biome: String = "",
    var level: Int = 1,
    var kind: String = "normal",
    var enemyId: String = "",
    var enemyLevel: Int = 0,
    var elite: Boolean = false,
    var tier: String = "",
    var win: Boolean = false,
    var durationMs: Long = 0L,
    var hpStart: Int = 0,
    var hpEnd: Int = 0,
    var damageTaken: Int = 0,
    var healLifesteal: Int = 0,
    var healRegen: Int = 0,
    var healRation: Int = 0,
    var healPotion: Int = 0,
    var rations: Int = 0,
    var potions: List<String> = emptyList(),
    /** Nombre exact d'utilisations par identifiant de consommable (non tronqué). */
    var consumableUses: Map<String, Int> = emptyMap(),
    var consumableTotal: Int = 0,
    var consumableHealCount: Int = 0,
    var consumableBuffCount: Int = 0,
    var spellsUsed: List<String> = emptyList(),
    /** Défaites consécutives déjà subies sur ce palier avant cette tentative de gardien. */
    var consecutiveLossesOnFloor: Int = 0,
    var buffs: List<String> = emptyList(),
    var ferveur: Int = 0,
    var tenacityStacks: Int = 0,
    var bossPity: Double = 0.0,
    var atk: Int = 0,
    var maxHp: Int = 0,
    var vit: Double = 0.0,
    var crit: Int = 0,
    var critDamage: Double = 0.0,
    var regen: Double = 0.0,
    var lifesteal: Double = 0.0,
    var damageReduction: Double = 0.0,
    var bossDamage: Double = 0.0,
    var enemyHp: Double = 0.0,
    var enemyAtk: Double = 0.0,
    var bossDpsRatio: Double = 0.0,
    var bossHpPower: Double = 1.0,
    var bossAtkPower: Double = 1.0,
    var bossBaseHp: Double = 0.0,
    var bossEstimatedTtk: Double = 0.0,
    var enemyIntervalMs: Long = 0L,
    var modifier: String = "",
    var ability: String = "",
    var finalPhase: Int = 0,
    var heroHits: Int = 0,
    var enemyHits: Int = 0,
    /** Instant de déclenchement de la pression, en ms depuis le début du combat. */
    var pressureAtMs: Long = 0L,
    var pressureStage2AtMs: Long = 0L,
    var healCut: Double = 0.0,
    var burstAtMs: Long = 0L,
    var burstDamage: Int = 0,
    var xpGained: Int = 0,
    var goldGained: Int = 0
)

@Serializable
data class FloorTelemetry(
    var attempts: Int = 0,
    var wins: Int = 0,
    var losses: Int = 0,
    var bossAttempts: Int = 0,
    var bossWins: Int = 0,
    var farmAttempts: Int = 0,
    var farmWins: Int = 0,
    var eliteAttempts: Int = 0,
    var eliteWins: Int = 0,
    var totalMs: Long = 0L,
    var totalDamageTaken: Long = 0L,
    var rations: Int = 0,
    var potions: Int = 0
)

@Serializable
data class LevelTelemetry(
    var at: Long = 0L,
    var level: Int = 1,
    var floor: Int = 1,
    var xp: Int = 0,
    var atk: Int = 0,
    var maxHp: Int = 0,
    var vit: Double = 0.0,
    var crit: Int = 0,
    var power: Int = 0,
    var gearLevels: List<Int> = emptyList()
)

@Serializable
data class DayTelemetry(
    var day: String = "",
    var fights: Int = 0,
    var wins: Int = 0,
    var losses: Int = 0,
    var bossFights: Int = 0,
    var bossWins: Int = 0,
    var totalMs: Long = 0L,
    var damageTaken: Long = 0L,
    var rations: Int = 0,
    var potions: Int = 0,
    var consumablesAcquired: Map<String, Int> = emptyMap(),
    var consumablesUsedCombat: Map<String, Int> = emptyMap(),
    var consumablesUsedOther: Map<String, Int> = emptyMap(),
    var goldSpentConsumables: Int = 0,
    var spellsCast: Map<String, Int> = emptyMap(),
    /** Vrai si ce jour a été enregistré par la télémétrie enrichie (schéma 7+). */
    var consumablesTracked: Boolean = false,
    var levelStart: Int = 1,
    var levelEnd: Int = 1
)

@Serializable
data class BalanceTelemetry(
    var schema: Int = TELEMETRY_SCHEMA,
    var normalFights: Int = 0,
    var normalWins: Int = 0,
    var bossFights: Int = 0,
    var bossWins: Int = 0,
    var combatMs: Long = 0,
    var combatCount: Int = 0,
    var autoFusions: Int = 0,
    var autoUpgrades: Int = 0,
    var autoCampBuys: Int = 0,
    var autoChests: Int = 0,
    var autoHeals: Int = 0,
    var autoConsumableBuys: Int = 0,
    var autoRerolls: Int = 0,
    var tenacityMax: Int = 0,
    var bossAttempts: Map<Int, Int> = emptyMap(),
    var bossWinsByFloor: Map<Int, Int> = emptyMap(),
    /** Paliers dont la première victoire a été obtenue au premier essai (compteur exact schéma 9+). */
    var bossFirstTryFloors: Set<Int> = emptySet(),
    var recentFights: List<FightSample> = emptyList(),
    var floorStats: Map<Int, FloorTelemetry> = emptyMap(),
    var levelHistory: List<LevelTelemetry> = emptyList(),
    var days: Map<String, DayTelemetry> = emptyMap()
)

@Serializable
data class ReportStats(
    var atk: Int = 0,
    var maxHp: Int = 0,
    var vit: Double = 0.0,
    var crit: Int = 0,
    var regen: Double = 0.0,
    var lifesteal: Double = 0.0,
    var damageReduction: Double = 0.0,
    var critDamage: Double = 0.0,
    var bossDamage: Double = 0.0,
    var damageTaken: Double = 0.0,
    var power: Int = 0
)

@Serializable
data class BalanceReport(
    var generatedAt: Long = 0L,
    var appVersion: String = "",
    var saveVersion: Int = 0,
    var telemetrySchema: Int = TELEMETRY_SCHEMA,
    var day: String = "",
    var floor: Int = 1,
    var level: Int = 1,
    var xp: Int = 0,
    var gold: Int = 0,
    var rations: Int = 0,
    var shards: Int = 0,
    var ferveur: Int = 0,
    var totalSteps: Int = 0,
    var holdFloor: Boolean = false,
    var bossPity: Double = 0.0,
    var retreats: Int = 0,
    var autoOptimize: Boolean = false,
    var tenacityMax: Int = 0,
    var campInvested: Int = 0,
    var maxItemLevel: Int = 0,
    var maxItemLevelGap: Int = 0,
    var topSlotHpShare: Double = 0.0,
    var lifestealCapPerSecond: Double = 0.0,
    var guardianWinRate20: Double = 0.0,
    var guardianTtkAvg: Double = 0.0,
    var guardianDpsRatioAvg: Double = 0.0,
    var guardianHpPowerAvg: Double = 0.0,
    var guardianEffectiveDpsGainPct: Double = 0.0,
    var bossRecentCount: Int = 0,
    var normalTtkAvg: Double = 0.0,
    var normalHpLossPct: Double = 0.0,
    var potionsPer100: Int = 0,
    var rationsPerDay: Double = 0.0,
    var bossRetriesLast20: Int = 0,
    var avgHpEndBossPct: Double = 0.0,
    var challengeAlerts: List<String> = emptyList(),
    var consumableStock: Map<String, Int> = emptyMap(),
    var healConsumableStock: Int = 0,
    var combatBuffStock: Int = 0,
    var consumablesAcquired7d: Map<String, Int> = emptyMap(),
    var consumablesUsedCombat7d: Map<String, Int> = emptyMap(),
    var consumablesUsedOther7d: Map<String, Int> = emptyMap(),
    var consumablesDaysCovered: Int = 0,
    var guardianAttemptsRecent: Int = 0,
    var guardianConsumablesPerAttemptRecent: Double = 0.0,
    var guardianConsumablesPerWinRecent: Double = 0.0,
    var guardianAttemptsOver2Recent: Int = 0,
    var guardianWins0to1ConsumablesRecent: Int = 0,
    var guardianDefeatConsumablesRecent: Int = 0,
    var guardianWinConsumablesRecent: Int = 0,
    var spellsCastRecent: Map<String, Int> = emptyMap(),
    var statCapsOverflow: Map<String, Double> = emptyMap(),
    var autoHeal: Boolean = false,
    var autoConsumableBuys: Int = 0,
    var autoRerolls: Int = 0,
    var autoReserveGold: Int = 0,
    var autoConsumableBuyBlockedByReserve: Boolean = false,
    var autoRerollBlockedByReserve: Boolean = false,
    var stats: ReportStats = ReportStats(),
    var baseStats: ReportStats = ReportStats(),
    var equipment: List<Item> = emptyList(),
    var upgrades: Upgrades = Upgrades(),
    var telemetry: BalanceTelemetry = BalanceTelemetry()
)

@Serializable
data class FightData(
    var enemyName: String,
    var enemyIcon: String,
    var enemyLevel: Int,
    var enemyHp: Double,
    var enemyMaxHp: Double,
    var enemyAtk: Double,
    var bossDpsRatio: Double = 0.0,
    var bossHpPower: Double = 1.0,
    var bossAtkPower: Double = 1.0,
    var bossBaseHp: Double = 0.0,
    var bossEstimatedTtk: Double = 0.0,
    var enemyIntervalMs: Long,
    var gold: Int,
    var xp: Int,
    var isBoss: Boolean = false,
    var elite: Boolean = false,
    var farm: Boolean = false,
    /** Combat de Chasse : bestiaire uniquement, sans butin, XP ni progression. */
    var hunt: Boolean = false,
    var heroTimerMs: Double = 380.0,
    var enemyTimerMs: Double = 900.0,
    var elapsedMs: Double = 0.0,
    var specialMs: Double = 8000.0,
    var usedRation: Boolean = false,
    var modifier: String = "",
    var lastCrit: Boolean = false,
    var ability: String = "",
    var abilityLabel: String = "",
    var abilityFlashMs: Double = 0.0,
    var shieldMs: Double = 0.0,
    var phase2: Boolean = false,
    /** Pression du gardien : soins réduits et ATQ augmentée sous 2/3 PV. */
    var pressureTriggered: Boolean = false,
    var pressureAtMs: Double = 0.0,
    var healCut: Double = 0.0,
    /** Second palier de pression à 50 % PV. */
    var pressureStage2: Boolean = false,
    var pressureStage2AtMs: Double = 0.0,
    /** Onde de choc télégraphiée, en % des PV max du héros. */
    var burstPending: Boolean = false,
    var burstDelayMs: Double = 0.0,
    var burstPct: Double = 0.0,
    var burstAtMs: Double = 0.0,
    var burstDamage: Double = 0.0,
    /** Soins passifs verrouillés après une capacité du gardien. */
    var healLockMs: Double = 0.0,
    /** Cooldowns absolus (epoch ms) des soins manuels et de l'élixir. */
    var healCooldownUntil: Long = 0L,
    var elixirCooldownUntil: Long = 0L,
    /** Phase scriptée du gardien final (0 = normale, 1 = 66 %, 2 = 33 %). */
    var finalPhase: Int = 0,
    /** Sorts de gardien : gel, utilisations et effets visuels. */
    var freezeMs: Double = 0.0,
    var iceUsed: Boolean = false,
    var fireUsed: Boolean = false,
    var smiteUsed: Boolean = false,
    var spellEffect: String = "",
    var spellEffectMs: Double = 0.0,
    var smiteMs: Double = 0.0,
    var smiteWin: Boolean = false,
    var startHp: Double = 0.0,
    var startFerveur: Int = 0,
    var tenacityStacks: Int = 0,
    var bossPity: Double = 0.0,
    var damageTaken: Double = 0.0,
    var healLifesteal: Double = 0.0,
    /** Réserve de soin vampire, en PV, reconstituée à 3 % des PV max par seconde. */
    var lifestealBudget: Double = 0.0,
    var healRegen: Double = 0.0,
    var healRation: Double = 0.0,
    var healPotion: Double = 0.0,
    var heroHits: Int = 0,
    var enemyHits: Int = 0,
    var potionsUsed: List<String> = emptyList(),
    /** Compteur complet des consommables utilisés, non tronqué à 6. */
    var consumableUses: Map<String, Int> = emptyMap(),
    var spellsUsed: List<String> = emptyList(),
    var buffsAtStart: List<String> = emptyList(),
    var heroAtStart: ReportStats = ReportStats(),
    /** Pool d'apparition : easy, mid, hard ou farm. */
    var tier: String = "easy",
    /** Identifiant stable de la créature, indépendant du nom affiché. */
    var enemyId: String = ""
)

/** Première victoire sur une créature ou un gardien, pour la fiche du Codex. */
@Serializable
data class FirstSeen(
    val biomeKey: String,
    val floor: Int,
    val tier: String,
    val level: Int,
    /** Origine de la rencontre : `wild` (sentier) ou `hunt` (Chasse). */
    val source: String = "wild"
)

/** Chasse en cours : le combat se déroule hors progression, sans butin. */
@Serializable
data class HuntState(
    val mobId: String,
    val returnMode: String = "walk",
    val biomeKey: String = "",
    val tier: String = "easy"
)

/** Résultat transitoire d'une Chasse, affiché dans un dialogue dédié. */
data class HuntResult(
    val mobId: String,
    val mobName: String,
    /** won, lost ou abandoned. */
    val outcome: String,
    val hpPercent: Int,
    val biomeKey: String,
    val found: Int,
    val total: Int,
    val allFound: Int,
    val allTotal: Int,
    /** Ordre d'apparition parmi les popups d'evenement. */
    val seq: Long = 0L
)

@Serializable
data class Buff(
    val type: String,
    val magnitude: Double,
    val expiresAt: Long,
    val label: String
)

data class ConsumableTemplate(
    val id: String,
    val name: String,
    val icon: String,
    val rarity: String,
    val description: String,
    val effect: String,
    val magnitude: Double,
    val durationMs: Long = 0L,
    val context: String = "both",
    val value: Int = 0,
    val secondary: Double = 0.0
)

val CONSUMABLES = listOf(
    ConsumableTemplate(
        "potion_soin", "Potion de soin", "item/cons_potion_red.png", "common",
        "Rend 30 % des PV max.", "heal_pct", 0.30, context = "both", value = 30
    ),
    ConsumableTemplate(
        "herbe_lune", "Herbe de lune", "item/cons_herb.png", "common",
        "Rend 12 % des PV et 6 ferveur.", "heal_ferveur", 0.12,
        context = "both", value = 35, secondary = 6.0
    ),
    ConsumableTemplate(
        "champignon_braise", "Champignon de braise", "item/cons_mushroom.png", "uncommon",
        "Rend 20 ferveur.", "ferveur", 20.0, context = "both", value = 40
    ),
    ConsumableTemplate(
        "elixir_veilleur", "Élixir du veilleur", "item/cons_elixir.png", "rare",
        "Restaure tous les PV.", "full_heal", 1.0, context = "both", value = 120
    ),
    ConsumableTemplate(
        "pain_route", "Pain de route", "item/bread_ration.png", "common",
        "Rend 20 % des PV et 1 ration.", "heal_ration", 0.20,
        context = "both", value = 25, secondary = 1.0
    ),
    ConsumableTemplate(
        "fiole_rage", "Fiole de rage", "item/misc_orb.png", "uncommon",
        "ATQ +50 %, mais dégâts subis +30 % pendant 20 s.", "berserk", 0.50, 20_000,
        context = "combat", value = 60, secondary = 0.30
    ),
    ConsumableTemplate(
        "ecorce_fer", "Écorce de fer", "item/cons_shield.png", "uncommon",
        "Dégâts subis −40 % pendant 20 s.", "buff_def", 0.40, 20_000,
        context = "combat", value = 65
    ),
    ConsumableTemplate(
        "poudre_eclair", "Poudre d'assaut", "item/cons_lightning.png", "uncommon",
        "VIT +60 % (ou ATQ +12 % si VIT au maximum) pendant 15 s.", "buff_vit_or_atk", 0.60, 15_000,
        context = "combat", value = 60, secondary = 0.12
    ),
    ConsumableTemplate(
        "bombe_feu", "Bombe de feu", "item/cons_bomb.png", "rare",
        "Inflige 12 % des PV max de l'ennemi (minimum 2× votre ATQ).", "damage", 2.0,
        context = "combat", value = 150, secondary = 0.12
    ),
    ConsumableTemplate(
        "elixir_vampire", "Élixir de vampire", "item/cons_potion_purple.png", "rare",
        "20 % des dégâts rendus en PV pendant 30 s.", "buff_lifesteal", 0.20, 30_000,
        context = "combat", value = 110
    ),
    ConsumableTemplate(
        "parchemin_critique", "Parchemin critique", "item/cons_scroll.png", "rare",
        "Dégâts critiques +30 % pendant 15 s.", "buff_crit_damage", 0.30, 15_000,
        context = "combat", value = 95
    ),
    ConsumableTemplate(
        "champignon_berserk", "Champignon berserk", "item/cons_mushroom_red.png", "rare",
        "ATQ +80 %, mais dégâts subis +30 % pendant 15 s.", "berserk", 0.80, 15_000,
        context = "combat", value = 100, secondary = 0.30
    ),
    ConsumableTemplate(
        "potion_hate", "Potion d'assaut", "item/i-haste.png", "rare",
        "VIT +60 % (ou ATQ +15 % si VIT au maximum) pendant 20 s.", "buff_vit_or_atk", 0.60, 20_000,
        context = "combat", value = 75, secondary = 0.15
    ),
    ConsumableTemplate(
        "potion_force", "Potion de force", "item/i-might.png", "uncommon",
        "ATQ +40 %, mais dégâts subis +20 % pendant 20 s.", "berserk", 0.40, 20_000,
        context = "combat", value = 65, secondary = 0.20
    ),
    ConsumableTemplate(
        "potion_regen", "Potion de régénération", "item/i-regeneration.png", "rare",
        "Régénération 1,5 % PV max/s pendant 20 s.", "buff_regen_pct", 0.015, 20_000,
        context = "combat", value = 90
    ),
    ConsumableTemplate(
        "viande_sechee", "Viande séchée", "item/beef_jerky.png", "common",
        "Rend 25 % des PV et 1 ration.", "heal_ration", 0.25,
        context = "both", value = 30, secondary = 1.0
    )
)

fun consumableById(id: String): ConsumableTemplate? = CONSUMABLES.firstOrNull { it.id == id }

/** Consommables qui rendent des PV (soin direct, élixir, herbe, pain, viande). */
fun isHealingConsumable(id: String): Boolean =
    consumableById(id)?.effect in setOf("heal_pct", "full_heal", "heal_ration", "heal_ferveur")

fun isCombatBuffConsumable(id: String): Boolean =
    consumableById(id) != null && !isHealingConsumable(id)

fun defaultConsumables(): Map<String, Int> = mapOf(
    "potion_soin" to 2,
    "herbe_lune" to 1
)

fun consumableContextLabel(context: String): String = when (context) {
    "combat" -> "COMBAT"
    "camp" -> "CAMP"
    else -> "CAMP & COMBAT"
}

/** Progression figée d'un serment tiré pour la journée. */
@Serializable
data class OathProgress(
    var id: String = "",
    var target: Int = 0,
    var progress: Int = 0,
    var claimed: Boolean = false
)

@Serializable
data class OathsState(
    // Champs v12 conservés pour migrer les sauvegardes existantes.
    var stepsClaimed: Boolean = false,
    var bossesClaimed: Boolean = false,
    var chestsClaimed: Boolean = false,
    var stepsTarget: Int = 3000,
    var bossesTarget: Int = 1,
    var chestsTarget: Int = 1,
    var perfectDayCounted: Boolean = false,
    /** Date de sélection du trio (AAAA-MM-JJ). */
    var date: String = "",
    /** Trois serments tirés pour la journée, cibles figées au tirage. */
    var selected: List<OathProgress> = emptyList(),
    /** Identifiants du trio précédent, pour éviter la répétition exacte. */
    var previousIds: List<String> = emptyList(),
    /** Vrai quand un serment de rencontre garantit une rencontre dans la journée. */
    var specialGuaranteed: Boolean = false
)

@Serializable
data class OfflineReport(
    val days: Int,
    val steps: Int,
    val distanceMeters: Int,
    val combats: Int = 0,
    val gold: Int = 0,
    val floors: Int = 0,
    val kills: Int = 0,
    val minutes: Int = 0,
    val stepsConsumed: Int = 0,
    val remainingSteps: Int = 0,
    val bosses: Int = 0,
    val levels: Int = 0,
    val chests: Int = 0,
    val reason: String = "",
    val special: Boolean = false,
    /** Vrai si la simulation s'est arrêtée au portail du gardien. */
    val stoppedOnBoss: Boolean = false,
    val defeated: Boolean = false,
    /** Nombre de défaites subies pendant la simulation (recul de 20 m chacune). */
    val defeats: Int = 0,
    /** Butin récupéré pendant la simulation : noms d'objets, consommables, rations, éclats. */
    val lootItems: List<String> = emptyList(),
    val consumables: Int = 0,
    val rations: Int = 0,
    val shards: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val acknowledgedAt: Long = 0L
)

/**
 * Photographie d'une victoire contre un gardien, affichée dans l'écran de
 * butin. Les récompenses sont déjà créditées quand ce résumé est créé ; il
 * reste en file jusqu'à ce que le joueur ferme l'écran.
 */
@Serializable
data class GuardianVictorySummary(
    val id: Long = 0L,
    val bossId: String = "",
    val bossName: String = "",
    val bossIcon: String = "",
    val clearedFloor: Int = 1,
    val resultingFloor: Int = 1,
    val bossLevel: Int = 1,
    val modifier: String = "",
    val smited: Boolean = false,
    val farm: Boolean = false,
    val farmRewardCapReached: Boolean = false,
    val gold: Int = 0,
    val xp: Int = 0,
    val levelBefore: Int = 1,
    val levelAfter: Int = 1,
    val shards: Int = 0,
    val rations: Int = 0,
    val shardsCapped: Boolean = false,
    val rationsCapped: Boolean = false,
    val item: Item? = null,
    val itemToStash: Boolean = false,
    val itemNew: Boolean = false,
    val consumables: Map<String, Int> = emptyMap(),
    val milestoneFloor: Int = 0,
    val milestoneGold: Int = 0,
    val milestoneShards: Int = 0,
    val firstVictory: Boolean = false,
    val ending: Boolean = false,
    /** Ordre d'apparition parmi les popups d'evenement. */
    val seq: Long = 0L
)

@Serializable
data class SpecialData(
    val type: String,
    val title: String,
    val text: String,
    val acceptLabel: String,
    val refuseLabel: String = "PASSER",
    val goldCost: Int = 0,
    val shardCost: Int = 0,
    val rationCost: Int = 0,
    val offer: Item? = null,
    val rewardText: String = "",
    /** Ordre d'apparition parmi les popups d'evenement. */
    val seq: Long = 0L
)

@Serializable
data class ChestData(
    var type: String,
    var quota: Int,
    var progress: Double = 0.0,
    var goldMin: Int,
    var goldMax: Int,
    var rarity: String = "uncommon",
    var expiresAt: Long = 0L,
    var expiryNotified: Boolean = false,
    /** Ordre d'apparition parmi les popups d'evenement. */
    var seq: Long = 0L
)

/** Dernier coup porté, pour l'affichage (événement transitoire). */
@Serializable
data class HitEvent(
    val seq: Long,
    val damage: Int,
    val crit: Boolean,
    val onEnemy: Boolean,
    val at: Long
)

@Serializable
data class GameState(
    var version: Int = SAVE_VERSION,
    var floor: Int = 1,
    var distance: Double = 0.0,
    var nextFight: Int = 10,
    var day: String = "",
    var stepsToday: Int = 0,
    var processedSteps: Int = 0,
    /** Pas déjà consommés par les simulations hors ligne aujourd'hui (plafond 30 %). */
    var offlineStepsToday: Int = 0,
    var stepBank: Double = 0.0,
    var gold: Int = 120,
    var rations: Int = 3,
    var shards: Int = 1,
    var genRations: Int = 0,
    var genShards: Int = 0,
    var ferveur: Int = 0,
    var level: Int = 1,
    var xp: Int = 0,
    var hp: Double = 204.0,
    var upgrades: Upgrades = Upgrades(),
    var equipment: List<Item> = defaultEquipment(),
    var inventory: List<Item> = defaultInventory(),
    var journal: List<JournalEntry> = defaultJournal(),
    var mode: String = "walk",
    var fight: FightData? = null,
    var pendingBoss: FightData? = null,
    var bossPity: Double = 0.0,
    var tenacity: TenacityState = TenacityState(),
    var bossRerolled: Boolean = false,
    var campInvested: Int = 0,
    var chest: ChestData? = null,
    /** Or du dernier coffre ouvert, pour le toast (non sérialisé). */
    @Transient var chestFlashGold: Int = 0,
    var farmKills: Int = 0,
    var farmWaitMs: Double = 0.0,
    var bossBlessing: Double = 0.0,
    var bosses: Int = 0,
    var retreats: Int = 0,
    var lastSync: Long = 0L,
    var lastAdded: Int = 0,
    var lastError: String = "",
    var lastSyncSource: String = "",
    /**
     * Date de la première synchronisation de pas (AAAA-MM-JJ). Le rattrapage
     * d'historique ne remonte jamais avant cette date : la première connexion
     * ne crédite que la journée en cours.
     */
    var historyStart: String = "",
    var stepLedger: Map<String, Int> = emptyMap(),
    var offlineReport: OfflineReport? = null,
    /** Victoires de gardiens en attente de fermeture de l'écran de butin (FIFO). */
    var guardianVictoryQueue: List<GuardianVictorySummary> = emptyList(),
    /** Compteur monotone pour ordonner les popups d'evenements de marche. */
    var eventSeq: Long = 0L,
    /** Sequence du portail du gardien courant, utilisee par la file des popups. */
    var gateSeq: Long = 0L,
    var bossesToday: Int = 0,
    var smitesToday: Int = 0,
    var farmBossesToday: Int = 0,
    var chestsToday: Int = 0,
    /** Compteurs journaliers des serments, remis à zéro par ensureDay. */
    var killsToday: Int = 0,
    var elitesToday: Int = 0,
    var fusionsToday: Int = 0,
    var upgradesToday: Int = 0,
    var huntsToday: Int = 0,
    var specialsToday: Int = 0,
    var goldEarnedToday: Int = 0,
    var goldSpentToday: Int = 0,
    var restsToday: Int = 0,
    var floorsGainedToday: Int = 0,
    var creaturesDiscoveredToday: Int = 0,
    var setPiecesFoundToday: Int = 0,
    var oaths: OathsState = OathsState(),
    var chestQueue: List<ChestData> = emptyList(),
    var stash: List<Item> = emptyList(),
    var special: SpecialData? = null,
    /** Chasse en cours, ou null sur le sentier. */
    var hunt: HuntState? = null,
    var annexCleared: Set<String> = emptySet(),
    var annexActive: String? = null,
    var annexStep: Int = 0,
    var freeRestDay: String = "",
    var freeRestUses: Int = 0,
    /**
     * Horloge de jeu logique : avance uniquement avec les ticks et la
     * simulation d'absence. Les buffs, cooldowns de soin et la ferveur
     * l'utilisent pour que pause, camp et menus gèlent réellement le temps.
     */
    var gameClockMs: Long = 0L,
    var lastStepAt: Long = 0L,
    var lastActiveAt: Long = 0L,
    var ferveurDecayMs: Double = 0.0,
    var ferveurDecayAt: Long = 0L,
    var totalSteps: Int = 0,
    var kills: Int = 0,
    var telemetry: BalanceTelemetry = BalanceTelemetry(),
    var endingSeen: Boolean = false,
    var endingPending: Boolean = false,
    /** Bilan figé capturé à la victoire du palier 500, réutilisé par le rejeu. */
    var endingSnapshot: EndingSnapshot? = null,
    /** Cartes de chapitre déjà lues (actes, boss, cap 100), pour ne les montrer qu'une fois. */
    var chapterCardsSeen: Set<String> = emptySet(),
    var mobsSinceRare: Int = 0,
    var bossesSinceSet: Int = 0,
    var lootSinceUnidentified: Int = 0,
    var chestsOpened: Int = 0,
    var goldEarned: Int = 0,
    var legend: List<JournalEntry> = emptyList(),
    var bestiary: Map<String, Int> = emptyMap(),
    var bossKills: Map<String, Int> = emptyMap(),
    /** Biome, palier et niveau de la première victoire sur un monstre, par nom. */
    var firstSeen: Map<String, FirstSeen> = emptyMap(),
    /** Biome, palier et niveau de la première victoire sur un gardien, par nom. */
    var bossFirstSeen: Map<String, FirstSeen> = emptyMap(),
    var discoveredItems: List<String> = emptyList(),
    /**
     * Collection permanente des ensembles : nom d'ensemble → slots découverts.
     * Une pièce reste acquise même si elle est vendue, démontée ou échangée.
     */
    var setPiecesDiscovered: Map<String, List<String>> = emptyMap(),
    var holdFloor: Boolean = false,
    var weeklySteps: Int = 0,
    var weekKey: String = "",
    var streak: Int = 0,
    var lastActiveDay: String = "",
    /** Suivi des exploits : identifiant → date de déblocage (0 = avant le suivi). */
    var achievements: Map<String, Long> = emptyMap(),
    var achievementsBackfilled: Boolean = false,
    var elitesKilled: Int = 0,
    var floorsSinceRetreat: Int = 0,
    var totalSmites: Int = 0,
    var bossWinLowHp: Int = 0,
    var bossWinNoPotion: Int = 0,
    var bossWinNoRation: Int = 0,
    var bossWinNoConsumable: Int = 0,
    var bossWinUnderlevel: Int = 0,
    var bossWinUnder10s: Boolean = false,
    var bossWinNoWeapon: Boolean = false,
    var oneHpWin: Boolean = false,
    var raritiesSeen: Set<String> = emptySet(),
    var legendaryDrops: Int = 0,
    var shieldsFound: Set<String> = emptySet(),
    var maxFusionLevel: Int = 0,
    var itemMaxLevelReached: Boolean = false,
    var upgradesTotal: Int = 0,
    var huntsCompleted: Int = 0,
    var specialsResolved: Int = 0,
    var specialTypesSeen: Set<String> = emptySet(),
    var floorsNoPotion: Int = 0,
    var floorsNoRation: Int = 0,
    var oathsCompleted: Int = 0,
    /** Réussites par serment suivies à partir de la sauvegarde v16 (détail historique non reconstituable). */
    var oathsCompletedById: Map<String, Int> = emptyMap(),
    var perfectDays: Int = 0,
    var maxDailySteps: Int = 0,
    var bestWeeklySteps: Int = 0,
    var consumables: Map<String, Int> = defaultConsumables(),
    var buffs: List<Buff> = emptyList(),
    /** Compteur monotone des coups, même après nettoyage de la liste (non sérialisé). */
    @Transient var hitSeq: Long = 0L,
    /** Derniers coups portés, pour l'affichage (non sérialisé). */
    @Transient var recentHits: List<HitEvent> = emptyList(),
    /** Résultat de Chasse à afficher une fois (non sérialisé). */
    @Transient var huntResult: HuntResult? = null,
    /**
     * Vainqueur du dernier combat, pour distinguer une victoire d'une défaite
     * dans la scène sans dépendre du compteur de replis (non sérialisé).
     */
    @Transient var lastFightWon: Boolean? = null
)

data class Stats(
    val atk: Int,
    val maxHp: Int,
    val vit: Double,
    val crit: Int,
    val regen: Double,
    val lifesteal: Double = 0.0,
    val damageReduction: Double = 0.0,
    val critDamage: Double = 0.0,
    val bossDamage: Double = 0.0,
    val damageTaken: Double = 0.0
) {
    val attackSpeed: Double get() = vit
    val power: Int
        get() = (atk * 2 + maxHp / 4.0 + vit * 20 + crit + regen * 10).roundToInt()
}

data class GuardianPreview(
    val floor: Int = 1,
    val maxHp: Double = 0.0,
    val baseHp: Double = 0.0,
    val hpPower: Double = 1.0,
    val atkPower: Double = 1.0,
    val dpsRatio: Double = 0.0,
    val estimatedTtk: Double = 0.0,
    val effectiveDps: Double = 0.0
)

data class ItemImpact(
    val before: Stats,
    val after: Stats,
    val guardianTtkBefore: Double = 0.0,
    val guardianTtkAfter: Double = 0.0,
    val ehpBefore: Double = 0.0,
    val ehpAfter: Double = 0.0,
    /** Identifiants stables des stats de l'objet déjà au cap : crit, vit, boss_damage, etc. */
    val capWarnings: List<String> = emptyList()
)

data class MobTemplate(
    val name: String,
    val icon: String,
    val hpMult: Double = 1.0,
    val atkMult: Double = 1.0,
    val intervalMult: Double = 1.0
) {
    /** Identifiant stable, indépendant de la langue et du nom affiché. */
    val id: String get() = icon.substringAfterLast('/').substringBeforeLast('.')
}

data class BossTemplate(val name: String, val icon: String) {
    /** Identifiant stable, indépendant de la langue et du nom affiché. */
    val id: String get() = icon.substringAfterLast('/').substringBeforeLast('.')
}

data class MobPool(
    val easy: List<MobTemplate>,
    val mid: List<MobTemplate>,
    val hard: List<MobTemplate>,
    val bosses: List<BossTemplate>
)

data class BiomeDefinition(
    val key: String,
    val name: String,
    val fromFloor: Int,
    val title: String
)

// Généré depuis docs/planche-500-v2 : 40 biomes, 8 créatures + 4 gardiens.
val EXTENSION_BIOMES = listOf(
    BiomeDefinition("marais_putride", "MARAIS PUTRIDE", 101, "Marcheur de Marais putride"),
    BiomeDefinition("hauts_fonds", "HAUTS-FONDS", 111, "Marcheur de Hauts-fonds"),
    BiomeDefinition("nid_de_serpents", "NID DE SERPENTS", 121, "Marcheur de Nid de serpents"),
    BiomeDefinition("nid_d_araignees", "NID D'ARAIGNÉES", 131, "Marcheur de Nid d'araignées"),
    BiomeDefinition("fosses_de_vase", "FOSSES DE VASE", 141, "Marcheur de Fosses de vase"),
    BiomeDefinition("cavernes_fongiques", "CAVERNES FONGIQUES", 151, "Marcheur de Cavernes fongiques"),
    BiomeDefinition("ruche", "RUCHE", 161, "Marcheur de Ruche"),
    BiomeDefinition("jungle_de_lianes", "JUNGLE DE LIANES", 171, "Marcheur de Jungle de lianes"),
    BiomeDefinition("ossuaire", "OSSUAIRE", 181, "Marcheur de Ossuaire"),
    BiomeDefinition("cathedrale_des_marees", "CATHÉDRALE DES MARÉES", 191, "Marcheur de Cathédrale des marées"),
    BiomeDefinition("glaciers", "GLACIERS", 201, "Marcheur de Glaciers"),
    BiomeDefinition("volcan", "VOLCAN", 211, "Marcheur de Volcan"),
    BiomeDefinition("cavernes_de_cristal", "CAVERNES DE CRISTAL", 221, "Marcheur de Cavernes de cristal"),
    BiomeDefinition("mechanopolis", "MECHANOPOLIS", 231, "Marcheur de Mechanopolis"),
    BiomeDefinition("laboratoire_interdit", "LABORATOIRE INTERDIT", 241, "Marcheur de Laboratoire interdit"),
    BiomeDefinition("coffres_forts", "COFFRES-FORTS", 251, "Marcheur de Coffres-forts"),
    BiomeDefinition("tombes_royales", "TOMBES ROYALES", 261, "Marcheur de Tombes royales"),
    BiomeDefinition("desert_de_verre", "DÉSERT DE VERRE", 271, "Marcheur de Désert de verre"),
    BiomeDefinition("cite_celeste", "CITÉ CÉLESTE", 281, "Marcheur de Cité céleste"),
    BiomeDefinition("ziggurat", "ZIGGURAT", 291, "Marcheur de Ziggurat"),
    BiomeDefinition("dis_cite_de_fer", "DIS, CITÉ DE FER", 301, "Marcheur de Dis, cité de fer"),
    BiomeDefinition("gehenna", "GEHENNA", 311, "Marcheur de Gehenna"),
    BiomeDefinition("cocytus", "COCYTUS", 321, "Marcheur de Cocytus"),
    BiomeDefinition("tartarus", "TARTARUS", 331, "Marcheur de Tartarus"),
    BiomeDefinition("pandemonium", "PANDÉMONIUM", 341, "Marcheur de Pandémonium"),
    BiomeDefinition("chair_et_nerfs", "CHAIR ET NERFS", 351, "Marcheur de Chair et nerfs"),
    BiomeDefinition("braise_eternelle", "BRAISE ÉTERNELLE", 361, "Marcheur de Braise éternelle"),
    BiomeDefinition("trone_brise", "TRÔNE BRISÉ", 371, "Marcheur de Trône brisé"),
    BiomeDefinition("palais_des_miroirs", "PALAIS DES MIROIRS", 381, "Marcheur de Palais des miroirs"),
    BiomeDefinition("reve_fievreux", "RÊVE FIÉVREUX", 391, "Marcheur de Rêve fiévreux"),
    BiomeDefinition("horloge_de_sable", "HORLOGE DE SABLE", 401, "Marcheur de Horloge de sable"),
    BiomeDefinition("cite_de_cuivre", "CITÉ DE CUIVRE", 411, "Marcheur de Cité de cuivre"),
    BiomeDefinition("vide", "VIDE", 421, "Marcheur de Vide"),
    BiomeDefinition("foret_petrifiee", "FORÊT PÉTRIFIÉE", 431, "Marcheur de Forêt pétrifiée"),
    BiomeDefinition("jardin_d_os", "JARDIN D'OS", 441, "Marcheur de Jardin d'os"),
    BiomeDefinition("necropole_de_sel", "NÉCROPOLE DE SEL", 451, "Marcheur de Nécropole de sel"),
    BiomeDefinition("bibliotheque_noyee", "BIBLIOTHÈQUE NOYÉE", 461, "Marcheur de Bibliothèque noyée"),
    BiomeDefinition("noyau_abyssal", "NOYAU ABYSSAL", 471, "Marcheur de Noyau abyssal"),
    BiomeDefinition("cathedrale_de_cendre", "CATHÉDRALE DE CENDRE", 481, "Marcheur de Cathédrale de cendre"),
    BiomeDefinition("trone_de_l_ultra", "TRÔNE DE L'ULTRA", 491, "Marcheur de Trône de l'Ultra")
)

val EXTENSION_POOLS = mapOf(
    "marais_putride" to MobPool(
        easy = listOf(
            MobTemplate("Alligator", "mon/alligator.png"),
            MobTemplate("Alligator baby", "mon/alligator_baby.png"),
            MobTemplate("Alligator snapping tortue", "mon/alligator_snapping_turtle.png"),
            MobTemplate("Blink grenouille", "mon/blink_frog.png")
        ),
        mid = listOf(
            MobTemplate("Crocodile", "mon/crocodile.png"),
            MobTemplate("Éléphant limace", "mon/elephant_slug.png")
        ),
        hard = listOf(
            MobTemplate("Géant crapaud", "mon/giant_toad.png"),
            MobTemplate("Épineux grenouille", "mon/spiny_frog.png")
        ),
        bosses = listOf(
            BossTemplate("Alligator snapping tortue shell", "mon/alligator_snapping_turtle_shell.png"),
            BossTemplate("Géant sangsue", "mon/giant_leech.png"),
            BossTemplate("Géant limace", "mon/giant_slug.png"),
            BossTemplate("Géant escargot", "mon/giant_snail.png")
        )
    ),
    "hauts_fonds" to MobPool(
        easy = listOf(
            MobTemplate("Feu crabe", "mon/fire_crab.png"),
            MobTemplate("Lave poisson", "mon/lava_fish.png"),
            MobTemplate("Homme-poisson", "mon/merfolk.png"),
            MobTemplate("Homme-poisson aquamancer", "mon/merfolk_aquamancer.png")
        ),
        mid = listOf(
            MobTemplate("Homme-poisson avatar", "mon/merfolk_avatar.png"),
            MobTemplate("Homme-poisson fighter", "mon/merfolk_fighter.png")
        ),
        hard = listOf(
            MobTemplate("Homme-poisson impaler", "mon/merfolk_impaler.png"),
            MobTemplate("Homme-poisson javelineer", "mon/merfolk_javelineer.png")
        ),
        bosses = listOf(
            BossTemplate("Grand poisson", "mon/big_fish.png"),
            BossTemplate("Electric anguille", "mon/electric_eel.png"),
            BossTemplate("Kraken head", "mon/kraken_head.png"),
            BossTemplate("Snapping tortue shell", "mon/snapping_turtle_shell.png")
        )
    ),
    "nid_de_serpents" to MobPool(
        easy = listOf(
            MobTemplate("Mamba noir", "mon/black_mamba.png"),
            MobTemplate("Serpent gris", "mon/grey_snake.png"),
            MobTemplate("Lave serpent", "mon/lava_snake.png"),
            MobTemplate("Mana vipère", "mon/mana_viper.png")
        ),
        mid = listOf(
            MobTemplate("Naga mage", "mon/naga_mage.png"),
            MobTemplate("Naga ritualiste", "mon/naga_ritualist.png")
        ),
        hard = listOf(
            MobTemplate("Naga tireur d'élite", "mon/naga_sharpshooter.png"),
            MobTemplate("Naga guerrier", "mon/naga_warrior.png")
        ),
        bosses = listOf(
            BossTemplate("Anaconda", "mon/anaconda.png"),
            BossTemplate("Ball python", "mon/ball_python.png"),
            BossTemplate("Gardien naga", "mon/guardian_naga.png"),
            BossTemplate("Shock serpent", "mon/shock_serpent.png")
        )
    ),
    "nid_d_araignees" to MobPool(
        easy = listOf(
            MobTemplate("Foreur scarabée", "mon/boring_beetle.png"),
            MobTemplate("Papillon de nuit de wrath", "mon/moth_of_wrath.png"),
            MobTemplate("Guêpe rouge", "mon/red_wasp.png"),
            MobTemplate("Redback", "mon/redback.png")
        ),
        mid = listOf(
            MobTemplate("Tarantella", "mon/tarantella.png"),
            MobTemplate("Trapdoor araignée", "mon/trapdoor_spider.png")
        ),
        hard = listOf(
            MobTemplate("Loup araignée", "mon/wolf_spider.png"),
            MobTemplate("Jaune guêpe", "mon/yellow_wasp.png")
        ),
        bosses = listOf(
            BossTemplate("Éléphant démoniaque", "mon/elephant_demonic.png"),
            BossTemplate("Géant fourmi", "mon/giant_ant.png"),
            BossTemplate("Géant scarabée", "mon/giant_beetle.png"),
            BossTemplate("Géant mille-pattes", "mon/giant_centipede.png")
        )
    ),
    "fosses_de_vase" to MobPool(
        easy = listOf(
            MobTemplate("Acid blob", "mon/acid_blob.png"),
            MobTemplate("Vipère", "mon/adder.png"),
            MobTemplate("Ours", "mon/bear.png"),
            MobTemplate("Mouton noir", "mon/black_sheep.png")
        ),
        mid = listOf(
            MobTemplate("Ver cérébral", "mon/brain_worm.png"),
            MobTemplate("Ooze brun", "mon/brown_ooze.png")
        ),
        hard = listOf(
            MobTemplate("Catoblepas", "mon/catoblepas.png"),
            MobTemplate("Royal jelly", "mon/royal_jelly.png")
        ),
        bosses = listOf(
            BossTemplate("Géant amoeba", "mon/giant_amoeba.png"),
            BossTemplate("Géant chauve-souris", "mon/giant_bat.png"),
            BossTemplate("Géant blowfly", "mon/giant_blowfly.png"),
            BossTemplate("Géant spore", "mon/giant_spore.png")
        )
    ),
    "cavernes_fongiques" to MobPool(
        easy = listOf(
            MobTemplate("Géant mite", "mon/giant_mite.png"),
            MobTemplate("Géant moustique", "mon/giant_mosquito.png"),
            MobTemplate("Géant scorpion", "mon/giant_scorpion.png"),
            MobTemplate("Hyperactive ballistomycète", "mon/hyperactive_ballistomycete.png")
        ),
        mid = listOf(
            MobTemplate("Oklob plante", "mon/oklob_plant.png"),
            MobTemplate("Plante", "mon/plant.png")
        ),
        hard = listOf(
            MobTemplate("Plante crypt", "mon/plant_crypt.png"),
            MobTemplate("Épine lotus", "mon/thorn_lotus.png")
        ),
        bosses = listOf(
            BossTemplate("Des profondeurs elfe demonologist", "mon/deep_elf_demonologist.png"),
            BossTemplate("Demonspawn", "mon/demonspawn.png"),
            BossTemplate("Géant firefly", "mon/giant_firefly.png"),
            BossTemplate("Plante démoniaque", "mon/plant_demonic.png")
        )
    ),
    "ruche" to MobPool(
        easy = listOf(
            MobTemplate("Bumblebee", "mon/bumblebee.png"),
            MobTemplate("Papillon", "mon/butterfly.png"),
            MobTemplate("Papillon I", "mon/butterfly_1.png"),
            MobTemplate("Papillon 10", "mon/butterfly_10.png")
        ),
        mid = listOf(
            MobTemplate("Papillon II", "mon/butterfly_2.png"),
            MobTemplate("Papillon III", "mon/butterfly_3.png")
        ),
        hard = listOf(
            MobTemplate("Papillon IV", "mon/butterfly_4.png"),
            MobTemplate("Papillon V", "mon/butterfly_5.png")
        ),
        bosses = listOf(
            BossTemplate("Killer abeille larva", "mon/killer_bee_larva.png"),
            BossTemplate("Reine fourmi", "mon/queen_ant.png"),
            BossTemplate("Soldat fourmi", "mon/soldier_ant.png"),
            BossTemplate("Ouvrier fourmi", "mon/worker_ant.png")
        )
    ),
    "jungle_de_lianes" to MobPool(
        easy = listOf(
            MobTemplate("Basilic", "mon/basilisk.png"),
            MobTemplate("Caustic shrike", "mon/caustic_shrike.png"),
            MobTemplate("Éléphant", "mon/elephant.png"),
            MobTemplate("Éléphant sinistre", "mon/elephant_dire.png")
        ),
        mid = listOf(
            MobTemplate("Sea serpent", "mon/sea_snake.png"),
            MobTemplate("Petit serpent", "mon/small_snake.png")
        ),
        hard = listOf(
            MobTemplate("Serpent", "mon/snake.png"),
            MobTemplate("Jaune serpent", "mon/yellow_snake.png")
        ),
        bosses = listOf(
            BossTemplate("Géant gecko", "mon/giant_gecko.png"),
            BossTemplate("Géant goldfish", "mon/giant_goldfish.png"),
            BossTemplate("Géant lézard", "mon/giant_lizard.png"),
            BossTemplate("Géant triton", "mon/giant_newt.png")
        )
    ),
    "ossuaire" to MobPool(
        easy = listOf(
            MobTemplate("Curse crâne", "mon/curse_skull.png"),
            MobTemplate("Squelette de hydre I", "mon/skeleton_hydra_1.png"),
            MobTemplate("Squelette de hydre II", "mon/skeleton_hydra_2.png"),
            MobTemplate("Squelette de hydre III", "mon/skeleton_hydra_3.png")
        ),
        mid = listOf(
            MobTemplate("Squelette de hydre IV", "mon/skeleton_hydra_4.png"),
            MobTemplate("Squelette de hydre V", "mon/skeleton_hydra_5.png")
        ),
        hard = listOf(
            MobTemplate("Zonguldrok liche I", "mon/zonguldrok_lich_1.png"),
            MobTemplate("Zonguldrok liche II", "mon/zonguldrok_lich_2.png")
        ),
        bosses = listOf(
            BossTemplate("Grand momie", "mon/greater_mummy.png"),
            BossTemplate("Gardien momie", "mon/guardian_mummy.png"),
            BossTemplate("Momie", "mon/mummy.png"),
            BossTemplate("Momie prêtre", "mon/mummy_priest.png")
        )
    ),
    "cathedrale_des_marees" to MobPool(
        easy = listOf(
            MobTemplate("Gila monster", "mon/gila_monster.png"),
            MobTemplate("Grizzly ours", "mon/grizzly_bear.png"),
            MobTemplate("Porc", "mon/hog.png"),
            MobTemplate("Chien de chasse", "mon/hound.png")
        ),
        mid = listOf(
            MobTemplate("Iguana", "mon/iguana.png"),
            MobTemplate("Chacal", "mon/jackal.png")
        ),
        hard = listOf(
            MobTemplate("Jellyfish", "mon/jellyfish.png"),
            MobTemplate("Sirène des abysses", "mon/mermaid_abyss.png")
        ),
        bosses = listOf(
            BossTemplate("Yak mort", "mon/death_yak.png"),
            BossTemplate("Sacré swine", "mon/holy_swine.png"),
            BossTemplate("Homme-poisson plain", "mon/merfolk_plain.png"),
            BossTemplate("Sirène", "mon/siren.png")
        )
    ),
    "glaciers" to MobPool(
        easy = listOf(
            MobTemplate("Ettin", "mon/ettin.png"),
            MobTemplate("Géant orange brain", "mon/giant_orange_brain.png"),
            MobTemplate("Hill géant", "mon/hill_giant.png"),
            MobTemplate("Kobold demonologist", "mon/kobold_demonologist.png")
        ),
        mid = listOf(
            MobTemplate("Minotaure", "mon/minotaur.png"),
            MobTemplate("Moon troll", "mon/moon_troll.png")
        ),
        hard = listOf(
            MobTemplate("Ogre mage", "mon/ogre_mage.png"),
            MobTemplate("Orc warlord", "mon/orc_warlord.png")
        ),
        bosses = listOf(
            BossTemplate("Cyclope", "mon/cyclops.png"),
            BossTemplate("Des profondeurs troll berserker", "mon/deep_troll_berserker.png"),
            BossTemplate("Des profondeurs troll terre mage", "mon/deep_troll_earth_mage.png"),
            BossTemplate("Des profondeurs troll chaman", "mon/deep_troll_shaman.png")
        )
    ),
    "volcan" to MobPool(
        easy = listOf(
            MobTemplate("Sacré dragon", "mon/holy_dragon.png"),
            MobTemplate("Fer dragon", "mon/iron_dragon.png"),
            MobTemplate("Komodo dragon", "mon/komodo_dragon.png"),
            MobTemplate("Mottled dragon", "mon/mottled_dragon.png")
        ),
        mid = listOf(
            MobTemplate("Orange démon", "mon/orange_demon.png"),
            MobTemplate("Pandémonium démon", "mon/pandemonium_demon.png")
        ),
        hard = listOf(
            MobTemplate("Ombre démon", "mon/shadow_demon.png"),
            MobTemplate("Simulacre de dragon", "mon/simulacrum_dragon.png")
        ),
        bosses = listOf(
            BossTemplate("Dragon", "mon/dragon.png"),
            BossTemplate("Eastern dragon", "mon/eastern_dragon.png"),
            BossTemplate("Feu drake", "mon/fire_drake.png"),
            BossTemplate("Dragon doré", "mon/golden_dragon.png")
        )
    ),
    "cavernes_de_cristal" to MobPool(
        easy = listOf(
            MobTemplate("Terre elemental", "mon/earth_elemental.png"),
            MobTemplate("Electric golem", "mon/electric_golem.png"),
            MobTemplate("Chair golem", "mon/flesh_golem.png"),
            MobTemplate("Orange cristal statue", "mon/orange_crystal_statue.png")
        ),
        mid = listOf(
            MobTemplate("Pierre golem", "mon/stone_golem.png"),
            MobTemplate("Toenail golem", "mon/toenail_golem.png")
        ),
        hard = listOf(
            MobTemplate("Eau elemental", "mon/water_elemental.png"),
            MobTemplate("Bois golem", "mon/wood_golem.png")
        ),
        bosses = listOf(
            BossTemplate("Air elemental", "mon/air_elemental.png"),
            BossTemplate("Argile golem", "mon/clay_golem.png"),
            BossTemplate("Cristal golem", "mon/crystal_golem.png"),
            BossTemplate("Orbe gardien", "mon/orb_guardian.png")
        )
    ),
    "mechanopolis" to MobPool(
        easy = listOf(
            MobTemplate("Air elementalist statue", "mon/air_elementalist_statue.png"),
            MobTemplate("Terre elementalist statue", "mon/earth_elementalist_statue.png"),
            MobTemplate("Feu elementalist statue", "mon/fire_elementalist_statue.png"),
            MobTemplate("Feu géant", "mon/fire_giant.png")
        ),
        mid = listOf(
            MobTemplate("Métal gargouille", "mon/metal_gargoyle.png"),
            MobTemplate("Pierre géant", "mon/stone_giant.png")
        ),
        hard = listOf(
            MobTemplate("Titan", "mon/titan.png"),
            MobTemplate("Two à deux têtes ogre", "mon/two_headed_ogre.png")
        ),
        bosses = listOf(
            BossTemplate("Orbe de d'electricity", "mon/orb_of_electricity.png"),
            BossTemplate("Orbe de feu", "mon/orb_of_fire.png"),
            BossTemplate("Orbe de glace", "mon/orb_of_ice.png"),
            BossTemplate("Orbe araignée", "mon/orb_spider.png")
        )
    ),
    "laboratoire_interdit" to MobPool(
        easy = listOf(
            MobTemplate("Anubis garde", "mon/anubis_guard.png"),
            MobTemplate("Ball foudre", "mon/ball_lightning.png"),
            MobTemplate("Bloc de glace", "mon/block_of_ice.png"),
            MobTemplate("Bloc de glace II", "mon/block_of_ice_2.png")
        ),
        mid = listOf(
            MobTemplate("Centaure guerrier", "mon/centaur_warrior.png"),
            MobTemplate("Chilling statue", "mon/chilling_statue.png")
        ),
        hard = listOf(
            MobTemplate("Chevalier mort", "mon/death_knight.png"),
            MobTemplate("Des profondeurs nain artificier", "mon/deep_dwarf_artificer.png")
        ),
        bosses = listOf(
            BossTemplate("Des profondeurs elfe maître archer", "mon/deep_elf_master_archer.png"),
            BossTemplate("Rock troll", "mon/rock_troll.png"),
            BossTemplate("Troll", "mon/troll.png"),
            BossTemplate("Eau elementalist statue", "mon/water_elementalist_statue.png")
        )
    ),
    "coffres_forts" to MobPool(
        easy = listOf(
            MobTemplate("Des profondeurs nain berserker", "mon/deep_dwarf_berserker.png"),
            MobTemplate("Des profondeurs elfe conjurateur", "mon/deep_elf_conjurer.png"),
            MobTemplate("Des profondeurs elfe mort mage", "mon/deep_elf_death_mage.png"),
            MobTemplate("Des profondeurs elfe grand prêtre", "mon/deep_elf_high_priest.png")
        ),
        mid = listOf(
            MobTemplate("Des profondeurs elfe chevalier", "mon/deep_elf_knight.png"),
            MobTemplate("Des profondeurs elfe mage", "mon/deep_elf_mage.png")
        ),
        hard = listOf(
            MobTemplate("Des profondeurs elfe prêtre", "mon/deep_elf_priest.png"),
            MobTemplate("Des profondeurs elfe soldat", "mon/deep_elf_soldier.png")
        ),
        bosses = listOf(
            BossTemplate("Des profondeurs nain mort chevalier", "mon/deep_dwarf_death_knight.png"),
            BossTemplate("Coffre garde", "mon/vault_guard.png"),
            BossTemplate("Coffre sentinelle", "mon/vault_sentinel.png"),
            BossTemplate("Coffre gardien", "mon/vault_warden.png")
        )
    ),
    "tombes_royales" to MobPool(
        easy = listOf(
            MobTemplate("Rock troll moine fantôme", "mon/rock_troll_monk_ghost.png"),
            MobTemplate("Ombre spectre", "mon/shadow_wraith.png"),
            MobTemplate("Simulacre de drake", "mon/simulacrum_drake.png"),
            MobTemplate("Simulacre de hydre I", "mon/simulacrum_hydra_1.png")
        ),
        mid = listOf(
            MobTemplate("Simulacre de hydre II", "mon/simulacrum_hydra_2.png"),
            MobTemplate("Simulacre de hydre III", "mon/simulacrum_hydra_3.png")
        ),
        hard = listOf(
            MobTemplate("Simulacre de hydre IV", "mon/simulacrum_hydra_4.png"),
            MobTemplate("Simulacre de hydre V", "mon/simulacrum_hydra_5.png")
        ),
        bosses = listOf(
            BossTemplate("Demonspawn moine fantôme", "mon/demonspawn_monk_ghost.png"),
            BossTemplate("Glaçant spectre", "mon/freezing_wraith.png"),
            BossTemplate("Fer troll moine fantôme", "mon/iron_troll_monk_ghost.png"),
            BossTemplate("Wight roi", "mon/wight_king.png")
        )
    ),
    "desert_de_verre" to MobPool(
        easy = listOf(
            MobTemplate("Quokka", "mon/quokka.png"),
            MobTemplate("Rat", "mon/rat.png"),
            MobTemplate("Rock ver", "mon/rock_worm.png"),
            MobTemplate("Requin", "mon/shark.png")
        ),
        mid = listOf(
            MobTemplate("Mouton", "mon/sheep.png"),
            MobTemplate("Snapping tortue", "mon/snapping_turtle.png")
        ),
        hard = listOf(
            MobTemplate("Épineux ver", "mon/spiny_worm.png"),
            MobTemplate("Swamp ver", "mon/swamp_worm.png")
        ),
        bosses = listOf(
            BossTemplate("Rat vert", "mon/green_rat.png"),
            BossTemplate("Rat gris", "mon/grey_rat.png"),
            BossTemplate("Naga guerrier unique", "mon/naga_warrior_unique.png"),
            BossTemplate("Orange rat", "mon/orange_rat.png")
        )
    ),
    "cite_celeste" to MobPool(
        easy = listOf(
            MobTemplate("Centaure paladin", "mon/centaur_paladin.png"),
            MobTemplate("Daeva", "mon/daeva.png"),
            MobTemplate("Forest drake", "mon/forest_drake.png"),
            MobTemplate("Hydre I", "mon/hydra_1.png")
        ),
        mid = listOf(
            MobTemplate("Hydre II", "mon/hydra_2.png"),
            MobTemplate("Hydre III", "mon/hydra_3.png")
        ),
        hard = listOf(
            MobTemplate("Ophan", "mon/ophan.png"),
            MobTemplate("Paladin", "mon/paladin.png")
        ),
        bosses = listOf(
            BossTemplate("Ange", "mon/angel.png"),
            BossTemplate("Ange mace", "mon/angel_mace.png"),
            BossTemplate("Chérubin", "mon/cherub.png"),
            BossTemplate("Drake mort", "mon/death_drake.png")
        )
    ),
    "ziggurat" to MobPool(
        easy = listOf(
            MobTemplate("Spectre de hydre I", "mon/spectral_hydra_1.png"),
            MobTemplate("Spectre de hydre II", "mon/spectral_hydra_2.png"),
            MobTemplate("Spectre de hydre III", "mon/spectral_hydra_3.png"),
            MobTemplate("Spectre de hydre IV", "mon/spectral_hydra_4.png")
        ),
        mid = listOf(
            MobTemplate("Spectre de hydre V", "mon/spectral_hydra_5.png"),
            MobTemplate("Spectre de kraken", "mon/spectral_kraken.png")
        ),
        hard = listOf(
            MobTemplate("Vampire mage", "mon/vampire_mage.png"),
            MobTemplate("Spectre errant", "mon/wraith.png")
        ),
        bosses = listOf(
            BossTemplate("Simulacre de kraken", "mon/simulacrum_kraken.png"),
            BossTemplate("Squelette de dragon", "mon/skeleton_dragon.png"),
            BossTemplate("Spectre de dragon", "mon/spectral_dragon.png"),
            BossTemplate("Spectre de drake", "mon/spectral_drake.png")
        )
    ),
    "dis_cite_de_fer" to MobPool(
        easy = listOf(
            MobTemplate("Enfer chevalier", "mon/hell_knight.png"),
            MobTemplate("Enfer sorcier 100", "mon/hell_wizard_100.png"),
            MobTemplate("Enfer sorcier 50", "mon/hell_wizard_50.png"),
            MobTemplate("Enfer sorcier 75", "mon/hell_wizard_75.png")
        ),
        mid = listOf(
            MobTemplate("Diable rouge", "mon/red_devil.png"),
            MobTemplate("Putride diable", "mon/rotting_devil.png")
        ),
        hard = listOf(
            MobTemplate("Rust diable", "mon/rust_devil.png"),
            MobTemplate("Serpent de d'enfer", "mon/serpent_of_hell.png")
        ),
        bosses = listOf(
            BossTemplate("Diable bleu", "mon/blue_devil.png"),
            BossTemplate("Hairy diable", "mon/hairy_devil.png"),
            BossTemplate("Enfer porc", "mon/hell_hog.png"),
            BossTemplate("Fer diable", "mon/iron_devil.png")
        )
    ),
    "gehenna" to MobPool(
        easy = listOf(
            MobTemplate("Hellwing", "mon/hellwing.png"),
            MobTemplate("Hydre IV", "mon/hydra_4.png"),
            MobTemplate("Hydre V", "mon/hydra_5.png"),
            MobTemplate("Lernaean hydre", "mon/lernaean_hydra.png")
        ),
        mid = listOf(
            MobTemplate("Pit fiélon", "mon/pit_fiend.png"),
            MobTemplate("Ombre fiélon", "mon/shadow_fiend.png")
        ),
        hard = listOf(
            MobTemplate("Steam dragon", "mon/steam_dragon.png"),
            MobTemplate("Swamp dragon", "mon/swamp_dragon.png")
        ),
        bosses = listOf(
            BossTemplate("Cacodémon", "mon/cacodemon.png"),
            BossTemplate("Démoniaque crawler", "mon/demonic_crawler.png"),
            BossTemplate("Fiélon", "mon/fiend.png"),
            BossTemplate("Fumée démon", "mon/smoke_demon.png")
        )
    ),
    "cocytus" to MobPool(
        easy = listOf(
            MobTemplate("Abomination large", "mon/abomination_large.png"),
            MobTemplate("Abomination large I", "mon/abomination_large_1.png"),
            MobTemplate("Abomination large II", "mon/abomination_large_2.png"),
            MobTemplate("Abomination large III", "mon/abomination_large_3.png")
        ),
        mid = listOf(
            MobTemplate("Abomination large IV", "mon/abomination_large_4.png"),
            MobTemplate("Abomination large V", "mon/abomination_large_5.png")
        ),
        hard = listOf(
            MobTemplate("Abomination large VI", "mon/abomination_large_6.png"),
            MobTemplate("Zombi de ogre", "mon/zombie_ogre.png")
        ),
        bosses = listOf(
            BossTemplate("Glace fiélon", "mon/ice_fiend.png"),
            BossTemplate("Swamp drake", "mon/swamp_drake.png"),
            BossTemplate("Zombi de drake", "mon/zombie_drake.png"),
            BossTemplate("Zombi de kraken head", "mon/zombie_kraken_head.png")
        )
    ),
    "tartarus" to MobPool(
        easy = listOf(
            MobTemplate("Sun noir", "mon/black_sun.png"),
            MobTemplate("Blood saint", "mon/blood_saint.png"),
            MobTemplate("Bog body", "mon/bog_body.png"),
            MobTemplate("Chaos champion", "mon/chaos_champion.png")
        ),
        mid = listOf(
            MobTemplate("Chaos rejeton I", "mon/chaos_spawn_1.png"),
            MobTemplate("Chaos rejeton II", "mon/chaos_spawn_2.png")
        ),
        hard = listOf(
            MobTemplate("Cob mort", "mon/death_cob.png"),
            MobTemplate("Ombre", "mon/shadow.png")
        ),
        bosses = listOf(
            BossTemplate("Beast", "mon/beast.png"),
            BossTemplate("Mort bleu", "mon/blue_death.png"),
            BossTemplate("Chaos rejeton", "mon/chaos_spawn.png"),
            BossTemplate("Mort vert", "mon/green_death.png")
        )
    ),
    "pandemonium" to MobPool(
        easy = listOf(
            MobTemplate("Corrupter", "mon/corrupter.png"),
            MobTemplate("Curse toe", "mon/curse_toe.png"),
            MobTemplate("Dimme", "mon/dimme.png"),
            MobTemplate("Draconian moine fantôme", "mon/draconian_monk_ghost.png")
        ),
        mid = listOf(
            MobTemplate("Eidolon", "mon/eidolon.png"),
            MobTemplate("Flayed fantôme", "mon/flayed_ghost.png")
        ),
        hard = listOf(
            MobTemplate("Gelid", "mon/gelid.png"),
            MobTemplate("Fantôme papillon de nuit", "mon/ghost_moth.png")
        ),
        bosses = listOf(
            BossTemplate("Chaos rejeton III", "mon/chaos_spawn_3.png"),
            BossTemplate("Chaos rejeton IV", "mon/chaos_spawn_4.png"),
            BossTemplate("Chaos rejeton V", "mon/chaos_spawn_5.png"),
            BossTemplate("Cigotuvis monster", "mon/cigotuvis_monster.png")
        )
    ),
    "chair_et_nerfs" to MobPool(
        easy = listOf(
            MobTemplate("Putride", "mon/putrid.png"),
            MobTemplate("Squelette de chose hideuse", "mon/skeleton_ugly_thing.png"),
            MobTemplate("Hideux thing IV", "mon/ugly_thing_4.png"),
            MobTemplate("Hideux thing V", "mon/ugly_thing_5.png")
        ),
        mid = listOf(
            MobTemplate("Abomination", "mon/very_ugly_thing.png"),
            MobTemplate("Très hideux thing I", "mon/very_ugly_thing_1.png")
        ),
        hard = listOf(
            MobTemplate("Très hideux thing II", "mon/very_ugly_thing_2.png"),
            MobTemplate("Très hideux thing III", "mon/very_ugly_thing_3.png")
        ),
        bosses = listOf(
            BossTemplate("Chose hideuse", "mon/ugly_thing.png"),
            BossTemplate("Hideux thing I", "mon/ugly_thing_1.png"),
            BossTemplate("Hideux thing II", "mon/ugly_thing_2.png"),
            BossTemplate("Hideux thing III", "mon/ugly_thing_3.png")
        )
    ),
    "braise_eternelle" to MobPool(
        easy = listOf(
            MobTemplate("Azrael", "mon/azrael.png"),
            MobTemplate("Blork orc", "mon/blork_the_orc.png"),
            MobTemplate("Boris", "mon/boris.png"),
            MobTemplate("Chuck", "mon/chuck.png")
        ),
        mid = listOf(
            MobTemplate("Fou yiuf", "mon/crazy_yiuf.png"),
            MobTemplate("Dissolution", "mon/dissolution.png")
        ),
        hard = listOf(
            MobTemplate("Donald", "mon/donald.png"),
            MobTemplate("Duane", "mon/duane.png")
        ),
        bosses = listOf(
            BossTemplate("Agnes", "mon/agnes.png"),
            BossTemplate("Aizul", "mon/aizul.png"),
            BossTemplate("Norbert", "mon/norbert.png"),
            BossTemplate("Prince ribbit", "mon/prince_ribbit.png")
        )
    ),
    "trone_brise" to MobPool(
        easy = listOf(
            MobTemplate("Eustachio", "mon/eustachio.png"),
            MobTemplate("Fannar", "mon/fannar.png"),
            MobTemplate("Frances", "mon/frances.png"),
            MobTemplate("Frances male", "mon/frances_male.png")
        ),
        mid = listOf(
            MobTemplate("Francis", "mon/francis.png"),
            MobTemplate("Frederick", "mon/frederick.png")
        ),
        hard = listOf(
            MobTemplate("Gastronok", "mon/gastronok.png"),
            MobTemplate("Geryon", "mon/geryon.png")
        ),
        bosses = listOf(
            BossTemplate("Edmund", "mon/edmund.png"),
            BossTemplate("Enchantress", "mon/enchantress.png"),
            BossTemplate("Erica", "mon/erica.png"),
            BossTemplate("Erolcha", "mon/erolcha.png")
        )
    ),
    "palais_des_miroirs" to MobPool(
        easy = listOf(
            MobTemplate("Simulacre de centaure", "mon/simulacrum_centaur.png"),
            MobTemplate("Simulacre de poisson", "mon/simulacrum_fish.png"),
            MobTemplate("Simulacre de large", "mon/simulacrum_large.png"),
            MobTemplate("Simulacre de lézard", "mon/simulacrum_lizard.png")
        ),
        mid = listOf(
            MobTemplate("Simulacre de naga", "mon/simulacrum_naga.png"),
            MobTemplate("Simulacre de quadruped large", "mon/simulacrum_quadruped_large.png")
        ),
        hard = listOf(
            MobTemplate("Simulacre de serpent", "mon/simulacrum_snake.png"),
            MobTemplate("Simulacre de araignée", "mon/simulacrum_spider.png")
        ),
        bosses = listOf(
            BossTemplate("Kraken tentacule I", "mon/kraken_tentacle_1.png"),
            BossTemplate("Simulacre de fourmi", "mon/simulacrum_ant.png"),
            BossTemplate("Simulacre de chauve-souris", "mon/simulacrum_bat.png"),
            BossTemplate("Simulacre de abeille", "mon/simulacrum_bee.png")
        )
    ),
    "reve_fievreux" to MobPool(
        easy = listOf(
            MobTemplate("Apocalypse crabe", "mon/apocalypse_crab.png"),
            MobTemplate("Œil de devastation", "mon/eye_of_devastation.png"),
            MobTemplate("Œil doré", "mon/golden_eye.png"),
            MobTemplate("Humain moine fantôme", "mon/human_monk_ghost.png")
        ),
        mid = listOf(
            MobTemplate("Affamé fantôme", "mon/hungry_ghost.png"),
            MobTemplate("Kraken tentacule VI", "mon/kraken_tentacle_6.png")
        ),
        hard = listOf(
            MobTemplate("Missing fantôme", "mon/missing_ghost.png"),
            MobTemplate("Brillant œil", "mon/shining_eye.png")
        ),
        bosses = listOf(
            BossTemplate("Kraken tentacule II", "mon/kraken_tentacle_2.png"),
            BossTemplate("Kraken tentacule III", "mon/kraken_tentacle_3.png"),
            BossTemplate("Kraken tentacule IV", "mon/kraken_tentacle_4.png"),
            BossTemplate("Kraken tentacule V", "mon/kraken_tentacle_5.png")
        )
    ),
    "horloge_de_sable" to MobPool(
        easy = listOf(
            MobTemplate("Firespitter statue", "mon/firespitter_statue.png"),
            MobTemplate("Formicid venom mage", "mon/formicid_venom_mage.png"),
            MobTemplate("Gargouille", "mon/gargoyle.png"),
            MobTemplate("Gnoll chaman", "mon/gnoll_shaman.png")
        ),
        mid = listOf(
            MobTemplate("Glace statue", "mon/ice_statue.png"),
            MobTemplate("Insubstantial feu follet", "mon/insubstantial_wisp.png")
        ),
        hard = listOf(
            MobTemplate("Molten gargouille", "mon/molten_gargoyle.png"),
            MobTemplate("Nécromancien", "mon/necromancer.png")
        ),
        bosses = listOf(
            BossTemplate("Des profondeurs elfe sorcier", "mon/deep_elf_sorcerer.png"),
            BossTemplate("Des profondeurs elfe invocateur", "mon/deep_elf_summoner.png"),
            BossTemplate("Difforme orc", "mon/deformed_orc.png"),
            BossTemplate("Feu vortex", "mon/fire_vortex.png")
        )
    ),
    "cite_de_cuivre" to MobPool(
        easy = listOf(
            MobTemplate("Obélisque", "mon/obelisk.png"),
            MobTemplate("Orc grand prêtre", "mon/orc_high_priest.png"),
            MobTemplate("Orc prêtre", "mon/orc_priest.png"),
            MobTemplate("Orc sorcier", "mon/orc_sorcerer.png")
        ),
        mid = listOf(
            MobTemplate("Orc sorcier ancien", "mon/orc_wizard.png"),
            MobTemplate("Pilier de sel", "mon/pillar_of_salt.png")
        ),
        hard = listOf(
            MobTemplate("Spatial vortex", "mon/spatial_vortex.png"),
            MobTemplate("Zot statue", "mon/zot_statue.png")
        ),
        bosses = listOf(
            BossTemplate("Statue argenté", "mon/silver_statue.png"),
            BossTemplate("Escargot statue", "mon/snail_statue.png"),
            BossTemplate("Spooky statue", "mon/spooky_statue.png"),
            BossTemplate("Wucad mu statue", "mon/wucad_mu_statue.png")
        )
    ),
    "vide" to MobPool(
        easy = listOf(
            MobTemplate("Eldritch tentacule 10", "mon/eldritch_tentacle_10.png"),
            MobTemplate("Eldritch tentacule II", "mon/eldritch_tentacle_2.png"),
            MobTemplate("Eldritch tentacule III", "mon/eldritch_tentacle_3.png"),
            MobTemplate("Eldritch tentacule IV", "mon/eldritch_tentacle_4.png")
        ),
        mid = listOf(
            MobTemplate("Eldritch tentacule V", "mon/eldritch_tentacle_5.png"),
            MobTemplate("Eldritch tentacule VI", "mon/eldritch_tentacle_6.png")
        ),
        hard = listOf(
            MobTemplate("Eldritch tentacule VII", "mon/eldritch_tentacle_7.png"),
            MobTemplate("Eldritch tentacule VIII", "mon/eldritch_tentacle_8.png")
        ),
        bosses = listOf(
            BossTemplate("Eldritch tentacule I", "mon/eldritch_tentacle_1.png"),
            BossTemplate("Star argenté", "mon/silver_star.png"),
            BossTemplate("Unseen horreur", "mon/unseen_horror.png"),
            BossTemplate("Wretched star", "mon/wretched_star.png")
        )
    ),
    "foret_petrifiee" to MobPool(
        easy = listOf(
            MobTemplate("Boggart", "mon/boggart.png"),
            MobTemplate("Roncier patch", "mon/briar_patch.png"),
            MobTemplate("Buisson II", "mon/bush_2.png"),
            MobTemplate("Buisson III", "mon/bush_3.png")
        ),
        mid = listOf(
            MobTemplate("Buisson IV", "mon/bush_4.png"),
            MobTemplate("Papillon VI", "mon/butterfly_6.png")
        ),
        hard = listOf(
            MobTemplate("Papillon VII", "mon/butterfly_7.png"),
            MobTemplate("Sphinx", "mon/sphinx.png")
        ),
        bosses = listOf(
            BossTemplate("Gardien serpent", "mon/guardian_serpent.png"),
            BossTemplate("Hellbinder", "mon/hellbinder.png"),
            BossTemplate("Hydrataur", "mon/hydrataur.png"),
            BossTemplate("Juggernaut", "mon/juggernaut.png")
        )
    ),
    "jardin_d_os" to MobPool(
        easy = listOf(
            MobTemplate("Jiangshi", "mon/jiangshi.png"),
            MobTemplate("Perdu âme", "mon/lost_soul.png"),
            MobTemplate("Macabre masse", "mon/macabre_mass.png"),
            MobTemplate("Manes", "mon/manes.png")
        ),
        mid = listOf(
            MobTemplate("Necrophage", "mon/necrophage.png"),
            MobTemplate("Squelette de naga", "mon/skeleton_naga.png")
        ),
        hard = listOf(
            MobTemplate("Squelette de quadruped large", "mon/skeleton_quadruped_large.png"),
            MobTemplate("Squelette de serpent", "mon/skeleton_snake.png")
        ),
        bosses = listOf(
            BossTemplate("Squelette de chauve-souris", "mon/skeleton_bat.png"),
            BossTemplate("Squelette de centaure", "mon/skeleton_centaur.png"),
            BossTemplate("Squelette de poisson", "mon/skeleton_fish.png"),
            BossTemplate("Squelette de humanoid large", "mon/skeleton_humanoid_large.png")
        )
    ),
    "necropole_de_sel" to MobPool(
        easy = listOf(
            MobTemplate("Spectre de fourmi", "mon/spectral_ant.png"),
            MobTemplate("Spectre de chauve-souris", "mon/spectral_bat.png"),
            MobTemplate("Spectre de abeille", "mon/spectral_bee.png"),
            MobTemplate("Spectre de centaure", "mon/spectral_centaur.png")
        ),
        mid = listOf(
            MobTemplate("Spectre de poisson", "mon/spectral_fish.png"),
            MobTemplate("Spectre de large", "mon/spectral_large.png")
        ),
        hard = listOf(
            MobTemplate("Spectre de lézard", "mon/spectral_lizard.png"),
            MobTemplate("Spectre de naga", "mon/spectral_naga.png")
        ),
        bosses = listOf(
            BossTemplate("Phantasmal guerrier", "mon/phantasmal_warrior.png"),
            BossTemplate("Fantôme", "mon/phantom.png"),
            BossTemplate("Profane serviteur", "mon/profane_servitor.png"),
            BossTemplate("Putride hulk", "mon/rotting_hulk.png")
        )
    ),
    "bibliotheque_noyee" to MobPool(
        easy = listOf(
            MobTemplate("Spectre de guerrier", "mon/spectral_warrior.png"),
            MobTemplate("Spectre de ver", "mon/spectral_worm.png"),
            MobTemplate("Unborn", "mon/unborn.png"),
            MobTemplate("Zombi de crabe", "mon/zombie_crab.png")
        ),
        mid = listOf(
            MobTemplate("Zombi de chien de chasse", "mon/zombie_hound.png"),
            MobTemplate("Zombi de lézard", "mon/zombie_lizard.png")
        ),
        hard = listOf(
            MobTemplate("Zombi de octopode", "mon/zombie_octopode.png"),
            MobTemplate("Zombi de crapaud", "mon/zombie_toad.png")
        ),
        bosses = listOf(
            BossTemplate("Spectre de quadruped large", "mon/spectral_quadruped_large.png"),
            BossTemplate("Spectre de serpent", "mon/spectral_snake.png"),
            BossTemplate("Spectre de araignée", "mon/spectral_spider.png"),
            BossTemplate("Spectre de thing", "mon/spectral_thing.png")
        )
    ),
    "noyau_abyssal" to MobPool(
        easy = listOf(
            MobTemplate("Eldritch tentacule IX", "mon/eldritch_tentacle_9.png"),
            MobTemplate("Infernal", "mon/infernal.png"),
            MobTemplate("Monstrueux", "mon/monstrous.png"),
            MobTemplate("Neqoxec", "mon/neqoxec.png")
        ),
        mid = listOf(
            MobTemplate("Quasit", "mon/quasit.png"),
            MobTemplate("Rakshasa", "mon/rakshasa.png")
        ),
        hard = listOf(
            MobTemplate("Sixfirhy", "mon/sixfirhy.png"),
            MobTemplate("Tentaculaire monstrosity", "mon/tentacled_monstrosity.png")
        ),
        bosses = listOf(
            BossTemplate("Diablotin", "mon/imp.png"),
            BossTemplate("Lémure", "mon/lemure.png"),
            BossTemplate("Lorocyproca", "mon/lorocyproca.png"),
            BossTemplate("Midge", "mon/midge.png")
        )
    ),
    "cathedrale_de_cendre" to MobPool(
        easy = listOf(
            MobTemplate("Shedu", "mon/shedu.png"),
            MobTemplate("Spriggan air mage", "mon/spriggan_air_mage.png"),
            MobTemplate("Spriggan berserker", "mon/spriggan_berserker.png"),
            MobTemplate("Spriggan druide", "mon/spriggan_druid.png")
        ),
        mid = listOf(
            MobTemplate("Spriggan enchanteur", "mon/spriggan_enchanter.png"),
            MobTemplate("Tengu conjurateur", "mon/tengu_conjurer.png")
        ),
        hard = listOf(
            MobTemplate("Tengu guerrier", "mon/tengu_warrior.png"),
            MobTemplate("Sorcier", "mon/wizard.png")
        ),
        bosses = listOf(
            BossTemplate("Apis", "mon/apis.png"),
            BossTemplate("Zombi de rat", "mon/zombie_rat.png"),
            BossTemplate("Zombi de tortue", "mon/zombie_turtle.png"),
            BossTemplate("Zombi de chose hideuse", "mon/zombie_ugly_thing.png")
        )
    ),
    "trone_de_l_ultra" to MobPool(
        easy = listOf(
            MobTemplate("Harold", "mon/harold.png"),
            MobTemplate("Ignacio", "mon/ignacio.png"),
            MobTemplate("Ijyb", "mon/ijyb.png"),
            MobTemplate("Ilsuiw", "mon/ilsuiw.png")
        ),
        mid = listOf(
            MobTemplate("Jessica", "mon/jessica.png"),
            MobTemplate("Jorgrun", "mon/jorgrun.png")
        ),
        hard = listOf(
            MobTemplate("Jormungandr", "mon/jormungandr.png"),
            MobTemplate("Jory", "mon/jory.png")
        ),
        bosses = listOf(
            BossTemplate("Giaggostuono", "mon/giaggostuono.png"),
            BossTemplate("Grinder", "mon/grinder.png"),
            BossTemplate("Grinder cleaver", "mon/grinder_cleaver.png"),
            BossTemplate("Grum", "mon/grum.png")
        )
    )
)

val BIOMES = listOf(
    BiomeDefinition("crypts", "CRYPTES DE VAEL", 1, "Pèlerin des Cryptes"),
    BiomeDefinition("catacombs", "CATACOMBES", 11, "Pèlerin des Abysses"),
    BiomeDefinition("ash", "CAVERNES DE CENDRE", 21, "Marcheur de Cendre"),
    BiomeDefinition("forge", "FORGE NOYÉE", 31, "Gardien de la Forge"),
    BiomeDefinition("peaks", "CIMES DU SERMENT", 41, "Souverain des Cimes"),
    BiomeDefinition("woods", "BOIS DES ÂMES", 51, "Veilleur du Bois"),
    BiomeDefinition("abyss", "ABÎME ORGANIQUE", 61, "Marcheur de l'Abîme"),
    BiomeDefinition("throne", "TRÔNE DES ÂMES", 71, "Légende des Âmes")
) + EXTENSION_BIOMES

fun biomeDefFor(floor: Int): BiomeDefinition =
    BIOMES.last { floor >= it.fromFloor }

fun biomeKeyFor(floor: Int): String = biomeDefFor(floor).key

fun biomeFor(floor: Int): String = biomeDefFor(floor).name

/** Piste musicale : trois actes distincts dans le Trône des Âmes. */
fun musicKeyFor(floor: Int): String = when {
    floor in 71..80 -> "throne_marches"
    floor in 81..90 -> "throne_echoes"
    floor in 91..100 -> "throne_seuil"
    else -> biomeKeyFor(floor)
}

data class BiomeRule(
    val id: String,
    val label: String,
    val description: String,
    val atkPct: Double = 0.0,
    val hpPct: Double = 0.0,
    val vitPct: Double = 0.0,
    val crit: Int = 0,
    val regen: Double = 0.0,
    val damageReduction: Double = 0.0,
    val bossDamage: Double = 0.0,
    val enemyHpMult: Double = 1.0,
    val enemyAtkMult: Double = 1.0,
    val enemyIntervalMult: Double = 1.0,
    val bossHpMult: Double = 1.0,
    val bossAtkMult: Double = 1.0
)

/**
 * Pression de fin de jeu : 1,15 au palier 81 → 1,35 au palier 500.
 * La rampe couvre 81-500 et reste plafonnée au-delà.
 */
fun endgameEnemyMult(floor: Int): Double {
    val span = (Balance.Target.ENDGAME_FINAL_FLOOR - Balance.Target.ENDGAME_RAMP_START).toDouble()
    val t = ((floor - Balance.Target.ENDGAME_RAMP_START) / span).coerceIn(0.0, 1.0)
    return Balance.Target.ENDGAME_ENEMY_MULT_START +
        (Balance.Target.ENDGAME_ENEMY_MULT_END - Balance.Target.ENDGAME_ENEMY_MULT_START) * t
}

fun biomeRuleFor(floor: Int): BiomeRule {
    if (floor >= Balance.Target.EXTENSION_START_FLOOR) {
        val arc = arcHpMultiplier(floor)
        val pct = ((arc - 1.0) * 100).roundToInt()
        val key = biomeKeyFor(floor)
        return BiomeRule(
            "ext_$key",
            BIOMES.firstOrNull { it.key == key }?.name ?: "Marche lointaine",
            "+$pct % PV et ATQ ennemis · arc",
            enemyHpMult = arc,
            enemyAtkMult = arcAtkMultiplier(floor),
            bossHpMult = Balance.Target.ENDGAME_BOSS_HP_MULT,
            bossAtkMult = Balance.Target.ENDGAME_BOSS_ATK_MULT
        )
    }
    if (floor >= 91) {
        val mult = endgameEnemyMult(floor)
        val pct = ((mult - 1.0) * 100).roundToInt()
        return BiomeRule(
            "seuil",
            "Le Seuil",
            "+$pct % PV et ATQ ennemis · +6 % PV héros · +6 % ATQ ennemis",
            hpPct = 0.06,
            enemyHpMult = mult,
            enemyAtkMult = mult * 1.06,
            bossHpMult = Balance.Target.ENDGAME_BOSS_HP_MULT,
            bossAtkMult = Balance.Target.ENDGAME_BOSS_ATK_MULT
        )
    }
    return if (floor >= Balance.Target.ENDGAME_RAMP_START) {
        val mult = endgameEnemyMult(floor)
        val pct = ((mult - 1.0) * 100).roundToInt()
        BiomeRule(
            "trone_echoes",
            "Trône brisé — Échos",
            "+$pct % PV et ATQ ennemis · +6 % ATQ héros · +6 % PV ennemis",
            atkPct = 0.06,
            enemyHpMult = mult * 1.06,
            enemyAtkMult = mult,
            bossHpMult = Balance.Target.ENDGAME_BOSS_HP_MULT,
            bossAtkMult = Balance.Target.ENDGAME_BOSS_ATK_MULT
        )
    } else when (biomeKeyFor(floor)) {
    "crypts" -> BiomeRule(
        "crypts", "Veillée des cryptes", "+3 % critique · ennemis fragilisés",
        crit = 3, enemyHpMult = 0.95
    )
    "catacombs" -> BiomeRule(
        "catacombs", "Passages étroits", "+6 % VIT · ennemis plus lents",
        vitPct = 0.06, enemyIntervalMult = 1.05
    )
    "ash" -> BiomeRule(
        "ash", "Air empoisonné", "+10 % ATQ · régénération réduite · ennemis agressifs",
        atkPct = 0.10, regen = -0.15, enemyAtkMult = 1.10, enemyHpMult = 0.95
    )
    "forge" -> BiomeRule(
        "forge", "Peaux de fer", "−6 % dégâts subis · ennemis plus résistants",
        damageReduction = 0.06, enemyHpMult = 1.10, enemyAtkMult = 0.95
    )
    "peaks" -> BiomeRule(
        "peaks", "Vent glacial", "+8 % VIT · −5 % PV max · ennemis rapides",
        vitPct = 0.08, hpPct = -0.05, enemyIntervalMult = 0.90
    )
    "woods" -> BiomeRule(
        "woods", "Sève ancienne", "+0,5 PV/s · ennemis coriaces",
        regen = 0.5, enemyHpMult = 0.95, enemyAtkMult = 1.05
    )
    "abyss" -> BiomeRule(
        "abyss", "Acidité", "+12 % ATQ · −5 % PV max · ennemis fragiles mais violents",
        atkPct = 0.12, hpPct = -0.05, enemyHpMult = 0.90, enemyAtkMult = 1.10
    )
    else -> BiomeRule(
        "throne", "Pression des âmes", "+12 % dégâts gardiens · -8 % PV max · ennemis renforcés",
        hpPct = -0.08, bossDamage = 0.12, enemyHpMult = 1.10, enemyAtkMult = 1.10
    )
    }
}

data class BossAbility(val id: String, val label: String)

fun bossAbilityFor(name: String, floor: Int): BossAbility {
    val n = name.lowercase()
    return when {
        floor >= Balance.Target.ENDGAME_FINAL_FLOOR && n.contains("âme première") ->
            BossAbility("rupture", "RUPTURE DU TRÔNE")
        n.contains("héraut du trône") -> BossAbility("edit", "ÉDIT DU TRÔNE")
        n.contains("vice-roi déchu") -> BossAbility("serment", "SERMENT BRISÉ")
        floor >= 100 && n.contains("asmod") ->
            BossAbility("verdict", "VERDICT DU TRÔNE")
        n.contains("antée") -> BossAbility("jugement", "JUGEMENT DU SEUIL")
        n.contains("liche") || n.contains("roi des cryptes") ->
            BossAbility("drain", "DRAIN D'ÂME")
        n.contains("hydre") -> BossAbility("regen", "RÉGÉNÉRATION")
        n.contains("tréant") || n.contains("dryade") || n.contains("chasseur d'épines") ||
            n.contains("rôdeur des lianes") -> BossAbility("roots", "RACINES")
        n.contains("vase") || n.contains("zyme") || n.contains("horreur") ||
            n.contains("orbe d'yeux") -> BossAbility("acid", "ACIDE")
        n.contains("dragon") || n.contains("wyverne") -> BossAbility("breath", "SOUFFLE")
        n.contains("forge") || n.contains("géant de fer") || n.contains("gardien de cristal") ||
            n.contains("serviteur runique") || n.contains("golem") -> BossAbility("shield", "BLINDAGE")
        n.contains("asmodee") || n.contains("asmode") || n.contains("dispater") ||
            n.contains("éreshkigal") || n.contains("gloorx") || n.contains("mnoleg") ||
            n.contains("âme première") || n.contains("mère des abysses") ->
            BossAbility("pressure", "PRESSION")
        n.contains("balrug") || n.contains("démon solaire") || n.contains("flagellant") ||
            n.contains("sentinelle") || n.contains("bourreau") || n.contains("faucheur") ||
            n.contains("mangeur") -> BossAbility("slam", "FRAPPE LOURDE")
        else -> when (biomeKeyFor(floor)) {
            "crypts" -> BossAbility("drain", "DRAIN D'ÂME")
            "catacombs", "woods" -> BossAbility("roots", "RACINES")
            "ash" -> BossAbility("slam", "FRAPPE LOURDE")
            "forge" -> BossAbility("shield", "BLINDAGE")
            "peaks" -> BossAbility("breath", "SOUFFLE")
            "abyss" -> BossAbility("acid", "ACIDE")
            else -> BossAbility("pressure", "PRESSION")
        }
    }
}

val CRYPT_POOL = MobPool(
    easy = listOf(
        MobTemplate("Chauve-souris", "mon/bat.png"),
        MobTemplate("Goule", "mon/ghoul.png"),
        MobTemplate("Cadavre rampant", "mon/crawling_corpse.png"),
        MobTemplate("Crâne volant", "mon/flying_skull.png"),
        MobTemplate("Ver des tombes", "mon/worm.png")
    ),
    mid = listOf(
        MobTemplate("Guerrier squelette", "mon/skeletal_warrior.png"),
        MobTemplate("Spectre", "mon/ghost.png"),
        MobTemplate("Revenant", "mon/revenant.png"),
        MobTemplate("Spectre silencieux", "mon/silent_spectre.png"),
        MobTemplate("Wight", "mon/wight.png"),
        MobTemplate("Âme noyée", "mon/drowned_soul.png")
    ),
    hard = listOf(
        MobTemplate("Vampire", "mon/vampire.png"),
        MobTemplate("Écuyer vampire", "mon/vampire_squire.png"),
        MobTemplate("Sigmund le reclus", "mon/sigmund.png"),
        MobTemplate("Dragon d'os ancien", "mon/bone_dragon_ancient.png")
    ),
    bosses = listOf(
        BossTemplate("Roi des Cryptes", "mon/lich.png"),
        BossTemplate("Dragon d'os", "mon/bone_dragon.png"),
        BossTemplate("Liche ancienne", "mon/ancient_lich.png"),
        BossTemplate("Chevalier vampire", "mon/vampire_knight.png")
    )
)

val CATACOMB_POOL = MobPool(
    easy = listOf(
        MobTemplate("Kobold", "mon/kobold.png"),
        MobTemplate("Gobelin", "mon/goblin.png"),
        MobTemplate("Araignée", "mon/spider.png"),
        MobTemplate("Araignée sauteuse", "mon/jumping_spider.png"),
        MobTemplate("Cafard géant", "mon/giant_cockroach.png"),
        MobTemplate("Grenouille géante", "mon/giant_frog.png"),
        MobTemplate("Chauve-souris des galeries", "mon/bat_galeries.png")
    ),
    mid = listOf(
        MobTemplate("Gnoll", "mon/gnoll.png"),
        MobTemplate("Sergent gnoll", "mon/gnoll_sergeant.png"),
        MobTemplate("Hobgobelin", "mon/hobgoblin.png"),
        MobTemplate("Orc", "mon/orc.png"),
        MobTemplate("Naga", "mon/naga.png"),
        MobTemplate("Coléoptère blindé", "mon/boulder_beetle.png")
    ),
    hard = listOf(
        MobTemplate("Guerrier orc", "mon/orc_warrior.png"),
        MobTemplate("Chevalier orc", "mon/orc_knight.png"),
        MobTemplate("Grand kobold", "mon/big_kobold.png"),
        MobTemplate("Ogre", "mon/ogre.png"),
        MobTemplate("Troll des abîmes", "mon/deep_troll.png")
    ),
    bosses = listOf(
        BossTemplate("Hydre de Lerne", "mon/lernaean_hydra01.png"),
        BossTemplate("Grande naga", "mon/greater_naga.png"),
        BossTemplate("Manticore", "mon/manticore.png"),
        BossTemplate("Hydre mineure", "mon/hydra1.png")
    )
)

val ASH_POOL = MobPool(
    easy = listOf(
        MobTemplate("Diablotin écarlate", "mon/crimson_imp_scarlet.png"),
        MobTemplate("Limier des enfers", "mon/hell_hound.png"),
        MobTemplate("Chauve-souris de feu", "mon/fire_bat.png"),
        MobTemplate("Scorpion", "mon/scorpion.png")
    ),
    mid = listOf(
        MobTemplate("Élémentaire de feu", "mon/fire_elemental.png"),
        MobTemplate("Éfrit", "mon/efreet.png"),
        MobTemplate("Manticore de cendre", "mon/manticore_ember.png"),
        MobTemplate("Légionnaire infernal", "mon/hellion.png")
    ),
    hard = listOf(
        MobTemplate("Balrug déchu", "mon/balrug_fallen.png"),
        MobTemplate("Démon solaire mineur", "mon/sun_demon_minor.png"),
        MobTemplate("Flagellant cendreux", "mon/brimstone_fiend_ash.png"),
        MobTemplate("Sentinelle des braises", "mon/hell_sentinel_ember.png")
    ),
    bosses = listOf(
        BossTemplate("Balrug", "mon/balrug.png"),
        BossTemplate("Démon solaire", "mon/sun_demon.png"),
        BossTemplate("Flagellant de soufre", "mon/brimstone_fiend.png"),
        BossTemplate("Sentinelle des enfers", "mon/hell_sentinel.png")
    )
)

val FORGE_POOL = MobPool(
    easy = listOf(
        MobTemplate("Élémentaire de fer", "mon/iron_elemental.png"),
        MobTemplate("Oushabti", "mon/ushabti.png"),
        MobTemplate("Nain des profondeurs", "mon/deep_dwarf.png"),
        MobTemplate("Kobold mineur", "mon/kobold_mineur.png")
    ),
    mid = listOf(
        MobTemplate("Golem d'atelier", "mon/iron_golem_workshop.png"),
        MobTemplate("Golem gardien", "mon/guardian_golem.png"),
        MobTemplate("Troll des scories", "mon/deep_troll_slag.png"),
        MobTemplate("Troll de fonte", "mon/iron_troll_molten.png")
    ),
    hard = listOf(
        MobTemplate("Gardien de cristal fissuré", "mon/crystal_guardian_cracked.png"),
        MobTemplate("Serviteur runique rouillé", "mon/spellforged_servitor_rusted.png"),
        MobTemplate("Troll de fer", "mon/iron_troll.png"),
        MobTemplate("Golem de fer ébréché", "mon/iron_golem_chipped.png")
    ),
    bosses = listOf(
        BossTemplate("Seigneur de la Forge", "mon/iron_giant_lord.png"),
        BossTemplate("Gardien de cristal", "mon/crystal_guardian.png"),
        BossTemplate("Serviteur runique", "mon/spellforged_servitor.png"),
        BossTemplate("Golem de fer", "mon/iron_golem.png")
    )
)

val PEAK_POOL = MobPool(
    easy = listOf(
        MobTemplate("Loup des neiges", "mon/wolf_snow.png"),
        MobTemplate("Bête de glace", "mon/ice_beast.png"),
        MobTemplate("Raiju", "mon/raiju.png"),
        MobTemplate("Chauve-souris des neiges", "mon/bat_neiges.png")
    ),
    mid = listOf(
        MobTemplate("Ours polaire", "mon/polar_bear.png"),
        MobTemplate("Griffon", "mon/griffon.png"),
        MobTemplate("Diable de glace", "mon/ice_devil.png"),
        MobTemplate("Harpie", "mon/harpy.png"),
        MobTemplate("Wyverne", "mon/wyvern.png")
    ),
    hard = listOf(
        MobTemplate("Géant de givre ancien", "mon/frost_giant_old.png"),
        MobTemplate("Démon blizzard", "mon/blizzard_demon.png"),
        MobTemplate("Dragon d'orage juvénile", "mon/storm_dragon_young.png"),
        MobTemplate("Dragon d'ombre rampant", "mon/shadow_dragon_crawling.png"),
        MobTemplate("Dragon de vif-argent", "mon/quicksilver_dragon.png")
    ),
    bosses = listOf(
        BossTemplate("Dragon de givre", "mon/ice_dragon.png"),
        BossTemplate("Dragon d'orage", "mon/storm_dragon.png"),
        BossTemplate("Géant de givre", "mon/frost_giant.png"),
        BossTemplate("Dragon d'ombre", "mon/shadow_dragon.png")
    )
)

val WOOD_POOL = MobPool(
    easy = listOf(
        MobTemplate("Faune", "mon/faun.png"),
        MobTemplate("Abeille tueuse", "mon/killer_bee.png"),
        MobTemplate("Grenouille des sous-bois", "mon/giant_frog_woods.png"),
        MobTemplate("Loup noir", "mon/wolf.png")
    ),
    mid = listOf(
        MobTemplate("Dryade flétrie", "mon/dryad_withered.png"),
        MobTemplate("Harpie sylvestre", "mon/harpy_woods.png"),
        MobTemplate("Satyre", "mon/satyr.png"),
        MobTemplate("Reine des abeilles", "mon/queen_bee.png"),
        MobTemplate("Rôdeur des racines", "mon/vine_stalker_roots.png"),
        MobTemplate("Ours noir", "mon/black_bear.png")
    ),
    hard = listOf(
        MobTemplate("Tréant moussu", "mon/treant_mossy.png"),
        MobTemplate("Chasseur d'épines fané", "mon/thorn_hunter_faded.png"),
        MobTemplate("Rôdeur des broussailles", "mon/vine_stalker_brush.png"),
        MobTemplate("Griffon des bois", "mon/griffon_woods.png")
    ),
    bosses = listOf(
        BossTemplate("Tréant", "mon/treant.png"),
        BossTemplate("Dryade", "mon/dryad.png"),
        BossTemplate("Chasseur d'épines", "mon/thorn_hunter.png"),
        BossTemplate("Rôdeur des lianes", "mon/vine_stalker.png")
    )
)

val ABYSS_POOL = MobPool(
    easy = listOf(
        MobTemplate("Vase", "mon/ooze.png"),
        MobTemplate("Gelée", "mon/jelly.png"),
        MobTemplate("Gelée d'azur", "mon/azure_jelly.png"),
        MobTemplate("Œil géant", "mon/giant_eyeball.png"),
        MobTemplate("Champignon errant", "mon/wandering_mushroom.png")
    ),
    mid = listOf(
        MobTemplate("Vase putride", "mon/death_ooze_putrid.png"),
        MobTemplate("Chapeau de mort", "mon/deathcap.png"),
        MobTemplate("Œil drainant", "mon/eye_of_draining.png"),
        MobTemplate("Rejeton étoilé", "mon/tentacled_starspawn.png")
    ),
    hard = listOf(
        MobTemplate("Horreur tapie", "mon/lurking_horror_hidden.png"),
        MobTemplate("Masse stellaire", "mon/starcursed_mass.png"),
        MobTemplate("Orbe d'yeux", "mon/great_orb_of_eyes_small.png"),
        MobTemplate("Zyme mineure", "mon/ancient_zyme_minor.png")
    ),
    bosses = listOf(
        BossTemplate("Vase mortelle", "mon/death_ooze.png"),
        BossTemplate("Zyme ancienne", "mon/ancient_zyme.png"),
        BossTemplate("Grand orbe d'yeux", "mon/great_orb_of_eyes.png"),
        BossTemplate("Horreur rampante", "mon/lurking_horror.png")
    )
)

val THRONE_POOL = MobPool(
    easy = listOf(
        MobTemplate("Diablotin de braise", "mon/crimson_imp_ember.png"),
        MobTemplate("Diablotin d'ombre", "mon/shadow_imp.png"),
        MobTemplate("Diablotin de fer", "mon/iron_imp.png"),
        MobTemplate("Ufetubus", "mon/ufetubus.png"),
        MobTemplate(
            "Goule du Trône", "mon/throne_goule.png",
            hpMult = 1.12, atkMult = 0.92, intervalMult = 1.04
        ),
        MobTemplate(
            "Araignée de braise", "mon/throne_araignee.png",
            hpMult = 0.88, atkMult = 1.05, intervalMult = 0.92
        )
    ),
    mid = listOf(
        MobTemplate("Légionnaire des abysses", "mon/hellion_abyss.png"),
        MobTemplate("Sentinelle du trône", "mon/hell_sentinel_throne.png"),
        MobTemplate("Diable de lave", "mon/ice_devil_lava.png"),
        MobTemplate("Balrug de la fosse", "mon/balrug_pit.png"),
        MobTemplate(
            "Golem de scories", "mon/throne_golem.png",
            hpMult = 1.18, atkMult = 0.88, intervalMult = 1.10
        ),
        MobTemplate(
            "Tréant noirci", "mon/throne_treant.png",
            hpMult = 1.10, atkMult = 0.94, intervalMult = 1.02
        ),
        MobTemplate(
            "Horreur du Trône", "mon/throne_horreur.png",
            hpMult = 0.82, atkMult = 1.18, intervalMult = 0.95
        )
    ),
    hard = listOf(
        MobTemplate("Bourreau", "mon/executioner.png"),
        MobTemplate("Faucheur", "mon/reaper.png"),
        MobTemplate("Mangeur d'âmes", "mon/soul_eater.png"),
        MobTemplate("Géant de fer", "mon/iron_giant.png"),
        MobTemplate(
            "Éfrit du Trône", "mon/throne_efrit.png",
            hpMult = 0.88, atkMult = 1.10, intervalMult = 0.95
        ),
        MobTemplate(
            "Ogre du Trône", "mon/throne_ogre.png",
            hpMult = 1.18, atkMult = 1.05, intervalMult = 1.20
        ),
        MobTemplate(
            "Griffon des cimes", "mon/throne_griffon.png",
            hpMult = 0.94, atkMult = 0.92, intervalMult = 0.89
        )
    ),
    bosses = listOf(
        BossTemplate("Dispater", "mon/dispater.png"),
        BossTemplate("Antée, le Seuil", "mon/antaeus.png"),
        BossTemplate("Éreshkigal", "mon/ereshkigal.png"),
        BossTemplate("Gloorx Vloq", "mon/gloorx_vloq.png"),
        BossTemplate("Mnoleg", "mon/mnoleg.png")
    )
)

val BIOME_POOLS = mapOf(
    "crypts" to CRYPT_POOL,
    "catacombs" to CATACOMB_POOL,
    "ash" to ASH_POOL,
    "forge" to FORGE_POOL,
    "peaks" to PEAK_POOL,
    "woods" to WOOD_POOL,
    "abyss" to ABYSS_POOL,
    "throne" to THRONE_POOL
) + EXTENSION_POOLS

val SPECIAL_BOSSES = listOf(
    BossTemplate("Mère des Abysses", "mon/jormungandr_mother.png"),
    BossTemplate("Héraut du Trône", "mon/throne_heraut.png"),
    BossTemplate("Vice-roi déchu", "mon/throne_vice_roi.png"),
    BossTemplate("Asmodée", "mon/asmodeus.png"),
    BossTemplate("Géryon, le Triple", "mon/geryon_new.png"),
    BossTemplate("Tiamat, la Mère", "mon/tiamat.png"),
    BossTemplate("Lom Lobon, le Vent", "mon/lom_lobon.png"),
    BossTemplate("L'Âme Première", "mon/cerebov.png")
)

/** Palier de référence des gardiens de jalon qui n'appartiennent à aucun pool. */
fun specialBossFloor(name: String): Int? = when (name) {
    "Mère des Abysses" -> 25
    "Héraut du Trône" -> 80
    "Vice-roi déchu" -> 90
    "Asmodée" -> 100
    "Géryon, le Triple" -> 200
    "Tiamat, la Mère" -> 300
    "Lom Lobon, le Vent" -> 400
    "L'Âme Première" -> 500
    else -> null
}

/**
 * Pas de réapparition d'un gardien de jalon, en paliers.
 * `null` = le gardien n'apparaît qu'à son palier de référence.
 */
fun specialBossStep(name: String): Int? = when (name) {
    "Mère des Abysses" -> 50
    else -> null
}

fun allMobTemplates(): List<MobTemplate> =
    BIOME_POOLS.values.flatMap { it.easy + it.mid + it.hard }.distinctBy { it.name }

fun allBossTemplates(): List<BossTemplate> =
    (BIOME_POOLS.values.flatMap { it.bosses } + SPECIAL_BOSSES).distinctBy { it.name }

/** Un monstre est découvert s'il a été vaincu comme monstre ou comme gardien homonyme. */
fun isMobDiscovered(state: GameState, mobId: String): Boolean =
    (state.bestiary[mobId] ?: 0) > 0 || (state.bossKills[mobId] ?: 0) > 0

/** Nombre de victoires affiché dans le Codex (monstre ou gardien homonyme). */
fun mobKills(state: GameState, mobId: String): Int =
    max(state.bestiary[mobId] ?: 0, state.bossKills[mobId] ?: 0)

/** Tirage uniforme d'un monstre dans un pool, avec remise. */
internal fun pickMob(pool: List<MobTemplate>, rnd: Random): MobTemplate =
    pool[rnd.nextInt(pool.size)]

/** Biome et pool d'un monstre, ou null s'il n'existe plus dans les pools actuels. */
data class MobLocation(val biomeKey: String, val tier: String, val fromFloor: Int)

fun mobLocation(name: String): MobLocation? {
    BIOME_POOLS.forEach { (key, pool) ->
        val tier = when {
            pool.easy.any { it.name == name } -> "easy"
            pool.mid.any { it.name == name } -> "mid"
            pool.hard.any { it.name == name } -> "hard"
            else -> null
        }
        if (tier != null) {
            return MobLocation(
                biomeKey = key,
                tier = tier,
                fromFloor = BIOMES.firstOrNull { it.key == key }?.fromFloor ?: 1
            )
        }
    }
    return null
}

/**
 * Anciens noms partagés entre plusieurs pools, remplacés par des variantes
 * uniques. Sert une seule fois à la migration des sauvegardes v5 → v6.
 */
val MOB_RENAMES: Map<String, List<String>> = mapOf(
    "Chauve-souris" to listOf(
        "Chauve-souris", "Chauve-souris des galeries", "Chauve-souris des neiges"
    ),
    "Kobold" to listOf("Kobold", "Kobold mineur"),
    "Grenouille géante" to listOf("Grenouille géante", "Grenouille des sous-bois"),
    "Loup noir" to listOf("Loup noir", "Loup des neiges"),
    "Harpie" to listOf("Harpie", "Harpie sylvestre"),
    "Griffon" to listOf("Griffon", "Griffon des bois"),
    "Diablotin" to listOf("Diablotin écarlate", "Diablotin de braise"),
    "Légionnaire infernal" to listOf("Légionnaire infernal", "Légionnaire des abysses"),
    "Sentinelle des enfers" to listOf("Sentinelle des braises", "Sentinelle du trône"),
    "Balrug" to listOf("Balrug déchu"),
    "Diable de glace" to listOf("Diable de glace", "Diable de lave"),
    "Troll des abîmes" to listOf("Troll des abîmes", "Troll des scories"),
    "Golem de fer" to listOf("Golem de fer ébréché", "Golem d'atelier"),
    "Troll de fer" to listOf("Troll de fer", "Troll de fonte"),
    "Rôdeur des lianes" to listOf("Rôdeur des broussailles", "Rôdeur des racines"),
    "Manticore" to listOf("Manticore de cendre")
)

/**
 * Anciens identifiants de monstres devenus des variantes distinctes pour ne
 * plus partager leur créature avec un gardien. Migration des sauvegardes v10 -> v11.
 */
/**
 * Anciens noms de monstres dont l'identifiant a changé avec les variantes.
 * Sert à la migration des sauvegardes v6 (clés = noms) vers les ids stables.
 */
val LEGACY_MOB_IDS: Map<String, String> = mapOf(
    "Dragon d'os" to "bone_dragon_ancient",
    "Chevalier vampire" to "vampire_squire",
    "Diablotin" to "crimson_imp_scarlet",
    "Balrug" to "balrug_fallen",
    "Démon solaire" to "sun_demon_minor",
    "Flagellant de soufre" to "brimstone_fiend_ash",
    "Sentinelle des enfers" to "hell_sentinel_ember",
    "Gardien de cristal" to "crystal_guardian_cracked",
    "Serviteur runique" to "spellforged_servitor_rusted",
    "Golem de fer" to "iron_golem_chipped",
    "Dragon d'orage" to "storm_dragon_young",
    "Géant de givre" to "frost_giant_old",
    "Dragon d'ombre" to "shadow_dragon_crawling",
    "Tréant" to "treant_mossy",
    "Dryade" to "dryad_withered",
    "Chasseur d'épines" to "thorn_hunter_faded",
    "Rôdeur des lianes" to "vine_stalker_brush",
    "Vase mortelle" to "death_ooze_putrid",
    "Zyme ancienne" to "ancient_zyme_minor",
    "Grand orbe d'yeux" to "great_orb_of_eyes_small",
    "Horreur rampante" to "lurking_horror_hidden",
    "Sirène" to "mermaid_abyss",
    "Balrug déchu" to "balrug_pit"
)

/**
 * Variantes des gardiens de jalon qui partageaient leur sprite avec un monstre.
 * Migration v10 -> v11.
 */
val GUARDIAN_BOSS_IDS: List<Pair<String, String>> = listOf(
    "iron_giant" to "iron_giant_lord",
    "jormungandr" to "jormungandr_mother"
)

val GUARDIAN_VARIANT_IDS: List<Pair<String, String>> = listOf(
    "bone_dragon" to "bone_dragon_ancient",
    "vampire_knight" to "vampire_squire",
    "crimson_imp" to "crimson_imp_scarlet",
    "balrug_fallen" to "balrug_pit",
    "balrug" to "balrug_fallen",
    "sun_demon" to "sun_demon_minor",
    "brimstone_fiend" to "brimstone_fiend_ash",
    "hell_sentinel" to "hell_sentinel_ember",
    "crystal_guardian" to "crystal_guardian_cracked",
    "spellforged_servitor" to "spellforged_servitor_rusted",
    "iron_golem" to "iron_golem_chipped",
    "storm_dragon" to "storm_dragon_young",
    "frost_giant" to "frost_giant_old",
    "shadow_dragon" to "shadow_dragon_crawling",
    "treant" to "treant_mossy",
    "dryad" to "dryad_withered",
    "thorn_hunter" to "thorn_hunter_faded",
    "vine_stalker" to "vine_stalker_brush",
    "death_ooze" to "death_ooze_putrid",
    "ancient_zyme" to "ancient_zyme_minor",
    "great_orb_of_eyes" to "great_orb_of_eyes_small",
    "lurking_horror" to "lurking_horror_hidden",
    "mermaid" to "mermaid_abyss"
)

fun ownedItemNames(state: GameState): Set<String> =
    (state.equipment + state.inventory + state.stash)
        .map { it.name.substringBefore(" · ") }
        .toSet()

fun discoveredItemNames(state: GameState): Set<String> =
    state.discoveredItems.toSet() + ownedItemNames(state)

fun ownedSetSlots(state: GameState, setName: String): Set<String> =
    (state.equipment + state.inventory + state.stash)
        .filter { it.setName == setName }
        .map { it.slot }
        .toSet()

/** Ajoute une pièce à la collection permanente. Retourne vrai si elle est nouvelle. */
fun recordSetPiece(state: GameState, item: Item): Boolean {
    if (item.setName.isBlank() || item.slot.isBlank()) return false
    val known = state.setPiecesDiscovered[item.setName].orEmpty()
    if (item.slot in known) return false
    state.setPiecesDiscovered = state.setPiecesDiscovered + (item.setName to (known + item.slot))
    return true
}

/** Recale la collection permanente sur les pièces déjà possédées (migration, import). */
fun seedSetCollections(state: GameState) {
    (state.equipment + state.inventory + state.stash).forEach { recordSetPiece(state, it) }
}

/** Slots découverts d'un ensemble : la collection est permanente. */
fun discoveredSetSlots(state: GameState, setName: String): Set<String> =
    state.setPiecesDiscovered[setName].orEmpty().toSet()

/** Slots réellement équipés d'un ensemble : seuls ceux-ci donnent le bonus. */
fun equippedSetSlots(state: GameState, setName: String): Set<String> =
    state.equipment.filter { it.setName == setName }.map { it.slot }.toSet()

/** Biomes où l'ensemble peut tomber, avec leur plage de paliers. */
fun setSourceLabel(setName: String): String {
    val keys = BIOME_SETS.filterValues { setName in it }.keys
    if (keys.isEmpty()) return ""
    return keys.mapNotNull { key ->
        val biome = BIOMES.firstOrNull { it.key == key } ?: return@mapNotNull null
        val next = BIOMES.firstOrNull { it.fromFloor > biome.fromFloor }
        val range = if (next == null) "${biome.fromFloor}+" else "${biome.fromFloor}–${next.fromFloor - 1}"
        "${biome.name} ($range)"
    }.joinToString(" · ")
}

fun mobPoolFor(floor: Int): MobPool =
    BIOME_POOLS[biomeKeyFor(floor)] ?: CRYPT_POOL

val GENERIC_LOOT = listOf(
    Item("loot_sword", "Lame runique", "weapon", "rare", "item/long_sword3.png", 1, atk = 12, value = 90),
    Item("loot_axe", "Hache de guerre", "weapon", "uncommon", "item/hand_axe2.png", 1, atk = 10, critPct = 2, value = 65),
    Item("loot_mace", "Masse d'armes", "weapon", "rare", "item/mace2.png", 1, atk = 9, critPct = 3, value = 75),
    Item("loot_spear", "Lance du guet", "weapon", "common", "item/spear2.png", 1, atk = 8, value = 35),
    Item("loot_mail", "Cotte de mailles", "body", "uncommon", "item/scale_mail1.png", 1, hp = 34, vitPct = 2, value = 70),
    Item("loot_plate", "Plate du gardien", "body", "rare", "item/plate1.png", 1, hp = 52, value = 110),
    Item("loot_helm", "Heaume gravé", "head", "rare", "item/helmet3.png", 1, hp = 22, critPct = 3, value = 80),
    Item("loot_glove", "Gants de braise", "hands", "uncommon", "item/glove1.png", 1, atk = 6, value = 55),
    Item("loot_boots", "Bottes de mousse", "feet", "uncommon", "item/boots4_green.png", 1, vitPct = 5, value = 55),
    Item("loot_ring", "Anneau d'âme", "talisman", "epic", "item/ring-regen.png", 1, regen = 0.4, critPct = 2, value = 140),
    Item("loot_idol", "Idole dorée", "talisman", "rare", "item/04.png", 1, atk = 4, value = 180),
    Item("loot_art_helm", "Heaume d'art", "head", "epic", "item/helmet_art1.png", 1, hp = 24, critPct = 4, value = 125),
    Item("loot_reliquary", "Coffret-reliquaire", "talisman", "rare", "item/misc_box.png", 1, hp = 18, regen = 0.3, value = 110),
    Item("loot_lantern", "Lanterne des âmes", "talisman", "epic", "item/misc_lantern.png", 1, atk = 6, regen = 0.4, value = 145)
)

/**
 * Boucliers : même emplacement que les gants, aucun ATQ, PV/VIT/critique.
 * Le paper doll n'affiche la couche que si l'objet équipé en mains en est un.
 */
val SHIELD_LOOT = listOf(
    Item("shield_wood", "Rondache de bois", "hands", "common", "item/buckler1.png", 1, hp = 12, vitPct = 2, value = 30),
    Item("shield_studded", "Rondache ferrée", "hands", "uncommon", "item/buckler2.png", 1, hp = 14, vitPct = 1, critPct = 1, value = 52),
    Item("shield_watch", "Rondache du guet", "hands", "uncommon", "item/buckler3.png", 1, hp = 16, vitPct = 1, critPct = 1, value = 56),
    Item("shield_ember", "Bouclier de braise", "hands", "rare", "item/shield2.png", 1, hp = 22, critPct = 2, value = 88),
    Item("shield_peaks", "Bouclier des cimes", "hands", "rare", "item/shield1.png", 1, hp = 24, vitPct = 1, critPct = 1, value = 86),
    Item("shield_abyss", "Bouclier d'abîme", "hands", "epic", "item/shield3.png", 1, hp = 28, vitPct = 1, critPct = 1, value = 140),
    Item("tower_iron", "Pavois de fer", "hands", "rare", "item/large_shield2.png", 1, hp = 32, critPct = 1, value = 98),
    Item("tower_steel", "Pavois d'acier", "hands", "epic", "item/large_shield3.png", 1, hp = 38, critPct = 1, value = 150),
    Item("tower_scarlet", "Pavois écarlate", "hands", "legendary", "item/large_shield1.png", 1, hp = 44, critPct = 1, value = 230)
)

private val SHIELD_BUCKLERS = SHIELD_LOOT.take(3)
private val SHIELD_KITES = SHIELD_LOOT.drop(3).take(3)
private val SHIELD_TOWERS = SHIELD_LOOT.drop(6)

/** Bouclier disponible pour un butin à ce palier. */
fun shieldLootFor(floor: Int): List<Item> = when {
    floor <= 30 -> SHIELD_BUCKLERS
    floor <= 60 -> SHIELD_BUCKLERS + SHIELD_KITES
    else -> SHIELD_KITES + SHIELD_TOWERS
}

/** Vrai si l'objet de mains est un bouclier (icône ou nom connu). */
fun isShield(item: Item): Boolean {
    val icon = item.icon.substringAfterLast('/').lowercase()
    if (icon.startsWith("buckler") || icon.startsWith("shield") || icon.startsWith("large_shield")) {
        return true
    }
    val name = item.name.lowercase()
    return name.contains("rondache") || name.contains("bouclier") || name.contains("pavois")
}


val CRYPT_LOOT = listOf(
    Item("crypt_blade", "Lame d'ossuaire", "weapon", "uncommon", "item/short_sword1.png", 1, atk = 11, critPct = 1, value = 58),
    Item("crypt_shroud", "Suaire du veilleur", "body", "rare", "item/leather_armour1.png", 1, hp = 30, vitPct = 2, value = 72),
    Item("crypt_helm", "Heaume des cryptes", "head", "rare", "item/helmet2.png", 1, hp = 20, critPct = 3, value = 76),
    Item("crypt_ward", "Amulette de garde", "talisman", "epic", "item/i-warding.png", 1, hp = 26, regen = 0.3, value = 135)
)

val CATACOMB_LOOT = listOf(
    Item("cat_axe", "Hache gnoll", "weapon", "uncommon", "item/hand_axe1.png", 1, atk = 10, critPct = 2, value = 62),
    Item("cat_shell", "Carapace de coléoptère", "body", "rare", "item/animal_skin1.png", 1, hp = 38, vitPct = 2, value = 80),
    Item("cat_boots", "Bottes de soie", "feet", "rare", "item/boots3_stripe.png", 1, vitPct = 7, value = 68),
    Item("cat_mask", "Masque de gnoll", "head", "epic", "item/helmet4.png", 1, hp = 18, critPct = 5, value = 120)
)

val ASH_LOOT = listOf(
    Item("ash_blade", "Lame de braise", "weapon", "rare", "item/falchion1.png", 1, atk = 14, critPct = 3, value = 92),
    Item("ash_plate", "Plate de cendre", "body", "epic", "item/ring_mail1.png", 1, hp = 48, atk = 4, value = 140),
    Item("ash_boots", "Bottes de limier", "feet", "rare", "item/boots2_jackboots.png", 1, vitPct = 6, hp = 8, value = 76),
    Item("ash_ring", "Anneau de soufre", "talisman", "epic", "item/i-rage.png", 1, atk = 9, critPct = 3, value = 130)
)

val FORGE_LOOT = listOf(
    Item("forge_hammer", "Marteau de forge", "weapon", "rare", "item/eveningstar1.png", 1, atk = 16, critPct = 2, value = 98),
    Item("forge_plate", "Harnois de forge", "body", "epic", "item/ring_mail1.png", 1, hp = 55, vitPct = 1, value = 150),
    Item("forge_gauntlets", "Gantelets de fer", "hands", "rare", "item/glove2.png", 1, atk = 8, hp = 10, value = 80),
    Item("forge_ring", "Anneau de vif-argent", "talisman", "legendary", "item/i-protection.png", 1, hp = 30, regen = 0.4, value = 190)
)

val PEAK_LOOT = listOf(
    Item("peak_blade", "Lame de givre", "weapon", "rare", "item/rapier1.png", 1, atk = 13, critPct = 4, value = 94),
    Item("peak_mail", "Cotte de glace", "body", "epic", "item/ice_dragon_armour.png", 1, hp = 42, vitPct = 4, value = 145),
    Item("peak_boots", "Bottes des cimes", "feet", "rare", "item/boots1_brown.png", 1, vitPct = 7, regen = 0.2, value = 78),
    Item("peak_ring", "Anneau d'orage", "talisman", "legendary", "item/i-r-cold.png", 1, atk = 10, critPct = 4, value = 195)
)

val WOOD_LOOT = listOf(
    Item("wood_staff", "Bâton de dryade", "weapon", "rare", "item/quarterstaff.png", 1, atk = 12, regen = 0.3, value = 90),
    Item("wood_mail", "Armure d'écorce", "body", "rare", "item/animal_skin1.png", 1, hp = 36, vitPct = 3, value = 84),
    Item("wood_boots", "Bottes de feuilles", "feet", "uncommon", "item/boots3_stripe.png", 1, vitPct = 6, value = 64),
    Item("wood_horn", "Corne de satyre", "talisman", "epic", "item/misc_horn.png", 1, atk = 7, vitPct = 4, value = 125)
)

val ABYSS_LOOT = listOf(
    Item("abyss_whip", "Fouet de tentacule", "weapon", "epic", "item/bullwhip2.png", 1, atk = 15, critPct = 3, value = 130),
    Item("abyss_plate", "Carapace d'abîme", "body", "epic", "item/shadow_dragon_scale_mail.png", 1, hp = 44, atk = 5, value = 148),
    Item("abyss_ring", "Anneau de mucilage", "talisman", "rare", "item/i-r-poison.png", 1, hp = 20, regen = 0.4, value = 96),
    Item("abyss_orb", "Orbe du néant", "talisman", "legendary", "item/misc_orb2.png", 1, atk = 12, hp = 30, value = 200)
)

val THRONE_LOOT = listOf(
    Item("throne_blade", "Lame du trône", "weapon", "legendary", "item/greatsword3.png", 1, atk = 20, critPct = 5, value = 220),
    Item("throne_mail", "Harnois du trône", "body", "legendary", "item/gold_dragon_armour.png", 1, hp = 70, atk = 6, value = 230),
    Item("throne_crown", "Couronne des âmes", "head", "legendary", "item/helmet_art2.png", 1, hp = 28, critPct = 6, value = 210),
    Item("throne_ring", "Anneau des âmes", "talisman", "legendary", "item/i-slaying.png", 1, atk = 14, critPct = 5, value = 240)
)

val BIOME_LOOT = mapOf(
    "crypts" to GENERIC_LOOT + CRYPT_LOOT,
    "catacombs" to GENERIC_LOOT + CATACOMB_LOOT,
    "ash" to GENERIC_LOOT + ASH_LOOT,
    "forge" to GENERIC_LOOT + FORGE_LOOT,
    "peaks" to GENERIC_LOOT + PEAK_LOOT,
    "woods" to GENERIC_LOOT + WOOD_LOOT,
    "abyss" to GENERIC_LOOT + ABYSS_LOOT,
    "throne" to GENERIC_LOOT + THRONE_LOOT
)

val LOOT_TEMPLATES = BIOME_LOOT.values.flatten().distinctBy { it.id }

fun lootTemplatesFor(floor: Int): List<Item> =
    BIOME_LOOT[biomeKeyFor(floor)] ?: GENERIC_LOOT

val BIOME_SETS = mapOf(
    "crypts" to listOf("veilleur", "os"),
    "catacombs" to listOf("os", "toile"),
    "ash" to listOf("braise", "cendre"),
    "forge" to listOf("forge"),
    "peaks" to listOf("givre", "serment"),
    "woods" to listOf("bois"),
    "abyss" to listOf("abysse"),
    "throne" to listOf("trone"),
    "marais_putride" to listOf("marais"),
    "hauts_fonds" to listOf("maree"),
    "nid_de_serpents" to listOf("profondeurs"),
    "nid_d_araignees" to listOf("toile"),
    "fosses_de_vase" to listOf("mangrove"),
    "cavernes_fongiques" to listOf("mangrove"),
    "ruche" to listOf("ruche"),
    "jungle_de_lianes" to listOf("jungle"),
    "ossuaire" to listOf("os"),
    "cathedrale_des_marees" to listOf("maree"),
    "glaciers" to listOf("glace"),
    "volcan" to listOf("enfer"),
    "cavernes_de_cristal" to listOf("prisme"),
    "mechanopolis" to listOf("machine"),
    "laboratoire_interdit" to listOf("prisme"),
    "coffres_forts" to listOf("machine"),
    "tombes_royales" to listOf("os"),
    "desert_de_verre" to listOf("zenith"),
    "cite_celeste" to listOf("aube"),
    "ziggurat" to listOf("zenith"),
    "dis_cite_de_fer" to listOf("enfer"),
    "gehenna" to listOf("enfer"),
    "cocytus" to listOf("enfer"),
    "tartarus" to listOf("enfer"),
    "pandemonium" to listOf("enfer"),
    "chair_et_nerfs" to listOf("enfer"),
    "braise_eternelle" to listOf("braise"),
    "trone_brise" to listOf("eternite"),
    "palais_des_miroirs" to listOf("cristal"),
    "reve_fievreux" to listOf("vide"),
    "horloge_de_sable" to listOf("machine"),
    "cite_de_cuivre" to listOf("machine"),
    "vide" to listOf("vide"),
    "foret_petrifiee" to listOf("bois"),
    "jardin_d_os" to listOf("os"),
    "necropole_de_sel" to listOf("os"),
    "bibliotheque_noyee" to listOf("profondeurs"),
    "noyau_abyssal" to listOf("vide"),
    "cathedrale_de_cendre" to listOf("cendre"),
    "trone_de_l_ultra" to listOf("eternite"),
)

fun defaultEquipment(): List<Item> = listOf(
    Item("eq_weapon", "Lame du veilleur", "weapon", "rare", "item/long_sword3.png", 4, atk = 9, critPct = 3, value = 64),
    Item("eq_head", "Heaume de fer", "head", "uncommon", "item/helmet3.png", 3, hp = 18, value = 40),
    Item("eq_body", "Cotte de mailles", "body", "rare", "item/scale_mail1.png", 4, hp = 36, vitPct = 4, value = 88),
    Item("eq_hands", "Gantelets de braise", "hands", "uncommon", "item/glove1.png", 3, atk = 5, value = 42),
    Item("eq_feet", "Bottes de mousse", "feet", "uncommon", "item/boots4_green.png", 3, vitPct = 4, value = 40),
    Item("eq_talisman", "Anneau de régénération", "talisman", "rare", "item/ring-regen.png", 4, regen = 0.6, critPct = 2, value = 76)
)

fun defaultInventory(): List<Item> = listOf(
    Item("inv1", "Épée ancienne", "weapon", "epic", "item/greatsword1.png", 5, atk = 24, critPct = 5, value = 140),
    Item("inv2", "Masse runique", "weapon", "rare", "item/mace2.png", 4, atk = 16, critPct = 2, value = 84),
    Item("inv3", "Plate du gardien", "body", "rare", "item/plate1.png", 4, hp = 60, vitPct = 2, value = 96),
    Item("inv4", "Heaume elfique", "head", "rare", "item/elven_leather_helm.png", 4, hp = 24, critPct = 4, value = 80),
    Item("inv5", "Amulette d'âme", "talisman", "epic", "item/amulet-regen.png", 5, regen = 0.4, critPct = 2, value = 160),
    Item("inv6", "Hache de guerre", "weapon", "uncommon", "item/hand_axe2.png", 3, atk = 12, value = 52)
)

fun defaultJournal(): List<JournalEntry> = listOf(
    JournalEntry("Le sentier attend vos pas", nowTime(), "neutral"),
    JournalEntry("Palier 1 — les cryptes s'ouvrent", nowTime(), "good")
)

fun nowTime(): String {
    val d = java.time.LocalDateTime.now()
    return "%02d:%02d".format(d.hour, d.minute)
}

fun slotLabel(slot: String): String = when (slot) {
    "weapon" -> "Arme"
    "head" -> "Tête"
    "body" -> "Torse"
    "hands" -> "Mains"
    "feet" -> "Bottes"
    "talisman" -> "Talisman"
    else -> "Objet"
}

fun rarityLabel(r: String): String = when (r) {
    "uncommon" -> "INHABITUEL"
    "rare" -> "RARE"
    "epic" -> "ÉPIQUE"
    "legendary" -> "LÉGENDAIRE"
    else -> "COMMUN"
}

fun nextRarity(r: String): String = when (r) {
    "common" -> "uncommon"
    "uncommon" -> "rare"
    "rare" -> "epic"
    else -> "legendary"
}

val ITEM_EFFECTS = listOf("vampirisme", "rempart", "frenesie", "chasse", "vitalite", "precision")

val ITEM_SETS = listOf(
    "veilleur", "braise", "givre", "os", "toile", "cendre",
    "forge", "serment", "bois", "abysse", "trone",
    "marais", "profondeurs", "ruche", "jungle", "glace",
    "cristal", "machine", "enfer", "vide", "aube",
    "mangrove", "maree", "prisme", "zenith", "eternite"
)

fun setLabel(name: String): String = when (name) {
    "veilleur" -> "SERVICE DU VEILLEUR"
    "braise" -> "BRAISE ANCIENNE"
    "givre" -> "SERMENT DE GIVRE"
    "os" -> "OSSATURE ANCIENNE"
    "toile" -> "TOILE DES CATACOMBES"
    "cendre" -> "CENDRE ÉTERNELLE"
    "forge" -> "FORGE ABYSSALE"
    "serment" -> "SERMENT DES CIMES"
    "bois" -> "BOIS DES ÂMES"
    "abysse" -> "ABÎME ORGANIQUE"
    "trone" -> "TRÔNE DES ÂMES"
    "marais" -> "MARÉCAGES"
    "profondeurs" -> "PROFONDEURS"
    "ruche" -> "ESSAIM"
    "jungle" -> "JUNGLE"
    "glace" -> "GLACE ÉTERNELLE"
    "cristal" -> "CRISTAL"
    "machine" -> "MACHINE"
    "enfer" -> "ENFER"
    "vide" -> "VIDE"
    "aube" -> "AUBE"
    "mangrove" -> "MANGROVE"
    "maree" -> "MARÉE NOIRE"
    "prisme" -> "PRISME"
    "zenith" -> "ZÉNITH"
    "eternite" -> "ÉTERNITÉ"
    else -> ""
}

fun setBonusDescription(name: String, pieces: Int): String {
    if (pieces < 2) return ""
    return when (name) {
        "veilleur" -> if (pieces >= 6) "+12 % ATQ, +12 % PV" else if (pieces >= 4) "+8 % ATQ, +8 % PV" else "+4 % ATQ, +4 % PV"
        "braise" -> if (pieces >= 6) "+9 % crit., +15 % vol de vie" else if (pieces >= 4) "+6 % crit., +10 % vol de vie" else "+3 % crit., +5 % vol de vie"
        "givre" -> if (pieces >= 6) "+15 % VIT, +0,9 PV/s" else if (pieces >= 4) "+10 % VIT, +0,6 PV/s" else "+5 % VIT, +0,3 PV/s"
        "os" -> if (pieces >= 6) "+12 % ATQ, +12 % PV" else if (pieces >= 4) "+8 % ATQ, +8 % PV" else "+4 % ATQ, +4 % PV"
        "toile" -> if (pieces >= 6) "+9 % VIT, +6 % crit." else if (pieces >= 4) "+6 % VIT, +4 % crit." else "+3 % VIT, +2 % crit."
        "cendre" -> if (pieces >= 6) "+12 % ATQ, +6 % crit." else if (pieces >= 4) "+8 % ATQ, +4 % crit." else "+4 % ATQ, +2 % crit."
        "forge" -> if (pieces >= 6) "+12 % PV, −9 % dégâts" else if (pieces >= 4) "+8 % PV, −6 % dégâts" else "+4 % PV, −3 % dégâts"
        "serment" -> if (pieces >= 6) "+12 % ATQ, +24 % dégâts gardiens" else if (pieces >= 4) "+8 % ATQ, +16 % dégâts gardiens" else "+4 % ATQ, +8 % dégâts gardiens"
        "bois" -> if (pieces >= 6) "+12 % VIT, +1,2 PV/s" else if (pieces >= 4) "+8 % VIT, +0,7 PV/s" else "+4 % VIT"
        "abysse" -> if (pieces >= 6) "+12 % PV, +12 % vol de vie" else if (pieces >= 4) "+8 % PV, +8 % vol de vie" else "+4 % PV, +4 % vol de vie"
        "trone" -> if (pieces >= 6) "+12 % ATQ, +45 % dégâts critiques" else if (pieces >= 4) "+8 % ATQ, +30 % dégâts critiques" else "+4 % ATQ, +15 % dégâts critiques"
        "marais" -> if (pieces >= 6) "+12 % ATQ, +12 % PV" else if (pieces >= 4) "+8 % ATQ, +8 % PV" else "+4 % ATQ, +4 % PV"
        "profondeurs" -> if (pieces >= 6) "+12 % ATQ, +12 % PV" else if (pieces >= 4) "+8 % ATQ, +8 % PV" else "+4 % ATQ, +4 % PV"
        "ruche" -> if (pieces >= 6) "+9 % VIT, +6 % crit." else if (pieces >= 4) "+6 % VIT, +4 % crit." else "+3 % VIT, +2 % crit."
        "jungle" -> if (pieces >= 6) "+12 % VIT, +0,9 PV/s" else if (pieces >= 4) "+8 % VIT, +0,6 PV/s" else "+4 % VIT, +0,3 PV/s"
        "glace" -> if (pieces >= 6) "+15 % VIT, -6 % dégâts" else if (pieces >= 4) "+10 % VIT, -4 % dégâts" else "+5 % VIT, -2 % dégâts"
        "cristal" -> if (pieces >= 6) "+9 % crit., +30 % crit. dmg" else if (pieces >= 4) "+6 % crit., +20 % crit. dmg" else "+3 % crit., +10 % crit. dmg"
        "machine" -> if (pieces >= 6) "+12 % PV, -9 % dégâts" else if (pieces >= 4) "+8 % PV, -6 % dégâts" else "+4 % PV, -3 % dégâts"
        "enfer" -> if (pieces >= 6) "+15 % ATQ, +18 % gardiens" else if (pieces >= 4) "+10 % ATQ, +12 % gardiens" else "+5 % ATQ, +6 % gardiens"
        "vide" -> if (pieces >= 6) "+6 % crit., +12 % vol de vie" else if (pieces >= 4) "+4 % crit., +8 % vol de vie" else "+2 % crit., +4 % vol de vie"
        "aube" -> if (pieces >= 6) "+12 % PV, +0,9 PV/s" else if (pieces >= 4) "+8 % PV, +0,6 PV/s" else "+4 % PV, +0,3 PV/s"
        "mangrove" -> if (pieces >= 6) "+12 % VIT, +0,8 PV/s, -4 % dégâts subis" else if (pieces >= 4) "+8 % VIT, +0,4 PV/s" else "+4 % VIT"
        "maree" -> if (pieces >= 6) "+12 % PV, +8 % vol de vie, +0,4 PV/s" else if (pieces >= 4) "+8 % PV, +4 % vol de vie" else "+4 % PV"
        "prisme" -> if (pieces >= 6) "+6 % crit., +24 % dégâts crit., +4 % ATQ" else if (pieces >= 4) "+4 % crit., +12 % dégâts crit." else "+2 % crit."
        "zenith" -> if (pieces >= 6) "+12 % ATQ, +16 % dégâts gardiens, +4 % VIT" else if (pieces >= 4) "+8 % ATQ, +8 % dégâts gardiens" else "+4 % ATQ"
        "eternite" -> if (pieces >= 6) "+12 % ATQ, +12 % PV, +4 % réduction, +6 % dégâts crit." else if (pieces >= 4) "+8 % ATQ, +8 % PV, +3 % réduction" else "+4 % ATQ, +4 % PV"
        else -> ""
    }
}

fun titleFor(floor: Int): String = when {
    floor >= 500 -> "Légende des Âmes"
    floor >= 101 -> biomeDefFor(floor).title
    floor >= 100 -> "Légende des Âmes"
    floor >= 71 -> "Souverain du Trône"
    floor >= 61 -> "Marcheur de l'Abîme"
    floor >= 51 -> "Veilleur du Bois"
    floor >= 41 -> "Souverain des Cimes"
    floor >= 31 -> "Gardien de la Forge"
    floor >= 21 -> "Marcheur de Cendre"
    floor >= 11 -> "Pèlerin des Abysses"
    floor >= 5 -> "Veilleur des Cryptes"
    else -> "Pèlerin"
}

fun effectLabel(effect: String): String = when (effect) {
    "vampirisme" -> "VAMPIRISME"
    "rempart" -> "REMPART"
    "frenesie" -> "FRÉNÉSIE"
    "chasse" -> "CHASSE"
    "vitalite" -> "VITALITÉ"
    "precision" -> "PRÉCISION"
    else -> ""
}

fun effectDescription(effect: String): String = when (effect) {
    "vampirisme" -> "+8 % des dégâts infligés rendus en PV"
    "rempart" -> "−10 % de dégâts subis"
    "frenesie" -> "+40 % de dégâts critiques"
    "chasse" -> "+25 % de dégâts contre les gardiens"
    "vitalite" -> "+1,2 PV/s"
    "precision" -> "+5 % critique"
    else -> ""
}

fun itemScore(item: Item): Int {
    val effectBonus = when (item.effect) {
        "vampirisme" -> 42
        "rempart" -> 48
        "frenesie" -> 30
        "chasse" -> 26
        "vitalite" -> 38
        "precision" -> 30
        else -> 0
    }
    // Au-delà de 30 points, le critique est déjà au cap (75 %) sur un build
    // normal : ne pas surévaluer les objets critiques dans l'auto-optimisation.
    val critValue = min(item.critPct, 30)
    return (item.atk * 2 + item.hp * 0.6 + item.vitPct * 3 +
        critValue * 4 + item.regen * 20 + effectBonus).roundToInt()
}

fun rarityRank(rarity: String): Int = when (rarity) {
    "legendary" -> 5
    "epic" -> 4
    "rare" -> 3
    "uncommon" -> 2
    else -> 1
}

fun comparisonScore(item: Item): Int =
    if (item.identified) itemScore(item) else rarityRank(item.rarity) * 20 + item.level * 2

fun itemDisplayName(item: Item): String =
    if (item.identified) item.name else "Objet mystérieux"

fun oathsFor(date: LocalDate): OathsState {
    val seed = date.dayOfYear
    val steps = listOf(2_500, 3_000, 3_500, 4_000)[seed % 4]
    return OathsState(
        stepsTarget = steps,
        bossesTarget = if (seed % 3 == 0) 2 else 1,
        chestsTarget = if (seed % 4 == 0) 2 else 1
    )
}

fun rankLabel(floor: Int): String = when {
    floor >= 70 -> "VIII"
    floor >= 60 -> "VII"
    floor >= 50 -> "VI"
    floor >= 40 -> "V"
    floor >= 30 -> "IV"
    floor >= 20 -> "III"
    floor >= 10 -> "II"
    else -> "I"
}

fun milestoneBonus(floor: Int): Int = floor / 10

/** Palier du feu de camp : un par biome tous les 10 paliers, puis cycle des 8 palettes après 100. */
fun fireTier(floor: Int): Int {
    val index = (floor - 1).coerceAtLeast(0) / 10
    return if (floor <= 100) index.coerceAtMost(7) else index % 8
}

fun equipped(state: GameState, slot: String): Item? = state.equipment.firstOrNull { it.slot == slot }

private data class SetBonus(
    val atkPct: Double = 0.0,
    val hpPct: Double = 0.0,
    val vitPct: Double = 0.0,
    val crit: Int = 0,
    val regen: Double = 0.0,
    val lifesteal: Double = 0.0,
    val damageReduction: Double = 0.0,
    val bossDamage: Double = 0.0,
    val critDamage: Double = 0.0
)

private fun setBonusFor(name: String, tier: Int): SetBonus = when (name) {
    "veilleur" -> SetBonus(atkPct = 0.04 * tier, hpPct = 0.04 * tier)
    "braise" -> SetBonus(crit = 3 * tier, lifesteal = 0.05 * tier)
    "givre" -> SetBonus(vitPct = 0.05 * tier, regen = 0.3 * tier)
    "os" -> SetBonus(atkPct = 0.04 * tier, hpPct = 0.04 * tier)
    "toile" -> SetBonus(vitPct = 0.03 * tier, crit = 2 * tier)
    "cendre" -> SetBonus(atkPct = 0.04 * tier, crit = 2 * tier)
    "forge" -> SetBonus(hpPct = 0.04 * tier, damageReduction = 0.03 * tier)
    "serment" -> SetBonus(atkPct = 0.04 * tier, bossDamage = 0.08 * tier)
    "bois" -> SetBonus(vitPct = 0.04 * tier, regen = 0.35 * tier)
    "abysse" -> SetBonus(hpPct = 0.04 * tier, lifesteal = 0.04 * tier)
    "trone" -> SetBonus(atkPct = 0.04 * tier, critDamage = 0.15 * tier)
    "marais" -> SetBonus(atkPct = 0.04 * tier, hpPct = 0.04 * tier)
    "profondeurs" -> SetBonus(atkPct = 0.04 * tier, hpPct = 0.04 * tier)
    "ruche" -> SetBonus(vitPct = 0.03 * tier, crit = 2 * tier)
    "jungle" -> SetBonus(vitPct = 0.04 * tier, regen = 0.35 * tier)
    "glace" -> SetBonus(vitPct = 0.05 * tier, damageReduction = 0.02 * tier)
    "cristal" -> SetBonus(crit = 3 * tier, critDamage = 0.10 * tier)
    "machine" -> SetBonus(hpPct = 0.04 * tier, damageReduction = 0.03 * tier)
    "enfer" -> SetBonus(atkPct = 0.05 * tier, bossDamage = 0.06 * tier)
    "vide" -> SetBonus(crit = 2 * tier, lifesteal = 0.04 * tier)
    "aube" -> SetBonus(hpPct = 0.04 * tier, regen = 0.3 * tier)
    "mangrove" -> SetBonus(
        vitPct = 0.04 * tier,
        regen = if (tier >= 2) 0.4 * (tier - 1) else 0.0,
        damageReduction = if (tier >= 3) 0.04 else 0.0
    )
    "maree" -> SetBonus(
        hpPct = 0.04 * tier,
        lifesteal = if (tier >= 2) 0.04 * (tier - 1) else 0.0,
        regen = if (tier >= 3) 0.4 else 0.0
    )
    "prisme" -> SetBonus(
        crit = 2 * tier,
        critDamage = if (tier >= 2) 0.12 * (tier - 1) else 0.0,
        atkPct = if (tier >= 3) 0.04 else 0.0
    )
    "zenith" -> SetBonus(
        atkPct = 0.04 * tier,
        bossDamage = if (tier >= 2) 0.08 * (tier - 1) else 0.0,
        vitPct = if (tier >= 3) 0.04 else 0.0
    )
    "eternite" -> SetBonus(
        atkPct = 0.04 * tier,
        hpPct = 0.04 * tier,
        damageReduction = when {
            tier >= 3 -> 0.04
            tier >= 2 -> 0.03
            else -> 0.0
        },
        critDamage = if (tier >= 3) 0.06 else 0.0
    )
    else -> SetBonus()
}

fun tenacityMultiplier(stacks: Int): Double =
    1.0 + 0.05 * stacks.coerceIn(0, 5)

/** Index d'arc : 0 pour 1-100, 1 pour 101-200, etc. */
fun arcIndex(floor: Int): Int =
    ((floor - 1).coerceAtLeast(0)) / Balance.Target.ARC_SIZE

fun arcAtkMultiplier(floor: Int): Double =
    1.0 + Balance.Target.ARC_ATK_PCT * arcIndex(floor)

fun arcHpMultiplier(floor: Int): Double =
    1.0 + Balance.Target.ARC_HP_PCT * arcIndex(floor)

fun arcVitMultiplier(floor: Int): Double =
    1.0 + Balance.Target.ARC_VIT_PCT * arcIndex(floor)

fun campLevelCap(floor: Int): Int =
    if (floor >= Balance.Target.EXTENSION_START_FLOOR) {
        Balance.Target.EXTENSION_CAMP_LEVEL
    } else {
        Balance.Target.MAX_CAMP_LEVEL
    }

/**
 * Dernier niveau de « Pas vifs » encore utile.
 *
 * La VIT est plafonnée par [Balance.Target.VIT_CAP] : au-delà, les niveaux
 * supplémentaires ne changent plus l'intervalle d'attaque. On renvoie donc le
 * premier niveau qui atteint le plafond, ou le plafond de camp si la VIT reste
 * sous le cap.
 */
fun maxUsefulSwift(state: GameState): Int {
    val cap = campLevelCap(state.floor)
    fun vitAt(level: Int): Double =
        statsOf(state.copy(upgrades = state.upgrades.copy(swift = level))).vit
    if (vitAt(0) >= Balance.Target.VIT_CAP) return 0
    if (vitAt(cap) < Balance.Target.VIT_CAP) return cap
    var low = 0
    var high = cap
    while (low < high) {
        val mid = (low + high) / 2
        if (vitAt(mid) >= Balance.Target.VIT_CAP) high = mid else low = mid + 1
    }
    return low
}

/** Plafond réel d'une amélioration de camp, `Pas vifs` inclus. */
fun campUpgradeMaxLevel(state: GameState, key: String): Int =
    if (key == "swift") maxUsefulSwift(state) else campLevelCap(state.floor)

/** Une seule courbe de puissance, sans frontière 101. */
fun lootScaleCap(): Double = Balance.Target.ITEM_POWER_CAP

/** Niveaux d'amélioration continus : 20 au palier 1, 40 au palier 500. */
fun itemMaxLevels(floor: Int): Int = min(
    Balance.Target.EXTENSION_ITEM_MAX_LEVELS,
    Balance.Target.ITEM_MAX_LEVELS +
        (0.04 * (floor - 1).coerceAtLeast(0)).roundToInt()
)

/**
 * Plafond d'un nouvel objet ou d'une fusion : le plafond de forge, borné par
 * `palier + ITEM_FLOOR_CAP`. Les objets déjà enregistrés gardent leur maxLevel.
 */
fun maxItemLevelFor(floor: Int, level: Int): Int {
    val forgeCap = itemMaxLevels(floor)
    val headroom = max(Balance.Target.ITEM_FLOOR_CAP, forgeCap)
    return min(level + forgeCap, floor + headroom)
}

/** Statistiques avant application des plafonds globaux (critique, VIT, vol de vie, etc.). */
internal fun uncappedStatsOf(state: GameState): Stats {
    val milestone = milestoneBonus(state.floor)
    val baseAtk = Balance.HERO_ATK_BASE + Balance.HERO_ATK_PER_LEVEL * (state.level - 1) +
        Balance.HERO_ATK_PER_MILESTONE * milestone
    val baseHp = Balance.HERO_HP_BASE + Balance.HERO_HP_PER_LEVEL * (state.level - 1) +
        Balance.HERO_HP_PER_MILESTONE * milestone
    val baseVit = Balance.HERO_VIT_BASE + Balance.HERO_VIT_PER_LEVEL * (state.level - 1)
    var atk = (baseAtk * (1.0 + Balance.Target.CAMP_ATK_PCT * state.upgrades.blade)).roundToInt()
    var maxHp = (baseHp * (1.0 + Balance.Target.CAMP_HP_PCT * state.upgrades.breath)).roundToInt()
    var vit = baseVit * (1.0 + Balance.Target.CAMP_VIT_PCT * state.upgrades.swift)
    var crit = Balance.HERO_CRIT_BASE
    var regen = Balance.HERO_REGEN_BASE
    var lifesteal = 0.0
    var damageReduction = 0.0
    var critDamage = 0.0
    var bossDamage = 0.0
    state.equipment.forEach {
        atk += it.atk
        maxHp += it.hp
        vit += it.vitPct / 100.0
        crit += it.critPct
        regen += it.regen
        when (it.effect) {
            "vampirisme" -> lifesteal += 0.08
            "rempart" -> damageReduction += 0.10
            "frenesie" -> critDamage += 0.40
            "chasse" -> bossDamage += 0.25
            "vitalite" -> regen += 1.2
            "precision" -> crit += 5
        }
    }
    var setAtkPct = 0.0
    var setHpPct = 0.0
    var setVitPct = 0.0
    var setCrit = 0
    var setRegen = 0.0
    var setLifesteal = 0.0
    var setDamageReduction = 0.0
    var setBossDamage = 0.0
    var setCritDamage = 0.0
    state.equipment
        .filter { it.setName.isNotBlank() }
        .groupingBy { it.setName }
        .eachCount()
        .forEach { (setName, count) ->
            if (count < 2) return@forEach
            val tier = when {
                count >= 6 -> 3
                count >= 4 -> 2
                else -> 1
            }
            val bonus = setBonusFor(setName, tier)
            setAtkPct += bonus.atkPct
            setHpPct += bonus.hpPct
            setVitPct += bonus.vitPct
            setCrit += bonus.crit
            setRegen += bonus.regen
            setLifesteal += bonus.lifesteal
            setDamageReduction += bonus.damageReduction
            setBossDamage += bonus.bossDamage
            setCritDamage += bonus.critDamage
        }
    atk = (atk * (1.0 + setAtkPct)).roundToInt()
    maxHp = (maxHp * (1.0 + setHpPct)).roundToInt()
    vit += setVitPct
    crit += setCrit
    regen += setRegen
    lifesteal += setLifesteal
    damageReduction += setDamageReduction
    bossDamage += setBossDamage
    critDamage += setCritDamage
    val now = GameEngine.gameNow(state)
    var damageTaken = 0.0
    state.buffs.filter { it.expiresAt > now }.forEach { buff ->
        when (buff.type) {
            "atk" -> atk = (atk * (1.0 + buff.magnitude)).roundToInt()
            "vit" -> vit *= 1.0 + buff.magnitude
            "crit" -> crit += (buff.magnitude * 100).roundToInt()
            "critDamage" -> critDamage += buff.magnitude
            "def" -> damageReduction += buff.magnitude
            "lifesteal" -> lifesteal += buff.magnitude
            "regen" -> regen += buff.magnitude
            "vulnerable" -> damageTaken += buff.magnitude
        }
    }
    val rule = biomeRuleFor(state.floor)
    atk = (atk * (1.0 + rule.atkPct)).roundToInt()
    maxHp = (maxHp * (1.0 + rule.hpPct)).roundToInt()
    vit *= 1.0 + rule.vitPct
    crit += rule.crit
    regen += rule.regen
    damageReduction += rule.damageReduction
    bossDamage += rule.bossDamage
    val tenacity = tenacityMultiplier(state.tenacity.stacks)
    atk = (atk * tenacity).roundToInt()
    maxHp = (maxHp * tenacity).roundToInt()
    atk = (atk * arcAtkMultiplier(state.floor)).roundToInt()
    maxHp = (maxHp * arcHpMultiplier(state.floor)).roundToInt()
    vit *= arcVitMultiplier(state.floor)
    return Stats(
        atk = atk,
        maxHp = maxHp,
        vit = vit,
        crit = crit,
        regen = regen,
        lifesteal = lifesteal,
        damageReduction = damageReduction,
        critDamage = critDamage,
        bossDamage = bossDamage,
        damageTaken = damageTaken
    )
}

fun statsOf(state: GameState): Stats {
    val raw = uncappedStatsOf(state)
    return raw.copy(
        vit = raw.vit.coerceAtMost(Balance.Target.VIT_CAP),
        crit = raw.crit.coerceAtMost(Balance.Target.CRIT_CAP.toInt()),
        lifesteal = raw.lifesteal.coerceAtMost(Balance.Target.LIFESTEAL_CAP),
        damageReduction = raw.damageReduction.coerceIn(0.0, Balance.Target.DAMAGE_REDUCTION_CAP),
        critDamage = raw.critDamage.coerceAtMost(Balance.Target.CRIT_DAMAGE_CAP),
        bossDamage = raw.bossDamage.coerceAtMost(Balance.Target.BOSS_DAMAGE_CAP)
    )
}

/** Dépassement des plafonds effectifs pour le build courant, utilisé par le rapport d'équilibrage. */
fun statCapsOverflow(state: GameState): Map<String, Double> {
    val raw = uncappedStatsOf(state)
    val ferveur = state.ferveur.coerceIn(0, 100)
    val speedCeiling = 1000.0 / (
        Balance.Target.HERO_MIN_INTERVAL_MS * (1.0 + 0.004 * ferveur)
        )
    val vitCapEffective = min(Balance.Target.VIT_CAP, speedCeiling)
    fun positive(value: Double): Double {
        val safe = if (value > 0.0 && value < 1e-9) 0.0 else value
        val rounded = kotlin.math.round(safe.coerceAtLeast(0.0) * 10_000.0) / 10_000.0
        return rounded
    }
    return linkedMapOf(
        "crit" to positive(raw.crit - Balance.Target.CRIT_CAP),
        "vit" to positive(raw.vit - vitCapEffective),
        "damageReduction" to positive(raw.damageReduction - Balance.Target.DAMAGE_REDUCTION_CAP),
        "lifesteal" to positive(raw.lifesteal - Balance.Target.LIFESTEAL_CAP),
        "bossDamage" to positive(raw.bossDamage - Balance.Target.BOSS_DAMAGE_CAP),
        "critDamage" to positive(raw.critDamage - Balance.Target.CRIT_DAMAGE_CAP)
    )
}

/** Résultat chiffré de l'évaluation d'un build d'équipement (score de build de l'auto-optimisation). */
data class BuildScore(
    val normalDps: Double,
    val bossDps: Double,
    val ehp: Double,
    val sustain: Double,
    val survival: Double,
    val utility: Double,
    val maxHp: Int
)

/**
 * Évalue un ensemble d'équipement dans un état normalisé : sans buffs temporaires,
 * ferveur supposée à 100 pour l'intervalle, ténacité/biome/arc/upgrades courants.
 */
fun evaluateBuild(state: GameState, equipment: List<Item> = state.equipment): BuildScore {
    val normalized = state.copy(equipment = equipment, buffs = emptyList())
    val s = statsOf(normalized)
    val interval = maxOf(
        Balance.Target.HERO_MIN_INTERVAL_MS / 1000.0,
        1.0 / (s.vit * 1.4)
    )
    val normalDps = s.atk *
        (1.0 + (s.crit / 100.0) * (0.6 + s.critDamage)) / interval
    val bossDps = normalDps * (1.0 + s.bossDamage)
    val ehp = s.maxHp / (1.0 - s.damageReduction)
    val sustain = min(
        s.maxHp * Balance.Target.LIFESTEAL_PER_SECOND_CAP,
        bossDps * s.lifesteal
    ) + s.maxHp * 0.002 + maxOf(0.0, s.regen - 0.6) / 3.0
    val survival = ehp + 18.0 * sustain
    val utility = kotlin.math.sqrt(bossDps.coerceAtLeast(0.0) * survival.coerceAtLeast(0.0))
    return BuildScore(
        normalDps = normalDps,
        bossDps = bossDps,
        ehp = ehp,
        sustain = sustain,
        survival = survival,
        utility = utility,
        maxHp = s.maxHp
    )
}

fun xpNext(level: Int): Int {
    val growthLevel = level.coerceAtMost(Balance.Target.EXTENSION_XP_LEVEL)
    val base = Balance.XP_BASE * Balance.Target.XP_GROWTH.pow(growthLevel - 1)
    val extension = if (level > Balance.Target.EXTENSION_XP_LEVEL) {
        Balance.Target.EXTENSION_XP_GROWTH.pow(level - Balance.Target.EXTENSION_XP_LEVEL)
    } else {
        1.0
    }
    return (base * extension).roundToInt()
}

fun xpFloorMultiplier(floor: Int): Double =
    1.0 + Balance.Target.XP_FLOOR_MULT * (floor - 1).coerceAtLeast(0)

fun xpCatchUpMultiplier(playerLevel: Int, floor: Int): Double =
    if (playerLevel < floor - Balance.Target.XP_CATCHUP_LEVEL_GAP) {
        Balance.Target.XP_CATCHUP_MULT
    } else {
        1.0
    }

fun mobXpReward(enemyLevel: Int, floor: Int, playerLevel: Int, elite: Boolean): Int =
    (
        (Balance.XP_MOB_BASE + Balance.XP_MOB_PER_LEVEL * enemyLevel) *
            (if (elite) Balance.XP_ELITE_MULT else 1.0) *
            xpFloorMultiplier(floor) *
            xpCatchUpMultiplier(playerLevel, floor)
        ).roundToInt()

fun bossXpReward(enemyLevel: Int, floor: Int, playerLevel: Int): Int =
    (
        Balance.XP_BOSS_MULT *
            (Balance.XP_MOB_BASE + Balance.XP_MOB_PER_LEVEL * enemyLevel) *
            xpFloorMultiplier(floor) *
            xpCatchUpMultiplier(playerLevel, floor)
        ).roundToInt()

fun lootFloorScale(floor: Int): Double =
    min(
        lootScaleCap(),
        1.0 + Balance.Target.LOOT_FLOOR_SCALE * (floor - 1).coerceAtLeast(0)
    )

/**
 * Niveau effectif du butin : suit le héros qui avance plus vite que son palier,
 * sans dépasser palier + 10. Conserve l'identité de biome via `floor`.
 */
fun lootFloorFor(floor: Int, level: Int): Int =
    min(floor + 10, max(floor, level - 10))

fun rarityMultiplier(rarity: String): Double = when (rarity) {
    "uncommon" -> Balance.Target.RARITY_UNCOMMON
    "rare" -> Balance.Target.RARITY_RARE
    "epic" -> Balance.Target.RARITY_EPIC
    "legendary" -> Balance.Target.RARITY_LEGENDARY
    else -> 1.0
}

/** Plafond de critique d'une pièce, toutes raretés (23 points). */
fun critPctCapFor(rarity: String): Int = Balance.Target.ITEM_CRIT_PCT_CAP

/** Plafond de VIT d'une pièce, toutes raretés (100 %). */
fun vitPctCapFor(rarity: String): Int = Balance.Target.ITEM_VIT_PCT_CAP

internal fun lootCritScale(lootFloor: Int): Double = min(
    Balance.Target.LOOT_CRIT_SCALE_CAP,
    1.0 + Balance.Target.LOOT_CRIT_FLOOR_SCALE *
        (lootFloor - 1).coerceAtLeast(0)
)

internal fun lootVitScale(lootFloor: Int): Double = min(
    Balance.Target.LOOT_VIT_SCALE_CAP,
    1.0 + Balance.Target.LOOT_VIT_FLOOR_SCALE *
        (lootFloor - 1).coerceAtLeast(0)
)

/**
 * Affixe en pourcentage d'un butin : 0 reste 0, sinon courbe douce dédiée
 * (critique ou VIT) multipliée par la rareté et bornée par le plafond de la
 * rareté. Évite les valeurs absurdes qui finissaient par saturer les caps.
 */
internal fun scaledLootPercentAffix(
    baseValue: Int,
    rarity: String,
    lootFloor: Int,
    crit: Boolean
): Int {
    if (baseValue <= 0) return 0
    val scale = if (crit) lootCritScale(lootFloor) else lootVitScale(lootFloor)
    val cap = if (crit) critPctCapFor(rarity) else vitPctCapFor(rarity)
    return max(1, (baseValue * rarityMultiplier(rarity) * scale).roundToInt())
        .coerceAtMost(cap)
}

/** Seuil d'auto-ration : 40 % avant la pression pleine, 30 % au palier 81 et plus. */
fun autoRationThresholdFor(floor: Int): Double =
    if (floor >= Balance.Target.BOSS_PRESSURE_RAMP_END) {
        Balance.Target.AUTO_RATION_THRESHOLD_FULL
    } else {
        Balance.Target.AUTO_RATION_THRESHOLD
    }

fun maxUpgradeLevel(item: Item): Int =
    if (item.maxLevel > 0) item.maxLevel else item.level + Balance.Target.ITEM_MAX_LEVELS

fun isMaxLevel(item: Item): Boolean = item.level >= maxUpgradeLevel(item)

fun powerOf(state: GameState): Int = statsOf(state).power

fun tierName(ferveur: Int): String = when {
    ferveur >= 100 -> "Âme ardente"
    ferveur >= 75 -> "Tempête"
    ferveur >= 50 -> "Fournaise"
    ferveur >= 25 -> "Braise"
    else -> "Tison"
}

fun tierIndex(ferveur: Int): Int = when {
    ferveur >= 100 -> 4
    ferveur >= 75 -> 3
    ferveur >= 50 -> 2
    ferveur >= 25 -> 1
    else -> 0
}

fun biomeBossFor(floor: Int): BossTemplate {
    val pool = mobPoolFor(floor)
    val def = biomeDefFor(floor)
    val index = ((floor - def.fromFloor) % pool.bosses.size).coerceAtLeast(0)
    return pool.bosses[index]
}

fun bossFor(floor: Int): BossTemplate = when {
    floor == 500 -> BossTemplate("L'Âme Première", "mon/cerebov.png")
    floor == 400 -> BossTemplate("Lom Lobon, le Vent", "mon/lom_lobon.png")
    floor == 300 -> BossTemplate("Tiamat, la Mère", "mon/tiamat.png")
    floor == 200 -> BossTemplate("Géryon, le Triple", "mon/geryon_new.png")
    floor == 100 -> BossTemplate("Asmodée", "mon/asmodeus.png")
    floor == 90 -> BossTemplate("Vice-roi déchu", "mon/throne_vice_roi.png")
    floor == 80 -> BossTemplate("Héraut du Trône", "mon/throne_heraut.png")
    floor % 50 == 0 -> BossTemplate("Dragon de givre", "mon/ice_dragon.png")
    floor % 25 == 0 -> BossTemplate("Mère des Abysses", "mon/jormungandr_mother.png")
    else -> biomeBossFor(floor)
}

fun upgradeCost(key: String, currentLevel: Int, floor: Int = 1): Int {
    val (base, mult) = when (key) {
        "blade" -> Balance.CAMP_BLADE_COST_BASE to Balance.CAMP_BLADE_COST_MULT
        "breath" -> Balance.CAMP_BREATH_COST_BASE to Balance.CAMP_BREATH_COST_MULT
        "swift" -> Balance.CAMP_SWIFT_COST_BASE to Balance.CAMP_SWIFT_COST_MULT
        else -> Balance.CAMP_BLADE_COST_BASE to Balance.CAMP_BLADE_COST_MULT
    }
    val floorFactor = 1.0 + Balance.Target.CAMP_COST_FLOOR_FACTOR * (floor - 1).coerceAtLeast(0)
    return (Math.ceil(base * mult.pow(currentLevel.toDouble()) * floorFactor / 5.0) * 5).toInt()
}

fun upgradeLevel(state: GameState, key: String): Int = when (key) {
    "blade" -> state.upgrades.blade
    "breath" -> state.upgrades.breath
    "swift" -> state.upgrades.swift
    else -> 0
}

fun upgradeName(key: String): String = when (key) {
    "blade" -> "Lame affûtée"
    "breath" -> "Souffle ancien"
    "swift" -> "Pas vifs"
    else -> "Amélioration"
}

fun upgradeDesc(key: String): String = when (key) {
    "blade" -> "+1,5 % ATQ par niveau"
    "breath" -> "+1,5 % PV max par niveau"
    "swift" -> "+1 % VIT par niveau"
    else -> ""
}

fun upgradeIcon(key: String): String = when (key) {
    "blade" -> "item/long_sword3.png"
    "breath" -> "item/i-heal-wounds.png"
    "swift" -> "item/boots4_green.png"
    else -> "item/long_sword3.png"
}

fun statLine(item: Item): String {
    val parts = mutableListOf<String>()
    if (item.atk != 0) parts += "+${item.atk} ATQ"
    if (item.hp != 0) parts += "+${item.hp} PV"
    if (item.vitPct != 0) parts += "+${item.vitPct} % VIT"
    if (item.critPct != 0) parts += "+${item.critPct} % crit."
    if (item.regen != 0.0) parts += "+${"%.1f".format(item.regen)} PV/s"
    return parts.joinToString(" · ")
}

fun todayString(): String = LocalDate.now().toString()

fun currentStepDelta(state: GameState, total: Int): Int = max(0, total - state.processedSteps)

fun clampFerveur(steps: Int): Int = min(100, steps / 50)

fun chestRemainingMs(chest: ChestData, now: Long = System.currentTimeMillis()): Long =
    if (chest.expiresAt <= 0L) Long.MAX_VALUE else (chest.expiresAt - now).coerceAtLeast(0L)

fun formatRemaining(ms: Long): String {
    if (ms == Long.MAX_VALUE) return "—"
    if (ms <= 0L) return "expiré"
    val totalMinutes = ms / 60_000L
    val hours = totalMinutes / 60L
    val minutes = totalMinutes % 60L
    return if (hours > 0) "${hours} h ${minutes.toString().padStart(2, '0')}" else "${minutes} min"
}

fun GameState.deepCopy(): GameState = copy(
    upgrades = upgrades.copy(),
    equipment = equipment.toList(),
    inventory = inventory.toList(),
    journal = journal.toList(),
    fight = fight?.copy(),
    chest = chest?.copy(),
    oaths = oaths.copy(),
    stepLedger = stepLedger.toMap(),
    offlineReport = offlineReport?.copy(),
    chestQueue = chestQueue.map { it.copy() },
    stash = stash.toList(),
    legend = legend.toList(),
    chapterCardsSeen = chapterCardsSeen.toSet(),
    bestiary = bestiary.toMap(),
    setPiecesDiscovered = setPiecesDiscovered.mapValues { it.value.toList() },
    consumables = consumables.toMap(),
    buffs = buffs.toList(),
    special = special?.let { it.copy(offer = it.offer?.copy()) }
)
