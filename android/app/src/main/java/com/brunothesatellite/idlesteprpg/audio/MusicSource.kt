package com.brunothesatellite.idlesteprpg.audio

import android.net.Uri
import kotlinx.coroutines.flow.StateFlow

/** Etat du pack de musique pour le flavor courant. */
enum class MusicPackState {
    READY,
    DOWNLOADING,
    WAITING_FOR_WIFI,
    NOT_READY,
    ERROR,
}

data class MusicSourceStatus(
    val state: MusicPackState,
    val progress: Int = 0,
    val errorCode: Int? = null,
) {
    val ready: Boolean get() = state == MusicPackState.READY
}

/**
 * Source des pistes d'ambiance.
 *
 * - flavor github : assets embarqués, toujours prêts ;
 * - flavor play : pack Play Asset Delivery en fast-follow, pas forcément prêt
 *   au premier lancement.
 */
interface MusicSource {
    val status: StateFlow<MusicSourceStatus>

    /** URI de la piste, ou null si le pack n'est pas encore disponible. */
    fun trackUri(relativePath: String): Uri?

    /** Relance une vérification/téléchargement (bouton Réessayer). */
    fun refresh()

    fun close()
}
