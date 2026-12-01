package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.DesignServices
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.CloudQueue
import androidx.compose.material.icons.outlined.DesignServices
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.BloxForgeRepository
import com.example.model.GameProject
import com.example.model.UiState
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.signOut
import com.example.ui.components.StatusPill
import com.example.ui.screens.CloudVaultScreen
import com.example.ui.screens.DiscoverScreen
import com.example.ui.screens.ProfileAndModerationScreen
import com.example.ui.screens.SocialAndTradeScreen
import com.example.ui.screens.StudioAndAnalyticsScreen
import com.example.ui.theme.BloxForgeTheme
import com.example.ui.theme.ForgeAmber
import com.example.viewmodel.BloxForgeViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

enum class MainDestination(
    val labelTr: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
) {
    DISCOVER("Keşfet", Icons.Filled.Explore, Icons.Outlined.Explore, "nav_discover"),
    STUDIO("Stüdyo", Icons.Filled.DesignServices, Icons.Outlined.DesignServices, "nav_studio"),
    SOCIAL("Sosyal", Icons.Filled.Forum, Icons.Outlined.Forum, "nav_social"),
    CLOUD("Bulut", Icons.Filled.CloudQueue, Icons.Outlined.CloudQueue, "nav_cloud"),
    PROFILE("Profil", Icons.Filled.Person, Icons.Outlined.Person, "nav_profile")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BloxForgeTheme(darkTheme = true) {
                AppNavigation()
            }
        }
    }
}

