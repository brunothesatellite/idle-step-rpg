package com.brunothesatellite.idlesteprpg.data

import android.content.Context
import com.brunothesatellite.idlesteprpg.engine.OFFLINE_DEFAULT_PERCENT
import com.brunothesatellite.idlesteprpg.engine.OFFLINE_DEFAULT_STEPS
import com.brunothesatellite.idlesteprpg.engine.OFFLINE_MAX_PERCENT
import com.brunothesatellite.idlesteprpg.engine.OFFLINE_MAX_STEPS
import com.brunothesatellite.idlesteprpg.engine.OfflineMode
import com.brunothesatellite.idlesteprpg.engine.OfflinePolicy

const val TEXT_SCALE_MIN = 1.15f
const val TEXT_SCALE_MAX = 2.0f

class SettingsStore(context: Context) {

    private val prefs = context.getSharedPreferences("app_settings", Context.MODE_PRIVATE)

    init {
        // Les capsules contextuelles deviennent interruptives : tous les installs
        // existants rejouent les douze capsules une seule fois apres mise a jour.
        // Le marqueur empeche de reinitialiser a chaque lancement.
        if (!prefs.getBoolean("capsules_interruptive_reset_v1", false)) {
            prefs.edit()
                .remove("capsules_seen")
                .remove("inventory_equipment_opens")
                .putBoolean("capsules_interruptive_reset_v1", true)
                .apply()
        }
    }

    /**
     * Échelle de référence : « Normal » = 1,35. Le minimum 1,15 remplace
     * l'ancien « Normal » à 1,0, qui rendait les petits textes illisibles.
     * La valeur est écrite dès la première lecture afin que le choix reste
     * stable après l'onboarding.
     */
    private val initialTextScale: Float = run {
        val stored = prefs.getFloat("text_scale", Float.NaN)
        if (!stored.isNaN()) {
            stored.coerceIn(TEXT_SCALE_MIN, TEXT_SCALE_MAX)
        } else {
            val value = 1.35f
            prefs.edit().putFloat("text_scale", value).apply()
            value
        }
    }

    var textScale: Float
        get() = prefs.getFloat("text_scale", initialTextScale).coerceIn(TEXT_SCALE_MIN, TEXT_SCALE_MAX)
        set(value) = prefs.edit().putFloat("text_scale", value.coerceIn(TEXT_SCALE_MIN, TEXT_SCALE_MAX)).apply()

    var reducedMotion: Boolean
        get() = prefs.getBoolean("reduced_motion", false)
        set(value) = prefs.edit().putBoolean("reduced_motion", value).apply()

    var vibrations: Boolean
        get() = prefs.getBoolean("vibrations", true)
        set(value) = prefs.edit().putBoolean("vibrations", value).apply()

    var notificationsEnabled: Boolean
        get() = prefs.getBoolean("notifications", true)
        set(value) = prefs.edit().putBoolean("notifications", value).apply()

    var notifyBoss: Boolean
        get() = prefs.getBoolean("notify_boss", true)
        set(value) = prefs.edit().putBoolean("notify_boss", value).apply()

    var notifyLevel: Boolean
        get() = prefs.getBoolean("notify_level", true)
        set(value) = prefs.edit().putBoolean("notify_level", value).apply()

    var notifyOaths: Boolean
        get() = prefs.getBoolean("notify_oaths", true)
        set(value) = prefs.edit().putBoolean("notify_oaths", value).apply()

    var notifyChest: Boolean
        get() = prefs.getBoolean("notify_chest", true)
        set(value) = prefs.edit().putBoolean("notify_chest", value).apply()

    var notifyKey: Boolean
        get() = prefs.getBoolean("notify_key", true)
        set(value) = prefs.edit().putBoolean("notify_key", value).apply()

    var notifySync: Boolean
        get() = prefs.getBoolean("notify_sync", false)
        set(value) = prefs.edit().putBoolean("notify_sync", value).apply()

