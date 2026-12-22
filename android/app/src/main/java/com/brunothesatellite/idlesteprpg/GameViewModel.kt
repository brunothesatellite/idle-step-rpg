package com.brunothesatellite.idlesteprpg

import android.content.Intent
import android.net.Uri
import android.os.SystemClock
import android.provider.Settings
import androidx.annotation.StringRes
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.brunothesatellite.idlesteprpg.audio.MusicPackState
import com.brunothesatellite.idlesteprpg.audio.MusicSourceStatus
import com.brunothesatellite.idlesteprpg.audio.SoundFx
import com.brunothesatellite.idlesteprpg.data.CapsuleId
import com.brunothesatellite.idlesteprpg.data.OnboardingStep
import com.brunothesatellite.idlesteprpg.data.SaveSummary
import com.brunothesatellite.idlesteprpg.data.TEXT_SCALE_MAX
import com.brunothesatellite.idlesteprpg.data.TEXT_SCALE_MIN
import com.brunothesatellite.idlesteprpg.engine.Achievements
import com.brunothesatellite.idlesteprpg.engine.ForgeOutcome
import com.brunothesatellite.idlesteprpg.engine.GameEngine
import com.brunothesatellite.idlesteprpg.engine.GameState
import com.brunothesatellite.idlesteprpg.engine.Item
import com.brunothesatellite.idlesteprpg.engine.SetDuplicatesPreview
import com.brunothesatellite.idlesteprpg.engine.StashFusionPreview
import com.brunothesatellite.idlesteprpg.engine.StashPurgePreview
import com.brunothesatellite.idlesteprpg.engine.bossFor
import com.brunothesatellite.idlesteprpg.engine.MAX_SHARDS
import android.annotation.SuppressLint
import android.os.VibrationEffect
import android.os.Vibrator
import com.brunothesatellite.idlesteprpg.engine.SpecialOutcome
import com.brunothesatellite.idlesteprpg.engine.Upgrades
import com.brunothesatellite.idlesteprpg.engine.allMobTemplates
import com.brunothesatellite.idlesteprpg.engine.biomeKeyFor
import com.brunothesatellite.idlesteprpg.engine.isMobDiscovered
import com.brunothesatellite.idlesteprpg.engine.musicKeyFor
import com.brunothesatellite.idlesteprpg.notify.GameNotifications
import com.brunothesatellite.idlesteprpg.steps.StepFetch
import com.brunothesatellite.idlesteprpg.steps.StepSourceType
import com.brunothesatellite.idlesteprpg.ui.AppLocale
import com.brunothesatellite.idlesteprpg.ui.formatInt
import com.brunothesatellite.idlesteprpg.ui.formatLong
import com.brunothesatellite.idlesteprpg.ui.itemName
import com.brunothesatellite.idlesteprpg.ui.sourceLabel
import com.brunothesatellite.idlesteprpg.ui.translateText
import com.brunothesatellite.idlesteprpg.update.UpdateChecker
import com.brunothesatellite.idlesteprpg.update.UpdateInfo
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.time.Instant
import java.time.LocalDate

/** Durée minimale d'absence avant de lancer la simulation de reprise. */
private const val RESUME_SIM_MIN_MS = 2L * 60L * 1000L

/** Budget d'attente de la synchro sur l'écran de reprise. */
private const val RESUME_SYNC_BUDGET_MS = 3_000L

/** Au-delà, un import tardif est abandonné plutôt que d'attendre indéfiniment. */
private const val RESUME_LATE_SYNC_MAX_MS = 60_000L

/** Plage haute des séquences des popups purement UI (splash, carte de chapitre). */
private const val UI_EVENT_SEQ_BASE = 1L shl 60

/** Boss qui reçoivent une carte de première rencontre. */
private val NAMED_BOSS_CARDS = setOf(
    "Mère des Abysses",
    "Héraut du Trône",
    "Vice-roi déchu",
    "Asmodée"
)

/** Étape affichée par l'écran de reprise. */
enum class ResumePhase { SIMULATING, SYNCING }

data class ResumeUi(
    val startedAt: Long,
    val phase: ResumePhase,
    val sourceLabel: String
)

/** Écran de chapitre affiché à l'entrée d'un biome. */
data class BiomeSplashUi(
    val biomeKey: String,
    /** Vrai pour le tout premier biome d'une nouvelle partie. */
    val first: Boolean = false,
    /** Ordre d'apparition parmi les popups d'evenement. */
    val seq: Long = 0L
)

/** Carte narrative : acte, boss, cap du 100 ou ouverture du chapitre II. */
enum class ChapterCardKind { ACT, BOSS, CAP, CHAPTER_TWO }

data class ChapterCardUi(
    val id: String,
    val kind: ChapterCardKind,
    val act: Int = 0,
    val bossName: String = "",
    val bossIcon: String = "",
    val bossFloor: Int = 0,
    /** Ordre d'apparition parmi les popups d'evenement. */
    val seq: Long = 0L
)

data class UiState(
    /** Pile des écrans et dialogues ouverts par l'UI. */
    val nav: NavState = NavState(),
    val paused: Boolean = false,
    val syncing: Boolean = false,
    val connected: Boolean = false,
    val keyExpiry: LocalDate? = null,
    val tokenExpiry: Instant? = null,
    val lastSync: Long = 0L,
    val lastError: String = "",
    val lastAdded: Int = 0,
    val stepSource: String = "garmin",
    val healthAvailable: Boolean = false,
    val healthPermission: Boolean = false,
    val stepStatus: String = "",
    val textScale: Float = 1.6f,
    val reducedMotion: Boolean = false,
    val vibrations: Boolean = true,
    val notificationsEnabled: Boolean = true,
    val notifyBoss: Boolean = true,
    val notifyLevel: Boolean = true,
    val notifyOaths: Boolean = true,
    val notifyChest: Boolean = true,
    val notifyKey: Boolean = true,
    val notifySync: Boolean = false,
    val notifySpecial: Boolean = true,
    val notifyBossWaiting: Boolean = true,
    val quietHours: Boolean = false,
    val autoSellCommons: Boolean = false,
    val autoOptimize: Boolean = false,
    val autoOpenChests: Boolean = true,
    val autoHeal: Boolean = true,
    val offlineMode: String = "percent",
    val offlinePercent: Int = 30,
    val offlineMaxSteps: Int = 1_000,
    val onboardingDone: Boolean = true,
    /** vrai pendant une revision demandee depuis l'Aide ou l'invitation */
    val onboardingRevision: Boolean = false,
    val onboardingStep: Int = 1,
    val onboardingSourceLater: Boolean = false,
    val showOnboardingInvitation: Boolean = false,
    val onboardingConfirmSkip: Boolean = false,
    val activeCapsule: CapsuleId? = null,
    val soundsEnabled: Boolean = true,
    val soundVolume: Float = 0.6f,
    val musicEnabled: Boolean = true,
    val musicVolume: Float = 0.30f,
    val musicStatus: MusicSourceStatus = MusicSourceStatus(MusicPackState.READY),
    val syncLog: List<String> = emptyList(),
    val dayBanner: String? = null,
    val autoUpdateCheck: Boolean = true,
    val lastUpdateCheckAt: Long = 0L,
    val updateChecking: Boolean = false,
    val updateDownloading: Boolean = false,
    val updateProgress: Float = 0f,
    val updateError: String? = null,
    val resumePendingFetch: Boolean = false
) {

    // Vues compatibles sur la pile : les écrans lisent `ui.prefsOpen` sans
    // connaître le détail de l'implémentation de [NavState].
    val prefsOpen: Boolean get() = nav.has(RouteKind.Preferences)
    val settingsOpen: Boolean get() = nav.has(RouteKind.Garmin)
    val campOpen: Boolean get() = nav.has(RouteKind.Camp)
    val codexOpen: Boolean get() = nav.has(RouteKind.Codex)
    val achievementsOpen: Boolean get() = nav.has(RouteKind.Achievements)
    val oathsOpen: Boolean get() = nav.has(RouteKind.Oaths)
    val endingReplay: Boolean get() = nav.has(RouteKind.EndingReplay)
    val journalOpen: Boolean get() = nav.has(RouteKind.Journal)
    val inventoryOpen: Boolean get() = nav.has(RouteKind.Inventory)
    val chestOpen: Boolean get() = nav.has(RouteKind.Chest)
    val endingPreview: Boolean get() = nav.has(RouteKind.EndingPreview)

    val selectedItem: Item? get() = nav.find<Route.ItemDetail>()?.item
    val selectedStashItem: Item? get() = nav.find<Route.StashItemDetail>()?.item
    val pendingImport: SaveSummary? get() = nav.find<Route.ImportPreview>()?.summary
    val specialOutcome: SpecialOutcome? get() = nav.find<Route.SpecialResult>()?.outcome
    val availableUpdate: UpdateInfo? get() = nav.find<Route.Update>()?.info
    val postUpdateTag: String? get() = nav.find<Route.PostUpdate>()?.tag
    val postUpdateUrl: String? get() = nav.find<Route.PostUpdate>()?.url
    val biomeSplash: BiomeSplashUi? get() = nav.find<Route.BiomeSplash>()?.splash
    val chapterCard: ChapterCardUi? get() = nav.find<Route.ChapterCard>()?.card
    val resume: ResumeUi? get() = nav.find<Route.Resume>()?.ui
}

class GameViewModel(private val container: AppContainer) : ViewModel() {

    val game = container.gameRepository.state

    private val _ui = MutableStateFlow(UiState())
    val ui: StateFlow<UiState> = _ui.asStateFlow()

    private val _toasts = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toasts: SharedFlow<String> = _toasts.asSharedFlow()

    @Volatile private var visible = false
    private var resuming = false
    private var resumeActive = false
    @Volatile private var resumeSkipRequested = false
    private var pendingImportText: String? = null
    private var lastKnownDay: String = ""
    private var lastBiomeKey: String = ""
    private var lastMusicKey: String = ""
    private val chapterCardsHandled = mutableSetOf<String>()
    private var uiEventSeq = 0L
    private var lastAutosaveAt: Long = 0L
    private var lastSavedFloor: Int = -1
    private var lastSavedLevel: Int = -1
    private var autosaving: Boolean = false
    private var biomeSplashJob: Job? = null
    /** La pression a ete vue en combat (cache de compatibilite, drainee par la file). */
    private var pressureCapsulePending = false
    private val capsuleQueue = ArrayDeque<CapsuleId>()
    private var deferredCapsuleAction: Pair<CapsuleId, DeferredCapsuleAction>? = null

    private sealed interface DeferredCapsuleAction {
        data class SendToStash(val item: Item) : DeferredCapsuleAction
        data class StartHunt(val mobId: String) : DeferredCapsuleAction
    }

