package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.ChatMessage
import com.example.model.ChatRoom
import com.example.model.CreatorProfile
import com.example.model.FriendLink
import com.example.model.FriendRequest
import com.example.model.ReportSeverity
import com.example.model.ReportTargetType
import com.example.model.SecureTrade
import com.example.model.TradeStatus
import com.example.model.UiState
import com.example.ui.components.ReportContentDialog
import com.example.ui.components.ReportTargetPayload
import com.example.ui.components.StateContainer
import com.example.ui.components.StatusPill
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.ForgeAmber

@Composable
fun SocialAndTradeScreen(
    currentUserId: String,
    chatRoomsState: UiState<List<ChatRoom>>,
    selectedRoom: ChatRoom?,
    messagesState: UiState<List<ChatMessage>>,
    creatorsState: UiState<List<CreatorProfile>>,
    friendsState: UiState<List<FriendLink>>,
    friendRequestsState: UiState<List<FriendRequest>>,
    tradesState: UiState<List<SecureTrade>>,
    onSelectChatRoom: (ChatRoom?) -> Unit,
    onCreateChatRoom: (String, String) -> Unit,
    onSendChatMessage: (ChatRoom, String) -> Unit,
    onSendFriendRequest: (CreatorProfile) -> Unit,
    onRespondFriendRequest: (FriendRequest, Boolean) -> Unit,
    onCreateSecureTrade: (CreatorProfile, String, String, Long) -> Unit,
    onUpdateTradeAction: (SecureTrade, String) -> Unit,
    onReport: (ReportTargetType, String, String, String, ReportSeverity) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var reportTarget by remember { mutableStateOf<ReportTargetPayload?>(null) }

    LaunchedEffect(chatRoomsState) {
        val rooms = (chatRoomsState as? UiState.Success)?.data
        if (!rooms.isNullOrEmpty() && selectedRoom == null) {
            onSelectChatRoom(rooms.first())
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
                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 3),
                icon = { Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null) },
                modifier = Modifier.testTag("tab_social_chat")
            ) {
                Text("Sohbet")
            }
            SegmentedButton(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 3),
                icon = { Icon(Icons.Filled.People, contentDescription = null) },
                modifier = Modifier.testTag("tab_social_friends")
            ) {
                Text("Arkadaşlar")
            }
            SegmentedButton(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                shape = SegmentedButtonDefaults.itemShape(index = 2, count = 3),
                icon = { Icon(Icons.Filled.SwapHoriz, contentDescription = null) },
                modifier = Modifier.testTag("tab_social_trade")
            ) {
                Text("Ticaret")
            }
        }

        when (selectedTab) {
            0 -> InGameChatTab(
                currentUserId = currentUserId,
                roomsState = chatRoomsState,
                selectedRoom = selectedRoom,
                messagesState = messagesState,
                onSelectRoom = onSelectChatRoom,
                onCreateRoom = onCreateChatRoom,
                onSendMessage = onSendChatMessage,
                onReportMessage = { msg ->
                    reportTarget = ReportTargetPayload(
                        targetType = ReportTargetType.CHAT_MESSAGE,
                        targetId = msg.id,
                        targetTitle = "${msg.senderName}: ${msg.text.take(32)}"
                    )
                }
            )
            1 -> FriendsTab(
                currentUserId = currentUserId,
                creatorsState = creatorsState,
                friendsState = friendsState,
                requestsState = friendRequestsState,
                onSendRequest = onSendFriendRequest,
                onRespondRequest = onRespondFriendRequest
            )
            else -> SecureTradeTab(
                currentUserId = currentUserId,
                creatorsState = creatorsState,
                tradesState = tradesState,
                onCreateTrade = onCreateSecureTrade,
                onUpdateTradeAction = onUpdateTradeAction,
                onReportTrade = { trade ->
                    reportTarget = ReportTargetPayload(
                        targetType = ReportTargetType.TRADE,
                        targetId = trade.id,
                        targetTitle = "${trade.offeredAssetTitle} <-> ${trade.requestedAssetTitle}"
                    )
                }
            )
        }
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

