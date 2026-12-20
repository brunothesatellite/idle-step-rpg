package com.brunothesatellite.idlesteprpg.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.brunothesatellite.idlesteprpg.R
import com.brunothesatellite.idlesteprpg.data.CapsuleId

fun capsuleTitleRes(id: CapsuleId): Int = when (id) {
    CapsuleId.FUSION -> R.string.capsule_fusion_title
    CapsuleId.UNIDENTIFIED -> R.string.capsule_unidentified_title
    CapsuleId.PORTAL -> R.string.capsule_portal_title
    CapsuleId.SPELLS -> R.string.capsule_spells_title
    CapsuleId.PRESSURE -> R.string.capsule_pressure_title
    CapsuleId.CAMP -> R.string.capsule_camp_title
    CapsuleId.CAMP_STASH -> R.string.capsule_camp_stash_title
    CapsuleId.CHEST -> R.string.capsule_chest_title
    CapsuleId.HUNT -> R.string.capsule_hunt_title
    CapsuleId.AUTO_OPTIMIZE -> R.string.capsule_auto_optimize_title
    CapsuleId.ABSENCE -> R.string.capsule_absence_title
    CapsuleId.OATHS -> R.string.capsule_oaths_title
}

fun capsuleTextRes(id: CapsuleId): Int = when (id) {
    CapsuleId.FUSION -> R.string.capsule_fusion_text
    CapsuleId.UNIDENTIFIED -> R.string.capsule_unidentified_text
    CapsuleId.PORTAL -> R.string.capsule_portal_text
    CapsuleId.SPELLS -> R.string.capsule_spells_text
    CapsuleId.PRESSURE -> R.string.capsule_pressure_text
    CapsuleId.CAMP -> R.string.capsule_camp_text
    CapsuleId.CAMP_STASH -> R.string.capsule_camp_stash_text
    CapsuleId.CHEST -> R.string.capsule_chest_text
    CapsuleId.HUNT -> R.string.capsule_hunt_text
    CapsuleId.AUTO_OPTIMIZE -> R.string.capsule_auto_optimize_text
    CapsuleId.ABSENCE -> R.string.capsule_absence_text
    CapsuleId.OATHS -> R.string.capsule_oaths_text
}

/**
 * Capsule contextuelle : carte compacte posee en bas de l'ecran, avec voile
 * modal. Tant qu'elle est affichee, elle intercepte toutes les entrees : seul
 * le bouton COMPRIS (ou Retour) la valide ; aucun clic ne traverse vers
 * l'ecran sous-jacent. La simulation est gelee par la pause d'interruption
 * pilotee par le ViewModel.
 */
@Composable
fun CapsuleOverlay(
    capsule: CapsuleId?,
    onAcknowledge: () -> Unit,
    bottomPadding: Dp = 0.dp
) {
    if (capsule == null) return
    Box(
        Modifier
            .fillMaxSize()
            .background(Ink.copy(alpha = 0.58f))
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        event.changes.forEach { it.consume() }
                    }
                }
            }
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 14.dp)
            .padding(bottom = bottomPadding),
        contentAlignment = Alignment.BottomCenter
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(
                    Brush.verticalGradient(listOf(Color(0xFF251A31), Color(0xFF130E1C)))
                )
                .border(1.dp, Gold.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
                .padding(horizontal = 13.dp, vertical = 12.dp)
        ) {
            Text(
                stringResource(R.string.capsule_eyebrow),
                fontFamily = Press,
                fontSize = 5.3.sp,
                lineHeight = 8.sp,
                color = Ember
            )
            Spacer(Modifier.height(7.dp))
            Text(
                stringResource(capsuleTitleRes(capsule)),
                fontFamily = Press,
                fontSize = 8.5.sp,
                lineHeight = 13.sp,
                color = GoldLight
            )
            Spacer(Modifier.height(7.dp))
            Text(
                stringResource(capsuleTextRes(capsule)),
                fontSize = 9.5.sp,
                lineHeight = 13.5.sp,
                color = Parchment
            )
            Spacer(Modifier.height(10.dp))
            GoldButton(
                text = stringResource(R.string.capsule_understood),
                onClick = onAcknowledge
            )
        }
    }
}
