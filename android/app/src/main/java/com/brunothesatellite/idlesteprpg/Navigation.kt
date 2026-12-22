package com.brunothesatellite.idlesteprpg

import com.brunothesatellite.idlesteprpg.data.CapsuleId
import com.brunothesatellite.idlesteprpg.data.SaveSummary
import com.brunothesatellite.idlesteprpg.engine.GameState
import com.brunothesatellite.idlesteprpg.engine.GuardianVictorySummary
import com.brunothesatellite.idlesteprpg.engine.Item
import com.brunothesatellite.idlesteprpg.engine.SpecialOutcome
import com.brunothesatellite.idlesteprpg.update.UpdateInfo

/**
 * Ordre d'affichage des couches, du fond vers le premier plan.
 *
 * Une seule liste fait foi : l'écran est composé dans cet ordre et la touche
 * Retour ferme toujours la dernière couche bloquante. Pour ajouter un écran,
 * il faut donc l'insérer ici au bon endroit, pas dans un `if` séparé.
 */
enum class RouteKind(val blocking: Boolean = true) {
    DayBanner(false),
    Preferences,
    Garmin,
    Codex,
    Camp,
    Gate,
    Ending,
    EndingPreview,
    EndingReplay,
    Achievements,
    Oaths,
    Chest,
    Inventory,
    Upgrades,
    ItemDetail,
    StashItemDetail,
    Journal,
    Special,
    SpecialResult,
    OfflineReport,
    ImportPreview,
    Update,
    PostUpdate,
    Onboarding,
    Resume,
    HuntBanner(false),
    HuntAbandonConfirm,
    HuntResult,
    BiomeSplash,
    ChapterCard,
    GuardianVictory
}

/** Section de l'écran Inventaire plein écran. */
enum class InventorySection { Equipment, Consumables }

/**
 * Couche navigable. Les écrans pilotés par l'UI portent leurs données ; les
 * couches pilotées par la partie (gardien, rencontre, fin, chasse) sont des
 * marqueurs projetés depuis [GameState] par [navigationLayers].
 */
sealed interface Route {
    val kind: RouteKind
    val blocking: Boolean get() = kind.blocking

    data object DayBanner : Route {
        override val kind = RouteKind.DayBanner
    }

    data object Preferences : Route {
        override val kind = RouteKind.Preferences
    }

    data object Garmin : Route {
        override val kind = RouteKind.Garmin
    }

    data object Codex : Route {
        override val kind = RouteKind.Codex
    }

    data object Achievements : Route {
        override val kind = RouteKind.Achievements
    }

    data object Camp : Route {
        override val kind = RouteKind.Camp
    }

    data object Gate : Route {
        override val kind = RouteKind.Gate
    }

    data object Ending : Route {
        override val kind = RouteKind.Ending
    }

    data object EndingPreview : Route {
        override val kind = RouteKind.EndingPreview
    }

    data object EndingReplay : Route {
        override val kind = RouteKind.EndingReplay
    }

    data object Oaths : Route {
        override val kind = RouteKind.Oaths
    }

    data object Chest : Route {
        override val kind = RouteKind.Chest
    }

    data object Inventory : Route {
        override val kind = RouteKind.Inventory
    }

    data object Upgrades : Route {
        override val kind = RouteKind.Upgrades
    }

    data class ItemDetail(val item: Item) : Route {
        override val kind = RouteKind.ItemDetail
    }

    data class StashItemDetail(val item: Item) : Route {
        override val kind = RouteKind.StashItemDetail
    }

    data object Journal : Route {
        override val kind = RouteKind.Journal
    }

    data object Special : Route {
        override val kind = RouteKind.Special
    }

    data class SpecialResult(val outcome: SpecialOutcome) : Route {
        override val kind = RouteKind.SpecialResult
    }

    data object OfflineReport : Route {
        override val kind = RouteKind.OfflineReport
    }

    data class ImportPreview(val summary: SaveSummary) : Route {
        override val kind = RouteKind.ImportPreview
    }

    data class Update(val info: UpdateInfo) : Route {
        override val kind = RouteKind.Update
    }

    data class PostUpdate(val tag: String, val url: String?) : Route {
        override val kind = RouteKind.PostUpdate
    }

    data object Onboarding : Route {
        override val kind = RouteKind.Onboarding
    }

    data class Resume(val ui: ResumeUi) : Route {
        override val kind = RouteKind.Resume
    }

