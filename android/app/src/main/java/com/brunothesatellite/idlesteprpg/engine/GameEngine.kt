package com.brunothesatellite.idlesteprpg.engine

import java.time.LocalDate
import java.time.temporal.IsoFields
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlin.math.sqrt
import kotlin.random.Random

data class OfflineSim(
    val combats: Int,
    val gold: Int,
    val floors: Int,
    val kills: Int,
    val bosses: Int = 0,
    val defeats: Int = 0,
    val stoppedOnBoss: Boolean = false,
    val levels: Int = 0,
    val chests: Int = 0,
    val stoppedOnSpecial: Boolean = false,
    val stoppedOnChest: Boolean = false,
    val lootItems: List<String> = emptyList(),
    val consumables: Int = 0,
    val rations: Int = 0,
    val shards: Int = 0,
    val defeated: Boolean = false
)

/**
 * Résultat détaillé d'une action de forge, pour n'annoncer au joueur
 * que ce qui manque réellement.
 */
sealed interface ForgeOutcome {
    data object Success : ForgeOutcome
    data object NotFound : ForgeOutcome
    data object NotIdentified : ForgeOutcome
    data object Locked : ForgeOutcome
    data object MaxLevel : ForgeOutcome

    /** [gold] et [shards] valent 0 quand la ressource est suffisante. */
    data class Missing(val gold: Int, val shards: Int) : ForgeOutcome
}

data class AbsenceSim(
    val elapsedMs: Long,
    val simulatedMs: Long,
    val stepsConsumed: Int,
    val remainingBank: Int,
    val combats: Int,
    val bosses: Int,
    val gold: Int,
    val floors: Int,
    val kills: Int,
    val levels: Int,
    val chests: Int,
    val stoppedOnSpecial: Boolean,
    val skippedCamp: Boolean,
    val defeated: Boolean,
    val stoppedOnBoss: Boolean = false,
    val stoppedOnChest: Boolean = false,
    val lootItems: List<String> = emptyList(),
    val consumables: Int = 0,
    val rations: Int = 0,
    val shards: Int = 0,
    /** Défaites subies pendant la simulation, prolongation de combat comprise. */
    val defeats: Int = 0
)

data class SpecialOutcome(
    val text: String,
    val good: Boolean
)

object GameEngine {

    private val rnd = Random.Default

    /** Stocks cibles achetés automatiquement quand l'auto-soin est actif. */
    val AUTO_HEAL_TARGETS: List<Pair<String, Int>> =
        listOf("potion_soin" to 5, "elixir_veilleur" to 2)

    /** Horloge de jeu : temps qui n'avance que pendant les ticks. */
    fun gameNow(state: GameState): Long =
        if (state.gameClockMs > 0L) state.gameClockMs else System.currentTimeMillis()

    fun ensureGameClock(state: GameState) {
        if (state.gameClockMs <= 0L) state.gameClockMs = System.currentTimeMillis()
    }

    /** Reserve le prochain rang d'apparition d'un evenement de marche. */
    private fun nextEventSeq(state: GameState): Long {
        state.eventSeq += 1L
        return state.eventSeq
    }

    fun migrate(state: GameState): GameState {
        // v13 → v14 : les anciens timers étaient en heure réelle. On démarre
        // l'horloge de jeu à l'instant courant ; les deadlines encore futures
        // restent valides et les prochaines pauses les gèleront réellement.
        // Les timestamps de ferveur restent en heure réelle : on ne les rebase
        // pas sur gameClockMs.
        val now = System.currentTimeMillis()
        if (state.gameClockMs <= 0L) {
            state.gameClockMs = now
        } else if (state.version == 14) {
            // v14 → v15 : lastStepAt/ferveurDecayAt avaient été écrits sur
            // l'horloge de jeu (qui peut retarder sur le temps réel après une
            // pause ou une absence peu simulée). On les ramène en temps réel
            // en conservant leur écart avec gameClockMs.
            val offset = (now - state.gameClockMs).coerceAtLeast(0L)
            if (offset > 0L) {
                if (state.lastStepAt > 0L) {
                    state.lastStepAt = (state.lastStepAt + offset).coerceAtMost(now)
                }
                if (state.ferveurDecayAt > 0L) {
                    state.ferveurDecayAt = (state.ferveurDecayAt + offset).coerceAtMost(now)
                }
            }
        }
        if (state.totalSteps <= 0 && state.stepLedger.isNotEmpty()) {
            state.totalSteps = state.stepLedger.values.sum()
        }
        if (state.lastActiveDay.isBlank()) state.lastActiveDay = state.day
        if (state.bossKills.isEmpty() && state.bestiary.isNotEmpty()) {
            val kills = mutableMapOf<String, Int>()
            allBossTemplates().forEach { boss ->
                val count = state.bestiary.entries
                    .filter { it.key == boss.name || it.key.startsWith("${boss.name} ·") }
                    .sumOf { it.value }
                if (count > 0) kills[boss.name] = count
            }
            if (kills.isNotEmpty()) state.bossKills = kills
        }
        // Les anciennes sauvegardes stockaient le nom du gardien avec son
        // modificateur ("Balrug · BLINDÉ"). On fusionne ces clés vers le nom de
        // base pour que le bestiaire et le Codex restent cohérents.
        if (state.bestiary.isNotEmpty()) {
            val merged = state.bestiary.toMutableMap()
            var changed = false
            allBossTemplates().forEach { boss ->
                val keys = merged.keys.filter { it == boss.name || it.startsWith("${boss.name} ·") }
                if (keys.isNotEmpty() && (keys.size > 1 || keys.first() != boss.name)) {
                    val total = keys.sumOf { merged[it] ?: 0 }
                    keys.forEach { merged.remove(it) }
                    if (total > 0) merged[boss.name] = total
                    changed = true
                }
            }
            if (changed) state.bestiary = merged
        }
        // Rétro-remplit la première rencontre des sauvegardes existantes : on
        // reprend le premier pool et son palier d'ouverture, faute d'historique.
        if (state.bestiary.isNotEmpty()) {
            val seen = state.firstSeen.toMutableMap()
            state.bestiary.forEach { (name, kills) ->
                if (kills <= 0 || seen.containsKey(name)) return@forEach
                val entry = BIOME_POOLS.entries.firstOrNull { (_, pool) ->
                    (pool.easy + pool.mid + pool.hard).any { it.name == name }
                } ?: return@forEach
                val pool = entry.value
                val tier = when {
                    pool.easy.any { it.name == name } -> "easy"
                    pool.mid.any { it.name == name } -> "mid"
                    else -> "hard"
                }
                val floor = BIOMES.firstOrNull { it.key == entry.key }?.fromFloor ?: 1
                val level = (floor + when (tier) {
                    "easy" -> -1
                    "mid" -> 0
                    else -> 1
                }).coerceAtLeast(1)
                seen[name] = FirstSeen(entry.key, floor, tier, level)
            }
            if (seen.size != state.firstSeen.size) state.firstSeen = seen
        }
        if (state.bossKills.isNotEmpty()) {
            val seen = state.bossFirstSeen.toMutableMap()
            state.bossKills.forEach { (name, kills) ->
                if (kills <= 0 || seen.containsKey(name)) return@forEach
                val special = specialBossFloor(name)
                val entry = BIOME_POOLS.entries.firstOrNull { (_, pool) ->
                    pool.bosses.any { it.name == name }
                }
                val floor = special
                    ?: entry?.let { (key, _) -> BIOMES.firstOrNull { it.key == key }?.fromFloor }
                    ?: return@forEach
                val biomeKey = entry?.key ?: biomeKeyFor(floor)
                seen[name] = FirstSeen(biomeKey, floor, "boss", floor + 2)
            }
            if (seen.size != state.bossFirstSeen.size) state.bossFirstSeen = seen
        }
        // Un combat sauvegardé avant l'ajout du tier reste lisible : on le
        // déduit de la distance, ou du mode farm.
        state.fight?.let { fight ->
            if (fight.farm) {
                fight.tier = "farm"
            } else if (fight.tier == "easy" && state.distance >= 50) {
                fight.tier = if (state.distance >= 80) "hard" else "mid"
            }
        }
        // v5 → v6 : les anciens noms partagés deviennent des variantes uniques.
        // v6 → v7 : les noms affichés deviennent des identifiants stables.
        // Les deux migrations ne s'exécutent qu'une fois ; le nettoyage des
        // biomes non découverts reste actif à chaque chargement.
        if (state.version < 6) migrateMobRenames(state)
        if (state.version < 7) migrateMobIds(state)
        if (state.version in 7..10) migrateGuardianVariants(state)
        cleanupUndiscoveredMobs(state)
        if (state.version < SAVE_VERSION) state.version = SAVE_VERSION
        // Collection permanente : recale les pièces déjà possédées (anciennes
        // sauvegardes, import, pièces acquises avant la v0.17.2).
        seedSetCollections(state)
        if (state.campInvested == 0) {
            val levels = state.upgrades.blade + state.upgrades.breath + state.upgrades.swift
            if (levels > 0) {
                state.campInvested = listOf("blade", "breath", "swift").sumOf { key ->
                    (0 until upgradeLevel(state, key)).sumOf { level ->
                        upgradeCost(key, level, state.floor)
                    }
                }
            }
        }
        normalizeFusedItems(state)
        normalizePercentCaps(state)
        normalizeEquipmentSlots(state)
        repairOrphanAnnex(state)
        return state
    }

    /**
     * Plafonne les affixes en pourcentage des objets existants (sauvegardes
     * d'avant 0.37.13, imports) par rareté et nettoie ceux qui sont
     * impossibles pour l'emplacement (crit sur torse/pieds, VIT sur arme/tête,
     * gants non-bouclier). Idempotent : les objets déjà conformes ne bougent pas.
     * Évite de conserver des critiques/VIT absurdes issus de l'ancien « max(1) »
     * sur les stats à zéro, de l'échelle plate et de la fusion exponentielle.
     */
    private fun normalizePercentCaps(state: GameState) {
        fun normalize(item: Item): Item {
            val critCap = critPctCapFor(item.rarity)
            val vitCap = Balance.Target.LEGACY_ITEM_VIT_PCT_CAP
            // Aucun modèle de butin ne donne ces affixes à ces emplacements :
            // les valeurs positives viennent de l'ancien « max(1) » sur les
            // stats à zéro, amplifié par la fusion.
            val allowCrit = when (item.slot) {
                "weapon", "head", "talisman" -> true
                "hands" -> isShield(item)
                else -> false
            }
            val allowVit = when (item.slot) {
                "body", "feet", "talisman" -> true
                "hands" -> isShield(item)
                else -> false
            }
            val crit = if (allowCrit) item.critPct.coerceAtMost(critCap) else 0
            val vit = if (allowVit) item.vitPct.coerceAtMost(vitCap) else 0
            val baseCrit = if (!allowCrit || item.baseCritPct <= 0) {
                0
            } else {
                item.baseCritPct.coerceAtMost(critCap)
            }
            val baseVit = if (!allowVit || item.baseVitPct <= 0) {
                0
            } else {
                item.baseVitPct.coerceAtMost(vitCap)
            }
            if (crit == item.critPct && vit == item.vitPct &&
                baseCrit == item.baseCritPct && baseVit == item.baseVitPct
            ) {
                return item
            }
            return item.copy(
                critPct = crit,
                vitPct = vit,
                baseCritPct = baseCrit,
                baseVitPct = baseVit
            )
        }
        state.inventory = state.inventory.map(::normalize)
        state.stash = state.stash.map(::normalize)
        state.equipment = state.equipment.map(::normalize)
    }

    /**
     * Un seul objet par emplacement. Un import ancien ou bricolé pouvait
     * contenir deux pièces sur le même slot ; on garde la première et on
     * déplace les autres vers l'inventaire, puis le coffre si nécessaire.
     */
    private fun normalizeEquipmentSlots(state: GameState) {
        val seen = mutableSetOf<String>()
        val kept = mutableListOf<Item>()
        val extras = mutableListOf<Item>()
        state.equipment.forEach { item ->
            if (seen.add(item.slot)) kept += item else extras += item
        }
        if (extras.isEmpty()) return
        state.equipment = kept
        extras.forEach { item ->
            val alreadyOwned = state.inventory.any { it.id == item.id } ||
                state.stash.any { it.id == item.id } ||
                kept.any { it.id == item.id }
            if (alreadyOwned) return@forEach
            if (state.inventory.size < INVENTORY_CAP) {
                state.inventory = state.inventory + item
            } else {
                state.stash = state.stash + item
            }
        }
    }

    /**
     * Normalise les anciens noms fusionnés empilés ("X fusionné fusionné")
     * vers un nom de base et un compteur de fusion. Idempotent : les objets
     * déjà propres ne sont pas recopiés.
     */
    private fun normalizeFusedItems(state: GameState) {
        fun normalize(item: Item): Item {
            val (legacyName, legacy) = splitFusedName(item.name)
            val level = maxOf(item.fusionLevel, legacy)
            val name = itemNameWithEffect(legacyName, item.effect)
            if (name == item.name && level == item.fusionLevel) return item
            return item.copy(name = name, fusionLevel = level)
        }
        state.inventory = state.inventory.map(::normalize)
        state.stash = state.stash.map(::normalize)
        state.equipment = state.equipment.map(::normalize)
        state.discoveredItems = state.discoveredItems
            .map { itemBaseName(it) }
            .distinct()
    }

    /**
     * Copie les compteurs des anciens noms partagés vers leurs variantes
     * uniques. Les kills de gardien sont retirés du compteur de monstre
     * (Option B), et seuls les biomes déjà découverts reçoivent une copie.
     * La première rencontre n'est conservée que sur la variante qui correspond
     * au biome et au tier d'origine.
     */
    private fun migrateMobRenames(state: GameState) {
        if (MOB_RENAMES.isEmpty()) return
        val oldBestiary = state.bestiary
        val oldFirstSeen = state.firstSeen
        val bestiary = oldBestiary.toMutableMap()
        val firstSeen = oldFirstSeen.toMutableMap()

        MOB_RENAMES.forEach { (oldName, targets) ->
            val rawKills = oldBestiary[oldName] ?: 0
            val bossKillsForName = state.bossKills[oldName] ?: 0
            val mobKills = (rawKills - bossKillsForName).coerceAtLeast(0)
            val oldSeen = oldFirstSeen[oldName]
            bestiary.remove(oldName)
            firstSeen.remove(oldName)
            targets.forEach targetLoop@ { targetName ->
                val location = mobLocation(targetName) ?: return@targetLoop
                if (state.floor < location.fromFloor) return@targetLoop
                if (mobKills > 0) {
                    bestiary[targetName] = max(bestiary[targetName] ?: 0, mobKills)
                }
                if (oldSeen != null &&
                    oldSeen.biomeKey == location.biomeKey &&
                    oldSeen.tier == location.tier
                ) {
                    firstSeen[targetName] = oldSeen
                }
            }
        }

        state.bestiary = bestiary
        state.firstSeen = firstSeen
    }

    /**
     * v6 → v7 : remplace les clés de bestiaire par les identifiants stables
     * des créatures (nom d'asset sans extension). Les clés inconnues sont
     * conservées telles quelles pour ne perdre aucune donnée ; le Codex les
     * ignore simplement.
     */
    private fun migrateMobIds(state: GameState) {
        val mobs = allMobTemplates()
        val bosses = allBossTemplates()
        val mobNames = LEGACY_MOB_IDS + mobs.associate { it.name to it.id }
        val bossNames = bosses.associate { it.name to it.id }

        fun convertCounts(
            source: Map<String, Int>,
            names: Map<String, String>
        ): Map<String, Int> {
            val out = mutableMapOf<String, Int>()
            source.forEach { (key, count) ->
                val id = names[key] ?: key
                out[id] = (out[id] ?: 0) + count
            }
            return out
        }

        fun convertSeen(
            source: Map<String, FirstSeen>,
            names: Map<String, String>
        ): Map<String, FirstSeen> {
            val out = mutableMapOf<String, FirstSeen>()
            source.forEach { (key, seen) ->
                val id = names[key] ?: key
                val current = out[id]
                if (current == null || seen.floor < current.floor) out[id] = seen
            }
            return out
        }

        state.bestiary = convertCounts(state.bestiary, mobNames)
        state.bossKills = convertCounts(state.bossKills, bossNames)
        state.firstSeen = convertSeen(state.firstSeen, mobNames)
        state.bossFirstSeen = convertSeen(state.bossFirstSeen, bossNames)
    }

    /**
     * v10 → v11 : les monstres qui partageaient leur créature avec un gardien
     * reçoivent une variante distincte. On déplace leurs compteurs et leur
     * première rencontre vers le nouvel identifiant.
     */
    private fun migrateGuardianVariants(state: GameState) {
        if (GUARDIAN_VARIANT_IDS.isEmpty()) return
        val bestiary = state.bestiary.toMutableMap()
        val firstSeen = state.firstSeen.toMutableMap()
        GUARDIAN_VARIANT_IDS.forEach { (oldId, newId) ->
            val kills = bestiary.remove(oldId) ?: 0
            if (kills > 0) {
                bestiary[newId] = max(bestiary[newId] ?: 0, kills)
            }
            val seen = firstSeen.remove(oldId) ?: return@forEach
            val current = firstSeen[newId]
            if (current == null || seen.floor < current.floor) firstSeen[newId] = seen
        }
        state.bestiary = bestiary
        state.firstSeen = firstSeen
        migrateGuardianBossIds(state)
    }

    private fun migrateGuardianBossIds(state: GameState) {
        if (GUARDIAN_BOSS_IDS.isEmpty()) return
        val bestiary = state.bestiary.toMutableMap()
        val bossKills = state.bossKills.toMutableMap()
        val bossSeen = state.bossFirstSeen.toMutableMap()
        GUARDIAN_BOSS_IDS.forEach { (oldId, newId) ->
            val kills = bossKills.remove(oldId) ?: 0
            if (kills > 0) bossKills[newId] = (bossKills[newId] ?: 0) + kills
            // bestiary comptait à la fois les monstres et les gardiens de cet
            // identifiant : on ne déplace que la part des gardiens.
            val total = bestiary[oldId] ?: 0
            val mobPart = (total - kills).coerceAtLeast(0)
            if (mobPart > 0) bestiary[oldId] = mobPart else bestiary.remove(oldId)
            if (kills > 0) bestiary[newId] = (bestiary[newId] ?: 0) + kills
            val seen = bossSeen.remove(oldId) ?: return@forEach
            val current = bossSeen[newId]
            if (current == null || seen.floor < current.floor) bossSeen[newId] = seen
        }
        state.bestiary = bestiary
        state.bossKills = bossKills
        state.bossFirstSeen = bossSeen
    }

    /**
     * Efface les compteurs et premières rencontres des créatures dont le biome
     * n'a pas encore été atteint. Idempotent : tourne à chaque chargement.
     * Les clés inconnues ne sont pas supprimées.
     */
    private fun cleanupUndiscoveredMobs(state: GameState) {
        val bestiary = state.bestiary.toMutableMap()
        val firstSeen = state.firstSeen.toMutableMap()
        val bossKills = state.bossKills.toMutableMap()
        val bossSeen = state.bossFirstSeen.toMutableMap()

        BIOME_POOLS.forEach { (key, pool) ->
            val fromFloor = BIOMES.firstOrNull { it.key == key }?.fromFloor ?: Int.MAX_VALUE
            val discovered = state.floor >= fromFloor
            if (!discovered) {
                (pool.easy + pool.mid + pool.hard).forEach { mob ->
                    bestiary.remove(mob.id)
                    firstSeen.remove(mob.id)
                }
                // Un gardien de biome ne peut pas être vaincu avant d'avoir
                // atteint ce biome : on efface les compteurs hérités de la
                // migration du bestiaire, qui ne connaissait pas le biome.
                pool.bosses.forEach { boss ->
                    bestiary.remove(boss.id)
                    bossKills.remove(boss.id)
                    bossSeen.remove(boss.id)
                }
            }
        }

        // Les gardiens de jalon ont un palier fixe, parfois avant leur biome
        // d'accueil (Mère des Abysses au 25, L'Âme Première au 500).
        SPECIAL_BOSSES.forEach { boss ->
            val floor = specialBossFloor(boss.name) ?: return@forEach
            if (state.floor < floor) {
                bestiary.remove(boss.id)
                bossKills.remove(boss.id)
                bossSeen.remove(boss.id)
            }
        }

        state.bestiary = bestiary
        state.firstSeen = firstSeen
        state.bossKills = bossKills
        state.bossFirstSeen = bossSeen
    }

    private fun weekKey(date: LocalDate): String =
        "${date.get(IsoFields.WEEK_BASED_YEAR)}-${date.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR)}"

    private fun advanceStreak(state: GameState, date: LocalDate) {
        val last = runCatching { LocalDate.parse(state.lastActiveDay) }.getOrNull()
        state.streak = when {
            last == null -> 1
            last == date -> state.streak.coerceAtLeast(1)
            last.plusDays(1) == date -> state.streak + 1
            else -> 1
        }
        state.lastActiveDay = date.toString()
    }

    private fun resetWeekIfNeeded(state: GameState, date: LocalDate) {
        val key = weekKey(date)
        if (state.weekKey != key) {
            state.bestWeeklySteps = maxOf(state.bestWeeklySteps, state.weeklySteps)
            state.weekKey = key
            state.weeklySteps = 0
        }
    }

    fun ensureDay(state: GameState, date: LocalDate = LocalDate.now()) {
        val d = date.toString()
        migrateChests(state)
        // Un retour en arrière (fuseau, horloge) ne doit pas rejouer le reset du
        // jour : sinon les compteurs quotidiens, les serments et le budget hors
        // ligne seraient recrédités une seconde fois.
        val previous = runCatching { LocalDate.parse(state.day) }.getOrNull()
        if (previous != null && date.isBefore(previous)) return
        resetWeekIfNeeded(state, date)
        if (state.day.isEmpty()) {
            state.day = d
            state.hp = statsOf(state).maxHp.toDouble()
            advanceStreak(state, date)
            OathEngine.ensure(state, date)
            return
        }
        if (state.day != d) {
            state.maxDailySteps = maxOf(state.maxDailySteps, state.stepsToday)
            state.day = d
            state.stepsToday = 0
            state.processedSteps = 0
            state.offlineStepsToday = 0
            state.ferveur = 0
            state.ferveurDecayMs = 0.0
            state.ferveurDecayAt = 0L
            state.genRations = 0
            state.genShards = 0
            state.lastAdded = 0
            state.bossesToday = 0
            state.smitesToday = 0
            state.farmBossesToday = 0
            state.chestsToday = 0
            state.killsToday = 0
            state.elitesToday = 0
            state.fusionsToday = 0
            state.upgradesToday = 0
            state.huntsToday = 0
            state.specialsToday = 0
            state.goldEarnedToday = 0
            state.goldSpentToday = 0
            state.restsToday = 0
            state.floorsGainedToday = 0
            state.creaturesDiscoveredToday = 0
            state.setPiecesFoundToday = 0
            val previousOathIds = state.oaths.selected.map { it.id }
            state.oaths = OathsState(previousIds = previousOathIds)
            OathEngine.ensure(state, date)
            state.special = null
            // Le reset peut tomber pendant une rencontre ouverte : sans ce
            // garde-fou, le mode restait "special" sans données et la marche
            // ne reprenait jamais.
            repairOrphanSpecial(state)
            advanceStreak(state, date)
            pruneLedger(state, date)
            state.journal = addJournal(state, "Nouveau jour — 00:00 · serments renouvelés", "neutral")
            if (state.streak > 1) {
                state.journal = addJournal(state, "Série de ${state.streak} jours de marche", "good")
            }
        } else {
            OathEngine.ensure(state, date)
        }
    }

    private fun pruneLedger(state: GameState, date: LocalDate) {
        val cutoff = date.minusDays(35).toString()
        if (state.stepLedger.keys.any { it < cutoff }) {
            state.stepLedger = state.stepLedger.filterKeys { it >= cutoff }
        }
    }

    /** Le camp est interdit pendant un combat de gardien. */
    fun canOpenCamp(state: GameState): Boolean = state.fight?.isBoss != true

    fun prepareCamp(state: GameState) {
        if (!canOpenCamp(state)) return
        if (state.mode == "chest") state.mode = "walk"
        if (state.mode == "farmWait") {
            state.mode = "walk"
            state.farmWaitMs = 0.0
        }
        state.farmKills = 0
        state.fight?.let { f ->
            f.enemyHp = f.enemyMaxHp
            f.heroTimerMs = 380.0
            f.enemyTimerMs = f.enemyIntervalMs.toDouble()
            f.elapsedMs = 0.0
            f.specialMs = 8000.0
            f.usedRation = false
            f.lastCrit = false
            state.hp = max(state.hp, statsOf(state).maxHp * 0.5)
            state.journal = addJournal(state, "Camp · combat réinitialisé", "neutral")
        }
    }

    fun goldGain(state: GameState, base: Int): Int =
        (base * (1.0 + Balance.GOLD_MILESTONE_BONUS * milestoneBonus(state.floor))).roundToInt()

    /** Or d'un monstre normal au palier courant, sans élite. */
    fun normalMobGold(floor: Int): Int {
        val reward = min(Balance.REWARD_MOB_CAP, sqrt(depthMultiplier(floor)))
        return ((6 + 3 * floor) * reward *
            (1.0 + Balance.GOLD_MILESTONE_BONUS * milestoneBonus(floor))).roundToInt()
    }

    /** Mise du coffre scellé : au moins 100 or, sinon la moitié de l'or d'un monstre normal. */
    internal fun sealedChestStake(floor: Int): Int =
        max(100, (0.5 * normalMobGold(floor)).roundToInt())

    /** Prix marchand indexé sur la puissance de l'objet et l'or des monstres. */
    fun itemMerchantPrice(item: Item, floor: Int): Int {
        val reference = 90.0 * 1.5 * lootFloorScale(floor)
        val powerPrice = (item.value * 1.5).roundToInt()
        val economyPrice = (0.5 * normalMobGold(floor) *
            (item.value / reference.coerceAtLeast(1.0))).roundToInt()
        return max(powerPrice, economyPrice)
    }

    /** Valeur de vente : au moins la valeur de puissance, sinon 40 % du prix marchand. */
    fun itemSaleValue(item: Item, floor: Int): Int =
        max(item.value, (0.4 * itemMerchantPrice(item, floor)).roundToInt())

    fun addLegend(state: GameState, text: String, type: String = "good") {
        state.legend = (listOf(JournalEntry(text, nowTime(), type)) + state.legend).take(120)
    }

    private fun recordKill(state: GameState, id: String) {
        state.kills++
        state.killsToday++
        state.bestiary = state.bestiary + (id to ((state.bestiary[id] ?: 0) + 1))
    }

    private fun reportStats(s: Stats): ReportStats = ReportStats(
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
    )

    private fun dayKeyFor(state: GameState): String = state.day.ifBlank { "inconnu" }

    private fun dayTelemetryFor(state: GameState): DayTelemetry {
        val dayKey = dayKeyFor(state)
        val existing = state.telemetry.days[dayKey]
        if (existing != null) {
            if (!existing.consumablesTracked) {
                existing.consumablesTracked = true
                storeDayTelemetry(state, existing)
            }
            return existing
        }
        return DayTelemetry(
            day = dayKey,
            consumablesTracked = true,
            levelStart = state.level,
            levelEnd = state.level
        )
    }

    private fun storeDayTelemetry(state: GameState, dayStat: DayTelemetry) {
        state.telemetry.days =
            (state.telemetry.days + (dayStat.day to dayStat))
                .entries
                .sortedBy { it.key }
                .takeLast(TELEMETRY_DAYS)
                .associate { it.toPair() }
    }

    private fun recordConsumableGained(state: GameState, id: String, quantity: Int) {
        if (quantity <= 0) return
        val dayStat = dayTelemetryFor(state)
        dayStat.consumablesAcquired =
            dayStat.consumablesAcquired + (id to ((dayStat.consumablesAcquired[id] ?: 0) + quantity))
        storeDayTelemetry(state, dayStat)
    }

    private fun recordConsumableUsed(state: GameState, id: String, inCombat: Boolean) {
        val dayStat = dayTelemetryFor(state)
        if (inCombat) {
            dayStat.consumablesUsedCombat = dayStat.consumablesUsedCombat +
                (id to ((dayStat.consumablesUsedCombat[id] ?: 0) + 1))
        } else {
            dayStat.consumablesUsedOther = dayStat.consumablesUsedOther +
                (id to ((dayStat.consumablesUsedOther[id] ?: 0) + 1))
        }
        storeDayTelemetry(state, dayStat)
    }

    private fun recordSpellCastDay(state: GameState, kind: String) {
        val dayStat = dayTelemetryFor(state)
        dayStat.spellsCast =
            dayStat.spellsCast + (kind to ((dayStat.spellsCast[kind] ?: 0) + 1))
        storeDayTelemetry(state, dayStat)
    }

    private fun consecutiveBossLossesBefore(state: GameState, floor: Int): Int {
        var count = 0
        for (sample in state.telemetry.recentFights.asReversed()) {
            if (sample.floor != floor || sample.kind != "boss") continue
            if (sample.win) break
            count++
        }
        return count
    }

