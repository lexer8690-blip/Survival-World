package com.example.game.engine

import com.example.game.model.FurnitureType
import com.example.game.model.InteriorType
import com.example.game.model.InventoryStack
import com.example.game.model.TileType
import com.example.game.model.TimePhase
import com.example.game.model.WorldObjectType
import com.example.game.model.ZombieType
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.sin

const val WORLD_TILES = 480 // 3x larger open world!
const val WORLD_CENTER = WORLD_TILES / 2f // 240f
const val CHUNK_SIZE = 16
const val WORLD_CHUNKS = WORLD_TILES / CHUNK_SIZE // 30 x 30 = 900 chunks

data class ChunkCoord(val cx: Int, val cy: Int)

data class WorldObject(
    val id: String,
    val tileX: Int,
    val tileY: Int,
    val type: WorldObjectType,
    val solid: Boolean,
    val hp: Int = 60,
    val maxHp: Int = 60,
    val depleted: Boolean = false
)

data class BuildingPortal(
    val id: String,
    val doorTileX: Int,
    val doorTileY: Int,
    val width: Int,
    val height: Int,
    val interiorType: InteriorType,
    val label: String,
    val roofColor: Int,
    val wallColor: Int,
    val doorOpen: Boolean = false
)

data class InteriorFurniture(
    val id: String,
    val x: Int,
    val y: Int,
    val w: Int,
    val h: Int,
    val type: FurnitureType,
    val solid: Boolean,
    val lootable: Boolean,
    val looted: Boolean = false,
    val lootTable: List<InventoryStack> = emptyList()
)

data class InteriorMap(
    val id: String,
    val type: InteriorType,
    val label: String,
    val width: Int,
    val height: Int,
    val exitX: Int,
    val exitY: Int,
    val floorType: TileType,
    val wallColor: Int,
    val furniture: List<InteriorFurniture>,
    val returnWorldX: Float,
    val returnWorldY: Float
)

data class WorldChunk(
    val coord: ChunkCoord,
    val tiles: Array<TileType>,
    val objects: MutableList<WorldObject>,
    val buildings: List<BuildingPortal>
) {
    fun getTile(lx: Int, ly: Int): TileType = tiles[ly * CHUNK_SIZE + lx]
}

data class WorldClockState(
    val normalizedDay: Float, // 0f..1f
    val hour: Int,
    val minute: Int,
    val phase: TimePhase,
    val darknessAlpha: Float // 0f = bright noon, 0.72f = deep night
)

/**
 * Open-world procedural chunk engine with dynamic loading/unloading, distinct biomes,
 * roads/bridges, villages, abandoned city, warehouses, military outpost, gas station,
 * unique building interiors, and deterministic synchronized day/night clock.
 */
class WorldChunkEngine(val seed: Int = 202607) {
    private val loadedChunks = mutableMapOf<ChunkCoord, WorldChunk>()
    private val buildingCache = mutableMapOf<String, BuildingPortal>()
    private val depletedObjects = mutableSetOf<String>()
    private val lootedContainers = mutableSetOf<String>()

    val activeChunkCount: Int get() = loadedChunks.size

    private fun hash2(x: Int, y: Int, salt: Int = 0): Int {
        var h = x * 374761393 + y * 668265263 + (seed + salt) * 1442695041
        h = (h xor (h shr 13)) * 1274126177
        return abs(h xor (h shr 16))
    }

    private fun randFloat(x: Int, y: Int, salt: Int = 0): Float =
        (hash2(x, y, salt) % 10000) / 10000f

    /**
     * Dynamically loads chunks within [radius] around player tile and unloads distant chunks
     * to keep memory & CPU light on weaker Android devices.
     */
    fun updateActiveChunks(playerTileX: Int, playerTileY: Int, radius: Int = 2) {
        val pcx = (playerTileX / CHUNK_SIZE).coerceIn(0, WORLD_CHUNKS - 1)
        val pcy = (playerTileY / CHUNK_SIZE).coerceIn(0, WORLD_CHUNKS - 1)
        val keep = mutableSetOf<ChunkCoord>()
        for (cy in (pcy - radius).coerceAtLeast(0)..(pcy + radius).coerceAtMost(WORLD_CHUNKS - 1)) {
            for (cx in (pcx - radius).coerceAtLeast(0)..(pcx + radius).coerceAtMost(WORLD_CHUNKS - 1)) {
                val c = ChunkCoord(cx, cy)
                keep.add(c)
                if (!loadedChunks.containsKey(c)) {
                    loadedChunks[c] = generateChunk(cx, cy)
                }
            }
        }
        val toUnload = loadedChunks.keys.filter { it !in keep }
        for (c in toUnload) {
            loadedChunks.remove(c)
        }
    }

