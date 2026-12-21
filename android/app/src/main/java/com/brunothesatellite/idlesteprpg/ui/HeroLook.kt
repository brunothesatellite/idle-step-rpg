package com.brunothesatellite.idlesteprpg.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.brunothesatellite.idlesteprpg.engine.GameState
import com.brunothesatellite.idlesteprpg.engine.Item
import com.brunothesatellite.idlesteprpg.engine.equipped
import com.brunothesatellite.idlesteprpg.engine.isShield
import com.brunothesatellite.idlesteprpg.engine.splitFusedName
import java.text.Normalizer

/**
 * Rendu historique du paper doll (couches génériques).
 * Passer à true pour le réactiver si le rendu par objet ne convient pas.
 */
internal const val USE_LEGACY_PAPER_DOLL = false

/** Sprite portable pré-généré pour un objet et sa rareté. */
internal fun heroItemSprite(item: Item?): String? {
    if (item == null) return null
    // Les anciens noms fusionnés ("X fusionné") et les suffixes d'effet
    // ("X · VAMPIRISME") doivent pointer vers le sprite de base.
    val baseName = splitFusedName(item.name.substringBefore(" · ")).first
    val iconStem = item.icon.substringAfterLast('/').substringBeforeLast('.')
    return "hero/items/${slugify(baseName)}_${iconStem}_${item.slot}_${item.rarity}.png"
}

private fun slugify(value: String): String {
    val normalized = Normalizer.normalize(value.lowercase(), Normalizer.Form.NFD)
    return normalized
        .replace(Regex("\\p{Mn}+"), "")
        .replace(Regex("[^a-z0-9]+"), "_")
        .trim('_')
}

internal fun heroBodyLayer(body: Item?): String? {
    if (body == null) return null
    val name = body.name.lowercase()
    val icon = body.icon.lowercase()
    return when {
        name.contains("robe") || name.contains("suaire") || icon.contains("robe") ->
            "hero/body_robe.png"
        icon.contains("ice_dragon") -> "hero/body_metal_blue.png"
        icon.contains("shadow_dragon") -> "hero/body_mesh_black.png"
        name.contains("plate") || name.contains("harnois") || name.contains("carapace") ||
            icon.contains("plate") || icon.contains("gold_dragon") ->
            "hero/body_plate.png"
        name.contains("maille") || name.contains("cotte") ||
            icon.contains("scale_mail") || icon.contains("ring_mail") ->
            "hero/body_mail_gray.png"
        name.contains("cuir") || name.contains("peau") || name.contains("écorce") ||
            name.contains("mousse") || name.contains("feuille") ||
            icon.contains("leather") || icon.contains("animal_skin") ->
            "hero/body_leather.png"
        name.contains("tunique") || name.contains("manteau") || name.contains("veste") ||
            icon.contains("coat") ->
            "hero/body_coat.png"
        body.rarity == "legendary" -> "hero/aragorn.png"
        else -> "hero/coat_red.png"
    }
}

internal fun heroHeadLayer(head: Item?): String? {
    if (head == null) return null
    val name = head.name.lowercase()
    val icon = head.icon.lowercase()
    val high = head.rarity == "rare" || head.rarity == "epic" || head.rarity == "legendary"
    return when {
        name.contains("capuche") || name.contains("masque") || icon.contains("hood") ->
            "hero/head_hood.png"
        name.contains("couronne") || icon.contains("crown") -> "hero/head_crown.png"
        name.contains("elfique") -> "hero/head_hood_green.png"
        name.contains("art") -> "hero/helm_plume.png"
        name.contains("gravé") || name.contains("grave") || name.contains("cryptes") ->
            "hero/head_helm_gray.png"
        name.contains("plume") -> "hero/helm_plume.png"
        name.contains("heaume") || name.contains("casque") ||
            icon.contains("helmet") || icon.contains("helm") ->
            when {
                head.rarity == "legendary" -> "hero/horned.png"
                high -> "hero/head_helm_gray.png"
                else -> "hero/helm_green.png"
            }
        head.rarity == "legendary" -> "hero/horned.png"
        high -> "hero/head_helm_gray.png"
        else -> "hero/helm_green.png"
    }
}

internal fun heroBootsLayer(feet: Item?): String? {
    if (feet == null) return null
    val name = feet.name.lowercase()
    val icon = feet.icon.lowercase()
    return when {
        name.contains("mousse") -> "hero/middle_green.png"
        name.contains("cime") || name.contains("givre") || name.contains("glace") ->
            "hero/boots_metal.png"
        name.contains("soie") || name.contains("limier") || name.contains("feuille") ||
            name.contains("cuir") || icon.contains("leather") -> "hero/boots_leather.png"
        name.contains("métal") || name.contains("fer") || name.contains("acier") ||
            icon.contains("metal") -> "hero/boots_metal.png"
        feet.rarity == "epic" || feet.rarity == "rare" || feet.rarity == "legendary" ->
            "hero/middle_green.png"
        else -> "hero/middle_brown2.png"
    }
}

internal fun heroLegsLayer(body: Item?): String? {
    if (body == null) return "hero/pants_brown.png"
    val name = body.name.lowercase()
    val icon = body.icon.lowercase()
    return when {
        name.contains("plate") || name.contains("harnois") || name.contains("carapace") ||
            icon.contains("plate") || icon.contains("gold_dragon") -> "hero/legs_plate.png"
        name.contains("maille") || name.contains("cotte") ||
            icon.contains("scale_mail") || icon.contains("ring_mail") -> "hero/legs_mail.png"
        name.contains("robe") || name.contains("suaire") || name.contains("tunique") ||
            name.contains("manteau") || icon.contains("robe") || icon.contains("coat") ->
            "hero/legs_cloth.png"
        else -> "hero/pants_brown.png"
    }
}

