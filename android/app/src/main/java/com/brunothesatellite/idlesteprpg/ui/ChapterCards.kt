package com.brunothesatellite.idlesteprpg.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.brunothesatellite.idlesteprpg.ChapterCardKind
import com.brunothesatellite.idlesteprpg.ChapterCardUi
import com.brunothesatellite.idlesteprpg.R
import com.brunothesatellite.idlesteprpg.audio.SoundFx
import com.brunothesatellite.idlesteprpg.engine.THRONE_POOL
import com.brunothesatellite.idlesteprpg.engine.allBossTemplates
import com.brunothesatellite.idlesteprpg.engine.biomeRuleFor
import com.brunothesatellite.idlesteprpg.engine.bossAbilityFor
import kotlinx.coroutines.launch

/**
 * Carte narrative de chapitre : acte, première rencontre d'un gardien,
 * cap du palier 100 ou ouverture du chapitre II.
 *
 * La carte est modale, mais la marche continue derrière : elle ne suspend
 * pas la boucle de jeu. Elle n'est affichée qu'une fois par sauvegarde.
 */
@Composable
fun ChapterCardOverlay(
    card: ChapterCardUi,
    reducedMotion: Boolean,
    onDone: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val fade = remember { Animatable(0f) }
    var finishing by remember { mutableStateOf(false) }
    val accent = chapterAccent(card)

    fun finish() {
        if (finishing) return
        finishing = true
        SoundFx.play(context, "ui_tap", 0.5f)
        scope.launch {
            fade.animateTo(0f, tween(if (reducedMotion) 80 else 160))
            onDone()
        }
    }

    LaunchedEffect(card.id) {
        SoundFx.play(context, if (card.kind == ChapterCardKind.BOSS) "boss" else "level", 0.55f)
        fade.animateTo(1f, tween(if (reducedMotion) 120 else 340))
    }

    val drift = if (reducedMotion) {
        0f
    } else {
        val transition = rememberInfiniteTransition(label = "chapterCardDrift")
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(9_000, easing = LinearEasing), RepeatMode.Restart),
            label = "chapterCardDriftValue"
        )
        value
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Ink)
            .alpha(fade.value)
            .clickable { }
    ) {
        Canvas(Modifier.fillMaxSize()) {
            drawRect(
                Brush.verticalGradient(
                    listOf(accent.copy(alpha = 0.12f), Ink, Color(0xF20B0810))
                )
            )
            val count = if (reducedMotion) 10 else 26
            for (i in 0 until count) {
                val x = ((i * 37) % 100) / 100f * size.width
                val base = ((i * 53) % 100) / 100f
                val y = ((base - drift * (0.7f + (i % 5) * 0.08f)) % 1f + 1f) % 1f * size.height
                drawCircle(
                    color = accent.copy(alpha = 0.16f + (i % 3) * 0.05f),
                    radius = 1.1f + (i % 3) * 0.55f,
                    center = Offset(x, y)
                )
            }
        }
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 22.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            PixelCard(
                Modifier
                    .widthIn(max = 420.dp)
                    .fillMaxWidth(),
                borderColor = accent.copy(alpha = 0.62f),
                background = Color(0xF2161020)
            ) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    when (card.kind) {
                        ChapterCardKind.ACT -> ActCardContent(card, accent)
                        ChapterCardKind.BOSS -> BossCardContent(card, accent)
                        ChapterCardKind.CAP -> CapCardContent(accent)
                        ChapterCardKind.CHAPTER_TWO -> ChapterTwoCardContent(accent)
                    }
                    Spacer(Modifier.height(14.dp))
                    GoldButton(
                        stringResource(R.string.chapter_continue),
                        Modifier.fillMaxWidth()
                    ) { finish() }
                }
            }
        }
    }
}