    private fun recordCombat(state: GameState, f: FightData, win: Boolean) {
        if (f.hunt) return
        if (f.elapsedMs <= 0.0) return
        val duration = f.elapsedMs.toLong().coerceAtLeast(1L)
        val s = if (f.heroAtStart.atk > 0) f.heroAtStart else reportStats(statsOf(state))
        val kind = when {
            f.isBoss -> "boss"
            f.farm -> "farm"
            else -> "normal"
        }
        val telemetryRamp = pressureRampFor(state.floor)
        val telemetryPressureAtk1 = 1.0 +
            (Balance.Target.BOSS_PRESSURE_ATK_MULT - 1.0) * telemetryRamp
        val pressureAtk = when {
            f.pressureStage2 -> telemetryPressureAtk1 *
                (1.0 + (Balance.Target.BOSS_PRESSURE_STAGE2_ATK_MULT - 1.0) * telemetryRamp)
            f.pressureTriggered -> telemetryPressureAtk1
            else -> 1.0
        }
        val uses = if (f.consumableUses.isNotEmpty()) {
            f.consumableUses
        } else {
            f.potionsUsed.groupingBy { it }.eachCount()
        }
        val consumableTotal = uses.values.sum()
        val healCount = uses.filterKeys { isHealingConsumable(it) }.values.sum()
        val buffCount = consumableTotal - healCount
        val sample = FightSample(
            at = System.currentTimeMillis(),
            floor = state.floor,
            biome = biomeKeyFor(state.floor),
            level = state.level,
            kind = kind,
            enemyId = f.enemyId,
            enemyLevel = f.enemyLevel,
            elite = f.elite,
            tier = f.tier,
            win = win,
            durationMs = duration,
            hpStart = f.startHp.roundToInt(),
            hpEnd = state.hp.roundToInt(),
            damageTaken = f.damageTaken.roundToInt(),
            healLifesteal = f.healLifesteal.roundToInt(),
            healRegen = f.healRegen.roundToInt(),
            healRation = f.healRation.roundToInt(),
            healPotion = f.healPotion.roundToInt(),
            rations = if (f.usedRation) 1 else 0,
            potions = f.potionsUsed,
            consumableUses = uses,
            consumableTotal = consumableTotal,
            consumableHealCount = healCount,
            consumableBuffCount = buffCount,
            spellsUsed = f.spellsUsed,
            consecutiveLossesOnFloor = if (f.isBoss) consecutiveBossLossesBefore(state, state.floor) else 0,
            buffs = f.buffsAtStart,
            ferveur = f.startFerveur,
            tenacityStacks = f.tenacityStacks,
            bossPity = f.bossPity,
            atk = s.atk,
            maxHp = s.maxHp,
            vit = s.vit,
            crit = s.crit,
            critDamage = s.critDamage,
            regen = s.regen,
            lifesteal = s.lifesteal,
            damageReduction = s.damageReduction,
            bossDamage = s.bossDamage,
            enemyHp = f.enemyMaxHp,
            // Conserve l'ATQ d'avant la pression pour comparer les paliers.
            enemyAtk = f.enemyAtk / pressureAtk,
            bossDpsRatio = f.bossDpsRatio,
            bossHpPower = f.bossHpPower,
            bossAtkPower = f.bossAtkPower,
            bossBaseHp = f.bossBaseHp,
            bossEstimatedTtk = f.bossEstimatedTtk,
            enemyIntervalMs = f.enemyIntervalMs,
            modifier = f.modifier,
            ability = f.ability,
            finalPhase = f.finalPhase,
            heroHits = f.heroHits,
            enemyHits = f.enemyHits,
            pressureAtMs = f.pressureAtMs.toLong(),
            pressureStage2AtMs = f.pressureStage2AtMs.toLong(),
            healCut = f.healCut,
            burstAtMs = f.burstAtMs.toLong(),
            burstDamage = f.burstDamage.roundToInt(),
            xpGained = if (win) f.xp else if (f.xp > 0) {
                max(1, (f.xp * Balance.Target.DEFEAT_XP_RATIO).roundToInt())
            } else {
                0
            },
            goldGained = if (win) f.gold else 0
        )

        state.telemetry.combatMs += duration
        state.telemetry.combatCount++
        state.telemetry.recentFights =
            (state.telemetry.recentFights + sample).takeLast(TELEMETRY_FIGHTS)

        val floorStat = state.telemetry.floorStats[sample.floor] ?: FloorTelemetry()
        floorStat.attempts++
        if (win) floorStat.wins++ else floorStat.losses++
        if (f.isBoss) {
            floorStat.bossAttempts++
            if (win) floorStat.bossWins++
        }
        if (f.farm) {
            floorStat.farmAttempts++
            if (win) floorStat.farmWins++
        }
        if (f.elite) {
            floorStat.eliteAttempts++
            if (win) floorStat.eliteWins++
        }
        floorStat.totalMs += duration
        floorStat.totalDamageTaken += f.damageTaken.roundToLong()
        floorStat.rations += if (f.usedRation) 1 else 0
        floorStat.potions += consumableTotal
        state.telemetry.floorStats =
            (state.telemetry.floorStats + (sample.floor to floorStat))
                .entries
                .sortedBy { it.key }
                .takeLast(TELEMETRY_FLOORS)
                .associate { it.toPair() }

        val dayStat = dayTelemetryFor(state)
        dayStat.fights++
        if (win) dayStat.wins++ else dayStat.losses++
        if (f.isBoss) {
            dayStat.bossFights++
            if (win) dayStat.bossWins++
        }
        dayStat.totalMs += duration
        dayStat.damageTaken += f.damageTaken.roundToLong()
        dayStat.rations += if (f.usedRation) 1 else 0
        dayStat.potions += consumableTotal
        dayStat.levelEnd = state.level
        storeDayTelemetry(state, dayStat)
    }

    private fun recordLevel(state: GameState, s: Stats) {
        val event = LevelTelemetry(
            at = System.currentTimeMillis(),
            level = state.level,
            floor = state.floor,
            xp = state.xp,
            atk = s.atk,
            maxHp = s.maxHp,
            vit = s.vit,
            crit = s.crit,
            power = s.power,
            gearLevels = state.equipment.map { it.level }
        )
        state.telemetry.levelHistory =
            (state.telemetry.levelHistory + event).takeLast(TELEMETRY_LEVELS)

        val dayKey = state.day.ifBlank { "inconnu" }
        val dayStat = state.telemetry.days[dayKey] ?: return
        dayStat.levelEnd = state.level
        state.telemetry.days =
            (state.telemetry.days + (dayKey to dayStat))
                .entries
                .sortedBy { it.key }
                .takeLast(TELEMETRY_DAYS)
                .associate { it.toPair() }
    }

    fun simulateOffline(
        state: GameState,
        maxIterations: Int = 900,
        dtMs: Double = 500.0,
        policy: OfflinePolicy = OfflinePolicy.Default
    ): OfflineSim {
        // Un combat de gardien final ne se simule jamais hors ligne : le sync
        // de fond ne doit pas interrompre un combat en cours.
        if (isFinalBossFightActive(state)) {
            return OfflineSim(combats = 0, gold = 0, floors = 0, kills = 0)
        }
        // La synchro de fond partage le budget hors ligne de la reprise.
        val cap = min(maxIterations * dtMs.toLong(), OFFLINE_SIM_MAX_MS)
        val sim = simulateAbsence(state, elapsedMs = cap, capMs = cap, dtMs = dtMs, policy = policy)
        return OfflineSim(
            combats = sim.combats,
            gold = sim.gold,
            floors = sim.floors,
            kills = sim.kills,
            bosses = sim.bosses,
            defeats = sim.defeats,
            stoppedOnBoss = sim.stoppedOnBoss,
            levels = sim.levels,
            chests = sim.chests,
            stoppedOnSpecial = sim.stoppedOnSpecial,
            stoppedOnChest = sim.stoppedOnChest,
            lootItems = sim.lootItems,
            consumables = sim.consumables,
            rations = sim.rations,
            shards = sim.shards,
            defeated = sim.defeated
        )
    }

    private fun isFinalBossFightActive(state: GameState): Boolean =
        state.floor == Balance.Target.ENDGAME_FINAL_FLOOR &&
            (state.mode == "fight" || state.mode == "boss") &&
            state.fight?.isBoss == true

    private fun bossFightForGate(f: FightData): FightData = f.copy(
        enemyHp = f.enemyMaxHp,
        heroTimerMs = 380.0,
        enemyTimerMs = 900.0,
        elapsedMs = 0.0,
        specialMs = Balance.BOSS_ABILITY_FIRST_MS,
        usedRation = false,
        lastCrit = false,
        abilityFlashMs = 0.0,
        shieldMs = 0.0,
        phase2 = false,
        pressureTriggered = false,
        pressureAtMs = 0.0,
        healCut = 0.0,
        pressureStage2 = false,
        pressureStage2AtMs = 0.0,
        burstPending = false,
        burstDelayMs = 0.0,
        burstPct = 0.0,
        burstAtMs = 0.0,
        burstDamage = 0.0,
        healLockMs = 0.0,
        healCooldownUntil = 0L,
        elixirCooldownUntil = 0L,
        finalPhase = 0,
        freezeMs = 0.0,
        iceUsed = false,
        fireUsed = false,
        smiteUsed = false,
        spellEffect = "",
        spellEffectMs = 0.0,
        smiteMs = 0.0,
        smiteWin = false,
        startHp = 0.0,
        startFerveur = 0,
        tenacityStacks = 0,
        bossPity = 0.0,
        damageTaken = 0.0,
        healLifesteal = 0.0,
        lifestealBudget = 0.0,
        healRegen = 0.0,
        healRation = 0.0,
        healPotion = 0.0,
        heroHits = 0,
        enemyHits = 0,
        potionsUsed = emptyList(),
        consumableUses = emptyMap(),
        spellsUsed = emptyList(),
        buffsAtStart = emptyList(),
        heroAtStart = ReportStats()
    )

    /**
     * Quitte un combat de gardien final sans le résoudre : le joueur retrouve
     * le portail avec le même gardien remis à PV pleins, sans récompense ni
     * défaite hors ligne.
     */
    private fun restoreFinalBossGate(state: GameState) {
        if (!isFinalBossFightActive(state)) return
        val fight = state.fight ?: return
        state.pendingBoss = bossFightForGate(fight)
        state.fight = null
        state.mode = "gate"
        state.gateSeq = nextEventSeq(state)
        state.lastFightWon = null
    }

    private fun settleActiveFight(state: GameState, dtMs: Double): Int {
        if (state.mode != "fight" && state.mode != "boss") return 0
        if (state.fight == null) return 0
        var extraIterations = 0
        val extraMax = (FIGHT_RESOLVE_MAX_MS / dtMs.toLong()).toInt().coerceAtLeast(1)
        while (state.fight != null && extraIterations < extraMax) {
            tick(state, dtMs)
            extraIterations++
        }
        // Combat anormalement long : on le clôt proprement en défaite plutôt
        // que de laisser un état intermédiaire à l'écran.
        state.fight?.let { defeat(state, it) }
        return extraIterations
    }

    /** Nombre de pas encore autorisés à être consommés hors ligne aujourd'hui. */
    fun offlineBudget(state: GameState, policy: OfflinePolicy = OfflinePolicy.Default): Int =
        policy.budgetFor(state.stepsToday)
            .minus(state.offlineStepsToday)
            .coerceAtLeast(0)

    /**
     * Progression hors ligne : simule le jeu avec un budget de pas (30 % des pas
     * du jour) et une durée maximale, en s'arrêtant sur un événement pour que le
     * joueur retrouve toujours quelque chose à regarder.
     */
    fun simulateAbsence(
        state: GameState,
        elapsedMs: Long,
        capMs: Long = OFFLINE_SIM_MAX_MS,
        dtMs: Double = 500.0,
        policy: OfflinePolicy = OfflinePolicy.Default
    ): AbsenceSim {
        // Une Chasse ne se simule jamais hors ligne : on rend le sentier avant
        // de calculer le budget de pas, en conservant les blessures déjà subies.
        cancelHuntOnPause(state)
        val startBank = state.stepBank.toInt()
        val startGold = state.gold
        val startFloor = state.floor
        val startKills = state.kills
        val startBosses = state.bosses
        val startLevel = state.level
        val startChests = state.chestsOpened
        val startRetreats = state.retreats
        val startChest = state.chest
        val namesBefore = (state.inventory + state.stash).map { it.name }.toSet()
        val consumablesBefore = state.consumables.values.sum()
        val rationsBefore = state.rations
        val shardsBefore = state.shards
        val wasGate = state.mode == "gate"

        fun result(
            simulatedMs: Long,
            stepsConsumed: Int,
            stoppedOnSpecial: Boolean,
            skippedCamp: Boolean,
            stoppedOnBoss: Boolean,
            stoppedOnChest: Boolean
        ): AbsenceSim {
            val loot = (state.inventory + state.stash)
                .map { it.name }
                .filterNot { it in namesBefore }
                .distinct()
                .take(12)
            return AbsenceSim(
                elapsedMs = elapsedMs,
                simulatedMs = simulatedMs,
                stepsConsumed = stepsConsumed,
                remainingBank = state.stepBank.toInt(),
                combats = (state.kills - startKills) + (state.bosses - startBosses),
                bosses = state.bosses - startBosses,
                gold = max(0, state.gold - startGold),
                floors = max(0, state.floor - startFloor),
                kills = state.kills - startKills,
                levels = (state.level - startLevel).coerceAtLeast(0),
                chests = (state.chestsOpened - startChests).coerceAtLeast(0),
                stoppedOnSpecial = stoppedOnSpecial,
                skippedCamp = skippedCamp,
                defeated = state.retreats > startRetreats,
                stoppedOnBoss = stoppedOnBoss,
                stoppedOnChest = stoppedOnChest || (startChest == null && state.chest != null),
                lootItems = loot,
                consumables = (state.consumables.values.sum() - consumablesBefore).coerceAtLeast(0),
                rations = (state.rations - rationsBefore).coerceAtLeast(0),
                shards = (state.shards - shardsBefore).coerceAtLeast(0),
                defeats = (state.retreats - startRetreats).coerceAtLeast(0)
            )
        }

        fun finish(
            iterations: Int,
            extraIterations: Int,
            stoppedOnSpecial: Boolean,
            skippedCamp: Boolean,
            stoppedOnBoss: Boolean,
            stoppedOnChest: Boolean
        ): AbsenceSim {
            val consumed = (startBank - state.stepBank).toInt().coerceAtLeast(0)
            state.offlineStepsToday += consumed
            state.recentHits = emptyList()
            return result(
                simulatedMs = ((iterations + extraIterations) * dtMs).toLong(),
                stepsConsumed = consumed,
                stoppedOnSpecial = stoppedOnSpecial,
                skippedCamp = skippedCamp,
                stoppedOnBoss = stoppedOnBoss,
                stoppedOnChest = stoppedOnChest
            )
        }

        if (elapsedMs <= 0L) {
            state.recentHits = emptyList()
            return result(
                simulatedMs = 0L,
                stepsConsumed = 0,
                stoppedOnSpecial = state.mode == "special",
                skippedCamp = state.mode == "camp",
                stoppedOnBoss = wasGate,
                stoppedOnChest = false
            )
        }

        // Le gardien final ne se résout jamais hors ligne : on rend le portail
        // avec le même gardien, sans tick ni récompense.
        if (isFinalBossFightActive(state)) {
            restoreFinalBossGate(state)
            state.recentHits = emptyList()
            return result(
                simulatedMs = 0L,
                stepsConsumed = 0,
                stoppedOnSpecial = false,
                skippedCamp = false,
                stoppedOnBoss = true,
                stoppedOnChest = false
            )
        }

        if (state.mode == "camp" || state.mode == "special") {
            state.recentHits = emptyList()
            return result(
                simulatedMs = 0L,
                stepsConsumed = 0,
                stoppedOnSpecial = state.mode == "special",
                skippedCamp = state.mode == "camp",
                stoppedOnBoss = wasGate,
                stoppedOnChest = false
            )
        }

        val budget = min(offlineBudget(state, policy), startBank)
        if (startBank <= 0 || budget <= 0) {
            var extraIterations = 0
            if ((state.mode == "fight" || state.mode == "boss") && state.fight != null) {
                extraIterations = settleActiveFight(state, dtMs)
            }
            if (state.fight == null && (state.mode == "fight" || state.mode == "boss")) {
                state.mode = "walk"
            }
            return finish(
                iterations = 0,
                extraIterations = extraIterations,
                stoppedOnSpecial = false,
                skippedCamp = false,
                stoppedOnBoss = wasGate,
                stoppedOnChest = false
            )
        }

        val maxIterations = (capMs / dtMs.toLong()).toInt().coerceAtLeast(1)
        var iterations = 0
        var stoppedOnSpecial = false
        var stoppedOnBoss = false
        var stoppedOnChest = false
        var stoppedOnCamp = false
        while (iterations < maxIterations && state.stepBank > 0.0) {
            // La simulation ne doit jamais franchir un portail ni engager un
            // gardien : on s'arrête dès que le portail est atteint, même s'il
            // reste du budget.
            if (state.mode == "gate") {
                stoppedOnBoss = true
                break
            }
            val consumed = (startBank - state.stepBank).toInt().coerceAtLeast(0)
            if (consumed >= budget) break
            tick(state, dtMs)
            iterations++
            if (state.mode == "special") {
                stoppedOnSpecial = true
                break
            }
            if (state.mode == "camp") {
                stoppedOnCamp = true
                break
            }
            if (startChest == null && state.chest != null) {
                stoppedOnChest = true
                break
            }
            if (state.fight == null && state.distance >= GATE_METERS) {
                stoppedOnBoss = true
                break
            }
        }
        // La simulation peut s'arrêter sur le plafond de durée au milieu d'un
        // combat. On termine alors ce combat sans consommer de pas : sinon
        // l'interface rouvrirait un combat déjà entamé hors écran (monstre
        // affiché sans attaque, puis repli immédiat).
        val extraIterations = settleActiveFight(state, dtMs)
        if (state.fight == null && (state.mode == "fight" || state.mode == "boss")) {
            state.mode = "walk"
        }
        return finish(
            iterations = iterations,
            extraIterations = extraIterations,
            stoppedOnSpecial = stoppedOnSpecial,
            skippedCamp = stoppedOnCamp,
            stoppedOnBoss = stoppedOnBoss,
            stoppedOnChest = stoppedOnChest
        )
    }

    fun mergeOfflineReports(a: OfflineReport?, b: OfflineReport?): OfflineReport? {
        if (a == null) return b
        if (b == null) return a
        return a.copy(
            days = a.days + b.days,
            steps = a.steps + b.steps,
            distanceMeters = a.distanceMeters + b.distanceMeters,
            combats = a.combats + b.combats,
            gold = a.gold + b.gold,
            floors = a.floors + b.floors,
            kills = a.kills + b.kills,
            minutes = a.minutes + b.minutes,
            stepsConsumed = a.stepsConsumed + b.stepsConsumed,
            remainingSteps = b.remainingSteps,
            bosses = a.bosses + b.bosses,
            levels = a.levels + b.levels,
            chests = a.chests + b.chests,
            lootItems = (a.lootItems + b.lootItems).distinct(),
            consumables = a.consumables + b.consumables,
            rations = a.rations + b.rations,
            shards = a.shards + b.shards,
            reason = when {
                a.reason.isBlank() -> b.reason
                b.reason.isBlank() || a.reason == b.reason -> a.reason
                else -> "mixed"
            },
            special = a.special || b.special,
            stoppedOnBoss = a.stoppedOnBoss || b.stoppedOnBoss,
            defeated = a.defeated || b.defeated || (a.defeats + b.defeats) > 0,
            defeats = a.defeats + b.defeats,
            createdAt = minOf(a.createdAt, b.createdAt),
            acknowledgedAt = 0L
        )
    }

    private fun migrateChests(state: GameState) {
        val now = System.currentTimeMillis()
        state.chest = state.chest?.let {
            if (it.expiresAt <= 0L) it.copy(expiresAt = now + CHEST_LIFETIME_MS) else it
        }
        if (state.chestQueue.any { it.expiresAt <= 0L }) {
            state.chestQueue = state.chestQueue.map {
                if (it.expiresAt <= 0L) it.copy(expiresAt = now + CHEST_LIFETIME_MS) else it
            }
        }
    }

    fun tick(state: GameState, dtMs: Double) {
        ensureDay(state)
        ensureGameClock(state)
        state.gameClockMs += dtMs.roundToLong()
        normalizeProgress(state)
        expireChests(state)
        val now = state.gameClockMs
        if (state.buffs.any { it.expiresAt <= now }) {
            state.buffs = state.buffs.filter { it.expiresAt > now }
        }
        tickFerveur(state, dtMs)
        val s = statsOf(state)
        state.hp = state.hp.coerceIn(0.0, s.maxHp.toDouble())

        val fighting = state.mode == "fight" || state.mode == "boss" || state.mode == "hunt"
        // Le portail ne consomme aucun pas : sans ce garde-fou, attendre devant
        // le gardien soignait gratuitement le héros jusqu'à ses PV maximum.
        val regenBlocked = state.mode == "gate"
        val bonusRegen = (s.regen - 0.6).coerceAtLeast(0.0)
        val healCut = if (fighting) state.fight?.healCut ?: 0.0 else 0.0
        val healLocked = fighting && (state.fight?.healLockMs ?: 0.0) > 0.0
        val regen = if (regenBlocked) 0.0 else {
            (s.maxHp * 0.006 * (1.0 + 0.008 * state.ferveur) + bonusRegen) / 1000.0 *
                (if (fighting) 1.0 / 3.0 else 1.0) *
                (if (healLocked) 0.0 else (1.0 - healCut))
        }
        val potionRegenPct = state.buffs
            .filter { it.type == "regen_pct" && it.expiresAt > now }
            .sumOf { it.magnitude }
        val potionRegen = if (regenBlocked || potionRegenPct <= 0.0) 0.0 else {
            s.maxHp * potionRegenPct *
                (1.0 - min(Balance.Target.POTION_HEAL_CUT_CAP, healCut)) / 1000.0
        }
        val hpBeforeRegen = state.hp
        state.hp = min(s.maxHp.toDouble(), state.hp + (regen + potionRegen) * dtMs)
        if (fighting) {
            state.fight?.let { it.healRegen += (state.hp - hpBeforeRegen).coerceAtLeast(0.0) }
        }

        when (state.mode) {
            "walk" -> tickWalk(state, dtMs)
            "fight", "boss", "hunt" -> tickFight(state, dtMs)
            "chest" -> tickChest(state, dtMs)
            "farmWait" -> {
                state.farmWaitMs -= dtMs
                if (state.farmWaitMs <= 0) startFarmFight(state)
            }
            "camp", "special" -> Unit
            "gate" -> Unit
            else -> state.mode = "walk"
        }
        state.hp = state.hp.coerceIn(0.0, statsOf(state).maxHp.toDouble())
        // Les compteurs journaliers évoluent hors des pas (forge, camp, Chasse,
        // rencontres) : on réévalue les trois serments à chaque tick.
        checkOaths(state)
    }

    private fun tickFerveur(state: GameState, dtMs: Double) {
        // La ferveur suit le temps réel (pause, overlays et absence compris),
        // indépendamment de l'horloge de jeu des buffs et cooldowns.
        val now = System.currentTimeMillis()
        if (state.ferveur <= 0) {
            state.ferveurDecayMs = 0.0
            state.ferveurDecayAt = now
            return
        }
        if (state.lastStepAt <= 0L) {
            state.lastStepAt = now
            state.ferveurDecayAt = now
            return
        }
        val graceEnd = state.lastStepAt + FERVEUR_GRACE_MS
        val from = max(graceEnd, if (state.ferveurDecayAt > 0L) state.ferveurDecayAt else graceEnd)
        val elapsed = now - from
        if (elapsed <= 0L) {
            state.ferveurDecayAt = now
            state.ferveurDecayMs = 0.0
            return
        }
        val total = state.ferveurDecayMs + elapsed.toDouble()
        val points = (total / FERVEUR_DECAY_STEP_MS).toInt()
        if (points > 0) {
            state.ferveur = max(0, state.ferveur - points)
            state.ferveurDecayMs = total - points * FERVEUR_DECAY_STEP_MS
        } else {
            state.ferveurDecayMs = total
        }
        state.ferveurDecayAt = now
    }

    /**
     * Répare un état de marche incohérent (sauvegarde ancienne, état de debug) :
     * une distance ou un prochain combat au-delà du palier bloquait le gardien.
     */
    private fun normalizeProgress(state: GameState) {
        // Sauvegarde héritée : le reset de minuit a pu vider `special` sans
        // quitter le mode. On répare l'invariant avant toute marche.
        repairOrphanSpecial(state)
        repairOrphanAnnex(state)
        if (state.mode != "walk") return
        val gate = GATE_METERS.toInt()
        if (state.nextFight <= 0 || state.nextFight > gate) {
            state.nextFight = min(
                gate,
                max(10, ((state.distance / 10.0).toInt() + 1) * 10)
            )
        }
        if (state.distance > GATE_METERS) {
            state.distance = GATE_METERS
        }
    }

    /**
     * Répare un mode "special" sans rencontre (reset de minuit ou sauvegarde
     * héritée). Le point d'étape déjà consommé est sauté, comme après une
     * rencontre résolue, pour que la marche reprenne immédiatement.
     */
    /**
     * Répare une annexe restée marquée active sans combat ni Chasse en cours
     * (ancien `cancelHuntOnPause` ou sauvegarde interrompue).
     */
    private fun repairOrphanAnnex(state: GameState) {
        if (state.annexActive == null) return
        if (state.hunt != null || state.mode == "hunt") return
        if (state.mode != "walk") return
        cancelAnnex(state)
        state.huntResult = null
        state.lastFightWon = false
        state.journal = addJournal(state, "Annexe interrompue — les blessures restent", "neutral")
    }

    private fun repairOrphanSpecial(state: GameState) {
        if (state.mode != "special" || state.special != null) return
        state.mode = "walk"
        if (state.distance >= state.nextFight - 0.001) {
            state.nextFight += ENCOUNTER_METERS
        }
    }

    private fun tickWalk(state: GameState, dtMs: Double) {
        if (state.stepBank <= 0.0) return
        val rate = if (state.stepBank > WALK_SLOW_THRESHOLD) WALK_STEPS_PER_SECOND else WALK_STEPS_PER_SECOND_SLOW
        val used = min(state.stepBank, rate * dtMs / 1000.0)
        state.stepBank -= used
        state.distance += used / STEPS_PER_METER
        if (state.nextFight >= GATE_METERS && state.distance >= GATE_METERS) {
            state.distance = GATE_METERS
            prepareGate(state)
            return
        }
        if (state.distance >= state.nextFight) {
            state.distance = state.nextFight.toDouble()
            if (!maybeStartSpecial(state)) {
                startFight(state)
            }
        }
    }

    private fun maybeStartSpecial(state: GameState): Boolean {
        if (state.special != null) return false
        val forced = state.oaths.specialGuaranteed
        if (!forced && rnd.nextDouble() >= 0.08) return false
        if (forced) state.oaths.specialGuaranteed = false
        val type = listOf("autel", "source", "marchand", "statue", "risque").random(rnd)
        state.special = when (type) {
            "autel" -> {
                val xp = altarXp(state.floor, state.level)
                val pct = specialXpLevelPercent(xp, state.level)
                SpecialData(
                    type = type,
                    title = "AUTEL DE BRAISE",
                    text = "Une flamme ancienne réclame deux éclats d'âme.",
                    acceptLabel = "OFFRIR 2 ÉCLATS",
                    shardCost = 2,
                    rewardText = "+$xp XP (≈$pct % du niveau)"
                )
            }
            "source" -> SpecialData(
                type = type,
                title = "SOURCE CLAIRE",
                text = "Une eau tiède miroite entre les dalles.",
                acceptLabel = "BOIRE · 1 RATION",
                rationCost = 1,
                rewardText = "PV complets"
            )
            "marchand" -> {
                val offer = lootItem(
            state,
            max(1, state.floor),
            if (rnd.nextDouble() < 0.3) "epic" else "rare"
        )
                SpecialData(
                    type = type,
                    title = "MARCHAND ERRANT",
                    text = "« Une pièce pour une relique, voyageur. »",
                    acceptLabel = "ACHETER",
                    goldCost = itemMerchantPrice(offer, state.floor),
                    offer = offer,
                    rewardText = offer.name
                )
            }
            "risque" -> {
                val stake = sealedChestStake(state.floor)
                SpecialData(
                    type = type,
                    title = "COFFRE SCELLÉ",
                    text = "Une serrure sans clé. Le métal vibre faiblement.",
                    acceptLabel = "PARIER $stake OR",
                    goldCost = stake,
                    rewardText = "${stake * 3} or ou rien"
                )
            }
            else -> {
                val xp = statueXp(state.floor, state.level)
                val pct = specialXpLevelPercent(xp, state.level)
                SpecialData(
                    type = type,
                    title = "STATUE DU SERMENT",
                    text = "La pierre garde la chaleur des serments tenus.",
                    acceptLabel = "PRIER · ${flatReward(100, state.floor)} OR",
                    goldCost = flatReward(100, state.floor),
                    rewardText = "+15 ferveur, +1 éclat, +$xp XP (≈$pct % du niveau)"
                )
            }
        }
        state.special = state.special?.copy(seq = nextEventSeq(state))
        state.mode = "special"
        state.journal = addJournal(state, "Rencontre : ${state.special?.title ?: ""}", "neutral")
        return true
    }