    data object HuntBanner : Route {
        override val kind = RouteKind.HuntBanner
    }

    data object HuntAbandonConfirm : Route {
        override val kind = RouteKind.HuntAbandonConfirm
    }

    data object HuntResult : Route {
        override val kind = RouteKind.HuntResult
    }

    data class BiomeSplash(val splash: BiomeSplashUi) : Route {
        override val kind = RouteKind.BiomeSplash
    }

    data class ChapterCard(val card: ChapterCardUi) : Route {
        override val kind = RouteKind.ChapterCard
    }

    data class GuardianVictory(val summary: GuardianVictorySummary) : Route {
        override val kind = RouteKind.GuardianVictory
    }
}

/**
 * Pile des écrans ouverts par l'UI.
 *
 * L'ordre effectif n'est pas l'ordre d'insertion : il est donné par
 * [RouteKind]. La pile sert à savoir ce qui est ouvert, pas à empiler des
 * doublons ; ouvrir un écran de premier niveau remplace les autres écrans.
 */
data class NavState(val routes: List<Route> = emptyList()) {

    fun has(kind: RouteKind): Boolean = routes.any { it.kind == kind }

    inline fun <reified R : Route> find(): R? = routes.filterIsInstance<R>().lastOrNull()

    /** Ajoute ou remplace une couche (même type = même emplacement). */
    fun push(route: Route): NavState =
        NavState(routes.filterNot { it.kind == route.kind } + route)

    fun remove(kind: RouteKind): NavState =
        NavState(routes.filterNot { it.kind == kind })

    fun remove(kinds: Set<RouteKind>): NavState =
        NavState(routes.filterNot { it.kind in kinds })

    /**
     * Ouvre un écran de premier niveau : les autres écrans et fiches sont
     * refermés, mais les dialogues déjà ouverts au-dessus (résultat spécial,
     * mise à jour, reprise…) sont conservés.
     */
    fun openPrimary(route: Route, keep: Set<RouteKind> = emptySet()): NavState {
        val kept = routes
            .filter { it.kind !in CLEARED_ON_PRIMARY || it.kind in keep }
            .filterNot { it.kind == route.kind }
        return NavState(kept + route)
    }

    /** Écrans qui suspendent la marche et la synchronisation de fond. */
    fun hasGameScreens(): Boolean = routes.any { it.kind in GAME_SCREENS }

    companion object {
        private val CLEARED_ON_PRIMARY = setOf(
            RouteKind.Preferences,
            RouteKind.Garmin,
            RouteKind.Camp,
            RouteKind.Codex,
            RouteKind.Achievements,
            RouteKind.Journal,
            RouteKind.Inventory,
            RouteKind.Upgrades,
            RouteKind.Oaths,
            RouteKind.Chest,
            RouteKind.ItemDetail,
            RouteKind.StashItemDetail,
            RouteKind.EndingPreview
        )

        private val GAME_SCREENS = setOf(
            RouteKind.Preferences,
            RouteKind.Garmin,
            RouteKind.Camp,
            RouteKind.Codex,
            RouteKind.Achievements,
            RouteKind.Journal,
            RouteKind.Inventory,
            RouteKind.Upgrades,
            RouteKind.EndingPreview,
            RouteKind.EndingReplay,
            RouteKind.Oaths
        )
    }
}

private data class PendingMarchEvent(val seq: Long, val route: Route)

/** Routes d'evenement portees par la pile UI, a ordonner avec celles de l'etat. */
private val QUEUED_EVENT_ROUTE_KINDS = setOf(
    RouteKind.Chest,
    RouteKind.BiomeSplash,
    RouteKind.ChapterCard
)

/** Popups d'evenement qui ne doivent jamais etre rendus pendant le rapport/resume. */
private val ABSENCE_DEFERRED_EVENT_KINDS = QUEUED_EVENT_ROUTE_KINDS + setOf(
    RouteKind.Special,
    RouteKind.SpecialResult,
    RouteKind.GuardianVictory,
    RouteKind.HuntResult,
    RouteKind.Gate,
    RouteKind.HuntAbandonConfirm
)

/**
 * Prochain popup d'evenement de marche a afficher, du plus ancien au plus
 * recent. Un seq nul (ancienne sauvegarde ou test) retombe sur l'ordre
 * historique des couches, la plus haute gagnant.
 */
