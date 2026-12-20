package com.brunothesatellite.idlesteprpg

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.brunothesatellite.idlesteprpg.engine.ChestData
import com.brunothesatellite.idlesteprpg.engine.GameEngine
import com.brunothesatellite.idlesteprpg.engine.GameState
import com.brunothesatellite.idlesteprpg.engine.GuardianVictorySummary
import com.brunothesatellite.idlesteprpg.engine.Item
import com.brunothesatellite.idlesteprpg.engine.SpecialOutcome
import com.brunothesatellite.idlesteprpg.engine.deepCopy
import com.brunothesatellite.idlesteprpg.ui.ChestDialog
import com.brunothesatellite.idlesteprpg.ui.InventoryOverlay
import com.brunothesatellite.idlesteprpg.ui.InventoryUiState
import com.brunothesatellite.idlesteprpg.ui.Dashboard
import com.brunothesatellite.idlesteprpg.ui.GuardianVictoryOverlay
import com.brunothesatellite.idlesteprpg.ui.ItemDialog
import com.brunothesatellite.idlesteprpg.ui.MarcheTheme
import com.brunothesatellite.idlesteprpg.ui.OnboardingOverlay
import com.brunothesatellite.idlesteprpg.ui.SpecialResultDialog
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class OverlayUiTest {

    @get:Rule
    val rule = createComposeRule()

    @Test
    fun chestDialogAlwaysOffersAWayToContinueWalking() {
        rule.setContent {
            MarcheTheme {
                ChestDialog(
                    chest = ChestData(
                        type = "fer",
                        quota = 400,
                        progress = 120.0,
                        goldMin = 130,
                        goldMax = 220
                    ),
                    state = GameState(mode = "chest"),
                    onForce = {},
                    onStop = {},
                    onDismiss = {}
                )
            }
        }
        rule.onNodeWithText("ARRÊTER LE FORÇAGE").assertExists()
        rule.onNodeWithText("MASQUER · LE FORÇAGE CONTINUE").assertExists()
    }

    @Test
    fun unidentifiedItemShowsIdentifyAction() {
        val item = Item(
            id = "mystery",
            name = "Objet mystérieux",
            slot = "weapon",
            rarity = "epic",
            icon = "item/mace2.png",
            level = 3,
            atk = 20,
            value = 100,
            identified = false
        )
        rule.setContent {
            MarcheTheme {
                ItemDialog(
                    item = item,
                    state = GameState().copy(inventory = listOf(item)),
                    onDismiss = {},
                    onEquip = {},
                    onSell = {},
                    onToggleLock = {},
                    onFuse = {},
                    onIdentify = {},
                    onReroll = {},
                    onUpgrade = {},
                    onDismantle = {},
                    onSendToStash = {}
                )
            }
        }
        rule.onNodeWithText("IDENTIFIER · 1 ÉCLAT").assertExists()
        rule.onNodeWithText("Objet mystérieux").assertExists()
    }

    @Test
    fun onboardingAdvancesThroughPages() {
        var advanced = false
        rule.setContent {
            MarcheTheme {
                OnboardingOverlay(
                    step = 1,
                    revision = false,
                    textScale = 1.35f,
                    notificationsEnabled = true,
                    stepSource = "garmin",
                    connected = false,
                    healthAvailable = true,
                    healthPermission = false,
                    sourceLater = false,
                    confirmSkip = false,
                    onBack = {},
                    onNext = { advanced = true },
                    onSkip = {},
                    onCancelSkip = {},
                    onConfirmSkip = {},
                    onTextScale = {},
                    onNotifications = {},
                    onConfigureGarmin = {},
                    onConfigureHealth = {},
                    onConfigureLater = {}
                )
            }
        }
        rule.onNodeWithText("VOS PAS FONT LE CHEMIN").assertExists()
        rule.onNodeWithText("CONTINUER").performClick()
        assertTrue(advanced)
    }

    @Test
    fun onboardingComfortStepShowsNotificationsChoice() {
        rule.setContent {
            MarcheTheme {
                OnboardingOverlay(
                    step = 2,
                    revision = false,
                    textScale = 1.35f,
                    notificationsEnabled = true,
                    stepSource = "garmin",
                    connected = false,
                    healthAvailable = true,
                    healthPermission = false,
                    sourceLater = false,
                    confirmSkip = false,
                    onBack = {},
                    onNext = {},
                    onSkip = {},
                    onCancelSkip = {},
                    onConfirmSkip = {},
                    onTextScale = {},
                    onNotifications = {},
                    onConfigureGarmin = {},
                    onConfigureHealth = {},
                    onConfigureLater = {}
                )
            }
        }
        rule.onNodeWithText("CONFORT").assertExists()
        rule.onNodeWithText("NOTIFICATIONS").assertExists()
        rule.onNodeWithText("OUI").assertExists()
    }

    @Test
    fun gambleResultIsVisible() {
        rule.setContent {
            MarcheTheme {
                SpecialResultDialog(
                    outcome = SpecialOutcome("Pari perdu · −100 or", false),
                    onDismiss = {}
                )
            }
        }
        rule.onNodeWithText("RÉSULTAT").assertExists()
        rule.onNodeWithText("Pari perdu · −100 or").assertExists()
        rule.onNodeWithText("CONTINUER").assertExists()
    }

    @Test
    fun fusionButtonIsActiveWithThreeEligibleItems() {
        val items = (1..4).map {
            Item("rare_$it", "Rare $it", "weapon", "rare", "item/mace2.png", 3, atk = 10 + it, value = 50)
        }
        rule.setContent {
            MarcheTheme {
                ItemDialog(
                    item = items.first(),
                    state = GameState(inventory = items),
                    onDismiss = {},
                    onEquip = {},
                    onSell = {},
                    onToggleLock = {},
                    onFuse = {},
                    onIdentify = {},
                    onReroll = {},
                    onUpgrade = {},
                    onDismantle = {},
                    onSendToStash = {}
                )
            }
        }
        rule.onNodeWithText("FUSIONNER").assertExists()
    }

    @Test
    fun fusionButtonShowsTheMissingCountWithTwoItems() {
        val items = (1..2).map {
            Item("rare_$it", "Rare $it", "weapon", "rare", "item/mace2.png", 3, atk = 10 + it, value = 50)
        }
        rule.setContent {
            MarcheTheme {
                ItemDialog(
                    item = items.first(),
                    state = GameState(inventory = items),
                    onDismiss = {},
                    onEquip = {},
                    onSell = {},
                    onToggleLock = {},
                    onFuse = {},
                    onIdentify = {},
                    onReroll = {},
                    onUpgrade = {},
                    onDismantle = {},
                    onSendToStash = {}
                )
            }
        }
        rule.onNodeWithText("FUSIONNER 2/3").assertExists()
    }

    @Test
    fun inventoryOverlayShowsConsumablesTab() {
        val state = GameState().copy(
            hp = 10.0,
            consumables = mapOf("potion_soin" to 2, "fiole_rage" to 1)
        )
        rule.setContent {
            MarcheTheme {
                InventoryOverlay(
                    state = state,
                    inventoryState = InventoryUiState(section = InventorySection.Consumables),
                    onUseConsumable = {},
                    onSelectItem = {},
                    onSellCommons = {},
                    onEquipBest = {},
                    onWithdrawStash = {},
                    onWithdrawStashItem = {},
                    onSelectStashItem = {},
                    onClose = {}
                )
            }
        }
        rule.onNodeWithText("INVENTAIRE").assertExists()
        rule.onNodeWithText("Potion de soin").assertExists()
        rule.onNodeWithText("Fiole de rage").assertExists()
    }

    @Test
    fun inventoryOverlaySwitchesToEquipmentTab() {
        rule.setContent {
            MarcheTheme {
                InventoryOverlay(
                    state = GameState(),
                    inventoryState = InventoryUiState(section = InventorySection.Consumables),
                    onUseConsumable = {},
                    onSelectItem = {},
                    onSellCommons = {},
                    onEquipBest = {},
                    onWithdrawStash = {},
                    onWithdrawStashItem = {},
                    onSelectStashItem = {},
                    onClose = {}
                )
            }
        }
        rule.onNodeWithText("Équipement").performClick()
        rule.onNodeWithText("Équiper le meilleur").assertExists()
        rule.onNodeWithText("Vendre les communs").assertExists()
    }

    @Test
    fun guardianVictoryShowsLootGainsAndClosesExplicitly() {
        var dismissed = false
        val item = Item(
            id = "boss_loot",
            name = "Lame des abysses",
            slot = "weapon",
            rarity = "rare",
            icon = "item/mace2.png",
            level = 28,
            atk = 42,
            hp = 120,
            value = 300,
            identified = true
        )
        val summary = GuardianVictorySummary(
            id = 42L,
            bossId = "lich",
            bossName = "Roi des Cryptes",
            bossIcon = "mon/lich.png",
            clearedFloor = 27,
            resultingFloor = 28,
            bossLevel = 28,
            modifier = "BERSERK",
            gold = 1234,
            xp = 456,
            levelBefore = 12,
            levelAfter = 13,
            shards = 3,
            rations = 2,
            item = item,
            itemNew = true,
            consumables = mapOf("potion_soin" to 1, "ecorce_fer" to 2),
            firstVictory = true
        )
        rule.setContent {
            MarcheTheme {
                GuardianVictoryOverlay(
                    summary = summary,
                    reducedMotion = true,
                    onDismiss = { dismissed = true }
                )
            }
        }
        rule.waitUntil(3_000L) {
            rule.onAllNodesWithText("GARDIEN VAINCU").fetchSemanticsNodes().isNotEmpty()
        }
        rule.onNodeWithText("GARDIEN VAINCU").assertExists()
        rule.onNodeWithText("Lame des abysses").assertExists()
        rule.onNodeWithText("Ajouté à l'inventaire").assertExists()
        rule.onNodeWithText("NOUVEAU").assertExists()
        rule.onNodeWithText("OR").assertExists()
        rule.onNodeWithText("+456").assertExists()
        rule.onNodeWithText("Niveau 12 → 13").assertExists()
        rule.onNodeWithText("ÉCLATS").assertExists()
        rule.onNodeWithText("RATIONS").assertExists()
        rule.onNodeWithText("Nouveau gardien inscrit au Codex").assertExists()
        rule.onNodeWithText("CONTINUER").performClick()
        assertTrue(dismissed)
    }

    @Test
    fun smitedGuardianShowsNoLootTitle() {
        val summary = GuardianVictorySummary(
            id = 43L,
            bossName = "Roi des Cryptes",
            bossIcon = "mon/lich.png",
            clearedFloor = 12,
            resultingFloor = 13,
            bossLevel = 14,
            smited = true,
            gold = 500,
            xp = 100
        )
        rule.setContent {
            MarcheTheme {
                GuardianVictoryOverlay(
                    summary = summary,
                    reducedMotion = true,
                    onDismiss = {}
                )
            }
        }
        rule.waitUntil(3_000L) {
            rule.onAllNodesWithText("GARDIEN FOUDROYÉ").fetchSemanticsNodes().isNotEmpty()
        }
        rule.onNodeWithText("GARDIEN FOUDROYÉ").assertExists()
        rule.onNodeWithText("Aucun butin — le Châtiment a foudroyé le gardien.").assertExists()
        rule.onNodeWithText("OR").assertExists()
        rule.onNodeWithText("ÉCLATS").assertDoesNotExist()
        rule.onNodeWithText("CONTINUER").assertExists()
    }

    @Test
    fun finalBossOffersToDiscoverTheEnding() {
        var dismissed = false
        val summary = GuardianVictorySummary(
            id = 44L,
            bossName = "L'Âme Première",
            bossIcon = "mon/cerebov.png",
            clearedFloor = 500,
            resultingFloor = 501,
            bossLevel = 501,
            gold = 50_000,
            xp = 5_000,
            ending = true,
            milestoneFloor = 500,
            milestoneGold = 250,
            milestoneShards = 8
        )
        rule.setContent {
            MarcheTheme {
                GuardianVictoryOverlay(
                    summary = summary,
                    reducedMotion = true,
                    onDismiss = { dismissed = true }
                )
            }
        }
        rule.waitUntil(3_000L) {
            rule.onAllNodesWithText("DÉCOUVRIR LA FIN").fetchSemanticsNodes().isNotEmpty()
        }
        rule.onNodeWithText("JALON · PALIER 500 FRANCHI").assertExists()
        rule.onNodeWithText("DÉCOUVRIR LA FIN").performClick()
        assertTrue(dismissed)
    }

    @Test
    fun inventoryConsumableCooldownAdvancesWithGameClock() {
        var state by mutableStateOf(GameState().apply {
            gameClockMs = 10_000L
            hp = 10.0
            consumables = mapOf("potion_soin" to 2)
        })
        GameEngine.startBoss(state)
        state.fight!!.healCooldownUntil = 13_000L
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val consumablesTab = context.getString(R.string.dashboard_consumables_tab, 2)
        rule.setContent {
            MarcheTheme {
                Dashboard(
                    state = state,
                    ui = UiState(),
                    activeTab = "inventory",
                    onSync = {},
                    onOpenSettings = {},
                    onOpenCamp = {},
                    onOpenJournal = {},
                    onOpenPreferences = {},
                    onBuyUpgrade = {},
                    onSelectItem = {},
                    onSellCommons = {},
                    onEquipBest = {},
                    onWithdrawStash = {},
                    onWithdrawStashItem = {},
                    onSelectStashItem = {},
                    onUseConsumable = {},
                    onToggleFarm = {},
                    onOpenCodex = {},
                    onOpenAchievements = {},
                    onSelectTab = {}
                )
            }
        }
        rule.onNodeWithText(consumablesTab).performClick()
        rule.onNodeWithText("3,0").assertExists()
        rule.runOnIdle {
            state = state.deepCopy().apply { gameClockMs = 12_000L }
        }
        rule.waitUntil(timeoutMillis = 2_000L) {
            rule.onAllNodesWithText("1,0").fetchSemanticsNodes().isNotEmpty()
        }
        rule.onNodeWithText("1,0").assertExists()
    }
}