    fun resolveSpecial(state: GameState, accept: Boolean): SpecialOutcome {
        val special = state.special ?: return SpecialOutcome("Aucune rencontre.", false)
        state.specialsResolved++
        state.specialsToday++
        state.specialTypesSeen = state.specialTypesSeen + special.type
        var outcome: SpecialOutcome? = null
        if (accept) {
            when (special.type) {
                "autel" -> outcome = if (state.shards >= special.shardCost) {
                    state.shards -= special.shardCost
                    val xp = altarXp(state.floor, state.level)
                    val pct = specialXpLevelPercent(xp, state.level)
                    gainXp(state, xp)
                    SpecialOutcome("Offrande acceptée · +$xp XP (≈$pct % du niveau)", true)
                } else {
                    SpecialOutcome("2 éclats requis.", false)
                }
                "source" -> outcome = if (state.rations >= special.rationCost) {
                    state.rations -= special.rationCost
                    state.hp = statsOf(state).maxHp.toDouble()
                    SpecialOutcome("PV entièrement restaurés.", true)
                } else {
                    SpecialOutcome("1 ration requise.", false)
                }
                "marchand" -> {
                    val offer = special.offer
                    outcome = if (offer != null && state.gold >= special.goldCost) {
                        state.gold -= special.goldCost
                        state.goldSpentToday += special.goldCost
                        addLoot(state, offer)
                        SpecialOutcome("${offer.name} acheté.", true)
                    } else {
                        SpecialOutcome("Or insuffisant.", false)
                    }
                }
                "statue" -> outcome = if (state.gold >= special.goldCost) {
                    state.gold -= special.goldCost
                    state.goldSpentToday += special.goldCost
                    state.ferveur = min(100, state.ferveur + 15)
                    state.lastStepAt = System.currentTimeMillis()
                    state.ferveurDecayAt = state.lastStepAt
                    state.shards = min(MAX_SHARDS, state.shards + 1)
                    val xp = statueXp(state.floor, state.level)
                    val pct = specialXpLevelPercent(xp, state.level)
                    gainXp(state, xp)
                    SpecialOutcome("Ferveur +15 · +1 éclat · +$xp XP (≈$pct % du niveau)", true)
                } else {
                    SpecialOutcome("${special.goldCost} or requis.", false)
                }
                "risque" -> outcome = if (state.gold >= special.goldCost) {
                    val stake = special.goldCost
                    state.gold -= stake
                    state.goldSpentToday += stake
                    if (rnd.nextDouble() < 0.45) {
                        state.gold += stake * 3
                        state.goldEarned += stake * 2
                        state.goldEarnedToday += stake * 2
                        SpecialOutcome("Pari gagné · +${stake * 3} or", true)
                    } else {
                        SpecialOutcome("Pari perdu · −$stake or", false)
                    }
                } else {
                    SpecialOutcome("${special.goldCost} or requis.", false)
                }
            }
        }
        val finalOutcome = outcome ?: SpecialOutcome(
            "${special.title} · passé sans s'arrêter",
            false
        )
        state.journal = addJournal(
            state,
            finalOutcome.text,
            if (finalOutcome.good) "good" else "neutral"
        )
        state.special = null
        state.mode = "walk"
        state.nextFight += 10
        return finalOutcome
    }

    fun addConsumable(state: GameState, id: String, quantity: Int = 1) {
        if (quantity <= 0) return
        val current = state.consumables[id] ?: 0
        val after = min(99, current + quantity)
        state.consumables = state.consumables + (id to after)
        recordConsumableGained(state, id, after - current)
    }

    private fun addBuff(
        state: GameState,
        type: String,
        magnitude: Double,
        durationMs: Long,
        label: String
    ) {
        val expiresAt = gameNow(state) + durationMs
        state.buffs = state.buffs.filter { it.type != type } +
            Buff(type, magnitude, expiresAt, label)
    }

    fun useConsumable(state: GameState, id: String): SpecialOutcome {
        val template = consumableById(id)
            ?: return SpecialOutcome("Consommable inconnu.", false)
        val count = state.consumables[id] ?: 0
        if (count <= 0) return SpecialOutcome("Aucun ${template.name}.", false)
        if (template.context == "combat" && state.fight == null) {
            return SpecialOutcome("${template.name} · utilisable en combat uniquement.", false)
        }
        val fight = state.fight
        val now = gameNow(state)
        val healing = template.effect in setOf("heal_pct", "full_heal", "heal_ration", "heal_ferveur")
        if (fight != null && healing) {
            val elixir = template.id == "elixir_veilleur"
            val until = max(
                fight.healCooldownUntil,
                if (elixir) fight.elixirCooldownUntil else 0L
            )
            val remaining = until - now
            if (remaining > 0L) {
                val seconds = (remaining / 100.0).roundToInt() / 10.0
                return SpecialOutcome(
                    "Soins en recharge (${seconds.toString().replace('.', ',')} s).",
                    false
                )
            }
        }
        // Les potions restent le contre-jeu actif sous pression : le heal cut
        // passif peut monter à 75 %, mais un soin manuel est plafonné à -50 %.
        val potionHealCut = (fight?.healCut ?: 0.0)
            .coerceIn(0.0, Balance.Target.POTION_HEAL_CUT_CAP)
        val healFactor = 1.0 - potionHealCut
        val stats = statsOf(state)
        val maxHp = stats.maxHp.toDouble()
        val hpBefore = state.hp
        var message: String
        when (template.effect) {
            "heal_pct" -> {
                if (state.hp >= maxHp) return SpecialOutcome("PV déjà complets.", false)
                val heal = maxHp * template.magnitude * healFactor
                state.hp = min(maxHp, state.hp + heal)
                message = "+${heal.roundToInt()} PV"
            }
            "heal_ferveur" -> {
                if (state.hp >= maxHp && state.ferveur >= 100) {
                    return SpecialOutcome("PV et ferveur déjà au maximum.", false)
                }
                val heal = maxHp * template.magnitude * healFactor
                state.hp = min(maxHp, state.hp + heal)
                state.ferveur = min(100, state.ferveur + template.secondary.toInt())
                state.lastStepAt = System.currentTimeMillis()
                state.ferveurDecayAt = state.lastStepAt
                message = "+${heal.roundToInt()} PV · +${template.secondary.toInt()} ferveur"
            }
            "ferveur" -> {
                if (state.ferveur >= 100) return SpecialOutcome("Ferveur déjà au maximum.", false)
                state.ferveur = min(100, state.ferveur + template.magnitude.toInt())
                state.lastStepAt = System.currentTimeMillis()
                state.ferveurDecayAt = state.lastStepAt
                message = "+${template.magnitude.toInt()} ferveur"
            }
            "full_heal" -> {
                if (state.hp >= maxHp) return SpecialOutcome("PV déjà complets.", false)
                val heal = maxHp * template.magnitude * healFactor
                state.hp = min(maxHp, state.hp + heal)
                message = "+${heal.roundToInt()} PV"
            }
            "heal_ration" -> {
                if (state.hp >= maxHp) return SpecialOutcome("PV déjà complets.", false)
                val heal = maxHp * template.magnitude * healFactor
                state.hp = min(maxHp, state.hp + heal)
                state.rations = min(MAX_RATIONS, state.rations + template.secondary.toInt())
                message = "+${heal.roundToInt()} PV · +${template.secondary.toInt()} ration"
            }
            "damage" -> {
                val fight = state.fight
                    ?: return SpecialOutcome("${template.name} · utilisable en combat uniquement.", false)
                val flat = (stats.atk * template.magnitude).roundToInt()
                val percent = (fight.enemyMaxHp * template.secondary).roundToInt()
                val damage = max(flat, percent)
                fight.enemyHp -= damage
                message = "$damage dégâts"
                if (fight.enemyHp <= 0) victory(state, fight)
            }
            "buff_atk" -> {
                addBuff(state, "atk", template.magnitude, template.durationMs, "RAGE")
                message = "ATQ +${(template.magnitude * 100).roundToInt()} % · ${template.durationMs / 1000} s"
            }
            "buff_def" -> {
                addBuff(state, "def", template.magnitude, template.durationMs, "ÉCORCE")
                message = "Dégâts −${(template.magnitude * 100).roundToInt()} % · ${template.durationMs / 1000} s"
            }
            "buff_vit" -> {
                addBuff(state, "vit", template.magnitude, template.durationMs, "VIF")
                message = "VIT +${(template.magnitude * 100).roundToInt()} % · ${template.durationMs / 1000} s"
            }
            "buff_vit_or_atk" -> {
                if (stats.vit < Balance.Target.VIT_CAP - 0.001) {
                    addBuff(state, "vit", template.magnitude, template.durationMs, "VIF")
                    message = "VIT +${(template.magnitude * 100).roundToInt()} % · ${template.durationMs / 1000} s"
                } else {
                    addBuff(state, "atk", template.secondary, template.durationMs, "RAGE")
                    message = "ATQ +${(template.secondary * 100).roundToInt()} % · ${template.durationMs / 1000} s"
                }
            }
            "buff_crit" -> {
                addBuff(state, "crit", template.magnitude, template.durationMs, "CRIT")
                message = "Critique +${(template.magnitude * 100).roundToInt()} % · ${template.durationMs / 1000} s"
            }
            "buff_crit_damage" -> {
                addBuff(state, "critDamage", template.magnitude, template.durationMs, "CRIT DMG")
                message = "Dégâts critiques +${(template.magnitude * 100).roundToInt()} % · ${template.durationMs / 1000} s"
            }
            "buff_lifesteal" -> {
                addBuff(state, "lifesteal", template.magnitude, template.durationMs, "VAMP")
                message = "Vol de vie +${(template.magnitude * 100).roundToInt()} % · ${template.durationMs / 1000} s"
            }
            "buff_regen" -> {
                addBuff(state, "regen", template.magnitude, template.durationMs, "RÉGÉN")
                message = "Régénération +${"%.1f".format(template.magnitude)} PV/s · ${template.durationMs / 1000} s"
            }
            "buff_regen_pct" -> {
                addBuff(state, "regen_pct", template.magnitude, template.durationMs, "RÉGÉN")
                message = "Régénération ${"%.1f".format(template.magnitude * 100)} % PV max/s · ${template.durationMs / 1000} s"
            }
            "berserk" -> {
                addBuff(state, "atk", template.magnitude, template.durationMs, "BERSERK")
                addBuff(state, "vulnerable", template.secondary, template.durationMs, "FRAGILE")
                message = "ATQ +${(template.magnitude * 100).roundToInt()} % · " +
                    "dégâts subis +${(template.secondary * 100).roundToInt()} %"
            }
            else -> return SpecialOutcome("Effet inconnu.", false)
        }
        val inCombat = fight != null && (state.mode == "fight" || state.mode == "boss")
        fight?.let { current ->
            current.potionsUsed = (current.potionsUsed + id).takeLast(6)
            if (inCombat) {
                current.consumableUses = current.consumableUses +
                    (id to ((current.consumableUses[id] ?: 0) + 1))
            }
            current.healPotion += (state.hp - hpBefore).coerceAtLeast(0.0)
            if (healing) {
                current.healCooldownUntil =
                    now + Balance.Target.HEAL_COOLDOWN_MS.toLong()
                if (template.id == "elixir_veilleur") {
                    current.elixirCooldownUntil =
                        now + Balance.Target.ELIXIR_COOLDOWN_MS.toLong()
                }
            }
        }
        state.floorsNoPotion = 0
        val next = state.consumables.toMutableMap()
        if (count <= 1) next.remove(id) else next[id] = count - 1
        state.consumables = next
        recordConsumableUsed(state, id, inCombat)
        state.journal = addJournal(state, "Consommé · ${template.name} · $message", "good")
        return SpecialOutcome("${template.name} · $message", true)
    }

    private fun rollConsumable(floor: Int, rich: Boolean): ConsumableTemplate {
        val weighted = CONSUMABLES.map { template ->
            val base = when (template.rarity) {
                "common" -> 60.0
                "uncommon" -> 28.0
                "rare" -> 10.0 + min(25, floor / 3)
                else -> 4.0
            }
            val boost = if (rich && template.rarity != "common") 1.6 else 1.0
            template to base * boost
        }
        val total = weighted.sumOf { it.second }
        var roll = rnd.nextDouble() * total
        for ((template, weight) in weighted) {
            roll -= weight
            if (roll <= 0.0) return template
        }
        return weighted.last().first
    }

    fun dropConsumables(
        state: GameState,
        source: String,
        forcedCount: Int = 0
    ): Map<String, Int> {
        val chance = when (source) {
            "boss" -> 1.0
            "chest" -> 0.70
            else -> 0.18
        }
        if (forcedCount <= 0 && rnd.nextDouble() > chance) return emptyMap()
        val quantity = if (forcedCount > 0) forcedCount else when (source) {
            "boss" -> rnd.nextInt(1, 3)
            "chest" -> if (state.floor >= 200) rnd.nextInt(2, 5) else rnd.nextInt(1, 3)
            else -> 1
        }
        val rich = source != "mob" || state.floor >= 10
        val names = mutableListOf<String>()
        val dropped = linkedMapOf<String, Int>()
        repeat(quantity) {
            val template = rollConsumable(state.floor, rich)
            val before = state.consumables[template.id] ?: 0
            addConsumable(state, template.id)
            val after = state.consumables[template.id] ?: 0
            val gained = (after - before).coerceAtLeast(0)
            if (gained > 0) dropped[template.id] = (dropped[template.id] ?: 0) + gained
            names += template.name
        }
        if (names.isNotEmpty()) {
            val text = names.groupingBy { it }.eachCount()
                .entries.joinToString(" · ") { "${it.key} ×${it.value}" }
            state.journal = addJournal(state, "Butin · $text", "good")
        }
        return dropped
    }

    fun ingestSteps(state: GameState, totalSteps: Int, date: LocalDate = LocalDate.now()) {
        ingestHistory(state, mapOf(date.toString() to max(0, totalSteps)), date)
    }

    /**
     * Recale la base de pas après un changement de source de pas : les totaux
     * annoncés deviennent la référence, sans créditer de pas. Le total affiché
     * ne recule jamais et `processedSteps` empêche tout crédit rétroactif.
     */
    fun rebaseHistory(
        state: GameState,
        days: Map<String, Int>,
        today: LocalDate = LocalDate.now()
    ) {
        ensureDay(state, today)
        val todayKey = today.toString()
        if (state.historyStart.isBlank()) state.historyStart = todayKey
        val startKey = state.historyStart
        days.forEach { (key, raw) ->
            if (key < startKey) return@forEach
            val parsed = runCatching { LocalDate.parse(key) }.getOrNull() ?: return@forEach
            if (parsed.isAfter(today)) return@forEach
            val steps = raw.coerceIn(0, MAX_STEPS_PER_DAY)
            val known = state.stepLedger[key] ?: 0
            state.stepLedger = state.stepLedger + (key to max(known, steps))
            if (key == todayKey) {
                state.stepsToday = max(state.stepsToday, steps)
                state.processedSteps = max(state.processedSteps, state.stepsToday)
            }
        }
        state.lastSync = System.currentTimeMillis()
    }

    /**
     * Imports a day ledger (Garmin or Santé Connect). Each calendar day is only
     * ever counted once, so syncing repeatedly (or importing the same 7 days
     * again) is idempotent. [sourceLabel] only feeds the journal and the status.
     */
    fun ingestHistory(
        state: GameState,
        days: Map<String, Int>,
        today: LocalDate = LocalDate.now(),
        sourceLabel: String = "Garmin"
    ): OfflineReport? {
        ensureDay(state, today)
        val todayKey = today.toString()
        // Première connexion à une source : on ne récupère que la journée en
        // cours, jamais la semaine passée (sinon on démarre avec une réserve
        // énorme). Les jours antérieurs restent exclus par la suite aussi.
        if (state.historyStart.isBlank()) state.historyStart = todayKey
        val startKey = state.historyStart
        var todayAdded = 0
        var todayTotal = state.stepsToday
        var historyAdded = 0
        var recoveredDays = 0

        days.toSortedMap().forEach { (key, raw) ->
            if (key < startKey) return@forEach
            val parsed = runCatching { LocalDate.parse(key) }.getOrNull() ?: return@forEach
            if (parsed.isAfter(today)) return@forEach
            val steps = raw.coerceIn(0, MAX_STEPS_PER_DAY)
            val ledger = state.stepLedger[key] ?: 0
            val baseline = if (key == todayKey) max(ledger, state.processedSteps) else ledger
            if (steps <= baseline) return@forEach
            val delta = steps - baseline
            state.stepLedger = state.stepLedger + (key to steps)
            if (key == todayKey) {
                todayAdded += delta
                todayTotal = steps
            } else {
                historyAdded += delta
                recoveredDays++
            }
        }

        if (todayAdded > 0) {
            val now = System.currentTimeMillis()
            val minutes = max(1L, (now - state.lastSync) / 60_000L)
            val allowed = max(5_000, MAX_STEPS_PER_MINUTE * minutes.toInt())
            val accepted = min(todayAdded, allowed)
            val ignored = todayAdded - accepted
            state.stepsToday = todayTotal
            state.maxDailySteps = maxOf(state.maxDailySteps, state.stepsToday)
            state.processedSteps = max(state.processedSteps, todayTotal)
            state.ferveur = min(100, state.ferveur + (accepted + 49) / 50)
            state.lastStepAt = now
            state.ferveurDecayMs = 0.0
            state.ferveurDecayAt = now
            state.stepBank += accepted
            state.totalSteps += accepted
            state.weeklySteps += accepted
            state.bestWeeklySteps = maxOf(state.bestWeeklySteps, state.weeklySteps)
            val nr = min(MAX_RATIONS, todayTotal / 200)
            val ns = min(12, todayTotal / 500)
            if (nr > state.genRations) {
                state.rations = min(MAX_RATIONS, state.rations + (nr - state.genRations))
                state.genRations = nr
            }
            if (ns > state.genShards) {
                state.shards = min(MAX_SHARDS, state.shards + (ns - state.genShards))
                state.genShards = ns
            }
            state.journal = addJournal(
                state,
                "$accepted pas $sourceLabel - ${"%.0f".format(accepted / STEPS_PER_METER)} m",
                "good"
            )
            if (ignored > 0) {
                state.journal = addJournal(
                    state,
                    "$ignored pas ignorés (rythme supérieur à $MAX_STEPS_PER_MINUTE/min)",
                    "bad"
                )
            }
        }

        val importedHistory = min(historyAdded, HISTORY_IMPORT_CAP)
        if (importedHistory > 0) {
            state.stepBank += importedHistory
            state.totalSteps += importedHistory
            state.weeklySteps += importedHistory
            state.bestWeeklySteps = maxOf(state.bestWeeklySteps, state.weeklySteps)
            state.rations = min(MAX_RATIONS, state.rations + min(12, importedHistory / 800))
            state.shards = min(MAX_SHARDS, state.shards + min(6, importedHistory / 2000))
            state.journal = addJournal(
                state,
                "Rattrapage $sourceLabel · $recoveredDays jour(s) · $importedHistory pas",
                "good"
            )
        }

        state.lastAdded = todayAdded + importedHistory
        state.lastSync = System.currentTimeMillis()
        state.lastSyncSource = sourceLabel
        checkOaths(state)

        val report = if (recoveredDays > 0) {
            OfflineReport(
                days = recoveredDays,
                steps = importedHistory,
                distanceMeters = (importedHistory / STEPS_PER_METER).toInt()
            ).also { state.offlineReport = it }
        } else {
            null
        }
        return report
    }

    fun debugAddSteps(state: GameState, steps: Int) {
        if (steps <= 0) return
        state.stepsToday += steps
        state.maxDailySteps = maxOf(state.maxDailySteps, state.stepsToday)
        state.stepBank += steps
        state.totalSteps += steps
        state.weeklySteps += steps
        state.bestWeeklySteps = maxOf(state.bestWeeklySteps, state.weeklySteps)
        state.ferveur = min(100, state.ferveur + (steps + 49) / 50)
        state.lastStepAt = System.currentTimeMillis()
        state.ferveurDecayMs = 0.0
        state.ferveurDecayAt = state.lastStepAt
        state.stepLedger = state.stepLedger + (todayString() to state.stepsToday)
        state.journal = addJournal(state, "Démo +$steps pas", "neutral")
    }

    fun checkOaths(state: GameState) {
        val date = runCatching { LocalDate.parse(state.day) }.getOrNull() ?: LocalDate.now()
        OathEngine.ensure(state, date)
        val o = state.oaths
        if (o.selected.isEmpty()) return
        o.selected.forEach { progress ->
            val def = OathEngine.def(progress.id) ?: return@forEach
            if (progress.claimed) return@forEach
            progress.progress = OathEngine.progress(def, state)
            if (progress.progress < progress.target) return@forEach
            progress.claimed = true
            state.oathsCompleted++
            state.oathsCompletedById = state.oathsCompletedById + (
                progress.id to ((state.oathsCompletedById[progress.id] ?: 0) + 1)
                )
            val reward = OathEngine.rewardFor(def.family, state.floor, state.level)
            state.gold += reward.gold
            state.goldEarned += reward.gold
            state.goldEarnedToday += reward.gold
            state.shards = min(MAX_SHARDS, state.shards + reward.shards)
            val item = if (reward.itemChance > 0.0 && rnd.nextDouble() < reward.itemChance) {
                lootItem(state, state.floor, "uncommon")
            } else {
                null
            }
            item?.let { addLoot(state, it) }
            gainXp(state, reward.xp)
            val suffix = buildString {
                append(" · +${reward.gold} or, +${reward.shards} éclat")
                if (reward.shards > 1) append("s")
                if (item != null) append(", ${item.name}")
            }
            state.journal = addJournal(state, "Serment accompli · ${def.titleFr}$suffix", "good")
        }
        if (o.selected.all { it.claimed } && !o.perfectDayCounted) {
            o.perfectDayCounted = true
            state.perfectDays++
            state.journal = addJournal(state, "Journée parfaite · 3 serments sur 3", "good")
        }
    }

    fun startFight(state: GameState, farm: Boolean = false) {
        if (state.mode == "fight" || state.mode == "boss" || state.mode == "hunt") return
        val f = if (farm) makeFarm(state) else makeMob(state)
        f.startHp = state.hp
        f.startFerveur = state.ferveur
        f.tenacityStacks = state.tenacity.stacks
        f.bossPity = state.bossPity
        f.heroAtStart = reportStats(statsOf(state))
        f.buffsAtStart = state.buffs
            .filter { it.expiresAt > gameNow(state) }
            .map { it.type }
        state.fight = f
        state.mode = if (farm) "fight" else "fight"
        state.farmWaitMs = 0.0
        state.lastFightWon = null
        if (!farm) state.telemetry.normalFights++
    }

    fun startBoss(state: GameState) {
        val f = state.pendingBoss ?: makeBoss(state)
        f.startHp = state.hp
        f.startFerveur = state.ferveur
        f.tenacityStacks = state.tenacity.stacks
        f.bossPity = state.bossPity
        f.heroAtStart = reportStats(statsOf(state))
        f.buffsAtStart = state.buffs
            .filter { it.expiresAt > gameNow(state) }
            .map { it.type }
        state.fight = f
        state.pendingBoss = null
        state.mode = "boss"
        state.lastFightWon = null
        state.telemetry.bossFights++
        state.telemetry.bossAttempts = state.telemetry.bossAttempts + (
            state.floor to ((state.telemetry.bossAttempts[state.floor] ?: 0) + 1)
            )
    }

    /**
     * Une Chasse n'est possible que sur le sentier, pour un monstre ordinaire
     * encore inconnu d'un biome déjà débloqué.
     */
    fun canHunt(state: GameState, mob: MobTemplate): Boolean {
        if (state.mode != "walk" || state.fight != null || state.pendingBoss != null ||
            state.special != null || state.hunt != null
        ) return false
        if (isMobDiscovered(state, mob.id)) return false
        val loc = mobLocation(mob.name) ?: return false
        return state.floor >= loc.fromFloor
    }

    fun startHunt(state: GameState, mobId: String): Boolean {
        val mob = allMobTemplates().firstOrNull { it.id == mobId } ?: return false
        if (!canHunt(state, mob)) return false
        val loc = mobLocation(mob.name) ?: return false
        val f = makeHunt(state, mob, loc)
        f.startHp = state.hp
        f.startFerveur = state.ferveur
        f.tenacityStacks = state.tenacity.stacks
        f.bossPity = state.bossPity
        f.heroAtStart = reportStats(statsOf(state))
        f.buffsAtStart = state.buffs
            .filter { it.expiresAt > gameNow(state) }
            .map { it.type }
        state.fight = f
        state.hunt = HuntState(
            mobId = mob.id,
            returnMode = state.mode,
            biomeKey = loc.biomeKey,
            tier = loc.tier
        )
        state.mode = "hunt"
        state.farmWaitMs = 0.0
        state.huntResult = null
        state.lastFightWon = null
        return true
    }

    /**
     * Quitte la Chasse en gardant les dégâts déjà subis. Aucun recul, aucune
     * ténacité, aucune XP : seule la position de marche est restaurée.
     */
    fun dailyPrey(): MobTemplate =
        HUNT_ONLY_MOBS[LocalDate.now().dayOfYear % HUNT_ONLY_MOBS.size]

    fun canHuntDailyPrey(state: GameState): Boolean {
        val mob = dailyPrey()
        return state.mode == "walk" && state.fight == null && state.hunt == null &&
            state.pendingBoss == null && state.annexActive == null &&
            state.floor >= Balance.Target.EXTENSION_START_FLOOR &&
            !isMobDiscovered(state, mob.id)
    }

    fun startHuntDailyPrey(state: GameState): Boolean {
        if (!canHuntDailyPrey(state)) return false
        val mob = dailyPrey()
        val f = makeHunt(state, mob, MobLocation(biomeKeyFor(state.floor), "hard", 1))
        f.startHp = state.hp
        f.startFerveur = state.ferveur
        f.tenacityStacks = state.tenacity.stacks
        f.bossPity = state.bossPity
        f.heroAtStart = reportStats(statsOf(state))
        f.buffsAtStart = state.buffs
            .filter { it.expiresAt > gameNow(state) }
            .map { it.type }
        state.fight = f
        state.hunt = HuntState(
            mobId = mob.id,
            returnMode = "walk",
            biomeKey = biomeKeyFor(state.floor),
            tier = "hard"
        )
        state.mode = "hunt"
        state.farmWaitMs = 0.0
        state.huntResult = null
        state.lastFightWon = null
        return true
    }

    /** Coût en pas d'un sort pour le palier courant. */
    fun spellCost(kind: String, floor: Int): Int = when (kind) {
        "ice" -> Balance.SPELL_ICE_BASE_COST + Balance.SPELL_ICE_FLOOR_COST * floor
        "fire" -> Balance.SPELL_FIRE_BASE_COST + Balance.SPELL_FIRE_FLOOR_COST * floor
        "smite" -> Balance.SPELL_SMITE_BASE_COST + Balance.SPELL_SMITE_FLOOR_COST * floor
        else -> Int.MAX_VALUE
    }

    fun spellUsed(fight: FightData?, kind: String): Boolean = when (kind) {
        "ice" -> fight?.iceUsed == true
        "fire" -> fight?.fireUsed == true
        "smite" -> fight?.smiteUsed == true
        else -> true
    }

    /** Le Châtiment est interdit sur les jalons et sur le boss final. */
    fun spellAllowedHere(state: GameState, kind: String): Boolean =
        kind != "smite" || (
            state.floor % 10 != 0 &&
                state.floor != 25 &&
                state.floor != Balance.Target.ENDGAME_FINAL_FLOOR
            )

    fun spellAvailable(state: GameState, kind: String): Boolean {
        val fight = state.fight ?: return false
        if (state.mode != "boss" || !fight.isBoss || fight.hunt || fight.farm) return false
        if (!spellAllowedHere(state, kind)) return false
        if (spellUsed(fight, kind)) return false
        if (kind == "smite" && state.smitesToday >= 1) return false
        return state.stepBank >= spellCost(kind, state.floor)
    }

