package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.signOutUser
import com.example.data.MyCatRepository
import com.example.data.UiState
import com.example.ui.components.RoyalGradientBackground
import com.example.ui.screens.AgenciesScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.GiftsScreen
import com.example.ui.screens.HomeRoomsScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ProfileSetupScreen
import com.example.ui.screens.VoiceRoomDetailScreen
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.DeepPlumContainer
import com.example.ui.theme.DeepRoyalPurple
import com.example.ui.theme.ImperialGold
import com.example.ui.theme.MyCatTheme
import com.example.ui.theme.RoyalAmethystSurface
import com.example.ui.theme.VelvetMidnight
import com.example.viewmodel.MyCatViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        setContent {
            MyCatTheme {
                MyCatRootApp()
            }
        }
    }
}

private enum class MyCatTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    HOME("home", R.string.nav_home, Icons.Rounded.Home, Icons.Outlined.Home),
    AGENCIES("agencies", R.string.nav_agencies, Icons.Rounded.Groups, Icons.Outlined.Groups),
    GIFTS("gifts", R.string.nav_gifts, Icons.Rounded.CardGiftcard, Icons.Outlined.CardGiftcard),
    PROFILE("profile", R.string.nav_profile, Icons.Rounded.Person, Icons.Outlined.Person),
}

@Composable
private fun MyCatRootApp() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            onAuthSuccess = { currentUser = Firebase.auth.currentUser },
        )
    } else {
        key(user.uid) {
            AuthenticatedMyCatApp(
                currentUserId = user.uid,
                suggestedName = user.displayName.orEmpty(),
            )
        }
    }
}

