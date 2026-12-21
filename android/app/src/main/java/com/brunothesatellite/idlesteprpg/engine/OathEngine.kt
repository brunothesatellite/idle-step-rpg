package com.brunothesatellite.idlesteprpg.engine

import java.time.LocalDate
import kotlin.math.roundToInt
import kotlin.random.Random

enum class OathFamily {
    WALK,
    DISTANCE,
    GUARDIANS,
    HUNT,
    CHESTS,
    FORGE,
    CAMP,
    ENCOUNTERS
}

enum class OathMetric {
    STEPS,
    FLOORS_GAINED,
    BOSSES,
    HUNTS,
    ELITES,
    CHESTS,
    FUSIONS,
    UPGRADES,
    RESTS,
    GOLD_EARNED,
    GOLD_SPENT,
    SPECIALS,
    CREATURES_DISCOVERED,
    SET_PIECES
}

enum class OathScale {
    NONE,
    STEPS,
    GOLD
}

data class OathDef(
    val id: String,
    val family: OathFamily,
    val titleFr: String,
    val titleEn: String,
    val metric: OathMetric,
    val baseTarget: Int,
    val scale: OathScale = OathScale.NONE
) {
    fun title(language: String): String = if (language == "fr") titleFr else titleEn
}

data class OathReward(
    val gold: Int,
    val shards: Int,
    val itemChance: Double = 0.0,
    val xp: Int = 0
)

/**
 * Moteur des 24 serments quotidiens : définitions, éligibilité, tirage
 * déterministe et progression. Les cibles sont figées au tirage.
 */
object OathEngine {
    const val POOL_VERSION = 1

    val ALL = listOf(
        OathDef("oath_steps_3k", OathFamily.WALK, "3 000 pas", "3,000 steps", OathMetric.STEPS, 3_000, OathScale.STEPS),
        OathDef("oath_steps_5k", OathFamily.WALK, "5 000 pas", "5,000 steps", OathMetric.STEPS, 5_000, OathScale.STEPS),
        OathDef("oath_steps_8k", OathFamily.WALK, "8 000 pas", "8,000 steps", OathMetric.STEPS, 8_000, OathScale.STEPS),

        OathDef("oath_floor_1", OathFamily.DISTANCE, "Gagner 1 palier", "Gain 1 floor", OathMetric.FLOORS_GAINED, 1),
        OathDef("oath_floor_2", OathFamily.DISTANCE, "Gagner 2 paliers", "Gain 2 floors", OathMetric.FLOORS_GAINED, 2),
        OathDef("oath_floor_3", OathFamily.DISTANCE, "Gagner 3 paliers", "Gain 3 floors", OathMetric.FLOORS_GAINED, 3),

        OathDef("oath_boss_1", OathFamily.GUARDIANS, "Vaincre 1 gardien", "Defeat 1 guardian", OathMetric.BOSSES, 1),
        OathDef("oath_boss_2", OathFamily.GUARDIANS, "Vaincre 2 gardiens", "Defeat 2 guardians", OathMetric.BOSSES, 2),
        OathDef("oath_boss_3", OathFamily.GUARDIANS, "Vaincre 3 gardiens", "Defeat 3 guardians", OathMetric.BOSSES, 3),

        OathDef("oath_hunt_1", OathFamily.HUNT, "Réussir 1 Chasse", "Complete 1 Hunt", OathMetric.HUNTS, 1),
        OathDef("oath_elite_3", OathFamily.HUNT, "Vaincre 3 élites", "Defeat 3 elites", OathMetric.ELITES, 3),
        OathDef("oath_elite_5", OathFamily.HUNT, "Vaincre 5 élites", "Defeat 5 elites", OathMetric.ELITES, 5),

        OathDef("oath_chest_1", OathFamily.CHESTS, "Ouvrir 1 coffre", "Open 1 chest", OathMetric.CHESTS, 1),
        OathDef("oath_chest_2", OathFamily.CHESTS, "Ouvrir 2 coffres", "Open 2 chests", OathMetric.CHESTS, 2),
        OathDef("oath_chest_3", OathFamily.CHESTS, "Ouvrir 3 coffres", "Open 3 chests", OathMetric.CHESTS, 3),

        OathDef("oath_fusion_1", OathFamily.FORGE, "Fusionner 1 objet", "Fuse 1 item", OathMetric.FUSIONS, 1),
        OathDef("oath_fusion_2", OathFamily.FORGE, "Fusionner 2 objets", "Fuse 2 items", OathMetric.FUSIONS, 2),
        OathDef("oath_upgrade_1", OathFamily.FORGE, "Améliorer 1 pièce", "Upgrade 1 item", OathMetric.UPGRADES, 1),

        OathDef("oath_rest_1", OathFamily.CAMP, "Se reposer 1 fois", "Rest once", OathMetric.RESTS, 1),
        OathDef("oath_gold_500", OathFamily.CAMP, "Gagner 500 or", "Earn 500 gold", OathMetric.GOLD_EARNED, 500, OathScale.GOLD),
        OathDef("oath_gold_spend_300", OathFamily.CAMP, "Dépenser 300 or", "Spend 300 gold", OathMetric.GOLD_SPENT, 300, OathScale.GOLD),

        OathDef("oath_special_1", OathFamily.ENCOUNTERS, "Résoudre 1 rencontre", "Resolve 1 encounter", OathMetric.SPECIALS, 1),
        OathDef("oath_creature_1", OathFamily.ENCOUNTERS, "Découvrir 1 créature", "Discover 1 creature", OathMetric.CREATURES_DISCOVERED, 1),
        OathDef("oath_set_1", OathFamily.ENCOUNTERS, "Trouver 1 pièce de set", "Find 1 set piece", OathMetric.SET_PIECES, 1)
    )