    fun getLoadedChunks(): Collection<WorldChunk> = loadedChunks.values

    fun getChunk(cx: Int, cy: Int): WorldChunk? = loadedChunks[ChunkCoord(cx, cy)]

    fun getTileAt(tx: Int, ty: Int): TileType {
        if (tx < 0 || ty < 0 || tx >= WORLD_TILES || ty >= WORLD_TILES) return TileType.WATER
        val cx = tx / CHUNK_SIZE
        val cy = ty / CHUNK_SIZE
        val chunk = loadedChunks[ChunkCoord(cx, cy)] ?: return generateTile(tx, ty)
        return chunk.getTile(tx % CHUNK_SIZE, ty % CHUNK_SIZE)
    }

    fun getObjectAt(tx: Int, ty: Int): WorldObject? {
        val chunk = loadedChunks[ChunkCoord(tx / CHUNK_SIZE, ty / CHUNK_SIZE)] ?: return null
        return chunk.objects.firstOrNull { !it.depleted && it.tileX == tx && it.tileY == ty }
    }

    fun markObjectDepleted(objId: String) {
        depletedObjects.add(objId)
        for (chunk in loadedChunks.values) {
            val idx = chunk.objects.indexOfFirst { it.id == objId }
            if (idx >= 0) {
                chunk.objects[idx] = chunk.objects[idx].copy(depleted = true)
            }
        }
    }

    fun findNearbyBuildingDoor(px: Float, py: Float, maxDist: Float = 2.1f): BuildingPortal? {
        var best: BuildingPortal? = null
        var bestDist = maxDist
        for (chunk in loadedChunks.values) {
            for (b in chunk.buildings) {
                val d = kotlin.math.hypot(px - (b.doorTileX + 0.5f), py - (b.doorTileY + 0.8f))
                if (d < bestDist) {
                    bestDist = d
                    best = b
                }
            }
        }
        return best
    }

    fun isTileBlocked(tx: Int, ty: Int): Boolean {
        if (tx < 1 || ty < 1 || tx >= WORLD_TILES - 1 || ty >= WORLD_TILES - 1) return true
        val tile = getTileAt(tx, ty)
        if (tile == TileType.WATER) return true
        val chunk = loadedChunks[ChunkCoord(tx / CHUNK_SIZE, ty / CHUNK_SIZE)]
        if (chunk != null) {
            if (chunk.objects.any { !it.depleted && it.solid && it.tileX == tx && it.tileY == ty }) return true
            for (b in chunk.buildings) {
                val bx = b.doorTileX - b.width / 2
                val by = b.doorTileY - b.height + 1
                if (tx in bx until bx + b.width && ty in by until by + b.height) {
                    return true
                }
            }
        }
        return false
    }

    fun isContainerLooted(id: String): Boolean = id in lootedContainers

    fun markContainerLooted(id: String) {
        lootedContainers.add(id)
    }

    fun getZoneName(tx: Int, ty: Int): String = when {
        tx in 222..258 && ty in 222..258 -> "Crossroads Camp"
        tx in 290..430 && ty in 60..190 -> "Ashfall City"
        tx in 60..190 && ty in 165..295 -> "Oakwood Village"
        tx in 290..430 && ty in 275..415 -> "Ironworks Zone"
        tx in 180..290 && ty in 40..125 -> "North Outpost"
        tx in 160..210 && ty in 295..345 -> "Highway Gas"
        tx in 40..160 && ty in 340..440 -> "Redwood Wastes"
        tx in 340..450 && ty in 200..265 -> "East Quarry"
        else -> "Deep Wilderness"
    }