    /**
     * Dépense les pas et applique le sort. Le Châtiment laisse le combat
     * afficher son effet avant de conclure la victoire.
     */
    fun castSpell(state: GameState, kind: String): Boolean {
        if (!spellAvailable(state, kind)) return false
        val fight = state.fight ?: return false
        if (kind !in setOf("ice", "fire", "smite")) return false
        val cost = spellCost(kind, state.floor)
        state.stepBank = (state.stepBank - cost).coerceAtLeast(0.0)
        fight.spellsUsed = fight.spellsUsed + kind
        recordSpellCastDay(state, kind)
        when (kind) {
            "ice" -> {
                fight.iceUsed = true
                fight.freezeMs = Balance.SPELL_FREEZE_MS
                fight.spellEffect = "ice"
                fight.spellEffectMs = 1_000.0
                state.journal = addJournal(
                    state,
                    "Givre · ${fight.enemyName} immobilisé 4 s · -$cost pas",
                    "good"
                )
            }
            "fire" -> {
                fight.fireUsed = true
                val damage = fight.enemyMaxHp * Balance.SPELL_FIRE_HP_PCT
                fight.enemyHp = (fight.enemyHp - damage).coerceAtLeast(0.0)
                recordHit(state, damage.roundToInt().coerceAtLeast(1), crit = false, onEnemy = true)
                fight.spellEffect = "fire"
                fight.spellEffectMs = 900.0
                state.journal = addJournal(
                    state,
                    "Brasier · ${damage.roundToInt()} dégâts · -$cost pas",
                    "good"
                )
                if (fight.enemyHp <= 0.0) victory(state, fight)
            }
            "smite" -> {
                fight.smiteUsed = true
                state.smitesToday++
                state.totalSmites++
                fight.smiteWin = true
                fight.enemyHp = 0.0
                fight.spellEffect = "smite"
                fight.spellEffectMs = 1_200.0
                fight.smiteMs = 1_200.0
                state.journal = addJournal(
                    state,
                    "Châtiment · ${fight.enemyName} foudroyé · -$cost pas",
                    "good"
                )
            }
            else -> return false
        }
        return true
    }

    fun annexByKey(key: String): AnnexDefinition? = ANNEXES.firstOrNull { it.key == key }

    fun annexUnlocked(state: GameState, annex: AnnexDefinition): Boolean =
        state.floor >= annex.milestone

    fun canStartAnnex(state: GameState, key: String): Boolean {
        val annex = annexByKey(key) ?: return false
        return state.mode == "walk" && state.fight == null && state.hunt == null &&
            state.pendingBoss == null && state.annexActive == null &&
            key !in state.annexCleared && annexUnlocked(state, annex)
    }

    fun startAnnex(state: GameState, key: String): Boolean {
        if (!canStartAnnex(state, key)) return false
        state.annexActive = key
        state.annexStep = 0
        state.huntResult = null
        startNextAnnexFight(state)
        return true
    }

    private fun startNextAnnexFight(state: GameState) {
        val annex = annexByKey(state.annexActive ?: return) ?: return
        val mobs = (annex.pool.easy + annex.pool.mid + annex.pool.hard).take(4)
        val step = state.annexStep
        val mob: MobTemplate
        val tier: String
        if (step < mobs.size) {
            mob = mobs[step]
            tier = when (step) {
                0, 1 -> "easy"
                2 -> "mid"
                else -> "hard"
            }
        } else {
            val boss = annex.pool.bosses.firstOrNull() ?: return
            mob = MobTemplate(boss.name, boss.icon)
            tier = "hard"
        }
        var f = makeHunt(state, mob, MobLocation(annex.key, tier, annex.milestone))
        if (step >= mobs.size) f = f.copy(isBoss = true)
        f.startHp = state.hp
        f.startFerveur = state.ferveur
        f.tenacityStacks = state.tenacity.stacks
        f.bossPity = state.bossPity
        f.heroAtStart = reportStats(statsOf(state))
        f.buffsAtStart = state.buffs
            .filter { it.expiresAt > gameNow(state) }
            .map { it.type }
        state.fight = f
        state.hunt = HuntState(
            mobId = mob.id,
            returnMode = "walk",
            biomeKey = annex.key,
            tier = tier
        )
        state.mode = "hunt"
        state.farmWaitMs = 0.0
        state.huntResult = null
        state.lastFightWon = null
    }

    private fun resolveAnnexVictory(state: GameState, f: FightData) {
        val annex = annexByKey(state.annexActive ?: return) ?: return
        recordHuntKill(state, f, state.hunt)
        state.lastFightWon = true
        state.annexStep += 1
        state.fight = null
        state.hunt = null
        if (state.annexStep >= 5) {
            state.annexCleared = state.annexCleared + annex.key
            state.annexActive = null
            state.annexStep = 0
            state.mode = "walk"
            val annexGold = flatReward(300, state.floor) + annex.milestone
            state.gold += annexGold
            state.goldEarned += annexGold
            state.goldEarnedToday += annexGold
            state.shards = min(MAX_SHARDS, state.shards + 2)
            state.journal = addJournal(state, "Annexe terminée : ${annex.name}", "good")
        } else {
            startNextAnnexFight(state)
        }
    }

    private fun cancelAnnex(state: GameState) {
        state.annexActive = null
        state.annexStep = 0
        state.hunt = null
        state.fight = null
        state.mode = "walk"
    }

    fun abandonHunt(state: GameState): Boolean {
        val h = state.hunt ?: return false
        if (state.mode != "hunt") return false
        val f = state.fight
        state.fight = null
        state.hunt = null
        state.mode = h.returnMode.ifBlank { "walk" }
        state.lastFightWon = false
        if (state.annexActive != null) {
            cancelAnnex(state)
            state.journal = addJournal(state, "Annexe abandonnée", "neutral")
            return true
        }
        state.huntResult = f?.let { huntResult(state, it, h, "abandoned") }
        state.journal = addJournal(state, "Chasse abandonnée · PV ${hpPercent(state)} %", "neutral")
        return true
    }

    /** Annulation silencieuse (arrière-plan, absence) : les blessures restent. */
    fun cancelHuntOnPause(state: GameState) {
        if (state.annexActive != null) {
            cancelAnnex(state)
            state.huntResult = null
            state.lastFightWon = false
            state.journal = addJournal(state, "Annexe interrompue — les blessures restent", "neutral")
            return
        }
        val h = state.hunt ?: return
        if (state.mode != "hunt") return
        state.fight = null
        state.hunt = null
        state.mode = h.returnMode.ifBlank { "walk" }
        state.huntResult = null
        state.lastFightWon = false
        state.journal = addJournal(state, "Chasse interrompue — les blessures restent", "neutral")
    }

    fun dismissHuntResult(state: GameState) {
        state.huntResult = null
    }

    private fun hpPercent(state: GameState): Int =
        ((state.hp / statsOf(state).maxHp) * 100.0).roundToInt().coerceIn(0, 100)

    private fun huntResult(
        state: GameState,
        f: FightData,
        h: HuntState?,
        outcome: String
    ): HuntResult {
        val biomeKey = h?.biomeKey ?: biomeKeyFor(state.floor)
        val pool = BIOME_POOLS[biomeKey]
        val mobs = pool
            ?.let { (it.easy + it.mid + it.hard).distinctBy { mob -> mob.name } }
            ?: emptyList()
        val all = allMobTemplates()
        return HuntResult(
            mobId = f.enemyId,
            mobName = f.enemyName,
            outcome = outcome,
            hpPercent = hpPercent(state),
            biomeKey = biomeKey,
            found = mobs.count { isMobDiscovered(state, it.id) },
            total = mobs.size,
            allFound = all.count { isMobDiscovered(state, it.id) },
            allTotal = all.size,
            seq = nextEventSeq(state)
        )
    }

    private fun recordHuntKill(state: GameState, f: FightData, h: HuntState?) {
        if (state.annexActive == null) state.huntsCompleted++
        state.huntsToday++
        state.bestiary = state.bestiary + (f.enemyId to ((state.bestiary[f.enemyId] ?: 0) + 1))
        if (state.firstSeen[f.enemyId] == null) {
            state.firstSeen = state.firstSeen + (
                f.enemyId to FirstSeen(
                    biomeKey = h?.biomeKey ?: biomeKeyFor(state.floor),
                    floor = state.floor,
                    tier = f.tier,
                    level = f.enemyLevel,
                    source = "hunt"
                )
                )
            state.creaturesDiscoveredToday++
        }
    }

    /** Prépare le portail à 100 m : aperçu du gardien et choix du joueur. */
    fun prepareGate(state: GameState) {
        if (state.mode != "walk") return
        state.distance = GATE_METERS
        state.nextFight = GATE_METERS.toInt()
        state.pendingBoss = makeBoss(state)
        state.bossRerolled = false
        state.mode = "gate"
        state.gateSeq = nextEventSeq(state)
        state.journal = addJournal(state, "Portail du gardien — ${state.pendingBoss?.enemyName}", "neutral")
    }

    fun engageBoss(state: GameState, advance: Boolean = false): Boolean {
        if (state.mode != "gate") return false
        if (advance) state.holdFloor = false
        startBoss(state)
        return true
    }

    /** Depuis le portail, verrouille le palier et repart au début pour farmer. */
    fun farmFromGate(state: GameState): Boolean {
        if (state.mode != "gate") return false
        state.holdFloor = true
        state.pendingBoss = null
        state.distance = 0.0
        state.nextFight = 10
        state.mode = "walk"
        state.journal = addJournal(state, "Farm activé depuis le portail", "neutral")
        return true
    }

    private fun startFarmFight(state: GameState) {
        startFight(state, farm = true)
    }

    private fun depthMultiplier(floor: Int, boss: Boolean = false): Double {
        if (floor <= Balance.DEPTH_START_FLOOR) return 1.0
        val base = if (boss) Balance.BOSS_DEPTH_BASE else Balance.MOB_DEPTH_BASE
        val raw = base.pow((floor - Balance.DEPTH_START_FLOOR).toDouble())
        return min(raw, Balance.DEPTH_CAP)
    }

    /** Transition douce entre l'ancienne courbe (≤ 20) et la courbe cible (≥ 35). */
    private fun targetWeight(floor: Int): Double =
        ((floor - Balance.TARGET_WEIGHT_START) /
            (Balance.TARGET_WEIGHT_FULL - Balance.TARGET_WEIGHT_START)).coerceIn(0.0, 1.0)

    private fun lerp(from: Double, to: Double, t: Double): Double =
        from + (to - from) * t

    private fun mobHpScale(floor: Int): Double {
        val target = max(
            Balance.Target.MOB_HP_TARGET_FLOOR,
            Balance.MOB_HP_TARGET_BASE - Balance.MOB_HP_TARGET_STEP * (floor - Balance.DEPTH_START_FLOOR)
        )
        return lerp(depthMultiplier(floor), target, targetWeight(floor))
    }

    private fun mobAtkScale(floor: Int): Double {
        val target = max(
            Balance.Target.MOB_ATK_TARGET_FLOOR,
            Balance.MOB_ATK_TARGET_BASE - Balance.MOB_ATK_TARGET_STEP * (floor - Balance.DEPTH_START_FLOOR)
        )
        return lerp(depthMultiplier(floor), target, targetWeight(floor))
    }

    private fun bossHpScale(floor: Int): Double {
        val target = max(
            1.0,
            Balance.BOSS_HP_TARGET_BASE - Balance.BOSS_HP_TARGET_STEP * (floor - Balance.DEPTH_START_FLOOR)
        )
        return lerp(6.0 * depthMultiplier(floor, boss = true), target, targetWeight(floor))
    }

    private fun bossAtkScale(floor: Int): Double {
        val target = max(
            1.0,
            Balance.BOSS_ATK_TARGET_BASE - Balance.BOSS_ATK_TARGET_STEP * (floor - Balance.DEPTH_START_FLOOR)
        )
        return lerp(1.6 * depthMultiplier(floor, boss = true), target, targetWeight(floor))
    }

    /**
     * Difficulté adaptative : un héros qui dépasse le palier de plus de
     * LEVEL_GAP_FREE niveaux affronte des ennemis plus solides. Le plafond
     * monte doucement de 1,15 (palier 20) à 1,25 (palier 100) pour ne pas
     * punir un début de partie où le héros monte plus vite que le sentier.
     */
    internal fun levelGapMultiplier(state: GameState): Double {
        val gap = (state.level - state.floor - Balance.Target.LEVEL_GAP_FREE).coerceAtLeast(0)
        val ramp = ((state.floor - Balance.Target.ATTRITION_RELIEF_START_FLOOR).toDouble() /
            (Balance.Target.LEVEL_GAP_CAP_RAMP_END -
                Balance.Target.ATTRITION_RELIEF_START_FLOOR)).coerceIn(0.0, 1.0)
        val cap = lerp(
            Balance.Target.LEVEL_GAP_CAP_EARLY,
            Balance.Target.LEVEL_GAP_CAP,
            ramp
        )
        return (1.0 + gap * Balance.Target.LEVEL_GAP_PCT).coerceAtMost(cap)
    }

    /**
     * Soulagement d'attrition des combats normaux : sous le palier 50, les
     * monstres infligent moins de dégâts et meurent plus vite. Le poids est
     * plein du palier 25 au palier 50, puis fondu jusqu'au palier 70.
     */
    internal fun attritionRelief(floor: Int): Pair<Double, Double> {
        val weight = when {
            floor <= Balance.Target.ATTRITION_RELIEF_START_FLOOR -> 0.0
            floor < Balance.Target.ATTRITION_RELIEF_FULL_FLOOR ->
                (floor - Balance.Target.ATTRITION_RELIEF_START_FLOOR).toDouble() /
                    (Balance.Target.ATTRITION_RELIEF_FULL_FLOOR -
                        Balance.Target.ATTRITION_RELIEF_START_FLOOR)
            floor <= Balance.Target.ATTRITION_RELIEF_HOLD_FLOOR -> 1.0
            floor < Balance.Target.ATTRITION_RELIEF_END_FLOOR ->
                (Balance.Target.ATTRITION_RELIEF_END_FLOOR - floor).toDouble() /
                    (Balance.Target.ATTRITION_RELIEF_END_FLOOR -
                        Balance.Target.ATTRITION_RELIEF_HOLD_FLOOR)
            else -> 0.0
        }.coerceIn(0.0, 1.0)
        val hp = 1.0 - (1.0 - Balance.Target.ATTRITION_RELIEF_HP_MULT) * weight
        val atk = 1.0 - (1.0 - Balance.Target.ATTRITION_RELIEF_ATK_MULT) * weight
        return hp to atk
    }

    /**
     * Courbe de palier early game. Elle protège le premier gardien (×1 au
     * palier 1), monte jusqu'à EARLY_*_MAX entre les paliers 8 et 15, puis
     * revient à ×1 au palier 25 avant la courbe cible.
     */
    internal fun earlyThreatMultiplier(floor: Int, maximum: Double): Double {
        if (floor <= 1 || floor >= Balance.Target.EARLY_CURVE_END) return 1.0
        val start = Balance.Target.EARLY_CURVE_PEAK_START
        val peakEnd = Balance.Target.EARLY_CURVE_PEAK_END
        val end = Balance.Target.EARLY_CURVE_END
        return when {
            floor < start -> 1.0 + (maximum - 1.0) *
                ((floor - 1).toDouble() / (start - 1))
            floor <= peakEnd -> maximum
            else -> 1.0 + (maximum - 1.0) *
                ((end - floor).toDouble() / (end - peakEnd))
        }
    }

    private fun makeMob(state: GameState): FightData {
        val pos = state.distance
        val gapMult = levelGapMultiplier(state)
        val earlyHp = earlyThreatMultiplier(state.floor, Balance.Target.EARLY_HP_MAX)
        val earlyAtk = earlyThreatMultiplier(state.floor, Balance.Target.EARLY_ATK_MAX)
        val (reliefHp, reliefAtk) = attritionRelief(state.floor)
        val (mobHpPower, mobAtkPower) = adaptiveMobMultipliers(state)
        val biomePool = mobPoolFor(state.floor)
        val tier = when {
            pos >= 80 -> "hard"
            pos >= 50 -> "mid"
            else -> "easy"
        }
        val pool = when (tier) {
            "hard" -> biomePool.hard
            "mid" -> biomePool.mid
            else -> biomePool.easy
        }
        val t = pickMob(pool, rnd)
        val elite = rnd.nextDouble() < Balance.ELITE_CHANCE
        val rule = biomeRuleFor(state.floor)
        var level = state.floor + when {
            pos < 30 -> -1
            pos < 70 -> 0
            else -> 1
        }
        if (elite) level += Balance.ELITE_LEVEL_BONUS
        level = max(1, level)
        val hpScale = mobHpScale(state.floor)
        val atkScale = mobAtkScale(state.floor)
        val hp = (Balance.MOB_HP_BASE + Balance.MOB_HP_PER_LEVEL * (level - 1)) *
            (if (elite) Balance.ELITE_HP_MULT else 1.0) * t.hpMult
        val atk = (Balance.MOB_ATK_BASE + Balance.MOB_ATK_PER_LEVEL * (level - 1)) *
            (if (elite) Balance.ELITE_ATK_MULT else 1.0) * t.atkMult
        val reward = min(Balance.REWARD_MOB_CAP, sqrt(depthMultiplier(state.floor)))
        val gold = ((6 + 3 * level) * (if (elite) 1.6 else 1.0) * reward).roundToInt()
        val xp = mobXpReward(level, state.floor, state.level, elite)
        return FightData(
            enemyName = t.name,
            enemyIcon = t.icon,
            enemyId = t.id,
            enemyLevel = level,
            enemyHp = hp * hpScale * rule.enemyHpMult * gapMult * earlyHp * mobHpPower * reliefHp,
            enemyMaxHp = hp * hpScale * rule.enemyHpMult * gapMult * earlyHp * mobHpPower * reliefHp,
            enemyAtk = atk * atkScale * rule.enemyAtkMult * gapMult * earlyAtk * mobAtkPower * reliefAtk,
            enemyIntervalMs = ((if (elite) Balance.ELITE_INTERVAL_MS else Balance.MOB_INTERVAL_MS) *
                rule.enemyIntervalMult * t.intervalMult).roundToLong(),
            gold = gold,
            xp = xp,
            elite = elite,
            tier = tier
        )
    }

    /**
     * Combat de Chasse : la créature garde son tier et la règle de son biome
     * d'origine, mais son niveau et ses stats sont recalés sur le palier courant.
     * Aucun butin, aucune XP, pas d'élite.
     */
    private fun makeHunt(state: GameState, mob: MobTemplate, loc: MobLocation): FightData {
        val tier = loc.tier
        val gapMult = levelGapMultiplier(state)
        val earlyHp = earlyThreatMultiplier(state.floor, Balance.Target.EARLY_HP_MAX)
        val earlyAtk = earlyThreatMultiplier(state.floor, Balance.Target.EARLY_ATK_MAX)
        val rule = biomeRuleFor(loc.fromFloor)
        val offset = when (tier) {
            "easy", "farm" -> -1
            "mid" -> 0
            else -> 1
        }
        val level = max(1, state.floor + offset)
        val hpScale = mobHpScale(state.floor)
        val atkScale = mobAtkScale(state.floor)
        val hp = (Balance.MOB_HP_BASE + Balance.MOB_HP_PER_LEVEL * (level - 1)) * mob.hpMult
        val atk = (Balance.MOB_ATK_BASE + Balance.MOB_ATK_PER_LEVEL * (level - 1)) * mob.atkMult
        return FightData(
            enemyName = mob.name,
            enemyIcon = mob.icon,
            enemyId = mob.id,
            enemyLevel = level,
            enemyHp = hp * hpScale * rule.enemyHpMult * gapMult * earlyHp,
            enemyMaxHp = hp * hpScale * rule.enemyHpMult * gapMult * earlyHp,
            enemyAtk = atk * atkScale * rule.enemyAtkMult * gapMult * earlyAtk,
            enemyIntervalMs = (Balance.MOB_INTERVAL_MS * rule.enemyIntervalMult * mob.intervalMult).roundToLong(),
            gold = 0,
            xp = 0,
            tier = tier,
            hunt = true
        )
    }

    /**
     * Budget de menace : les capacités lourdes (frappe, souffle, drain, pression)
     * ne se combinent pas avec RAPIDE ou BERSERK. Le joueur garde une marge de
     * réaction et la gate reste lisible.
     */
    internal fun bossModifierPool(abilityId: String): List<String> {
        val heavy = abilityId in setOf(
            "slam", "breath", "drain", "pressure", "rupture",
            "edit", "serment", "jugement", "verdict"
        )
        return buildList {
            add("")
            add("")
            add("blinde")
            add("regenerant")
            add("voleur")
            if (!heavy) {
                add("rapide")
                // BERSERK est exclu de RACINES : la baisse de VIT allonge le
                // combat et rend la combinaison trop punitive.
                if (abilityId != "roots") add("berserk")
            }
        }
    }

    /** Intervalle du stuff de référence (30 % crit, ferveur 100). */
    private fun referenceInterval(floor: Int, rule: BiomeRule): Double {
        val vit = (1.8 + 0.02 * floor) * (1.0 + rule.vitPct)
        return max(Balance.Target.HERO_MIN_INTERVAL_MS / 1000.0, 1.0 / (vit * 1.4))
    }

    private fun referenceDps(floor: Int, rule: BiomeRule): Double {
        val atk = (650.0 + 20.0 * floor) * (1.0 + rule.atkPct)
        val crit = min(75.0, 32.0 + rule.crit)
        return atk * (1.0 + crit / 100.0 * 0.6) / referenceInterval(floor, rule)
    }

    /**
     * Le gardien final adapte ses PV au DPS réel du héros pour rester un combat
     * de 20 à 30 secondes. Le multiplicateur reste borné : un héros faible ne
     * voit pas le gardien devenir trivial, un héros sur-stuffé garde un vrai
     * combat. Cette adaptation ne s'applique qu'au dernier palier.
     */
    private fun finalBossGearHp(state: GameState): Double {
        val rule = biomeRuleFor(Balance.Target.ENDGAME_FINAL_FLOOR)
        val s = statsOf(state)
        val interval = max(
            Balance.Target.HERO_MIN_INTERVAL_MS / 1000.0,
            1.0 / (s.vit * 1.4)
        )
        val critChance = min(Balance.Target.CRIT_CAP / 100.0, (s.crit + 2.0) / 100.0)
        val dps = s.atk * (1.0 + critChance * (0.6 + s.critDamage)) / interval *
            (1.0 + s.bossDamage) / arcAtkMultiplier(Balance.Target.ENDGAME_FINAL_FLOOR)
        val ratio = (dps / referenceDps(Balance.Target.ENDGAME_FINAL_FLOOR, rule))
            .coerceIn(0.35, 8.0)
        // Verrou de TTK du boss final : ~22 s de base, 17-28 s selon le build,
        // avec un plancher pour ne pas finir en 10 s.
        return (ratio * 0.90).coerceIn(0.40, 9.00)
    }

    private fun referenceEhp(floor: Int, rule: BiomeRule): Double {
        val hp = (1800.0 + 55.0 * floor) * (1.0 + rule.hpPct)
        val dr = min(Balance.Target.DAMAGE_REDUCTION_CAP, 0.06 + rule.damageReduction)
        return hp * 1.35 / (1.0 - dr)
    }

    /** DPS effectif du héros face à un gardien, pour le scaling des PV du boss. */
    private fun playerDps(state: GameState, boss: Boolean = true): Double {
        val s = statsOf(state)
        val crit = ((s.crit + state.ferveur * 0.02) / 100.0)
            .coerceAtMost(Balance.Target.CRIT_CAP / 100.0)
        val bossMult = if (boss) 1.0 + s.bossDamage else 1.0
        // `heroIntervalMs` est en millisecondes, `referenceDps` en secondes.
        val intervalSeconds = heroIntervalMs(state) / 1000.0
        return s.atk * (1.0 + crit * (0.6 + s.critDamage)) * bossMult / intervalSeconds
    }

    /** DPS hors bonus d'arc : l'arc est déjà porté par les ennemis (L3). */
    private fun preArcPlayerDps(state: GameState, boss: Boolean = true): Double =
        playerDps(state, boss = boss) / arcAtkMultiplier(state.floor)

    /** EHP effectif du héros, pour le scaling de l'ATQ du boss. */
    private fun playerEhp(state: GameState): Double {
        val s = statsOf(state)
        return s.maxHp / ((1.0 - s.damageReduction) * (1.0 + s.damageTaken))
    }

    /** EHP hors bonus d'arc : l'arc est déjà porté par les ennemis (L3). */
    private fun preArcPlayerEhp(state: GameState): Double =
        playerEhp(state) / arcHpMultiplier(state.floor)

    /**
     * Attrition des monstres normaux : scaling borné sur la puissance réelle.
     * Le ratio est calculé avant l'arc, car la règle de biome applique déjà
     * l'arc aux ennemis ; cela évite de compter deux fois la puissance d'arc.
     */
    private fun adaptiveMobMultipliers(state: GameState): Pair<Double, Double> {
        val span = (Balance.Target.ADAPTIVE_MOB_FULL_FLOOR -
            Balance.Target.ADAPTIVE_MOB_START_FLOOR).coerceAtLeast(1)
        val weight = ((state.floor - Balance.Target.ADAPTIVE_MOB_START_FLOOR).toDouble() / span)
            .coerceIn(0.0, 1.0)
        if (weight <= 0.0) return 1.0 to 1.0
        val rule = biomeRuleFor(state.floor)
        val dpsRatio = preArcPlayerDps(state, boss = false) / referenceDps(state.floor, rule)
        val ehpRatio = preArcPlayerEhp(state) / referenceEhp(state.floor, rule)
        val hpMult = min(
            Balance.Target.MOB_POWER_HP_MAX,
            max(1.0, dpsRatio.pow(Balance.Target.MOB_POWER_HP_EXPONENT))
        )
        val atkMult = min(
            Balance.Target.MOB_POWER_ATK_MAX,
            max(1.0, ehpRatio.pow(Balance.Target.MOB_POWER_ATK_EXPONENT))
        )
        return (1.0 + (hpMult - 1.0) * weight) to (1.0 + (atkMult - 1.0) * weight)
    }

    private fun shieldFactor(abilityId: String): Double =
        if (abilityId == "shield") {
            1.0 - Balance.Target.SHIELD_REDUCTION *
                (Balance.Target.SHIELD_DURATION_MS / Balance.Target.SHIELD_PERIOD_MS)
        } else {
            1.0
        }

    private fun bossAtkDivisor(abilityId: String): Double = when (abilityId) {
        "shield" -> Balance.Target.BOSS_DIV_SHIELD
        "edit" -> Balance.Target.BOSS_DIV_SHIELD
        "serment" -> Balance.Target.BOSS_DIV_DRAIN
        "jugement" -> Balance.Target.BOSS_DIV_RUPTURE
        "verdict" -> Balance.Target.BOSS_DIV_RUPTURE
        "breath" -> Balance.Target.BOSS_DIV_BREATH
        "pressure" -> Balance.Target.BOSS_DIV_PRESSURE
        "rupture" -> Balance.Target.BOSS_DIV_RUPTURE
        "slam" -> Balance.Target.BOSS_DIV_SLAM
        "drain" -> Balance.Target.BOSS_DIV_DRAIN
        "roots" -> Balance.Target.BOSS_DIV_ROOTS
        "acid" -> Balance.Target.BOSS_DIV_ACID
        "regen" -> Balance.Target.BOSS_DIV_REGEN
        else -> Balance.Target.BOSS_DIV_DEFAULT
    }

    private data class BossPowerMetrics(
        val dpsRatio: Double,
        val hpPower: Double,
        val atkPower: Double
    )

    /**
     * Facteur de PV du gardien pour un ratio de DPS donné.
     * Courbe à deux pentes : protection du sous-stuff jusqu'au genou, puis
     * absorption réduite pour que l'ATQ reste rentable, avec plancher de TTK.
     */
    internal fun bossHpPowerFor(floor: Int, dpsRatio: Double, bossDamage: Double): Double {
        val safeRatio = max(1.0, dpsRatio)
        val knee = Balance.Target.BOSS_POWER_HP_KNEE
        val lowExponent = Balance.Target.BOSS_POWER_HP_LOW_EXPONENT
        val highExponent = Balance.Target.BOSS_POWER_HP_EXPONENT
        var power = if (safeRatio <= knee) {
            safeRatio.pow(lowExponent)
        } else {
            knee.pow(lowExponent) * (safeRatio / knee).pow(highExponent)
        }
        if (floor >= Balance.Target.BOSS_POWER_RAMP_END) {
            val actualToRatio = (1.0 + bossDamage) / (1.0 + bossDamage * 0.5)
            val floorPower = safeRatio * Balance.Target.BOSS_TTK_FLOOR /
                Balance.Target.BOSS_TARGET_TTK * actualToRatio
            power = max(power, floorPower)
        }
        return min(Balance.Target.BOSS_POWER_HP_LIMIT, max(1.0, power))
    }

    /**
     * ATQ effective du gardien selon le ratio d'EHP du héros.
     *
     * - paliers ≤ 80 et boss final 500 : formule historique inchangée ;
     * - paliers 81-499 : plafond normal ×1,40 jusqu'à un ratio EHP de 3,0
     *   (zone normale / debug), puis pente douce jusqu'à ×2,0 à ratio 5,0.
     */
    internal fun bossAtkPowerFor(floor: Int, ehpRatio: Double): Double {
        val raw = max(1.0, ehpRatio)
        val ramp = powerRampFor(floor)
        val atkCap = if (floor >= Balance.Target.ENDGAME_FINAL_FLOOR) {
            Balance.Target.FINAL_BOSS_POWER_ATK_MAX
        } else {
            1.0 + (Balance.Target.BOSS_POWER_ATK_MAX - 1.0) * ramp
        }
        val base = min(atkCap, raw)
        if (floor < Balance.Target.BOSS_POWER_RAMP_END ||
            floor >= Balance.Target.ENDGAME_FINAL_FLOOR ||
            raw <= Balance.Target.BOSS_POWER_ATK_HIGH_KNEE
        ) {
            return base
        }
        val span = Balance.Target.BOSS_POWER_ATK_HIGH_REF -
            Balance.Target.BOSS_POWER_ATK_HIGH_KNEE
        val t = ((raw - Balance.Target.BOSS_POWER_ATK_HIGH_KNEE) / span)
            .coerceIn(0.0, 1.0)
        val extended = atkCap +
            (Balance.Target.BOSS_POWER_ATK_HIGH_MAX - atkCap) * t
        return max(base, extended)
    }

