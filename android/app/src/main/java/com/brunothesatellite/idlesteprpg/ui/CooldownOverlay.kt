package com.brunothesatellite.idlesteprpg.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Voile de cooldown commun au sac et à l'onglet Consommables de l'inventaire.
 * Le disque se vide dans le sens horaire ; l'icône reste visible sous un voile
 * sang à 60 %, avec un liseré fin et un léger assombrissement central pour le
 * chiffre.
 */
@Composable
internal fun CooldownOverlay(
    remainingMs: Double,
    totalMs: Double,
    modifier: Modifier = Modifier
) {
    if (remainingMs <= 0.0 || totalMs <= 0.0) return
    val fraction = (remainingMs / totalMs).toFloat().coerceIn(0f, 1f)
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            drawArc(
                color = Blood.copy(alpha = 0.60f),
                startAngle = -90f,
                sweepAngle = 360f * fraction,
                useCenter = true
            )
            drawCircle(
                color = Blood.copy(alpha = 0.52f),
                style = Stroke(width = 1.dp.toPx())
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Ink.copy(alpha = 0.38f), Color.Transparent),
                    center = center,
                    radius = size.minDimension * 0.34f
                ),
                radius = size.minDimension * 0.34f
            )
        }
        Text(
            formatCooldownSeconds(remainingMs),
            fontFamily = Press,
            fontSize = 5.5.sp,
            color = GoldLight,
            maxLines = 1
        )
    }
}
