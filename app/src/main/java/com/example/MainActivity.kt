package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.AuthScreen
import com.example.auth.signOut
import com.example.data.SurvivalRepository
import com.example.ui.screens.FriendsScreen
import com.example.ui.screens.GamePlayScreen
import com.example.ui.screens.InventoryCraftingScreen
import com.example.ui.screens.LobbyDialog
import com.example.ui.screens.MainMenuScreen
import com.example.ui.screens.MessagesScreen
import com.example.ui.screens.NotificationsDialog
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.WardrobeScreen
import com.example.ui.theme.CrimsonBeacon
import com.example.ui.theme.LanternAmber
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ParchmentText
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SteelBorder
import com.example.ui.theme.SurvivalWorldTheme
import com.example.viewmodel.AppScreen
import com.example.viewmodel.SurvivalViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {

    private val pendingInviteCode = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        configureImmersiveBars()
        extractInviteCode(intent)

        setContent {
            SurvivalWorldTheme {
                SurvivalWorldRoot(
                    pendingInviteCode = pendingInviteCode.value,
                    onInviteCodeConsumed = { pendingInviteCode.value = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractInviteCode(intent)
    }

    private fun configureImmersiveBars() {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.statusBars())
    }

    private fun extractInviteCode(intent: Intent?) {
        val uri = intent?.data ?: return
        if (uri.scheme == "survivalworld" && uri.host == "join") {
            val raw = uri.getQueryParameter("code")?.trim()?.uppercase().orEmpty()
            val sanitized = raw.filter { it in 'A'..'Z' || it in '0'..'9' }.take(6)
            if (sanitized.length == 6) {
                pendingInviteCode.value = sanitized
            }
        }
    }
}

@Composable
private fun SurvivalWorldRoot(
    pendingInviteCode: String?,
    onInviteCodeConsumed: () -> Unit
) {
    val auth = remember { Firebase.auth }
    var currentUser by remember { mutableStateOf<FirebaseUser?>(auth.currentUser) }

    DisposableEffect(auth) {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            currentUser = firebaseAuth.currentUser
        }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = auth.currentUser })
    } else {
        key(user.uid) {
            AuthenticatedSurvivalApp(
                user = user,
                pendingInviteCode = pendingInviteCode,
                onInviteCodeConsumed = onInviteCodeConsumed
            )
        }
    }
}

