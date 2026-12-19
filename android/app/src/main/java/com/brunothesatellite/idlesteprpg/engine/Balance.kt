package com.brunothesatellite.idlesteprpg.engine

/**
 * Source de vérité des constantes d'équilibrage.
 *
 * - [Current] est le socle 0.20.0 encore actif (monstres, élites, profondeur, XP).
 * - [Target] contient les valeurs de référence branchées au fil des lots ; elles font foi
 *   là où elles sont migrées.
 *
 * Toute modification doit être répercutée dans `tools/equilibrage/balance_constants.py`
 * et vérifiée par `tools/equilibrage/check_constants.py`.
 */
object Balance {
    const val VERSION = "0.37.16"

    // --- Comportement courant (0.20.0) ---
    const val XP_BASE = 120.0
    const val XP_GROWTH = 1.2
    const val XP_MOB_BASE = 12
    const val XP_MOB_PER_LEVEL = 5
    const val XP_ELITE_MULT = 1.8
    const val XP_BOSS_MULT = 10
    const val FARM_XP_MULT = 0.5

    const val HERO_ATK_BASE = 18
    const val HERO_ATK_PER_LEVEL = 3
    const val HERO_ATK_PER_CAMP = 3
    const val HERO_ATK_PER_MILESTONE = 2
    const val HERO_HP_BASE = 150
    const val HERO_HP_PER_LEVEL = 18
    const val HERO_HP_PER_CAMP = 30
    const val HERO_HP_PER_MILESTONE = 12
    const val HERO_VIT_BASE = 1.0
    const val HERO_VIT_PER_LEVEL = 0.01
    const val HERO_VIT_PER_CAMP = 0.025
    const val HERO_CRIT_BASE = 10
    const val HERO_REGEN_BASE = 0.6
    const val HERO_MIN_INTERVAL_MS = 300.0

    const val CAMP_BLADE_COST_BASE = 45.0
    const val CAMP_BLADE_COST_MULT = 1.20
    const val CAMP_BREATH_COST_BASE = 40.0
    const val CAMP_BREATH_COST_MULT = 1.18
    const val CAMP_SWIFT_COST_BASE = 70.0
    const val CAMP_SWIFT_COST_MULT = 1.24

    const val DEPTH_START_FLOOR = 10
    const val DEPTH_CAP = 40.0
    const val MOB_DEPTH_BASE = 1.12
    const val BOSS_DEPTH_BASE = 1.08
    const val TARGET_WEIGHT_START = 20.0
    const val TARGET_WEIGHT_FULL = 35.0

    const val MOB_HP_TARGET_BASE = 26.0
    const val MOB_HP_TARGET_STEP = 0.08
    const val MOB_ATK_TARGET_BASE = 9.0
    const val MOB_ATK_TARGET_STEP = 0.028
    const val BOSS_HP_TARGET_BASE = 72.0
    const val BOSS_HP_TARGET_STEP = 0.20
    const val BOSS_ATK_TARGET_BASE = 3.6
    const val BOSS_ATK_TARGET_STEP = 0.012

    const val MOB_HP_BASE = 55.0
    const val MOB_HP_PER_LEVEL = 34.0
    const val MOB_ATK_BASE = 6.0
    const val MOB_ATK_PER_LEVEL = 2.2
    const val MOB_INTERVAL_MS = 1250.0

    const val ELITE_CHANCE = 0.06
    const val ELITE_HP_MULT = 1.45
    const val ELITE_ATK_MULT = 1.05
    const val ELITE_LEVEL_BONUS = 1
    const val ELITE_INTERVAL_MS = 1100.0

    const val BOSS_LEVEL_OFFSET = 2
    const val BOSS_PHASE_THRESHOLD = 0.5
    const val BOSS_PHASE_INTERVAL_MS = 950.0
    const val BOSS_ENRAGE_AFTER_MS = 15_000.0
    const val BOSS_ENRAGE_STEP_MS = 5_000.0
    const val BOSS_ENRAGE_STEP = 0.25
    const val BOSS_ENRAGE_CAP = 0.75
    const val SHIELD_REDUCTION = 0.40
    const val SHIELD_DURATION_MS = 3_000.0
    const val BOSS_ABILITY_FIRST_MS = 6_500.0
    const val BOSS_ABILITY_INTERVAL_MS = 7_000.0
    const val BOSS_REGEN_RATE = 0.005

    const val BOSS_MOD_BLINDED_HP = 1.25
    const val BOSS_MOD_BERSERK_ATK = 1.30
    const val BOSS_MOD_REGEN_HP = 1.12
    const val BOSS_MOD_THIEF_ATK = 1.10
    const val BOSS_MOD_FAST_INTERVAL_MS = 900.0