    private fun generateTile(tx: Int, ty: Int): TileType {
        // Long winding river running vertically near x = 144 and secondary creek near x = 345
        val riverCenter = 144 + (sin(ty * 0.04f) * 8f).toInt()
        val creekCenter = 345 + (sin(ty * 0.06f + 1.4f) * 5f).toInt()
        val isRoadH = ty in 239..241 || ty in 312..314 || ty in 118..120 || ty in 385..387
        val isRoadV = tx in 239..241 || tx in 354..356 || tx in 96..98 || tx in 412..414

        if (isRoadH && (abs(tx - riverCenter) <= 3 || abs(tx - creekCenter) <= 2)) return TileType.BRIDGE
        if (isRoadV && (abs(tx - riverCenter) <= 3 || abs(tx - creekCenter) <= 2)) return TileType.BRIDGE
        if (abs(tx - riverCenter) <= 2 || abs(tx - creekCenter) <= 1) return TileType.WATER
        if (abs(tx - riverCenter) == 3 || abs(tx - creekCenter) == 2) return TileType.SAND

        if (isRoadH && isRoadV) return TileType.ROAD_CROSS
        if (isRoadH) return TileType.ROAD_H
        if (isRoadV) return TileType.ROAD_V

        // Crossroads safe clearing
        if (tx in 226..254 && ty in 226..254) {
            return if (tx in 232..248 && ty in 232..248) TileType.DIRT else TileType.GRASS
        }

        // City concrete
        if (tx in 295..425 && ty in 70..185) return TileType.CONCRETE

        // Industrial concrete floor
        if (tx in 295..425 && ty in 285..405) return TileType.INDUSTRIAL_FLOOR

        // Military outpost pad
        if (tx in 190..280 && ty in 55..112) return TileType.DIRT

        // Gas station lot
        if (tx in 170..202 && ty in 298..320) return TileType.CONCRETE

        // East quarry sand/stone
        if (tx in 350..440 && ty in 205..258) return TileType.DIRT

        val n = randFloat(tx, ty, 3)
        return when {
            n < 0.08f -> TileType.GRASS_FLOWER
            n < 0.24f -> TileType.TALL_GRASS
            n < 0.36f -> TileType.FOREST_FLOOR
            else -> TileType.GRASS
        }
    }