    private fun onboardingBusy(): Boolean =
        _ui.value.onboardingRevision || !_ui.value.onboardingDone

    private fun nextUiEventSeq(): Long {
        uiEventSeq += 1L
        return UI_EVENT_SEQ_BASE + uiEventSeq
    }

    init {
        if (!container.settings.onboardingDone && container.settings.onboardingRevision) {
            container.settings.onboardingRevision = false
        }
        val oldSaveWithoutInvitation = container.settings.onboardingDone &&
            !container.settings.onboardingRevision &&
            !container.settings.onboardingInvitationSeen
        _ui.update {
            it.copy(
                textScale = container.settings.textScale,
                reducedMotion = container.settings.reducedMotion,
                vibrations = container.settings.vibrations,
                notificationsEnabled = container.settings.notificationsEnabled,
                notifyBoss = container.settings.notifyBoss,
                notifyLevel = container.settings.notifyLevel,
                notifyOaths = container.settings.notifyOaths,
                notifyChest = container.settings.notifyChest,
                notifyKey = container.settings.notifyKey,
                notifySync = container.settings.notifySync,
                notifySpecial = container.settings.notifySpecial,
                notifyBossWaiting = container.settings.notifyBossWaiting,
                quietHours = container.settings.quietHours,
                autoSellCommons = container.settings.autoSellCommons,
                autoOptimize = container.settings.autoOptimize,
                autoOpenChests = container.settings.autoOpenChests,
                autoHeal = container.settings.autoHeal,
                offlineMode = container.settings.offlineMode,
                offlinePercent = container.settings.offlinePercent,
                offlineMaxSteps = container.settings.offlineMaxSteps,
                onboardingDone = container.settings.onboardingDone,
                onboardingRevision = container.settings.onboardingDone &&
                    container.settings.onboardingRevision,
                onboardingStep = container.settings.onboardingStep,
                onboardingSourceLater = container.settings.onboardingSourceLater,
                showOnboardingInvitation = oldSaveWithoutInvitation,
                soundsEnabled = container.settings.soundsEnabled,
                soundVolume = container.settings.soundVolume,
                musicEnabled = container.settings.musicEnabled,
                musicVolume = container.settings.musicVolume,
                autoUpdateCheck = container.settings.autoUpdateCheck,
                lastUpdateCheckAt = container.settings.lastUpdateCheckAt,
                stepSource = container.stepRepository.current().id,
                healthAvailable = container.stepRepository.healthAvailable(),
                healthPermission = container.stepRepository.healthPermission(),
                stepStatus = container.stepRepository.statusLine()
            )
        }
        lastKnownDay = game.value.day
        lastBiomeKey = biomeKeyFor(game.value.floor)
        lastMusicKey = musicKeyFor(game.value.floor)
        lastSavedFloor = game.value.floor
        lastSavedLevel = game.value.level
        container.ambientMusic.setBiome(lastMusicKey)
        refreshGarmin()
        viewModelScope.launch {
            while (isActive) {
                drainCapsuleQueue()
                val reportOpen = game.value.offlineReport?.let { it.acknowledgedAt == 0L } == true
                var stepMs = 500L
                val uiNow = _ui.value
                // Combat sauvegarde deja sous pression : on traite l'evenement
                // des la premiere boucle (la capsule n'a pas ete validee).
                game.value.fight?.let { fight ->
                    if (fight.isBoss && !fight.farm && fight.pressureTriggered) {
                        onPressureTriggered()
                    }
                }
                val uiAfterDrain = _ui.value
                if (visible && !resuming && !uiAfterDrain.paused &&
                    uiAfterDrain.activeCapsule == null &&
                    uiAfterDrain.biomeSplash == null &&
                    uiAfterDrain.chapterCard == null && uiAfterDrain.onboardingDone &&
                    !uiAfterDrain.onboardingRevision &&
                    !uiAfterDrain.nav.hasGameScreens() && !reportOpen &&
                    game.value.guardianVictoryQueue.isEmpty() &&
                    !game.value.endingPending
                ) {
                    val snapshot = game.value
                    val beforeFight = snapshot.fight
                    // Cadence adaptative : 10 Hz quand quelque chose peut bouger,
                    // 2 Hz au repos (réserve vide, pas de combat ni de rencontre).
                    val busy = snapshot.stepBank > 0.0 ||
                        snapshot.fight != null ||
                        snapshot.special != null
                    stepMs = if (busy) 100L else 500L
                    val chestsBefore = snapshot.chestsOpened
                    container.gameRepository.tick(stepMs.toDouble())
                    val afterTick = game.value
                    if (game.value.chestsOpened > chestsBefore) {
                        _toasts.tryEmit(
                            tr(R.string.toast_chest_open, formatInt(game.value.chestFlashGold))
                        )
                    }
                    val afterFight = afterTick.fight
                    if (afterFight != null && afterFight.isBoss && !afterFight.farm &&
                        afterFight.pressureTriggered && beforeFight?.pressureTriggered != true
                    ) {
                        onPressureTriggered()
                    } else if (afterFight == null && beforeFight != null &&
                        beforeFight.isBoss && !beforeFight.farm &&
                        !beforeFight.pressureTriggered &&
                        beforeFight.enemyHp <
                        beforeFight.enemyMaxHp * com.brunothesatellite.idlesteprpg.engine.Balance.Target.BOSS_PRESSURE_THRESHOLD
                    ) {
                        // Pression et mort du gardien dans le meme tick : repli non modal.
                        onPressureTriggered(combatStillActive = false)
                    } else if (beforeFight == null && afterFight != null) {
                        // Première entrée en combat : SORTS n'est retenue que pour un combat de gardien confirmé.
                        maybeInterruptForSpellsCapsule()
                    }
                    // Sauvegarde périodique pendant le jeu : une mise à jour d'APK
                    // tue le processus sans onPause, et sans elle on pouvait perdre
                    // toute la session (gardien battu, palier, butin). On sauvegarde
                    // aussi immédiatement sur changement de palier ou de niveau.
                    val now = System.currentTimeMillis()
                    val after = game.value
                    val milestone = after.floor != lastSavedFloor || after.level != lastSavedLevel
                    if (!autosaving && (milestone || now - lastAutosaveAt >= 30_000L)) {
                        autosaving = true
                        lastAutosaveAt = now
                        lastSavedFloor = after.floor
                        lastSavedLevel = after.level
                        viewModelScope.launch {
                            try {
                                container.gameRepository.save()
                            } finally {
                                autosaving = false
                            }
                        }
                    }
                }
                val today = game.value.day
                if (lastKnownDay.isNotBlank() && today.isNotBlank() && today != lastKnownDay) {
                    _ui.update { it.copy(dayBanner = tr(R.string.toast_new_day)) }
                    viewModelScope.launch {
                        delay(6_000)
                        _ui.update { it.copy(dayBanner = null) }
                    }
                }
                lastKnownDay = today
                val currentMusic = musicKeyFor(game.value.floor)
                if (currentMusic != lastMusicKey) {
                    lastMusicKey = currentMusic
                    container.ambientMusic.setBiome(currentMusic)
                }
                val currentBiome = biomeKeyFor(game.value.floor)
                if (currentBiome != lastBiomeKey) {
                    lastBiomeKey = currentBiome
                    queueBiomeSplash(currentBiome)
                }
                maybeQueueChapterCard()
                delay(stepMs)
            }
        }
        viewModelScope.launch {
            // Horodatage d'activité : en mémoire seulement, sans sauvegarde JSON.
            while (isActive) {
                delay(30_000)
                if (visible) container.gameRepository.touchActive()
            }
        }
        viewModelScope.launch {
            delay(2_500)
            if (_ui.value.onboardingDone && !_ui.value.onboardingRevision) maybeCheckForUpdates()
        }
        viewModelScope.launch {
            container.musicSource.status.collect { status ->
                _ui.update { it.copy(musicStatus = status) }
            }
        }
        viewModelScope.launch {
            container.gameRepository.achievements.collect { ids ->
                if (ids.isEmpty()) return@collect
                if (ids.size == 1) {
                    val title = Achievements.title(ids.first(), AppLocale.current.language)
                    _toasts.tryEmit(tr(R.string.toast_achievement_unlocked, title))
                } else {
                    _toasts.tryEmit(tr(R.string.toast_achievements_unlocked, ids.size))
                }
            }
        }
        checkPendingRelease()
    }

    fun onAppResume() {
        refreshGarmin()
        checkPendingRelease()
        maybeCheckForUpdates()
        if (onboardingBusy()) container.ambientMusic.onPause() else container.ambientMusic.onResume()

        val now = System.currentTimeMillis()
        val lastActive = game.value.lastActiveAt
        val elapsed = if (lastActive > 0L) {
            (now - lastActive).coerceIn(0L, 7L * 24L * 60L * 60L * 1000L)
        } else {
            0L
        }

        visible = true
        drainCapsuleQueue()
        val state = game.value
        val reportOpen = state.offlineReport?.let { it.acknowledgedAt == 0L } == true
        // Un résumé ou une étape déjà ouverte fige la partie : on ne simule pas
        // par-dessus, et on ne rouvre pas un second écran.
        if (reportOpen || state.mode == "camp" || state.mode == "special" ||
            state.guardianVictoryQueue.isNotEmpty() ||
            _ui.value.activeCapsule != null
        ) {
            viewModelScope.launch { container.gameRepository.markActive() }
            return
        }
        if (resumeActive) return

        val busyOnboarding = onboardingBusy()
        val canSimulate = elapsed >= RESUME_SIM_MIN_MS && !_ui.value.paused &&
            _ui.value.activeCapsule == null &&
            _ui.value.chapterCard == null && !busyOnboarding
        val canSync = _ui.value.onboardingDone && !_ui.value.onboardingRevision && shouldSyncOnResume()

        resumeActive = true
        resumeSkipRequested = false
        resuming = true
        viewModelScope.launch {
            try {
                resumeSession(elapsed, canSimulate, canSync)
            } finally {
                _ui.update { it.copy(nav = it.nav.remove(RouteKind.Resume), syncing = false) }
                resuming = false
                resumeActive = false
                container.gameRepository.markActive()
                refreshGarmin()
            }
        }
    }

