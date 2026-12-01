package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.EnhancedEncryption
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.model.AssetType
import com.example.model.CloudAsset
import com.example.model.EncryptedBackupRecord
import com.example.model.PlatformType
import com.example.model.StorageTier
import com.example.model.SyncDeviceRecord
import com.example.model.UiState
import com.example.ui.components.MetricTileCard
import com.example.ui.components.StateContainer
import com.example.ui.components.StatusPill
import com.example.ui.theme.CobaltIndigo
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.ForgeAmber

@Composable
fun CloudVaultScreen(
    currentUserId: String,
    assetsState: UiState<List<CloudAsset>>,
    backupsState: UiState<List<EncryptedBackupRecord>>,
    syncDevicesState: UiState<List<SyncDeviceRecord>>,
    decryptedBackupPreview: String?,
    onRegisterAsset: (String, AssetType, Long, StorageTier) -> Unit,
    onUpdateAssetTier: (String, StorageTier) -> Unit,
    onCreateEncryptedBackup: (String, String) -> Unit,
    onDecryptBackup: (EncryptedBackupRecord, String) -> Unit,
    onClearDecryptedPreview: () -> Unit,
    onRegisterSyncDevice: (String, PlatformType) -> Unit,
    onSyncDeviceNow: (SyncDeviceRecord) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }

    Column(modifier = Modifier.fillMaxSize()) {
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            SegmentedButton(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 3),
                icon = { Icon(Icons.Filled.CloudQueue, contentDescription = null) },
                modifier = Modifier.testTag("tab_cloud_assets")
            ) {
                Text("Varlıklar")
            }
            SegmentedButton(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 3),
                icon = { Icon(Icons.Filled.EnhancedEncryption, contentDescription = null) },
                modifier = Modifier.testTag("tab_cloud_backup")
            ) {
                Text("Şifreli Yedek")
            }
            SegmentedButton(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                shape = SegmentedButtonDefaults.itemShape(index = 2, count = 3),
                icon = { Icon(Icons.Filled.Devices, contentDescription = null) },
                modifier = Modifier.testTag("tab_cloud_sync")
            ) {
                Text("Senkron")
            }
        }

        when (selectedTab) {
            0 -> CloudAssetsCostTab(
                currentUserId = currentUserId,
                assetsState = assetsState,
                onRegisterAsset = onRegisterAsset,
                onUpdateTier = onUpdateAssetTier
            )
            1 -> EncryptedBackupTab(
                backupsState = backupsState,
                decryptedPreview = decryptedBackupPreview,
                onCreateBackup = onCreateEncryptedBackup,
                onDecryptBackup = onDecryptBackup,
                onClearPreview = onClearDecryptedPreview
            )
            else -> CrossPlatformSyncTab(
                devicesState = syncDevicesState,
                onRegisterDevice = onRegisterSyncDevice,
                onSyncNow = onSyncDeviceNow
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CloudAssetsCostTab(
    currentUserId: String,
    assetsState: UiState<List<CloudAsset>>,
    onRegisterAsset: (String, AssetType, Long, StorageTier) -> Unit,
    onUpdateTier: (String, StorageTier) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var sizeKbText by remember { mutableStateOf("6400") }
    var assetType by remember { mutableStateOf(AssetType.MESH_3D) }
    var storageTier by remember { mutableStateOf(StorageTier.WARM_CDN) }

    val assets = (assetsState as? UiState.Success)?.data ?: emptyList()
    val rawTotalKb = assets.sumOf { it.originalSizeKb * (1L + it.deduplicatedHits) }
    val compressedTotalKb = assets.sumOf { it.compressedSizeKb }
    val savingsRatio = if (rawTotalKb > 0) ((rawTotalKb - compressedTotalKb).toFloat() / rawTotalKb.toFloat()).coerceIn(0f, 1f) else 0f
    val monthlyBaselineUsd = (rawTotalKb / 1024.0 / 1024.0) * 0.12 * 100.0 // scaled for game studio bandwidth+storage
    val monthlyOptimizedUsd = assets.sumOf {
        (it.compressedSizeKb / 1024.0 / 1024.0) * StorageTier.safeValueOf(it.storageTier).monthlyPerGbUsd * 100.0
    }
    val monthlySavedUsd = (monthlyBaselineUsd - monthlyOptimizedUsd).coerceAtLeast(0.0)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Bulut Maliyet Optimizasyonu & Tekilleştirme", style = MaterialTheme.typography.titleMedium)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MetricTileCard(
                            label = "Depolama Tasarrufu",
                            value = "%${(savingsRatio * 100).toInt()}",
                            accent = EmeraldSuccess,
                            modifier = Modifier.weight(1f)
                        )
                        MetricTileCard(
                            label = "Tahmini Aylık Tasarruf",
                            value = "$${"%.2f".format(monthlySavedUsd)}",
                            accent = ElectricCyan,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    LinearProgressIndicator(
                        progress = { savingsRatio },
                        color = EmeraldSuccess,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                    )
                    Text(
                        text = "Ham: ${rawTotalKb / 1024} MB -> Optimize: ${compressedTotalKb / 1024} MB • SHA-256 Tekilleştirme Aktif",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Yeni Bulut Varlığı Ekle / Tekilleştir", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it.take(60) },
                        label = { Text("Varlık Dosya Adı") },
                        placeholder = { Text("Örn: SciFiReactor_v2.glb") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("asset_title_input")
                    )
                    OutlinedTextField(
                        value = sizeKbText,
                        onValueChange = { sizeKbText = it.filter { c -> c.isDigit() }.take(7) },
                        label = { Text("Ham Boyut (KB)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        AssetType.entries.forEach { t ->
                            FilterChip(
                                selected = assetType == t,
                                onClick = { assetType = t },
                                label = { Text(t.labelTr) }
                            )
                        }
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        StorageTier.entries.forEach { tier ->
                            FilterChip(
                                selected = storageTier == tier,
                                onClick = { storageTier = tier },
                                label = { Text(tier.labelTr) }
                            )
                        }
                    }
                    Button(
                        onClick = {
                            onRegisterAsset(
                                title,
                                assetType,
                                sizeKbText.toLongOrNull() ?: 1024L,
                                storageTier
                            )
                            title = ""
                        },
                        enabled = title.trim().length >= 2,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("register_asset_button")
                    ) {
                        Text("Sıkıştır ve Bulut Havuzuna Kaydet")
                    }
                }
            }
        }

        item {
            Text("Paylaşılan & Tekilleştirilmiş Varlık Havuzu", style = MaterialTheme.typography.titleMedium)
            StateContainer(
                state = assetsState,
                emptyCheck = { it.isEmpty() },
                emptyTitle = "Henüz bulut varlığı yok",
                emptySubtitle = "3D model, PBR doku veya Luau modülü ekleyerek sunucu maliyetini düşürün."
            ) { list ->
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    list.forEach { asset ->
                        val tierEnum = StorageTier.safeValueOf(asset.storageTier)
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(asset.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    StatusPill(
                                        text = asset.compressionCodec,
                                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                                Text(
                                    text = "${asset.originalSizeKb} KB -> ${asset.compressedSizeKb} KB • ${asset.deduplicatedHits}x Tekilleştirme",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = EmeraldSuccess
                                )
                                Text(
                                    text = "SHA-256: ${asset.sha256Hash.take(24)}...",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (asset.ownerId == currentUserId) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        StorageTier.entries.forEach { t ->
                                            FilterChip(
                                                selected = tierEnum == t,
                                                onClick = { onUpdateTier(asset.id, t) },
                                                label = { Text(t.labelTr.substringBefore(" ")) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EncryptedBackupTab(
    backupsState: UiState<List<EncryptedBackupRecord>>,
    decryptedPreview: String?,
    onCreateBackup: (String, String) -> Unit,
    onDecryptBackup: (EncryptedBackupRecord, String) -> Unit,
    onClearPreview: () -> Unit
) {
    var label by remember { mutableStateOf("Tam Stüdyo Yedeği") }
    var passphrase by remember { mutableStateOf("") }
    var showPassphrase by remember { mutableStateOf(false) }
    var targetToDecrypt by remember { mutableStateOf<EncryptedBackupRecord?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.EnhancedEncryption, contentDescription = null, tint = ElectricCyan)
                        Text("AES-256-GCM Şifreli Yedekleme Kasası", style = MaterialTheme.typography.titleMedium)
                    }
                    Text(
                        text = "Tüm profiliniz, oyunlarınız, arkadaşlarınız, bulut varlıklarınız ve ticaret geçmişiniz cihazınızda PBKDF2-SHA256 + AES-256-GCM ile şifrelenip bulutta saklanır.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = label,
                        onValueChange = { label = it.take(80) },
                        label = { Text("Yedek Etiketi") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = passphrase,
                        onValueChange = { passphrase = it },
                        label = { Text("Kasa Şifreleme Parolası (min 6 karakter)") },
                        singleLine = true,
                        visualTransformation = if (showPassphrase) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showPassphrase = !showPassphrase }) {
                                Icon(
                                    imageVector = if (showPassphrase) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                    contentDescription = "Parolayı göster/gizle"
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("backup_passphrase_input")
                    )
                    Button(
                        onClick = {
                            onCreateBackup(label, passphrase)
                            passphrase = ""
                        },
                        enabled = label.trim().isNotEmpty() && passphrase.length >= 6,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("create_encrypted_backup_button")
                    ) {
                        Icon(Icons.Filled.Key, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Şifrele ve Bulut Kasasına Yedekle")
                    }
                }
            }
        }

        item {
            Text("Kayıtlı Şifreli Yedekler", style = MaterialTheme.typography.titleMedium)
            StateContainer(
                state = backupsState,
                emptyCheck = { it.isEmpty() },
                emptyTitle = "Henüz şifreli yedek yok",
                emptySubtitle = "Yukarıdan bir parola belirleyerek tüm kullanıcı verilerinizi sıfır-bilgi şifrelemesiyle yedekleyin."
            ) { backups ->
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    backups.forEach { rec ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(rec.label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    StatusPill(
                                        text = rec.algorithm,
                                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                                Text(
                                    text = "${rec.itemCount} Öğe • ${rec.payloadBytes} Bayt Şifrelendi",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Text(
                                    text = "SHA-256: ${rec.checksumSha256.take(28)}...",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                OutlinedButton(
                                    onClick = { targetToDecrypt = rec },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Parola ile Çöz ve Doğrula")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    targetToDecrypt?.let { record ->
        var unlockPass by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { targetToDecrypt = null },
            title = { Text("Yedeği Çöz: ${record.label}") },
            text = {
                OutlinedTextField(
                    value = unlockPass,
                    onValueChange = { unlockPass = it },
                    label = { Text("Yedek Parolası") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDecryptBackup(record, unlockPass)
                        targetToDecrypt = null
                    },
                    enabled = unlockPass.length >= 6
                ) { Text("Çöz") }
            },
            dismissButton = {
                TextButton(onClick = { targetToDecrypt = null }) { Text("İptal") }
            }
        )
    }

    if (decryptedPreview != null) {
        AlertDialog(
            onDismissRequest = onClearPreview,
            title = { Text("Doğrulanmış Yedek İçeriği") },
            text = {
                LazyColumn {
                    item {
                        Text(
                            text = decryptedPreview,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            },
            confirmButton = {
                Button(onClick = onClearPreview) { Text("Kapat") }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CrossPlatformSyncTab(
    devicesState: UiState<List<SyncDeviceRecord>>,
    onRegisterDevice: (String, PlatformType) -> Unit,
    onSyncNow: (SyncDeviceRecord) -> Unit
) {
    var deviceName by remember { mutableStateOf("") }
    var platformType by remember { mutableStateOf(PlatformType.ROBLOX_STUDIO) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.CloudDone, contentDescription = null, tint = EmeraldSuccess)
                        Text("Platformlar Arası Veri Senkronizasyonu", style = MaterialTheme.typography.titleMedium)
                    }
                    Text(
                        text = "Mimari: Çevrimdışı Öncelikli Yerel Önbellek (Firestore PersistentCache) + Sunucu Zaman Damgalı Çoklu Cihaz Vektör Eşitleme.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatusPill(
                            text = "OFFLINE CACHE: AKTİF",
                            containerColor = EmeraldSuccess.copy(alpha = 0.18f),
                            contentColor = EmeraldSuccess
                        )
                        StatusPill(
                            text = "ÇAKIŞMA: SERVER_TIMESTAMP",
                            containerColor = CobaltIndigo.copy(alpha = 0.2f),
                            contentColor = CobaltIndigo
                        )
                    }
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Yeni Platform Bağla", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(
                        value = deviceName,
                        onValueChange = { deviceName = it.take(60) },
                        label = { Text("Cihaz / İstemci Adı") },
                        placeholder = { Text("Örn: MacBook Studio Eklentisi") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        PlatformType.entries.forEach { p ->
                            FilterChip(
                                selected = platformType == p,
                                onClick = { platformType = p },
                                label = { Text(p.labelTr) }
                            )
                        }
                    }
                    Button(
                        onClick = {
                            onRegisterDevice(deviceName, platformType)
                            deviceName = ""
                        },
                        enabled = deviceName.trim().length >= 2,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Platformu Senkron Ağına Ekle")
                    }
                }
            }
        }

        item {
            Text("Bağlı Platformlar & Durum", style = MaterialTheme.typography.titleMedium)
            StateContainer(
                state = devicesState,
                emptyCheck = { it.isEmpty() },
                emptyTitle = "Bağlı cihaz bulunamadı",
                emptySubtitle = "Android, Roblox Studio veya Web istemcilerinizi buradan eşitleyin."
            ) { devices ->
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    devices.forEach { dev ->
                        val platformLabel = PlatformType.safeValueOf(dev.platformType).labelTr
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(dev.deviceName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = "$platformLabel • v${dev.syncVersion}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = dev.lastSyncLabel,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                OutlinedButton(onClick = { onSyncNow(dev) }) {
                                    Icon(Icons.Filled.Sync, contentDescription = "Eşitle", modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Eşitle")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
