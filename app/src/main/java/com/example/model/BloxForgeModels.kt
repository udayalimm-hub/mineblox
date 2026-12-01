package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class GameGenre(val labelTr: String) {
    OBBY("Parkur (Obby)"),
    TYCOON("Tycoon"),
    RPG("RPG Macera"),
    SIMULATOR("Simülatör"),
    ARENA("Arena PvP"),
    HORROR("Korku");

    companion object {
        fun safeValueOf(raw: String): GameGenre =
            entries.firstOrNull { it.name == raw } ?: OBBY
    }
}

enum class ThumbnailPreset(val labelTr: String) {
    CYBER("Siber Neon"),
    TYCOON("Uzay Üssü"),
    SKYWORLD("Gökyüzü Adası");

    companion object {
        fun safeValueOf(raw: String): ThumbnailPreset =
            entries.firstOrNull { it.name == raw } ?: SKYWORLD
    }
}

enum class AvatarPreset(val labelTr: String) {
    KNIGHT("Şövalye Mühendis"),
    CYBER("Siber Mimar"),
    TYCOON("Yörünge Kaptanı"),
    BUILDER("Blok Ustası");

    companion object {
        fun safeValueOf(raw: String): AvatarPreset =
            entries.firstOrNull { it.name == raw } ?: KNIGHT
    }
}

enum class ImprovementCategory(val labelTr: String) {
    GAMEPLAY("Oynanış"),
    OPTIMIZATION("Performans"),
    UI_UX("Arayüz / UX"),
    BUGFIX("Hata Düzeltme");

    companion object {
        fun safeValueOf(raw: String): ImprovementCategory =
            entries.firstOrNull { it.name == raw } ?: GAMEPLAY
    }
}

enum class ImprovementStatus(val labelTr: String) {
    PROPOSED("Önerildi"),
    REVIEWING("İnceleniyor"),
    APPLIED("Uygulandı"),
    REJECTED("Reddedildi");

    companion object {
        fun safeValueOf(raw: String): ImprovementStatus =
            entries.firstOrNull { it.name == raw } ?: PROPOSED
    }
}

enum class TradeStatus(val labelTr: String) {
    PENDING("Onay Bekliyor"),
    LOCKED("Emanet Kilitli"),
    COMPLETED("Tamamlandı"),
    CANCELLED("İptal Edildi"),
    DISPUTED("İhtilaflı");