    val byId: Map<String, OathDef> = ALL.associateBy { it.id }

    private val SET_SLOTS = setOf("weapon", "head", "body", "hands", "feet", "talisman")
    private val UNIVERSAL_IDS = listOf("oath_steps_3k", "oath_chest_1", "oath_boss_1")

    fun def(id: String): OathDef? = byId[id]

    fun scaleFactor(scale: OathScale, floor: Int): Double = when (scale) {
        OathScale.NONE -> 1.0
        OathScale.STEPS -> when {
            floor <= 49 -> 1.00
            floor <= 199 -> 1.10
            floor <= 399 -> 1.20
            else -> 1.25
        }
        OathScale.GOLD -> when {
            floor <= 49 -> 1.00
            floor <= 199 -> 1.50
            floor <= 399 -> 2.00
            else -> 2.50
        }
    }

    fun scaledTarget(def: OathDef, floor: Int): Int =
        (def.baseTarget * scaleFactor(def.scale, floor)).roundToInt()

    fun progress(def: OathDef, state: GameState): Int = when (def.metric) {
        OathMetric.STEPS -> state.stepsToday
        OathMetric.FLOORS_GAINED -> state.floorsGainedToday
        OathMetric.BOSSES -> state.bossesToday
        OathMetric.HUNTS -> state.huntsToday
        OathMetric.ELITES -> state.elitesToday
        OathMetric.CHESTS -> state.chestsToday
        OathMetric.FUSIONS -> state.fusionsToday
        OathMetric.UPGRADES -> state.upgradesToday
        OathMetric.RESTS -> state.restsToday
        OathMetric.GOLD_EARNED -> state.goldEarnedToday
        OathMetric.GOLD_SPENT -> state.goldSpentToday
        OathMetric.SPECIALS -> state.specialsToday
        OathMetric.CREATURES_DISCOVERED -> state.creaturesDiscoveredToday
        OathMetric.SET_PIECES -> state.setPiecesFoundToday
    }

    fun rewardFor(family: OathFamily, floor: Int = 1, playerLevel: Int = 1): OathReward {
        val base = baseRewardFor(family)
        return base.copy(
            gold = flatReward(base.gold, floor),
            xp = oathXp(base.gold, floor, playerLevel)
        )
    }

