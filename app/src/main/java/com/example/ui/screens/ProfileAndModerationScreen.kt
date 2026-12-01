package com.example.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AvatarPreset
import com.example.model.BadgeCatalog
import com.example.model.CreatorProfile
import com.example.model.ModerationReport
import com.example.model.ReportStatus
import com.example.model.UiState
import com.example.ui.components.MetricTileCard
import com.example.ui.components.StateContainer
import com.example.ui.components.StatusPill
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.ForgeAmber

@Composable
fun ProfileAndModerationScreen(
    profileState: UiState<CreatorProfile?>,
    isAdminUser: Boolean,
    myReportsState: UiState<List<ModerationReport>>,
    adminReportsState: UiState<List<ModerationReport>>,
    onUpdateProfile: (String, String, String) -> Unit,
    onModerateReport: (ModerationReport, ReportStatus, String) -> Unit,
    onSignOut: () -> Unit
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
                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                icon = { Icon(Icons.Filled.Badge, contentDescription = null) },
                modifier = Modifier.testTag("tab_profile_badges")
            ) {
                Text("Profil & Rozetler")
            }
            SegmentedButton(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                icon = { Icon(Icons.Filled.AdminPanelSettings, contentDescription = null) },
                modifier = Modifier.testTag("tab_profile_moderation")
            ) {
                Text("Moderasyon")
            }
        }

        if (selectedTab == 0) {
            ProfileAndBadgesTab(
                profileState = profileState,
                onUpdateProfile = onUpdateProfile,
                onSignOut = onSignOut
            )
        } else {
            ModerationToolsTab(
                isAdminUser = isAdminUser,
                myReportsState = myReportsState,
                adminReportsState = adminReportsState,
                onModerateReport = onModerateReport
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProfileAndBadgesTab(
    profileState: UiState<CreatorProfile?>,
    onUpdateProfile: (String, String, String) -> Unit,
    onSignOut: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            StateContainer(
                state = profileState,
                emptyCheck = { it == null },
                emptyTitle = "Profil hazırlanıyor",
                emptySubtitle = "Bulut profiliniz eşitleniyor..."
            ) { profile ->
                val p = profile!!
                var displayName by remember(p.displayName) { mutableStateOf(p.displayName) }
                var bio by remember(p.bio) { mutableStateOf(p.bio) }
                var avatar by remember(p.avatarPreset) { mutableStateOf(p.avatarPreset) }
                val xpProgress = ((p.xp % 250L) / 250f).coerceIn(0f, 1f)

                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(22.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_creator_avatar),
                                    contentDescription = "Geliştirici avatarı",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(68.dp)
                                        .clip(CircleShape)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(p.displayName, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                    Text("@${p.handle}", style = MaterialTheme.typography.bodySmall, color = ElectricCyan)
                                    Text(
                                        text = "Seviye ${p.level} • ${p.xp} XP",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = ForgeAmber
                                    )
                                }
                            }
                            LinearProgressIndicator(
                                progress = { xpProgress },
                                color = ElectricCyan,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                MetricTileCard(
                                    label = "ForgeCoin Cüzdanı",
                                    value = "${p.forgeCoins} FC",
                                    accent = ForgeAmber,
                                    modifier = Modifier.weight(1f)
                                )
                                MetricTileCard(
                                    label = "Yayınlanan Oyun",
                                    value = "${p.gamesPublishedCount}",
                                    accent = EmeraldSuccess,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    // Achievement Badges
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Başarı Rozetleri (${p.badges.size}/${BadgeCatalog.allBadges.size})",
                                style = MaterialTheme.typography.titleMedium
                            )
                            BadgeCatalog.allBadges.forEach { badge ->
                                val unlocked = p.badges.contains(badge.id)
                                Card(
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (unlocked)
                                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                                        else MaterialTheme.colorScheme.surfaceContainerLow
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (unlocked) Icons.Filled.Star else Icons.Filled.Lock,
                                            contentDescription = badge.titleTr,
                                            tint = if (unlocked) ForgeAmber else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(badge.titleTr, style = MaterialTheme.typography.titleSmall)
                                            Text(
                                                text = badge.descriptionTr,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        if (unlocked) {
                                            Icon(Icons.Filled.CheckCircle, contentDescription = "Kazanıldı", tint = EmeraldSuccess)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Edit Profile
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("Profili Düzenle", style = MaterialTheme.typography.titleMedium)
                            OutlinedTextField(
                                value = displayName,
                                onValueChange = { displayName = it.take(40) },
                                label = { Text("Görünen Ad") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = bio,
                                onValueChange = { bio = it.take(200) },
                                label = { Text("Geliştirici Biyografisi") },
                                minLines = 2,
                                modifier = Modifier.fillMaxWidth()
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                AvatarPreset.entries.forEach { preset ->
                                    FilterChip(
                                        selected = avatar == preset.name,
                                        onClick = { avatar = preset.name },
                                        label = { Text(preset.labelTr) }
                                    )
                                }
                            }
                            Button(
                                onClick = { onUpdateProfile(displayName, bio, avatar) },
                                enabled = displayName.trim().length >= 2,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Profili Kaydet")
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = onSignOut,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("sign_out_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Oturumu Kapat")
                    }
                }
            }
        }
    }
}

@Composable
private fun ModerationToolsTab(
    isAdminUser: Boolean,
    myReportsState: UiState<List<ModerationReport>>,
    adminReportsState: UiState<List<ModerationReport>>,
    onModerateReport: (ModerationReport, ReportStatus, String) -> Unit
) {
    val activeState = if (isAdminUser) adminReportsState else myReportsState

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.Shield,
                        contentDescription = "Moderasyon Merkezi",
                        tint = ElectricCyan,
                        modifier = Modifier.size(30.dp)
                    )
                    Column {
                        Text(
                            text = if (isAdminUser) "Yönetici Moderasyon Kuyruğu (Aktif)" else "Topluluk Güvenlik & Bildirim Geçmişim",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = if (isAdminUser)
                                "Raporlanan oyunları, sohbet mesajlarını ve ticaretleri inceleyip yaptırım uygulayabilirsiniz."
                            else
                                "Keşfet, Sohbet veya Ticaret ekranlarındaki bayrak simgesiyle gönderdiğiniz bildirimler burada izlenir.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item {
            StateContainer(
                state = activeState,
                emptyCheck = { it.isEmpty() },
                emptyTitle = "Bekleyen moderasyon kaydı yok",
                emptySubtitle = "Topluluk kurallarına aykırı bir içerik bildirildiğinde burada listelenecektir."
            ) { reports ->
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    reports.forEach { rep ->
                        val statusEnum = ReportStatus.safeValueOf(rep.status)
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
                                    Text(rep.targetTitle, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                    StatusPill(
                                        text = statusEnum.labelTr,
                                        containerColor = if (statusEnum == ReportStatus.RESOLVED)
                                            EmeraldSuccess.copy(alpha = 0.2f)
                                        else ForgeAmber.copy(alpha = 0.2f),
                                        contentColor = if (statusEnum == ReportStatus.RESOLVED)
                                            EmeraldSuccess else ForgeAmber
                                    )
                                }
                                Text(
                                    text = "Bildiren: ${rep.reporterName} • Öncelik: ${rep.severity}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(text = rep.reason, style = MaterialTheme.typography.bodyMedium)
                                if (rep.moderatorNotes.isNotBlank()) {
                                    Text(
                                        text = "Moderatör Notu: ${rep.moderatorNotes}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ElectricCyan
                                    )
                                }
                                if (isAdminUser && statusEnum != ReportStatus.RESOLVED && statusEnum != ReportStatus.DISMISSED) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = {
                                                onModerateReport(rep, ReportStatus.RESOLVED, "İncelendi ve içerik denetime alındı.")
                                            },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("Çöz & Denetime Al")
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                onModerateReport(rep, ReportStatus.DISMISSED, "Kural ihlali tespit edilmedi.")
                                            }
                                        ) {
                                            Text("Reddet")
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
