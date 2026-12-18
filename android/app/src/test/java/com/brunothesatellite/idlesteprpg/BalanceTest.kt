package com.brunothesatellite.idlesteprpg

import com.brunothesatellite.idlesteprpg.engine.BIOME_POOLS
import com.brunothesatellite.idlesteprpg.engine.Balance
import com.brunothesatellite.idlesteprpg.engine.GameEngine
import com.brunothesatellite.idlesteprpg.engine.GameState
import com.brunothesatellite.idlesteprpg.engine.Item
import com.brunothesatellite.idlesteprpg.engine.MAX_RATIONS
import com.brunothesatellite.idlesteprpg.engine.MAX_SHARDS
import com.brunothesatellite.idlesteprpg.engine.bossXpReward
import com.brunothesatellite.idlesteprpg.engine.bossAbilityFor
import com.brunothesatellite.idlesteprpg.engine.biomeBossFor
import com.brunothesatellite.idlesteprpg.engine.biomeKeyFor
import com.brunothesatellite.idlesteprpg.engine.biomeRuleFor
import com.brunothesatellite.idlesteprpg.engine.isMobDiscovered
import com.brunothesatellite.idlesteprpg.engine.mobKills
import com.brunothesatellite.idlesteprpg.engine.pickMob
import com.brunothesatellite.idlesteprpg.engine.endgameEnemyMult
import com.brunothesatellite.idlesteprpg.engine.isMaxLevel
import com.brunothesatellite.idlesteprpg.engine.lootFloorScale
import com.brunothesatellite.idlesteprpg.engine.maxUpgradeLevel
import com.brunothesatellite.idlesteprpg.engine.mobXpReward
import com.brunothesatellite.idlesteprpg.engine.rarityMultiplier
import com.brunothesatellite.idlesteprpg.engine.itemScore
import com.brunothesatellite.idlesteprpg.engine.statsOf
import com.brunothesatellite.idlesteprpg.engine.upgradeCost
import com.brunothesatellite.idlesteprpg.engine.arcAtkMultiplier
import com.brunothesatellite.idlesteprpg.engine.arcHpMultiplier
import com.brunothesatellite.idlesteprpg.engine.arcVitMultiplier
import com.brunothesatellite.idlesteprpg.engine.campLevelCap
import com.brunothesatellite.idlesteprpg.engine.campUpgradeMaxLevel
import com.brunothesatellite.idlesteprpg.engine.maxUsefulSwift
import com.brunothesatellite.idlesteprpg.engine.lootScaleCap
import com.brunothesatellite.idlesteprpg.engine.itemMaxLevels
import com.brunothesatellite.idlesteprpg.engine.xpCatchUpMultiplier
import com.brunothesatellite.idlesteprpg.engine.xpFloorMultiplier
import com.brunothesatellite.idlesteprpg.engine.xpNext
import com.brunothesatellite.idlesteprpg.engine.CONSUMABLES
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.roundToInt
import kotlin.random.Random

class BalanceTest {

    @Test
    fun xpCurveMatchesTarget() {
        assertEquals(120, xpNext(1))
        assertEquals(2_062, xpNext(34))
        assertEquals(608_702, xpNext(100))
    }

    @Test
    fun xpRewardsScaleWithFloorAndCatchUp() {
        assertEquals(1.0, xpFloorMultiplier(1), 0.0001)
        assertEquals(5.2, xpFloorMultiplier(36), 0.0001)
        assertEquals(1.0, xpCatchUpMultiplier(34, 36), 0.0001)
        assertEquals(1.25, xpCatchUpMultiplier(20, 36), 0.0001)
        assertEquals(998, mobXpReward(enemyLevel = 36, floor = 36, playerLevel = 34, elite = false))
        assertEquals(1_248, mobXpReward(enemyLevel = 36, floor = 36, playerLevel = 20, elite = false))
        assertEquals(10_504, bossXpReward(enemyLevel = 38, floor = 36, playerLevel = 34))
    }

