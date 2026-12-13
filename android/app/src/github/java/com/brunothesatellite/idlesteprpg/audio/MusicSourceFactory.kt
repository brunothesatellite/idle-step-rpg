package com.brunothesatellite.idlesteprpg.audio

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Flavor github : la bande son est embarquée dans l'APK, comme avant.
 * Aucune dépendance Play Core ne doit être visible depuis ce flavor.
 */
object MusicSourceFactory {
    fun create(@Suppress("UNUSED_PARAMETER") context: Context): MusicSource =
        EmbeddedAssetMusicSource()
}

private class EmbeddedAssetMusicSource : MusicSource {
    private val _status = MutableStateFlow(MusicSourceStatus(MusicPackState.READY))
    override val status: StateFlow<MusicSourceStatus> = _status

    override fun trackUri(relativePath: String): Uri = Uri.parse("asset:///$relativePath")

    override fun refresh() = Unit

    override fun close() = Unit
}
