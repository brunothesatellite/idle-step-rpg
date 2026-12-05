package com.brunothesatellite.idlesteprpg.ui

import android.content.res.Resources
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.brunothesatellite.idlesteprpg.R
import com.brunothesatellite.idlesteprpg.engine.BIOMES
import com.brunothesatellite.idlesteprpg.engine.setLabel
import com.brunothesatellite.idlesteprpg.engine.titleFor
import java.util.Locale

/* Libellés d'affichage traduits. Les fonctions du moteur restent la source
 * de vérité pour les identifiants et les règles ; ces helpers fournissent
 * uniquement le texte visible en français ou en anglais. */

fun slotLabelRes(res: Resources, slot: String): String = res.getString(
    when (slot) {
        "weapon" -> R.string.dashboard_slot_weapon
        "head" -> R.string.dashboard_slot_head
        "body" -> R.string.dashboard_slot_body
        "hands" -> R.string.dashboard_slot_hands
        "feet" -> R.string.dashboard_slot_feet
        "talisman" -> R.string.dashboard_slot_talisman
        else -> R.string.dashboard_item_generic
    }
)

@Composable
fun slotLabelRes(slot: String): String = slotLabelRes(LocalContext.current.resources, slot)

fun rarityLabelRes(res: Resources, rarity: String): String = res.getString(
    when (rarity) {
        "uncommon" -> R.string.dashboard_rarity_uncommon
        "rare" -> R.string.dashboard_rarity_rare
        "epic" -> R.string.dashboard_rarity_epic
        "legendary" -> R.string.dashboard_rarity_legendary
        else -> R.string.dashboard_rarity_common
    }
)

@Composable
fun rarityLabelRes(rarity: String): String = rarityLabelRes(LocalContext.current.resources, rarity)

fun setLabelRes(res: Resources, name: String): String = when (name) {
    "veilleur" -> res.getString(R.string.dashboard_set_veilleur)
    "braise" -> res.getString(R.string.dashboard_set_braise)
    "givre" -> res.getString(R.string.dashboard_set_givre)
    "os" -> res.getString(R.string.dashboard_set_os)
    "toile" -> res.getString(R.string.dashboard_set_toile)
    "cendre" -> res.getString(R.string.dashboard_set_cendre)
    "forge" -> res.getString(R.string.dashboard_set_forge)
    "serment" -> res.getString(R.string.dashboard_set_serment)
    "bois" -> res.getString(R.string.dashboard_set_bois)
    "abysse" -> res.getString(R.string.dashboard_set_abysse)
    "trone" -> res.getString(R.string.dashboard_set_trone)
    "mangrove" -> res.getString(R.string.dashboard_set_mangrove)
    "maree" -> res.getString(R.string.dashboard_set_maree)
    "prisme" -> res.getString(R.string.dashboard_set_prisme)
    "zenith" -> res.getString(R.string.dashboard_set_zenith)
    "eternite" -> res.getString(R.string.dashboard_set_eternite)
    else -> setLabel(name)
}

@Composable
fun setLabelRes(name: String): String =
    setLabelRes(LocalContext.current.resources, name)

@Composable
fun tierLabelRes(ferveur: Int): String = when {
    ferveur >= 100 -> stringResource(R.string.dashboard_tier_burning_soul)
    ferveur >= 75 -> stringResource(R.string.dashboard_tier_tempest)
    ferveur >= 50 -> stringResource(R.string.dashboard_tier_furnace)
    ferveur >= 25 -> stringResource(R.string.dashboard_tier_ember)
    else -> stringResource(R.string.dashboard_tier_kindling)
}

@Composable
fun titleLabelRes(floor: Int): String = when {
    floor >= 500 -> stringResource(R.string.dashboard_title_soul_legend)
    floor >= 101 -> titleFor(floor)
    floor >= 100 -> stringResource(R.string.dashboard_title_soul_legend)
    floor >= 71 -> stringResource(R.string.dashboard_title_throne_sovereign)
    floor >= 61 -> stringResource(R.string.dashboard_title_abyss_walker)
    floor >= 51 -> stringResource(R.string.dashboard_title_wood_watcher)
    floor >= 41 -> stringResource(R.string.dashboard_title_peaks_sovereign)
    floor >= 31 -> stringResource(R.string.dashboard_title_forge_guardian)
    floor >= 21 -> stringResource(R.string.dashboard_title_ash_walker)
    floor >= 11 -> stringResource(R.string.dashboard_title_abyss_pilgrim)
    floor >= 5 -> stringResource(R.string.dashboard_title_crypt_watcher)
    else -> stringResource(R.string.dashboard_title_pilgrim)
}

