package com.brunothesatellite.idlesteprpg

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.brunothesatellite.idlesteprpg.audio.SoundFx
import com.brunothesatellite.idlesteprpg.data.CapsuleId
import com.brunothesatellite.idlesteprpg.notify.GameNotifications
import com.brunothesatellite.idlesteprpg.ui.CampOverlay
import com.brunothesatellite.idlesteprpg.ui.CapsuleOverlay
import com.brunothesatellite.idlesteprpg.ui.AchievementsOverlay
import com.brunothesatellite.idlesteprpg.ui.AppDialog
import com.brunothesatellite.idlesteprpg.ui.BiomeSplashOverlay
import com.brunothesatellite.idlesteprpg.ui.ChapterCardOverlay
import com.brunothesatellite.idlesteprpg.ui.ChestDialog
import com.brunothesatellite.idlesteprpg.ui.InventoryOverlay
import com.brunothesatellite.idlesteprpg.ui.CodexOverlay
import com.brunothesatellite.idlesteprpg.ui.Dashboard
import com.brunothesatellite.idlesteprpg.ui.DayBanner
import com.brunothesatellite.idlesteprpg.ui.DialogFrame
import com.brunothesatellite.idlesteprpg.ui.EndingOverlay
import com.brunothesatellite.idlesteprpg.engine.EndingSnapshotBuilder
import com.brunothesatellite.idlesteprpg.ui.OathsOverlay
import com.brunothesatellite.idlesteprpg.ui.endingPreviewState
import com.brunothesatellite.idlesteprpg.ui.GarminScreen
import com.brunothesatellite.idlesteprpg.ui.GoldButton
import com.brunothesatellite.idlesteprpg.ui.GoldLight
import com.brunothesatellite.idlesteprpg.ui.GuardianGateDialog
import com.brunothesatellite.idlesteprpg.ui.GuardianVictoryOverlay
import com.brunothesatellite.idlesteprpg.ui.HuntBanner
import com.brunothesatellite.idlesteprpg.ui.HuntResultDialog
import com.brunothesatellite.idlesteprpg.ui.ImportPreviewDialog
import com.brunothesatellite.idlesteprpg.ui.Ink
import com.brunothesatellite.idlesteprpg.ui.ItemDialog
import com.brunothesatellite.idlesteprpg.ui.StashItemDialog
import com.brunothesatellite.idlesteprpg.ui.JournalOverlay
import com.brunothesatellite.idlesteprpg.ui.MarcheTheme
import com.brunothesatellite.idlesteprpg.ui.OfflineOverlay
import com.brunothesatellite.idlesteprpg.ui.OnboardingInvitationDialog
import com.brunothesatellite.idlesteprpg.ui.OnboardingOverlay
import com.brunothesatellite.idlesteprpg.ui.Parchment
import com.brunothesatellite.idlesteprpg.ui.PostUpdateDialog
import com.brunothesatellite.idlesteprpg.ui.Press
import com.brunothesatellite.idlesteprpg.ui.ResumeOverlay
import com.brunothesatellite.idlesteprpg.ui.rememberInventoryUiState
import com.brunothesatellite.idlesteprpg.ui.Scene
import com.brunothesatellite.idlesteprpg.ui.SettingsOverlay
import com.brunothesatellite.idlesteprpg.ui.SpecialDialog
import com.brunothesatellite.idlesteprpg.ui.SpecialResultDialog
import com.brunothesatellite.idlesteprpg.ui.UpdateDialog
import com.brunothesatellite.idlesteprpg.ui.UpgradesOverlay

class MainActivity : ComponentActivity() {

    private val container get() = (application as App).container
    private val vm: GameViewModel by viewModels { GameViewModel.Factory(container) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        com.brunothesatellite.idlesteprpg.ui.AppLocale.updateFrom(
            resources.configuration.locales[0]
        )
        com.brunothesatellite.idlesteprpg.notify.GameNotifications.ensureChannels(this)
        com.brunothesatellite.idlesteprpg.widget.MarcheWidgetProvider.updateAll(this)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        setContent {
            GameRoot(vm)
        }
        vm.openScreen(intent?.getStringExtra("open_screen"))
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        vm.openScreen(intent.getStringExtra("open_screen"))
    }