    /**
     * Reprise unique : simulation d'absence et import de pas dans le même écran.
     * L'import est attendu au maximum [RESUME_SYNC_BUDGET_MS] ; au-delà (ou si
     * le joueur passe), il est appliqué en arrière-plan sans rouvrir de résumé.
     */
    private suspend fun resumeSession(elapsed: Long, canSimulate: Boolean, canSync: Boolean) {
        val startedAt = SystemClock.elapsedRealtime()
        val sourceLabel = if (container.stepRepository.current() == StepSourceType.HEALTH) {
            tr(R.string.notify_health_connect)
        } else {
            "Garmin"
        }

        if (canSimulate || canSync) {
            _ui.update {
                it.copy(
                    nav = it.nav.push(
                        Route.Resume(
                            ResumeUi(
                                startedAt = startedAt,
                                phase = if (canSimulate) ResumePhase.SIMULATING else ResumePhase.SYNCING,
                                sourceLabel = sourceLabel
                            )
                        )
                    ),
                    resumePendingFetch = false
                )
            }
        }

        // Le téléchargement démarre en parallèle de la simulation. Il ne nourrit
        // pas la simulation : l'absence travaille sur la réserve héritée.
        val fetched = CompletableDeferred<StepFetch?>()
        var fetchJob: Job? = null
        if (canSync) {
            _ui.update { it.copy(syncing = true) }
            fetchJob = viewModelScope.launch {
                val value = runCatching { container.stepRepository.fetch() }.getOrNull()
                fetched.complete(value)
            }
        } else {
            fetched.complete(null)
        }

        if (canSimulate) {
            // La simulation écrit l'état et le résumé d'absence, mais l'écran
            // de reprise reste au-dessus : un seul résumé sera montré.
            container.gameRepository.simulateAbsence(elapsed)
            if (canSync) {
                _ui.update { ui ->
                    val current = ui.resume ?: return@update ui
                    ui.copy(
                        nav = ui.nav.push(Route.Resume(current.copy(phase = ResumePhase.SYNCING)))
                    )
                }
            }
        }

        if (!canSync) return

        // Budget global : 3 s à partir de l'ouverture. Sortie manuelle possible.
        val deadline = startedAt + RESUME_SYNC_BUDGET_MS
        while (!fetched.isCompleted && !resumeSkipRequested &&
            SystemClock.elapsedRealtime() < deadline
        ) {
            delay(50)
        }

        val result = if (fetched.isCompleted) fetched.await() else null
        val abandoned = result == null && !fetched.isCompleted
        if (abandoned) {
            _ui.update { it.copy(resumePendingFetch = true) }
            applyLateFetch(fetched, fetchJob)
        } else if (result != null) {
            val sync = container.stepRepository.apply(result)
            _ui.update {
                it.copy(
                    syncing = false,
                    lastAdded = if (sync.ok) sync.added else it.lastAdded
                )
            }
            // Sans résumé à afficher, un toast évite que les pas importés
            // passent inaperçus (comportement d'avant la fusion des écrans).
            if (sync.ok && sync.added > 0 && game.value.offlineReport == null) {
                _toasts.tryEmit(sync.message)
            }
        }
    }

    /**
     * Import arrivé après la fermeture de l'écran de reprise : il crédite les
     * pas sans rouvrir de résumé, et se contente d'un toast.
     */
    private fun applyLateFetch(fetched: CompletableDeferred<StepFetch?>, fetchJob: Job?) {
        viewModelScope.launch {
            val result = withTimeoutOrNull(RESUME_LATE_SYNC_MAX_MS) { fetched.await() }
            if (result == null) {
                fetchJob?.cancel()
                _ui.update { it.copy(resumePendingFetch = false, syncing = false) }
                return@launch
            }
            val sync = container.stepRepository.apply(result, publishReport = false)
            _ui.update {
                it.copy(
                    resumePendingFetch = false,
                    syncing = false,
                    lastAdded = if (sync.ok) sync.added else it.lastAdded
                )
            }
            if (sync.ok && sync.added > 0) {
                _toasts.tryEmit(tr(R.string.toast_steps_recovered, formatInt(sync.added)))
            }
            refreshGarmin()
        }
    }

    /** Sortie manuelle de l'écran de reprise ; l'import continue en fond. */
    fun skipResumeWait() {
        if (resumeActive) resumeSkipRequested = true
    }

    private fun shouldSyncOnResume(): Boolean {
        val last = _ui.value.lastSync
        return container.stepRepository.canSync() &&
            (last == 0L || System.currentTimeMillis() - last > 2L * 60L * 1000L)
    }

    fun onAppPause() {
        visible = false
        biomeSplashJob?.cancel()
        _ui.update { it.copy(nav = it.nav.remove(RouteKind.BiomeSplash)) }
        container.ambientMusic.onPause()
        viewModelScope.launch {
            // Une Chasse ne survit pas à l'arrière-plan : on rend le sentier en
            // conservant les blessures déjà subies.
            container.gameRepository.mutate { GameEngine.cancelHuntOnPause(it) }
            container.gameRepository.markActive()
            container.gameRepository.refreshWidget()
        }
    }

    fun togglePause() {
        val next = !_ui.value.paused
        _ui.update { it.copy(paused = next) }
        _toasts.tryEmit(if (next) tr(R.string.toast_pause) else tr(R.string.toast_resume))
    }

    /** Ferme le splash de biome et rend la marche. */
    fun dismissBiomeSplash() {
        biomeSplashJob?.cancel()
        _ui.update { it.copy(nav = it.nav.remove(RouteKind.BiomeSplash)) }
        drainCapsuleQueue()
    }

    /** Carte de chapitre due pour l'état courant, ou null. */
    private fun chapterCardFor(state: GameState): ChapterCardUi? {
        val seen = state.chapterCardsSeen + chapterCardsHandled
        if (state.mode == "gate") {
            val boss = bossFor(state.floor)
            val id = "boss:${boss.name}"
            if (boss.name in NAMED_BOSS_CARDS && id !in seen) {
                return ChapterCardUi(
                    id,
                    ChapterCardKind.BOSS,
                    bossName = boss.name,
                    bossIcon = boss.icon,
                    bossFloor = state.floor
                )
            }
        }
        val canNarrate = state.mode == "walk" && state.fight == null &&
            state.special == null && state.hunt == null
        if (!canNarrate) return null
        val act = when {
            state.floor in 71..80 && "act71" !in seen -> 1
            state.floor in 81..90 && "act81" !in seen -> 2
            state.floor in 91..100 && "act91" !in seen -> 3
            else -> 0
        }
        if (act > 0) {
            val id = when (act) {
                1 -> "act71"
                2 -> "act81"
                else -> "act91"
            }
            return ChapterCardUi(id, ChapterCardKind.ACT, act = act)
        }
        if (state.floor in 101..110 && "cap100" !in seen && hasChapterTwoLegend(state)) {
            return ChapterCardUi("cap100", ChapterCardKind.CAP)
        }
        if (state.floor in 101..110 && "chapter2" !in seen && "cap100" in seen) {
            return ChapterCardUi("chapter2", ChapterCardKind.CHAPTER_TWO)
        }
        return null
    }

    private fun hasChapterTwoLegend(state: GameState): Boolean =
        state.legend.any { it.text == "Le Seuil est franchi — Chapitre II" }

    private fun maybeQueueChapterCard() {
        if (!visible || resuming) return
        val ui = _ui.value
        if (!ui.onboardingDone || ui.onboardingRevision || ui.paused || ui.resume != null) return
        if (ui.activeCapsule != null) return
        if (ui.nav.has(RouteKind.ChapterCard) || ui.nav.has(RouteKind.BiomeSplash)) return
        if (ui.nav.hasGameScreens()) return
        if (game.value.offlineReport?.acknowledgedAt == 0L) return
        if (game.value.guardianVictoryQueue.isNotEmpty()) return
        val card = chapterCardFor(game.value) ?: return
        val seq = nextUiEventSeq()
        _ui.update { it.copy(nav = it.nav.push(Route.ChapterCard(card.copy(seq = seq)))) }
    }

    fun dismissChapterCard() {
        val card = _ui.value.nav.find<Route.ChapterCard>()?.card ?: return
        chapterCardsHandled += card.id
        _ui.update { it.copy(nav = it.nav.remove(RouteKind.ChapterCard)) }
        viewModelScope.launch {
            container.gameRepository.mutate {
                it.chapterCardsSeen = it.chapterCardsSeen + card.id
            }
            container.gameRepository.save()
        }
        drainCapsuleQueue()
    }

    /** Affiche le splash après un court délai (pour laisser mourir le gardien). */
    private fun queueBiomeSplash(biomeKey: String, delayMs: Long = 500L) {
        biomeSplashJob?.cancel()
        val seq = nextUiEventSeq()
        biomeSplashJob = viewModelScope.launch {
            if (delayMs > 0L) delay(delayMs)
            while (visible && _ui.value.activeCapsule != null) delay(100)
            if (!visible) return@launch
            _ui.update { it.copy(nav = it.nav.push(Route.BiomeSplash(BiomeSplashUi(biomeKey, seq = seq)))) }
        }
    }

    /** Affiche immédiatement le splash (nouvelle partie, import). */
    private fun showBiomeSplashNow(biomeKey: String, first: Boolean = false) {
        lastBiomeKey = biomeKey
        lastMusicKey = musicKeyFor(game.value.floor)
        container.ambientMusic.setBiome(lastMusicKey)
        biomeSplashJob?.cancel()
        if (!visible) return
        val seq = nextUiEventSeq()
        _ui.update {
            it.copy(nav = it.nav.push(Route.BiomeSplash(BiomeSplashUi(biomeKey, first = first, seq = seq))))
        }
    }

    fun refreshGarmin() {
        _ui.update {
            it.copy(
                connected = container.stepRepository.canSync(),
                keyExpiry = container.stepRepository.keyExpiry(),
                tokenExpiry = container.stepRepository.tokenExpiry(),
                lastSync = container.stepRepository.lastSync(),
                lastError = container.stepRepository.lastError(),
                syncLog = container.stepRepository.syncLog(),
                stepSource = container.stepRepository.current().id,
                healthAvailable = container.stepRepository.healthAvailable(),
                healthPermission = container.stepRepository.healthPermission(),
                stepStatus = container.stepRepository.statusLine()
            )
        }
        container.stepRepository.checkKeyExpiryNotice()
    }

    fun setStepSource(id: String) {
        val type = StepSourceType.fromId(id)
        if (type.id == container.stepRepository.current().id) return
        container.stepRepository.changeSource(type)
        com.brunothesatellite.idlesteprpg.sync.SyncScheduler.schedule(
            container.context,
            requireNetwork = type == StepSourceType.GARMIN
        )
        refreshGarmin()
        _toasts.tryEmit(
            tr(R.string.toast_source_changed, sourceLabel(container.context.resources, type.id))
        )
        if (container.stepRepository.canSync()) syncNow(silent = true)
    }

    fun healthPermissionName(): String = container.stepRepository.healthPermissionRequest()

