package com.brunothesatellite.idlesteprpg.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.brunothesatellite.idlesteprpg.R
import com.brunothesatellite.idlesteprpg.engine.MAX_SHARDS
import com.brunothesatellite.idlesteprpg.engine.SetDuplicatesPreview
import com.brunothesatellite.idlesteprpg.engine.StashFusionPreview
import com.brunothesatellite.idlesteprpg.engine.StashPurgePreview
import com.brunothesatellite.idlesteprpg.engine.rarityRank

@Composable
private fun RarityCountsLine(
    label: Int,
    counts: Map<String, Int>
) {
    if (counts.isEmpty()) return
    val res = LocalContext.current.resources
    val parts = counts.entries
        .sortedWith(compareByDescending<Map.Entry<String, Int>> { rarityRank(it.key) }.thenBy { it.key })
        .joinToString(", ") { (rarity, count) ->
            res.getString(R.string.stash_rarity_count, rarityLabelRes(res, rarity), count)
        }
    Text(
        stringResource(label, parts),
        fontSize = 6.8.sp,
        color = Parchment.copy(alpha = 0.85f),
        lineHeight = 9.sp
    )
}

@Composable
private fun FusionPreviewContent(preview: StashFusionPreview) {
    if (preview.fusions <= 0) {
        Text(
            stringResource(R.string.dashboard_no_fusable),
            fontSize = 7.sp,
            color = Muted
        )
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(
            stringResource(
                R.string.stash_fuse_summary,
                preview.fusions,
                preview.legendaryProduced,
                formatLong(preview.valueGained)
            ),
            fontSize = 8.sp,
            fontWeight = FontWeight.Bold,
            color = GoldLight
        )
        RarityCountsLine(R.string.stash_fuse_produced, preview.producedByRarity)
        Text(
            stringResource(
                R.string.stash_fuse_remaining,
                preview.inventoryBefore,
                preview.inventoryAfter,
                preview.stashBefore,
                preview.stashAfter
            ),
            fontSize = 6.8.sp,
            color = Muted
        )
    }
}

@Composable
private fun PurgeNumbersContent(
    soldCount: Int,
    dismantledCount: Int,
    goldGained: Int,
    shardsBefore: Int,
    shardsAfter: Int,
    shardsGained: Int,
    soldByRarity: Map<String, Int>,
    dismantledByRarity: Map<String, Int>
) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        if (soldCount > 0) {
            Text(
                stringResource(R.string.stash_purge_sold, soldCount, formatInt(goldGained)),
                fontSize = 7.6.sp,
                color = GoldLight
            )
        }
        if (dismantledCount > 0) {
            Text(
                stringResource(R.string.stash_purge_dismantled, dismantledCount, shardsGained),
                fontSize = 7.6.sp,
                color = GoldLight
            )
        }
        if (shardsBefore >= MAX_SHARDS) {
            Text(
                stringResource(R.string.stash_purge_shards_max, shardsBefore, MAX_SHARDS),
                fontSize = 6.8.sp,
                color = Ember
            )
        } else {
            Text(
                stringResource(R.string.stash_purge_shards, shardsBefore, shardsAfter),
                fontSize = 6.8.sp,
                color = Muted
            )
        }
        RarityCountsLine(R.string.stash_purge_rarities_sold, soldByRarity)
        RarityCountsLine(R.string.stash_purge_rarities_dismantled, dismantledByRarity)
    }
}

@Composable
fun StashFusionDialog(
    preview: StashFusionPreview,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AppDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            Modifier.fillMaxWidth().padding(20.dp),
            contentAlignment = Alignment.Center
        ) {
            DialogFrame(contentPadding = 14.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        stringResource(R.string.stash_fuse_title),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = GoldLight,
                        modifier = Modifier.weight(1f)
                    )
                    CloseButton(onDismiss, size = 26.dp, bordered = false)
                }
                Spacer(Modifier.height(6.dp))
                DividerLine()
                Spacer(Modifier.height(8.dp))
                Text(
                    stringResource(R.string.stash_fuse_warning),
                    fontSize = 6.8.sp,
                    color = Ember,
                    lineHeight = 9.sp
                )
                Spacer(Modifier.height(8.dp))
                FusionPreviewContent(preview)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OverlayAction(
                        stringResource(R.string.overlay_cancel),
                        Modifier.weight(1f),
                        onDismiss
                    )
                    OverlayAction(
                        stringResource(R.string.stash_fuse_confirm),
                        Modifier.weight(1.25f),
                        onConfirm,
                        primary = true,
                        enabled = preview.fusions > 0
                    )
                }
            }
        }
    }
}