    private fun baseRewardFor(family: OathFamily): OathReward = when (family) {
        OathFamily.WALK -> OathReward(120, 1)
        OathFamily.DISTANCE -> OathReward(150, 1)
        OathFamily.GUARDIANS -> OathReward(220, 2)
        OathFamily.HUNT -> OathReward(200, 2)
        OathFamily.CHESTS -> OathReward(140, 1, 0.25)
        OathFamily.FORGE -> OathReward(150, 1, 0.20)
        OathFamily.CAMP -> OathReward(100, 1)
        OathFamily.ENCOUNTERS -> OathReward(180, 1, 0.20)
    }

    /**
     * Garantit un trio cohérent pour la date. Sans changement de date, ne
     * touche à rien : progression et réclamations persistent au redémarrage.
     */
    fun ensure(state: GameState, date: LocalDate) {
        val key = date.toString()
        val o = state.oaths
        // Sauvegarde v12 chargée le même jour : conserver les réclamations.
        if (o.date.isEmpty() && o.selected.isEmpty() &&
            (o.stepsClaimed || o.bossesClaimed || o.chestsClaimed)
        ) {
            migrateLegacy(state, key)
            return
        }
        if (o.date == key) {
            if (o.selected.isEmpty()) migrateLegacy(state, key)
            return
        }
        val previous = o.selected.map { it.id }.ifEmpty { o.previousIds }
        o.previousIds = previous
        o.date = key
        o.perfectDayCounted = false
        o.specialGuaranteed = false
        o.selected = draw(state, date)
        o.specialGuaranteed = o.selected.any { it.id == "oath_special_1" }
        o.stepsClaimed = false
        o.bossesClaimed = false
        o.chestsClaimed = false
    }

    /**
     * Sauvegarde v12 en cours de journée : conserve les trois anciens serments
     * et leurs réclamations pour ne rien perdre avant le prochain jour.
     */
    private fun migrateLegacy(state: GameState, key: String) {
        val o = state.oaths
        val legacyClaimed = o.stepsClaimed || o.bossesClaimed || o.chestsClaimed
        o.date = key
        if (!legacyClaimed) {
            o.selected = draw(state, LocalDate.parse(key))
            o.specialGuaranteed = o.selected.any { it.id == "oath_special_1" }
            return
        }
        o.selected = listOf(
            OathProgress("oath_steps_3k", o.stepsTarget, state.stepsToday, o.stepsClaimed),
            OathProgress("oath_boss_1", o.bossesTarget, state.bossesToday, o.bossesClaimed),
            OathProgress("oath_chest_1", o.chestsTarget, state.chestsToday, o.chestsClaimed)
        )
    }

    fun draw(state: GameState, date: LocalDate): List<OathProgress> {
        val seed = date.toEpochDay() * 1_000L + POOL_VERSION
        val rnd = Random(seed)
        val eligible = ALL.filter { isEligible(state, it, scaledTarget(it, state.floor)) }
        val byFamily = eligible.groupBy { it.family }.toMutableMap()
        UNIVERSAL_IDS.forEach { id ->
            val def = byId[id] ?: return@forEach
            if (byFamily[def.family].isNullOrEmpty()) byFamily[def.family] = listOf(def)
        }

        val previous = state.oaths.selected.map { it.id }.ifEmpty { state.oaths.previousIds }
        var attempt = 0
        while (attempt < 12) {
            val chosen = pickTrio(byFamily, rnd)
            if (previous.isEmpty() || chosen.map { it.id }.sorted() != previous.sorted()) {
                return chosen.map {
                    OathProgress(
                        id = it.id,
                        target = scaledTarget(it, state.floor),
                        progress = progress(it, state).coerceAtMost(scaledTarget(it, state.floor)),
                        claimed = false
                    )
                }
            }
            attempt++
        }
        return pickTrio(byFamily, rnd).map {
            OathProgress(
                id = it.id,
                target = scaledTarget(it, state.floor),
                progress = progress(it, state).coerceAtMost(scaledTarget(it, state.floor)),
                claimed = false
            )
        }
    }