@Composable
fun biomeLabelRes(id: String): String = when (id) {
    "crypts" -> stringResource(R.string.dashboard_biome_crypts)
    "catacombs" -> stringResource(R.string.dashboard_biome_catacombs)
    "ash" -> stringResource(R.string.dashboard_biome_ash)
    "forge" -> stringResource(R.string.dashboard_biome_forge)
    "peaks" -> stringResource(R.string.dashboard_biome_peaks)
    "woods" -> stringResource(R.string.dashboard_biome_woods)
    "abyss" -> stringResource(R.string.dashboard_biome_abyss)
    else -> BIOMES.firstOrNull { it.key == id }?.name ?: stringResource(R.string.dashboard_biome_throne)
}

private val EXTENSION_RULE_LABELS: Map<String, String> = mapOf(
        "ext_marais_putride" to "Marais putride",
        "ext_hauts_fonds" to "Hauts-fonds",
        "ext_nid_de_serpents" to "Nid de serpents",
        "ext_nid_d_araignees" to "Nid d'araignées",
        "ext_fosses_de_vase" to "Fosses de vase",
        "ext_cavernes_fongiques" to "Cavernes fongiques",
        "ext_ruche" to "Ruche",
        "ext_jungle_de_lianes" to "Jungle de lianes",
        "ext_ossuaire" to "Ossuaire",
        "ext_cathedrale_des_marees" to "Cathédrale des marées",
        "ext_glaciers" to "Glaciers",
        "ext_volcan" to "Volcan",
        "ext_cavernes_de_cristal" to "Cavernes de cristal",
        "ext_mechanopolis" to "Mechanopolis",
        "ext_laboratoire_interdit" to "Laboratoire interdit",
        "ext_coffres_forts" to "Coffres-forts",
        "ext_tombes_royales" to "Tombes royales",
        "ext_desert_de_verre" to "Désert de verre",
        "ext_cite_celeste" to "Cité céleste",
        "ext_ziggurat" to "Ziggurat",
        "ext_dis_cite_de_fer" to "Dis, cité de fer",
        "ext_gehenna" to "Gehenna",
        "ext_cocytus" to "Cocytus",
        "ext_tartarus" to "Tartarus",
        "ext_pandemonium" to "Pandémonium",
        "ext_chair_et_nerfs" to "Chair et nerfs",
        "ext_braise_eternelle" to "Braise éternelle",
        "ext_trone_brise" to "Trône brisé",
        "ext_palais_des_miroirs" to "Palais des miroirs",
        "ext_reve_fievreux" to "Rêve fiévreux",
        "ext_horloge_de_sable" to "Horloge de sable",
        "ext_cite_de_cuivre" to "Cité de cuivre",
        "ext_vide" to "Vide",
        "ext_foret_petrifiee" to "Forêt pétrifiée",
        "ext_jardin_d_os" to "Jardin d'os",
        "ext_necropole_de_sel" to "Nécropole de sel",
        "ext_bibliotheque_noyee" to "Bibliothèque noyée",
        "ext_noyau_abyssal" to "Noyau abyssal",
        "ext_cathedrale_de_cendre" to "Cathédrale de cendre",
        "ext_trone_de_l_ultra" to "Trône de l'Ultra"
)

