package com.brunothesatellite.idlesteprpg.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.brunothesatellite.idlesteprpg.R
import com.brunothesatellite.idlesteprpg.engine.Balance
import com.brunothesatellite.idlesteprpg.engine.CONSUMABLES
import com.brunothesatellite.idlesteprpg.engine.ConsumableTemplate
import com.brunothesatellite.idlesteprpg.engine.GameEngine
import com.brunothesatellite.idlesteprpg.engine.GameState
import com.brunothesatellite.idlesteprpg.engine.statsOf
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

/**
 * Source d'horloge vivante pour les effets Compose longs.
 *
 * [GameState] est immuable : chaque tick/mutation produit une nouvelle
 * instance. Une boucle `LaunchedEffect(Unit)` qui capture directement le
 * paramètre `state` reste donc figée sur l'instance du premier rendu et
 * n'avance plus après la reprise. On met à jour cette référence à chaque
 * recomposition et la boucle lit toujours la dernière version.
 */
internal class GameClockSource(initial: GameState) {
    var state: GameState = initial
    fun now(): Long = GameEngine.gameNow(state)
}

@Composable
internal fun rememberGameClock(state: GameState, intervalMs: Long = 50L): Long {
    val source = remember { GameClockSource(state) }
    source.state = state
    var clock by remember { mutableLongStateOf(source.now()) }
    LaunchedEffect(source) {
        while (true) {
            delay(intervalMs)
            clock = source.now()
        }
    }
    return clock
}

internal data class ConsumableCardState(
    val template: ConsumableTemplate,
    val quantity: Int,
    val healing: Boolean,
    val elixir: Boolean,
    val totalCooldownMs: Double,
    val remainingMs: Double,
    val cooling: Boolean,
    val usable: Boolean
)

/**
 * Calcule l'état d'affichage de chaque consommable possédé à l'horloge de jeu
 * [clock]. Partagé entre le SAC et l'onglet Inventaire > Consommables pour
 * que les deux chemins appliquent exactement les mêmes règles de cooldown.
 */
internal fun consumableCardStates(
    state: GameState,
    clock: Long,
    pendingHealUntil: Long = 0L,
    pendingElixirUntil: Long = 0L
): List<ConsumableCardState> {
    val stats = statsOf(state)
    val fight = state.fight
    return CONSUMABLES.mapNotNull { template ->
        val quantity = state.consumables[template.id] ?: 0
        if (quantity <= 0) return@mapNotNull null
        val healing = isHealingEffect(template.effect)
        val elixir = template.id == "elixir_veilleur"
        val totalCooldown = if (elixir) {
            Balance.Target.ELIXIR_COOLDOWN_MS
        } else {
            Balance.Target.HEAL_COOLDOWN_MS
        }
        val remaining = if (fight != null && healing) {
            maxOf(
                (fight.healCooldownUntil - clock).coerceAtLeast(0L),
                if (elixir) {
                    (fight.elixirCooldownUntil - clock).coerceAtLeast(0L)
                } else {
                    0L
                },
                (pendingHealUntil - clock).coerceAtLeast(0L),
                if (elixir) {
                    (pendingElixirUntil - clock).coerceAtLeast(0L)
                } else {
                    0L
                }
            ).toDouble()
        } else {
            0.0
        }
        val cooling = remaining > 0.0
        val usable = !cooling && when {
            template.context == "combat" && state.fight == null -> false
            template.effect == "heal_pct" || template.effect == "full_heal" -> state.hp < stats.maxHp
            template.effect == "heal_ration" -> state.hp < stats.maxHp
            template.effect == "ferveur" -> state.ferveur < 100
            template.effect == "heal_ferveur" -> state.hp < stats.maxHp || state.ferveur < 100
            else -> true
        }
        ConsumableCardState(
            template = template,
            quantity = quantity,
            healing = healing,
            elixir = elixir,
            totalCooldownMs = totalCooldown,
            remainingMs = remaining,
            cooling = cooling,
            usable = usable
        )
    }
}

/**
 * Liste partagée des consommables. [overlay] conserve la présentation du SAC
 * (lignes pleine largeur dans l'overlay) ; sinon on rend les cartes de
 * l'onglet Inventaire.
 */
