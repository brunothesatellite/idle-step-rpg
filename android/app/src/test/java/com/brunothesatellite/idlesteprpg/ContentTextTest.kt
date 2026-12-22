package com.brunothesatellite.idlesteprpg

import com.brunothesatellite.idlesteprpg.engine.fusionRankLabel
import com.brunothesatellite.idlesteprpg.engine.splitFusedName
import com.brunothesatellite.idlesteprpg.ui.AutoFusionSummaryPart
import com.brunothesatellite.idlesteprpg.ui.formatAutoFusionSummary
import com.brunothesatellite.idlesteprpg.ui.parseAutoFusionSummary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import java.util.Locale
import javax.xml.parsers.DocumentBuilderFactory

class ContentTextTest {

    private fun strings(folder: String): Map<String, String> {
        val candidates = listOf(
            File("src/main/res/$folder/strings.xml"),
            File("app/src/main/res/$folder/strings.xml"),
            File("android/app/src/main/res/$folder/strings.xml")
        )
        val file = candidates.firstOrNull { it.isFile } ?: error("$folder/strings.xml introuvable")
        val document = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file)
        val nodes = document.getElementsByTagName("string")
        val strings = mutableMapOf<String, String>()
        for (index in 0 until nodes.length) {
            val element = nodes.item(index) as Element
            strings[element.getAttribute("name")] = element.textContent
        }
        return strings
    }

    private fun englishStrings(): Map<String, String> = strings("values")

    private fun englishStringGetter(): (Int, Any) -> String {
        val strings = englishStrings()
        val resourceNames = mapOf(
            R.string.journal_auto_fusion to "journal_auto_fusion",
            R.string.journal_auto_fusion_taken to "journal_auto_fusion_taken",
            R.string.journal_auto_fusion_moved to "journal_auto_fusion_moved",
            R.string.journal_auto_fusion_restored to "journal_auto_fusion_restored",
            R.string.journal_sent_to_stash to "journal_sent_to_stash"
        )
        return { id, arg ->
            val template = strings[resourceNames.getValue(id)]
                ?: error("Chaîne anglaise absente pour $id")
            String.format(Locale.US, template, arg)
        }
    }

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

    @Test
    fun parsesAutoFusionJournalSummary() {
        val entries = parseAutoFusionSummary(
            "Auto-fusion · 2 repris du coffre, 1 déplacé(s) au coffre, 2 restauré(s) en inventaire"
        )
        assertTrue(entries != null)
        assertEquals(
            listOf(
                AutoFusionSummaryPart.TAKEN_FROM_STASH,
                AutoFusionSummaryPart.MOVED_TO_STASH,
                AutoFusionSummaryPart.RESTORED_TO_INVENTORY
            ),
            entries!!.map { it.part }
        )
        assertEquals(listOf(2, 1, 2), entries.map { it.count })
        assertNull(parseAutoFusionSummary("Auto-fusion · "))
        assertNull(parseAutoFusionSummary("Auto-fusion · 2 repris du coffre, inconnu"))
    }

    @Test
    fun translatesAutoFusionJournalSummaryToEnglish() {
        val getString = englishStringGetter()
        assertEquals(
            "Auto-fusion · 2 taken from stash, 2 moved to stash, 2 restored to inventory",
            formatAutoFusionSummary(
                "Auto-fusion · 2 repris du coffre, 2 déplacé(s) au coffre, 2 restauré(s) en inventaire",
                getString
            )
        )
        assertEquals(
            "Auto-fusion · 1 moved to stash",
            formatAutoFusionSummary("Auto-fusion · 1 déplacé(s) au coffre", getString)
        )
        assertEquals(
            "Auto-fusion · 3 restored to inventory",
            formatAutoFusionSummary("Auto-fusion · 3 restauré(s) en inventaire", getString)
        )
        assertNull(formatAutoFusionSummary("Auto-fusion · 2 inconnu", getString))
    }

    @Test
    fun englishStashMoveTemplatesAreTranslated() {
        val strings = englishStrings()
        assertEquals("%1\$s moved to stash", strings["journal_sent_to_stash"])
        assertEquals("Auto-fusion · %1\$s", strings["journal_auto_fusion"])
    }

    @Test
    fun specialRewardTemplatesDoNotMentionLevelShare() {
        val fr = strings("values-fr")
        val en = strings("values")
        assertEquals("+%1\$s XP", fr["content_special_autel_reward"])
        assertEquals("+15 ferveur, +1 éclat, +%1\$s XP", fr["content_special_statue_reward"])
        assertEquals("+%1\$s XP", en["content_special_autel_reward"])
        assertEquals("+15 fervour, +1 shard, +%1\$s XP", en["content_special_statue_reward"])
    }
}