    private fun generateChunk(cx: Int, cy: Int): WorldChunk {
        val tiles = Array(CHUNK_SIZE * CHUNK_SIZE) { i ->
            val tx = cx * CHUNK_SIZE + (i % CHUNK_SIZE)
            val ty = cy * CHUNK_SIZE + (i / CHUNK_SIZE)
            generateTile(tx, ty)
        }
        val objects = mutableListOf<WorldObject>()
        val buildings = mutableListOf<BuildingPortal>()

        // Curated landmark buildings positioned cleanly across the huge map
        val allLandmarks = getLandmarkBuildings()
        for (b in allLandmarks) {
            if (b.doorTileX / CHUNK_SIZE == cx && b.doorTileY / CHUNK_SIZE == cy) {
                buildings.add(b)
                buildingCache[b.id] = b
            }
        }

        val baseTx = cx * CHUNK_SIZE
        val baseTy = cy * CHUNK_SIZE

        // Spawn camp props right around player spawn (240, 240)
        if (cx == 15 && cy == 15) {
            addObj(objects, 240, 237, WorldObjectType.CAMPFIRE_PROP, false, 999)
            addObj(objects, 243, 237, WorldObjectType.CRATE, true, 40)
            addObj(objects, 237, 237, WorldObjectType.SIGNPOST, true, 999)
            addObj(objects, 236, 243, WorldObjectType.BARREL, true, 40)
            addObj(objects, 245, 243, WorldObjectType.STREET_LAMP, true, 999)
        }

        // Street lamps along main roads
        for (ly in 0 until CHUNK_SIZE) {
            for (lx in 0 until CHUNK_SIZE) {
                val tx = baseTx + lx
                val ty = baseTy + ly
                val t = tiles[ly * CHUNK_SIZE + lx]
                if (t == TileType.WATER || t == TileType.BRIDGE || t == TileType.ROAD_H || t == TileType.ROAD_V || t == TileType.ROAD_CROSS) continue

                // Skip inside building footprints
                val hitsBuilding = allLandmarks.any { b ->
                    val bx = b.doorTileX - b.width / 2 - 1
                    val by = b.doorTileY - b.height
                    tx in bx..(bx + b.width + 2) && ty in by..(by + b.height + 1)
                }
                if (hitsBuilding) continue

                // Keep central spawn clear
                if (tx in 234..246 && ty in 234..246) continue

                // Lamps beside main roads
                if ((ty == 238 || ty == 242 || ty == 117 || ty == 311) && tx % 12 == 0) {
                    addObj(objects, tx, ty, WorldObjectType.STREET_LAMP, true, 999)
                    continue
                }

                val r = randFloat(tx, ty, 19)
                val inCity = tx in 295..425 && ty in 70..185
                val inIndustrial = tx in 295..425 && ty in 285..405
                val inMilitary = tx in 190..280 && ty in 55..112
                val inGas = tx in 170..202 && ty in 298..320

                when {
                    inGas && tx in listOf(182, 188, 194) && ty == 310 -> addObj(objects, tx, ty, WorldObjectType.GAS_PUMP, true, 999)
                    inCity -> when {
                        r < 0.015f -> addObj(objects, tx, ty, WorldObjectType.CAR_WRECK, true, 80)
                        r < 0.032f -> addObj(objects, tx, ty, WorldObjectType.CRATE, true, 35)
                        r < 0.044f -> addObj(objects, tx, ty, WorldObjectType.BARREL, true, 35)
                    }
                    inIndustrial -> when {
                        r < 0.035f -> addObj(objects, tx, ty, WorldObjectType.METAL_NODE, true, 75)
                        r < 0.06f -> addObj(objects, tx, ty, WorldObjectType.CRATE, true, 35)
                        r < 0.08f -> addObj(objects, tx, ty, WorldObjectType.BARREL, true, 35)
                    }
                    inMilitary -> when {
                        r < 0.04f -> addObj(objects, tx, ty, WorldObjectType.SANDBAG, true, 120)
                        r < 0.055f -> addObj(objects, tx, ty, WorldObjectType.CRATE, true, 35)
                    }
                    else -> when {
                        r < 0.075f -> addObj(objects, tx, ty, WorldObjectType.PINE_TREE, true, 55)
                        r < 0.115f -> addObj(objects, tx, ty, WorldObjectType.OAK_TREE, true, 65)
                        r < 0.136f -> addObj(objects, tx, ty, WorldObjectType.ROCK_NODE, true, 70)
                        r < 0.148f -> addObj(objects, tx, ty, WorldObjectType.METAL_NODE, true, 80)
                        r < 0.168f -> addObj(objects, tx, ty, WorldObjectType.BERRY_BUSH, false, 20)
                    }
                }
            }
        }

        return WorldChunk(ChunkCoord(cx, cy), tiles, objects, buildings)
    }

    private fun addObj(list: MutableList<WorldObject>, tx: Int, ty: Int, type: WorldObjectType, solid: Boolean, hp: Int) {
        val id = "obj_${tx}_${ty}"
        list.add(WorldObject(id, tx, ty, type, solid, hp, hp, id in depletedObjects))
    }