@Composable
private fun ActCardContent(card: ChapterCardUi, accent: Color) {
    val from = 71 + (card.act - 1) * 10
    val to = from + 9
    val title = when (card.act) {
        1 -> R.string.chapter_act1_title
        2 -> R.string.chapter_act2_title
        else -> R.string.chapter_act3_title
    }
    val lore = when (card.act) {
        1 -> R.string.chapter_act1_lore
        2 -> R.string.chapter_act2_lore
        else -> R.string.chapter_act3_lore
    }
    val rule = biomeRuleFor(from)

    Text(
        stringResource(R.string.chapter_kicker_act, card.act, from, to),
        fontFamily = Press,
        fontSize = 7.sp,
        color = accent,
        letterSpacing = 1.2.sp
    )
    Spacer(Modifier.height(8.dp))
    Text(
        stringResource(title),
        fontFamily = Press,
        fontSize = 17.sp,
        color = GoldLight,
        textAlign = TextAlign.Center,
        lineHeight = 20.sp
    )
    Spacer(Modifier.height(6.dp))
    Text(
        stringResource(lore),
        fontSize = 8.5.sp,
        fontStyle = FontStyle.Italic,
        color = Parchment,
        textAlign = TextAlign.Center,
        lineHeight = 12.sp
    )
    Spacer(Modifier.height(10.dp))
    Box(
        Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(accent.copy(alpha = 0.28f))
    )
    Spacer(Modifier.height(10.dp))
    SectionLabel(stringResource(R.string.biome_splash_rule), color = accent)
    Spacer(Modifier.height(3.dp))
    Text(
        biomeRuleLabelRes(rule.id),
        fontSize = 8.sp,
        fontWeight = FontWeight.Bold,
        color = GoldLight,
        textAlign = TextAlign.Center
    )
    Spacer(Modifier.height(3.dp))
    Text(
        biomeRuleDescRes(rule.id),
        fontSize = 7.sp,
        color = Muted,
        textAlign = TextAlign.Center,
        lineHeight = 10.sp
    )
}

