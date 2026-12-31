package com.example.game.model

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.RarityCommon
import com.example.ui.theme.RarityEpic
import com.example.ui.theme.RarityLegendary
import com.example.ui.theme.RarityRare
import com.example.ui.theme.RarityUncommon

enum class Rarity(val label: String, val color: Color) {
    COMMON("Common", RarityCommon),
    UNCOMMON("Uncommon", RarityUncommon),
    RARE("Rare", RarityRare),
    EPIC("Epic", RarityEpic),
    LEGENDARY("Legendary", RarityLegendary)
}

enum class ItemCategory {
    RESOURCE,
    CONSUMABLE,
    TOOL,
    WEAPON,
    CLOTHING,
    ARMOR,
    BACKPACK,
    BASE_PART,
    VALUABLE
}

enum class EquipmentSlot(val key: String, val label: String) {
    HAT("hat", "Hat"),
    HELMET("helmet", "Helmet"),
    MASK("mask", "Mask"),
    SHIRT("shirt", "Shirt"),
    JACKET("jacket", "Jacket"),
    ARMOR("armor", "Armor"),
    PANTS("pants", "Pants"),
    SHOES("shoes", "Boots"),
    BACKPACK("backpack", "Backpack"),
    ACCESSORY("accessory", "Accessory"),
    WEAPON("weapon", "Gear")
}

enum class WeaponStyle {
    NONE,
    AXE,
    PICKAXE,
    BAT,
    KNIFE,
    PISTOL,
    SHOTGUN,
    RIFLE
}

enum class Direction {
    FRONT,
    BACK,
    LEFT,
    RIGHT
}

enum class AnimState {
    IDLE,
    WALK,
    RUN,
    INTERACT,
    USE_ITEM,
    SHOOT,
    RELOAD,
    HURT,
    DEAD,
    RESPAWN
}

enum class TimePhase {
    MORNING,
    DAY,
    EVENING,
    NIGHT
}

enum class TileType {
    GRASS,
    GRASS_FLOWER,
    TALL_GRASS,
    FOREST_FLOOR,
    DIRT,
    ROAD_V,
    ROAD_H,
    ROAD_CROSS,
    BRIDGE,
    WATER,
    SAND,
    CONCRETE,
    INDUSTRIAL_FLOOR,
    WOOD_FLOOR_INT,
    TILE_FLOOR_INT
}

enum class WorldObjectType {
    PINE_TREE,
    OAK_TREE,
    ROCK_NODE,
    METAL_NODE,
    BERRY_BUSH,
    STREET_LAMP,
    GAS_PUMP,
    CAR_WRECK,
    FENCE,
    CRATE,
    BARREL,
    SANDBAG,
    SIGNPOST,
    CAMPFIRE_PROP
}

enum class InteriorType {
    HOUSE,
    SHOP,
    WAREHOUSE,
    GAS_STATION,
    MILITARY,
    APARTMENT
}

enum class FurnitureType {
    BED,
    TABLE,
    WARDROBE,
    SHELF,
    COUNTER,
    CRATE_LOOT,
    STOVE,
    COMPUTER,
    SOFA
}

enum class ZombieType(
    val displayName: String,
    val maxHp: Int,
    val speed: Float,
    val damage: Int,
    val aggroRange: Float
) {
    SHAMBLER("Shambler", 55, 1.55f, 8, 6.2f),
    RUNNER("Runner", 40, 2.75f, 7, 8.0f),
    BRUTE("Brute", 135, 1.25f, 16, 5.5f),
    STALKER("Night Stalker", 75, 2.35f, 12, 9.5f)
}

enum class ZombieBehavior {
    WANDER,
    CHASE,
    ATTACK,
    RETURN
}

enum class BuildingPieceType(val itemId: String, val maxHp: Int, val solid: Boolean) {
    WOOD_FLOOR("base_wood_floor", 90, false),
    WOOD_WALL("base_wood_wall", 140, true),
    WOOD_DOOR("base_wood_door", 120, true),
    WOOD_WINDOW("base_wood_window", 100, true),
    METAL_WALL("base_metal_wall", 320, true),
    STORAGE_CRATE("base_storage_crate", 150, true),
    CAMPFIRE("base_campfire", 100, false),
    WORKBENCH("base_workbench", 160, true),
    TORCH("base_torch", 80, false)
}

