package com.brunothesatellite.idlesteprpg.engine

data class AnnexDefinition(
    val key: String,
    val name: String,
    val milestone: Int,
    val pool: MobPool
)

val ANNEXES = listOf(
    AnnexDefinition("annex_bazar_des_ombres", "Bazar des ombres", 100, MobPool(
        easy = listOf(MobTemplate("Elf", "mon/elf.png"), MobTemplate("Gnome", "mon/gnome.png"), MobTemplate("Halfling", "mon/halfling.png"), MobTemplate("Human", "mon/human.png")),
        mid = listOf(MobTemplate("Human Slave", "mon/human_slave.png"), MobTemplate("Slave Freed", "mon/slave_freed.png")),
        hard = listOf(MobTemplate("Dwarf", "mon/dwarf.png"), MobTemplate("Kenku Winged", "mon/kenku_winged.png")),
        bosses = listOf(BossTemplate("Tengu", "mon/tengu.png"), BossTemplate("Tengu Reaver", "mon/tengu_reaver.png"), BossTemplate("Yaktaur", "mon/yaktaur.png"), BossTemplate("Yaktaur Captain", "mon/yaktaur_captain.png"))
    )),
    AnnexDefinition("annex_ar_ne_des_damn_s", "Arène des damnés", 100, MobPool(
        easy = listOf(MobTemplate("Centaur", "mon/centaur.png"), MobTemplate("Warmonger", "mon/warmonger.png"), MobTemplate("Tormentor", "mon/tormentor.png"), MobTemplate("Torturous", "mon/torturous.png")),
        mid = listOf(MobTemplate("Deformed Elf", "mon/deformed_elf.png"), MobTemplate("Deformed Human", "mon/deformed_human.png")),
        hard = listOf(MobTemplate("Killer Klown", "mon/killer_klown.png"), MobTemplate("Killer Klown Blue", "mon/killer_klown_blue.png")),
        bosses = listOf(BossTemplate("Saint Roka", "mon/saint_roka.png"), BossTemplate("Sonja", "mon/sonja.png"), BossTemplate("Urug", "mon/urug.png"), BossTemplate("Vashnia", "mon/vashnia.png"))
    )),
    AnnexDefinition("annex_m_nagerie_de_verre", "Ménagerie de verre", 200, MobPool(
        easy = listOf(MobTemplate("Butterfly 8", "mon/butterfly_8.png"), MobTemplate("Butterfly 9", "mon/butterfly_9.png"), MobTemplate("Emperor Scorpion", "mon/emperor_scorpion.png"), MobTemplate("Turtle", "mon/turtle.png")),
        mid = listOf(MobTemplate("Viper", "mon/viper.png"), MobTemplate("War Dog", "mon/war_dog.png")),
        hard = listOf(MobTemplate("Warg", "mon/warg.png"), MobTemplate("Water Moccasin", "mon/water_moccasin.png")),
        bosses = listOf(BossTemplate("Yak", "mon/yak.png"), BossTemplate("Hippogriff", "mon/hippogriff.png"), BossTemplate("Raven", "mon/raven.png"), BossTemplate("Lindwurm", "mon/lindwurm.png"))
    )),
    AnnexDefinition("annex_peste_rose", "Peste rose", 200, MobPool(
        easy = listOf(MobTemplate("Very Ugly Thing 4", "mon/very_ugly_thing_4.png"), MobTemplate("Very Ugly Thing 5", "mon/very_ugly_thing_5.png"), MobTemplate("White Imp", "mon/white_imp.png"), MobTemplate("Ynoxinul", "mon/ynoxinul.png")),
        mid = listOf(MobTemplate("Mutant Beast", "mon/mutant_beast.png"), MobTemplate("Pulsating Lump", "mon/pulsating_lump.png")),
        hard = listOf(MobTemplate("Killer Klown Green", "mon/killer_klown_green.png"), MobTemplate("Killer Klown Purple", "mon/killer_klown_purple.png")),
        bosses = listOf(BossTemplate("Killer Klown Red", "mon/killer_klown_red.png"), BossTemplate("Killer Klown Yellow", "mon/killer_klown_yellow.png"), BossTemplate("Phoenix", "mon/phoenix.png"), BossTemplate("Grand Avatar", "mon/grand_avatar.png"))
    )),
    AnnexDefinition("annex_aube_du_n_ant", "Aube du néant", 300, MobPool(
        easy = listOf(MobTemplate("Labrat Unseen", "mon/labrat_unseen.png"), MobTemplate("Moth Of Suppression", "mon/moth_of_suppression.png"), MobTemplate("Gigabat", "mon/gigabat.png"), MobTemplate("Megabat", "mon/megabat.png")),
        mid = listOf(MobTemplate("Microbat", "mon/microbat.png"), MobTemplate("Phase Bat", "mon/phase_bat.png")),
        hard = listOf(MobTemplate("Vapour", "mon/vapour.png"), MobTemplate("Wellspring", "mon/wellspring.png")),
        bosses = listOf(BossTemplate("Worldbinder", "mon/worldbinder.png"), BossTemplate("Glowing Shapeshifter", "mon/glowing_shapeshifter.png"), BossTemplate("Shapeshifter", "mon/shapeshifter.png"), BossTemplate("Lava Worm", "mon/lava_worm.png"))
    )),
    AnnexDefinition("annex_serre_des_f_es", "Serre des fées", 300, MobPool(
        easy = listOf(MobTemplate("Spriggan", "mon/spriggan.png"), MobTemplate("Spriggan Defender", "mon/spriggan_defender.png"), MobTemplate("Spriggan Rider", "mon/spriggan_rider.png"), MobTemplate("Formicid", "mon/formicid.png")),
        mid = listOf(MobTemplate("Enchantress Human", "mon/enchantress_human.png"), MobTemplate("Entropy Weaver", "mon/entropy_weaver.png")),
        hard = listOf(MobTemplate("Water Nymph", "mon/water_nymph.png"), MobTemplate("Leshy", "mon/leshy.png")),
        bosses = listOf(BossTemplate("Lamia", "mon/lamia.png"), BossTemplate("Mara", "mon/mara.png"), BossTemplate("Psyche", "mon/psyche.png"), BossTemplate("Natasha", "mon/natasha.png"))
    )),
    AnnexDefinition("annex_forge_des_scories", "Forge des scories", 400, MobPool(
        easy = listOf(MobTemplate("Ironbrand Convoker", "mon/ironbrand_convoker.png"), MobTemplate("Ironheart Preserver", "mon/ironheart_preserver.png"), MobTemplate("Salamander", "mon/salamander.png"), MobTemplate("Salamander Firebrand", "mon/salamander_firebrand.png")),
        mid = listOf(MobTemplate("Salamander Mystic", "mon/salamander_mystic.png"), MobTemplate("Salamander Stormcaller", "mon/salamander_stormcaller.png")),
        hard = listOf(MobTemplate("Joseph", "mon/joseph.png"), MobTemplate("Josephine", "mon/josephine.png")),
        bosses = listOf(BossTemplate("Jozef", "mon/jozef.png"), BossTemplate("Kirke", "mon/kirke.png"), BossTemplate("Menkaure", "mon/menkaure.png"), BossTemplate("Mennas", "mon/mennas.png"))
    )),
    AnnexDefinition("annex_nid_du_ver", "Nid du Ver", 400, MobPool(
        easy = listOf(MobTemplate("Tiamat Black", "mon/tiamat_black.png"), MobTemplate("Tiamat Green", "mon/tiamat_green.png"), MobTemplate("Tiamat Grey", "mon/tiamat_grey.png"), MobTemplate("Tiamat Mottled", "mon/tiamat_mottled.png")),
        mid = listOf(MobTemplate("Tiamat Pale", "mon/tiamat_pale.png"), MobTemplate("Tiamat Red", "mon/tiamat_red.png")),
        hard = listOf(MobTemplate("Tiamat White", "mon/tiamat_white.png"), MobTemplate("Tiamat Yellow", "mon/tiamat_yellow.png")),
        bosses = listOf(BossTemplate("Michael", "mon/michael.png"), BossTemplate("Murray", "mon/murray.png"), BossTemplate("Norris", "mon/norris.png"), BossTemplate("Norris With Board", "mon/norris_with_board.png"))
    ))
)