    private fun pickTrio(
        byFamily: Map<OathFamily, List<OathDef>>,
        rnd: Random
    ): List<OathDef> {
        val families = byFamily.keys.filter { byFamily[it].orEmpty().isNotEmpty() }.toMutableList()
        val walk = OathFamily.WALK
        val chests = OathFamily.CHESTS
        val mandatory = when {
            walk in families && chests in families -> if (rnd.nextBoolean()) walk else chests
            walk in families -> walk
            chests in families -> chests
            else -> families.firstOrNull() ?: walk
        }
        val chosenFamilies = mutableListOf(mandatory)
        val rest = families.filter { it != mandatory }.shuffled(rnd)
        for (family in rest) {
            if (chosenFamilies.size >= 3) break
            chosenFamilies += family
        }
        OathFamily.entries.forEach { family ->
            if (chosenFamilies.size >= 3) return@forEach
            if (family !in chosenFamilies) chosenFamilies += family
        }
        return chosenFamilies.take(3).map { family ->
            val options = byFamily[family].orEmpty().ifEmpty {
                listOfNotNull(UNIVERSAL_IDS.mapNotNull { byId[it] }.firstOrNull { it.family == family })
            }
            options.random(rnd)
        }
    }

    fun isEligible(state: GameState, def: OathDef, target: Int): Boolean = when (def.id) {
        "oath_floor_1", "oath_floor_2", "oath_floor_3" ->
            !state.holdFloor && state.floor + def.baseTarget <= 500
        "oath_hunt_1", "oath_elite_3", "oath_elite_5" -> hasHuntablePrey(state)
        "oath_fusion_1" -> fusableItemCount(state) >= 3
        "oath_fusion_2" -> fusableItemCount(state) >= 6
        "oath_upgrade_1" -> canUpgradeAny(state)
        "oath_rest_1" -> canRestToday(state)
        "oath_gold_spend_300" -> state.gold >= target && anyPurchasePossible(state)
        "oath_creature_1" -> hasAccessibleUnknownCreature(state)
        "oath_set_1" -> hasIncompleteSetInCurrentBiome(state)
        "oath_special_1" -> state.endingSeen || state.floor >= 1
        else -> true
    }

    private fun fusableItemCount(state: GameState): Int =
        state.inventory
            .filter { it.identified && !it.locked }
            .groupBy { Triple(it.slot, it.rarity, it.slot == "hands" && isShield(it)) }
            .values
            .sumOf { items -> (items.size / 3) * 3 }

    private fun canUpgradeAny(state: GameState): Boolean {
        if (state.shards < 1) return false
        val items = state.inventory + state.equipment
        return items.any {
            it.identified && !isMaxLevel(it) && state.gold >= GameEngine.upgradeCost(it)
        }
    }

    private fun canRestToday(state: GameState): Boolean {
        if (state.rations > 0) return true
        return state.freeRestDay != state.day || state.freeRestUses < Balance.Target.FREE_REST_PER_DAY
    }

    private fun anyPurchasePossible(state: GameState): Boolean {
        val campCost = listOf("blade", "breath", "swift").minOf {
            val level = upgradeLevel(state, it)
            if (level >= campUpgradeMaxLevel(state, it)) Int.MAX_VALUE
            else upgradeCost(it, level, state.floor)
        }
        if (campCost != Int.MAX_VALUE && state.gold >= campCost) return true
        if (state.gold >= GameEngine.campConsumablePrice(state, "potion_soin")) return true
        if (canUpgradeAny(state)) return true
        return state.mode == "gate" && state.gold >= GameEngine.bossRerollCost(state)
    }

    private fun hasHuntablePrey(state: GameState): Boolean =
        allMobTemplates().any { mob ->
            val location = mobLocation(mob.name)
            location != null && state.floor >= location.fromFloor && !isMobDiscovered(state, mob.id)
        }

    private fun hasAccessibleUnknownCreature(state: GameState): Boolean {
        if (state.firstSeen.size >= allMobTemplates().size) return false
        if (hasHuntablePrey(state)) return true
        val pool = BIOME_POOLS[biomeKeyFor(state.floor)] ?: return false
        return (pool.easy + pool.mid + pool.hard).any { !isMobDiscovered(state, it.id) }
    }

    private fun hasIncompleteSetInCurrentBiome(state: GameState): Boolean {
        val sets = BIOME_SETS[biomeKeyFor(state.floor)].orEmpty()
        return sets.any { set ->
            val discovered = discoveredSetSlots(state, set)
            !SET_SLOTS.all { it in discovered }
        }
    }
}
