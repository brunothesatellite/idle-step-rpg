package com.brunothesatellite.idlesteprpg.ui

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.brunothesatellite.idlesteprpg.R
import com.brunothesatellite.idlesteprpg.data.OnboardingStep
import kotlin.math.roundToInt

private const val SHOT_SOURCE_WIDTH = 600f

private data class ShotHighlight(val x: Int, val y: Int, val w: Int, val h: Int)

private data class OnboardingShot(
    val asset: String,
    val cropTop: Int,
    val srcHeight: Int,
    val highlights: List<ShotHighlight>,
    val captionRes: Int,
    val fusionDiagram: Boolean = false
)

private val SHOTS = mapOf(
    OnboardingStep.PAS to OnboardingShot(
        asset = "home.jpg",
        cropTop = 70,
        srcHeight = 575,
        highlights = listOf(
            ShotHighlight(14, 140, 572, 27),
            ShotHighlight(14, 548, 348, 62)
        ),
        captionRes = R.string.onboarding_page1_caption
    ),
    OnboardingStep.EQUIPEMENT to OnboardingShot(
        asset = "inventory_gear.jpg",
        cropTop = 790,
        srcHeight = 372,
        highlights = listOf(
            ShotHighlight(13, 949, 330, 51),
            ShotHighlight(497, 1002, 90, 37)
        ),
        captionRes = R.string.onboarding_page4_caption,
        fusionDiagram = true
    ),
    OnboardingStep.CONSOMMABLES to OnboardingShot(
        asset = "consumables_overlay.jpg",
        cropTop = 58,
        srcHeight = 430,
        highlights = listOf(
            ShotHighlight(112, 142, 188, 42),
            ShotHighlight(14, 208, 572, 112)
        ),
        captionRes = R.string.onboarding_page5_caption
    ),
    OnboardingStep.GARDIEN to OnboardingShot(
        asset = "guardian_gate.jpg",
        cropTop = 400,
        srcHeight = 604,
        highlights = listOf(ShotHighlight(30, 794, 540, 136)),
        captionRes = R.string.onboarding_page6_caption
    ),
    OnboardingStep.CAMP to OnboardingShot(
        asset = "camp.jpg",
        cropTop = 620,
        srcHeight = 640,
        highlights = listOf(
            ShotHighlight(24, 772, 552, 184),
            ShotHighlight(24, 1078, 552, 60)
        ),
        captionRes = R.string.onboarding_page7_caption
    ),
    OnboardingStep.CODEX to OnboardingShot(
        asset = "codex_bestiary.jpg",
        cropTop = 64,
        srcHeight = 440,
        highlights = listOf(ShotHighlight(14, 160, 574, 48)),
        captionRes = R.string.onboarding_page8_caption
    )
)

