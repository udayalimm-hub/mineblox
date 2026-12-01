package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.ForkRight
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.GameGenre
import com.example.model.GameImprovement
import com.example.model.GameProject
import com.example.model.ImprovementCategory
import com.example.model.ImprovementStatus
import com.example.model.ReportSeverity
import com.example.model.ReportTargetType
import com.example.model.UiState
import com.example.ui.components.ReportContentDialog
import com.example.ui.components.ReportTargetPayload
import com.example.ui.components.StateContainer
import com.example.ui.components.StatusPill
import com.example.ui.components.thumbnailDrawableFor
import com.example.ui.theme.EmeraldSuccess

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DiscoverScreen(
    gamesState: UiState<List<GameProject>>,
    selectedGame: GameProject?,
    improvementsState: UiState<List<GameImprovement>>,
    currentUserId: String,
    onVoteGame: (String) -> Unit,
    onSelectGame: (GameProject?) -> Unit,
    onSubmitImprovement: (GameProject, ImprovementCategory, String, String) -> Unit,
    onUpvoteImprovement: (String, String) -> Unit,
    onUpdateImprovementStatus: (String, String, String) -> Unit,
    onRemixInStudio: (GameProject) -> Unit,
    onReport: (ReportTargetType, String, String, String, ReportSeverity) -> Unit
) {
    var selectedGenre by remember { mutableStateOf<GameGenre?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var reportTarget by remember { mutableStateOf<ReportTargetPayload?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(168.dp)
                    .clip(RoundedCornerShape(22.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_hero_banner),
                    contentDescription = "Topluluk Roblox oyun vitrini",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(Color(0xE6090E1A), Color(0x4D090E1A))
                            )
                        )
                        .padding(18.dp),
                    contentAlignment = Alignment.BottomStart
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        StatusPill(
                            text = "TOPLULUK ATÖLYESİ",
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = "Roblox Oyunlarını Keşfet & Geliştir",
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color.White
                        )
                        Text(
                            text = "Beğendiğin taslaklara oy ver, iyileştirme önerisi ekle veya remixle.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFCBD5E1)
                        )
                    }
                }
            }
        }

        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = { Text("Oyun veya geliştirici ara") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("discover_search_input")
            )
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = selectedGenre == null,
                        onClick = { selectedGenre = null },
                        label = { Text("Tümü") }
                    )
                }
                items(GameGenre.entries) { genre ->
                    FilterChip(
                        selected = selectedGenre == genre,
                        onClick = { selectedGenre = genre },
                        label = { Text(genre.labelTr) }
                    )
                }
            }
        }

        item {
            StateContainer(
                state = gamesState,
                emptyCheck = { list ->
                    list.none { game ->
                        (selectedGenre == null || game.genre == selectedGenre?.name) &&
                            (searchQuery.isBlank() ||
                                game.title.contains(searchQuery, ignoreCase = true) ||
                                game.ownerName.contains(searchQuery, ignoreCase = true))
                    }
                },
                emptyTitle = "Henüz bu filtrede oyun yok",
                emptySubtitle = "Stüdyo sekmesinden yeni bir Roblox oyunu tasarlayıp toplulukla paylaşabilirsiniz.",
                emptyIcon = Icons.Filled.SportsEsports
            ) { allGames ->
                val filtered = allGames.filter { game ->
                    (selectedGenre == null || game.genre == selectedGenre?.name) &&
                        (searchQuery.isBlank() ||
                            game.title.contains(searchQuery, ignoreCase = true) ||
                            game.ownerName.contains(searchQuery, ignoreCase = true))
                }
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    filtered.forEach { game ->
                        GameCommunityCard(
                            game = game,
                            onVote = { onVoteGame(game.id) },
                            onOpenDetail = { onSelectGame(game) },
                            onRemix = { onRemixInStudio(game) },
                            onReportClick = {
                                reportTarget = ReportTargetPayload(
                                    targetType = ReportTargetType.GAME,
                                    targetId = game.id,
                                    targetTitle = game.title
                                )
                            }
                        )
                    }
                }
            }
        }
    }

    if (selectedGame != null) {
        GameDetailAndImprovementsDialog(
            game = selectedGame,
            improvementsState = improvementsState,
            currentUserId = currentUserId,
            onDismiss = { onSelectGame(null) },
            onSubmitImprovement = { cat, title, desc ->
                onSubmitImprovement(selectedGame, cat, title, desc)
            },
            onUpvoteImprovement = { impId ->
                onUpvoteImprovement(selectedGame.id, impId)
            },
            onMarkStatus = { impId, status ->
                onUpdateImprovementStatus(selectedGame.id, impId, status)
            },
            onRemix = {
                onSelectGame(null)
                onRemixInStudio(selectedGame)
            }
        )
    }

    reportTarget?.let { target ->
        ReportContentDialog(
            target = target,
            onDismiss = { reportTarget = null },
            onSubmit = { reason, severity ->
                onReport(target.targetType, target.targetId, target.targetTitle, reason, severity)
                reportTarget = null
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GameCommunityCard(
    game: GameProject,
    onVote: () -> Unit,
    onOpenDetail: () -> Unit,
    onRemix: () -> Unit,
    onReportClick: () -> Unit
) {
    val genreLabel = GameGenre.safeValueOf(game.genre).labelTr
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("game_card_${game.id}")
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp)
            ) {
                Image(
                    painter = painterResource(id = thumbnailDrawableFor(game.thumbnailKey)),
                    contentDescription = game.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusPill(
                        text = genreLabel,
                        containerColor = Color(0xCC0F172A),
                        contentColor = MaterialTheme.colorScheme.primary
                    )
                    if (game.moderationStatus != "ACTIVE") {
                        StatusPill(
                            text = "İNCELEMEDE",
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = game.title,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Tasarımcı: ${game.ownerName} • Maks. ${game.maxPlayers} Oyuncu",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onReportClick,
                        modifier = Modifier.testTag("report_game_${game.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Flag,
                            contentDescription = "Oyunu bildir",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Text(
                    text = game.summary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )

                if (game.mechanics.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        game.mechanics.take(4).forEach { mech ->
                            StatusPill(
                                text = mech,
                                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = onVote,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("vote_game_${game.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ThumbUp,
                            contentDescription = "Oy ver",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Oyla (${game.votesCount})")
                    }

                    OutlinedButton(
                        onClick = onOpenDetail,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("detail_game_${game.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Build,
                            contentDescription = "Geliştirme önerileri",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Geliştir (${game.improvementsCount})")
                    }

                    IconButton(
                        onClick = onRemix,
                        modifier = Modifier.testTag("remix_game_${game.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ForkRight,
                            contentDescription = "Stüdyoda remixle",
                            tint = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GameDetailAndImprovementsDialog(
    game: GameProject,
    improvementsState: UiState<List<GameImprovement>>,
    currentUserId: String,
    onDismiss: () -> Unit,
    onSubmitImprovement: (ImprovementCategory, String, String) -> Unit,
    onUpvoteImprovement: (String) -> Unit,
    onMarkStatus: (String, String) -> Unit,
    onRemix: () -> Unit
) {
    var category by remember { mutableStateOf(ImprovementCategory.GAMEPLAY) }
    var impTitle by remember { mutableStateOf("") }
    var impDesc by remember { mutableStateOf("") }
    val isOwner = game.ownerId == currentUserId

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(text = game.title, style = MaterialTheme.typography.titleLarge)
                Text(
                    text = "${game.sceneNodes.size} Sahne Düğümü • ${game.votesCount} Topluluk Oyu",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        },
        text = {
            LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (game.luauPreview.isNotBlank()) {
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Filled.Code,
                                        contentDescription = "Luau Kodu",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Luau Script Önizleme", style = MaterialTheme.typography.labelMedium)
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = game.luauPreview,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                item {
                    HorizontalDivider()
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Topluluk Geliştirme Önerisi Ekle",
                        style = MaterialTheme.typography.titleSmall
                    )
                }

                item {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        ImprovementCategory.entries.forEach { cat ->
                            FilterChip(
                                selected = category == cat,
                                onClick = { category = cat },
                                label = { Text(cat.labelTr) }
                            )
                        }
                    }
                }

                item {
                    OutlinedTextField(
                        value = impTitle,
                        onValueChange = { impTitle = it.take(80) },
                        label = { Text("Öneri Başlığı") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("improvement_title_input")
                    )
                }

                item {
                    OutlinedTextField(
                        value = impDesc,
                        onValueChange = { impDesc = it.take(400) },
                        label = { Text("Teknik Detay / Patch Açıklaması") },
                        minLines = 2,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("improvement_desc_input")
                    )
                }

                item {
                    Button(
                        onClick = {
                            onSubmitImprovement(category, impTitle, impDesc)
                            impTitle = ""
                            impDesc = ""
                        },
                        enabled = impTitle.trim().length >= 3 && impDesc.trim().length >= 5,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("submit_improvement_button")
                    ) {
                        Text("Öneriyi Gönder")
                    }
                }

                item {
                    HorizontalDivider()
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Topluluk Önerileri", style = MaterialTheme.typography.titleSmall)
                }

                item {
                    StateContainer(
                        state = improvementsState,
                        emptyCheck = { it.isEmpty() },
                        emptyTitle = "Henüz öneri yok",
                        emptySubtitle = "Bu oyunu geliştirmek için ilk yamayı siz önerin!",
                        emptyIcon = Icons.Filled.Groups
                    ) { list ->
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            list.forEach { imp ->
                                val statusEnum = ImprovementStatus.safeValueOf(imp.status)
                                Card(
                                    colors = CardDefaults.cardColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = imp.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                modifier = Modifier.weight(1f)
                                            )
                                            StatusPill(
                                                text = statusEnum.labelTr,
                                                containerColor = if (statusEnum == ImprovementStatus.APPLIED)
                                                    EmeraldSuccess.copy(alpha = 0.2f)
                                                else MaterialTheme.colorScheme.secondaryContainer,
                                                contentColor = if (statusEnum == ImprovementStatus.APPLIED)
                                                    EmeraldSuccess
                                                else MaterialTheme.colorScheme.onSecondaryContainer
                                            )
                                        }
                                        Text(
                                            text = "${imp.authorName} • ${ImprovementCategory.safeValueOf(imp.category).labelTr}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = imp.description,
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            AssistChip(
                                                onClick = { onUpvoteImprovement(imp.id) },
                                                label = { Text("Destekle (${imp.upvotes})") },
                                                leadingIcon = {
                                                    Icon(
                                                        Icons.Filled.ThumbUp,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                }
                                            )
                                            if (isOwner && statusEnum != ImprovementStatus.APPLIED) {
                                                AssistChip(
                                                    onClick = { onMarkStatus(imp.id, "APPLIED") },
                                                    label = { Text("Uygula") },
                                                    leadingIcon = {
                                                        Icon(
                                                            Icons.Filled.CheckCircle,
                                                            contentDescription = null,
                                                            modifier = Modifier.size(14.dp)
                                                        )
                                                    }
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
        },
        confirmButton = {
            Button(onClick = onRemix) {
                Text("Stüdyoda Remixle")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Kapat")
            }
        }
    )
}