    @Test
    fun campCostsMatchDocumentedValues() {
        assertEquals(45, upgradeCost("blade", 0))
        assertEquals(40, upgradeCost("breath", 0))
        assertEquals(70, upgradeCost("swift", 0))
        assertEquals(65, upgradeCost("blade", 2))
    }

    @Test
    fun currentCapsAreExposedThroughModelConstants() {
        assertEquals(24, MAX_SHARDS)
        assertEquals(30, MAX_RATIONS)
    }

    @Test
    fun heroBaseStatsMatchReference() {
        val state = GameState().copy(equipment = emptyList(), level = 1, floor = 1)
        val stats = statsOf(state)
        assertEquals(18, stats.atk)
        assertEquals(150, stats.maxHp)
        assertEquals(1.0, stats.vit, 0.0001)
    }

    @Test
    fun lootScalingAndRarityFollowTarget() {
        assertEquals(1.0, lootFloorScale(1), 0.0001)
        assertEquals(2.925, lootFloorScale(36), 0.0001)
        assertEquals(6.445, lootFloorScale(100), 0.0001)
        assertEquals(2.4, rarityMultiplier("legendary"), 0.0001)
        assertEquals(1.15, rarityMultiplier("uncommon"), 0.0001)
    }

    @Test
    fun upgradeIsAdditiveAndCapped() {
        val item = Item(
            id = "test",
            name = "Test",
            slot = "weapon",
            rarity = "rare",
            icon = "item/long_sword3.png",
            level = 10,
            atk = 100,
            hp = 50,
            baseAtk = 100,
            baseHp = 50,
            maxLevel = 30
        )
        val next = GameEngine.upgradedItem(item)
        assertEquals(11, next.level)
        assertEquals(104, next.atk)
        assertEquals(52, next.hp)
        assertEquals(30, maxUpgradeLevel(item))
        assertFalse(isMaxLevel(next))
        assertTrue(isMaxLevel(item.copy(level = 30)))
        assertEquals(30, maxUpgradeLevel(item.copy(maxLevel = 0)))
    }

    @Test
    fun effectAndSpeedCapsAreApplied() {
        fun gear(effect: String, vit: Int = 0, crit: Int = 0): GameState = GameState().copy(
            level = 1,
            floor = 1,
            equipment = List(6) { index ->
                Item(
                    id = "cap-$effect-$index",
                    name = "Cap",
                    slot = "weapon",
                    rarity = "rare",
                    icon = "item/long_sword3.png",
                    level = 1,
                    vitPct = vit,
                    critPct = crit,
                    effect = effect
                )
            }
        )

        assertEquals(0.40, statsOf(gear("rempart")).damageReduction, 0.0001)
        assertEquals(0.25, statsOf(gear("vampirisme")).lifesteal, 0.0001)
        assertEquals(1.0, statsOf(gear("frenesie")).critDamage, 0.0001)
        assertEquals(0.5, statsOf(gear("chasse")).bossDamage, 0.0001)
        assertEquals(75, statsOf(gear("", vit = 100, crit = 20)).crit)
        assertEquals(4.0, statsOf(gear("", vit = 100)).vit, 0.0001)
    }

    @Test
    fun campCostScalesWithFloorAndCaps() {
        assertEquals(110, upgradeCost("blade", 0, 36))
        assertEquals(30, Balance.Target.MAX_CAMP_LEVEL)
    }

    @Test
    fun campBonusesArePercentOfBase() {
        val state = GameState().copy(
            equipment = emptyList(),
            level = 1,
            floor = 1,
            upgrades = com.brunothesatellite.idlesteprpg.engine.Upgrades(blade = 10, breath = 10, swift = 10)
        )
        val stats = statsOf(state)
        assertEquals(21, stats.atk)
        assertEquals(173, stats.maxHp)
        assertEquals(1.1, stats.vit, 0.0001)
    }

    @Test
    fun setBonusesArePercentOfCurrentStats() {
        val base = GameState()
        val setState = base.copy(equipment = base.equipment.map { it.copy(setName = "veilleur") })
        val before = statsOf(base)
        val after = statsOf(setState)
        assertEquals((before.atk * 1.12).roundToInt(), after.atk)
        assertEquals((before.maxHp * 1.12).roundToInt(), after.maxHp)
    }

