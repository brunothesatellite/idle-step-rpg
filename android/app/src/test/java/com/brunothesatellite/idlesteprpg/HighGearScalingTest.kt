package com.brunothesatellite.idlesteprpg

import com.brunothesatellite.idlesteprpg.engine.Balance
import com.brunothesatellite.idlesteprpg.engine.GameEngine
import org.junit.Assert.assertEquals
import org.junit.Test

class HighGearScalingTest {

    @Test
    fun normalEhpRangeKeepsHistoricAttackCap() {
        // Paliers sous la pression pleine : rampe locale inchangée.
        assertEquals(1.0, GameEngine.bossAtkPowerFor(72, 1.0), 1e-9)
        assertEquals(1.355, GameEngine.bossAtkPowerFor(72, 1.815), 1e-9)
        assertEquals(1.355, GameEngine.bossAtkPowerFor(72, 8.0), 1e-9)

        // Paliers 81+ : plafond ×1,40 inchangé jusqu'au genou de ratio 3,5.
        assertEquals(1.0, GameEngine.bossAtkPowerFor(100, 1.0), 1e-9)
        assertEquals(1.40, GameEngine.bossAtkPowerFor(100, 2.8), 1e-9)
        assertEquals(1.40, GameEngine.bossAtkPowerFor(100, 3.5), 1e-9)
        assertEquals(1.40, GameEngine.bossAtkPowerFor(222, 3.5), 1e-9)
    }

    @Test
    fun extremeEhpRatioGetsSoftAttackExtensionAfterFloor81() {
        // Rapport release réel : ratio EHP ~3,81 au palier 222.
        val release = GameEngine.bossAtkPowerFor(222, 3.809)
        assertEquals(
            1.40 + (Balance.Target.BOSS_POWER_ATK_HIGH_MAX - 1.40) *
                ((3.809 - Balance.Target.BOSS_POWER_ATK_HIGH_KNEE) /
                    (Balance.Target.BOSS_POWER_ATK_HIGH_REF -
                        Balance.Target.BOSS_POWER_ATK_HIGH_KNEE)),
            release,
            1e-9
        )
        assertEquals(1.4 + 0.6 * (0.309 / 0.5), release, 0.001)
        assertEquals(1.771, release, 0.001)
        assertEquals(2.0, GameEngine.bossAtkPowerFor(222, 4.0), 1e-9)
        assertEquals(2.0, GameEngine.bossAtkPowerFor(222, 8.0), 1e-9)
        // Le boss final garde son propre plafond historique.
        assertEquals(2.5, GameEngine.bossAtkPowerFor(500, 8.0), 1e-9)
    }
}