val HUNT_ONLY_MOBS = listOf(
    MobTemplate("Deep Elf Annihilator", "mon/deep_elf_annihilator.png"),
    MobTemplate("Deep Elf Blademaster", "mon/deep_elf_blademaster.png"),
    MobTemplate("Deep Elf Fighter", "mon/deep_elf_fighter.png"),
    MobTemplate("Louise", "mon/louise.png"),
    MobTemplate("Margery", "mon/margery.png"),
    MobTemplate("Maud", "mon/maud.png"),
    MobTemplate("Maurice", "mon/maurice.png"),
    MobTemplate("Nellie", "mon/nellie.png"),
    MobTemplate("Nergalle", "mon/nergalle.png"),
    MobTemplate("Nessos", "mon/nessos.png"),
    MobTemplate("Polyphemus", "mon/polyphemus.png"),
    MobTemplate("Purgy", "mon/purgy.png"),
    MobTemplate("Robin", "mon/robin.png"),
    MobTemplate("Roxanne", "mon/roxanne.png"),
    MobTemplate("Rupert", "mon/rupert.png"),
    MobTemplate("Snorg", "mon/snorg.png"),
    MobTemplate("Sojobo", "mon/sojobo.png"),
    MobTemplate("Terence", "mon/terence.png"),
    MobTemplate("Wiglaf", "mon/wiglaf.png"),
    MobTemplate("Xtahua", "mon/xtahua.png")
)
