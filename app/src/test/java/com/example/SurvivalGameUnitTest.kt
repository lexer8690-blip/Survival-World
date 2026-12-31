package com.example

import com.example.core.AppLanguage
import com.example.core.Localization
import com.example.game.engine.WORLD_CHUNKS
import com.example.game.engine.WORLD_TILES
import com.example.game.engine.WorldChunkEngine
import com.example.game.model.AnimState
import com.example.game.model.CharacterLoadout
import com.example.game.model.CraftingCatalog
import com.example.game.model.EquipmentSlot
import com.example.game.model.InteriorType
import com.example.game.model.ItemCatalog
import com.example.game.model.TimePhase
import com.example.viewmodel.QualityMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SurvivalGameUnitTest {

    @Test
    fun `localization has exactly 6 languages with English default and zero Russian`() {
        val codes = AppLanguage.entries.map { it.code }
        assertEquals(listOf("en", "uk", "pl", "de", "es", "fr"), codes)
        assertFalse("Russian locale must not exist", codes.contains("ru"))
        assertEquals(AppLanguage.EN, AppLanguage.fromCode(null))
        assertEquals(AppLanguage.EN, AppLanguage.fromCode("ru"))
        assertEquals(AppLanguage.UK, AppLanguage.fromCode("uk"))
        AppLanguage.entries.forEach { lang ->
            val s = Localization.strings(lang)
            assertTrue("Title blank for ${lang.code}", s.title.isNotBlank())
            assertTrue("Play blank for ${lang.code}", s.play.isNotBlank())
            assertTrue("Wardrobe blank for ${lang.code}", s.wardrobe.isNotBlank())
        }
    }

    @Test
    fun `chunk engine loads nearby chunks and unloads distant ones`() {
        val engine = WorldChunkEngine(seed = 202607)
        engine.updateActiveChunks(playerTileX = 240, playerTileY = 240, radius = 1)
        val countAtCenter = engine.activeChunkCount
        assertTrue("Expected <= 9 chunks loaded for radius 1, got $countAtCenter", countAtCenter in 1..9)

        engine.updateActiveChunks(playerTileX = 8, playerTileY = 8, radius = 1)
        assertTrue("Expected distant chunks unloaded, got ${engine.activeChunkCount}", engine.activeChunkCount <= 4)
        assertEquals(30, WORLD_CHUNKS)
        assertEquals(480, WORLD_TILES)
    }

    @Test
    fun `every building interior type generates furnished lootable map`() {
        val engine = WorldChunkEngine(seed = 202607)
        val seenTypes = mutableSetOf<InteriorType>()
        for (portal in engine.getLandmarkBuildings()) {
            val interior = engine.buildInterior(portal, portal.doorTileX.toFloat(), portal.doorTileY.toFloat())
            assertTrue("Interior width valid", interior.width >= 10)
            assertTrue("Interior height valid", interior.height >= 8)
            assertTrue("Interior has furniture for ${portal.id}", interior.furniture.isNotEmpty())
            assertTrue("Interior has lootable container for ${portal.id}", interior.furniture.any { it.lootable })
            seenTypes.add(portal.interiorType)
        }
        assertEquals(InteriorType.entries.toSet(), seenTypes)
    }

    @Test
    fun `synchronized day night clock covers all four phases deterministically`() {
        val origin = 1_767_000_000_000L
        val phases = mutableSetOf<TimePhase>()
        for (step in 0 until 24) {
            val now = origin + (WorldChunkEngine.DAY_CYCLE_MS * step) / 24L
            val c1 = WorldChunkEngine.computeWorldClock(origin, now)
            val c2 = WorldChunkEngine.computeWorldClock(origin, now)
            assertEquals(c1, c2)
            assertTrue(c1.hour in 0..23)
            assertTrue(c1.minute in 0..59)
            assertTrue(c1.darknessAlpha in 0f..0.8f)
            phases.add(c1.phase)
        }
        assertEquals(TimePhase.entries.toSet(), phases)
    }

    @Test
    fun `item catalog and crafting recipes are internally consistent`() {
        assertTrue("Expected rich item catalog >= 45 items", ItemCatalog.all.size >= 45)
        val ids = ItemCatalog.all.map { it.id }
        assertEquals("Item IDs must be unique", ids.size, ids.toSet().size)

        CraftingCatalog.recipes.forEach { recipe ->
            assertNotNull("Missing recipe output ${recipe.outputItemId}", ItemCatalog.get(recipe.outputItemId))
            assertTrue("Output qty must be positive for ${recipe.id}", recipe.outputQty > 0)
            assertTrue("Ingredients must be non-empty for ${recipe.id}", recipe.ingredients.isNotEmpty())
            recipe.ingredients.forEach { ing ->
                assertNotNull("Missing ingredient ${ing.itemId} in ${recipe.id}", ItemCatalog.get(ing.itemId))
                assertTrue("Ingredient qty must be positive in ${recipe.id}", ing.qty > 0)
            }
        }
    }

    @Test
    fun `wardrobe loadout set and serialize round trip cleanly`() {
        val loadout = CharacterLoadout()
            .set(EquipmentSlot.HAT, "hat_beanie")
            .set(EquipmentSlot.JACKET, "jacket_ranger")
            .set(EquipmentSlot.BACKPACK, "pack_expedition")
            .set(EquipmentSlot.WEAPON, "wpn_pistol")
        val map = loadout.toMap()
        val restored = CharacterLoadout.fromMap(map)
        assertEquals("hat_beanie", restored.hat)
        assertEquals("jacket_ranger", restored.jacket)
        assertEquals("pack_expedition", restored.backpack)
        assertEquals("wpn_pistol", restored.weapon)
        assertTrue(restored.allEquippedItemIds().contains("jacket_ranger"))
        assertEquals(QualityMode.ULTRA, QualityMode.fromKey("ultra"))
        assertTrue(AnimState.entries.contains(AnimState.SHOOT))
        assertTrue(AnimState.entries.contains(AnimState.RELOAD))
        assertTrue("Expanded clothing catalog expected >= 40 wearables", ItemCatalog.wearableItems.size >= 40)
    }
}
