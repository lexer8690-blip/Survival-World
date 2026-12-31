package com.example.data

import android.content.Context
import com.example.R
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.game.model.AnimState
import com.example.game.model.BuildingPieceType
import com.example.game.model.CharacterLoadout
import com.example.game.model.Direction
import com.example.game.model.InventoryStack
import com.example.game.model.ItemCatalog
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot.ServerTimestampBehavior
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.security.SecureRandom

class SurvivalRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val secureRandom = SecureRandom()

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in before accessing Survival World cloud data.")

    private fun <T> Flow<T>.wrapFirestoreLog(op: OperationType, path: String, uid: String): Flow<T> =
        this.catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            val toLog = fsError ?: (error as? Exception)
            if (toLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(toLog, op, path)
            }
            throw error
        }

    fun generatePlayerCode(uid: String): String {
        val clean = uid.filter { it.isLetterOrDigit() }.uppercase().take(6).padEnd(6, 'X')
        return "SW-$clean"
    }

    fun generateRoomCode(): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        return buildString(6) {
            repeat(6) { append(chars[secureRandom.nextInt(chars.length)]) }
        }
    }

    private fun conversationIdFor(uidA: String, uidB: String): String =
        listOf(uidA, uidB).sorted().joinToString("_")

    // --- BOOTSTRAP PROFILE, PRIVATE ACCOUNT & SAVE ---
    suspend fun ensureUserInitialized(defaultNickname: String, email: String): Result<Pair<PlayerDirectoryDoc, PlayerSaveDoc>> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        return try {
            val dirRef = db.collection("player_directory").document(uid)
            val dirSnap = dirRef.get().await()
            val dirDoc = if (!dirSnap.exists()) {
                val safeNick = defaultNickname.trim().ifEmpty { "Survivor" }.take(24).let {
                    if (it.length < 2) "${it}1" else it
                }
                val code = generatePlayerCode(uid)
                val loadout = CharacterLoadout()
                val payload = mapOf(
                    "userId" to uid,
                    "nickname" to safeNick,
                    "nicknameLower" to safeNick.lowercase(),
                    "playerCode" to code,
                    "bio" to "Ready to survive.",
                    "discoverable" to true,
                    "onlineStatus" to "online",
                    "activeWorldId" to "global_main",
                    "loadout" to loadout.toMap(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                    "lastSeenAt" to FieldValue.serverTimestamp()
                )
                dirRef.set(payload).await()
                PlayerDirectoryDoc(
                    id = uid,
                    userId = uid,
                    nickname = safeNick,
                    nicknameLower = safeNick.lowercase(),
                    playerCode = code,
                    bio = "Ready to survive.",
                    onlineStatus = "online",
                    loadout = loadout.toMap()
                )
            } else {
                dirRef.update(
                    mapOf(
                        "onlineStatus" to "online",
                        "updatedAt" to FieldValue.serverTimestamp(),
                        "lastSeenAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                dirSnap.toObject(PlayerDirectoryDoc::class.java, ServerTimestampBehavior.ESTIMATE)
                    ?: PlayerDirectoryDoc(id = uid, userId = uid)
            }

            // Owner-isolated PII document
            val privRef = db.collection("users").document(uid).collection("private").document("account")
            val privSnap = privRef.get().await()
            if (!privSnap.exists()) {
                privRef.set(
                    mapOf(
                        "userId" to uid,
                        "email" to email.take(254),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            // Persistent survival save
            val saveRef = db.collection("users").document(uid).collection("saves").document("main")
            val saveSnap = saveRef.get().await()
            val saveDoc = if (!saveSnap.exists()) {
                val starterInv = listOf(
                    mapOf("itemId" to "wood", "qty" to 6),
                    mapOf("itemId" to "stone", "qty" to 4),
                    mapOf("itemId" to "cloth", "qty" to 4),
                    mapOf("itemId" to "canned_food", "qty" to 2),
                    mapOf("itemId" to "water_bottle", "qty" to 2),
                    mapOf("itemId" to "bandage", "qty" to 3),
                    mapOf("itemId" to "ammo_box", "qty" to 16),
                    mapOf("itemId" to "base_campfire", "qty" to 1),
                    mapOf("itemId" to "base_wood_wall", "qty" to 2)
                )
                val starterLoadout = CharacterLoadout()
                val starterCosmetics = ItemCatalog.defaultUnlockedCosmetics
                saveRef.set(
                    mapOf(
                        "userId" to uid,
                        "posX" to 240.5,
                        "posY" to 240.5,
                        "direction" to Direction.FRONT.name,
                        "hp" to 100L,
                        "maxHp" to 100L,
                        "hunger" to 96L,
                        "thirst" to 96L,
                        "stamina" to 100L,
                        "interiorId" to "",
                        "respawnX" to 240.5,
                        "respawnY" to 240.5,
                        "kills" to 0L,
                        "daysSurvived" to 1L,
                        "inventory" to starterInv,
                        "loadout" to starterLoadout.toMap(),
                        "unlockedCosmetics" to starterCosmetics,
                        "languageCode" to "en",
                        "qualityMode" to "high",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                PlayerSaveDoc(
                    id = "main",
                    userId = uid,
                    inventory = starterInv,
                    loadout = starterLoadout.toMap(),
                    unlockedCosmetics = starterCosmetics
                )
            } else {
                saveSnap.toObject(PlayerSaveDoc::class.java, ServerTimestampBehavior.ESTIMATE)
                    ?: PlayerSaveDoc(id = "main", userId = uid)
            }

            Result.success(dirDoc to saveDoc)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "bootstrap/$uid")
            Result.failure(e)
        }
    }

    suspend fun updateProfile(nickname: String, bio: String): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val cleanNick = nickname.trim().take(24)
        if (cleanNick.length < 2) return Result.failure(IllegalArgumentException("Nickname must be at least 2 characters."))
        return try {
            db.collection("player_directory").document(uid).update(
                mapOf(
                    "nickname" to cleanNick,
                    "nicknameLower" to cleanNick.lowercase(),
                    "bio" to bio.trim().take(160),
                    "updatedAt" to FieldValue.serverTimestamp(),
                    "lastSeenAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "player_directory/$uid")
            Result.failure(e)
        }
    }

    suspend fun setOnlineStatus(status: String, worldId: String = "global_main"): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        return try {
            db.collection("player_directory").document(uid).update(
                mapOf(
                    "onlineStatus" to status.take(16),
                    "activeWorldId" to worldId.take(64),
                    "updatedAt" to FieldValue.serverTimestamp(),
                    "lastSeenAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "player_directory/$uid")
            Result.failure(e)
        }
    }

    suspend fun savePlayerProgress(
        posX: Float,
        posY: Float,
        direction: Direction,
        hp: Int,
        maxHp: Int,
        hunger: Int,
        thirst: Int,
        stamina: Int,
        interiorId: String,
        kills: Int,
        daysSurvived: Int,
        inventory: List<InventoryStack>,
        loadout: CharacterLoadout,
        unlockedCosmetics: List<String>,
        languageCode: String,
        qualityMode: String
    ): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        return try {
            val invMaps = inventory.take(60).map { mapOf("itemId" to it.itemId, "qty" to it.qty) }
            db.collection("users").document(uid).collection("saves").document("main").update(
                mapOf(
                    "posX" to posX.toDouble().coerceIn(0.0, 480.0),
                    "posY" to posY.toDouble().coerceIn(0.0, 480.0),
                    "direction" to direction.name,
                    "hp" to hp.coerceIn(0, 200).toLong(),
                    "maxHp" to maxHp.coerceIn(50, 200).toLong(),
                    "hunger" to hunger.coerceIn(0, 100).toLong(),
                    "thirst" to thirst.coerceIn(0, 100).toLong(),
                    "stamina" to stamina.coerceIn(0, 100).toLong(),
                    "interiorId" to interiorId.take(64),
                    "kills" to kills.coerceAtLeast(0).toLong(),
                    "daysSurvived" to daysSurvived.coerceAtLeast(0).toLong(),
                    "inventory" to invMaps,
                    "loadout" to loadout.toMap(),
                    "unlockedCosmetics" to unlockedCosmetics.distinct().take(80),
                    "languageCode" to languageCode.take(2),
                    "qualityMode" to qualityMode,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            db.collection("player_directory").document(uid).update(
                mapOf(
                    "loadout" to loadout.toMap(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                    "lastSeenAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid/saves/main")
            Result.failure(e)
        }
    }

    // --- WORLD META & LIVE MULTIPLAYER SYNC ---
    suspend fun ensureWorldMeta(worldId: String, defaultSeed: Long = 202607L): WorldMetaDoc {
        val ref = db.collection("worlds").document(worldId).collection("state").document("meta")
        return try {
            val snap = ref.get().await()
            if (snap.exists()) {
                snap.toObject(WorldMetaDoc::class.java, ServerTimestampBehavior.ESTIMATE)
                    ?: WorldMetaDoc(worldId = worldId, worldSeed = defaultSeed, epochOriginMs = 1767000000000L)
            } else {
                val origin = 1767000000000L
                ref.set(
                    mapOf(
                        "worldId" to worldId,
                        "worldSeed" to defaultSeed,
                        "epochOriginMs" to origin,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                WorldMetaDoc(worldId = worldId, worldSeed = defaultSeed, epochOriginMs = origin)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, ref.path)
            WorldMetaDoc(worldId = worldId, worldSeed = defaultSeed, epochOriginMs = 1767000000000L)
        }
    }

    fun observeWorldPlayers(worldId: String): Flow<List<WorldPlayerDoc>> = flow {
        val uid = requireUserId()
        val path = "worlds/$worldId/players"
        emitAll(
            db.collection("worlds").document(worldId).collection("players")
                .whereEqualTo("active", true)
                .snapshots()
                .map { snap -> snap.toObjects(WorldPlayerDoc::class.java, ServerTimestampBehavior.ESTIMATE) }
                .wrapFirestoreLog(OperationType.LIST, path, uid)
        )
    }

    suspend fun syncPlayerState(
        worldId: String,
        nickname: String,
        active: Boolean,
        posX: Float,
        posY: Float,
        direction: Direction,
        animState: AnimState,
        hp: Int,
        interiorId: String,
        loadout: CharacterLoadout
    ): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val path = "worlds/$worldId/players/$uid"
        return try {
            val ref = db.collection("worlds").document(worldId).collection("players").document(uid)
            val data = mapOf(
                "userId" to uid,
                "nickname" to nickname.take(24).ifEmpty { "Survivor" },
                "worldId" to worldId.take(64),
                "active" to active,
                "posX" to posX.toDouble().coerceIn(0.0, 480.0),
                "posY" to posY.toDouble().coerceIn(0.0, 480.0),
                "direction" to direction.name,
                "animState" to animState.name,
                "hp" to hp.coerceIn(0, 200).toLong(),
                "interiorId" to interiorId.take(64),
                "loadout" to loadout.toMap(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(data).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- BASE BUILDING ---
    fun observeBasePieces(worldId: String): Flow<List<WorldBasePieceDoc>> = flow {
        val uid = requireUserId()
        val path = "worlds/$worldId/base_pieces"
        emitAll(
            db.collection("worlds").document(worldId).collection("base_pieces")
                .whereEqualTo("worldId", worldId)
                .snapshots()
                .map { snap -> snap.toObjects(WorldBasePieceDoc::class.java, ServerTimestampBehavior.ESTIMATE) }
                .wrapFirestoreLog(OperationType.LIST, path, uid)
        )
    }

    suspend fun placeBasePiece(
        worldId: String,
        ownerName: String,
        tileX: Int,
        tileY: Int,
        pieceType: BuildingPieceType
    ): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val pieceId = "p_${tileX}_${tileY}"
        val path = "worlds/$worldId/base_pieces/$pieceId"
        return try {
            db.collection("worlds").document(worldId).collection("base_pieces").document(pieceId)
                .set(
                    mapOf(
                        "worldId" to worldId,
                        "ownerUid" to uid,
                        "ownerName" to ownerName.take(24).ifEmpty { "Survivor" },
                        "tileX" to tileX.toLong(),
                        "tileY" to tileY.toLong(),
                        "pieceType" to pieceType.name,
                        "hp" to pieceType.maxHp.toLong(),
                        "doorOpen" to false,
                        "storedItems" to emptyList<Map<String, Any>>(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleBaseDoor(worldId: String, pieceId: String, newOpen: Boolean): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val path = "worlds/$worldId/base_pieces/$pieceId"
        return try {
            db.collection("worlds").document(worldId).collection("base_pieces").document(pieceId)
                .update(mapOf("doorOpen" to newOpen, "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- DEATH BAGS ---
    fun observeDeathBags(worldId: String): Flow<List<WorldDeathBagDoc>> = flow {
        val uid = requireUserId()
        val path = "worlds/$worldId/death_bags"
        emitAll(
            db.collection("worlds").document(worldId).collection("death_bags")
                .whereEqualTo("worldId", worldId)
                .whereEqualTo("claimed", false)
                .snapshots()
                .map { snap -> snap.toObjects(WorldDeathBagDoc::class.java, ServerTimestampBehavior.ESTIMATE) }
                .wrapFirestoreLog(OperationType.LIST, path, uid)
        )
    }

    suspend fun dropDeathBag(
        worldId: String,
        ownerName: String,
        posX: Float,
        posY: Float,
        interiorId: String,
        items: List<InventoryStack>
    ): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        if (items.isEmpty()) return Result.success(Unit)
        val docRef = db.collection("worlds").document(worldId).collection("death_bags").document()
        return try {
            docRef.set(
                mapOf(
                    "worldId" to worldId,
                    "ownerUid" to uid,
                    "ownerName" to ownerName.take(24).ifEmpty { "Survivor" },
                    "posX" to posX.toDouble().coerceIn(0.0, 480.0),
                    "posY" to posY.toDouble().coerceIn(0.0, 480.0),
                    "interiorId" to interiorId.take(64),
                    "items" to items.take(70).map { mapOf("itemId" to it.itemId, "qty" to it.qty) },
                    "claimed" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun claimDeathBag(worldId: String, bagId: String): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val ref = db.collection("worlds").document(worldId).collection("death_bags").document(bagId)
        return try {
            db.runTransaction { tx ->
                val snap = tx.get(ref)
                if (snap.getBoolean("claimed") == true) {
                    throw IllegalStateException("Loot bag already claimed")
                }
                tx.update(
                    ref,
                    mapOf(
                        "claimed" to true,
                        "claimedByUid" to uid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, ref.path)
            Result.failure(e)
        }
    }

    // --- FRIENDS & DIRECTORY SEARCH ---
    fun observeFriends(): Flow<List<FriendDoc>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/friends"
        emitAll(
            db.collection("users").document(uid).collection("friends")
                .snapshots()
                .map { snap -> snap.toObjects(FriendDoc::class.java, ServerTimestampBehavior.ESTIMATE) }
                .wrapFirestoreLog(OperationType.LIST, path, uid)
        )
    }

    fun observeDirectory(): Flow<List<PlayerDirectoryDoc>> = flow {
        val uid = requireUserId()
        val path = "player_directory"
        emitAll(
            db.collection("player_directory")
                .whereEqualTo("discoverable", true)
                .limit(50)
                .snapshots()
                .map { snap -> snap.toObjects(PlayerDirectoryDoc::class.java, ServerTimestampBehavior.ESTIMATE) }
                .wrapFirestoreLog(OperationType.LIST, path, uid)
        )
    }

    suspend fun searchPlayers(query: String): Result<List<PlayerDirectoryDoc>> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        return try {
            val snap = db.collection("player_directory")
                .whereEqualTo("discoverable", true)
                .limit(40)
                .get().await()
            val q = query.trim().lowercase()
            val list = snap.toObjects(PlayerDirectoryDoc::class.java, ServerTimestampBehavior.ESTIMATE)
                .filter { it.userId != uid && (q.isEmpty() || it.nicknameLower.contains(q) || it.playerCode.lowercase().contains(q) || it.userId.lowercase().contains(q)) }
            Result.success(list)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "player_directory")
            Result.failure(e)
        }
    }

    suspend fun sendFriendRequest(myName: String, myCode: String, target: PlayerDirectoryDoc): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        return try {
            val batch = db.batch()
            val outRef = db.collection("users").document(uid).collection("friends").document(target.userId)
            val inRef = db.collection("users").document(target.userId).collection("friends").document(uid)
            val notifRef = db.collection("users").document(target.userId).collection("notifications").document()
            batch.set(
                outRef,
                mapOf(
                    "friendUid" to target.userId,
                    "nickname" to target.nickname.take(24),
                    "playerCode" to target.playerCode.take(16),
                    "status" to "pending_out",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                inRef,
                mapOf(
                    "friendUid" to uid,
                    "nickname" to myName.take(24),
                    "playerCode" to myCode.take(16),
                    "status" to "pending_in",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                notifRef,
                mapOf(
                    "type" to "friend_request",
                    "title" to "Friend Request",
                    "body" to "$myName wants to squad up!",
                    "fromUid" to uid,
                    "readState" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "friends/${target.userId}")
            Result.failure(e)
        }
    }

    suspend fun acceptFriendRequest(myName: String, friendUid: String): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        return try {
            val batch = db.batch()
            batch.update(
                db.collection("users").document(uid).collection("friends").document(friendUid),
                mapOf("status" to "accepted", "updatedAt" to FieldValue.serverTimestamp())
            )
            batch.update(
                db.collection("users").document(friendUid).collection("friends").document(uid),
                mapOf("status" to "accepted", "updatedAt" to FieldValue.serverTimestamp())
            )
            batch.set(
                db.collection("users").document(friendUid).collection("notifications").document(),
                mapOf(
                    "type" to "friend_accepted",
                    "title" to "Request Accepted",
                    "body" to "$myName accepted your friend request.",
                    "fromUid" to uid,
                    "readState" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "friends/$friendUid")
            Result.failure(e)
        }
    }

    suspend fun removeFriend(friendUid: String): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        return try {
            val batch = db.batch()
            batch.delete(db.collection("users").document(uid).collection("friends").document(friendUid))
            batch.delete(db.collection("users").document(friendUid).collection("friends").document(uid))
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "friends/$friendUid")
            Result.failure(e)
        }
    }

    // --- NOTIFICATIONS ---
    fun observeNotifications(): Flow<List<NotificationDoc>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/notifications"
        emitAll(
            db.collection("users").document(uid).collection("notifications")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(30)
                .snapshots()
                .map { snap -> snap.toObjects(NotificationDoc::class.java, ServerTimestampBehavior.ESTIMATE) }
                .wrapFirestoreLog(OperationType.LIST, path, uid)
        )
    }

    suspend fun markNotificationRead(notifId: String): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        return try {
            db.collection("users").document(uid).collection("notifications").document(notifId)
                .update(mapOf("readState" to true)).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid/notifications/$notifId")
            Result.failure(e)
        }
    }

    suspend fun sendLobbyInviteNotification(myName: String, friendUid: String, roomCode: String): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        return try {
            db.collection("users").document(friendUid).collection("notifications").document().set(
                mapOf(
                    "type" to "lobby_invite",
                    "title" to "Squad Invite",
                    "body" to "$myName invited you to lobby $roomCode.",
                    "fromUid" to uid,
                    "roomCode" to roomCode.take(16),
                    "readState" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "users/$friendUid/notifications")
            Result.failure(e)
        }
    }

    // --- CONVERSATIONS & DIRECT MESSAGES ---
    fun observeConversations(): Flow<List<ConversationDoc>> = flow {
        val uid = requireUserId()
        val path = "conversations"
        emitAll(
            db.collection("conversations")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snap -> snap.toObjects(ConversationDoc::class.java, ServerTimestampBehavior.ESTIMATE) }
                .wrapFirestoreLog(OperationType.LIST, path, uid)
        )
    }

    fun observeMessages(otherUid: String): Flow<List<ChatMessageDoc>> = flow {
        val uid = requireUserId()
        val convId = conversationIdFor(uid, otherUid)
        val path = "conversations/$convId/messages"
        emitAll(
            db.collection("conversations").document(convId).collection("messages")
                .whereArrayContains("memberUids", uid)
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .limit(100)
                .snapshots()
                .map { snap -> snap.toObjects(ChatMessageDoc::class.java, ServerTimestampBehavior.ESTIMATE) }
                .wrapFirestoreLog(OperationType.LIST, path, uid)
        )
    }

    suspend fun sendDirectMessage(myName: String, otherUid: String, otherName: String, text: String): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val body = text.trim().take(500)
        if (body.isEmpty()) return Result.failure(IllegalArgumentException("Empty message"))
        val convId = conversationIdFor(uid, otherUid)
        val members = listOf(uid, otherUid).sorted()
        val convRef = db.collection("conversations").document(convId)
        val msgRef = convRef.collection("messages").document()
        return try {
            val convSnap = convRef.get().await()
            val names = mapOf(uid to myName.take(24), otherUid to otherName.take(24))
            val batch = db.batch()
            if (!convSnap.exists()) {
                batch.set(
                    convRef,
                    mapOf(
                        "memberUids" to members,
                        "memberNames" to names,
                        "lastMessage" to body,
                        "lastSenderUid" to uid,
                        "unreadByUid" to otherUid,
                        "unreadCount" to 1L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                val prevUnread = convSnap.getLong("unreadCount") ?: 0L
                val nextUnread = if (convSnap.getString("unreadByUid") == otherUid) prevUnread + 1L else 1L
                batch.update(
                    convRef,
                    mapOf(
                        "memberNames" to names,
                        "lastMessage" to body,
                        "lastSenderUid" to uid,
                        "unreadByUid" to otherUid,
                        "unreadCount" to nextUnread,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.set(
                msgRef,
                mapOf(
                    "memberUids" to members,
                    "senderUid" to uid,
                    "senderName" to myName.take(24),
                    "body" to body,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("users").document(otherUid).collection("notifications").document(),
                mapOf(
                    "type" to "message",
                    "title" to myName.take(24),
                    "body" to body.take(120),
                    "fromUid" to uid,
                    "readState" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "conversations/$convId")
            Result.failure(e)
        }
    }

    suspend fun clearConversationUnread(otherUid: String): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val convId = conversationIdFor(uid, otherUid)
        return try {
            val ref = db.collection("conversations").document(convId)
            val snap = ref.get().await()
            if (snap.exists() && snap.getString("unreadByUid") == uid) {
                ref.update(mapOf("unreadCount" to 0L, "updatedAt" to FieldValue.serverTimestamp())).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "conversations/$convId")
            Result.failure(e)
        }
    }

    // --- PRIVATE LOBBIES (PLAY WITH FRIENDS) ---
    suspend fun createLobby(hostName: String): Result<LobbyDoc> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val code = generateRoomCode()
        val worldId = "lobby_$code"
        val seed = (100000 + secureRandom.nextInt(800000)).toLong()
        val ref = db.collection("lobbies").document(code)
        return try {
            ref.set(
                mapOf(
                    "code" to code,
                    "hostUid" to uid,
                    "hostName" to hostName.take(24).ifEmpty { "Host" },
                    "memberUids" to listOf(uid),
                    "memberNames" to mapOf(uid to hostName.take(24).ifEmpty { "Host" }),
                    "pendingUids" to emptyList<String>(),
                    "pendingNames" to emptyMap<String, String>(),
                    "maxPlayers" to 6L,
                    "status" to "waiting",
                    "worldId" to worldId,
                    "worldSeed" to seed,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(
                LobbyDoc(
                    id = code,
                    code = code,
                    hostUid = uid,
                    hostName = hostName,
                    memberUids = listOf(uid),
                    memberNames = mapOf(uid to hostName),
                    worldId = worldId,
                    worldSeed = seed
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    fun observeLobby(roomCode: String): Flow<LobbyDoc?> = flow {
        val uid = requireUserId()
        val path = "lobbies/$roomCode"
        emitAll(
            db.collection("lobbies").document(roomCode)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) snap.toObject(LobbyDoc::class.java, ServerTimestampBehavior.ESTIMATE)
                    else null
                }
                .wrapFirestoreLog(OperationType.GET, path, uid)
        )
    }

    suspend fun requestJoinLobby(codeRaw: String, myName: String): Result<LobbyDoc> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val code = codeRaw.trim().uppercase()
        if (!Regex("^[A-Z0-9]{6}$").matches(code)) {
            return Result.failure(IllegalArgumentException("Room code must be 6 letters/digits."))
        }
        val ref = db.collection("lobbies").document(code)
        return try {
            val snap = ref.get().await()
            val lobby = snap.toObject(LobbyDoc::class.java, ServerTimestampBehavior.ESTIMATE)
                ?: return Result.failure(IllegalArgumentException("Lobby $code not found."))
            if (lobby.status == "closed") return Result.failure(IllegalStateException("Lobby is closed."))
            if (uid !in lobby.memberUids && uid !in lobby.pendingUids) {
                val nextPending = lobby.pendingUids + uid
                val nextPendingNames = lobby.pendingNames.toMutableMap().apply { put(uid, myName.take(24)) }
                ref.update(
                    mapOf(
                        "pendingUids" to nextPending,
                        "pendingNames" to nextPendingNames,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(lobby)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun hostRespondLobbyRequest(lobby: LobbyDoc, requesterUid: String, approve: Boolean): Result<Unit> {
        val ref = db.collection("lobbies").document(lobby.code)
        return try {
            val nextPending = lobby.pendingUids.filter { it != requesterUid }
            val nextPendingNames = lobby.pendingNames.toMutableMap()
            val reqName = nextPendingNames.remove(requesterUid) ?: "Survivor"
            val nextMembers = if (approve && lobby.memberUids.size < lobby.maxPlayers) {
                (lobby.memberUids + requesterUid).distinct()
            } else lobby.memberUids
            val nextMemberNames = lobby.memberNames.toMutableMap().apply {
                if (approve) put(requesterUid, reqName)
            }
            ref.update(
                mapOf(
                    "memberUids" to nextMembers,
                    "memberNames" to nextMemberNames,
                    "pendingUids" to nextPending,
                    "pendingNames" to nextPendingNames,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun startLobbyGame(code: String): Result<Unit> =
        try {
            db.collection("lobbies").document(code)
                .update(mapOf("status" to "in_game", "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "lobbies/$code")
            Result.failure(e)
        }

    suspend fun leaveLobby(lobby: LobbyDoc): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val ref = db.collection("lobbies").document(lobby.code)
        return try {
            if (lobby.hostUid == uid) {
                ref.update(mapOf("status" to "closed", "updatedAt" to FieldValue.serverTimestamp())).await()
            } else {
                val nextMembers = lobby.memberUids.filter { it != uid }
                val nextNames = lobby.memberNames.filterKeys { it != uid }
                ref.update(
                    mapOf(
                        "memberUids" to nextMembers,
                        "memberNames" to nextNames,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, ref.path)
            Result.failure(e)
        }
    }
}