@Composable
private fun AuthenticatedMyCatApp(
    currentUserId: String,
    suggestedName: String,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    val viewModel: MyCatViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                MyCatViewModel(MyCatRepository(db), currentUserId)
            }
        },
    )

    val profileState by viewModel.userProfileState.collectAsStateWithLifecycle()
    val directoryState by viewModel.directoryUsersState.collectAsStateWithLifecycle()
    val roomsState by viewModel.liveRoomsState.collectAsStateWithLifecycle()
    val agenciesState by viewModel.agenciesState.collectAsStateWithLifecycle()
    val giftHistoryState by viewModel.giftHistoryState.collectAsStateWithLifecycle()
    val selectedAgencyId by viewModel.selectedAgencyId.collectAsStateWithLifecycle()
    val selectedAgencyMembersState by viewModel.selectedAgencyMembersState.collectAsStateWithLifecycle()
    val activeRoomId by viewModel.activeRoomId.collectAsStateWithLifecycle()
    val activeRoomState by viewModel.activeRoomState.collectAsStateWithLifecycle()
    val activeRoomMicsState by viewModel.activeRoomMicsState.collectAsStateWithLifecycle()
    val activeRoomParticipantsState by viewModel.activeRoomParticipantsState.collectAsStateWithLifecycle()
    val activeRoomMessagesState by viewModel.activeRoomMessagesState.collectAsStateWithLifecycle()
    val liveMicAmplitude by viewModel.liveMicAmplitude.collectAsStateWithLifecycle()
    val feedbackMessage by viewModel.feedbackMessage.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    LaunchedEffect(feedbackMessage) {
        val msg = feedbackMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearFeedback()
        }
    }

    when (val pState = profileState) {
        is UiState.Loading -> {
            RoyalGradientBackground {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = ImperialGold)
                }
            }
        }

        is UiState.Error -> {
            RoyalGradientBackground {
                Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    Text(
                        text = pState.message,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
            }
        }

        is UiState.Success -> {
            val userProfile = pState.data
            if (userProfile == null) {
                ProfileSetupScreen(
                    suggestedName = suggestedName,
                    isBusy = isBusy,
                    onCreateProfile = { name, bio, preset, avatarUrl ->
                        viewModel.createProfile(name, bio, preset, avatarUrl)
                    },
                )
            } else {
                val activeRoom = (activeRoomState as? UiState.Success)?.data
                val directoryUsers = (directoryState as? UiState.Success)?.data.orEmpty()

                if (!activeRoomId.isNullOrBlank() && activeRoom != null && activeRoom.status == "live") {
                    Box(Modifier.fillMaxSize()) {
                        VoiceRoomDetailScreen(
                            room = activeRoom,
                            currentUser = userProfile,
                            micSeats = (activeRoomMicsState as? UiState.Success)?.data.orEmpty(),
                            participants = (activeRoomParticipantsState as? UiState.Success)?.data.orEmpty(),
                            messages = (activeRoomMessagesState as? UiState.Success)?.data.orEmpty(),
                            directoryUsers = directoryUsers,
                            liveMicAmplitude = liveMicAmplitude,
                            onLeaveRoom = { viewModel.leaveActiveRoom() },
                            onCloseRoom = { viewModel.closeActiveRoom {} },
                            onClaimMic = { seatIdx, existing -> viewModel.claimMicSeat(activeRoom, seatIdx, existing) },
                            onLeaveMic = { seatIdx -> viewModel.leaveMicSeat(activeRoom.id, seatIdx) },
                            onToggleMute = { seatIdx, muted, hasPerm ->
                                viewModel.setMicMuteState(activeRoom.id, seatIdx, muted, hasPerm)
                            },
                            onModeratorToggleLock = { seatIdx, existing ->
                                viewModel.moderatorToggleLockSeat(activeRoom, seatIdx, existing)
                            },
                            onModeratorKickSeat = { seatIdx ->
                                viewModel.moderatorKickSeat(activeRoom, seatIdx)
                            },
                            onSendMessage = { text -> viewModel.sendRoomChatMessage(activeRoom.id, text) },
                            onSendGift = { rec, gift -> viewModel.sendGift(rec, gift, activeRoom.id) },
                        )
                        SnackbarHost(
                            hostState = snackbarHostState,
                            modifier = Modifier.align(Alignment.TopCenter).padding(top = 48.dp, start = 16.dp, end = 16.dp),
                        ) { data ->
                            Snackbar(
                                snackbarData = data,
                                containerColor = DeepRoyalPurple,
                                contentColor = ChampagneGold,
                            )
                        }
                    }
                } else {
                    var selectedTab by rememberSaveable { mutableStateOf(MyCatTab.HOME) }

                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        val useRail = maxWidth >= 680.dp

                        Scaffold(
                            containerColor = Color.Transparent,
                            contentWindowInsets = WindowInsets.safeDrawing,
                            snackbarHost = {
                                SnackbarHost(snackbarHostState) { data ->
                                    Snackbar(
                                        snackbarData = data,
                                        containerColor = DeepRoyalPurple,
                                        contentColor = ChampagneGold,
                                    )
                                }
                            },
                            bottomBar = {
                                if (!useRail) {
                                    NavigationBar(
                                        containerColor = RoyalAmethystSurface,
                                        windowInsets = WindowInsets.navigationBars,
                                    ) {
                                        MyCatTab.entries.forEach { tab ->
                                            val selected = selectedTab == tab
                                            NavigationBarItem(
                                                selected = selected,
                                                onClick = { selectedTab = tab },
                                                icon = {
                                                    Icon(
                                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                        contentDescription = stringResource(tab.labelRes),
                                                    )
                                                },
                                                label = { Text(stringResource(tab.labelRes)) },
                                                colors = NavigationBarItemDefaults.colors(
                                                    selectedIconColor = VelvetMidnight,
                                                    selectedTextColor = ChampagneGold,
                                                    indicatorColor = ImperialGold,
                                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                                ),
                                                modifier = Modifier.testTag("nav_tab_${tab.route}"),
                                            )
                                        }
                                    }
                                }
                            },
                        ) { innerPadding ->
                            RoyalGradientBackground {
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(innerPadding),
                                ) {
                                    if (useRail) {
                                        NavigationRail(
                                            containerColor = RoyalAmethystSurface,
                                        ) {
                                            MyCatTab.entries.forEach { tab ->
                                                val selected = selectedTab == tab
                                                NavigationRailItem(
                                                    selected = selected,
                                                    onClick = { selectedTab = tab },
                                                    icon = {
                                                        Icon(
                                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                            contentDescription = stringResource(tab.labelRes),
                                                        )
                                                    },
                                                    label = { Text(stringResource(tab.labelRes)) },
                                                    colors = NavigationRailItemDefaults.colors(
                                                        selectedIconColor = VelvetMidnight,
                                                        selectedTextColor = ChampagneGold,
                                                        indicatorColor = ImperialGold,
                                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    ),
                                                )
                                            }
                                        }
                                    }

                                    Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                                        when (selectedTab) {
                                            MyCatTab.HOME -> HomeRoomsScreen(
                                                userProfile = userProfile,
                                                roomsState = roomsState,
                                                isBusy = isBusy,
                                                onCreateRoom = { title, cat, cap ->
                                                    viewModel.createRoom(title, cat, cap) {}
                                                },
                                                onEnterRoom = { room -> viewModel.openRoom(room) },
                                            )

                                            MyCatTab.AGENCIES -> AgenciesScreen(
                                                currentUser = userProfile,
                                                agenciesState = agenciesState,
                                                selectedAgencyId = selectedAgencyId,
                                                selectedAgencyMembersState = selectedAgencyMembersState,
                                                directoryUsers = directoryUsers,
                                                isBusy = isBusy,
                                                onSelectAgency = { viewModel.selectAgency(it) },
                                                onCreateAgency = { name, desc, badge ->
                                                    viewModel.createAgency(name, desc, badge)
                                                },
                                                onAddMember = { agency, target ->
                                                    viewModel.addAgencyMember(agency, target)
                                                },
                                                onRemoveMember = { agency, targetUid, targetName ->
                                                    viewModel.removeAgencyMember(agency, targetUid, targetName)
                                                },
                                                onAssignManager = { agency, member ->
                                                    viewModel.assignAgencyManager(agency, member)
                                                },
                                            )

                                            MyCatTab.GIFTS -> GiftsScreen(
                                                currentUser = userProfile,
                                                directoryUsers = directoryUsers,
                                                giftHistoryState = giftHistoryState,
                                                isBusy = isBusy,
                                                onClaimDailyBonus = { viewModel.claimDailyBonus() },
                                                onSendGift = { rec, gift -> viewModel.sendGift(rec, gift) },
                                            )

                                            MyCatTab.PROFILE -> ProfileScreen(
                                                userProfile = userProfile,
                                                giftHistoryState = giftHistoryState,
                                                isBusy = isBusy,
                                                onUpdateProfile = { name, bio, preset, avatarUrl ->
                                                    viewModel.updateProfile(name, bio, preset, avatarUrl)
                                                },
                                                onSignOut = {
                                                    signOutUser(
                                                        credentialManager = credentialManager,
                                                        scope = scope,
                                                        onBeforeSignOut = { viewModel.cleanupBeforeSignOut() },
                                                    )
                                                },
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