private fun UiState.pendingMarchEvent(state: GameState): PendingMarchEvent? {
    val candidates = buildList {
        state.special?.let { add(PendingMarchEvent(it.seq, Route.Special)) }
        state.guardianVictoryQueue.forEach {
            add(PendingMarchEvent(it.seq, Route.GuardianVictory(it)))
        }
        state.huntResult?.let { add(PendingMarchEvent(it.seq, Route.HuntResult)) }
        if (state.mode == "gate") add(PendingMarchEvent(state.gateSeq, Route.Gate))
        nav.find<Route.Chest>()?.let {
            add(PendingMarchEvent(state.chest?.seq ?: 0L, it))
        }
        nav.find<Route.BiomeSplash>()?.let {
            add(PendingMarchEvent(it.splash.seq, it))
        }
        nav.find<Route.ChapterCard>()?.let {
            add(PendingMarchEvent(it.card.seq, it))
        }
    }
    return candidates.minWithOrNull(
        compareBy<PendingMarchEvent> { it.seq }
            .thenByDescending { it.route.kind.ordinal }
    )
}

/** Couches réellement visibles, de la plus basse à la plus haute. */
fun UiState.navigationLayers(state: GameState): List<Route> {
    val reportOpen = state.offlineReport?.acknowledgedAt == 0L
    val reportPhase = reportOpen || nav.has(RouteKind.Resume)
    val eventHead = if (!reportPhase && !nav.has(RouteKind.Journal) &&
        !nav.has(RouteKind.SpecialResult)
    ) {
        pendingMarchEvent(state)?.route
    } else {
        null
    }
    val present = buildList {
        addAll(
            nav.routes.filterNot { route ->
                if (reportPhase) route.kind in ABSENCE_DEFERRED_EVENT_KINDS
                else route.kind in QUEUED_EVENT_ROUTE_KINDS
            }
        )
        if (!onboardingDone || onboardingRevision) add(Route.Onboarding)
        if (reportPhase) {
            if (reportOpen && !nav.has(RouteKind.Resume)) {
                add(Route.OfflineReport)
            }
        } else {
            eventHead?.let { add(it) }
        }
        if (state.endingPending && !nav.has(RouteKind.EndingPreview)) add(Route.Ending)
        if (state.mode == "hunt") add(Route.HuntBanner)
        dayBanner?.let { add(Route.DayBanner) }
    }.distinctBy { it.kind }

    // Le portail est un dialogue fenêtré : il doit disparaître dès qu'un
    // écran ou une fiche le recouvre, sinon il resterait visible au-dessus.
    val gateBlocked = present.any { layer ->
        when (layer.kind) {
            RouteKind.Chest -> state.chest != null
            RouteKind.Gate,
            RouteKind.DayBanner,
            RouteKind.HuntBanner,
            RouteKind.Special,
            RouteKind.SpecialResult,
            RouteKind.OfflineReport,
            RouteKind.ImportPreview,
            RouteKind.Update,
            RouteKind.PostUpdate,
            RouteKind.Onboarding,
            RouteKind.Resume,
            RouteKind.HuntAbandonConfirm,
            RouteKind.HuntResult,
            RouteKind.BiomeSplash -> false
            else -> true
        }
    }

    val sorted = present
        .filterNot { it.kind == RouteKind.Gate && gateBlocked }
        .sortedBy { it.kind.ordinal }
    // Pendant l'onboarding, les ecrans de configuration (Preferences, Garmin)
    // sont des sous-parcours : ils passent au-dessus de l'onboarding, qui
    // reste lui-meme au-dessus du reste.
    val onboardingActive = !onboardingDone || onboardingRevision
    val setupKinds = setOf(RouteKind.Preferences, RouteKind.Garmin)
    if (onboardingActive && sorted.any { it.kind == RouteKind.Onboarding }) {
        val setup = sorted.filter { it.kind in setupKinds }
        if (setup.isNotEmpty()) {
            return sorted.filterNot { it.kind in setupKinds } + setup
        }
    }
    return sorted
}

