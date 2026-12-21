package com.brunothesatellite.idlesteprpg

import com.brunothesatellite.idlesteprpg.engine.ANNEXES
import com.brunothesatellite.idlesteprpg.engine.GameEngine
import com.brunothesatellite.idlesteprpg.engine.GameState
import com.brunothesatellite.idlesteprpg.engine.allMobTemplates
import com.brunothesatellite.idlesteprpg.engine.isMobDiscovered
import com.brunothesatellite.idlesteprpg.engine.mobLocation
import com.brunothesatellite.idlesteprpg.engine.statsOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HuntTest {

    private fun walkState(): GameState = GameState().apply {
        floor = 1
        level = 30
        mode = "walk"
        distance = 42.0
        nextFight = 50
        hp = 500.0
    }

    @Test
    fun huntStartsOnThePathAndKeepsPosition() {
        val state = walkState()
        val mob = allMobTemplates().first { it.id == "vampire" }

        assertTrue(GameEngine.canHunt(state, mob))
        assertTrue(GameEngine.startHunt(state, "vampire"))

        assertEquals("hunt", state.mode)
        assertEquals(42.0, state.distance, 0.001)
        assertEquals(50, state.nextFight)
        assertEquals(1, state.floor)
        assertTrue(state.fight!!.hunt)
        assertEquals("vampire", state.fight!!.enemyId)
        assertEquals("vampire", state.hunt!!.mobId)
    }

    @Test
    fun huntIsRefusedForKnownLockedOrBusyMobs() {
        val state = walkState()
        val vampire = allMobTemplates().first { it.id == "vampire" }
        val throneMob = allMobTemplates().first {
            mobLocation(it.name)?.biomeKey == "throne"
        }

        assertFalse(GameEngine.canHunt(state, throneMob))
        state.bestiary = mapOf("vampire" to 1)
        assertFalse(GameEngine.canHunt(state, vampire))

        state.bestiary = emptyMap()
        state.mode = "fight"
        assertFalse(GameEngine.canHunt(state, vampire))
    }

    @Test
    fun huntVictoryOnlyFillsBestiary() {
        val state = walkState()
        state.gold = 123
        state.rations = 3
        state.mobsSinceRare = 2
        val goldBefore = state.gold
        val xpBefore = state.xp
        val killsBefore = state.kills
        val rationsBefore = state.rations
        val rareBefore = state.mobsSinceRare
        val hpBefore = state.hp

        assertTrue(GameEngine.startHunt(state, "vampire"))
        val fight = state.fight!!
        fight.elapsedMs = 5_000.0
        GameEngine.victory(state, fight)

        assertEquals("walk", state.mode)
        assertNull(state.hunt)
        assertNull(state.fight)
        assertEquals(1, state.bestiary["vampire"])
        assertEquals("hunt", state.firstSeen["vampire"]?.source)
        assertEquals("won", state.huntResult?.outcome)
        assertEquals(hpBefore, state.hp, 0.001)
        assertEquals(goldBefore, state.gold)
        assertEquals(xpBefore, state.xp)
        assertEquals(killsBefore, state.kills)
        assertEquals(rationsBefore, state.rations)
        assertEquals(rareBefore, state.mobsSinceRare)
        assertEquals(0, state.telemetry.normalFights)
        assertEquals(true, state.lastFightWon)
        assertEquals(42.0, state.distance, 0.001)
        assertEquals(50, state.nextFight)
    }

    @Test
    fun huntDefeatCapsHpWithoutRetreatOrTenacity() {
        val state = walkState()
        state.level = 1
        val maxHp = statsOf(state).maxHp.toDouble()
        val distanceBefore = state.distance
        val nextFightBefore = state.nextFight

        assertTrue(GameEngine.startHunt(state, "bone_dragon_ancient"))
        state.fight!!.enemyAtk = 1_000_000_000.0
        GameEngine.tick(state, 10_000.0)

        assertEquals("walk", state.mode)
        assertNull(state.hunt)
        assertNull(state.fight)
        assertEquals("lost", state.huntResult?.outcome)
        assertEquals(0, state.retreats)
        assertEquals(0, state.tenacity.stacks)
        assertEquals(0, state.telemetry.normalFights)
        assertEquals(distanceBefore, state.distance, 0.001)
        assertEquals(nextFightBefore, state.nextFight)
        assertEquals(maxHp * 0.6, state.hp, 0.01)
        assertEquals(false, state.lastFightWon)
    }

    @Test
    fun huntAbandonKeepsDamageAndPosition() {
        val state = walkState()
        val maxHp = statsOf(state).maxHp.toDouble()
        assertTrue(GameEngine.startHunt(state, "vampire"))
        state.hp = maxHp * 0.35

        assertTrue(GameEngine.abandonHunt(state))

        assertEquals("walk", state.mode)
        assertNull(state.hunt)
        assertNull(state.fight)
        assertEquals(maxHp * 0.35, state.hp, 0.01)
        assertEquals("abandoned", state.huntResult?.outcome)
        assertEquals(false, state.lastFightWon)
        assertEquals(42.0, state.distance, 0.001)
        assertEquals(50, state.nextFight)
    }

    @Test
    fun huntIsCancelledBeforeAbsenceSimulation() {
        val state = walkState()
        val maxHp = statsOf(state).maxHp.toDouble()
        assertTrue(GameEngine.startHunt(state, "vampire"))
        state.hp = maxHp * 0.4

        GameEngine.simulateAbsence(state, 0L)

        assertEquals("walk", state.mode)
        assertNull(state.hunt)
        assertNull(state.fight)
        assertEquals(maxHp * 0.4, state.hp, 0.01)
        assertTrue(isMobDiscovered(state, "vampire").not())
    }

    @Test
    fun annexIsCancelledCleanlyOnPause() {
        val state = walkState()
        state.floor = 100
        val annex = ANNEXES.first()
        val maxHp = statsOf(state).maxHp.toDouble()
        assertTrue(GameEngine.startAnnex(state, annex.key))
        assertEquals("hunt", state.mode)
        assertEquals(annex.key, state.annexActive)
        state.hp = maxHp * 0.4

        GameEngine.cancelHuntOnPause(state)

        assertEquals("walk", state.mode)
        assertNull(state.hunt)
        assertNull(state.fight)
        assertNull(state.annexActive)
        assertEquals(0, state.annexStep)
        assertNull(state.huntResult)
        assertEquals(maxHp * 0.4, state.hp, 0.01)
        assertEquals(false, annex.key in state.annexCleared)
        assertEquals(0, state.huntsCompleted)
        assertTrue(state.journal.any { it.text.contains("Annexe interrompue") })
        assertTrue(GameEngine.canStartAnnex(state, annex.key))
    }

    @Test
    fun orphanAnnexIsRepairedOnLoad() {
        val state = walkState()
        state.floor = 100
        val annex = ANNEXES.first()
        state.annexActive = annex.key
        state.annexStep = 2
        state.mode = "walk"
        state.hunt = null
        state.fight = null
        state.hp = 77.0

        GameEngine.migrate(state)

        assertEquals("walk", state.mode)
        assertNull(state.annexActive)
        assertEquals(0, state.annexStep)
        assertEquals(77.0, state.hp, 0.01)
        assertTrue(state.journal.any { it.text.contains("Annexe interrompue") })
        assertTrue(GameEngine.canStartAnnex(state, annex.key))
    }
}
