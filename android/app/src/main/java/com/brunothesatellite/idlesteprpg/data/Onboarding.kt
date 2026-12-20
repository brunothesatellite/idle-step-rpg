package com.brunothesatellite.idlesteprpg.data

/** Les huit ecrans du premier lancement, dans leur ordre d'affichage. */
enum class OnboardingStep(val index: Int) {
    PAS(1),
    CONFORT(2),
    SOURCE(3),
    EQUIPEMENT(4),
    CONSOMMABLES(5),
    GARDIEN(6),
    CAMP(7),
    CODEX(8);

    companion object {
        val TOTAL = entries.size
        fun fromIndex(index: Int): OnboardingStep =
            entries.firstOrNull { it.index == index } ?: PAS
    }
}

/** Les capsules contextuelles, affichees une seule fois par sauvegarde. */
enum class CapsuleId(val key: String) {
    FUSION("fusion"),
    UNIDENTIFIED("unidentified"),
    PORTAL("portal"),
    SPELLS("spells"),
    PRESSURE("pressure"),
    CAMP("camp"),
    CAMP_STASH("camp_stash"),
    CHEST("chest"),
    HUNT("hunt"),
    AUTO_OPTIMIZE("auto_optimize"),
    ABSENCE("absence"),
    OATHS("oaths");

    companion object {
        fun fromKey(key: String): CapsuleId? = entries.firstOrNull { it.key == key }
    }
}