private val EXTENSION_RULE_DESCS: Map<String, String> = mapOf(
        "ext_marais_putride" to "L'eau monte : la marche coûte 20 % de pas en plus, amphibiens pullulants.",
        "ext_hauts_fonds" to "La marée dicte le rythme : un combat sur trois est un gardien mineur.",
        "ext_nid_de_serpents" to "Le venin s'accumule : chaque combat non mortel ajoute une dose de poison.",
        "ext_nid_d_araignees" to "Les toiles ralentissent : la vitesse du héros baisse de 10 %.",
        "ext_fosses_de_vase" to "L'acide ronge : l'équipement perd 1 % de durabilité par combat.",
        "ext_cavernes_fongiques" to "Les spores explosent : nuage de dégâts à la mort des monstres.",
        "ext_ruche" to "L'essaim coordonne : les monstres communs attaquent par deux.",
        "ext_jungle_de_lianes" to "La canopée cache : les gardiens ne sont révélés qu'au dernier moment.",
        "ext_ossuaire" to "Les os s'assemblent : les monstres vaincus laissent parfois un éclat d'os.",
        "ext_cathedrale_des_marees" to "La marée bénit : soins +25 % PV, mais les gardiens frappent plus fort.",
        "ext_glaciers" to "Le blizzard : 10 % de chances d'annuler un combat et de gagner 20 m.",
        "ext_volcan" to "La lave monte : chaque défaite coûte 10 % de PV maximum en plus.",
        "ext_cavernes_de_cristal" to "Les éclats chantent : critiques +15 %, PV des gardiens +10 %.",
        "ext_mechanopolis" to "Les engrenages accélèrent : intervalle d'attaque des monstres -10 %.",
        "ext_laboratoire_interdit" to "Les expériences débordent : chaque biome change une résistance aléatoire.",
        "ext_coffres_forts" to "Tout est verrouillé : coffres rares mais pièce rare garantie.",
        "ext_tombes_royales" to "Les rois veillent : les gardiens ressuscitent une fois à 30 % de PV.",
        "ext_desert_de_verre" to "Le mirage : distances affichées ±10 %, embuscades fréquentes.",
        "ext_cite_celeste" to "La lumière juge : dégâts contre les morts-vivants +30 %.",
        "ext_ziggurat" to "Chaque étage juge : les gardiens gagnent une capacité par palier.",
        "ext_dis_cite_de_fer" to "La cité broie : dégâts subis +15 %, or gagné +25 %.",
        "ext_gehenna" to "Le soufre : potions de soin inefficaces, élixirs doublés.",
        "ext_cocytus" to "Le froid absolu : la ferveur ne se recharge pas hors camp.",
        "ext_tartarus" to "L'obscurité totale : critiques des monstres +10 %, vision réduite.",
        "ext_pandemonium" to "Le chaos : un modificateur aléatoire s'applique à chaque palier.",
        "ext_chair_et_nerfs" to "La chair repousse : les monstres récupèrent 5 % de PV à chaque attaque.",
        "ext_braise_eternelle" to "La braise ne meurt pas : les gardiens enragent deux fois plus tôt.",
        "ext_trone_brise" to "Le trône fissuré : gardiens à 2 capacités et +30 % PV.",
        "ext_palais_des_miroirs" to "Les reflets : 20 % des combats sont des copies du héros.",
        "ext_reve_fievreux" to "Le rêve se fissure : les paliers impairs sont deux fois plus longs.",
        "ext_horloge_de_sable" to "Le temps file : chaque palier doit être fini en un nombre de pas limité.",
        "ext_cite_de_cuivre" to "Les automates patrouillent : les coffres sont gardés par un gardien mineur.",
        "ext_vide" to "Le vide aspire : 5 % de chances de perdre 10 m au lieu de progresser.",
        "ext_foret_petrifiee" to "Le bois est pierre : monstres +20 % PV et plus lents.",
        "ext_jardin_d_os" to "Les racines d'os : les monstres soignent les autres de 5 % par tour.",
        "ext_necropole_de_sel" to "Le sel conserve : aucune régénération hors camp, rations +50 %.",
        "ext_bibliotheque_noyee" to "Les livres murmurent : +1 capacité aléatoire pour les gardiens.",
        "ext_noyau_abyssal" to "Le noyau bat : les monstres gagnent 2 % d'ATQ par palier du biome.",
        "ext_cathedrale_de_cendre" to "Les cloches sonnent : chaque gardien vaincu rend 10 % de PV.",
        "ext_trone_de_l_ultra" to "L'ultime gardien : 3 phases, capacités renforcées, aucune retraite."
)

