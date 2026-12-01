package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BloxForgeRepository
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
import com.example.model.UiState
import com.example.security.EncryptedBackupManager
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class BloxForgeViewModel(
    private val repository: BloxForgeRepository,
    val currentUserId: String,
    initialDisplayName: String?
) : ViewModel() {

    val isAdminUser: Boolean = repository.isVerifiedAdmin()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _selectedGameForDetail = MutableStateFlow<GameProject?>(null)
    val selectedGameForDetail: StateFlow<GameProject?> = _selectedGameForDetail.asStateFlow()

    private val _selectedAnalyticsGameId = MutableStateFlow("")
    val selectedAnalyticsGameId: StateFlow<String> = _selectedAnalyticsGameId.asStateFlow()

    private val _selectedChatRoom = MutableStateFlow<ChatRoom?>(null)
    val selectedChatRoom: StateFlow<ChatRoom?> = _selectedChatRoom.asStateFlow()

    private val _decryptedBackupPreview = MutableStateFlow<String?>(null)
    val decryptedBackupPreview: StateFlow<String?> = _decryptedBackupPreview.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureUserBootstrapped(initialDisplayName)
        }
    }

    val myProfile: StateFlow<UiState<CreatorProfile?>> =
        repository.observeMyProfile(currentUserId).toUiState("Profil yüklenemedi")

    val publicGames: StateFlow<UiState<List<GameProject>>> =
        repository.observePublicGames().toUiState("Oyun kataloğu yüklenemedi")

    val myGames: StateFlow<UiState<List<GameProject>>> =
        repository.observeMyGames(currentUserId).toUiState("Projeleriniz yüklenemedi")

    val creatorsDirectory: StateFlow<UiState<List<CreatorProfile>>> =
        repository.observeCreatorsDirectory().toUiState("Geliştirici dizini yüklenemedi")

    val friends: StateFlow<UiState<List<FriendLink>>> =
        repository.observeFriends(currentUserId).toUiState("Arkadaş listesi yüklenemedi")

    val friendRequests: StateFlow<UiState<List<FriendRequest>>> =
        repository.observeFriendRequests(currentUserId).toUiState("Arkadaşlık istekleri yüklenemedi")

    val publicChatRooms: StateFlow<UiState<List<ChatRoom>>> =
        repository.observePublicChatRooms().toUiState("Sohbet odaları yüklenemedi")

    val myTrades: StateFlow<UiState<List<SecureTrade>>> =
        repository.observeMyTrades(currentUserId).toUiState("Ticaret geçmişi yüklenemedi")

    val sharedAssets: StateFlow<UiState<List<CloudAsset>>> =
        repository.observeSharedCloudAssets().toUiState("Bulut varlıkları yüklenemedi")

    val encryptedBackups: StateFlow<UiState<List<EncryptedBackupRecord>>> =
        repository.observeEncryptedBackups(currentUserId).toUiState("Şifreli yedekler yüklenemedi")

    val syncDevices: StateFlow<UiState<List<SyncDeviceRecord>>> =
        repository.observeSyncDevices(currentUserId).toUiState("Senkronizasyon cihazları yüklenemedi")

    val myReports: StateFlow<UiState<List<ModerationReport>>> =
        repository.observeMyReports(currentUserId).toUiState("Bildirimler yüklenemedi")

    val adminReports: StateFlow<UiState<List<ModerationReport>>> =
        repository.observeAdminReportsQueue().toUiState("Moderasyon kuyruğu yüklenemedi")

    val selectedGameImprovements: StateFlow<UiState<List<GameImprovement>>> =
        _selectedGameForDetail.flatMapLatest { game ->
            if (game == null) flowOf(emptyList())
            else repository.observeGameImprovements(game.id)
        }.toUiState("Geliştirme önerileri yüklenemedi")

    val selectedGameAnalytics: StateFlow<UiState<List<GameAnalyticsMetric>>> =
        _selectedAnalyticsGameId.flatMapLatest { gameId ->
            if (gameId.isBlank()) flowOf(emptyList())
            else repository.observeGameAnalytics(gameId, currentUserId)
        }.toUiState("Analitik verileri yüklenemedi")

    val activeChatMessages: StateFlow<UiState<List<ChatMessage>>> =
        _selectedChatRoom.flatMapLatest { room ->
            if (room == null) flowOf(emptyList())
            else repository.observeRoomMessages(room, currentUserId)
        }.toUiState("Mesajlar yüklenemedi")

    fun clearStatusBanner() {
        _statusBanner.value = null
    }

    fun selectGameForDetail(game: GameProject?) {
        _selectedGameForDetail.value = game
    }

    fun selectAnalyticsGame(gameId: String) {
        _selectedAnalyticsGameId.value = gameId
    }

    fun selectChatRoom(room: ChatRoom?) {
        _selectedChatRoom.value = room
    }

    fun clearDecryptedPreview() {
        _decryptedBackupPreview.value = null
    }

    private fun currentDisplayName(): String {
        val state = myProfile.value
        return (state as? UiState.Success)?.data?.displayName?.ifBlank { "Geliştirici" } ?: "Geliştirici"
    }

    private fun currentHandle(): String {
        val state = myProfile.value
        return (state as? UiState.Success)?.data?.handle?.ifBlank { "creator" } ?: "creator"
    }

    fun publishGame(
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
    ) {
        viewModelScope.launch {
            val res = repository.publishGame(
                ownerName = currentDisplayName(),
                title = title,
                summary = summary,
                genre = genre,
                thumbnailPreset = thumbnailPreset,
                maxPlayers = maxPlayers,
                mechanics = mechanics,
                sceneNodes = sceneNodes,
                luauPreview = luauPreview,
                isPublic = isPublic,
                forkedFromId = forkedFromId
            )
            _statusBanner.value = res.fold(
                onSuccess = { "Oyun taslağı yayınlandı! +120 XP ve +150 ForgeCoin kazandınız." },
                onFailure = { it.localizedMessage ?: "Oyun yayınlanamadı." }
            )
        }
    }

    fun voteForGame(gameId: String, rating: Int = 5) {
        viewModelScope.launch {
            val res = repository.voteForGame(gameId, rating)
            _statusBanner.value = res.fold(
                onSuccess = { "Topluluk oyu kaydedildi (+35 XP)." },
                onFailure = { it.localizedMessage ?: "Oy kaydedilemedi." }
            )
        }
    }

    fun submitImprovement(
        game: GameProject,
        category: ImprovementCategory,
        title: String,
        description: String
    ) {
        viewModelScope.launch {
            val res = repository.submitImprovement(
                game = game,
                authorName = currentDisplayName(),
                category = category,
                title = title,
                description = description
            )
            _statusBanner.value = res.fold(
                onSuccess = { "Geliştirme öneriniz paylaşıldı (+60 XP)." },
                onFailure = { it.localizedMessage ?: "Öneri gönderilemedi." }
            )
        }
    }

    fun upvoteImprovement(gameId: String, improvementId: String) {
        viewModelScope.launch {
            repository.upvoteImprovement(gameId, improvementId)
        }
    }

    fun updateImprovementStatus(gameId: String, improvementId: String, status: String) {
        viewModelScope.launch {
            val res = repository.updateImprovementStatus(gameId, improvementId, status)
            _statusBanner.value = res.fold(
                onSuccess = { "Öneri durumu güncellendi." },
                onFailure = { it.localizedMessage ?: "Durum güncellenemedi." }
            )
        }
    }

    fun sendFriendRequest(target: CreatorProfile) {
        viewModelScope.launch {
            val res = repository.sendFriendRequest(currentDisplayName(), currentHandle(), target)
            _statusBanner.value = res.fold(
                onSuccess = { "${target.displayName} adlı geliştiriciye arkadaşlık isteği gönderildi." },
                onFailure = { it.localizedMessage ?: "İstek gönderilemedi." }
            )
        }
    }

    fun respondToFriendRequest(request: FriendRequest, accept: Boolean) {
        viewModelScope.launch {
            val res = repository.respondToFriendRequest(request, accept)
            _statusBanner.value = res.fold(
                onSuccess = { if (accept) "Arkadaşlık isteği kabul edildi." else "İstek reddedildi." },
                onFailure = { it.localizedMessage ?: "İşlem başarısız." }
            )
        }
    }

    fun createChatRoom(title: String, topic: String) {
        viewModelScope.launch {
            val res = repository.createChatRoom(title, topic)
            _statusBanner.value = res.fold(
                onSuccess = { "Sohbet kanalı açıldı." },
                onFailure = { it.localizedMessage ?: "Kanal oluşturulamadı." }
            )
        }
    }

    fun sendChatMessage(room: ChatRoom, text: String) {
        viewModelScope.launch {
            val res = repository.sendChatMessage(room, currentDisplayName(), text)
            if (res.isFailure) {
                _statusBanner.value = res.exceptionOrNull()?.localizedMessage ?: "Mesaj gönderilemedi."
            }
        }
    }

    fun createSecureTrade(
        recipient: CreatorProfile,
        offeredAsset: String,
        requestedAsset: String,
        escrowCoins: Long
    ) {
        viewModelScope.launch {
            val res = repository.createSecureTrade(
                initiatorName = currentDisplayName(),
                recipient = recipient,
                offeredAsset = offeredAsset,
                requestedAsset = requestedAsset,
                escrowCoins = escrowCoins
            )
            _statusBanner.value = res.fold(
                onSuccess = { "Emanet korumalı ticaret teklifi oluşturuldu." },
                onFailure = { it.localizedMessage ?: "Ticaret oluşturulamadı." }
            )
        }
    }

    fun updateTradeAction(trade: SecureTrade, action: String) {
        viewModelScope.launch {
            val res = repository.confirmOrUpdateTrade(trade, action)
            _statusBanner.value = res.fold(
                onSuccess = { "Ticaret durumu güncellendi." },
                onFailure = { it.localizedMessage ?: "Ticaret güncellenemedi." }
            )
        }
    }

    fun registerCloudAsset(title: String, assetType: AssetType, originalSizeKb: Long, tier: StorageTier) {
        val currentAssets = (sharedAssets.value as? UiState.Success)?.data ?: emptyList()
        viewModelScope.launch {
            val res = repository.registerOrDeduplicateAsset(
                ownerName = currentDisplayName(),
                title = title,
                assetType = assetType,
                originalSizeKb = originalSizeKb,
                storageTier = tier,
                existingAssets = currentAssets
            )
            _statusBanner.value = res.fold(
                onSuccess = { deduplicated ->
                    if (deduplicated) "SHA-256 eşleşti: Varlık tekilleştirildi (%100 depolama tasarrufu)!"
                    else "Varlık sıkıştırılıp bulut kasasına eklendi (+70 XP)."
                },
                onFailure = { it.localizedMessage ?: "Varlık eklenemedi." }
            )
        }
    }

    fun updateAssetTier(assetId: String, tier: StorageTier) {
        viewModelScope.launch {
            val res = repository.updateAssetTier(assetId, tier)
            _statusBanner.value = res.fold(
                onSuccess = { "Depolama katmanı ${tier.labelTr} olarak güncellendi." },
                onFailure = { it.localizedMessage ?: "Katman güncellenemedi." }
            )
        }
    }

    fun createEncryptedBackup(label: String, passphrase: String) {
        val profile = (myProfile.value as? UiState.Success)?.data
        val games = (myGames.value as? UiState.Success)?.data ?: emptyList()
        val friendList = (friends.value as? UiState.Success)?.data ?: emptyList()
        val assets = ((sharedAssets.value as? UiState.Success)?.data ?: emptyList())
            .filter { it.ownerId == currentUserId }
        val trades = (myTrades.value as? UiState.Success)?.data ?: emptyList()

        viewModelScope.launch {
            val res = repository.saveEncryptedBackup(
                label = label,
                passphrase = passphrase,
                profile = profile,
                myGames = games,
                friends = friendList,
                myAssets = assets,
                myTrades = trades
            )
            _statusBanner.value = res.fold(
                onSuccess = { rec ->
                    "AES-256-GCM şifreli yedek kaydedildi (${rec.itemCount} öğe, SHA-256 doğrulamalı)."
                },
                onFailure = { it.localizedMessage ?: "Yedek oluşturulamadı." }
            )
        }
    }

    fun decryptBackupRecord(record: EncryptedBackupRecord, passphrase: String) {
        try {
            val plainJson = EncryptedBackupManager.decrypt(
                saltBase64 = record.saltBase64,
                ivBase64 = record.ivBase64,
                ciphertextBase64 = record.ciphertextBase64,
                expectedChecksumSha256 = record.checksumSha256,
                passphrase = passphrase
            )
            _decryptedBackupPreview.value = plainJson
            _statusBanner.value = "Yedek çözüldü ve SHA-256 bütünlüğü doğrulandı."
        } catch (e: Exception) {
            _statusBanner.value = "Çözme hatası: Parola yanlış veya veri bozulmuş."
        }
    }

    fun registerSyncDevice(deviceName: String, platformType: PlatformType) {
        viewModelScope.launch {
            val res = repository.registerOrSyncPlatformDevice(deviceName, platformType)
            _statusBanner.value = res.fold(
                onSuccess = { "Platform cihazı senkronizasyon ağına bağlandı." },
                onFailure = { it.localizedMessage ?: "Cihaz eklenemedi." }
            )
        }
    }

    fun syncDeviceNow(device: SyncDeviceRecord) {
        viewModelScope.launch {
            val res = repository.bumpDeviceSyncVersion(device)
            _statusBanner.value = res.fold(
                onSuccess = { "${device.deviceName} bulutla eşitlendi (v${device.syncVersion + 1})." },
                onFailure = { it.localizedMessage ?: "Senkronizasyon hatası." }
            )
        }
    }

    fun updateProfile(displayName: String, bio: String, avatarPreset: String) {
        viewModelScope.launch {
            val res = repository.updateProfile(displayName, bio, avatarPreset)
            _statusBanner.value = res.fold(
                onSuccess = { "Geliştirici profili güncellendi." },
                onFailure = { it.localizedMessage ?: "Profil güncellenemedi." }
            )
        }
    }

    fun submitModerationReport(
        targetType: ReportTargetType,
        targetId: String,
        targetTitle: String,
        reason: String,
        severity: ReportSeverity
    ) {
        viewModelScope.launch {
            val res = repository.submitModerationReport(
                reporterName = currentDisplayName(),
                targetType = targetType,
                targetId = targetId,
                targetTitle = targetTitle,
                reason = reason,
                severity = severity
            )
            _statusBanner.value = res.fold(
                onSuccess = { "Moderasyon bildiriminiz güvenle iletildi." },
                onFailure = { it.localizedMessage ?: "Bildirim gönderilemedi." }
            )
        }
    }

    fun moderateReport(report: ModerationReport, newStatus: ReportStatus, notes: String) {
        viewModelScope.launch {
            val res = repository.moderateReport(report, newStatus, notes)
            _statusBanner.value = res.fold(
                onSuccess = { "Moderasyon kararı uygulandı: ${newStatus.labelTr}." },
                onFailure = { it.localizedMessage ?: "Moderasyon işlemi başarısız." }
            )
        }
    }

    private fun <T> Flow<T>.toUiState(fallbackMsg: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, fallbackMsg, rootError)
                emit(UiState.Error(rootError.localizedMessage ?: fallbackMsg))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    private companion object {
        const val TAG = "BloxForgeVM"
    }
}