@Composable
private fun InGameChatTab(
    currentUserId: String,
    roomsState: UiState<List<ChatRoom>>,
    selectedRoom: ChatRoom?,
    messagesState: UiState<List<ChatMessage>>,
    onSelectRoom: (ChatRoom?) -> Unit,
    onCreateRoom: (String, String) -> Unit,
    onSendMessage: (ChatRoom, String) -> Unit,
    onReportMessage: (ChatMessage) -> Unit
) {
    var messageInput by remember { mutableStateOf("") }
    var showNewRoomDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        StateContainer(
            state = roomsState,
            emptyCheck = { it.isEmpty() },
            emptyTitle = "Henüz sohbet kanalı yok",
            emptySubtitle = "Oyun içi geliştirici sohbeti başlatmak için yeni bir oda oluşturun."
        ) { rooms ->
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(rooms) { room ->
                    FilterChip(
                        selected = room.id == selectedRoom?.id,
                        onClick = { onSelectRoom(room) },
                        label = { Text(room.title) }
                    )
                }
                item {
                    FilterChip(
                        selected = false,
                        onClick = { showNewRoomDialog = true },
                        label = { Text("+ Kanal Aç") },
                        leadingIcon = { Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    )
                }
            }
        }

        if (selectedRoom != null) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(selectedRoom.title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                    Text(selectedRoom.topic, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    StateContainer(
                        state = messagesState,
                        emptyCheck = { it.isEmpty() },
                        emptyTitle = "Bu kanalda henüz mesaj yok",
                        emptySubtitle = "Takım arkadaşı bulmak veya oyun fikri paylaşmak için ilk mesajı yazın."
                    ) { messages ->
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            messages.forEach { msg ->
                                val isMine = msg.senderId == currentUserId
                                Card(
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (isMine)
                                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                        else MaterialTheme.colorScheme.surface
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = if (isMine) "${msg.senderName} (Sen)" else msg.senderName,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = msg.text,
                                                style = MaterialTheme.typography.bodyMedium
                                            )
                                        }
                                        if (!isMine) {
                                            IconButton(onClick = { onReportMessage(msg) }) {
                                                Icon(
                                                    imageVector = Icons.Filled.Flag,
                                                    contentDescription = "Mesajı bildir",
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(18.dp)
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

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = messageInput,
                    onValueChange = { messageInput = it.take(500) },
                    placeholder = { Text("Oyun içi mesaj yaz...") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chat_message_input")
                )
                Button(
                    onClick = {
                        onSendMessage(selectedRoom, messageInput)
                        messageInput = ""
                    },
                    enabled = messageInput.trim().isNotEmpty(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .height(52.dp)
                        .testTag("send_chat_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Gönder")
                }
            }
        }
    }

    if (showNewRoomDialog) {
        var title by remember { mutableStateOf("") }
        var topic by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showNewRoomDialog = false },
            title = { Text("Yeni Sohbet Kanalı") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it.take(60) },
                        label = { Text("Kanal Adı") },
                        placeholder = { Text("#tycoon-tasarim") }
                    )
                    OutlinedTextField(
                        value = topic,
                        onValueChange = { topic = it.take(140) },
                        label = { Text("Kanal Konusu") }
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCreateRoom(title, topic)
                        showNewRoomDialog = false
                    },
                    enabled = title.trim().length >= 2
                ) { Text("Oluştur") }
            },
            dismissButton = {
                TextButton(onClick = { showNewRoomDialog = false }) { Text("İptal") }
            }
        )
    }
}