    companion object {
        fun safeValueOf(raw: String): TradeStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class AssetType(val labelTr: String, val defaultCodec: String) {
    MESH_3D("3D Model (Mesh)", "DRACO"),
    TEXTURE_PBR("PBR Doku", "WEBP"),
    AUDIO_SFX("Ses / Müzik", "OGG"),
    LUAU_MODULE("Luau Modülü", "MINIFIED_LUAU");

    companion object {
        fun safeValueOf(raw: String): AssetType =
            entries.firstOrNull { it.name == raw } ?: MESH_3D
    }
}

enum class StorageTier(val labelTr: String, val monthlyPerGbUsd: Double) {
    HOT_EDGE("Hızlı Edge Önbellek", 0.085),
    WARM_CDN("Dengeli CDN", 0.032),
    COLD_ARCHIVE("Soğuk Arşiv", 0.008);

    companion object {
        fun safeValueOf(raw: String): StorageTier =
            entries.firstOrNull { it.name == raw } ?: WARM_CDN
    }
}

enum class PlatformType(val labelTr: String) {
    ANDROID("Android Mobil"),
    ROBLOX_STUDIO("Roblox Studio Eklentisi"),
    WEB_HUB("Web Stüdyo"),
    DESKTOP("Masaüstü İstemci");

    companion object {
        fun safeValueOf(raw: String): PlatformType =
            entries.firstOrNull { it.name == raw } ?: ANDROID
    }
}

enum class ReportTargetType(val labelTr: String) {
    GAME("Oyun Projesi"),
    CHAT_MESSAGE("Sohbet Mesajı"),
    TRADE("Ticaret İşlemi");

    companion object {
        fun safeValueOf(raw: String): ReportTargetType =
            entries.firstOrNull { it.name == raw } ?: GAME
    }
}

enum class ReportSeverity(val labelTr: String) {
    LOW("Düşük"),
    MEDIUM("Orta"),
    HIGH("Yüksek");

    companion object {
        fun safeValueOf(raw: String): ReportSeverity =
            entries.firstOrNull { it.name == raw } ?: MEDIUM
    }
}

enum class ReportStatus(val labelTr: String) {
    OPEN("Açık"),
    REVIEWING("İnceleniyor"),
    RESOLVED("Çözüldü"),
    DISMISSED("Reddedildi");

    companion object {
        fun safeValueOf(raw: String): ReportStatus =
            entries.firstOrNull { it.name == raw } ?: OPEN
    }
}

data class BadgeCatalogItem(
    val id: String,
    val titleTr: String,
    val descriptionTr: String
)

object BadgeCatalog {
    val allBadges = listOf(
        BadgeCatalogItem("FIRST_GAME", "İlk Oyun Mimarı", "İlk Roblox oyun taslağını yayınladın."),
        BadgeCatalogItem("COMMUNITY_VOTER", "Topluluk Jürisi", "Topluluk oyunlarına oy verip katkı sağladın."),
        BadgeCatalogItem("PATCH_CONTRIBUTOR", "Kod Geliştirici", "Bir oyun için geliştirme önerisi sundun."),
        BadgeCatalogItem("SAFE_TRADER", "Güvenli Tüccar", "Emanet korumalı ilk ticaretini başlattın."),
        BadgeCatalogItem("CLOUD_OPTIMIZER", "Bulut Tasarruf Ustası", "Tekilleştirilmiş bulut varlığı ekledin."),
        BadgeCatalogItem("VAULT_GUARDIAN", "Kasa Koruyucusu", "AES-256-GCM şifreli yedek oluşturdun."),
        BadgeCatalogItem("SOCIAL_FOUNDER", "Sosyal Kurucu", "Topluluk sohbetine ve arkadaş ağına katıldın.")
    )
}

@Keep
@IgnoreExtraProperties
data class SceneNode(
    val id: String = "",
    val label: String = "",
    val kind: String = "SPAWN",
    val gridX: Long = 0L,
    val gridY: Long = 0L
)

@Keep
@IgnoreExtraProperties
data class CreatorProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val handle: String = "",
    val bio: String = "",
    val avatarPreset: String = "KNIGHT",
    val level: Long = 1L,
    val xp: Long = 0L,
    val forgeCoins: Long = 500L,
    val badges: List<String> = emptyList(),
    val gamesPublishedCount: Long = 0L,
    val searchable: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FriendLink(
    @DocumentId val id: String = "",
    val friendId: String = "",
    val friendName: String = "",
    val friendHandle: String = "",
    val friendAvatar: String = "KNIGHT",
    val statusLabel: String = "Çevrimiçi",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FriendRequest(
    @DocumentId val id: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val senderHandle: String = "",
    val receiverId: String = "",
    val receiverName: String = "",
    val participantUids: List<String> = emptyList(),
    val status: String = "PENDING",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GameProject(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val ownerName: String = "",
    val title: String = "",
    val summary: String = "",
    val genre: String = "OBBY",
    val thumbnailKey: String = "SKYWORLD",
    val maxPlayers: Long = 20L,
    val mechanics: List<String> = emptyList(),
    val sceneNodes: List<SceneNode> = emptyList(),
    val luauPreview: String = "",
    val visibility: String = "PUBLIC",
    val moderationStatus: String = "ACTIVE",
    val votesCount: Long = 0L,
    val improvementsCount: Long = 0L,
    val playsCount: Long = 0L,
    val forkedFromId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GameVote(
    @DocumentId val id: String = "",
    val voterId: String = "",
    val gameId: String = "",
    val rating: Long = 5L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GameImprovement(
    @DocumentId val id: String = "",
    val gameId: String = "",
    val gameOwnerId: String = "",
    val gameVisibility: String = "PUBLIC",
    val authorId: String = "",
    val authorName: String = "",
    val category: String = "GAMEPLAY",
    val title: String = "",
    val description: String = "",
    val status: String = "PROPOSED",
    val upvotes: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GameAnalyticsMetric(
    @DocumentId val id: String = "",
    val gameId: String = "",
    val ownerId: String = "",
    val dayLabel: String = "",
    val dau: Long = 0L,
    val avgSessionMinutes: Long = 0L,
    val retentionD1Percent: Long = 0L,
    val forgeCoinRevenue: Long = 0L,
    val crashRateTenths: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatRoom(
    @DocumentId val id: String = "",
    val title: String = "",
    val topic: String = "",
    val accessScope: String = "PUBLIC",
    val ownerId: String = "",
    val memberUids: List<String> = emptyList(),
    val lastMessageText: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val roomId: String = "",
    val roomAccessScope: String = "PUBLIC",
    val memberUids: List<String> = emptyList(),
    val senderId: String = "",
    val senderName: String = "",
    val text: String = "",
    val flagged: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SecureTrade(
    @DocumentId val id: String = "",
    val initiatorId: String = "",
    val initiatorName: String = "",
    val recipientId: String = "",
    val recipientName: String = "",
    val participantUids: List<String> = emptyList(),
    val offeredAssetTitle: String = "",
    val requestedAssetTitle: String = "",
    val escrowForgeCoins: Long = 0L,
    val initiatorConfirmed: Boolean = true,
    val recipientConfirmed: Boolean = false,
    val escrowHash: String = "",
    val status: String = "PENDING",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudAsset(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val ownerName: String = "",
    val title: String = "",
    val assetType: String = "MESH_3D",
    val sha256Hash: String = "",
    val originalSizeKb: Long = 1024L,
    val compressedSizeKb: Long = 256L,
    val compressionCodec: String = "DRACO",
    val storageTier: String = "WARM_CDN",
    val deduplicatedHits: Long = 0L,
    val visibility: String = "SHARED",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class EncryptedBackupRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val label: String = "",
    val algorithm: String = "AES-256-GCM/PBKDF2",
    val saltBase64: String = "",
    val ivBase64: String = "",
    val ciphertextBase64: String = "",
    val checksumSha256: String = "",
    val itemCount: Long = 0L,
    val payloadBytes: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SyncDeviceRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val deviceName: String = "",
    val platformType: String = "ANDROID",
    val syncStatus: String = "SYNCED",
    val syncVersion: Long = 1L,
    val lastSyncLabel: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ModerationReport(
    @DocumentId val id: String = "",
    val reporterId: String = "",
    val reporterName: String = "",
    val targetType: String = "GAME",
    val targetId: String = "",
    val targetTitle: String = "",
    val reason: String = "",
    val severity: String = "MEDIUM",
    val status: String = "OPEN",
    val moderatorNotes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