    fun onHealthPermissionResult(granted: Boolean) {
        refreshGarmin()
        if (granted) {
            container.settings.onboardingSourceLater = false
            _ui.update { it.copy(onboardingSourceLater = false) }
            _toasts.tryEmit(tr(R.string.toast_health_granted))
            syncNow(silent = true)
        } else {
            _toasts.tryEmit(tr(R.string.toast_health_denied))
        }
    }

    /** Choix d'une source depuis l'onboarding, sans terminer le parcours. */
    fun onOnboardingSourceChosen(id: String) {
        container.settings.onboardingSourceLater = false
        _ui.update { it.copy(onboardingSourceLater = false) }
        setStepSource(id)
    }

    fun onOnboardingSourceLater() {
        container.settings.onboardingSourceLater = true
        _ui.update { it.copy(onboardingSourceLater = true) }
    }

    fun syncNow(silent: Boolean = false) {
        if (_ui.value.syncing) return
        val source = container.stepRepository.current()
        if (!container.stepRepository.canSync()) {
            // Ne jamais empiler un écran de réglages par-dessus un écran déjà
            // ouvert : c'est ce qui faisait réapparaître des réglages anciens
            // au Retour.
            if (_ui.value.hasBlockingOverlay() || game.value.mode == "gate") {
                _toasts.tryEmit(
                    tr(
                        if (source == com.brunothesatellite.idlesteprpg.steps.StepSourceType.GARMIN) {
                            R.string.msg_garmin_no_key
                        } else {
                            R.string.sync_health_denied
                        }
                    )
                )
                return
            }
            _ui.update {
                if (source == com.brunothesatellite.idlesteprpg.steps.StepSourceType.GARMIN) {
                    it.withGarminOpen()
                } else {
                    it.withPreferencesOpen()
                }
            }
            return
        }
        _ui.update { it.copy(syncing = true) }
        viewModelScope.launch {
            val result = container.stepRepository.sync()
            refreshGarmin()
            _ui.update { it.copy(syncing = false, lastAdded = result.added) }
            if (result.needsKey) {
                GameNotifications.keyExpiry(container.context, result.message)
            }
            if (!silent) _toasts.emit(result.message)
        }
    }

    fun saveKey(rawKey: String, expiry: LocalDate) {
        _ui.update { it.copy(syncing = true) }
        viewModelScope.launch {
            val result = container.stepRepository.saveGarminKey(rawKey, expiry)
            _ui.update { it.copy(syncing = false) }
            refreshGarmin()
            if (result.isSuccess) {
                container.settings.onboardingSourceLater = false
                _ui.update { it.copy(onboardingSourceLater = false) }
                _toasts.emit(tr(R.string.toast_key_saved))
                syncNow(silent = true)
            } else {
                _toasts.emit(result.exceptionOrNull()?.message ?: tr(R.string.toast_key_refused))
            }
        }
    }

    fun updateExpiry(date: LocalDate) {
        container.stepRepository.setGarminKeyExpiry(date)
        refreshGarmin()
        _toasts.tryEmit(tr(R.string.toast_expiry_updated))
    }

    fun revokeGarmin() {
        container.stepRepository.revokeGarmin()
        refreshGarmin()
        _toasts.tryEmit(tr(R.string.toast_key_removed))
    }

    fun engageBoss() {
        viewModelScope.launch {
            var started = false
            container.gameRepository.mutate { started = GameEngine.engageBoss(it) }
            if (started) maybeInterruptForSpellsCapsule()
        }
    }

    fun engageBossAndAdvance() {
        viewModelScope.launch {
            var started = false
            container.gameRepository.mutate { started = GameEngine.engageBoss(it, advance = true) }
            if (started) maybeInterruptForSpellsCapsule()
        }
    }

    /**
     * SORTS apparait au premier combat de gardien confirme (hors Chasse et farm),
     * pile d'engagement : le combat est deja lance et fige, la capsule est rendue
     * par-dessus le HUD de combat puis la reprise repart exactement de cet etat.
     */
    private fun maybeInterruptForSpellsCapsule() {
        if (onboardingBusy() || _ui.value.showOnboardingInvitation) return
        if (container.settings.hasSeenCapsule(CapsuleId.SPELLS)) return
        if (!game.value.isSpellsCapsuleFight()) return
        enqueueCapsule(CapsuleId.SPELLS)
    }

    fun farmFromGate() {
        viewModelScope.launch {
            container.gameRepository.mutate { GameEngine.farmFromGate(it) }
        }
    }

    fun openCamp() {
        if (!GameEngine.canOpenCamp(game.value)) {
            _toasts.tryEmit(tr(R.string.toast_camp_boss_blocked))
            return
        }
        viewModelScope.launch {
            container.gameRepository.mutate { GameEngine.prepareCamp(it) }
            _ui.update { it.withCampOpen() }
            enqueueCapsule(CapsuleId.CAMP)
            if (game.value.stash.isNotEmpty()) enqueueCapsule(CapsuleId.CAMP_STASH)
        }
    }
    fun closeCamp() {
        _ui.update { it.copy(nav = it.nav.remove(RouteKind.Camp)) }
        drainCapsuleQueue()
    }
    fun openSettings() {
        _ui.update { it.withGarminOpen() }
    }
    fun closeSettings() {
        _ui.update { it.copy(nav = it.nav.remove(RouteKind.Garmin)) }
        drainCapsuleQueue()
    }
    /** Retour système : ferme Garmin et l'écran de réglages qui le porte. */
    fun backFromSettings() {
        _ui.update { it.closeGarminAndPreferences() }
        drainCapsuleQueue()
    }
    fun openJournal(keepCamp: Boolean = false) {
        _ui.update { it.withJournalOpen(keepCamp) }
    }
    fun closeJournal() {
        _ui.update { it.copy(nav = it.nav.remove(RouteKind.Journal)) }
        drainCapsuleQueue()
    }

    fun openInventory(keepCamp: Boolean = false) {
        _ui.update { it.withInventoryOpen(keepCamp) }
        if (game.value.stash.isNotEmpty()) enqueueCapsule(CapsuleId.CAMP_STASH)
    }

    /** Appelé quand l'onglet Inventaire (équipement) est ouvert. */
    fun onInventoryEquipmentOpened(pausedScreen: Boolean = false) {
        if (onboardingBusy()) return
        if (!pausedScreen && game.value.fight != null) return
        if (game.value.stash.isNotEmpty()) enqueueCapsule(CapsuleId.CAMP_STASH)
        if (!container.settings.hasSeenCapsule(CapsuleId.AUTO_OPTIMIZE)) {
            val opens = container.settings.inventoryEquipmentOpens + 1
            container.settings.inventoryEquipmentOpens = opens
            if (opens >= 2) enqueueCapsule(CapsuleId.AUTO_OPTIMIZE)
        }
    }

    fun onStatsTabOpened() {
        enqueueCapsule(CapsuleId.OATHS)
    }

    fun onGuardianGateShown() {
        if (onboardingBusy() || game.value.mode != "gate") return
        enqueueCapsule(CapsuleId.PORTAL)
    }

    fun onOfflineReportShown() {
        enqueueCapsule(CapsuleId.ABSENCE)
    }

    fun acknowledgeCapsule() {
        val ui = _ui.value
        val current = ui.activeCapsule ?: return
        if (!ui.capsuleHostEligible(game.value, current)) return
        container.settings.markCapsuleSeen(current)
        _ui.update { it.copy(activeCapsule = null) }
        executeDeferredCapsuleAction(current)
        drainCapsuleQueue()
    }

    private fun executeDeferredCapsuleAction(capsuleId: CapsuleId) {
        val pending = deferredCapsuleAction ?: return
        if (pending.first != capsuleId) return
        deferredCapsuleAction = null
        when (val action = pending.second) {
            is DeferredCapsuleAction.SendToStash ->
                performSendToStash(action.item)
            is DeferredCapsuleAction.StartHunt ->
                performStartHunt(action.mobId)
        }
    }

    /**
     * Interrompt une action utilisateur avant son effet : la capsule est due,
     * l'action est rejouee automatiquement a la validation.
     */
    private fun tryInterruptCapsule(
        id: CapsuleId,
        action: DeferredCapsuleAction
    ): Boolean {
        if (onboardingBusy() || _ui.value.showOnboardingInvitation) return false
        if (container.settings.hasSeenCapsule(id)) return false
        if (!_ui.value.capsuleHostEligible(game.value, id)) return false
        deferredCapsuleAction = id to action
        enqueueCapsule(id)
        val ui = _ui.value
        if (ui.activeCapsule != id && id !in capsuleQueue) {
            deferredCapsuleAction = null
            return false
        }
        return true
    }

    /**
     * PRESSION est prioritaire : en combat de gardien, elle passe devant toute
     * autre capsule et fige le combat immediatement, meme si un dialogue
     * systeme empeche encore son rendu. Si le combat s'est termine, elle
     * redevient une capsule non modale en attente d'un ecran admissible.
     */
    private fun onPressureTriggered(combatStillActive: Boolean = true) {
        if (onboardingBusy() || _ui.value.showOnboardingInvitation) return
        if (container.settings.hasSeenCapsule(CapsuleId.PRESSURE)) return
        val fight = game.value.fight
        val inCombat = combatStillActive && fight != null &&
            fight.isBoss && !fight.farm && fight.pressureTriggered
        if (!inCombat) {
            enqueueCapsule(CapsuleId.PRESSURE)
            return
        }
        val ui = _ui.value
        if (ui.activeCapsule == CapsuleId.PRESSURE || CapsuleId.PRESSURE in capsuleQueue) return
        val current = ui.activeCapsule
        if (current != null) {
            _ui.update { it.copy(activeCapsule = null) }
            capsuleQueue.addFirst(current)
        }
        pressureCapsulePending = false
        capsuleQueue.addFirst(CapsuleId.PRESSURE)
        drainCapsuleQueue()
    }

    private fun enqueueCapsule(id: CapsuleId) {
        if (onboardingBusy() || _ui.value.showOnboardingInvitation) return
        if (container.settings.hasSeenCapsule(id)) return
        if (_ui.value.activeCapsule == id || id in capsuleQueue) return
        capsuleQueue.addLast(id)
        drainCapsuleQueue()
    }

    private fun drainCapsuleQueue() {
        if (_ui.value.activeCapsule != null) return
        if (!visible || resuming) return
        while (capsuleQueue.isNotEmpty()) {
            val next = capsuleQueue.removeFirst()
            if (container.settings.hasSeenCapsule(next)) continue
            val state = game.value
            val pressureInCombat = next == CapsuleId.PRESSURE &&
                state.fight?.let { it.isBoss && !it.farm && it.pressureTriggered } == true
            if (!pressureInCombat && !_ui.value.capsuleHostEligible(state, next)) {
                // Tete de file non affichable : on la conserve en attente.
                capsuleQueue.addFirst(next)
                return
            }
            _ui.update { it.copy(activeCapsule = next) }
            return
        }
    }