@Composable
fun OnboardingOverlay(
    step: Int,
    revision: Boolean,
    textScale: Float,
    notificationsEnabled: Boolean,
    stepSource: String,
    connected: Boolean,
    healthAvailable: Boolean,
    healthPermission: Boolean,
    sourceLater: Boolean,
    confirmSkip: Boolean,
    onBack: () -> Unit,
    onNext: () -> Unit,
    onSkip: () -> Unit,
    onCancelSkip: () -> Unit,
    onConfirmSkip: () -> Unit,
    onTextScale: (Float) -> Unit,
    onNotifications: (Boolean) -> Unit,
    onConfigureGarmin: () -> Unit,
    onConfigureHealth: () -> Unit,
    onConfigureLater: () -> Unit
) {
    val current = OnboardingStep.fromIndex(step)
    val scroll = rememberScrollState()
    LaunchedEffect(current) { scroll.scrollTo(0) }
    val last = current == OnboardingStep.CODEX
    val skipLabel = if (revision) stringResource(R.string.onboarding_close) else stringResource(R.string.onboarding_skip)
    val cta = when {
        !last -> stringResource(R.string.onboarding_continue)
        revision -> stringResource(R.string.onboarding_resume)
        else -> stringResource(R.string.onboarding_start)
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF0B0810), Color(0xFF1B1226), Color(0xFF0B0810))
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(Panel2)
                        .border(1.dp, Line2, RoundedCornerShape(5.dp))
                        .clickable(onClick = onBack),
                    contentAlignment = Alignment.Center
                ) {
                    Text("←", fontFamily = Press, fontSize = 10.sp, color = Parchment)
                }
                Column(
                    Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        stringResource(R.string.onboarding_step, current.index, OnboardingStep.TOTAL),
                        fontFamily = Press,
                        fontSize = 6.5.sp,
                        color = Muted
                    )
                    if (revision) {
                        Spacer(Modifier.height(3.dp))
                        Text(
                            stringResource(R.string.onboarding_revision_chip),
                            fontFamily = Press,
                            fontSize = 5.sp,
                            lineHeight = 7.sp,
                            color = Ember,
                            modifier = Modifier
                                .clip(RoundedCornerShape(3.dp))
                                .background(Ember.copy(alpha = 0.1f))
                                .border(1.dp, Ember.copy(alpha = 0.45f), RoundedCornerShape(3.dp))
                                .padding(horizontal = 5.dp, vertical = 3.dp)
                        )
                    }
                }
                Text(
                    skipLabel,
                    fontFamily = Press,
                    fontSize = 6.5.sp,
                    color = Muted,
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .clickable(onClick = onSkip)
                        .padding(horizontal = 6.dp, vertical = 8.dp)
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                OnboardingStep.entries.forEach { item ->
                    Box(
                        Modifier
                            .weight(1f)
                            .height(3.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(
                                when {
                                    item.index < current.index -> Gold
                                    item == current -> GoldLight
                                    else -> Panel3
                                }
                            )
                    )
                }
            }
            Column(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(scroll)
                    .padding(top = 10.dp, bottom = 8.dp)
            ) {
                when (current) {
                    OnboardingStep.PAS -> PageIntro(
                        titleRes = R.string.onboarding_page1_title,
                        textRes = R.string.onboarding_page1_text,
                        noteRes = R.string.onboarding_page1_note,
                        shot = SHOTS.getValue(OnboardingStep.PAS)
                    )
                    OnboardingStep.CONFORT -> PageComfort(
                        textScale = textScale,
                        notificationsEnabled = notificationsEnabled,
                        onTextScale = onTextScale,
                        onNotifications = onNotifications
                    )
                    OnboardingStep.SOURCE -> PageSource(
                        revision = revision,
                        stepSource = stepSource,
                        connected = connected,
                        healthAvailable = healthAvailable,
                        healthPermission = healthPermission,
                        sourceLater = sourceLater,
                        onConfigureGarmin = onConfigureGarmin,
                        onConfigureHealth = onConfigureHealth,
                        onConfigureLater = onConfigureLater
                    )
                    OnboardingStep.EQUIPEMENT -> PageIntro(
                        titleRes = R.string.onboarding_page4_title,
                        textRes = R.string.onboarding_page4_text,
                        noteRes = R.string.onboarding_page4_note,
                        shot = SHOTS.getValue(OnboardingStep.EQUIPEMENT)
                    )
                    OnboardingStep.CONSOMMABLES -> PageIntro(
                        titleRes = R.string.onboarding_page5_title,
                        textRes = R.string.onboarding_page5_text,
                        noteRes = R.string.onboarding_page5_note,
                        shot = SHOTS.getValue(OnboardingStep.CONSOMMABLES)
                    )
                    OnboardingStep.GARDIEN -> PageIntro(
                        titleRes = R.string.onboarding_page6_title,
                        textRes = R.string.onboarding_page6_text,
                        noteRes = R.string.onboarding_page6_note,
                        shot = SHOTS.getValue(OnboardingStep.GARDIEN)
                    )
                    OnboardingStep.CAMP -> PageIntro(
                        titleRes = R.string.onboarding_page7_title,
                        textRes = R.string.onboarding_page7_text,
                        noteRes = R.string.onboarding_page7_note,
                        shot = SHOTS.getValue(OnboardingStep.CAMP)
                    )
                    OnboardingStep.CODEX -> PageIntro(
                        titleRes = R.string.onboarding_page8_title,
                        textRes = R.string.onboarding_page8_text,
                        noteRes = R.string.onboarding_page8_note,
                        noteEmber = false,
                        shot = SHOTS.getValue(OnboardingStep.CODEX)
                    )
                }
            }
            GoldButton(text = cta, onClick = onNext)
        }
        if (confirmSkip) {
            AppDialog(onDismissRequest = onCancelSkip) {
                OnboardingDialogFrame {
                    Text(
                        stringResource(R.string.onboarding_confirm_title),
                        fontFamily = Press,
                        fontSize = 9.sp,
                        lineHeight = 14.sp,
                        color = GoldLight,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        stringResource(R.string.onboarding_confirm_text),
                        fontSize = 8.sp,
                        color = Parchment,
                        textAlign = TextAlign.Center,
                        lineHeight = 12.sp
                    )
                    Spacer(Modifier.height(14.dp))
                    GoldButton(
                        text = stringResource(R.string.onboarding_confirm_cancel),
                        onClick = onCancelSkip
                    )
                    Spacer(Modifier.height(6.dp))
                    OverlayAction(
                        stringResource(R.string.onboarding_confirm_skip),
                        Modifier.fillMaxWidth(),
                        onClick = onConfirmSkip
                    )
                }
            }
        }
    }
}

