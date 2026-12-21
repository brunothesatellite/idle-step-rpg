package com.brunothesatellite.idlesteprpg.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.brunothesatellite.idlesteprpg.R
import com.brunothesatellite.idlesteprpg.engine.AchievementCategory
import com.brunothesatellite.idlesteprpg.engine.AchievementDef
import com.brunothesatellite.idlesteprpg.engine.AchievementMetric
import com.brunothesatellite.idlesteprpg.engine.Achievements
import com.brunothesatellite.idlesteprpg.engine.EndingSnapshot
import com.brunothesatellite.idlesteprpg.engine.GameState
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

private const val ALL = "all"
private const val RECENT = "recent"
private const val TODO = "todo"

/** Vue des exploits : état live ou instantané figé de fin. */
internal data class AchievementView(
    val unlocked: Map<String, Long>,
    val progress: Map<String, Int>
)

internal fun liveAchievementView(state: GameState): AchievementView = AchievementView(
    unlocked = state.achievements.filterKeys { it in Achievements.byId },
    progress = Achievements.ALL.associate { def ->
        def.id to Achievements.progress(def, state).coerceAtLeast(0)
    }
)

internal fun frozenAchievementView(snapshot: EndingSnapshot): AchievementView = AchievementView(
    unlocked = snapshot.achievements,
    progress = snapshot.achievementProgress
)

@Composable
fun AchievementsCard(state: GameState, onOpen: () -> Unit) {
    val language = AppLocale.current.language
    val view = remember(state) { liveAchievementView(state) }
    val unlocked = unlockedCount(view)
    val recent = recentAchievements(view)
    val fr = language == "fr"
    val fraction = unlocked.toFloat() / Achievements.ALL.size

    PixelCard(
        Modifier.fillMaxWidth().clickable(onClick = onOpen),
        background = Panel.copy(alpha = 0.72f)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            SectionLabel(stringResource(R.string.dashboard_achievements))
            Spacer(Modifier.weight(1f))
            Text(
                "${formatInt(unlocked)} / ${formatInt(Achievements.ALL.size)}",
                fontFamily = Press,
                fontSize = 6.sp,
                color = if (unlocked == Achievements.ALL.size) Green else Muted
            )
            Text("  ›", fontSize = 9.sp, color = Gold)
        }
        Spacer(Modifier.height(4.dp))
        AchievementBar(fraction)
        Spacer(Modifier.height(4.dp))
        if (recent.isEmpty()) {
            Text(
                if (fr) "Aucun exploit récent." else "No recent achievement.",
                fontSize = 6.3.sp,
                color = Muted2
            )
        } else {
            recent.forEach { (def, date) ->
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 1.8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        def.title(language),
                        fontSize = 6.4.sp,
                        color = Parchment,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        dateLabel(date, fr),
                        fontSize = 6.sp,
                        color = Green,
                        modifier = Modifier.padding(start = 6.dp)
                    )
                }
            }
        }
        Spacer(Modifier.height(3.dp))
        Text(
            if (fr) "Tout voir" else "See all",
            fontSize = 6.sp,
            color = GoldLight
        )
    }
}