    fun closeInventory() {
        _ui.update { it.copy(nav = it.nav.remove(RouteKind.Inventory)) }
        drainCapsuleQueue()
    }

    fun openUpgrades(keepCamp: Boolean = false) {
        _ui.update { it.withUpgradesOpen(keepCamp) }
    }

    fun closeUpgrades() {
        _ui.update { it.copy(nav = it.nav.remove(RouteKind.Upgrades)) }
        drainCapsuleQueue()
    }

    fun useConsumable(id: String) {
        viewModelScope.launch {
            var outcome: SpecialOutcome? = null
            container.gameRepository.mutate { outcome = GameEngine.useConsumable(it, id) }
            outcome?.let {
                if (it.good) {
                    SoundFx.play(container.context, "consume", 1f)
                } else {
                    // Pas de toast sur un soin réussi : il recouvrirait la liste
                    // des consommables et masquerait les objets suivants. Le
                    // disque, le bouton grisé et le journal suffisent.
                    _toasts.emit(translateText(container.context.resources, it.text))
                }
            }
        }
    }

    @SuppressLint("MissingPermission")
    fun castSpell(kind: String) {
        viewModelScope.launch {
            var cast = false
            container.gameRepository.mutate { cast = GameEngine.castSpell(it, kind) }
            if (!cast) {
                _toasts.tryEmit(tr(R.string.spell_unavailable))
                return@launch
            }
            val sound = when (kind) {
                "ice" -> "spell_ice"
                "fire" -> "spell_fire"
                else -> "spell_bell"
            }
            SoundFx.play(container.context, sound, 1f)
            if (kind == "smite" && container.settings.vibrations) {
                runCatching {
                    val vibrator = container.context.getSystemService(Vibrator::class.java)
                    if (vibrator?.hasVibrator() == true) {
                        vibrator.vibrate(
                            VibrationEffect.createWaveform(longArrayOf(0, 80, 40, 120), -1)
                        )
                    }
                }
            }
        }
    }

    fun openPreferences() {
        _ui.update {
            it.withPreferencesOpen().copy(syncLog = container.stepRepository.syncLog())
        }
    }

    fun openScreen(screen: String?) {
        when (screen) {
            "garmin" -> openSettings()
            "chest" -> openChest()
            "camp" -> openCamp()
            "journal" -> openJournal()
            else -> Unit
        }
    }

    fun closePreferences() {
        _ui.update { it.copy(nav = it.nav.remove(RouteKind.Preferences)) }
        drainCapsuleQueue()
    }

    fun openCodex() { _ui.update { it.withCodexOpen() } }

    fun closeCodex() {
        _ui.update { it.copy(nav = it.nav.remove(RouteKind.Codex)) }
        drainCapsuleQueue()
    }

    fun openAchievements() {
        _ui.update { it.withAchievementsOpen() }
    }

    fun closeAchievements() {
        _ui.update { it.copy(nav = it.nav.remove(RouteKind.Achievements)) }
        drainCapsuleQueue()
    }

    fun openOaths() {
        _ui.update { it.withOathsOpen() }
    }

    fun closeOaths() {
        _ui.update { it.copy(nav = it.nav.remove(RouteKind.Oaths)) }
        drainCapsuleQueue()
    }

    /** Lance une Chasse depuis le Codex et referme l'overlay si elle démarre. */
    fun startHunt(mobId: String) {
        val mob = allMobTemplates().firstOrNull { it.id == mobId }
        if (mob != null && GameEngine.canHunt(game.value, mob) &&
            shouldInterruptBeforeAction(CapsuleId.HUNT)
        ) {
            // La capsule n'apparait que quand la Chasse est reellement possible
            // et demandee : on ferme le Codex pour rendre l'ecran admissible.
            _ui.update { it.copy(nav = it.nav.remove(RouteKind.Codex)) }
            if (tryInterruptCapsule(
                    CapsuleId.HUNT,
                    DeferredCapsuleAction.StartHunt(mobId)
                )
            ) {
                return
            }
        }
        performStartHunt(mobId)
    }

    private fun performStartHunt(mobId: String) {
        viewModelScope.launch {
            var started = false
            container.gameRepository.mutate { started = GameEngine.startHunt(it, mobId) }
            if (started) _ui.update { it.copy(nav = it.nav.remove(RouteKind.Codex)) }
        }
    }

    fun requestHuntAbandon() {
        _ui.update { it.copy(nav = it.nav.push(Route.HuntAbandonConfirm)) }
    }

    fun cancelHuntAbandon() {
        _ui.update { it.copy(nav = it.nav.remove(RouteKind.HuntAbandonConfirm)) }
        drainCapsuleQueue()
    }

    fun abandonHunt() {
        _ui.update { it.copy(nav = it.nav.remove(RouteKind.HuntAbandonConfirm)) }
        viewModelScope.launch {
            container.gameRepository.mutate { GameEngine.abandonHunt(it) }
        }
    }

    fun dismissHuntResult() {
        viewModelScope.launch {
            container.gameRepository.mutate { GameEngine.dismissHuntResult(it) }
            drainCapsuleQueue()
        }
    }

    fun huntDailyPrey() {
        viewModelScope.launch {
            var started = false
            container.gameRepository.mutate { state ->
                started = GameEngine.startHuntDailyPrey(state)
            }
            if (started) closeCamp()
        }
    }

    fun startAnnex(key: String) {
        viewModelScope.launch {
            var started = false
            container.gameRepository.mutate { state ->
                started = GameEngine.startAnnex(state, key)
            }
            if (started) closeCamp()
        }
    }

    fun dismissGuardianVictory() {
        viewModelScope.launch {
            var dismissed = false
            container.gameRepository.mutate { state ->
                dismissed = GameEngine.dismissGuardianVictorySummary(state)
            }
            if (dismissed) container.gameRepository.save()
            drainCapsuleQueue()
        }
    }

    fun dismissEnding() {
        viewModelScope.launch {
            container.gameRepository.mutate { it.endingPending = false }
            drainCapsuleQueue()
        }
    }

    fun openEndingPreview() {
        _ui.update { it.copy(nav = it.nav.push(Route.EndingPreview)) }
    }

    fun openEndingReplay() {
        if (game.value.endingSnapshot == null) return
        _ui.update { it.copy(nav = it.nav.push(Route.EndingReplay)) }
    }

    fun closeEndingReplay() {
        _ui.update { it.copy(nav = it.nav.remove(RouteKind.EndingReplay)) }
        drainCapsuleQueue()
    }

    fun gateBackHint() {
        _toasts.tryEmit(tr(R.string.gate_back_exit_hint))
    }

    fun closeEndingPreview() {
        _ui.update { it.copy(nav = it.nav.remove(RouteKind.EndingPreview)) }
        drainCapsuleQueue()
    }

    fun setHoldFloor(value: Boolean) {
        viewModelScope.launch {
            container.gameRepository.mutate { it.holdFloor = value }
            _toasts.emit(
                if (value) tr(R.string.toast_farm_on)
                else tr(R.string.toast_farm_off)
            )
        }
    }

    fun setTextScale(value: Float) {
        val clamped = value.coerceIn(TEXT_SCALE_MIN, TEXT_SCALE_MAX)
        container.settings.textScale = clamped
        _ui.update { it.copy(textScale = clamped) }
    }

    fun setReducedMotion(value: Boolean) {
        container.settings.reducedMotion = value
        _ui.update { it.copy(reducedMotion = value) }
    }

    fun setVibrations(value: Boolean) {
        container.settings.vibrations = value
        _ui.update { it.copy(vibrations = value) }
    }

    fun setNotificationsEnabled(value: Boolean) {
        container.settings.notificationsEnabled = value
        _ui.update { it.copy(notificationsEnabled = value) }
        if (!value) GameNotifications.cancelAll(container.context)
    }

    fun setNotifyBoss(value: Boolean) {
        container.settings.notifyBoss = value
        _ui.update { it.copy(notifyBoss = value) }
    }

    fun setNotifyLevel(value: Boolean) {
        container.settings.notifyLevel = value
        _ui.update { it.copy(notifyLevel = value) }
    }

    fun setNotifyOaths(value: Boolean) {
        container.settings.notifyOaths = value
        _ui.update { it.copy(notifyOaths = value) }
    }

    fun setNotifyChest(value: Boolean) {
        container.settings.notifyChest = value
        _ui.update { it.copy(notifyChest = value) }
    }

    fun setNotifyKey(value: Boolean) {
        container.settings.notifyKey = value
        _ui.update { it.copy(notifyKey = value) }
    }

    fun setNotifySync(value: Boolean) {
        container.settings.notifySync = value
        _ui.update { it.copy(notifySync = value) }
    }

    fun setNotifySpecial(value: Boolean) {
        container.settings.notifySpecial = value
        _ui.update { it.copy(notifySpecial = value) }
    }

    fun setNotifyBossWaiting(value: Boolean) {
        container.settings.notifyBossWaiting = value
        _ui.update { it.copy(notifyBossWaiting = value) }
    }

    fun setQuietHours(value: Boolean) {
        container.settings.quietHours = value
        _ui.update { it.copy(quietHours = value) }
    }

    fun setAutoSellCommons(value: Boolean) {
        container.settings.autoSellCommons = value
        _ui.update { it.copy(autoSellCommons = value) }
    }

    fun setAutoOptimize(value: Boolean) {
        container.settings.autoOptimize = value
        if (value) container.settings.manualEquipSlots = emptySet()
        _ui.update { it.copy(autoOptimize = value) }
    }

    fun setAutoOpenChests(value: Boolean) {
        container.settings.autoOpenChests = value
        _ui.update { it.copy(autoOpenChests = value) }
    }

    fun setAutoHeal(value: Boolean) {
        container.settings.autoHeal = value
        _ui.update { it.copy(autoHeal = value) }
    }

    fun setOfflineMode(value: String) {
        val mode = if (value == "steps") "steps" else "percent"
        container.settings.offlineMode = mode
        _ui.update { it.copy(offlineMode = mode) }
    }

    fun setOfflinePercent(value: Int) {
        val percent = value.coerceIn(0, 30)
        container.settings.offlinePercent = percent
        _ui.update { it.copy(offlinePercent = percent) }
    }

    fun setOfflineMaxSteps(value: Int) {
        val steps = value.coerceIn(0, 5_000)
        container.settings.offlineMaxSteps = steps
        _ui.update { it.copy(offlineMaxSteps = steps) }
    }

