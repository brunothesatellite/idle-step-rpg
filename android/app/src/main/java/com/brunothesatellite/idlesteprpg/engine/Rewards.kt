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
 * XP de l'offrande de 2 éclats. L'early game reste à 180 XP ; la récompense
 * monte ensuite de 12 % par palier, plafonnée à ×60.
 */
fun altarXp(floor: Int): Int =
    (180 * min(60.0, 1.0 + 0.12 * (floor.coerceAtLeast(1) - 50).coerceAtLeast(0))).roundToInt()
