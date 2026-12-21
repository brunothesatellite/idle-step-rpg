package com.brunothesatellite.idlesteprpg.ui

import android.content.Context
import android.content.res.Resources
import android.util.Base64
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.brunothesatellite.idlesteprpg.BuildConfig
import com.brunothesatellite.idlesteprpg.R
import com.brunothesatellite.idlesteprpg.engine.AchievementCategory
import com.brunothesatellite.idlesteprpg.engine.AchievementDef
import com.brunothesatellite.idlesteprpg.engine.Achievements
import com.brunothesatellite.idlesteprpg.engine.BIOMES
import com.brunothesatellite.idlesteprpg.engine.Balance
import com.brunothesatellite.idlesteprpg.engine.EndingSnapshot
import com.brunothesatellite.idlesteprpg.engine.EndingSnapshotBuilder
import com.brunothesatellite.idlesteprpg.engine.GameState
import com.brunothesatellite.idlesteprpg.engine.ITEM_SETS
import com.brunothesatellite.idlesteprpg.engine.Item
import com.brunothesatellite.idlesteprpg.engine.MAX_RATIONS
import com.brunothesatellite.idlesteprpg.engine.MAX_SHARDS
import com.brunothesatellite.idlesteprpg.engine.OathEngine
import com.brunothesatellite.idlesteprpg.engine.OathFamily
import com.brunothesatellite.idlesteprpg.engine.allBossTemplates
import com.brunothesatellite.idlesteprpg.engine.allMobTemplates
import com.brunothesatellite.idlesteprpg.engine.bossFor
import com.brunothesatellite.idlesteprpg.engine.discoveredSetSlots
import com.brunothesatellite.idlesteprpg.engine.fusionRankLabel
import com.brunothesatellite.idlesteprpg.engine.statsOf
import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt
import kotlin.random.Random

private data class EndingGuardian(
    val floor: Int,
    val name: String,
    val wins: Int,
    val attempts: Int
)

internal data class EndingAchievementCategory(
    val category: AchievementCategory,
    val unlocked: Int,
    val total: Int
)

internal data class EndingSummary(
    val floors: Int,
    val biomes: Int,
    val kills: Int,
    val guardians: Int,
    val days: Int,
    val steps: Int,
    val streak: Int,
    val normalWins: Int,
    val normalFights: Int,
    val bossWins: Int,
    val bossFights: Int,
    val finalBossAttempts: Int,
    val finalBossWins: Int,
    val averageCombatSeconds: Double,
    val combatCount: Int,
    val creaturesFound: Int,
    val creaturesTotal: Int,
    val guardiansFound: Int,
    val guardiansTotal: Int,
    val setsCompleted: Int,
    val setsTotal: Int,
    val achievementsUnlocked: Int,
    val achievementsTotal: Int,
    val achievementCategories: List<EndingAchievementCategory>,
    val capstonesUnlocked: Int,
    val capstonesTotal: Int
)

/** Agrège les compteurs locaux affichés par l'écran de fin et le rapport HTML. */
internal fun endingSummary(state: GameState, today: LocalDate = LocalDate.now()): EndingSummary {
    val telemetry = state.telemetry
    val days = runCatching {
        ChronoUnit.DAYS.between(LocalDate.parse(state.historyStart), today).toInt() + 1
    }.getOrDefault(1).coerceAtLeast(1)
    val mobs = allMobTemplates()
    val bosses = allBossTemplates()
    val unlockedAchievements = state.achievements.keys.filter { it in Achievements.byId }
    return EndingSummary(
        floors = state.floor.coerceAtMost(Balance.Target.ENDGAME_FINAL_FLOOR),
        biomes = BIOMES.count { state.floor >= it.fromFloor },
        kills = state.kills,
        guardians = state.bosses,
        days = days,
        steps = state.totalSteps,
        streak = state.streak,
        normalWins = telemetry.normalWins,
        normalFights = telemetry.normalFights,
        bossWins = telemetry.bossWins,
        bossFights = telemetry.bossFights,
        finalBossAttempts = telemetry.bossAttempts[Balance.Target.ENDGAME_FINAL_FLOOR] ?: 0,
        finalBossWins = telemetry.bossWinsByFloor[Balance.Target.ENDGAME_FINAL_FLOOR] ?: 0,
        averageCombatSeconds = if (telemetry.combatCount > 0) {
            telemetry.combatMs / 1000.0 / telemetry.combatCount
        } else {
            0.0
        },
        combatCount = telemetry.combatCount,
        creaturesFound = mobs.count { (state.bestiary[it.id] ?: 0) > 0 },
        creaturesTotal = mobs.size,
        guardiansFound = bosses.count { (state.bossKills[it.id] ?: 0) > 0 },
        guardiansTotal = bosses.size,
        setsCompleted = ITEM_SETS.count { discoveredSetSlots(state, it).size >= 6 },
        setsTotal = ITEM_SETS.size,
        achievementsUnlocked = unlockedAchievements.size,
        achievementsTotal = Achievements.ALL.size,
        achievementCategories = achievementCategoryRows(state),
        capstonesUnlocked = Achievements.ALL.count { it.capstone && it.id in state.achievements },
        capstonesTotal = Achievements.ALL.count { it.capstone }
    )
}

/**
 * État de démonstration pour l'aperçu debug : mêmes objets et ressources que la
 * sauvegarde réelle, mais les compteurs d'un joueur arrivé au palier 500.
 */
internal fun endingPreviewState(state: GameState): GameState {
    val attempts = (481..500).associateWith { if (it == 500) 3 else 1 + it % 3 }
    val wins = attempts.mapValues { (floor, count) ->
        when {
            floor == 88 -> 0
            floor == 500 -> 1
            floor % 5 == 0 -> count
            else -> maxOf(1, count - 1)
        }
    }
    return state.copy(
        floor = 501,
        level = maxOf(state.level, 200),
        historyStart = LocalDate.now().minusDays(41).toString(),
        totalSteps = maxOf(state.totalSteps, 1_284_000),
        kills = maxOf(state.kills, 3_482),
        bosses = maxOf(state.bosses, 124),
        streak = maxOf(state.streak, 11),
        telemetry = state.telemetry.copy(
            normalFights = maxOf(state.telemetry.normalFights, 3_412),
            normalWins = maxOf(state.telemetry.normalWins, 3_356),
            bossFights = maxOf(state.telemetry.bossFights, 151),
            bossWins = maxOf(state.telemetry.bossWins, 124),
            combatCount = maxOf(state.telemetry.combatCount, 3_563),
            combatMs = maxOf(state.telemetry.combatMs, 136_819_200L),
            bossAttempts = attempts,
            bossWinsByFloor = wins
        )
    )
}

internal fun snapshotDateLabel(epoch: Long): String {
    if (epoch <= 0L) return "—"
    return formatDate(Instant.ofEpochMilli(epoch).atZone(ZoneId.systemDefault()).toLocalDate())
}

private fun formatDurationHm(ms: Long): String {
    val totalMinutes = (ms / 60_000L).coerceAtLeast(0L)
    val hours = totalMinutes / 60L
    val minutes = totalMinutes % 60L
    return "${hours} h ${minutes.toString().padStart(2, '0')}"
}

private fun achievementTitle(def: AchievementDef, unlocked: Boolean, language: String): String =
    if (def.hidden && !unlocked) "???" else def.title(language)