@Composable
private fun FriendsTab(
    currentUserId: String,
    creatorsState: UiState<List<CreatorProfile>>,
    friendsState: UiState<List<FriendLink>>,
    requestsState: UiState<List<FriendRequest>>,
    onSendRequest: (CreatorProfile) -> Unit,
    onRespondRequest: (FriendRequest, Boolean) -> Unit
) {
    var search by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Gelen Arkadaşlık İstekleri", style = MaterialTheme.typography.titleMedium)
            StateContainer(
                state = requestsState,
                emptyCheck = { list -> list.none { it.receiverId == currentUserId && it.status == "PENDING" } },
                emptyTitle = "Bekleyen istek yok",
                emptySubtitle = "Yeni geliştiricilerle bağlantı kurmak için aşağıdaki dizinden istek gönderin."
            ) { list ->
                val incoming = list.filter { it.receiverId == currentUserId && it.status == "PENDING" }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    incoming.forEach { req ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(req.senderName, style = MaterialTheme.typography.titleSmall)
                                    Text("@${req.senderHandle}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    IconButton(onClick = { onRespondRequest(req, true) }) {
                                        Icon(Icons.Filled.Check, contentDescription = "Kabul et", tint = EmeraldSuccess)
                                    }
                                    IconButton(onClick = { onRespondRequest(req, false) }) {
                                        Icon(Icons.Filled.Close, contentDescription = "Reddet", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Text("Arkadaşlarım", style = MaterialTheme.typography.titleMedium)
            StateContainer(
                state = friendsState,
                emptyCheck = { it.isEmpty() },
                emptyTitle = "Henüz arkadaş eklenmedi",
                emptySubtitle = "Topluluktaki diğer Roblox geliştiricilerine istek gönderin."
            ) { list ->
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    list.forEach { friend ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(friend.friendName, style = MaterialTheme.typography.titleSmall)
                                    Text("@${friend.friendHandle}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                StatusPill(
                                    text = friend.statusLabel,
                                    containerColor = EmeraldSuccess.copy(alpha = 0.18f),
                                    contentColor = EmeraldSuccess
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            Text("Geliştirici Dizini & Arkadaş Ekle", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                label = { Text("Geliştirici adı veya @kullanıcıadı ara") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            StateContainer(
                state = creatorsState,
                emptyCheck = { list -> list.none { it.userId != currentUserId } },
                emptyTitle = "Başka aktif geliştirici bekleniyor",
                emptySubtitle = "Diğer kullanıcılar Google ile katıldığında burada listelenecektir."
            ) { creators ->
                val others = creators.filter {
                    it.userId != currentUserId &&
                        (search.isBlank() || it.displayName.contains(search, true) || it.handle.contains(search, true))
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    others.forEach { creator ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(creator.displayName, style = MaterialTheme.typography.titleSmall)
                                    Text("Seviye ${creator.level} • @${creator.handle}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                OutlinedButton(onClick = { onSendRequest(creator) }) {
                                    Icon(Icons.Filled.GroupAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Ekle")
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
private fun SecureTradeTab(
    currentUserId: String,
    creatorsState: UiState<List<CreatorProfile>>,
    tradesState: UiState<List<SecureTrade>>,
    onCreateTrade: (CreatorProfile, String, String, Long) -> Unit,
    onUpdateTradeAction: (SecureTrade, String) -> Unit,
    onReportTrade: (SecureTrade) -> Unit
) {
    var selectedRecipient by remember { mutableStateOf<CreatorProfile?>(null) }
    var offeredAsset by remember { mutableStateOf("") }
    var requestedAsset by remember { mutableStateOf("") }
    var escrowCoinsText by remember { mutableStateOf("100") }

    val otherCreators = ((creatorsState as? UiState.Success)?.data ?: emptyList())
        .filter { it.userId != currentUserId }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.Security,
                        contentDescription = "Emanet Korumalı Ticaret",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp)
                    )
                    Column {
                        Text("Çift Onaylı Emanet (Escrow) Ticareti", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Her takas SHA-256 emanet özeti ile kilitlenir. Her iki taraf onaylamadan varlık devri tamamlanmaz.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Yeni Güvenli Ticaret Teklifi", style = MaterialTheme.typography.titleMedium)
                    if (otherCreators.isEmpty()) {
                        Text(
                            "Teklif göndermek için toplulukta başka bir kayıtlı geliştirici gereklidir.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(otherCreators) { c ->
                                FilterChip(
                                    selected = selectedRecipient?.userId == c.userId,
                                    onClick = { selectedRecipient = c },
                                    label = { Text(c.displayName) }
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = offeredAsset,
                        onValueChange = { offeredAsset = it.take(80) },
                        label = { Text("Teklif Ettiğiniz Varlık / Taslak") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = requestedAsset,
                        onValueChange = { requestedAsset = it.take(80) },
                        label = { Text("Talep Ettiğiniz Varlık / Script") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = escrowCoinsText,
                        onValueChange = { escrowCoinsText = it.filter { ch -> ch.isDigit() }.take(6) },
                        label = { Text("Emanet ForgeCoin Miktarı") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            val target = selectedRecipient ?: return@Button
                            onCreateTrade(
                                target,
                                offeredAsset,
                                requestedAsset,
                                escrowCoinsText.toLongOrNull() ?: 0L
                            )
                            offeredAsset = ""
                            requestedAsset = ""
                        },
                        enabled = selectedRecipient != null &&
                            offeredAsset.trim().length >= 2 &&
                            requestedAsset.trim().length >= 2,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("create_trade_button")
                    ) {
                        Text("Emanet Korumalı Teklif Gönder")
                    }
                }
            }
        }

        item {
            Text("Ticaret İşlemlerim", style = MaterialTheme.typography.titleMedium)
            StateContainer(
                state = tradesState,
                emptyCheck = { it.isEmpty() },
                emptyTitle = "Aktif ticaret işlemi yok",
                emptySubtitle = "Başlattığınız veya aldığınız güvenli takaslar burada izlenir."
            ) { trades ->
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    trades.forEach { trade ->
                        val statusEnum = TradeStatus.safeValueOf(trade.status)
                        val isCompletedOrCancelled = trade.status in listOf("COMPLETED", "CANCELLED")
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${trade.initiatorName} ↔ ${trade.recipientName}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    StatusPill(
                                        text = statusEnum.labelTr,
                                        containerColor = when (statusEnum) {
                                            TradeStatus.COMPLETED -> EmeraldSuccess.copy(alpha = 0.2f)
                                            TradeStatus.DISPUTED, TradeStatus.CANCELLED -> MaterialTheme.colorScheme.error.copy(alpha = 0.18f)
                                            else -> ForgeAmber.copy(alpha = 0.2f)
                                        },
                                        contentColor = when (statusEnum) {
                                            TradeStatus.COMPLETED -> EmeraldSuccess
                                            TradeStatus.DISPUTED, TradeStatus.CANCELLED -> MaterialTheme.colorScheme.error
                                            else -> ForgeAmber
                                        }
                                    )
                                }
                                Text(
                                    text = "Verilen: ${trade.offeredAssetTitle}\nAlınan: ${trade.requestedAssetTitle}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Text(
                                    text = "Emanet: ${trade.escrowForgeCoins} FC • Doğrulama Hash: ${trade.escrowHash}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    StatusPill(
                                        text = if (trade.initiatorConfirmed) "Başlatan: Onaylı" else "Başlatan: Bekliyor",
                                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    StatusPill(
                                        text = if (trade.recipientConfirmed) "Alıcı: Onaylı" else "Alıcı: Bekliyor",
                                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                if (!isCompletedOrCancelled) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = { onUpdateTradeAction(trade, "CONFIRM") },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("Onayla")
                                        }
                                        OutlinedButton(
                                            onClick = { onUpdateTradeAction(trade, "CANCEL") }
                                        ) {
                                            Text("İptal")
                                        }
                                        IconButton(onClick = { onReportTrade(trade) }) {
                                            Icon(Icons.Filled.Flag, contentDescription = "Ticaret bildir")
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
