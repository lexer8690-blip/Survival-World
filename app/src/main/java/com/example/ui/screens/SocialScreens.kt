package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.core.AppLanguage
import com.example.core.Localization
import com.example.data.PlayerDirectoryDoc
import com.example.ui.theme.CrimsonBeacon
import com.example.ui.theme.LanternAmber
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ParchmentText
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SteelBorder
import com.example.ui.theme.SurvivorMoss
import com.example.viewmodel.QualityMode
import com.example.viewmodel.SurvivalUiState

// --- FRIENDS SCREEN ---
@Composable
fun FriendsScreen(
    state: SurvivalUiState,
    onSearch: (String) -> Unit,
    onAddFriend: (PlayerDirectoryDoc) -> Unit,
    onAccept: (String) -> Unit,
    onRemove: (String) -> Unit,
    onMessage: (PlayerDirectoryDoc) -> Unit,
    onInvite: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val s = Localization.strings(state.language)
    var query by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = s.back, tint = ParchmentText)
            }
            Text(s.friends, style = MaterialTheme.typography.headlineMedium, color = ParchmentText)
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(s.searchPlayers) },
                singleLine = true,
                modifier = Modifier.weight(1f).testTag("friends_search_input")
            )
            Button(
                onClick = { onSearch(query) },
                colors = ButtonDefaults.buttonColors(containerColor = CrimsonBeacon),
                modifier = Modifier.height(52.dp).testTag("friends_search_button")
            ) {
                Icon(Icons.Rounded.Search, contentDescription = s.searchPlayers)
            }
        }

        Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            // Left: Friends & pending requests
            Surface(
                color = SlateSurface,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(0.55f).fillMaxHeight().border(1.dp, SteelBorder, RoundedCornerShape(12.dp))
            ) {
                if (state.friends.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
                        Text(s.emptyFriends, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else {
                    LazyColumn(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(state.friends, key = { it.friendUid }) { f ->
                            val dir = state.directory.firstOrNull { it.userId == f.friendUid }
                            val isOnline = dir?.onlineStatus == "online" || dir?.onlineStatus == "in_game"
                            Surface(
                                color = ObsidianBg,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth().border(1.dp, SteelBorder, RoundedCornerShape(8.dp))
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Box(
                                            modifier = Modifier.size(10.dp).clip(CircleShape)
                                                .background(if (isOnline) SurvivorMoss else Color.Gray)
                                        )
                                        Column {
                                            Text(f.nickname, style = MaterialTheme.typography.titleMedium, color = ParchmentText)
                                            Text(
                                                text = "${f.playerCode} • ${f.status.uppercase()}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (isOnline) SurvivorMoss else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        if (f.status == "pending_in") {
                                            Button(onClick = { onAccept(f.friendUid) }, colors = ButtonDefaults.buttonColors(containerColor = SurvivorMoss)) {
                                                Text(s.accept, style = MaterialTheme.typography.labelSmall)
                                            }
                                        } else if (f.status == "accepted") {
                                            OutlinedButton(onClick = {
                                                onMessage(dir ?: PlayerDirectoryDoc(userId = f.friendUid, nickname = f.nickname, playerCode = f.playerCode))
                                            }) {
                                                Text("CHAT", style = MaterialTheme.typography.labelSmall)
                                            }
                                            if (state.activeLobby != null) {
                                                OutlinedButton(onClick = { onInvite(f.friendUid) }) {
                                                    Text("INVITE", style = MaterialTheme.typography.labelSmall, color = LanternAmber)
                                                }
                                            }
                                        }
                                        OutlinedButton(onClick = { onRemove(f.friendUid) }) {
                                            Text(s.remove, style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Right: Directory search results
            Surface(
                color = SlateSurface,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(0.45f).fillMaxHeight().border(1.dp, SteelBorder, RoundedCornerShape(12.dp))
            ) {
                val results = state.searchResults.ifEmpty { state.directory.filter { it.userId != state.userId } }
                LazyColumn(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(results, key = { it.userId }) { p ->
                        val already = state.friends.any { it.friendUid == p.userId }
                        Surface(
                            color = ObsidianBg,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth().border(1.dp, SteelBorder, RoundedCornerShape(8.dp))
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(p.nickname, style = MaterialTheme.typography.titleMedium, color = ParchmentText)
                                    Text("${p.playerCode} • ${p.onlineStatus.uppercase()}", style = MaterialTheme.typography.labelSmall, color = LanternAmber)
                                }
                                if (!already) {
                                    IconButton(onClick = { onAddFriend(p) }) {
                                        Icon(Icons.Rounded.PersonAdd, contentDescription = s.addFriend, tint = CrimsonBeacon)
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

// --- MESSAGES SCREEN ---
@Composable
fun MessagesScreen(
    state: SurvivalUiState,
    onSelectPartner: (PlayerDirectoryDoc) -> Unit,
    onSendMessage: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val s = Localization.strings(state.language)
    var draft by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = s.back, tint = ParchmentText)
            }
            Text(s.messages, style = MaterialTheme.typography.headlineMedium, color = ParchmentText)
        }

        Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            // Left: Conversation threads
            Surface(
                color = SlateSurface,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(0.35f).fillMaxHeight().border(1.dp, SteelBorder, RoundedCornerShape(12.dp))
            ) {
                if (state.conversations.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize().padding(14.dp), contentAlignment = Alignment.Center) {
                        Text(s.emptyMessages, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else {
                    LazyColumn(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(state.conversations, key = { it.id }) { conv ->
                            val otherUid = conv.memberUids.firstOrNull { it != state.userId } ?: return@items
                            val otherName = conv.memberNames[otherUid] ?: "Survivor"
                            val unread = conv.unreadByUid == state.userId && conv.unreadCount > 0
                            Surface(
                                color = if (state.activeChatPartner?.userId == otherUid) CrimsonBeacon.copy(alpha = 0.25f) else ObsidianBg,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelectPartner(PlayerDirectoryDoc(userId = otherUid, nickname = otherName)) }
                                    .padding(2.dp)
                            ) {
                                Row(modifier = Modifier.padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(otherName, style = MaterialTheme.typography.titleMedium, color = ParchmentText)
                                        Text(conv.lastMessage, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                    }
                                    if (unread) {
                                        Surface(color = CrimsonBeacon, shape = CircleShape) {
                                            Text("${conv.unreadCount}", style = MaterialTheme.typography.labelSmall, color = ParchmentText, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Right: Active chat thread
            Surface(
                color = SlateSurface,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(0.65f).fillMaxHeight().border(1.dp, SteelBorder, RoundedCornerShape(12.dp))
            ) {
                val partner = state.activeChatPartner
                if (partner == null) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(s.emptyMessages, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else {
                    Column(modifier = Modifier.fillMaxSize().padding(10.dp)) {
                        Text(partner.nickname, style = MaterialTheme.typography.titleMedium, color = LanternAmber)
                        Spacer(modifier = Modifier.height(6.dp))
                        LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(state.activeMessages, key = { it.id }) { msg ->
                                val mine = msg.senderUid == state.userId
                                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = if (mine) Alignment.CenterEnd else Alignment.CenterStart) {
                                    Surface(
                                        color = if (mine) CrimsonBeacon else ObsidianBg,
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Text(
                                            text = msg.body,
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = ParchmentText,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                        )
                                    }
                                }
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = draft,
                                onValueChange = { draft = it },
                                placeholder = { Text(s.typeMessage) },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = {
                                    if (draft.isNotBlank()) {
                                        onSendMessage(draft)
                                        draft = ""
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = CrimsonBeacon),
                                modifier = Modifier.height(52.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = s.send)
                            }
                        }
                    }
                }
            }
        }
    }
}

// --- PROFILE SCREEN ---
@Composable
fun ProfileScreen(
    state: SurvivalUiState,
    onSave: (String, String) -> Unit,
    onSignOut: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val s = Localization.strings(state.language)
    val clipboard = LocalClipboardManager.current
    var nick by remember(state.nickname) { mutableStateOf(state.nickname) }
    var bio by remember(state.bio) { mutableStateOf(state.bio) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = s.back, tint = ParchmentText)
            }
            Text(s.profile, style = MaterialTheme.typography.headlineMedium, color = ParchmentText)
        }

        Surface(
            color = SlateSurface,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().border(1.dp, SteelBorder, RoundedCornerShape(14.dp))
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Column {
                        Text("${s.uniqueId}: ${state.playerCode}", style = MaterialTheme.typography.titleMedium, color = LanternAmber)
                        Text(state.email, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    OutlinedButton(onClick = { clipboard.setText(AnnotatedString(state.playerCode)) }) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("COPY")
                    }
                }
                OutlinedTextField(value = nick, onValueChange = { nick = it.take(24) }, label = { Text(s.nickname) }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = bio, onValueChange = { bio = it.take(160) }, label = { Text(s.bio) }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = { onSave(nick, bio) },
                        colors = ButtonDefaults.buttonColors(containerColor = CrimsonBeacon),
                        modifier = Modifier.height(48.dp)
                    ) { Text(s.save) }
                    OutlinedButton(onClick = onSignOut, modifier = Modifier.height(48.dp).testTag("sign_out_button")) {
                        Text(s.signOut, color = CrimsonBeacon)
                    }
                }
            }
        }
    }
}

// --- SETTINGS SCREEN (6 Languages, NO Russian!) ---
@Composable
fun SettingsScreen(
    state: SurvivalUiState,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSelectQuality: (QualityMode) -> Unit,
    onToggleMusic: () -> Unit = {},
    onToggleSfx: () -> Unit = {},
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val s = Localization.strings(state.language)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = s.back, tint = ParchmentText)
            }
            Text(s.settings, style = MaterialTheme.typography.headlineMedium, color = ParchmentText)
        }

        Surface(
            color = SlateSurface,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().border(1.dp, SteelBorder, RoundedCornerShape(14.dp))
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(s.language, style = MaterialTheme.typography.titleMedium, color = LanternAmber)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AppLanguage.entries.forEach { lang ->
                        FilterChip(
                            selected = state.language == lang,
                            onClick = { onSelectLanguage(lang) },
                            label = { Text(lang.displayName) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = CrimsonBeacon),
                            modifier = Modifier.testTag("lang_chip_${lang.code}")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))
                Text(s.graphicsQuality, style = MaterialTheme.typography.titleMedium, color = LanternAmber)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        QualityMode.ULTRA to "ULTRA PIXEL FX",
                        QualityMode.HIGH to s.qualityHigh,
                        QualityMode.BALANCED to s.qualityBalanced,
                        QualityMode.LOW to s.qualityLow
                    ).forEach { (mode, label) ->
                        FilterChip(
                            selected = state.qualityMode == mode,
                            onClick = { onSelectQuality(mode) },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = if (mode == QualityMode.ULTRA) LanternAmber else CrimsonBeacon,
                                selectedLabelColor = if (mode == QualityMode.ULTRA) ObsidianBg else ParchmentText
                            ),
                            modifier = Modifier.testTag("quality_chip_${mode.key}")
                        )
                    }
                }
                Text(
                    text = "ULTRA enables reactive pixel grass & swaying foliage, dust puffs, campfire embers, limb debris, and wider chunk radius.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(4.dp))
                Text("AUDIO", style = MaterialTheme.typography.titleMedium, color = LanternAmber)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = state.musicEnabled,
                        onClick = onToggleMusic,
                        label = { Text(if (state.musicEnabled) "Ambient Music: ON" else "Ambient Music: OFF") },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = SurvivorMoss),
                        modifier = Modifier.testTag("settings_music_chip")
                    )
                    FilterChip(
                        selected = state.sfxEnabled,
                        onClick = onToggleSfx,
                        label = { Text(if (state.sfxEnabled) "Sound FX: ON" else "Sound FX: OFF") },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = SurvivorMoss),
                        modifier = Modifier.testTag("settings_sfx_chip")
                    )
                }

                Text(s.controlsHint, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

// --- PLAY WITH FRIENDS LOBBY DIALOG ---
@Composable
fun LobbyDialog(
    state: SurvivalUiState,
    onCreate: () -> Unit,
    onJoin: (String) -> Unit,
    onRespond: (String, Boolean) -> Unit,
    onStart: () -> Unit,
    onLeave: () -> Unit,
    onDismiss: () -> Unit
) {
    val s = Localization.strings(state.language)
    val context = LocalContext.current
    var codeInput by remember { mutableStateOf("") }
    val lobby = state.activeLobby

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = SlateSurface,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth().border(1.5.dp, LanternAmber, RoundedCornerShape(16.dp))
        ) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("PRIVATE LOBBY", style = MaterialTheme.typography.headlineMedium, color = ParchmentText)
                Surface(
                    color = Color(0x28F0A53B),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth().border(1.dp, LanternAmber.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                ) {
                    Text(
                        text = "Fresh ephemeral run: everyone starts at spawn with starter gear. Nothing saves to cloud — closing or leaving restores your public world save.",
                        style = MaterialTheme.typography.labelSmall,
                        color = LanternAmber,
                        modifier = Modifier.padding(10.dp)
                    )
                }

                if (lobby == null) {
                    Button(
                        onClick = onCreate,
                        colors = ButtonDefaults.buttonColors(containerColor = CrimsonBeacon),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("create_lobby_button")
                    ) { Text(s.createLobby) }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = codeInput,
                            onValueChange = { codeInput = it.uppercase().take(6) },
                            label = { Text(s.lobbyCode) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = { if (codeInput.length == 6) onJoin(codeInput) },
                            modifier = Modifier.height(52.dp)
                        ) { Text(s.joinByCode) }
                    }
                } else {
                    val isHost = lobby.hostUid == state.userId
                    Surface(
                        color = ObsidianBg,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().border(1.dp, SteelBorder, RoundedCornerShape(10.dp))
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(s.lobbyCode, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(lobby.code, style = MaterialTheme.typography.displayMedium, color = LanternAmber)
                            }
                            OutlinedButton(onClick = {
                                val inviteLink = "survivalworld://join?code=${lobby.code}"
                                val sendIntent = Intent().apply {
                                    action = Intent.ACTION_SEND
                                    putExtra(Intent.EXTRA_TEXT, "Join my Survival World squad! Code: ${lobby.code} — $inviteLink")
                                    type = "text/plain"
                                }
                                context.startActivity(Intent.createChooser(sendIntent, s.shareInvite))
                            }) {
                                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(s.shareInvite, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }

                    Text("${s.members} (${lobby.memberUids.size}/${lobby.maxPlayers})", style = MaterialTheme.typography.labelMedium, color = SurvivorMoss)
                    Text(lobby.memberUids.joinToString(" • ") { lobby.memberNames[it] ?: it }, style = MaterialTheme.typography.bodyMedium, color = ParchmentText)

                    if (isHost && lobby.pendingUids.isNotEmpty()) {
                        Text(s.pendingRequests, style = MaterialTheme.typography.labelMedium, color = LanternAmber)
                        lobby.pendingUids.forEach { uid ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(lobby.pendingNames[uid] ?: uid, color = ParchmentText)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Button(onClick = { onRespond(uid, true) }, colors = ButtonDefaults.buttonColors(containerColor = SurvivorMoss)) { Text(s.accept) }
                                    OutlinedButton(onClick = { onRespond(uid, false) }) { Text(s.decline) }
                                }
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onStart,
                            colors = ButtonDefaults.buttonColors(containerColor = CrimsonBeacon),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) { Text(s.startGame) }
                        OutlinedButton(onClick = onLeave, modifier = Modifier.height(48.dp)) { Text(s.leaveLobby) }
                    }
                }

                OutlinedButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth().height(48.dp)) { Text(s.close) }
            }
        }
    }
}

// --- NOTIFICATIONS DIALOG ---
@Composable
fun NotificationsDialog(
    state: SurvivalUiState,
    onMarkAllRead: () -> Unit,
    onJoinLobbyCode: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val s = Localization.strings(state.language)
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = SlateSurface,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth().border(1.dp, SteelBorder, RoundedCornerShape(16.dp))
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(s.notifications, style = MaterialTheme.typography.headlineMedium, color = ParchmentText)
                    if (state.unreadNotificationsCount > 0) {
                        OutlinedButton(onClick = onMarkAllRead) { Text(s.markAllRead, style = MaterialTheme.typography.labelSmall) }
                    }
                }
                if (state.notifications.isEmpty()) {
                    Text(s.emptyNotifications, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    LazyColumn(modifier = Modifier.height(220.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(state.notifications, key = { it.id }) { n ->
                            Surface(
                                color = if (n.readState) ObsidianBg else CrimsonBeacon.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth().border(1.dp, SteelBorder, RoundedCornerShape(8.dp))
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(n.title, style = MaterialTheme.typography.labelLarge, color = ParchmentText)
                                        Text(n.body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    if (n.type == "lobby_invite" && n.roomCode.isNotBlank()) {
                                        Button(onClick = { onJoinLobbyCode(n.roomCode) }, colors = ButtonDefaults.buttonColors(containerColor = LanternAmber)) {
                                            Text("JOIN", color = ObsidianBg, style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                OutlinedButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth().height(48.dp)) { Text(s.close) }
            }
        }
    }
}