    const val FARM_LEVEL_OFFSET = 2
    const val FARM_HP_MULT = 0.65
    const val FARM_ATK_MULT = 0.6
    const val FARM_HEAL_RATIO = 0.08

    const val RARITY_UNCOMMON = 1.25
    const val RARITY_RARE = 1.6
    const val RARITY_EPIC = 2.0
    const val RARITY_LEGENDARY = 2.4
    const val FUSION_RATIO = 0.75
    const val FUSION_NUMERATOR = 3
    const val FUSION_DENOMINATOR = 4

    const val SHARDS_CAP = 24
    const val RATIONS_CAP = 24
    const val AUTO_RATION_THRESHOLD = 0.30
    const val AUTO_RATION_HEAL = 0.35
    const val DEFEAT_HP_RATIO = 0.6
    const val LEVEL_UP_HEAL = 0.25
    const val BOSS_BLESSING_STEP = 0.25
    const val BOSS_BLESSING_CAP = 0.75

    const val REWARD_MOB_CAP = 6.0
    const val REWARD_BOSS_CAP = 10.0
    const val GOLD_MILESTONE_BONUS = 0.05

    const val BOSS_SHARDS = 3
    const val BOSS_RATIONS = 2
    const val MILESTONE_SHARDS = 8
    const val MOB_RATION_CHANCE = 0.10
    const val ELITE_SHARD_CHANCE = 0.20
    const val CHEST_CHANCE = 0.18
    const val LOOT_EPIC_LEGENDARY_CHANCE = 0.12
    const val LOOT_RARE_LEGENDARY_CHANCE = 0.03
    const val LOOT_EFFECT_CHANCE = 0.35
    const val LOOT_SET_CHANCE = 0.30
    const val SHIELD_DROP_CHANCE = 0.10

    // Sorts de gardien (P3). Coût = base + multiplicateur × palier.
    const val SPELL_ICE_BASE_COST = 100
    const val SPELL_ICE_FLOOR_COST = 2
    const val SPELL_FIRE_BASE_COST = 250
    const val SPELL_FIRE_FLOOR_COST = 3
    const val SPELL_SMITE_BASE_COST = 2500
    const val SPELL_SMITE_FLOOR_COST = 10
    const val SPELL_FREEZE_MS = 4000.0
    const val SPELL_FIRE_HP_PCT = 0.20
    const val LOOT_UNIDENTIFIED_CHANCE = 0.10

