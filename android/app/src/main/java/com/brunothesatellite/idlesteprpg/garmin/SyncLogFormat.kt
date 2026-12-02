package com.brunothesatellite.idlesteprpg.garmin

/**
 * Format du journal de synchronisation.
 *
 * Chaque entrée peut contenir plusieurs lignes (horodatage ISO, message,
 * détail HTTP…). Les entrées sont séparées par U+001F et la valeur se termine
 * toujours par ce séparateur : une entrée unique contenant un saut de ligne
 * n'est donc jamais confondue avec l'ancien format une-ligne-par-entrée.
 */
internal object SyncLogFormat {

    private const val SEPARATOR = '\u001F'
    private const val MAX_ENTRIES = 20

    fun encode(entries: List<String>): String =
        entries.joinToString(SEPARATOR.toString()) + SEPARATOR

    fun decode(raw: String): List<String> {
        if (raw.isBlank()) return emptyList()
        val parts = if (SEPARATOR in raw) raw.split(SEPARATOR) else raw.split('\n')
        return parts
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .take(MAX_ENTRIES)
    }
}
