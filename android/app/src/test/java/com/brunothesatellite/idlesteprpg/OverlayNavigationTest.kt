package com.brunothesatellite.idlesteprpg

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OverlayNavigationTest {

    @Test
    fun preferencesCloseOtherTopLevelScreens() {
        val ui = UiState(
            campOpen = true,
            settingsOpen = true,
            codexOpen = true,
            journalOpen = true,
            consumablesOpen = true,
            chestOpen = true
        ).withPreferencesOpen()

        assertTrue(ui.prefsOpen)
        assertFalse(ui.settingsOpen)
        assertFalse(ui.campOpen)
        assertFalse(ui.codexOpen)
        assertFalse(ui.journalOpen)
        assertFalse(ui.consumablesOpen)
        assertFalse(ui.chestOpen)
    }

    @Test
    fun garminKeepsPreferencesAsParentButClosesCamp() {
        val ui = UiState(
            prefsOpen = true,
            campOpen = true,
            codexOpen = true,
            journalOpen = true
        ).withGarminOpen()

        assertTrue(ui.settingsOpen)
        assertTrue(ui.prefsOpen)
        assertFalse(ui.campOpen)
        assertFalse(ui.codexOpen)
        assertFalse(ui.journalOpen)
    }

    @Test
    fun backFromGarminClosesBothSettingsLayers() {
        val ui = UiState(settingsOpen = true, prefsOpen = true).closeGarminAndPreferences()

        assertFalse(ui.settingsOpen)
        assertFalse(ui.prefsOpen)
    }

    @Test
    fun campClosesSettingsAndPreferences() {
        val ui = UiState(
            settingsOpen = true,
            prefsOpen = true,
            codexOpen = true,
            journalOpen = true
        ).withCampOpen()

        assertTrue(ui.campOpen)
        assertFalse(ui.settingsOpen)
        assertFalse(ui.prefsOpen)
        assertFalse(ui.codexOpen)
        assertFalse(ui.journalOpen)
    }

    @Test
    fun journalClosesCampButKeepsASingleScreen() {
        val ui = UiState(campOpen = true, settingsOpen = true).withJournalOpen()

        assertTrue(ui.journalOpen)
        assertFalse(ui.campOpen)
        assertFalse(ui.settingsOpen)
    }

    @Test
    fun consumablesKeepCampAsParent() {
        val ui = UiState(campOpen = true, settingsOpen = true).withConsumablesOpen()

        assertTrue(ui.consumablesOpen)
        assertTrue(ui.campOpen)
        assertFalse(ui.settingsOpen)
    }

    @Test
    fun codexClosesOtherTopLevelScreens() {
        val ui = UiState(
            settingsOpen = true,
            prefsOpen = true,
            campOpen = true,
            journalOpen = true
        ).withCodexOpen()

        assertTrue(ui.codexOpen)
        assertFalse(ui.settingsOpen)
        assertFalse(ui.prefsOpen)
        assertFalse(ui.campOpen)
        assertFalse(ui.journalOpen)
    }

    @Test
    fun blockingOverlayDetectsAnOpenScreen() {
        assertTrue(UiState(campOpen = true).hasBlockingOverlay())
        assertTrue(UiState(selectedItem = null, chestOpen = true).hasBlockingOverlay())
        assertFalse(UiState().hasBlockingOverlay())
    }
}
