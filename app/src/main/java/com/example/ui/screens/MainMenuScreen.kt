package com.example.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.MusicOff
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.Localization
import com.example.game.engine.PixelArtSprites.drawCharacter
import com.example.game.model.AnimState
import com.example.game.model.Direction
import com.example.ui.theme.CrimsonBeacon
import com.example.ui.theme.CrimsonDark
import com.example.ui.theme.LanternAmber
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ParchmentText
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SteelBorder
import com.example.ui.theme.SurvivorMoss
import com.example.viewmodel.AppScreen
import com.example.viewmodel.SurvivalUiState

@Composable
fun MainMenuScreen(
    state: SurvivalUiState,
    onNavigate: (AppScreen) -> Unit,
    onOpenFriendsLobby: () -> Unit,
    onOpenNotifications: () -> Unit,
    onToggleMusic: () -> Unit = {},
    onToggleSfx: () -> Unit = {}
) {
    val s = Localization.strings(state.language)
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_menu_backdrop_v2_1798707296935)
    } else null

    val infiniteTransition = rememberInfiniteTransition(label = "menu_idle")
    val animTime by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 6.283f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "menu_phase"
    )

    Box(modifier = Modifier.fillMaxSize().background(ObsidianBg)) {
        AsyncImage(
            model = R.drawable.img_menu_backdrop_v2_1798707296935,
            contentDescription = "Survival World twilight outpost backdrop",
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        // Moody vignette leaving the center camp & skyline luminous
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        listOf(Color(0xD90B0D12), Color(0x450B0D12), Color(0x880B0D12))
                    )
                )
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0x990B0D12), Color(0x180B0D12), Color(0xC80B0D12))
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            // Top bar: Minimal branding left + compact icon utility dock right
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .background(CrimsonBeacon)
                    )
                    Column {
                        Text(
                            text = s.title,
                            style = MaterialTheme.typography.displayMedium.copy(
                                color = ParchmentText,
                                letterSpacing = 3.sp,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Black
                            )
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .background(SurvivorMoss)
                            )
                            Text(
                                text = "${state.nickname} • ${state.playerCode} • ${String.format("%02d:%02d", state.clock.hour, state.clock.minute)} ${state.clock.phase.name}",
                                style = MaterialTheme.typography.labelSmall,
                                color = LanternAmber
                            )
                        }
                    }
                }

                // Compact icon buttons instead of a bloated second button column
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TopIconButton(
                        icon = if (state.musicEnabled) Icons.Rounded.MusicNote else Icons.Rounded.MusicOff,
                        contentDescription = "Music",
                        tint = if (state.musicEnabled) LanternAmber else Color.Gray,
                        onClick = onToggleMusic,
                        testTag = "menu_music_toggle"
                    )
                    TopIconButton(
                        icon = if (state.sfxEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                        contentDescription = "SFX",
                        tint = if (state.sfxEnabled) LanternAmber else Color.Gray,
                        onClick = onToggleSfx,
                        testTag = "menu_sfx_toggle"
                    )
                    TopIconButton(
                        icon = Icons.Rounded.Group,
                        contentDescription = s.friends,
                        badge = state.friends.count { it.status == "pending_in" },
                        onClick = { onNavigate(AppScreen.FRIENDS) },
                        testTag = "menu_friends_button"
                    )
                    TopIconButton(
                        icon = Icons.Rounded.Forum,
                        contentDescription = s.messages,
                        badge = state.unreadMessagesCount,
                        onClick = { onNavigate(AppScreen.MESSAGES) },
                        testTag = "menu_messages_button"
                    )
                    TopIconButton(
                        icon = Icons.Rounded.Notifications,
                        contentDescription = s.notifications,
                        badge = state.unreadNotificationsCount,
                        onClick = onOpenNotifications,
                        testTag = "notifications_button"
                    )
                    TopIconButton(
                        icon = Icons.Rounded.Person,
                        contentDescription = s.profile,
                        onClick = { onNavigate(AppScreen.PROFILE) },
                        testTag = "menu_profile_button"
                    )
                    TopIconButton(
                        icon = Icons.Rounded.Settings,
                        contentDescription = s.settings,
                        onClick = { onNavigate(AppScreen.SETTINGS) },
                        testTag = "menu_settings_button"
                    )
                }
            }

            // Streamlined center stage: Left 3 bold actions | Right-Center Upgraded Pixel Character Hero
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier.width(248.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MenuPrimaryButton(
                        label = s.play,
                        icon = Icons.Rounded.PlayArrow,
                        primary = true,
                        onClick = { onNavigate(AppScreen.GAME) },
                        testTag = "menu_play_button"
                    )
                    MenuPrimaryButton(
                        label = "PRIVATE LOBBY",
                        icon = Icons.Rounded.SportsEsports,
                        accentBorder = LanternAmber,
                        onClick = onOpenFriendsLobby,
                        testTag = "menu_friends_lobby_button"
                    )
                    MenuPrimaryButton(
                        label = s.wardrobe,
                        icon = Icons.Rounded.Checkroom,
                        onClick = { onNavigate(AppScreen.WARDROBE) },
                        testTag = "menu_wardrobe_button"
                    )
                }

                // Upgraded clickable pixel survivor showcase with crisp stepped pixel pedestal
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable { onNavigate(AppScreen.WARDROBE) }
                        .testTag("menu_character_model"),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(210.dp, 250.dp)) {
                        val pxW = size.width * 0.64f
                        val pxLeft = (size.width - pxW) * 0.5f
                        val pedY = size.height * 0.85f
                        // Stepped pixel-art stone pedestal (no smooth ovals!)
                        drawRect(Color(0x55000000), Offset(pxLeft - 10f, pedY + 12f), Size(pxW + 20f, 12f))
                        drawRect(Color(0xFF28303D), Offset(pxLeft - 6f, pedY + 4f), Size(pxW + 12f, 12f))
                        drawRect(Color(0xFF3E4859), Offset(pxLeft, pedY - 2f), Size(pxW, 10f))
                        drawRect(CrimsonBeacon.copy(alpha = 0.72f), Offset(pxLeft + 6f, pedY - 2f), Size(pxW - 12f, 3f))

                        drawCharacter(
                            loadout = state.loadout,
                            direction = Direction.FRONT,
                            animState = AnimState.IDLE,
                            animTime = animTime
                        )
                    }
                    Surface(
                        color = ObsidianBg.copy(alpha = 0.82f),
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 2.dp)
                            .border(1.dp, CrimsonBeacon.copy(alpha = 0.7f), RoundedCornerShape(4.dp))
                    ) {
                        Text(
                            text = s.tapCharacterHint,
                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
                            color = ParchmentText,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            // Minimal footer strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${s.statsHp} ${state.hp}/${state.maxHp}  •  ${s.statsDefense} ${state.totalDefense}  •  ${s.statsDamage} ${state.totalPower}  •  ${s.statsSlots} ${state.inventory.size}/${state.maxInventorySlots}",
                    style = MaterialTheme.typography.labelSmall,
                    color = ParchmentText.copy(alpha = 0.8f)
                )
                Text(
                    text = "DAY ${state.daysSurvived}  •  KO ${state.kills}  •  WORLD 480×480",
                    style = MaterialTheme.typography.labelSmall,
                    color = LanternAmber.copy(alpha = 0.88f)
                )
            }
        }
    }
}