@Composable
fun AchievementsOverlay(
    state: GameState,
    onClose: () -> Unit,
    frozen: EndingSnapshot? = null
) {
    BackHandler(onBack = onClose)
    // Le jeu est déjà figé par GAME_SCREENS ; cet instantané évite aussi que
    // la popup recalcule 120 lignes à chaque recomposition du parent.
    val source = remember { state }
    val view = remember(frozen, source) {
        if (frozen != null) frozenAchievementView(frozen) else liveAchievementView(source)
    }
    val language = AppLocale.current.language
    val fr = language == "fr"
    var mode by rememberSaveable { mutableStateOf(ALL) }
    var category by rememberSaveable { mutableStateOf<String?>(null) }
    val unlocked = unlockedCount(view)
    val now = remember { System.currentTimeMillis() }

    val defs = remember(view, mode, category) {
        val base = when (mode) {
            RECENT -> recentAchievements(view).map { it.first }
            TODO -> Achievements.ALL.filter { it.id !in view.unlocked }
            else -> Achievements.ALL
        }
        base.filter { category == null || it.category.name == category }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF0B0810), Color(0xFF171121), Color(0xFF0B0810))
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .clickable { }
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.dashboard_achievements).uppercase(),
                    fontFamily = Press,
                    fontSize = 10.sp,
                    color = GoldLight
                )
                Text(
                    if (fr) "Hauts faits de la Marche" else "Deeds of the March",
                    fontSize = 7.sp,
                    color = Muted
                )
            }
            CloseButton(onClose)
        }
        DividerLine()
        PixelCard(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "${formatInt(unlocked)} / ${formatInt(Achievements.ALL.size)}",
                    fontFamily = Press,
                    fontSize = 9.sp,
                    color = GoldLight
                )
                Spacer(Modifier.weight(1f))
                Text(
                    "${(unlocked * 100 / Achievements.ALL.size)} %",
                    fontSize = 7.sp,
                    color = if (unlocked == Achievements.ALL.size) Green else Muted
                )
            }
            Spacer(Modifier.height(5.dp))
            AchievementBar(unlocked.toFloat() / Achievements.ALL.size)
        }
        LazyRow(
            Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            item {
                AchievementChip(if (fr) "Récents" else "Recent", mode == RECENT) { mode = RECENT }
            }
            item {
                AchievementChip(if (fr) "Tous" else "All", mode == ALL) { mode = ALL }
            }
            item {
                AchievementChip(if (fr) "À faire" else "To do", mode == TODO) { mode = TODO }
            }
        }
        LazyRow(
            Modifier.fillMaxWidth().padding(top = 5.dp),
            contentPadding = PaddingValues(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            item {
                AchievementChip(if (fr) "Toutes" else "All", category == null) { category = null }
            }
            items(AchievementCategory.entries) { cat ->
                AchievementChip(categoryLabel(cat, fr), category == cat.name) {
                    category = if (category == cat.name) null else cat.name
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        if (defs.isEmpty()) {
            Text(
                if (fr) "Aucun exploit dans ce filtre." else "No achievement in this filter.",
                fontSize = 7.sp,
                color = Muted,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 20.dp)
            )
        } else {
            LazyColumn(
                Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(defs, key = { it.id }) { def ->
                    AchievementRow(def, view, language, now)
                }
            }
        }
    }
}

@Composable
private fun AchievementRow(
    def: AchievementDef,
    view: AchievementView,
    language: String,
    now: Long
) {
    val fr = language == "fr"
    val unlocked = def.id in view.unlocked
    val date = view.unlocked[def.id] ?: 0L
    val hidden = def.hidden && !unlocked
    val progress = (view.progress[def.id] ?: 0).coerceAtLeast(0)
    val title = if (hidden) "???" else def.title(language)
    val criterion = if (hidden) {
        if (fr) "Secret verrouillé" else "Locked secret"
    } else {
        criterionText(def, language)
    }
    val color = categoryColor(def.category)

    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(4.dp))
            .background(Panel.copy(alpha = 0.62f))
            .border(
                1.dp,
                if (unlocked) Green.copy(alpha = 0.35f) else Panel3,
                RoundedCornerShape(4.dp)
            )
            .padding(8.dp)
            .semantics {
                contentDescription = "$title. $criterion"
            }
    ) {
        CategoryBadge(def, unlocked)
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    title,
                    fontFamily = Press,
                    fontSize = 6.6.sp,
                    color = if (unlocked) Parchment else if (def.hidden) Muted else GoldLight,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (def.capstone) {
                    Text(" ★", fontSize = 7.sp, color = GoldLight)
                }
                if (unlocked) {
                    Text(" ✓", fontSize = 8.sp, color = Green)
                }
            }
            Spacer(Modifier.height(2.dp))
            Text(
                "${
                    categoryLabel(def.category, fr)
                } · $criterion",
                fontSize = 6.sp,
                color = Muted,
                lineHeight = 8.sp
            )
            if (!unlocked && def.target > 1) {
                Spacer(Modifier.height(4.dp))
                AchievementBar(progress.toFloat() / def.target)
                Spacer(Modifier.height(2.dp))
                Text(
                    "${formatInt(progress.coerceAtMost(def.target))} / ${formatInt(def.target)}",
                    fontSize = 6.sp,
                    color = color
                )
            } else if (unlocked) {
                Spacer(Modifier.height(2.dp))
                Text(
                    dateLabel(date, fr),
                    fontSize = 6.sp,
                    color = Green
                )
            }
        }
    }
}

