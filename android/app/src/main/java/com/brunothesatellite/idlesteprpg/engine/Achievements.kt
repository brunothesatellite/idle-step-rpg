package com.brunothesatellite.idlesteprpg.engine

/** Catégories d'exploits, avec leur clé d'icône (Phase 3). */
enum class AchievementCategory(val icon: String) {
    FLOOR("ach/floor"),
    COMBAT("ach/combat"),
    LOOT("ach/loot"),
    EXPLORE("ach/explore"),
    OATH("ach/oath"),
    SECRET("ach/secret")
}

/** Mesure utilisée pour calculer la progression d'un exploit. */
enum class AchievementMetric {
    FLOOR,
    BIOMES,
    TOTAL_STEPS,
    BOSSES,
    KILLS,
    ELITES,
    FLOORS_SINCE_RETREAT,
    BOSS_LOW_HP,
    BOSS_NO_POTION,
    BOSS_NO_RATION,
    BOSS_NO_CONSUMABLE,
    BOSS_UNDERLEVEL,
    BOSS_UNDER_10S,
    BOSS_NO_WEAPON,
    ONE_HP_WIN,
    TENACITY_MAX,
    TOTAL_SMITES,
    RARITY_RANK,
    LEGENDARY_DROPS,
    SETS_COMPLETE,
    SHIELDS_FOUND,
    MAX_FUSION_LEVEL,
    ITEM_MAX_LEVEL,
    UPGRADES_TOTAL,
    GOLD_EARNED,
    LEGENDARY_EQUIPPED,
    CAMP_LEVELS,
    SETS_STARTED,
    CHESTS_OPENED,
    SPECIALS_RESOLVED,
    HUNTS_COMPLETED,
    ANNEX_CLEARED,
    CREATURES_FOUND,
    GUARDIANS_FOUND,
    STREAK,
    OATHS_COMPLETED,
    PERFECT_DAYS,
    MAX_DAILY_STEPS,
    BEST_WEEKLY_STEPS,
    ENDING_SEEN,
    FLOORS_NO_POTION,
    FLOORS_NO_RATION,
    RETREATS,
    SPECIAL_TYPES,
    OTHER_ACHIEVEMENTS
}

data class AchievementDef(
    val id: String,
    val category: AchievementCategory,
    val titleFr: String,
    val titleEn: String,
    val metric: AchievementMetric,
    val target: Int,
    val capstone: Boolean = false,
    val hidden: Boolean = false
) {
    fun title(language: String): String = if (language == "fr") titleFr else titleEn
}

object Achievements {

    const val META_ID = "ach_meta_100"
    const val BEFORE_TRACKING = 0L

    private val SET_SLOTS = setOf("weapon", "head", "body", "hands", "feet", "talisman")

    private fun d(
        id: String,
        category: AchievementCategory,
        fr: String,
        en: String,
        metric: AchievementMetric,
        target: Int,
        capstone: Boolean = false,
        hidden: Boolean = false
    ) = AchievementDef(id, category, fr, en, metric, target, capstone, hidden)