@Composable
private fun TopIconButton(
    icon: ImageVector,
    contentDescription: String,
    badge: Int = 0,
    tint: Color = ParchmentText,
    onClick: () -> Unit,
    testTag: String
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .background(SlateSurface.copy(alpha = 0.86f), RoundedCornerShape(8.dp))
            .border(1.dp, SteelBorder, RoundedCornerShape(8.dp))
            .testTag(testTag)
    ) {
        BadgedBox(
            badge = {
                if (badge > 0) {
                    Badge(containerColor = CrimsonBeacon) {
                        Text("$badge", color = ParchmentText, fontSize = 10.sp)
                    }
                }
            }
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(21.dp)
            )
        }
    }
}

@Composable
private fun MenuPrimaryButton(
    label: String,
    icon: ImageVector,
    primary: Boolean = false,
    accentBorder: Color = SteelBorder,
    onClick: () -> Unit,
    testTag: String
) {
    val bgBrush = if (primary) {
        Brush.horizontalGradient(listOf(CrimsonBeacon, CrimsonDark))
    } else {
        Brush.horizontalGradient(listOf(SlateSurface.copy(alpha = 0.92f), Color(0xDD1A202B)))
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(if (primary) 58.dp else 50.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(bgBrush)
            .border(
                width = if (primary) 2.dp else 1.2.dp,
                color = if (primary) Color(0xFFFF7A7C) else accentBorder,
                shape = RoundedCornerShape(8.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp)
            .testTag(testTag),
        contentAlignment = Alignment.CenterStart
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (primary) ParchmentText else if (accentBorder != SteelBorder) accentBorder else CrimsonBeacon,
                modifier = Modifier.size(if (primary) 26.dp else 22.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.4.sp,
                    fontSize = if (primary) 16.sp else 13.sp
                ),
                color = ParchmentText,
                maxLines = 1
            )
        }
    }
}
