package com.brunothesatellite.idlesteprpg.garmin

import android.content.Context
import com.brunothesatellite.idlesteprpg.R
import com.brunothesatellite.idlesteprpg.data.GameRepository
import com.brunothesatellite.idlesteprpg.ui.AppLocale
import com.brunothesatellite.idlesteprpg.engine.HISTORY_DAYS
import com.brunothesatellite.idlesteprpg.notify.GameNotifications
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.text.SimpleDateFormat
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Date
import java.util.Locale
import javax.net.ssl.SSLException

data class SyncResult(
    val ok: Boolean,
    val message: String,
    val total: Int = 0,
    val added: Int = 0,
    val needsKey: Boolean = false,
    val retryAt: Long = 0L
)

/** Pas téléchargés depuis Garmin, pas encore appliqués à la partie. */
data class GarminFetch(
    val ledger: Map<String, Int>,
    val today: LocalDate
)

class GarminRepository(
    context: Context,
    private val secrets: SecretStore,
    private val client: GarminClient,
    private val game: GameRepository
) {
    private val prefs = context.getSharedPreferences("garmin_settings", Context.MODE_PRIVATE)
    private val appContext = context.applicationContext

    fun hasKey(): Boolean = secrets.hasKey()

    fun keyExpiry(): LocalDate? {
        val raw = prefs.getString(KEY_EXPIRY, null) ?: return null
        return runCatching { LocalDate.parse(raw) }.getOrNull()
    }

    fun setKeyExpiry(date: LocalDate) {
        prefs.edit()
            .putString(KEY_EXPIRY, date.toString())
            .remove(KEY_NOTICES)
            .apply()
    }

    fun tokenExpiry(): Instant? {
        val epoch = secrets.tokenExpiresAt()
        return if (epoch > 0) Instant.ofEpochSecond(epoch) else null
    }

    fun lastSync(): Long = prefs.getLong(KEY_LAST_SYNC, 0L)

    fun lastError(): String = prefs.getString(KEY_LAST_ERROR, "").orEmpty()

    fun syncLog(): List<String> {
        val raw = prefs.getString(KEY_SYNC_LOG, "").orEmpty()
        if (raw.isBlank()) return emptyList()
        // Une entrée peut désormais contenir plusieurs lignes ; l'ancien
        // format utilisait un simple saut de ligne comme séparateur.
        val entries = if (raw.contains(ENTRY_SEPARATOR)) {
            raw.split(ENTRY_SEPARATOR)
        } else {
            raw.split("\n")
        }
        return entries.map { it.trim() }.filter { it.isNotBlank() }.take(20)
    }

    private fun logSync(text: String) {
        val stamp = LocalDateTime.now().format(LOG_TIME)
        val updated = (listOf("$stamp\n$text") + syncLog()).take(20)
        prefs.edit()
            .putString(KEY_SYNC_LOG, updated.joinToString(ENTRY_SEPARATOR.toString()))
            .apply()
    }

    /** Découpe le détail en lignes courtes pour garder un journal lisible. */
    private fun logFailure(headline: String, detail: String = "") {
        val lines = buildList {
            add(headline)
            detail.split(" · ")
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .forEach(::add)
        }
        logSync(lines.joinToString("\n"))
    }

    fun checkKeyExpiryNotice() {
        val expiry = keyExpiry() ?: return
        val days = ChronoUnit.DAYS.between(LocalDate.now(), expiry)
        val threshold = when {
            days < 0 -> 0
            days <= 1 -> 1
            days <= 7 -> 7
            days <= 30 -> 30
            else -> return
        }
        val notices = prefs.getStringSet(KEY_NOTICES, emptySet())?.toMutableSet() ?: mutableSetOf()
        if (!notices.add(threshold.toString())) return
        prefs.edit().putStringSet(KEY_NOTICES, notices).apply()
        val message = if (threshold == 0) {
            appContext.getString(R.string.msg_garmin_key_expired)
        } else {
            appContext.getString(R.string.msg_garmin_key_expires, days)
        }
        GameNotifications.keyExpiry(appContext, message)
    }

    fun defaultExpiry(): LocalDate = LocalDate.now().plusYears(1)

    suspend fun saveKey(rawKey: String, expiry: LocalDate): Result<Unit> = withContext(Dispatchers.IO) {
        val key = rawKey.trim()
        if (key.isEmpty()) {
            return@withContext Result.failure(
                IllegalArgumentException(appContext.getString(R.string.msg_garmin_paste_key))
            )
        }
        try {
            val token = client.obtainToken(key)
            secrets.saveKey(key)
            secrets.saveToken(token.value, token.expiresAtEpochSeconds)
            setKeyExpiry(expiry)
            prefs.edit()
                .putString(KEY_LAST_ERROR, "")
                .remove(KEY_NOTICES)
                .apply()
            Result.success(Unit)
        } catch (e: GarminException) {
            prefs.edit().putString(KEY_LAST_ERROR, e.message).apply()
            Result.failure(e)
        } catch (e: Exception) {
            val message = "Impossible de joindre Garmin : ${e.message}"
            prefs.edit().putString(KEY_LAST_ERROR, message).apply()
            Result.failure(IOException(message, e))
        }
    }

    suspend fun fetchSteps(): GarminFetch? = withContext(Dispatchers.IO) {
        val retryAt = prefs.getLong(KEY_RETRY_AT, 0L)
        if (retryAt > System.currentTimeMillis()) return@withContext null
        try {
            val key = secrets.key() ?: return@withContext null
            var token = secrets.token()
            val expiry = secrets.tokenExpiresAt()
            val now = System.currentTimeMillis() / 1000L
            if (token == null || expiry < now + 3600) {
                val fresh = client.obtainToken(key)
                token = fresh.value
                secrets.saveToken(fresh.value, fresh.expiresAtEpochSeconds)
            }
            val today = LocalDate.now()
            val start = today.minusDays((HISTORY_DAYS - 1).toLong())
            val access = token ?: return@withContext null
            val days = try {
                client.steps(access, start, today)
            } catch (e: GarminException) {
                if (e.code == 401) {
                    val fresh = client.obtainToken(key)
                    secrets.saveToken(fresh.value, fresh.expiresAtEpochSeconds)
                    client.steps(fresh.value, start, today)
                } else {
                    throw e
                }
            }
            GarminFetch(
                ledger = days.filter { it.date.isNotBlank() }.associate { it.date to it.steps },
                today = today
            )
        } catch (e: GarminException) {
            recordFailure(e.message, e.detail)
            if (e.code == 429) {
                scheduleRetry(e.retryAfterSeconds.takeIf { it > 0 } ?: 900L, network = false)
            }
            null
        } catch (e: Exception) {
            val message = if (e is IOException) {
                appContext.getString(R.string.msg_garmin_network)
            } else {
                appContext.getString(
                    R.string.msg_sync_impossible,
                    e.message ?: appContext.getString(R.string.msg_unknown_error)
                )
            }
            val detail = ioDetail(e)
            recordFailure(message, detail)
            if (e is IOException) scheduleRetry(60L, network = true)
            null
        }
    }

    /** Applique des pas déjà téléchargés (reprise, ou import tardif après un résumé). */
    suspend fun applySteps(fetch: GarminFetch, publishReport: Boolean = true): SyncResult =
        withContext(Dispatchers.IO) {
            val report = game.ingestHistory(
                fetch.ledger,
                fetch.today,
                simulate = false,
                publishReport = publishReport
            )
            val state = game.state.value
            val total = fetch.ledger[fetch.today.toString()] ?: state.stepsToday
            val added = state.lastAdded
            prefs.edit()
                .putLong(KEY_LAST_SYNC, System.currentTimeMillis())
                .putString(KEY_LAST_ERROR, "")
                .putBoolean(KEY_RETRY_NETWORK, false)
                .putInt(KEY_NETWORK_FAILURES, 0)
                .remove(KEY_RETRY_AT)
                .apply()
            val message = when {
                report != null -> appContext.getString(R.string.msg_garmin_catchup, report.days, report.steps)
                added > 0 -> appContext.getString(R.string.msg_garmin_synced, added)
                else -> appContext.getString(R.string.msg_garmin_none_new)
            }
            logSync(appContext.getString(R.string.sync_log_garmin_ok, added, total))
            SyncResult(true, message, total = total, added = added)
        }

    suspend fun sync(simulateAbsence: Boolean = true): SyncResult = withContext(Dispatchers.IO) {
        val key = secrets.key()
        if (key == null) {
            return@withContext SyncResult(false, appContext.getString(R.string.msg_garmin_no_key), needsKey = true)
        }
        val retryAt = prefs.getLong(KEY_RETRY_AT, 0L)
        if (retryAt > System.currentTimeMillis()) {
            val label = if (prefs.getBoolean(KEY_RETRY_NETWORK, false)) {
                R.string.msg_garmin_retry
            } else {
                R.string.msg_garmin_rate
            }
            return@withContext SyncResult(
                false,
                appContext.getString(
                    label,
                    SimpleDateFormat(
                        if (AppLocale.current.language == "fr") "HH:mm" else "h:mm a",
                        AppLocale.current
                    ).format(Date(retryAt))
                ),
                retryAt = retryAt
            )
        }
        try {
            var token = secrets.token()
            var expiry = secrets.tokenExpiresAt()
            val now = System.currentTimeMillis() / 1000L
            if (token == null || expiry < now + 3600) {
                val fresh = client.obtainToken(key)
                token = fresh.value
                expiry = fresh.expiresAtEpochSeconds
                secrets.saveToken(fresh.value, fresh.expiresAtEpochSeconds)
            }

            val today = LocalDate.now()
            val start = today.minusDays((HISTORY_DAYS - 1).toLong())
            val accessToken = token ?: throw IllegalStateException("Jeton Garmin absent.")
            val days = try {
                client.steps(accessToken, start, today)
            } catch (e: GarminException) {
                if (e.code == 401) {
                    val fresh = client.obtainToken(key)
                    secrets.saveToken(fresh.value, fresh.expiresAtEpochSeconds)
                    client.steps(fresh.value, start, today)
                } else {
                    throw e
                }
            }

            val ledger = days
                .filter { it.date.isNotBlank() }
                .associate { it.date to it.steps }
            val report = game.ingestHistory(ledger, today, simulate = simulateAbsence)
            val state = game.state.value
            val total = ledger[today.toString()] ?: state.stepsToday
            val added = state.lastAdded
            prefs.edit()
                .putLong(KEY_LAST_SYNC, System.currentTimeMillis())
                .putString(KEY_LAST_ERROR, "")
                .putBoolean(KEY_RETRY_NETWORK, false)
                .putInt(KEY_NETWORK_FAILURES, 0)
                .remove(KEY_RETRY_AT)
                .apply()
            val message = when {
                report != null -> appContext.getString(R.string.msg_garmin_catchup, report.days, report.steps)
                added > 0 -> appContext.getString(R.string.msg_garmin_synced, added)
                else -> appContext.getString(R.string.msg_garmin_none_new)
            }
            logSync(appContext.getString(R.string.sync_log_garmin_ok, added, total))
            SyncResult(true, message, total = total, added = added)
        } catch (e: GarminException) {
            val retry = if (e.code == 429) {
                scheduleRetry(e.retryAfterSeconds.takeIf { it > 0 } ?: 900L, network = false)
            } else {
                0L
            }
            val message = if (e.code == 429) {
                appContext.getString(
                    R.string.msg_garmin_rate,
                    SimpleDateFormat(
                        if (AppLocale.current.language == "fr") "HH:mm" else "h:mm a",
                        AppLocale.current
                    ).format(Date(retry))
                )
            } else {
                e.message
            }
            val detail = if (e.detail.isBlank()) "" else " · ${e.detail}"
            logFailure(appContext.getString(R.string.sync_log_garmin_error, e.code, message), e.detail)
            prefs.edit().putString(KEY_LAST_ERROR, message + detail).apply()
            SyncResult(false, message, needsKey = e.code == 401, retryAt = retry)
        } catch (e: Exception) {
            val isNetwork = e is IOException
            val message = if (isNetwork) {
                appContext.getString(R.string.msg_garmin_network)
            } else {
                appContext.getString(
                    R.string.msg_sync_impossible,
                    e.message ?: appContext.getString(R.string.msg_unknown_error)
                )
            }
            val detail = ioDetail(e)
            val full = if (detail.isBlank()) message else "$message · $detail"
            val retry = if (isNetwork) scheduleRetry(60L, network = true) else 0L
            logFailure(appContext.getString(R.string.sync_log_garmin_error_generic, message), detail)
            prefs.edit().putString(KEY_LAST_ERROR, full).apply()
            SyncResult(false, message, retryAt = retry)
        }
    }

    private fun scheduleRetry(seconds: Long, network: Boolean): Long {
        val failures = if (network) {
            (prefs.getInt(KEY_NETWORK_FAILURES, 0) + 1).coerceAtMost(6)
        } else {
            0
        }
        val delay = if (network) {
            (60L shl (failures - 1)).coerceAtMost(900L)
        } else {
            seconds.coerceAtLeast(1L)
        }
        val at = System.currentTimeMillis() + delay * 1000L
        prefs.edit()
            .putLong(KEY_RETRY_AT, at)
            .putBoolean(KEY_RETRY_NETWORK, network)
            .putInt(KEY_NETWORK_FAILURES, failures)
            .apply()
        return at
    }

    private fun recordFailure(message: String, detail: String) {
        val full = if (detail.isBlank()) message else "$message · $detail"
        prefs.edit().putString(KEY_LAST_ERROR, full).apply()
        logFailure(appContext.getString(R.string.sync_log_garmin_error_generic, message), detail)
    }

    private fun ioDetail(error: Exception): String = when (error) {
        is UnknownHostException -> "DNS · hôte Garmin introuvable"
        is SocketTimeoutException -> "RÉSEAU · délai dépassé (lecture 25 s)"
        is ConnectException -> "RÉSEAU · connexion refusée"
        is SSLException -> "TLS · certificat ou proxy refusé"
        is IOException -> buildString {
            append("RÉSEAU · ").append(error.javaClass.simpleName)
            error.message?.takeIf { it.isNotBlank() }?.let { append(" : ").append(it.take(120)) }
        }
        else -> buildString {
            append(error.javaClass.simpleName)
            error.message?.takeIf { it.isNotBlank() }?.let { append(" : ").append(it.take(120)) }
        }
    }

    fun revoke() {
        secrets.clearAll()
        prefs.edit()
            .remove(KEY_EXPIRY)
            .remove(KEY_LAST_SYNC)
            .remove(KEY_LAST_ERROR)
            .remove(KEY_NOTICES)
            .remove(KEY_RETRY_AT)
            .remove(KEY_RETRY_NETWORK)
            .remove(KEY_NETWORK_FAILURES)
            .apply()
    }

    companion object {
        private const val KEY_EXPIRY = "key_expiry"
        private const val KEY_LAST_SYNC = "last_sync"
        private const val KEY_LAST_ERROR = "last_error"
        private const val KEY_NOTICES = "key_notices"
        private const val KEY_SYNC_LOG = "sync_log"
        private const val KEY_RETRY_AT = "retry_at"
        private const val KEY_RETRY_NETWORK = "retry_network"
        private const val KEY_NETWORK_FAILURES = "network_failures"
        /** Séparateur d'entrées : autorise plusieurs lignes par entrée. */
        private const val ENTRY_SEPARATOR = '\u001F'
        private val LOG_TIME: DateTimeFormatter =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm", Locale.ROOT)
    }
}