    val ALL: List<AchievementDef> = listOf(
        // Marche et paliers (24)
        d("ach_floor_02", AchievementCategory.FLOOR, "Premier palier franchi", "First floor cleared", AchievementMetric.FLOOR, 2),
        d("ach_floor_10", AchievementCategory.FLOOR, "Palier 10", "Floor 10", AchievementMetric.FLOOR, 10),
        d("ach_floor_25", AchievementCategory.FLOOR, "Palier 25", "Floor 25", AchievementMetric.FLOOR, 25),
        d("ach_floor_50", AchievementCategory.FLOOR, "Palier 50", "Floor 50", AchievementMetric.FLOOR, 50),
        d("ach_floor_100", AchievementCategory.FLOOR, "Palier 100", "Floor 100", AchievementMetric.FLOOR, 100),
        d("ach_floor_150", AchievementCategory.FLOOR, "Palier 150", "Floor 150", AchievementMetric.FLOOR, 150),
        d("ach_floor_200", AchievementCategory.FLOOR, "Palier 200", "Floor 200", AchievementMetric.FLOOR, 200),
        d("ach_floor_250", AchievementCategory.FLOOR, "Palier 250", "Floor 250", AchievementMetric.FLOOR, 250),
        d("ach_floor_300", AchievementCategory.FLOOR, "Palier 300", "Floor 300", AchievementMetric.FLOOR, 300),
        d("ach_floor_350", AchievementCategory.FLOOR, "Palier 350", "Floor 350", AchievementMetric.FLOOR, 350),
        d("ach_floor_400", AchievementCategory.FLOOR, "Palier 400", "Floor 400", AchievementMetric.FLOOR, 400),
        d("ach_floor_450", AchievementCategory.FLOOR, "Palier 450", "Floor 450", AchievementMetric.FLOOR, 450),
        d("ach_floor_500", AchievementCategory.FLOOR, "Palier 500", "Floor 500", AchievementMetric.FLOOR, 500, capstone = true),
        d("ach_biome_08", AchievementCategory.FLOOR, "Huit biomes", "Eight biomes", AchievementMetric.BIOMES, 8),
        d("ach_biome_16", AchievementCategory.FLOOR, "Seize biomes", "Sixteen biomes", AchievementMetric.BIOMES, 16),
        d("ach_biome_24", AchievementCategory.FLOOR, "Vingt-quatre biomes", "Twenty-four biomes", AchievementMetric.BIOMES, 24),
        d("ach_biome_32", AchievementCategory.FLOOR, "Trente-deux biomes", "Thirty-two biomes", AchievementMetric.BIOMES, 32),
        d("ach_biome_40", AchievementCategory.FLOOR, "Quarante biomes", "Forty biomes", AchievementMetric.BIOMES, 40),
        d("ach_biome_48", AchievementCategory.FLOOR, "Tous les biomes", "All biomes", AchievementMetric.BIOMES, 48, capstone = true),
        d("ach_steps_50k", AchievementCategory.FLOOR, "50 000 pas", "50,000 steps", AchievementMetric.TOTAL_STEPS, 50_000),
        d("ach_steps_100k", AchievementCategory.FLOOR, "100 000 pas", "100,000 steps", AchievementMetric.TOTAL_STEPS, 100_000),
        d("ach_steps_250k", AchievementCategory.FLOOR, "250 000 pas", "250,000 steps", AchievementMetric.TOTAL_STEPS, 250_000),
        d("ach_steps_500k", AchievementCategory.FLOOR, "500 000 pas", "500,000 steps", AchievementMetric.TOTAL_STEPS, 500_000),
        d("ach_steps_1m", AchievementCategory.FLOOR, "Un million de pas", "One million steps", AchievementMetric.TOTAL_STEPS, 1_000_000, capstone = true),

        // Gardiens et combat (20)
        d("ach_boss_01", AchievementCategory.COMBAT, "Premier gardien vaincu", "First guardian defeated", AchievementMetric.BOSSES, 1),
        d("ach_boss_10", AchievementCategory.COMBAT, "Dix gardiens vaincus", "Ten guardians defeated", AchievementMetric.BOSSES, 10),
        d("ach_boss_25", AchievementCategory.COMBAT, "Vingt-cinq gardiens vaincus", "Twenty-five guardians defeated", AchievementMetric.BOSSES, 25),
        d("ach_boss_50", AchievementCategory.COMBAT, "Cinquante gardiens vaincus", "Fifty guardians defeated", AchievementMetric.BOSSES, 50),
        d("ach_boss_100", AchievementCategory.COMBAT, "Cent gardiens vaincus", "One hundred guardians defeated", AchievementMetric.BOSSES, 100),
        d("ach_boss_150", AchievementCategory.COMBAT, "Cent cinquante gardiens vaincus", "One hundred fifty guardians defeated", AchievementMetric.BOSSES, 150),
        d("ach_boss_195", AchievementCategory.COMBAT, "195 gardiens vaincus", "195 guardians defeated", AchievementMetric.BOSSES, 195),
        d("ach_kills_100", AchievementCategory.COMBAT, "Cent créatures", "One hundred creatures", AchievementMetric.KILLS, 100),
        d("ach_kills_1000", AchievementCategory.COMBAT, "Mille créatures", "One thousand creatures", AchievementMetric.KILLS, 1_000),
        d("ach_kills_5000", AchievementCategory.COMBAT, "Cinq mille créatures", "Five thousand creatures", AchievementMetric.KILLS, 5_000),
        d("ach_kills_10000", AchievementCategory.COMBAT, "Dix mille créatures", "Ten thousand creatures", AchievementMetric.KILLS, 10_000, capstone = true),
        d("ach_elites_25", AchievementCategory.COMBAT, "Vingt-cinq élites", "Twenty-five elites", AchievementMetric.ELITES, 25),
        d("ach_elites_100", AchievementCategory.COMBAT, "Cent élites", "One hundred elites", AchievementMetric.ELITES, 100),
        d("ach_no_retreat_50", AchievementCategory.COMBAT, "Cinquante paliers sans repli", "Fifty floors without retreat", AchievementMetric.FLOORS_SINCE_RETREAT, 50),
        d("ach_boss_low_hp", AchievementCategory.COMBAT, "Dernier souffle", "Last breath", AchievementMetric.BOSS_LOW_HP, 1),
        d("ach_boss_no_potion", AchievementCategory.COMBAT, "Sans potion", "No potion", AchievementMetric.BOSS_NO_POTION, 1),
        d("ach_boss_underlevel", AchievementCategory.COMBAT, "Défi de niveau", "Underleveled", AchievementMetric.BOSS_UNDERLEVEL, 1),
        d("ach_tenacity_max", AchievementCategory.COMBAT, "Ténacité maximale", "Max tenacity", AchievementMetric.TENACITY_MAX, 5),
        d("ach_smite_10", AchievementCategory.COMBAT, "Dix châtiments", "Ten smites", AchievementMetric.TOTAL_SMITES, 10),
        d("ach_boss_speed", AchievementCategory.COMBAT, "Exécution rapide", "Quick kill", AchievementMetric.BOSS_UNDER_10S, 1),

        // Butin et forge (22)
        d("ach_rarity_uncommon", AchievementCategory.LOOT, "Premier inhabituel", "First uncommon", AchievementMetric.RARITY_RANK, 2),
        d("ach_rarity_rare", AchievementCategory.LOOT, "Premier rare", "First rare", AchievementMetric.RARITY_RANK, 3),
        d("ach_rarity_epic", AchievementCategory.LOOT, "Premier épique", "First epic", AchievementMetric.RARITY_RANK, 4),
        d("ach_rarity_legendary", AchievementCategory.LOOT, "Premier légendaire", "First legendary", AchievementMetric.RARITY_RANK, 5),
        d("ach_legendary_10", AchievementCategory.LOOT, "Dix légendaires", "Ten legendaries", AchievementMetric.LEGENDARY_DROPS, 10),
        d("ach_legendary_50", AchievementCategory.LOOT, "Cinquante légendaires", "Fifty legendaries", AchievementMetric.LEGENDARY_DROPS, 50),
        d("ach_sets_complete_1", AchievementCategory.LOOT, "Premier set complet", "First complete set", AchievementMetric.SETS_COMPLETE, 1),
        d("ach_sets_complete_5", AchievementCategory.LOOT, "Cinq sets complets", "Five complete sets", AchievementMetric.SETS_COMPLETE, 5),
        d("ach_sets_complete_10", AchievementCategory.LOOT, "Dix sets complets", "Ten complete sets", AchievementMetric.SETS_COMPLETE, 10),
        d("ach_shields_3", AchievementCategory.LOOT, "Trois boucliers", "Three shields", AchievementMetric.SHIELDS_FOUND, 3),
        d("ach_shields_9", AchievementCategory.LOOT, "Neuf boucliers", "Nine shields", AchievementMetric.SHIELDS_FOUND, 9),
        d("ach_fusion_1", AchievementCategory.LOOT, "Première fusion", "First fusion", AchievementMetric.MAX_FUSION_LEVEL, 1),
        d("ach_fusion_2", AchievementCategory.LOOT, "Fusion II", "Fusion II", AchievementMetric.MAX_FUSION_LEVEL, 2),
        d("ach_fusion_3", AchievementCategory.LOOT, "Fusion III", "Fusion III", AchievementMetric.MAX_FUSION_LEVEL, 3),
        d("ach_fusion_5", AchievementCategory.LOOT, "Fusion V", "Fusion V", AchievementMetric.MAX_FUSION_LEVEL, 5, capstone = true),
        d("ach_upgrade_max", AchievementCategory.LOOT, "Pièce au maximum", "Maxed item", AchievementMetric.ITEM_MAX_LEVEL, 1),
        d("ach_upgrades_50", AchievementCategory.LOOT, "Cinquante améliorations", "Fifty upgrades", AchievementMetric.UPGRADES_TOTAL, 50),
        d("ach_gold_10k", AchievementCategory.LOOT, "10 000 or gagné", "10,000 gold earned", AchievementMetric.GOLD_EARNED, 10_000),
        d("ach_gold_100k", AchievementCategory.LOOT, "100 000 or gagné", "100,000 gold earned", AchievementMetric.GOLD_EARNED, 100_000, capstone = true),
        d("ach_full_legendary", AchievementCategory.LOOT, "Équipement légendaire complet", "Full legendary gear", AchievementMetric.LEGENDARY_EQUIPPED, 6),
        d("ach_camp_10", AchievementCategory.LOOT, "Camp : 10 niveaux", "Camp: 10 levels", AchievementMetric.CAMP_LEVELS, 10),
        d("ach_sets_started_10", AchievementCategory.LOOT, "Dix sets entamés", "Ten sets started", AchievementMetric.SETS_STARTED, 10),

        // Exploration et Codex (22)
        d("ach_chests_10", AchievementCategory.EXPLORE, "Dix coffres", "Ten chests", AchievementMetric.CHESTS_OPENED, 10),
        d("ach_chests_50", AchievementCategory.EXPLORE, "Cinquante coffres", "Fifty chests", AchievementMetric.CHESTS_OPENED, 50),
        d("ach_chests_100", AchievementCategory.EXPLORE, "Cent coffres", "One hundred chests", AchievementMetric.CHESTS_OPENED, 100),
        d("ach_chests_250", AchievementCategory.EXPLORE, "Deux cent cinquante coffres", "Two hundred fifty chests", AchievementMetric.CHESTS_OPENED, 250),
        d("ach_chests_500", AchievementCategory.EXPLORE, "Cinq cents coffres", "Five hundred chests", AchievementMetric.CHESTS_OPENED, 500),
        d("ach_specials_10", AchievementCategory.EXPLORE, "Dix rencontres", "Ten encounters", AchievementMetric.SPECIALS_RESOLVED, 10),
        d("ach_specials_25", AchievementCategory.EXPLORE, "Vingt-cinq rencontres", "Twenty-five encounters", AchievementMetric.SPECIALS_RESOLVED, 25),
        d("ach_specials_50", AchievementCategory.EXPLORE, "Cinquante rencontres", "Fifty encounters", AchievementMetric.SPECIALS_RESOLVED, 50),
        d("ach_hunts_1", AchievementCategory.EXPLORE, "Première proie", "First prey", AchievementMetric.HUNTS_COMPLETED, 1),
        d("ach_hunts_10", AchievementCategory.EXPLORE, "Dix proies", "Ten prey", AchievementMetric.HUNTS_COMPLETED, 10),
        d("ach_hunts_20", AchievementCategory.EXPLORE, "Vingt proies", "Twenty prey", AchievementMetric.HUNTS_COMPLETED, 20),
        d("ach_annex_1", AchievementCategory.EXPLORE, "Première annexe", "First annex", AchievementMetric.ANNEX_CLEARED, 1),
        d("ach_annex_4", AchievementCategory.EXPLORE, "Quatre annexes", "Four annexes", AchievementMetric.ANNEX_CLEARED, 4),
        d("ach_annex_8", AchievementCategory.EXPLORE, "Huit annexes", "Eight annexes", AchievementMetric.ANNEX_CLEARED, 8, capstone = true),
        d("ach_creatures_50", AchievementCategory.EXPLORE, "50 créatures", "50 creatures", AchievementMetric.CREATURES_FOUND, 50),
        d("ach_creatures_150", AchievementCategory.EXPLORE, "150 créatures", "150 creatures", AchievementMetric.CREATURES_FOUND, 150),
        d("ach_creatures_300", AchievementCategory.EXPLORE, "300 créatures", "300 creatures", AchievementMetric.CREATURES_FOUND, 300),
        d("ach_creatures_430", AchievementCategory.EXPLORE, "Toutes les créatures", "All creatures", AchievementMetric.CREATURES_FOUND, 438, capstone = true),
        d("ach_codex_guardians_25", AchievementCategory.EXPLORE, "25 gardiens au Codex", "25 guardians in the Codex", AchievementMetric.GUARDIANS_FOUND, 25),
        d("ach_codex_guardians_75", AchievementCategory.EXPLORE, "75 gardiens au Codex", "75 guardians in the Codex", AchievementMetric.GUARDIANS_FOUND, 75),
        d("ach_codex_guardians_150", AchievementCategory.EXPLORE, "150 gardiens au Codex", "150 guardians in the Codex", AchievementMetric.GUARDIANS_FOUND, 150),
        d("ach_codex_guardians_195", AchievementCategory.EXPLORE, "Tous les gardiens", "All guardians", AchievementMetric.GUARDIANS_FOUND, 201, capstone = true),

        // Serments et quotidien (14)
        d("ach_streak_3", AchievementCategory.OATH, "Série de 3 jours", "3-day streak", AchievementMetric.STREAK, 3),
        d("ach_streak_7", AchievementCategory.OATH, "Série de 7 jours", "7-day streak", AchievementMetric.STREAK, 7),
        d("ach_streak_14", AchievementCategory.OATH, "Série de 14 jours", "14-day streak", AchievementMetric.STREAK, 14),
        d("ach_streak_30", AchievementCategory.OATH, "Série de 30 jours", "30-day streak", AchievementMetric.STREAK, 30),
        d("ach_streak_60", AchievementCategory.OATH, "Série de 60 jours", "60-day streak", AchievementMetric.STREAK, 60),
        d("ach_oaths_10", AchievementCategory.OATH, "Dix serments", "Ten oaths", AchievementMetric.OATHS_COMPLETED, 10),
        d("ach_oaths_50", AchievementCategory.OATH, "Cinquante serments", "Fifty oaths", AchievementMetric.OATHS_COMPLETED, 50),
        d("ach_oaths_100", AchievementCategory.OATH, "Cent serments", "One hundred oaths", AchievementMetric.OATHS_COMPLETED, 100),
        d("ach_oaths_250", AchievementCategory.OATH, "Deux cent cinquante serments", "Two hundred fifty oaths", AchievementMetric.OATHS_COMPLETED, 250),
        d("ach_perfect_1", AchievementCategory.OATH, "Journée parfaite", "Perfect day", AchievementMetric.PERFECT_DAYS, 1),
        d("ach_perfect_10", AchievementCategory.OATH, "Dix journées parfaites", "Ten perfect days", AchievementMetric.PERFECT_DAYS, 10),
        d("ach_steps_day_10k", AchievementCategory.OATH, "10 000 pas en un jour", "10,000 steps in a day", AchievementMetric.MAX_DAILY_STEPS, 10_000),
        d("ach_steps_day_20k", AchievementCategory.OATH, "20 000 pas en un jour", "20,000 steps in a day", AchievementMetric.MAX_DAILY_STEPS, 20_000),
        d("ach_weekly_70k", AchievementCategory.OATH, "70 000 pas en une semaine", "70,000 steps in a week", AchievementMetric.BEST_WEEKLY_STEPS, 70_000),

        // Défis et secrets (18)
        d("ach_story_end", AchievementCategory.SECRET, "La fin du chemin", "The end of the road", AchievementMetric.ENDING_SEEN, 1, capstone = true),
        d("ach_no_retreat_100", AchievementCategory.SECRET, "Cent paliers sans repli", "One hundred floors without retreat", AchievementMetric.FLOORS_SINCE_RETREAT, 100),
        d("ach_no_retreat_200", AchievementCategory.SECRET, "Deux cents paliers sans repli", "Two hundred floors without retreat", AchievementMetric.FLOORS_SINCE_RETREAT, 200),
        d("ach_one_hp_win", AchievementCategory.SECRET, "À un souffle", "One breath left", AchievementMetric.ONE_HP_WIN, 1),
        d("ach_boss_no_ration", AchievementCategory.SECRET, "Sans ration", "No ration", AchievementMetric.BOSS_NO_RATION, 1),
        d("ach_boss_no_consumable_10", AchievementCategory.SECRET, "Dix gardiens sans soin", "Ten guardians without healing", AchievementMetric.BOSS_NO_CONSUMABLE, 10),
        d("ach_boss_low_hp_10", AchievementCategory.SECRET, "Dix victoires à un souffle", "Ten last-breath wins", AchievementMetric.BOSS_LOW_HP, 10),
        d("ach_no_potion_100", AchievementCategory.SECRET, "Cent paliers sans potion", "One hundred floors without potions", AchievementMetric.FLOORS_NO_POTION, 100),
        d("ach_no_ration_100", AchievementCategory.SECRET, "Cent paliers sans ration", "One hundred floors without rations", AchievementMetric.FLOORS_NO_RATION, 100),
        d("ach_retreat_10", AchievementCategory.SECRET, "Dix replis", "Ten retreats", AchievementMetric.RETREATS, 10),
        d("ach_special_types", AchievementCategory.SECRET, "Les cinq rencontres", "All five encounters", AchievementMetric.SPECIAL_TYPES, 5),
        d("ach_boss_no_weapon", AchievementCategory.SECRET, "Mains nues", "Bare hands", AchievementMetric.BOSS_NO_WEAPON, 1),
        d("ach_secret_chests_750", AchievementCategory.SECRET, "Le gardien des coffres", "The chest keeper", AchievementMetric.CHESTS_OPENED, 750, hidden = true),
        d("ach_secret_gold_300k", AchievementCategory.SECRET, "Fortune de la Marche", "Fortune of the March", AchievementMetric.GOLD_EARNED, 300_000, hidden = true),
        d("ach_secret_kills_15k", AchievementCategory.SECRET, "Moissonneur d'âmes", "Soul harvester", AchievementMetric.KILLS, 15_000, hidden = true),
        d("ach_secret_steps_1_2m", AchievementCategory.SECRET, "Marcheur d'éternité", "Eternal walker", AchievementMetric.TOTAL_STEPS, 1_200_000, hidden = true),
        d("ach_secret_all_sets", AchievementCategory.SECRET, "Maître des ensembles", "Master of sets", AchievementMetric.SETS_COMPLETE, 21, capstone = true, hidden = true),
        d("ach_meta_100", AchievementCategory.SECRET, "Légende de la Marche", "Legend of the March", AchievementMetric.OTHER_ACHIEVEMENTS, 119, capstone = true, hidden = true)
    )