    private fun bossPowerMetrics(
        state: GameState,
        rule: BiomeRule,
        s: Stats
    ): BossPowerMetrics {
        val floor = state.floor
        val powerRamp = powerRampFor(floor)
        val dpsRatio = preArcPlayerDps(state, boss = false) *
            (1.0 + s.bossDamage * 0.5) / referenceDps(floor, rule)
        val hpPowerFull = bossHpPowerFor(floor, dpsRatio, s.bossDamage)
        val hpPower = 1.0 + (hpPowerFull - 1.0) * powerRamp
        val ehpRatio = preArcPlayerEhp(state) / referenceEhp(floor, rule)
        val atkPower = bossAtkPowerFor(floor, ehpRatio)
        return BossPowerMetrics(dpsRatio, hpPower, atkPower)
    }

    /**
     * Aperçu déterministe du gardien courant pour l'interface (portail et
     * comparaison d'objets) : pas de modificateur aléatoire ni de tirage RNG.
     */
    fun previewGuardian(state: GameState): GuardianPreview {
        val floor = state.floor
        val rule = biomeRuleFor(floor)
        val ability = bossAbilityFor(bossFor(floor).name, floor)
        val weight = targetWeight(floor)
        val level = floor + Balance.Target.BOSS_LEVEL_OFFSET
        val earlyHp = earlyThreatMultiplier(floor, Balance.Target.EARLY_HP_MAX)
        val hpMult = rule.enemyHpMult * rule.bossHpMult
        val baseHp = Balance.MOB_HP_BASE + Balance.MOB_HP_PER_LEVEL * (level - 1)
        val targetHpBase = referenceDps(floor, rule) *
            Balance.Target.BOSS_TARGET_TTK * shieldFactor(ability.id) / hpMult
        var hp = lerp(baseHp * bossHpScale(floor), targetHpBase, weight)
        val s = statsOf(state)
        val power = bossPowerMetrics(state, rule, s)
        val finalHpMult =
            if (floor >= Balance.Target.ENDGAME_FINAL_FLOOR) Balance.Target.FINAL_BOSS_HP_MULT else 1.0
        val finalGearHp =
            if (floor >= Balance.Target.ENDGAME_FINAL_FLOOR) finalBossGearHp(state) else 1.0
        if (floor < Balance.Target.ENDGAME_FINAL_FLOOR) {
            hp *= power.hpPower
        }
        val pity = state.bossPity.coerceIn(0.0, Balance.Target.PITY_CAP)
        val maxHp = hp * hpMult * levelGapMultiplier(state) * earlyHp * finalHpMult *
            finalGearHp * (1.0 - pity) * arcHpMultiplier(floor)
        val effectiveHpPower = (if (floor >= Balance.Target.ENDGAME_FINAL_FLOOR) {
            finalGearHp
        } else {
            power.hpPower
        }).coerceAtLeast(1e-6)
        val dps = playerDps(state, boss = true).coerceAtLeast(1.0)
        return GuardianPreview(
            floor = floor,
            maxHp = maxHp,
            baseHp = maxHp / effectiveHpPower,
            hpPower = effectiveHpPower,
            atkPower = power.atkPower,
            dpsRatio = power.dpsRatio,
            estimatedTtk = maxHp / dps,
            effectiveDps = dps
        )
    }

    /** Impact effectif d'un équipement candidat sur les stats, l'EHP et le TTK gardien. */
    fun previewItemImpact(state: GameState, candidate: Item): ItemImpact {
        val before = statsOf(state)
        val afterState = state.copy(
            equipment = state.equipment.filter { it.slot != candidate.slot } + candidate
        )
        val after = statsOf(afterState)
        val beforeGuardian = previewGuardian(state)
        val afterGuardian = previewGuardian(afterState)
        fun ehp(s: Stats): Double =
            s.maxHp / ((1.0 - s.damageReduction) * (1.0 + s.damageTaken))
        val warnings = buildList {
            if (before.crit >= Balance.Target.CRIT_CAP - 1e-6 &&
                (candidate.critPct > 0 || candidate.effect == "precision")
            ) {
                add("crit")
            }
            if (before.vit >= Balance.Target.VIT_CAP - 1e-6 && candidate.vitPct > 0) {
                add("vit")
            }
            if (before.bossDamage >= Balance.Target.BOSS_DAMAGE_CAP - 1e-6 &&
                candidate.effect == "chasse"
            ) {
                add("boss_damage")
            }
            if (before.critDamage >= Balance.Target.CRIT_DAMAGE_CAP - 1e-6 &&
                candidate.effect == "frenesie"
            ) {
                add("crit_damage")
            }
            if (before.lifesteal >= Balance.Target.LIFESTEAL_CAP - 1e-6 &&
                candidate.effect == "vampirisme"
            ) {
                add("lifesteal")
            }
            if (before.damageReduction >= Balance.Target.DAMAGE_REDUCTION_CAP - 1e-6 &&
                candidate.effect == "rempart"
            ) {
                add("damage_reduction")
            }
        }
        return ItemImpact(
            before = before,
            after = after,
            guardianTtkBefore = beforeGuardian.estimatedTtk,
            guardianTtkAfter = afterGuardian.estimatedTtk,
            ehpBefore = ehp(before),
            ehpAfter = ehp(after),
            capWarnings = warnings
        )
    }

    private fun makeBoss(state: GameState): FightData {
        val t = bossFor(state.floor)
        val ability = bossAbilityFor(t.name, state.floor)
        val rule = biomeRuleFor(state.floor)
        val gapMult = levelGapMultiplier(state)
        val earlyHp = earlyThreatMultiplier(state.floor, Balance.Target.EARLY_HP_MAX)
        val earlyAtk = earlyThreatMultiplier(state.floor, Balance.Target.EARLY_ATK_MAX)
        val level = state.floor + Balance.Target.BOSS_LEVEL_OFFSET
        val finalHpMult =
            if (state.floor >= Balance.Target.ENDGAME_FINAL_FLOOR) Balance.Target.FINAL_BOSS_HP_MULT else 1.0
        val finalAtkMult =
            if (state.floor >= Balance.Target.ENDGAME_FINAL_FLOOR) Balance.Target.FINAL_BOSS_ATK_MULT else 1.0
        val finalGearHp =
            if (state.floor >= Balance.Target.ENDGAME_FINAL_FLOOR) finalBossGearHp(state) else 1.0
        val hpMult = rule.enemyHpMult * rule.bossHpMult
        val atkMult = rule.enemyAtkMult * rule.bossAtkMult
        val weight = targetWeight(state.floor)
        val baseHp = Balance.MOB_HP_BASE + Balance.MOB_HP_PER_LEVEL * (level - 1)
        val baseAtk = Balance.MOB_ATK_BASE + Balance.MOB_ATK_PER_LEVEL * (level - 1)
        val targetHpBase = referenceDps(state.floor, rule) *
            Balance.Target.BOSS_TARGET_TTK * shieldFactor(ability.id) / hpMult
        val targetAtkBase = referenceEhp(state.floor, rule) / bossAtkDivisor(ability.id) / atkMult
        var hp = lerp(baseHp * bossHpScale(state.floor), targetHpBase, weight)
        var atk = lerp(baseAtk * bossAtkScale(state.floor), targetAtkBase, weight)
        // Le gardien suit la puissance effective du héros via la courbe à deux
        // pentes (voir bossHpPowerFor) ; le `chasse` n'entre qu'à moitié dans
        // le ratio, donc +50 % de dégâts gardiens garde un avantage net.
        val s = statsOf(state)
        val power = bossPowerMetrics(state, rule, s)
        val hpPower = power.hpPower
        val atkPower = power.atkPower
        // Le boss final 500 a son propre scaling de PV (`finalBossGearHp`) ;
        // on lui applique quand même le scaling d'ATQ sur l'EHP du héros.
        if (state.floor < Balance.Target.ENDGAME_FINAL_FLOOR) {
            hp *= hpPower
        }
        atk *= atkPower
        var interval = Balance.MOB_INTERVAL_MS.toLong()
        val modifier = bossModifierPool(ability.id).random(rnd)
        when (modifier) {
            "rapide" -> interval = Balance.BOSS_MOD_FAST_INTERVAL_MS.toLong()
            "blinde" -> hp *= Balance.BOSS_MOD_BLINDED_HP
            "berserk" -> atk *= Balance.BOSS_MOD_BERSERK_ATK
            "regenerant" -> hp *= Balance.BOSS_MOD_REGEN_HP
            "voleur" -> atk *= Balance.BOSS_MOD_THIEF_ATK
        }
        val suffix = when (modifier) {
            "rapide" -> " · RAPIDE"
            "blinde" -> " · BLINDÉ"
            "berserk" -> " · BERSERK"
            "regenerant" -> " · RÉGÉNÉRANT"
            "voleur" -> " · VOLEUR"
            else -> ""
        }
        val reward = min(Balance.REWARD_BOSS_CAP, sqrt(depthMultiplier(state.floor, boss = true)))
        val pity = state.bossPity.coerceIn(0.0, Balance.Target.PITY_CAP)
        val finalEnemyMaxHp = hp * hpMult * gapMult * earlyHp * finalHpMult * finalGearHp *
            (1.0 - pity) * arcHpMultiplier(state.floor)
        val finalEnemyAtk = atk * atkMult * gapMult * earlyAtk * finalAtkMult *
            (1.0 - pity) * arcAtkMultiplier(state.floor)
        val effectiveHpPower = (if (state.floor >= Balance.Target.ENDGAME_FINAL_FLOOR) {
            finalGearHp
        } else {
            hpPower
        }).coerceAtLeast(1e-6)
        val estimatedTtk = finalEnemyMaxHp /
            playerDps(state, boss = true).coerceAtLeast(1.0)
        return FightData(
            enemyName = t.name + suffix,
            enemyIcon = t.icon,
            enemyId = t.id,
            enemyLevel = level,
            enemyHp = finalEnemyMaxHp,
            enemyMaxHp = finalEnemyMaxHp,
            enemyAtk = finalEnemyAtk,
            bossDpsRatio = power.dpsRatio,
            bossHpPower = effectiveHpPower,
            bossAtkPower = power.atkPower,
            bossBaseHp = finalEnemyMaxHp / effectiveHpPower,
            bossEstimatedTtk = estimatedTtk,
            enemyIntervalMs = (interval * rule.enemyIntervalMult).roundToLong(),
            gold = (12 * (6 + 3 * level) * reward).roundToInt(),
            xp = bossXpReward(level, state.floor, state.level),
            isBoss = true,
            ability = ability.id,
            abilityLabel = ability.label,
            specialMs = Balance.BOSS_ABILITY_FIRST_MS,
            modifier = when (modifier) {
                "rapide" -> "RAPIDE"
                "blinde" -> "BLINDÉ"
                "berserk" -> "BERSERK"
                "regenerant" -> "RÉGÉNÉRANT"
                "voleur" -> "VOLEUR"
                else -> ""
            }
        )
    }

    private fun makeFarm(state: GameState): FightData {
        val easy = mobPoolFor(state.floor).easy
        val t = pickMob(easy, rnd)
        val rule = biomeRuleFor(state.floor)
        val level = max(1, state.floor - Balance.FARM_LEVEL_OFFSET)
        val earlyHp = earlyThreatMultiplier(state.floor, Balance.Target.EARLY_HP_MAX)
        val earlyAtk = earlyThreatMultiplier(state.floor, Balance.Target.EARLY_ATK_MAX)
        val hp = (Balance.MOB_HP_BASE + Balance.MOB_HP_PER_LEVEL * (level - 1)) *
            Balance.FARM_HP_MULT * rule.enemyHpMult * levelGapMultiplier(state) * earlyHp *
            t.hpMult
        val atk = (Balance.MOB_ATK_BASE + Balance.MOB_ATK_PER_LEVEL * (level - 1)) *
            Balance.FARM_ATK_MULT * rule.enemyAtkMult * levelGapMultiplier(state) * earlyAtk *
            t.atkMult
        return FightData(
            enemyName = t.name,
            enemyIcon = t.icon,
            enemyId = t.id,
            enemyLevel = level,
            enemyHp = hp,
            enemyMaxHp = hp,
            enemyAtk = atk,
            enemyIntervalMs = (Balance.MOB_INTERVAL_MS * rule.enemyIntervalMult * t.intervalMult).roundToLong(),
            gold = ((6 + 3 * level) * 0.5).roundToInt(),
            xp = (mobXpReward(level, state.floor, state.level, false) * Balance.FARM_XP_MULT).roundToInt(),
            farm = true,
            tier = "farm"
        )
    }

    private fun tickFight(state: GameState, dtMs: Double) {
        val f = state.fight ?: run { state.mode = "walk"; return }
        // Le heal cut réduit le débit du vol de vie, pas seulement le soin
        // par coup : sinon le budget se remplit toujours à 3 %/s et le débit
        // reste identique.
        val lifestealCap = statsOf(state).maxHp *
            Balance.Target.LIFESTEAL_PER_SECOND_CAP *
            (1.0 - f.healCut.coerceIn(0.0, 0.9))
        f.lifestealBudget = min(
            lifestealCap,
            f.lifestealBudget + lifestealCap * dtMs / 1000.0
        )
        if (f.spellEffectMs > 0.0) {
            f.spellEffectMs = (f.spellEffectMs - dtMs).coerceAtLeast(0.0)
        }
        if (f.smiteMs > 0.0) {
            f.smiteMs = (f.smiteMs - dtMs).coerceAtLeast(0.0)
            if (f.smiteMs <= 0.0) {
                victory(state, f)
            }
            return
        }
        val frozen = f.freezeMs > 0.0
        if (frozen) {
            f.freezeMs = (f.freezeMs - dtMs).coerceAtLeast(0.0)
        }
        f.heroTimerMs -= dtMs
        if (!frozen) {
            f.enemyTimerMs -= dtMs
            f.specialMs -= dtMs
            f.shieldMs = (f.shieldMs - dtMs).coerceAtLeast(0.0)
        }
        f.elapsedMs += dtMs
        f.abilityFlashMs = (f.abilityFlashMs - dtMs).coerceAtLeast(0.0)
        if (f.healLockMs > 0.0) {
            f.healLockMs = (f.healLockMs - dtMs).coerceAtLeast(0.0)
        }
        if (f.burstPending && !frozen) {
            f.burstDelayMs -= dtMs
            if (f.burstDelayMs <= 0.0) {
                f.burstPending = false
                f.burstAtMs = f.elapsedMs
                val s = statsOf(state)
                val dmg = s.maxHp * f.burstPct *
                    (1.0 - s.damageReduction * 0.5) *
                    (1.0 + s.damageTaken)
                state.hp -= dmg
                f.damageTaken += dmg
                f.burstDamage += dmg
                f.healLockMs = max(
                    f.healLockMs,
                    Balance.Target.BOSS_HEAL_LOCK_MS * pressureRampFor(state.floor)
                )
                f.abilityFlashMs = 1_400.0
                recordHit(state, dmg.roundToInt().coerceAtLeast(1), false, onEnemy = false)
                state.journal = addJournal(
                    state,
                    "${f.enemyName} — onde de choc (${dmg.roundToInt()} PV)",
                    "bad"
                )
                if (state.hp <= 0.0) {
                    defeat(state, f)
                    return
                }
            }
        }

        val chapterBoss = state.floor == 100
        val finalBoss = state.floor >= Balance.Target.ENDGAME_FINAL_FLOOR
        val pressureRamp = pressureRampFor(state.floor)
        if (f.isBoss && !f.phase2 && !chapterBoss &&
            state.floor < Balance.Target.ENDGAME_FINAL_FLOOR &&
            f.enemyHp < f.enemyMaxHp * Balance.BOSS_PHASE_THRESHOLD
        ) {
            f.phase2 = true
            state.journal = addJournal(state, "Le gardien entre en phase 2", "bad")
        }
        if (f.isBoss && !f.farm && !f.pressureTriggered &&
            pressureRamp > 0.0 &&
            f.enemyHp < f.enemyMaxHp * Balance.Target.BOSS_PRESSURE_THRESHOLD
        ) {
            f.pressureTriggered = true
            f.pressureAtMs = f.elapsedMs
            f.healCut = Balance.Target.BOSS_PRESSURE_HEAL_CUT * pressureRamp
            f.enemyAtk *= 1.0 +
                (Balance.Target.BOSS_PRESSURE_ATK_MULT - 1.0) * pressureRamp
            f.lifestealBudget = min(
                f.lifestealBudget,
                statsOf(state).maxHp * Balance.Target.LIFESTEAL_PER_SECOND_CAP *
                    (1.0 - f.healCut)
            )
            f.burstPending = true
            f.burstDelayMs = Balance.Target.BOSS_BURST_DELAY_MS
            f.burstPct = Balance.Target.BOSS_PRESSURE_BURST_1 * pressureRamp
            f.abilityFlashMs = 1_400.0
            state.journal = addJournal(
                state,
                "${f.enemyName} oppresse : soins -${(f.healCut * 100).roundToInt()} %, onde de choc imminente",
                "bad"
            )
        } else if (f.isBoss && !f.farm && f.pressureTriggered && !f.pressureStage2 &&
            f.enemyHp < f.enemyMaxHp * Balance.Target.BOSS_PRESSURE_STAGE2_THRESHOLD
        ) {
            f.pressureStage2 = true
            f.pressureStage2AtMs = f.elapsedMs
            f.healCut = Balance.Target.BOSS_PRESSURE_STAGE2_HEAL_CUT * pressureRamp
            // Le boss final gagne le heal cut du palier 2, mais pas l'ATQ
            // supplémentaire : on cherche la tension, pas l'exécution.
            if (state.floor < Balance.Target.ENDGAME_FINAL_FLOOR) {
                f.enemyAtk *= 1.0 +
                    (Balance.Target.BOSS_PRESSURE_STAGE2_ATK_MULT - 1.0) * pressureRamp
            }
            f.lifestealBudget = min(
                f.lifestealBudget,
                statsOf(state).maxHp * Balance.Target.LIFESTEAL_PER_SECOND_CAP *
                    (1.0 - f.healCut)
            )
            f.burstPending = true
            f.burstDelayMs = Balance.Target.BOSS_BURST_DELAY_MS
            f.burstPct = Balance.Target.BOSS_PRESSURE_BURST_2 * pressureRamp
            f.abilityFlashMs = 1_400.0
            state.journal = addJournal(
                state,
                "${f.enemyName} serre l'étau : soins -${(f.healCut * 100).roundToInt()} %, onde de choc imminente",
                "bad"
            )
        }
        if (f.isBoss && (finalBoss || chapterBoss)) {
            if (f.finalPhase == 0 && f.enemyHp < f.enemyMaxHp * 0.66) {
                f.finalPhase = 1
                if (finalBoss) {
                    f.enemyAtk *= 1.08
                    f.specialMs = min(f.specialMs, 2_500.0)
                } else if (chapterBoss) {
                    f.enemyAtk *= 1.15
                }
                f.abilityFlashMs = 1_400.0
                state.journal = addJournal(
                    state,
                    "${f.enemyName} fissure le Trône — sa garde s'embrase",
                    "bad"
                )
            } else if (f.finalPhase == 1 && f.enemyHp < f.enemyMaxHp * 0.33) {
                f.finalPhase = 2
                if (finalBoss) {
                    f.enemyAtk *= 1.12
                    f.specialMs = min(f.specialMs, 1_500.0)
                } else if (chapterBoss) {
                    f.enemyAtk *= 1.15
                }
                f.abilityFlashMs = 1_400.0
                state.journal = addJournal(
                    state,
                    "${f.enemyName} brûle ses derniers serments — phase finale",
                    "bad"
                )
            }
        }
        if (f.isBoss && f.modifier == "RÉGÉNÉRANT" && f.enemyHp < f.enemyMaxHp) {
            f.enemyHp = min(
                f.enemyMaxHp,
                f.enemyHp + f.enemyMaxHp * Balance.BOSS_REGEN_RATE * dtMs / 1000.0
            )
        }
        if (f.isBoss && !frozen && f.specialMs <= 0.0) {
            triggerBossAbility(state, f)
            if (state.fight == null) return
            f.specialMs = if (f.ability == "shield") {
                Balance.Target.SHIELD_PERIOD_MS
            } else when {
                f.finalPhase >= 2 -> 5_800.0
                f.finalPhase == 1 -> 6_500.0
                else -> Balance.Target.BOSS_ABILITY_INTERVAL_MS
            }
        }

        if (f.heroTimerMs <= 0) {
            heroAttack(state, f)
            if (state.fight == null) return
            f.heroTimerMs = heroIntervalMs(state)
        }
        if (!frozen && f.enemyTimerMs <= 0) {
            enemyAttack(state, f)
            if (state.fight == null) return
            f.enemyTimerMs = f.enemyIntervalMs.toDouble()
        }
    }

    /**
     * Rampe linéaire 0 → 1 entre le palier 1 et `end`, puis 1.
     * Le boss final 500 n'utilise pas la rampe de puissance générique
     * (il a son propre scaling), mais `pressureRampFor` lui applique
     * la pression pleine.
     */
    private fun bossRamp(floor: Int, end: Int): Double {
        if (floor >= Balance.Target.ENDGAME_FINAL_FLOOR) return 0.0
        if (end <= 1) return 1.0
        return ((floor - 1).toDouble() / (end - 1)).coerceIn(0.0, 1.0)
    }

    internal fun pressureRampFor(floor: Int): Double =
        if (floor >= Balance.Target.ENDGAME_FINAL_FLOOR) {
            1.0
        } else {
            bossRamp(floor, Balance.Target.BOSS_PRESSURE_RAMP_END)
        }

    internal fun powerRampFor(floor: Int): Double =
        bossRamp(floor, Balance.Target.BOSS_POWER_RAMP_END)

    private fun bossEnrage(f: FightData): Double {
        if (!f.isBoss) return 1.0
        val after = Balance.Target.BOSS_ENRAGE_AFTER_MS
        if (f.elapsedMs < after) return 1.0
        val steps = ((f.elapsedMs - after) / Balance.BOSS_ENRAGE_STEP_MS).toInt() + 1
        return 1.0 + min(Balance.Target.BOSS_ENRAGE_CAP, steps * Balance.Target.BOSS_ENRAGE_STEP)
    }

    private fun triggerBossAbility(state: GameState, f: FightData) {
        val s = statsOf(state)
        fun damage(multiplier: Double): Double {
            val raw = f.enemyAtk * multiplier * bossEnrage(f) * (0.9 + rnd.nextDouble() * 0.1)
            val dmg = raw * (1.0 - s.damageReduction) * (1.0 + s.damageTaken)
            state.hp -= dmg
            f.damageTaken += dmg
            return dmg
        }
        when (f.ability) {
            "slam" -> damage(2.4)
            "edit" -> {
                f.shieldMs = 2_500.0
                damage(0.9)
                state.ferveur = max(0, state.ferveur - 6)
            }
            "serment" -> {
                val dmg = damage(1.5)
                f.enemyHp = min(
                    f.enemyMaxHp,
                    f.enemyHp + dmg * 0.5 + f.enemyMaxHp * 0.01
                )
                state.ferveur = max(0, state.ferveur - 8)
            }
            "jugement", "verdict" -> when (f.finalPhase) {
                0 -> damage(2.0)
                1 -> {
                    damage(1.5)
                    state.ferveur = max(0, state.ferveur - 8)
                }
                else -> {
                    damage(1.8)
                    state.ferveur = max(0, state.ferveur - 12)
                    f.enemyHp = min(f.enemyMaxHp, f.enemyHp + f.enemyMaxHp * 0.015)
                }
            }
            "drain" -> {
                val dmg = damage(1.5)
                f.enemyHp = min(f.enemyMaxHp, f.enemyHp + dmg * 0.8)
            }
            "regen" -> f.enemyHp = min(f.enemyMaxHp, f.enemyHp + f.enemyMaxHp * 0.07)
            "shield" -> f.shieldMs = Balance.Target.SHIELD_DURATION_MS
            "breath" -> {
                damage(2.0)
                addBuff(state, "vulnerable", 0.15, 6_000, "GIVRE")
            }
            "roots" -> {
                damage(1.2)
                addBuff(state, "vit", -0.25, 5_000, "RACINES")
            }
            "acid" -> {
                damage(1.4)
                addBuff(state, "vulnerable", 0.15, 6_000, "ACIDE")
            }
            "pressure" -> {
                damage(1.65)
                state.ferveur = max(0, state.ferveur - 10)
            }
            "rupture" -> {
                damage(2.3)
                state.ferveur = max(0, state.ferveur - 20)
                f.enemyHp = min(f.enemyMaxHp, f.enemyHp + f.enemyMaxHp * 0.03)
            }
            else -> damage(1.8)
        }
        f.abilityFlashMs = 1_400.0
        f.healLockMs = max(
            f.healLockMs,
            Balance.Target.BOSS_HEAL_LOCK_MS * pressureRampFor(state.floor)
        )
        state.journal = addJournal(
            state,
            "${f.enemyName} · ${f.abilityLabel} (soins passifs verrouillés 3 s)",
            "alert"
        )
        if (state.hp <= 0) defeat(state, f)
    }

    internal fun heroIntervalMs(state: GameState): Double {
        val s = statsOf(state)
        return (1000.0 / (s.vit * (1.0 + 0.004 * state.ferveur)))
            .coerceAtLeast(Balance.Target.HERO_MIN_INTERVAL_MS)
    }

    /** Conserve les derniers coups pour que l'interface puisse les afficher. */
    private fun recordHit(
        state: GameState,
        damage: Int,
        crit: Boolean,
        onEnemy: Boolean
    ) {
        val seq = state.hitSeq + 1L
        state.hitSeq = seq
        state.recentHits = (state.recentHits + HitEvent(
            seq = seq,
            damage = damage,
            crit = crit,
            onEnemy = onEnemy,
            at = System.currentTimeMillis()
        )).takeLast(4)
    }

    private fun heroAttack(state: GameState, f: FightData) {
        val s = statsOf(state)
        f.heroHits++
        var atk = s.atk
        var dmg = atk * (0.9 + rnd.nextDouble() * 0.2)
        if (f.isBoss) dmg *= 1.0 + s.bossDamage
        val critChance = ((s.crit + state.ferveur * 0.02) / 100.0)
            .coerceAtMost(Balance.Target.CRIT_CAP / 100.0)
        val crit = rnd.nextDouble() < critChance
        f.lastCrit = crit
        if (crit) dmg *= 1.6 + s.critDamage
        if (f.shieldMs > 0.0) dmg *= 1.0 - Balance.Target.SHIELD_REDUCTION
        f.enemyHp -= dmg
        recordHit(state, dmg.roundToInt().coerceAtLeast(1), crit, onEnemy = true)
        if (s.lifesteal > 0.0 && f.healLockMs <= 0.0) {
            val before = state.hp
            val heal = min(dmg * s.lifesteal, f.lifestealBudget)
            if (heal > 0.0) {
                state.hp = min(s.maxHp.toDouble(), state.hp + heal)
                val actual = (state.hp - before).coerceAtLeast(0.0)
                f.lifestealBudget = (f.lifestealBudget - actual).coerceAtLeast(0.0)
                f.healLifesteal += actual
            }
        }
        if (f.enemyHp <= 0) victory(state, f)
    }

    private fun enemyAttack(state: GameState, f: FightData) {
        val s = statsOf(state)
        f.enemyHits++
        var dmg = f.enemyAtk * bossEnrage(f) * (0.9 + rnd.nextDouble() * 0.1)
        dmg *= (1.0 - s.damageReduction) * (1.0 + s.damageTaken)
        state.hp -= dmg
        f.damageTaken += dmg
        recordHit(state, dmg.roundToInt().coerceAtLeast(1), crit = false, onEnemy = false)
        if (f.isBoss && f.modifier == "VOLEUR") {
            val stolen = max(1, (dmg * 0.5).roundToInt())
            state.gold = max(0, state.gold - stolen)
        }
        if (state.hp <= 0) {
            if (f.farm) {
                state.hp = 1.0
            } else {
                defeat(state, f)
                return
            }
        }
        val rationThreshold = autoRationThresholdFor(state.floor)
        if (!f.usedRation &&
            !f.farm &&
            state.hp < s.maxHp * rationThreshold &&
            state.rations > 0
        ) {
            f.usedRation = true
            state.rations--
            state.floorsNoRation = 0

            val before = state.hp
            val pressureRation = if (f.healCut > 0.0) {
                val ramp = pressureRampFor(state.floor)
                1.0 - (1.0 - Balance.Target.AUTO_RATION_PRESSURE_MULT) * ramp
            } else {
                1.0
            }
            val heal = s.maxHp * Balance.Target.AUTO_RATION_HEAL * pressureRation
            state.hp = min(s.maxHp.toDouble(), state.hp + heal)
            f.healRation += (state.hp - before).coerceAtLeast(0.0)
            state.journal = addJournal(state, "Ration consommée (+${heal.roundToInt()} PV)", "neutral")
        }
    }