    var notifySpecial: Boolean
        get() = prefs.getBoolean("notify_special", true)
        set(value) = prefs.edit().putBoolean("notify_special", value).apply()

    var notifyBossWaiting: Boolean
        get() = prefs.getBoolean("notify_boss_waiting", true)
        set(value) = prefs.edit().putBoolean("notify_boss_waiting", value).apply()

    var quietHours: Boolean
        get() = prefs.getBoolean("quiet_hours", false)
        set(value) = prefs.edit().putBoolean("quiet_hours", value).apply()

    var autoSellCommons: Boolean
        get() = prefs.getBoolean("auto_sell_commons", false)
        set(value) = prefs.edit().putBoolean("auto_sell_commons", value).apply()

    var autoOptimize: Boolean
        get() = prefs.getBoolean("auto_optimize_v2", false)
        set(value) = prefs.edit().putBoolean("auto_optimize_v2", value).apply()

    /**
     * Slots équipés manuellement : l'optimisation automatique ne les remplace
     * plus tant que le joueur n'a pas demandé « Équiper le meilleur ».
     */
    var manualEquipSlots: Set<String>
        get() = prefs.getStringSet("manual_equip_slots", emptySet())?.toSet() ?: emptySet()
        set(value) = prefs.edit().putStringSet("manual_equip_slots", value).apply()

    var autoOpenChests: Boolean
        get() = prefs.getBoolean("auto_open_chests", true)
        set(value) = prefs.edit().putBoolean("auto_open_chests", value).apply()

    var autoHeal: Boolean
        get() = prefs.getBoolean("auto_heal", true)
        set(value) = prefs.edit().putBoolean("auto_heal", value).apply()

    var onboardingDone: Boolean
        get() = prefs.getBoolean("onboarding_done", false)
        set(value) = prefs.edit().putBoolean("onboarding_done", value).apply()

    /** Etape courante de l'onboarding (premier lancement ou revision). */
    var onboardingStep: Int
        get() = prefs.getInt("onboarding_step", 1).coerceIn(1, OnboardingStep.TOTAL)
        set(value) = prefs.edit().putInt("onboarding_step", value.coerceIn(1, OnboardingStep.TOTAL)).apply()

    /** Vrai pendant une revision de l'onboarding demandee par un joueur existant. */
    var onboardingRevision: Boolean
        get() = prefs.getBoolean("onboarding_revision", false)
        set(value) = prefs.edit().putBoolean("onboarding_revision", value).apply()

    /** L'invitation unique a revoir l'accueil a deja ete traitee pour cette sauvegarde. */
    var onboardingInvitationSeen: Boolean
        get() = prefs.getBoolean("onboarding_invitation_seen", false)
        set(value) = prefs.edit().putBoolean("onboarding_invitation_seen", value).apply()

    /** Le joueur a choisi "Configurer plus tard" a l'ecran Source de pas. */
    var onboardingSourceLater: Boolean
        get() = prefs.getBoolean("onboarding_source_later", false)
        set(value) = prefs.edit().putBoolean("onboarding_source_later", value).apply()

    /** Capsules contextuelles deja acquittees pour cette sauvegarde. */
    val capsulesSeen: Set<String>
        get() = prefs.getStringSet("capsules_seen", emptySet())?.toSet() ?: emptySet()

    fun hasSeenCapsule(id: CapsuleId): Boolean = id.key in capsulesSeen

    fun markCapsuleSeen(id: CapsuleId) {
        prefs.edit().putStringSet("capsules_seen", capsulesSeen + id.key).apply()
    }

    fun resetCapsules() {
        prefs.edit()
            .remove("capsules_seen")
            .remove("inventory_equipment_opens")
            .apply()
    }