@Composable
internal fun ConsumableCards(
    state: GameState,
    clock: Long,
    onUse: (String) -> Unit,
    overlay: Boolean
) {
    var pendingHealUntil by remember { mutableLongStateOf(0L) }
    var pendingElixirUntil by remember { mutableLongStateOf(0L) }
    val fight = state.fight
    val healCut = fight?.healCut ?: 0.0
    consumableCardStates(state, clock, pendingHealUntil, pendingElixirUntil).forEach { card ->
        val template = card.template
        val onUseClick = {
            if (fight != null && card.healing) {
                val t = GameEngine.gameNow(state)
                pendingHealUntil = t + Balance.Target.HEAL_COOLDOWN_MS.toLong()
                if (card.elixir) {
                    pendingElixirUntil = t + Balance.Target.ELIXIR_COOLDOWN_MS.toLong()
                }
            }
            onUse(template.id)
        }
        val content: @Composable () -> Unit = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (overlay) Panel2 else Panel)
                        .border(
                            1.dp,
                            rarityColor(template.rarity).copy(alpha = 0.6f),
                            RoundedCornerShape(4.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    AssetIcon(template.icon, 28.dp)
                    if (card.cooling) {
                        CooldownOverlay(
                            card.remainingMs,
                            card.totalCooldownMs,
                            Modifier.fillMaxSize()
                        )
                    }
                }
                Spacer(Modifier.width(7.dp))
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            consumableNameRes(template.id),
                            modifier = Modifier.weight(1f),
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            color = Parchment,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            "×${card.quantity}",
                            fontFamily = Press,
                            fontSize = 6.sp,
                            color = Gold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                    val base = (template.magnitude * 100).roundToInt()
                    val effective =
                        (template.magnitude * consumableHealFactor(healCut) * 100).roundToInt()
                    val pressuredHeal = card.healing && fight != null && healCut > 0.0
                    Text(
                        if (pressuredHeal) {
                            stringResource(
                                R.string.overlay_bag_heal_effective,
                                base,
                                effective
                            )
                        } else {
                            consumableDescRes(template.id)
                        },
                        fontSize = if (overlay) 6.3.sp else 6.2.sp,
                        color = if (pressuredHeal) Blood else Muted,
                        lineHeight = 9.sp,
                        minLines = if (card.healing) 2 else 1,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        Modifier.padding(top = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            rarityLabelRes(template.rarity),
                            fontSize = 6.sp,
                            color = rarityColor(template.rarity),
                            maxLines = 1
                        )
                        Text(
                            stringResource(
                                if (card.healing) {
                                    R.string.overlay_bag_heal_tag
                                } else {
                                    R.string.overlay_bag_buff_tag
                                }
                            ),
                            fontSize = 6.sp,
                            color = if (card.healing) GoldLight else Muted,
                            maxLines = 1
                        )
                        Text(
                            contextLabelRes(template.context),
                            modifier = Modifier.weight(1f),
                            fontSize = 6.sp,
                            color = if (template.context == "combat") Ember else Green,
                            maxLines = 2
                        )
                    }
                }
                Spacer(Modifier.width(if (overlay) 6.dp else 5.dp))
                val actionText = if (card.cooling) {
                    stringResource(R.string.overlay_bag_recharge)
                } else {
                    stringResource(
                        if (overlay) R.string.overlay_bag_use else R.string.dashboard_use
                    )
                }
                if (overlay) {
                    OverlayAction(
                        actionText,
                        Modifier.width(92.dp),
                        onUseClick,
                        primary = true,
                        enabled = card.usable
                    )
                } else {
                    SmallAction(
                        actionText,
                        Modifier.widthIn(min = 82.dp),
                        onUseClick,
                        primary = true,
                        enabled = card.usable
                    )
                }
            }
        }
        if (overlay) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Panel)
                    .border(
                        1.dp,
                        rarityColor(template.rarity).copy(alpha = 0.5f),
                        RoundedCornerShape(6.dp)
                    )
                    .padding(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                content()
            }
        } else {
            PixelCard(
                Modifier.fillMaxWidth(),
                borderColor = rarityColor(template.rarity).copy(alpha = 0.5f),
                background = Panel2
            ) {
                content()
            }
            Spacer(Modifier.height(4.dp))
        }
    }
}