    fun resetOfflinePolicy() {
        container.settings.offlineMode = "percent"
        container.settings.offlinePercent = 30
        container.settings.offlineMaxSteps = 1_000
        _ui.update { it.copy(offlineMode = "percent", offlinePercent = 30, offlineMaxSteps = 1_000) }
    }

    fun setSoundsEnabled(value: Boolean) {
        container.settings.soundsEnabled = value
        _ui.update { it.copy(soundsEnabled = value) }
        SoundFx.configure(container.context)
        if (value) SoundFx.preview(container.context)
    }

    fun setSoundVolume(value: Float) {
        val volume = value.coerceIn(0f, 1f)
        container.settings.soundVolume = volume
        _ui.update { it.copy(soundVolume = volume) }
        SoundFx.configure(container.context)
    }

    fun setMusicEnabled(value: Boolean) {
        container.settings.musicEnabled = value
        _ui.update { it.copy(musicEnabled = value) }
        container.ambientMusic.refreshSettings()
    }

    fun setMusicVolume(value: Float) {
        val volume = value.coerceIn(0f, 1f)
        container.settings.musicVolume = volume
        _ui.update { it.copy(musicVolume = volume) }
        container.ambientMusic.applyVolume()
    }

    /** Relance la vérification ou le téléchargement du pack musique. */
    fun retryMusicPack() {
        container.musicSource.refresh()
        _ui.update { it.copy(musicStatus = container.musicSource.status.value) }
    }

    fun previewSound() {
        SoundFx.preview(container.context)
    }

    fun completeOnboarding(showSplash: Boolean = true) {
        // Conserve l'ancien point d'entree (retour systeme / tests) : terminer
        // explicitement un premier lancement.
        finishOnboarding(showSplash = showSplash)
    }

    /** Passe a l'etape suivante, ou termine sur le dernier ecran. */
    fun onOnboardingNext() {
        val step = OnboardingStep.fromIndex(_ui.value.onboardingStep)
        if (step == OnboardingStep.CODEX) {
            finishOnboarding()
        } else {
            setOnboardingStep(step.index + 1)
        }
    }

    private fun setOnboardingStep(step: Int) {
        val clamped = step.coerceIn(1, OnboardingStep.TOTAL)
        container.settings.onboardingStep = clamped
        _ui.update { it.copy(onboardingStep = clamped, onboardingConfirmSkip = false) }
    }

    fun onOnboardingBack() {
        val ui = _ui.value
        when {
            ui.onboardingStep > 1 -> setOnboardingStep(ui.onboardingStep - 1)
            ui.onboardingRevision -> finishRevision()
            else -> _ui.update { it.copy(onboardingConfirmSkip = true) }
        }
    }

    fun cancelOnboardingSkip() {
        _ui.update { it.copy(onboardingConfirmSkip = false) }
    }

    fun onOnboardingSkip() {
        if (_ui.value.onboardingRevision) {
            finishRevision()
        } else {
            finishOnboarding(showSplash = true)
        }
    }

    fun onOnboardingConfirmSkip() {
        finishOnboarding(showSplash = true)
    }

    private fun finishRevision() {
        container.settings.onboardingRevision = false
        container.settings.onboardingStep = 1
        container.ambientMusic.onResume()
        _ui.update {
            it.copy(
                onboardingRevision = false,
                onboardingStep = 1,
                onboardingConfirmSkip = false,
                nav = it.nav.remove(setOf(RouteKind.Preferences, RouteKind.Garmin))
            )
        }
        drainCapsuleQueue()
        _toasts.tryEmit(tr(R.string.toast_revision_closed))
    }

    private fun finishOnboarding(showSplash: Boolean = true) {
        val wasRevision = _ui.value.onboardingRevision
        container.settings.onboardingStep = 1
        container.settings.onboardingSourceLater = false
        container.settings.onboardingRevision = false
        if (wasRevision) {
            finishRevision()
            return
        }
        container.settings.onboardingDone = true
        container.settings.onboardingInvitationSeen = true
        container.ambientMusic.onResume()
        _ui.update {
            it.copy(
                onboardingDone = true,
                onboardingRevision = false,
                onboardingStep = 1,
                onboardingSourceLater = false,
                onboardingConfirmSkip = false,
                showOnboardingInvitation = false
            )
        }
        if (showSplash) showBiomeSplashNow(biomeKeyFor(game.value.floor), first = true)
        drainCapsuleQueue()
    }

    /** Ouvre le mode revision depuis l'Aide : ne modifie jamais la partie. */
    fun restartOnboarding() {
        if (!container.settings.onboardingDone) return
        _ui.value.activeCapsule?.let { active ->
            if (active !in capsuleQueue) capsuleQueue.addFirst(active)
        }
        container.settings.onboardingRevision = true
        container.settings.onboardingStep = 1
        container.ambientMusic.onPause()
        _ui.update {
            it.copy(
                onboardingRevision = true,
                onboardingStep = 1,
                onboardingConfirmSkip = false,
                activeCapsule = null,
                showOnboardingInvitation = false,
                nav = it.nav.remove(setOf(RouteKind.Preferences, RouteKind.Garmin))
            )
        }
    }

    fun acceptOnboardingInvitation() {
        container.settings.onboardingInvitationSeen = true
        _ui.update { it.copy(showOnboardingInvitation = false) }
        restartOnboarding()
    }

    fun dismissOnboardingInvitation() {
        container.settings.onboardingInvitationSeen = true
        _ui.update { it.copy(showOnboardingInvitation = false) }
        drainCapsuleQueue()
    }

    fun dismissOfflineReport() {
        viewModelScope.launch {
            // Fermer le résumé ne déclenche plus d'import : celui-ci a déjà été
            // appliqué (ou continue en fond sans rouvrir d'écran).
            container.gameRepository.mutate { it.offlineReport = null }
            drainCapsuleQueue()
        }
    }

    private fun resetCapsuleRuntimeState() {
        pressureCapsulePending = false
        capsuleQueue.clear()
        deferredCapsuleAction = null
    }

    fun clearProgress() {
        viewModelScope.launch {
            container.gameRepository.reset()
            chapterCardsHandled.clear()
            container.settings.resetCapsules()
            resetCapsuleRuntimeState()
            _ui.update {
                it.copy(
                    activeCapsule = null,
                    nav = it.nav.remove(
                        setOf(
                            RouteKind.ItemDetail,
                            RouteKind.StashItemDetail,
                            RouteKind.Chest
                        )
                    )
                )
            }
            _toasts.emit(tr(R.string.toast_progress_cleared))
        }
    }

    fun exportTo(uri: Uri) {
        viewModelScope.launch {
            val ok = runCatching {
                val text = container.gameRepository.exportJson()
                withContext(Dispatchers.IO) {
                    container.context.contentResolver.openOutputStream(uri)?.use {
                        it.write(text.toByteArray(Charsets.UTF_8))
                    } ?: error("Flux indisponible")
                }
            }.isSuccess
            _toasts.emit(if (ok) tr(R.string.toast_export_ok) else tr(R.string.toast_export_fail))
        }
    }

    fun exportBalanceReportTo(uri: Uri) {
        viewModelScope.launch {
            val ok = runCatching {
                val text = container.gameRepository.exportBalanceReport(BuildConfig.VERSION_NAME)
                withContext(Dispatchers.IO) {
                    container.context.contentResolver.openOutputStream(uri)?.use {
                        it.write(text.toByteArray(Charsets.UTF_8))
                    } ?: error("Flux indisponible")
                }
            }.isSuccess
            _toasts.emit(
                if (ok) {
                    tr(R.string.toast_report_export_ok)
                } else {
                    tr(R.string.toast_report_export_fail)
                }
            )
        }
    }

    fun importFrom(uri: Uri) {
        inspectImport(uri)
    }

    fun inspectImport(uri: Uri) {
        viewModelScope.launch {
            val text = runCatching {
                withContext(Dispatchers.IO) {
                    container.context.contentResolver.openInputStream(uri)?.bufferedReader()?.use {
                        it.readText()
                    }
                }
            }.getOrNull()
            val summary = text?.let { container.gameRepository.inspectJson(it) }
            if (text == null || summary == null) {
                pendingImportText = null
                _ui.update { it.copy(nav = it.nav.remove(RouteKind.ImportPreview)) }
                _toasts.emit(tr(R.string.toast_import_invalid))
            } else {
                pendingImportText = text
                _ui.update { it.copy(nav = it.nav.push(Route.ImportPreview(summary))) }
            }
        }
    }

    fun confirmImport() {
        val text = pendingImportText ?: return
        viewModelScope.launch {
            val ok = container.gameRepository.importJson(text)
            pendingImportText = null
            if (ok) {
                chapterCardsHandled.clear()
                container.settings.resetCapsules()
                resetCapsuleRuntimeState()
                _ui.update {
                    it.copy(
                        activeCapsule = null,
                        nav = it.nav
                            .remove(RouteKind.ImportPreview)
                            .remove(
                                setOf(
                                    RouteKind.ItemDetail,
                                    RouteKind.StashItemDetail,
                                    RouteKind.Chest,
                                    RouteKind.Camp,
                                    RouteKind.Preferences
                                )
                            )
                    )
                }
                _toasts.emit(tr(R.string.toast_import_ok))
                showBiomeSplashNow(biomeKeyFor(game.value.floor))
            } else {
                _ui.update { it.copy(nav = it.nav.remove(RouteKind.ImportPreview)) }
                _toasts.emit(tr(R.string.toast_import_fail))
            }
        }
    }

    fun cancelImport() {
        pendingImportText = null
        _ui.update { it.copy(nav = it.nav.remove(RouteKind.ImportPreview)) }
        drainCapsuleQueue()
    }

    fun checkForUpdate(manual: Boolean = false) {
        if (BuildConfig.PLAY_DISTRIBUTION) {
            if (manual) _toasts.tryEmit(tr(R.string.toast_updates_play))
            return
        }
        if (_ui.value.updateChecking) return
        _ui.update { it.copy(updateChecking = true, updateError = null) }
        viewModelScope.launch {
            val info = UpdateChecker.fetchLatest()
            val now = System.currentTimeMillis()
            container.settings.lastUpdateCheckAt = now
            if (info != null && UpdateChecker.isNewer(BuildConfig.VERSION_NAME, info.version)) {
                val show = manual || container.settings.dismissedUpdateTag != info.tag
                _ui.update {
                    it.copy(
                        updateChecking = false,
                        lastUpdateCheckAt = now,
                        nav = if (show) it.nav.push(Route.Update(info))
                        else it.nav.remove(RouteKind.Update)
                    )
                }
                if (manual) _toasts.emit(tr(R.string.toast_update_available, info.tag))
            } else {
                _ui.update {
                    it.copy(
                        updateChecking = false,
                        lastUpdateCheckAt = now,
                        nav = it.nav.remove(RouteKind.Update)
                    )
                }
                if (manual) {
                    _toasts.emit(
                        if (info == null) tr(R.string.toast_check_fail)
                        else tr(R.string.toast_latest)
                    )
                }
            }
        }
    }