    @Test
    fun biomeBossRotatesWithinEachBiome() {
        assertEquals("Hydre de Lerne", biomeBossFor(11).name)
        assertEquals("Grande naga", biomeBossFor(12).name)
        assertEquals("Manticore", biomeBossFor(13).name)
        assertEquals("Hydre mineure", biomeBossFor(14).name)
        assertEquals("Hydre de Lerne", biomeBossFor(15).name)
        assertEquals("Roi des Cryptes", biomeBossFor(1).name)
        assertEquals("Dragon d'os", biomeBossFor(2).name)
    }

    @Test
    fun freeRestAllowsThreeUsesPerDay() {
        val state = GameState().copy(level = 1, floor = 1, day = "2026-11-24", hp = 1.0)
        assertTrue(GameEngine.freeRest(state))
        assertTrue(GameEngine.freeRest(state))
        assertTrue(GameEngine.freeRest(state))
        assertFalse(GameEngine.freeRest(state))
    }

    @Test
    fun attritionReliefSoftensEarlyFloors() {
        assertEquals(1.0, GameEngine.attritionRelief(10).first, 0.0001)
        assertEquals(1.0, GameEngine.attritionRelief(10).second, 0.0001)
        assertEquals(0.60, GameEngine.attritionRelief(25).first, 0.0001)
        assertEquals(0.55, GameEngine.attritionRelief(25).second, 0.0001)
        assertEquals(0.60, GameEngine.attritionRelief(30).first, 0.0001)
        assertEquals(0.55, GameEngine.attritionRelief(30).second, 0.0001)
        assertEquals(0.60, GameEngine.attritionRelief(50).first, 0.0001)
        assertEquals(0.55, GameEngine.attritionRelief(50).second, 0.0001)
        assertEquals(1.0, GameEngine.attritionRelief(70).first, 0.0001)
        assertEquals(1.0, GameEngine.attritionRelief(70).second, 0.0001)
    }

    @Test
    fun levelGapCapRampsFromEarlyToLateGame() {
        val early = GameState().copy(level = 59, floor = 30)
        assertTrue(GameEngine.levelGapMultiplier(early) <= 1.17)
        val late = GameState().copy(level = 129, floor = 100)
        assertEquals(1.25, GameEngine.levelGapMultiplier(late), 0.0001)
    }

    @Test
    fun heavyGuardianAbilitiesAvoidBurstModifiers() {
        val heavy = com.brunothesatellite.idlesteprpg.engine.GameEngine.bossModifierPool("slam")
        assertFalse(heavy.contains("rapide"))
        assertFalse(heavy.contains("berserk"))
        val light = com.brunothesatellite.idlesteprpg.engine.GameEngine.bossModifierPool("shield")
        assertTrue(light.contains("rapide"))
        assertTrue(light.contains("berserk"))
    }

    @Test
    fun endgameRampRisesFromEightyOneToFiveHundred() {
        assertEquals(1.15, endgameEnemyMult(81), 0.0001)
        assertEquals(1.15, endgameEnemyMult(50), 0.0001)
        assertEquals(1.35, endgameEnemyMult(500), 0.0001)
        assertEquals(1.35, endgameEnemyMult(600), 0.0001)
        assertTrue(endgameEnemyMult(500) > endgameEnemyMult(81))
        assertTrue(endgameEnemyMult(101) < endgameEnemyMult(500))
    }

    @Test
    fun throneActsUseMirrorRules() {
        val throne = biomeRuleFor(80)
        val echoes = biomeRuleFor(81)
        val seuil = biomeRuleFor(91)
        assertEquals("trone_echoes", echoes.id)
        assertEquals("seuil", seuil.id)
        assertTrue(echoes.enemyHpMult > throne.enemyHpMult)
        assertTrue(echoes.enemyAtkMult > throne.enemyAtkMult)
        assertEquals(0.06, echoes.atkPct, 0.0001)
        assertEquals(0.06, seuil.hpPct, 0.0001)
        assertTrue(seuil.enemyAtkMult > echoes.enemyAtkMult)
        assertTrue(echoes.bossHpMult > 1.0)
        assertTrue(echoes.bossAtkMult > 1.0)
        assertEquals(1.0, throne.bossHpMult, 0.0001)
    }

