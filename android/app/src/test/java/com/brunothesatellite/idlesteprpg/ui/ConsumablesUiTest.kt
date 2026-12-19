package com.brunothesatellite.idlesteprpg.ui

import com.brunothesatellite.idlesteprpg.engine.GameEngine
import com.brunothesatellite.idlesteprpg.engine.GameState
import com.brunothesatellite.idlesteprpg.engine.deepCopy
import org.junit.Assert.assertEquals
import org.junit.Test

class ConsumablesUiTest {

    @Test
    fun clockSourceFollowsReplacedStateAfterTick() {
        val initial = GameState().apply {
            gameClockMs = 10_000L
            hp = 10.0
            consumables = mapOf("potion_soin" to 2, "fiole_rage" to 1)
        }
        GameEngine.startBoss(initial)
        initial.fight!!.healCooldownUntil = 13_000L
        val source = GameClockSource(initial)
        assertEquals(10_000L, source.now())
        val before = consumableCardStates(source.state, source.now())
            .first { it.template.id == "potion_soin" }
        assertEquals(3_000.0, before.remainingMs, 0.001)
        assertEquals(true, before.cooling)

        // Un tick remplace l'instance GameState : la source doit lire la
        // nouvelle horloge, pas rester figée sur l'ancienne capturée.
        val advanced = initial.deepCopy().apply { gameClockMs = 12_000L }
        source.state = advanced
        assertEquals(12_000L, source.now())
        val after = consumableCardStates(source.state, source.now())
            .first { it.template.id == "potion_soin" }
        assertEquals(1_000.0, after.remainingMs, 0.001)
        assertEquals(true, after.cooling)

        val expired = advanced.deepCopy().apply { gameClockMs = 13_000L }
        source.state = expired
        val ready = consumableCardStates(source.state, source.now())
            .first { it.template.id == "potion_soin" }
        assertEquals(0.0, ready.remainingMs, 0.001)
        assertEquals(false, ready.cooling)
        assertEquals(true, ready.usable)
    }

    @Test
    fun buffCardsAreNotCoolingDownButCombatItemsAreDisabledOutsideFight() {
        val state = GameState().apply {
            gameClockMs = 10_000L
            hp = 10.0
            consumables = mapOf("fiole_rage" to 1)
        }
        val outside = consumableCardStates(state, state.gameClockMs)
            .first { it.template.id == "fiole_rage" }
        assertEquals(0.0, outside.remainingMs, 0.001)
        assertEquals(false, outside.usable)

        GameEngine.startBoss(state)
        val inside = consumableCardStates(state, state.gameClockMs)
            .first { it.template.id == "fiole_rage" }
        assertEquals(true, inside.usable)
    }
}