    override fun onResume() {
        super.onResume()
        GameNotifications.appVisible = true
        vm.onAppResume()
    }

    override fun onPause() {
        GameNotifications.appVisible = false
        vm.onAppPause()
        super.onPause()
    }
}

@Composable
private fun GameRoot(vm: GameViewModel) {
    val state by vm.game.collectAsStateWithLifecycle()
    val ui by vm.ui.collectAsStateWithLifecycle()
    val layers = ui.navigationLayers(state)
    val backAction = ui.backAction(state)
    val capsuleHostVisible = ui.capsuleHostEligible(state)
    val itemDialogCapsule = if (ui.nav.has(RouteKind.ItemDetail)) {
        ui.activeCapsule?.takeIf { it == CapsuleId.FUSION || it == CapsuleId.UNIDENTIFIED }
    } else {
        null
    }
    val chestDialogCapsule = if (ui.nav.has(RouteKind.Chest)) {
        ui.activeCapsule?.takeIf { it == CapsuleId.CHEST }
    } else {
        null
    }
    // Les fiches objet et coffre sont des Dialog systeme : leur capsule est
    // rendue dans le meme Dialog, pas dans la fenetre de l'Activity dessous.
    val capsuleVisible = capsuleHostVisible &&
        itemDialogCapsule == null && chestDialogCapsule == null
    val context = LocalContext.current
    val activity = context as? Activity
    var activeTab by rememberSaveable { mutableStateOf("stats") }
    val inventoryState = rememberInventoryUiState()
    fun openInventory(section: InventorySection, keepCamp: Boolean = false) {
        inventoryState.section = section
        vm.openInventory(keepCamp)
        if (section == InventorySection.Equipment) vm.onInventoryEquipmentOpened(pausedScreen = true)
    }
    fun selectTab(tab: String) {
        activeTab = tab
        if (tab == "inventory") vm.onInventoryEquipmentOpened(pausedScreen = false)
        if (tab == "stats") vm.onStatsTabOpened()
    }
    var gateBackAt by remember { mutableStateOf(0L) }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }
    val healthLauncher = rememberLauncherForActivityResult(
        androidx.health.connect.client.PermissionController.createRequestPermissionResultContract()
    ) { granted -> vm.onHealthPermissionResult(granted.isNotEmpty()) }

    LaunchedEffect(ui.onboardingDone, ui.onboardingRevision, ui.showOnboardingInvitation) {
        if (ui.onboardingDone && !ui.onboardingRevision && !ui.showOnboardingInvitation &&
            ui.notificationsEnabled &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    LaunchedEffect(state.mode, ui.onboardingDone, ui.onboardingRevision, ui.showOnboardingInvitation) {
        if (state.mode == "gate" && ui.onboardingDone && !ui.onboardingRevision &&
            !ui.showOnboardingInvitation
        ) {
            vm.onGuardianGateShown()
        }
    }

    LaunchedEffect(state.offlineReport, ui.onboardingDone, ui.onboardingRevision, ui.showOnboardingInvitation) {
        if (state.offlineReport?.acknowledgedAt == 0L && ui.onboardingDone &&
            !ui.onboardingRevision && !ui.showOnboardingInvitation
        ) {
            vm.onOfflineReportShown()
        }
    }

    LaunchedEffect(Unit) {
        var toast: android.widget.Toast? = null
        vm.toasts.collect { message ->
            toast?.cancel()
            toast = android.widget.Toast.makeText(
                context,
                message,
                android.widget.Toast.LENGTH_SHORT
            ).also { it.show() }
        }
    }

    var previousChests by remember { mutableStateOf(state.chestsOpened) }
    LaunchedEffect(state.chestsOpened) {
        if (state.chestsOpened > previousChests) {
            SoundFx.play(context, "chest", 0.9f)
        }
        previousChests = state.chestsOpened
    }

    var previousFloor by remember { mutableStateOf(state.floor) }
    LaunchedEffect(state.floor) {
        if (state.floor > previousFloor) {
            SoundFx.play(context, "victory", 0.9f)
        }
        previousFloor = state.floor
    }

    var previousMode by remember { mutableStateOf(state.mode) }
    LaunchedEffect(state.mode) {
        if (state.mode == "farmWait" && previousMode != "farmWait") {
            SoundFx.play(context, "defeat", 0.85f)
        }
        if (state.mode != "gate") gateBackAt = 0L
        previousMode = state.mode
    }

    // Un coffre peut disparaître ou être ouvert pendant que sa fenêtre est
    // encore marquée ouverte. Sans ce garde-fou, le drapeau restait vrai et
    // masquait le portail du gardien alors que le héros était bloqué au portail.
    LaunchedEffect(state.chest) {
        if (state.chest == null && ui.chestOpen) vm.closeChest()
    }

    BackHandler(enabled = backAction != BackAction.None && !capsuleVisible) {
        when (backAction) {
            // Une seule source d'ordre : la dernière couche bloquante de la
            // pile. Plus de `when` qui peut diverger de l'ordre d'affichage.
            BackAction.ChapterCard -> vm.dismissChapterCard()
            BackAction.GuardianVictory -> vm.dismissGuardianVictory()
            BackAction.BiomeSplash -> vm.dismissBiomeSplash()
            BackAction.HuntResult -> vm.dismissHuntResult()
            BackAction.HuntAbandon -> vm.cancelHuntAbandon()
            BackAction.Resume -> vm.skipResumeWait()
            BackAction.Onboarding -> vm.onOnboardingBack()
            BackAction.PostUpdate -> vm.dismissPostUpdate()
            BackAction.Update -> vm.dismissUpdate()
            BackAction.ImportPreview -> vm.cancelImport()
            BackAction.OfflineReport -> vm.dismissOfflineReport()
            BackAction.SpecialOutcome -> vm.dismissSpecialOutcome()
            BackAction.Special -> vm.resolveSpecial(false)
            BackAction.Inventory -> vm.closeInventory()
            BackAction.Upgrades -> vm.closeUpgrades()
            BackAction.Journal -> vm.closeJournal()
            BackAction.StashItemDetail -> vm.dismissStashItem()
            BackAction.ItemDetail -> vm.dismissItem()
            BackAction.Chest -> vm.closeChest()
            BackAction.EndingPreview -> vm.closeEndingPreview()
            BackAction.EndingReplay -> vm.closeEndingReplay()
            BackAction.Ending -> vm.dismissEnding()
            BackAction.Hunt -> vm.requestHuntAbandon()
            BackAction.Camp -> vm.closeCamp()
            BackAction.Codex -> vm.closeCodex()
            BackAction.Achievements -> vm.closeAchievements()
            BackAction.Oaths -> vm.closeOaths()
            BackAction.Garmin -> vm.backFromSettings()
            BackAction.Preferences -> vm.closePreferences()
            BackAction.Gate -> {
                val now = System.currentTimeMillis()
                if (now - gateBackAt in 0L..2_000L) {
                    gateBackAt = 0L
                    activity?.finish()
                } else {
                    gateBackAt = now
                    vm.gateBackHint()
                }
            }
            BackAction.None -> Unit
        }
    }
    BackHandler(enabled = ui.showOnboardingInvitation && !capsuleVisible) {
        vm.dismissOnboardingInvitation()
    }
    BackHandler(enabled = capsuleVisible) {
        vm.acknowledgeCapsule()
    }

    MarcheTheme(fontScale = ui.textScale) {
        // La taille du widget suit le réglage : on le rafraîchit dès qu'il change.
        val widgetContext = androidx.compose.ui.platform.LocalContext.current
        LaunchedEffect(ui.textScale) {
            com.brunothesatellite.idlesteprpg.widget.MarcheWidgetProvider
                .updateAll(widgetContext)
        }
        androidx.compose.foundation.layout.Box(Modifier.fillMaxSize().background(Ink)) {
            BoxWithConstraints(Modifier.fillMaxSize()) {
                val wide = maxWidth >= 620.dp || maxWidth > maxHeight
                if (wide) {
                    Row(
                        Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                            .navigationBarsPadding()
                    ) {
                        Scene(
                            state = state,
                            onCamp = vm::openCamp,
                            onChest = vm::openChest,
                            onConsumables = { openInventory(InventorySection.Consumables) },
                            onCastSpell = vm::castSpell,
                            onSync = vm::syncNow,
                            onTogglePause = vm::togglePause,
                            connected = ui.connected,
                            syncing = ui.syncing,
                            lastSync = ui.lastSync,
                            lastError = ui.lastError,
                            reducedMotion = ui.reducedMotion,
                            vibrations = ui.vibrations,
                            paused = ui.paused,
                            modifier = Modifier.weight(0.58f).fillMaxHeight()
                        )
                        Dashboard(
                            state = state,
                            ui = ui,
                            activeTab = activeTab,
                            onSync = { vm.syncNow() },
                            onOpenSettings = vm::openSettings,
                            onOpenCamp = vm::openCamp,
                            onOpenJournal = vm::openJournal,
                            onOpenPreferences = vm::openPreferences,
                            onBuyUpgrade = vm::buyUpgrade,
                            onSelectItem = vm::selectItem,
                            onSellCommons = vm::sellCommons,
                            onEquipBest = vm::equipBest,
                            onWithdrawStash = vm::withdrawStash,
                            onWithdrawStashItem = vm::withdrawStashItem,
                            onSelectStashItem = vm::selectStashItem,
                            onFuseDuplicates = vm::fuseDuplicates,
                            onPurgeStash = vm::purgeStash,
                            onCleanSetDuplicates = vm::cleanSetDuplicates,
                            onUseConsumable = vm::useConsumable,
                            onToggleFarm = vm::setHoldFloor,
                            onOpenCodex = vm::openCodex,
                            onOpenAchievements = vm::openAchievements,
                            onSelectTab = { selectTab(it) },
                            inventoryState = inventoryState,
                            onOpenInventoryFullscreen = { section -> openInventory(section) },
                            modifier = Modifier.weight(0.42f).fillMaxHeight()
                        )
                    }
                } else {
                    Column(
                        Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                            .navigationBarsPadding()
                    ) {
                        val effectiveFontScale = LocalDensity.current.fontScale
                        val sceneWeight = when {
                            effectiveFontScale >= 2f -> 0.54f
                            effectiveFontScale > 1.6f -> 0.50f
                            else -> 0.46f
                        }
                        Scene(
                            state = state,
                            onCamp = vm::openCamp,
                            onChest = vm::openChest,
                            onConsumables = { openInventory(InventorySection.Consumables) },
                            onCastSpell = vm::castSpell,
                            onSync = vm::syncNow,
                            onTogglePause = vm::togglePause,
                            connected = ui.connected,
                            syncing = ui.syncing,
                            lastSync = ui.lastSync,
                            lastError = ui.lastError,
                            reducedMotion = ui.reducedMotion,
                            vibrations = ui.vibrations,
                            paused = ui.paused,
                            modifier = Modifier.weight(sceneWeight)
                        )
                        Dashboard(
                            state = state,
                            ui = ui,
                            activeTab = activeTab,
                            onSync = { vm.syncNow() },
                            onOpenSettings = vm::openSettings,
                            onOpenCamp = vm::openCamp,
                            onOpenJournal = vm::openJournal,
                            onOpenPreferences = vm::openPreferences,
                            onBuyUpgrade = vm::buyUpgrade,
                            onSelectItem = vm::selectItem,
                            onSellCommons = vm::sellCommons,
                            onEquipBest = vm::equipBest,
                            onWithdrawStash = vm::withdrawStash,
                            onWithdrawStashItem = vm::withdrawStashItem,
                            onSelectStashItem = vm::selectStashItem,
                            onFuseDuplicates = vm::fuseDuplicates,
                            onPurgeStash = vm::purgeStash,
                            onCleanSetDuplicates = vm::cleanSetDuplicates,
                            onUseConsumable = vm::useConsumable,
                            onToggleFarm = vm::setHoldFloor,
                            onOpenCodex = vm::openCodex,
                            onOpenAchievements = vm::openAchievements,
                            onSelectTab = { selectTab(it) },
                            inventoryState = inventoryState,
                            onOpenInventoryFullscreen = { section -> openInventory(section) },
                            modifier = Modifier.weight(1f - sceneWeight)
                        )
                    }
                }
            }

            layers.forEach { route ->
                key(route.kind) {
                    when (route) {
                        Route.DayBanner -> ui.dayBanner?.let { banner ->
                            DayBanner(
                                text = banner,
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .statusBarsPadding()
                                    .padding(top = 10.dp)
                            )
                        }

                        Route.Preferences -> SettingsOverlay(
                            vm = vm,
                            ui = ui,
                            state = state,
                            onClose = vm::closePreferences
                        )

                        Route.Garmin -> GarminScreen(
                            vm = vm,
                            ui = ui,
                            onClose = vm::closeSettings
                        )

                        Route.Codex -> CodexOverlay(
                            state = state,
                            onClose = vm::closeCodex,
                            onHunt = { mob -> vm.startHunt(mob.id) }
                        )

                        Route.Achievements -> AchievementsOverlay(
                            state = state,
                            onClose = vm::closeAchievements,
                            frozen = when {
                                ui.nav.has(RouteKind.EndingReplay) -> state.endingSnapshot
                                ui.nav.has(RouteKind.EndingPreview) ->
                                    EndingSnapshotBuilder.build(endingPreviewState(state))
                                else -> null
                            }
                        )

                        Route.Oaths -> {
                            val snapshot = when {
                                ui.nav.has(RouteKind.EndingPreview) ->
                                    EndingSnapshotBuilder.build(endingPreviewState(state))
                                state.endingSnapshot != null -> state.endingSnapshot!!
                                else -> EndingSnapshotBuilder.build(state)
                            }
                            OathsOverlay(snapshot = snapshot, onClose = vm::closeOaths)
                        }

                        Route.Camp -> CampOverlay(
                            state = state,
                            onRest = vm::rest,
                            onShard = vm::shardHeal,
                            onFreeRest = vm::freeRest,
                            onWithdrawStash = { vm.withdrawStash() },
                            onOpenJournal = { vm.openJournal(keepCamp = true) },
                            onOpenInventory = {
                                openInventory(InventorySection.Equipment, keepCamp = true)
                            },
                            onOpenConsumables = {
                                openInventory(InventorySection.Consumables, keepCamp = true)
                            },
                            onOpenUpgrades = { vm.openUpgrades(keepCamp = true) },
                            onBuyConsumable = vm::buyCampConsumable,
                            onRespec = vm::respecCamp,
                            onStartAnnex = vm::startAnnex,
                            onHuntPrey = vm::huntDailyPrey,
                            onResume = vm::closeCamp,
                            reducedMotion = ui.reducedMotion
                        )

                        Route.Gate -> if (state.pendingBoss != null) {
                            GuardianGateDialog(
                                state = state,
                                onEngage = vm::engageBoss,
                                onEngageAndAdvance = vm::engageBossAndAdvance,
                                onFarm = vm::farmFromGate,
                                onCamp = vm::openCamp,
                                onReroll = vm::rerollBossModifier
                            )
                        }

                        Route.Ending -> EndingOverlay(
                            state = state,
                            onContinue = vm::dismissEnding,
                            reducedMotion = ui.reducedMotion,
                            onOpenAchievements = vm::openAchievements,
                            onOpenOaths = vm::openOaths
                        )

                        Route.EndingPreview -> EndingOverlay(
                            state = endingPreviewState(state),
                            onContinue = vm::closeEndingPreview,
                            reducedMotion = ui.reducedMotion,
                            onOpenAchievements = vm::openAchievements,
                            onOpenOaths = vm::openOaths,
                            forceLive = true
                        )

                        Route.EndingReplay -> state.endingSnapshot?.let { snapshot ->
                            EndingOverlay(
                                state = state,
                                frozen = snapshot,
                                replay = true,
                                onContinue = vm::closeEndingReplay,
                                reducedMotion = ui.reducedMotion,
                                onOpenAchievements = vm::openAchievements,
                                onOpenOaths = vm::openOaths
                            )
                        }

                        Route.Chest -> state.chest?.let { chest ->
                            ChestDialog(
                                chest = chest,
                                state = state,
                                onForce = vm::forceChest,
                                onStop = vm::stopForcing,
                                onDismiss = vm::closeChest,
                                capsule = chestDialogCapsule,
                                onAcknowledgeCapsule = vm::acknowledgeCapsule
                            )
                        }

                        is Route.ItemDetail -> ItemDialog(
                            item = route.item,
                            state = state,
                            onDismiss = vm::dismissItem,
                            onEquip = { vm.equip(route.item) },
                            onSell = { vm.sell(route.item) },
                            onToggleLock = { vm.toggleLock(route.item) },
                            onFuse = { vm.fuse(route.item) },
                            onIdentify = { vm.identifyItem(route.item) },
                            onReroll = { vm.rerollEffect(route.item) },
                            onUpgrade = { vm.upgradeItem(route.item) },
                            onDismantle = { vm.dismantleItem(route.item) },
                            onSendToStash = { vm.sendToStash(route.item) },
                            capsule = itemDialogCapsule,
                            onAcknowledgeCapsule = vm::acknowledgeCapsule
                        )

                        is Route.StashItemDetail -> StashItemDialog(
                            item = route.item,
                            state = state,
                            onDismiss = vm::dismissStashItem,
                            onTake = { vm.withdrawStashItem(route.item) },
                            onSell = { vm.sellStashItem(route.item) },
                            onDismantle = { vm.dismantleStashItem(route.item) }
                        )

                        Route.Journal -> JournalOverlay(
                            journal = state.journal,
                            legend = state.legend,
                            bestiary = state.bestiary,
                            onClose = vm::closeJournal
                        )

                        Route.Inventory -> InventoryOverlay(
                            state = state,
                            inventoryState = inventoryState,
                            onUseConsumable = vm::useConsumable,
                            onSelectItem = vm::selectItem,
                            onSellCommons = vm::sellCommons,
                            onEquipBest = vm::equipBest,
                            onWithdrawStash = vm::withdrawStash,
                            onWithdrawStashItem = vm::withdrawStashItem,
                            onSelectStashItem = vm::selectStashItem,
                            onFuseDuplicates = vm::fuseDuplicates,
                            onPurgeStash = vm::purgeStash,
                            onCleanSetDuplicates = vm::cleanSetDuplicates,
                            onClose = vm::closeInventory
                        )

                        Route.Upgrades -> UpgradesOverlay(
                            state = state,
                            ui = ui,
                            onBuyUpgrade = vm::buyUpgrade,
                            onClose = vm::closeUpgrades
                        )

                        Route.Special -> state.special?.let { special ->
                            SpecialDialog(
                                special = special,
                                state = state,
                                onAccept = { vm.resolveSpecial(true) },
                                onDecline = { vm.resolveSpecial(false) }
                            )
                        }

                        is Route.SpecialResult -> SpecialResultDialog(
                            outcome = route.outcome,
                            onDismiss = vm::dismissSpecialOutcome
                        )

                        Route.OfflineReport -> state.offlineReport
                            ?.takeIf { it.acknowledgedAt == 0L }
                            ?.let { report ->
                                OfflineOverlay(
                                    report = report,
                                    pendingSync = ui.resumePendingFetch,
                                    onDismiss = vm::dismissOfflineReport,
                                    onOpenJournal = {
                                        vm.dismissOfflineReport()
                                        vm.openJournal()
                                    }
                                )
                            }

                        is Route.ImportPreview -> ImportPreviewDialog(
                            summary = route.summary,
                            onConfirm = vm::confirmImport,
                            onCancel = vm::cancelImport
                        )

                        is Route.Update -> if (!BuildConfig.PLAY_DISTRIBUTION) {
                            UpdateDialog(
                                info = route.info,
                                currentVersion = BuildConfig.VERSION_NAME,
                                downloading = ui.updateDownloading,
                                progress = ui.updateProgress,
                                error = ui.updateError,
                                onInstall = vm::installUpdate,
                                onLater = vm::dismissUpdate,
                                onRelease = { vm.openRelease(route.info.releaseUrl) }
                            )
                        }

                        is Route.PostUpdate -> if (!BuildConfig.PLAY_DISTRIBUTION) {
                            PostUpdateDialog(
                                tag = route.tag,
                                onOpenRelease = vm::openPostUpdateRelease,
                                onDismiss = vm::dismissPostUpdate
                            )
                        }

                        Route.Onboarding -> OnboardingOverlay(
                            step = ui.onboardingStep,
                            revision = ui.onboardingRevision,
                            textScale = ui.textScale,
                            notificationsEnabled = ui.notificationsEnabled,
                            stepSource = ui.stepSource,
                            connected = ui.connected,
                            healthAvailable = ui.healthAvailable,
                            healthPermission = ui.healthPermission,
                            sourceLater = ui.onboardingSourceLater,
                            confirmSkip = ui.onboardingConfirmSkip,
                            onBack = vm::onOnboardingBack,
                            onNext = vm::onOnboardingNext,
                            onSkip = vm::onOnboardingSkip,
                            onCancelSkip = vm::cancelOnboardingSkip,
                            onConfirmSkip = vm::onOnboardingConfirmSkip,
                            onTextScale = vm::setTextScale,
                            onNotifications = vm::setNotificationsEnabled,
                            onConfigureGarmin = {
                                vm.onOnboardingSourceChosen("garmin")
                                vm.openSettings()
                            },
                            onConfigureHealth = {
                                vm.onOnboardingSourceChosen("health")
                                if (!ui.healthPermission) {
                                    healthLauncher.launch(setOf(vm.healthPermissionName()))
                                }
                            },
                            onConfigureLater = vm::onOnboardingSourceLater
                        )

                        is Route.Resume -> ResumeOverlay(
                            resume = route.ui,
                            reducedMotion = ui.reducedMotion,
                            onSkip = vm::skipResumeWait
                        )

                        Route.HuntBanner -> if (state.fight != null) {
                            HuntBanner(
                                mobName = state.fight!!.enemyName,
                                onAbandon = vm::requestHuntAbandon,
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .fillMaxWidth()
                                    .statusBarsPadding()
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }

                        Route.HuntAbandonConfirm -> AppDialog(
                            onDismissRequest = vm::cancelHuntAbandon
                        ) {
                            Box(Modifier.fillMaxWidth().padding(20.dp)) {
                                DialogFrame(
                                    contentPadding = 18.dp,
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        stringResource(R.string.codex_hunt_abandon_title),
                                        fontFamily = Press,
                                        fontSize = 9.sp,
                                        color = GoldLight
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        stringResource(R.string.codex_hunt_abandon_text),
                                        fontSize = 8.sp,
                                        lineHeight = 12.sp,
                                        color = Parchment,
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                    )
                                    Spacer(Modifier.height(14.dp))
                                    GoldButton(
                                        stringResource(R.string.codex_hunt_abandon_yes),
                                        Modifier.fillMaxWidth()
                                    ) {
                                        vm.abandonHunt()
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    GoldButton(
                                        stringResource(R.string.codex_hunt_abandon_no),
                                        Modifier.fillMaxWidth()
                                    ) { vm.cancelHuntAbandon() }
                                }
                            }
                        }

                        Route.HuntResult -> state.huntResult?.let { result ->
                            HuntResultDialog(
                                result = result,
                                onContinue = vm::dismissHuntResult,
                                onOpenCodex = {
                                    vm.dismissHuntResult()
                                    vm.openCodex()
                                },
                                onHeal = {
                                    vm.dismissHuntResult()
                                    openInventory(InventorySection.Consumables)
                                }
                            )
                        }

                        is Route.BiomeSplash -> BiomeSplashOverlay(
                            splash = route.splash,
                            reducedMotion = ui.reducedMotion,
                            onDone = vm::dismissBiomeSplash
                        )

                        is Route.ChapterCard -> ChapterCardOverlay(
                            card = route.card,
                            reducedMotion = ui.reducedMotion,
                            onDone = vm::dismissChapterCard
                        )

                        is Route.GuardianVictory -> GuardianVictoryOverlay(
                            summary = route.summary,
                            reducedMotion = ui.reducedMotion,
                            onDismiss = vm::dismissGuardianVictory
                        )
                    }
                }
            }
            if (ui.showOnboardingInvitation) {
                OnboardingInvitationDialog(
                    onReview = vm::acceptOnboardingInvitation,
                    onLater = vm::dismissOnboardingInvitation
                )
            }
            if (capsuleVisible) {
                CapsuleOverlay(
                    capsule = ui.activeCapsule,
                    onAcknowledge = vm::acknowledgeCapsule
                )
            }
        }
    }
}