    @Test
    fun finalGuardianUsesThroneRupture() {
        assertEquals("pressure", bossAbilityFor("L'Âme Première", 499).id)
        assertEquals("rupture", bossAbilityFor("L'Âme Première", 500).id)
        assertEquals("edit", bossAbilityFor("Héraut du Trône", 80).id)
        assertEquals("serment", bossAbilityFor("Vice-roi déchu", 90).id)
        assertEquals("verdict", bossAbilityFor("Asmodée", 100).id)
        assertEquals("jugement", bossAbilityFor("Antée, le Seuil", 85).id)
    }

    @Test
    fun everyEndgameFloorHasFiniteRule() {
        for (floor in 1..200) {
            val rule = biomeRuleFor(floor)
            assertTrue(rule.enemyHpMult.isFinite())
            assertTrue(rule.enemyAtkMult.isFinite())
            assertTrue(rule.bossHpMult.isFinite())
            assertTrue(rule.bossAtkMult.isFinite())
            assertTrue(rule.enemyHpMult >= 0.9)
            assertTrue(rule.enemyAtkMult >= 0.9)
        }
    }

    @Test
    fun targetDecisionsAreLocked() {
        assertEquals(1.09, Balance.Target.XP_GROWTH, 0.0001)
        assertEquals(0.12, Balance.Target.XP_FLOOR_MULT, 0.0001)
        assertEquals(4, Balance.Target.XP_CATCHUP_LEVEL_GAP)
        assertEquals(1.25, Balance.Target.XP_CATCHUP_MULT, 0.0001)
        assertEquals(0.04, Balance.Target.ITEM_GROWTH, 0.0001)
        assertEquals(20, Balance.Target.ITEM_MAX_LEVELS)
        assertEquals(30, Balance.Target.RATIONS_CAP)
        assertEquals(3.5, Balance.Target.BOSS_POWER_ATK_HIGH_KNEE, 0.0001)
        assertEquals(4.0, Balance.Target.BOSS_POWER_ATK_HIGH_REF, 0.0001)
        assertEquals(2.0, Balance.Target.BOSS_POWER_ATK_HIGH_MAX, 0.0001)
        assertEquals(0.40, Balance.Target.AUTO_RATION_THRESHOLD, 0.0001)
        assertEquals(0.30, Balance.Target.AUTO_RATION_THRESHOLD_FULL, 0.0001)
        assertEquals(23, Balance.Target.ITEM_CRIT_PCT_CAP)
        assertEquals(100, Balance.Target.ITEM_VIT_PCT_CAP)
        assertEquals(120, Balance.Target.LEGACY_ITEM_VIT_PCT_CAP)
        assertEquals(0.25, Balance.Target.MOB_RATION_CHANCE, 0.0001)
        assertEquals(0.25, Balance.Target.FREE_REST_HEAL, 0.0001)
        assertEquals(3, Balance.Target.FREE_REST_PER_DAY)
        assertEquals(0.55, Balance.Target.ATTRITION_RELIEF_ATK_MULT, 0.0001)
        assertEquals(0.60, Balance.Target.ATTRITION_RELIEF_HP_MULT, 0.0001)
        assertEquals(0.07, Balance.Target.PITY_HP_STEP, 0.0001)
        assertEquals(0.25, Balance.Target.PITY_CAP, 0.0001)
        assertEquals(6, Balance.Target.EARLY_CURVE_PEAK_START)
        assertEquals(8, Balance.Target.EARLY_CURVE_PEAK_END)
        assertEquals(20, Balance.Target.EARLY_CURVE_END)
        assertEquals(1.45, Balance.ELITE_HP_MULT, 0.0001)
        assertEquals(1.05, Balance.ELITE_ATK_MULT, 0.0001)
        assertEquals(1, Balance.ELITE_LEVEL_BONUS)
        assertEquals(0.90, Balance.Target.FUSION_RATIO, 0.0001)
        assertEquals(16.0, Balance.Target.ITEM_POWER_CAP, 0.0001)
    }