    private fun maybeCheckForUpdates() {
        // La copie de test (.debug) ne doit jamais proposer l'APK de production :
        // l'installer remplacerait l'autre application.
        if (BuildConfig.DEBUG) return
        // La variante Play ne vérifie jamais GitHub : Play gère les mises à jour.
        if (BuildConfig.PLAY_DISTRIBUTION) return
        if (!_ui.value.onboardingDone || _ui.value.onboardingRevision) return
        if (!container.settings.autoUpdateCheck) return
        val elapsed = System.currentTimeMillis() - container.settings.lastUpdateCheckAt
        if (elapsed in 0 until 24L * 60L * 60L * 1000L) return
        checkForUpdate(manual = false)
    }

    fun setAutoUpdateCheck(value: Boolean) {
        container.settings.autoUpdateCheck = value
        _ui.update { it.copy(autoUpdateCheck = value) }
        if (value) maybeCheckForUpdates()
    }

    fun dismissUpdate() {
        _ui.value.availableUpdate?.let {
            container.settings.dismissedUpdateTag = it.tag
        }
        _ui.update { it.copy(nav = it.nav.remove(RouteKind.Update), updateError = null) }
        drainCapsuleQueue()
    }

    fun openRelease(url: String) {
        runCatching {
            container.context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse(url))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }

    private fun checkPendingRelease() {
        if (BuildConfig.PLAY_DISTRIBUTION) return
        val tag = container.settings.pendingReleaseTag
        val url = container.settings.pendingReleaseUrl
        if (tag.isBlank() || url.isBlank()) return
        if (UpdateChecker.isNewer(BuildConfig.VERSION_NAME, tag.removePrefix("v"))) return
        container.settings.pendingReleaseTag = ""
        container.settings.pendingReleaseUrl = ""
        _ui.update { it.copy(nav = it.nav.push(Route.PostUpdate(tag, url))) }
    }

    fun dismissPostUpdate() {
        _ui.update { it.copy(nav = it.nav.remove(RouteKind.PostUpdate)) }
        drainCapsuleQueue()
    }

    fun openPostUpdateRelease() {
        val url = _ui.value.postUpdateUrl
        if (url != null) openRelease(url)
        dismissPostUpdate()
    }

