package com.brunothesatellite.idlesteprpg

import com.brunothesatellite.idlesteprpg.engine.GameState
import com.brunothesatellite.idlesteprpg.engine.GameEngine
import com.brunothesatellite.idlesteprpg.engine.Item
import com.brunothesatellite.idlesteprpg.ui.heroItemSprite
import com.brunothesatellite.idlesteprpg.ui.heroLookLayersNew
import com.brunothesatellite.idlesteprpg.widget.WidgetHero
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HeroLookTest {

    private val body = Item(
        "body", "Cotte de mailles", "body", "rare",
        "item/scale_mail1.png", 1, hp = 30, vitPct = 2
    )
    private val feet = Item(
        "feet", "Bottes de mousse", "feet", "uncommon",
        "item/boots4_green.png", 1, vitPct = 5
    )
    private val head = Item(
        "head", "Heaume de fer", "head", "uncommon",
        "item/helmet3.png", 1, hp = 18
    )
    private val gloves = Item(
        "hands", "Gants de braise", "hands", "uncommon",
        "item/glove1.png", 1, atk = 6
    )
    private val shield = Item(
        "shield", "Rondache de bois", "hands", "common",
        "item/buckler1.png", 1, hp = 12
    )
    private val weapon = Item(
        "weapon", "Hache de guerre", "weapon", "uncommon",
        "item/hand_axe2.png", 1, atk = 12
    )
    private val twoHanded = Item(
        "weapon2", "Épée ancienne", "weapon", "epic",
        "item/greatsword1.png", 1, atk = 24
    )
    private val talisman = Item(
        "talisman", "Anneau d'âme", "talisman", "epic",
        "item/ring-regen.png", 1, regen = 0.4
    )

    @Test
    fun newLayersFollowSlotOrderAndPutTalismanLast() {
        val state = GameState(
            equipment = listOf(weapon, head, body, feet, gloves, talisman)
        )
        val layers = heroLookLayersNew(state)
        assertEquals(
            listOf(
                "hero/human_m.png",
                heroItemSprite(body),
                heroItemSprite(feet),
                heroItemSprite(head),
                heroItemSprite(gloves),
                heroItemSprite(weapon),
                heroItemSprite(talisman)
            ),
            layers
        )
    }

    @Test
    fun emptyBodyUsesPantsFallback() {
        val layers = heroLookLayersNew(GameState(equipment = emptyList()))
        assertTrue(layers.contains("hero/pants_brown.png"))
        assertFalse(layers.any { it.contains("_body_") })
    }

    @Test
    fun glovesAreHiddenWithTwoHandedWeapon() {
        val state = GameState(equipment = listOf(twoHanded, gloves))
        val layers = heroLookLayersNew(state)
        assertTrue(layers.contains(heroItemSprite(twoHanded)))
        assertFalse(layers.contains(heroItemSprite(gloves)))
    }

    @Test
    fun shieldIsKeptWithTwoHandedWeapon() {
        // Comportement connu et volontairement laissé au backlog : le bouclier
        // reste affiché même avec une arme classée à deux mains.
        val state = GameState(equipment = listOf(twoHanded, shield))
        assertTrue(heroLookLayersNew(state).contains(heroItemSprite(shield)))
    }

    @Test
    fun itemSpriteIgnoresEffectSuffixAndUsesBaseName() {
        val plain = weapon.copy(name = "Lame runique")
        val withEffect = weapon.copy(name = "Lame runique · VAMPIRISME")
        assertEquals(heroItemSprite(plain), heroItemSprite(withEffect))
    }

    @Test
    fun itemSpriteStripsEffectAndFusionSuffixes() {
        val plain = Item(
            "loot_sword", "Lame runique", "weapon", "rare",
            "item/long_sword3.png", 1
        )
        val decorated = plain.copy(name = "Lame runique fusionné · VAMPIRISME")
        assertEquals(
            "hero/items/lame_runique_long_sword3_weapon_rare.png",
            heroItemSprite(plain)
        )
        assertEquals(heroItemSprite(plain), heroItemSprite(decorated))
    }

    @Test
    fun itemSpriteSlugifiesAccentsAndApostrophes() {
        assertEquals(
            "hero/items/epee_ancienne_greatsword1_weapon_epic.png",
            heroItemSprite(twoHanded)
        )
        assertEquals(
            "hero/items/anneau_d_ame_ring-regen_talisman_epic.png",
            heroItemSprite(talisman)
        )
    }

    @Test
    fun visualSignatureIgnoresStatsButFingerprintDoesNot() {
        val first = Item(
            "same", "Lame runique", "weapon", "rare",
            "item/long_sword3.png", 1, atk = 12
        )
        val second = first.copy(atk = 30)
        val a = GameState(equipment = listOf(first))
        val b = GameState(equipment = listOf(second))
        assertEquals(WidgetHero.signature(a), WidgetHero.signature(b))
        assertNotEquals(
            WidgetHero.equipmentFingerprint(a),
            WidgetHero.equipmentFingerprint(b)
        )
    }

    @Test
    fun equipmentFingerprintChangesWhenItemIsForged() {
        val before = GameState(equipment = listOf(weapon))
        val after = GameState(equipment = listOf(weapon.copy(level = 4, atk = 18)))
        assertNotEquals(
            WidgetHero.equipmentFingerprint(before),
            WidgetHero.equipmentFingerprint(after)
        )
    }

    @Test
    fun migrateKeepsOnlyOneItemPerSlot() {
        val first = Item("first", "Rondache de bois", "hands", "common", "item/buckler1.png", 1)
        val second = Item("second", "Rondache ferrée", "hands", "uncommon", "item/buckler2.png", 1)
        val state = GameState(equipment = listOf(first, second))
        GameEngine.migrate(state)
        assertEquals(listOf("first"), state.equipment.map { it.id })
        assertTrue(state.inventory.any { it.id == "second" } || state.stash.any { it.id == "second" })
    }
}
