package com.brunothesatellite.idlesteprpg

import com.brunothesatellite.idlesteprpg.engine.BIOME_POOLS
import com.brunothesatellite.idlesteprpg.engine.BIOME_SETS
import com.brunothesatellite.idlesteprpg.engine.BIOMES
import com.brunothesatellite.idlesteprpg.engine.ANNEXES
import com.brunothesatellite.idlesteprpg.engine.HUNT_ONLY_MOBS
import com.brunothesatellite.idlesteprpg.engine.ITEM_SETS
import com.brunothesatellite.idlesteprpg.engine.setBonusDescription
import com.brunothesatellite.idlesteprpg.engine.setLabel
import com.brunothesatellite.idlesteprpg.engine.ownedSetSlots
import com.brunothesatellite.idlesteprpg.engine.discoveredSetSlots
import com.brunothesatellite.idlesteprpg.engine.biomeRuleFor
import com.brunothesatellite.idlesteprpg.engine.CONSUMABLES
import com.brunothesatellite.idlesteprpg.engine.GameEngine
import com.brunothesatellite.idlesteprpg.engine.GameState
import com.brunothesatellite.idlesteprpg.engine.deepCopy
import com.brunothesatellite.idlesteprpg.engine.Item
import com.brunothesatellite.idlesteprpg.engine.SHIELD_LOOT
import com.brunothesatellite.idlesteprpg.engine.isShield
import com.brunothesatellite.idlesteprpg.engine.shieldLootFor
import com.brunothesatellite.idlesteprpg.ui.heroLookLayers
import com.brunothesatellite.idlesteprpg.ui.heroShieldLayer
import com.brunothesatellite.idlesteprpg.engine.LOOT_TEMPLATES
import com.brunothesatellite.idlesteprpg.engine.biomeKeyFor
import com.brunothesatellite.idlesteprpg.engine.musicKeyFor
import com.brunothesatellite.idlesteprpg.ui.sceneKeyFor
import com.brunothesatellite.idlesteprpg.engine.isMobDiscovered
import com.brunothesatellite.idlesteprpg.engine.discoveredSetSlots
import com.brunothesatellite.idlesteprpg.engine.lootTemplatesFor
import com.brunothesatellite.idlesteprpg.engine.bossFor
import com.brunothesatellite.idlesteprpg.engine.titleFor
import com.brunothesatellite.idlesteprpg.engine.specialBossFloor
import com.brunothesatellite.idlesteprpg.engine.specialBossStep
import com.brunothesatellite.idlesteprpg.engine.allBossTemplates
import com.brunothesatellite.idlesteprpg.engine.allMobTemplates
import com.brunothesatellite.idlesteprpg.engine.mobPoolFor
import com.brunothesatellite.idlesteprpg.engine.statsOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ModelTest {

    @Test
    fun biomesSwitchEveryTenFloors() {
        assertEquals("crypts", biomeKeyFor(1))
        assertEquals("crypts", biomeKeyFor(10))
        assertEquals("catacombs", biomeKeyFor(11))
        assertEquals("catacombs", biomeKeyFor(20))
        assertEquals("ash", biomeKeyFor(21))
        assertEquals("forge", biomeKeyFor(31))
        assertEquals("peaks", biomeKeyFor(41))
        assertEquals("woods", biomeKeyFor(51))
        assertEquals("abyss", biomeKeyFor(61))
        assertEquals("throne", biomeKeyFor(71))
        assertEquals("cathedrale_des_marees", biomeKeyFor(200))
        assertEquals("glaciers", biomeKeyFor(201))
        assertEquals("trone_de_l_ultra", biomeKeyFor(500))
    }

    @Test
    fun eachBiomeHasACompleteMobPool() {
        BIOME_POOLS.forEach { (key, pool) ->
            assertTrue("$key easy", pool.easy.isNotEmpty())
            assertTrue("$key mid", pool.mid.isNotEmpty())
            assertTrue("$key hard", pool.hard.isNotEmpty())
            assertTrue("$key bosses", pool.bosses.isNotEmpty())
        }
    }

    @Test
    fun mobPoolsAreBiomeSpecific() {
        val crypt = mobPoolFor(1).easy.first().icon
        val catacomb = mobPoolFor(11).easy.first().icon
        val woods = mobPoolFor(51).easy.first().icon
        val abyss = mobPoolFor(61).easy.first().icon
        assertNotEquals(crypt, catacomb)
        assertNotEquals(catacomb, woods)
        assertNotEquals(woods, abyss)
    }

    @Test
    fun throneActsHaveOwnMusicAndScenery() {
        assertEquals("throne_marches", musicKeyFor(71))
        assertEquals("throne_marches", musicKeyFor(80))
        assertEquals("throne_echoes", musicKeyFor(81))
        assertEquals("throne_echoes", musicKeyFor(90))
        assertEquals("throne_seuil", musicKeyFor(91))
        assertEquals("throne_seuil", musicKeyFor(100))
        assertEquals("marais_putride", musicKeyFor(101))
        assertEquals("throne_marches", sceneKeyFor(75, "throne"))
        assertEquals("throne_echoes", sceneKeyFor(85, "throne"))
        assertEquals("throne_seuil", sceneKeyFor(95, "throne"))
        assertEquals("abyss", sceneKeyFor(70, "abyss"))
    }

    @Test
    fun chapterCardsSeenSurvivesDeepCopy() {
        val state = GameState(chapterCardsSeen = setOf("act71", "boss:Asmodée"))
        assertEquals(state.chapterCardsSeen, state.deepCopy().chapterCardsSeen)
    }

    @Test
    fun newHighLevelSetsAreComplete() {
        val newSets = listOf("mangrove", "maree", "prisme", "zenith", "eternite")
        assertEquals(26, ITEM_SETS.size)
        newSets.forEach { key ->
            assertTrue("label $key", setLabel(key).isNotBlank())
            assertTrue("2 pieces $key", setBonusDescription(key, 2).isNotBlank())
            assertTrue("4 pieces $key", setBonusDescription(key, 4).isNotBlank())
            assertTrue("6 pieces $key", setBonusDescription(key, 6).isNotBlank())
            assertTrue("drops $key", BIOME_SETS.values.any { key in it })
        }
        assertEquals(listOf("mangrove"), BIOME_SETS["fosses_de_vase"])
        assertEquals(listOf("mangrove"), BIOME_SETS["cavernes_fongiques"])
        assertEquals(listOf("maree"), BIOME_SETS["hauts_fonds"])
        assertEquals(listOf("maree"), BIOME_SETS["cathedrale_des_marees"])
        assertEquals(listOf("prisme"), BIOME_SETS["cavernes_de_cristal"])
        assertEquals(listOf("prisme"), BIOME_SETS["laboratoire_interdit"])
        assertEquals(listOf("zenith"), BIOME_SETS["ziggurat"])
        assertEquals(listOf("zenith"), BIOME_SETS["desert_de_verre"])
        assertEquals(listOf("eternite"), BIOME_SETS["trone_brise"])
        assertEquals(listOf("eternite"), BIOME_SETS["trone_de_l_ultra"])
    }

    @Test
    fun ownedSetSlotsDistinguishesAbsentPiece() {
        val state = GameState()
        state.equipment = listOf(
            Item("w", "Arme", "weapon", "rare", "item/long_sword3.png", 100, setName = "eternite")
        )
        state.inventory = listOf(
            Item("h", "Tête", "head", "rare", "item/helmet3.png", 100, setName = "eternite")
        )
        state.setPiecesDiscovered = mapOf("eternite" to listOf("weapon", "head", "body"))

        assertEquals(setOf("weapon", "head"), ownedSetSlots(state, "eternite"))
        assertEquals(setOf("weapon", "head", "body"), discoveredSetSlots(state, "eternite"))
    }

    @Test
    fun bossesFollowBiomeAndMilestones() {
        assertEquals(mobPoolFor(10).bosses[1].name, bossFor(10).name)
        assertEquals(mobPoolFor(20).bosses[1].name, bossFor(20).name)
        assertEquals(mobPoolFor(30).bosses[1].name, bossFor(30).name)
        assertEquals(mobPoolFor(40).bosses[1].name, bossFor(40).name)
        assertEquals("Dragon de givre", bossFor(50).name)
        assertEquals(mobPoolFor(60).bosses[1].name, bossFor(60).name)
        assertEquals(mobPoolFor(70).bosses[1].name, bossFor(70).name)
        assertEquals("Héraut du Trône", bossFor(80).name)
        assertEquals("Vice-roi déchu", bossFor(90).name)
        assertEquals("Asmodée", bossFor(100).name)
        assertEquals("Géryon, le Triple", bossFor(200).name)
        assertEquals("Tiamat, la Mère", bossFor(300).name)
        assertEquals("Lom Lobon, le Vent", bossFor(400).name)
        assertEquals("L'Âme Première", bossFor(500).name)
    }

    @Test
    fun finalBossIsOnlyAFixedMilestone() {
        assertFalse(mobPoolFor(80).bosses.any { it.name == "L'Âme Première" })
        assertEquals("L'Âme Première", bossFor(500).name)
        assertTrue(allBossTemplates().any { it.name == "L'Âme Première" })
        assertEquals(500, specialBossFloor("L'Âme Première"))
        assertNull(specialBossStep("L'Âme Première"))
    }

    @Test
    fun megaBossesAtHundredStepAreMilestones() {
        assertEquals(100, specialBossFloor("Asmodée"))
        assertEquals(200, specialBossFloor("Géryon, le Triple"))
        assertEquals(300, specialBossFloor("Tiamat, la Mère"))
        assertEquals(400, specialBossFloor("Lom Lobon, le Vent"))
        assertEquals("Asmodée", bossFor(100).name)
        assertEquals("Géryon, le Triple", bossFor(200).name)
        assertEquals("Tiamat, la Mère", bossFor(300).name)
        assertEquals("Lom Lobon, le Vent", bossFor(400).name)
    }

    @Test
    fun titlesProgressBeyondFloorHundred() {
        assertEquals("Légende des Âmes", titleFor(100))
        assertEquals("Marcheur de Marais putride", titleFor(101))
        assertEquals("Marcheur de Trône de l'Ultra", titleFor(499))
        assertEquals("Légende des Âmes", titleFor(500))
    }

    @Test
    fun throneEchoVariantsKeepAverageBudget() {
        val pool = mobPoolFor(71)
        assertTrue(pool.easy.map { it.hpMult }.average() in 0.97..1.03)
        assertTrue(pool.easy.map { it.atkMult }.average() in 0.97..1.03)
        assertTrue(pool.mid.map { it.hpMult }.average() in 0.97..1.03)
        assertTrue(pool.mid.map { it.atkMult }.average() in 0.97..1.03)
        assertTrue(pool.hard.map { it.hpMult }.average() in 0.97..1.03)
        assertTrue(pool.hard.map { it.atkMult }.average() in 0.97..1.03)
    }

    @Test
    fun motherOfTheAbyssRecursEveryFiftyFloors() {
        assertEquals(25, specialBossFloor("Mère des Abysses"))
        assertEquals(50, specialBossStep("Mère des Abysses"))
        assertEquals("Mère des Abysses", bossFor(25).name)
        assertEquals("Mère des Abysses", bossFor(75).name)
        assertEquals("Dragon de givre", bossFor(50).name)
    }

    @Test
    fun eachBiomeHasItsOwnLootTable() {
        assertEquals(true, lootTemplatesFor(1).any { it.id == "crypt_blade" })
        assertEquals(true, lootTemplatesFor(11).any { it.id == "cat_axe" })
        assertEquals(true, lootTemplatesFor(21).any { it.id == "ash_blade" })
        assertEquals(true, lootTemplatesFor(31).any { it.id == "forge_hammer" })
        assertEquals(true, lootTemplatesFor(41).any { it.id == "peak_blade" })
        assertEquals(true, lootTemplatesFor(51).any { it.id == "wood_staff" })
        assertEquals(true, lootTemplatesFor(61).any { it.id == "abyss_whip" })
        assertEquals(true, lootTemplatesFor(71).any { it.id == "throne_blade" })
        assertTrue(lootTemplatesFor(1).size >= 12)
        assertTrue(LOOT_TEMPLATES.size >= 40)
    }

    @Test
    fun newSetsApplyTheirBonuses() {
        val base = statsOf(GameState())
        val osState = GameState().apply {
            equipment = equipment.map { it.copy(setName = "os") }
        }
        val os = statsOf(osState)
        assertTrue(os.atk > base.atk)
        assertTrue(os.maxHp > base.maxHp)

        val forgeState = GameState().apply {
            equipment = equipment.map { it.copy(setName = "forge") }
        }
        assertTrue(statsOf(forgeState).damageReduction > base.damageReduction)

        val oathState = GameState().apply {
            equipment = equipment.map { it.copy(setName = "serment") }
        }
        assertTrue(statsOf(oathState).bossDamage > base.bossDamage)
    }

    @Test
    fun newEffectsApplyTheirBonuses() {
        val base = statsOf(GameState())
        val vitality = GameState().apply {
            equipment = equipment + Item(
                "vitality_test", "Test vitalité", "talisman", "epic",
                "item/i-regeneration.png", 1, effect = "vitalite"
            )
        }
        assertTrue(statsOf(vitality).regen > base.regen)

        val precision = GameState().apply {
            equipment = equipment + Item(
                "precision_test", "Test précision", "talisman", "epic",
                "item/i-slaying.png", 1, effect = "precision"
            )
        }
        assertTrue(statsOf(precision).crit > base.crit)
    }

    @Test
    fun everyBiomeHasARule() {
        listOf(1, 11, 21, 31, 41, 51, 61, 71).forEach { floor ->
            val rule = com.brunothesatellite.idlesteprpg.engine.biomeRuleFor(floor)
            assertTrue("floor $floor label", rule.label.isNotBlank())
            assertTrue("floor $floor description", rule.description.isNotBlank())
            assertTrue("floor $floor hp", rule.enemyHpMult > 0.0)
            assertTrue("floor $floor atk", rule.enemyAtkMult > 0.0)
            assertTrue("floor $floor interval", rule.enemyIntervalMult > 0.0)
        }
    }

    @Test
    fun biomeRulesModifyHeroStats() {
        val forge = statsOf(GameState().apply { floor = 40 })
        val peaks = statsOf(GameState().apply { floor = 41 })
        val crypts = statsOf(GameState().apply { floor = 1 })
        val abyss = statsOf(GameState().apply { floor = 61 })
        assertTrue("peaks max hp", peaks.maxHp < forge.maxHp)
        assertTrue("abyss attack", abyss.atk > crypts.atk)
    }

    @Test
    fun bossesHaveDistinctAbilities() {
        assertEquals(
            "drain",
            com.brunothesatellite.idlesteprpg.engine.bossAbilityFor("Roi des Cryptes", 10).id
        )
        assertEquals(
            "regen",
            com.brunothesatellite.idlesteprpg.engine.bossAbilityFor("Hydre de Lerne", 20).id
        )
        assertEquals(
            "slam",
            com.brunothesatellite.idlesteprpg.engine.bossAbilityFor("Balrug", 30).id
        )
        assertEquals(
            "shield",
            com.brunothesatellite.idlesteprpg.engine.bossAbilityFor("Seigneur de la Forge", 40).id
        )
        assertEquals(
            "breath",
            com.brunothesatellite.idlesteprpg.engine.bossAbilityFor("Dragon de givre", 50).id
        )
        assertEquals(
            "roots",
            com.brunothesatellite.idlesteprpg.engine.bossAbilityFor("Tréant", 60).id
        )
        assertEquals(
            "acid",
            com.brunothesatellite.idlesteprpg.engine.bossAbilityFor("Vase mortelle", 70).id
        )
        assertEquals(
            "pressure",
            com.brunothesatellite.idlesteprpg.engine.bossAbilityFor("Asmodée", 80).id
        )
    }

    @Test
    fun codexHelpersListUniqueContent() {
        val mobs = allMobTemplates()
        val bosses = allBossTemplates()
        assertTrue(mobs.size >= 60)
        assertTrue(bosses.size >= 10)
        assertEquals(mobs.size, mobs.distinctBy { it.name }.size)
        assertEquals(bosses.size, bosses.distinctBy { it.name }.size)
        assertTrue(bosses.any { it.name == "Mère des Abysses" })
        assertTrue(bosses.any { it.name == "L'Âme Première" })
        assertTrue(bosses.any { it.name == "Antée, le Seuil" })
        assertTrue(bosses.any { it.name == "Asmodée" })
        assertTrue(bosses.any { it.name == "Géryon, le Triple" })
        assertTrue(bosses.any { it.name == "Tiamat, la Mère" })
        assertTrue(bosses.any { it.name == "Lom Lobon, le Vent" })
        assertTrue(bosses.any { it.name == "Héraut du Trône" })
        assertTrue(bosses.any { it.name == "Vice-roi déchu" })
    }

    @Test
    fun mobNamesAreUniqueAcrossPools() {
        val all = BIOME_POOLS.values.flatMap { it.easy + it.mid + it.hard }
        assertEquals(438, all.size)
        assertEquals(438, all.distinctBy { it.name }.size)
        assertEquals(201, allBossTemplates().size)
    }

    @Test
    fun setCollectionUsesEquipmentInventoryAndStash() {
        val state = GameState().apply {
            equipment = equipment + Item(
                "set_weapon", "Lame d'os", "weapon", "rare", "item/short_sword1.png", 1,
                setName = "os"
            )
            inventory = inventory + Item(
                "set_head", "Heaume d'os", "head", "rare", "item/helmet2.png", 1,
                setName = "os"
            )
            stash = listOf(
                Item("set_body", "Plate d'os", "body", "rare", "item/plate1.png", 1, setName = "os")
            )
        }
        val slots = com.brunothesatellite.idlesteprpg.engine.ownedSetSlots(state, "os")
        assertEquals(setOf("weapon", "head", "body"), slots)
    }

    @Test
    fun setCollectionSurvivesSale() {
        val state = GameState()
        val item = Item(
            "set_sale", "Lame d'os", "weapon", "rare", "item/short_sword1.png", 1,
            setName = "os"
        )
        GameEngine.addLoot(state, item)
        assertTrue("weapon" in discoveredSetSlots(state, "os"))

        state.inventory = state.inventory.filterNot { it.id == item.id }
        state.stash = state.stash.filterNot { it.id == item.id }

        assertTrue("weapon" in discoveredSetSlots(state, "os"))
    }

    @Test
    fun migrateSeedsCollectionFromOwnedPieces() {
        val state = GameState().apply {
            inventory = listOf(
                Item("set_head", "Heaume d'os", "head", "rare", "item/helmet2.png", 1, setName = "os"),
                Item("set_body", "Plate d'os", "body", "rare", "item/plate1.png", 1, setName = "os")
            )
        }

        GameEngine.migrate(state)

        assertEquals(setOf("head", "body"), discoveredSetSlots(state, "os"))
    }

    @Test
    fun collectionCompletesAtSixDistinctSlots() {
        val state = GameState()
        listOf("weapon", "head", "body", "hands", "feet", "talisman")
            .forEachIndexed { index, slot ->
                GameEngine.addLoot(
                    state,
                    Item(
                        "set_$index", "Pièce d'os", slot, "rare", "item/plate1.png", 1,
                        setName = "os"
                    )
                )
            }

        assertEquals(6, discoveredSetSlots(state, "os").size)
    }

    @Test
    fun everyGameplayAssetExists() {
        val roots = sequenceOf(
            File("src/main/assets"),
            File("app/src/main/assets"),
            File("../soundtrack_pack/src/main/assets"),
            File("soundtrack_pack/src/main/assets")
        ).filter { it.isDirectory }.toList()
        assertTrue("assets directory not found", roots.isNotEmpty())
        val paths = mutableSetOf<String>()
        BIOME_POOLS.values.forEach { pool ->
            pool.easy.forEach { paths += it.icon }
            pool.mid.forEach { paths += it.icon }
            pool.hard.forEach { paths += it.icon }
            pool.bosses.forEach { paths += it.icon }
        }
        LOOT_TEMPLATES.forEach { paths += it.icon }
        SHIELD_LOOT.forEach { paths += it.icon }
        CONSUMABLES.forEach { paths += it.icon }
        paths += listOf(
            "hero/human_m.png", "hero/pants_brown.png", "hero/buckler_round.png",
            "hero/coat_red.png", "hero/bplate_metal1.png", "hero/aragorn.png",
            "hero/helm_green.png", "hero/helm_plume.png", "hero/horned.png",
            "hero/middle_brown2.png", "hero/middle_green.png",
            "hero/broadsword.png", "hero/long_sword_slant.png",
            "hero/weapon_axe.png", "hero/weapon_mace.png", "hero/weapon_staff.png",
            "hero/weapon_dagger.png", "hero/weapon_spear.png", "hero/weapon_whip.png",
            "hero/weapon_greatsword.png",
            "hero/buckler_rb.png", "hero/buckler_green.png",
            "hero/shield_kite1.png", "hero/shield_kite4.png", "hero/shield_kite_abyss.png",
            "hero/lshield_long_red.png", "hero/lshield_quartered.png", "hero/lshield_gold.png",
            "hero/body_leather.png", "hero/body_mail.png", "hero/body_mail_gray.png",
            "hero/body_plate.png", "hero/body_coat.png", "hero/body_robe.png",
            "hero/body_mesh_black.png", "hero/body_metal_blue.png",
            "hero/head_hood.png", "hero/head_hood_green.png", "hero/head_helm_gray.png",
            "hero/head_crown.png",
            "hero/legs_plate.png", "hero/legs_mail.png", "hero/legs_cloth.png",
            "hero/boots_metal.png", "hero/boots_leather.png"
        )
        listOf("crypts", "catacombs", "ash", "forge", "peaks", "woods", "abyss", "throne")
            .forEach { key ->
                val visuals = com.brunothesatellite.idlesteprpg.ui.biomeVisuals(key)
                paths += visuals.walls
                paths += visuals.floors
                paths += visuals.statues
                paths += visuals.props
            }
        listOf("closed", "runed", "sealed").forEach { style ->
            paths += listOf(
                "env/gate_${style}_left.png",
                "env/gate_${style}_middle.png",
                "env/gate_${style}_right.png"
            )
        }
        paths += listOf("fx/cloud_fire0.png")
        listOf("crypts", "catacombs", "ash", "forge", "peaks", "woods", "abyss", "throne")
            .forEach { biome ->
                paths += "music/${biome}_1.ogg"
                paths += "music/${biome}_2.ogg"
            }
        listOf("throne_marches", "throne_echoes", "throne_seuil").forEach { key ->
            paths += "music/${key}_1.ogg"
            paths += "music/${key}_2.ogg"
        }
        val missing = paths.filter { path -> roots.none { File(it, path).isFile } }
        assertTrue("missing assets: $missing", missing.isEmpty())
    }
    @Test
    fun extensionHas48BiomesAnd40DistinctRules() {
        assertEquals(48, BIOMES.size)
        val ext = BIOMES.drop(8)
        assertEquals(40, ext.size)
        assertEquals(40, ext.map { it.key }.toSet().size)
        ext.forEach { biome ->
            assertTrue("pool ${biome.key}", BIOME_POOLS.containsKey(biome.key))
            assertTrue("set ${biome.key}", BIOME_SETS[biome.key].orEmpty().isNotEmpty())
        }
        assertEquals(40, ext.map { biomeRuleFor(it.fromFloor).id }.toSet().size)
    }


    @Test
    fun annexAndHuntDataArePresent() {
        assertEquals(8, ANNEXES.size)
        assertEquals(20, HUNT_ONLY_MOBS.size)
        assertEquals(8, ANNEXES.map { it.key }.toSet().size)
        ANNEXES.forEach { annex ->
            assertTrue(annex.milestone in listOf(100, 200, 300, 400))
            assertEquals(4, annex.pool.bosses.size)
        }
    }


    @Test
    fun annexRunsFiveFightsAndMarksCleared() {
        val state = GameState(floor = 100, mode = "walk")
        val key = ANNEXES.first().key
        assertTrue(GameEngine.startAnnex(state, key))
        assertEquals("hunt", state.mode)
        assertEquals(key, state.annexActive)
        repeat(5) {
            val fight = state.fight
            assertTrue(fight != null)
            GameEngine.victory(state, fight!!)
        }
        assertTrue(key in state.annexCleared)
        assertEquals(null, state.annexActive)
        assertEquals("walk", state.mode)
    }


    @Test
    fun dailyPreyStartsAHuntAndFillsBestiary() {
        val state = GameState(floor = 101, mode = "walk")
        assertTrue(GameEngine.canHuntDailyPrey(state))
        val prey = GameEngine.dailyPrey()
        assertTrue(GameEngine.startHuntDailyPrey(state))
        assertEquals("hunt", state.mode)
        val fight = state.fight!!
        GameEngine.victory(state, fight)
        assertTrue(isMobDiscovered(state, prey.id))
        assertEquals("walk", state.mode)
    }


    @Test
    fun noCreatureIsBothMonsterAndGuardian() {
        val mobs = allMobTemplates()
        val bosses = allBossTemplates()
        assertTrue(
            "noms partagés",
            mobs.map { it.name }.toSet().intersect(bosses.map { it.name }.toSet()).isEmpty()
        )
        assertTrue(
            "sprites partagés",
            mobs.map { it.icon }.toSet().intersect(bosses.map { it.icon }.toSet()).isEmpty()
        )
        assertTrue(
            "identifiants partagés",
            mobs.map { it.id }.toSet().intersect(bosses.map { it.id }.toSet()).isEmpty()
        )
    }


    @Test
    fun shieldsAreHandsOnlyAndUnique() {
        assertEquals(9, SHIELD_LOOT.size)
        assertEquals(9, SHIELD_LOOT.distinctBy { it.id }.size)
        assertEquals(9, SHIELD_LOOT.distinctBy { it.name }.size)
        SHIELD_LOOT.forEach {
            assertEquals("hands", it.slot)
            assertEquals(0, it.atk)
            assertTrue(isShield(it))
        }
        assertFalse(
            isShield(Item("g", "Gants de braise", "hands", "uncommon", "item/glove1.png", 1))
        )
    }

    @Test
    fun shieldLootFollowsFloorBands() {
        assertTrue(shieldLootFor(1).all { it.value <= 56 })
        assertTrue(shieldLootFor(40).any { it.id == "shield_ember" })
        assertTrue(shieldLootFor(61).any { it.id == "tower_iron" })
        assertTrue(shieldLootFor(400).none { it.id == "shield_wood" })
        assertTrue(shieldLootFor(400).any { it.id == "tower_scarlet" })
    }

    @Test
    fun eachShieldHasItsDollLayer() {
        val expected = mapOf(
            "item/buckler1.png" to "hero/buckler_round.png",
            "item/buckler2.png" to "hero/buckler_rb.png",
            "item/buckler3.png" to "hero/buckler_green.png",
            "item/shield1.png" to "hero/shield_kite1.png",
            "item/shield2.png" to "hero/shield_kite4.png",
            "item/shield3.png" to "hero/shield_kite_abyss.png",
            "item/large_shield1.png" to "hero/lshield_long_red.png",
            "item/large_shield2.png" to "hero/lshield_quartered.png",
            "item/large_shield3.png" to "hero/lshield_gold.png"
        )
        expected.forEach { (icon, layer) ->
            assertEquals(layer, heroShieldLayer(Item("s", "Bouclier", "hands", "rare", icon, 1)))
        }
        assertNull(heroShieldLayer(Item("g", "Gantelets", "hands", "rare", "item/glove2.png", 1)))
        assertNull(heroShieldLayer(null))
    }

    @Test
    fun glovesDoNotDrawAShieldOnTheDoll() {
        val gloves = Item("g", "Gants de braise", "hands", "uncommon", "item/glove1.png", 1)
        val state = GameState().copy(equipment = listOf(gloves))
        val layers = heroLookLayers(state)
        assertTrue(layers.none { it.contains("buckler") || it.contains("shield") || it.contains("lshield") })
    }

    @Test
    fun equippedShieldDrawsExactlyOneShieldLayer() {
        val shield = SHIELD_LOOT.first { it.id == "shield_wood" }
        val state = GameState().copy(equipment = listOf(shield))
        val shields = heroLookLayers(state).filter {
            it.contains("buckler") || it.contains("shield") || it.contains("lshield")
        }
        assertEquals(listOf("hero/buckler_round.png"), shields)
    }

}