/** Action exacte de la touche Retour pour l'état courant. */
enum class BackAction {
    ChapterCard,
    GuardianVictory,
    BiomeSplash,
    HuntResult,
    HuntAbandon,
    Resume,
    Onboarding,
    PostUpdate,
    Update,
    ImportPreview,
    OfflineReport,
    SpecialOutcome,
    Special,
    Inventory,
    Upgrades,
    Journal,
    StashItemDetail,
    ItemDetail,
    Chest,
    EndingPreview,
    EndingReplay,
    Ending,
    Hunt,
    Camp,
    Codex,
    Achievements,
    Oaths,
    Garmin,
    Preferences,
    Gate,
    None
}

fun UiState.backAction(state: GameState): BackAction {
    val top = navigationLayers(state).lastOrNull { it.blocking }
    return when (top) {
        is Route.ChapterCard -> BackAction.ChapterCard
        is Route.GuardianVictory -> BackAction.GuardianVictory
        is Route.BiomeSplash -> BackAction.BiomeSplash
        Route.HuntResult -> BackAction.HuntResult
        Route.HuntAbandonConfirm -> BackAction.HuntAbandon
        is Route.Resume -> BackAction.Resume
        Route.Onboarding -> BackAction.Onboarding
        is Route.PostUpdate -> BackAction.PostUpdate
        is Route.Update -> BackAction.Update
        is Route.ImportPreview -> BackAction.ImportPreview
        Route.OfflineReport -> BackAction.OfflineReport
        is Route.SpecialResult -> BackAction.SpecialOutcome
        Route.Special -> BackAction.Special
        Route.Inventory -> BackAction.Inventory
        Route.Upgrades -> BackAction.Upgrades
        Route.Journal -> BackAction.Journal
        is Route.StashItemDetail -> BackAction.StashItemDetail
        is Route.ItemDetail -> BackAction.ItemDetail
        Route.Chest -> BackAction.Chest
        Route.EndingPreview -> BackAction.EndingPreview
        Route.EndingReplay -> BackAction.EndingReplay
        Route.Oaths -> BackAction.Oaths
        Route.Ending -> BackAction.Ending
        Route.HuntBanner -> BackAction.Hunt
        Route.Camp -> BackAction.Camp
        Route.Codex -> BackAction.Codex
        Route.Achievements -> BackAction.Achievements
        Route.Garmin -> BackAction.Garmin
        Route.Preferences -> BackAction.Preferences
        Route.Gate -> BackAction.Gate
        Route.DayBanner -> BackAction.None
        null -> when (state.mode) {
            "hunt" -> BackAction.Hunt
            "gate" -> BackAction.Gate
            else -> BackAction.None
        }
    }
}

internal fun UiState.withPreferencesOpen(): UiState =
    copy(nav = nav.openPrimary(Route.Preferences))

internal fun UiState.withGarminOpen(): UiState =
    copy(nav = nav.openPrimary(Route.Garmin, keep = setOf(RouteKind.Preferences)))

internal fun UiState.closeGarminAndPreferences(): UiState =
    copy(nav = nav.remove(setOf(RouteKind.Garmin, RouteKind.Preferences)))

internal fun UiState.withCampOpen(): UiState =
    copy(nav = nav.openPrimary(Route.Camp))

internal fun UiState.withJournalOpen(keepCamp: Boolean = false): UiState =
    copy(
        nav = nav.openPrimary(
            Route.Journal,
            keep = if (keepCamp) setOf(RouteKind.Camp) else emptySet()
        )
    )

internal fun UiState.withInventoryOpen(keepCamp: Boolean = false): UiState =
    copy(
        nav = nav.openPrimary(
            Route.Inventory,
            keep = if (keepCamp) setOf(RouteKind.Camp) else emptySet()
        )
    )

internal fun UiState.withUpgradesOpen(keepCamp: Boolean = false): UiState =
    copy(
        nav = nav.openPrimary(
            Route.Upgrades,
            keep = if (keepCamp) setOf(RouteKind.Camp) else emptySet()
        )
    )

internal fun UiState.withCodexOpen(): UiState =
    copy(nav = nav.openPrimary(Route.Codex))

private fun NavState.keepUnderEndingDetails(): Set<RouteKind> = buildSet {
    if (has(RouteKind.EndingReplay)) add(RouteKind.Preferences)
    if (has(RouteKind.EndingPreview)) add(RouteKind.EndingPreview)
}

internal fun UiState.withAchievementsOpen(): UiState =
    copy(nav = nav.openPrimary(Route.Achievements, keep = nav.keepUnderEndingDetails()))