@Composable
private fun CategoryBadge(def: AchievementDef, unlocked: Boolean) {
    val color = if (def.capstone) GoldLight else categoryColor(def.category)
    Box(
        Modifier
            .size(28.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(color.copy(alpha = if (unlocked) 0.22f else 0.10f))
            .border(1.dp, color.copy(alpha = if (unlocked) 0.8f else 0.35f), RoundedCornerShape(4.dp)),
        contentAlignment = Alignment.Center
    ) {
        AssetIcon(categoryIconPath(def.category, def.capstone), 17.dp)
    }
}

internal fun categoryIconPath(category: AchievementCategory, capstone: Boolean): String =
    if (capstone) "ach/capstone.png" else when (category) {
        AchievementCategory.FLOOR -> "ach/floor.png"
        AchievementCategory.COMBAT -> "ach/combat.png"
        AchievementCategory.LOOT -> "ach/loot.png"
        AchievementCategory.EXPLORE -> "ach/explore.png"
        AchievementCategory.OATH -> "ach/oath.png"
        AchievementCategory.SECRET -> "ach/secret.png"
    }

@Composable
private fun AchievementChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(if (selected) Gold.copy(alpha = 0.18f) else Panel2)
            .border(1.dp, if (selected) Gold else Panel3, RoundedCornerShape(4.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .semantics { contentDescription = label }
    ) {
        Text(
            label,
            fontSize = 6.sp,
            color = if (selected) GoldLight else Muted,
            maxLines = 1
        )
    }
}

@Composable
private fun AchievementBar(fraction: Float) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(5.dp)
            .clip(RoundedCornerShape(2.dp))
            .background(Panel3)
    ) {
        val safe = fraction.coerceIn(0f, 1f)
        if (safe > 0f) {
            Box(
                Modifier
                    .fillMaxWidth(safe)
                    .fillMaxHeight()
                    .background(Gold)
            )
        }
    }
}

private fun unlockedCount(view: AchievementView): Int =
    view.unlocked.keys.count { it in Achievements.byId }

private fun recentAchievements(view: AchievementView): List<Pair<AchievementDef, Long>> =
    view.unlocked.entries
        .asSequence()
        .filter { it.value > 0L && it.key in Achievements.byId }
        .sortedByDescending { it.value }
        .take(3)
        .mapNotNull { (id, date) -> Achievements.byId[id]?.let { it to date } }
        .toList()

internal fun dateLabel(epoch: Long, fr: Boolean): String {
    if (epoch <= 0L) return if (fr) "Acquis avant le suivi" else "Earned before tracking"
    val date = Instant.ofEpochMilli(epoch).atZone(ZoneId.systemDefault()).toLocalDate()
    val days = ChronoUnit.DAYS.between(date, LocalDate.now())
    return when {
        days <= 0L -> if (fr) "Aujourd'hui" else "Today"
        days == 1L -> if (fr) "Hier" else "Yesterday"
        else -> if (fr) "Il y a $days j" else "$days days ago"
    }
}

internal fun categoryLabel(category: AchievementCategory, fr: Boolean): String = when (category) {
    AchievementCategory.FLOOR -> if (fr) "Marche" else "Walk"
    AchievementCategory.COMBAT -> if (fr) "Combat" else "Combat"
    AchievementCategory.LOOT -> if (fr) "Butin" else "Loot"
    AchievementCategory.EXPLORE -> if (fr) "Exploration" else "Explore"
    AchievementCategory.OATH -> if (fr) "Serments" else "Oaths"
    AchievementCategory.SECRET -> if (fr) "Défis" else "Challenges"
}

