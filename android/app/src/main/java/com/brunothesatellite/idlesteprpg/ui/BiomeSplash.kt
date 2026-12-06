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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.brunothesatellite.idlesteprpg.BiomeSplashUi
import com.brunothesatellite.idlesteprpg.R
import com.brunothesatellite.idlesteprpg.audio.SoundFx
import com.brunothesatellite.idlesteprpg.engine.BIOMES
import com.brunothesatellite.idlesteprpg.engine.biomeRuleFor
import kotlinx.coroutines.launch

/**
 * Carte de chapitre affichée à l'entrée d'un biome. Elle suspend la marche via
 * `UiState.biomeSplash` et se ferme seule après 2,8 s, ou au premier tap.
 */
@Composable
fun BiomeSplashOverlay(
    splash: BiomeSplashUi,
    reducedMotion: Boolean,
    onDone: () -> Unit
) {
    val biome = BIOMES.firstOrNull { it.key == splash.biomeKey } ?: BIOMES.first()
    val palette = biomePalette(biome.key)
    val visuals = biomeVisuals(biome.key)
    val walls = rememberAssets(visuals.walls)
    val floors = rememberAssets(visuals.floors)
    val statues = rememberAssets(visuals.statues)
    val props = rememberAssets(visuals.props)
    val fireCloud = rememberAsset("fx/cloud_fire0.png")
    val rule = biomeRuleFor(biome.fromFloor)
    val index = (BIOMES.indexOfFirst { it.key == biome.key } + 1).coerceAtLeast(1)

    val context = androidx.compose.ui.platform.LocalContext.current
    val fade = remember { Animatable(0f) }
    var finishing by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    fun finish() {
        if (finishing) return
        finishing = true
        SoundFx.play(context, "ui_tap", 0.5f)
        scope.launch {
            fade.animateTo(0f, tween(if (reducedMotion) 80 else 160))
            onDone()
        }
    }

    LaunchedEffect(splash.biomeKey) {
        SoundFx.play(context, "level", 0.45f)
        fade.animateTo(1f, tween(if (reducedMotion) 120 else 350))
    }

    val weather = rememberInfiniteTransition(label = "biomeSplashWeather")
    val drift by weather.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            tween(9000, easing = LinearEasing),
            RepeatMode.Restart
        ),
        label = "biomeSplashDrift"
    )

    Box(
        Modifier
            .fillMaxSize()
            .background(Ink)
            .alpha(fade.value)
            .clickable { }
    ) {
        Canvas(Modifier.fillMaxSize()) {
            drawCorridor(palette, walls, floors, statues, props, fireCloud, visuals.fireClouds)
            drawWeather(
                palette,
                visuals.weather,
                if (reducedMotion) 0f else drift,
                biome.fromFloor
            )
            drawRect(
                Brush.verticalGradient(
                    listOf(Color(0xE60B0810), Color(0x990B0810), Color(0xF20B0810))
                )
            )
            drawRect(
                Brush.radialGradient(
                    listOf(Color.Transparent, Color(0xB3040208)),
                    center = Offset(size.width / 2f, size.height * 0.52f),
                    radius = size.width * 0.82f
                )
            )
        }
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            PixelCard(
                Modifier
                    .widthIn(max = 420.dp)
                    .fillMaxWidth(),
                borderColor = Gold.copy(alpha = 0.55f),
                background = Color(0xF2161020)
            ) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        stringResource(R.string.biome_splash_index, index, BIOMES.size),
                        fontFamily = Press,
                        fontSize = 7.sp,
                        color = Gold,
                        letterSpacing = 1.2.sp
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        biomeLabelRes(biome.key),
                        fontFamily = Press,
                        fontSize = 17.sp,
                        color = GoldLight,
                        textAlign = TextAlign.Center,
                        lineHeight = 20.sp
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        stringResource(splashFlavorRes(biome.key)),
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
                            .background(Gold.copy(alpha = 0.25f))
                    )
                    Spacer(Modifier.height(10.dp))
                    SectionLabel(stringResource(R.string.biome_splash_rule), color = Ember)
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
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        BIOMES.forEachIndexed { i, _ ->
                            val number = i + 1
                            Box(
                                Modifier
                                    .size(if (number == index) 7.dp else 5.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            number == index -> Gold
                                            number < index -> Green.copy(alpha = 0.8f)
                                            else -> Line2
                                        }
                                    )
                            )
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    GoldButton(
                        stringResource(
                            if (splash.first) R.string.biome_splash_start
                            else R.string.biome_splash_continue
                        ),
                        Modifier.fillMaxWidth()
                    ) { finish() }
                }
            }
        }
    }
}

