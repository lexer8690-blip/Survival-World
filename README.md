# SURVIVAL WORLD

**SURVIVAL WORLD** is a landscape (16:9) multiplayer pixel-art top-down survival game built for Android with **Kotlin**, **Jetpack Compose**, and **Firebase (Firestore + Google Sign-In)**.

## Core Features
- **Detailed Pixel-Art Rendering**: Custom procedural pixel-art sprite renderer (`PixelArtSprites.kt`) with 4-direction animated characters (`FRONT`, `BACK`, `LEFT`, `RIGHT`), layered clothing/armor/weapon rendering, 4 distinct zombie types (`SHAMBLER`, `RUNNER`, `BRUTE`, `STALKER`), and unique icons for 50+ items.
- **Large Open World & Chunk Streaming**: 160×160 tile world (100 chunks of 16×16 tiles) with dynamic loading/unloading based on player position and graphics quality mode. Includes forests, villages, abandoned city, warehouses, industrial zone, shops, gas station, military outpost, roads, river, and bridges.
- **Enterable Buildings & Interiors**: 14 landmark buildings covering 6 distinct interior archetypes (`HOUSE`, `SHOP`, `WAREHOUSE`, `GAS_STATION`, `MILITARY`, `APARTMENT`) with furniture, lootable containers, and interior zombies.
- **Synchronized Day/Night Cycle**: Deterministic UTC epoch-driven cycle (`MORNING`, `DAY`, `EVENING`, `NIGHT`) with gradual lighting overlay, street lamps, and directional character flashlight cone.
- **4-Direction Wardrobe & Full Inventory/Crafting**: Preview all 4 directions simultaneously, filter by slot, `EQUIP`/`UNEQUIP`/`PREVIEW`, stack/swap/sort inventory, craft 23 recipes (tools, weapons, armor, medical items, base pieces), and build ownership-protected base structures.
- **Death & Full Loot Drop**: On death, all carried items and equipped gear drop into a world loot bag visible to all players with atomic one-time Firestore claim transactions. Account data, friends, messages, and unlocked cosmetics remain safe.
- **Online Multiplayer & Social**:
  - Live world sync (positions, directions, animations, loadouts, base structures, loot bags).
  - **Play With Friends** private lobbies with 6-character code, shareable `survivalworld://join?code=XXXXXX` deep link, and host approve/decline queue.
  - **Friends** directory search by nickname/ID, friend requests, accept/remove, online/in-game/offline status.
  - **Direct Messages** real-time conversations with unread counts and history.
  - **Notifications** feed with unread badge and quick lobby join.
- **6 Languages (No Russian)**: English (default), Українська, Polski, Deutsch, Español, Français.

## Controls
- **Touch (Android)**: Left virtual joystick for movement, right action buttons (`ATK`, `USE`, `RUN`, `RLD`, `BUILD`, `BAG`, `MENU`).
- **Keyboard (PC / Emulator / DeX)**: `WASD` movement, `Shift` sprint, `F`/`E` interact, `Space` attack/gather, `R` reload.

## Architecture
- `app/src/main/java/com/example/game/` — Models (`GameModels.kt`, `ItemCatalog.kt`, `CraftingCatalog.kt`), procedural pixel-art engine (`PixelArtSprites.kt`), and chunk/interior/clock engine (`WorldChunkEngine.kt`).
- `app/src/main/java/com/example/data/` — Firestore DTOs (`FirestoreModels.kt`) and repository (`SurvivalRepository.kt`).
- `app/src/main/java/com/example/auth/` — Google Sign-In via Jetpack Credential Manager (`AuthHelper.kt`, `AuthScreen.kt`).
- `app/src/main/java/com/example/viewmodel/` — `SurvivalViewModel.kt` managing simulation ticks, combat, crafting, building, social streams, and persistence.
- `app/src/main/java/com/example/ui/` — Theme (`Color.kt`, `Type.kt`, `Theme.kt`) and screens (`MainMenuScreen`, `GamePlayScreen`, `WardrobeScreen`, `InventoryCraftingScreen`, `SocialScreens`).
- `firestore.rules`, `firebase-blueprint.json`, `firestore.test.js` — Zero-trust Firestore security rules and local emulator rule tests.

## Local Build & Tests
```bash
./gradlew :app:testDebugUnitTest
FIRESTORE_EMULATOR_HOST="127.0.0.1:8085" node --test firestore.test.js
```

## Backend Note
This Android project uses **Firebase Firestore Enterprise Edition** and **Google Sign-In via Credential Manager** (as provisioned in this environment). See `DEPLOYMENT.md` for optional Email/Password Auth enablement, Firestore composite index guidance, and notes on running an external dedicated Colyseus server if desired in the future.
