package com.brunothesatellite.idlesteprpg.audio

import android.content.Context
import android.net.Uri
import android.util.Log
import com.google.android.play.core.assetpacks.AssetPackManager
import com.google.android.play.core.assetpacks.AssetPackManagerFactory
import com.google.android.play.core.assetpacks.AssetPackState
import com.google.android.play.core.assetpacks.AssetPackStateUpdateListener
import com.google.android.play.core.assetpacks.model.AssetPackStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.io.File

/**
 * Flavor play : le pack soundtrack_pack est en fast-follow.
 * L'app peut démarrer sans musique ; Play télécharge le pack en arrière-plan.
 */
object MusicSourceFactory {
    fun create(context: Context): MusicSource =
        PlayAssetPackMusicSource(context.applicationContext)
}

private class PlayAssetPackMusicSource(
    private val context: Context,
) : MusicSource {
    private companion object {
        const val TAG = "MusicPack"
        const val PACK_NAME = "soundtrack_pack"
    }

    private val _status = MutableStateFlow(MusicSourceStatus(MusicPackState.NOT_READY))
    override val status: StateFlow<MusicSourceStatus> = _status

    private val manager: AssetPackManager? =
        runCatching { AssetPackManagerFactory.getInstance(context) }
            .onFailure { Log.w(TAG, "Play Core indisponible", it) }
            .getOrNull()

    private var assetsPath: String? = null
    private var embeddedAssets: Boolean = false

    private val listener = AssetPackStateUpdateListener { state ->
        if (state.name() == PACK_NAME) onState(state)
    }

    init {
        embeddedAssets = hasEmbeddedAssets()
        if (embeddedAssets) {
            // Cas install-time ou rollback : les assets sont dans l'APK.
            _status.value = MusicSourceStatus(MusicPackState.READY)
        } else {
            manager?.registerListener(listener)
            resolveLocation()
            fetch()
        }
    }

    private fun hasEmbeddedAssets(): Boolean =
        runCatching { !context.assets.list("music").isNullOrEmpty() }
            .getOrDefault(false)

    private fun resolveLocation() {
        val manager = manager ?: return
        val location = runCatching { manager.getPackLocation(PACK_NAME) }
            .onFailure { Log.w(TAG, "getPackLocation en échec", it) }
            .getOrNull()
        val path = location?.assetsPath()
        if (!path.isNullOrBlank()) {
            assetsPath = path
            _status.value = MusicSourceStatus(MusicPackState.READY)
            Log.d(TAG, "pack prêt : $path")
        }
    }

    private fun fetch() {
        val manager = manager ?: run {
            _status.value = MusicSourceStatus(MusicPackState.ERROR)
            return
        }
        manager.fetch(listOf(PACK_NAME))
            .addOnFailureListener { error ->
                Log.w(TAG, "fetch en échec", error)
                _status.value = MusicSourceStatus(MusicPackState.ERROR)
            }
    }

    private fun onState(state: AssetPackState) {
        when (state.status()) {
            AssetPackStatus.COMPLETED -> resolveLocation()
            AssetPackStatus.DOWNLOADING,
            AssetPackStatus.TRANSFERRING -> _status.value = MusicSourceStatus(
                MusicPackState.DOWNLOADING,
                state.transferProgressPercentage(),
            )
            AssetPackStatus.WAITING_FOR_WIFI -> _status.value = MusicSourceStatus(
                MusicPackState.WAITING_FOR_WIFI,
                state.transferProgressPercentage(),
            )
            AssetPackStatus.PENDING -> _status.value =
                MusicSourceStatus(MusicPackState.NOT_READY)
            AssetPackStatus.FAILED,
            AssetPackStatus.CANCELED -> _status.value = MusicSourceStatus(
                MusicPackState.ERROR,
                state.transferProgressPercentage(),
                state.errorCode(),
            )
            else -> Unit
        }
    }

    override fun trackUri(relativePath: String): Uri? {
        val path = assetsPath
        if (path != null) {
            val file = File(path, relativePath)
            if (file.isFile) return Uri.fromFile(file)
        }
        if (embeddedAssets) {
            val exists = runCatching {
                context.assets.open(relativePath).close()
                true
            }.getOrDefault(false)
            if (exists) return Uri.parse("asset:///$relativePath")
        }
        return null
    }

    override fun refresh() {
        if (embeddedAssets) return
        _status.value = MusicSourceStatus(MusicPackState.NOT_READY)
        resolveLocation()
        fetch()
    }

    override fun close() {
        manager?.unregisterListener(listener)
    }
}
