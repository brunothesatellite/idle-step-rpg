package com.brunothesatellite.idlesteprpg

import com.brunothesatellite.idlesteprpg.data.CapsuleId
import com.brunothesatellite.idlesteprpg.engine.FightData
import com.brunothesatellite.idlesteprpg.engine.GameState
import com.brunothesatellite.idlesteprpg.engine.OfflineReport
import com.brunothesatellite.idlesteprpg.engine.SpecialOutcome
import com.brunothesatellite.idlesteprpg.engine.defaultInventory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NavigationTest {

    private val item = defaultInventory().first()

    @Test
    fun defaultStateHasNoLayer() {
        val ui = UiState()
        assertTrue(ui.navigationLayers(GameState()).isEmpty())
        assertEquals(BackAction.None, ui.backAction(GameState()))
    }

    @Test
    fun preferencesReplaceCampAndCloseDetails() {
        val ui = UiState()
            .withCampOpen()
            .withSelectedItem(item)
            .withPreferencesOpen()

        assertTrue(ui.prefsOpen)
        assertFalse(ui.campOpen)
        assertNull(ui.selectedItem)
        assertEquals(
            listOf(RouteKind.Preferences),
            ui.navigationLayers(GameState()).map { it.kind }
        )
        assertEquals(BackAction.Preferences, ui.backAction(GameState()))
    }

    @Test
    fun garminKeepsPreferencesUnderneathAndBackClosesBoth() {
        val ui = UiState().withPreferencesOpen().withGarminOpen()

        assertTrue(ui.prefsOpen)
        assertTrue(ui.settingsOpen)
        assertEquals(
            listOf(RouteKind.Preferences, RouteKind.Garmin),
            ui.navigationLayers(GameState()).map { it.kind }
        )
        assertEquals(BackAction.Garmin, ui.backAction(GameState()))

        val closed = ui.closeGarminAndPreferences()
        assertFalse(closed.prefsOpen)
        assertFalse(closed.settingsOpen)
        assertTrue(closed.navigationLayers(GameState()).isEmpty())
    }

    @Test
    fun primaryScreensAreMutuallyExclusive() {
        var ui = UiState().withCampOpen()
        assertEquals(listOf(RouteKind.Camp), ui.navigationLayers(GameState()).map { it.kind })

        ui = ui.withJournalOpen()
        assertEquals(listOf(RouteKind.Journal), ui.navigationLayers(GameState()).map { it.kind })

        ui = ui.withInventoryOpen()
        assertEquals(listOf(RouteKind.Inventory), ui.navigationLayers(GameState()).map { it.kind })

        ui = ui.withUpgradesOpen()
        assertEquals(listOf(RouteKind.Upgrades), ui.navigationLayers(GameState()).map { it.kind })

        ui = ui.withChestOpen()
        assertEquals(listOf(RouteKind.Chest), ui.navigationLayers(GameState()).map { it.kind })

        ui = ui.withCodexOpen()
        assertEquals(listOf(RouteKind.Codex), ui.navigationLayers(GameState()).map { it.kind })
    }

    @Test
    fun dialogsStayAboveAPrimaryScreen() {
        val outcome = SpecialOutcome("Offrande acceptée", true)
        val withOutcome = UiState().withPreferencesOpen().let {
            it.copy(nav = it.nav.push(Route.SpecialResult(outcome)))
        }
        val ui = withOutcome.withCampOpen()

        assertFalse(ui.prefsOpen)
        assertTrue(ui.campOpen)
        assertEquals(
            listOf(RouteKind.Camp, RouteKind.SpecialResult),
            ui.navigationLayers(GameState()).map { it.kind }
        )
        assertEquals(BackAction.SpecialOutcome, ui.backAction(GameState()))
    }

    @Test
    fun itemAndStashDetailsAreUpdatedInPlace() {
        val other = defaultInventory().last()
        val ui = UiState().withSelectedItem(item).withSelectedItem(other)

        assertEquals(other, ui.selectedItem)
        assertEquals(
            listOf(RouteKind.ItemDetail),
            ui.navigationLayers(GameState()).map { it.kind }
        )
        assertEquals(BackAction.ItemDetail, ui.backAction(GameState()))

        val stash = UiState().withSelectedStashItem(item)
        assertEquals(BackAction.StashItemDetail, stash.backAction(GameState()))
    }

    @Test
    fun gateIsHiddenByScreensButAloneAtTheGate() {
        val gate = GameState().copy(mode = "gate")
        val alone = UiState()
        assertEquals(
            listOf(RouteKind.Gate),
            alone.navigationLayers(gate).map { it.kind }
        )
        assertEquals(BackAction.Gate, alone.backAction(gate))

        val covered = alone.withPreferencesOpen()
        assertFalse(covered.navigationLayers(gate).any { it.kind == RouteKind.Gate })
    }

    @Test
    fun huntUsesTheAbandonConfirmation() {
        val hunt = GameState().copy(mode = "hunt")
        val ui = UiState()
        assertEquals(
            listOf(RouteKind.HuntBanner),
            ui.navigationLayers(hunt).map { it.kind }
        )
        assertEquals(BackAction.Hunt, ui.backAction(hunt))
    }

    @Test
    fun huntWaitsUntilOpenScreensAreClosed() {
        val hunt = GameState().copy(mode = "hunt")
        val inSettings = UiState().withPreferencesOpen()
        assertEquals(BackAction.Preferences, inSettings.backAction(hunt))

        val withUpdate = UiState().copy(
            nav = NavState().push(
                Route.Update(
                    com.brunothesatellite.idlesteprpg.update.UpdateInfo(
                        tag = "v1",
                        version = "1.0",
                        releaseUrl = "https://example.test",
                        apkUrl = "https://example.test/app.apk",
                        sha256 = null
                    )
                )
            )
        )
        assertEquals(BackAction.Update, withUpdate.backAction(hunt))
    }

    @Test
    fun endingPreviewReplacesPendingEnding() {
        val ending = GameState().copy(endingPending = true)
        val pending = UiState()
        assertEquals(
            listOf(RouteKind.Ending),
            pending.navigationLayers(ending).map { it.kind }
        )
        assertEquals(BackAction.Ending, pending.backAction(ending))

        val preview = pending.copy(nav = pending.nav.push(Route.EndingPreview))
        assertEquals(
            listOf(RouteKind.EndingPreview),
            preview.navigationLayers(ending).map { it.kind }
        )
        assertEquals(BackAction.EndingPreview, preview.backAction(ending))
    }

    @Test
    fun resumeHidesTheOfflineReport() {
        val report = OfflineReport(days = 1, steps = 120, distanceMeters = 84)
        val offline = GameState().copy(offlineReport = report)
        val ui = UiState()
        assertEquals(
            listOf(RouteKind.OfflineReport),
            ui.navigationLayers(offline).map { it.kind }
        )
        assertEquals(BackAction.OfflineReport, ui.backAction(offline))

        val resume = ui.copy(
            nav = ui.nav.push(
                Route.Resume(ResumeUi(0L, ResumePhase.SIMULATING, "Garmin"))
            )
        )
        assertFalse(resume.navigationLayers(offline).any { it.kind == RouteKind.OfflineReport })
        assertEquals(BackAction.Resume, resume.backAction(offline))
    }

    @Test
    fun offlineReportIsShownBeforeGuardianVictory() {
        val report = OfflineReport(days = 0, steps = 0, distanceMeters = 0, minutes = 10)
        val summary = com.brunothesatellite.idlesteprpg.engine.GuardianVictorySummary(
            id = 9L,
            bossName = "Roi des Cryptes",
            clearedFloor = 10,
            resultingFloor = 11
        )
        val state = GameState().copy(
            offlineReport = report,
            guardianVictoryQueue = listOf(summary)
        )
        val ui = UiState()
        val layers = ui.navigationLayers(state).map { it.kind }
        assertTrue(RouteKind.OfflineReport in layers)
        assertFalse(RouteKind.GuardianVictory in layers)
        assertEquals(BackAction.OfflineReport, ui.backAction(state))

        val reportDismissed = state.copy(offlineReport = null)
        val afterLayers = ui.navigationLayers(reportDismissed).map { it.kind }
        assertFalse(RouteKind.OfflineReport in afterLayers)
        assertTrue(RouteKind.GuardianVictory in afterLayers)
        assertEquals(BackAction.GuardianVictory, ui.backAction(reportDismissed))

        val journalOpen = ui.withJournalOpen()
        val journalLayers = journalOpen.navigationLayers(reportDismissed).map { it.kind }
        assertTrue(RouteKind.Journal in journalLayers)
        assertFalse(RouteKind.GuardianVictory in journalLayers)
        assertEquals(BackAction.Journal, journalOpen.backAction(reportDismissed))

        val journalClosed = journalOpen.copy(
            nav = journalOpen.nav.remove(RouteKind.Journal)
        )
        assertTrue(RouteKind.GuardianVictory in journalClosed.navigationLayers(reportDismissed).map { it.kind })
    }

    @Test
    fun biomeSplashIsTheTopMostLayer() {
        val withPrefs = UiState().withPreferencesOpen()
        val ui = withPrefs.copy(
            nav = withPrefs.nav.push(Route.BiomeSplash(BiomeSplashUi("forge")))
        )

        assertEquals(BackAction.BiomeSplash, ui.backAction(GameState()))
    }

    @Test
    fun chapterCardSitsAboveTheGateAndClosesOnBack() {
        val gate = GameState().copy(mode = "gate")
        val ui = UiState().copy(
            nav = NavState().push(
                Route.ChapterCard(ChapterCardUi("boss:Héraut du Trône", ChapterCardKind.BOSS))
            )
        )

        assertEquals(
            listOf(RouteKind.ChapterCard),
            ui.navigationLayers(gate).map { it.kind }
        )
        assertEquals(BackAction.ChapterCard, ui.backAction(gate))
    }

    @Test
    fun onboardingSetupScreensSitAboveOnboarding() {
        val ui = UiState(onboardingDone = false).withPreferencesOpen()

        assertEquals(
            listOf(RouteKind.Onboarding, RouteKind.Preferences),
            ui.navigationLayers(GameState()).map { it.kind }
        )
        assertEquals(BackAction.Preferences, ui.backAction(GameState()))
        assertTrue(ui.hasBlockingOverlay())
    }

    @Test
    fun revisionShowsOnboardingEvenWhenDone() {
        val ui = UiState(onboardingDone = true, onboardingRevision = true)

        assertEquals(
            listOf(RouteKind.Onboarding),
            ui.navigationLayers(GameState()).map { it.kind }
        )
        assertEquals(BackAction.Onboarding, ui.backAction(GameState()))
        assertTrue(ui.hasBlockingOverlay())
    }

    @Test
    fun gameScreensMatchTheTickGuard() {
        assertFalse(UiState().nav.hasGameScreens())
        assertTrue(UiState().withPreferencesOpen().nav.hasGameScreens())
        assertTrue(UiState().withCampOpen().nav.hasGameScreens())
        assertTrue(UiState().withInventoryOpen().nav.hasGameScreens())
        assertTrue(UiState().withUpgradesOpen().nav.hasGameScreens())
        assertFalse(UiState().withSelectedItem(item).nav.hasGameScreens())
    }

    @Test
    fun inventoryOpenedFromCampKeepsCampUnderneath() {
        val ui = UiState().withCampOpen().withInventoryOpen(keepCamp = true)

        assertEquals(
            listOf(RouteKind.Camp, RouteKind.Inventory),
            ui.navigationLayers(GameState()).map { it.kind }
        )
        assertEquals(BackAction.Inventory, ui.backAction(GameState()))

        val closed = ui.copy(nav = ui.nav.remove(RouteKind.Inventory))
        assertEquals(
            listOf(RouteKind.Camp),
            closed.navigationLayers(GameState()).map { it.kind }
        )
        assertEquals(BackAction.Camp, closed.backAction(GameState()))
    }

    @Test
    fun journalOpenedFromCampKeepsCampUnderneath() {
        val ui = UiState().withCampOpen().withJournalOpen(keepCamp = true)

        assertEquals(
            listOf(RouteKind.Camp, RouteKind.Journal),
            ui.navigationLayers(GameState()).map { it.kind }
        )
        assertEquals(BackAction.Journal, ui.backAction(GameState()))

        val closed = ui.copy(nav = ui.nav.remove(RouteKind.Journal))
        assertEquals(
            listOf(RouteKind.Camp),
            closed.navigationLayers(GameState()).map { it.kind }
        )
        assertEquals(BackAction.Camp, closed.backAction(GameState()))
    }

    @Test
    fun upgradesOpenedFromCampKeepsCampUnderneath() {
        val ui = UiState().withCampOpen().withUpgradesOpen(keepCamp = true)

        assertEquals(
            listOf(RouteKind.Camp, RouteKind.Upgrades),
            ui.navigationLayers(GameState()).map { it.kind }
        )
        assertEquals(BackAction.Upgrades, ui.backAction(GameState()))

        val closed = ui.copy(nav = ui.nav.remove(RouteKind.Upgrades))
        assertEquals(
            listOf(RouteKind.Camp),
            closed.navigationLayers(GameState()).map { it.kind }
        )
        assertEquals(BackAction.Camp, closed.backAction(GameState()))
    }

    @Test
    fun itemDetailsSitAboveInventory() {
        val ui = UiState().withInventoryOpen().withSelectedItem(item)

        assertEquals(
            listOf(RouteKind.Inventory, RouteKind.ItemDetail),
            ui.navigationLayers(GameState()).map { it.kind }
        )
        assertEquals(BackAction.ItemDetail, ui.backAction(GameState()))
    }

    @Test
    fun blockingOverlayCoversDialogsButNotTheMainScreen() {
        assertFalse(UiState().hasBlockingOverlay())
        assertTrue(UiState().withSelectedItem(item).hasBlockingOverlay())
        assertTrue(
            UiState().copy(
                nav = NavState().push(Route.ImportPreview(
                    com.brunothesatellite.idlesteprpg.data.SaveSummary(
                        level = 1, floor = 1, gold = 0, day = "2026-12-02", items = 0, version = 12
                    )
                ))
            ).hasBlockingOverlay()
        )
    }

    @Test
    fun achievementsScreenPausesTheGameAndClosesWithBack() {
        val ui = UiState().withAchievementsOpen()

        assertTrue(ui.nav.hasGameScreens())
        assertEquals(
            listOf(RouteKind.Achievements),
            ui.navigationLayers(GameState()).map { it.kind }
        )
        assertEquals(BackAction.Achievements, ui.backAction(GameState()))
    }

    @Test
    fun layerOrderIsTheRenderingOrder() {
        assertEquals(
            listOf(
                "DayBanner",
                "Preferences",
                "Garmin",
                "Codex",
                "Camp",
                "Gate",
                "Ending",
                "EndingPreview",
                "EndingReplay",
                "Achievements",
                "Oaths",
                "Chest",
                "Inventory",
                "Upgrades",
                "ItemDetail",
                "StashItemDetail",
                "Journal",
                "Special",
                "SpecialResult",
                "OfflineReport",
                "ImportPreview",
                "Update",
                "PostUpdate",
                "Onboarding",
                "Resume",
                "HuntBanner",
                "HuntAbandonConfirm",
                "HuntResult",
                "BiomeSplash",
                "ChapterCard",
                "GuardianVictory"
            ),
            RouteKind.entries.map { it.name }
        )
    }

    @Test
    fun guardianVictorySitsAboveEndingAndClosesOnBack() {
        val summary = com.brunothesatellite.idlesteprpg.engine.GuardianVictorySummary(
            id = 7L,
            bossName = "Roi des Cryptes",
            clearedFloor = 10,
            resultingFloor = 11
        )
        val state = GameState().copy(
            endingPending = true,
            guardianVictoryQueue = listOf(summary)
        )
        val ui = UiState()

        assertEquals(
            listOf(RouteKind.Ending, RouteKind.GuardianVictory),
            ui.navigationLayers(state).map { it.kind }
        )
        assertEquals(BackAction.GuardianVictory, ui.backAction(state))
    }

    @Test
    fun capsuleIsHiddenUnderDialogsAndBlockingOverlays() {
        val state = GameState()
        val capsule = UiState(activeCapsule = CapsuleId.FUSION)

        assertTrue(capsule.capsuleHostEligible(state))
        assertFalse(capsule.capsuleHostEligible(GameState(guardianVictoryQueue = listOf(
            com.brunothesatellite.idlesteprpg.engine.GuardianVictorySummary(id = 1L)
        ))))
        assertTrue(capsule.withSelectedItem(item).capsuleHostEligible(state))
        assertFalse(
            UiState(activeCapsule = CapsuleId.CHEST).withSelectedItem(item)
                .capsuleHostEligible(state)
        )
        assertTrue(
            UiState(activeCapsule = CapsuleId.CHEST).withChestOpen()
                .capsuleHostEligible(state)
        )
        assertFalse(capsule.withChestOpen().capsuleHostEligible(state))
        assertTrue(capsule.withInventoryOpen().withSelectedItem(item).capsuleHostEligible(state))
        assertTrue(capsule.withInventoryOpen().capsuleHostEligible(state))
        assertTrue(capsule.withCampOpen().capsuleHostEligible(state))
    }

    @Test
    fun pressureCapsuleIsTheOnlyOneAllowedDuringABossFight() {
        val fight = FightData(
            enemyName = "Gardien",
            enemyIcon = "mon/dispater.png",
            enemyLevel = 10,
            enemyHp = 500.0,
            enemyMaxHp = 1000.0,
            enemyAtk = 10.0,
            enemyIntervalMs = 900,
            gold = 10,
            xp = 10,
            isBoss = true,
            pressureTriggered = true
        )
        val state = GameState(mode = "boss", fight = fight)
        assertTrue(UiState(activeCapsule = CapsuleId.PRESSURE).capsuleHostEligible(state))
        assertTrue(UiState(activeCapsule = CapsuleId.SPELLS).capsuleHostEligible(state))
        assertFalse(UiState(activeCapsule = CapsuleId.OATHS).capsuleHostEligible(state))
        assertFalse(
            UiState(activeCapsule = CapsuleId.PRESSURE).withSelectedItem(item)
                .capsuleHostEligible(state)
        )
    }

    @Test
    fun spellsCapsuleRequiresAConfirmedGuardianFight() {
        val guardianFight = FightData(
            enemyName = "Gardien",
            enemyIcon = "mon/dispater.png",
            enemyLevel = 10,
            enemyHp = 500.0,
            enemyMaxHp = 1000.0,
            enemyAtk = 10.0,
            enemyIntervalMs = 900,
            gold = 10,
            xp = 10,
            isBoss = true
        )
        val spells = UiState(activeCapsule = CapsuleId.SPELLS)
        val bossState = GameState(mode = "boss", fight = guardianFight)
        assertTrue(bossState.isSpellsCapsuleFight())
        assertTrue(spells.capsuleHostEligible(bossState))

        val normalFight = guardianFight.copy(enemyName = "Loup", isBoss = false)
        val normalState = GameState(mode = "walk", fight = normalFight)
        assertFalse(normalState.isSpellsCapsuleFight())
        assertFalse(spells.capsuleHostEligible(normalState))

        val farmState = GameState(mode = "boss", fight = guardianFight.copy(farm = true))
        assertFalse(farmState.isSpellsCapsuleFight())
        assertFalse(spells.capsuleHostEligible(farmState))

        val huntState = GameState(mode = "hunt", fight = guardianFight.copy(hunt = true))
        assertFalse(huntState.isSpellsCapsuleFight())
        assertFalse(spells.capsuleHostEligible(huntState))

        assertFalse(spells.capsuleHostEligible(GameState(mode = "boss")))
        assertFalse(spells.capsuleHostEligible(GameState(mode = "walk", fight = guardianFight)))
    }

    @Test
    fun endingDetailsAndReplaySitAboveEndingAndCloseBackToIt() {
        val endingState = GameState(endingPending = true)
        val base = UiState()

        val withAchievements = base.withAchievementsOpen()
        assertEquals(
            listOf(RouteKind.Ending, RouteKind.Achievements),
            withAchievements.navigationLayers(endingState).map { it.kind }
        )
        assertEquals(BackAction.Achievements, withAchievements.backAction(endingState))

        val withOaths = base.withOathsOpen()
        assertEquals(
            listOf(RouteKind.Ending, RouteKind.Oaths),
            withOaths.navigationLayers(endingState).map { it.kind }
        )
        assertEquals(BackAction.Oaths, withOaths.backAction(endingState))

        val preview = base.copy(nav = NavState().push(Route.EndingPreview))
        val previewOaths = preview.withOathsOpen()
        assertEquals(
            listOf(RouteKind.EndingPreview, RouteKind.Oaths),
            previewOaths.navigationLayers(endingState).map { it.kind }
        )
        assertEquals(BackAction.Oaths, previewOaths.backAction(endingState))
        assertEquals(
            listOf(RouteKind.EndingPreview),
            previewOaths.nav.remove(RouteKind.Oaths).routes.map { it.kind }
        )
        val previewAchievements = preview.withAchievementsOpen()
        assertEquals(
            listOf(RouteKind.EndingPreview, RouteKind.Achievements),
            previewAchievements.navigationLayers(endingState).map { it.kind }
        )
        assertEquals(BackAction.Achievements, previewAchievements.backAction(endingState))

        val replay = base
            .withPreferencesOpen()
            .let { it.copy(nav = it.nav.push(Route.EndingReplay)) }
        assertEquals(
            listOf(RouteKind.Preferences, RouteKind.EndingReplay),
            replay.navigationLayers(GameState()).map { it.kind }
        )
        assertEquals(BackAction.EndingReplay, replay.backAction(GameState()))

        val replayOaths = replay.withOathsOpen()
        assertEquals(
            listOf(RouteKind.Preferences, RouteKind.EndingReplay, RouteKind.Oaths),
            replayOaths.navigationLayers(GameState()).map { it.kind }
        )
        assertEquals(BackAction.Oaths, replayOaths.backAction(GameState()))

        val replayAchievements = replay.withAchievementsOpen()
        assertEquals(
            listOf(RouteKind.Preferences, RouteKind.EndingReplay, RouteKind.Achievements),
            replayAchievements.navigationLayers(GameState()).map { it.kind }
        )
        assertEquals(BackAction.Achievements, replayAchievements.backAction(GameState()))
        assertTrue(replayAchievements.nav.hasGameScreens())
        val afterBack = replayAchievements.nav
            .remove(RouteKind.Achievements)
            .remove(RouteKind.EndingReplay)
        assertEquals(listOf(RouteKind.Preferences), afterBack.routes.map { it.kind })
    }

    @Test
    fun capsuleWaitsForOfflineReportAndOnboardingRevision() {
        val report = OfflineReport(
            days = 0, steps = 0, distanceMeters = 0, minutes = 10, acknowledgedAt = 0L
        )
        val capsule = UiState(activeCapsule = CapsuleId.ABSENCE)
        assertFalse(capsule.capsuleHostEligible(GameState(offlineReport = report)))
        assertTrue(
            capsule.capsuleHostEligible(
                GameState(offlineReport = report.copy(acknowledgedAt = 1L))
            )
        )
        assertFalse(
            capsule.copy(onboardingRevision = true).capsuleHostEligible(GameState())
        )
        assertFalse(capsule.withJournalOpen().capsuleHostEligible(GameState()))
        assertTrue(
            capsule.withJournalOpen().capsuleHostEligible(
                GameState(offlineReport = report.copy(acknowledgedAt = 1L))
            ).not()
        )
    }
}