internal fun categoryColor(category: AchievementCategory): Color = when (category) {
    AchievementCategory.FLOOR -> Gold
    AchievementCategory.COMBAT -> Blood
    AchievementCategory.LOOT -> GoldLight
    AchievementCategory.EXPLORE -> Green
    AchievementCategory.OATH -> Ember
    AchievementCategory.SECRET -> Muted
}

internal fun categoryGlyph(category: AchievementCategory, capstone: Boolean): String =
    if (capstone) "★" else when (category) {
        AchievementCategory.FLOOR -> "⌁"
        AchievementCategory.COMBAT -> "⚔"
        AchievementCategory.LOOT -> "◆"
        AchievementCategory.EXPLORE -> "✦"
        AchievementCategory.OATH -> "✧"
        AchievementCategory.SECRET -> "?"
    }

internal fun criterionText(def: AchievementDef, language: String): String {
    val fr = language == "fr"
    val n = formatInt(def.target)
    return when (def.metric) {
        AchievementMetric.FLOOR ->
            if (fr) "Atteindre le palier $n" else "Reach floor $n"
        AchievementMetric.BIOMES ->
            if (fr) "Découvrir $n biomes" else "Discover $n biomes"
        AchievementMetric.TOTAL_STEPS ->
            if (fr) "Marcher $n pas" else "Walk $n steps"
        AchievementMetric.BOSSES ->
            if (fr) "Vaincre $n gardiens" else "Defeat $n guardians"
        AchievementMetric.KILLS ->
            if (fr) "Vaincre $n créatures" else "Defeat $n creatures"
        AchievementMetric.ELITES ->
            if (fr) "Vaincre $n élites" else "Defeat $n elites"
        AchievementMetric.FLOORS_SINCE_RETREAT ->
            if (fr) "Gagner $n paliers sans repli" else "Gain $n floors without retreat"
        AchievementMetric.BOSS_LOW_HP ->
            if (def.target <= 1) {
                if (fr) "Vaincre un gardien avec moins de 5 % de PV"
                else "Defeat a guardian with under 5% HP"
            } else {
                if (fr) "Vaincre $n gardiens avec moins de 5 % de PV"
                else "Defeat $n guardians with under 5% HP"
            }
        AchievementMetric.BOSS_NO_POTION ->
            if (fr) "Vaincre un gardien sans potion" else "Defeat a guardian without potions"
        AchievementMetric.BOSS_NO_RATION ->
            if (fr) "Vaincre un gardien sans ration" else "Defeat a guardian without rations"
        AchievementMetric.BOSS_NO_CONSUMABLE ->
            if (fr) "Vaincre $n gardiens sans soin" else "Defeat $n guardians without healing"
        AchievementMetric.BOSS_UNDERLEVEL ->
            if (fr) "Vaincre un gardien avec 5 niveaux de moins"
            else "Defeat a guardian 5 levels below"
        AchievementMetric.BOSS_UNDER_10S ->
            if (fr) "Vaincre un gardien en moins de 10 s"
            else "Defeat a guardian in under 10 s"
        AchievementMetric.BOSS_NO_WEAPON ->
            if (fr) "Vaincre un gardien sans arme" else "Defeat a guardian unarmed"
        AchievementMetric.ONE_HP_WIN ->
            if (fr) "Gagner un combat à 1 PV" else "Win a fight with 1 HP"
        AchievementMetric.TENACITY_MAX ->
            if (fr) "Atteindre 5 stacks de ténacité" else "Reach 5 tenacity stacks"
        AchievementMetric.TOTAL_SMITES ->
            if (fr) "Lancer $n Châtiments" else "Cast $n Smites"
        AchievementMetric.RARITY_RANK ->
            if (fr) "Obtenir un objet ${rarityWord(def.target, true)}"
            else "Obtain a ${rarityWord(def.target, false)} item"
        AchievementMetric.LEGENDARY_DROPS ->
            if (fr) "Obtenir $n objets légendaires" else "Obtain $n legendary items"
        AchievementMetric.SETS_COMPLETE ->
            if (fr) "Compléter $n ${if (def.target <= 1) "set" else "sets"}"
            else "Complete $n ${if (def.target <= 1) "set" else "sets"}"
        AchievementMetric.SHIELDS_FOUND ->
            if (fr) "Trouver $n boucliers" else "Find $n shields"
        AchievementMetric.MAX_FUSION_LEVEL ->
            if (fr) "Atteindre Fusion ${roman(def.target)}" else "Reach Fusion ${roman(def.target)}"
        AchievementMetric.ITEM_MAX_LEVEL ->
            if (fr) "Améliorer une pièce à son niveau maximum"
            else "Upgrade an item to its max level"
        AchievementMetric.UPGRADES_TOTAL ->
            if (fr) "Améliorer $n pièces" else "Upgrade $n items"
        AchievementMetric.GOLD_EARNED ->
            if (fr) "Gagner $n or" else "Earn $n gold"
        AchievementMetric.LEGENDARY_EQUIPPED ->
            if (fr) "Équiper 6 pièces légendaires" else "Equip 6 legendary items"
        AchievementMetric.CAMP_LEVELS ->
            if (fr) "Atteindre $n niveaux de camp" else "Reach $n camp levels"
        AchievementMetric.SETS_STARTED ->
            if (fr) "Commencer $n sets" else "Start $n sets"
        AchievementMetric.CHESTS_OPENED ->
            if (fr) "Ouvrir $n coffres" else "Open $n chests"
        AchievementMetric.SPECIALS_RESOLVED ->
            if (fr) "Résoudre $n rencontres" else "Resolve $n encounters"
        AchievementMetric.HUNTS_COMPLETED ->
            if (fr) "Réussir $n Chasses" else "Complete $n Hunts"
        AchievementMetric.ANNEX_CLEARED ->
            if (fr) "Terminer $n annexes" else "Clear $n annexes"
        AchievementMetric.CREATURES_FOUND ->
            if (fr) "Découvrir $n créatures" else "Discover $n creatures"
        AchievementMetric.GUARDIANS_FOUND ->
            if (fr) "Découvrir $n gardiens" else "Discover $n guardians"
        AchievementMetric.STREAK ->
            if (fr) "Atteindre une série de $n jours" else "Reach a $n-day streak"
        AchievementMetric.OATHS_COMPLETED ->
            if (fr) "Accomplir $n serments" else "Complete $n oaths"
        AchievementMetric.PERFECT_DAYS ->
            if (fr) "Réaliser $n journées parfaites" else "Achieve $n perfect days"
        AchievementMetric.MAX_DAILY_STEPS ->
            if (fr) "Marcher $n pas en un jour" else "Walk $n steps in a day"
        AchievementMetric.BEST_WEEKLY_STEPS ->
            if (fr) "Marcher $n pas en une semaine" else "Walk $n steps in a week"
        AchievementMetric.ENDING_SEEN ->
            if (fr) "Terminer l'histoire" else "Finish the story"
        AchievementMetric.FLOORS_NO_POTION ->
            if (fr) "Gagner $n paliers sans potion" else "Gain $n floors without potions"
        AchievementMetric.FLOORS_NO_RATION ->
            if (fr) "Gagner $n paliers sans ration" else "Gain $n floors without rations"
        AchievementMetric.RETREATS ->
            if (fr) "Subir $n replis" else "Suffer $n retreats"
        AchievementMetric.SPECIAL_TYPES ->
            if (fr) "Rencontrer les 5 types de rencontres" else "Meet all 5 encounter types"
        AchievementMetric.OTHER_ACHIEVEMENTS ->
            if (fr) "Débloquer $n autres exploits" else "Unlock $n other achievements"
    }
}

private fun rarityWord(rank: Int, fr: Boolean): String = when (rank) {
    2 -> if (fr) "inhabituel" else "uncommon"
    3 -> "rare"
    4 -> if (fr) "épique" else "epic"
    5 -> if (fr) "légendaire" else "legendary"
    else -> if (fr) "commun" else "common"
}

private fun roman(value: Int): String = when (value) {
    1 -> "I"
    2 -> "II"
    3 -> "III"
    4 -> "IV"
    5 -> "V"
    else -> value.toString()
}