    val byId: Map<String, AchievementDef> = ALL.associateBy { it.id }

    fun title(id: String, language: String): String {
        val def = byId[id] ?: return id
        return if (language == "fr") def.titleFr else def.titleEn
    }

    fun progress(def: AchievementDef, state: GameState): Int = when (def.metric) {
        AchievementMetric.FLOOR -> state.floor
        AchievementMetric.BIOMES -> BIOMES.count { it.fromFloor <= state.floor }
        AchievementMetric.TOTAL_STEPS -> state.totalSteps
        AchievementMetric.BOSSES -> state.bosses
        AchievementMetric.KILLS -> state.kills
        AchievementMetric.ELITES -> state.elitesKilled
        AchievementMetric.FLOORS_SINCE_RETREAT -> state.floorsSinceRetreat
        AchievementMetric.BOSS_LOW_HP -> state.bossWinLowHp
        AchievementMetric.BOSS_NO_POTION -> state.bossWinNoPotion
        AchievementMetric.BOSS_NO_RATION -> state.bossWinNoRation
        AchievementMetric.BOSS_NO_CONSUMABLE -> state.bossWinNoConsumable
        AchievementMetric.BOSS_UNDERLEVEL -> state.bossWinUnderlevel
        AchievementMetric.BOSS_UNDER_10S -> if (state.bossWinUnder10s) 1 else 0
        AchievementMetric.BOSS_NO_WEAPON -> if (state.bossWinNoWeapon) 1 else 0
        AchievementMetric.ONE_HP_WIN -> if (state.oneHpWin) 1 else 0
        AchievementMetric.TENACITY_MAX -> state.telemetry.tenacityMax
        AchievementMetric.TOTAL_SMITES -> state.totalSmites
        AchievementMetric.RARITY_RANK -> state.raritiesSeen.maxOfOrNull { rarityRank(it) } ?: 0
        AchievementMetric.LEGENDARY_DROPS -> state.legendaryDrops
        AchievementMetric.SETS_COMPLETE -> setsComplete(state)
        AchievementMetric.SHIELDS_FOUND -> state.shieldsFound.size
        AchievementMetric.MAX_FUSION_LEVEL -> state.maxFusionLevel
        AchievementMetric.ITEM_MAX_LEVEL -> if (state.itemMaxLevelReached) 1 else 0
        AchievementMetric.UPGRADES_TOTAL -> state.upgradesTotal
        AchievementMetric.GOLD_EARNED -> state.goldEarned
        AchievementMetric.LEGENDARY_EQUIPPED -> state.equipment.count { it.rarity == "legendary" }
        AchievementMetric.CAMP_LEVELS ->
            state.upgrades.blade + state.upgrades.breath + state.upgrades.swift
        AchievementMetric.SETS_STARTED -> state.setPiecesDiscovered.count { it.value.isNotEmpty() }
        AchievementMetric.CHESTS_OPENED -> state.chestsOpened
        AchievementMetric.SPECIALS_RESOLVED -> state.specialsResolved
        AchievementMetric.HUNTS_COMPLETED -> state.huntsCompleted
        AchievementMetric.ANNEX_CLEARED -> state.annexCleared.size
        AchievementMetric.CREATURES_FOUND -> state.firstSeen.size
        AchievementMetric.GUARDIANS_FOUND -> state.bossFirstSeen.size
        AchievementMetric.STREAK -> state.streak
        AchievementMetric.OATHS_COMPLETED -> state.oathsCompleted
        AchievementMetric.PERFECT_DAYS -> state.perfectDays
        AchievementMetric.MAX_DAILY_STEPS -> state.maxDailySteps
        AchievementMetric.BEST_WEEKLY_STEPS -> state.bestWeeklySteps
        AchievementMetric.ENDING_SEEN -> if (state.endingSeen) 1 else 0
        AchievementMetric.FLOORS_NO_POTION -> state.floorsNoPotion
        AchievementMetric.FLOORS_NO_RATION -> state.floorsNoRation
        AchievementMetric.RETREATS -> state.retreats
        AchievementMetric.SPECIAL_TYPES -> state.specialTypesSeen.size
        AchievementMetric.OTHER_ACHIEVEMENTS ->
            state.achievements.keys.count { it != META_ID && it in byId }
    }