private fun splashFlavorRes(key: String): Int = when (key) {
    "crypts" -> R.string.biome_splash_crypts
    "catacombs" -> R.string.biome_splash_catacombs
    "ash" -> R.string.biome_splash_ash
    "forge" -> R.string.biome_splash_forge
    "peaks" -> R.string.biome_splash_peaks
    "woods" -> R.string.biome_splash_woods
    "abyss" -> R.string.biome_splash_abyss
    "marais_putride" -> R.string.biome_splash_marais_putride
    "hauts_fonds" -> R.string.biome_splash_hauts_fonds
    "nid_de_serpents" -> R.string.biome_splash_nid_de_serpents
    "nid_d_araignees" -> R.string.biome_splash_nid_d_araignees
    "fosses_de_vase" -> R.string.biome_splash_fosses_de_vase
    "cavernes_fongiques" -> R.string.biome_splash_cavernes_fongiques
    "ruche" -> R.string.biome_splash_ruche
    "jungle_de_lianes" -> R.string.biome_splash_jungle_de_lianes
    "ossuaire" -> R.string.biome_splash_ossuaire
    "cathedrale_des_marees" -> R.string.biome_splash_cathedrale_des_marees
    "glaciers" -> R.string.biome_splash_glaciers
    "volcan" -> R.string.biome_splash_volcan
    "cavernes_de_cristal" -> R.string.biome_splash_cavernes_de_cristal
    "mechanopolis" -> R.string.biome_splash_mechanopolis
    "laboratoire_interdit" -> R.string.biome_splash_laboratoire_interdit
    "coffres_forts" -> R.string.biome_splash_coffres_forts
    "tombes_royales" -> R.string.biome_splash_tombes_royales
    "desert_de_verre" -> R.string.biome_splash_desert_de_verre
    "cite_celeste" -> R.string.biome_splash_cite_celeste
    "ziggurat" -> R.string.biome_splash_ziggurat
    "dis_cite_de_fer" -> R.string.biome_splash_dis_cite_de_fer
    "gehenna" -> R.string.biome_splash_gehenna
    "cocytus" -> R.string.biome_splash_cocytus
    "tartarus" -> R.string.biome_splash_tartarus
    "pandemonium" -> R.string.biome_splash_pandemonium
    "chair_et_nerfs" -> R.string.biome_splash_chair_et_nerfs
    "braise_eternelle" -> R.string.biome_splash_braise_eternelle
    "trone_brise" -> R.string.biome_splash_trone_brise
    "palais_des_miroirs" -> R.string.biome_splash_palais_des_miroirs
    "reve_fievreux" -> R.string.biome_splash_reve_fievreux
    "horloge_de_sable" -> R.string.biome_splash_horloge_de_sable
    "cite_de_cuivre" -> R.string.biome_splash_cite_de_cuivre
    "vide" -> R.string.biome_splash_vide
    "foret_petrifiee" -> R.string.biome_splash_foret_petrifiee
    "jardin_d_os" -> R.string.biome_splash_jardin_d_os
    "necropole_de_sel" -> R.string.biome_splash_necropole_de_sel
    "bibliotheque_noyee" -> R.string.biome_splash_bibliotheque_noyee
    "noyau_abyssal" -> R.string.biome_splash_noyau_abyssal
    "cathedrale_de_cendre" -> R.string.biome_splash_cathedrale_de_cendre
    "trone_de_l_ultra" -> R.string.biome_splash_trone_de_l_ultra
    "marais_putride" -> R.string.biome_splash_marais_putride
    "hauts_fonds" -> R.string.biome_splash_hauts_fonds
    "nid_de_serpents" -> R.string.biome_splash_nid_de_serpents
    "nid_d_araignees" -> R.string.biome_splash_nid_d_araignees
    "fosses_de_vase" -> R.string.biome_splash_fosses_de_vase
    "cavernes_fongiques" -> R.string.biome_splash_cavernes_fongiques
    "ruche" -> R.string.biome_splash_ruche
    "jungle_de_lianes" -> R.string.biome_splash_jungle_de_lianes
    "ossuaire" -> R.string.biome_splash_ossuaire
    "cathedrale_des_marees" -> R.string.biome_splash_cathedrale_des_marees
    "glaciers" -> R.string.biome_splash_glaciers
    "volcan" -> R.string.biome_splash_volcan
    "cavernes_de_cristal" -> R.string.biome_splash_cavernes_de_cristal
    "mechanopolis" -> R.string.biome_splash_mechanopolis
    "laboratoire_interdit" -> R.string.biome_splash_laboratoire_interdit
    "coffres_forts" -> R.string.biome_splash_coffres_forts
    "tombes_royales" -> R.string.biome_splash_tombes_royales
    "desert_de_verre" -> R.string.biome_splash_desert_de_verre
    "cite_celeste" -> R.string.biome_splash_cite_celeste
    "ziggurat" -> R.string.biome_splash_ziggurat
    "dis_cite_de_fer" -> R.string.biome_splash_dis_cite_de_fer
    "gehenna" -> R.string.biome_splash_gehenna
    "cocytus" -> R.string.biome_splash_cocytus
    "tartarus" -> R.string.biome_splash_tartarus
    "pandemonium" -> R.string.biome_splash_pandemonium
    "chair_et_nerfs" -> R.string.biome_splash_chair_et_nerfs
    "braise_eternelle" -> R.string.biome_splash_braise_eternelle
    "trone_brise" -> R.string.biome_splash_trone_brise
    "palais_des_miroirs" -> R.string.biome_splash_palais_des_miroirs
    "reve_fievreux" -> R.string.biome_splash_reve_fievreux
    "horloge_de_sable" -> R.string.biome_splash_horloge_de_sable
    "cite_de_cuivre" -> R.string.biome_splash_cite_de_cuivre
    "vide" -> R.string.biome_splash_vide
    "foret_petrifiee" -> R.string.biome_splash_foret_petrifiee
    "jardin_d_os" -> R.string.biome_splash_jardin_d_os
    "necropole_de_sel" -> R.string.biome_splash_necropole_de_sel
    "bibliotheque_noyee" -> R.string.biome_splash_bibliotheque_noyee
    "noyau_abyssal" -> R.string.biome_splash_noyau_abyssal
    "cathedrale_de_cendre" -> R.string.biome_splash_cathedrale_de_cendre
    "trone_de_l_ultra" -> R.string.biome_splash_trone_de_l_ultra
    else -> R.string.biome_splash_extension
}
