package com.brunothesatellite.idlesteprpg.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.brunothesatellite.idlesteprpg.R
import com.brunothesatellite.idlesteprpg.engine.GuardianVictorySummary
import com.brunothesatellite.idlesteprpg.engine.Item
import com.brunothesatellite.idlesteprpg.engine.consumableById
import com.brunothesatellite.idlesteprpg.engine.isShield
import kotlinx.coroutines.delay

/**
 * Récapitulatif bloquant d'une victoire contre un gardien : butin d'abord,
 * puis gains. Le joueur ne peut le fermer que par le bouton principal ou le
 * bouton Retour. Un battement de 500 ms laisse lire la fin du combat avant
 * l'apparition du panneau.
 */
@Composable
fun GuardianVictoryOverlay(
    summary: GuardianVictorySummary,
    reducedMotion: Boolean,
    onDismiss: () -> Unit
) {
    var revealed by remember(summary.id) { mutableStateOf(false) }
    LaunchedEffect(summary.id) {
        delay(500)
        revealed = true
    }
    val alpha by animateFloatAsState(
        targetValue = if (revealed) 1f else 0f,
        animationSpec = tween(durationMillis = if (reducedMotion) 1 else 220),
        label = "guardianVictoryFade"
    )
    val accent = if (summary.smited) Ember else Gold
    val cardBackground = Brush.verticalGradient(
        listOf(Color(0xFF251A31), Color(0xFF130E1C))
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Ink.copy(alpha = 0.88f * alpha))
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        event.changes.forEach { it.consume() }
                    }
                }
            }
            .semantics { liveRegion = LiveRegionMode.Polite },
        contentAlignment = Alignment.Center
    ) {
        if (!revealed) return@Box

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 20.dp),
            contentAlignment = Alignment.Center
        ) {
            val wide = maxWidth >= 620.dp || maxWidth > maxHeight
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = if (wide) 760.dp else 480.dp)
                    .heightIn(max = maxHeight)
                    .graphicsLayer {
                        this.alpha = alpha
                        translationY = (1f - alpha) * 22f
                    }
                    .clip(RoundedCornerShape(12.dp))
                    .background(cardBackground)
                    .border(1.dp, accent.copy(alpha = 0.68f), RoundedCornerShape(12.dp)),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    if (wide) {
                        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            Column(Modifier.weight(1f)) {
                                GuardianVictoryHeader(summary)
                                Spacer(Modifier.size(12.dp))
                                GuardianGainsSection(summary)
                                GuardianMilestoneBanner(summary)
                            }
                            Column(Modifier.weight(1f)) {
                                GuardianLootSection(summary)
                            }
                        }
                    } else {
                        GuardianVictoryHeader(summary)
                        Spacer(Modifier.size(12.dp))
                        GuardianLootSection(summary)
                        Spacer(Modifier.size(12.dp))
                        GuardianGainsSection(summary)
                        GuardianMilestoneBanner(summary)
                    }
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    GoldButton(
                        text = stringResource(
                            if (summary.ending) R.string.overlay_guardian_victory_ending
                            else R.string.overlay_continue
                        ),
                        modifier = Modifier.fillMaxWidth(),
                        onClick = onDismiss
                    )
                    Spacer(Modifier.size(5.dp))
                    Text(
                        stringResource(R.string.overlay_guardian_victory_added),
                        fontSize = 6.sp,
                        color = Muted,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun GuardianVictoryHeader(summary: GuardianVictorySummary) {
    val title = if (summary.smited) {
        stringResource(R.string.overlay_guardian_victory_smited)
    } else {
        stringResource(R.string.overlay_guardian_victory_title)
    }
    val bossName = creatureNameRes(summary.bossName)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .semantics { liveRegion = LiveRegionMode.Polite },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            title,
            fontFamily = Press,
            fontSize = 9.sp,
            color = if (summary.smited) Ember else GoldLight,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.size(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Panel2)
                    .border(
                        1.dp,
                        if (summary.smited) Ember.copy(alpha = 0.6f) else Blood.copy(alpha = 0.55f),
                        RoundedCornerShape(6.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                AssetImage(
                    path = summary.bossIcon,
                    modifier = Modifier.size(54.dp),
                    contentDescription = bossName
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    bossName,
                    fontFamily = Press,
                    fontSize = 9.sp,
                    color = GoldLight,
                    lineHeight = 13.sp
                )
                Spacer(Modifier.size(2.dp))
                Text(
                    stringResource(R.string.gate_level, summary.clearedFloor, summary.bossLevel),
                    fontSize = 6.5.sp,
                    color = Muted
                )
                if (summary.modifier.isNotBlank()) {
                    Text(
                        stringResource(R.string.gate_modifier, modifierLabelRes(summary.modifier)),
                        fontSize = 6.sp,
                        color = Blood
                    )
                }
            }
        }
        Spacer(Modifier.size(8.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(5.dp))
                .background(Panel2)
                .border(1.dp, accentLine(summary), RoundedCornerShape(5.dp))
                .padding(vertical = 6.dp, horizontal = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                if (summary.farm) {
                    stringResource(R.string.overlay_guardian_victory_floor_kept, summary.clearedFloor)
                } else {
                    stringResource(
                        R.string.overlay_guardian_victory_floor_progress,
                        summary.clearedFloor,
                        summary.resultingFloor
                    )
                },
                fontFamily = Press,
                fontSize = 7.5.sp,
                color = GoldLight,
                textAlign = TextAlign.Center
            )
        }
        if (summary.firstVictory) {
            Spacer(Modifier.size(5.dp))
            Text(
                stringResource(R.string.overlay_guardian_victory_codex),
                fontSize = 6.5.sp,
                color = Blue,
                textAlign = TextAlign.Center
            )
        }
    }
}

