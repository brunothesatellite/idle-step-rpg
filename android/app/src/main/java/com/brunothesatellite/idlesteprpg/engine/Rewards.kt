package com.brunothesatellite.idlesteprpg.engine

import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Facteur des récompenses plates (or de coffre, or des serments, etc.).
 *
 * Sous le palier 50, on conserve exactement le facteur milestone historique.
 * Au-delà, la récompense progresse de 3 % par palier, avec un plafond de ×12.
 */
fun rewardScale(floor: Int): Double {
    val safeFloor = floor.coerceAtLeast(1)
    val milestone = 1.0 + Balance.GOLD_MILESTONE_BONUS * (safeFloor / 10)
    val future = 1.0 + 0.03 * (safeFloor - 50).coerceAtLeast(0)
    return min(12.0, max(milestone, future))
}

/** Applique [rewardScale] à une récompense plate en or. */
fun flatReward(base: Int, floor: Int): Int =
    max(1, (base * rewardScale(floor)).roundToInt())

/**
 * XP de l'Autel de braise : cible 12 % du niveau courant, avec un plancher
 * de deux monstres normaux et l'ancienne récompense conservée pour le début
 * de partie.
 */
fun altarXp(floor: Int, playerLevel: Int): Int {
    val safeFloor = floor.coerceAtLeast(1)
    val safeLevel = playerLevel.coerceAtLeast(1)
    val legacy = (180 * min(
        60.0,
        1.0 + 0.12 * (safeFloor - 50).coerceAtLeast(0)
    )).roundToInt()
    val mobRef = mobXpReward(safeFloor, safeFloor, safeLevel, elite = false)
    val fromLevel = (xpNext(safeLevel) * 0.12).roundToInt()
    return max(legacy, max(fromLevel, 2 * mobRef))
}

/**
 * XP de la Statue du Serment : cible 6 % du niveau courant, avec un plancher
 * d'un monstre normal et l'ancienne récompense conservée pour le début de
 * partie.
 */
fun statueXp(floor: Int, playerLevel: Int): Int {
    val safeFloor = floor.coerceAtLeast(1)
    val safeLevel = playerLevel.coerceAtLeast(1)
    val legacy = flatReward(50, safeFloor)
    val mobRef = mobXpReward(safeFloor, safeFloor, safeLevel, elite = false)
    val fromLevel = (xpNext(safeLevel) * 0.06).roundToInt()
    return max(legacy, max(fromLevel, mobRef))
}

/**
 * XP d'un serment du jour : cible 6 % du niveau courant, avec un plancher
 * d'un monstre normal du palier courant et l'ancienne récompense conservée
 * pour le début de partie.
 *
 * `legacy = flatReward(baseGold, floor)` correspond à l'ancienne XP (égale à
 * l'or scalé du serment) ; `fromLevel = round(xpNext(playerLevel) × 0,06)`
 * donne 6 % du niveau par serment (même part que la Statue du Serment, soit
 * 18 % au maximum par jour pour trois serments) ; `mobRef` vaut l'XP d'un
 * monstre normal du palier courant. Le résultat est le maximum des trois.
 */
fun oathXp(baseGold: Int, floor: Int, playerLevel: Int): Int {
    val safeFloor = floor.coerceAtLeast(1)
    val safeLevel = playerLevel.coerceAtLeast(1)
    val legacy = flatReward(baseGold, safeFloor)
    val mobRef = mobXpReward(safeFloor, safeFloor, safeLevel, elite = false)
    val fromLevel = (xpNext(safeLevel) * 0.06).roundToInt()
    return max(legacy, max(fromLevel, mobRef))
}

/** Part du niveau courant représentée par une récompense d'XP, en pourcentage arrondi. */
fun specialXpLevelPercent(xp: Int, playerLevel: Int): Int {
    val required = xpNext(playerLevel.coerceAtLeast(1))
    return if (required <= 0) 0 else ((xp.toDouble() / required) * 100.0).roundToInt()
}