@Composable
fun EndingOverlay(
    state: GameState,
    onContinue: () -> Unit,
    reducedMotion: Boolean = false,
    onOpenAchievements: () -> Unit = {},
    onOpenOaths: () -> Unit = {},
    frozen: EndingSnapshot? = null,
    forceLive: Boolean = false,
    replay: Boolean = false
) {
    val context = LocalContext.current
    val snapshot = remember(state, frozen, forceLive) {
        when {
            forceLive -> EndingSnapshotBuilder.build(state)
            frozen != null -> frozen
            state.endingSnapshot != null -> state.endingSnapshot!!
            else -> EndingSnapshotBuilder.build(state)
        }
    }
    val latestSnapshot = rememberUpdatedState(snapshot)
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/html")
    ) { uri ->
        if (uri != null) {
            val html = runCatching { endingReportHtml(context, latestSnapshot.value) }
                .onFailure { Log.e("EndingExport", "report generation failed", it) }
                .getOrNull()
            val ok = html != null && runCatching {
                context.contentResolver.openOutputStream(uri)?.use { stream ->
                    stream.write(html.toByteArray(Charsets.UTF_8))
                } ?: error("flux indisponible")
            }.onFailure { Log.e("EndingExport", "report write failed", it) }.isSuccess
            Toast.makeText(
                context,
                context.getString(if (ok) R.string.ending_export_done else R.string.ending_export_error),
                Toast.LENGTH_SHORT
            ).show()
        }
    }
    BackHandler(onBack = onContinue)

    Box(
        Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF040308), Color(0xFF0D0716), Color(0xFF1B0F08), Color(0xFF07060B))
                )
            )
            .clickable { }
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                EndingScene(reducedMotion, snapshot.equipment)
                Spacer(Modifier.height(8.dp))
                EndingLegend()
                Spacer(Modifier.height(14.dp))
                Text(
                    stringResource(
                        R.string.ending_eyebrow,
                        Balance.Target.ENDGAME_FINAL_FLOOR
                    ),
                    fontFamily = Pixel,
                    fontSize = 6.5.sp,
                    letterSpacing = 2.sp,
                    color = Gold,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    stringResource(R.string.ending_title),
                    style = androidx.compose.ui.text.TextStyle(
                        brush = Brush.verticalGradient(
                            listOf(Color(0xFFFFF4D0), GoldLight, Gold, Color(0xFF8B6122))
                        ),
                        fontFamily = Pixel,
                        fontSize = 23.sp,
                        lineHeight = 26.sp,
                        letterSpacing = 1.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    stringResource(R.string.ending_subtitle),
                    fontFamily = Pixel,
                    fontSize = 8.sp,
                    letterSpacing = 1.2.sp,
                    color = Gold,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    stringResource(
                        R.string.ending_epilogue,
                        Balance.Target.ENDGAME_FINAL_FLOOR,
                        BIOMES.size
                    ),
                    fontFamily = Pixel,
                    fontSize = 8.sp,
                    lineHeight = 12.sp,
                    color = Parchment,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(18.dp))
                EndHeroCard(snapshot, replay)
                Spacer(Modifier.height(10.dp))
                EndTraversalCard(snapshot)
                Spacer(Modifier.height(10.dp))
                EndTelemetryCard(snapshot)
                Spacer(Modifier.height(10.dp))
                EndOathsCard(snapshot, onOpenOaths)
                Spacer(Modifier.height(10.dp))
                EndAchievementsCard(snapshot, onOpenAchievements)
                Spacer(Modifier.height(10.dp))
                EndGuardiansCard(snapshot)
                Spacer(Modifier.height(10.dp))
                EndLootRelicsCard(snapshot)
                Spacer(Modifier.height(10.dp))
                EndMilestonesCard()
                Spacer(Modifier.height(20.dp))
                OverlayAction(
                    stringResource(if (replay) R.string.ending_replay_return else R.string.ending_continue),
                    Modifier.fillMaxWidth(),
                    onClick = onContinue,
                    primary = true
                )
                Spacer(Modifier.height(8.dp))
                OverlayAction(
                    stringResource(R.string.ending_export),
                    Modifier.fillMaxWidth(),
                    onClick = {
                        exportLauncher.launch(
                            context.getString(
                                R.string.ending_export_filename,
                                Balance.Target.ENDGAME_FINAL_FLOOR
                            )
                        )
                    }
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    stringResource(R.string.ending_telemetry_note),
                    fontFamily = Pixel,
                    fontSize = 6.3.sp,
                    color = Muted2,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

/* ---------- Scène ---------- */

@Composable
private fun EndingScene(reducedMotion: Boolean, equipment: List<Item>) {
    val stars = remember {
        val rnd = Random(4217)
        List(46) {
            Triple(rnd.nextFloat(), rnd.nextFloat() * 0.72f, 0.18f + rnd.nextFloat() * 0.5f)
        }
    }
    Box(
        Modifier
            .fillMaxWidth()
            .height(280.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF05040B), Color(0xFF080610), Color(0xFF140C18), Color(0xFF1E1218))
                )
            )
            .clipToBounds()
    ) {
        Canvas(Modifier.fillMaxSize()) {
            stars.forEach { (x, y, a) ->
                drawCircle(
                    color = Color(0xFFD9CFB6).copy(alpha = a * 0.55f),
                    radius = if (a > 0.5f) 1.6f else 1f,
                    center = Offset(x * size.width, y * size.height)
                )
            }
            val stone = Color(0xFF2A2433).copy(alpha = 0.5f)
            val stoneHi = Color(0xFF4A4058).copy(alpha = 0.45f)
            listOf(
                8.dp.toPx() to 96.dp.toPx(),
                size.width - 34.dp.toPx() to 82.dp.toPx()
            ).forEach { (x, top) ->
                drawRect(stone, Offset(x, top), size = androidx.compose.ui.geometry.Size(24.dp.toPx(), size.height - top))
                drawRect(
                    stoneHi,
                    Offset(x + 3.dp.toPx(), top + 6.dp.toPx()),
                    size = androidx.compose.ui.geometry.Size(18.dp.toPx(), 3.dp.toPx())
                )
            }
        }

        Box(
            Modifier
                .align(Alignment.TopEnd)
                .padding(top = 40.dp, end = 34.dp)
                .size(38.dp)
                .background(
                    Brush.radialGradient(
                        listOf(Color(0xFFF9EDCB), Color(0xFFE9D9B0), Color(0xFFC9B98E))
                    ),
                    CircleShape
                )
        )

        Text(
            stringResource(R.string.ending_badge, Balance.Target.ENDGAME_FINAL_FLOOR),
            fontFamily = Pixel,
            fontSize = 6.sp,
            letterSpacing = 1.1.sp,
            color = Gold,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(10.dp)
                .border(1.dp, Line.copy(alpha = 0.7f), RoundedCornerShape(3.dp))
                .background(Color(0xFF07060B).copy(alpha = 0.55f))
                .padding(horizontal = 5.dp, vertical = 3.dp)
        )

        AssetImage(
            "env/statue_hero.png",
            Modifier
                .align(Alignment.Center)
                .offset(y = (-30).dp)
                .height(174.dp)
                .width(116.dp)
                .alpha(0.62f)
                .zIndex(1.3f)
        )

        AssetImage(
            "env/statue_hero.png",
            Modifier
                .align(Alignment.BottomStart)
                .padding(start = 4.dp, bottom = 18.dp)
                .height(84.dp)
                .width(56.dp)
                .alpha(0.62f)
                .zIndex(0.4f)
        )

        Box(
            Modifier
                .align(Alignment.Center)
                .offset(y = 42.dp)
                .size(172.dp)
                .zIndex(1.6f),
            contentAlignment = Alignment.Center
        ) {
            GoldenAura(Modifier.fillMaxSize(), animate = !reducedMotion)
            HeroPaperDoll(
                heroLookLayersFor(equipment),
                Modifier.size(96.dp)
            )
        }

        AssetImage(
            bossFor(Balance.Target.ENDGAME_FINAL_FLOOR).icon,
            Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 2.dp, bottom = 8.dp)
                .height(82.dp)
                .width(124.dp)
                .alpha(0.86f)
                .zIndex(0.6f)
        )
    }
}

@Composable
private fun EndingLegend() {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        LegendItem(stringResource(R.string.ending_legend_statue, Balance.Target.ENDGAME_FINAL_FLOOR), Gold, Modifier.weight(1f))
        LegendItem(stringResource(R.string.ending_legend_hero), GoldLight, Modifier.weight(1f), TextAlign.Center)
        LegendItem(stringResource(R.string.ending_legend_boss), Ember, Modifier.weight(1f), TextAlign.End)
    }
}

@Composable
private fun LegendItem(
    text: String,
    color: Color,
    modifier: Modifier = Modifier,
    align: TextAlign = TextAlign.Start
) {
    Row(
        modifier,
        horizontalArrangement = if (align == TextAlign.End) Arrangement.End else if (align == TextAlign.Center) Arrangement.Center else Arrangement.Start,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(3.dp).rotate(45f).background(color.copy(alpha = 0.7f)))
        Spacer(Modifier.width(4.dp))
        Text(
            text,
            fontFamily = Pixel,
            fontSize = 6.2.sp,
            letterSpacing = 0.8.sp,
            color = Muted2,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = align
        )
    }
}

/* ---------- Cartes ---------- */