internal fun heroWeaponLayerAt(weapon: Item?, rarity: String): String? {
    if (weapon == null) return null
    val name = weapon.name.lowercase()
    val icon = weapon.icon.lowercase()
    val high = rarity == "rare" || rarity == "epic" || rarity == "legendary"
    return when {
        icon.contains("staff") || name.contains("bâton") || name.contains("sceptre") ->
            "hero/weapon_staff.png"
        icon.contains("dagger") || name.contains("dague") -> "hero/weapon_dagger.png"
        icon.contains("axe") || name.contains("hache") -> "hero/weapon_axe.png"
        icon.contains("mace") || icon.contains("eveningstar") || icon.contains("flail") ||
            name.contains("masse") || name.contains("marteau") || name.contains("fléau") ->
            "hero/weapon_mace.png"
        icon.contains("spear") || icon.contains("lance") || icon.contains("halberd") ||
            name.contains("lance") || name.contains("hallebarde") -> "hero/weapon_spear.png"
        icon.contains("whip") || name.contains("fouet") -> "hero/weapon_whip.png"
        icon.contains("greatsword") || (high && (name.contains("épée") || name.contains("lame"))) ->
            "hero/weapon_greatsword.png"
        high -> "hero/long_sword_slant.png"
        else -> "hero/broadsword.png"
    }
}

internal fun heroWeaponLayer(weapon: Item?): String? =
    weapon?.let { heroWeaponLayerAt(it, it.rarity) }

private fun isTwoHandedWeapon(weapon: Item?): Boolean {
    val layer = heroWeaponLayerAt(weapon, "rare") ?: return false
    return layer == "hero/weapon_greatsword.png" ||
        layer == "hero/weapon_staff.png" ||
        layer == "hero/weapon_spear.png"
}


internal fun heroShieldLayer(hands: Item?): String? {
    if (hands == null || !isShield(hands)) return null
    val icon = hands.icon.substringAfterLast('/').lowercase()
    return when {
        icon.startsWith("buckler1") -> "hero/buckler_round.png"
        icon.startsWith("buckler2") -> "hero/buckler_rb.png"
        icon.startsWith("buckler3") -> "hero/buckler_green.png"
        icon.startsWith("shield1") -> "hero/shield_kite1.png"
        icon.startsWith("shield2") -> "hero/shield_kite4.png"
        icon.startsWith("shield3") -> "hero/shield_kite_abyss.png"
        icon.startsWith("large_shield1") -> "hero/lshield_long_red.png"
        icon.startsWith("large_shield2") -> "hero/lshield_quartered.png"
        icon.startsWith("large_shield3") -> "hero/lshield_gold.png"
        else -> null
    }
}

/** Couches du paper doll, dans l'ordre de dessin (fond puis premier plan). */
internal fun heroLookLayers(state: GameState): List<String> {
    val weapon = equipped(state, "weapon")
    val body = equipped(state, "body")
    val head = equipped(state, "head")
    val feet = equipped(state, "feet")
    val hands = equipped(state, "hands")
    return buildList {
        add("hero/human_m.png")
        heroBodyLayer(body)?.let(::add)
        heroLegsLayer(body)?.let(::add)
        heroBootsLayer(feet)?.let(::add)
        heroHeadLayer(head)?.let(::add)
        heroShieldLayer(hands)?.let(::add)
        heroWeaponLayer(weapon)?.let(::add)
    }
}

/** Rendu par objet : sprites portables pré-générés, un par objet et rareté. */
internal fun heroLookLayersNew(state: GameState): List<String> =
    heroLookLayersFor(state.equipment)

/** Variante utilisable avec un équipement figé (instantané de fin, aperçu). */
internal fun heroLookLayersFor(equipment: List<Item>): List<String> {
    val weapon = equipment.firstOrNull { it.slot == "weapon" }
    val body = equipment.firstOrNull { it.slot == "body" }
    val head = equipment.firstOrNull { it.slot == "head" }
    val feet = equipment.firstOrNull { it.slot == "feet" }
    val hands = equipment.firstOrNull { it.slot == "hands" }
    val talisman = equipment.firstOrNull { it.slot == "talisman" }
    return buildList {
        add("hero/human_m.png")
        if (body == null) {
            add("hero/pants_brown.png")
        } else {
            heroItemSprite(body)?.let(::add)
        }
        heroItemSprite(feet)?.let(::add)
        heroItemSprite(head)?.let(::add)
        if (hands != null && (isShield(hands) || !isTwoHandedWeapon(weapon))) {
            heroItemSprite(hands)?.let(::add)
        }
        heroItemSprite(weapon)?.let(::add)
        heroItemSprite(talisman)?.let(::add)
    }
}

/** Affiche le paper doll de Kaelen pour une liste de couches donnée. */
@Composable
internal fun HeroPaperDoll(layers: List<String>, modifier: Modifier = Modifier) {
    Box(modifier) {
        layers.forEach { layer ->
            AssetImage(layer, Modifier.fillMaxSize(), fallback = false)
        }
    }
}