    fun setsComplete(state: GameState): Int =
        state.setPiecesDiscovered.values.count { discovered -> SET_SLOTS.all { it in discovered } }

    /**
     * Initialise le suivi. Pour une sauvegarde existante, débloque silencieusement
     * les exploits déjà vrais avec la date sentinelle [BEFORE_TRACKING].
     */
    fun initialize(state: GameState, backfill: Boolean) {
        if (state.achievementsBackfilled) return
        if (backfill) {
            seedCollections(state)
            val unlocked = ALL.asSequence()
                .filter { it.id != META_ID }
                .filter { progress(it, state) >= it.target }
                .map { it.id }
                .toList()
            state.achievements = state.achievements + unlocked.associateWith { BEFORE_TRACKING }
            val meta = byId.getValue(META_ID)
            if (progress(meta, state) >= meta.target) {
                state.achievements = state.achievements + (META_ID to BEFORE_TRACKING)
            }
        }
        state.achievementsBackfilled = true
    }

    /**
     * Évalue les exploits et retourne ceux qui viennent d'être débloqués.
     * Le journal reçoit un message groupé ; le toast est émis par l'UI.
     */
    fun check(state: GameState, now: Long = System.currentTimeMillis()): List<String> {
        if (!state.achievementsBackfilled) initialize(state, backfill = false)
        val newly = mutableListOf<String>()
        ALL.asSequence()
            .filter { it.id != META_ID }
            .forEach { def ->
                if (def.id !in state.achievements && progress(def, state) >= def.target) {
                    newly += def.id
                }
            }
        val meta = byId.getValue(META_ID)
        if (meta.id !in state.achievements && progress(meta, state) >= meta.target) {
            newly += meta.id
        }
        if (newly.isNotEmpty()) {
            state.achievements = state.achievements + newly.associateWith { now }
            val text = if (newly.size == 1) {
                "Exploit débloqué · ${byId.getValue(newly.first()).titleFr}"
            } else {
                "${newly.size} exploits débloqués"
            }
            state.journal = GameEngine.addJournal(state, text, "good")
        }
        return newly
    }

