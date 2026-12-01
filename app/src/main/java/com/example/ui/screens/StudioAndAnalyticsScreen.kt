package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.DesignServices
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.GameAnalyticsMetric
import com.example.model.GameGenre
import com.example.model.GameProject
import com.example.model.SceneNode
import com.example.model.ThumbnailPreset
import com.example.model.UiState
import com.example.ui.components.MetricTileCard
import com.example.ui.components.StateContainer
import com.example.ui.theme.CobaltIndigo
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.ForgeAmber

@Composable
fun StudioAndAnalyticsScreen(
    remixSource: GameProject?,
    myGamesState: UiState<List<GameProject>>,
    selectedAnalyticsGameId: String,
    analyticsState: UiState<List<GameAnalyticsMetric>>,
    onClearRemixSource: () -> Unit,
    onSelectAnalyticsGame: (String) -> Unit,
    onPublishGame: (
        title: String,
        summary: String,
        genre: GameGenre,
        thumbnailPreset: ThumbnailPreset,
        maxPlayers: Int,
        mechanics: List<String>,
        sceneNodes: List<SceneNode>,
        luauPreview: String,
        isPublic: Boolean,
        forkedFromId: String
    ) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }

    LaunchedEffect(myGamesState) {
        val games = (myGamesState as? UiState.Success)?.data
        if (!games.isNullOrEmpty() && selectedAnalyticsGameId.isBlank()) {
            onSelectAnalyticsGame(games.first().id)
        }
    }

    LaunchedEffect(remixSource) {
        if (remixSource != null) {
            selectedTab = 0
        }
    }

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
                icon = { Icon(Icons.Filled.DesignServices, contentDescription = null) },
                modifier = Modifier.testTag("tab_studio_designer")
            ) {
                Text("Tasarım Stüdyosu")
            }
            SegmentedButton(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                icon = { Icon(Icons.Filled.Analytics, contentDescription = null) },
                modifier = Modifier.testTag("tab_studio_analytics")
            ) {
                Text("Geliştirici Analitiği")
            }
        }

        if (selectedTab == 0) {
            GameDesignerContent(
                remixSource = remixSource,
                onClearRemix = onClearRemixSource,
                onPublishGame = onPublishGame
            )
        } else {
            DeveloperAnalyticsContent(
                myGamesState = myGamesState,
                selectedGameId = selectedAnalyticsGameId,
                analyticsState = analyticsState,
                onSelectGame = onSelectAnalyticsGame
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GameDesignerContent(
    remixSource: GameProject?,
    onClearRemix: () -> Unit,
    onPublishGame: (
        String, String, GameGenre, ThumbnailPreset, Int, List<String>,
        List<SceneNode>, String, Boolean, String
    ) -> Unit
) {
    var title by remember(remixSource) {
        mutableStateOf(remixSource?.let { "${it.title} Remix" } ?: "")
    }
    var summary by remember(remixSource) {
        mutableStateOf(remixSource?.summary ?: "")
    }
    var genre by remember(remixSource) {
        mutableStateOf(remixSource?.let { GameGenre.safeValueOf(it.genre) } ?: GameGenre.OBBY)
    }
    var thumb by remember(remixSource) {
        mutableStateOf(remixSource?.let { ThumbnailPreset.safeValueOf(it.thumbnailKey) } ?: ThumbnailPreset.CYBER)
    }
    var maxPlayersSlider by remember(remixSource) {
        mutableFloatStateOf((remixSource?.maxPlayers ?: 24L).toFloat())
    }
    var isPublic by remember { mutableStateOf(true) }
    var activeBrush by remember { mutableStateOf("CHECKPOINT") }
    val selectedMechanics = remember(remixSource) {
        mutableStateListOf<String>().apply {
            addAll(remixSource?.mechanics ?: listOf("CHECKPOINT", "DOUBLE_JUMP"))
        }
    }
    val sceneNodes = remember(remixSource) {
        mutableStateListOf<SceneNode>().apply {
            addAll(
                remixSource?.sceneNodes?.takeIf { it.isNotEmpty() } ?: listOf(
                    SceneNode("n_0_0", "Başlangıç", "SPAWN", 0L, 1L),
                    SceneNode("n_2_1", "Kayıt #1", "CHECKPOINT", 2L, 1L)
                )
            )
        }
    }
    var luauCode by remember(remixSource) {
        mutableStateOf(
            remixSource?.luauPreview?.ifBlank { null }
                ?: "local ReplicatedStorage = game:GetService('ReplicatedStorage')\n" +
                "local MinebloxSync = ReplicatedStorage:WaitForChild('MinebloxSync')\n" +
                "game.Players.PlayerAdded:Connect(function(plr)\n" +
                "  plr:SetAttribute('ForgeLevel', 1)\n" +
                "end)"
        )
    }

    val allMechanics = listOf(
        "CHECKPOINT", "DOUBLE_JUMP", "LEADERBOARD", "INVENTORY",
        "DAILY_REWARD", "TELEPORT_PORTAL", "ANTI_CHEAT"
    )
    val brushKinds = listOf(
        "SPAWN" to "Başlangıç",
        "CHECKPOINT" to "Kayıt",
        "OBSTACLE" to "Engel",
        "PORTAL" to "Portal",
        "SHOP" to "Mağaza"
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (remixSource != null) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Remixleniyor: ${remixSource.title}",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.weight(1f)
                        )
                        FilterChip(
                            selected = false,
                            onClick = onClearRemix,
                            label = { Text("Temizle") }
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
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("1. Temel Oyun Kimliği", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it.take(60) },
                        label = { Text("Oyun Adı") },
                        placeholder = { Text("Örn: Kuantum Parkur Arenası") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("studio_title_input")
                    )
                    OutlinedTextField(
                        value = summary,
                        onValueChange = { summary = it.take(300) },
                        label = { Text("Oyun Açıklaması") },
                        placeholder = { Text("Oynanış döngüsü ve hedefleri tanımlayın...") },
                        minLines = 2,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("studio_summary_input")
                    )
                    Text("Oyun Türü", style = MaterialTheme.typography.labelMedium)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        GameGenre.entries.forEach { g ->
                            FilterChip(
                                selected = genre == g,
                                onClick = { genre = g },
                                label = { Text(g.labelTr) }
                            )
                        }
                    }

                    Text("Kapak Teması", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThumbnailPreset.entries.forEach { preset ->
                            FilterChip(
                                selected = thumb == preset,
                                onClick = { thumb = preset },
                                label = { Text(preset.labelTr) }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Maksimum Oyuncu: ${maxPlayersSlider.toInt()}", style = MaterialTheme.typography.labelMedium)
                        Text("Toplulukta Yayınla", style = MaterialTheme.typography.labelMedium)
                        Switch(checked = isPublic, onCheckedChange = { isPublic = it })
                    }
                    Slider(
                        value = maxPlayersSlider,
                        onValueChange = { maxPlayersSlider = it },
                        valueRange = 4f..64f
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
                    Text("2. İnteraktif 2B Sahne Izgarası (Dokun & Yerleştir)", style = MaterialTheme.typography.titleMedium)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        brushKinds.forEach { (kind, label) ->
                            FilterChip(
                                selected = activeBrush == kind,
                                onClick = { activeBrush = kind },
                                label = { Text(label) }
                            )
                        }
                    }

                    // 5 cols x 4 rows interactive voxel grid
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        for (y in 0L..3L) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                for (x in 0L..4L) {
                                    val existing = sceneNodes.firstOrNull { it.gridX == x && it.gridY == y }
                                    val cellColor = when (existing?.kind) {
                                        "SPAWN" -> EmeraldSuccess
                                        "CHECKPOINT" -> ElectricCyan
                                        "OBSTACLE" -> MaterialTheme.colorScheme.error
                                        "PORTAL" -> CobaltIndigo
                                        "SHOP" -> ForgeAmber
                                        else -> MaterialTheme.colorScheme.surfaceVariant
                                    }
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(cellColor.copy(alpha = if (existing != null) 0.25f else 0.5f))
                                            .border(
                                                width = 1.dp,
                                                color = if (existing != null) cellColor else MaterialTheme.colorScheme.outline,
                                                shape = RoundedCornerShape(10.dp)
                                            )
                                            .clickable {
                                                if (existing != null) {
                                                    sceneNodes.remove(existing)
                                                } else if (sceneNodes.size < 30) {
                                                    val label = brushKinds.firstOrNull { it.first == activeBrush }?.second ?: activeBrush
                                                    sceneNodes.add(
                                                        SceneNode(
                                                            id = "n_${x}_${y}",
                                                            label = label,
                                                            kind = activeBrush,
                                                            gridX = x,
                                                            gridY = y
                                                        )
                                                    )
                                                }
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = existing?.kind?.take(4) ?: "${x},${y}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (existing != null) cellColor else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Text(
                        text = "Yerleştirilen düğüm: ${sceneNodes.size}/30",
                        style = MaterialTheme.typography.bodySmall,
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
                    Text("3. Modüller & Luau Betiği", style = MaterialTheme.typography.titleMedium)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        allMechanics.forEach { mech ->
                            val selected = selectedMechanics.contains(mech)
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    if (selected) selectedMechanics.remove(mech)
                                    else if (selectedMechanics.size < 10) selectedMechanics.add(mech)
                                },
                                label = { Text(mech) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = luauCode,
                        onValueChange = { luauCode = it.take(2000) },
                        label = { Text("Luau Sunucu Betiği") },
                        textStyle = MaterialTheme.typography.labelSmall,
                        minLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            onPublishGame(
                                title,
                                summary,
                                genre,
                                thumb,
                                maxPlayersSlider.toInt(),
                                selectedMechanics.toList(),
                                sceneNodes.toList(),
                                luauCode,
                                isPublic,
                                remixSource?.id ?: ""
                            )
                            title = ""
                            summary = ""
                            onClearRemix()
                        },
                        enabled = title.trim().length >= 3 && summary.trim().length >= 5,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("publish_game_button")
                    ) {
                        Icon(Icons.Filled.RocketLaunch, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Oyunu Yayınla ve Buluta Eşitle")
                    }
                }
            }
        }
    }
}

@Composable
private fun DeveloperAnalyticsContent(
    myGamesState: UiState<List<GameProject>>,
    selectedGameId: String,
    analyticsState: UiState<List<GameAnalyticsMetric>>,
    onSelectGame: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            StateContainer(
                state = myGamesState,
                emptyCheck = { it.isEmpty() },
                emptyTitle = "Analitik için oyun bulunamadı",
                emptySubtitle = "Tasarım Stüdyosundan ilk oyununuzu yayınladığınızda canlı telemetri verileri oluşacaktır."
            ) { games ->
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Oyun Seçimi", style = MaterialTheme.typography.titleMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(games) { game ->
                            FilterChip(
                                selected = game.id == selectedGameId,
                                onClick = { onSelectGame(game.id) },
                                label = { Text(game.title) }
                            )
                        }
                    }
                }
            }
        }

        item {
            StateContainer(
                state = analyticsState,
                emptyCheck = { it.isEmpty() },
                emptyTitle = "Telemetri verisi bekleniyor",
                emptySubtitle = "Seçilen oyun için günlük aktif oyuncu ve gelir metrikleri burada görünür."
            ) { metrics ->
                val totalDau = metrics.sumOf { it.dau }
                val avgRetention = metrics.map { it.retentionD1Percent }.average().toInt()
                val totalRevenue = metrics.sumOf { it.forgeCoinRevenue }
                val avgSession = metrics.map { it.avgSessionMinutes }.average().toInt()
                val avgCrash = (metrics.map { it.crashRateTenths }.average() / 10.0)

                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MetricTileCard(
                            label = "Haftalık Toplam DAU",
                            value = "$totalDau",
                            accent = ElectricCyan,
                            modifier = Modifier.weight(1f)
                        )
                        MetricTileCard(
                            label = "1. Gün Tutma (D1)",
                            value = "%$avgRetention",
                            accent = EmeraldSuccess,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MetricTileCard(
                            label = "ForgeCoin Geliri",
                            value = "$totalRevenue FC",
                            accent = ForgeAmber,
                            modifier = Modifier.weight(1f)
                        )
                        MetricTileCard(
                            label = "Ort. Oturum / Çökme",
                            value = "${avgSession}dk • %${"%.1f".format(avgCrash)}",
                            accent = CobaltIndigo,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Line / Area Chart for DAU
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("Günlük Aktif Oyuncu (DAU) Trendi", style = MaterialTheme.typography.titleMedium)
                            val maxDau = (metrics.maxOfOrNull { it.dau } ?: 1L).coerceAtLeast(1L).toFloat()
                            Canvas(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(150.dp)
                            ) {
                                val count = metrics.size
                                if (count > 1) {
                                    val stepX = size.width / (count - 1).coerceAtLeast(1)
                                    val points = metrics.mapIndexed { idx, m ->
                                        val x = idx * stepX
                                        val y = size.height - ((m.dau / maxDau) * (size.height * 0.85f)) - 10f
                                        Offset(x, y)
                                    }
                                    val linePath = Path().apply {
                                        moveTo(points.first().x, points.first().y)
                                        points.drop(1).forEach { lineTo(it.x, it.y) }
                                    }
                                    val fillPath = Path().apply {
                                        addPath(linePath)
                                        lineTo(points.last().x, size.height)
                                        lineTo(points.first().x, size.height)
                                        close()
                                    }
                                    drawPath(
                                        path = fillPath,
                                        brush = Brush.verticalGradient(
                                            colors = listOf(ElectricCyan.copy(alpha = 0.35f), Color.Transparent)
                                        )
                                    )
                                    drawPath(
                                        path = linePath,
                                        color = ElectricCyan,
                                        style = Stroke(width = 5f, cap = StrokeCap.Round)
                                    )
                                    points.forEach { pt ->
                                        drawCircle(color = ElectricCyan, radius = 9f, center = pt)
                                        drawCircle(color = Color(0xFF090E1A), radius = 4f, center = pt)
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                metrics.forEach { m ->
                                    Text(
                                        text = "${m.dayLabel}\n${m.dau}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    // Bar Chart for ForgeCoin Revenue
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("Günlük ForgeCoin Gelir Dağılımı", style = MaterialTheme.typography.titleMedium)
                            val maxRev = (metrics.maxOfOrNull { it.forgeCoinRevenue } ?: 1L).coerceAtLeast(1L).toFloat()
                            Canvas(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(130.dp)
                            ) {
                                val slotWidth = size.width / metrics.size.coerceAtLeast(1)
                                val barWidth = slotWidth * 0.55f
                                metrics.forEachIndexed { idx, m ->
                                    val barHeight = ((m.forgeCoinRevenue / maxRev) * (size.height * 0.88f)).coerceAtLeast(8f)
                                    val left = idx * slotWidth + (slotWidth - barWidth) / 2f
                                    drawRect(
                                        brush = Brush.verticalGradient(
                                            colors = listOf(ForgeAmber, CobaltIndigo)
                                        ),
                                        topLeft = Offset(left, size.height - barHeight),
                                        size = Size(barWidth, barHeight)
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                metrics.forEach { m ->
                                    Text(
                                        text = "${m.dayLabel}\n${m.forgeCoinRevenue}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ForgeAmber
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