    @Test
    fun guardianCalibrationIsLocked() {
        assertEquals(19.5, Balance.Target.BOSS_TARGET_TTK, 0.0001)
        assertEquals(12.0, Balance.Target.BOSS_TTK_FLOOR, 0.0001)
        assertEquals(1.35, Balance.Target.FINAL_BOSS_HP_MULT, 0.0001)
        assertEquals(0.70, Balance.Target.FINAL_BOSS_ATK_MULT, 0.0001)
        assertEquals(2.50, Balance.Target.FINAL_BOSS_POWER_ATK_MAX, 0.0001)
        assertEquals(14.5, Balance.Target.BOSS_DIV_SHIELD, 0.0001)
        assertEquals(19.0, Balance.Target.BOSS_DIV_BREATH, 0.0001)
        assertEquals(16.0, Balance.Target.BOSS_DIV_PRESSURE, 0.0001)
        assertEquals(20.5, Balance.Target.BOSS_DIV_RUPTURE, 0.0001)
        assertEquals(2.0, Balance.Target.BOSS_POWER_HP_KNEE, 0.0001)
        assertEquals(0.90, Balance.Target.BOSS_POWER_HP_LOW_EXPONENT, 0.0001)
        assertEquals(0.60, Balance.Target.BOSS_POWER_HP_EXPONENT, 0.0001)
        assertEquals(1.40, Balance.Target.BOSS_POWER_ATK_MAX, 0.0001)
        assertEquals(1.40, Balance.Target.BOSS_PRESSURE_ATK_MULT, 0.0001)
        assertEquals(1.18, Balance.Target.BOSS_PRESSURE_STAGE2_ATK_MULT, 0.0001)
        assertEquals(0.13, Balance.Target.BOSS_PRESSURE_BURST_1, 0.0001)
        assertEquals(0.18, Balance.Target.BOSS_PRESSURE_BURST_2, 0.0001)
        assertEquals(0.40, Balance.Target.POTION_HEAL_CUT_CAP, 0.0001)
        assertEquals(1.25, Balance.BOSS_MOD_BLINDED_HP, 0.0001)
        assertEquals(0.005, Balance.BOSS_REGEN_RATE, 0.0001)
    }

    @Test
    fun guardianHpFollowsPlayerPowerBeyondTheLegacyCap() {
        val base = GameState().copy(level = 116, floor = 154, ferveur = 100)
        val strong = base.copy(
            equipment = listOf(
                Item(
                    id = "power-test",
                    name = "Test",
                    slot = "weapon",
                    rarity = "legendary",
                    icon = "item/long_sword3.png",
                    level = 160,
                    atk = 40_000
                )
            )
        )
        GameEngine.prepareGate(base)
        GameEngine.prepareGate(strong)
        val baseBoss = base.pendingBoss!!
        val strongBoss = strong.pendingBoss!!
        // L'ancien plafond 1,60 aurait limité l'écart de PV à 1,6×.
        assertTrue(
            "base=${baseBoss.enemyMaxHp} strong=${strongBoss.enemyMaxHp}",
            strongBoss.enemyMaxHp > baseBoss.enemyMaxHp * 2.0
        )
        // L'ATQ reste bornée à 1,80 : on ne rend pas le gardien létal.
        assertTrue(strongBoss.enemyAtk <= baseBoss.enemyAtk * 1.81)
    }

    @Test
    fun attackPotionsCarryARealRisk() {
        val force = CONSUMABLES.first { it.id == "potion_force" }
        assertEquals("berserk", force.effect)
        assertEquals(0.20, force.secondary, 0.0001)
        val rage = CONSUMABLES.first { it.id == "fiole_rage" }
        assertEquals("berserk", rage.effect)
        assertEquals(0.30, rage.secondary, 0.0001)
        val mushroom = CONSUMABLES.first { it.id == "champignon_berserk" }
        assertEquals("berserk", mushroom.effect)
        assertEquals(0.30, mushroom.secondary, 0.0001)
    }