@Composable
private fun EndHeroCard(snapshot: EndingSnapshot, replay: Boolean) {
    val res = LocalContext.current.resources
    val unlocked = Achievements.ALL.count { it.id in snapshot.achievements }
    val capstones = Achievements.ALL.count { it.capstone && it.id in snapshot.achievements }
    val capstoneTotal = Achievements.ALL.count { it.capstone }
    val percent = if (Achievements.ALL.isEmpty()) 0 else (unlocked * 100 / Achievements.ALL.size)
    PixelCard(Modifier.fillMaxWidth(), borderColor = Gold.copy(alpha = 0.35f)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(listOf(GoldLight, Gold, GoldDeep))
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    snapshot.level.toString(),
                    fontFamily = Pixel,
                    fontSize = 15.sp,
                    lineHeight = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = Ink,
                    maxLines = 1,
                    softWrap = false
                )
            }
            Spacer(Modifier.width(9.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.ending_legend_hero),
                    fontFamily = Pixel,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = Parchment
                )
                Text(
                    stringResource(
                        R.string.ending_days_steps,
                        snapshot.days,
                        formatCompact(snapshot.steps)
                    ),
                    fontFamily = Pixel,
                    fontSize = 7.sp,
                    color = Muted
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    stringResource(if (replay) R.string.ending_frozen_meta else R.string.ending_dossier).uppercase(),
                    fontFamily = Pixel,
                    fontSize = 6.sp,
                    letterSpacing = 1.sp,
                    color = Gold
                )
                Text(
                    if (replay) snapshotDateLabel(snapshot.capturedAt)
                    else stringResource(R.string.ending_save_meta, snapshot.saveVersion),
                    fontFamily = Pixel,
                    fontSize = 6.sp,
                    color = if (replay) Green else Muted2
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            EndingStat(stringResource(R.string.ending_stat_hp), formatCompact(snapshot.maxHp), Modifier.weight(1f))
            EndingStat(stringResource(R.string.ending_stat_atk), formatCompact(snapshot.atk), Modifier.weight(1f))
            EndingStat(stringResource(R.string.ending_stat_vit), decimalRes(snapshot.speed), Modifier.weight(1f))
        }
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            EndingStat(stringResource(R.string.ending_stat_crit), "${snapshot.crit} %", Modifier.weight(1f))
            EndingStat(
                stringResource(R.string.ending_stat_regen),
                stringResource(R.string.ending_regen_value, decimalRes(snapshot.regen)),
                Modifier.weight(1f)
            )
            EndingStat(stringResource(R.string.ending_stat_ferveur), snapshot.ferveur.toString(), Modifier.weight(1f))
        }
        Spacer(Modifier.height(6.dp))
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                rankTitle(res, snapshot.floor),
                fontFamily = Pixel,
                fontSize = 7.sp,
                color = GoldLight
            )
            Text(
                "$percent % · $capstones / $capstoneTotal",
                fontFamily = Pixel,
                fontSize = 6.3.sp,
                color = Muted
            )
        }
    }
}