@Composable
private fun AuthenticatedSurvivalApp(
    user: FirebaseUser,
    pendingInviteCode: String?,
    onInviteCodeConsumed: () -> Unit
) {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: SurvivalViewModel = viewModel(
        key = user.uid,
        factory = viewModelFactory {
            initializer {
                val dbId = appContext.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(dbId)
                SurvivalViewModel(
                    repository = SurvivalRepository(db),
                    currentUserId = user.uid,
                    userDisplayName = user.displayName.orEmpty().ifBlank { "Survivor" },
                    userEmail = user.email.orEmpty()
                )
            }
        }
    )

    val state by viewModel.ui.collectAsStateWithLifecycle()

    LaunchedEffect(state.initialized, pendingInviteCode) {
        if (state.initialized && !pendingInviteCode.isNullOrBlank()) {
            viewModel.toggleLobbyDialog(true)
            viewModel.joinLobbyByCode(pendingInviteCode)
            onInviteCodeConsumed()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        if (state.loading && !state.initialized) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = CrimsonBeacon)
            }
        } else {
            when (state.screen) {
                AppScreen.MENU -> MainMenuScreen(
                    state = state,
                    onNavigate = { viewModel.navigateTo(it) },
                    onOpenFriendsLobby = { viewModel.toggleLobbyDialog(true) },
                    onOpenNotifications = { viewModel.toggleNotificationsSheet(true) },
                    onToggleMusic = { viewModel.toggleMusic() },
                    onToggleSfx = { viewModel.toggleSfx() }
                )

                AppScreen.GAME -> GamePlayScreen(
                    state = state,
                    viewModel = viewModel,
                    onNavigate = { viewModel.navigateTo(it) },
                    onExitToMenu = {
                        if (state.isPrivateLobby) {
                            viewModel.leaveLobby()
                        } else {
                            viewModel.navigateTo(AppScreen.MENU)
                        }
                    }
                )

                AppScreen.WARDROBE -> WardrobeScreen(
                    state = state,
                    onEquip = { slot, itemId -> viewModel.equipFromInventoryOrWardrobe(slot, itemId) },
                    onBack = { viewModel.navigateBack() }
                )

                AppScreen.INVENTORY -> InventoryCraftingScreen(
                    state = state,
                    onUseItem = { viewModel.useInventoryItem(it) },
                    onDropItem = { itemId, qty -> viewModel.dropItem(itemId, qty) },
                    onSort = { viewModel.sortInventory() },
                    onSwapSlots = { from, to -> viewModel.swapInventorySlots(from, to) },
                    onCraft = { viewModel.craftRecipe(it) },
                    onBack = { viewModel.navigateBack() }
                )

                AppScreen.FRIENDS -> FriendsScreen(
                    state = state,
                    onSearch = { viewModel.searchPlayers(it) },
                    onAddFriend = { viewModel.sendFriendRequest(it) },
                    onAccept = { viewModel.acceptFriend(it) },
                    onRemove = { viewModel.removeFriend(it) },
                    onMessage = { viewModel.openChatWith(it) },
                    onInvite = { viewModel.inviteFriendToLobby(it) },
                    onBack = { viewModel.navigateBack() }
                )

                AppScreen.MESSAGES -> MessagesScreen(
                    state = state,
                    onSelectPartner = { viewModel.openChatWith(it) },
                    onSendMessage = { viewModel.sendMessage(it) },
                    onBack = { viewModel.navigateBack() }
                )

                AppScreen.PROFILE -> ProfileScreen(
                    state = state,
                    onSave = { nick, bio -> viewModel.updateProfile(nick, bio) },
                    onSignOut = {
                        viewModel.cleanupBeforeSignOut {
                            signOut(credentialManager, scope)
                        }
                    },
                    onBack = { viewModel.navigateBack() }
                )

                AppScreen.SETTINGS -> SettingsScreen(
                    state = state,
                    onSelectLanguage = { viewModel.setLanguage(it) },
                    onSelectQuality = { viewModel.setQualityMode(it) },
                    onToggleMusic = { viewModel.toggleMusic() },
                    onToggleSfx = { viewModel.toggleSfx() },
                    onBack = { viewModel.navigateBack() }
                )
            }
        }

        if (state.showLobbyDialog) {
            LobbyDialog(
                state = state,
                onCreate = { viewModel.createPrivateLobby() },
                onJoin = { viewModel.joinLobbyByCode(it) },
                onRespond = { uid, approve -> viewModel.respondLobbyRequest(uid, approve) },
                onStart = { viewModel.startLobbyAndEnterWorld() },
                onLeave = { viewModel.leaveLobby() },
                onDismiss = { viewModel.toggleLobbyDialog(false) }
            )
        }

        if (state.showNotificationsSheet) {
            NotificationsDialog(
                state = state,
                onMarkAllRead = { viewModel.markAllNotificationsRead() },
                onJoinLobbyCode = { code ->
                    viewModel.toggleNotificationsSheet(false)
                    viewModel.toggleLobbyDialog(true)
                    viewModel.joinLobbyByCode(code)
                },
                onDismiss = { viewModel.toggleNotificationsSheet(false) }
            )
        }

        // Non-blocking error banner
        AnimatedVisibility(
            visible = state.errorMessage != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 12.dp, start = 20.dp, end = 20.dp)
        ) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .border(1.dp, CrimsonBeacon, RoundedCornerShape(10.dp))
                    .testTag("error_banner")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = state.errorMessage.orEmpty(),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    TextButton(onClick = { viewModel.clearError() }) {
                        Text("OK", color = ParchmentText)
                    }
                }
            }
        }

        // Compact floating toast notification
        AnimatedVisibility(
            visible = state.toastMessage != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 18.dp)
        ) {
            Surface(
                color = SlateSurface.copy(alpha = 0.94f),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .border(1.dp, LanternAmber, RoundedCornerShape(10.dp))
                    .testTag("toast_banner")
            ) {
                Text(
                    text = state.toastMessage.orEmpty(),
                    color = ParchmentText,
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
        }
    }
}