private fun accentLine(summary: GuardianVictorySummary): Color =
    if (summary.smited) Ember.copy(alpha = 0.45f) else Gold.copy(alpha = 0.45f)

@Composable
private fun GuardianLootSection(summary: GuardianVictorySummary) {
    Column(Modifier.fillMaxWidth()) {
        SectionLabel(
            stringResource(R.string.overlay_guardian_victory_loot),
            color = Gold
        )
        Spacer(Modifier.size(5.dp))
        val item = summary.item
        if (item == null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(6.dp))
                    .background(Panel)
                    .border(1.dp, Line, RoundedCornerShape(6.dp))
                    .padding(10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    stringResource(R.string.overlay_guardian_victory_no_loot),
                    fontSize = 7.sp,
                    color = Muted,
                    textAlign = TextAlign.Center,
                    lineHeight = 10.sp
                )
            }
        } else {
            GuardianLootCard(
                item = item,
                toStash = summary.itemToStash,
                isNew = summary.itemNew
            )
        }
        val consumables = summary.consumables.filterValues { it > 0 }
        if (consumables.isNotEmpty()) {
            Spacer(Modifier.size(8.dp))
            Text(
                stringResource(R.string.overlay_guardian_victory_consumables),
                fontSize = 6.sp,
                letterSpacing = 0.8.sp,
                color = Muted
            )
            Spacer(Modifier.size(4.dp))
            consumables.entries.toList().chunked(2).forEachIndexed { index, row ->
                if (index > 0) Spacer(Modifier.size(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    row.forEach { (id, quantity) ->
                        ConsumableLootChip(
                            id = id,
                            quantity = quantity,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun GuardianLootCard(
    item: Item,
    toStash: Boolean,
    isNew: Boolean
) {
    val identified = item.identified
    val accent = if (identified) rarityColor(item.rarity) else Ember
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(Panel2)
            .border(1.dp, accent.copy(alpha = 0.78f), RoundedCornerShape(6.dp))
            .padding(9.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(Panel)
                    .border(1.dp, accent.copy(alpha = 0.65f), RoundedCornerShape(5.dp)),
                contentAlignment = Alignment.Center
            ) {
                AssetImage(
                    path = item.icon,
                    modifier = Modifier.size(44.dp),
                    contentDescription = if (identified) {
                        localizedItem(item)
                    } else {
                        stringResource(R.string.overlay_mysterious_item)
                    }
                )
            }
            Spacer(Modifier.width(9.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        if (identified) rarityLabelRes(item.rarity)
                        else stringResource(R.string.overlay_unidentified_tag),
                        fontSize = 6.sp,
                        letterSpacing = 1.sp,
                        color = accent
                    )
                    if (isNew) {
                        Spacer(Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(3.dp))
                                .background(Gold)
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                        ) {
                            Text(
                                stringResource(R.string.overlay_guardian_victory_new),
                                fontSize = 5.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Ink,
                                maxLines = 1
                            )
                        }
                    }
                }
                Text(
                    if (identified) localizedItem(item)
                    else stringResource(R.string.overlay_mysterious_item),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = Parchment,
                    lineHeight = 15.sp
                )
                Text(
                    stringResource(R.string.overlay_slot_level, slotLabelRes(item.slot), item.level),
                    fontSize = 7.sp,
                    color = Muted
                )
                if (identified && isShield(item)) {
                    Text(
                        stringResource(R.string.item_shield_tag),
                        fontSize = 6.sp,
                        letterSpacing = 1.sp,
                        color = Gold
                    )
                }
            }
        }
        if (identified) {
            val stats = statLineRes(item)
            if (stats.isNotBlank()) {
                Spacer(Modifier.size(6.dp))
                Text(
                    stats,
                    fontSize = 7.sp,
                    color = Parchment.copy(alpha = 0.86f),
                    lineHeight = 10.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (item.effect.isNotBlank()) {
                Spacer(Modifier.size(2.dp))
                Text(
                    effectLabelRes(item.effect),
                    fontSize = 6.5.sp,
                    color = Legendary
                )
            }
            if (item.setName.isNotBlank()) {
                Spacer(Modifier.size(2.dp))
                Text(
                    setLabelRes(item.setName),
                    fontSize = 6.5.sp,
                    color = Blue
                )
            }
        } else {
            Spacer(Modifier.size(6.dp))
            Text(
                stringResource(R.string.overlay_guardian_victory_unidentified_hint),
                fontSize = 6.8.sp,
                color = Muted,
                lineHeight = 10.sp
            )
        }
        Spacer(Modifier.size(6.dp))
        Text(
            stringResource(
                if (toStash) R.string.overlay_guardian_victory_stash
                else R.string.overlay_guardian_victory_bag
            ),
            fontSize = 6.5.sp,
            fontWeight = FontWeight.Bold,
            color = if (toStash) Ember else Green
        )
    }
}

@Composable
private fun ConsumableLootChip(
    id: String,
    quantity: Int,
    modifier: Modifier = Modifier
) {
    val template = consumableById(id)
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(5.dp))
            .background(Panel)
            .border(1.dp, Line, RoundedCornerShape(5.dp))
            .padding(horizontal = 6.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AssetIcon(template?.icon ?: "item/misc_box.png", 18.dp)
        Spacer(Modifier.width(5.dp))
        Text(
            consumableNameRes(id),
            fontSize = 6.5.sp,
            color = Parchment,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Spacer(Modifier.width(4.dp))
        Text(
            "×$quantity",
            fontFamily = Press,
            fontSize = 6.5.sp,
            color = GoldLight,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun GuardianGainsSection(summary: GuardianVictorySummary) {
    Column(Modifier.fillMaxWidth()) {
        SectionLabel(
            stringResource(R.string.overlay_guardian_victory_gains),
            color = Gold
        )
        Spacer(Modifier.size(5.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            GainTile(
                label = stringResource(R.string.overlay_guardian_victory_gold),
                value = "+${formatInt(summary.gold)}",
                modifier = Modifier.weight(1f)
            )
            GainTile(
                label = stringResource(R.string.overlay_guardian_victory_xp),
                value = "+${formatInt(summary.xp)}",
                modifier = Modifier.weight(1f)
            )
        }
        if (summary.levelAfter > summary.levelBefore) {
            Spacer(Modifier.size(5.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(4.dp))
                    .background(Green.copy(alpha = 0.10f))
                    .border(1.dp, Green.copy(alpha = 0.35f), RoundedCornerShape(4.dp))
                    .padding(vertical = 4.dp, horizontal = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    stringResource(
                        R.string.overlay_guardian_victory_level_up,
                        summary.levelBefore,
                        summary.levelAfter
                    ),
                    fontSize = 6.8.sp,
                    fontWeight = FontWeight.Bold,
                    color = Green,
                    textAlign = TextAlign.Center
                )
            }
        }
        if (!summary.smited) {
            if (summary.farmRewardCapReached) {
                Spacer(Modifier.size(5.dp))
                Text(
                    stringResource(R.string.overlay_guardian_victory_farm_capped),
                    modifier = Modifier.fillMaxWidth(),
                    fontSize = 6.5.sp,
                    color = Ember,
                    textAlign = TextAlign.Center
                )
            } else {
                Spacer(Modifier.size(6.dp))
                val capped = stringResource(R.string.overlay_guardian_victory_capped)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    GainTile(
                        label = stringResource(R.string.overlay_guardian_victory_shards),
                        value = signed(summary.shards),
                        modifier = Modifier.weight(1f),
                        note = if (summary.shardsCapped) capped else null
                    )
                    GainTile(
                        label = stringResource(R.string.overlay_guardian_victory_rations),
                        value = signed(summary.rations),
                        modifier = Modifier.weight(1f),
                        note = if (summary.rationsCapped) capped else null
                    )
                }
            }
        }
    }
}

private fun signed(value: Int): String = if (value >= 0) "+$value" else value.toString()

@Composable
private fun GainTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    note: String? = null
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(5.dp))
            .background(Panel)
            .border(1.dp, Line, RoundedCornerShape(5.dp))
            .padding(vertical = 6.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            label,
            fontSize = 5.8.sp,
            letterSpacing = 0.7.sp,
            color = Muted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.size(2.dp))
        Text(
            value,
            fontFamily = Press,
            fontSize = 8.sp,
            color = GoldLight,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
        if (note != null) {
            Text(
                note,
                fontSize = 5.5.sp,
                color = Ember,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun GuardianMilestoneBanner(summary: GuardianVictorySummary) {
    if (summary.milestoneFloor <= 0) return
    if (summary.milestoneGold <= 0 && summary.milestoneShards <= 0) return
    val parts = buildList {
        if (summary.milestoneShards > 0) {
            add(
                stringResource(
                    R.string.overlay_guardian_victory_milestone_shards,
                    summary.milestoneShards
                )
            )
        }
        if (summary.milestoneGold > 0) {
            add(
                stringResource(
                    R.string.overlay_guardian_victory_milestone_gold,
                    formatInt(summary.milestoneGold)
                )
            )
        }
    }.joinToString(" · ")
    Spacer(Modifier.size(8.dp))
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(5.dp))
            .background(Gold.copy(alpha = 0.10f))
            .border(1.dp, Gold.copy(alpha = 0.55f), RoundedCornerShape(5.dp))
            .padding(vertical = 6.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            stringResource(R.string.overlay_guardian_victory_milestone, summary.milestoneFloor),
            fontFamily = Press,
            fontSize = 6.5.sp,
            color = GoldLight,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.size(3.dp))
        Text(
            parts,
            fontSize = 7.sp,
            color = Parchment,
            textAlign = TextAlign.Center
        )
    }
}
