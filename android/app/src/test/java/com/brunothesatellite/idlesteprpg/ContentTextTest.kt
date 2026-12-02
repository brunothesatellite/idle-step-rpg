package com.brunothesatellite.idlesteprpg

import com.brunothesatellite.idlesteprpg.engine.fusionRankLabel
import com.brunothesatellite.idlesteprpg.engine.splitFusedName
import org.junit.Assert.assertEquals
import org.junit.Test

class ContentTextTest {

    @Test
    fun splitsRepeatedFusedSuffixes() {
        assertEquals("Hache gnoll" to 3, splitFusedName("Hache gnoll fusionné fusionné fusionné"))
        assertEquals("Coffret-reliquaire" to 1, splitFusedName("Coffret-reliquaire Fusionné"))
        assertEquals("Lame runique" to 0, splitFusedName("Lame runique"))
    }

    @Test
    fun fusionRanksUseRomanNumeralsThenCount() {
        assertEquals("", fusionRankLabel(0))
        assertEquals("I", fusionRankLabel(1))
        assertEquals("II", fusionRankLabel(2))
        assertEquals("X", fusionRankLabel(10))
        assertEquals("×11", fusionRankLabel(11))
    }
}