internal fun UiState.withOathsOpen(): UiState =
    copy(nav = nav.openPrimary(Route.Oaths, keep = nav.keepUnderEndingDetails()))

internal fun UiState.withChestOpen(): UiState =
    copy(nav = nav.openPrimary(Route.Chest))

/** Ouvre, met à jour ou ferme la fiche d'un objet de l'inventaire. */
internal fun UiState.withSelectedItem(item: Item?): UiState =
    if (item == null) copy(nav = nav.remove(RouteKind.ItemDetail))
    else copy(nav = nav.push(Route.ItemDetail(item)))

/** Ouvre, met à jour ou ferme la fiche d'un objet du dépôt. */
internal fun UiState.withSelectedStashItem(item: Item?): UiState =
    if (item == null) copy(nav = nav.remove(RouteKind.StashItemDetail))
    else copy(nav = nav.push(Route.StashItemDetail(item)))

internal fun UiState.dismissItemDetails(): UiState =
    copy(nav = nav.remove(setOf(RouteKind.ItemDetail, RouteKind.StashItemDetail)))

internal fun UiState.hasBlockingOverlay(): Boolean =
    nav.routes.any { it.blocking } || !onboardingDone || onboardingRevision

/**
 * Couches sur lesquelles une capsule contextuelle ne doit jamais etre rendue :
 * dialogues systeme (`AppDialog`/`AlertDialog`), ecrans transitoires bloquants
 * et ecrans qui ne font pas partie des hotes autorises.
 */
private val CAPSULE_BLOCKED_ROUTES = setOf(
    RouteKind.Ending,
    RouteKind.EndingPreview,
    RouteKind.EndingReplay,
    RouteKind.Oaths,
    RouteKind.Upgrades,
    RouteKind.StashItemDetail,
    RouteKind.Special,
    RouteKind.SpecialResult,
    RouteKind.OfflineReport,
    RouteKind.ImportPreview,
    RouteKind.Update,
    RouteKind.PostUpdate,
    RouteKind.Onboarding,
    RouteKind.Resume,
    RouteKind.HuntBanner,
    RouteKind.HuntAbandonConfirm,
    RouteKind.HuntResult,
    RouteKind.BiomeSplash,
    RouteKind.ChapterCard,
    RouteKind.GuardianVictory
)

/**
 * Vrai si [capsule] peut etre rendue au premier plan pour l'etat courant.
 * Une capsule active mais non admissible reste en pause d'interruption et
 * redevient visible des que cette condition repasse a vrai.
 */
fun UiState.capsuleHostEligible(
    state: GameState,
    capsule: CapsuleId? = activeCapsule
): Boolean {
    if (capsule == null) return false
    if (!onboardingDone || onboardingRevision || showOnboardingInvitation) return false
    if (nav.routes.any { it.kind in CAPSULE_BLOCKED_ROUTES }) return false
    // Fiches objet et coffre sont des Dialog systeme : leurs capsules
    // dediees sont rendues dans le meme Dialog (voile par-dessus la fiche).
    if (nav.has(RouteKind.ItemDetail) &&
        capsule != CapsuleId.FUSION && capsule != CapsuleId.UNIDENTIFIED
    ) return false
    if (nav.has(RouteKind.Chest) && capsule != CapsuleId.CHEST) return false
    // ABSENCE ouverte depuis le rapport vers le journal : on attend la
    // fermeture du journal pour ne pas la poser par-dessus.
    if (capsule == CapsuleId.ABSENCE && nav.has(RouteKind.Journal)) return false
    if (state.guardianVictoryQueue.isNotEmpty()) return false
    if (state.endingPending) return false
    if (state.offlineReport?.let { it.acknowledgedAt == 0L } == true) return false
    if (state.special != null || state.huntResult != null ||
        state.mode == "special" || state.mode == "gate"
    ) return false
    // SORTS n'apparait que pendant un combat de gardien confirme (hors Chasse et farm).
    if (capsule == CapsuleId.SPELLS) return state.isSpellsCapsuleFight()
    val fight = state.fight
    if (fight != null) {
        return when (capsule) {
            CapsuleId.PRESSURE ->
                fight.isBoss && !fight.farm && fight.pressureTriggered
            else -> false
        }
    }
    return true
}

internal fun GameState.isSpellsCapsuleFight(): Boolean {
    val fight = fight ?: return false
    return mode == "boss" && fight.isBoss && !fight.hunt && !fight.farm
}
