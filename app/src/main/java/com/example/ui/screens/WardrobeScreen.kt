package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.Localization
import com.example.game.engine.PixelArtSprites.drawCharacter
import com.example.game.engine.PixelArtSprites.drawItemIcon
import com.example.game.model.AnimState
import com.example.game.model.CharacterLoadout
import com.example.game.model.Direction
import com.example.game.model.EquipmentSlot
import com.example.game.model.ItemCatalog
import com.example.game.model.ItemDefinition
import com.example.ui.theme.CrimsonBeacon
import com.example.ui.theme.LanternAmber
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ParchmentText
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SteelBorder
import com.example.ui.theme.SteelVariant
import com.example.viewmodel.SurvivalUiState

/**
 * Full 4-directional Wardrobe displaying FRONT, BACK, LEFT, and RIGHT views simultaneously,
 * bespoke pixel-art item catalog, full item preview panel, and EQUIP / UNEQUIP / PREVIEW actions.
 */
@Composable
fun WardrobeScreen(
    state: SurvivalUiState,
    onEquip: (EquipmentSlot, String?) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val s = Localization.strings(state.language)
    val wardrobeSlots = remember {
        EquipmentSlot.entries.filter { it != EquipmentSlot.WEAPON }
    }
    var selectedSlot by remember { mutableStateOf<EquipmentSlot?>(null) }
    var selectedItem by remember { mutableStateOf<ItemDefinition?>(ItemCatalog.wearableItems.firstOrNull()) }
    var previewLoadout by remember { mutableStateOf<CharacterLoadout?>(null) }

    val displayedLoadout = previewLoadout ?: state.loadout
    val items = remember(selectedSlot) {
        ItemCatalog.wearableItems.filter { selectedSlot == null || it.slot == selectedSlot }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "wardrobe_anim")
    val animTime by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 6.283f,
        animationSpec = infiniteRepeatable(tween(2200, easing = LinearEasing), RepeatMode.Restart),
        label = "wardrobe_time"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(12.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("wardrobe_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = s.back, tint = ParchmentText)
                }
                Text(s.wardrobe, style = MaterialTheme.typography.headlineMedium, color = ParchmentText)
            }
            Text(
                text = "${s.statsDefense}: +${displayedLoadout.allEquippedItemIds().sumOf { ItemCatalog.get(it)?.defenseBonus ?: 0 }}  •  ${s.statsSlots}: ${20 + (ItemCatalog.get(displayedLoadout.backpack)?.extraSlots ?: 0)}",
                style = MaterialTheme.typography.labelMedium,
                color = LanternAmber
            )
        }

        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // LEFT: 4-DIRECTION SIMULTANEOUS TURNTABLE + Selected Item Preview Card
            Column(
                modifier = Modifier
                    .weight(0.46f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = SlateSurface,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .border(1.dp, SteelBorder, RoundedCornerShape(12.dp))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(8.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val dirs = listOf(
                            Direction.FRONT to s.front,
                            Direction.BACK to s.backDir,
                            Direction.LEFT to s.left,
                            Direction.RIGHT to s.right
                        )
                        dirs.forEach { (dir, label) ->
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Canvas(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f)
                                ) {
                                    drawCharacter(
                                        loadout = displayedLoadout,
                                        direction = dir,
                                        animState = AnimState.IDLE,
                                        animTime = animTime
                                    )
                                }
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (previewLoadout != null) LanternAmber else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // Selected Item Detail + EQUIP / UNEQUIP / PREVIEW
                selectedItem?.let { item ->
                    val slot = item.slot ?: EquipmentSlot.SHIRT
                    val isEquipped = state.loadout.get(slot) == item.id
                    Surface(
                        color = SlateSurface,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.5.dp, item.rarity.color.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(SteelVariant)
                                    .border(1.dp, item.rarity.color, RoundedCornerShape(8.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Canvas(modifier = Modifier.size(48.dp)) {
                                    drawItemIcon(item.id)
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.name, style = MaterialTheme.typography.titleMedium, color = ParchmentText, maxLines = 1)
                                Text(
                                    text = "${item.rarity.label} • ${slot.label}" +
                                        (if (item.defenseBonus > 0) " • +${item.defenseBonus} DEF" else "") +
                                        (if (item.extraSlots > 0) " • +${item.extraSlots} SLOTS" else ""),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = item.rarity.color
                                )
                                Text(
                                    text = item.description,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                previewLoadout = null
                                onEquip(slot, item.id)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = CrimsonBeacon),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("wardrobe_equip_button")
                        ) {
                            Text(s.equip, style = MaterialTheme.typography.labelLarge)
                        }
                        OutlinedButton(
                            onClick = {
                                previewLoadout = null
                                onEquip(slot, null)
                            },
                            enabled = isEquipped,
                            modifier = Modifier.weight(1f).height(48.dp).testTag("wardrobe_unequip_button")
                        ) {
                            Text(s.unequip, style = MaterialTheme.typography.labelLarge)
                        }
                        OutlinedButton(
                            onClick = {
                                previewLoadout = if (previewLoadout?.get(slot) == item.id) null else state.loadout.set(slot, item.id)
                            },
                            modifier = Modifier.weight(1f).height(48.dp).testTag("wardrobe_preview_button")
                        ) {
                            Text(s.preview, style = MaterialTheme.typography.labelLarge, color = LanternAmber)
                        }
                    }
                }
            }

            // RIGHT: Slot Filter Chips + Pixel Art Item Catalog Grid
            Column(
                modifier = Modifier
                    .weight(0.54f)
                    .fillMaxHeight()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = selectedSlot == null,
                        onClick = { selectedSlot = null },
                        label = { Text("ALL", style = MaterialTheme.typography.labelSmall) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = CrimsonBeacon)
                    )
                    wardrobeSlots.forEach { slot ->
                        FilterChip(
                            selected = selectedSlot == slot,
                            onClick = { selectedSlot = slot },
                            label = { Text(slot.label, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = CrimsonBeacon)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 104.dp),
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(items, key = { it.id }) { item ->
                        val isSelected = selectedItem?.id == item.id
                        val isEquipped = item.slot != null && state.loadout.get(item.slot) == item.id
                        Column(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isSelected) SteelVariant else SlateSurface)
                                .border(
                                    width = if (isSelected || isEquipped) 2.dp else 1.dp,
                                    color = if (isEquipped) Color(0xFF4CA66E) else if (isSelected) CrimsonBeacon else item.rarity.color.copy(alpha = 0.45f),
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .clickable { selectedItem = item }
                                .padding(8.dp)
                                .testTag("wardrobe_item_${item.id}"),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                                Canvas(modifier = Modifier.size(44.dp)) {
                                    drawItemIcon(item.id)
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = item.name,
                                style = MaterialTheme.typography.labelSmall,
                                color = ParchmentText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (isEquipped) "EQUIPPED" else item.rarity.label,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (isEquipped) Color(0xFF4CA66E) else item.rarity.color,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}
