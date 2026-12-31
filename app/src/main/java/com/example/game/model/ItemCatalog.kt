package com.example.game.model

object ItemCatalog {
    val all: List<ItemDefinition> = listOf(
        // --- RESOURCES ---
        ItemDefinition("wood", "Timber Log", "Sturdy pine and oak wood for crafting and shelter walls.", ItemCategory.RESOURCE, Rarity.COMMON, 50, primaryColor = 0xFF8B5A2B.toInt(), secondaryColor = 0xFF5A3718.toInt(), accentColor = 0xFFC18A53.toInt()),
        ItemDefinition("stone", "Crushed Stone", "Dense quarry stone used for tools and reinforcement.", ItemCategory.RESOURCE, Rarity.COMMON, 50, primaryColor = 0xFF8A929C.toInt(), secondaryColor = 0xFF545B64.toInt(), accentColor = 0xFFB8C0CA.toInt()),
        ItemDefinition("metal", "Salvaged Metal", "Sheet steel and iron bolts scavenged from wrecks.", ItemCategory.RESOURCE, Rarity.UNCOMMON, 50, primaryColor = 0xFF7B8E9F.toInt(), secondaryColor = 0xFF3E4C58.toInt(), accentColor = 0xFFD0E1EE.toInt()),
        ItemDefinition("cloth", "Canvas Cloth", "Heavy fabric scraps for bandages and gear.", ItemCategory.RESOURCE, Rarity.COMMON, 50, primaryColor = 0xFFBFA98A.toInt(), secondaryColor = 0xFF7D6950.toInt(), accentColor = 0xFFE3D2B8.toInt()),
        ItemDefinition("scrap", "Tech Scrap", "Gears, wires, and salvaged springs.", ItemCategory.RESOURCE, Rarity.RARE, 30, primaryColor = 0xFFB57B48.toInt(), secondaryColor = 0xFF594433.toInt(), accentColor = 0xFF4BA3C7.toInt()),
        ItemDefinition("ammo_box", "Arcade Energy Pack", "Standard energy cells for ranged survivor gear.", ItemCategory.RESOURCE, Rarity.UNCOMMON, 60, primaryColor = 0xFF4B6E43.toInt(), secondaryColor = 0xFF283D24.toInt(), accentColor = 0xFFF0A53B.toInt()),
        ItemDefinition("gold_relic", "City Relic", "Rare salvaged token prized by camp traders.", ItemCategory.VALUABLE, Rarity.LEGENDARY, 10, primaryColor = 0xFFF0A53B.toInt(), secondaryColor = 0xFF8C5312.toInt(), accentColor = 0xFFFFE599.toInt()),

        // --- CONSUMABLES ---
        ItemDefinition("berries", "Forest Berries", "Wild berries that ease hunger slightly.", ItemCategory.CONSUMABLE, Rarity.COMMON, 20, primaryColor = 0xFFC93A4A.toInt(), secondaryColor = 0xFF3A7A44.toInt(), accentColor = 0xFFFF7A85.toInt(), healHp = 6, hungerRestore = 16, thirstRestore = 8),
        ItemDefinition("canned_food", "Canned Stew", "Preserved ration from abandoned shops.", ItemCategory.CONSUMABLE, Rarity.UNCOMMON, 10, primaryColor = 0xFFBF6E3A.toInt(), secondaryColor = 0xFF7D8590.toInt(), accentColor = 0xFFF0C987.toInt(), healHp = 10, hungerRestore = 42),
        ItemDefinition("water_bottle", "Purified Water", "Clean canteen water restoring thirst and stamina.", ItemCategory.CONSUMABLE, Rarity.COMMON, 10, primaryColor = 0xFF4BA3C7.toInt(), secondaryColor = 0xFF265C73.toInt(), accentColor = 0xFFB4E4F7.toInt(), thirstRestore = 48, staminaRestore = 25),
        ItemDefinition("bandage", "Field Bandage", "Quick cloth wrap that restores health.", ItemCategory.CONSUMABLE, Rarity.COMMON, 15, primaryColor = 0xFFE6E9EE.toInt(), secondaryColor = 0xFFB5BAC4.toInt(), accentColor = 0xFFD9383A.toInt(), healHp = 28),
        ItemDefinition("medkit", "Trauma Medkit", "Full emergency kit restoring major health.", ItemCategory.CONSUMABLE, Rarity.RARE, 5, primaryColor = 0xFFD9383A.toInt(), secondaryColor = 0xFF8A1D1F.toInt(), accentColor = 0xFFF2F5F9.toInt(), healHp = 68, staminaRestore = 30),

        // --- TOOLS (Progression: wood -> stone -> metal) ---
        ItemDefinition("tool_wood_axe", "Wooden Axe", "Starter hatchet for felling small timber.", ItemCategory.TOOL, Rarity.COMMON, 1, EquipmentSlot.WEAPON, 0xFF8F6034.toInt(), 0xFF5A3B1E.toInt(), 0xFFC79B68.toInt(), powerBonus = 14, rangeTiles = 1.6f, weaponStyle = WeaponStyle.AXE),
        ItemDefinition("tool_stone_axe", "Stone Axe", "Chipped stone blade for faster wood gathering.", ItemCategory.TOOL, Rarity.UNCOMMON, 1, EquipmentSlot.WEAPON, 0xFF8A929C.toInt(), 0xFF78512A.toInt(), 0xFFBFC8D4.toInt(), powerBonus = 20, rangeTiles = 1.7f, weaponStyle = WeaponStyle.AXE),
        ItemDefinition("tool_stone_pick", "Stone Pickaxe", "Breaks quarry boulders efficiently.", ItemCategory.TOOL, Rarity.UNCOMMON, 1, EquipmentSlot.WEAPON, 0xFF88929E.toInt(), 0xFF754E2A.toInt(), 0xFFCBD3DF.toInt(), powerBonus = 18, rangeTiles = 1.7f, weaponStyle = WeaponStyle.PICKAXE),
        ItemDefinition("tool_metal_axe", "Steel Fire Axe", "Heavy red-head fire axe with strong knockback.", ItemCategory.TOOL, Rarity.RARE, 1, EquipmentSlot.WEAPON, 0xFFD9383A.toInt(), 0xFF424B57.toInt(), 0xFFE3E8EF.toInt(), powerBonus = 30, rangeTiles = 1.9f, weaponStyle = WeaponStyle.AXE),
        ItemDefinition("tool_metal_pick", "Reinforced Pickaxe", "Harvests metal nodes and boulders rapidly.", ItemCategory.TOOL, Rarity.RARE, 1, EquipmentSlot.WEAPON, 0xFF5C758C.toInt(), 0xFF3E2D1E.toInt(), 0xFFD9E6F2.toInt(), powerBonus = 26, rangeTiles = 1.8f, weaponStyle = WeaponStyle.PICKAXE),

        // --- MELEE & ARCADE RANGED GEAR ---
        ItemDefinition("wpn_bat", "Alloy Bat", "Lightweight arcade slugger with crisp pushback.", ItemCategory.WEAPON, Rarity.UNCOMMON, 1, EquipmentSlot.WEAPON, 0xFFB5BDC7.toInt(), 0xFF4D5460.toInt(), 0xFFD9383A.toInt(), powerBonus = 24, rangeTiles = 1.8f, weaponStyle = WeaponStyle.BAT),
        ItemDefinition("wpn_knife", "Ranger Blade", "Swift survival utility blade.", ItemCategory.WEAPON, Rarity.UNCOMMON, 1, EquipmentSlot.WEAPON, 0xFF9AA7B5.toInt(), 0xFF3E2E20.toInt(), 0xFFE6EEF7.toInt(), powerBonus = 22, rangeTiles = 1.4f, weaponStyle = WeaponStyle.KNIFE),
        ItemDefinition("wpn_pistol", "Pulse Pistol", "Compact arcade sidearm for medium range.", ItemCategory.WEAPON, Rarity.RARE, 1, EquipmentSlot.WEAPON, 0xFF4A5362.toInt(), 0xFF232831.toInt(), 0xFFF0A53B.toInt(), powerBonus = 28, rangeTiles = 6.5f, magSize = 10, weaponStyle = WeaponStyle.PISTOL),
        ItemDefinition("wpn_shotgun", "Scatter Blaster", "Wide-spread close-quarters arcade launcher.", ItemCategory.WEAPON, Rarity.EPIC, 1, EquipmentSlot.WEAPON, 0xFF6B4230.toInt(), 0xFF2A313C.toInt(), 0xFFFF5A5C.toInt(), powerBonus = 46, rangeTiles = 4.6f, magSize = 6, weaponStyle = WeaponStyle.SHOTGUN),
        ItemDefinition("wpn_rifle", "Vanguard Carbine", "Rapid automatic arcade pulse carbine.", ItemCategory.WEAPON, Rarity.LEGENDARY, 1, EquipmentSlot.WEAPON, 0xFF2D3542.toInt(), 0xFF191E26.toInt(), 0xFFD9383A.toInt(), powerBonus = 36, rangeTiles = 8.2f, magSize = 24, weaponStyle = WeaponStyle.RIFLE),

        // --- HATS ---
        ItemDefinition("hat_beanie", "Watch Beanie", "Warm knit cap from the northern camp.", ItemCategory.CLOTHING, Rarity.COMMON, 1, EquipmentSlot.HAT, 0xFF932429.toInt(), 0xFF5E1518.toInt(), 0xFFD9383A.toInt(), defenseBonus = 2, cosmeticDefault = true),
        ItemDefinition("hat_cap", "Scout Cap", "Faded ranger baseball cap.", ItemCategory.CLOTHING, Rarity.COMMON, 1, EquipmentSlot.HAT, 0xFF4A5F49.toInt(), 0xFF2F3D2F.toInt(), 0xFFD4B982.toInt(), defenseBonus = 2, cosmeticDefault = true),
        ItemDefinition("hat_hood", "Shadow Hood", "Weathered cloth hood for night runs.", ItemCategory.CLOTHING, Rarity.RARE, 1, EquipmentSlot.HAT, 0xFF2A2E38.toInt(), 0xFF171A21.toInt(), 0xFFD9383A.toInt(), defenseBonus = 4),
        ItemDefinition("hat_ushanka", "Frost Earflap", "Thick winter fur hat built for blizzards.", ItemCategory.CLOTHING, Rarity.UNCOMMON, 1, EquipmentSlot.HAT, 0xFF5E4735.toInt(), 0xFF33251B.toInt(), 0xFFD9CFC1.toInt(), defenseBonus = 3, cosmeticDefault = true),
        ItemDefinition("hat_cowboy", "Drifter Hat", "Wide-brimmed leather wasteland hat.", ItemCategory.CLOTHING, Rarity.RARE, 1, EquipmentSlot.HAT, 0xFF6B4226.toInt(), 0xFF3D2414.toInt(), 0xFFF0A53B.toInt(), defenseBonus = 4),
        ItemDefinition("hat_beret", "Ranger Beret", "Crimson wool beret of camp captains.", ItemCategory.CLOTHING, Rarity.EPIC, 1, EquipmentSlot.HAT, 0xFF8C1E22.toInt(), 0xFF4D1012.toInt(), 0xFFF0A53B.toInt(), defenseBonus = 5),

        // --- HELMETS ---
        ItemDefinition("helm_hardhat", "Depot Hardhat", "Industrial safety helmet found in warehouses.", ItemCategory.ARMOR, Rarity.UNCOMMON, 1, EquipmentSlot.HELMET, 0xFFF0A53B.toInt(), 0xFFA66B19.toInt(), 0xFFFFE599.toInt(), defenseBonus = 8),
        ItemDefinition("helm_riot", "Tactical Helmet", "Reinforced composite visor helmet.", ItemCategory.ARMOR, Rarity.EPIC, 1, EquipmentSlot.HELMET, 0xFF333B48.toInt(), 0xFF1D222B.toInt(), 0xFF4BA3C7.toInt(), defenseBonus = 15),
        ItemDefinition("helm_crimson", "Blood Moon Helm", "Legendary armored survival helm.", ItemCategory.ARMOR, Rarity.LEGENDARY, 1, EquipmentSlot.HELMET, 0xFF261D22.toInt(), 0xFF8C1E22.toInt(), 0xFFFF5A5C.toInt(), defenseBonus = 22),
        ItemDefinition("helm_hazmat", "Bio-Dome Hood", "Sealed yellow chemical protection hood.", ItemCategory.ARMOR, Rarity.RARE, 1, EquipmentSlot.HELMET, 0xFFD4A024.toInt(), 0xFF7D5D12.toInt(), 0xFF4BA3C7.toInt(), defenseBonus = 11),
        ItemDefinition("helm_ghillie", "Forest Ghillie", "Leafy pixel-camo sniper hood.", ItemCategory.ARMOR, Rarity.EPIC, 1, EquipmentSlot.HELMET, 0xFF355436.toInt(), 0xFF1D301E.toInt(), 0xFF63945E.toInt(), defenseBonus = 13),

        // --- MASKS ---
        ItemDefinition("mask_bandana", "Crimson Bandana", "Dust scarf worn over the lower face.", ItemCategory.CLOTHING, Rarity.COMMON, 1, EquipmentSlot.MASK, 0xFFB82B2E.toInt(), 0xFF6B1618.toInt(), 0xFFFF6E70.toInt(), defenseBonus = 1, cosmeticDefault = true),
        ItemDefinition("mask_gas", "Respirator Mask", "Twin-filter industrial gas mask.", ItemCategory.ARMOR, Rarity.RARE, 1, EquipmentSlot.MASK, 0xFF39424B.toInt(), 0xFF1E2429.toInt(), 0xFFD9383A.toInt(), defenseBonus = 6),
        ItemDefinition("mask_visor", "Neon Recon Mask", "Full-face armored night visor.", ItemCategory.ARMOR, Rarity.EPIC, 1, EquipmentSlot.MASK, 0xFF222833.toInt(), 0xFF11151B.toInt(), 0xFF4BA3C7.toInt(), defenseBonus = 9),
        ItemDefinition("mask_skull", "Bone Guard", "Intimidating pixel-carved dust mask.", ItemCategory.CLOTHING, Rarity.RARE, 1, EquipmentSlot.MASK, 0xFF22252B.toInt(), 0xFF121417.toInt(), 0xFFE6E9EE.toInt(), defenseBonus = 4),
        ItemDefinition("mask_goggles", "Amber Goggles", "Protective dust goggles with tinted lens.", ItemCategory.CLOTHING, Rarity.UNCOMMON, 1, EquipmentSlot.MASK, 0xFF4A3D31.toInt(), 0xFF261E18.toInt(), 0xFFF0A53B.toInt(), defenseBonus = 3, cosmeticDefault = true),

        // --- SHIRTS ---
        ItemDefinition("shirt_slate", "Ash Tee", "Durable everyday survivor t-shirt.", ItemCategory.CLOTHING, Rarity.COMMON, 1, EquipmentSlot.SHIRT, 0xFF687487.toInt(), 0xFF414A58.toInt(), 0xFF9AA7B8.toInt(), defenseBonus = 1, cosmeticDefault = true),
        ItemDefinition("shirt_olive", "Moss Henley", "Forest-toned cotton long sleeve.", ItemCategory.CLOTHING, Rarity.COMMON, 1, EquipmentSlot.SHIRT, 0xFF536E4E.toInt(), 0xFF32442F.toInt(), 0xFF8FA889.toInt(), defenseBonus = 2, cosmeticDefault = true),
        ItemDefinition("shirt_crimson", "Signal Jersey", "Bold crimson camp runner shirt.", ItemCategory.CLOTHING, Rarity.UNCOMMON, 1, EquipmentSlot.SHIRT, 0xFFA62C30.toInt(), 0xFF661A1D.toInt(), 0xFFF2D49B.toInt(), defenseBonus = 3, cosmeticDefault = true),
        ItemDefinition("shirt_flannel", "Lumber Flannel", "Checkered crimson-charcoal cabin shirt.", ItemCategory.CLOTHING, Rarity.COMMON, 1, EquipmentSlot.SHIRT, 0xFF7D2E2E.toInt(), 0xFF2E1E1E.toInt(), 0xFFD99B66.toInt(), defenseBonus = 2, cosmeticDefault = true),
        ItemDefinition("shirt_tactical", "Stealth Base Layer", "Compression navy survivor shirt.", ItemCategory.CLOTHING, Rarity.UNCOMMON, 1, EquipmentSlot.SHIRT, 0xFF2A3B4C.toInt(), 0xFF17222B.toInt(), 0xFF4BA3C7.toInt(), defenseBonus = 4),

        // --- JACKETS ---
        ItemDefinition("jacket_field", "Field Jacket", "Patched canvas jacket with deep pockets.", ItemCategory.CLOTHING, Rarity.COMMON, 1, EquipmentSlot.JACKET, 0xFF5D5343.toInt(), 0xFF3A3227.toInt(), 0xFF9E8E72.toInt(), defenseBonus = 4, cosmeticDefault = true),
        ItemDefinition("jacket_ranger", "Ranger Trench", "Weatherproof dark forest scout coat.", ItemCategory.CLOTHING, Rarity.RARE, 1, EquipmentSlot.JACKET, 0xFF32453A.toInt(), 0xFF1D2922.toInt(), 0xFF709C80.toInt(), defenseBonus = 8),
        ItemDefinition("jacket_nomad", "Crimson Nomad Coat", "Reinforced leather duster with red trim.", ItemCategory.CLOTHING, Rarity.EPIC, 1, EquipmentSlot.JACKET, 0xFF282328.toInt(), 0xFF141114.toInt(), 0xFFD9383A.toInt(), defenseBonus = 12),
        ItemDefinition("jacket_parka", "Arctic Parka", "Insulated slate-blue expedition jacket.", ItemCategory.CLOTHING, Rarity.RARE, 1, EquipmentSlot.JACKET, 0xFF3D566E.toInt(), 0xFF233240.toInt(), 0xFFE6EDF5.toInt(), defenseBonus = 9),
        ItemDefinition("jacket_hazmat", "Hazard Coat", "Bright yellow waterproof containment coat.", ItemCategory.ARMOR, Rarity.RARE, 1, EquipmentSlot.JACKET, 0xFFC99824.toInt(), 0xFF785A14.toInt(), 0xFF262A30.toInt(), defenseBonus = 10),
        ItemDefinition("jacket_bomber", "Iron Bomber", "Heavy dark leather pilot jacket.", ItemCategory.CLOTHING, Rarity.UNCOMMON, 1, EquipmentSlot.JACKET, 0xFF4A3528.toInt(), 0xFF2B1E17.toInt(), 0xFFD9B382.toInt(), defenseBonus = 6, cosmeticDefault = true),

        // --- ARMOR ---
        ItemDefinition("armor_padded", "Stitched Vest", "Light padded canvas armor vest.", ItemCategory.ARMOR, Rarity.UNCOMMON, 1, EquipmentSlot.ARMOR, 0xFF696152.toInt(), 0xFF423C32.toInt(), 0xFFB0A694.toInt(), defenseBonus = 10),
        ItemDefinition("armor_scrap", "Scrap Plate Rig", "Riveted steel plates over webbing.", ItemCategory.ARMOR, Rarity.RARE, 1, EquipmentSlot.ARMOR, 0xFF586573.toInt(), 0xFF2F3740.toInt(), 0xFFF0A53B.toInt(), defenseBonus = 18),
        ItemDefinition("armor_vanguard", "Vanguard Aegis", "Heavy military composite body armor.", ItemCategory.ARMOR, Rarity.LEGENDARY, 1, EquipmentSlot.ARMOR, 0xFF2C313C.toInt(), 0xFF181C24.toInt(), 0xFFD9383A.toInt(), defenseBonus = 28),
        ItemDefinition("armor_sheriff", "Sheriff Carrier", "Tan ballistic vest with brass badge.", ItemCategory.ARMOR, Rarity.EPIC, 1, EquipmentSlot.ARMOR, 0xFF7A6345.toInt(), 0xFF453726.toInt(), 0xFFF0A53B.toInt(), defenseBonus = 21),
        ItemDefinition("armor_ghillie", "Moss Webbing", "Camouflaged sniper chest rig.", ItemCategory.ARMOR, Rarity.RARE, 1, EquipmentSlot.ARMOR, 0xFF334D34.toInt(), 0xFF1B2B1B.toInt(), 0xFF6F9E6B.toInt(), defenseBonus = 14),

        // --- PANTS ---
        ItemDefinition("pants_cargo", "Cargo Trousers", "Ripstop utility pants with side pouches.", ItemCategory.CLOTHING, Rarity.COMMON, 1, EquipmentSlot.PANTS, 0xFF3E4552.toInt(), 0xFF252A33.toInt(), 0xFF69748A.toInt(), defenseBonus = 3, cosmeticDefault = true),
        ItemDefinition("pants_olive", "Ranger Cargos", "Camo-ready olive survival pants.", ItemCategory.CLOTHING, Rarity.UNCOMMON, 1, EquipmentSlot.PANTS, 0xFF445240.toInt(), 0xFF283325.toInt(), 0xFF708268.toInt(), defenseBonus = 5, cosmeticDefault = true),
        ItemDefinition("pants_plated", "Armored Greaves", "Reinforced knee-guard tactical pants.", ItemCategory.ARMOR, Rarity.EPIC, 1, EquipmentSlot.PANTS, 0xFF2B303A.toInt(), 0xFF16191F.toInt(), 0xFFD9383A.toInt(), defenseBonus = 10),
        ItemDefinition("pants_denim", "Faded Jeans", "Rugged blue workwear denim.", ItemCategory.CLOTHING, Rarity.COMMON, 1, EquipmentSlot.PANTS, 0xFF39506E.toInt(), 0xFF223145.toInt(), 0xFF8AA4C2.toInt(), defenseBonus = 3, cosmeticDefault = true),
        ItemDefinition("pants_hazmat", "Hazard Trousers", "Yellow protective containment trousers.", ItemCategory.ARMOR, Rarity.RARE, 1, EquipmentSlot.PANTS, 0xFFB88A1F.toInt(), 0xFF6E5211.toInt(), 0xFF2A2E36.toInt(), defenseBonus = 7),

        // --- SHOES ---
        ItemDefinition("shoes_trail", "Trail Boots", "Rugged laced hiking boots.", ItemCategory.CLOTHING, Rarity.COMMON, 1, EquipmentSlot.SHOES, 0xFF5C402C.toInt(), 0xFF362519.toInt(), 0xFF946C4D.toInt(), defenseBonus = 2, cosmeticDefault = true),
        ItemDefinition("shoes_combat", "Steel-Toe Boots", "Heavy tactical boots for city ruins.", ItemCategory.ARMOR, Rarity.RARE, 1, EquipmentSlot.SHOES, 0xFF2B2F36.toInt(), 0xFF16181C.toInt(), 0xFF6D7685.toInt(), defenseBonus = 6),
        ItemDefinition("shoes_winter", "Arctic Mukluks", "Fur-trimmed insulated winter boots.", ItemCategory.CLOTHING, Rarity.UNCOMMON, 1, EquipmentSlot.SHOES, 0xFF474E59.toInt(), 0xFF292D36.toInt(), 0xFFD9CFC1.toInt(), defenseBonus = 4, cosmeticDefault = true),
        ItemDefinition("shoes_crimson", "Runner Kicks", "Lightweight crimson sprint boots.", ItemCategory.CLOTHING, Rarity.RARE, 1, EquipmentSlot.SHOES, 0xFF8F2426.toInt(), 0xFF4D1213.toInt(), 0xFFE6EDF5.toInt(), defenseBonus = 5),

        // --- BACKPACKS ---
        ItemDefinition("pack_scout", "Scout Pack", "Compact canvas daypack.", ItemCategory.BACKPACK, Rarity.COMMON, 1, EquipmentSlot.BACKPACK, 0xFF6E5B43.toInt(), 0xFF423626.toInt(), 0xFFB09672.toInt(), extraSlots = 6, cosmeticDefault = true),
        ItemDefinition("pack_expedition", "Expedition Rucksack", "Multi-strap mountain survival pack.", ItemCategory.BACKPACK, Rarity.RARE, 1, EquipmentSlot.BACKPACK, 0xFF3B5749.toInt(), 0xFF203028.toInt(), 0xFFF0A53B.toInt(), extraSlots = 12),
        ItemDefinition("pack_blackops", "Vanguard Rig Pack", "Hard-shell legendary tactical pack.", ItemCategory.BACKPACK, Rarity.LEGENDARY, 1, EquipmentSlot.BACKPACK, 0xFF232730.toInt(), 0xFF111419.toInt(), 0xFFD9383A.toInt(), extraSlots = 18),
        ItemDefinition("pack_medic", "Trauma Pack", "Crimson field medic backpack with white cross.", ItemCategory.BACKPACK, Rarity.EPIC, 1, EquipmentSlot.BACKPACK, 0xFF9E2628.toInt(), 0xFF5C1517.toInt(), 0xFFF2F5F9.toInt(), extraSlots = 15),

        // --- ACCESSORIES ---
        ItemDefinition("acc_lantern", "Belt Lantern", "Warm amber glow clipped to your hip.", ItemCategory.CLOTHING, Rarity.UNCOMMON, 1, EquipmentSlot.ACCESSORY, 0xFFF0A53B.toInt(), 0xFF5C4B33.toInt(), 0xFFFFE599.toInt(), defenseBonus = 1, cosmeticDefault = true),
        ItemDefinition("acc_radio", "Squad Radio", "Compact chest transceiver unit.", ItemCategory.CLOTHING, Rarity.RARE, 1, EquipmentSlot.ACCESSORY, 0xFF3C4452.toInt(), 0xFF1D222A.toInt(), 0xFF4CA66E.toInt(), defenseBonus = 2),
        ItemDefinition("acc_cape", "Ember Cloak", "Weathered survivor mantle with crimson clasp.", ItemCategory.CLOTHING, Rarity.LEGENDARY, 1, EquipmentSlot.ACCESSORY, 0xFF7D1F22.toInt(), 0xFF3D0E10.toInt(), 0xFFF0A53B.toInt(), defenseBonus = 5),
        ItemDefinition("acc_scarf", "Storm Scarf", "Wrapped grey-amber neck scarf.", ItemCategory.CLOTHING, Rarity.UNCOMMON, 1, EquipmentSlot.ACCESSORY, 0xFF586170.toInt(), 0xFF313640.toInt(), 0xFFF0A53B.toInt(), defenseBonus = 2, cosmeticDefault = true),

        // --- BASE BUILDING PARTS ---
        ItemDefinition("base_wood_floor", "Wood Floor", "Walkable timber foundation tile.", ItemCategory.BASE_PART, Rarity.COMMON, 20, primaryColor = 0xFF8B6239.toInt(), secondaryColor = 0xFF573B20.toInt(), accentColor = 0xFFB58654.toInt()),
        ItemDefinition("base_wood_wall", "Wood Wall", "Solid timber shelter wall.", ItemCategory.BASE_PART, Rarity.COMMON, 20, primaryColor = 0xFF754E2A.toInt(), secondaryColor = 0xFF472F18.toInt(), accentColor = 0xFFA37345.toInt()),
        ItemDefinition("base_wood_door", "Wood Door", "Lockable base door you can toggle open.", ItemCategory.BASE_PART, Rarity.COMMON, 10, primaryColor = 0xFF966335.toInt(), secondaryColor = 0xFF4A2E16.toInt(), accentColor = 0xFFF0A53B.toInt()),
        ItemDefinition("base_wood_window", "Wood Window", "Fortified lookout window wall.", ItemCategory.BASE_PART, Rarity.COMMON, 10, primaryColor = 0xFF7A532F.toInt(), secondaryColor = 0xFF4BA3C7.toInt(), accentColor = 0xFFAD7D50.toInt()),
        ItemDefinition("base_metal_wall", "Metal Wall", "Heavy reinforced base wall.", ItemCategory.BASE_PART, Rarity.RARE, 20, primaryColor = 0xFF607080.toInt(), secondaryColor = 0xFF313B45.toInt(), accentColor = 0xFFA8BACB.toInt()),
        ItemDefinition("base_storage_crate", "Storage Crate", "Personal base stash container.", ItemCategory.BASE_PART, Rarity.UNCOMMON, 5, primaryColor = 0xFF825D34.toInt(), secondaryColor = 0xFF47311A.toInt(), accentColor = 0xFF7B8E9F.toInt()),
        ItemDefinition("base_campfire", "Campfire", "Warm glowing fire for night visibility.", ItemCategory.BASE_PART, Rarity.COMMON, 5, primaryColor = 0xFFF0A53B.toInt(), secondaryColor = 0xFF5C4B3B.toInt(), accentColor = 0xFFFF5A5C.toInt()),
        ItemDefinition("base_workbench", "Workbench", "Base crafting bench.", ItemCategory.BASE_PART, Rarity.UNCOMMON, 5, primaryColor = 0xFF704B2D.toInt(), secondaryColor = 0xFF3B434F.toInt(), accentColor = 0xFFB07F54.toInt()),
        ItemDefinition("base_torch", "Torch Post", "Standing lantern lighting your base.", ItemCategory.BASE_PART, Rarity.COMMON, 10, primaryColor = 0xFF6E4B2B.toInt(), secondaryColor = 0xFF3B2816.toInt(), accentColor = 0xFFF0A53B.toInt())
    )

    val byId: Map<String, ItemDefinition> = all.associateBy { it.id }

    fun get(id: String?): ItemDefinition? = if (id == null) null else byId[id]

    val defaultUnlockedCosmetics: List<String> =
        all.filter { it.cosmeticDefault }.map { it.id }

    val wearableItems: List<ItemDefinition> =
        all.filter { it.slot != null && it.slot != EquipmentSlot.WEAPON }
}