@Composable
fun AppNavigation(auth: FirebaseAuth = Firebase.auth) {
    var currentUser by remember { mutableStateOf(auth.currentUser) }
    DisposableEffect(auth) {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            currentUser = firebaseAuth.currentUser
        }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            onAuthSuccess = { currentUser = auth.currentUser }
        )
    } else {
        key(user.uid) {
            BloxForgeMainShell(
                currentUserId = user.uid,
                initialDisplayName = user.displayName
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BloxForgeMainShell(
    currentUserId: String,
    initialDisplayName: String?
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: BloxForgeViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val repo = BloxForgeRepository(app)
                BloxForgeViewModel(
                    repository = repo,
                    currentUserId = currentUserId,
                    initialDisplayName = initialDisplayName
                )
            }
        }
    )

    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
    val myProfileState by viewModel.myProfile.collectAsStateWithLifecycle()
    val publicGamesState by viewModel.publicGames.collectAsStateWithLifecycle()
    val myGamesState by viewModel.myGames.collectAsStateWithLifecycle()
    val selectedGameForDetail by viewModel.selectedGameForDetail.collectAsStateWithLifecycle()
    val selectedImprovements by viewModel.selectedGameImprovements.collectAsStateWithLifecycle()
    val selectedAnalyticsGameId by viewModel.selectedAnalyticsGameId.collectAsStateWithLifecycle()
    val selectedAnalytics by viewModel.selectedGameAnalytics.collectAsStateWithLifecycle()
    val chatRoomsState by viewModel.publicChatRooms.collectAsStateWithLifecycle()
    val selectedChatRoom by viewModel.selectedChatRoom.collectAsStateWithLifecycle()
    val activeMessages by viewModel.activeChatMessages.collectAsStateWithLifecycle()
    val creatorsState by viewModel.creatorsDirectory.collectAsStateWithLifecycle()
    val friendsState by viewModel.friends.collectAsStateWithLifecycle()
    val friendRequestsState by viewModel.friendRequests.collectAsStateWithLifecycle()
    val myTradesState by viewModel.myTrades.collectAsStateWithLifecycle()
    val sharedAssetsState by viewModel.sharedAssets.collectAsStateWithLifecycle()
    val encryptedBackupsState by viewModel.encryptedBackups.collectAsStateWithLifecycle()
    val decryptedBackupPreview by viewModel.decryptedBackupPreview.collectAsStateWithLifecycle()
    val syncDevicesState by viewModel.syncDevices.collectAsStateWithLifecycle()
    val myReportsState by viewModel.myReports.collectAsStateWithLifecycle()
    val adminReportsState by viewModel.adminReports.collectAsStateWithLifecycle()

    var currentDestination by rememberSaveable { mutableStateOf(MainDestination.DISCOVER) }
    var remixSource by remember { mutableStateOf<GameProject?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(statusBanner) {
        val msg = statusBanner
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusBanner()
        }
    }

    if (currentDestination != MainDestination.DISCOVER) {
        BackHandler {
            currentDestination = MainDestination.DISCOVER
        }
    }

    val coins = (myProfileState as? UiState.Success)?.data?.forgeCoins ?: 0L

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = "Mineblox • ${currentDestination.labelTr}",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    },
                    actions = {
                        StatusPill(
                            text = "$coins FC",
                            containerColor = ForgeAmber.copy(alpha = 0.2f),
                            contentColor = ForgeAmber
                        )
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    )
                )
            },
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar {
                        MainDestination.entries.forEach { dest ->
                            val selected = currentDestination == dest
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentDestination = dest },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.labelTr
                                    )
                                },
                                label = { Text(dest.labelTr) },
                                modifier = Modifier.testTag(dest.tag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail) {
                    NavigationRail {
                        MainDestination.entries.forEach { dest ->
                            val selected = currentDestination == dest
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentDestination = dest },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.labelTr
                                    )
                                },
                                label = { Text(dest.labelTr) },
                                modifier = Modifier.testTag(dest.tag)
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Box(
                        modifier = Modifier
                            .widthIn(max = 840.dp)
                            .fillMaxSize()
                    ) {
                        when (currentDestination) {
                            MainDestination.DISCOVER -> DiscoverScreen(
                                gamesState = publicGamesState,
                                selectedGame = selectedGameForDetail,
                                improvementsState = selectedImprovements,
                                currentUserId = currentUserId,
                                onVoteGame = { viewModel.voteForGame(it) },
                                onSelectGame = { viewModel.selectGameForDetail(it) },
                                onSubmitImprovement = { game, cat, title, desc ->
                                    viewModel.submitImprovement(game, cat, title, desc)
                                },
                                onUpvoteImprovement = { gameId, impId ->
                                    viewModel.upvoteImprovement(gameId, impId)
                                },
                                onUpdateImprovementStatus = { gameId, impId, status ->
                                    viewModel.updateImprovementStatus(gameId, impId, status)
                                },
                                onRemixInStudio = { game ->
                                    remixSource = game
                                    currentDestination = MainDestination.STUDIO
                                },
                                onReport = { type, id, title, reason, sev ->
                                    viewModel.submitModerationReport(type, id, title, reason, sev)
                                }
                            )

                            MainDestination.STUDIO -> StudioAndAnalyticsScreen(
                                remixSource = remixSource,
                                myGamesState = myGamesState,
                                selectedAnalyticsGameId = selectedAnalyticsGameId,
                                analyticsState = selectedAnalytics,
                                onClearRemixSource = { remixSource = null },
                                onSelectAnalyticsGame = { viewModel.selectAnalyticsGame(it) },
                                onPublishGame = { title, summary, genre, thumb, maxP, mechs, nodes, luau, isPub, forkId ->
                                    viewModel.publishGame(
                                        title, summary, genre, thumb, maxP, mechs, nodes, luau, isPub, forkId
                                    )
                                }
                            )

                            MainDestination.SOCIAL -> SocialAndTradeScreen(
                                currentUserId = currentUserId,
                                chatRoomsState = chatRoomsState,
                                selectedRoom = selectedChatRoom,
                                messagesState = activeMessages,
                                creatorsState = creatorsState,
                                friendsState = friendsState,
                                friendRequestsState = friendRequestsState,
                                tradesState = myTradesState,
                                onSelectChatRoom = { viewModel.selectChatRoom(it) },
                                onCreateChatRoom = { title, topic -> viewModel.createChatRoom(title, topic) },
                                onSendChatMessage = { room, text -> viewModel.sendChatMessage(room, text) },
                                onSendFriendRequest = { viewModel.sendFriendRequest(it) },
                                onRespondFriendRequest = { req, accept ->
                                    viewModel.respondToFriendRequest(req, accept)
                                },
                                onCreateSecureTrade = { recipient, offer, req, coinsEscrow ->
                                    viewModel.createSecureTrade(recipient, offer, req, coinsEscrow)
                                },
                                onUpdateTradeAction = { trade, action ->
                                    viewModel.updateTradeAction(trade, action)
                                },
                                onReport = { type, id, title, reason, sev ->
                                    viewModel.submitModerationReport(type, id, title, reason, sev)
                                }
                            )

                            MainDestination.CLOUD -> CloudVaultScreen(
                                currentUserId = currentUserId,
                                assetsState = sharedAssetsState,
                                backupsState = encryptedBackupsState,
                                syncDevicesState = syncDevicesState,
                                decryptedBackupPreview = decryptedBackupPreview,
                                onRegisterAsset = { title, type, sizeKb, tier ->
                                    viewModel.registerCloudAsset(title, type, sizeKb, tier)
                                },
                                onUpdateAssetTier = { id, tier -> viewModel.updateAssetTier(id, tier) },
                                onCreateEncryptedBackup = { label, pass ->
                                    viewModel.createEncryptedBackup(label, pass)
                                },
                                onDecryptBackup = { rec, pass ->
                                    viewModel.decryptBackupRecord(rec, pass)
                                },
                                onClearDecryptedPreview = { viewModel.clearDecryptedPreview() },
                                onRegisterSyncDevice = { name, platform ->
                                    viewModel.registerSyncDevice(name, platform)
                                },
                                onSyncDeviceNow = { viewModel.syncDeviceNow(it) }
                            )

                            MainDestination.PROFILE -> ProfileAndModerationScreen(
                                profileState = myProfileState,
                                isAdminUser = viewModel.isAdminUser,
                                myReportsState = myReportsState,
                                adminReportsState = adminReportsState,
                                onUpdateProfile = { name, bio, avatar ->
                                    viewModel.updateProfile(name, bio, avatar)
                                },
                                onModerateReport = { rep, status, notes ->
                                    viewModel.moderateReport(rep, status, notes)
                                },
                                onSignOut = {
                                    signOut(credentialManager = credentialManager, scope = scope)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