    /** Nombre d'ouvertures de l'inventaire (onglet Equipement) depuis la mise a jour. */
    var inventoryEquipmentOpens: Int
        get() = prefs.getInt("inventory_equipment_opens", 0)
        set(value) = prefs.edit().putInt("inventory_equipment_opens", value.coerceAtLeast(0)).apply()

    var soundsEnabled: Boolean
        get() = prefs.getBoolean("sounds_enabled", true)
        set(value) = prefs.edit().putBoolean("sounds_enabled", value).apply()

    var soundVolume: Float
        get() = prefs.getFloat("sound_volume", 0.6f).coerceIn(0f, 1f)
        set(value) = prefs.edit().putFloat("sound_volume", value.coerceIn(0f, 1f)).apply()

    var musicEnabled: Boolean
        get() = prefs.getBoolean("music_enabled", true)
        set(value) = prefs.edit().putBoolean("music_enabled", value).apply()

    var musicVolume: Float
        get() = prefs.getFloat("music_volume", 0.30f).coerceIn(0f, 1f)
        set(value) = prefs.edit().putFloat("music_volume", value.coerceIn(0f, 1f)).apply()

    var autoUpdateCheck: Boolean
        get() = prefs.getBoolean("auto_update_check", true)
        set(value) = prefs.edit().putBoolean("auto_update_check", value).apply()

    var lastUpdateCheckAt: Long
        get() = prefs.getLong("last_update_check", 0L)
        set(value) = prefs.edit().putLong("last_update_check", value).apply()

    var dismissedUpdateTag: String
        get() = prefs.getString("dismissed_update_tag", "").orEmpty()
        set(value) = prefs.edit().putString("dismissed_update_tag", value).apply()

    var pendingReleaseTag: String
        get() = prefs.getString("pending_release_tag", "").orEmpty()
        set(value) = prefs.edit().putString("pending_release_tag", value).apply()

    var pendingReleaseUrl: String
        get() = prefs.getString("pending_release_url", "").orEmpty()
        set(value) = prefs.edit().putString("pending_release_url", value).apply()

    /** Source de pas active : "garmin" ou "health" (Santé Connect). */
    var stepSource: String
        get() = prefs.getString("step_source", "garmin").orEmpty().ifBlank { "garmin" }
        set(value) = prefs.edit().putString("step_source", value).apply()

    /**
     * Vrai juste après un changement de source : le premier import sert de base
     * (les totaux du jour ne sont pas recrédités), pour éviter un saut de pas
     * quand la nouvelle source annonce plus que l'ancienne.
     */
    var pendingSourceRebase: Boolean
        get() = prefs.getBoolean("pending_source_rebase", false)
        set(value) = prefs.edit().putBoolean("pending_source_rebase", value).apply()

    /** Réglages avancés d'absence : mode "percent" ou "steps". */
    var offlineMode: String
        get() = prefs.getString("offline_mode", "percent").orEmpty().ifBlank { "percent" }
        set(value) = prefs.edit().putString("offline_mode", value).apply()

    var offlinePercent: Int
        get() = prefs.getInt("offline_percent", OFFLINE_DEFAULT_PERCENT)
            .coerceIn(0, OFFLINE_MAX_PERCENT)
        set(value) = prefs.edit()
            .putInt("offline_percent", value.coerceIn(0, OFFLINE_MAX_PERCENT))
            .apply()

    var offlineMaxSteps: Int
        get() = prefs.getInt("offline_steps", OFFLINE_DEFAULT_STEPS)
            .coerceIn(0, OFFLINE_MAX_STEPS)
        set(value) = prefs.edit()
            .putInt("offline_steps", value.coerceIn(0, OFFLINE_MAX_STEPS))
            .apply()

    val offlinePolicy: OfflinePolicy
        get() = OfflinePolicy(
            mode = if (offlineMode == "steps") OfflineMode.STEPS else OfflineMode.PERCENT,
            percent = offlinePercent,
            maxSteps = offlineMaxSteps
        )
}