    private fun seedCollections(state: GameState) {
        val owned = state.equipment + state.inventory + state.stash
        val known = (owned + discoveredTemplates(state)).distinctBy { it.name }
        known.forEach { item ->
            if (item.rarity.isNotBlank()) state.raritiesSeen = state.raritiesSeen + item.rarity
            if (isShield(item)) state.shieldsFound = state.shieldsFound + item.id
        }
        if (known.isNotEmpty()) {
            state.legendaryDrops = maxOf(
                state.legendaryDrops,
                known.count { it.rarity == "legendary" }
            )
        }
        state.maxFusionLevel = maxOf(
            state.maxFusionLevel,
            owned.maxOfOrNull { fusionLevelOf(it) } ?: 0
        )
        state.itemMaxLevelReached = state.itemMaxLevelReached || owned.any { isMaxLevel(it) }
        state.huntsCompleted = maxOf(
            state.huntsCompleted,
            state.firstSeen.values.count { it.source == "hunt" }
        )
        state.maxDailySteps = maxOf(state.maxDailySteps, state.stepsToday)
        state.bestWeeklySteps = maxOf(state.bestWeeklySteps, state.weeklySteps)
    }

    private fun discoveredTemplates(state: GameState): List<Item> {
        if (state.discoveredItems.isEmpty()) return emptyList()
        val names = state.discoveredItems.toSet()
        return (defaultEquipment() + defaultInventory() + GENERIC_LOOT + SHIELD_LOOT)
            .filter { templateBaseName(it.name) in names }
    }

    private fun templateBaseName(name: String): String =
        splitFusedName(name).first.substringBefore(" · ")
}
