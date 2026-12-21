package com.brunothesatellite.idlesteprpg.ui

import android.content.res.Resources
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.brunothesatellite.idlesteprpg.GameViewModel
import com.brunothesatellite.idlesteprpg.InventorySection
import com.brunothesatellite.idlesteprpg.UiState
import com.brunothesatellite.idlesteprpg.R
import com.brunothesatellite.idlesteprpg.engine.GameEngine
import com.brunothesatellite.idlesteprpg.engine.SetDuplicatesPreview
import com.brunothesatellite.idlesteprpg.engine.StashFusionPreview
import com.brunothesatellite.idlesteprpg.engine.StashPurgePreview
import com.brunothesatellite.idlesteprpg.engine.OathEngine
import com.brunothesatellite.idlesteprpg.engine.OathDef
import com.brunothesatellite.idlesteprpg.engine.OathFamily
import com.brunothesatellite.idlesteprpg.engine.OathMetric
import com.brunothesatellite.idlesteprpg.engine.OathScale
import com.brunothesatellite.idlesteprpg.engine.GameState
import com.brunothesatellite.idlesteprpg.engine.INVENTORY_CAP
import com.brunothesatellite.idlesteprpg.engine.Balance
import com.brunothesatellite.idlesteprpg.engine.Item
import com.brunothesatellite.idlesteprpg.engine.MAX_SHARDS
import com.brunothesatellite.idlesteprpg.engine.MAX_RATIONS
import com.brunothesatellite.idlesteprpg.engine.ITEM_SETS
import com.brunothesatellite.idlesteprpg.engine.BIOMES
import com.brunothesatellite.idlesteprpg.engine.allBossTemplates
import com.brunothesatellite.idlesteprpg.engine.allMobTemplates
import com.brunothesatellite.idlesteprpg.engine.bossFor
import com.brunothesatellite.idlesteprpg.engine.bossAbilityFor
import com.brunothesatellite.idlesteprpg.engine.biomeDefFor
import com.brunothesatellite.idlesteprpg.engine.biomeRuleFor
import com.brunothesatellite.idlesteprpg.engine.CONSUMABLES
import com.brunothesatellite.idlesteprpg.engine.equipped
import com.brunothesatellite.idlesteprpg.engine.itemScore
import com.brunothesatellite.idlesteprpg.engine.powerOf
import com.brunothesatellite.idlesteprpg.engine.discoveredSetSlots
import com.brunothesatellite.idlesteprpg.engine.ownedSetSlots
import com.brunothesatellite.idlesteprpg.engine.rankLabel
import com.brunothesatellite.idlesteprpg.engine.statsOf
import com.brunothesatellite.idlesteprpg.engine.campUpgradeMaxLevel
import com.brunothesatellite.idlesteprpg.engine.upgradeCost
import com.brunothesatellite.idlesteprpg.engine.upgradeIcon
import com.brunothesatellite.idlesteprpg.engine.upgradeLevel
import com.brunothesatellite.idlesteprpg.engine.xpNext
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt

@Composable
fun Dashboard(
    state: GameState,
    ui: UiState,
    activeTab: String,
    onSync: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenCamp: () -> Unit,
    onOpenJournal: () -> Unit,
    onOpenPreferences: () -> Unit,
    onBuyUpgrade: (String) -> Unit,
    onSelectItem: (Item) -> Unit,
    onSellCommons: () -> Unit,
    onEquipBest: () -> Unit,
    onWithdrawStash: (Set<String>?) -> Unit,
    onWithdrawStashItem: (Item) -> Unit,
    onSelectStashItem: (Item) -> Unit,
    onFuseDuplicates: () -> Unit,
    onPurgeStash: (Set<String>) -> Unit,
    onCleanSetDuplicates: () -> Unit,
    onUseConsumable: (String) -> Unit,
    onToggleFarm: (Boolean) -> Unit,
    onOpenCodex: () -> Unit,
    onOpenAchievements: () -> Unit,
    onSelectTab: (String) -> Unit,
    inventoryState: InventoryUiState = rememberInventoryUiState(),
    onOpenInventoryFullscreen: (InventorySection) -> Unit = {},
    modifier: Modifier = Modifier
) {
    Column(
        modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF15101F), Color(0xFF110B19), Color(0xFF0D0914))
                )
            )
            .border(1.dp, Gold.copy(alpha = 0.24f), RoundedCornerShape(0.dp))
    ) {
        DashboardHeader(state, ui, onOpenSettings, onOpenPreferences)
        Tabs(activeTab, onSelectTab)
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            when (activeTab) {
                "inventory" -> InventoryTab(
                    state,
                    inventoryState,
                    onSelectItem,
                    onSellCommons,
                    onEquipBest,
                    onWithdrawStash,
                    onWithdrawStashItem,
                    onSelectStashItem,
                    onFuseDuplicates,
                    onPurgeStash,
                    onCleanSetDuplicates,
                    onUseConsumable,
                    onOpenInventoryFullscreen
                )
                "upgrades" -> UpgradesTab(state, ui, onBuyUpgrade, onOpenSettings)
                else -> StatsTab(state, ui, onOpenJournal, onToggleFarm, onOpenCodex, onOpenAchievements)
            }
        }
    }
}

@Composable
private fun DashboardHeader(
    state: GameState,
    ui: UiState,
    onOpenSettings: () -> Unit,
    onOpenPreferences: () -> Unit
) {
    val stats = statsOf(state)
    val sourceDescription = stringResource(R.string.dashboard_source_desc)
    val settingsDescription = stringResource(R.string.dashboard_settings_desc)
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF2A1F3A), Color(0xFF140E1D))))
                .border(1.dp, Line2, RoundedCornerShape(5.dp)),
            contentAlignment = Alignment.Center
        ) {
            AssetImage("hero/human.png", Modifier.size(34.dp))
            Box(
                Modifier
                    .align(Alignment.BottomEnd)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Gold)
                    .padding(horizontal = 3.dp, vertical = 1.dp)
            ) {
                Text(
                    formatLevelShort(state.level),
                    fontFamily = Press,
                    fontSize = 6.sp,
                    color = Ink,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text("Kaelen", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Parchment)
                Spacer(Modifier.width(5.dp))
                Text(titleLabelRes(state.floor), fontSize = 7.5.sp, color = Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Row(Modifier.fillMaxWidth().padding(top = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                MiniBar(
                    fraction = state.xp.toFloat() / xpNext(state.level).toFloat(),
                    color = Blue,
                    modifier = Modifier.weight(1f),
                    height = 3.dp
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    "${formatCompact(state.xp)} / ${formatCompact(xpNext(state.level))}",
                    fontSize = 6.sp,
                    color = Muted,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Spacer(Modifier.width(6.dp))
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                CurrencyChip("item/01.png", formatCompact(state.gold))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                CurrencyChip("item/meat_ration.png", state.rations.toString())
                CurrencyChip("item/misc_crystal.png", state.shards.toString())
                val keyDays = if (ui.stepSource == "garmin") {
                    ui.keyExpiry?.let { ChronoUnit.DAYS.between(LocalDate.now(), it) }
                } else {
                    null
                }
                val needsSource = !ui.connected || (keyDays != null && keyDays < 7)
                // Alerte : n'apparaît que sans source active ou quand la clé approche de l'expiration.
                if (needsSource) {
                    Box(
                        Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Panel2)
                            .border(1.dp, Ember.copy(alpha = 0.6f), RoundedCornerShape(4.dp))
                            .clickable(onClick = onOpenSettings)
                            .semantics { contentDescription = sourceDescription },
                        contentAlignment = Alignment.Center
                    ) {
                        Text("!", fontFamily = Press, fontSize = 8.sp, color = Ember)
                    }
                }
                Box(
                    Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Panel2)
                        .border(1.dp, Line2, RoundedCornerShape(4.dp))
                        .clickable(onClick = onOpenPreferences)
                        .semantics { contentDescription = settingsDescription },
                    contentAlignment = Alignment.Center
                ) {
                    Text("⚙", fontSize = 11.sp, color = Gold)
                }
            }
        }
    }
}