    @Test
    fun lateGameConsumablesTargetUncappedStats() {
        val bomb = CONSUMABLES.first { it.id == "bombe_feu" }
        assertEquals("damage", bomb.effect)
        assertEquals(0.12, bomb.secondary, 0.0001)
        assertEquals(150, bomb.value)
        val scroll = CONSUMABLES.first { it.id == "parchemin_critique" }
        assertEquals("buff_crit_damage", scroll.effect)
        assertEquals(0.30, scroll.magnitude, 0.0001)
        val hate = CONSUMABLES.first { it.id == "potion_hate" }
        assertEquals("buff_vit_or_atk", hate.effect)
        assertEquals(0.60, hate.magnitude, 0.0001)
        assertEquals(0.15, hate.secondary, 0.0001)
        val lightning = CONSUMABLES.first { it.id == "poudre_eclair" }
        assertEquals("buff_vit_or_atk", lightning.effect)
        assertEquals(0.60, lightning.magnitude, 0.0001)
        assertEquals(0.12, lightning.secondary, 0.0001)
        val regen = CONSUMABLES.first { it.id == "potion_regen" }
        assertEquals("buff_regen_pct", regen.effect)
        assertEquals(0.015, regen.magnitude, 0.0001)
    }

    @Test
    fun guardianPowerCurveRewardsAtkAboveKneeAndKeepsTtkFloor() {
        val floor = 184
        val knee = Balance.Target.BOSS_POWER_HP_KNEE
        assertEquals(
            Math.pow(knee, Balance.Target.BOSS_POWER_HP_LOW_EXPONENT),
            GameEngine.bossHpPowerFor(floor, knee, 0.5),
            0.0001
        )
        val baseRatio = 2.8
        val basePower = GameEngine.bossHpPowerFor(floor, baseRatio, 0.5)
        val boostedPower = GameEngine.bossHpPowerFor(floor, baseRatio * 1.2, 0.5)
        val hpGrowth = boostedPower / basePower
        assertTrue("hpGrowth=$hpGrowth", hpGrowth in 1.10..1.13)
        val ttkGain = 1.2 / hpGrowth
        assertTrue("ttkGain=$ttkGain", ttkGain in 1.06..1.08)
        val floorPower = GameEngine.bossHpPowerFor(floor, 5.0, 0.5)
        assertEquals(
            5.0 * Balance.Target.BOSS_TTK_FLOOR / Balance.Target.BOSS_TARGET_TTK * 1.2,
            floorPower,
            0.0001
        )
    }

    @Test
    fun guardianPreviewAndItemImpactExposeAdaptationAndCaps() {
        val state = GameState().copy(
            floor = 184,
            level = 124,
            equipment = listOf(
                Item(
                    id = "crit-head", name = "Crit", slot = "head", rarity = "rare",
                    icon = "item/helmet3.png", level = 180, atk = 5000, hp = 10000,
                    critPct = 500, baseAtk = 5000, baseHp = 10000, baseCritPct = 500
                )
            )
        )
        val preview = GameEngine.previewGuardian(state)
        assertTrue(preview.maxHp > 0.0)
        assertEquals(preview.maxHp, preview.baseHp * preview.hpPower, 1.0)
        assertTrue(preview.estimatedTtk > 0.0)

        val candidate = Item(
            id = "precision-hands", name = "Precision", slot = "hands", rarity = "legendary",
            icon = "item/large_shield3.png", level = 198, atk = 45, hp = 4443,
            effect = "precision", baseAtk = 26, baseHp = 2524
        )
        val impact = GameEngine.previewItemImpact(state, candidate)
        assertTrue(impact.capWarnings.contains("crit"))
        assertTrue(impact.guardianTtkBefore > 0.0)
        assertTrue(impact.guardianTtkAfter > 0.0)
        assertEquals(impact.ehpBefore, impact.before.maxHp / (1.0 - impact.before.damageReduction), 0.1)
    }

