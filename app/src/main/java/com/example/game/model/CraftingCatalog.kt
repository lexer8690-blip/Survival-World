package com.example.game.model

object CraftingCatalog {
    val recipes: List<CraftingRecipe> = listOf(
        // Tools & Weapons
        CraftingRecipe("rec_stone_axe", "tool_stone_axe", 1, listOf(InventoryStack("wood", 3), InventoryStack("stone", 3)), "Tools"),
        CraftingRecipe("rec_stone_pick", "tool_stone_pick", 1, listOf(InventoryStack("wood", 3), InventoryStack("stone", 4)), "Tools"),
        CraftingRecipe("rec_metal_axe", "tool_metal_axe", 1, listOf(InventoryStack("wood", 3), InventoryStack("metal", 4)), "Tools"),
        CraftingRecipe("rec_metal_pick", "tool_metal_pick", 1, listOf(InventoryStack("wood", 3), InventoryStack("metal", 5)), "Tools"),
        CraftingRecipe("rec_bat", "wpn_bat", 1, listOf(InventoryStack("metal", 3), InventoryStack("cloth", 2)), "Gear"),
        CraftingRecipe("rec_pistol", "wpn_pistol", 1, listOf(InventoryStack("metal", 6), InventoryStack("scrap", 3)), "Gear"),
        CraftingRecipe("rec_shotgun", "wpn_shotgun", 1, listOf(InventoryStack("wood", 4), InventoryStack("metal", 8), InventoryStack("scrap", 4)), "Gear"),
        CraftingRecipe("rec_ammo", "ammo_box", 12, listOf(InventoryStack("metal", 2), InventoryStack("scrap", 1)), "Gear"),

        // Survival & Armor
        CraftingRecipe("rec_bandage", "bandage", 2, listOf(InventoryStack("cloth", 2)), "Survival"),
        CraftingRecipe("rec_medkit", "medkit", 1, listOf(InventoryStack("cloth", 4), InventoryStack("scrap", 1)), "Survival"),
        CraftingRecipe("rec_armor_padded", "armor_padded", 1, listOf(InventoryStack("cloth", 5), InventoryStack("wood", 2)), "Armor"),
        CraftingRecipe("rec_armor_scrap", "armor_scrap", 1, listOf(InventoryStack("metal", 6), InventoryStack("cloth", 3)), "Armor"),
        CraftingRecipe("rec_mask_gas", "mask_gas", 1, listOf(InventoryStack("metal", 3), InventoryStack("cloth", 3), InventoryStack("scrap", 2)), "Armor"),
        CraftingRecipe("rec_pack_exp", "pack_expedition", 1, listOf(InventoryStack("cloth", 6), InventoryStack("metal", 3)), "Armor"),

        // Base Building
        CraftingRecipe("rec_floor", "base_wood_floor", 2, listOf(InventoryStack("wood", 2)), "Base"),
        CraftingRecipe("rec_wall", "base_wood_wall", 2, listOf(InventoryStack("wood", 4)), "Base"),
        CraftingRecipe("rec_door", "base_wood_door", 1, listOf(InventoryStack("wood", 4), InventoryStack("metal", 1)), "Base"),
        CraftingRecipe("rec_window", "base_wood_window", 1, listOf(InventoryStack("wood", 3), InventoryStack("metal", 1)), "Base"),
        CraftingRecipe("rec_metal_wall", "base_metal_wall", 1, listOf(InventoryStack("metal", 4), InventoryStack("stone", 2)), "Base"),
        CraftingRecipe("rec_crate", "base_storage_crate", 1, listOf(InventoryStack("wood", 5), InventoryStack("metal", 2)), "Base"),
        CraftingRecipe("rec_campfire", "base_campfire", 1, listOf(InventoryStack("wood", 3), InventoryStack("stone", 3)), "Base"),
        CraftingRecipe("rec_workbench", "base_workbench", 1, listOf(InventoryStack("wood", 6), InventoryStack("metal", 3)), "Base"),
        CraftingRecipe("rec_torch", "base_torch", 2, listOf(InventoryStack("wood", 2), InventoryStack("cloth", 1)), "Base")
    )
}