    /** Décisions validées le 24/11/2026, à brancher dans les lots suivants. */
    object Target {
        const val XP_GROWTH = 1.09
        // Extension 1-500 : la courbe d'XP reprend une croissance plus douce
        // après le niveau 100 pour que les 4 arcs restent franchissables.
        const val EXTENSION_XP_LEVEL = 100
        const val EXTENSION_XP_GROWTH = 1.045
        // Multiplicateur d'arc : +35 % ATQ/PV et +5 % VIT par tranche de 100 paliers.
        const val ARC_SIZE = 100
        const val ARC_ATK_PCT = 0.35
        const val ARC_HP_PCT = 0.35
        const val ARC_VIT_PCT = 0.05
        const val EXTENSION_START_FLOOR = 101
        const val EXTENSION_CAMP_LEVEL = 60
        /** Plafond unique de puissance des objets, sans frontière 101. */
        const val ITEM_POWER_CAP = 16.0
        const val EXTENSION_ITEM_MAX_LEVELS = 40
        const val XP_FLOOR_MULT = 0.12
        const val XP_CATCHUP_LEVEL_GAP = 4
        const val XP_CATCHUP_MULT = 1.25
        const val LOOT_FLOOR_SCALE = 0.055
        /**
         * Affixes en pourcentage (critique, VIT) : courbes dédiées, douces et
         * plafonnées par rareté, au lieu de subir l'échelle des stats plates.
         */
        const val LOOT_CRIT_FLOOR_SCALE = 0.006
        const val LOOT_CRIT_SCALE_CAP = 1.6
        const val LOOT_VIT_FLOOR_SCALE = 0.06
        const val LOOT_VIT_SCALE_CAP = 5.0
        const val ITEM_CRIT_PCT_CAP = 23
        const val ITEM_VIT_PCT_CAP = 100
        /** Plafond de VIT appliqué aux objets legacy lors de la migration. */
        const val LEGACY_ITEM_VIT_PCT_CAP = 120
        const val ITEM_MAX_LEVELS = 20
        const val ITEM_GROWTH = 0.04
        /** Plafond global d'un nouvel objet ou d'une fusion, au-dessus du palier. */
        const val ITEM_FLOOR_CAP = 25
        const val MAX_CAMP_LEVEL = 30
        const val CAMP_ATK_PCT = 0.015
        const val CAMP_HP_PCT = 0.015
        const val CAMP_VIT_PCT = 0.01
        const val CAMP_COST_FLOOR_FACTOR = 0.04
        const val RARITY_UNCOMMON = 1.15
        const val RARITY_RARE = 1.5
        const val RARITY_EPIC = 1.9
        const val RARITY_LEGENDARY = 2.4
        const val LIFESTEAL_CAP = 0.25
        const val DAMAGE_REDUCTION_CAP = 0.40
        const val CRIT_CAP = 75.0
        const val CRIT_DAMAGE_CAP = 1.0
        const val BOSS_DAMAGE_CAP = 0.5
        const val RATIONS_CAP = 30
        const val BOSS_RATIONS = 2
        const val BOSS_VICTORY_HP_CAP = 0.65
        const val CHEST_RATIONS = 3
        const val MOB_RATION_CHANCE = 0.25
        const val ELITE_RATION_GUARANTEED = 1
        const val FARM_HEAL_RATIO = 0.10
        const val FREE_REST_HEAL = 0.25
        const val FREE_REST_PER_DAY = 3
        const val HOLD_FLOOR_SHARDS = 1
        const val HOLD_FLOOR_RATIONS = 1
        const val FARM_BOSS_REWARD_CAP = 5
        const val AUTO_RATION_THRESHOLD = 0.40
        /** À pression pleine (palier 81 et plus), l'auto-ration attend 30 % de PV. */
        const val AUTO_RATION_THRESHOLD_FULL = 0.30
        const val AUTO_RATION_HEAL = 0.45
        /** Auto-ration sous pression : 3/4 du soin normal (33,75 % PV). */
        const val AUTO_RATION_PRESSURE_MULT = 0.75
        const val VIT_CAP = 4.0
        const val HERO_MIN_INTERVAL_MS = 180.0
        const val BOSS_LEVEL_OFFSET = 1
        const val SHIELD_REDUCTION = 0.35
        const val SHIELD_DURATION_MS = 3_000.0
        const val SHIELD_PERIOD_MS = 8_000.0
        const val BOSS_ABILITY_INTERVAL_MS = 7_000.0
        /** TTK visé pour un gardien avec le stuff de référence. */
        const val BOSS_TARGET_TTK = 19.5
        /** Plancher dur de TTK gardien pour les builds sur-stuffés. */
        const val BOSS_TTK_FLOOR = 12.0
        /** Diviseurs d'ATQ par capacité : plus la capacité frappe fort, plus le diviseur est grand. */
        const val BOSS_DIV_SHIELD = 14.5
        const val BOSS_DIV_BREATH = 19.0
        const val BOSS_DIV_PRESSURE = 16.0
        const val BOSS_DIV_RUPTURE = 20.5
        const val BOSS_DIV_SLAM = 17.5
        const val BOSS_DIV_DRAIN = 18.0
        const val BOSS_DIV_ROOTS = 18.0
        const val BOSS_DIV_ACID = 17.5
        const val BOSS_DIV_REGEN = 17.0
        const val BOSS_DIV_DEFAULT = 18.0
        /** Portail en fin de palier : 10 segments de 10 m = 1 000 pas. */
        const val GATE_METERS = 100.0
        const val BOSS_ENRAGE_AFTER_MS = 25_000.0
        const val BOSS_ENRAGE_STEP = 0.15
        const val BOSS_ENRAGE_CAP = 0.60
        /** Pression : déclenchement quand le gardien a perdu 1/3 de ses PV. */
        const val BOSS_PRESSURE_THRESHOLD = 0.6666666667
        /** La pression monte de 0 à 100 % entre le palier 1 et ce palier. */
        const val BOSS_PRESSURE_RAMP_END = 81
        const val BOSS_PRESSURE_ATK_MULT = 1.40
        const val BOSS_PRESSURE_HEAL_CUT = 0.50
        /** Second palier de pression : à 50 % PV, soins -75 %, ATQ +18 %. */
        const val BOSS_PRESSURE_STAGE2_THRESHOLD = 0.50
        const val BOSS_PRESSURE_STAGE2_ATK_MULT = 1.18
        const val BOSS_PRESSURE_STAGE2_HEAL_CUT = 0.75
        /** Les potions manuelles ne subissent jamais plus de -40 % de soin. */
        const val POTION_HEAL_CUT_CAP = 0.40
        /** Onde de choc télégraphiée, en % des PV max du héros. */
        const val BOSS_PRESSURE_BURST_1 = 0.13
        const val BOSS_PRESSURE_BURST_2 = 0.18
        const val BOSS_BURST_DELAY_MS = 1_200.0
        /** Les soins passifs sont verrouillés après chaque capacité. */
        const val BOSS_HEAL_LOCK_MS = 3_000.0
        /** Cooldown global des soins manuels, et cooldown long de l'élixir. */
        const val HEAL_COOLDOWN_MS = 3_000.0
        const val ELIXIR_COOLDOWN_MS = 15_000.0
        /**
         * Scaling PV du gardien : courbe à deux pentes pour que l'ATQ reste
         * rentable au-delà du genou de ratio.
         * - ratio <= genou : ratio^0.90 (protection du sous-stuff) ;
         * - ratio > genou : genou^0.90 × (ratio / genou)^0.60 ;
         * - plancher de TTK à 12 s pour les builds sur-stuffés.
         * L'ATQ reste plafonnée à 1,40 : à 15-20 s, le gardien porte déjà
         * 12-16 coups, donc monter l'ATQ rendrait le combat létal.
         */
        const val BOSS_POWER_HP_KNEE = 2.0
        const val BOSS_POWER_HP_LOW_EXPONENT = 0.90
        const val BOSS_POWER_HP_EXPONENT = 0.60
        const val BOSS_POWER_HP_LIMIT = 10.0
        const val BOSS_POWER_ATK_MAX = 1.40
        /**
         * Au-delà du genou normal (ratio EHP 3,5), l'ATQ gardien reprend une
         * pente douce jusqu'à ×2,0 à ratio 4,0, uniquement aux paliers 81-499.
         * Les builds dans la zone normale (debug incluse) restent inchangés.
         */
        const val BOSS_POWER_ATK_HIGH_KNEE = 3.5
        const val BOSS_POWER_ATK_HIGH_REF = 4.0
        const val BOSS_POWER_ATK_HIGH_MAX = 2.0
        /** Les caps de puissance montent de 1,0 à leur maximum jusqu'à ce palier. */
        const val BOSS_POWER_RAMP_END = 81
        /** Attrition des monstres normaux : scaling borné sur la puissance réelle. */
        const val ADAPTIVE_MOB_START_FLOOR = 50
        const val ADAPTIVE_MOB_FULL_FLOOR = 70
        const val MOB_POWER_HP_EXPONENT = 0.55
        const val MOB_POWER_HP_MAX = 2.50
        const val MOB_POWER_ATK_EXPONENT = 0.45
        const val MOB_POWER_ATK_MAX = 1.50
        /** Plancher des courbes de monstres : évite les combats à 0,0 s après 300. */
        const val MOB_HP_TARGET_FLOOR = 6.0
        const val MOB_ATK_TARGET_FLOOR = 2.5
        /**
         * Soulagement d'attrition des monstres normaux sous le palier 50 :
         * plein de 25 à 50, puis fondu jusqu'à 70. Au-dessus, les courbes
         * normales et le scaling adaptatif reprennent la main.
         */
        const val ATTRITION_RELIEF_START_FLOOR = 20
        const val ATTRITION_RELIEF_FULL_FLOOR = 25
        const val ATTRITION_RELIEF_HOLD_FLOOR = 50
        const val ATTRITION_RELIEF_END_FLOOR = 70
        const val ATTRITION_RELIEF_ATK_MULT = 0.55
        const val ATTRITION_RELIEF_HP_MULT = 0.60
        const val ENDGAME_RAMP_START = 81
        const val ENDGAME_FINAL_FLOOR = 500
        const val ENDGAME_ENEMY_MULT_START = 1.15
        const val ENDGAME_ENEMY_MULT_END = 1.35
        const val ENDGAME_BOSS_HP_MULT = 1.10
        const val ENDGAME_BOSS_ATK_MULT = 1.05
        const val FINAL_BOSS_HP_MULT = 1.35
        const val FINAL_BOSS_ATK_MULT = 0.70
        /** Le boss final reçoit le scaling d'ATQ, mais borné plus bas. */
        const val FINAL_BOSS_POWER_ATK_MAX = 2.50
        const val LEVEL_GAP_FREE = 4
        const val LEVEL_GAP_PCT = 0.02
        const val LEVEL_GAP_CAP = 1.25
        /** Plafond de gap plus doux sur les premiers paliers, avant le 100. */
        const val LEVEL_GAP_CAP_EARLY = 1.15
        const val LEVEL_GAP_CAP_RAMP_END = 100
        const val EARLY_CURVE_PEAK_START = 6
        const val EARLY_CURVE_PEAK_END = 8
        const val EARLY_CURVE_END = 20
        const val EARLY_HP_MAX = 3.0
        const val EARLY_ATK_MAX = 2.5
        const val DEFEAT_XP_RATIO = 0.25
        const val LIFESTEAL_PER_SECOND_CAP = 0.03
        const val PITY_HP_STEP = 0.07
        const val PITY_CAP = 0.25
        const val FUSION_RATIO = 0.90
        const val LOOT_PITY_RARE_KILLS = 5
        const val LOOT_PITY_SET_BOSSES = 10
    }
}