@Composable
private fun PageHeader(titleRes: Int, textRes: Int) {
    Text(
        stringResource(titleRes),
        fontFamily = Press,
        fontSize = 10.sp,
        lineHeight = 16.sp,
        color = GoldLight
    )
    Spacer(Modifier.height(8.dp))
    Text(
        stringResource(textRes),
        fontSize = 10.sp,
        lineHeight = 15.sp,
        color = Parchment
    )
    Spacer(Modifier.height(6.dp))
}

@Composable
private fun PageIntro(
    titleRes: Int,
    textRes: Int,
    noteRes: Int,
    shot: OnboardingShot,
    noteEmber: Boolean = true
) {
    PageHeader(titleRes, textRes)
    Text(
        stringResource(noteRes),
        fontSize = 7.2.sp,
        lineHeight = 11.sp,
        color = if (noteEmber) Ember else Gold
    )
    Spacer(Modifier.height(9.dp))
    ShotCard(shot)
}

@Composable
private fun ShotCard(shot: OnboardingShot) {
    val bitmap = rememberAsset("onboarding/${shot.asset}")
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(7.dp))
            .background(Panel)
            .border(1.dp, Line2, RoundedCornerShape(7.dp))
            .padding(5.dp)
    ) {
        if (bitmap != null) {
            Canvas(
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(SHOT_SOURCE_WIDTH / shot.srcHeight)
                    .clip(RoundedCornerShape(4.dp))
            ) {
                val dstW = size.width.roundToInt().coerceAtLeast(1)
                val dstH = size.height.roundToInt().coerceAtLeast(1)
                drawImage(
                    image = bitmap,
                    srcOffset = IntOffset(0, shot.cropTop),
                    srcSize = IntSize(bitmap.width, shot.srcHeight),
                    dstOffset = IntOffset.Zero,
                    dstSize = IntSize(dstW, dstH),
                    filterQuality = FilterQuality.None
                )
                val scaleX = size.width / SHOT_SOURCE_WIDTH
                val scaleY = size.height / shot.srcHeight
                shot.highlights.forEach { h ->
                    val left = h.x * scaleX
                    val top = (h.y - shot.cropTop) * scaleY
                    val w = h.w * scaleX
                    val hh = h.h * scaleY
                    val radius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                    drawRoundRect(
                        color = GoldLight.copy(alpha = 0.10f),
                        topLeft = Offset(left, top),
                        size = Size(w, hh),
                        cornerRadius = radius
                    )
                    drawRoundRect(
                        color = GoldLight,
                        topLeft = Offset(left, top),
                        size = Size(w, hh),
                        cornerRadius = radius,
                        style = Stroke(width = 1.5.dp.toPx())
                    )
                }
            }
        } else {
            Box(
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(SHOT_SOURCE_WIDTH / shot.srcHeight)
                    .background(Panel2)
            )
        }
        if (shot.fusionDiagram) {
            FusionDiagram()
        }
        Text(
            stringResource(shot.captionRes),
            fontSize = 6.9.sp,
            lineHeight = 10.sp,
            color = Muted,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 5.dp, bottom = 1.dp)
        )
    }
}