    fun installUpdate() {
        if (BuildConfig.DEBUG) return
        if (BuildConfig.PLAY_DISTRIBUTION) return
        val info = _ui.value.availableUpdate ?: return
        if (_ui.value.updateDownloading) return
        val context = container.context
        if (!context.packageManager.canRequestPackageInstalls()) {
            _ui.update {
                it.copy(updateError = tr(R.string.toast_install_permission))
            }
            runCatching {
                context.startActivity(
                    Intent(
                        Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                        Uri.parse("package:${context.packageName}")
                    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }
            return
        }
        _ui.update {
            it.copy(updateDownloading = true, updateProgress = 0f, updateError = null)
        }
        viewModelScope.launch {
            var lastProgress = -1f
            val file = UpdateChecker.downloadApk(context, info) { progress ->
                if (progress - lastProgress >= 0.01f || progress >= 1f) {
                    lastProgress = progress
                    _ui.update { it.copy(updateProgress = progress) }
                }
            }
            if (file == null) {
                _ui.update {
                    it.copy(
                        updateDownloading = false,
                        updateError = tr(R.string.toast_download_fail)
                    )
                }
                return@launch
            }
            _ui.update { it.copy(updateDownloading = false, updateProgress = 1f) }
            container.settings.pendingReleaseTag = info.tag
            container.settings.pendingReleaseUrl = info.releaseUrl
            // L'installation remplace l'APK et tue le processus : on écrit la
            // progression sur disque avant de lancer l'installateur.
            container.gameRepository.save()
            launchInstaller(file)
        }
    }

    private fun launchInstaller(file: File) {
        val context = container.context
        runCatching {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            context.startActivity(
                Intent(Intent.ACTION_VIEW)
                    .setDataAndType(uri, "application/vnd.android.package-archive")
                    .addFlags(
                        Intent.FLAG_GRANT_READ_URI_PERMISSION or
                            Intent.FLAG_ACTIVITY_NEW_TASK
                    )
            )
        }.onFailure {
            _ui.update { state ->
                state.copy(
                    updateError = tr(
                        R.string.toast_install_fail,
                        it.message ?: tr(R.string.msg_unknown_error)
                    )
                )
            }
        }
    }

    fun equipBest() {
        viewModelScope.launch {
            // L'optimisation manuelle reprend la main sur tous les slots.
            container.settings.manualEquipSlots = emptySet()
            var swaps = 0
            container.gameRepository.mutate { swaps = GameEngine.equipBest(it) }
            _toasts.emit(
                if (swaps > 0) tr(R.string.toast_equip_changed, swaps)
                else tr(R.string.toast_equip_optimal)
            )
        }
    }

    fun sellCommons() {
        viewModelScope.launch {
            var gold = 0
            container.gameRepository.mutate { gold = GameEngine.sellCommons(it) }
            _toasts.emit(
                if (gold > 0) tr(R.string.toast_sold_commons, gold) else tr(R.string.toast_no_commons)
            )
        }
    }

    fun fuseDuplicates() {
        viewModelScope.launch {
            var result = StashFusionPreview()
            container.gameRepository.mutate { result = GameEngine.fuseDuplicates(it) }
            _toasts.emit(
                if (result.fusions > 0) {
                    tr(
                        R.string.toast_grouped_fusion,
                        result.fusions,
                        result.legendaryProduced,
                        formatLong(result.valueGained)
                    )
                } else {
                    tr(R.string.dashboard_no_fusable)
                }
            )
        }
    }

    fun purgeStash(displayedIds: Set<String>) {
        viewModelScope.launch {
            var result = StashPurgePreview()
            container.gameRepository.mutate { result = GameEngine.purgeStash(it, displayedIds) }
            _toasts.emit(
                if (result.soldCount + result.dismantledCount > 0) {
                    tr(
                        R.string.toast_stash_purged,
                        result.soldCount,
                        result.dismantledCount,
                        formatInt(result.goldGained),
                        result.shardsGained
                    )
                } else {
                    tr(R.string.stash_purge_empty)
                }
            )
        }
    }

    fun cleanSetDuplicates() {
        viewModelScope.launch {
            var result = SetDuplicatesPreview()
            container.gameRepository.mutate { result = GameEngine.cleanSetDuplicates(it) }
            _toasts.emit(
                if (result.hasWork) {
                    tr(
                        R.string.toast_set_duplicates,
                        result.fusion.fusions,
                        result.soldCount,
                        formatInt(result.goldGained),
                        result.shardsGained
                    )
                } else {
                    tr(R.string.stash_sets_empty)
                }
            )
        }
    }

    fun toggleLock(item: Item) {
        viewModelScope.launch {
            container.gameRepository.mutate { GameEngine.toggleLock(it, item.id) }
            val updated = GameEngine.findItem(container.gameRepository.state.value, item.id)
            _ui.update { it.withSelectedItem(updated) }
        }
    }

    fun fuse(item: Item) {
        viewModelScope.launch {
            var fused: Item? = null
            container.gameRepository.mutate { fused = GameEngine.fuseItemWithStash(it, item.id) }
            _ui.update { it.dismissItemDetails() }
            drainCapsuleQueue()
            _toasts.emit(
                if (fused != null) tr(R.string.toast_fused)
                else tr(R.string.toast_fuse_requirements)
            )
        }
    }

    fun withdrawStash(ids: Set<String>? = null) {
        viewModelScope.launch {
            var moved = 0
            val stashWasEmpty = game.value.stash.isEmpty()
            container.gameRepository.mutate {
                moved = if (ids == null) {
                    GameEngine.withdrawStash(it)
                } else {
                    GameEngine.withdrawStashItems(it, ids)
                }
            }
            _toasts.emit(
                when {
                    moved > 0 -> tr(R.string.toast_stash_taken, moved)
                    stashWasEmpty -> tr(R.string.toast_stash_full_empty)
                    else -> tr(R.string.toast_stash_no_room)
                }
            )
        }
    }

    fun withdrawStashItem(item: Item) {
        viewModelScope.launch {
            var ok = false
            container.gameRepository.mutate { ok = GameEngine.withdrawStashItem(it, item.id) }
            if (ok) _ui.update { it.withSelectedStashItem(null) }
            _toasts.emit(
                if (ok) tr(
                    R.string.toast_item_taken,
                    itemName(container.context.resources, item.name, item.effect)
                ) else tr(R.string.toast_inventory_full)
            )
        }
    }

    fun selectStashItem(item: Item) {
        _ui.update { it.copy(nav = it.nav.remove(RouteKind.ItemDetail).push(Route.StashItemDetail(item))) }
    }

    fun dismissStashItem() {
        _ui.update { it.copy(nav = it.nav.remove(RouteKind.StashItemDetail)) }
        drainCapsuleQueue()
    }

    fun sendToStash(item: Item) {
        // La capsule precede l'effet : on ferme la fiche porteuse pour rendre
        // l'ecran admissible, puis l'envoi s'execute a la validation.
        if (shouldInterruptBeforeAction(CapsuleId.CAMP_STASH)) {
            _ui.update { it.withSelectedItem(null) }
            if (tryInterruptCapsule(
                    CapsuleId.CAMP_STASH,
                    DeferredCapsuleAction.SendToStash(item)
                )
            ) {
                return
            }
        }
        performSendToStash(item)
    }

    private fun shouldInterruptBeforeAction(id: CapsuleId): Boolean =
        !onboardingBusy() &&
            !_ui.value.showOnboardingInvitation &&
            !container.settings.hasSeenCapsule(id) &&
            (_ui.value.inventoryOpen || game.value.fight == null)

    private fun performSendToStash(item: Item) {
        viewModelScope.launch {
            var ok = false
            container.gameRepository.mutate { ok = GameEngine.sendToStash(it, item.id) }
            if (ok) {
                _ui.update { it.withSelectedItem(null) }
                if (_ui.value.inventoryOpen || game.value.fight == null) {
                    enqueueCapsule(CapsuleId.CAMP_STASH)
                }
            }
            _toasts.emit(
                if (ok) tr(
                    R.string.toast_sent_to_stash,
                    itemName(container.context.resources, item.name, item.effect)
                ) else tr(R.string.toast_stash_failed)
            )
        }
    }

    fun sellStashItem(item: Item) {
        viewModelScope.launch {
            var ok = false
            container.gameRepository.mutate { ok = GameEngine.sellStashItem(it, item.id) }
            if (ok) _ui.update { it.withSelectedStashItem(null) }
            _toasts.emit(
                if (ok) tr(
                    R.string.toast_sold,
                    itemName(container.context.resources, item.name, item.effect)
                ) else tr(R.string.toast_locked)
            )
        }
    }

    fun dismantleStashItem(item: Item) {
        viewModelScope.launch {
            var shards = 0
            var removed = false
            container.gameRepository.mutate {
                shards = GameEngine.dismantleStashItem(it, item.id)
                removed = it.stash.none { entry -> entry.id == item.id }
            }
            if (removed) _ui.update { it.withSelectedStashItem(null) }
            _toasts.emit(
                when {
                    shards > 0 -> tr(R.string.toast_dismantled, shards)
                    item.locked -> tr(R.string.toast_locked)
                    container.gameRepository.state.value.shards >= MAX_SHARDS ->
                        tr(R.string.toast_shards_max)
                    else -> tr(R.string.toast_locked)
                }
            )
        }
    }

    private fun refreshSelected(itemId: String) {
        val state = container.gameRepository.state.value
        _ui.update { it.withSelectedItem(GameEngine.findItem(state, itemId)) }
    }

    fun identifyItem(item: Item) {
        viewModelScope.launch {
            var ok = false
            container.gameRepository.mutate { ok = GameEngine.identifyItem(it, item.id) }
            refreshSelected(item.id)
            _toasts.emit(if (ok) tr(R.string.toast_identified) else "1 éclat requis.")
        }
    }

    fun rerollEffect(item: Item) {
        viewModelScope.launch {
            var outcome: ForgeOutcome = ForgeOutcome.NotFound
            container.gameRepository.mutate { outcome = GameEngine.rerollEffectDetailed(it, item.id) }
            refreshSelected(item.id)
            _toasts.emit(forgeMessage(outcome, tr(R.string.toast_rerolled)))
        }
    }

    fun upgradeItem(item: Item) {
        viewModelScope.launch {
            var outcome: ForgeOutcome = ForgeOutcome.NotFound
            container.gameRepository.mutate { outcome = GameEngine.upgradeItemDetailed(it, item.id) }
            refreshSelected(item.id)
            _toasts.emit(forgeMessage(outcome, tr(R.string.toast_upgraded)))
        }
    }

    /** Message de forge : n'annonce que ce qui manque vraiment. */
    private fun forgeMessage(outcome: ForgeOutcome, success: String): String = when (outcome) {
        ForgeOutcome.Success -> success
        ForgeOutcome.NotFound -> tr(R.string.toast_not_found)
        ForgeOutcome.NotIdentified -> tr(R.string.toast_not_identified)
        ForgeOutcome.Locked -> tr(R.string.toast_locked)
        ForgeOutcome.MaxLevel -> tr(R.string.toast_max_level)
        is ForgeOutcome.Missing -> {
            val missing = buildList {
                if (outcome.gold > 0) add(tr(R.string.toast_missing_gold, formatInt(outcome.gold)))
                if (outcome.shards > 0) {
                    add(
                        if (outcome.shards > 1) tr(R.string.toast_missing_shards, outcome.shards)
                        else tr(R.string.toast_one_shard)
                    )
                }
            }
            tr(R.string.toast_missing, missing.joinToString(tr(R.string.overlay_and)))
        }
    }

    private fun tr(@StringRes id: Int, vararg args: Any): String =
        container.context.getString(id, *args)

    fun dismantleItem(item: Item) {
        viewModelScope.launch {
            var shards = 0
            var removed = false
            container.gameRepository.mutate {
                shards = GameEngine.dismantleItem(it, item.id)
                removed = it.inventory.none { entry -> entry.id == item.id }
            }
            if (removed) {
                _ui.update { it.dismissItemDetails() }
                drainCapsuleQueue()
            }
            _toasts.emit(
                when {
                    shards > 0 -> tr(R.string.toast_dismantled, shards)
                    item.locked -> tr(R.string.toast_locked)
                    container.gameRepository.state.value.shards >= MAX_SHARDS ->
                        tr(R.string.toast_shards_max)
                    else -> tr(R.string.toast_locked)
                }
            )
        }
    }

    fun freeRest() {
        viewModelScope.launch {
            var ok = false
            container.gameRepository.mutate { ok = GameEngine.freeRest(it) }
            _toasts.emit(if (ok) tr(R.string.toast_vigil) else tr(R.string.toast_vigil_used))
        }
    }

    fun resolveSpecial(accept: Boolean) {
        viewModelScope.launch {
            var outcome: SpecialOutcome? = null
            container.gameRepository.mutate { outcome = GameEngine.resolveSpecial(it, accept) }
            val result = outcome
            result?.let {
                SoundFx.play(
                    container.context,
                    if (it.good) "chest" else "ui_tap",
                    if (it.good) 0.9f else 0.7f
                )
            }
            _ui.update { ui ->
                val nav = if (result != null) {
                    ui.nav.push(Route.SpecialResult(result))
                } else {
                    ui.nav.remove(RouteKind.SpecialResult)
                }
                ui.copy(nav = nav)
            }
            drainCapsuleQueue()
        }
    }

    fun dismissSpecialOutcome() {
        _ui.update { it.copy(nav = it.nav.remove(RouteKind.SpecialResult)) }
        drainCapsuleQueue()
    }

    fun selectItem(item: Item) {
        // La fiche s'ouvre d'abord ; la capsule contextuelle est rendue en voile
        // par-dessus ce Dialog (jamais dessous, jamais avant la fiche).
        _ui.update { it.withSelectedItem(item) }
        // Le tableau de bord peut laisser la marche continuer : pas de capsule
        // en plein combat. L'inventaire plein ecran, lui, met le jeu en pause.
        if (_ui.value.inventoryOpen || game.value.fight == null) {
            when {
                !item.identified -> enqueueCapsule(CapsuleId.UNIDENTIFIED)
                GameEngine.canFuseWithStash(game.value, item) -> enqueueCapsule(CapsuleId.FUSION)
            }
        }
    }
    fun dismissItem() {
        _ui.update { it.dismissItemDetails() }
        drainCapsuleQueue()
    }

    fun openChest() {
        if (game.value.offlineReport?.acknowledgedAt == 0L) return
        if (game.value.chest != null) {
            _ui.update { it.withChestOpen() }
            if (game.value.fight == null) enqueueCapsule(CapsuleId.CHEST)
        }
    }

    fun closeChest() {
        _ui.update { it.copy(nav = it.nav.remove(RouteKind.Chest)) }
        drainCapsuleQueue()
    }

    fun buyUpgrade(key: String) {
        viewModelScope.launch {
            var ok = false
            container.gameRepository.mutate { ok = GameEngine.buyUpgrade(it, key) }
            if (ok) SoundFx.play(container.context, "upgrade", 0.9f)
        }
    }

    fun rerollBossModifier() {
        viewModelScope.launch {
            var ok = false
            container.gameRepository.mutate { ok = GameEngine.rerollBossModifier(it) }
            _toasts.tryEmit(tr(if (ok) R.string.toast_reroll_ok else R.string.toast_reroll_fail))
        }
    }

    fun buyCampConsumable(id: String) {
        viewModelScope.launch {
            var ok = false
            container.gameRepository.mutate { ok = GameEngine.buyCampConsumable(it, id) }
            _toasts.tryEmit(tr(if (ok) R.string.toast_camp_buy_ok else R.string.toast_camp_buy_fail))
        }
    }

    fun respecCamp() {
        viewModelScope.launch {
            var refund = 0
            container.gameRepository.mutate { refund = GameEngine.respecCamp(it) }
            _toasts.tryEmit(
                if (refund > 0) tr(R.string.toast_respec_ok, refund)
                else tr(R.string.toast_respec_fail)
            )
        }
    }

    fun equip(item: Item) {
        viewModelScope.launch {
            var ok = false
            // Le choix manuel prime sur l'auto-optimisation, même si un tick
            // tourne pendant l'équipement. On ne marque le slot qu'après un
            // équipement réellement accepté.
            container.gameRepository.mutate(automation = false) {
                ok = GameEngine.equipItem(it, item.id)
                if (ok) {
                    container.settings.manualEquipSlots =
                        container.settings.manualEquipSlots + item.slot
                }
            }
            _ui.update { it.dismissItemDetails() }
            drainCapsuleQueue()
            if (ok) {
                _toasts.tryEmit(
                    tr(
                        R.string.toast_equipped,
                        itemName(container.context.resources, item.name, item.effect)
                    )
                )
            }
        }
    }

    fun sell(item: Item) {
        viewModelScope.launch {
            var ok = false
            container.gameRepository.mutate { ok = GameEngine.sellItem(it, item.id) }
            _ui.update { it.dismissItemDetails() }
            drainCapsuleQueue()
            if (ok) _toasts.tryEmit(
                tr(R.string.toast_sold, itemName(container.context.resources, item.name, item.effect))
            )
        }
    }

    fun rest() {
        viewModelScope.launch {
            var ok = false
            container.gameRepository.mutate { ok = GameEngine.rest(it) }
            _toasts.tryEmit(if (ok) tr(R.string.toast_rest_ok) else tr(R.string.toast_rest_fail))
        }
    }

    fun shardHeal() {
        viewModelScope.launch {
            var ok = false
            container.gameRepository.mutate { ok = GameEngine.shardHeal(it) }
            _toasts.tryEmit(if (ok) tr(R.string.toast_hp_restored) else tr(R.string.toast_heal_fail))
        }
    }

    fun forceChest() {
        viewModelScope.launch {
            var ok = false
            container.gameRepository.mutate { ok = GameEngine.forceChest(it) }
            if (!ok) _toasts.tryEmit(tr(R.string.toast_force_fight))
        }
    }

    fun stopForcing() {
        viewModelScope.launch {
            container.gameRepository.mutate { GameEngine.stopForcing(it) }
        }
    }

    fun debugAddSteps(steps: Int) {
        viewModelScope.launch { container.gameRepository.debugAddSteps(steps) }
    }

    fun debugAddReserveSteps(steps: Int) {
        viewModelScope.launch {
            container.gameRepository.debugAddSteps(steps)
            _toasts.emit(tr(R.string.toast_debug_steps_added, formatInt(steps)))
        }
    }

    fun upgrades(): Upgrades = game.value.upgrades

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            GameViewModel(container) as T
    }
}