private val EXTENSION_RULE_DESCS_EN: Map<String, String> = mapOf(
        "ext_marais_putride" to "The water rises: walking costs 20% more steps, amphibians swarm.",
        "ext_hauts_fonds" to "The tide sets the pace: one fight in three is a minor guardian.",
        "ext_nid_de_serpents" to "Venom builds up: each non-lethal fight adds a poison stack.",
        "ext_nid_d_araignees" to "Webs slow you down: hero speed is reduced by 10%.",
        "ext_fosses_de_vase" to "Acid eats away: equipment loses 1% durability per fight.",
        "ext_cavernes_fongiques" to "Spores burst: a damage cloud when monsters die.",
        "ext_ruche" to "The swarm coordinates: common monsters attack in pairs.",
        "ext_jungle_de_lianes" to "The canopy hides: guardians are revealed only at the last moment.",
        "ext_ossuaire" to "Bones assemble: slain monsters sometimes leave a bone shard.",
        "ext_cathedrale_des_marees" to "The tide blesses: healing +25% HP, but guardians hit harder.",
        "ext_glaciers" to "Blizzard: 10% chance to cancel a fight and gain 20 m.",
        "ext_volcan" to "Lava rises: each defeat costs 10% more maximum HP.",
        "ext_cavernes_de_cristal" to "Shards sing: crits +15%, guardian HP +10%.",
        "ext_mechanopolis" to "Gears accelerate: monster attack interval -10%.",
        "ext_laboratoire_interdit" to "Experiments overflow: each biome changes a random resistance.",
        "ext_coffres_forts" to "Everything is locked: chests are rare but guarantee a rare item.",
        "ext_tombes_royales" to "Kings watch: guardians revive once at 30% HP.",
        "ext_desert_de_verre" to "Mirage: displayed distances vary by ±10%, ambushes are frequent.",
        "ext_cite_celeste" to "Light judges: damage against undead +30%.",
        "ext_ziggurat" to "Each floor judges: guardians gain one ability per floor.",
        "ext_dis_cite_de_fer" to "The city crushes: damage taken +15%, gold earned +25%.",
        "ext_gehenna" to "Sulphur: healing potions are ineffective, elixirs doubled.",
        "ext_cocytus" to "Absolute cold: fervour does not refill outside camp.",
        "ext_tartarus" to "Total darkness: monster crits +10%, reduced vision.",
        "ext_pandemonium" to "Chaos: a random modifier applies to each floor.",
        "ext_chair_et_nerfs" to "Flesh regrows: monsters recover 5% HP on each attack.",
        "ext_braise_eternelle" to "The ember never dies: guardians enrage twice as early.",
        "ext_trone_brise" to "The cracked throne: guardians have 2 abilities and +30% HP.",
        "ext_palais_des_miroirs" to "Reflections: 20% of fights are copies of the hero.",
        "ext_reve_fievreux" to "The dream cracks: odd floors are twice as long.",
        "ext_horloge_de_sable" to "Time runs out: each floor must be finished within a limited number of steps.",
        "ext_cite_de_cuivre" to "Automata patrol: chests are guarded by a minor guardian.",
        "ext_vide" to "The void pulls: 5% chance to lose 10 m instead of progressing.",
        "ext_foret_petrifiee" to "Wood is stone: monsters +20% HP and slower.",
        "ext_jardin_d_os" to "Bone roots: monsters heal each other for 5% per turn.",
        "ext_necropole_de_sel" to "Salt preserves: no regen outside camp, rations +50%.",
        "ext_bibliotheque_noyee" to "Books whisper: guardians gain +1 random ability.",
        "ext_noyau_abyssal" to "The core beats: monsters gain 2% ATK per floor of the biome.",
        "ext_cathedrale_de_cendre" to "Bells toll: each guardian defeated restores 10% HP.",
        "ext_trone_de_l_ultra" to "The ultimate guardian: 3 phases, empowered abilities, no retreat."
)

@Composable
fun biomeRuleLabelRes(id: String): String = when (id) {
    "crypts" -> stringResource(R.string.dashboard_rule_crypts_label)
    "catacombs" -> stringResource(R.string.dashboard_rule_catacombs_label)
    "ash" -> stringResource(R.string.dashboard_rule_ash_label)
    "forge" -> stringResource(R.string.dashboard_rule_forge_label)
    "peaks" -> stringResource(R.string.dashboard_rule_peaks_label)
    "woods" -> stringResource(R.string.dashboard_rule_woods_label)
    "abyss" -> stringResource(R.string.dashboard_rule_abyss_label)
    "extension" -> "Marche lointaine"
    "trone_echoes" -> stringResource(R.string.dashboard_rule_echoes_label)
    "seuil" -> stringResource(R.string.dashboard_rule_threshold_label)
    "trone_broken" -> stringResource(R.string.dashboard_rule_trone_broken_label)
    else -> {
        val fr = LocalConfiguration.current.locales[0].language == "fr"
        if (fr) EXTENSION_RULE_LABELS[id] ?: stringResource(R.string.dashboard_rule_throne_label)
        else id.removePrefix("ext_").replace('_', ' ').split(' ').joinToString(" ") { w ->
            w.replaceFirstChar { it.uppercase() }
        }
    }
}