    @Test
    fun itemScoreCapsCritAndRewardsSurvival() {
        val crit = Item(
            id = "crit", name = "Crit", slot = "head", rarity = "rare",
            icon = "item/helmet3.png", level = 1, atk = 10, critPct = 500
        )
        val survival = Item(
            id = "surv", name = "Surv", slot = "body", rarity = "rare",
            icon = "item/plate1.png", level = 1, atk = 10, hp = 500, effect = "rempart"
        )
        assertTrue(itemScore(survival) > itemScore(crit))
    }

    @Test
    fun hardMobsSpawnAtEightyMetersInEveryBiome() {
        listOf(1, 11, 21, 31, 41, 51, 61, 71).forEach { floor ->
            val state = GameState().apply {
                this.floor = floor
                distance = 80.0
                nextFight = 80
                mode = "walk"
            }
            GameEngine.startFight(state)
            val fight = state.fight!!
            assertEquals("floor $floor", "hard", fight.tier)
            val pool = BIOME_POOLS.getValue(biomeKeyFor(floor))
            assertTrue("floor $floor", pool.hard.any { it.id == fight.enemyId })
        }
    }

    @Test
    fun mobDrawAllowsRepeatsAndHasNoPriority() {
        val pool = BIOME_POOLS.getValue("crypts").hard
        val rnd = Random(7)
        val ids = (0 until 200).map { pickMob(pool, rnd).id }
        assertEquals(pool.map { it.id }.toSet(), ids.toSet())
        assertTrue(ids.size > ids.toSet().size)
    }

    @Test
    fun bossKillDoesNotUnlockGuardianVariantMob() {
        val state = GameState().copy(bossKills = mapOf("bone_dragon" to 2))
        assertTrue(isMobDiscovered(state, "bone_dragon"))
        assertEquals(2, mobKills(state, "bone_dragon"))
        assertFalse(isMobDiscovered(state, "bone_dragon_ancient"))
        assertEquals(0, mobKills(state, "bone_dragon_ancient"))
        assertFalse(isMobDiscovered(state, "vampire"))
    }

    @Test
    fun extensionArcMultipliersStartAtFloor101() {
        assertEquals(1.0, arcAtkMultiplier(100), 1e-9)
        assertEquals(1.0, arcHpMultiplier(100), 1e-9)
        assertEquals(1.0, arcVitMultiplier(100), 1e-9)
        assertEquals(1.35, arcAtkMultiplier(101), 1e-9)
        assertEquals(1.35, arcHpMultiplier(200), 1e-9)
        assertEquals(1.05, arcVitMultiplier(200), 1e-9)
        assertEquals(2.40, arcAtkMultiplier(500), 1e-9)
        assertEquals(1.20, arcVitMultiplier(500), 1e-9)
    }

    @Test
    fun campCapsOnlyApplyAfterFloor100() {
        assertEquals(30, campLevelCap(100))
        assertEquals(60, campLevelCap(101))
        assertEquals(60, campLevelCap(500))
        assertEquals(16.0, lootScaleCap(), 1e-9)
        assertEquals(16.0, lootFloorScale(300), 1e-9)
        assertEquals(24, itemMaxLevels(100))
        assertEquals(24, itemMaxLevels(101))
        assertEquals(40, itemMaxLevels(500))
    }

    @Test
    fun swiftUpgradeStopsAtVitCap() {
        assertEquals(60, maxUsefulSwift(GameState(level = 104, floor = 125, equipment = emptyList())))
        assertEquals(0, maxUsefulSwift(GameState(level = 500, floor = 500)))
        assertEquals(60, campUpgradeMaxLevel(GameState(level = 104, floor = 125, equipment = emptyList()), "blade"))
    }

    @Test
    fun extensionXpKeepsLevel100ThenSoftens() {
        val x100 = xpNext(100)
        val x101 = xpNext(101)
        assertTrue(x101 > x100)
        assertEquals(1.045, x101.toDouble() / x100.toDouble(), 0.01)
        assertTrue(xpNext(200).toDouble() / xpNext(199).toDouble() < 1.09)
    }
}
