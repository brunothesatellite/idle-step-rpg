package com.brunothesatellite.idlesteprpg.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.brunothesatellite.idlesteprpg.R
import com.brunothesatellite.idlesteprpg.engine.EndingSnapshot
import com.brunothesatellite.idlesteprpg.engine.OathFamily
import com.brunothesatellite.idlesteprpg.engine.OathEngine

@Composable
fun OathsOverlay(snapshot: EndingSnapshot, onClose: () -> Unit) {
    BackHandler(onBack = onClose)
    val fr = AppLocale.current.language == "fr"
    val tracked = snapshot.oathsCompletedById
    val legacyDetailMissing = tracked.isEmpty() && snapshot.oathsCompleted > 0
    val order = OathEngine.ALL.mapIndexed { index, def -> def.id to index }.toMap()
    val top = tracked.entries
        .sortedWith(
            compareByDescending<Map.Entry<String, Int>> { it.value }
                .thenBy { order[it.key] ?: Int.MAX_VALUE }
        )
        .take(3)
        .mapNotNull { entry -> OathEngine.def(entry.key)?.let { it to entry.value } }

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
                    stringResource(R.string.oaths_title),
                    fontFamily = Press,
                    fontSize = 10.sp,
                    color = GoldLight
                )
                Text(
                    stringResource(R.string.oaths_subtitle),
                    fontSize = 7.sp,
                    color = Muted
                )
            }
            CloseButton(onClose)
        }
        DividerLine()
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OathKpi(
                    stringResource(R.string.ending_oaths_kept),
                    snapshot.oathsCompleted.toString(),
                    Ember,
                    Modifier.weight(1f)
                )
                OathKpi(
                    stringResource(R.string.ending_perfect_days),
                    snapshot.perfectDays.toString(),
                    Green,
                    Modifier.weight(1f)
                )
                OathKpi(
                    stringResource(R.string.ending_active_streak),
                    stringResource(R.string.ending_days_short, snapshot.streak),
                    GoldLight,
                    Modifier.weight(1f)
                )
            }

            if (legacyDetailMissing) {
                PixelCard(Modifier.fillMaxWidth(), borderColor = Ember.copy(alpha = 0.35f)) {
                    Text(
                        stringResource(R.string.ending_oaths_empty_title),
                        fontFamily = Pixel,
                        fontSize = 8.4.sp,
                        fontWeight = FontWeight.Bold,
                        color = GoldLight
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        stringResource(R.string.ending_oaths_empty_body),
                        fontFamily = Pixel,
                        fontSize = 7.sp,
                        lineHeight = 10.5.sp,
                        color = Muted
                    )
                }
            } else {
                if (top.isNotEmpty()) {
                    PixelCard(Modifier.fillMaxWidth()) {
                        SectionLabel(stringResource(R.string.ending_most_kept), color = Gold)
                        Spacer(Modifier.height(6.dp))
                        val maxCount = top.maxOfOrNull { it.second }?.coerceAtLeast(1) ?: 1
                        top.forEach { (def, count) ->
                            Row(
                                Modifier.fillMaxWidth().padding(vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    def.title(if (fr) "fr" else "en"),
                                    fontFamily = Pixel,
                                    fontSize = 7.6.sp,
                                    color = Parchment,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Box(
                                    Modifier
                                        .width(84.dp)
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
                                    fontSize = 7.4.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = GoldLight,
                                    modifier = Modifier.padding(start = 6.dp)
                                )
                            }
                        }
                    }
                }

                PixelCard(Modifier.fillMaxWidth()) {
                    SectionLabel(stringResource(R.string.ending_by_family), color = Gold)
                    Spacer(Modifier.height(7.dp))
                    OathFamily.entries.forEach { family ->
                        val defs = OathEngine.ALL.filter { it.family == family }
                        val total = defs.sumOf { tracked[it.id] ?: 0 }
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .padding(bottom = 7.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color.Black.copy(alpha = 0.16f))
                                .border(1.dp, Line.copy(alpha = 0.6f), RoundedCornerShape(4.dp))
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    oathFamilyLabel(family, fr),
                                    fontFamily = Pixel,
                                    fontSize = 7.sp,
                                    letterSpacing = 0.8.sp,
                                    color = Ember
                                )
                                Text(
                                    stringResource(R.string.ending_oaths_family_total, total),
                                    fontFamily = Pixel,
                                    fontSize = 6.8.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = GoldLight
                                )
                            }
                            Spacer(Modifier.height(3.dp))
                            defs.forEach { def ->
                                Row(
                                    Modifier.fillMaxWidth().padding(vertical = 1.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        def.title(if (fr) "fr" else "en"),
                                        fontFamily = Pixel,
                                        fontSize = 7.2.sp,
                                        color = Parchment,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        "× ${tracked[def.id] ?: 0}",
                                        fontFamily = Pixel,
                                        fontSize = 7.2.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = GoldLight,
                                        modifier = Modifier.padding(start = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                if (snapshot.oathsPartialHistory) {
                    Text(
                        stringResource(
                            R.string.ending_oaths_partial_note,
                            snapshot.oathsTrackedTotal,
                            snapshot.oathsCompleted
                        ),
                        fontFamily = Pixel,
                        fontSize = 6.4.sp,
                        lineHeight = 9.sp,
                        color = Muted2
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}

@Composable
private fun OathKpi(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Column(
        modifier
            .clip(RoundedCornerShape(4.dp))
            .background(Color.Black.copy(alpha = 0.18f))
            .border(1.dp, Line.copy(alpha = 0.65f), RoundedCornerShape(4.dp))
            .padding(horizontal = 6.dp, vertical = 6.dp),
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
            fontSize = 5.8.sp,
            letterSpacing = 0.5.sp,
            color = Muted2,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

internal fun oathFamilyLabel(family: OathFamily, fr: Boolean): String = when (family) {
    OathFamily.WALK -> if (fr) "Marche" else "Walk"
    OathFamily.DISTANCE -> if (fr) "Distance" else "Distance"
    OathFamily.GUARDIANS -> if (fr) "Gardiens" else "Guardians"
    OathFamily.HUNT -> if (fr) "Chasse" else "Hunt"
    OathFamily.CHESTS -> if (fr) "Coffres" else "Chests"
    OathFamily.FORGE -> if (fr) "Forge" else "Forge"
    OathFamily.CAMP -> if (fr) "Camp" else "Camp"
    OathFamily.ENCOUNTERS -> if (fr) "Rencontres" else "Encounters"
}