@Composable
private fun FusionDiagram() {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 2.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(3) { MiniItem(stringResource(R.string.onboarding_diagram_common), Color(0xFF8EA8C8)) }
        Text(
            "→",
            fontFamily = Press,
            color = Gold,
            fontSize = 9.sp,
            modifier = Modifier.padding(horizontal = 5.dp)
        )
        MiniItem(stringResource(R.string.onboarding_diagram_uncommon), Green)
        Text(
            stringResource(R.string.onboarding_diagram_fusion),
            fontFamily = Press,
            fontSize = 5.5.sp,
            color = GoldLight,
            modifier = Modifier
                .padding(start = 6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(Gold.copy(alpha = 0.12f))
                .border(1.dp, Gold.copy(alpha = 0.4f), RoundedCornerShape(3.dp))
                .padding(horizontal = 5.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun MiniItem(label: String, gem: Color) {
    Column(
        Modifier
            .padding(horizontal = 2.dp)
            .size(width = 48.dp, height = 44.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(Panel2)
            .border(1.dp, Line2, RoundedCornerShape(4.dp)),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            Modifier
                .size(15.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(gem)
        )
        Spacer(Modifier.height(3.dp))
        Text(label, fontFamily = Press, fontSize = 4.5.sp, color = Muted, maxLines = 1)
    }
}

@Composable
private fun PageComfort(
    textScale: Float,
    notificationsEnabled: Boolean,
    onTextScale: (Float) -> Unit,
    onNotifications: (Boolean) -> Unit
) {
    PageHeader(R.string.onboarding_confort_title, R.string.onboarding_confort_text)
    val grand = textScale >= 1.55f
    ChoiceBlock(R.string.onboarding_text_size) {
        TwoChoices(
            first = stringResource(R.string.onboarding_text_normal),
            second = stringResource(R.string.onboarding_text_large),
            firstActive = !grand,
            secondActive = grand,
            onFirst = { onTextScale(1.35f) },
            onSecond = { onTextScale(1.6f) }
        )
    }
    Spacer(Modifier.height(8.dp))
    ChoiceBlock(R.string.onboarding_notifications) {
        TwoChoices(
            first = stringResource(R.string.onboarding_yes),
            second = stringResource(R.string.onboarding_no),
            firstActive = notificationsEnabled,
            secondActive = !notificationsEnabled,
            onFirst = { onNotifications(true) },
            onSecond = { onNotifications(false) }
        )
    }
    Spacer(Modifier.height(8.dp))
    Text(
        stringResource(
            if (notificationsEnabled) R.string.onboarding_notifications_on
            else R.string.onboarding_notifications_off
        ),
        fontSize = 7.1.sp,
        lineHeight = 10.5.sp,
        color = Muted,
        modifier = Modifier.padding(horizontal = 2.dp)
    )
    Spacer(Modifier.height(4.dp))
    Text(
        stringResource(R.string.onboarding_confort_note),
        fontSize = 7.1.sp,
        lineHeight = 10.5.sp,
        color = Muted,
        modifier = Modifier.padding(horizontal = 2.dp)
    )
}

@Composable
private fun ChoiceBlock(labelRes: Int, content: @Composable () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(7.dp))
            .background(Panel)
            .border(1.dp, Line2, RoundedCornerShape(7.dp))
            .padding(10.dp)
    ) {
        Text(
            stringResource(labelRes),
            fontFamily = Press,
            fontSize = 6.3.sp,
            color = GoldLight
        )
        Spacer(Modifier.height(7.dp))
        content()
    }
}

@Composable
private fun TwoChoices(
    first: String,
    second: String,
    firstActive: Boolean,
    secondActive: Boolean,
    onFirst: () -> Unit,
    onSecond: () -> Unit
) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        ComfortChoice(first, firstActive, Modifier.weight(1f), onFirst)
        ComfortChoice(second, secondActive, Modifier.weight(1f), onSecond)
    }
}

@Composable
private fun ComfortChoice(label: String, active: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier
            .clip(RoundedCornerShape(4.dp))
            .background(if (active) Gold else Panel2)
            .border(1.dp, if (active) GoldLight else Line2, RoundedCornerShape(4.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 9.dp, horizontal = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            fontFamily = Press,
            fontSize = 6.5.sp,
            color = if (active) Ink else Parchment,
            textAlign = TextAlign.Center,
            maxLines = 1
        )
    }
}

@Composable
private fun PageSource(
    revision: Boolean,
    stepSource: String,
    connected: Boolean,
    healthAvailable: Boolean,
    healthPermission: Boolean,
    sourceLater: Boolean,
    onConfigureGarmin: () -> Unit,
    onConfigureHealth: () -> Unit,
    onConfigureLater: () -> Unit
) {
    PageHeader(R.string.onboarding_source_title, R.string.onboarding_source_text)
    val garminReady = stepSource == "garmin" && connected
    val healthReady = stepSource == "health" && healthAvailable && healthPermission
    val configured = garminReady || healthReady
    val garminSelected = stepSource == "garmin"
    val healthSelected = stepSource == "health"

    SourceCard(
        title = stringResource(R.string.onboarding_source_garmin),
        subtitle = stringResource(R.string.onboarding_source_garmin_desc),
        selected = garminSelected,
        stateLabel = when {
            garminReady -> stringResource(R.string.onboarding_source_ready)
            configured -> stringResource(R.string.onboarding_source_modify)
            else -> stringResource(R.string.onboarding_source_choose)
        },
        enabled = true,
        onClick = onConfigureGarmin
    )
    Spacer(Modifier.height(7.dp))
    SourceCard(
        title = stringResource(R.string.onboarding_source_health),
        subtitle = if (healthAvailable) stringResource(R.string.onboarding_source_health_desc)
        else stringResource(R.string.settings_health_unavailable),
        selected = healthSelected,
        stateLabel = when {
            healthReady -> stringResource(R.string.onboarding_source_ready)
            configured -> stringResource(R.string.onboarding_source_modify)
            else -> stringResource(R.string.onboarding_source_choose)
        },
        enabled = healthAvailable,
        onClick = onConfigureHealth
    )
    if (!configured && !revision) {
        Spacer(Modifier.height(4.dp))
        Text(
            stringResource(R.string.onboarding_source_later),
            fontSize = 9.sp,
            color = Gold,
            modifier = Modifier
                .clip(RoundedCornerShape(4.dp))
                .clickable(onClick = onConfigureLater)
                .padding(horizontal = 3.dp, vertical = 7.dp)
        )
    }
    Spacer(Modifier.height(4.dp))
    Text(
        stringResource(
            when {
                revision -> R.string.onboarding_source_status_revision
                configured -> R.string.onboarding_source_status_ready
                sourceLater -> R.string.onboarding_source_status_later
                else -> R.string.onboarding_source_status_unconfigured
            }
        ),
        fontSize = 7.1.sp,
        lineHeight = 10.5.sp,
        color = Muted,
        modifier = Modifier.padding(horizontal = 2.dp)
    )
}

@Composable
private fun SourceCard(
    title: String,
    subtitle: String,
    selected: Boolean,
    stateLabel: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(7.dp))
            .background(if (selected) Gold.copy(alpha = 0.10f) else Panel)
            .border(1.dp, if (selected) Gold.copy(alpha = 0.6f) else Line2, RoundedCornerShape(7.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(14.dp)
                .clip(RoundedCornerShape(7.dp))
                .background(if (selected) Gold else Color.Transparent)
                .border(2.dp, if (enabled) (if (selected) Gold else Muted2) else Muted2.copy(alpha = 0.4f), RoundedCornerShape(7.dp)),
            contentAlignment = Alignment.Center
        ) {
            if (selected) {
                Box(
                    Modifier
                        .size(5.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(Ink)
                )
            }
        }
        Spacer(Modifier.width(9.dp))
        Column(Modifier.weight(1f)) {
            Text(
                title,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = if (enabled) Parchment else Muted2
            )
            Text(
                subtitle,
                fontSize = 7.sp,
                lineHeight = 10.sp,
                color = Muted
            )
        }
        Spacer(Modifier.width(6.dp))
        Text(
            stateLabel,
            fontFamily = Press,
            fontSize = 5.2.sp,
            color = when {
                stateLabel == stringResource(R.string.onboarding_source_ready) -> Green
                else -> Muted
            },
            modifier = Modifier
                .clip(RoundedCornerShape(3.dp))
                .border(1.dp, Line2, RoundedCornerShape(3.dp))
                .padding(horizontal = 4.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun OnboardingInvitationDialog(
    onReview: () -> Unit,
    onLater: () -> Unit
) {
    AppDialog(onDismissRequest = onLater) {
        OnboardingDialogFrame {
            Text(
                stringResource(R.string.onboarding_invitation_title),
                fontFamily = Press,
                fontSize = 8.5.sp,
                lineHeight = 13.sp,
                color = GoldLight,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(9.dp))
            Text(
                stringResource(R.string.onboarding_invitation_text),
                fontSize = 9.sp,
                lineHeight = 13.sp,
                color = Parchment,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(14.dp))
            GoldButton(
                text = stringResource(R.string.onboarding_invitation_review),
                onClick = onReview
            )
            Spacer(Modifier.height(6.dp))
            OverlayAction(
                stringResource(R.string.onboarding_invitation_later),
                Modifier.fillMaxWidth(),
                onClick = onLater
            )
        }
    }
}

@Composable
private fun OnboardingDialogFrame(
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit
) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFF251A31), Color(0xFF130E1C))))
            .border(1.dp, Gold.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
            .padding(18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        content = content
    )
}
