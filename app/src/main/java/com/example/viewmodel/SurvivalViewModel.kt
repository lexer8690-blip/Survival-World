package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.AppLanguage
import com.example.data.ChatMessageDoc
import com.example.data.ConversationDoc
import com.example.data.FriendDoc
import com.example.data.LobbyDoc
import com.example.data.NotificationDoc
import com.example.data.PlayerDirectoryDoc
import com.example.data.SurvivalRepository
import com.example.data.WorldBasePieceDoc
import com.example.data.WorldDeathBagDoc
import com.example.data.WorldPlayerDoc
import com.example.game.engine.ActiveZombie
import com.example.game.engine.ArcadeFx
import com.example.game.engine.BuildingPortal
import com.example.game.engine.InteriorFurniture
import com.example.game.engine.InteriorMap
import com.example.game.engine.ParticleKind
import com.example.game.engine.PixelParticle
import com.example.game.engine.SoundEngine
import com.example.game.engine.WORLD_CENTER
import com.example.game.engine.WORLD_TILES
import com.example.game.engine.WorldChunkEngine
import com.example.game.engine.WorldClockState
import com.example.game.model.AnimState
import com.example.game.model.BuildingPieceType
import com.example.game.model.CharacterLoadout
import com.example.game.model.CraftingCatalog
import com.example.game.model.CraftingRecipe
import com.example.game.model.Direction
import com.example.game.model.EquipmentSlot
import com.example.game.model.InventoryStack
import com.example.game.model.ItemCatalog
import com.example.game.model.ItemCategory
import com.example.game.model.WeaponStyle
import com.example.game.model.WorldObjectType
import com.example.game.model.ZombieBehavior
import com.example.game.model.ZombieType
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

enum class AppScreen {
    MENU,
    GAME,
    WARDROBE,
    INVENTORY,
    FRIENDS,
    MESSAGES,
    PROFILE,
    SETTINGS
}

enum class QualityMode(val key: String) {
    ULTRA("ultra"),
    HIGH("high"),
    BALANCED("balanced"),
    LOW("low");

    companion object {
        fun fromKey(key: String?): QualityMode =
            entries.firstOrNull { it.key == key } ?: HIGH
    }
}

private data class PublicSaveSnapshot(
    val posX: Float,
    val posY: Float,
    val direction: Direction,
    val hp: Int,
    val maxHp: Int,
    val hunger: Int,
    val thirst: Int,
    val stamina: Int,
    val kills: Int,
    val daysSurvived: Int,
    val inventory: List<InventoryStack>,
    val loadout: CharacterLoadout,
    val activeInterior: InteriorMap?
)

data class SurvivalUiState(
    val initialized: Boolean = false,
    val loading: Boolean = true,
    val errorMessage: String? = null,
    val toastMessage: String? = null,
    val screen: AppScreen = AppScreen.MENU,
    val language: AppLanguage = AppLanguage.EN,
    val qualityMode: QualityMode = QualityMode.HIGH,
    val worldId: String = "global_main",
    val worldSeed: Int = 202607,
    val epochOriginMs: Long = 1767000000000L,

    // Account & Profile
    val userId: String = "",
    val email: String = "",
    val nickname: String = "Survivor",
    val playerCode: String = "SW-000000",
    val bio: String = "",

    // Player live stats & state
    val posX: Float = WORLD_CENTER + 0.5f,
    val posY: Float = WORLD_CENTER + 0.5f,
    val direction: Direction = Direction.FRONT,
    val animState: AnimState = AnimState.IDLE,
    val hp: Int = 100,
    val maxHp: Int = 100,
    val hunger: Int = 96,
    val thirst: Int = 96,
    val stamina: Int = 100,
    val kills: Int = 0,
    val daysSurvived: Int = 1,
    val ammoInMag: Int = 10,
    val reloading: Boolean = false,
    val hurtFlash: Boolean = false,
    val isDead: Boolean = false,
    val zoneName: String = "Crossroads Camp",
    val activeChunks: Int = 0,
    val animTick: Int = 0,
    val isPaused: Boolean = false,
    val isPrivateLobby: Boolean = false,
    val selectedHotbarSlot: Int = 0,
    val musicEnabled: Boolean = true,
    val sfxEnabled: Boolean = true,
    val vitalsExpanded: Boolean = true,

    // Inventory & Wardrobe
    val inventory: List<InventoryStack> = emptyList(),
    val loadout: CharacterLoadout = CharacterLoadout(),
    val unlockedCosmetics: List<String> = ItemCatalog.defaultUnlockedCosmetics,
    val selectedBuildPiece: BuildingPieceType? = null,
    val buildMode: Boolean = false,

    // Interior
    val activeInterior: InteriorMap? = null,
    val nearbyPrompt: String? = null,

    // World Clock
    val clock: WorldClockState = WorldChunkEngine.computeWorldClock(1767000000000L),

    // Live multiplayer & social
    val remotePlayers: List<WorldPlayerDoc> = emptyList(),
    val basePieces: List<WorldBasePieceDoc> = emptyList(),
    val deathBags: List<WorldDeathBagDoc> = emptyList(),
    val friends: List<FriendDoc> = emptyList(),
    val directory: List<PlayerDirectoryDoc> = emptyList(),
    val searchResults: List<PlayerDirectoryDoc> = emptyList(),
    val notifications: List<NotificationDoc> = emptyList(),
    val conversations: List<ConversationDoc> = emptyList(),
    val activeChatPartner: PlayerDirectoryDoc? = null,
    val activeMessages: List<ChatMessageDoc> = emptyList(),
    val activeLobby: LobbyDoc? = null,
    val showLobbyDialog: Boolean = false,
    val showNotificationsSheet: Boolean = false,
    val screenStack: List<AppScreen> = emptyList()
) {
    val totalDefense: Int
        get() = loadout.allEquippedItemIds().sumOf { ItemCatalog.get(it)?.defenseBonus ?: 0 }

    val totalPower: Int
        get() = (ItemCatalog.get(loadout.weapon)?.powerBonus ?: 8)

    val maxInventorySlots: Int
        get() = 20 + (ItemCatalog.get(loadout.backpack)?.extraSlots ?: 0)

    val unreadNotificationsCount: Int
        get() = notifications.count { !it.readState }

    val unreadMessagesCount: Int
        get() = conversations.filter { it.unreadByUid == userId }.sumOf { it.unreadCount.toInt() }
}