data class ItemDefinition(
    val id: String,
    val name: String,
    val description: String,
    val category: ItemCategory,
    val rarity: Rarity,
    val maxStack: Int = 1,
    val slot: EquipmentSlot? = null,
    val primaryColor: Int = 0xFF8899AA.toInt(),
    val secondaryColor: Int = 0xFF334455.toInt(),
    val accentColor: Int = 0xFFD9383A.toInt(),
    val defenseBonus: Int = 0,
    val powerBonus: Int = 0,
    val rangeTiles: Float = 1.4f,
    val magSize: Int = 0,
    val healHp: Int = 0,
    val hungerRestore: Int = 0,
    val thirstRestore: Int = 0,
    val staminaRestore: Int = 0,
    val extraSlots: Int = 0,
    val weaponStyle: WeaponStyle = WeaponStyle.NONE,
    val cosmeticDefault: Boolean = false
)

data class InventoryStack(
    val itemId: String,
    val qty: Int
)

data class CharacterLoadout(
    val hat: String? = null,
    val helmet: String? = null,
    val mask: String? = null,
    val shirt: String? = "shirt_slate",
    val jacket: String? = "jacket_field",
    val armor: String? = null,
    val pants: String? = "pants_cargo",
    val shoes: String? = "shoes_trail",
    val backpack: String? = "pack_scout",
    val accessory: String? = null,
    val weapon: String? = "tool_wood_axe"
) {
    fun get(slot: EquipmentSlot): String? = when (slot) {
        EquipmentSlot.HAT -> hat
        EquipmentSlot.HELMET -> helmet
        EquipmentSlot.MASK -> mask
        EquipmentSlot.SHIRT -> shirt
        EquipmentSlot.JACKET -> jacket
        EquipmentSlot.ARMOR -> armor
        EquipmentSlot.PANTS -> pants
        EquipmentSlot.SHOES -> shoes
        EquipmentSlot.BACKPACK -> backpack
        EquipmentSlot.ACCESSORY -> accessory
        EquipmentSlot.WEAPON -> weapon
    }

    fun set(slot: EquipmentSlot, itemId: String?): CharacterLoadout = when (slot) {
        EquipmentSlot.HAT -> copy(hat = itemId)
        EquipmentSlot.HELMET -> copy(helmet = itemId)
        EquipmentSlot.MASK -> copy(mask = itemId)
        EquipmentSlot.SHIRT -> copy(shirt = itemId)
        EquipmentSlot.JACKET -> copy(jacket = itemId)
        EquipmentSlot.ARMOR -> copy(armor = itemId)
        EquipmentSlot.PANTS -> copy(pants = itemId)
        EquipmentSlot.SHOES -> copy(shoes = itemId)
        EquipmentSlot.BACKPACK -> copy(backpack = itemId)
        EquipmentSlot.ACCESSORY -> copy(accessory = itemId)
        EquipmentSlot.WEAPON -> copy(weapon = itemId)
    }

    fun toMap(): Map<String, String> = buildMap {
        hat?.let { put("hat", it) }
        helmet?.let { put("helmet", it) }
        mask?.let { put("mask", it) }
        shirt?.let { put("shirt", it) }
        jacket?.let { put("jacket", it) }
        armor?.let { put("armor", it) }
        pants?.let { put("pants", it) }
        shoes?.let { put("shoes", it) }
        backpack?.let { put("backpack", it) }
        accessory?.let { put("accessory", it) }
        weapon?.let { put("weapon", it) }
    }

    fun allEquippedItemIds(): List<String> = listOfNotNull(
        hat, helmet, mask, shirt, jacket, armor, pants, shoes, backpack, accessory, weapon
    )

    companion object {
        fun fromMap(map: Map<*, *>?): CharacterLoadout {
            if (map == null) return CharacterLoadout()
            return CharacterLoadout(
                hat = map["hat"] as? String,
                helmet = map["helmet"] as? String,
                mask = map["mask"] as? String,
                shirt = map["shirt"] as? String,
                jacket = map["jacket"] as? String,
                armor = map["armor"] as? String,
                pants = map["pants"] as? String,
                shoes = map["shoes"] as? String,
                backpack = map["backpack"] as? String,
                accessory = map["accessory"] as? String,
                weapon = map["weapon"] as? String
            )
        }
    }
}

data class CraftingRecipe(
    val id: String,
    val outputItemId: String,
    val outputQty: Int,
    val ingredients: List<InventoryStack>,
    val category: String
)