@Composable
fun biomeRuleDescRes(id: String): String = when (id) {
    "crypts" -> stringResource(R.string.dashboard_rule_crypts_desc)
    "catacombs" -> stringResource(R.string.dashboard_rule_catacombs_desc)
    "ash" -> stringResource(R.string.dashboard_rule_ash_desc)
    "forge" -> stringResource(R.string.dashboard_rule_forge_desc)
    "peaks" -> stringResource(R.string.dashboard_rule_peaks_desc)
    "woods" -> stringResource(R.string.dashboard_rule_woods_desc)
    "abyss" -> stringResource(R.string.dashboard_rule_abyss_desc)
    "trone_echoes" -> stringResource(R.string.dashboard_rule_echoes_desc)
    "seuil" -> stringResource(R.string.dashboard_rule_threshold_desc)
    "trone_broken" -> stringResource(R.string.dashboard_rule_trone_broken_desc)
    "extension" -> "La marche s'éloigne : PV et ATQ ennemis augmentent avec l'arc."
    else -> {
        val fr = LocalConfiguration.current.locales[0].language == "fr"
        if (fr) EXTENSION_RULE_DESCS[id] ?: stringResource(R.string.dashboard_rule_throne_desc)
        else EXTENSION_RULE_DESCS_EN[id] ?: stringResource(R.string.dashboard_rule_throne_desc)
    }
}

@Composable
fun upgradeNameRes(key: String): String = when (key) {
    "blade" -> stringResource(R.string.dashboard_upgrade_blade_name)
    "breath" -> stringResource(R.string.dashboard_upgrade_breath_name)
    "swift" -> stringResource(R.string.dashboard_upgrade_swift_name)
    else -> stringResource(R.string.dashboard_upgrade_generic_name)
}

@Composable
fun upgradeDescRes(key: String): String = when (key) {
    "blade" -> stringResource(R.string.dashboard_upgrade_blade_desc)
    "breath" -> stringResource(R.string.dashboard_upgrade_breath_desc)
    "swift" -> stringResource(R.string.dashboard_upgrade_swift_desc)
    else -> stringResource(R.string.dashboard_upgrade_generic_desc)
}

@Composable
fun abilityLabelRes(id: String): String = when (id) {
    "drain" -> stringResource(R.string.dashboard_ability_drain)
    "regen" -> stringResource(R.string.dashboard_ability_regen)
    "roots" -> stringResource(R.string.dashboard_ability_roots)
    "acid" -> stringResource(R.string.dashboard_ability_acid)
    "breath" -> stringResource(R.string.dashboard_ability_breath)
    "shield" -> stringResource(R.string.dashboard_ability_shield)
    "pressure" -> stringResource(R.string.dashboard_ability_pressure)
    "rupture" -> stringResource(R.string.dashboard_ability_rupture)
    "edit" -> stringResource(R.string.dashboard_ability_edit)
    "serment" -> stringResource(R.string.dashboard_ability_serment)
    "jugement" -> stringResource(R.string.dashboard_ability_jugement)
    "verdict" -> stringResource(R.string.dashboard_ability_verdict)
    else -> stringResource(R.string.dashboard_ability_slam)
}

@Composable
fun contextLabelRes(context: String): String = when (context) {
    "combat" -> stringResource(R.string.dashboard_context_combat)
    "camp" -> stringResource(R.string.dashboard_context_camp)
    else -> stringResource(R.string.dashboard_context_both)
}

/** Nombre formaté selon la langue de l'application (virgule ou point décimal). */
fun decimalRes(res: Resources, value: Double, digits: Int = 1): String {
    val locale: Locale = res.configuration.locales[0]
    return String.format(locale, "%.${digits}f", value)
}

@Composable
fun decimalRes(value: Double, digits: Int = 1): String {
    val locale: Locale = LocalConfiguration.current.locales[0]
    return String.format(locale, "%.${digits}f", value)
}
