/**
 * Constantes d'équilibrage de la webapp (P1).
 *
 * Source de vérité : `webapp/prototype/prototype.js` (TUNING), validée en P0
 * les 10/12/2026. Les valeurs sont recopiées telles quelles ; les ajouts P1
 * (vitesse du héros, gardiens) sont documentés plus bas.
 */
export const TUNING = Object.freeze({
  // --- Boucle ---
  STEP_MS: 50,                  // 20 Hz logique
  MAX_FRAME_MS: 250,            // dt plafonné (anti-spirale)

  // --- Distance ---
  METERS_PER_CLICK: 1.0,        // 1 clic = 1 m = 10 pas
  STEPS_PER_METER: 10,
  MAX_METERS_PER_CLICK: 5.0,    // plafond : au moins 2 clics par segment
  PALIER_LENGTH_M: 100,
  PORTAL_AT_M: 100,
  ENCOUNTER_EVERY_M: 20,        // 4 rencontres + 20 m d'approche du portail
  PALIERS: 10,
  STARTING_GOLD: 250,           // onboarding : bâton + une âme

  // --- Ferveur / combo ---
  FERVEUR_MAX: 100,
  FERVEUR_GAIN: 1.0,
  REGULARITY_MIN_MS: 120,
  REGULARITY_MAX_MS: 350,
  REGULARITY_MULT: 1.25,
  SPAM_MS: 80,
  ISOLATED_MS: 600,
  OUT_OF_RHYTHM_MULT: 0.5,
  FERVEUR_DECAY_PER_SEC: 5,
  FERVEUR_DECAY_DELAY_MS: 2000,
  FERVEUR_COMBO_PER_POINT: 0.01,

  // --- Frénésie ---
  FRENZY_HOLD_MS: 5000,
  FRENZY_DURATION_MS: 12000,
  FRENZY_COOLDOWN_MS: 60000,
  FRENZY_DISTANCE_MULT: 2.0,
  FRENZY_SPEED_MULT: 1.25,
  FRENZY_RETURN_FERVEUR: 50,

  // --- Camp / améliorations ---
  STAFF_M_PER_LEVEL: 0.2,
  STAFF_MAX_LEVEL: 10,
  STAFF_BASE_COST: 80,
  STAFF_GROWTH: 1.55,
  SOUL_MPS_PER_LEVEL: 0.1,
  SOUL_MAX_LEVEL: 10,
  SOUL_BASE_COST: 150,
  SOUL_GROWTH: 1.45,

  // --- Héros (combat P1 simplifié) ---
  HERO_BASE_ATQ: 18,
  HERO_ATQ_PER_PALIER: 3,
  HERO_BASE_HP: 130,
  HERO_HP_PER_PALIER: 25,
  // VIT = attaques de base par seconde. Dérivée du palier (+0,12 par palier),
  // elle remplace le `HERO_ATTACKS_PER_SEC` fixe du prototype. La croissance
  // compense le fait que P1 n'a ni équipement ni capacités pour augmenter la
  // puissance de combat ; elle reste sous le plafond de 180 ms en frénésie.
  HERO_BASE_VIT: 1.4,
  HERO_VIT_PER_PALIER: 0.12,
  ATTACK_FLOOR_MS: 180,

  // --- Monstres / gardiens ---
  ENEMY_INTERVAL_MS: 1500,
  BOSS_INTERVAL_MS: 1300,
  // Valeurs de démonstration P1 : le gardien reprend la base d'un monstre du
  // palier, puis applique ×5 PV et ×1,6 ATQ. À rééquilibrer avec les vraies
  // formules de gardien (annexe A) dans une phase ultérieure.
  BOSS_HP_MULT: 5,
  BOSS_ATQ_MULT: 1.6,

  // --- Combat ---
  CRIT_BASE: 0.05,
  CRIT_PER_FERVEUR: 0.0002,
  CRIT_MULT: 1.6,
  CRIT_CAP: 0.75,
  RECOVER_MS: 2500,

  // --- Contenu P1 (choix de jeu, pas une donnée exportée) ---
  // Le biome `crypts` exporte 15 créatures et 4 gardiens ; la v1 n'en utilise
  // que 8 (2 easy, 4 mid, 2 hard) et 2 gardiens.
  MOB_SUBSET: Object.freeze({ easy: 2, mid: 4, hard: 2 }),
  BOSS_COUNT: 2,

  // --- Butin / inventaire (P2) ---
  LOOT_BIOME: 'crypts',             // clé de items.json#byBiome
  LOOT_DROP_CHANCE: 0.35,           // combat normal ; gardien = 100 %
  LOOT_STAT_GROWTH: 0.12,           // stats × (1 + 0,12 × (niveau − 1))
  LOOT_VALUE_GROWTH: 0.15,          // valeur × (1 + 0,15 × (niveau − 1))
  LOOT_PITY_KILLS: 5,               // rareté >= rare garantie tous les 5 combats
  INVENTORY_MAX: 24,
  SELL_RATE: 0.5,                   // vente = 50 % de la valeur
  ITEM_MAX_LEVEL: 20,
  // Fusion façon Android : 3 objets (même slot, même rareté) -> 1 de rareté
  // supérieure. Gratuite, sans échec, stats = somme × ratio.
  FUSION_RATIO: 0.9,
  FUSION_VALUE_BASE: 120,                // valeur ajoutée = base + par palier
  FUSION_VALUE_PER_PALIER: 10,

  // --- Équipement (P2) ---
  VIT_CAP: 4.0,                     // plafond de VIT équipée
  // CRIT_CAP (0.75) est réutilisé pour le critique total (base + ferveur + équipement).

  // --- Coffre (P2) ---
  CHEST_COOLDOWN_MS: 2 * 60 * 60 * 1000,  // 2 h
  CHEST_GOLD_BASE: 50,
  CHEST_GOLD_PER_PALIER: 25,

  // --- Camp / repos (P2) ---
  REST_RATIONS_COST: 2,
  REST_HEAL_PCT: 0.35,

  // --- Ressources par les pas (P2, plan § 5.4) ---
  STEPS_PER_RATION: 200,   // 1 ration tous les 200 pas (clics uniquement)
  MAX_RATIONS: 30,
  STEPS_PER_SHARD: 500,    // 1 éclat tous les 500 pas (clics uniquement)
  MAX_SHARDS: 24,

  // --- Sets (P3.1) ---
  SET_ASSIGN_CHANCE: 0.30,  // objets rare+ : 30 % d'appartenir à un set
  LIFESTEAL_CAP: 0.50,      // vol de vie plafonné à 50 %
  DAMAGE_REDUCTION_CAP: 0.75,
  // CRIT_CAP (0.75) et VIT_CAP (4,0) sont réutilisés.

  // --- Consommables (P3.1) ---
  CONSUMABLE_DROP_MOB: 0.18,    // combat normal : 18 %, 1 objet
  CONSUMABLE_DROP_BOSS: 1.00,   // gardien : 100 %, 1–2 objets
  CONSUMABLE_DROP_CHEST: 0.70,  // coffre : 70 %, 1–2 objets
  CONSUMABLE_RICH_PALIER: 10,   // palier ≥ 10 : toutes les raretés
  BUFF_DEFAULT_DURATION_MS: 20000, // durée par défaut d'un effet de combat (0)
});

export default TUNING;