    internal fun victory(state: GameState, f: FightData) {
        if (f.hunt && state.annexActive != null) {
            resolveAnnexVictory(state, f)
            return
        }
        if (f.hunt) {
            val h = state.hunt
            recordHuntKill(state, f, h)
            state.fight = null
            state.hunt = null
            state.mode = (h?.returnMode ?: "walk").ifBlank { "walk" }
            state.lastFightWon = true
            state.huntResult = huntResult(state, f, h, "won")
            state.journal = addJournal(
                state,
                "Chasse · ${f.enemyName} vaincu · PV ${hpPercent(state)} %",
                "good"
            )
            return
        }
        state.lastFightWon = true
        recordCombat(state, f, win = true)
        val earned = goldGain(state, f.gold)
        state.gold += earned
        state.goldEarned += earned
        state.goldEarnedToday += earned
        val hpAtVictory = state.hp
        val maxHpAtVictory = statsOf(state).maxHp.toDouble()
        val levelAtVictory = state.level
        gainXp(state, f.xp)
        state.fight = null
        val clearedFloor = state.floor
        val killedId = if (f.isBoss) {
            bossFor(clearedFloor).id
        } else {
            f.enemyId.ifBlank {
                allMobTemplates().firstOrNull { it.name == f.enemyName }?.id
                    ?: f.enemyIcon.substringAfterLast('/').substringBeforeLast('.')
            }
        }
        recordKill(state, killedId)
        if (f.elite && !f.isBoss && !f.hunt) {
            state.elitesKilled++
            state.elitesToday++
        }
        val baseLevel = (f.enemyLevel - if (f.elite) 2 else 0).coerceAtLeast(1)
        if (f.isBoss) {
            if (state.bossFirstSeen[killedId] == null) {
                state.bossFirstSeen = state.bossFirstSeen + (
                    killedId to FirstSeen(
                        biomeKey = biomeKeyFor(clearedFloor),
                        floor = clearedFloor,
                        tier = "boss",
                        level = f.enemyLevel
                    )
                    )
            }
        } else if (state.firstSeen[killedId] == null) {
            state.firstSeen = state.firstSeen + (
                killedId to FirstSeen(
                    biomeKey = biomeKeyFor(clearedFloor),
                    floor = clearedFloor,
                    tier = f.tier,
                    level = baseLevel
                )
                )
            state.creaturesDiscoveredToday++
        }

        if (f.isBoss) {
            val baseBoss = killedId
            val firstBossVictory = (state.bossKills[baseBoss] ?: 0) == 0
            val bossTemplate = bossFor(clearedFloor)
            val discoveredBefore = state.discoveredItems.toSet()
            var summaryFarmRewardCap = false
            var summaryShards = 0
            var summaryRations = 0
            var summaryShardsCapped = false
            var summaryRationsCapped = false
            var summaryItem: Item? = null
            var summaryItemToStash = false
            var summaryItemNew = false
            var summaryConsumables: Map<String, Int> = emptyMap()
            var summaryMilestoneFloor = 0
            var summaryMilestoneGold = 0
            var summaryMilestoneShards = 0
            var summaryEnding = false
            state.bosses++
            state.bossesToday++
            val bossMaxHp = maxHpAtVictory
            if (hpAtVictory < bossMaxHp * 0.05) state.bossWinLowHp++
            if (f.potionsUsed.isEmpty()) state.bossWinNoPotion++
            if (!f.usedRation) state.bossWinNoRation++
            if (f.potionsUsed.isEmpty() && !f.usedRation) state.bossWinNoConsumable++
            if (levelAtVictory <= f.enemyLevel - 5) state.bossWinUnderlevel++
            if (f.elapsedMs < 10_000.0) state.bossWinUnder10s = true
            if (state.equipment.none { it.slot == "weapon" }) state.bossWinNoWeapon = true
            if (hpAtVictory <= 1.0) state.oneHpWin = true
            state.telemetry.bossWins++
            state.telemetry.bossWinsByFloor = state.telemetry.bossWinsByFloor + (
                clearedFloor to ((state.telemetry.bossWinsByFloor[clearedFloor] ?: 0) + 1)
                )
            if ((state.telemetry.bossAttempts[clearedFloor] ?: 0) == 1) {
                state.telemetry.bossFirstTryFloors =
                    state.telemetry.bossFirstTryFloors + clearedFloor
            }
            state.bossKills = state.bossKills + (
                baseBoss to ((state.bossKills[baseBoss] ?: 0) + 1)
                )
            state.bossBlessing = 0.0
            state.bossPity = 0.0
            state.pendingBoss = null
            state.mode = "walk"
            state.distance = 0.0
            state.nextFight = 10
            if (state.holdFloor) {
                val canReward = state.farmBossesToday < Balance.Target.FARM_BOSS_REWARD_CAP
                if (canReward) {
                    state.farmBossesToday++
                    val beforeShards = state.shards
                    val beforeRations = state.rations
                    state.shards = min(MAX_SHARDS, state.shards + Balance.Target.HOLD_FLOOR_SHARDS)
                    state.rations = min(MAX_RATIONS, state.rations + Balance.Target.HOLD_FLOOR_RATIONS)
                    summaryShards = state.shards - beforeShards
                    summaryRations = state.rations - beforeRations
                    summaryShardsCapped = summaryShards < Balance.Target.HOLD_FLOOR_SHARDS
                    summaryRationsCapped = summaryRations < Balance.Target.HOLD_FLOOR_RATIONS
                } else {
                    summaryFarmRewardCap = true
                }
                val item = grantBossLoot(state, clearedFloor)
                summaryItem = item
                summaryItemToStash = state.inventory.none { it.id == item.id }
                summaryItemNew = discoveryNameOf(item).let { it.isNotBlank() && it !in discoveredBefore }
                summaryConsumables = dropConsumables(state, "boss")
                state.journal = addJournal(
                    state,
                    if (canReward) {
                        "${f.enemyName} vaincu — palier $clearedFloor conservé (farm) · " +
                            "+${Balance.Target.HOLD_FLOOR_SHARDS} éclat, " +
                            "+${Balance.Target.HOLD_FLOOR_RATIONS} ration"
                    } else {
                        "${f.enemyName} vaincu — palier $clearedFloor conservé (farm) · " +
                            "récompenses de farm du jour épuisées"
                    },
                    "good"
                )
            } else {
                val noLoot = f.smiteWin
                if (!noLoot) {
                    val beforeShards = state.shards
                    val beforeRations = state.rations
                    state.shards = min(MAX_SHARDS, state.shards + Balance.BOSS_SHARDS)
                    state.rations = min(MAX_RATIONS, state.rations + Balance.Target.BOSS_RATIONS)
                    summaryShards = state.shards - beforeShards
                    summaryRations = state.rations - beforeRations
                    summaryShardsCapped = summaryShards < Balance.BOSS_SHARDS
                    summaryRationsCapped = summaryRations < Balance.Target.BOSS_RATIONS
                }
                state.floor++
                state.floorsGainedToday++
                state.floorsSinceRetreat++
                state.floorsNoPotion++
                state.floorsNoRation++
                if (!noLoot) {
                    val item = grantBossLoot(state, state.floor)
                    summaryItem = item
                    summaryItemToStash = state.inventory.none { it.id == item.id }
                    summaryItemNew = discoveryNameOf(item).let { it.isNotBlank() && it !in discoveredBefore }
                    summaryConsumables = dropConsumables(state, "boss")
                    state.journal = addJournal(state, "${f.enemyName} vaincu — palier ${state.floor}", "good")
                } else {
                    state.journal = addJournal(
                        state,
                        "${f.enemyName} foudroyé — palier ${state.floor} · aucun butin (Châtiment)",
                        "good"
                    )
                }
                if (clearedFloor == Balance.Target.ENDGAME_FINAL_FLOOR && !state.endingSeen) {
                    state.endingSeen = true
                    state.endingPending = true
                    summaryEnding = true
                    addLegend(state, "Le Trône est brisé — L'Âme Première est tombée")
                    state.journal = addJournal(
                        state,
                        "Fin du sentier — le Trône est brisé · mode sans fin débloqué",
                        "good"
                    )
                }
                if (clearedFloor == 100) {
                    val text = "Le Seuil est franchi — Chapitre II"
                    if (state.legend.none { it.text == text }) {
                        addLegend(state, text)
                        state.journal = addJournal(state, text, "good")
                    }
                }
                if (clearedFloor % 10 == 0 && !noLoot) {
                    val beforeShards = state.shards
                    state.shards = min(MAX_SHARDS, state.shards + Balance.MILESTONE_SHARDS)
                    summaryMilestoneFloor = clearedFloor
                    summaryMilestoneShards = state.shards - beforeShards
                    val milestoneGold = flatReward(50, clearedFloor)
                    summaryMilestoneGold = milestoneGold
                    state.gold += milestoneGold
                    state.goldEarned += milestoneGold
                    state.goldEarnedToday += milestoneGold
                    addLegend(state, "Jalon · palier $clearedFloor — ${titleFor(state.floor)}")
                    state.journal = addJournal(
                        state,
                        "Jalon · palier $clearedFloor franchi — ${titleFor(state.floor)} · " +
                            "+${Balance.MILESTONE_SHARDS} éclats, +$milestoneGold or",
                        "good"
                    )
                }
            }
            state.guardianVictoryQueue = state.guardianVictoryQueue + GuardianVictorySummary(
                id = System.nanoTime(),
                bossId = baseBoss,
                bossName = bossTemplate.name,
                bossIcon = bossTemplate.icon.ifBlank { f.enemyIcon },
                clearedFloor = clearedFloor,
                resultingFloor = state.floor,
                bossLevel = f.enemyLevel,
                modifier = f.modifier,
                smited = f.smiteWin,
                farm = state.holdFloor,
                farmRewardCapReached = summaryFarmRewardCap,
                gold = earned,
                xp = f.xp,
                levelBefore = levelAtVictory,
                levelAfter = state.level,
                shards = summaryShards,
                rations = summaryRations,
                shardsCapped = summaryShardsCapped,
                rationsCapped = summaryRationsCapped,
                item = summaryItem,
                itemToStash = summaryItemToStash,
                itemNew = summaryItemNew,
                consumables = summaryConsumables,
                milestoneFloor = summaryMilestoneFloor,
                milestoneGold = summaryMilestoneGold,
                milestoneShards = summaryMilestoneShards,
                firstVictory = firstBossVictory,
                ending = summaryEnding,
                seq = nextEventSeq(state)
            )
            checkOaths(state)
            val maxHp = statsOf(state).maxHp.toDouble()
            val cappedHp = maxHp * Balance.Target.BOSS_VICTORY_HP_CAP
            if (state.hp > cappedHp) {
                state.hp = cappedHp
                state.journal = addJournal(
                    state,
                    "Après le gardien, la récupération est plafonnée à " +
                        "${(Balance.Target.BOSS_VICTORY_HP_CAP * 100).roundToInt()} % des PV",
                    "neutral"
                )
            }
            state.tenacity = TenacityState(stacks = 0, floor = state.floor)
        } else if (f.farm) {
            state.farmKills++
            val s = statsOf(state)
            val beforeHeal = state.hp
            state.hp = min(s.maxHp.toDouble(), state.hp + s.maxHp * Balance.Target.FARM_HEAL_RATIO)
            val healed = (state.hp - beforeHeal).roundToInt().coerceAtLeast(0)
            state.journal = addJournal(
                state,
                "Farm · ${f.enemyName} vaincu · +$healed PV",
                "good"
            )
            if (state.farmKills >= 3) {
                state.mode = "walk"
                state.nextFight = ((state.distance / 10).toInt() + 1) * 10
                state.farmKills = 0
                state.journal = addJournal(state, "Fin du repli — le sentier reprend", "neutral")
            } else {
                state.mode = "farmWait"
                state.farmWaitMs = 900.0
            }
        } else {
            state.mode = "walk"
            state.nextFight += 10
            state.telemetry.normalWins++
            state.journal = addJournal(state, "${f.enemyName} vaincu · +$earned or", "good")
            dropConsumables(state, "mob")
            if (rnd.nextDouble() < Balance.Target.MOB_RATION_CHANCE) {
                state.rations = min(MAX_RATIONS, state.rations + 1)
            }
            if (f.elite) {
                state.rations = min(
                    MAX_RATIONS,
                    state.rations + Balance.Target.ELITE_RATION_GUARANTEED
                )
                if (rnd.nextDouble() < Balance.ELITE_SHARD_CHANCE) {
                    state.shards = min(MAX_SHARDS, state.shards + 1)
                }
            }
            if (rnd.nextDouble() < Balance.CHEST_CHANCE) spawnChest(state)
            state.mobsSinceRare++
            if (state.mobsSinceRare >= Balance.Target.LOOT_PITY_RARE_KILLS) {
                state.mobsSinceRare = 0
                addLoot(state, lootItem(state, state.floor, "rare"))
                state.journal = addJournal(state, "Butin garanti — objet rare après 5 victoires", "good")
            }
        }
    }

    private fun defeat(state: GameState, f: FightData) {
        if (f.hunt) {
            val h = state.hunt
            val maxHp = statsOf(state).maxHp.toDouble()
            state.hp = max(1.0, min(f.startHp, maxHp * Balance.DEFEAT_HP_RATIO))
            state.fight = null
            state.hunt = null
            state.mode = (h?.returnMode ?: "walk").ifBlank { "walk" }
            state.lastFightWon = false
            if (state.annexActive != null) {
                cancelAnnex(state)
                state.journal = addJournal(state, "Annexe échouée", "bad")
                return
            }
            state.huntResult = huntResult(state, f, h, "lost")
            state.journal = addJournal(
                state,
                "Chasse · ${f.enemyName} vous a repoussé · PV ${hpPercent(state)} %",
                "bad"
            )
            return
        }
        state.lastFightWon = false
        recordCombat(state, f, win = false)
        state.fight = null
        state.retreats++
        state.floorsSinceRetreat = 0

        state.distance = max(0.0, floor((state.distance - 20.0) / 10.0) * 10.0)
        state.nextFight = (state.distance + 10).toInt()
        val retreatXp = if (f.xp > 0) {
            max(1, (f.xp * Balance.Target.DEFEAT_XP_RATIO).roundToInt())
        } else {
            0
        }
        if (retreatXp > 0) gainXp(state, retreatXp)
        if (state.tenacity.floor != state.floor) {
            state.tenacity = TenacityState(stacks = 0, floor = state.floor)
        }
        state.tenacity.stacks = min(5, state.tenacity.stacks + 1)
        state.telemetry.tenacityMax = max(state.telemetry.tenacityMax, state.tenacity.stacks)
        state.hp = statsOf(state).maxHp * Balance.DEFEAT_HP_RATIO
        state.mode = "farmWait"
        state.farmKills = 0
        state.farmWaitMs = 800.0
        if (f.isBoss) {
            state.bossPity = min(
                Balance.Target.PITY_CAP,
                state.bossPity + Balance.Target.PITY_HP_STEP
            )
            state.pendingBoss = null
        }
        val xpText = if (retreatXp > 0) " · +$retreatXp XP" else ""
        state.journal = addJournal(
            state,
            "Défaite — repli de 20 m dans la zone de farm$xpText",
            "bad"
        )
        state.journal = addJournal(
            state,
            "Ténacité +${state.tenacity.stacks * 5} % (${state.tenacity.stacks}/5)",
            "good"
        )
    }

    private fun gainXp(state: GameState, amount: Int) {
        state.xp += amount
        var guard = 0
        while (state.xp >= xpNext(state.level) && guard < 8) {
            state.xp -= xpNext(state.level)
            state.level++
            val s = statsOf(state)
            state.hp = min(s.maxHp.toDouble(), state.hp + s.maxHp * Balance.LEVEL_UP_HEAL)
            state.journal = addJournal(state, "Niveau ${state.level} atteint", "good")
            recordLevel(state, s)
            guard++
        }
    }

    private fun tickChest(state: GameState, dtMs: Double) {
        val c = state.chest ?: run { state.mode = "walk"; return }
        if (state.stepBank <= 0) return
        val used = min(state.stepBank, 55.0 * dtMs / 1000.0)
        state.stepBank -= used
        c.progress = min(c.quota.toDouble(), c.progress + used)
        if (c.progress >= c.quota) openChest(state, c)
    }

    fun forceChest(state: GameState): Boolean {
        if (state.chest == null || state.mode != "walk") return false
        state.mode = "chest"
        return true
    }

    fun stopForcing(state: GameState) {
        if (state.mode == "chest") {
            state.mode = "walk"
        }
    }

    private fun openChest(state: GameState, c: ChestData) {
        val baseGold = if (c.goldMax > c.goldMin) rnd.nextInt(c.goldMin, c.goldMax + 1) else c.goldMin
        val gold = flatReward(baseGold, state.floor)
        state.gold += gold
        state.goldEarned += gold
        state.goldEarnedToday += gold
        state.chestFlashGold = gold
        state.rations = min(MAX_RATIONS, state.rations + Balance.Target.CHEST_RATIONS)
        state.shards = min(MAX_SHARDS, state.shards + 2)
        state.chestsToday++
        state.chestsOpened++
        addLoot(state, lootItem(state, state.floor, c.rarity))
        val extra = when (c.type) {
            "bois" -> 1
            "fer" -> rnd.nextInt(1, 3)
            else -> rnd.nextInt(2, 4)
        }
        dropConsumables(state, "chest", extra)
        state.chest = state.chestQueue.firstOrNull()
        if (state.chestQueue.isNotEmpty()) state.chestQueue = state.chestQueue.drop(1)
        state.mode = "walk"
        state.journal = addJournal(state, "Coffre forcé · +$gold or", "good")
        checkOaths(state)
    }

    fun spawnChest(state: GameState): Boolean {
        val pending = (if (state.chest != null) 1 else 0) + state.chestQueue.size
        if (pending >= MAX_PENDING_CHESTS) return false
        val r = rnd.nextDouble()
        val type = when {
            r < 0.60 -> "bois"
            r < 0.90 -> "fer"
            else -> "runique"
        }
        val expires = System.currentTimeMillis() + CHEST_LIFETIME_MS
        val seq = nextEventSeq(state)
        val chest = when (type) {
            "bois" -> ChestData("bois", 150, goldMin = 40, goldMax = 80, rarity = "uncommon", expiresAt = expires, seq = seq)
            "fer" -> ChestData("fer", 400, goldMin = 130, goldMax = 220, rarity = "rare", expiresAt = expires, seq = seq)
            else -> ChestData("runique", 900, goldMin = 380, goldMax = 550, rarity = "epic", expiresAt = expires, seq = seq)
        }
        if (state.chest == null) {
            state.chest = chest
        } else {
            state.chestQueue = state.chestQueue + chest
        }
        return true
    }

    fun expireChests(state: GameState, now: Long = System.currentTimeMillis()) {
        val current = state.chest
        if (current != null && current.expiresAt in 1..now) {
            state.chest = null
            state.journal = addJournal(state, "${chestTypeLabel(current.type)} disparu après 24 h", "bad")
            if (state.mode == "chest") state.mode = "walk"
        }
        if (state.chestQueue.any { it.expiresAt in 1..now }) {
            val expired = state.chestQueue.filter { it.expiresAt in 1..now }
            expired.forEach {
                state.journal = addJournal(state, "${chestTypeLabel(it.type)} disparu après 24 h", "bad")
            }
            state.chestQueue = state.chestQueue.filter { it.expiresAt !in 1..now }
        }
        if (state.chest == null && state.chestQueue.isNotEmpty()) {
            state.chest = state.chestQueue.first()
            state.chestQueue = state.chestQueue.drop(1)
            if (state.mode == "chest") state.mode = "walk"
        }
    }

    fun buyUpgrade(state: GameState, key: String): Boolean {
        val level = upgradeLevel(state, key)
        if (level >= campUpgradeMaxLevel(state, key)) return false
        val cost = upgradeCost(key, level, state.floor)
        if (state.gold < cost) return false
        val oldMax = statsOf(state).maxHp
        state.gold -= cost
        state.goldSpentToday += cost
        state.campInvested += cost
        when (key) {
            "blade" -> state.upgrades.blade++
            "breath" -> state.upgrades.breath++
            "swift" -> state.upgrades.swift++
        }
        val newMax = statsOf(state).maxHp
        state.hp = state.hp * newMax / oldMax
        state.hp = min(state.hp, newMax.toDouble())
        state.journal = addJournal(state, "${upgradeName(key)} niveau ${upgradeLevel(state, key)}", "good")
        return true
    }

    fun bossRerollCost(state: GameState): Int = 200 + 30 * state.floor

    /**
     * Relance le modificateur du gardien affiché au portail. Une fois par
     * portail, coût en or indexé sur le palier. Conserve la capacité et la pitié.
     */
    fun rerollBossModifier(state: GameState): Boolean {
        if (state.mode != "gate" || state.pendingBoss == null || state.bossRerolled) return false
        val cost = bossRerollCost(state)
        if (state.gold < cost) return false
        state.gold -= cost
        state.goldSpentToday += cost
        state.bossRerolled = true
        state.pendingBoss = makeBoss(state)
        state.journal = addJournal(state, "Modificateur du gardien relancé · -$cost or", "neutral")
        return true
    }

    /** Prix d'un consommable au marchand de camp, indexé sur l'or d'un mob. */
    fun campConsumablePrice(state: GameState, id: String): Int {
        val (base, fraction) = when (id) {
            "potion_soin" -> 60 to 0.15
            "ecorce_fer" -> 90 to 0.20
            "potion_force" -> 120 to 0.25
            "elixir_veilleur" -> 200 to 0.40
            else -> return 0
        }
        val raw = max(base.toDouble(), fraction * normalMobGold(state.floor))
        return (ceil(raw / 5.0) * 5).toInt()
    }

    fun buyCampConsumable(state: GameState, id: String, auto: Boolean = false): Boolean {
        val price = campConsumablePrice(state, id)
        if (price <= 0 || state.gold < price) return false
        val name = consumableById(id)?.name ?: id
        state.gold -= price
        state.goldSpentToday += price
        val dayStat = dayTelemetryFor(state)
        dayStat.goldSpentConsumables += price
        storeDayTelemetry(state, dayStat)
        addConsumable(state, id)
        state.journal = addJournal(
            state,
            if (auto) "Achat auto · $name ×1 · −$price or"
            else "$name acheté au camp (+$price or)",
            "neutral"
        )
        return true
    }

    fun campRespecRefund(state: GameState): Int {
        val invested = if (state.campInvested > 0) {
            state.campInvested
        } else {
            listOf("blade", "breath", "swift").sumOf { key ->
                (0 until upgradeLevel(state, key)).sumOf { level ->
                    upgradeCost(key, level, state.floor)
                }
            }
        }
        return (invested * 0.70).roundToInt()
    }

    /** Rembourse 70 % du camp et remet les trois améliorations à zéro. */
    fun respecCamp(state: GameState): Int {
        val levels = state.upgrades.blade + state.upgrades.breath + state.upgrades.swift
        if (levels <= 0) return 0
        val refund = campRespecRefund(state)
        state.gold += refund
        state.upgrades = Upgrades()
        state.campInvested = 0
        val newMax = statsOf(state).maxHp
        state.hp = min(state.hp, newMax.toDouble())
        state.journal = addJournal(state, "Camp remis à zéro · +$refund or remboursés", "neutral")
        return refund
    }

    /**
     * Vrai si équiper [item] remplacerait un objet actuellement équipé et
     * verrouillé dans le même emplacement. L'interface s'en sert pour demander
     * une confirmation manuelle ; l'auto-optimisation, elle, ne remplace jamais
     * un emplacement verrouillé.
     */
    fun equipWouldReplaceLocked(state: GameState, item: Item): Boolean {
        if (item.slot.isBlank()) return false
        val current = state.equipment.firstOrNull { it.slot == item.slot } ?: return false
        return current.id != item.id && current.locked
    }

    fun equipItem(state: GameState, itemId: String): Boolean {
        val item = state.inventory.firstOrNull { it.id == itemId } ?: return false
        if (!item.identified || item.locked) return false
        val previous = state.equipment.firstOrNull { it.slot == item.slot }
        swapEquipment(state, item, previous)
        state.journal = addJournal(state, "${item.name} équipé", "good")
        return true
    }

    private data class EquipMove(
        val replacements: List<Item>,
        val score: BuildScore,
        val itemLevel: Int,
        val idKey: String
    )

    private fun isBetterEquipMove(a: EquipMove, b: EquipMove): Boolean {
        val eps = 1e-12
        if (a.score.utility > b.score.utility + eps) return true
        if (a.score.utility < b.score.utility - eps) return false
        if (a.score.survival > b.score.survival + eps) return true
        if (a.score.survival < b.score.survival - eps) return false
        if (a.score.maxHp != b.score.maxHp) return a.score.maxHp > b.score.maxHp
        if (a.score.bossDps > b.score.bossDps + eps) return true
        if (a.score.bossDps < b.score.bossDps - eps) return false
        if (a.itemLevel != b.itemLevel) return a.itemLevel > b.itemLevel
        return a.idKey < b.idKey
    }

    private fun equipmentWithReplacements(
        equipment: List<Item>,
        replacements: List<Item>
    ): List<Item> = equipment.filter { current ->
        replacements.none { it.slot == current.slot }
    } + replacements

    private fun slotLockedForAuto(state: GameState, slot: String, skipSlots: Set<String>): Boolean {
        if (slot in skipSlots) return true
        val current = state.equipment.firstOrNull { it.slot == slot }
        // Un objet équipé verrouillé protège tout l'emplacement, que ce soit
        // pour « Équiper le meilleur » ou pour l'auto-optimisation.
        if (current?.locked == true) return true
        if (slot == "hands" && current != null && isShield(current)) return true
        return false
    }

    private fun autoItemEligible(item: Item, slot: String): Boolean =
        item.slot == slot && item.identified && !item.locked &&
            !(slot == "hands" && isShield(item))

    private fun formatDelta(old: Double, new: Double): String {
        if (old <= 0.0) return "0,0"
        val pct = (new / old - 1.0) * 100.0
        val sign = if (pct >= 0.0) "+" else "−"
        val abs = kotlin.math.abs(pct)
        return "$sign${"%.1f".format(abs).replace('.', ',')}"
    }

    private fun candidateBuildUtility(
        state: GameState,
        item: Item,
        utilityCache: MutableMap<String, Double>? = null
    ): Double {
        utilityCache?.get(item.id)?.let { return it }
        val equipment = equipmentWithReplacements(state.equipment, listOf(item))
        val utility = evaluateBuild(state, equipment).utility
        utilityCache?.put(item.id, utility)
        return utility
    }

    private fun bestPieceByUtility(
        state: GameState,
        items: List<Item>,
        utilityCache: MutableMap<String, Double>? = null
    ): Item {
        var best = items.first()
        var bestUtility = candidateBuildUtility(state, best, utilityCache)
        for (item in items.drop(1)) {
            val utility = candidateBuildUtility(state, item, utilityCache)
            if (utility > bestUtility + 1e-12 ||
                (kotlin.math.abs(utility - bestUtility) <= 1e-12 && item.id < best.id)
            ) {
                best = item
                bestUtility = utility
            }
        }
        return best
    }

    /**
     * Meilleure pièce au score de build, départagée par le score de tri puis
     * l'identifiant — utilisé par la gestion manuelle des doublons de sets.
     */
    private fun bestPieceByBuildScore(
        state: GameState,
        items: List<Item>,
        utilityCache: MutableMap<String, Double>? = null
    ): Item {
        var best = items.first()
        var bestUtility = candidateBuildUtility(state, best, utilityCache)
        var bestScore = itemScore(best)
        for (item in items.drop(1)) {
            val utility = candidateBuildUtility(state, item, utilityCache)
            val score = itemScore(item)
            val better = when {
                utility > bestUtility + 1e-12 -> true
                utility < bestUtility - 1e-12 -> false
                score > bestScore -> true
                score < bestScore -> false
                else -> item.id < best.id
            }
            if (better) {
                best = item
                bestUtility = utility
                bestScore = score
            }
        }
        return best
    }