@Composable
fun StashPurgeDialog(
    preview: StashPurgePreview,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
    onFuseFirst: () -> Unit
) {
    val protectedCount = (preview.displayedCount - preview.eligibleCount).coerceAtLeast(0)
    AppDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            Modifier.fillMaxWidth().padding(20.dp),
            contentAlignment = Alignment.Center
        ) {
            DialogFrame(contentPadding = 14.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        stringResource(R.string.stash_purge_title),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = GoldLight,
                        modifier = Modifier.weight(1f)
                    )
                    CloseButton(onDismiss, size = 26.dp, bordered = false)
                }
                Spacer(Modifier.height(6.dp))
                DividerLine()
                Spacer(Modifier.height(8.dp))
                Text(
                    stringResource(R.string.stash_purge_warning),
                    fontSize = 6.8.sp,
                    color = Ember,
                    lineHeight = 9.sp
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    stringResource(
                        R.string.stash_purge_scope,
                        preview.displayedCount,
                        preview.eligibleCount,
                        protectedCount,
                        preview.protectedSetCount,
                        preview.protectedLockedCount,
                        preview.protectedUnidentifiedCount
                    ),
                    fontSize = 6.8.sp,
                    color = Muted,
                    lineHeight = 9.sp
                )
                if (preview.remainingFusions > 0) {
                    Spacer(Modifier.height(7.dp))
                    Text(
                        stringResource(R.string.stash_purge_fusion_warning, preview.remainingFusions),
                        fontSize = 7.sp,
                        color = Ember,
                        lineHeight = 9.sp
                    )
                    Spacer(Modifier.height(4.dp))
                    OverlayAction(
                        stringResource(R.string.stash_purge_fuse_first),
                        Modifier.fillMaxWidth(),
                        onFuseFirst,
                        primary = true
                    )
                }
                Spacer(Modifier.height(8.dp))
                if (preview.soldCount + preview.dismantledCount == 0) {
                    Text(
                        stringResource(R.string.stash_purge_empty),
                        fontSize = 7.sp,
                        color = Muted
                    )
                } else {
                    PurgeNumbersContent(
                        soldCount = preview.soldCount,
                        dismantledCount = preview.dismantledCount,
                        goldGained = preview.goldGained,
                        shardsBefore = preview.shardsBefore,
                        shardsAfter = preview.shardsAfter,
                        shardsGained = preview.shardsGained,
                        soldByRarity = preview.soldByRarity,
                        dismantledByRarity = preview.dismantledByRarity
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OverlayAction(
                        stringResource(R.string.overlay_cancel),
                        Modifier.weight(1f),
                        onDismiss
                    )
                    OverlayAction(
                        stringResource(
                            if (preview.remainingFusions > 0) R.string.stash_purge_continue
                            else R.string.stash_purge_confirm
                        ),
                        Modifier.weight(1.25f),
                        onConfirm,
                        danger = true,
                        enabled = preview.soldCount + preview.dismantledCount > 0
                    )
                }
            }
        }
    }
}

@Composable
fun SetDuplicatesDialog(
    preview: SetDuplicatesPreview,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val hasPurge = preview.soldCount + preview.dismantledCount > 0
    AppDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            Modifier.fillMaxWidth().padding(20.dp),
            contentAlignment = Alignment.Center
        ) {
            DialogFrame(contentPadding = 14.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        stringResource(R.string.stash_sets_title),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = GoldLight,
                        modifier = Modifier.weight(1f)
                    )
                    CloseButton(onDismiss, size = 26.dp, bordered = false)
                }
                Spacer(Modifier.height(6.dp))
                DividerLine()
                Spacer(Modifier.height(8.dp))
                Text(
                    stringResource(R.string.stash_sets_warning),
                    fontSize = 6.8.sp,
                    color = Ember,
                    lineHeight = 9.sp
                )
                if (!preview.hasWork) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        stringResource(R.string.stash_sets_empty),
                        fontSize = 7.sp,
                        color = Muted
                    )
                }
                if (preview.fusion.fusions > 0) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        stringResource(R.string.stash_sets_fusion_heading),
                        fontSize = 7.4.sp,
                        fontWeight = FontWeight.Bold,
                        color = Parchment
                    )
                    Spacer(Modifier.height(3.dp))
                    FusionPreviewContent(preview.fusion)
                }
                if (hasPurge) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        stringResource(R.string.stash_sets_purge_heading),
                        fontSize = 7.4.sp,
                        fontWeight = FontWeight.Bold,
                        color = Parchment
                    )
                    Spacer(Modifier.height(3.dp))
                    PurgeNumbersContent(
                        soldCount = preview.soldCount,
                        dismantledCount = preview.dismantledCount,
                        goldGained = preview.goldGained,
                        shardsBefore = preview.shardsBefore,
                        shardsAfter = preview.shardsAfter,
                        shardsGained = preview.shardsGained,
                        soldByRarity = preview.soldByRarity,
                        dismantledByRarity = preview.dismantledByRarity
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OverlayAction(
                        stringResource(R.string.overlay_cancel),
                        Modifier.weight(1f),
                        onDismiss
                    )
                    OverlayAction(
                        stringResource(R.string.stash_sets_confirm),
                        Modifier.weight(1.25f),
                        onConfirm,
                        danger = true,
                        enabled = preview.hasWork
                    )
                }
            }
        }
    }
}