@Composable
private fun BossCardContent(card: ChapterCardUi, accent: Color) {
    val floor = card.bossFloor
    val ability = bossAbilityFor(card.bossName, floor)
    val epithet = when (card.bossName) {
        "Mère des Abysses" -> R.string.chapter_boss_epithet_mother
        "Héraut du Trône" -> R.string.chapter_boss_epithet_herald
        "Vice-roi déchu" -> R.string.chapter_boss_epithet_viceroy
        else -> R.string.chapter_boss_epithet_asmodeus
    }

    Text(
        stringResource(R.string.chapter_boss_kicker, floor),
        fontFamily = Press,
        fontSize = 7.sp,
        color = accent,
        letterSpacing = 1.2.sp
    )
    Spacer(Modifier.height(8.dp))
    Box(
        Modifier
            .size(124.dp)
            .background(
                Brush.radialGradient(
                    listOf(accent.copy(alpha = 0.24f), Color.Transparent)
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        AssetImage(card.bossIcon, Modifier.size(96.dp))
    }
    Spacer(Modifier.height(4.dp))
    Text(
        localizedCreature(card.bossName),
        fontFamily = Press,
        fontSize = 17.sp,
        color = GoldLight,
        textAlign = TextAlign.Center,
        lineHeight = 20.sp
    )
    Spacer(Modifier.height(3.dp))
    Text(
        stringResource(epithet),
        fontSize = 8.sp,
        fontStyle = FontStyle.Italic,
        color = accent,
        textAlign = TextAlign.Center
    )
    Spacer(Modifier.height(12.dp))
    Box(
        Modifier
            .fillMaxWidth()
            .background(accent.copy(alpha = 0.08f), androidx.compose.foundation.shape.RoundedCornerShape(6.dp))
            .padding(horizontal = 10.dp, vertical = 10.dp)
    ) {
        Text(
            abilityLabelRes(ability.id),
            fontFamily = Press,
            fontSize = 8.sp,
            color = accent,
            letterSpacing = 1.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun CapCardContent(accent: Color) {
    val monsters = THRONE_POOL.easy.size + THRONE_POOL.mid.size + THRONE_POOL.hard.size
    val guardians = allBossTemplates().size

    Text(
        stringResource(R.string.chapter_cap_kicker),
        fontFamily = Press,
        fontSize = 7.sp,
        color = accent,
        letterSpacing = 1.2.sp
    )
    Spacer(Modifier.height(8.dp))
    Text(
        stringResource(R.string.chapter_cap_title),
        fontFamily = Press,
        fontSize = 20.sp,
        color = Color(0xFFFFF3CF),
        textAlign = TextAlign.Center,
        lineHeight = 23.sp
    )
    Spacer(Modifier.height(8.dp))
    Text(
        stringResource(R.string.chapter_cap_lore),
        fontSize = 8.5.sp,
        fontStyle = FontStyle.Italic,
        color = Parchment,
        textAlign = TextAlign.Center,
        lineHeight = 12.sp
    )
    Spacer(Modifier.height(12.dp))
    Text(
        stringResource(R.string.chapter_cap_chapter),
        fontFamily = Press,
        fontSize = 7.5.sp,
        color = Gold,
        textAlign = TextAlign.Center,
        letterSpacing = 1.sp,
        lineHeight = 11.sp
    )
    Spacer(Modifier.height(12.dp))
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        CapStat("30", stringResource(R.string.chapter_cap_stat_floors), accent, Modifier.weight(1f))
        CapStat(monsters.toString(), stringResource(R.string.chapter_cap_stat_monsters), accent, Modifier.weight(1f))
    }
    Spacer(Modifier.height(6.dp))
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        CapStat("4", stringResource(R.string.chapter_cap_stat_bosses), accent, Modifier.weight(1f))
        CapStat(guardians.toString(), stringResource(R.string.chapter_cap_stat_guardians), accent, Modifier.weight(1f))
    }
    Spacer(Modifier.height(12.dp))
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        CapTag(
            stringResource(R.string.chapter_cap_tag_no_power),
            Muted,
            Line
        )
        CapTag(
            stringResource(R.string.chapter_cap_tag_legend),
            Gold,
            Gold.copy(alpha = 0.12f)
        )
    }
}

@Composable
private fun CapTag(text: String, color: Color, background: Color) {
    Text(
        text,
        fontFamily = Press,
        fontSize = 5.5.sp,
        color = color,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .background(background, androidx.compose.foundation.shape.RoundedCornerShape(3.dp))
            .padding(horizontal = 7.dp, vertical = 3.dp)
    )
}

@Composable
private fun CapStat(value: String, label: String, accent: Color, modifier: Modifier = Modifier) {
    Column(
        modifier
            .background(accent.copy(alpha = 0.05f), androidx.compose.foundation.shape.RoundedCornerShape(5.dp))
            .padding(vertical = 7.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(value, fontFamily = Press, fontSize = 14.sp, color = accent)
        Spacer(Modifier.height(2.dp))
        Text(
            label,
            fontSize = 6.5.sp,
            color = Muted,
            textAlign = TextAlign.Center,
            lineHeight = 9.sp
        )
    }
}

@Composable
private fun ChapterTwoCardContent(accent: Color) {
    Spacer(Modifier.height(4.dp))
    Text(
        stringResource(R.string.chapter_two_big),
        fontFamily = Press,
        fontSize = 12.sp,
        color = accent,
        letterSpacing = 2.sp,
        textAlign = TextAlign.Center
    )
    Spacer(Modifier.height(8.dp))
    Text(
        stringResource(R.string.chapter_two_title),
        fontFamily = Press,
        fontSize = 20.sp,
        color = GoldLight,
        textAlign = TextAlign.Center,
        lineHeight = 23.sp
    )
    Spacer(Modifier.height(8.dp))
    Text(
        stringResource(R.string.chapter_two_lore),
        fontSize = 8.5.sp,
        fontStyle = FontStyle.Italic,
        color = Parchment,
        textAlign = TextAlign.Center,
        lineHeight = 12.sp
    )
    Spacer(Modifier.height(14.dp))
    Box(
        Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(accent.copy(alpha = 0.28f))
    )
    Spacer(Modifier.height(10.dp))
    SectionLabel(stringResource(R.string.chapter_two_next_label), color = accent)
    Spacer(Modifier.height(4.dp))
    Text(
        stringResource(R.string.chapter_two_next_biome),
        fontSize = 8.sp,
        color = GoldLight,
        textAlign = TextAlign.Center
    )
}

private fun chapterAccent(card: ChapterCardUi): Color = when {
    card.kind == ChapterCardKind.ACT && card.act == 1 -> Ember
    card.kind == ChapterCardKind.ACT && card.act == 2 -> Color(0xFFC34D7A)
    card.kind == ChapterCardKind.ACT -> GoldLight
    card.kind == ChapterCardKind.BOSS && card.bossName == "Héraut du Trône" -> Gold
    card.kind == ChapterCardKind.BOSS && card.bossName == "Vice-roi déchu" -> Color(0xFFC34D7A)
    card.kind == ChapterCardKind.BOSS && card.bossName == "Asmodée" -> Ember
    card.kind == ChapterCardKind.BOSS -> Blue
    card.kind == ChapterCardKind.CAP -> GoldLight
    else -> Ember
}