@Composable
private fun EndingStat(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier
            .clip(RoundedCornerShape(4.dp))
            .background(Color.Black.copy(alpha = 0.18f))
            .border(1.dp, Line.copy(alpha = 0.6f), RoundedCornerShape(4.dp))
            .padding(horizontal = 6.dp, vertical = 5.dp)
    ) {
        Text(
            label.uppercase(),
            fontFamily = Pixel,
            fontSize = 6.sp,
            letterSpacing = 0.8.sp,
            color = Muted2,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            value,
            fontFamily = Pixel,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = GoldLight,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun EndTripleStat(label: String, value: String, sub: String, modifier: Modifier = Modifier) {
    Column(
        modifier
            .clip(RoundedCornerShape(4.dp))
            .background(Color.Black.copy(alpha = 0.18f))
            .border(1.dp, Line.copy(alpha = 0.6f), RoundedCornerShape(4.dp))
            .padding(horizontal = 6.dp, vertical = 5.dp)
    ) {
        Text(
            label.uppercase(),
            fontFamily = Pixel,
            fontSize = 5.8.sp,
            letterSpacing = 0.5.sp,
            color = Muted2,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            value,
            fontFamily = Pixel,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold,
            color = GoldLight,
            maxLines = 1
        )
        Text(
            sub,
            fontFamily = Pixel,
            fontSize = 5.6.sp,
            color = Muted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun EndTraversalCard(snapshot: EndingSnapshot) {
    PixelCard(Modifier.fillMaxWidth()) {
        SectionLabel(stringResource(R.string.ending_traversal), color = Gold)
        Spacer(Modifier.height(7.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            EndTripleStat(
                stringResource(R.string.ending_kpi_floors),
                "${snapshot.floor} / ${Balance.Target.ENDGAME_FINAL_FLOOR}",
                "",
                Modifier.weight(1f)
            )
            EndTripleStat(
                stringResource(R.string.ending_kpi_biomes),
                "${snapshot.biomes} / ${BIOMES.size}",
                "",
                Modifier.weight(1f)
            )
            EndTripleStat(
                stringResource(R.string.ending_kpi_enemies),
                formatCompact(snapshot.kills),
                "",
                Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            EndTripleStat(
                stringResource(R.string.ending_kpi_guardians),
                formatCompact(snapshot.guardiansDefeated),
                "",
                Modifier.weight(1f)
            )
            EndTripleStat(
                stringResource(R.string.ending_kpi_steps),
                formatCompact(snapshot.steps),
                "",
                Modifier.weight(1f)
            )
            EndTripleStat(
                stringResource(R.string.ending_kpi_days),
                snapshot.days.toString(),
                stringResource(R.string.ending_streak_short, snapshot.streak),
                Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(9.dp))
        EndMeter(
            stringResource(R.string.ending_creatures_found),
            "${snapshot.creaturesFound} / ${snapshot.creaturesTotal}",
            fraction(snapshot.creaturesFound, snapshot.creaturesTotal),
            Green
        )
        Spacer(Modifier.height(7.dp))
        EndMeter(
            stringResource(R.string.ending_guardians_codex),
            "${snapshot.codexGuardiansFound} / ${snapshot.codexGuardiansTotal}",
            fraction(snapshot.codexGuardiansFound, snapshot.codexGuardiansTotal),
            Gold
        )
        Spacer(Modifier.height(7.dp))
        EndMeter(
            stringResource(R.string.ending_sets_completed),
            "${snapshot.setsCompleted} / ${snapshot.setsTotal}",
            fraction(snapshot.setsCompleted, snapshot.setsTotal),
            Epic
        )
    }
}

@Composable
private fun EndTelemetryCard(snapshot: EndingSnapshot) {
    val firstTryPercent = if (snapshot.firstTryTotal > 0) {
        (snapshot.firstTryWins * 100.0 / snapshot.firstTryTotal).roundToInt()
    } else {
        0
    }
    PixelCard(Modifier.fillMaxWidth()) {
        SectionLabel(stringResource(R.string.ending_telemetry), color = Gold)
        Spacer(Modifier.height(8.dp))
        EndMeter(
            stringResource(R.string.ending_normal_fights),
            stringResource(R.string.ending_wins_fights, snapshot.normalWins, snapshot.normalFights),
            fraction(snapshot.normalWins, snapshot.normalFights),
            Ember
        )
        Spacer(Modifier.height(8.dp))
        EndMeter(
            stringResource(R.string.ending_guardian_fights),
            stringResource(R.string.ending_wins_fights, snapshot.bossWins, snapshot.bossFights),
            fraction(snapshot.bossWins, snapshot.bossFights),
            Gold
        )
        Spacer(Modifier.height(8.dp))
        EndMeter(
            stringResource(R.string.ending_final_boss, Balance.Target.ENDGAME_FINAL_FLOOR),
            stringResource(
                R.string.ending_final_boss_value,
                snapshot.finalBossAttempts,
                snapshot.finalBossWins
            ),
            fraction(snapshot.finalBossWins, snapshot.finalBossAttempts),
            Blue
        )
        Spacer(Modifier.height(8.dp))
        EndLine(
            stringResource(R.string.ending_avg_duration),
            stringResource(
                R.string.ending_avg_value,
                decimalRes(snapshot.averageCombatSeconds),
                formatCompact(snapshot.combatCount)
            )
        )
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            EndTripleStat(
                stringResource(R.string.ending_first_try),
                "$firstTryPercent %",
                stringResource(R.string.ending_first_try_value, snapshot.firstTryWins, snapshot.firstTryTotal),
                Modifier.weight(1f)
            )
            EndTripleStat(
                stringResource(R.string.ending_combat_time),
                formatDurationHm(snapshot.combatMs),
                stringResource(R.string.ending_combat_count, formatCompact(snapshot.combatCount)),
                Modifier.weight(1f)
            )
            EndTripleStat(
                stringResource(R.string.ending_avg_duration),
                "${decimalRes(snapshot.averageCombatSeconds)} s",
                stringResource(R.string.ending_avg_short_value),
                Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(9.dp))
        SectionLabel(stringResource(R.string.ending_road_log), color = Gold)
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            EndingStat(stringResource(R.string.ending_elites), formatCompact(snapshot.elitesKilled), Modifier.weight(1f))
            EndingStat(stringResource(R.string.ending_chests), formatCompact(snapshot.chestsOpened), Modifier.weight(1f))
            EndingStat(stringResource(R.string.ending_hunts), formatCompact(snapshot.huntsCompleted), Modifier.weight(1f))
        }
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            EndingStat(stringResource(R.string.ending_specials), formatCompact(snapshot.specialsResolved), Modifier.weight(1f))
            EndingStat(stringResource(R.string.ending_retreats), formatCompact(snapshot.retreats), Modifier.weight(1f))
            EndingStat(stringResource(R.string.ending_gold_earned), formatCompact(snapshot.goldEarned), Modifier.weight(1f))
        }
        Spacer(Modifier.height(5.dp))
        Text(
            stringResource(R.string.ending_first_try_note),
            fontFamily = Pixel,
            fontSize = 5.8.sp,
            lineHeight = 8.4.sp,
            color = Muted2
        )
    }
}

@Composable
private fun EndOathsCard(snapshot: EndingSnapshot, onOpenOaths: () -> Unit) {
    val fr = AppLocale.current.language == "fr"
    val language = if (fr) "fr" else "en"
    val tracked = snapshot.oathsCompletedById
    val legacyMissing = tracked.isEmpty() && snapshot.oathsCompleted > 0
    val order = remember { OathEngine.ALL.mapIndexed { index, def -> def.id to index }.toMap() }
    val top = tracked.entries
        .sortedWith(
            compareByDescending<Map.Entry<String, Int>> { it.value }
                .thenBy { order[it.key] ?: Int.MAX_VALUE }
        )
        .take(3)
        .mapNotNull { entry -> OathEngine.def(entry.key)?.let { it to entry.value } }
    val dayPercent = if (snapshot.days > 0) {
        (snapshot.perfectDays * 100.0 / snapshot.days).roundToInt()
    } else {
        0
    }
    PixelCard(Modifier.fillMaxWidth()) {
        SectionLabel(stringResource(R.string.ending_oaths), color = Gold)
        Spacer(Modifier.height(7.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            EndKpiCentered(stringResource(R.string.ending_oaths_kept), snapshot.oathsCompleted.toString(), Ember, Modifier.weight(1f))
            EndKpiCentered(stringResource(R.string.ending_perfect_days), snapshot.perfectDays.toString(), Green, Modifier.weight(1f))
            EndKpiCentered(
                stringResource(R.string.ending_active_streak),
                stringResource(R.string.ending_days_short, snapshot.streak),
                GoldLight,
                Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(7.dp))
        EndMeter(
            stringResource(R.string.ending_perfect_days_meter),
            stringResource(R.string.ending_perfect_days_value, snapshot.perfectDays, snapshot.days, dayPercent),
            fraction(snapshot.perfectDays, snapshot.days),
            Ember
        )
        if (legacyMissing) {
            Spacer(Modifier.height(7.dp))
            Text(
                stringResource(R.string.ending_oaths_legacy_note),
                fontFamily = Pixel,
                fontSize = 6.4.sp,
                lineHeight = 9.sp,
                color = Muted
            )
        } else {
            if (top.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                SectionLabel(stringResource(R.string.ending_most_kept), color = Gold)
                Spacer(Modifier.height(5.dp))
                val maxCount = top.maxOfOrNull { it.second }?.coerceAtLeast(1) ?: 1
                top.forEach { (def, count) ->
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 1.5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            def.title(language),
                            fontFamily = Pixel,
                            fontSize = 7.2.sp,
                            color = Parchment,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Box(
                            Modifier
                                .width(64.dp)
                                .height(4.dp)
                                .clip(RoundedCornerShape(50))
                                .background(Line.copy(alpha = 0.65f))
                        ) {
                            Box(
                                Modifier
                                    .fillMaxWidth(count.toFloat() / maxCount)
                                    .height(4.dp)
                                    .background(Ember)
                            )
                        }
                        Text(
                            "× $count",
                            fontFamily = Pixel,
                            fontSize = 7.sp,
                            fontWeight = FontWeight.Bold,
                            color = GoldLight,
                            modifier = Modifier.padding(start = 5.dp).widthIn(min = 24.dp),
                            textAlign = TextAlign.End
                        )
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            SectionLabel(stringResource(R.string.ending_by_family), color = Gold)
            Spacer(Modifier.height(5.dp))
            OathFamily.entries.chunked(4).forEach { rowFamilies ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    rowFamilies.forEach { family ->
                        val total = OathEngine.ALL.filter { it.family == family }.sumOf { tracked[it.id] ?: 0 }
                        Column(
                            Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color.Black.copy(alpha = 0.16f))
                                .border(1.dp, Line.copy(alpha = 0.6f), RoundedCornerShape(4.dp))
                                .padding(horizontal = 3.dp, vertical = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                oathFamilyLabel(family, fr).uppercase(),
                                fontFamily = Pixel,
                                fontSize = 5.4.sp,
                                letterSpacing = 0.3.sp,
                                color = Muted2,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                total.toString(),
                                fontFamily = Pixel,
                                fontSize = 8.6.sp,
                                fontWeight = FontWeight.Bold,
                                color = GoldLight,
                                maxLines = 1
                            )
                        }
                    }
                }
                Spacer(Modifier.height(5.dp))
            }
            val allOnce = OathEngine.ALL.count { (tracked[it.id] ?: 0) > 0 }
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    stringResource(R.string.ending_oaths_all_once, allOnce, OathEngine.ALL.size),
                    fontFamily = Pixel,
                    fontSize = 6.2.sp,
                    color = if (allOnce == OathEngine.ALL.size) Green else Muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    "× N",
                    fontFamily = Pixel,
                    fontSize = 6.2.sp,
                    color = Muted2
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        OverlayAction(
            stringResource(R.string.ending_oaths_see_all),
            Modifier.fillMaxWidth(),
            onClick = onOpenOaths
        )
        Spacer(Modifier.height(5.dp))
        Text(
            when {
                snapshot.oathsPartialHistory -> stringResource(
                    R.string.ending_oaths_partial_note,
                    snapshot.oathsTrackedTotal,
                    snapshot.oathsCompleted
                )
                legacyMissing -> stringResource(R.string.ending_oaths_legacy_note)
                else -> stringResource(R.string.ending_oaths_tracked_note)
            },
            fontFamily = Pixel,
            fontSize = 5.9.sp,
            lineHeight = 8.4.sp,
            color = Muted2
        )
    }
}

@Composable
private fun EndKpiCentered(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Column(
        modifier
            .clip(RoundedCornerShape(4.dp))
            .background(Color.Black.copy(alpha = 0.18f))
            .border(1.dp, Line.copy(alpha = 0.6f), RoundedCornerShape(4.dp))
            .padding(horizontal = 5.dp, vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            value,
            fontFamily = Pixel,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = color,
            maxLines = 1
        )
        Text(
            label.uppercase(),
            fontFamily = Pixel,
            fontSize = 5.5.sp,
            letterSpacing = 0.4.sp,
            color = Muted2,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun EndAchievementsCard(snapshot: EndingSnapshot, onOpenAchievements: () -> Unit) {
    val language = AppLocale.current.language
    val fr = language == "fr"
    val view = remember(snapshot) { frozenAchievementView(snapshot) }
    val unlockedDefs = Achievements.ALL.filter { it.id in view.unlocked }
    val lockedDefs = Achievements.ALL.filter { it.id !in view.unlocked }
    val capstones = Achievements.ALL.filter { it.capstone }
    val capstonesUnlocked = capstones.count { it.id in view.unlocked }
    val categoryRows = remember(snapshot) {
        AchievementCategory.entries.map { category ->
            val defs = Achievements.ALL.filter { it.category == category }
            EndingAchievementCategory(
                category = category,
                unlocked = defs.count { it.id in view.unlocked },
                total = defs.size
            )
        }
    }
    val near = remember(snapshot) {
        lockedDefs
            .filter { !it.hidden && it.target > 0 }
            .map { it to ((view.progress[it.id] ?: 0).toDouble() / it.target.toDouble()) }
            .sortedByDescending { it.second }
            .take(3)
            .map { it.first }
    }
    val recent = remember(snapshot) {
        view.unlocked.entries
            .asSequence()
            .filter { it.value > 0L && it.key in Achievements.byId }
            .sortedByDescending { it.value }
            .take(3)
            .mapNotNull { entry -> Achievements.byId[entry.key]?.let { it to entry.value } }
            .toList()
    }
    val total = Achievements.ALL.size
    val unlocked = unlockedDefs.size
    val fraction = fraction(unlocked, total)
    PixelCard(Modifier.fillMaxWidth()) {
        SectionLabel(stringResource(R.string.ending_achievements), color = Gold)
        Spacer(Modifier.height(6.dp))
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "$unlocked / $total",
                fontFamily = Pixel,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = if (fraction >= 1f) Green else GoldLight
            )
            Text(
                "${(fraction * 100).roundToInt()} %",
                fontFamily = Pixel,
                fontSize = 8.sp,
                color = Muted
            )
        }
        Spacer(Modifier.height(3.dp))
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                stringResource(R.string.ending_achievements_reached, unlocked) +
                    " · " + stringResource(R.string.ending_achievements_remaining, total - unlocked),
                fontFamily = Pixel,
                fontSize = 6.2.sp,
                color = Muted
            )
            Text(
                stringResource(R.string.ending_capstones_count, capstonesUnlocked, capstones.size),
                fontFamily = Pixel,
                fontSize = 6.2.sp,
                color = Muted
            )
        }
        Spacer(Modifier.height(4.dp))
        EndMeter(
            stringResource(R.string.ending_progress_global),
            "$unlocked / $total",
            fraction,
            Gold
        )
        Spacer(Modifier.height(8.dp))
        categoryRows.chunked(2).forEach { rowCategories ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                rowCategories.forEach { row ->
                    EndCategoryMeter(
                        categoryLabel(row.category, fr),
                        "${row.unlocked} / ${row.total}",
                        fraction(row.unlocked, row.total),
                        categoryColor(row.category),
                        Modifier.weight(1f)
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
        }
        if (near.isNotEmpty()) {
            SectionLabel(stringResource(R.string.ending_almost), color = Gold)
            Spacer(Modifier.height(5.dp))
            near.forEach { def ->
                val progress = (view.progress[def.id] ?: 0).coerceAtMost(def.target)
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 1.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        def.title(language),
                        fontFamily = Pixel,
                        fontSize = 6.7.sp,
                        color = Parchment,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        "$progress / ${def.target}",
                        fontFamily = Pixel,
                        fontSize = 6.4.sp,
                        fontWeight = FontWeight.Bold,
                        color = GoldLight
                    )
                }
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Line.copy(alpha = 0.65f))
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth(fraction(progress, def.target))
                            .fillMaxHeight()
                            .background(GoldLight)
                    )
                }
                Spacer(Modifier.height(5.dp))
            }
        }
        Spacer(Modifier.height(3.dp))
        SectionLabel(
            stringResource(R.string.ending_capstones_title, capstonesUnlocked, capstones.size),
            color = Gold
        )
        Spacer(Modifier.height(4.dp))
        capstones.chunked(2).forEach { rowCapstones ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                rowCapstones.forEach { def ->
                    val on = def.id in view.unlocked
                    Row(
                        Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            if (on) "✓" else "◇",
                            fontSize = 6.8.sp,
                            color = if (on) Green else Muted2
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            achievementTitle(def, on, language),
                            fontFamily = Pixel,
                            fontSize = 6.1.sp,
                            color = if (on) Parchment else Muted2,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (rowCapstones.size == 1) Spacer(Modifier.weight(1f))
            }
            Spacer(Modifier.height(2.dp))
        }
        if (recent.isNotEmpty()) {
            Spacer(Modifier.height(5.dp))
            SectionLabel(stringResource(R.string.ending_latest_feats), color = Gold)
            Spacer(Modifier.height(3.dp))
            recent.forEach { (def, date) ->
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 1.2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AssetIcon(categoryIconPath(def.category, def.capstone), 10.dp, Modifier.width(13.dp))
                    Text(
                        def.title(language),
                        fontFamily = Pixel,
                        fontSize = 6.2.sp,
                        color = Parchment,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        dateLabel(date, fr),
                        fontFamily = Pixel,
                        fontSize = 5.8.sp,
                        color = Green,
                        modifier = Modifier.padding(start = 5.dp)
                    )
                }
            }
        }
        Spacer(Modifier.height(9.dp))
        OverlayAction(
            stringResource(R.string.ending_view_all_feats, total),
            Modifier.fillMaxWidth(),
            onClick = onOpenAchievements
        )
    }
}

@Composable
private fun EndCategoryMeter(
    label: String,
    value: String,
    fraction: Float,
    color: Color,
    modifier: Modifier = Modifier
) {
    Column(modifier) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                label.uppercase(),
                fontFamily = Pixel,
                fontSize = 5.9.sp,
                letterSpacing = 0.3.sp,
                color = Muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text(
                value,
                fontFamily = Pixel,
                fontSize = 6.sp,
                fontWeight = FontWeight.Bold,
                color = GoldLight,
                maxLines = 1
            )
        }
        Spacer(Modifier.height(2.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(RoundedCornerShape(50))
                .background(Line.copy(alpha = 0.65f))
        ) {
            Box(
                Modifier
                    .fillMaxWidth(fraction)
                    .fillMaxHeight()
                    .background(color)
            )
        }
    }
}

@Composable
private fun EndGuardiansCard(snapshot: EndingSnapshot) {
    val res = LocalContext.current.resources
    var expanded by rememberSaveable { mutableStateOf(true) }
    val guardians = remember(snapshot, res) {
        snapshot.guardians.map { guardian ->
            EndingGuardian(
                floor = guardian.floor,
                name = creatureName(res, bossFor(guardian.floor).name),
                wins = guardian.wins,
                attempts = guardian.attempts
            )
        }
    }
    val firstTry = guardians.count { it.attempts == 1 && it.wins > 0 }
    val finalAttempts = guardians.firstOrNull { it.floor == Balance.Target.ENDGAME_FINAL_FLOOR }?.attempts ?: 0
    PixelCard(Modifier.fillMaxWidth()) {
        SectionLabel(
            stringResource(
                R.string.ending_guardians_title,
                Balance.Target.ENDGAME_FINAL_FLOOR - 19,
                Balance.Target.ENDGAME_FINAL_FLOOR
            ),
            color = Gold
        )
        Spacer(Modifier.height(5.dp))
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                stringResource(R.string.ending_guardians_recap, firstTry, guardians.size),
                fontFamily = Pixel,
                fontSize = 6.6.sp,
                fontWeight = FontWeight.Bold,
                color = Parchment
            )
            Text(
                stringResource(R.string.ending_final_attempts, finalAttempts),
                fontFamily = Pixel,
                fontSize = 6.2.sp,
                color = Ember
            )
        }
        if (expanded) {
            Spacer(Modifier.height(5.dp))
            guardians.forEach { guardian ->
                val last = guardian.floor == Balance.Target.ENDGAME_FINAL_FLOOR
                Row(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 15.dp)
                        .padding(vertical = 1.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        guardian.floor.toString(),
                        fontFamily = Pixel,
                        fontSize = 6.5.sp,
                        color = if (last) Gold else Muted2,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.widthIn(min = 28.dp)
                    )
                    Text(
                        guardian.name,
                        fontFamily = Pixel,
                        fontSize = 7.sp,
                        color = if (last) GoldLight else if (guardian.attempts > 0) Parchment else Muted2,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        Modifier
                            .width(40.dp)
                            .height(3.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Line.copy(alpha = 0.65f))
                    ) {
                        Box(
                            Modifier
                                .fillMaxWidth(fraction(guardian.wins, guardian.attempts))
                                .fillMaxHeight()
                                .background(if (last) Gold else Ember.copy(alpha = 0.8f))
                        )
                    }
                    Text(
                        stringResource(R.string.ending_wins_attempts, guardian.wins, guardian.attempts),
                        fontFamily = Pixel,
                        fontSize = 6.2.sp,
                        color = Muted,
                        textAlign = TextAlign.End,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.widthIn(min = 42.dp)
                    )
                }
            }
        }
        Spacer(Modifier.height(7.dp))
        OverlayAction(
            stringResource(if (expanded) R.string.ending_hide_guardians else R.string.ending_show_guardians),
            Modifier.fillMaxWidth(),
            onClick = { expanded = !expanded }
        )
    }
}

@Composable
private fun EndLootRelicsCard(snapshot: EndingSnapshot) {
    val res = LocalContext.current.resources
    val layers = remember(snapshot) { heroLookLayersFor(snapshot.equipment) }
    PixelCard(Modifier.fillMaxWidth()) {
        SectionLabel(stringResource(R.string.ending_loot), color = Gold)
        Spacer(Modifier.height(7.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            EndingCoin(stringResource(R.string.ending_gold_kept), formatCompact(snapshot.gold), Modifier.weight(1f))
            EndingCoin(stringResource(R.string.ending_gold_earned), formatCompact(snapshot.goldEarned), Modifier.weight(1f))
            EndingCoin(stringResource(R.string.ending_shards), "${snapshot.shards} / $MAX_SHARDS", Modifier.weight(1f))
            EndingCoin(stringResource(R.string.ending_rations), "${snapshot.rations} / $MAX_RATIONS", Modifier.weight(1f))
        }
        Spacer(Modifier.height(5.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            EndingCoin(stringResource(R.string.ending_legendaries), snapshot.legendaryDrops.toString(), Modifier.weight(1f))
            EndingCoin(stringResource(R.string.ending_fusion_max), fusionRankLabel(snapshot.maxFusionLevel).ifBlank { "—" }, Modifier.weight(1f))
            EndingCoin(stringResource(R.string.ending_upgrades_short), snapshot.upgradesTotal.toString(), Modifier.weight(1f))
            EndingCoin(stringResource(R.string.ending_camp), stringResource(R.string.ending_camp_levels, snapshot.campLevels), Modifier.weight(1f))
        }
        Spacer(Modifier.height(9.dp))
        SectionLabel(stringResource(R.string.ending_equipment), color = Gold)
        Spacer(Modifier.height(5.dp))
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(4.dp))
                .background(Color.Black.copy(alpha = 0.16f))
                .border(1.dp, Line.copy(alpha = 0.6f), RoundedCornerShape(4.dp))
                .padding(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            HeroPaperDoll(layers, Modifier.size(104.dp))
            Spacer(Modifier.width(9.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.ending_kaelen_victory),
                    fontFamily = Pixel,
                    fontSize = 7.4.sp,
                    fontWeight = FontWeight.Bold,
                    color = Parchment
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    stringResource(R.string.ending_paperdoll_frozen, snapshot.equipment.size),
                    fontFamily = Pixel,
                    fontSize = 5.9.sp,
                    letterSpacing = 0.4.sp,
                    color = Gold
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    stringResource(R.string.ending_paperdoll_note),
                    fontFamily = Pixel,
                    fontSize = 5.8.sp,
                    lineHeight = 8.2.sp,
                    color = Muted
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        snapshot.equipment.chunked(2).forEach { rowItems ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                rowItems.forEach { item ->
                    EndGearCard(item, res, Modifier.weight(1f))
                }
                if (rowItems.size == 1) Spacer(Modifier.weight(1f))
            }
            Spacer(Modifier.height(5.dp))
        }
    }
}

@Composable
private fun EndGearCard(item: Item, res: Resources, modifier: Modifier = Modifier) {
    Column(
        modifier
            .clip(RoundedCornerShape(4.dp))
            .background(Color.Black.copy(alpha = 0.16f))
            .border(1.dp, Line.copy(alpha = 0.6f), RoundedCornerShape(4.dp))
            .padding(horizontal = 6.dp, vertical = 5.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(4.dp).rotate(45f).background(rarityColor(item.rarity)))
            Spacer(Modifier.width(5.dp))
            Text(
                slotLabelRes(item.slot).uppercase(),
                fontFamily = Pixel,
                fontSize = 5.6.sp,
                letterSpacing = 0.5.sp,
                color = Muted2,
                maxLines = 1
            )
        }
        Text(
            itemName(res, item),
            fontFamily = Pixel,
            fontSize = 6.5.sp,
            color = Parchment,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            statLineRes(res, item),
            fontFamily = Pixel,
            fontSize = 5.6.sp,
            lineHeight = 8.sp,
            color = Muted,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun EndingCoin(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier
            .clip(RoundedCornerShape(4.dp))
            .background(Color.Black.copy(alpha = 0.18f))
            .border(1.dp, Line.copy(alpha = 0.6f), RoundedCornerShape(4.dp))
            .padding(horizontal = 4.dp, vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            label.uppercase(),
            fontFamily = Pixel,
            fontSize = 5.6.sp,
            letterSpacing = 0.4.sp,
            color = Muted2,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(2.dp))
        Text(
            value,
            fontFamily = Pixel,
            fontSize = 8.8.sp,
            fontWeight = FontWeight.Bold,
            color = GoldLight,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun EndMilestonesCard() {
    PixelCard(Modifier.fillMaxWidth()) {
        SectionLabel(stringResource(R.string.ending_milestones), color = Gold)
        Spacer(Modifier.height(6.dp))
        listOf(
            stringResource(
                R.string.ending_milestone_100,
                Balance.Target.ENDGAME_FINAL_FLOOR
            ),
            stringResource(R.string.ending_milestone_final),
            stringResource(
                R.string.ending_milestone_endless,
                Balance.Target.ENDGAME_FINAL_FLOOR + 1
            )
        ).forEach { text ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.size(4.dp).rotate(45f).background(Gold.copy(alpha = 0.8f)))
                Spacer(Modifier.width(6.dp))
                Text(
                    text,
                    fontFamily = Pixel,
                    fontSize = 7.sp,
                    color = Parchment
                )
            }
        }
    }
}

@Composable
private fun EndLine(label: String, value: String) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            label,
            fontFamily = Pixel,
            fontSize = 7.5.sp,
            color = Muted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Text(
            value,
            fontFamily = Pixel,
            fontSize = 7.8.sp,
            fontWeight = FontWeight.Bold,
            color = Parchment,
            textAlign = TextAlign.End
        )
    }
}

@Composable
private fun EndMeter(label: String, value: String, fraction: Float, color: Color) {
    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                label,
                fontFamily = Pixel,
                fontSize = 7.5.sp,
                color = Muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text(
                value,
                fontFamily = Pixel,
                fontSize = 7.sp,
                fontWeight = FontWeight.Bold,
                color = GoldLight,
                textAlign = TextAlign.End,
                maxLines = 1
            )
        }
        Spacer(Modifier.height(3.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(RoundedCornerShape(50))
                .background(Line.copy(alpha = 0.65f))
        ) {
            Box(
                Modifier
                    .fillMaxWidth(fraction)
                    .fillMaxHeight()
                    .background(color)
            )
        }
    }
}

private fun fraction(value: Int, total: Int): Float =
    if (total <= 0) 0f else (value.toFloat() / total).coerceIn(0f, 1f)

/* ---------- Rapport HTML ---------- */

private fun pixelFontCss(context: Context): String = runCatching {
    val bytes = context.resources.openRawResource(R.raw.pixelify_sans).readBytes()
    val encoded = Base64.encodeToString(bytes, Base64.NO_WRAP)
    "@font-face{font-family:'Pixelify Sans';src:url(data:font/woff2;base64,$encoded) format('woff2');font-weight:400 700;font-display:swap;}"
}.getOrDefault("")

internal fun escapeHtml(value: String): String = value
    .replace("&", "&amp;")
    .replace("<", "&lt;")
    .replace(">", "&gt;")
    .replace("\"", "&quot;")

internal fun achievementCategoryRowsHtml(state: GameState, language: String): String {
    val fr = language == "fr"
    return achievementCategoryRows(state).joinToString("") { category ->
        "<tr><td>${escapeHtml(categoryLabel(category.category, fr))}</td>" +
            "<td>${category.unlocked} / ${category.total}</td></tr>"
    }
}

internal fun achievementCategoryRowsHtml(snapshot: EndingSnapshot, language: String): String {
    val fr = language == "fr"
    return achievementCategoryRows(snapshot).joinToString("") { category ->
        "<tr><td>${escapeHtml(categoryLabel(category.category, fr))}</td>" +
            "<td>${category.unlocked} / ${category.total}</td></tr>"
    }
}

internal fun capstoneTableRowsHtml(state: GameState, language: String, lockedLabel: String): String =
    capstonesHtmlTable(
        unlocked = state.achievements,
        language = language,
        lockedLabel = lockedLabel
    )

internal fun capstoneTableRowsHtml(snapshot: EndingSnapshot, language: String, lockedLabel: String): String =
    capstonesHtmlTable(
        unlocked = snapshot.achievements,
        language = language,
        lockedLabel = lockedLabel
    )

private fun capstonesHtmlTable(
    unlocked: Map<String, Long>,
    language: String,
    lockedLabel: String
): String =
    Achievements.ALL.filter { it.capstone }.joinToString("") { def ->
        val on = def.id in unlocked
        val title = if (def.hidden && !on) "???" else def.title(language)
        val status = if (on) {
            dateLabel(unlocked[def.id] ?: 0L, language == "fr")
        } else {
            lockedLabel
        }
        "<tr><td>${escapeHtml(title)}</td>" +
            "<td>${escapeHtml(status)}</td></tr>"
    }

internal fun achievementTableRowsHtml(state: GameState, language: String, lockedLabel: String): String =
    achievementHtmlTable(
        unlocked = state.achievements,
        progress = { def -> Achievements.progress(def, state).coerceAtLeast(0) },
        language = language,
        lockedLabel = lockedLabel
    )

internal fun achievementTableRowsHtml(snapshot: EndingSnapshot, language: String, lockedLabel: String): String =
    achievementHtmlTable(
        unlocked = snapshot.achievements,
        progress = { def -> (snapshot.achievementProgress[def.id] ?: 0).coerceAtLeast(0) },
        language = language,
        lockedLabel = lockedLabel
    )

private fun achievementHtmlTable(
    unlocked: Map<String, Long>,
    progress: (AchievementDef) -> Int,
    language: String,
    lockedLabel: String
): String {
    val fr = language == "fr"
    return Achievements.ALL.joinToString("") { def ->
        val on = def.id in unlocked
        val hidden = def.hidden && !on
        val title = if (hidden) "???" else def.title(language)
        val criterion = if (hidden) {
            if (fr) "Secret verrouillé" else "Locked secret"
        } else {
            val shown = if (on) def.target else progress(def)
            val base = criterionText(def, language)
            if (!on && def.target > 1) "$base (${shown.coerceAtMost(def.target)} / ${def.target})" else base
        }
        val status = if (on) {
            dateLabel(unlocked[def.id] ?: 0L, fr)
        } else {
            lockedLabel
        }
        "<tr${if (on) "" else " class=\"locked\""}>" +
            "<td>${escapeHtml(categoryLabel(def.category, fr))}</td>" +
            "<td>${escapeHtml(title)}</td>" +
            "<td>${escapeHtml(criterion)}</td>" +
            "<td>${escapeHtml(status)}</td></tr>"
    }
}

private fun achievementCategoryRows(state: GameState): List<EndingAchievementCategory> =
    AchievementCategory.entries.map { category ->
        val defs = Achievements.ALL.filter { it.category == category }
        EndingAchievementCategory(
            category = category,
            unlocked = defs.count { it.id in state.achievements },
            total = defs.size
        )
    }

private fun achievementCategoryRows(snapshot: EndingSnapshot): List<EndingAchievementCategory> =
    AchievementCategory.entries.map { category ->
        val defs = Achievements.ALL.filter { it.category == category }
        EndingAchievementCategory(
            category = category,
            unlocked = defs.count { it.id in snapshot.achievements },
            total = defs.size
        )
    }

internal fun endingReportHtml(context: Context, state: GameState): String =
    endingReportHtml(context, EndingSnapshotBuilder.build(state))

internal fun endingReportHtml(context: Context, snapshot: EndingSnapshot): String {
    val res = context.resources
    val locale = res.configuration.locales[0]
    val number = NumberFormat.getIntegerInstance(locale)
    val generatedPattern = if (locale.language == "fr") {
        "d MMMM yyyy 'à' HH:mm"
    } else {
        "MMMM d, yyyy 'at' h:mm a"
    }
    val generated = DateTimeFormatter.ofPattern(generatedPattern, locale)
        .format(LocalDateTime.now())

    fun n(value: Int): String = number.format(value)
    fun row(label: String, value: String): String =
        "<tr><td>${escapeHtml(label)}</td><td>${escapeHtml(value)}</td></tr>"

    val gearRows = snapshot.equipment.joinToString("") { item ->
        "<tr><td>${escapeHtml(slotLabelRes(res, item.slot))}</td>" +
            "<td>${escapeHtml(itemName(res, item))}</td>" +
            "<td>${escapeHtml(rarityLabelRes(res, item.rarity))}</td>" +
            "<td>${escapeHtml(statLineRes(res, item))}</td></tr>"
    }
    val guardianRows = snapshot.guardians.joinToString("") { guardian ->
        val name = creatureName(res, bossFor(guardian.floor).name)
        val rate = if (guardian.attempts > 0) {
            (guardian.wins * 100.0 / guardian.attempts).roundToInt()
        } else {
            0
        }
        "<tr${if (guardian.floor == Balance.Target.ENDGAME_FINAL_FLOOR) " class=\"final\"" else ""}>" +
            "<td>${guardian.floor}</td><td>${escapeHtml(name)}</td>" +
            "<td>${guardian.wins} / ${guardian.attempts}</td><td>$rate %</td></tr>"
    }
    val categoryRows = achievementCategoryRowsHtml(snapshot, locale.language)
    val lockedLabel = res.getString(R.string.ending_report_locked)
    val capstoneRows = capstoneTableRowsHtml(snapshot, locale.language, lockedLabel)
    val achievementRows = achievementTableRowsHtml(snapshot, locale.language, lockedLabel)
    val fr = locale.language == "fr"
    val language = if (fr) "fr" else "en"
    val oathRows = OathEngine.ALL.joinToString("") { def ->
        val count = snapshot.oathsCompletedById[def.id] ?: 0
        "<tr><td>${escapeHtml(oathFamilyLabel(def.family, fr))}</td>" +
            "<td>${escapeHtml(def.title(language))}</td>" +
            "<td>$count</td></tr>"
    }
    val oathSection = if (snapshot.oathsDetailTracked) {
        "<h3>${escapeHtml(res.getString(R.string.ending_by_family))}</h3>" +
            "<table><thead><tr><th>${escapeHtml(res.getString(R.string.ending_oaths))}</th>" +
            "<th>${escapeHtml(res.getString(R.string.ending_report_item))}</th>" +
            "<th>× N</th></tr></thead><tbody>$oathRows</tbody></table>"
    } else {
        "<p>${escapeHtml(res.getString(R.string.ending_oaths_empty_body))}</p>"
    }
    val firstTryPct = if (snapshot.firstTryTotal > 0) {
        (snapshot.firstTryWins * 100.0 / snapshot.firstTryTotal).roundToInt()
    } else {
        0
    }

    return """<!doctype html>
<html lang="${locale.language}">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>${escapeHtml(res.getString(R.string.ending_report_title, Balance.Target.ENDGAME_FINAL_FLOOR))}</title>
<style>
${pixelFontCss(context)}
:root{color-scheme:dark}
*{box-sizing:border-box}
body{margin:0;padding:32px 18px;background:radial-gradient(900px 500px at 50% -10%,#2a1b0d,transparent 60%),#08070c;color:#ecdfc6;font-family:'Pixelify Sans',Georgia,serif}
main{max-width:900px;margin:0 auto}
.eyebrow{margin:0;font-size:11px;letter-spacing:.24em;color:#d8a94b;text-transform:uppercase}
h1{margin:10px 0 4px;font-size:clamp(30px,6vw,54px);line-height:1;color:#ffe6a3;letter-spacing:.03em;text-transform:uppercase}
.sub{margin:0 0 24px;font-size:12px;letter-spacing:.16em;color:#a89a86;text-transform:uppercase}
h2{margin:30px 0 10px;font-size:12px;letter-spacing:.2em;color:#d8a94b;text-transform:uppercase}
table{width:100%;border-collapse:collapse;font-size:14px}
th,td{padding:8px 9px;border-bottom:1px solid rgba(216,169,75,.16);text-align:left;vertical-align:top}
th{font-size:10px;letter-spacing:.14em;color:#7c7162;text-transform:uppercase}
td:first-child{color:#a89a86;white-space:nowrap}
tr.final td{color:#ffd09a}
tr.locked td{color:#7c7162}
h3{margin:18px 0 8px;font-size:11px;letter-spacing:.14em;color:#a89a86;text-transform:uppercase}
.grid{display:grid;grid-template-columns:repeat(3,minmax(0,1fr));gap:8px}
.card{padding:12px;border:1px solid rgba(216,169,75,.18);background:rgba(255,255,255,.025)}
.card span{display:block;font-size:10px;letter-spacing:.12em;color:#7c7162;text-transform:uppercase}
.card b{display:block;margin-top:4px;font-size:18px;color:#ffe6a3}
.dot{display:inline-block;width:7px;height:7px;margin-right:5px;transform:rotate(45deg);background:#9aa0a6}
footer{margin-top:34px;padding-top:14px;border-top:1px solid rgba(216,169,75,.16);font-size:11px;line-height:1.6;color:#7c7162}
@media(max-width:620px){.grid{grid-template-columns:1fr 1fr}}
</style>
</head>
<body>
<main>
<p class="eyebrow">${escapeHtml(res.getString(R.string.ending_report_eyebrow, Balance.Target.ENDGAME_FINAL_FLOOR))}</p>
<h1>${escapeHtml(res.getString(R.string.ending_title))}</h1>
<p class="sub">${escapeHtml(res.getString(R.string.ending_subtitle))} · ${escapeHtml(res.getString(R.string.ending_report_generated, generated))}</p>

<h2>${escapeHtml(res.getString(R.string.ending_report_hero))}</h2>
<div class="grid">
<div class="card"><span>${escapeHtml(res.getString(R.string.ending_report_level))}</span><b>${n(snapshot.level)}</b></div>
<div class="card"><span>${escapeHtml(res.getString(R.string.ending_report_title_label))}</span><b>${escapeHtml(rankTitle(res, snapshot.floor))}</b></div>
<div class="card"><span>${escapeHtml(res.getString(R.string.ending_stat_hp))}</span><b>${n(snapshot.maxHp)}</b></div>
<div class="card"><span>${escapeHtml(res.getString(R.string.ending_stat_atk))}</span><b>${n(snapshot.atk)}</b></div>
<div class="card"><span>${escapeHtml(res.getString(R.string.ending_stat_vit))}</span><b>${decimalRes(res, snapshot.speed)}</b></div>
<div class="card"><span>${escapeHtml(res.getString(R.string.ending_stat_crit))}</span><b>${snapshot.crit} %</b></div>
</div>

<h2>${escapeHtml(res.getString(R.string.ending_traversal))}</h2>
<table>
${row(res.getString(R.string.ending_floors_cleared), "${snapshot.floor} / ${Balance.Target.ENDGAME_FINAL_FLOOR}")}
${row(res.getString(R.string.ending_biomes), "${snapshot.biomes} / ${BIOMES.size}")}
${row(res.getString(R.string.ending_enemies), n(snapshot.kills))}
${row(res.getString(R.string.ending_guardians), n(snapshot.guardiansDefeated))}
${row(res.getString(R.string.ending_streak), res.getString(R.string.ending_days_short, snapshot.streak))}
${row(res.getString(R.string.ending_steps), n(snapshot.steps))}
${row(res.getString(R.string.ending_kpi_days), snapshot.days.toString())}
</table>

<h2>${escapeHtml(res.getString(R.string.ending_telemetry))}</h2>
<table>
${row(res.getString(R.string.ending_normal_fights), res.getString(R.string.ending_wins_fights, snapshot.normalWins, snapshot.normalFights))}
${row(res.getString(R.string.ending_guardian_fights), res.getString(R.string.ending_wins_fights, snapshot.bossWins, snapshot.bossFights))}
${row(res.getString(R.string.ending_final_boss, Balance.Target.ENDGAME_FINAL_FLOOR), res.getString(R.string.ending_final_boss_value, snapshot.finalBossAttempts, snapshot.finalBossWins))}
${row(res.getString(R.string.ending_avg_duration), res.getString(R.string.ending_avg_value, decimalRes(res, snapshot.averageCombatSeconds), n(snapshot.combatCount)))}
${row(res.getString(R.string.ending_first_try), "$firstTryPct % (${snapshot.firstTryWins} / ${snapshot.firstTryTotal})")}
${row(res.getString(R.string.ending_combat_time), formatDurationHm(snapshot.combatMs))}
${row(res.getString(R.string.ending_elites), n(snapshot.elitesKilled))}
${row(res.getString(R.string.ending_chests), n(snapshot.chestsOpened))}
${row(res.getString(R.string.ending_hunts), n(snapshot.huntsCompleted))}
${row(res.getString(R.string.ending_specials), n(snapshot.specialsResolved))}
${row(res.getString(R.string.ending_retreats), n(snapshot.retreats))}
${row(res.getString(R.string.ending_gold_earned), n(snapshot.goldEarned))}
</table>

<h2>${escapeHtml(res.getString(R.string.ending_oaths))}</h2>
<div class="grid">
<div class="card"><span>${escapeHtml(res.getString(R.string.ending_oaths_kept))}</span><b>${n(snapshot.oathsCompleted)}</b></div>
<div class="card"><span>${escapeHtml(res.getString(R.string.ending_perfect_days))}</span><b>${n(snapshot.perfectDays)}</b></div>
<div class="card"><span>${escapeHtml(res.getString(R.string.ending_active_streak))}</span><b>${snapshot.streak}</b></div>
</div>
$oathSection

<h2>${escapeHtml(res.getString(R.string.ending_loot))}</h2>
<div class="grid">
<div class="card"><span>${escapeHtml(res.getString(R.string.ending_gold_kept))}</span><b>${n(snapshot.gold)}</b></div>
<div class="card"><span>${escapeHtml(res.getString(R.string.ending_shards))}</span><b>${snapshot.shards} / $MAX_SHARDS</b></div>
<div class="card"><span>${escapeHtml(res.getString(R.string.ending_rations))}</span><b>${snapshot.rations} / $MAX_RATIONS</b></div>
</div>
<h3>${escapeHtml(res.getString(R.string.ending_equipment))}</h3>
<table>
<thead><tr><th>${escapeHtml(res.getString(R.string.ending_report_slot))}</th><th>${escapeHtml(res.getString(R.string.ending_report_item))}</th><th>${escapeHtml(res.getString(R.string.ending_report_rarity))}</th><th>${escapeHtml(res.getString(R.string.ending_report_stats))}</th></tr></thead>
<tbody>$gearRows</tbody>
</table>

<h2>${escapeHtml(res.getString(R.string.ending_guardians_title, Balance.Target.ENDGAME_FINAL_FLOOR - 19, Balance.Target.ENDGAME_FINAL_FLOOR))}</h2>
<table>
<thead><tr><th>${escapeHtml(res.getString(R.string.ending_report_floor))}</th><th>${escapeHtml(res.getString(R.string.ending_report_guardian))}</th><th>${escapeHtml(res.getString(R.string.ending_report_wins))}</th><th>${escapeHtml(res.getString(R.string.ending_report_rate))}</th></tr></thead>
<tbody>$guardianRows</tbody>
</table>

<h2>${escapeHtml(res.getString(R.string.ending_collections))}</h2>
<div class="grid">
<div class="card"><span>${escapeHtml(res.getString(R.string.ending_creatures))}</span><b>${snapshot.creaturesFound} / ${snapshot.creaturesTotal}</b></div>
<div class="card"><span>${escapeHtml(res.getString(R.string.ending_guardians_codex))}</span><b>${snapshot.codexGuardiansFound} / ${snapshot.codexGuardiansTotal}</b></div>
<div class="card"><span>${escapeHtml(res.getString(R.string.ending_sets))}</span><b>${snapshot.setsCompleted} / ${snapshot.setsTotal}</b></div>
</div>

<h2>${escapeHtml(res.getString(R.string.ending_achievements))}</h2>
<div class="grid">
<div class="card"><span>${escapeHtml(res.getString(R.string.ending_achievements))}</span><b>${snapshot.achievements.keys.count { it in Achievements.byId }} / ${Achievements.ALL.size}</b></div>
<div class="card"><span>${escapeHtml(res.getString(R.string.ending_report_completion))}</span><b>${(snapshot.achievements.keys.count { it in Achievements.byId } * 100.0 / Achievements.ALL.size).roundToInt()} %</b></div>
<div class="card"><span>${escapeHtml(res.getString(R.string.ending_achievements_capstones))}</span><b>${Achievements.ALL.count { it.capstone && it.id in snapshot.achievements }} / ${Achievements.ALL.count { it.capstone }}</b></div>
</div>
<h3>${escapeHtml(res.getString(R.string.ending_report_categories))}</h3>
<table><tbody>$categoryRows</tbody></table>
<h3>${escapeHtml(res.getString(R.string.ending_achievements_capstones))}</h3>
<table><thead><tr><th>${escapeHtml(res.getString(R.string.ending_report_achievement))}</th><th>${escapeHtml(res.getString(R.string.ending_report_status))}</th></tr></thead><tbody>$capstoneRows</tbody></table>
<h3>${escapeHtml(res.getString(R.string.ending_achievements_all))}</h3>
<table><thead><tr><th>${escapeHtml(res.getString(R.string.ending_report_category))}</th><th>${escapeHtml(res.getString(R.string.ending_report_achievement))}</th><th>${escapeHtml(res.getString(R.string.ending_report_criterion))}</th><th>${escapeHtml(res.getString(R.string.ending_report_status))}</th></tr></thead><tbody>$achievementRows</tbody></table>

<footer>${escapeHtml(res.getString(R.string.ending_report_footer, BuildConfig.VERSION_NAME, snapshot.saveVersion))}</footer>
</main>
</body>
</html>"""
}