    fun getLandmarkBuildings(): List<BuildingPortal> = listOf(
        // Spawn area starter cabin & supply shop (immediately discoverable near 240, 240!)
        BuildingPortal("b_camp_cabin", 232, 236, 5, 4, InteriorType.HOUSE, "Ranger Cabin", 0xFF6B4230.toInt(), 0xFF8C7055.toInt()),
        BuildingPortal("b_camp_shop", 248, 236, 6, 4, InteriorType.SHOP, "Corner Market", 0xFF425163.toInt(), 0xFF7B8591.toInt()),
        BuildingPortal("b_camp_watch", 240, 250, 5, 4, InteriorType.WAREHOUSE, "Camp Shed", 0xFF474E5A.toInt(), 0xFF6E7682.toInt()),
        // Village private houses (Oakwood Village)
        BuildingPortal("b_vill_1", 84, 212, 5, 4, InteriorType.HOUSE, "Pine House", 0xFF733E32.toInt(), 0xFF9C8975.toInt()),
        BuildingPortal("b_vill_2", 104, 208, 5, 4, InteriorType.HOUSE, "Creek Cottage", 0xFF4E5B45.toInt(), 0xFF9E9281.toInt()),
        BuildingPortal("b_vill_3", 86, 256, 5, 4, InteriorType.HOUSE, "Meadow Home", 0xFF5D4638.toInt(), 0xFFA69883.toInt()),
        BuildingPortal("b_vill_4", 112, 258, 6, 4, InteriorType.SHOP, "Village Store", 0xFF3E5263.toInt(), 0xFF87919E.toInt()),
        // Gas station along southern highway
        BuildingPortal("b_gas_1", 186, 306, 6, 3, InteriorType.GAS_STATION, "Redline Gas", 0xFFA82C2E.toInt(), 0xFFD9CDBA.toInt()),
        BuildingPortal("b_gas_2", 318, 306, 6, 3, InteriorType.GAS_STATION, "Crossroad Fuel", 0xFF8F3426.toInt(), 0xFFCFC4B2.toInt()),
        // Abandoned City (Ashfall City)
        BuildingPortal("b_city_apt1", 320, 102, 7, 5, InteriorType.APARTMENT, "Block A Towers", 0xFF3E4552.toInt(), 0xFF6E7480.toInt()),
        BuildingPortal("b_city_shop1", 362, 102, 6, 4, InteriorType.SHOP, "Metro Pharmacy", 0xFF3B5A6B.toInt(), 0xFF8D98A3.toInt()),
        BuildingPortal("b_city_apt2", 322, 152, 7, 5, InteriorType.APARTMENT, "Old Residency", 0xFF4D3E3E.toInt(), 0xFF7F7370.toInt()),
        BuildingPortal("b_city_shop2", 384, 156, 6, 4, InteriorType.SHOP, "Supply Depot", 0xFF524B3C.toInt(), 0xFF948C7D.toInt()),
        BuildingPortal("b_city_apt3", 402, 104, 7, 5, InteriorType.APARTMENT, "East Plaza", 0xFF3B404F.toInt(), 0xFF6F7685.toInt()),
        // Industrial warehouses
        BuildingPortal("b_ind_wh1", 328, 336, 8, 5, InteriorType.WAREHOUSE, "Steel Warehouse", 0xFF3B4854.toInt(), 0xFF5D6B78.toInt()),
        BuildingPortal("b_ind_wh2", 382, 358, 7, 5, InteriorType.WAREHOUSE, "Cargo Hangar", 0xFF4A423A.toInt(), 0xFF6E655B.toInt()),
        BuildingPortal("b_ind_wh3", 328, 384, 8, 5, InteriorType.WAREHOUSE, "Foundry Hall", 0xFF423D45.toInt(), 0xFF66606B.toInt()),
        // Military Outpost
        BuildingPortal("b_mil_hq", 224, 82, 8, 5, InteriorType.MILITARY, "Command Bunker", 0xFF394538.toInt(), 0xFF5B6958.toInt()),
        BuildingPortal("b_mil_arm", 252, 82, 5, 4, InteriorType.MILITARY, "Armory Shed", 0xFF454E3E.toInt(), 0xFF636E5B.toInt()),
        // Redwood Wastes far south-west outpost
        BuildingPortal("b_west_cabin", 92, 380, 5, 4, InteriorType.HOUSE, "Lost Cabin", 0xFF5A3729.toInt(), 0xFF87735F.toInt())
    )