    /**
     * Compare le build complet (stats résultantes, caps, sets, valeur marginale)
     * et applique les meilleurs remplacements, y compris les paires de set.
     * Retourne le nombre de pièces remplacées.
     */
    fun equipBest(state: GameState, skipSlots: Set<String> = emptySet()): Int {
        val oldMax = statsOf(state).maxHp
        var changes = 0
        var movesApplied = 0
        val slots = listOf("weapon", "head", "body", "hands", "feet", "talisman")
        while (movesApplied < 12) {
            val currentScore = evaluateBuild(state, state.equipment)
            var bestMove: EquipMove? = null
            fun consider(move: EquipMove) {
                if (bestMove == null || isBetterEquipMove(move, bestMove!!)) {
                    bestMove = move
                }
            }

            // Remplacements simples.
            for (slot in slots) {
                if (slotLockedForAuto(state, slot, skipSlots)) continue
                val candidates = state.inventory
                    .filter { autoItemEligible(it, slot) }
                for (candidate in candidates) {
                    val equipment = equipmentWithReplacements(state.equipment, listOf(candidate))
                    consider(
                        EquipMove(
                            replacements = listOf(candidate),
                            score = evaluateBuild(state, equipment),
                            itemLevel = candidate.level,
                            idKey = candidate.id
                        )
                    )
                }
            }

            // Paires de pièces d'un même set dans l'inventaire (aucune des deux
            // n'est encore équipée) : le bonus de set dès 2 pièces doit pouvoir
            // rendre la paire gagnante.
            val setGroups = state.inventory
                .filter { it.identified && !it.locked && it.setName.isNotBlank() }
                .filter { item -> !slotLockedForAuto(state, item.slot, skipSlots) && autoItemEligible(item, item.slot) }
                .groupBy { it.setName }
            for ((_, group) in setGroups) {
                if (group.size < 2) continue
                for (i in 0 until group.size - 1) {
                    for (j in i + 1 until group.size) {
                        val first = group[i]
                        val second = group[j]
                        if (first.slot == second.slot) continue
                        val equipment = equipmentWithReplacements(
                            state.equipment,
                            listOf(first, second)
                        )
                        val ids = listOf(first.id, second.id).sorted().joinToString("+")
                        consider(
                            EquipMove(
                                replacements = listOf(first, second),
                                score = evaluateBuild(state, equipment),
                                itemLevel = first.level + second.level,
                                idKey = ids
                            )
                        )
                    }
                }
            }

            val move = bestMove ?: break
            if (move.score.utility <= currentScore.utility * 1.001 + 1e-12) break

            val oldEquipment = state.equipment
            val oldBySlot = move.replacements.mapNotNull { replacement ->
                oldEquipment.firstOrNull { it.slot == replacement.slot }
            }
            val replacedSlots = move.replacements.map { it.slot }.toSet()
            val replacedIds = move.replacements.map { it.id }.toSet()
            state.equipment = oldEquipment.filter { it.slot !in replacedSlots } + move.replacements
            state.inventory = state.inventory.filter { it.id !in replacedIds } + oldBySlot
            changes += move.replacements.size
            movesApplied++

            val oldNames = oldBySlot.joinToString(" + ") { it.name }.ifBlank { "vide" }
            val newNames = move.replacements.joinToString(" + ") { it.name }
            val slotsLabel = move.replacements.joinToString(" + ") { it.slot }
            val message = "Équipement optimisé · $slotsLabel : $oldNames → $newNames · " +
                "DPS gardien ${formatDelta(currentScore.bossDps, move.score.bossDps)} %, " +
                "survie ${formatDelta(currentScore.survival, move.score.survival)} %"
            state.journal = addJournal(state, message, "good")
        }
        if (changes > 0) {
            val newMax = statsOf(state).maxHp
            state.hp = (state.hp * newMax / oldMax).coerceIn(1.0, newMax.toDouble())
        }
        return changes
    }

    /**
     * Optimisation automatique idempotente : identification, fusions de doublons
     * non-set, forge avec réserves, camp, équipement et ouverture de coffre.
     * Ne dépense jamais sous les réserves et ne touche pas aux objets verrouillés.
     */
    fun autoOptimize(
        state: GameState,
        policy: AutoOptimizePolicy = AutoOptimizePolicy()
    ): AutoOptimizeResult {
        if (!policy.enabled) return AutoOptimizeResult()
        var identifications = 0
        var upgrades = 0
        var campBuys = 0
        var equips = 0
        var chests = 0
        var heals = 0
        var consumableBuys = 0
        var rerolls = 0

        if (state.stash.isNotEmpty() && state.stash.size <= freeInventorySlots(state)) {
            withdrawStash(state)
        }

        var guard = 0
        while (guard < 3) {
            val item = state.inventory.firstOrNull { !it.identified } ?: break
            if (state.shards <= policy.reserveShards) break
            if (!identifyItem(state, item.id)) break
            identifications++
            guard++
        }

        val fusionPass = autoFuseWithStash(state, policy.maxFusions)
        val fusions = fusionPass.fusions
        val stashOut = fusionPass.stashOut
        val stashIn = fusionPass.stashIn
        val stashRestored = fusionPass.stashRestored

        guard = 0
        while (upgrades < policy.maxUpgrades && guard < 20) {
            var acted = false
            for (slot in listOf("weapon", "body", "head", "hands", "feet", "talisman")) {
                val item = state.equipment.firstOrNull { it.slot == slot } ?: continue
                if (isMaxLevel(item)) continue
                val cost = upgradeCost(item)
                if (state.gold < cost + policy.reserveGold) continue
                if (state.shards <= policy.reserveShards) continue
                if (upgradeItem(state, item.id)) {
                    upgrades++
                    acted = true
                    break
                }
            }
            if (!acted) break
            guard++
        }

        guard = 0
        while (campBuys < policy.maxCampBuys && guard < 10) {
            var acted = false
            for (key in listOf("blade", "breath", "swift")) {
                val level = upgradeLevel(state, key)
                if (level >= campUpgradeMaxLevel(state, key)) continue
                val cost = upgradeCost(key, level, state.floor)
                if (state.gold < cost * 3) continue
                if (buyUpgrade(state, key)) {
                    campBuys++
                    acted = true
                    break
                }
            }
            if (!acted) break
            guard++
        }

        if (policy.autoHeal) {
            val reserve = autoConsumableReserve(state, policy.reserveGold)
            for ((id, target) in AUTO_HEAL_TARGETS) {
                val stock = state.consumables[id] ?: 0
                if (stock >= target) continue
                val price = campConsumablePrice(state, id)
                if (price <= 0 || state.gold - price < reserve) continue
                if (buyCampConsumable(state, id, auto = true)) consumableBuys++
            }
        }

        if (state.mode == "gate" && !state.bossRerolled) {
            val badModifier = state.pendingBoss?.modifier in setOf("RÉGÉNÉRANT", "BERSERK")
            if (badModifier) {
                val cost = bossRerollCost(state)
                val reserve = autoConsumableReserve(state, policy.reserveGold)
                if (state.gold - cost >= reserve && rerollBossModifier(state)) {
                    rerolls++
                }
            }
        }

        equips = equipBest(state, policy.skipEquipSlots)

        if (policy.autoHeal) {
            var maxHp = statsOf(state).maxHp
            if (state.hp < 0.80 * maxHp) {
                repeat(Balance.Target.FREE_REST_PER_DAY) { if (freeRest(state)) heals++ }
            }
            var healGuard = 0
            maxHp = statsOf(state).maxHp
            while (state.hp < 0.75 * maxHp && state.rations > 0 && healGuard < 2) {
                if (!rest(state)) break
                heals++
                healGuard++
                maxHp = statsOf(state).maxHp
            }
        }

        if (policy.openChests &&
            state.chest != null &&
            state.mode == "walk" &&
            state.distance < GATE_METERS - 0.5 &&
            state.stepBank > 0.0 &&
            forceChest(state)
        ) {
            chests++
        }

        state.telemetry.autoFusions += fusions
        state.telemetry.autoUpgrades += upgrades
        state.telemetry.autoCampBuys += campBuys
        state.telemetry.autoChests += chests
        state.telemetry.autoHeals += heals
        state.telemetry.autoConsumableBuys += consumableBuys
        state.telemetry.autoRerolls += rerolls

        return AutoOptimizeResult(
            identifications = identifications,
            fusions = fusions,
            upgrades = upgrades,
            campBuys = campBuys,
            equips = equips,
            chests = chests,
            heals = heals,
            consumableBuys = consumableBuys,
            stashOut = stashOut,
            stashIn = stashIn,
            stashRestored = stashRestored
        )
    }

    private const val AUTO_FUSION_STASH_LIMIT = 500
    private val AUTO_FUSION_RARITIES = setOf("common", "uncommon", "rare", "epic")
    private val AUTO_FUSION_RARITY_RANK = mapOf(
        "common" to 0,
        "uncommon" to 1,
        "rare" to 2,
        "epic" to 3
    )
    private val AUTO_FUSION_SLOT_ORDER = listOf("weapon", "head", "body", "hands", "feet", "talisman")

    private data class AutoFusionPlan(
        val slot: String,
        val rarity: String,
        val shield: Boolean,
        val poolSize: Int,
        val protectedIds: Set<String>,
        val chosenId: String,
        val trioIds: List<String>,
        val withdrawIds: List<String>
    )

    private data class AutoFusionPassResult(
        val fusions: Int,
        val stashOut: Int,
        val stashIn: Int,
        val stashRestored: Int
    )

    private fun autoFusionEligible(item: Item): Boolean =
        item.identified && !item.locked && item.setName.isBlank() &&
            item.rarity in AUTO_FUSION_RARITIES

    private fun autoFusionSlotRank(slot: String): Int =
        AUTO_FUSION_SLOT_ORDER.indexOf(slot).let { if (it >= 0) it else AUTO_FUSION_SLOT_ORDER.size }

    private data class FusionBatchOutcome(
        val fusions: Int,
        val producedByRarity: Map<String, Int>,
        val stashOut: Int,
        val stashIn: Int,
        val stashRestored: Int,
        val lastFused: Item? = null
    )

    /**
     * Fusionne les groupes éligibles de l'inventaire et, si nécessaire, du coffre.
     * Les objets du coffre peuvent être repris pour compléter un trio après avoir
     * déplacé au coffre le strict minimum d'objets non protégés ; les objets ainsi
     * déplacés sont restaurés en fin de passage s'il reste de la place.
     */
    private fun applyFusionPlans(
        state: GameState,
        maxFusions: Int,
        planBuilder: (GameState, MutableMap<String, Double>) -> List<AutoFusionPlan>,
        guardLimit: Int = 20,
        extraProtectedIdsProvider: ((GameState, MutableMap<String, Double>) -> Set<String>)? = null,
        routeStashOnlyToStash: Boolean = false,
        random: Random = rnd
    ): FusionBatchOutcome {
        val utilityCache = mutableMapOf<String, Double>()
        var fusions = 0
        var stashOut = 0
        var stashIn = 0
        var stashRestored = 0
        var lastFused: Item? = null
        val producedByRarity = mutableMapOf<String, Int>()
        val movedOutIds = LinkedHashSet<String>()
        var guard = 0
        while (fusions < maxFusions && guard < guardLimit) {
            val plans = planBuilder(state, utilityCache)
            if (plans.isEmpty()) break
            val protectedSlotIds = protectedInventorySlotIds(state, utilityCache)
            val protectedGroupIds = plans.flatMapTo(mutableSetOf()) { it.protectedIds }
            val extraProtected = extraProtectedIdsProvider?.invoke(state, utilityCache) ?: emptySet()
            var acted = false
            for (plan in plans) {
                val needed = (plan.withdrawIds.size - freeInventorySlots(state)).coerceAtLeast(0)
                val outgoing = selectStashOutgoingIds(
                    state,
                    plan,
                    protectedSlotIds + extraProtected,
                    protectedGroupIds + extraProtected,
                    needed,
                    utilityCache
                ) ?: continue
                for (id in outgoing) {
                    if (moveInventoryItemToStash(state, id)) {
                        stashOut++
                        movedOutIds += id
                    }
                }
                for (id in plan.withdrawIds) {
                    if (withdrawStashItem(state, id)) stashIn++
                }
                val trio = plan.trioIds.mapNotNull { id -> state.inventory.firstOrNull { it.id == id } }
                val chosen = trio.firstOrNull { it.id == plan.chosenId }
                if (trio.size == 3 && chosen != null) {
                    val fused = fuseChosen(
                        state,
                        chosen,
                        trio,
                        preferStash = routeStashOnlyToStash && plan.withdrawIds.size == 3 &&
                            plan.trioIds.none { it in movedOutIds },
                        random = random
                    )
                    lastFused = fused
                    fusions++
                    producedByRarity[fused.rarity] = (producedByRarity[fused.rarity] ?: 0) + 1
                }
                acted = true
                guard++
                break
            }
            if (!acted) break
        }

        val restorable = movedOutIds
            .mapNotNull { id -> state.stash.firstOrNull { it.id == id } }
            .sortedWith(
                compareByDescending<Item> { candidateBuildUtility(state, it, utilityCache) }
                    .thenByDescending { itemScore(it) }
                    .thenBy { it.id }
            )
        for (item in restorable) {
            if (freeInventorySlots(state) <= 0) break
            if (withdrawStashItem(state, item.id)) stashRestored++
        }

        return FusionBatchOutcome(
            fusions = fusions,
            producedByRarity = producedByRarity.toMap(),
            stashOut = stashOut,
            stashIn = stashIn,
            stashRestored = stashRestored,
            lastFused = lastFused
        )
    }

    private fun autoFuseWithStash(state: GameState, maxFusions: Int): AutoFusionPassResult {
        val outcome = applyFusionPlans(
            state = state,
            maxFusions = maxFusions,
            planBuilder = { s, cache -> buildAutoFusionPlans(s, cache) }
        )
        if (outcome.stashOut > 0 || outcome.stashIn > 0 || outcome.stashRestored > 0) {
            val parts = buildList {
                if (outcome.stashIn > 0) add("${outcome.stashIn} repris du coffre")
                if (outcome.stashOut > 0) add("${outcome.stashOut} déplacé(s) au coffre")
                if (outcome.stashRestored > 0) add("${outcome.stashRestored} restauré(s) en inventaire")
            }
            state.journal = addJournal(state, "Auto-fusion · ${parts.joinToString(", ")}", "neutral")
        }
        return AutoFusionPassResult(
            fusions = outcome.fusions,
            stashOut = outcome.stashOut,
            stashIn = outcome.stashIn,
            stashRestored = outcome.stashRestored
        )
    }

    private fun buildAutoFusionPlans(
        state: GameState,
        utilityCache: MutableMap<String, Double>? = null
    ): List<AutoFusionPlan> {
        val pool = state.inventory + state.stash
        val stashIds = state.stash.mapTo(mutableSetOf()) { it.id }
        return pool
            .filter { autoFusionEligible(it) }
            .groupBy { Triple(it.slot, it.rarity, it.slot == "hands" && isShield(it)) }
            .mapNotNull { (key, group) ->
                if (group.size < 3) return@mapNotNull null
                val protectedIds = if (group.size > 3) {
                    setOf(bestPieceByUtility(state, group, utilityCache).id)
                } else {
                    emptySet()
                }
                val eligible = group.filter { it.id !in protectedIds }
                val chosen = eligible.maxByOrNull { itemScore(it) } ?: return@mapNotNull null
                val others = eligible
                    .asSequence()
                    .filter { it.id != chosen.id }
                    .sortedByDescending { itemScore(it) }
                    .take(2)
                    .toList()
                if (others.size < 2) return@mapNotNull null
                val trioIds = (listOf(chosen) + others).map { it.id }
                AutoFusionPlan(
                    slot = key.first,
                    rarity = key.second,
                    shield = key.third,
                    poolSize = group.size,
                    protectedIds = protectedIds,
                    chosenId = chosen.id,
                    trioIds = trioIds,
                    withdrawIds = trioIds.filter { it in stashIds }
                )
            }
            .sortedWith(
                compareBy<AutoFusionPlan> { it.withdrawIds.size }
                    .thenByDescending { AUTO_FUSION_RARITY_RANK[it.rarity] ?: 0 }
                    .thenByDescending { it.poolSize }
                    .thenBy { autoFusionSlotRank(it.slot) }
                    .thenBy { it.shield }
                    .thenBy { it.trioIds.sorted().joinToString(",") }
            )
    }

    private fun protectedInventorySlotIds(
        state: GameState,
        utilityCache: MutableMap<String, Double>? = null
    ): Set<String> =
        state.inventory
            .filter { it.identified && it.slot.isNotBlank() }
            .groupBy { it.slot }
            .values
            .mapTo(mutableSetOf()) { bestPieceByUtility(state, it, utilityCache).id }

    private fun selectStashOutgoingIds(
        state: GameState,
        plan: AutoFusionPlan,
        protectedSlotIds: Set<String>,
        protectedGroupIds: Set<String>,
        needed: Int,
        utilityCache: MutableMap<String, Double>? = null
    ): List<String>? {
        if (needed <= 0) return emptyList()
        if (state.stash.size + needed > AUTO_FUSION_STASH_LIMIT) return null
        val trioIds = plan.trioIds.toSet()
        val candidates = state.inventory
            .filter {
                it.identified && !it.locked && it.rarity != "common" &&
                    it.id !in trioIds && it.id !in protectedSlotIds && it.id !in protectedGroupIds
            }
            .sortedWith(
                compareBy<Item> { candidateBuildUtility(state, it, utilityCache) }
                    .thenBy { itemScore(it) }
                    .thenBy { it.id }
            )
        if (candidates.size < needed) return null
        return candidates.take(needed).map { it.id }
    }

    private fun totalPoolValue(state: GameState): Long =
        state.inventory.sumOf { it.value.toLong() } + state.stash.sumOf { it.value.toLong() }

    /** Aperçu sans mutation de la fusion manuelle de tous les doublons éligibles. */
    fun previewManualFusion(state: GameState): StashFusionPreview {
        val inventoryBefore = state.inventory.size
        val stashBefore = state.stash.size
        val valueBefore = totalPoolValue(state)
        val copy = state.deepCopy()
        val outcome = applyFusionPlans(
            state = copy,
            maxFusions = Int.MAX_VALUE,
            planBuilder = { s, cache -> buildAutoFusionPlans(s, cache) },
            guardLimit = 2000,
            routeStashOnlyToStash = true,
            random = Random(0)
        )
        return StashFusionPreview(
            fusions = outcome.fusions,
            producedByRarity = outcome.producedByRarity,
            valueGained = totalPoolValue(copy) - valueBefore,
            inventoryBefore = inventoryBefore,
            inventoryAfter = copy.inventory.size,
            stashBefore = stashBefore,
            stashAfter = copy.stash.size
        )
    }

    /** Fusionne tous les doublons éligibles du pool inventaire + coffre. */
    fun fuseDuplicates(state: GameState): StashFusionPreview {
        val inventoryBefore = state.inventory.size
        val stashBefore = state.stash.size
        val valueBefore = totalPoolValue(state)
        val savedJournal = state.journal
        val outcome = applyFusionPlans(
            state = state,
            maxFusions = Int.MAX_VALUE,
            planBuilder = { s, cache -> buildAutoFusionPlans(s, cache) },
            guardLimit = 2000,
            routeStashOnlyToStash = true
        )
        state.journal = savedJournal
        val preview = StashFusionPreview(
            fusions = outcome.fusions,
            producedByRarity = outcome.producedByRarity,
            valueGained = totalPoolValue(state) - valueBefore,
            inventoryBefore = inventoryBefore,
            inventoryAfter = state.inventory.size,
            stashBefore = stashBefore,
            stashAfter = state.stash.size
        )
        if (preview.fusions > 0) {
            state.journal = addJournal(
                state,
                "Fusion groupée · ${preview.fusions} fusions · ${preview.legendaryProduced} légendaires · " +
                    "+${preview.valueGained} or de valeur",
                "good"
            )
        }
        return preview
    }

    /** Nombre de fusions enchaînées possibles (hors sets) pour un ensemble d'objets. */
    fun potentialAutoFusionCount(items: List<Item>): Int {
        val groups = mutableMapOf<Pair<String, Boolean>, MutableMap<String, Int>>()
        for (item in items) {
            if (!autoFusionEligible(item)) continue
            val key = item.slot to (item.slot == "hands" && isShield(item))
            val counts = groups.getOrPut(key) { mutableMapOf() }
            counts[item.rarity] = (counts[item.rarity] ?: 0) + 1
        }
        var total = 0
        val order = listOf("common", "uncommon", "rare", "epic")
        for (counts in groups.values) {
            for (rarity in order) {
                val count = counts[rarity] ?: 0
                val produced = count / 3
                total += produced
                if (rarity != "epic") {
                    val next = nextRarity(rarity)
                    counts[next] = (counts[next] ?: 0) + produced
                }
            }
        }
        return total
    }

    /** Groupe de fusion manuelle sur le pool inventaire + coffre. */
    fun fusionGroupWithStash(state: GameState, item: Item): List<Item> =
        (state.inventory + state.stash).filter {
            it.slot == item.slot && it.rarity == item.rarity && !it.locked && it.identified &&
                (it.slot != "hands" || isShield(it) == isShield(item))
        }

    /** Vrai si l'objet peut être fusionné avec le pool inventaire + coffre. */
    fun canFuseWithStash(state: GameState, item: Item): Boolean =
        !item.locked && item.identified &&
            state.equipment.none { it.id == item.id } &&
            fusionGroupWithStash(state, item).size >= 3

    fun fusionTrioCountWithStash(state: GameState, item: Item): Int =
        if (!item.locked && item.identified && state.equipment.none { it.id == item.id }) {
            fusionGroupWithStash(state, item).size / 3
        } else {
            0
        }

    private fun buildSingleFusionPlan(
        state: GameState,
        itemId: String,
        protectedIds: Set<String>
    ): List<AutoFusionPlan> {
        val item = (state.inventory + state.stash).firstOrNull { it.id == itemId } ?: return emptyList()
        if (!item.identified || item.locked || item.id in protectedIds) return emptyList()
        if (state.equipment.any { it.id == item.id }) return emptyList()
        val group = fusionGroupWithStash(state, item)
        val others = group
            .asSequence()
            .filter { it.id != item.id && it.id !in protectedIds }
            .sortedByDescending { itemScore(it) }
            .take(2)
            .toList()
        if (others.size < 2) return emptyList()
        val trio = listOf(item) + others
        val trioIds = trio.map { it.id }
        val stashIds = state.stash.mapTo(mutableSetOf()) { it.id }
        return listOf(
            AutoFusionPlan(
                slot = item.slot,
                rarity = item.rarity,
                shield = item.slot == "hands" && isShield(item),
                poolSize = group.size,
                protectedIds = protectedIds,
                chosenId = item.id,
                trioIds = trioIds,
                withdrawIds = trioIds.filter { it in stashIds }
            )
        )
    }

    /**
     * Fusion unitaire depuis la fiche d'un objet : l'objet ouvert fait partie
     * du trio, complété par les 2 meilleurs objets du pool inventaire + coffre.
     * L'inventaire plein est géré comme pour la fusion groupée (déplacement
     * temporaire puis restauration).
     */
    fun fuseItemWithStash(
        state: GameState,
        itemId: String,
        protectedIds: Set<String> = emptySet()
    ): Item? = applyFusionPlans(
        state = state,
        maxFusions = 1,
        planBuilder = { s, _ -> buildSingleFusionPlan(s, itemId, protectedIds) },
        guardLimit = 2,
        routeStashOnlyToStash = true
    ).lastFused

    /** Nombre de trios disponibles par identifiant d'objet dans le pool inventaire + coffre. */
    fun fusionTrioCountsWithStash(state: GameState): Map<String, Int> {
        val groups = (state.inventory + state.stash)
            .filter { it.identified && !it.locked }
            .groupBy { Triple(it.slot, it.rarity, it.slot == "hands" && isShield(it)) }
        val counts = mutableMapOf<String, Int>()
        for (group in groups.values) {
            val trios = group.size / 3
            if (trios > 0) group.forEach { counts[it.id] = trios }
        }
        return counts
    }

    private data class PurgePlan(
        val dismantled: List<Item>,
        val sold: List<Item>,
        val goldGained: Int,
        val dismantledGoldLost: Int,
        val shardsBefore: Int,
        val shardsAfter: Int
    )

    /**
     * Choisit le sous-ensemble d'objets à démonter qui maximise les éclats
     * réellement encaissés après plafond, puis minimise l'or de vente sacrifié.
     */
    private fun chooseDismantleItems(
        state: GameState,
        eligible: List<Item>,
        neededShards: Int
    ): List<Item> {
        if (neededShards <= 0 || eligible.isEmpty()) return emptyList()
        val items = eligible.sortedBy { it.id }
        val n = items.size
        val inf = Long.MAX_VALUE / 4
        val cost = Array(n + 1) { LongArray(neededShards + 1) { inf } }
        val from = Array(n + 1) { IntArray(neededShards + 1) { -1 } }
        val took = Array(n + 1) { BooleanArray(neededShards + 1) }
        cost[0][0] = 0L
        for (i in 0 until n) {
            val item = items[i]
            val yield = salvageShards(item.rarity)
            val price = itemSaleValue(item, state.floor).toLong()
            for (shards in 0..neededShards) {
                val base = cost[i][shards]
                if (base >= inf) continue
                if (base < cost[i + 1][shards]) {
                    cost[i + 1][shards] = base
                    from[i + 1][shards] = shards
                    took[i + 1][shards] = false
                }
                val nextShards = minOf(neededShards, shards + yield)
                val nextCost = base + price
                if (nextCost < cost[i + 1][nextShards]) {
                    cost[i + 1][nextShards] = nextCost
                    from[i + 1][nextShards] = shards
                    took[i + 1][nextShards] = true
                }
            }
        }
        var target = -1
        for (shards in neededShards downTo 0) {
            if (cost[n][shards] < inf) {
                target = shards
                break
            }
        }
        if (target <= 0) return emptyList()
        val chosen = mutableListOf<Item>()
        var shards = target
        for (i in n downTo 1) {
            val prev = from[i][shards]
            if (prev < 0) break
            if (took[i][shards]) chosen.add(items[i - 1])
            shards = prev
        }
        chosen.reverse()
        return chosen
    }

    private fun computePurgePlan(state: GameState, eligible: List<Item>): PurgePlan {
        val shardsBefore = state.shards
        val needed = (MAX_SHARDS - shardsBefore).coerceAtLeast(0)
        val dismantled = chooseDismantleItems(state, eligible, needed)
        val dismantledIds = dismantled.mapTo(mutableSetOf()) { it.id }
        val sold = eligible.filter { it.id !in dismantledIds }
        val goldGained = sold.sumOf { itemSaleValue(it, state.floor) }
        val dismantledGoldLost = dismantled.sumOf { itemSaleValue(it, state.floor) }
        val gained = minOf(needed, dismantled.sumOf { salvageShards(it.rarity) })
        val shardsAfter = minOf(MAX_SHARDS, shardsBefore + gained)
        return PurgePlan(
            dismantled = dismantled,
            sold = sold,
            goldGained = goldGained,
            dismantledGoldLost = dismantledGoldLost,
            shardsBefore = shardsBefore,
            shardsAfter = shardsAfter
        )
    }

    private fun applyPurgePlan(state: GameState, plan: PurgePlan) {
        val removeIds = (plan.dismantled.map { it.id } + plan.sold.map { it.id }).toSet()
        if (removeIds.isEmpty()) return
        state.stash = state.stash.filterNot { it.id in removeIds }
        state.gold += plan.goldGained
        state.shards = plan.shardsAfter
    }

    private data class PurgeEvaluation(
        val preview: StashPurgePreview,
        val plan: PurgePlan
    )

    private fun evaluateStashPurge(
        state: GameState,
        displayedIds: Set<String>?
    ): PurgeEvaluation {
        val displayed = if (displayedIds == null) {
            state.stash
        } else {
            state.stash.filter { it.id in displayedIds }
        }
        val eligible = displayed.filter { it.identified && !it.locked && it.setName.isBlank() }
        val plan = computePurgePlan(state, eligible)
        val preview = StashPurgePreview(
            displayedCount = displayed.size,
            eligibleCount = eligible.size,
            protectedSetCount = displayed.count {
                it.identified && !it.locked && it.setName.isNotBlank()
            },
            protectedLockedCount = displayed.count { it.identified && it.locked },
            protectedUnidentifiedCount = displayed.count { !it.identified },
            soldCount = plan.sold.size,
            dismantledCount = plan.dismantled.size,
            soldByRarity = plan.sold.groupingBy { it.rarity }.eachCount(),
            dismantledByRarity = plan.dismantled.groupingBy { it.rarity }.eachCount(),
            goldGained = plan.goldGained,
            dismantledGoldLost = plan.dismantledGoldLost,
            shardsBefore = plan.shardsBefore,
            shardsAfter = plan.shardsAfter,
            remainingFusions = potentialAutoFusionCount(displayed)
        )
        return PurgeEvaluation(preview, plan)
    }

    /** Aperçu sans mutation de la purge des objets affichés du coffre. */
    fun previewStashPurge(state: GameState, displayedIds: Set<String>? = null): StashPurgePreview =
        evaluateStashPurge(state, displayedIds).preview

    /** Vend / démonte les objets affichés du coffre puis journalise en une entrée. */
    fun purgeStash(state: GameState, displayedIds: Set<String>? = null): StashPurgePreview {
        val evaluation = evaluateStashPurge(state, displayedIds)
        applyPurgePlan(state, evaluation.plan)
        val preview = evaluation.preview
        if (preview.soldCount + preview.dismantledCount > 0) {
            state.journal = addJournal(
                state,
                "Coffre purgé · ${preview.soldCount} vendu(s) · ${preview.dismantledCount} démonté(s) · " +
                    "+${preview.goldGained} or · +${preview.shardsGained} éclat(s)",
                "neutral"
            )
        }
        return preview
    }

    private data class SetFusionGroup(
        val setName: String,
        val slot: String,
        val rarity: String,
        val shield: Boolean
    )

    private fun bestSetPieceIdsByKey(
        state: GameState,
        utilityCache: MutableMap<String, Double>? = null
    ): Map<Pair<String, String>, String> =
        (state.equipment + state.inventory + state.stash)
            .filter { it.identified && it.setName.isNotBlank() }
            .groupBy { it.setName to it.slot }
            .mapValues { (_, group) -> bestPieceByBuildScore(state, group, utilityCache).id }

