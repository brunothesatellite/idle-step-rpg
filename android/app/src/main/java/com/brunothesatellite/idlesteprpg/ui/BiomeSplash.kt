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
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.input.pointer.pointerInput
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
import kotlinx.coroutines.delay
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
    val progress = remember { Animatable(0f) }
    var finishing by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    fun finish() {
        if (finishing) return
        finishing = true
        scope.launch {
            fade.animateTo(0f, tween(if (reducedMotion) 180 else 550))
            onDone()
        }
    }

    LaunchedEffect(splash.biomeKey) {
        progress.animateTo(
            1f,
            tween(if (reducedMotion) 1800 else 2800, easing = LinearEasing)
        )
    }
    LaunchedEffect(splash.biomeKey) {
        SoundFx.play(context, "level", 0.45f)
        fade.animateTo(1f, tween(if (reducedMotion) 120 else 350))
        delay(if (reducedMotion) 1500L else 1900L)
        finish()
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
            .pointerInput(Unit) { detectTapGestures { finish() } }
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
                    Spacer(Modifier.height(12.dp))
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(2.dp)
                            .clip(RoundedCornerShape(1.dp))
                            .background(Line)
                    ) {
                        Box(
                            Modifier
                                .fillMaxWidth(progress.value.coerceIn(0.001f, 1f))
                                .height(2.dp)
                                .background(Gold)
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        stringResource(R.string.biome_splash_skip),
                        fontSize = 5.8.sp,
                        color = Muted2,
                        letterSpacing = 0.8.sp
                    )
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
    else -> R.string.biome_splash_throne
}