    /**
     * Generates a distinct, richly furnished interior map for each building type.
     */
    fun buildInterior(portal: BuildingPortal, returnX: Float, returnY: Float): InteriorMap {
        val f = mutableListOf<InteriorFurniture>()
        fun addF(suffix: String, x: Int, y: Int, w: Int, h: Int, type: FurnitureType, solid: Boolean, loot: List<InventoryStack>) {
            val fid = "${portal.id}_$suffix"
            f.add(InteriorFurniture(fid, x, y, w, h, type, solid, loot.isNotEmpty(), fid in lootedContainers, loot))
        }
        return when (portal.interiorType) {
            InteriorType.HOUSE -> {
                addF("bed", 2, 2, 2, 3, FurnitureType.BED, true, emptyList())
                addF("wardrobe", 9, 2, 2, 2, FurnitureType.WARDROBE, true, listOf(InventoryStack("cloth", 3), InventoryStack("jacket_ranger", 1)))
                addF("table", 5, 5, 3, 2, FurnitureType.TABLE, true, listOf(InventoryStack("canned_food", 1), InventoryStack("water_bottle", 1)))
                addF("stove", 1, 7, 2, 1, FurnitureType.STOVE, true, listOf(InventoryStack("wood", 3)))
                addF("crate", 10, 7, 2, 1, FurnitureType.CRATE_LOOT, true, listOf(InventoryStack("bandage", 2), InventoryStack("stone", 4)))
                InteriorMap(portal.id, portal.interiorType, portal.label, 14, 10, 7, 9, TileType.WOOD_FLOOR_INT, 0xFF634E3C.toInt(), f, returnX, returnY)
            }
            InteriorType.SHOP -> {
                addF("shelf1", 2, 2, 2, 4, FurnitureType.SHELF, true, listOf(InventoryStack("canned_food", 2), InventoryStack("water_bottle", 2)))
                addF("shelf2", 6, 2, 2, 4, FurnitureType.SHELF, true, listOf(InventoryStack("bandage", 2), InventoryStack("medkit", 1)))
                addF("counter", 10, 3, 3, 2, FurnitureType.COUNTER, true, listOf(InventoryStack("ammo_box", 10), InventoryStack("scrap", 2)))
                addF("crate", 11, 7, 2, 1, FurnitureType.CRATE_LOOT, true, listOf(InventoryStack("cloth", 4), InventoryStack("mask_gas", 1)))
                InteriorMap(portal.id, portal.interiorType, portal.label, 15, 10, 7, 9, TileType.TILE_FLOOR_INT, 0xFF4B5563.toInt(), f, returnX, returnY)
            }
            InteriorType.WAREHOUSE -> {
                addF("c1", 2, 2, 2, 2, FurnitureType.CRATE_LOOT, true, listOf(InventoryStack("metal", 6), InventoryStack("scrap", 3)))
                addF("c2", 6, 2, 2, 2, FurnitureType.CRATE_LOOT, true, listOf(InventoryStack("wood", 8), InventoryStack("tool_metal_pick", 1)))
                addF("c3", 12, 2, 2, 2, FurnitureType.CRATE_LOOT, true, listOf(InventoryStack("armor_scrap", 1), InventoryStack("metal", 4)))
                addF("c4", 3, 7, 2, 2, FurnitureType.CRATE_LOOT, true, listOf(InventoryStack("helm_hardhat", 1), InventoryStack("stone", 6)))
                addF("bench", 10, 7, 3, 2, FurnitureType.TABLE, true, listOf(InventoryStack("wpn_bat", 1)))
                InteriorMap(portal.id, portal.interiorType, portal.label, 17, 11, 8, 10, TileType.INDUSTRIAL_FLOOR, 0xFF3E4852.toInt(), f, returnX, returnY)
            }
            InteriorType.GAS_STATION -> {
                addF("counter", 2, 2, 4, 2, FurnitureType.COUNTER, true, listOf(InventoryStack("water_bottle", 2), InventoryStack("canned_food", 1)))
                addF("shelf", 8, 2, 4, 2, FurnitureType.SHELF, true, listOf(InventoryStack("scrap", 3), InventoryStack("metal", 4)))
                addF("crate", 11, 6, 2, 2, FurnitureType.CRATE_LOOT, true, listOf(InventoryStack("ammo_box", 12), InventoryStack("wpn_pistol", 1)))
                InteriorMap(portal.id, portal.interiorType, portal.label, 14, 9, 7, 8, TileType.TILE_FLOOR_INT, 0xFF6B3A3A.toInt(), f, returnX, returnY)
            }
            InteriorType.MILITARY -> {
                addF("pc", 2, 2, 3, 2, FurnitureType.COMPUTER, true, listOf(InventoryStack("scrap", 4), InventoryStack("gold_relic", 1)))
                addF("rack1", 7, 2, 3, 2, FurnitureType.CRATE_LOOT, true, listOf(InventoryStack("wpn_rifle", 1), InventoryStack("ammo_box", 24)))
                addF("rack2", 12, 2, 3, 2, FurnitureType.WARDROBE, true, listOf(InventoryStack("armor_vanguard", 1), InventoryStack("helm_riot", 1)))
                addF("bed", 2, 7, 2, 2, FurnitureType.BED, true, emptyList())
                addF("med", 12, 7, 2, 2, FurnitureType.CRATE_LOOT, true, listOf(InventoryStack("medkit", 2), InventoryStack("pack_expedition", 1)))
                InteriorMap(portal.id, portal.interiorType, portal.label, 17, 11, 8, 10, TileType.INDUSTRIAL_FLOOR, 0xFF394238.toInt(), f, returnX, returnY)
            }
            InteriorType.APARTMENT -> {
                addF("sofa", 2, 2, 3, 2, FurnitureType.SOFA, true, listOf(InventoryStack("cloth", 3)))
                addF("bed", 11, 2, 3, 2, FurnitureType.BED, true, emptyList())
                addF("ward", 12, 6, 2, 2, FurnitureType.WARDROBE, true, listOf(InventoryStack("jacket_nomad", 1), InventoryStack("mask_visor", 1)))
                addF("tbl", 6, 5, 3, 2, FurnitureType.TABLE, true, listOf(InventoryStack("canned_food", 2), InventoryStack("medkit", 1)))
                addF("box", 2, 7, 2, 2, FurnitureType.CRATE_LOOT, true, listOf(InventoryStack("wpn_shotgun", 1), InventoryStack("ammo_box", 10)))
                InteriorMap(portal.id, portal.interiorType, portal.label, 16, 11, 8, 10, TileType.WOOD_FLOOR_INT, 0xFF4D4A52.toInt(), f, returnX, returnY)
            }
        }
    }

