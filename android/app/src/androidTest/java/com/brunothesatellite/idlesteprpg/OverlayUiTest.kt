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
import com.brunothesatellite.idlesteprpg.engine.Item
import com.brunothesatellite.idlesteprpg.engine.SpecialOutcome
import com.brunothesatellite.idlesteprpg.engine.deepCopy
import com.brunothesatellite.idlesteprpg.ui.ChestDialog
import com.brunothesatellite.idlesteprpg.ui.ConsumablesOverlay
import com.brunothesatellite.idlesteprpg.ui.Dashboard
import com.brunothesatellite.idlesteprpg.ui.ItemDialog
import com.brunothesatellite.idlesteprpg.ui.MarcheTheme
import com.brunothesatellite.idlesteprpg.ui.OnboardingOverlay
import com.brunothesatellite.idlesteprpg.ui.SpecialResultDialog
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
        var finished = false
        rule.setContent {
            MarcheTheme {
                OnboardingOverlay(
                    onFinish = { finished = true },
                    onConnect = {},
                    onHealth = {}
                )
            }
        }
        rule.onNodeWithText("SUIVANT").performClick()
        rule.onNodeWithText("SOURCE DE PAS").assertExists()
        rule.onNodeWithText("PASSER").performClick()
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
    fun consumablesOverlayShowsOwnedItems() {
        val state = GameState().copy(
            hp = 10.0,
            consumables = mapOf("potion_soin" to 2, "fiole_rage" to 1)
        )
        rule.setContent {
            MarcheTheme {
                ConsumablesOverlay(state = state, onUse = {}, onClose = {})
            }
        }
        rule.onNodeWithText("SAC DE CONSOMMABLES").assertExists()
        rule.onNodeWithText("Potion de soin").assertExists()
        rule.onNodeWithText("Fiole de rage").assertExists()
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