@Composable
private fun Tabs(active: String, onTab: (String) -> Unit) {
    // Les onglets suivent le réglage de taille. Un libellé long peut passer sur
    // deux lignes : la barre s'adapte au lieu de plafonner la police.
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .border(0.dp, Color.Transparent),
        verticalAlignment = Alignment.Top
    ) {
        listOf(
            "stats" to stringResource(R.string.dashboard_tab_stats),
            "inventory" to stringResource(R.string.dashboard_tab_inventory),
            "upgrades" to stringResource(R.string.dashboard_tab_upgrades)
        ).forEach { (key, label) ->
            Column(
                Modifier
                    .weight(1f)
                    .clickable { onTab(key) }
                    .padding(vertical = 5.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    label,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (active == key) Parchment else Muted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    lineHeight = 12.sp
                )
                Spacer(Modifier.height(4.dp))
                Box(
                    Modifier
                        .width(if (active == key) 42.dp else 0.dp)
                        .height(2.dp)
                        .background(if (active == key) Gold else Color.Transparent)
                )
            }
        }
    }
    DividerLine()
}

@Composable
private fun StatsTab(
    state: GameState,
    ui: UiState,
    onOpenJournal: () -> Unit,
    onToggleFarm: (Boolean) -> Unit,
    onOpenCodex: () -> Unit,
    onOpenAchievements: () -> Unit
) {
    val stats = statsOf(state)
    val power = powerOf(state)

    PixelCard(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                SectionLabel(stringResource(R.string.dashboard_power))
                Text(
                    formatCompact(power),
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = GoldLight,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    stringResource(R.string.dashboard_level_short, formatCompact(state.level)),
                    fontSize = 7.sp,
                    color = Green,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Box(
                Modifier
                    .width(1.dp)
                    .height(38.dp)
                    .background(Line)
            )
            Column(
                Modifier.padding(start = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    stringResource(R.string.dashboard_rank),
                    fontSize = 6.sp,
                    letterSpacing = 1.sp,
                    color = Muted
                )
                Text(rankLabel(state.floor), fontFamily = Press, fontSize = 14.sp, color = Gold)
            }
        }
    }
    Spacer(Modifier.height(5.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        StatTile(
            "item/long_sword3.png",
            stringResource(R.string.dashboard_atk),
            formatCompact(stats.atk),
            Modifier.weight(1f)
        )
        StatTile(
            "fx/heart.png",
            stringResource(R.string.dashboard_hp),
            formatCompact(stats.maxHp),
            Modifier.weight(1f)
        )
        StatTile(
            "item/boots4_green.png",
            stringResource(R.string.dashboard_vit),
            decimalRes(stats.vit * (1.0 + 0.004 * state.ferveur), 2),
            Modifier.weight(1f),
            badge = if (stats.vit >= Balance.Target.VIT_CAP) {
                stringResource(R.string.dashboard_vit_max)
            } else {
                null
            }
        )
    }
    Spacer(Modifier.height(5.dp))
    ResourcesCard(state)
    Spacer(Modifier.height(5.dp))
    BiomeCard(state, onToggleFarm)
    Spacer(Modifier.height(5.dp))
    CodexCard(state, onOpenCodex)
    Spacer(Modifier.height(5.dp))
    FerveurCard(state)
    Spacer(Modifier.height(5.dp))
    OathsCard(state)
    Spacer(Modifier.height(5.dp))
    AchievementsCard(state, onOpenAchievements)
    Spacer(Modifier.height(5.dp))
    JournalCard(state, onOpenJournal)
}

@Composable
private fun StatTile(
    icon: String,
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    badge: String? = null
) {
    Row(
        modifier
            .clip(RoundedCornerShape(4.dp))
            .background(Panel)
            .border(1.dp, Line, RoundedCornerShape(4.dp))
            .padding(horizontal = 6.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AssetIcon(icon, 18.dp)
        Spacer(Modifier.width(4.dp))
        Column(Modifier.weight(1f)) {
            Text(
                label,
                fontSize = 6.sp,
                letterSpacing = 0.7.sp,
                color = Muted,
                maxLines = 1,
                softWrap = false
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    value,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = Parchment,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
                if (badge != null) {
                    Spacer(Modifier.width(3.dp))
                    Text(
                        badge,
                        fontSize = 6.sp,
                        color = Gold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

@Composable
private fun BiomeCard(state: GameState, onToggleFarm: (Boolean) -> Unit) {
    val rule = biomeRuleFor(state.floor)
    PixelCard(
        Modifier.fillMaxWidth(),
        borderColor = if (state.holdFloor) Ember.copy(alpha = 0.5f) else Green.copy(alpha = 0.28f),
        background = Panel2
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                SectionLabel(stringResource(R.string.dashboard_biome, biomeLabelRes(biomeDefFor(state.floor).key)))
                Text(biomeRuleLabelRes(rule.id), fontSize = 8.sp, fontWeight = FontWeight.Bold, color = Green)
                Text(biomeRuleDescRes(rule.id), fontSize = 6.3.sp, color = Muted, lineHeight = 9.sp)
            }
            Spacer(Modifier.width(8.dp))
            Text(
                stringResource(
                    R.string.dashboard_floor,
                    state.floor.toString().padStart(2, '0')
                ),
                fontSize = 6.sp,
                color = Muted2,
                textAlign = TextAlign.End
            )
        }
        Spacer(Modifier.height(5.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(
                        if (state.holdFloor) R.string.dashboard_farm_active
                        else R.string.dashboard_farm_inactive
                    ),
                    fontSize = 6.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (state.holdFloor) Ember else Muted
                )
                Text(
                    stringResource(
                        if (state.holdFloor) R.string.dashboard_farm_active_desc
                        else R.string.dashboard_farm_inactive_desc
                    ),
                    fontSize = 6.sp,
                    color = Muted,
                    lineHeight = 8.sp
                )
                if (state.holdFloor) {
                    Text(
                        stringResource(
                            R.string.dashboard_farm_recovery,
                            (Balance.Target.FARM_HEAL_RATIO * 100).roundToInt()
                        ),
                        fontSize = 6.sp,
                        color = Green,
                        lineHeight = 8.sp
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            SmallAction(
                stringResource(
                    if (state.holdFloor) R.string.dashboard_deactivate
                    else R.string.dashboard_activate
                ),
                Modifier.widthIn(min = 104.dp),
                onClick = { onToggleFarm(!state.holdFloor) },
                primary = !state.holdFloor
            )
        }
    }
}

@Composable
private fun CodexCard(state: GameState, onOpen: () -> Unit) {
    val mobs = allMobTemplates()
    val bosses = allBossTemplates()
    val discoveredMobs = mobs.count { (state.bestiary[it.id] ?: 0) > 0 }
    val discoveredBosses = bosses.count { (state.bossKills[it.id] ?: 0) > 0 }
    val sets = ITEM_SETS.count { discoveredSetSlots(state, it).size >= 6 }
    val biomes = BIOMES.count { state.floor >= it.fromFloor }
    PixelCard(
        Modifier.fillMaxWidth(),
        borderColor = Gold.copy(alpha = 0.32f),
        background = Panel2
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                SectionLabel(stringResource(R.string.dashboard_codex))
                Text(
                    stringResource(
                        R.string.dashboard_codex_mobs,
                        discoveredMobs,
                        mobs.size,
                        discoveredBosses,
                        bosses.size
                    ),
                    fontSize = 6.8.sp,
                    fontWeight = FontWeight.Bold,
                    color = GoldLight
                )
                Text(
                    stringResource(
                        R.string.dashboard_codex_sets,
                        sets,
                        ITEM_SETS.size,
                        biomes,
                        BIOMES.size
                    ),
                    fontSize = 6.2.sp,
                    color = Muted
                )
            }
        }
        Spacer(Modifier.height(5.dp))
        OverlayAction(
            stringResource(R.string.dashboard_open_codex),
            Modifier.fillMaxWidth(),
            onOpen,
            primary = true
        )
    }
}

@Composable
private fun ResourcesCard(state: GameState) {
    PixelCard(Modifier.fillMaxWidth(), background = Panel.copy(alpha = 0.72f)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ResourceStat(
                "item/meat_ration.png",
                stringResource(R.string.dashboard_rations),
                "${state.rations} / $MAX_RATIONS",
                Modifier.weight(1f)
            )
            ResourceStat(
                "item/misc_crystal.png",
                stringResource(R.string.dashboard_shards),
                "${state.shards} / $MAX_SHARDS",
                Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(4.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ResourceStat(
                "item/01.png", stringResource(R.string.dashboard_gold), formatCompact(state.gold),
                Modifier.weight(1f)
            )
            ResourceStat(
                "item/cons_potion_red.png",
                stringResource(R.string.dashboard_consumables),
                state.consumables.values.sum().toString(),
                Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun ResourceStat(
    icon: String,
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        AssetIcon(icon, 15.dp)
        Spacer(Modifier.width(4.dp))
        Column(Modifier.weight(1f)) {
            Text(
                label,
                fontSize = 6.sp,
                letterSpacing = 0.5.sp,
                color = Muted2,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                value,
                fontSize = 8.sp,
                fontWeight = FontWeight.Bold,
                color = Parchment,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun FerveurCard(state: GameState) {
    PixelCard(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            FlameIcon(Modifier.size(11.dp))
            Spacer(Modifier.width(4.dp))
            Text(stringResource(R.string.dashboard_fervor), fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Parchment)
            Spacer(Modifier.weight(1f))
            Text("${state.ferveur}", fontFamily = Press, fontSize = 8.sp, color = Ember)
            Text(" / 100", fontSize = 7.sp, color = Muted)
            Spacer(Modifier.width(5.dp))
            Box(
                Modifier
                    .clip(RoundedCornerShape(2.dp))
                    .background(Ember.copy(alpha = 0.12f))
                    .border(1.dp, Ember.copy(alpha = 0.3f), RoundedCornerShape(2.dp))
                    .padding(horizontal = 4.dp, vertical = 1.dp)
            ) {
                Text(tierLabelRes(state.ferveur), fontSize = 6.sp, color = Ember)
            }
        }
        Spacer(Modifier.height(5.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(1.5.dp)) {
            repeat(20) { index ->
                Box(
                    Modifier
                        .weight(1f)
                        .height(5.dp)
                        .clip(RoundedCornerShape(1.dp))
                        .background(if (index < (state.ferveur + 4) / 5) Ember else Panel3)
                )
            }
        }
        Spacer(Modifier.height(5.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            BonusText(stringResource(R.string.dashboard_fervor_vit), "+${decimalRes(state.ferveur * 0.4)} %")
            BonusText(stringResource(R.string.dashboard_fervor_regen), "+${decimalRes(state.ferveur * 0.8)} %")
            BonusText(stringResource(R.string.dashboard_fervor_crit), "+${decimalRes(state.ferveur * 0.02)} %")
        }
        if (state.tenacity.stacks > 0) {
            Spacer(Modifier.height(5.dp))
            Text(
                stringResource(R.string.dashboard_tenacity, state.tenacity.stacks * 5),
                fontSize = 6.sp,
                color = Green
            )
        }
    }
}

@Composable
private fun BonusText(label: String, value: String) {
    Text("$label $value", fontSize = 6.sp, color = Muted)
}

@Composable
private fun OathsCard(state: GameState) {
    val language = AppLocale.current.language
    val fr = language == "fr"
    val selected = state.oaths.selected.mapNotNull { progress ->
        OathEngine.def(progress.id)?.let { it to progress }
    }
    val done = selected.count { it.second.claimed }
    PixelCard(Modifier.fillMaxWidth(), background = Panel.copy(alpha = 0.72f)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            SectionLabel(stringResource(R.string.dashboard_oaths))
            Spacer(Modifier.weight(1f))
            Text("$done / 3", fontFamily = Press, fontSize = 6.5.sp, color = if (done == 3) Green else Ember)
        }
        Spacer(Modifier.height(4.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                stringResource(
                    R.string.dashboard_streak,
                    state.streak.coerceAtLeast(1)
                ),
                fontSize = 6.sp,
                color = if (state.streak >= 7) Gold else Muted2
            )
            Text(
                stringResource(
                    R.string.dashboard_weekly_steps,
                    formatCompact(state.weeklySteps)
                ),
                fontSize = 6.sp,
                color = Muted2
            )
        }
        Spacer(Modifier.height(3.dp))
        if (selected.isEmpty()) {
            Text(
                if (fr) "Serments en préparation." else "Oaths are being prepared.",
                fontSize = 6.sp,
                color = Muted2
            )
        } else {
            selected.forEach { (def, progress) ->
                val current = OathEngine.progress(def, state).coerceAtMost(progress.target)
                OathRow(
                    oathTitle(def, progress.target, language),
                    "${formatInt(current)} / ${formatInt(progress.target)}",
                    progress.claimed,
                    oathRewardLabel(def.family, fr, state.floor),
                    oathFamilyIcon(def.family)
                )
            }
        }
    }
}

private fun oathTitle(def: OathDef, target: Int, language: String): String {
    val fr = language == "fr"
    return when {
        def.scale == OathScale.NONE -> def.title(language)
        def.metric == OathMetric.STEPS ->
            if (fr) "${formatInt(target)} pas" else "${formatInt(target)} steps"
        def.metric == OathMetric.GOLD_EARNED ->
            if (fr) "Gagner ${formatInt(target)} or" else "Earn ${formatInt(target)} gold"
        def.metric == OathMetric.GOLD_SPENT ->
            if (fr) "Dépenser ${formatInt(target)} or" else "Spend ${formatInt(target)} gold"
        else -> def.title(language)
    }
}

private fun oathRewardLabel(family: OathFamily, fr: Boolean, floor: Int): String {
    val reward = OathEngine.rewardFor(family, floor)
    val shardWord = if (fr) {
        if (reward.shards > 1) "éclats" else "éclat"
    } else {
        if (reward.shards > 1) "shards" else "shard"
    }
    val base = if (fr) {
        "+${reward.gold} or · +${reward.shards} $shardWord"
    } else {
        "+${reward.gold} gold · +${reward.shards} $shardWord"
    }
    if (reward.itemChance <= 0.0) return base
    val percent = (reward.itemChance * 100).roundToInt()
    return if (fr) "$base · objet $percent %" else "$base · item $percent%"
}

private fun oathFamilyIcon(family: OathFamily): String = when (family) {
    OathFamily.GUARDIANS, OathFamily.HUNT -> "item/long_sword3.png"
    OathFamily.WALK, OathFamily.DISTANCE -> "item/boots4_green.png"
    else -> "item/misc_crystal.png"
}

@Composable
private fun OathRow(
    title: String,
    progress: String,
    claimed: Boolean,
    reward: String,
    icon: String
) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 2.5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(15.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(if (claimed) Green.copy(alpha = 0.18f) else Panel2)
                .border(1.dp, if (claimed) Green.copy(alpha = 0.55f) else Line, RoundedCornerShape(3.dp)),
            contentAlignment = Alignment.Center
        ) {
            if (claimed) {
                Text("✓", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = Green)
            } else {
                AssetIcon(icon, 10.dp)
            }
        }
        Spacer(Modifier.width(5.dp))
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 7.5.sp, fontWeight = FontWeight.Bold, color = if (claimed) Green else Parchment)
            Text(progress, fontSize = 6.sp, color = Muted)
        }
        Text(
            if (claimed) stringResource(R.string.dashboard_accomplished) else reward,
            fontSize = 6.sp,
            color = if (claimed) Green else Muted2,
            maxLines = 1
        )
    }
}

@Composable
private fun JournalCard(state: GameState, onOpen: () -> Unit) {
    PixelCard(Modifier.fillMaxWidth(), background = Panel.copy(alpha = 0.72f)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            SectionLabel(stringResource(R.string.dashboard_journal))
            Spacer(Modifier.weight(1f))
            Row(
                Modifier
                    .clip(RoundedCornerShape(3.dp))
                    .clickable(onClick = onOpen)
                    .padding(horizontal = 5.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.dashboard_view_all), fontSize = 6.sp, color = Gold)
                Text(" ›", fontSize = 7.sp, color = Gold)
            }
        }
        Spacer(Modifier.height(4.dp))
        state.journal.take(3).forEach { entry ->
            Row(
                Modifier.fillMaxWidth().padding(vertical = 2.5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier
                        .size(4.dp)
                        .background(
                            when (entry.type) {
                                "good" -> Green
                                "bad" -> Blood
                                else -> Gold
                            }
                        )
                )
                Spacer(Modifier.width(5.dp))
                Text(localizedText(entry.text), fontSize = 7.5.sp, color = Parchment.copy(alpha = 0.78f), modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(entry.time, fontSize = 6.sp, color = Muted2)
            }
        }
    }
}

@Composable
internal fun SmallAction(
    text: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    primary: Boolean = false,
    enabled: Boolean = true
) {
    Box(
        modifier
            .heightIn(min = 30.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(
                when {
                    !enabled -> Panel3
                    primary -> Gold
                    else -> Panel2
                }
            )
            .border(
                1.dp,
                when {
                    !enabled -> Line
                    primary -> GoldLight
                    else -> Line2
                },
                RoundedCornerShape(4.dp)
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 3.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text,
            fontSize = 7.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            color = when {
                !enabled -> Muted2
                primary -> Ink
                else -> Parchment
            }
        )
    }
}

@Composable
private fun InventoryTab(
    state: GameState,
    inventoryState: InventoryUiState,
    onSelectItem: (Item) -> Unit,
    onSellCommons: () -> Unit,
    onEquipBest: () -> Unit,
    onWithdrawStash: (Set<String>?) -> Unit,
    onWithdrawStashItem: (Item) -> Unit,
    onSelectStashItem: (Item) -> Unit,
    onFuseDuplicates: () -> Unit,
    onPurgeStash: (Set<String>) -> Unit,
    onCleanSetDuplicates: () -> Unit,
    onUseConsumable: (String) -> Unit,
    onOpenInventoryFullscreen: (InventorySection) -> Unit
) {
    val consumableCount = state.consumables.values.sum()
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(stringResource(R.string.dashboard_equipment), fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Parchment)
        Spacer(Modifier.weight(1f))
        Text(
            stringResource(R.string.dashboard_inventory_power, powerOf(state)),
            fontSize = 6.5.sp,
            color = Muted
        )
        Spacer(Modifier.width(4.dp))
        FullscreenButton { onOpenInventoryFullscreen(inventoryState.section) }
    }
    Spacer(Modifier.height(5.dp))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        MiniChip(
            stringResource(R.string.dashboard_equipment_tab),
            inventoryState.section == InventorySection.Equipment
        ) { inventoryState.section = InventorySection.Equipment }
        MiniChip(
            stringResource(R.string.dashboard_consumables_tab, consumableCount),
            inventoryState.section == InventorySection.Consumables
        ) { inventoryState.section = InventorySection.Consumables }
    }
    if (inventoryState.section == InventorySection.Consumables) {
        ConsumablesSection(state, onUseConsumable)
        return
    }
    EquipmentSection(
        state = state,
        inventoryState = inventoryState,
        onSelectItem = onSelectItem,
        onSellCommons = onSellCommons,
        onEquipBest = onEquipBest,
        onWithdrawStash = onWithdrawStash,
        onWithdrawStashItem = onWithdrawStashItem,
        onSelectStashItem = onSelectStashItem,
        onFuseDuplicates = onFuseDuplicates,
        onPurgeStash = onPurgeStash,
        onCleanSetDuplicates = onCleanSetDuplicates
    )
}

@Composable
private fun FullscreenButton(onClick: () -> Unit) {
    val description = stringResource(R.string.dashboard_open_fullscreen)
    Box(
        Modifier
            .size(20.dp)
            .clip(RoundedCornerShape(3.dp))
            .background(Panel2)
            .border(1.dp, Line, RoundedCornerShape(3.dp))
            .clickable(onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.size(10.dp)) {
            val w = size.width
            val h = size.height
            val stroke = 1.1.dp.toPx()
            val start = Offset(w * 0.16f, h * 0.84f)
            val end = Offset(w * 0.84f, h * 0.16f)
            drawLine(GoldLight, start, end, stroke, cap = StrokeCap.Round)
            drawLine(GoldLight, end, Offset(w * 0.50f, h * 0.16f), stroke, cap = StrokeCap.Round)
            drawLine(GoldLight, end, Offset(w * 0.84f, h * 0.50f), stroke, cap = StrokeCap.Round)
            drawLine(GoldLight, start, Offset(w * 0.50f, h * 0.84f), stroke, cap = StrokeCap.Round)
            drawLine(GoldLight, start, Offset(w * 0.16f, h * 0.50f), stroke, cap = StrokeCap.Round)
        }
    }
}

private sealed interface StashValorizeDialog {
    data class Fuse(val preview: StashFusionPreview) : StashValorizeDialog
    data class Purge(val preview: StashPurgePreview, val ids: Set<String>) : StashValorizeDialog
    data class Sets(val preview: SetDuplicatesPreview) : StashValorizeDialog
}

@Composable
internal fun EquipmentSection(
    state: GameState,
    inventoryState: InventoryUiState,
    onSelectItem: (Item) -> Unit,
    onSellCommons: () -> Unit,
    onEquipBest: () -> Unit,
    onWithdrawStash: (Set<String>?) -> Unit,
    onWithdrawStashItem: (Item) -> Unit,
    onSelectStashItem: (Item) -> Unit,
    onFuseDuplicates: () -> Unit,
    onPurgeStash: (Set<String>) -> Unit,
    onCleanSetDuplicates: () -> Unit
) {
    var setPickerOpen by remember { mutableStateOf(false) }
    var valorizeDialog by remember { mutableStateOf<StashValorizeDialog?>(null) }
    var stashRowLimit by remember { mutableStateOf(30) }
    LaunchedEffect(
        inventoryState.stashOpen,
        inventoryState.slotFilter,
        inventoryState.rarityFilter,
        inventoryState.setFilter,
        inventoryState.fusionOnly,
        inventoryState.sort
    ) {
        stashRowLimit = 30
    }
    val unidentifiedOnly = inventoryState.rarityFilter == "unidentified"
    val freeSlots = GameEngine.freeInventorySlots(state)
    val emptySlot = stringResource(R.string.dashboard_empty_slot)
    val res = LocalContext.current.resources
    // Au-delà de 1,6, on réduit le nombre de colonnes pour laisser respirer
    // les noms d'objets et les libellés d'emplacement.
    val largeText = LocalDensity.current.fontScale > 1.6f
    val fusionOnlyActive = inventoryState.fusionOnly && !unidentifiedOnly

    fun matchesFilters(item: Item): Boolean {
        if (unidentifiedOnly && item.identified) return false
        if (inventoryState.slotFilter != "all" && item.slot != inventoryState.slotFilter) return false
        if (unidentifiedOnly) return true
        if (inventoryState.rarityFilter != "all" && item.rarity != inventoryState.rarityFilter) return false
        if (inventoryState.setFilter != "all" && (!item.identified || item.setName != inventoryState.setFilter)) return false
        return true
    }

    fun sortedForDisplay(items: List<Item>): List<Item> = items.sortedWith(
        when (inventoryState.sort) {
            "rarity" -> compareByDescending<Item> { rarityRank(it.rarity) }
                .thenByDescending { itemScore(it) }
            "level" -> compareByDescending<Item> { it.level }
                .thenByDescending { itemScore(it) }
            "name" -> compareBy<Item> { itemName(res, it).lowercase() }
                .thenByDescending { itemScore(it) }
            "set" -> compareBy<Item> { setLabelRes(res, it.setName).ifBlank { "zzz" } }
                .thenBy { itemName(res, it).lowercase() }
            else -> compareByDescending { itemScore(it) }
        }
    )

    val filtered = sortedForDisplay(
        state.inventory
            .filter(::matchesFilters)
            .filter { !fusionOnlyActive || GameEngine.canFuseWithStash(state, it) }
    )
    val visibleStash = sortedForDisplay(
        state.stash
            .filter(::matchesFilters)
            .filter { !fusionOnlyActive || GameEngine.canFuseWithStash(state, it) }
    )
    val stashFiltered = unidentifiedOnly || inventoryState.slotFilter != "all" ||
        inventoryState.rarityFilter != "all" || inventoryState.setFilter != "all" ||
        fusionOnlyActive
    val fusionTrios = remember(state.inventory, state.stash) {
        GameEngine.fusionTrioCountsWithStash(state)
    }
    val stashFusionsPossible = remember(state.stash) {
        GameEngine.potentialAutoFusionCount(state.stash)
    }
    val stashSaleValue = remember(state.stash, state.floor) {
        state.stash.sumOf { GameEngine.itemSaleValue(it, state.floor) }
    }
    val stashSetCount = remember(state.stash) {
        state.stash.count { it.setName.isNotBlank() }
    }
    val stashNonSetCount = state.stash.size - stashSetCount
    val availableSets = (state.inventory + state.stash)
        .asSequence()
        .filter { it.identified && it.setName.isNotBlank() }
        .map { it.setName }
        .distinct()
        .sortedBy { setLabelRes(res, it) }
        .toList()
    val selectedSetLabel = if (inventoryState.setFilter == "all") {
        stringResource(R.string.dashboard_all_sets)
    } else {
        setLabelRes(inventoryState.setFilter)
    }
    val setCounts = availableSets.associateWith { key ->
        discoveredSetSlots(state, key).size to ownedSetSlots(state, key).size
    }

    fun resetFilters() {
        inventoryState.resetFilters()
    }

    Spacer(Modifier.height(5.dp))
    val abbreviateTalisman = LocalDensity.current.fontScale >= 1.95f
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        listOf("weapon", "head", "body", "hands", "feet", "talisman").forEach { slot ->
            val item = equipped(state, slot)
            val fullLabel = slotLabelRes(slot)
            EquippedSlotCell(
                item = item,
                slotLabel = fullLabel,
                displayLabel = if (abbreviateTalisman && slot == "talisman") "TALI." else fullLabel,
                emptyLabel = emptySlot,
                onClick = { item?.let(onSelectItem) },
                modifier = Modifier.weight(1f)
            )
        }
    }
    Spacer(Modifier.height(7.dp))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        SmallAction(stringResource(R.string.dashboard_equip_best), Modifier.weight(1.35f), onEquipBest, primary = true)
        SmallAction(stringResource(R.string.dashboard_sell_commons), Modifier.weight(1f), onSellCommons)
    }
    Spacer(Modifier.height(7.dp))
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        MiniChip(stringResource(R.string.dashboard_sort_score), inventoryState.sort == "score", modifier = Modifier.weight(1f)) { inventoryState.sort = "score" }
        MiniChip(stringResource(R.string.dashboard_sort_rarity), inventoryState.sort == "rarity", modifier = Modifier.weight(1f)) { inventoryState.sort = "rarity" }
        MiniChip(stringResource(R.string.dashboard_sort_level), inventoryState.sort == "level", modifier = Modifier.weight(1f)) { inventoryState.sort = "level" }
        MiniChip(stringResource(R.string.dashboard_sort_name), inventoryState.sort == "name", modifier = Modifier.weight(1f)) { inventoryState.sort = "name" }
        MiniChip(stringResource(R.string.dashboard_sort_set), inventoryState.sort == "set", modifier = Modifier.weight(1f)) { inventoryState.sort = "set" }
        MiniChip(stringResource(R.string.dashboard_fusion), inventoryState.fusionOnly, enabled = !unidentifiedOnly, modifier = Modifier.weight(1f)) { inventoryState.fusionOnly = !inventoryState.fusionOnly }
    }
    Spacer(Modifier.height(4.dp))
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        MiniChip(stringResource(R.string.dashboard_all), inventoryState.slotFilter == "all", modifier = Modifier.weight(1f)) { inventoryState.slotFilter = "all" }
        listOf(
            "weapon" to stringResource(R.string.dashboard_slot_weapon),
            "head" to stringResource(R.string.dashboard_slot_head),
            "body" to stringResource(R.string.dashboard_slot_body),
            "hands" to stringResource(R.string.dashboard_slot_hands),
            "feet" to stringResource(R.string.dashboard_slot_feet),
            "talisman" to stringResource(R.string.dashboard_slot_talisman)
        ).forEach { (slot, label) ->
            MiniChip(
                label,
                inventoryState.slotFilter == slot,
                modifier = Modifier.weight(1f)
            ) { inventoryState.slotFilter = if (inventoryState.slotFilter == slot) "all" else slot }
        }
    }
    Spacer(Modifier.height(4.dp))
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        MiniChip(stringResource(R.string.dashboard_all), inventoryState.rarityFilter == "all", modifier = Modifier.weight(1f)) { inventoryState.rarityFilter = "all" }
        listOf("common", "uncommon", "rare", "epic", "legendary").forEach { rarity ->
            MiniChip(
                rarityLabelRes(rarity),
                inventoryState.rarityFilter == rarity,
                modifier = Modifier.weight(1f)
            ) { inventoryState.rarityFilter = if (inventoryState.rarityFilter == rarity) "all" else rarity }
        }
        MiniChip(
            stringResource(
                if (largeText) R.string.dashboard_rarity_unidentified_short
                else R.string.dashboard_rarity_unidentified
            ),
            unidentifiedOnly,
            modifier = Modifier.weight(1f)
        ) { inventoryState.rarityFilter = if (unidentifiedOnly) "all" else "unidentified" }
    }
    Spacer(Modifier.height(4.dp))
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(4.dp))
            .background(Panel)
            .border(1.dp, Line, RoundedCornerShape(4.dp))
            .clickable(enabled = !unidentifiedOnly) { setPickerOpen = true }
            .padding(horizontal = 7.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            stringResource(R.string.dashboard_set_filter, selectedSetLabel),
            fontSize = 6.5.sp,
            color = if (unidentifiedOnly) Muted2 else if (inventoryState.setFilter == "all") Muted else GoldLight,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Text("▾", fontSize = 9.sp, color = if (unidentifiedOnly) Muted2 else Gold)
    }
    if (setPickerOpen) {
        SetFilterDialog(
            sets = availableSets,
            counts = setCounts,
            selected = inventoryState.setFilter,
            onSelect = { inventoryState.setFilter = it },
            onDismiss = { setPickerOpen = false }
        )
    }
    Spacer(Modifier.height(9.dp))
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(stringResource(R.string.dashboard_loot), fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Parchment)
        Spacer(Modifier.weight(1f))
        Text(
            stringResource(
                R.string.dashboard_loot_count,
                state.inventory.size,
                filtered.size
            ),
            fontSize = 6.sp,
            color = Muted
        )
    }
    Spacer(Modifier.height(4.dp))
    if (filtered.isEmpty()) {
        Text(
            if (inventoryState.fusionOnly && !unidentifiedOnly) stringResource(R.string.dashboard_no_fusable) else stringResource(R.string.dashboard_no_filtered_items),
            modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp),
            textAlign = TextAlign.Center,
            fontSize = 7.sp,
            color = Muted2
        )
    }
    val itemColumns = if (largeText) 2 else 3
    filtered.chunked(itemColumns).forEach { row ->
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            row.forEach { item ->
                InventoryCard(item, Modifier.weight(1f)) { onSelectItem(item) }
            }
            repeat(itemColumns - row.size) { Spacer(Modifier.weight(1f)) }
        }
        Spacer(Modifier.height(4.dp))
    }
    if (state.stash.isNotEmpty()) {
        PixelCard(
            Modifier.fillMaxWidth(),
            borderColor = Gold.copy(alpha = 0.35f),
            background = Panel2
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    SectionLabel(stringResource(R.string.dashboard_camp_stash))
                    Text(
                        if (stashFiltered) {
                            stringResource(R.string.dashboard_stash_count_filtered, state.stash.size, visibleStash.size)
                        } else {
                            stringResource(R.string.dashboard_stash_count, state.stash.size)
                        },
                        fontSize = 6.5.sp,
                        color = Muted
                    )
                    Text(
                        stringResource(R.string.dashboard_stash_slots, freeSlots, INVENTORY_CAP),
                        fontSize = 6.sp,
                        color = if (freeSlots == 0) Ember else Muted2
                    )
                    Text(
                        stringResource(
                            R.string.dashboard_stash_summary,
                            state.stash.size,
                            stashSetCount,
                            stashNonSetCount,
                            stashFusionsPossible,
                            formatInt(stashSaleValue)
                        ),
                        fontSize = 5.8.sp,
                        color = Muted2,
                        lineHeight = 8.sp
                    )
                }
                Spacer(Modifier.width(6.dp))
                SmallAction(
                    if (inventoryState.stashOpen) stringResource(R.string.dashboard_close) else stringResource(R.string.dashboard_view),
                    Modifier.widthIn(min = 70.dp),
                    onClick = {
                        stashRowLimit = 30
                        inventoryState.stashOpen = !inventoryState.stashOpen
                    }
                )
            }
            if (inventoryState.stashOpen) {
                if (stashFiltered) {
                    Row(
                        Modifier.fillMaxWidth().padding(top = 3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            stringResource(R.string.dashboard_filter_active),
                            fontSize = 6.sp,
                            color = Muted,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            stringResource(R.string.dashboard_show_all),
                            fontSize = 6.sp,
                            color = Gold,
                            modifier = Modifier.clickable { resetFilters() }
                        )
                    }
                }
                val canFuseAll = GameEngine.potentialAutoFusionCount(state.inventory + state.stash) > 0
                val canPurgeVisible = visibleStash.any {
                    it.identified && !it.locked && it.setName.isBlank()
                }
                val canCleanSets = remember(
                    state.equipment,
                    state.inventory,
                    state.stash,
                    state.floor,
                    state.level,
                    state.upgrades
                ) {
                    GameEngine.hasSetDuplicateWork(state)
                }
                Spacer(Modifier.height(5.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    SmallAction(
                        stringResource(R.string.dashboard_stash_action_fuse),
                        Modifier.weight(1.05f),
                        onClick = {
                            valorizeDialog = StashValorizeDialog.Fuse(
                                GameEngine.previewManualFusion(state)
                            )
                        },
                        enabled = canFuseAll
                    )
                    SmallAction(
                        stringResource(R.string.dashboard_stash_action_sets),
                        Modifier.weight(1f),
                        onClick = {
                            valorizeDialog = StashValorizeDialog.Sets(
                                GameEngine.previewSetDuplicates(state)
                            )
                        },
                        enabled = canCleanSets
                    )
                    SmallAction(
                        stringResource(R.string.dashboard_stash_action_purge),
                        Modifier.weight(1f),
                        onClick = {
                            val ids = visibleStash.map { it.id }.toSet()
                            valorizeDialog = StashValorizeDialog.Purge(
                                preview = GameEngine.previewStashPurge(state, ids),
                                ids = ids
                            )
                        },
                        enabled = canPurgeVisible
                    )
                }
                Spacer(Modifier.height(6.dp))
                if (visibleStash.isEmpty()) {
                    Text(
                        stringResource(R.string.dashboard_no_filtered_items),
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                        fontSize = 7.sp,
                        color = Muted2,
                        textAlign = TextAlign.Center
                    )
                } else {
                    val shownStash = visibleStash.take(stashRowLimit)
                    val remainingStash = (visibleStash.size - shownStash.size).coerceAtLeast(0)
                    shownStash.forEach { item ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable { onSelectStashItem(item) }
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AssetIcon(item.icon, 18.dp)
                            Spacer(Modifier.width(5.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    if (item.identified) localizedItem(item) else stringResource(R.string.dashboard_mysterious_item),
                                    fontSize = 6.5.sp,
                                    color = Parchment,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    stashMeta(item, res, fusionTrios[item.id] ?: 0),
                                    fontSize = 6.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            SmallAction(
                                stringResource(R.string.dashboard_take),
                                Modifier.widthIn(min = 74.dp),
                                onClick = { onWithdrawStashItem(item) },
                                enabled = freeSlots > 0
                            )
                        }
                    }
                    if (remainingStash > 0) {
                        Spacer(Modifier.height(4.dp))
                        SmallAction(
                            stringResource(R.string.dashboard_stash_show_more, remainingStash),
                            Modifier.fillMaxWidth(),
                            onClick = { stashRowLimit += 30 }
                        )
                    }
                }
                if (freeSlots == 0) {
                    Text(
                        stringResource(R.string.dashboard_stash_full_hint),
                        modifier = Modifier.fillMaxWidth().padding(top = 3.dp),
                        fontSize = 6.sp,
                        color = Ember,
                        textAlign = TextAlign.Center
                    )
                }
                val takeCount = if (stashFiltered) visibleStash.size else state.stash.size
                if (takeCount > 0) {
                    Spacer(Modifier.height(4.dp))
                    SmallAction(
                        if (stashFiltered) {
                            stringResource(R.string.dashboard_take_filtered, takeCount)
                        } else {
                            stringResource(R.string.dashboard_take_all)
                        },
                        Modifier.fillMaxWidth(),
                        onClick = {
                            onWithdrawStash(
                                if (stashFiltered) visibleStash.map { it.id }.toSet() else null
                            )
                        },
                        primary = true,
                        enabled = takeCount <= freeSlots
                    )
                    if (takeCount > freeSlots) {
                        Text(
                            stringResource(
                                if (stashFiltered) R.string.dashboard_take_filtered_blocked
                                else R.string.dashboard_take_all_blocked,
                                takeCount - freeSlots
                            ),
                            modifier = Modifier.fillMaxWidth().padding(top = 3.dp),
                            fontSize = 6.sp,
                            color = Ember,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(5.dp))
    }
    Text(
        stringResource(R.string.dashboard_inventory_hint),
        modifier = Modifier.fillMaxWidth(),
        textAlign = TextAlign.Center,
        fontSize = 6.sp,
        color = Muted2
    )
    Spacer(Modifier.height(8.dp))

    when (val dialog = valorizeDialog) {
        is StashValorizeDialog.Fuse -> StashFusionDialog(
            preview = dialog.preview,
            onDismiss = { valorizeDialog = null },
            onConfirm = {
                valorizeDialog = null
                onFuseDuplicates()
            }
        )

        is StashValorizeDialog.Purge -> StashPurgeDialog(
            preview = dialog.preview,
            onDismiss = { valorizeDialog = null },
            onConfirm = {
                valorizeDialog = null
                onPurgeStash(dialog.ids)
            },
            onFuseFirst = {
                valorizeDialog = StashValorizeDialog.Fuse(
                    GameEngine.previewManualFusion(state)
                )
            }
        )

        is StashValorizeDialog.Sets -> SetDuplicatesDialog(
            preview = dialog.preview,
            onDismiss = { valorizeDialog = null },
            onConfirm = {
                valorizeDialog = null
                onCleanSetDuplicates()
            }
        )

        null -> Unit
    }
}

private fun rarityRank(rarity: String): Int = when (rarity) {
    "legendary" -> 5
    "epic" -> 4
    "rare" -> 3
    "uncommon" -> 2
    else -> 1
}

@Composable
private fun ConsumablesSection(
    state: GameState,
    onUse: (String) -> Unit
) {
    Spacer(Modifier.height(9.dp))
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(stringResource(R.string.dashboard_consumables_heading), fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Parchment)
        Spacer(Modifier.weight(1f))
        Text(
            stringResource(
                R.string.dashboard_consumables_count,
                state.consumables.values.sum()
            ),
            fontSize = 6.sp,
            color = Muted
        )
    }
    Spacer(Modifier.height(4.dp))
    val clock = rememberGameClock(state)
    ConsumablesContent(state, onUse, overlay = false, clock = clock)
}

/** Contenu de l'onglet Consommables, partagé entre le Dashboard et le plein écran. */
@Composable
internal fun ConsumablesContent(
    state: GameState,
    onUse: (String) -> Unit,
    overlay: Boolean,
    clock: Long
) {
    val owned = CONSUMABLES.filter { (state.consumables[it.id] ?: 0) > 0 }
    if (owned.isEmpty()) {
        Text(
            stringResource(R.string.dashboard_consumables_empty),
            modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp),
            textAlign = TextAlign.Center,
            fontSize = 7.sp,
            color = Muted2
        )
        if (!overlay) return
    } else {
        ConsumableCards(state, clock, onUse, overlay = overlay)
    }
    Text(
        stringResource(
            if (overlay) R.string.overlay_bag_note else R.string.dashboard_consumables_note
        ),
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
        textAlign = TextAlign.Center,
        fontSize = 6.sp,
        color = Muted2,
        lineHeight = 8.sp
    )
    if (overlay) {
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun SetFilterDialog(
    sets: List<String>,
    counts: Map<String, Pair<Int, Int>>,
    selected: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val res = LocalContext.current.resources
    val baseSets = sets.filter { it in BASE_SET_KEYS }.sortedBy { setLabelRes(res, it) }
    val extensionSets = sets.filterNot { it in BASE_SET_KEYS }.sortedBy { setLabelRes(res, it) }
    AppDialog(onDismissRequest = onDismiss) {
        PixelCard(
            Modifier
                .fillMaxWidth()
                .padding(18.dp),
            borderColor = Gold.copy(alpha = 0.55f)
        ) {
            SectionLabel(stringResource(R.string.dashboard_sets_title))
            Spacer(Modifier.height(5.dp))
            Column(
                Modifier
                    .heightIn(max = 400.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                SetOptionRow(
                    stringResource(R.string.dashboard_all_sets),
                    selected == "all"
                ) {
                    onSelect("all")
                    onDismiss()
                }
                if (baseSets.isNotEmpty()) {
                    SectionLabel(
                        stringResource(R.string.dashboard_set_band_base),
                        Modifier.padding(top = 6.dp, bottom = 2.dp),
                        color = Muted2
                    )
                    baseSets.forEach { key ->
                        val (discovered, owned) = counts[key] ?: (0 to 0)
                        SetOptionRow(
                            setLabelRes(key),
                            selected == key,
                            stringResource(R.string.dashboard_set_picker_counts, discovered, owned)
                        ) {
                            onSelect(key)
                            onDismiss()
                        }
                    }
                }
                if (extensionSets.isNotEmpty()) {
                    SectionLabel(
                        stringResource(R.string.dashboard_set_band_extension),
                        Modifier.padding(top = 8.dp, bottom = 2.dp),
                        color = Muted2
                    )
                    extensionSets.forEach { key ->
                        val (discovered, owned) = counts[key] ?: (0 to 0)
                        SetOptionRow(
                            setLabelRes(key),
                            selected == key,
                            stringResource(R.string.dashboard_set_picker_counts, discovered, owned)
                        ) {
                            onSelect(key)
                            onDismiss()
                        }
                    }
                }
                if (sets.isEmpty()) {
                    Text(
                        stringResource(R.string.dashboard_no_filtered_items),
                        modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                        fontSize = 6.5.sp,
                        color = Muted2,
                        textAlign = TextAlign.Center
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            SmallAction(
                stringResource(R.string.dashboard_close),
                Modifier.fillMaxWidth(),
                onDismiss
            )
        }
    }
}

@Composable
private fun SetOptionRow(
    label: String,
    selected: Boolean,
    subtitle: String? = null,
    onClick: () -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(3.dp))
            .background(if (selected) Gold.copy(alpha = 0.10f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 7.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                label,
                fontSize = 7.sp,
                color = if (selected) GoldLight else Parchment,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle != null) {
                Text(
                    subtitle,
                    fontSize = 6.sp,
                    color = Muted2,
                    maxLines = 1
                )
            }
        }
        if (selected) {
            Text("✓", fontSize = 9.sp, color = Gold)
        }
    }
}

@Composable
private fun stashMeta(item: Item, res: Resources, fusionTrios: Int = 0): AnnotatedString {
    val unidentified = stringResource(R.string.dashboard_unidentified_tag)
    val lockedSuffix = stringResource(R.string.dashboard_locked_suffix)
    val fusableTag = if (fusionTrios > 0) {
        stringResource(R.string.dashboard_stash_badge_fusable, fusionTrios)
    } else {
        ""
    }
    val protectedTag = stringResource(R.string.dashboard_stash_badge_protected)
    val isProtected = !item.identified || item.setName.isNotBlank() || item.locked
    return buildAnnotatedString {
        if (!item.identified) {
            withStyle(SpanStyle(color = Ember)) { append(unidentified) }
        } else {
            withStyle(SpanStyle(color = rarityColor(item.rarity))) {
                append(rarityLabelRes(res, item.rarity))
            }
            if (item.setName.isNotBlank()) {
                withStyle(SpanStyle(color = Muted2)) { append(" · ") }
                withStyle(SpanStyle(color = Gold)) { append(setLabelRes(res, item.setName)) }
            }
            if (item.locked) {
                withStyle(SpanStyle(color = Ember)) { append(lockedSuffix) }
            }
        }
        if (fusionTrios > 0) {
            withStyle(SpanStyle(color = Muted2)) { append(" · ") }
            withStyle(SpanStyle(color = Green)) { append(fusableTag) }
        }
        if (isProtected) {
            withStyle(SpanStyle(color = Muted2)) { append(" · ") }
            withStyle(SpanStyle(color = Muted)) { append(protectedTag) }
        }
    }
}

private val BASE_SET_KEYS = setOf(
    "veilleur", "braise", "givre", "os", "toile", "cendre",
    "forge", "serment", "bois", "abysse", "trone"
)

@Composable
internal fun MiniChip(
    label: String,
    active: Boolean,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier
            .clip(RoundedCornerShape(4.dp))
            .background(
                when {
                    !enabled -> Panel3
                    active -> Gold.copy(alpha = 0.16f)
                    else -> Panel
                }
            )
            .border(
                1.dp,
                when {
                    !enabled -> Line
                    active -> Gold.copy(alpha = 0.55f)
                    else -> Line
                },
                RoundedCornerShape(4.dp)
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            fontSize = 6.sp,
            color = when {
                !enabled -> Muted2
                active -> GoldLight
                else -> Muted
            },
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun EquippedSlotCell(
    item: Item?,
    slotLabel: String,
    displayLabel: String = slotLabel,
    emptyLabel: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val itemLabel = item?.let { localizedItem(it) }
    Column(
        modifier
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(Panel)
            .border(
                1.dp,
                when {
                    item == null -> Line
                    item.locked -> Ember.copy(alpha = 0.7f)
                    else -> rarityColor(item.rarity).copy(alpha = 0.65f)
                },
                RoundedCornerShape(4.dp)
            )
            .clickable(enabled = item != null, onClick = onClick)
            .semantics {
                contentDescription = "$slotLabel : ${itemLabel ?: emptyLabel}"
            }
            .padding(horizontal = 1.dp, vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        if (item != null) {
            AssetIcon(item.icon, 24.dp)
        } else {
            Text("+", fontSize = 12.sp, color = Muted2)
        }
        Text(
            displayLabel,
            fontSize = 6.sp,
            lineHeight = 7.sp,
            color = Muted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
        if (item?.locked == true) {
            Text(
                stringResource(R.string.dashboard_lock_tag),
                fontSize = 6.sp,
                lineHeight = 7.sp,
                color = Ember,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun InventoryCard(item: Item, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val unidentifiedDescription = stringResource(R.string.dashboard_unidentified_item)
    val rarityLabel = rarityLabelRes(item.rarity)
    val mysteriousName = stringResource(R.string.dashboard_mysterious_item)
    val displayName = if (item.identified) localizedItem(item) else mysteriousName
    Column(
        modifier
            .heightIn(min = 62.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(Panel)
            .border(
                1.dp,
                if (item.locked) Ember.copy(alpha = 0.7f) else rarityColor(item.rarity).copy(alpha = 0.62f),
                RoundedCornerShape(4.dp)
            )
            .clickable(onClick = onClick)
            .semantics {
                contentDescription = if (item.identified) {
                    "$displayName, $rarityLabel"
                } else {
                    unidentifiedDescription
                }
            }
            .padding(vertical = 3.dp, horizontal = 3.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        AssetIcon(item.icon, 27.dp)
        Text(
            displayName,
            fontSize = 6.sp,
            color = Parchment.copy(alpha = 0.85f),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            lineHeight = 8.sp
        )
        Text(
            when {
                item.locked -> stringResource(R.string.dashboard_lock_tag)
                !item.identified -> stringResource(R.string.dashboard_unidentified_tag)
                item.setName.isNotBlank() -> "$rarityLabel · ${setLabelRes(item.setName).split(" ").first()}"
                else -> rarityLabel
            },
            fontSize = 6.sp,
            color = when {
                item.locked -> Ember
                !item.identified -> Ember
                item.setName.isNotBlank() -> Gold
                else -> rarityColor(item.rarity)
            },
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun UpgradesTab(
    state: GameState,
    ui: UiState,
    onBuy: (String) -> Unit,
    onOpenSettings: () -> Unit
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column {
            SectionLabel(stringResource(R.string.dashboard_campfire))
            Text(stringResource(R.string.dashboard_forge_walk), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Parchment)
        }
        Spacer(Modifier.weight(1f))
        CurrencyChip("item/01.png", formatCompact(state.gold))
    }
    Spacer(Modifier.height(6.dp))
    UpgradesContent(state = state, ui = ui, onBuy = onBuy)
}

@Composable
internal fun UpgradesContent(
    state: GameState,
    ui: UiState,
    onBuy: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier) {
        listOf("blade", "breath", "swift").forEach { key ->
            UpgradeCard(state, key, onBuy)
            Spacer(Modifier.height(4.dp))
        }
        Spacer(Modifier.height(2.dp))
        val boss = bossFor(state.floor)
        PixelCard(
            Modifier.fillMaxWidth(),
            borderColor = Blood.copy(alpha = 0.3f),
            background = Color(0xFF20121B)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AssetImage(boss.icon, Modifier.size(38.dp))
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.dashboard_next_guardian), fontSize = 6.sp, letterSpacing = 0.8.sp, color = Blood)
                    Text(creatureNameRes(boss.name), fontSize = 10.sp, fontWeight = FontWeight.Bold, color = GoldLight)
                    Text(
                        stringResource(
                            R.string.dashboard_guardian_floor,
                            state.floor.toString().padStart(2, '0'),
                            state.floor + 2
                        ),
                        fontSize = 6.sp,
                        color = Muted
                    )
                    Text(
                        stringResource(
                            R.string.dashboard_guardian_ability,
                            abilityLabelRes(bossAbilityFor(boss.name, state.floor).id)
                        ),
                        fontSize = 6.sp,
                        color = Ember,
                        maxLines = 1
                    )
                }
                Text(stringResource(R.string.dashboard_guardian_phase), fontSize = 6.sp, color = Ember, textAlign = TextAlign.End)
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            if (ui.lastError.isNotBlank()) localizedText(ui.lastError) else stringResource(R.string.dashboard_camp_bonus_note),
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
            fontSize = 6.sp,
            color = if (ui.lastError.isNotBlank()) Blood else Muted2
        )
    }
}

@Composable
private fun UpgradeCard(state: GameState, key: String, onBuy: (String) -> Unit) {
    val level = upgradeLevel(state, key)
    val maxLevel = campUpgradeMaxLevel(state, key)
    val maxed = level >= maxLevel
    val filledPips = if (maxLevel > 0) {
        ((level.toLong() * 10 + maxLevel - 1) / maxLevel).toInt().coerceIn(0, 10)
    } else {
        10
    }
    val cost = upgradeCost(key, level, state.floor)
    val afford = !maxed && state.gold >= cost
    PixelCard(Modifier.fillMaxWidth(), background = Panel2) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AssetIcon(upgradeIcon(key), 28.dp)
            Spacer(Modifier.width(7.dp))
            Column(Modifier.weight(1f)) {
                Text(upgradeNameRes(key), fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = Parchment)
                Text(
                    stringResource(
                        R.string.dashboard_upgrade_level,
                        upgradeDescRes(key),
                        level
                    ),
                    fontSize = 6.2.sp,
                    color = Muted
                )
                Row(Modifier.padding(top = 2.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    repeat(10) { i ->
                        Box(
                            Modifier
                                .width(7.dp)
                                .height(2.5.dp)
                                .background(if (i < filledPips) Gold else Panel3)
                        )
                    }
                }
            }
            Spacer(Modifier.width(5.dp))
            Box(
                Modifier
                    .widthIn(min = 62.dp)
                    .heightIn(min = 34.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(if (afford) Gold else Panel3)
                    .border(1.dp, if (afford) GoldLight else Line2, RoundedCornerShape(3.dp))
                    .clickable(enabled = afford) { onBuy(key) }
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    if (maxed) {
                        stringResource(
                            if (key == "swift") R.string.dashboard_max_vit else R.string.dashboard_max
                        )
                    } else if (afford) formatCompact(cost)
                    else stringResource(R.string.dashboard_missing),
                    fontFamily = Press,
                    fontSize = 6.sp,
                    color = if (afford) Ink else Muted2,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

@Composable
private fun SyncBar(
    state: GameState,
    ui: UiState,
    onSync: () -> Unit,
    onOpenSettings: () -> Unit,
    compact: Boolean = false
) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(listOf(Color(0xFF100B19), Color(0xFF0C0813))))
            .border(1.dp, Gold.copy(alpha = 0.10f), RoundedCornerShape(0.dp))
            .padding(horizontal = 12.dp, vertical = if (compact) 5.dp else 7.dp)
    ) {
        if (compact) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        stringResource(
                            R.string.dashboard_last_sync,
                            formatTimeLocalized(ui.lastSync)
                        ),
                        fontSize = 6.sp,
                        color = Muted2
                    )
                    Text(
                        if (ui.lastAdded > 0) {
                            stringResource(
                                R.string.dashboard_steps_added,
                                formatCompact(ui.lastAdded)
                            )
                        } else {
                            stringResource(
                                R.string.dashboard_steps_today,
                                formatCompact(state.stepsToday)
                            )
                        },
                        fontSize = 6.sp,
                        color = if (ui.lastAdded > 0) Gold else Muted2,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(8.dp))
                SmallAction(
                    if (!ui.connected) stringResource(R.string.dashboard_connect) else if (ui.syncing) stringResource(R.string.dashboard_syncing) else stringResource(R.string.dashboard_sync),
                    Modifier.widthIn(min = 88.dp),
                    onClick = if (ui.connected) onSync else onOpenSettings,
                    primary = ui.connected,
                    enabled = !ui.syncing
                )
            }
            return@Column
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                stringResource(
                    R.string.dashboard_last_sync,
                    formatTime(ui.lastSync)
                ),
                fontSize = 6.sp,
                color = Muted2
            )
            Text(
                if (ui.lastAdded > 0) {
                    stringResource(
                        R.string.dashboard_steps_added,
                        formatCompact(ui.lastAdded)
                    )
                } else {
                    stringResource(
                        R.string.dashboard_steps_today,
                        formatCompact(state.stepsToday)
                    )
                },
                fontSize = 6.sp,
                color = if (ui.lastAdded > 0) Gold else Muted2,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.height(4.dp))
        val sourceLabel = if (ui.stepSource == "health") stringResource(R.string.dashboard_health_upper) else stringResource(R.string.dashboard_garmin_upper)
        val sourceDetail = if (ui.stepSource == "health") stringResource(R.string.dashboard_health) else stringResource(R.string.dashboard_personal_api)
        when {
            !ui.connected -> GoldButton(
                text = stringResource(R.string.dashboard_connect_source, sourceLabel),
                subtitle = stringResource(R.string.dashboard_steps_meter, sourceDetail),
                onClick = onOpenSettings
            )
            ui.syncing -> GoldButton(
                text = stringResource(R.string.dashboard_synchronizing),
                subtitle = sourceDetail,
                enabled = false,
                onClick = {}
            )
            else -> GoldButton(
                text = stringResource(R.string.dashboard_sync_source, sourceLabel),
                subtitle = stringResource(
                    R.string.dashboard_source_today,
                    sourceDetail,
                    formatCompact(state.stepsToday)
                ),
                badge = if (ui.lastAdded > 0) "+${formatCompact(ui.lastAdded)}" else null,
                onClick = onSync
            )
        }
    }
}