    private fun buildSetDuplicateFusionPlans(
        state: GameState,
        utilityCache: MutableMap<String, Double>? = null
    ): List<AutoFusionPlan> {
        val bestIds = bestSetPieceIdsByKey(state, utilityCache).values.toSet()
        val stashIds = state.stash.mapTo(mutableSetOf()) { it.id }
        return (state.inventory + state.stash)
            .filter {
                it.identified && !it.locked && it.setName.isNotBlank() && it.id !in bestIds
            }
            .groupBy { SetFusionGroup(it.setName, it.slot, it.rarity, it.slot == "hands" && isShield(it)) }
            .mapNotNull { (key, group) ->
                if (group.size < 3) return@mapNotNull null
                val chosen = group.maxWithOrNull(
                    compareBy<Item> { itemScore(it) }.thenBy { it.id }
                ) ?: return@mapNotNull null
                val others = group
                    .asSequence()
                    .filter { it.id != chosen.id }
                    .sortedWith(compareByDescending<Item> { itemScore(it) }.thenBy { it.id })
                    .take(2)
                    .toList()
                if (others.size < 2) return@mapNotNull null
                val trioIds = (listOf(chosen) + others).map { it.id }
                AutoFusionPlan(
                    slot = key.slot,
                    rarity = key.rarity,
                    shield = key.shield,
                    poolSize = group.size,
                    protectedIds = emptySet(),
                    chosenId = chosen.id,
                    trioIds = trioIds,
                    withdrawIds = trioIds.filter { it in stashIds }
                )
            }
            .sortedWith(
                compareBy<AutoFusionPlan> { it.withdrawIds.size }
                    .thenByDescending { rarityRank(it.rarity) }
                    .thenByDescending { it.poolSize }
                    .thenBy { autoFusionSlotRank(it.slot) }
                    .thenBy { it.shield }
                    .thenBy { it.trioIds.sorted().joinToString(",") }
            )
    }

    /** Vrai si l'action « Doublons de sets » a au moins un doublon à fusionner ou à purger. */
    fun hasSetDuplicateWork(state: GameState): Boolean {
        val bestIds = bestSetPieceIdsByKey(state).values.toSet()
        val stashDuplicates = state.stash.any {
            it.identified && !it.locked && it.setName.isNotBlank() && it.id !in bestIds
        }
        if (stashDuplicates) return true
        return (state.inventory + state.stash)
            .filter {
                it.identified && !it.locked && it.setName.isNotBlank() && it.id !in bestIds
            }
            .groupBy { SetFusionGroup(it.setName, it.slot, it.rarity, it.slot == "hands" && isShield(it)) }
            .values
            .any { it.size >= 3 }
    }

    private fun executeSetDuplicates(
        state: GameState,
        random: Random = rnd
    ): SetDuplicatesPreview {
        val inventoryBefore = state.inventory.size
        val stashBefore = state.stash.size
        val valueBefore = totalPoolValue(state)
        val outcome = applyFusionPlans(
            state = state,
            maxFusions = Int.MAX_VALUE,
            planBuilder = { s, cache -> buildSetDuplicateFusionPlans(s, cache) },
            guardLimit = 2000,
            extraProtectedIdsProvider = { s, cache ->
                bestSetPieceIdsByKey(s, cache).values.toSet()
            },
            routeStashOnlyToStash = true,
            random = random
        )
        val fusionPreview = StashFusionPreview(
            fusions = outcome.fusions,
            producedByRarity = outcome.producedByRarity,
            valueGained = totalPoolValue(state) - valueBefore,
            inventoryBefore = inventoryBefore,
            inventoryAfter = state.inventory.size,
            stashBefore = stashBefore,
            stashAfter = state.stash.size
        )
        val bestIds = bestSetPieceIdsByKey(state).values.toSet()
        val duplicates = state.stash.filter {
            it.identified && !it.locked && it.setName.isNotBlank() && it.id !in bestIds
        }
        val plan = computePurgePlan(state, duplicates)
        val shardsBefore = state.shards
        applyPurgePlan(state, plan)
        return SetDuplicatesPreview(
            fusion = fusionPreview,
            soldCount = plan.sold.size,
            dismantledCount = plan.dismantled.size,
            soldByRarity = plan.sold.groupingBy { it.rarity }.eachCount(),
            dismantledByRarity = plan.dismantled.groupingBy { it.rarity }.eachCount(),
            goldGained = plan.goldGained,
            dismantledGoldLost = plan.dismantledGoldLost,
            shardsBefore = shardsBefore,
            shardsAfter = plan.shardsAfter
        )
    }

    /** Aperçu sans mutation de l'action dédiée aux doublons de sets. */
    fun previewSetDuplicates(state: GameState): SetDuplicatesPreview =
        executeSetDuplicates(state.deepCopy(), random = Random(0))

    /** Fusionne puis vend/démonte les doublons de sets du coffre. */
    fun cleanSetDuplicates(state: GameState): SetDuplicatesPreview {
        val savedJournal = state.journal
        val result = executeSetDuplicates(state)
        state.journal = savedJournal
        if (result.hasWork) {
            state.journal = addJournal(
                state,
                "Doublons de sets · ${result.fusion.fusions} fusion(s) · ${result.soldCount} vendu(s) · " +
                    "+${result.goldGained} or · +${result.shardsGained} éclat(s)",
                "good"
            )
        }
        return result
    }

    fun autoConsumableReserve(state: GameState, reserveGold: Int = 200): Int {
        val nextCosts = listOf("blade", "breath", "swift").mapNotNull { key ->
            val level = upgradeLevel(state, key)
            if (level < campUpgradeMaxLevel(state, key)) {
                upgradeCost(key, level, state.floor)
            } else {
                null
            }
        }
        val campReserve = nextCosts.minOrNull()?.let { it * 3 } ?: 0
        return maxOf(reserveGold, campReserve)
    }


    private fun swapEquipment(state: GameState, item: Item, previous: Item?) {
        val oldMax = statsOf(state).maxHp
        state.equipment = state.equipment.filter { it.slot != item.slot } + item
        state.inventory = state.inventory.filter { it.id != item.id } + listOfNotNull(previous)
        val newMax = statsOf(state).maxHp
        state.hp = (state.hp * newMax / oldMax).coerceIn(1.0, newMax.toDouble())
    }

    fun sellItem(state: GameState, itemId: String): Boolean {
        val item = state.inventory.firstOrNull { it.id == itemId } ?: return false
        if (item.locked) return false
        state.inventory = state.inventory.filter { it.id != itemId }
        val sale = itemSaleValue(item, state.floor)
        state.gold += sale
        state.journal = addJournal(state, "${item.name} vendu (+$sale or)", "neutral")
        return true
    }

    fun sellStashItem(state: GameState, itemId: String): Boolean {
        val item = state.stash.firstOrNull { it.id == itemId } ?: return false
        if (item.locked) return false
        state.stash = state.stash.filter { it.id != itemId }
        val sale = itemSaleValue(item, state.floor)
        state.gold += sale
        state.journal = addJournal(state, "${item.name} vendu du coffre (+$sale or)", "neutral")
        return true
    }

    /** Déplace un objet non verrouillé de l'inventaire vers le coffre, sans journal. */
    private fun moveInventoryItemToStash(state: GameState, itemId: String): Boolean {
        val item = state.inventory.firstOrNull { it.id == itemId } ?: return false
        if (item.locked) return false
        state.inventory = state.inventory.filter { it.id != itemId }
        state.stash = state.stash + item
        return true
    }

    fun sendToStash(state: GameState, itemId: String): Boolean {
        val item = state.inventory.firstOrNull { it.id == itemId } ?: return false
        if (!moveInventoryItemToStash(state, itemId)) return false
        state.journal = addJournal(state, "${itemDisplayName(item)} déplacé au coffre", "neutral")
        return true
    }

    fun sellCommons(state: GameState): Int {
        val commons = state.inventory.filter { it.rarity == "common" && !it.locked }
        if (commons.isEmpty()) return 0
        val gold = commons.sumOf { itemSaleValue(it, state.floor) }
        state.inventory = state.inventory.filterNot { it.rarity == "common" && !it.locked }
        state.gold += gold
        state.journal = addJournal(state, "${commons.size} objet(s) commun(s) vendu(s) · +$gold or", "neutral")
        return gold
    }

    fun toggleLock(state: GameState, itemId: String): Boolean? {
        val item = findItem(state, itemId) ?: return null
        val updated = updateItem(state, itemId) { it.copy(locked = !it.locked) } ?: return null
        state.journal = addJournal(
            state,
            if (updated.locked) "${item.name} verrouillé" else "${item.name} déverrouillé",
            "neutral"
        )
        return updated.locked
    }

    fun freeInventorySlots(state: GameState): Int =
        (INVENTORY_CAP - state.inventory.size).coerceAtLeast(0)

    fun withdrawStashItem(state: GameState, itemId: String): Boolean {
        val item = state.stash.firstOrNull { it.id == itemId } ?: return false
        if (state.inventory.size >= INVENTORY_CAP) return false
        state.stash = state.stash.filter { it.id != itemId }
        state.inventory = state.inventory + item
        return true
    }

    fun identifyItem(state: GameState, itemId: String): Boolean {
        val item = findItem(state, itemId) ?: return false
        if (item.identified || state.shards < 1) return false
        updateItem(state, itemId) { it.copy(identified = true) }
        state.shards--
        state.journal = addJournal(state, "Objet identifié · ${item.name}", "good")
        return true
    }

    fun rerollEffect(state: GameState, itemId: String): Boolean =
        rerollEffectDetailed(state, itemId) == ForgeOutcome.Success

    fun rerollEffectDetailed(state: GameState, itemId: String): ForgeOutcome {
        val item = findItem(state, itemId) ?: return ForgeOutcome.NotFound
        if (!item.identified) return ForgeOutcome.NotIdentified
        val missingShards = (1 - state.shards).coerceAtLeast(0)
        if (missingShards > 0) return ForgeOutcome.Missing(0, missingShards)
        val effect = if (rnd.nextDouble() < 0.25) "" else ITEM_EFFECTS.random(rnd)
        val baseName = itemBaseName(item.name)
        updateItem(state, itemId) {
            it.copy(
                name = itemNameWithEffect(baseName, effect),
                effect = effect
            )
        } ?: return ForgeOutcome.NotFound
        state.shards -= 1
        state.journal = addJournal(
            state,
            "Forge · ${item.name} → ${if (effect.isEmpty()) "aucun effet" else effectLabel(effect)}",
            "good"
        )
        return ForgeOutcome.Success
    }

    fun upgradeCost(item: Item): Int = 30 * item.level + 20

    /**
     * Version niveau +1 d'un objet. Chaque statistique non nulle progresse de
     * [Balance.Target.ITEM_GROWTH] de sa valeur de base, avec un gain minimal de +1.
     * La croissance est additive et plafonnée par [maxUpgradeLevel].
     */
    fun upgradedItem(item: Item): Item {
        val capVit = vitPctCapFor(item.rarity)
        val capCrit = critPctCapFor(item.rarity)
        val baseAtk = if (item.baseAtk > 0) item.baseAtk else item.atk
        val baseHp = if (item.baseHp > 0) item.baseHp else item.hp
        val baseVit = (if (item.baseVitPct > 0) item.baseVitPct else item.vitPct)
            .coerceAtMost(capVit)
        val baseCrit = (if (item.baseCritPct > 0) item.baseCritPct else item.critPct)
            .coerceAtMost(capCrit)
        return item.copy(
            level = item.level + 1,
            atk = growStat(item.atk, baseAtk),
            hp = growStat(item.hp, baseHp),
            vitPct = growStat(item.vitPct, baseVit).coerceAtMost(capVit),
            critPct = growStat(item.critPct, baseCrit).coerceAtMost(capCrit),
            regen = if (item.regen > 0) ((item.regen + 0.1) * 10).roundToInt() / 10.0 else item.regen,
            value = (item.value * 1.2).roundToInt(),
            maxLevel = maxUpgradeLevel(item),
            baseAtk = baseAtk,
            baseHp = baseHp,
            baseVitPct = baseVit,
            baseCritPct = baseCrit
        )
    }

    private fun growStat(current: Int, base: Int): Int =
        if (current <= 0) current
        else current + max(1, (base * Balance.Target.ITEM_GROWTH).roundToInt())

    fun upgradeItem(state: GameState, itemId: String): Boolean =
        upgradeItemDetailed(state, itemId) == ForgeOutcome.Success

    fun upgradeItemDetailed(state: GameState, itemId: String): ForgeOutcome {
        val item = findItem(state, itemId) ?: return ForgeOutcome.NotFound
        if (!item.identified) return ForgeOutcome.NotIdentified
        if (isMaxLevel(item)) return ForgeOutcome.MaxLevel
        val cost = upgradeCost(item)
        val missingGold = (cost - state.gold).coerceAtLeast(0)
        val missingShards = (1 - state.shards).coerceAtLeast(0)
        if (missingGold > 0 || missingShards > 0) {
            return ForgeOutcome.Missing(missingGold, missingShards)
        }
        val updated = updateItem(state, itemId) { upgradedItem(it) } ?: return ForgeOutcome.NotFound
        state.gold -= cost
        state.goldSpentToday += cost
        state.shards -= 1
        state.upgradesTotal++
        state.upgradesToday++
        if (isMaxLevel(updated)) state.itemMaxLevelReached = true
        state.journal = addJournal(state, "Forge · ${updated.name} niveau ${updated.level}", "good")
        return ForgeOutcome.Success
    }

    /** Retrouve un objet, qu'il soit dans le sac ou équipé. */
    fun findItem(state: GameState, itemId: String): Item? =
        state.inventory.firstOrNull { it.id == itemId }
            ?: state.equipment.firstOrNull { it.id == itemId }

    /**
     * Applique [transform] à l'objet où qu'il soit et réajuste les PV
     * proportionnellement quand l'objet modifié est équipé.
     */
    private fun updateItem(state: GameState, itemId: String, transform: (Item) -> Item): Item? {
        val backpackIndex = state.inventory.indexOfFirst { it.id == itemId }
        if (backpackIndex >= 0) {
            val updated = transform(state.inventory[backpackIndex])
            state.inventory = state.inventory.toMutableList().also { it[backpackIndex] = updated }
            return updated
        }
        val equippedIndex = state.equipment.indexOfFirst { it.id == itemId }
        if (equippedIndex >= 0) {
            val before = state.equipment[equippedIndex]
            val updated = transform(before)
            if (updated == before) return updated
            val oldMax = statsOf(state).maxHp
            state.equipment = state.equipment.toMutableList().also { it[equippedIndex] = updated }
            val newMax = statsOf(state).maxHp
            if (oldMax > 0 && newMax != oldMax) {
                state.hp = (state.hp * newMax / oldMax).coerceIn(1.0, newMax.toDouble())
            }
            return updated
        }
        return null
    }

    fun dismantleItem(state: GameState, itemId: String): Int {
        val item = state.inventory.firstOrNull { it.id == itemId } ?: return 0
        if (item.locked) return 0
        val shards = salvageShards(item.rarity)
        val before = state.shards
        state.inventory = state.inventory.filter { it.id != itemId }
        state.shards = min(MAX_SHARDS, state.shards + shards)
        val gained = state.shards - before
        val detail = if (gained > 0) "+$gained éclat(s)" else "aucun gain (éclats au maximum)"
        state.journal = addJournal(state, "${item.name} démonté · $detail", "neutral")
        return gained
    }

    fun dismantleStashItem(state: GameState, itemId: String): Int {
        val item = state.stash.firstOrNull { it.id == itemId } ?: return 0
        if (item.locked) return 0
        val shards = salvageShards(item.rarity)
        val before = state.shards
        state.stash = state.stash.filter { it.id != itemId }
        state.shards = min(MAX_SHARDS, state.shards + shards)
        val gained = state.shards - before
        val detail = if (gained > 0) "+$gained éclat(s)" else "aucun gain (éclats au maximum)"
        state.journal = addJournal(state, "${item.name} démonté du coffre · $detail", "neutral")
        return gained
    }

    /** Éclats rendus par le démontage, partagés par l'interface et le moteur. */
    fun salvageShards(rarity: String): Int = when (rarity) {
        "uncommon" -> 2
        "rare" -> 3
        "epic" -> 6
        "legendary" -> 10
        else -> 1
    }

    /** Objets éligibles à la fusion : même emplacement, même rareté, non verrouillés et identifiés. */
    fun fusionGroup(state: GameState, item: Item): List<Item> =
        state.inventory.filter {
            it.slot == item.slot && it.rarity == item.rarity && !it.locked && it.identified &&
                (it.slot != "hands" || isShield(it) == isShield(item))
        }

    /** Vrai si le bouton « Fusionner » doit être actif pour cet objet. */
    fun canFuse(state: GameState, item: Item): Boolean =
        !item.locked &&
            item.identified &&
            state.equipment.none { it.id == item.id } &&
            fusionGroup(state, item).size >= 3

    fun fuseItem(
        state: GameState,
        itemId: String,
        protectedIds: Set<String> = emptySet()
    ): Item? {
        val item = state.inventory.firstOrNull { it.id == itemId } ?: return null
        if (!canFuse(state, item)) return null
        if (item.id in protectedIds) return null
        val group = fusionGroup(state, item).filter { it.id !in protectedIds }
        if (group.size < 3) return null
        // L'objet ouvert fait toujours partie du trio, complété par les 2 meilleurs autres.
        val chosen = listOf(item) + group
            .asSequence()
            .filter { it.id != item.id }
            .sortedByDescending { itemScore(it) }
            .take(2)
            .toList()
        if (chosen.size < 3) return null
        return fuseChosen(state, item, chosen)
    }

    /** Applique la fusion d'un trio déjà choisi (3 objets distincts de l'inventaire). */
    private fun fuseChosen(
        state: GameState,
        item: Item,
        chosen: List<Item>,
        preferStash: Boolean = false,
        random: Random = rnd
    ): Item {
        val next = nextRarity(item.rarity)
        val effect = when {
            next == "legendary" -> ITEM_EFFECTS.random(random)
            else -> chosen.firstNotNullOfOrNull { it.effect.ifBlank { null } } ?: ""
        }
        val atk = (chosen.sumOf { it.atk } * Balance.Target.FUSION_RATIO).roundToInt()
        val hp = (chosen.sumOf { it.hp } * Balance.Target.FUSION_RATIO).roundToInt()
        val vit = (chosen.sumOf { it.vitPct } * Balance.Target.FUSION_RATIO)
            .roundToInt()
            .coerceAtMost(vitPctCapFor(next))
        val crit = (chosen.sumOf { it.critPct } * Balance.Target.FUSION_RATIO)
            .roundToInt()
            .coerceAtMost(critPctCapFor(next))
        val level = chosen.maxOf { it.level }
        val baseName = itemBaseName(item.name)
        val nextFusionLevel = chosen.maxOf { fusionLevelOf(it) } + 1
        val fused = item.copy(
            id = "fused_${System.nanoTime()}",
            name = itemNameWithEffect(baseName, effect),
            fusionLevel = nextFusionLevel,
            rarity = next,
            level = level,
            atk = atk,
            hp = hp,
            vitPct = vit,
            critPct = crit,
            regen = (chosen.sumOf { it.regen } * Balance.Target.FUSION_RATIO * 10).roundToInt() / 10.0,
            value = chosen.sumOf { it.value } + flatReward(120, state.floor),
            effect = effect,
            locked = false,
            maxLevel = maxItemLevelFor(state.floor, level),
            baseAtk = atk,
            baseHp = hp,
            baseVitPct = vit,
            baseCritPct = crit
        )
        state.inventory = state.inventory.filterNot { it.id in chosen.map { c -> c.id } }
        addLoot(state, fused, preferStash)
        state.fusionsToday++
        state.maxFusionLevel = maxOf(state.maxFusionLevel, nextFusionLevel)
        state.journal = addJournal(state, "Fusion · ${fused.name} (${rarityLabel(next)})", "good")
        return fused
    }

    private fun recordItemAcquired(state: GameState, item: Item) {
        if (item.rarity.isNotBlank()) {
            state.raritiesSeen = state.raritiesSeen + item.rarity
        }
        if (item.rarity == "legendary") state.legendaryDrops++
        if (isShield(item)) state.shieldsFound = state.shieldsFound + item.id
    }

    fun addLoot(state: GameState, item: Item, preferStash: Boolean = false) {
        // La collection d'ensembles est permanente : on l'enregistre au ramassage,
        // avant de savoir si l'objet finit au sac ou au coffre.
        if (recordSetPiece(state, item)) state.setPiecesFoundToday++
        recordItemAcquired(state, item)
        val baseName = splitFusedName(item.name).first.substringBefore(" · ")
        if (baseName.isNotBlank() && baseName !in state.discoveredItems) {
            state.discoveredItems = state.discoveredItems + baseName
        }
        if (preferStash) {
            state.stash = state.stash + item
            return
        }
        if (state.inventory.size < INVENTORY_CAP) {
            state.inventory = state.inventory + item
            return
        }
        val newScore = comparisonScore(item)
        val worst = state.inventory
            .filter { !it.locked }
            .minByOrNull { comparisonScore(it) }
        if (worst != null && newScore > comparisonScore(worst)) {
            state.inventory = state.inventory.filter { it.id != worst.id } + item
            state.stash = state.stash + worst
            state.journal = addJournal(
                state,
                "Inventaire plein · ${itemDisplayName(worst)} au coffre, ${itemDisplayName(item)} conservé",
                "neutral"
            )
        } else {
            state.stash = state.stash + item
            state.journal = addJournal(
                state,
                "Inventaire plein · ${itemDisplayName(item)} au coffre",
                "neutral"
            )
        }
    }

    fun withdrawStash(state: GameState): Int =
        withdrawStashItems(state, state.stash.map { it.id }.toSet())

    /**
     * Reprend uniquement les objets du coffre dont l'identifiant est dans [ids].
     * Le transfert est tout-ou-rien : si l'inventaire ne peut pas accueillir
     * toute la sélection, rien ne bouge.
     */
    fun withdrawStashItems(state: GameState, ids: Set<String>): Int {
        if (ids.isEmpty()) return 0
        val selected = state.stash.filter { it.id in ids }
        if (selected.isEmpty() || selected.size > freeInventorySlots(state)) return 0
        val moved = selected.size
        state.inventory = state.inventory + selected
        state.stash = state.stash.filterNot { it.id in ids }
        state.journal = addJournal(state, "$moved objet(s) repris au coffre de camp", "neutral")
        return moved
    }

    fun freeRest(state: GameState): Boolean {
        if (state.freeRestDay != state.day) {
            state.freeRestDay = state.day
            state.freeRestUses = 0
        }
        if (state.freeRestUses >= Balance.Target.FREE_REST_PER_DAY) return false
        val s = statsOf(state)
        if (state.hp >= s.maxHp) return false
        state.freeRestUses++
        state.restsToday++
        val heal = s.maxHp * Balance.Target.FREE_REST_HEAL
        state.hp = min(s.maxHp.toDouble(), state.hp + heal)
        state.journal = addJournal(state, "Veillée gratuite (+${heal.roundToInt()} PV)", "good")
        return true
    }

    fun chestWarnings(state: GameState, now: Long = System.currentTimeMillis()): List<String> {
        val out = mutableListOf<String>()
        fun inspect(c: ChestData?) {
            if (c == null || c.expiryNotified) return
            if (c.expiresAt > 0L && c.expiresAt - now in 1..CHEST_WARNING_MS) {
                c.expiryNotified = true
                out += "${chestTypeLabel(c.type)} expire dans ${formatRemaining(c.expiresAt - now)}"
            }
        }
        inspect(state.chest)
        state.chestQueue.forEach { inspect(it) }
        return out
    }

    fun rest(state: GameState): Boolean {
        val s = statsOf(state)
        if (state.rations <= 0 || state.hp >= s.maxHp) return false
        state.rations--
        state.floorsNoRation = 0
        state.restsToday++
        val heal = s.maxHp * 0.4 * (1.0 + 0.002 * state.ferveur)
        state.hp = min(s.maxHp.toDouble(), state.hp + heal)
        state.journal = addJournal(state, "Repos au feu (+${heal.roundToInt()} PV)", "good")
        return true
    }

    fun shardHeal(state: GameState): Boolean {
        val s = statsOf(state)
        if (state.shards <= 0 || state.hp >= s.maxHp) return false
        state.shards--
        state.hp = s.maxHp.toDouble()
        state.journal = addJournal(state, "Éclat d'âme — soin complet", "good")
        return true
    }

    private fun grantBossLoot(state: GameState, floor: Int): Item {
        val forceSet = state.bossesSinceSet >= Balance.Target.LOOT_PITY_SET_BOSSES
        val item = lootItem(state, floor, "rare", forceSet = forceSet)
        if (item.setName.isNotBlank()) {
            state.bossesSinceSet = 0
        } else {
            state.bossesSinceSet++
        }
        addLoot(state, item)
        return item
    }

    private fun discoveryNameOf(item: Item): String =
        splitFusedName(item.name).first.substringBefore(" · ")

    /** Ferme l'écran de butin courant et passe au gardien suivant en attente. */
    fun dismissGuardianVictorySummary(state: GameState): Boolean {
        if (state.guardianVictoryQueue.isEmpty()) return false
        state.guardianVictoryQueue = state.guardianVictoryQueue.drop(1)
        return true
    }

    internal fun lootItem(
        state: GameState,
        floor: Int,
        rarity: String,
        forceSet: Boolean = false
    ): Item {
        var finalRarity = rarity
        if (rarity == "epic" && rnd.nextDouble() < Balance.LOOT_EPIC_LEGENDARY_CHANCE) {
            finalRarity = "legendary"
        }
        if (rarity == "rare" && rnd.nextDouble() < Balance.LOOT_RARE_LEGENDARY_CHANCE) {
            finalRarity = "legendary"
        }
        val templates = lootTemplatesFor(floor)
        var base = templates[rnd.nextInt(templates.size)]
        if (rnd.nextDouble() < Balance.SHIELD_DROP_CHANCE) {
            base = shieldLootFor(floor).random(rnd)
        }
        val mult = rarityMultiplier(finalRarity)
        val lootFloor = lootFloorFor(floor, state.level)
        val floorScale = lootFloorScale(lootFloor)
        val effect = when {
            finalRarity == "legendary" -> ITEM_EFFECTS.random(rnd)
            (finalRarity == "epic" || finalRarity == "rare") &&
                rnd.nextDouble() < Balance.LOOT_EFFECT_CHANCE -> ITEM_EFFECTS.random(rnd)
            else -> ""
        }
        val setPool = BIOME_SETS[biomeKeyFor(floor)] ?: ITEM_SETS
        val setName = when {
            forceSet || (
                finalRarity in setOf("rare", "epic", "legendary") &&
                    rnd.nextDouble() < Balance.LOOT_SET_CHANCE
                ) -> setPool.random(rnd)
            else -> ""
        }
        val rarePlus = finalRarity in setOf("rare", "epic", "legendary")
        val identified = if (!rarePlus) {
            true
        } else {
            val forceIdentified = state.lootSinceUnidentified >= 9
            val dropIdentified = forceIdentified ||
                rnd.nextDouble() >= Balance.LOOT_UNIDENTIFIED_CHANCE
            if (!dropIdentified) {
                state.lootSinceUnidentified = 0
            } else if (forceIdentified) {
                state.lootSinceUnidentified = 0
            } else {
                state.lootSinceUnidentified++
            }
            dropIdentified
        }
        fun scaled(v: Int): Int = max(1, (v * mult * floorScale).roundToInt())
        val atk = scaled(base.atk)
        val hp = scaled(base.hp)
        val vit = scaledLootPercentAffix(base.vitPct, finalRarity, lootFloor, crit = false)
        val crit = scaledLootPercentAffix(base.critPct, finalRarity, lootFloor, crit = true)
        val level = max(1, lootFloor)
        return base.copy(
            id = "loot_${System.nanoTime()}",
            name = if (effect.isEmpty()) base.name else "${base.name} · ${effectLabel(effect)}",
            level = level,
            rarity = finalRarity,
            atk = atk,
            hp = hp,
            vitPct = vit,
            critPct = crit,
            regen = (base.regen * mult * floorScale * 10).roundToInt() / 10.0,
            value = scaled(base.value),
            effect = effect,
            identified = identified,
            setName = setName,
            maxLevel = maxItemLevelFor(floor, level),
            baseAtk = atk,
            baseHp = hp,
            baseVitPct = vit,
            baseCritPct = crit
        )
    }

    fun addJournal(state: GameState, text: String, type: String = "neutral"): List<JournalEntry> {
        val entry = JournalEntry(text, nowTime(), type)
        return (listOf(entry) + state.journal).take(80)
    }

    fun nextBoss(state: GameState): BossTemplate = bossFor(state.floor)

    fun chestTypeLabel(type: String): String = when (type) {
        "bois" -> "COFFRE DE BOIS"
        "fer" -> "COFFRE DE FER"
        else -> "COFFRE RUNIQUE"
    }

    fun isWalking(state: GameState): Boolean =
        state.mode == "walk" && state.stepBank > 0.0
}


