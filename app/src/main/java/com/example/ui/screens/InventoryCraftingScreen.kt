package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.Localization
import com.example.game.engine.PixelArtSprites.drawItemIcon
import com.example.game.model.CraftingCatalog
import com.example.game.model.CraftingRecipe
import com.example.game.model.ItemCatalog
import com.example.ui.theme.CrimsonBeacon
import com.example.ui.theme.LanternAmber
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ParchmentText
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SteelBorder
import com.example.ui.theme.SteelVariant
import com.example.ui.theme.SurvivorMoss
import com.example.viewmodel.SurvivalUiState

@Composable
fun InventoryCraftingScreen(
    state: SurvivalUiState,
    onUseItem: (String) -> Unit,
    onDropItem: (String, Int) -> Unit,
    onSort: () -> Unit,
    onSwapSlots: (Int, Int) -> Unit,
    onCraft: (CraftingRecipe) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val s = Localization.strings(state.language)
    var tab by remember { mutableIntStateOf(0) }
    var selectedSlotIdx by remember { mutableStateOf<Int?>(null) }
    var moveSourceIdx by remember { mutableStateOf<Int?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("inventory_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = s.back, tint = ParchmentText)
                }
                Text("${s.inventory} / ${s.crafting}", style = MaterialTheme.typography.headlineMedium, color = ParchmentText)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "${state.inventory.size}/${state.maxInventorySlots} ${s.statsSlots}",
                    style = MaterialTheme.typography.labelMedium,
                    color = LanternAmber
                )
                OutlinedButton(
                    onClick = onSort,
                    modifier = Modifier.height(48.dp).testTag("inventory_sort_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Sort, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text(" ${s.sort}", style = MaterialTheme.typography.labelSmall)
                }
            }
        }

        TabRow(
            selectedTabIndex = tab,
            containerColor = SlateSurface,
            indicator = { positions ->
                if (tab < positions.size) {
                    TabRowDefaults.SecondaryIndicator(
                        modifier = Modifier.tabIndicatorOffset(positions[tab]),
                        color = CrimsonBeacon
                    )
                }
            }
        ) {
            Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text(s.inventory) })
            Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text(s.crafting) })
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (tab == 0) {
            Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                // Slot grid
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 68.dp),
                    modifier = Modifier.weight(0.64f).fillMaxHeight(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(state.maxInventorySlots) { idx ->
                        val stack = state.inventory.getOrNull(idx)
                        val def = stack?.let { ItemCatalog.get(it.itemId) }
                        val isSelected = selectedSlotIdx == idx
                        val isMoveSrc = moveSourceIdx == idx
                        Box(
                            modifier = Modifier
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isSelected) SteelVariant else SlateSurface)
                                .border(
                                    width = if (isSelected || isMoveSrc) 2.dp else 1.dp,
                                    color = when {
                                        isMoveSrc -> LanternAmber
                                        isSelected -> CrimsonBeacon
                                        def != null -> def.rarity.color.copy(alpha = 0.55f)
                                        else -> SteelBorder
                                    },
                                    shape = RoundedCornerShape(8.dp)
                                )
                                .clickable {
                                    val src = moveSourceIdx
                                    if (src != null) {
                                        onSwapSlots(src, idx)
                                        moveSourceIdx = null
                                        selectedSlotIdx = idx
                                    } else {
                                        selectedSlotIdx = idx
                                    }
                                }
                                .padding(4.dp)
                                .testTag("inv_slot_$idx"),
                            contentAlignment = Alignment.Center
                        ) {
                            if (stack != null && def != null) {
                                Canvas(modifier = Modifier.fillMaxSize().padding(6.dp)) {
                                    drawItemIcon(stack.itemId)
                                }
                                if (stack.qty > 1) {
                                    Surface(
                                        color = ObsidianBg.copy(alpha = 0.85f),
                                        shape = RoundedCornerShape(4.dp),
                                        modifier = Modifier.align(Alignment.BottomEnd)
                                    ) {
                                        Text(
                                            text = "${stack.qty}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ParchmentText,
                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Detail & Actions Panel
                Surface(
                    color = SlateSurface,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(0.36f)
                        .fillMaxHeight()
                        .border(1.dp, SteelBorder, RoundedCornerShape(12.dp))
                ) {
                    val stack = selectedSlotIdx?.let { state.inventory.getOrNull(it) }
                    val def = stack?.let { ItemCatalog.get(it.itemId) }
                    if (stack == null || def == null) {
                        Box(modifier = Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
                            Text(
                                text = s.noItems.takeIf { state.inventory.isEmpty() } ?: "Select a slot to inspect, use, move, or drop.",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        Column(
                            modifier = Modifier.fillMaxSize().padding(14.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .size(56.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(SteelVariant)
                                            .border(1.dp, def.rarity.color, RoundedCornerShape(8.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Canvas(modifier = Modifier.size(44.dp)) { drawItemIcon(def.id) }
                                    }
                                    Column {
                                        Text(def.name, style = MaterialTheme.typography.titleMedium, color = ParchmentText)
                                        Text("${def.rarity.label} • x${stack.qty}", style = MaterialTheme.typography.labelSmall, color = def.rarity.color)
                                    }
                                }
                                Text(def.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                if (def.powerBonus > 0) Text("+${def.powerBonus} Power", style = MaterialTheme.typography.labelMedium, color = LanternAmber)
                                if (def.defenseBonus > 0) Text("+${def.defenseBonus} Defense", style = MaterialTheme.typography.labelMedium, color = SurvivorMoss)
                                if (def.healHp > 0) Text("+${def.healHp} HP", style = MaterialTheme.typography.labelMedium, color = SurvivorMoss)
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Button(
                                    onClick = { onUseItem(def.id) },
                                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonBeacon),
                                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("inv_use_button")
                                ) {
                                    Text(s.use, style = MaterialTheme.typography.labelLarge)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    OutlinedButton(
                                        onClick = { moveSourceIdx = selectedSlotIdx },
                                        modifier = Modifier.weight(1f).height(48.dp)
                                    ) {
                                        Text(if (moveSourceIdx != null) "PICK SLOT" else "MOVE", style = MaterialTheme.typography.labelSmall, color = LanternAmber)
                                    }
                                    OutlinedButton(
                                        onClick = { onDropItem(def.id, 1) },
                                        modifier = Modifier.weight(1f).height(48.dp).testTag("inv_drop_button")
                                    ) {
                                        Text(s.drop, style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // CRAFTING TAB
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(CraftingCatalog.recipes, key = { it.id }) { recipe ->
                    val outDef = ItemCatalog.get(recipe.outputItemId) ?: return@items
                    val canCraft = recipe.ingredients.all { req ->
                        state.inventory.filter { it.itemId == req.itemId }.sumOf { it.qty } >= req.qty
                    }
                    Surface(
                        color = SlateSurface,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, if (canCraft) SurvivorMoss.copy(alpha = 0.6f) else SteelBorder, RoundedCornerShape(10.dp))
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(50.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(SteelVariant)
                                    .border(1.dp, outDef.rarity.color, RoundedCornerShape(8.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Canvas(modifier = Modifier.size(38.dp)) { drawItemIcon(outDef.id) }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${outDef.name} x${recipe.outputQty}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = ParchmentText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = recipe.ingredients.joinToString(" • ") { req ->
                                        val have = state.inventory.filter { it.itemId == req.itemId }.sumOf { it.qty }
                                        "${ItemCatalog.get(req.itemId)?.name}: $have/${req.qty}"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (canCraft) SurvivorMoss else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Button(
                                onClick = { onCraft(recipe) },
                                enabled = canCraft,
                                colors = ButtonDefaults.buttonColors(containerColor = CrimsonBeacon),
                                modifier = Modifier.height(48.dp).testTag("craft_${recipe.id}")
                            ) {
                                Text(s.craft, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                            }
                        }
                    }
                }
            }
        }
    }
}
