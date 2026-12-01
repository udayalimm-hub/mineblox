package com.example.data

import android.content.Context
import android.os.Build
import com.example.R
import com.example.model.AssetType
import com.example.model.ChatMessage
import com.example.model.ChatRoom
import com.example.model.CloudAsset
import com.example.model.CreatorProfile
import com.example.model.EncryptedBackupRecord
import com.example.model.FriendLink
import com.example.model.FriendRequest
import com.example.model.GameAnalyticsMetric
import com.example.model.GameGenre
import com.example.model.GameImprovement
import com.example.model.GameProject
import com.example.model.GameVote
import com.example.model.ImprovementCategory
import com.example.model.ModerationReport
import com.example.model.PlatformType
import com.example.model.ReportSeverity
import com.example.model.ReportStatus
import com.example.model.ReportTargetType
import com.example.model.SceneNode
import com.example.model.SecureTrade
import com.example.model.StorageTier
import com.example.model.SyncDeviceRecord
import com.example.model.ThumbnailPreset
import com.example.security.EncryptedBackupManager
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.PersistentCacheSettings
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class BloxForgeRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        createConfiguredFirestore(context.applicationContext)
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Devam etmek için Google ile oturum açmalısınız.")
    }

    fun isVerifiedAdmin(): Boolean {
        val user = auth.currentUser ?: return false
        return user.isEmailVerified && user.email == "udayalimm@gmail.com"
    }

    // --- BOOTSTRAP CREATOR WORKSPACE & CROSS-PLATFORM SYNC DEVICE ---
    suspend fun ensureUserBootstrapped(displayNameHint: String?): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Oturum yok"))
        return try {
            val userRef = db.collection("users").document(uid)
            val snap = userRef.get().await()
            val safeName = (displayNameHint?.trim()?.takeIf { it.length >= 2 } ?: "Roblox Mimarı")
                .take(36)
            val safeHandle = safeName.lowercase()
                .replace(Regex("[^a-z0-9_]"), "_")
                .take(18)
                .ifBlank { "creator_${uid.take(6)}" }

            if (!snap.exists()) {
                userRef.set(
                    mapOf(
                        "userId" to uid,
                        "displayName" to safeName,
                        "handle" to safeHandle,
                        "bio" to "Mineblox üzerinde yeni nesil Roblox deneyimleri tasarlıyor.",
                        "avatarPreset" to "CYBER",
                        "level" to 1L,
                        "xp" to 120L,
                        "forgeCoins" to 600L,
                        "badges" to listOf("SOCIAL_FOUNDER"),
                        "gamesPublishedCount" to 1L,
                        "searchable" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()

                // Starter published blueprint owned by this user so Discover & Analytics are alive
                val starterGameId = "starter_${uid.take(10)}"
                val starterNodes = listOf(
                    mapOf("id" to "n1", "label" to "Başlangıç Noktası", "kind" to "SPAWN", "gridX" to 1L, "gridY" to 2L),
                    mapOf("id" to "n2", "label" to "Neon Lazer Köprü", "kind" to "OBSTACLE", "gridX" to 2L, "gridY" to 2L),
                    mapOf("id" to "n3", "label" to "Kayıt Noktası #1", "kind" to "CHECKPOINT", "gridX" to 3L, "gridY" to 1L),
                    mapOf("id" to "n4", "label" to "Forge Mağazası", "kind" to "SHOP", "gridX" to 4L, "gridY" to 3L)
                )
                db.collection("games").document(starterGameId).set(
                    mapOf(
                        "ownerId" to uid,
                        "ownerName" to safeName,
                        "title" to "Siber Gökyüzü Parkuru",
                        "summary" to "Çift zıplama, lazer engeller ve bulut lider tablosu içeren modüler Roblox obby taslağı.",
                        "genre" to "OBBY",
                        "thumbnailKey" to "CYBER",
                        "maxPlayers" to 24L,
                        "mechanics" to listOf("CHECKPOINT", "DOUBLE_JUMP", "LEADERBOARD"),
                        "sceneNodes" to starterNodes,
                        "luauPreview" to "local Players = game:GetService('Players')\nPlayers.PlayerAdded:Connect(function(plr)\n  plr:SetAttribute('Checkpoint', 1)\nend)",
                        "visibility" to "PUBLIC",
                        "moderationStatus" to "ACTIVE",
                        "votesCount" to 1L,
                        "improvementsCount" to 0L,
                        "playsCount" to 18L,
                        "forkedFromId" to "",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()

                // Analytics telemetry series for the starter game
                val telemetrySeed = listOf(
                    Triple("Pzt", 140L, 420L),
                    Triple("Sal", 185L, 560L),
                    Triple("Çar", 230L, 710L),
                    Triple("Per", 210L, 640L),
                    Triple("Cum", 310L, 980L),
                    Triple("Cmt", 420L, 1340L),
                    Triple("Paz", 390L, 1210L)
                )
                telemetrySeed.forEachIndexed { idx, (day, dau, rev) ->
                    db.collection("games").document(starterGameId)
                        .collection("analytics").document("day_$idx").set(
                            mapOf(
                                "gameId" to starterGameId,
                                "ownerId" to uid,
                                "dayLabel" to day,
                                "dau" to dau,
                                "avgSessionMinutes" to (12L + idx * 2L),
                                "retentionD1Percent" to (38L + idx * 3L).coerceAtMost(72L),
                                "forgeCoinRevenue" to rev,
                                "crashRateTenths" to (4L + (idx % 3)).toLong(),
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                }

                // Starter deduplicated Cloud Asset
                db.collection("cloud_assets").document("asset_${uid.take(8)}_mesh").set(
                    mapOf(
                        "ownerId" to uid,
                        "ownerName" to safeName,
                        "title" to "NeonPlatform_Modular.glb",
                        "assetType" to "MESH_3D",
                        "sha256Hash" to EncryptedBackupManager.sha256Hex("NeonPlatform_Modular_${uid.take(4)}"),
                        "originalSizeKb" to 8400L,
                        "compressedSizeKb" to 1680L,
                        "compressionCodec" to "DRACO",
                        "storageTier" to "WARM_CDN",
                        "deduplicatedHits" to 3L,
                        "visibility" to "SHARED",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            // Ensure current Android device is registered for Cross-Platform Sync
            val androidDeviceId = "android_${Build.MODEL.replace(Regex("[^a-zA-Z0-9]"), "_").take(20)}"
            val devRef = userRef.collection("sync_devices").document(androidDeviceId)
            val devSnap = devRef.get().await()
            if (!devSnap.exists()) {
                devRef.set(
                    mapOf(
                        "userId" to uid,
                        "deviceName" to "${Build.MANUFACTURER} ${Build.MODEL}".take(50),
                        "platformType" to "ANDROID",
                        "syncStatus" to "SYNCED",
                        "syncVersion" to 1L,
                        "lastSyncLabel" to "Çevrimiçi senkronize",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            // Ensure public community chat rooms exist
            val lobbyRef = db.collection("chat_rooms").document("room_genel_lobby")
            if (!lobbyRef.get().await().exists()) {
                lobbyRef.set(
                    mapOf(
                        "title" to "#genel-gelistiriciler",
                        "topic" to "Roblox oyun mekaniği, Luau scriptleri ve takım bulma kanalı",
                        "accessScope" to "PUBLIC",
                        "ownerId" to uid,
                        "memberUids" to listOf(uid),
                        "lastMessageText" to "Mineblox topluluk lobisine hoş geldiniz!",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$uid")
            Result.failure(e)
        }
    }

    // --- PROFILE & BADGES ---
    fun observeMyProfile(uid: String): Flow<CreatorProfile?> =
        db.collection("users").document(uid)
            .snapshots()
            .map { it.toObject(CreatorProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { error -> logFlowError(error, OperationType.GET, "users/$uid", uid); throw error }

    fun observeCreatorsDirectory(): Flow<List<CreatorProfile>> =
        db.collection("users")
            .whereEqualTo("searchable", true)
            .snapshots()
            .map { snap -> snap.toObjects(CreatorProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { error -> logFlowError(error, OperationType.LIST, "users", auth.currentUser?.uid); throw error }

    suspend fun updateProfile(displayName: String, bio: String, avatarPreset: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Oturum yok"))
        return try {
            require(displayName.trim().length in 2..40) { "İsim 2-40 karakter olmalıdır." }
            require(bio.trim().length <= 200) { "Biyografi en fazla 200 karakter olabilir." }
            db.collection("users").document(uid).update(
                mapOf(
                    "displayName" to displayName.trim(),
                    "bio" to bio.trim(),
                    "avatarPreset" to avatarPreset,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            Result.failure(e)
        }
    }

    private suspend fun awardBadgeAndXp(uid: String, badgeId: String, xpGain: Long, coinGain: Long) {
        val userRef = db.collection("users").document(uid)
        val snap = userRef.get().await()
        val profile = snap.toObject(CreatorProfile::class.java) ?: return
        val newBadges = (profile.badges + badgeId).distinct().take(15)
        val newXp = profile.xp + xpGain
        val newLevel = (newXp / 250L) + 1L
        userRef.update(
            mapOf(
                "badges" to newBadges,
                "xp" to newXp,
                "level" to newLevel,
                "forgeCoins" to (profile.forgeCoins + coinGain),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    // --- GAMES: DISCOVER, STUDIO, VOTING & COLLABORATIVE IMPROVEMENTS ---
    fun observePublicGames(): Flow<List<GameProject>> =
        db.collection("games")
            .whereEqualTo("visibility", "PUBLIC")
            .snapshots()
            .map { snap ->
                snap.toObjects(GameProject::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.votesCount }
            }
            .catch { error -> logFlowError(error, OperationType.LIST, "games", auth.currentUser?.uid); throw error }

    fun observeMyGames(uid: String): Flow<List<GameProject>> =
        db.collection("games")
            .whereEqualTo("ownerId", uid)
            .snapshots()
            .map { snap -> snap.toObjects(GameProject::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { error -> logFlowError(error, OperationType.LIST, "games", uid); throw error }

    fun observeGameImprovements(gameId: String): Flow<List<GameImprovement>> = flow {
        if (gameId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection("games").document(gameId).collection("improvements")
                .whereEqualTo("gameVisibility", "PUBLIC")
                .snapshots()
                .map { snap ->
                    snap.toObjects(GameImprovement::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.upvotes }
                }
                .catch { error ->
                    logFlowError(error, OperationType.LIST, "games/$gameId/improvements", auth.currentUser?.uid)
                    throw error
                }
        )
    }

    fun observeGameAnalytics(gameId: String, ownerId: String): Flow<List<GameAnalyticsMetric>> = flow {
        if (gameId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection("games").document(gameId).collection("analytics")
                .whereEqualTo("ownerId", ownerId)
                .snapshots()
                .map { snap -> snap.toObjects(GameAnalyticsMetric::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    logFlowError(error, OperationType.LIST, "games/$gameId/analytics", ownerId)
                    throw error
                }
        )
    }

    suspend fun publishGame(
        ownerName: String,
        title: String,
        summary: String,
        genre: GameGenre,
        thumbnailPreset: ThumbnailPreset,
        maxPlayers: Int,
        mechanics: List<String>,
        sceneNodes: List<SceneNode>,
        luauPreview: String,
        isPublic: Boolean,
        forkedFromId: String = ""
    ): Result<String> {
        var docPath = "games"
        return try {
            val uid = requireUserId()
            require(title.trim().length in 3..60) { "Oyun adı 3-60 karakter olmalıdır." }
            require(summary.trim().length in 5..300) { "Açıklama 5-300 karakter olmalıdır." }
            val gameRef = db.collection("games").document()
            docPath = gameRef.path
            val nodeMaps = sceneNodes.take(30).map { node ->
                mapOf(
                    "id" to node.id,
                    "label" to node.label.take(30),
                    "kind" to node.kind,
                    "gridX" to node.gridX,
                    "gridY" to node.gridY
                )
            }
            gameRef.set(
                mapOf(
                    "ownerId" to uid,
                    "ownerName" to ownerName.take(40).ifBlank { "Geliştirici" },
                    "title" to title.trim(),
                    "summary" to summary.trim(),
                    "genre" to genre.name,
                    "thumbnailKey" to thumbnailPreset.name,
                    "maxPlayers" to maxPlayers.coerceIn(1, 100).toLong(),
                    "mechanics" to mechanics.take(10),
                    "sceneNodes" to nodeMaps,
                    "luauPreview" to luauPreview.take(2000),
                    "visibility" to if (isPublic) "PUBLIC" else "PRIVATE",
                    "moderationStatus" to "ACTIVE",
                    "votesCount" to 0L,
                    "improvementsCount" to 0L,
                    "playsCount" to 1L,
                    "forkedFromId" to forkedFromId.take(128),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            // Seed initial 5-day developer analytics for this new game
            val baseDau = if (isPublic) 85L else 12L
            listOf("Pzt", "Sal", "Çar", "Per", "Cum").forEachIndexed { idx, day ->
                gameRef.collection("analytics").document("d_$idx").set(
                    mapOf(
                        "gameId" to gameRef.id,
                        "ownerId" to uid,
                        "dayLabel" to day,
                        "dau" to (baseDau + idx * 28L),
                        "avgSessionMinutes" to (10L + idx * 2L),
                        "retentionD1Percent" to (35L + idx * 4L),
                        "forgeCoinRevenue" to (120L + idx * 95L),
                        "crashRateTenths" to 3L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            db.collection("users").document(uid).update(
                mapOf(
                    "gamesPublishedCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            awardBadgeAndXp(uid, "FIRST_GAME", 120L, 150L)
            Result.success(gameRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun voteForGame(gameId: String, rating: Int = 5): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Oturum yok"))
        val votePath = "games/$gameId/votes/$uid"
        return try {
            require(gameId.isNotBlank())
            val voteRef = db.document(votePath)
            val existingVote = voteRef.get().await()
            val gameRef = db.collection("games").document(gameId)
            if (!existingVote.exists()) {
                voteRef.set(
                    mapOf(
                        "voterId" to uid,
                        "gameId" to gameId,
                        "rating" to rating.coerceIn(1, 5).toLong(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                gameRef.update(
                    mapOf(
                        "votesCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                awardBadgeAndXp(uid, "COMMUNITY_VOTER", 35L, 25L)
            } else {
                voteRef.update(
                    mapOf(
                        "rating" to rating.coerceIn(1, 5).toLong(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, votePath)
            Result.failure(e)
        }
    }

    suspend fun submitImprovement(
        game: GameProject,
        authorName: String,
        category: ImprovementCategory,
        title: String,
        description: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Oturum yok"))
        val path = "games/${game.id}/improvements"
        return try {
            require(title.trim().length in 3..80) { "Öneri başlığı 3-80 karakter olmalıdır." }
            require(description.trim().length in 5..400) { "Öneri detayı 5-400 karakter olmalıdır." }
            val ref = db.collection("games").document(game.id).collection("improvements").document()
            ref.set(
                mapOf(
                    "gameId" to game.id,
                    "gameOwnerId" to game.ownerId,
                    "gameVisibility" to game.visibility,
                    "authorId" to uid,
                    "authorName" to authorName.take(40).ifBlank { "Katkıcı" },
                    "category" to category.name,
                    "title" to title.trim(),
                    "description" to description.trim(),
                    "status" to "PROPOSED",
                    "upvotes" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            db.collection("games").document(game.id).update(
                mapOf(
                    "improvementsCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            awardBadgeAndXp(uid, "PATCH_CONTRIBUTOR", 60L, 45L)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun upvoteImprovement(gameId: String, improvementId: String): Result<Unit> {
        val path = "games/$gameId/improvements/$improvementId"
        return try {
            requireUserId()
            db.document(path).update(
                mapOf(
                    "upvotes" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateImprovementStatus(gameId: String, improvementId: String, status: String): Result<Unit> {
        val path = "games/$gameId/improvements/$improvementId"
        return try {
            requireUserId()
            db.document(path).update(
                mapOf(
                    "status" to status,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- FRIENDS & CHAT ---
    fun observeFriends(uid: String): Flow<List<FriendLink>> =
        db.collection("users").document(uid).collection("friends")
            .snapshots()
            .map { snap -> snap.toObjects(FriendLink::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { error -> logFlowError(error, OperationType.LIST, "users/$uid/friends", uid); throw error }

    fun observeFriendRequests(uid: String): Flow<List<FriendRequest>> =
        db.collection("friend_requests")
            .whereArrayContains("participantUids", uid)
            .snapshots()
            .map { snap -> snap.toObjects(FriendRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { error -> logFlowError(error, OperationType.LIST, "friend_requests", uid); throw error }

    suspend fun sendFriendRequest(
        senderName: String,
        senderHandle: String,
        targetProfile: CreatorProfile
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Oturum yok"))
        return try {
            require(targetProfile.userId != uid) { "Kendinize arkadaşlık isteği gönderemezsiniz." }
            val pairId = listOf(uid, targetProfile.userId).sorted().joinToString("_")
            db.collection("friend_requests").document(pairId).set(
                mapOf(
                    "senderId" to uid,
                    "senderName" to senderName.take(40).ifBlank { "Oyuncu" },
                    "senderHandle" to senderHandle.take(24).ifBlank { "oyuncu" },
                    "receiverId" to targetProfile.userId,
                    "receiverName" to targetProfile.displayName.take(40),
                    "participantUids" to listOf(uid, targetProfile.userId),
                    "status" to "PENDING",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "friend_requests")
            Result.failure(e)
        }
    }

    suspend fun respondToFriendRequest(request: FriendRequest, accept: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Oturum yok"))
        return try {
            val newStatus = if (accept) "ACCEPTED" else "DECLINED"
            db.collection("friend_requests").document(request.id).update(
                mapOf(
                    "status" to newStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            if (accept) {
                db.collection("users").document(uid).collection("friends").document(request.senderId).set(
                    mapOf(
                        "friendId" to request.senderId,
                        "friendName" to request.senderName,
                        "friendHandle" to request.senderHandle,
                        "friendAvatar" to "KNIGHT",
                        "statusLabel" to "Arkadaş Eklendi",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "friend_requests/${request.id}")
            Result.failure(e)
        }
    }

    fun observePublicChatRooms(): Flow<List<ChatRoom>> =
        db.collection("chat_rooms")
            .whereEqualTo("accessScope", "PUBLIC")
            .snapshots()
            .map { snap -> snap.toObjects(ChatRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { error -> logFlowError(error, OperationType.LIST, "chat_rooms", auth.currentUser?.uid); throw error }

    fun observePrivateChatRooms(uid: String): Flow<List<ChatRoom>> =
        db.collection("chat_rooms")
            .whereArrayContains("memberUids", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(ChatRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .filter { it.accessScope == "PRIVATE" }
            }
            .catch { error -> logFlowError(error, OperationType.LIST, "chat_rooms", uid); throw error }

    fun observeRoomMessages(room: ChatRoom, uid: String): Flow<List<ChatMessage>> {
        val col = db.collection("chat_rooms").document(room.id).collection("messages")
        val query = if (room.accessScope == "PUBLIC") {
            col.whereEqualTo("roomAccessScope", "PUBLIC")
        } else {
            col.whereArrayContains("memberUids", uid)
        }
        return query.snapshots()
            .map { snap ->
                snap.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.createdAt?.seconds ?: Long.MAX_VALUE }
            }
            .catch { error ->
                logFlowError(error, OperationType.LIST, "chat_rooms/${room.id}/messages", uid)
                throw error
            }
    }

    suspend fun createChatRoom(title: String, topic: String): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Oturum yok"))
        return try {
            require(title.trim().length in 2..60) { "Oda adı 2-60 karakter olmalıdır." }
            val ref = db.collection("chat_rooms").document()
            ref.set(
                mapOf(
                    "title" to title.trim(),
                    "topic" to topic.trim().take(140),
                    "accessScope" to "PUBLIC",
                    "ownerId" to uid,
                    "memberUids" to listOf(uid),
                    "lastMessageText" to "Oda oluşturuldu",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "chat_rooms")
            Result.failure(e)
        }
    }

    suspend fun sendChatMessage(room: ChatRoom, senderName: String, text: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Oturum yok"))
        val path = "chat_rooms/${room.id}/messages"
        return try {
            require(text.trim().length in 1..500) { "Mesaj 1-500 karakter olmalıdır." }
            val msgRef = db.collection("chat_rooms").document(room.id).collection("messages").document()
            val members = if (room.memberUids.contains(uid)) room.memberUids else (room.memberUids + uid).take(20)
            msgRef.set(
                mapOf(
                    "roomId" to room.id,
                    "roomAccessScope" to room.accessScope,
                    "memberUids" to members,
                    "senderId" to uid,
                    "senderName" to senderName.take(40).ifBlank { "Oyuncu" },
                    "text" to text.trim(),
                    "flagged" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            db.collection("chat_rooms").document(room.id).update(
                mapOf(
                    "lastMessageText" to text.trim().take(180),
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

    // --- SECURE ESCROW TRADING ---
    fun observeMyTrades(uid: String): Flow<List<SecureTrade>> =
        db.collection("trades")
            .whereArrayContains("participantUids", uid)
            .snapshots()
            .map { snap -> snap.toObjects(SecureTrade::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { error -> logFlowError(error, OperationType.LIST, "trades", uid); throw error }

    suspend fun createSecureTrade(
        initiatorName: String,
        recipient: CreatorProfile,
        offeredAsset: String,
        requestedAsset: String,
        escrowCoins: Long
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Oturum yok"))
        return try {
            require(recipient.userId != uid) { "Kendinizle ticaret başlatamazsınız." }
            require(offeredAsset.trim().length in 2..80) { "Teklif edilen varlık adı geçersiz." }
            require(requestedAsset.trim().length in 2..80) { "Talep edilen varlık adı geçersiz." }
            val safeCoins = escrowCoins.coerceIn(0L, 100_000L)
            val hash = EncryptedBackupManager.sha256Hex(
                "$uid|${recipient.userId}|$offeredAsset|$requestedAsset|$safeCoins|${System.currentTimeMillis()}"
            ).take(24)

            db.collection("trades").document().set(
                mapOf(
                    "initiatorId" to uid,
                    "initiatorName" to initiatorName.take(40).ifBlank { "Satıcı" },
                    "recipientId" to recipient.userId,
                    "recipientName" to recipient.displayName.take(40),
                    "participantUids" to listOf(uid, recipient.userId),
                    "offeredAssetTitle" to offeredAsset.trim(),
                    "requestedAssetTitle" to requestedAsset.trim(),
                    "escrowForgeCoins" to safeCoins,
                    "initiatorConfirmed" to true,
                    "recipientConfirmed" to false,
                    "escrowHash" to hash,
                    "status" to "PENDING",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            awardBadgeAndXp(uid, "SAFE_TRADER", 80L, 50L)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "trades")
            Result.failure(e)
        }
    }

    suspend fun confirmOrUpdateTrade(trade: SecureTrade, action: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Oturum yok"))
        val path = "trades/${trade.id}"
        return try {
            val updates = when (action) {
                "CONFIRM" -> {
                    val initConf = trade.initiatorConfirmed || (uid == trade.initiatorId)
                    val recConf = trade.recipientConfirmed || (uid == trade.recipientId)
                    val nextStatus = if (initConf && recConf) "COMPLETED" else "LOCKED"
                    mapOf(
                        "initiatorConfirmed" to initConf,
                        "recipientConfirmed" to recConf,
                        "status" to nextStatus,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                }
                "CANCEL" -> mapOf(
                    "status" to "CANCELLED",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                else -> mapOf(
                    "status" to "DISPUTED",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            }
            db.document(path).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- CLOUD ASSET MANAGEMENT (COST OPTIMIZATION & DEDUPLICATION) ---
    fun observeSharedCloudAssets(): Flow<List<CloudAsset>> =
        db.collection("cloud_assets")
            .whereEqualTo("visibility", "SHARED")
            .snapshots()
            .map { snap -> snap.toObjects(CloudAsset::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { error -> logFlowError(error, OperationType.LIST, "cloud_assets", auth.currentUser?.uid); throw error }

    fun observeMyCloudAssets(uid: String): Flow<List<CloudAsset>> =
        db.collection("cloud_assets")
            .whereEqualTo("ownerId", uid)
            .snapshots()
            .map { snap -> snap.toObjects(CloudAsset::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { error -> logFlowError(error, OperationType.LIST, "cloud_assets", uid); throw error }

    suspend fun registerOrDeduplicateAsset(
        ownerName: String,
        title: String,
        assetType: AssetType,
        originalSizeKb: Long,
        storageTier: StorageTier,
        existingAssets: List<CloudAsset>
    ): Result<Boolean> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Oturum yok"))
        return try {
            require(title.trim().length in 2..60) { "Varlık adı 2-60 karakter olmalıdır." }
            val safeOrigKb = originalSizeKb.coerceIn(10L, 2_000_000L)
            val hash = EncryptedBackupManager.sha256Hex(title.trim().lowercase() + "|" + assetType.name)

            val duplicate = existingAssets.firstOrNull { it.sha256Hash == hash }
            if (duplicate != null) {
                db.collection("cloud_assets").document(duplicate.id).update(
                    mapOf(
                        "deduplicatedHits" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                return Result.success(true) // Deduplicated! Zero new storage cost
            }

            val ratio = when (assetType) {
                AssetType.MESH_3D -> 0.22
                AssetType.TEXTURE_PBR -> 0.28
                AssetType.AUDIO_SFX -> 0.35
                AssetType.LUAU_MODULE -> 0.45
            }
            val compressedKb = (safeOrigKb * ratio).toLong().coerceAtLeast(1L).coerceAtMost(safeOrigKb)

            db.collection("cloud_assets").document().set(
                mapOf(
                    "ownerId" to uid,
                    "ownerName" to ownerName.take(40).ifBlank { "Geliştirici" },
                    "title" to title.trim(),
                    "assetType" to assetType.name,
                    "sha256Hash" to hash,
                    "originalSizeKb" to safeOrigKb,
                    "compressedSizeKb" to compressedKb,
                    "compressionCodec" to assetType.defaultCodec,
                    "storageTier" to storageTier.name,
                    "deduplicatedHits" to 0L,
                    "visibility" to "SHARED",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            awardBadgeAndXp(uid, "CLOUD_OPTIMIZER", 70L, 60L)
            Result.success(false)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "cloud_assets")
            Result.failure(e)
        }
    }

    suspend fun updateAssetTier(assetId: String, tier: StorageTier): Result<Unit> {
        val path = "cloud_assets/$assetId"
        return try {
            requireUserId()
            db.document(path).update(
                mapOf(
                    "storageTier" to tier.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- ENCRYPTED BACKUP & CROSS-PLATFORM SYNC ---
    fun observeEncryptedBackups(uid: String): Flow<List<EncryptedBackupRecord>> =
        db.collection("users").document(uid).collection("encrypted_backups")
            .snapshots()
            .map { snap -> snap.toObjects(EncryptedBackupRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { error -> logFlowError(error, OperationType.LIST, "users/$uid/encrypted_backups", uid); throw error }

    suspend fun saveEncryptedBackup(
        label: String,
        passphrase: String,
        profile: CreatorProfile?,
        myGames: List<GameProject>,
        friends: List<FriendLink>,
        myAssets: List<CloudAsset>,
        myTrades: List<SecureTrade>
    ): Result<EncryptedBackupRecord> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Oturum yok"))
        val path = "users/$uid/encrypted_backups"
        return try {
            require(label.trim().length in 1..80) { "Yedek etiketi boş olamaz." }
            val (jsonBundle, itemCount) = EncryptedBackupManager.buildUserDataBundleJson(
                profile, myGames, friends, myAssets, myTrades
            )
            val encrypted = EncryptedBackupManager.encrypt(jsonBundle, passphrase, itemCount)
            val ref = db.collection("users").document(uid).collection("encrypted_backups").document()
            ref.set(
                mapOf(
                    "userId" to uid,
                    "label" to label.trim(),
                    "algorithm" to "AES-256-GCM/PBKDF2",
                    "saltBase64" to encrypted.saltBase64,
                    "ivBase64" to encrypted.ivBase64,
                    "ciphertextBase64" to encrypted.ciphertextBase64,
                    "checksumSha256" to encrypted.checksumSha256,
                    "itemCount" to encrypted.itemCount,
                    "payloadBytes" to encrypted.payloadBytes,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            awardBadgeAndXp(uid, "VAULT_GUARDIAN", 90L, 75L)
            Result.success(
                EncryptedBackupRecord(
                    id = ref.id,
                    userId = uid,
                    label = label.trim(),
                    saltBase64 = encrypted.saltBase64,
                    ivBase64 = encrypted.ivBase64,
                    ciphertextBase64 = encrypted.ciphertextBase64,
                    checksumSha256 = encrypted.checksumSha256,
                    itemCount = encrypted.itemCount,
                    payloadBytes = encrypted.payloadBytes
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    fun observeSyncDevices(uid: String): Flow<List<SyncDeviceRecord>> =
        db.collection("users").document(uid).collection("sync_devices")
            .snapshots()
            .map { snap -> snap.toObjects(SyncDeviceRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { error -> logFlowError(error, OperationType.LIST, "users/$uid/sync_devices", uid); throw error }

    suspend fun registerOrSyncPlatformDevice(
        deviceName: String,
        platformType: PlatformType
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Oturum yok"))
        return try {
            require(deviceName.trim().length in 2..60) { "Cihaz adı 2-60 karakter olmalıdır." }
            val docId = "${platformType.name.lowercase()}_${UUID.randomUUID().toString().take(8)}"
            db.collection("users").document(uid).collection("sync_devices").document(docId).set(
                mapOf(
                    "userId" to uid,
                    "deviceName" to deviceName.trim(),
                    "platformType" to platformType.name,
                    "syncStatus" to "SYNCED",
                    "syncVersion" to 1L,
                    "lastSyncLabel" to "Az önce eşitlendi",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "users/$uid/sync_devices")
            Result.failure(e)
        }
    }

    suspend fun bumpDeviceSyncVersion(device: SyncDeviceRecord): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Oturum yok"))
        val path = "users/$uid/sync_devices/${device.id}"
        return try {
            db.document(path).update(
                mapOf(
                    "syncStatus" to "SYNCED",
                    "syncVersion" to (device.syncVersion + 1L),
                    "lastSyncLabel" to "Bulut v${device.syncVersion + 1} eşitlendi",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- MODERATION TOOLS ---
    fun observeMyReports(uid: String): Flow<List<ModerationReport>> =
        db.collection("moderation_reports")
            .whereEqualTo("reporterId", uid)
            .snapshots()
            .map { snap -> snap.toObjects(ModerationReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { error -> logFlowError(error, OperationType.LIST, "moderation_reports", uid); throw error }

    fun observeAdminReportsQueue(): Flow<List<ModerationReport>> = flow {
        if (!isVerifiedAdmin()) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection("moderation_reports")
                .snapshots()
                .map { snap -> snap.toObjects(ModerationReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    logFlowError(error, OperationType.LIST, "moderation_reports", auth.currentUser?.uid)
                    throw error
                }
        )
    }

    suspend fun submitModerationReport(
        reporterName: String,
        targetType: ReportTargetType,
        targetId: String,
        targetTitle: String,
        reason: String,
        severity: ReportSeverity
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Oturum yok"))
        return try {
            require(reason.trim().length in 3..300) { "Bildirim nedeni 3-300 karakter olmalıdır." }
            db.collection("moderation_reports").document().set(
                mapOf(
                    "reporterId" to uid,
                    "reporterName" to reporterName.take(40).ifBlank { "Kullanıcı" },
                    "targetType" to targetType.name,
                    "targetId" to targetId.take(128),
                    "targetTitle" to targetTitle.take(80).ifBlank { "İçerik" },
                    "reason" to reason.trim(),
                    "severity" to severity.name,
                    "status" to "OPEN",
                    "moderatorNotes" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "moderation_reports")
            Result.failure(e)
        }
    }

    suspend fun moderateReport(report: ModerationReport, newStatus: ReportStatus, notes: String): Result<Unit> {
        val path = "moderation_reports/${report.id}"
        return try {
            requireUserId()
            db.document(path).update(
                mapOf(
                    "status" to newStatus.name,
                    "moderatorNotes" to notes.trim().take(300),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            if (newStatus == ReportStatus.RESOLVED && report.targetType == "GAME") {
                db.collection("games").document(report.targetId).update(
                    mapOf(
                        "moderationStatus" to "UNDER_REVIEW",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private fun logFlowError(error: Throwable, op: OperationType, path: String, expectedUid: String?) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) return
        val ex = firestoreError ?: (error as? Exception)
        if (ex != null && (expectedUid == null || auth.currentUser?.uid == expectedUid)) {
            handleFirestoreError(ex, op, path)
        }
    }

    companion object {
        fun createConfiguredFirestore(context: Context): FirebaseFirestore {
            val dbId = context.getString(R.string.firestore_database_id)
            val instance = FirebaseFirestore.getInstance(dbId)
            try {
                val settings = FirebaseFirestoreSettings.Builder()
                    .setLocalCacheSettings(PersistentCacheSettings.newBuilder().build())
                    .build()
                instance.firestoreSettings = settings
            } catch (_: IllegalStateException) {
                // Settings already applied to this instance
            }
            return instance
        }
    }
}
