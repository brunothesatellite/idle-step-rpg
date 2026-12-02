package com.brunothesatellite.idlesteprpg.garmin

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SyncLogFormatTest {

    @Test
    fun singleMultilineEntrySurvivesRoundTrip() {
        val entry = "2026-12-02 10:57\nOK · +0 pas · total 35"
        val decoded = SyncLogFormat.decode(SyncLogFormat.encode(listOf(entry)))

        assertEquals(1, decoded.size)
        assertEquals(entry, decoded.first())
    }

    @Test
    fun severalMultilineEntriesSurviveRoundTrip() {
        val entries = listOf(
            "2026-12-02 10:57\nERREUR 0 · Réponse Garmin illisible.\nHTTP 200 · application/json · 898 octets",
            "2026-12-02 10:56\nOK · +12 pas · total 534"
        )
        assertEquals(entries, SyncLogFormat.decode(SyncLogFormat.encode(entries)))
    }

    @Test
    fun legacyOneLinePerEntryStillReads() {
        val raw = "02/12 10:31 · OK · +0 pas\n02/12 08:53 · OK · +571 pas"
        val decoded = SyncLogFormat.decode(raw)

        assertEquals(2, decoded.size)
        assertEquals("02/12 10:31 · OK · +0 pas", decoded[0])
        assertEquals("02/12 08:53 · OK · +571 pas", decoded[1])
    }

    @Test
    fun trailingSeparatorDoesNotCreateAnEmptyEntry() {
        val decoded = SyncLogFormat.decode(SyncLogFormat.encode(listOf("2026-12-02 10:57\nOK")))

        assertEquals(1, decoded.size)
        assertTrue(decoded.none { it.isBlank() })
    }

    @Test
    fun blankLogIsEmpty() {
        assertTrue(SyncLogFormat.decode("").isEmpty())
        assertTrue(SyncLogFormat.decode("\n  \n").isEmpty())
    }

    @Test
    fun logIsCappedAtTwentyEntries() {
        val entries = (1..25).map { "2026-12-02 10:$it\nOK" }
        val decoded = SyncLogFormat.decode(SyncLogFormat.encode(entries))

        assertEquals(20, decoded.size)
        assertEquals(entries.first(), decoded.first())
    }
}