class SurvivalViewModel(
    private val repository: SurvivalRepository,
    private val currentUserId: String,
    private val userDisplayName: String,
    private val userEmail: String
) : ViewModel() {

    private val _ui = MutableStateFlow(
        SurvivalUiState(
            userId = currentUserId,
            email = userEmail,
            nickname = userDisplayName.ifBlank { "Survivor" }
        )
    )
    val ui: StateFlow<SurvivalUiState> = _ui.asStateFlow()

    var worldEngine = WorldChunkEngine(202607)
        private set

    val zombies = mutableListOf<ActiveZombie>()
    val effects = mutableListOf<ArcadeFx>()
    val particles = mutableListOf<PixelParticle>()
    val soundEngine = SoundEngine()

    private var publicSnapshot: PublicSaveSnapshot? = null

    // Input state updated directly by touch joystick or PC keyboard
    @Volatile var inputMoveX: Float = 0f
    @Volatile var inputMoveY: Float = 0f
    @Volatile var inputSprint: Boolean = false

    private var simTime = 0f
    private var syncAccum = 0f
    private var saveAccum = 0f
    private var survivalAccum = 0f
    private var actionCooldown = 0f
    private var actionAnimTimer = 0f
    private var shootAnimTimer = 0f
    private var hurtTimer = 0f
    private var reloadTimer = 0f
    private var lastSyncedPosX = -1f
    private var lastSyncedPosY = -1f
    private var lastHour = -1
    private var toastTimer = 0f
    private var frameCounter = 0

    private var worldJobs = mutableListOf<Job>()
    private var chatJob: Job? = null
    private var lobbyJob: Job? = null

    init {
        soundEngine.startMusic()
        bootstrap()
    }

    private fun handleStreamError(tag: String, error: Throwable) {
        val fsError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (fsError == null && error is CancellationException) throw error
        Log.w("SurvivalVM", "$tag error", fsError ?: error)
        _ui.update { it.copy(errorMessage = (fsError ?: error).localizedMessage ?: "Sync error") }
    }

    private fun bootstrap() {
        viewModelScope.launch {
            val res = repository.ensureUserInitialized(userDisplayName, userEmail)
            res.onSuccess { (dir, save) ->
                val lang = AppLanguage.fromCode(save.languageCode)
                val qual = QualityMode.fromKey(save.qualityMode)
                val startLoadout = if (save.loadout.isEmpty()) CharacterLoadout() else save.toLoadout()
                val startCosmetics = (save.unlockedCosmetics + ItemCatalog.defaultUnlockedCosmetics).distinct()
                // Migrate old 160x160 spawn coords smoothly into the new 3x 480x480 center
                val rawX = save.posX.toFloat()
                val rawY = save.posY.toFloat()
                val px = if (rawX in 70f..90f && rawY in 70f..90f) WORLD_CENTER + 0.5f else rawX.coerceIn(2f, WORLD_TILES - 2f)
                val py = if (rawX in 70f..90f && rawY in 70f..90f) WORLD_CENTER + 0.5f else rawY.coerceIn(2f, WORLD_TILES - 2f)
                val dirEnum = enumValues<Direction>().firstOrNull { it.name == save.direction } ?: Direction.FRONT

                worldEngine.updateActiveChunks(px.toInt(), py.toInt(), radius = qualityRadius(qual))
                spawnOutdoorZombies(px, py)

                _ui.update {
                    it.copy(
                        initialized = true,
                        loading = false,
                        nickname = dir.nickname,
                        playerCode = dir.playerCode,
                        bio = dir.bio,
                        language = lang,
                        qualityMode = qual,
                        posX = px,
                        posY = py,
                        direction = dirEnum,
                        hp = save.hp.toInt().coerceIn(1, save.maxHp.toInt()),
                        maxHp = save.maxHp.toInt().coerceIn(50, 200),
                        hunger = save.hunger.toInt().coerceIn(0, 100),
                        thirst = save.thirst.toInt().coerceIn(0, 100),
                        stamina = save.stamina.toInt().coerceIn(0, 100),
                        kills = save.kills.toInt(),
                        daysSurvived = save.daysSurvived.toInt().coerceAtLeast(1),
                        inventory = save.toInventoryStacks(),
                        loadout = startLoadout,
                        unlockedCosmetics = startCosmetics,
                        zoneName = worldEngine.getZoneName(px.toInt(), py.toInt()),
                        activeChunks = worldEngine.activeChunkCount
                    )
                }

                startSocialObservers()
                joinWorld("global_main", 202607)
            }.onFailure { err ->
                worldEngine.updateActiveChunks(WORLD_CENTER.toInt(), WORLD_CENTER.toInt(), radius = 2)
                spawnOutdoorZombies(WORLD_CENTER + 0.5f, WORLD_CENTER + 0.5f)
                _ui.update {
                    it.copy(
                        initialized = true,
                        loading = false,
                        errorMessage = err.localizedMessage ?: "Failed to sync profile. Playing with local fallback.",
                        activeChunks = worldEngine.activeChunkCount
                    )
                }
            }
        }
    }

    private fun qualityRadius(q: QualityMode): Int = when (q) {
        QualityMode.ULTRA -> 3
        QualityMode.HIGH -> 2
        QualityMode.BALANCED -> 1
        QualityMode.LOW -> 1
    }

    private fun startSocialObservers() {
        viewModelScope.launch {
            repository.observeFriends()
                .catch { handleStreamError("friends", it) }
                .collect { list -> _ui.update { it.copy(friends = list) } }
        }
        viewModelScope.launch {
            repository.observeDirectory()
                .catch { handleStreamError("directory", it) }
                .collect { list -> _ui.update { it.copy(directory = list) } }
        }
        viewModelScope.launch {
            repository.observeNotifications()
                .catch { handleStreamError("notifications", it) }
                .collect { list -> _ui.update { it.copy(notifications = list) } }
        }
        viewModelScope.launch {
            repository.observeConversations()
                .catch { handleStreamError("conversations", it) }
                .collect { list -> _ui.update { it.copy(conversations = list) } }
        }
    }

    fun joinWorld(worldId: String, seed: Int) {
        worldJobs.forEach { it.cancel() }
        worldJobs.clear()

        if (worldEngine.seed != seed) {
            worldEngine = WorldChunkEngine(seed)
            zombies.clear()
            val s = _ui.value
            worldEngine.updateActiveChunks(s.posX.toInt(), s.posY.toInt(), qualityRadius(s.qualityMode))
            spawnOutdoorZombies(s.posX, s.posY)
        }

        _ui.update { it.copy(worldId = worldId, worldSeed = seed, activeInterior = null) }

        worldJobs += viewModelScope.launch {
            val meta = repository.ensureWorldMeta(worldId, seed.toLong())
            _ui.update {
                it.copy(
                    epochOriginMs = meta.epochOriginMs,
                    clock = WorldChunkEngine.computeWorldClock(meta.epochOriginMs)
                )
            }
        }
        worldJobs += viewModelScope.launch {
            repository.observeWorldPlayers(worldId)
                .catch { handleStreamError("worldPlayers", it) }
                .collect { list ->
                    _ui.update { it.copy(remotePlayers = list.filter { p -> p.userId != currentUserId }) }
                }
        }
        worldJobs += viewModelScope.launch {
            repository.observeBasePieces(worldId)
                .catch { handleStreamError("basePieces", it) }
                .collect { list -> _ui.update { it.copy(basePieces = list) } }
        }
        worldJobs += viewModelScope.launch {
            repository.observeDeathBags(worldId)
                .catch { handleStreamError("deathBags", it) }
                .collect { list -> _ui.update { it.copy(deathBags = list) } }
        }
    }

    // --- NAVIGATION ---
    fun navigateTo(screen: AppScreen) {
        val current = _ui.value.screen
        if (current == screen) return
        _ui.update {
            it.copy(
                screen = screen,
                screenStack = it.screenStack + current,
                showLobbyDialog = false,
                showNotificationsSheet = false
            )
        }
        viewModelScope.launch {
            val status = if (screen == AppScreen.GAME) "in_game" else "online"
            repository.setOnlineStatus(status, _ui.value.worldId)
            if (screen == AppScreen.GAME) {
                pushPlayerSync(active = true)
            } else if (current == AppScreen.GAME) {
                pushPlayerSync(active = false)
                saveProgressNow()
            }
        }
    }

    fun navigateBack() {
        val stack = _ui.value.screenStack
        if (stack.isNotEmpty()) {
            val prev = stack.last()
            val wasGame = _ui.value.screen == AppScreen.GAME
            _ui.update {
                it.copy(
                    screen = prev,
                    screenStack = stack.dropLast(1),
                    buildMode = false
                )
            }
            if (wasGame && prev != AppScreen.GAME) {
                viewModelScope.launch {
                    pushPlayerSync(active = false)
                    repository.setOnlineStatus("online", _ui.value.worldId)
                    saveProgressNow()
                }
            }
        } else {
            _ui.update { it.copy(screen = AppScreen.MENU) }
        }
    }

    fun toggleLobbyDialog(show: Boolean) {
        _ui.update { it.copy(showLobbyDialog = show) }
    }

    fun toggleNotificationsSheet(show: Boolean) {
        _ui.update { it.copy(showNotificationsSheet = show) }
    }

    fun showToast(msg: String) {
        _ui.update { it.copy(toastMessage = msg) }
        toastTimer = 2.6f
    }

    fun clearError() {
        _ui.update { it.copy(errorMessage = null) }
    }

    // --- ZOMBIE SPAWNING ---
    private fun spawnOutdoorZombies(aroundX: Float, aroundY: Float) {
        if (zombies.count { it.interiorId.isEmpty() } >= 18) return
        val maxTotal = when (_ui.value.qualityMode) {
            QualityMode.ULTRA -> 24
            QualityMode.HIGH -> 18
            QualityMode.BALANCED -> 13
            QualityMode.LOW -> 9
        }
        val spawnPoints = listOf(
            // Scaled across the huge 480x480 open world (outer ring around camp + POIs)
            Pair(226f, 224f), Pair(254f, 224f), Pair(224f, 256f), Pair(256f, 254f),
            Pair(232f, 212f), Pair(248f, 212f), Pair(218f, 240f), Pair(264f, 240f),
            Pair(320f, 112f), Pair(358f, 118f), Pair(385f, 145f), Pair(338f, 96f),
            Pair(92f, 218f), Pair(118f, 224f), Pair(328f, 348f), Pair(378f, 368f),
            Pair(226f, 96f), Pair(254f, 96f), Pair(184f, 316f), Pair(202f, 304f),
            Pair(290f, 290f), Pair(210f, 260f), Pair(270f, 260f), Pair(140f, 240f)
        )
        for ((i, pt) in spawnPoints.withIndex()) {
            if (zombies.count { it.interiorId.isEmpty() } >= maxTotal) break
            val id = "z_out_$i"
            if (zombies.any { it.id == id }) continue
            val d = hypot(pt.first - aroundX, pt.second - aroundY)
            if (d < 8f) continue
            val type = when {
                pt.second < 120f -> if (i % 2 == 0) ZombieType.BRUTE else ZombieType.STALKER
                pt.first > 290f && pt.second < 190f -> if (i % 2 == 0) ZombieType.RUNNER else ZombieType.SHAMBLER
                pt.first > 290f && pt.second > 280f -> if (i % 3 == 0) ZombieType.BRUTE else ZombieType.SHAMBLER
                else -> ZombieType.SHAMBLER
            }
            zombies.add(ActiveZombie(id, type, pt.first, pt.second, pt.first, pt.second))
        }
    }

    private fun ensureInteriorZombies(interior: InteriorMap) {
        if (zombies.any { it.interiorId == interior.id }) return
        val count = when (interior.type) {
            com.example.game.model.InteriorType.MILITARY -> 2
            com.example.game.model.InteriorType.WAREHOUSE -> 2
            com.example.game.model.InteriorType.APARTMENT -> 2
            com.example.game.model.InteriorType.SHOP -> 1
            com.example.game.model.InteriorType.GAS_STATION -> 1
            com.example.game.model.InteriorType.HOUSE -> 0
        }
        repeat(count) { i ->
            val zType = if (interior.type == com.example.game.model.InteriorType.MILITARY) ZombieType.STALKER else ZombieType.SHAMBLER
            val zx = 4f + i * 7f
            val zy = 4.5f
            zombies.add(
                ActiveZombie(
                    id = "z_int_${interior.id}_$i",
                    type = zType,
                    x = zx,
                    y = zy,
                    homeX = zx,
                    homeY = zy,
                    interiorId = interior.id
                )
            )
        }
    }

    // --- MAIN GAME TICK ---
    fun tick(dtRaw: Float) {
        val dt = dtRaw.coerceIn(0.001f, 0.05f)
        simTime += dt
        frameCounter++

        if (toastTimer > 0f) {
            toastTimer -= dt
            if (toastTimer <= 0f) _ui.update { it.copy(toastMessage = null) }
        }

        val s = _ui.value

        // Always update synchronized server clock even in menu
        val clock = WorldChunkEngine.computeWorldClock(s.epochOriginMs)
        if (clock.hour != lastHour) {
            if (lastHour == 23 && clock.hour == 0) {
                _ui.update { it.copy(daysSurvived = it.daysSurvived + 1) }
            }
            lastHour = clock.hour
        }

        if (s.screen != AppScreen.GAME) {
            if (frameCounter % 4 == 0) {
                _ui.update { it.copy(clock = clock, animTick = it.animTick + 1) }
            }
            return
        }

        // Smart Pause: freeze world ONLY when nobody else is active on the server!
        if (s.isPaused && s.remotePlayers.isEmpty()) {
            _ui.update { it.copy(clock = clock) }
            return
        }

        if (s.isDead) {
            updateParticles(dt)
            _ui.update { it.copy(clock = clock, animTick = it.animTick + 1) }
            return
        }

        if (actionCooldown > 0f) actionCooldown -= dt
        if (actionAnimTimer > 0f) actionAnimTimer -= dt
        if (shootAnimTimer > 0f) shootAnimTimer -= dt
        if (hurtTimer > 0f) hurtTimer -= dt
        if (reloadTimer > 0f) {
            reloadTimer -= dt
            if (reloadTimer <= 0f) finishReload()
        }

        // Player Movement & Direction (frozen locally while pause panel open)
        val mx = if (s.isPaused) 0f else inputMoveX
        val my = if (s.isPaused) 0f else inputMoveY
        val mag = hypot(mx, my)
        var nx = s.posX
        var ny = s.posY
        var ndir = s.direction
        var stamina = s.stamina
        val isSprinting = inputSprint && mag > 0.2f && stamina > 5 && !s.isPaused

        if (mag > 0.08f) {
            val len = if (mag > 1f) mag else 1f
            val dx = mx / len
            val dy = my / len
            val speed = if (isSprinting) 6.3f else 4.1f
            val targetX = nx + dx * speed * dt
            val targetY = ny + dy * speed * dt

            if (canStandAt(targetX, ny, s.activeInterior, s.basePieces)) nx = targetX
            if (canStandAt(nx, targetY, s.activeInterior, s.basePieces)) ny = targetY

            ndir = if (abs(dx) > abs(dy)) {
                if (dx < 0) Direction.LEFT else Direction.RIGHT
            } else {
                if (dy < 0) Direction.BACK else Direction.FRONT
            }
            // ULTRA mode dust puffs when running
            if (s.qualityMode == QualityMode.ULTRA && isSprinting && frameCounter % 5 == 0) {
                particles.add(
                    PixelParticle(
                        x = nx - dx * 0.2f + Random.nextFloat() * 0.2f - 0.1f,
                        y = ny + 0.1f,
                        z = 0.05f,
                        vx = -dx * 0.4f,
                        vy = -dy * 0.4f,
                        vz = 0.6f,
                        sizePx = 0.1f,
                        color = 0xFFB8A98E.toInt(),
                        life = 0.45f,
                        maxLife = 0.45f,
                        kind = ParticleKind.DUST,
                        interiorId = s.activeInterior?.id ?: ""
                    )
                )
            }
        }

        val animState = when {
            hurtTimer > 0f -> AnimState.HURT
            s.reloading -> AnimState.RELOAD
            shootAnimTimer > 0f -> AnimState.SHOOT
            actionAnimTimer > 0f -> AnimState.USE_ITEM
            mag > 0.08f && isSprinting -> AnimState.RUN
            mag > 0.08f -> AnimState.WALK
            else -> AnimState.IDLE
        }

        // Survival drain & stamina regen
        survivalAccum += dt
        var hunger = s.hunger
        var thirst = s.thirst
        var hp = s.hp
        if (isSprinting && frameCounter % 8 == 0) stamina = (stamina - 2).coerceAtLeast(0)
        if (!isSprinting && frameCounter % 6 == 0) stamina = (stamina + 2).coerceAtMost(100)

        if (survivalAccum >= 9f) {
            survivalAccum = 0f
            hunger = (hunger - 1).coerceAtLeast(0)
            thirst = (thirst - 1).coerceAtLeast(0)
            if (hunger == 0 || thirst == 0) hp = (hp - 2).coerceAtLeast(0)
        }

        // Chunk loading/unloading dynamically when outdoors
        if (s.activeInterior == null) {
            worldEngine.updateActiveChunks(nx.toInt(), ny.toInt(), qualityRadius(s.qualityMode))
            if (frameCounter % 180 == 0) spawnOutdoorZombies(nx, ny)
        }

        // Update active zombies inside current realm (outdoor or matching interior)
        val currentInteriorId = s.activeInterior?.id ?: ""
        val defBonus = s.totalDefense
        val isNightBoost = if (clock.phase == com.example.game.model.TimePhase.NIGHT) 1.25f else 1f

        val zIter = zombies.iterator()
        while (zIter.hasNext()) {
            val z = zIter.next()
            if (z.interiorId != currentInteriorId) continue
            if (z.hurtTimer > 0f) z.hurtTimer -= dt
            if (z.attackCooldown > 0f) z.attackCooldown -= dt

            val dToPlayer = hypot(nx - z.x, ny - z.y)
            val aggro = z.type.aggroRange * isNightBoost

            z.behavior = when {
                dToPlayer < 1.15f -> ZombieBehavior.ATTACK
                dToPlayer < aggro -> ZombieBehavior.CHASE
                hypot(z.x - z.homeX, z.y - z.homeY) > 14f -> ZombieBehavior.RETURN
                else -> ZombieBehavior.WANDER
            }

            when (z.behavior) {
                ZombieBehavior.CHASE -> {
                    val ang = atan2(ny - z.y, nx - z.x)
                    val tx = z.x + cos(ang) * z.type.speed * dt
                    val ty = z.y + sin(ang) * z.type.speed * dt
                    if (canStandAt(tx, z.y, s.activeInterior, s.basePieces)) z.x = tx
                    if (canStandAt(z.x, ty, s.activeInterior, s.basePieces)) z.y = ty
                    z.dir = if (abs(cos(ang)) > abs(sin(ang))) {
                        if (cos(ang) < 0) Direction.LEFT else Direction.RIGHT
                    } else {
                        if (sin(ang) < 0) Direction.BACK else Direction.FRONT
                    }
                }
                ZombieBehavior.ATTACK -> {
                    if (z.attackCooldown <= 0f) {
                        z.attackCooldown = 1.15f
                        val mitigated = (z.type.damage - defBonus / 4).coerceAtLeast(2)
                        hp = (hp - mitigated).coerceAtLeast(0)
                        hurtTimer = 0.25f
                        effects.add(ArcadeFx(nx, ny - 0.6f, 0xFFFF5A5C.toInt(), 0.55f, 0.55f, "-$mitigated"))
                    }
                }
                ZombieBehavior.RETURN -> {
                    val ang = atan2(z.homeY - z.y, z.homeX - z.x)
                    z.x += cos(ang) * z.type.speed * 0.7f * dt
                    z.y += sin(ang) * z.type.speed * 0.7f * dt
                }
                ZombieBehavior.WANDER -> {
                    val dw = hypot(z.wanderTargetX - z.x, z.wanderTargetY - z.y)
                    if (dw < 0.4f || Random.nextFloat() < 0.008f) {
                        z.wanderTargetX = z.homeX + Random.nextFloat() * 5f - 2.5f
                        z.wanderTargetY = z.homeY + Random.nextFloat() * 5f - 2.5f
                    }
                    val ang = atan2(z.wanderTargetY - z.y, z.wanderTargetX - z.x)
                    val tx = z.x + cos(ang) * z.type.speed * 0.35f * dt
                    val ty = z.y + sin(ang) * z.type.speed * 0.35f * dt
                    if (canStandAt(tx, ty, s.activeInterior, s.basePieces)) {
                        z.x = tx
                        z.y = ty
                    }
                }
            }
        }

        // Update arcade particle/label effects + physics blood/debris particles
        val fxIter = effects.iterator()
        while (fxIter.hasNext()) {
            val fx = fxIter.next()
            fx.life -= dt
            if (fx.life <= 0f) fxIter.remove()
        }
        updateParticles(dt)
        if (s.qualityMode == QualityMode.ULTRA && s.activeInterior == null && frameCounter % 16 == 0) {
            // Campfire embers near spawn
            if (hypot(nx - 240.5f, ny - 237.5f) < 12f) {
                particles.add(
                    PixelParticle(
                        x = 240.5f + Random.nextFloat() * 0.3f - 0.15f,
                        y = 237.3f,
                        z = 0.18f,
                        vx = Random.nextFloat() * 0.4f - 0.2f,
                        vy = -0.35f,
                        vz = 1.4f,
                        sizePx = 0.08f,
                        color = 0xFFFF9B33.toInt(),
                        accentColor = 0xFFFFE57A.toInt(),
                        life = 1.1f,
                        maxLife = 1.1f,
                        kind = ParticleKind.EMBER
                    )
                )
            }
        }

        // Check nearby interact prompt
        val prompt = computeNearbyPrompt(nx, ny, s.activeInterior, s.basePieces, s.deathBags)

        // Update UI snapshot
        _ui.update {
            it.copy(
                posX = nx,
                posY = ny,
                direction = ndir,
                animState = animState,
                hp = hp,
                hunger = hunger,
                thirst = thirst,
                stamina = stamina,
                hurtFlash = hurtTimer > 0f,
                zoneName = s.activeInterior?.label ?: worldEngine.getZoneName(nx.toInt(), ny.toInt()),
                activeChunks = worldEngine.activeChunkCount,
                nearbyPrompt = prompt,
                clock = clock,
                animTick = it.animTick + 1
            )
        }

        // Trigger death & full loot bag drop
        if (hp <= 0 && !s.isDead) {
            handlePlayerDeath()
        }

        // Throttled Firestore live multiplayer sync (~350ms when moving, 2.2s idle)
        syncAccum += dt
        val moved = hypot(nx - lastSyncedPosX, ny - lastSyncedPosY) > 0.12f
        if ((moved && syncAccum >= 0.38f) || syncAccum >= 2.2f) {
            syncAccum = 0f
            lastSyncedPosX = nx
            lastSyncedPosY = ny
            viewModelScope.launch { pushPlayerSync(active = true) }
        }

        // Auto-save progress every 14 seconds
        saveAccum += dt
        if (saveAccum >= 14f) {
            saveAccum = 0f
            viewModelScope.launch { saveProgressNow() }
        }
    }

    private fun canStandAt(x: Float, y: Float, interior: InteriorMap?, bases: List<WorldBasePieceDoc>): Boolean {
        if (interior != null) {
            if (x < 1.2f || y < 1.2f || x > interior.width - 1.2f || y > interior.height - 0.8f) return false
            val tx = x.toInt()
            val ty = y.toInt()
            return interior.furniture.none { f -> f.solid && tx in f.x until (f.x + f.w) && ty in f.y until (f.y + f.h) }
        }
        val tx = x.toInt()
        val ty = y.toInt()
        if (worldEngine.isTileBlocked(tx, ty)) return false
        val piece = bases.firstOrNull { it.tileX.toInt() == tx && it.tileY.toInt() == ty }
        if (piece != null) {
            val type = piece.toPieceType()
            if (type == BuildingPieceType.WOOD_DOOR) return piece.doorOpen
            if (type.solid) return false
        }
        return true
    }

    private fun computeNearbyPrompt(
        px: Float,
        py: Float,
        interior: InteriorMap?,
        bases: List<WorldBasePieceDoc>,
        bags: List<WorldDeathBagDoc>
    ): String? {
        val currentIntId = interior?.id ?: ""
        val bag = bags.firstOrNull { !it.claimed && it.interiorId == currentIntId && hypot(px - it.posX.toFloat(), py - it.posY.toFloat()) < 2.2f }
        if (bag != null) return "LOOT BAG (${bag.ownerName})"

        if (interior != null) {
            if (hypot(px - (interior.exitX + 0.5f), py - (interior.exitY - 0.2f)) < 2.0f) return "EXIT ${interior.label}"
            val furn = interior.furniture.firstOrNull {
                it.lootable && !it.looted && !worldEngine.isContainerLooted(it.id) &&
                    hypot(px - (it.x + it.w * 0.5f), py - (it.y + it.h * 0.5f)) < 2.1f
            }
            if (furn != null) return "SEARCH ${furn.type.name}"
            return null
        }

        val door = worldEngine.findNearbyBuildingDoor(px, py)
        if (door != null) return "ENTER ${door.label}"

        val baseDoor = bases.firstOrNull {
            it.toPieceType() == BuildingPieceType.WOOD_DOOR &&
                hypot(px - (it.tileX + 0.5f), py - (it.tileY + 0.5f)) < 2.0f
        }
        if (baseDoor != null) return if (baseDoor.doorOpen) "CLOSE DOOR" else "OPEN DOOR"

        val obj = findNearbyObject(px, py)
        if (obj != null && obj.type != WorldObjectType.STREET_LAMP && obj.type != WorldObjectType.CAMPFIRE_PROP) {
            return "GATHER ${obj.type.name.replace('_', ' ')}"
        }
        return null
    }

    private fun findNearbyObject(px: Float, py: Float): com.example.game.engine.WorldObject? {
        var best: com.example.game.engine.WorldObject? = null
        var bestDist = 2.0f
        for (dy in -2..2) {
            for (dx in -2..2) {
                val obj = worldEngine.getObjectAt(px.toInt() + dx, py.toInt() + dy) ?: continue
                val d = hypot(px - (obj.tileX + 0.5f), py - (obj.tileY + 0.5f))
                if (d < bestDist) {
                    bestDist = d
                    best = obj
                }
            }
        }
        return best
    }

    // --- PLAYER ACTIONS ---
    fun performPrimaryAction() {
        val s = _ui.value
        if (s.isDead || s.isPaused || actionCooldown > 0f) return

        // Base building placement mode
        if (s.buildMode && s.selectedBuildPiece != null) {
            attemptPlaceBasePiece(s.selectedBuildPiece)
            return
        }

        val weapon = ItemCatalog.get(s.loadout.weapon)
        val isRanged = weapon != null && weapon.magSize > 0
        if (isRanged) {
            if (s.reloading) return
            if (s.ammoInMag <= 0) {
                startReload()
                return
            }
            _ui.update { it.copy(ammoInMag = (it.ammoInMag - 1).coerceAtLeast(0)) }
            shootAnimTimer = when (weapon?.weaponStyle) {
                WeaponStyle.SHOTGUN -> 0.30f
                WeaponStyle.RIFLE -> 0.14f
                else -> 0.20f
            }
            actionCooldown = when (weapon?.weaponStyle) {
                WeaponStyle.RIFLE -> 0.16f
                WeaponStyle.SHOTGUN -> 0.55f
                else -> 0.28f
            }
            soundEngine.play(
                when (weapon?.weaponStyle) {
                    WeaponStyle.SHOTGUN -> SoundEngine.Sfx.SHOOT_SHOTGUN
                    WeaponStyle.RIFLE -> SoundEngine.Sfx.SHOOT_RIFLE
                    else -> SoundEngine.Sfx.SHOOT_PISTOL
                }
            )
            spawnShellCasing(s.posX, s.posY, s.direction, s.activeInterior?.id ?: "")
        } else {
            actionAnimTimer = 0.25f
            actionCooldown = 0.34f
            soundEngine.play(SoundEngine.Sfx.MELEE_SWING)
        }

        val dirVec = when (s.direction) {
            Direction.FRONT -> 0f to 1f
            Direction.BACK -> 0f to -1f
            Direction.LEFT -> -1f to 0f
            Direction.RIGHT -> 1f to 0f
        }
        val range = weapon?.rangeTiles ?: 1.6f
        val power = s.totalPower
        val currentIntId = s.activeInterior?.id ?: ""

        // Visual muzzle / swing spark FX
        effects.add(
            ArcadeFx(
                s.posX + dirVec.first * 0.9f,
                s.posY + dirVec.second * 0.9f,
                if (isRanged) 0xFFF0A53B.toInt() else 0xFFFFFFFF.toInt(),
                0.20f,
                0.20f
            )
        )

        // Attack nearest zombie in range
        val targetZombie = zombies
            .filter { it.interiorId == currentIntId }
            .filter { hypot(it.x - s.posX, it.y - s.posY) <= range }
            .minByOrNull { hypot(it.x - s.posX, it.y - s.posY) }

        if (targetZombie != null) {
            targetZombie.hp -= power
            targetZombie.hurtTimer = 0.2f
            val ang = atan2(targetZombie.y - s.posY, targetZombie.x - s.posX)
            val kx = targetZombie.x + cos(ang) * (if (weapon?.weaponStyle == WeaponStyle.SHOTGUN) 0.72f else 0.45f)
            val ky = targetZombie.y + sin(ang) * (if (weapon?.weaponStyle == WeaponStyle.SHOTGUN) 0.72f else 0.45f)
            if (canStandAt(kx, ky, s.activeInterior, s.basePieces)) {
                targetZombie.x = kx
                targetZombie.y = ky
            }
            effects.add(ArcadeFx(targetZombie.x, targetZombie.y - 0.6f, 0xFFF0A53B.toInt(), 0.48f, 0.48f, "-$power"))

            // Blocky pixel blood droplets + flying limb debris that linger 2.0s on the ground!
            val isShotgun = weapon?.weaponStyle == WeaponStyle.SHOTGUN
            val isUltra = s.qualityMode == QualityMode.ULTRA
            spawnBloodSplash(
                x = targetZombie.x,
                y = targetZombie.y,
                dirX = cos(ang),
                dirY = sin(ang),
                drops = if (isShotgun) 12 else if (isUltra) 9 else 6,
                interiorId = currentIntId,
                withLimb = (isShotgun || isUltra) && (targetZombie.hp <= 0 || Random.nextFloat() < 0.35f)
            )
            soundEngine.play(if (targetZombie.hp <= 0) SoundEngine.Sfx.ZOMBIE_DOWN else SoundEngine.Sfx.ZOMBIE_HIT)

            if (targetZombie.hp <= 0) {
                zombies.remove(targetZombie)
                val dropId = when (targetZombie.type) {
                    ZombieType.BRUTE -> "metal"
                    ZombieType.STALKER -> "scrap"
                    ZombieType.RUNNER -> "ammo_box"
                    ZombieType.SHAMBLER -> "cloth"
                }
                val qty = if (dropId == "ammo_box") 6 else 2
                addItemToInventory(dropId, qty)
                _ui.update { it.copy(kills = it.kills + 1) }
                showToast("+$qty ${ItemCatalog.get(dropId)?.name ?: dropId}")
            }
            return
        }

        // Otherwise gather resources from outdoor world objects
        if (s.activeInterior == null) {
            val obj = findNearbyObject(s.posX, s.posY) ?: return
            soundEngine.play(SoundEngine.Sfx.CHOP)
            spawnWoodChips(obj.tileX + 0.5f, obj.tileY + 0.5f)
            gatherFromObject(obj)
        }
    }

    private fun updateParticles(dt: Float) {
        val iter = particles.iterator()
        while (iter.hasNext()) {
            val p = iter.next()
            p.life -= dt
            if (p.life <= 0f) {
                iter.remove()
                continue
            }
            if (p.kind == ParticleKind.EMBER) {
                p.x += p.vx * dt
                p.y += p.vy * dt
                p.z += p.vz * dt * 0.4f
                continue
            }
            if (!p.grounded) {
                p.x += p.vx * dt
                p.y += p.vy * dt
                p.vz -= 9.8f * dt
                p.z += p.vz * dt
                p.rot += p.vRot * dt
                if (p.z <= 0f) {
                    p.z = 0f
                    if (abs(p.vz) > 1.8f && p.kind == ParticleKind.LIMB_FRAG) {
                        p.vz = -p.vz * 0.35f
                        p.vx *= 0.45f
                        p.vy *= 0.45f
                    } else {
                        p.grounded = true
                        p.vx = 0f
                        p.vy = 0f
                        p.vz = 0f
                        p.vRot = 0f
                        // Blood droplets & limb fragments strictly linger 2.0s after landing!
                        if (p.kind == ParticleKind.BLOOD_DROP || p.kind == ParticleKind.LIMB_FRAG) {
                            p.life = minOf(p.life, 2.0f)
                        }
                    }
                }
            }
        }
    }

    private fun spawnBloodSplash(
        x: Float,
        y: Float,
        dirX: Float,
        dirY: Float,
        drops: Int,
        interiorId: String,
        withLimb: Boolean
    ) {
        repeat(drops) {
            val spread = (Random.nextFloat() - 0.5f) * 2.2f
            val speed = 1.6f + Random.nextFloat() * 2.6f
            particles.add(
                PixelParticle(
                    x = x,
                    y = y - 0.2f,
                    z = 0.25f + Random.nextFloat() * 0.2f,
                    vx = dirX * speed + spread,
                    vy = dirY * speed + spread * 0.8f,
                    vz = 1.6f + Random.nextFloat() * 2.1f,
                    sizePx = 0.08f + Random.nextFloat() * 0.07f,
                    color = if (Random.nextBoolean()) 0xFF9E1F22.toInt() else 0xFFD9383A.toInt(),
                    life = 2.6f, // ~0.4s airborne + 2.0s lying on floor
                    maxLife = 2.6f,
                    kind = ParticleKind.BLOOD_DROP,
                    interiorId = interiorId
                )
            )
        }
        if (withLimb) {
            particles.add(
                PixelParticle(
                    x = x,
                    y = y - 0.35f,
                    z = 0.35f,
                    vx = dirX * 2.8f + (Random.nextFloat() - 0.5f) * 1.8f,
                    vy = dirY * 2.8f + (Random.nextFloat() - 0.5f) * 1.8f,
                    vz = 3.4f,
                    sizePx = 0.16f,
                    color = 0xFF6B8F63.toInt(),
                    accentColor = 0xFF9E1F22.toInt(),
                    rot = Random.nextFloat() * 360f,
                    vRot = 360f,
                    life = 2.8f,
                    maxLife = 2.8f,
                    kind = ParticleKind.LIMB_FRAG,
                    interiorId = interiorId
                )
            )
        }
        if (particles.size > 140) {
            particles.subList(0, particles.size - 140).clear()
        }
    }

    private fun spawnShellCasing(x: Float, y: Float, dir: Direction, interiorId: String) {
        val side = when (dir) {
            Direction.LEFT, Direction.RIGHT -> 0f to -1f
            else -> 1f to 0f
        }
        particles.add(
            PixelParticle(
                x = x,
                y = y - 0.35f,
                z = 0.3f,
                vx = side.first * (1.2f + Random.nextFloat()),
                vy = side.second * (0.8f + Random.nextFloat() * 0.6f),
                vz = 2.1f,
                sizePx = 0.08f,
                color = 0xFFF0A53B.toInt(),
                life = 2.2f,
                maxLife = 2.2f,
                kind = ParticleKind.SHELL_CASING,
                interiorId = interiorId
            )
        )
    }

    private fun spawnWoodChips(x: Float, y: Float) {
        repeat(5) {
            particles.add(
                PixelParticle(
                    x = x,
                    y = y,
                    z = 0.25f,
                    vx = (Random.nextFloat() - 0.5f) * 2.4f,
                    vy = (Random.nextFloat() - 0.5f) * 2.4f,
                    vz = 1.8f + Random.nextFloat(),
                    sizePx = 0.09f,
                    color = 0xFF8B5A2B.toInt(),
                    life = 1.1f,
                    maxLife = 1.1f,
                    kind = ParticleKind.WOOD_CHIP
                )
            )
        }
    }

    private fun gatherFromObject(obj: com.example.game.engine.WorldObject) {
        val reward = when (obj.type) {
            WorldObjectType.PINE_TREE, WorldObjectType.OAK_TREE -> "wood" to 3
            WorldObjectType.ROCK_NODE -> "stone" to 3
            WorldObjectType.METAL_NODE -> "metal" to 2
            WorldObjectType.BERRY_BUSH -> "berries" to 3
            WorldObjectType.CRATE -> listOf("canned_food" to 1, "cloth" to 2, "ammo_box" to 6, "wood" to 2).random()
            WorldObjectType.BARREL -> listOf("scrap" to 2, "metal" to 2, "water_bottle" to 1).random()
            WorldObjectType.CAR_WRECK -> listOf("metal" to 3, "scrap" to 2).random()
            WorldObjectType.SANDBAG -> "cloth" to 2
            else -> return
        }
        worldEngine.markObjectDepleted(obj.id)
        addItemToInventory(reward.first, reward.second)
        effects.add(ArcadeFx(obj.tileX + 0.5f, obj.tileY + 0.1f, 0xFF4CA66E.toInt(), 0.75f, 0.75f, "+${reward.second} ${ItemCatalog.get(reward.first)?.name}"))
    }

    fun performInteract() {
        val s = _ui.value
        if (s.isDead) return
        val currentIntId = s.activeInterior?.id ?: ""

        // 1. Loot death bag
        val bag = s.deathBags.firstOrNull {
            !it.claimed && it.interiorId == currentIntId &&
                hypot(s.posX - it.posX.toFloat(), s.posY - it.posY.toFloat()) < 2.2f
        }
        if (bag != null) {
            viewModelScope.launch {
                val res = repository.claimDeathBag(s.worldId, bag.id)
                res.onSuccess {
                    bag.toInventoryStacks().forEach { addItemToInventory(it.itemId, it.qty) }
                    showToast("Recovered ${bag.toInventoryStacks().size} items from ${bag.ownerName}'s bag!")
                }.onFailure {
                    showToast(it.localizedMessage ?: "Bag already claimed")
                }
            }
            return
        }

        // 2. Inside building: exit or search container
        if (s.activeInterior != null) {
            val intr = s.activeInterior
            if (hypot(s.posX - (intr.exitX + 0.5f), s.posY - (intr.exitY - 0.2f)) < 2.2f) {
                _ui.update {
                    it.copy(
                        activeInterior = null,
                        posX = intr.returnWorldX,
                        posY = intr.returnWorldY,
                        direction = Direction.FRONT
                    )
                }
                showToast("Exited ${intr.label}")
                return
            }
            val furn = intr.furniture.firstOrNull {
                it.lootable && !it.looted && !worldEngine.isContainerLooted(it.id) &&
                    hypot(s.posX - (it.x + it.w * 0.5f), s.posY - (it.y + it.h * 0.5f)) < 2.2f
            }
            if (furn != null) {
                worldEngine.markContainerLooted(furn.id)
                furn.lootTable.forEach { stack ->
                    addItemToInventory(stack.itemId, stack.qty)
                    val def = ItemCatalog.get(stack.itemId)
                    if (def?.slot != null && def.slot != EquipmentSlot.WEAPON) {
                        unlockCosmetic(def.id)
                    }
                }
                val updatedFurn = intr.furniture.map { if (it.id == furn.id) it.copy(looted = true) else it }
                _ui.update { it.copy(activeInterior = intr.copy(furniture = updatedFurn)) }
                val summary = furn.lootTable.joinToString { "${it.qty}x ${ItemCatalog.get(it.itemId)?.name}" }
                showToast("Found: $summary")
                return
            }
            return
        }

        // 3. Enter building door
        val door = worldEngine.findNearbyBuildingDoor(s.posX, s.posY)
        if (door != null) {
            val intr = worldEngine.buildInterior(door, s.posX, s.posY + 0.4f)
            ensureInteriorZombies(intr)
            _ui.update {
                it.copy(
                    activeInterior = intr,
                    posX = intr.exitX + 0.5f,
                    posY = intr.exitY - 1.2f,
                    direction = Direction.BACK
                )
            }
            showToast("Entered ${door.label}")
            return
        }

        // 4. Toggle owned base door
        val baseDoor = s.basePieces.firstOrNull {
            it.toPieceType() == BuildingPieceType.WOOD_DOOR &&
                hypot(s.posX - (it.tileX + 0.5f), s.posY - (it.tileY + 0.5f)) < 2.1f
        }
        if (baseDoor != null) {
            if (baseDoor.ownerUid != currentUserId) {
                showToast("Locked by ${baseDoor.ownerName}")
                return
            }
            viewModelScope.launch {
                repository.toggleBaseDoor(s.worldId, baseDoor.id, !baseDoor.doorOpen)
            }
            return
        }

        // 5. Fallback gather
        performPrimaryAction()
    }

    fun startReload() {
        val s = _ui.value
        val w = ItemCatalog.get(s.loadout.weapon) ?: return
        if (w.magSize <= 0 || s.reloading || s.ammoInMag >= w.magSize) return
        val available = s.inventory.firstOrNull { it.itemId == "ammo_box" }?.qty ?: 0
        if (available <= 0) {
            showToast("No Arcade Energy Packs left!")
            return
        }
        reloadTimer = 1.1f
        _ui.update { it.copy(reloading = true) }
        showToast("Reloading...")
    }

    private fun finishReload() {
        val s = _ui.value
        val w = ItemCatalog.get(s.loadout.weapon) ?: return
        val needed = (w.magSize - s.ammoInMag).coerceAtLeast(0)
        val avail = s.inventory.firstOrNull { it.itemId == "ammo_box" }?.qty ?: 0
        val take = minOf(needed, avail)
        if (take > 0) {
            consumeItem("ammo_box", take)
            _ui.update { it.copy(ammoInMag = it.ammoInMag + take, reloading = false) }
        } else {
            _ui.update { it.copy(reloading = false) }
        }
    }

    // --- BASE BUILDING ---
    fun selectBuildPiece(piece: BuildingPieceType?) {
        _ui.update { it.copy(selectedBuildPiece = piece, buildMode = piece != null) }
    }

    private fun attemptPlaceBasePiece(piece: BuildingPieceType) {
        val s = _ui.value
        if (s.activeInterior != null) {
            showToast("Cannot build inside a building.")
            return
        }
        val offset = when (s.direction) {
            Direction.FRONT -> 0 to 1
            Direction.BACK -> 0 to -1
            Direction.LEFT -> -1 to 0
            Direction.RIGHT -> 1 to 0
        }
        val tx = s.posX.toInt() + offset.first
        val ty = s.posY.toInt() + offset.second
        val existing = s.basePieces.firstOrNull { it.tileX.toInt() == tx && it.tileY.toInt() == ty }
        if (existing != null && existing.ownerUid != currentUserId) {
            showToast("Owned by ${existing.ownerName}!")
            return
        }
        val hasItem = s.inventory.any { it.itemId == piece.itemId && it.qty >= 1 }
        if (!hasItem) {
            showToast("Craft ${ItemCatalog.get(piece.itemId)?.name} first!")
            return
        }
        consumeItem(piece.itemId, 1)
        viewModelScope.launch {
            val res = repository.placeBasePiece(s.worldId, s.nickname, tx, ty, piece)
            res.onSuccess { showToast("Built ${ItemCatalog.get(piece.itemId)?.name}!") }
                .onFailure {
                    addItemToInventory(piece.itemId, 1)
                    showToast(it.localizedMessage ?: "Failed to build")
                }
        }
    }

    // --- DEATH & FULL LOOT DROP ---
    private fun handlePlayerDeath() {
        val s = _ui.value
        val dropped = mutableListOf<InventoryStack>()
        dropped.addAll(s.inventory)
        s.loadout.allEquippedItemIds().forEach { id ->
            dropped.add(InventoryStack(id, 1))
        }
        _ui.update {
            it.copy(
                isDead = true,
                animState = AnimState.DEAD,
                inventory = emptyList(),
                loadout = CharacterLoadout(
                    hat = null, helmet = null, mask = null,
                    shirt = null, jacket = null, armor = null,
                    pants = null, shoes = null, backpack = null,
                    accessory = null, weapon = null
                )
            )
        }
        viewModelScope.launch {
            if (dropped.isNotEmpty()) {
                repository.dropDeathBag(s.worldId, s.nickname, s.posX, s.posY, s.activeInterior?.id ?: "", dropped)
            }
            pushPlayerSync(active = true)
            saveProgressNow()
        }
    }

    fun respawnPlayer() {
        val starter = CharacterLoadout(
            shirt = "shirt_slate",
            pants = "pants_cargo",
            shoes = "shoes_trail",
            weapon = "tool_wood_axe"
        )
        _ui.update {
            it.copy(
                isDead = false,
                hp = it.maxHp,
                hunger = 80,
                thirst = 80,
                stamina = 100,
                posX = WORLD_CENTER + 0.5f,
                posY = WORLD_CENTER + 0.5f,
                activeInterior = null,
                direction = Direction.FRONT,
                animState = AnimState.RESPAWN,
                loadout = starter
            )
        }
        viewModelScope.launch {
            pushPlayerSync(active = true)
            saveProgressNow()
        }
    }

    // --- INVENTORY, WARDROBE & CRAFTING ---
    fun addItemToInventory(itemId: String, qty: Int) {
        if (qty <= 0) return
        val def = ItemCatalog.get(itemId) ?: return
        _ui.update { state ->
            val list = state.inventory.toMutableList()
            val idx = list.indexOfFirst { it.itemId == itemId && it.qty < def.maxStack }
            if (idx >= 0) {
                val combined = list[idx].qty + qty
                if (combined <= def.maxStack) {
                    list[idx] = InventoryStack(itemId, combined)
                } else {
                    list[idx] = InventoryStack(itemId, def.maxStack)
                    list.add(InventoryStack(itemId, combined - def.maxStack))
                }
            } else {
                list.add(InventoryStack(itemId, qty.coerceAtMost(def.maxStack)))
            }
            state.copy(inventory = list)
        }
    }

    fun consumeItem(itemId: String, qty: Int): Boolean {
        var success = false
        _ui.update { state ->
            val total = state.inventory.filter { it.itemId == itemId }.sumOf { it.qty }
            if (total < qty) return@update state
            success = true
            var rem = qty
            val next = state.inventory.mapNotNull { stack ->
                if (stack.itemId != itemId || rem <= 0) stack
                else {
                    val take = minOf(stack.qty, rem)
                    rem -= take
                    val left = stack.qty - take
                    if (left > 0) stack.copy(qty = left) else null
                }
            }
            state.copy(inventory = next)
        }
        return success
    }

    fun useInventoryItem(itemId: String) {
        val def = ItemCatalog.get(itemId) ?: return
        when (def.category) {
            ItemCategory.CONSUMABLE -> {
                if (consumeItem(itemId, 1)) {
                    _ui.update {
                        it.copy(
                            hp = (it.hp + def.healHp).coerceAtMost(it.maxHp),
                            hunger = (it.hunger + def.hungerRestore).coerceAtMost(100),
                            thirst = (it.thirst + def.thirstRestore).coerceAtMost(100),
                            stamina = (it.stamina + def.staminaRestore).coerceAtMost(100)
                        )
                    }
                    showToast("Used ${def.name}")
                }
            }
            ItemCategory.BASE_PART -> {
                val piece = BuildingPieceType.entries.firstOrNull { it.itemId == itemId }
                if (piece != null) {
                    selectBuildPiece(piece)
                    navigateTo(AppScreen.GAME)
                    showToast("Build mode: ${def.name}")
                }
            }
            else -> {
                val slot = def.slot ?: return
                equipFromInventoryOrWardrobe(slot, itemId)
                showToast("Equipped ${def.name}")
            }
        }
    }

    fun swapInventorySlots(fromIdx: Int, toIdx: Int) {
        _ui.update { s ->
            if (fromIdx !in s.inventory.indices || toIdx !in s.inventory.indices || fromIdx == toIdx) return@update s
            val list = s.inventory.toMutableList()
            val a = list[fromIdx]
            val b = list[toIdx]
            val def = ItemCatalog.get(a.itemId)
            if (a.itemId == b.itemId && def != null && def.maxStack > 1) {
                val total = a.qty + b.qty
                if (total <= def.maxStack) {
                    list[toIdx] = InventoryStack(b.itemId, total)
                    list.removeAt(fromIdx)
                } else {
                    list[toIdx] = InventoryStack(b.itemId, def.maxStack)
                    list[fromIdx] = InventoryStack(a.itemId, total - def.maxStack)
                }
            } else {
                list[fromIdx] = b
                list[toIdx] = a
            }
            s.copy(inventory = list)
        }
    }

    fun sortInventory() {
        _ui.update { s ->
            val merged = s.inventory
                .groupBy { it.itemId }
                .flatMap { (id, stacks) ->
                    val maxStack = ItemCatalog.get(id)?.maxStack ?: 1
                    var rem = stacks.sumOf { it.qty }
                    buildList {
                        while (rem > 0) {
                            val take = minOf(rem, maxStack)
                            add(InventoryStack(id, take))
                            rem -= take
                        }
                    }
                }
                .sortedWith(compareBy({ ItemCatalog.get(it.itemId)?.category?.ordinal ?: 99 }, { ItemCatalog.get(it.itemId)?.name ?: it.itemId }))
            s.copy(inventory = merged)
        }
        showToast("Inventory sorted")
    }

    fun dropItem(itemId: String, qty: Int = 1) {
        if (consumeItem(itemId, qty)) {
            val s = _ui.value
            viewModelScope.launch {
                repository.dropDeathBag(s.worldId, s.nickname, s.posX, s.posY, s.activeInterior?.id ?: "", listOf(InventoryStack(itemId, qty)))
            }
            showToast("Dropped ${qty}x ${ItemCatalog.get(itemId)?.name}")
        }
    }

    fun unlockCosmetic(itemId: String) {
        _ui.update { s ->
            if (itemId in s.unlockedCosmetics) s
            else s.copy(unlockedCosmetics = s.unlockedCosmetics + itemId)
        }
    }

    fun equipFromInventoryOrWardrobe(slot: EquipmentSlot, itemId: String?) {
        _ui.update { s ->
            val next = s.loadout.set(slot, itemId)
            val nextAmmo = if (slot == EquipmentSlot.WEAPON) ItemCatalog.get(itemId)?.magSize ?: 0 else s.ammoInMag
            val unlocked = if (itemId != null && slot != EquipmentSlot.WEAPON && itemId !in s.unlockedCosmetics) {
                s.unlockedCosmetics + itemId
            } else s.unlockedCosmetics
            s.copy(loadout = next, ammoInMag = nextAmmo, unlockedCosmetics = unlocked)
        }
        viewModelScope.launch { saveProgressNow() }
    }

    fun craftRecipe(recipe: CraftingRecipe) {
        val s = _ui.value
        val canCraft = recipe.ingredients.all { req ->
            s.inventory.filter { it.itemId == req.itemId }.sumOf { it.qty } >= req.qty
        }
        if (!canCraft) {
            showToast("Not enough materials.")
            return
        }
        recipe.ingredients.forEach { consumeItem(it.itemId, it.qty) }
        addItemToInventory(recipe.outputItemId, recipe.outputQty)
        val def = ItemCatalog.get(recipe.outputItemId)
        if (def?.slot != null && def.slot != EquipmentSlot.WEAPON) {
            unlockCosmetic(def.id)
        }
        showToast("Crafted ${recipe.outputQty}x ${def?.name}!")
        viewModelScope.launch { saveProgressNow() }
    }

    // --- HUD CONTROLS: PAUSE, HOTBAR, VITALS, AUDIO ---
    fun togglePause(paused: Boolean) {
        soundEngine.play(SoundEngine.Sfx.UI_TICK)
        _ui.update { it.copy(isPaused = paused) }
    }

    fun toggleVitalsExpanded() {
        soundEngine.play(SoundEngine.Sfx.UI_TICK)
        _ui.update { it.copy(vitalsExpanded = !it.vitalsExpanded) }
    }

    fun selectHotbarSlot(index: Int) {
        val idx = index.coerceIn(0, 4)
        soundEngine.play(SoundEngine.Sfx.UI_TICK)
        _ui.update { it.copy(selectedHotbarSlot = idx) }
        val stack = _ui.value.inventory.getOrNull(idx) ?: return
        val def = ItemCatalog.get(stack.itemId) ?: return
        if (def.category == ItemCategory.BASE_PART) {
            val piece = BuildingPieceType.entries.firstOrNull { it.itemId == def.id }
            selectBuildPiece(piece)
        } else {
            selectBuildPiece(null)
            if (def.slot == EquipmentSlot.WEAPON) {
                equipFromInventoryOrWardrobe(EquipmentSlot.WEAPON, def.id)
            } else if (def.category == ItemCategory.CONSUMABLE) {
                useInventoryItem(def.id)
            }
        }
    }

    fun toggleMusic() {
        val next = !_ui.value.musicEnabled
        soundEngine.musicEnabled = next
        _ui.update { it.copy(musicEnabled = next) }
    }

    fun toggleSfx() {
        val next = !_ui.value.sfxEnabled
        soundEngine.sfxEnabled = next
        _ui.update { it.copy(sfxEnabled = next) }
    }

    // --- SETTINGS & PROFILE ---
    fun setLanguage(lang: AppLanguage) {
        _ui.update { it.copy(language = lang) }
        viewModelScope.launch { saveProgressNow() }
    }

    fun setQualityMode(mode: QualityMode) {
        _ui.update { it.copy(qualityMode = mode) }
        worldEngine.updateActiveChunks(_ui.value.posX.toInt(), _ui.value.posY.toInt(), qualityRadius(mode))
        viewModelScope.launch { saveProgressNow() }
    }

    fun updateProfile(nickname: String, bio: String) {
        viewModelScope.launch {
            val res = repository.updateProfile(nickname, bio)
            res.onSuccess {
                _ui.update { it.copy(nickname = nickname.trim().take(24), bio = bio.trim().take(160)) }
                showToast("Profile saved!")
            }.onFailure { showToast(it.localizedMessage ?: "Update failed") }
        }
    }

    // --- SOCIAL: FRIENDS, MESSAGES, NOTIFICATIONS, LOBBIES ---
    fun searchPlayers(query: String) {
        viewModelScope.launch {
            repository.searchPlayers(query).onSuccess { list ->
                _ui.update { it.copy(searchResults = list) }
            }
        }
    }

    fun sendFriendRequest(target: PlayerDirectoryDoc) {
        val s = _ui.value
        viewModelScope.launch {
            repository.sendFriendRequest(s.nickname, s.playerCode, target)
                .onSuccess { showToast("Request sent to ${target.nickname}") }
                .onFailure { showToast(it.localizedMessage ?: "Failed to send request") }
        }
    }

    fun acceptFriend(friendUid: String) {
        viewModelScope.launch {
            repository.acceptFriendRequest(_ui.value.nickname, friendUid)
                .onSuccess { showToast("Friend accepted!") }
        }
    }

    fun removeFriend(friendUid: String) {
        viewModelScope.launch {
            repository.removeFriend(friendUid)
                .onSuccess { showToast("Removed from friends") }
        }
    }

    fun openChatWith(partner: PlayerDirectoryDoc) {
        _ui.update { it.copy(activeChatPartner = partner, activeMessages = emptyList()) }
        chatJob?.cancel()
        chatJob = viewModelScope.launch {
            repository.clearConversationUnread(partner.userId)
            repository.observeMessages(partner.userId)
                .catch { handleStreamError("messages", it) }
                .collect { msgs -> _ui.update { it.copy(activeMessages = msgs) } }
        }
        navigateTo(AppScreen.MESSAGES)
    }

    fun sendMessage(text: String) {
        val s = _ui.value
        val partner = s.activeChatPartner ?: return
        viewModelScope.launch {
            repository.sendDirectMessage(s.nickname, partner.userId, partner.nickname, text)
                .onFailure { showToast(it.localizedMessage ?: "Send failed") }
        }
    }

    fun markAllNotificationsRead() {
        val unread = _ui.value.notifications.filter { !it.readState }
        viewModelScope.launch {
            unread.forEach { repository.markNotificationRead(it.id) }
        }
    }

    fun createPrivateLobby() {
        viewModelScope.launch {
            repository.createLobby(_ui.value.nickname)
                .onSuccess { lobby ->
                    listenToLobby(lobby.code)
                    showToast("Lobby ${lobby.code} ready!")
                }
                .onFailure { showToast(it.localizedMessage ?: "Failed to create lobby") }
        }
    }

    fun joinLobbyByCode(code: String) {
        viewModelScope.launch {
            repository.requestJoinLobby(code, _ui.value.nickname)
                .onSuccess { lobby ->
                    listenToLobby(lobby.code)
                    showToast("Request sent to ${lobby.hostName}")
                }
                .onFailure { showToast(it.localizedMessage ?: "Lobby not found") }
        }
    }

    private fun listenToLobby(code: String) {
        lobbyJob?.cancel()
        lobbyJob = viewModelScope.launch {
            repository.observeLobby(code)
                .catch { handleStreamError("lobby", it) }
                .collect { lobby ->
                    val prev = _ui.value.activeLobby
                    _ui.update { it.copy(activeLobby = lobby) }
                    // If host closed/deleted lobby -> kick every participant cleanly and restore public progress!
                    if (prev != null && (lobby == null || lobby.status == "closed")) {
                        exitEphemeralPrivateLobby(kicked = true)
                        return@collect
                    }
                    if (lobby != null && lobby.status == "in_game" && currentUserId in lobby.memberUids && !_ui.value.isPrivateLobby) {
                        enterEphemeralPrivateLobby(lobby)
                    }
                }
        }
    }

    private fun enterEphemeralPrivateLobby(lobby: LobbyDoc) {
        val s = _ui.value
        if (publicSnapshot == null) {
            publicSnapshot = PublicSaveSnapshot(
                posX = s.posX,
                posY = s.posY,
                direction = s.direction,
                hp = s.hp,
                maxHp = s.maxHp,
                hunger = s.hunger,
                thirst = s.thirst,
                stamina = s.stamina,
                kills = s.kills,
                daysSurvived = s.daysSurvived,
                inventory = s.inventory,
                loadout = s.loadout,
                activeInterior = s.activeInterior
            )
        }
        // Fresh ephemeral session — NOTHING carries over and NOTHING saves to cloud!
        val freshLoadout = CharacterLoadout(
            shirt = "shirt_slate",
            jacket = "jacket_field",
            pants = "pants_cargo",
            shoes = "shoes_trail",
            backpack = "pack_scout",
            weapon = "tool_wood_axe"
        )
        val freshInventory = listOf(
            InventoryStack("wood", 6),
            InventoryStack("berries", 4),
            InventoryStack("water_bottle", 2),
            InventoryStack("bandage", 2)
        )
        particles.clear()
        effects.clear()
        zombies.clear()
        worldEngine = WorldChunkEngine(lobby.worldSeed.toInt())
        worldEngine.updateActiveChunks(WORLD_CENTER.toInt(), WORLD_CENTER.toInt(), qualityRadius(s.qualityMode))
        spawnOutdoorZombies(WORLD_CENTER + 0.5f, WORLD_CENTER + 0.5f)
        _ui.update {
            it.copy(
                isPrivateLobby = true,
                isPaused = false,
                isDead = false,
                posX = WORLD_CENTER + 0.5f,
                posY = WORLD_CENTER + 0.5f,
                direction = Direction.FRONT,
                hp = 100,
                maxHp = 100,
                hunger = 100,
                thirst = 100,
                stamina = 100,
                kills = 0,
                daysSurvived = 1,
                inventory = freshInventory,
                loadout = freshLoadout,
                activeInterior = null,
                buildMode = false,
                selectedBuildPiece = null,
                screen = AppScreen.GAME,
                showLobbyDialog = false
            )
        }
        joinWorld(lobby.worldId, lobby.worldSeed.toInt())
        showToast("Private lobby started — fresh ephemeral run!")
    }

    private fun exitEphemeralPrivateLobby(kicked: Boolean) {
        lobbyJob?.cancel()
        val snap = publicSnapshot
        publicSnapshot = null
        particles.clear()
        effects.clear()
        zombies.clear()
        worldEngine = WorldChunkEngine(202607)
        val rx = snap?.posX ?: (WORLD_CENTER + 0.5f)
        val ry = snap?.posY ?: (WORLD_CENTER + 0.5f)
        worldEngine.updateActiveChunks(rx.toInt(), ry.toInt(), qualityRadius(_ui.value.qualityMode))
        spawnOutdoorZombies(rx, ry)
        _ui.update {
            it.copy(
                activeLobby = null,
                isPrivateLobby = false,
                isPaused = false,
                isDead = false,
                posX = rx,
                posY = ry,
                direction = snap?.direction ?: Direction.FRONT,
                hp = snap?.hp ?: 100,
                maxHp = snap?.maxHp ?: 100,
                hunger = snap?.hunger ?: 96,
                thirst = snap?.thirst ?: 96,
                stamina = snap?.stamina ?: 100,
                kills = snap?.kills ?: 0,
                daysSurvived = snap?.daysSurvived ?: 1,
                inventory = snap?.inventory ?: it.inventory,
                loadout = snap?.loadout ?: it.loadout,
                activeInterior = null,
                screen = AppScreen.MENU
            )
        }
        joinWorld("global_main", 202607)
        showToast(if (kicked) "Lobby closed — progress discarded, back to menu." else "Left private lobby — public save restored.")
    }

    fun respondLobbyRequest(requesterUid: String, approve: Boolean) {
        val lobby = _ui.value.activeLobby ?: return
        viewModelScope.launch {
            repository.hostRespondLobbyRequest(lobby, requesterUid, approve)
        }
    }

    fun inviteFriendToLobby(friendUid: String) {
        val lobby = _ui.value.activeLobby ?: return
        viewModelScope.launch {
            repository.sendLobbyInviteNotification(_ui.value.nickname, friendUid, lobby.code)
                .onSuccess { showToast("Invite sent!") }
        }
    }

    fun startLobbyAndEnterWorld() {
        val lobby = _ui.value.activeLobby ?: return
        viewModelScope.launch {
            if (lobby.hostUid == currentUserId) {
                repository.startLobbyGame(lobby.code)
            }
            enterEphemeralPrivateLobby(lobby)
        }
    }

    fun leaveLobby() {
        val lobby = _ui.value.activeLobby
        if (lobby != null) {
            viewModelScope.launch {
                repository.leaveLobby(lobby)
            }
        }
        exitEphemeralPrivateLobby(kicked = false)
    }

    // --- SYNC & PERSISTENCE ---
    private suspend fun pushPlayerSync(active: Boolean) {
        val s = _ui.value
        repository.syncPlayerState(
            worldId = s.worldId,
            nickname = s.nickname,
            active = active,
            posX = s.posX,
            posY = s.posY,
            direction = s.direction,
            animState = s.animState,
            hp = s.hp,
            interiorId = s.activeInterior?.id ?: "",
            loadout = s.loadout
        )
    }

    suspend fun saveProgressNow() {
        val s = _ui.value
        // STRICT RULE: Private lobbies are completely ephemeral — NEVER save to cloud!
        if (s.isPrivateLobby) return
        repository.savePlayerProgress(
            posX = s.posX,
            posY = s.posY,
            direction = s.direction,
            hp = s.hp,
            maxHp = s.maxHp,
            hunger = s.hunger,
            thirst = s.thirst,
            stamina = s.stamina,
            interiorId = s.activeInterior?.id ?: "",
            kills = s.kills,
            daysSurvived = s.daysSurvived,
            inventory = s.inventory,
            loadout = s.loadout,
            unlockedCosmetics = s.unlockedCosmetics,
            languageCode = s.language.code,
            qualityMode = s.qualityMode.key
        )
    }

    fun cleanupBeforeSignOut(onDone: () -> Unit) {
        viewModelScope.launch {
            try {
                pushPlayerSync(active = false)
                repository.setOnlineStatus("offline", _ui.value.worldId)
                saveProgressNow()
            } finally {
                worldJobs.forEach { it.cancel() }
                chatJob?.cancel()
                lobbyJob?.cancel()
                soundEngine.release()
                onDone()
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        worldJobs.forEach { it.cancel() }
        chatJob?.cancel()
        lobbyJob?.cancel()
        soundEngine.release()
    }
}
