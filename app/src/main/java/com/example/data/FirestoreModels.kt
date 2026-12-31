package com.example.data

import androidx.annotation.Keep
import com.example.game.model.AnimState
import com.example.game.model.BuildingPieceType
import com.example.game.model.CharacterLoadout
import com.example.game.model.Direction
import com.example.game.model.InventoryStack
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class PlayerDirectoryDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val nickname: String = "Survivor",
    val nicknameLower: String = "survivor",
    val playerCode: String = "SW-000000",
    val bio: String = "",
    val discoverable: Boolean = true,
    val onlineStatus: String = "online",
    val activeWorldId: String = "global_main",
    val loadout: Map<String, String> = emptyMap(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
    @ServerTimestamp val lastSeenAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PlayerSaveDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val posX: Double = 240.5,
    val posY: Double = 240.5,
    val direction: String = Direction.FRONT.name,
    val hp: Long = 100L,
    val maxHp: Long = 100L,
    val hunger: Long = 95L,
    val thirst: Long = 95L,
    val stamina: Long = 100L,
    val interiorId: String = "",
    val respawnX: Double = 240.5,
    val respawnY: Double = 240.5,
    val kills: Long = 0L,
    val daysSurvived: Long = 1L,
    val inventory: List<Map<String, Any>> = emptyList(),
    val loadout: Map<String, String> = emptyMap(),
    val unlockedCosmetics: List<String> = emptyList(),
    val languageCode: String = "en",
    val qualityMode: String = "high",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toInventoryStacks(): List<InventoryStack> = inventory.mapNotNull { entry ->
        val itemId = entry["itemId"] as? String ?: return@mapNotNull null
        val qty = (entry["qty"] as? Number)?.toInt() ?: 0
        if (qty > 0) InventoryStack(itemId, qty) else null
    }

    fun toLoadout(): CharacterLoadout = CharacterLoadout.fromMap(loadout)
}

@Keep
@IgnoreExtraProperties
data class FriendDoc(
    @DocumentId val id: String = "",
    val friendUid: String = "",
    val nickname: String = "",
    val playerCode: String = "",
    val status: String = "pending_in",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class NotificationDoc(
    @DocumentId val id: String = "",
    val type: String = "system",
    val title: String = "",
    val body: String = "",
    val fromUid: String = "",
    val roomCode: String = "",
    val readState: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ConversationDoc(
    @DocumentId val id: String = "",
    val memberUids: List<String> = emptyList(),
    val memberNames: Map<String, String> = emptyMap(),
    val lastMessage: String = "",
    val lastSenderUid: String = "",
    val unreadByUid: String = "",
    val unreadCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessageDoc(
    @DocumentId val id: String = "",
    val memberUids: List<String> = emptyList(),
    val senderUid: String = "",
    val senderName: String = "",
    val body: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LobbyDoc(
    @DocumentId val id: String = "",
    val code: String = "",
    val hostUid: String = "",
    val hostName: String = "",
    val memberUids: List<String> = emptyList(),
    val memberNames: Map<String, String> = emptyMap(),
    val pendingUids: List<String> = emptyList(),
    val pendingNames: Map<String, String> = emptyMap(),
    val maxPlayers: Long = 6L,
    val status: String = "waiting",
    val worldId: String = "global_main",
    val worldSeed: Long = 202607L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WorldPlayerDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val nickname: String = "",
    val worldId: String = "global_main",
    val active: Boolean = true,
    val posX: Double = 240.5,
    val posY: Double = 240.5,
    val direction: String = Direction.FRONT.name,
    val animState: String = AnimState.IDLE.name,
    val hp: Long = 100L,
    val interiorId: String = "",
    val loadout: Map<String, String> = emptyMap(),
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toDirection(): Direction =
        enumValues<Direction>().firstOrNull { it.name == direction } ?: Direction.FRONT

    fun toAnimState(): AnimState =
        enumValues<AnimState>().firstOrNull { it.name == animState } ?: AnimState.IDLE

    fun toLoadout(): CharacterLoadout = CharacterLoadout.fromMap(loadout)
}

@Keep
@IgnoreExtraProperties
data class WorldBasePieceDoc(
    @DocumentId val id: String = "",
    val worldId: String = "global_main",
    val ownerUid: String = "",
    val ownerName: String = "",
    val tileX: Long = 0L,
    val tileY: Long = 0L,
    val pieceType: String = BuildingPieceType.WOOD_WALL.name,
    val hp: Long = 100L,
    val doorOpen: Boolean = false,
    val storedItems: List<Map<String, Any>> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toPieceType(): BuildingPieceType =
        enumValues<BuildingPieceType>().firstOrNull { it.name == pieceType } ?: BuildingPieceType.WOOD_WALL
}

@Keep
@IgnoreExtraProperties
data class WorldDeathBagDoc(
    @DocumentId val id: String = "",
    val worldId: String = "global_main",
    val ownerUid: String = "",
    val ownerName: String = "",
    val posX: Double = 240.5,
    val posY: Double = 240.5,
    val interiorId: String = "",
    val items: List<Map<String, Any>> = emptyList(),
    val claimed: Boolean = false,
    val claimedByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toInventoryStacks(): List<InventoryStack> = items.mapNotNull { entry ->
        val itemId = entry["itemId"] as? String ?: return@mapNotNull null
        val qty = (entry["qty"] as? Number)?.toInt() ?: 0
        if (qty > 0) InventoryStack(itemId, qty) else null
    }
}

@Keep
@IgnoreExtraProperties
data class WorldMetaDoc(
    @DocumentId val id: String = "",
    val worldId: String = "global_main",
    val worldSeed: Long = 202607L,
    val epochOriginMs: Long = 1767000000000L,
    @ServerTimestamp val createdAt: Timestamp? = null
)