    companion object {
        // Full 24h game cycle lasts 12 real minutes (720,000 ms), synced globally via UTC epoch origin
        const val DAY_CYCLE_MS = 720_000L

        fun computeWorldClock(epochOriginMs: Long, nowMs: Long = System.currentTimeMillis()): WorldClockState {
            val elapsed = ((nowMs - epochOriginMs) % DAY_CYCLE_MS + DAY_CYCLE_MS) % DAY_CYCLE_MS
            // Start at pleasant morning 08:30 so first impression is bright, colorful & inviting!
            val normalized = ((elapsed.toFloat() / DAY_CYCLE_MS.toFloat()) + 0.35f) % 1f
            val totalMinutes = (normalized * 24f * 60f).toInt()
            val hour = (totalMinutes / 60) % 24
            val minute = totalMinutes % 60
            val phase = when (hour) {
                in 5..8 -> TimePhase.MORNING
                in 9..16 -> TimePhase.DAY
                in 17..20 -> TimePhase.EVENING
                else -> TimePhase.NIGHT
            }
            val darkness = when (hour) {
                in 9..15 -> 0f
                16 -> 0.08f
                17 -> 0.18f
                18 -> 0.32f
                19 -> 0.45f
                20 -> 0.56f
                in 21..23, in 0..3 -> 0.66f
                4 -> 0.52f
                5 -> 0.36f
                6 -> 0.22f
                7 -> 0.10f
                else -> 0.02f
            }
            return WorldClockState(normalized, hour, minute, phase, darkness)
        }
    }
}

data class ActiveZombie(
    val id: String,
    val type: ZombieType,
    var x: Float,
    var y: Float,
    val homeX: Float,
    val homeY: Float,
    var hp: Int = type.maxHp,
    var dir: com.example.game.model.Direction = com.example.game.model.Direction.FRONT,
    var behavior: com.example.game.model.ZombieBehavior = com.example.game.model.ZombieBehavior.WANDER,
    var wanderTargetX: Float = homeX,
    var wanderTargetY: Float = homeY,
    var attackCooldown: Float = 0f,
    var hurtTimer: Float = 0f,
    val interiorId: String = ""
)

data class ArcadeFx(
    val x: Float,
    val y: Float,
    val color: Int,
    var life: Float,
    val maxLife: Float,
    val label: String? = null
)

/**
 * Physical pixel debris particle: blood droplets, zombie limb fragments, shell casings, dust, embers.
 * Falls under gravity, lands on the ground, and lingers for ~2.0s before fading out.
 */
enum class ParticleKind {
    BLOOD_DROP,
    LIMB_FRAG,
    SHELL_CASING,
    DUST,
    EMBER,
    WOOD_CHIP,
    MUZZLE_SPARK
}

data class PixelParticle(
    var x: Float,
    var y: Float,
    var z: Float,        // Height above ground in tiles
    var vx: Float,
    var vy: Float,
    var vz: Float,
    val sizePx: Float,   // Logical pixel block size relative to tile
    val color: Int,
    val accentColor: Int = color,
    var rot: Float = 0f,
    var vRot: Float = 0f,
    var life: Float,     // Total remaining lifetime (ground linger = 2.0s for blood/limbs)
    val maxLife: Float,
    val kind: ParticleKind,
    val interiorId: String = "",
    var grounded: Boolean = false
)
