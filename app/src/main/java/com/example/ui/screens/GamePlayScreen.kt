package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Backpack
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.Handyman
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.MusicOff
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.Localization
import com.example.game.engine.BuildingPortal
import com.example.game.engine.InteriorFurniture
import com.example.game.engine.ParticleKind
import com.example.game.engine.PixelArtSprites.drawCharacter
import com.example.game.engine.PixelArtSprites.drawItemIcon
import com.example.game.engine.PixelArtSprites.drawZombie
import com.example.game.engine.WORLD_TILES
import com.example.game.engine.WorldObject
import com.example.game.model.BuildingPieceType
import com.example.game.model.Direction
import com.example.game.model.FurnitureType
import com.example.game.model.ItemCatalog
import com.example.game.model.ItemCategory
import com.example.game.model.TileType
import com.example.game.model.TimePhase
import com.example.game.model.WorldObjectType
import com.example.ui.theme.CrimsonBeacon
import com.example.ui.theme.FrostCyan
import com.example.ui.theme.LanternAmber
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ParchmentText
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SteelBorder
import com.example.ui.theme.SurvivorMoss
import com.example.viewmodel.AppScreen
import com.example.viewmodel.QualityMode
import com.example.viewmodel.SurvivalUiState
import com.example.viewmodel.SurvivalViewModel
import kotlin.math.hypot
import kotlin.math.sin

@Composable
fun GamePlayScreen(
    state: SurvivalUiState,
    viewModel: SurvivalViewModel,
    onNavigate: (AppScreen) -> Unit,
    onExitToMenu: () -> Unit
) {
    // Back / Escape toggles smart Pause instead of exiting directly
    BackHandler { viewModel.togglePause(!state.isPaused) }
    val s = Localization.strings(state.language)
    val focusRequester = remember { FocusRequester() }
    var animTime by remember { mutableFloatStateOf(0f) }
    var joyX by remember { mutableFloatStateOf(0f) }
    var joyY by remember { mutableFloatStateOf(0f) }
    var keyW by remember { mutableStateOf(false) }
    var keyA by remember { mutableStateOf(false) }
    var keyS by remember { mutableStateOf(false) }
    var keyD by remember { mutableStateOf(false) }
    var showBuildBar by remember { mutableStateOf(false) }
    var showQuickStrip by remember { mutableStateOf(false) }

    val soloFrozen = state.isPaused && state.remotePlayers.isEmpty()

    // Fixed-step frame loop (freezes visual animTime only when solo paused)
    LaunchedEffect(soloFrozen) {
        var lastNs = withFrameNanos { it }
        while (true) {
            val nowNs = withFrameNanos { it }
            val dt = ((nowNs - lastNs) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
            lastNs = nowNs
            if (!soloFrozen) animTime += dt
            val kx = (if (keyD) 1f else 0f) - (if (keyA) 1f else 0f)
            val ky = (if (keyS) 1f else 0f) - (if (keyW) 1f else 0f)
            viewModel.inputMoveX = if (kx != 0f) kx else joyX
            viewModel.inputMoveY = if (ky != 0f) ky else joyY
            viewModel.tick(dt)
        }
    }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    val weaponDef = ItemCatalog.get(state.loadout.weapon)
    val isUltra = state.qualityMode == QualityMode.ULTRA

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .focusRequester(focusRequester)
            .focusable()
            .onKeyEvent { ev ->
                val down = ev.type == KeyEventType.KeyDown
                when (ev.key) {
                    Key.W, Key.DirectionUp -> { keyW = down; true }
                    Key.S, Key.DirectionDown -> { keyS = down; true }
                    Key.A, Key.DirectionLeft -> { keyA = down; true }
                    Key.D, Key.DirectionRight -> { keyD = down; true }
                    Key.ShiftLeft, Key.ShiftRight -> { viewModel.inputSprint = down; true }
                    Key.E -> { if (down) viewModel.performInteract(); true }
                    Key.Spacebar -> { if (down) viewModel.performPrimaryAction(); true }
                    Key.R -> { if (down) viewModel.startReload(); true }
                    Key.I -> { if (down) onNavigate(AppScreen.INVENTORY); true }
                    Key.One -> { if (down) viewModel.selectHotbarSlot(0); true }
                    Key.Two -> { if (down) viewModel.selectHotbarSlot(1); true }
                    Key.Three -> { if (down) viewModel.selectHotbarSlot(2); true }
                    Key.Four -> { if (down) viewModel.selectHotbarSlot(3); true }
                    Key.Five -> { if (down) viewModel.selectHotbarSlot(4); true }
                    Key.Escape -> { if (down) viewModel.togglePause(!state.isPaused); true }
                    else -> false
                }
            }
    ) {
        // FULLSCREEN PURE PIXEL-ART WORLD CANVAS
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .testTag("game_world_canvas")
        ) {
            val tilePx = (minOf(size.width, size.height) / 10.5f).coerceIn(44f, 84f)
            val camX = state.posX * tilePx - size.width * 0.5f
            val camY = state.posY * tilePx - size.height * 0.5f
            val currentInt = state.activeInterior
            val intId = currentInt?.id ?: ""

            if (currentInt != null) {
                // --- BUILDING INTERIOR ---
                drawRect(Color(0xFF0C0D12))
                for (y in 0 until currentInt.height) {
                    for (x in 0 until currentInt.width) {
                        val sx = x * tilePx - camX
                        val sy = y * tilePx - camY
                        val isWall = x == 0 || y == 0 || x == currentInt.width - 1 || y == currentInt.height - 1
                        if (isWall) {
                            drawRect(Color(currentInt.wallColor), Offset(sx, sy), Size(tilePx + 1f, tilePx + 1f))
                            drawRect(Color(0xFF1F232B), Offset(sx, sy), Size(tilePx, tilePx * 0.25f))
                            if (y == 0 && (x == 3 || x == currentInt.width - 4)) {
                                drawRect(Color(0xFF4BA3C7), Offset(sx + tilePx * 0.15f, sy + tilePx * 0.28f), Size(tilePx * 0.7f, tilePx * 0.48f))
                                drawRect(Color(0xFF1B2028), Offset(sx + tilePx * 0.47f, sy + tilePx * 0.28f), Size(tilePx * 0.06f, tilePx * 0.48f))
                            }
                        } else {
                            drawTile(currentInt.floorType, x, y, sx, sy, tilePx, animTime, isUltra, state.posX, state.posY)
                        }
                    }
                }
                val ex = currentInt.exitX * tilePx - camX
                val ey = currentInt.exitY * tilePx - camY
                drawRect(CrimsonBeacon.copy(alpha = 0.78f), Offset(ex + 4f, ey + 4f), Size(tilePx - 8f, tilePx * 0.45f))

                for (f in currentInt.furniture) {
                    drawFurniture(f, f.x * tilePx - camX, f.y * tilePx - camY, tilePx, viewModel.worldEngine.isContainerLooted(f.id))
                }
            } else {
                // --- OUTDOOR 480x480 CHUNK-LOADED PURE PIXEL WORLD ---
                drawRect(Color(0xFF1A2229))
                val minTx = (camX / tilePx).toInt() - 1
                val maxTx = ((camX + size.width) / tilePx).toInt() + 1
                val minTy = (camY / tilePx).toInt() - 1
                val maxTy = ((camY + size.height) / tilePx).toInt() + 1

                for (ty in minTy..maxTy) {
                    for (tx in minTx..maxTx) {
                        val sx = tx * tilePx - camX
                        val sy = ty * tilePx - camY
                        val tile = viewModel.worldEngine.getTileAt(tx, ty)
                        drawTile(tile, tx, ty, sx, sy, tilePx, animTime, isUltra, state.posX, state.posY)
                    }
                }

                for (bp in state.basePieces) {
                    if (bp.toPieceType() == BuildingPieceType.WOOD_FLOOR) {
                        drawBasePiece(bp.tileX * tilePx - camX, bp.tileY * tilePx - camY, tilePx, bp.toPieceType(), bp.doorOpen, bp.ownerUid == state.userId)
                    }
                }

                for (chunk in viewModel.worldEngine.getLoadedChunks()) {
                    for (obj in chunk.objects) {
                        if (obj.depleted) continue
                        val sx = obj.tileX * tilePx - camX
                        val sy = obj.tileY * tilePx - camY
                        if (sx < -tilePx * 2 || sy < -tilePx * 2 || sx > size.width + tilePx || sy > size.height + tilePx) continue
                        drawWorldObject(obj, sx, sy, tilePx, animTime, isUltra, state.posX, state.posY)
                    }
                    for (b in chunk.buildings) {
                        drawBuilding(b, camX, camY, tilePx)
                    }
                }

                for (bp in state.basePieces) {
                    if (bp.toPieceType() != BuildingPieceType.WOOD_FLOOR) {
                        drawBasePiece(bp.tileX * tilePx - camX, bp.tileY * tilePx - camY, tilePx, bp.toPieceType(), bp.doorOpen, bp.ownerUid == state.userId)
                    }
                }
            }

            // --- GROUNDED BLOOD DROPS & LIMB FRAGMENTS (under characters!) ---
            for (p in viewModel.particles) {
                if (!p.grounded || p.interiorId != intId) continue
                val fade = (p.life / 0.5f).coerceIn(0f, 1f)
                val px = p.x * tilePx - camX
                val py = p.y * tilePx - camY
                val sz = (p.sizePx * tilePx).coerceAtLeast(4f)
                when (p.kind) {
                    ParticleKind.LIMB_FRAG -> {
                        withTransform({ rotate(p.rot, Offset(px, py)) }) {
                            drawRect(Color(0x55000000), Offset(px - sz * 0.9f, py - sz * 0.25f + 2f), Size(sz * 1.8f, sz * 0.7f))
                            drawRect(Color(p.color).copy(alpha = fade), Offset(px - sz * 0.9f, py - sz * 0.35f), Size(sz * 1.5f, sz * 0.7f))
                            drawRect(Color(p.accentColor).copy(alpha = fade), Offset(px + sz * 0.4f, py - sz * 0.35f), Size(sz * 0.5f, sz * 0.7f))
                        }
                    }
                    ParticleKind.BLOOD_DROP -> {
                        drawRect(Color(p.color).copy(alpha = fade * 0.9f), Offset(px - sz * 0.6f, py - sz * 0.35f), Size(sz * 1.2f, sz * 0.7f))
                        drawRect(Color(0xFF5C0E11).copy(alpha = fade * 0.85f), Offset(px - sz * 0.3f, py - sz * 0.1f), Size(sz * 0.7f, sz * 0.45f))
                    }
                    else -> {
                        drawRect(Color(p.color).copy(alpha = fade), Offset(px - sz * 0.5f, py - sz * 0.3f), Size(sz, sz * 0.6f))
                    }
                }
            }

            // --- PIXEL DEATH LOOT BAGS ---
            for (bag in state.deathBags) {
                if (bag.claimed || bag.interiorId != intId) continue
                val bx = bag.posX.toFloat() * tilePx - camX
                val by = bag.posY.toFloat() * tilePx - camY
                val pulse = if (sin(animTime * 6f) > 0f) 0.42f else 0.18f
                drawRect(CrimsonBeacon.copy(alpha = pulse), Offset(bx - tilePx * 0.42f, by - tilePx * 0.34f), Size(tilePx * 0.84f, tilePx * 0.68f))
                drawRect(Color(0xFF0A0C10), Offset(bx - tilePx * 0.28f, by - tilePx * 0.22f), Size(tilePx * 0.56f, tilePx * 0.44f))
                drawRect(Color(0xFF7D522D), Offset(bx - tilePx * 0.24f, by - tilePx * 0.18f), Size(tilePx * 0.48f, tilePx * 0.36f))
                drawRect(LanternAmber, Offset(bx - tilePx * 0.24f, by - tilePx * 0.04f), Size(tilePx * 0.48f, tilePx * 0.09f))
            }

            // --- ZOMBIES ---
            for (z in viewModel.zombies) {
                if (z.interiorId != intId) continue
                val zx = z.x * tilePx - camX
                val zy = z.y * tilePx - camY
                if (zx < -tilePx || zy < -tilePx || zx > size.width + tilePx || zy > size.height + tilePx) continue
                drawZombie(
                    type = z.type,
                    direction = z.dir,
                    animTime = animTime,
                    topLeft = Offset(zx - tilePx * 0.48f, zy - tilePx * 0.85f),
                    boxSize = Size(tilePx * 0.96f, tilePx * 1.15f),
                    hurtFlash = z.hurtTimer > 0f
                )
                if (z.hp < z.type.maxHp) {
                    val bw = tilePx * 0.7f
                    val frac = (z.hp.toFloat() / z.type.maxHp.toFloat()).coerceIn(0f, 1f)
                    drawRect(Color(0xCC000000), Offset(zx - bw * 0.5f, zy - tilePx * 0.95f), Size(bw, 5f))
                    drawRect(CrimsonBeacon, Offset(zx - bw * 0.5f, zy - tilePx * 0.95f), Size(bw * frac, 5f))
                }
            }

            // --- REMOTE MULTIPLAYER PLAYERS ---
            for (rp in state.remotePlayers) {
                if (rp.interiorId != intId) continue
                val rx = rp.posX.toFloat() * tilePx - camX
                val ry = rp.posY.toFloat() * tilePx - camY
                if (rx < -tilePx || ry < -tilePx || rx > size.width + tilePx || ry > size.height + tilePx) continue
                drawCharacter(
                    loadout = rp.toLoadout(),
                    direction = rp.toDirection(),
                    animState = rp.toAnimState(),
                    animTime = animTime,
                    topLeft = Offset(rx - tilePx * 0.48f, ry - tilePx * 0.88f),
                    boxSize = Size(tilePx * 0.96f, tilePx * 1.18f)
                )
                drawContext.canvas.nativeCanvas.drawText(
                    rp.nickname,
                    rx,
                    ry - tilePx * 0.96f,
                    android.graphics.Paint().apply {
                        color = android.graphics.Color.WHITE
                        textSize = 22f
                        textAlign = android.graphics.Paint.Align.CENTER
                        setShadowLayer(4f, 0f, 0f, android.graphics.Color.BLACK)
                    }
                )
            }

            // --- LOCAL PLAYER ---
            val px = state.posX * tilePx - camX
            val py = state.posY * tilePx - camY
            drawCharacter(
                loadout = state.loadout,
                direction = state.direction,
                animState = state.animState,
                animTime = animTime,
                topLeft = Offset(px - tilePx * 0.5f, py - tilePx * 0.9f),
                boxSize = Size(tilePx, tilePx * 1.24f),
                hurtFlash = state.hurtFlash
            )

            // --- AIRBORNE PIXEL PARTICLES (blood spray, flying limbs, shells, embers, dust, wood chips) ---
            for (p in viewModel.particles) {
                if (p.grounded || p.interiorId != intId) continue
                val sx = p.x * tilePx - camX
                val sy = p.y * tilePx - camY
                val elev = p.z * tilePx * 0.65f
                val sz = (p.sizePx * tilePx).coerceAtLeast(4f)
                val alpha = if (p.kind == ParticleKind.EMBER || p.kind == ParticleKind.DUST) {
                    (p.life / p.maxLife).coerceIn(0f, 1f)
                } else 1f
                if (p.z > 0.05f && p.kind != ParticleKind.EMBER && p.kind != ParticleKind.DUST) {
                    drawRect(Color(0x44000000), Offset(sx - sz * 0.45f, sy - sz * 0.15f), Size(sz * 0.9f, sz * 0.3f))
                }
                when (p.kind) {
                    ParticleKind.LIMB_FRAG -> {
                        withTransform({ rotate(p.rot, Offset(sx, sy - elev)) }) {
                            drawRect(Color(p.color), Offset(sx - sz * 0.9f, sy - elev - sz * 0.35f), Size(sz * 1.5f, sz * 0.7f))
                            drawRect(Color(p.accentColor), Offset(sx + sz * 0.4f, sy - elev - sz * 0.35f), Size(sz * 0.5f, sz * 0.7f))
                            drawRect(Color(0xFFE6EDF5), Offset(sx + sz * 0.8f, sy - elev - sz * 0.15f), Size(sz * 0.25f, sz * 0.3f))
                        }
                    }
                    ParticleKind.EMBER -> {
                        drawRect(Color(p.color).copy(alpha = alpha), Offset(sx - sz * 0.5f, sy - elev - sz * 0.5f), Size(sz, sz))
                        drawRect(Color(p.accentColor).copy(alpha = alpha), Offset(sx - sz * 0.25f, sy - elev - sz * 0.25f), Size(sz * 0.5f, sz * 0.5f))
                    }
                    else -> {
                        drawRect(Color(p.color).copy(alpha = alpha), Offset(sx - sz * 0.5f, sy - elev - sz * 0.5f), Size(sz, sz))
                    }
                }
            }

            // --- PIXEL COMBAT SPARKS & FLOATING NUMBERS ---
            for (fx in viewModel.effects) {
                val fxX = fx.x * tilePx - camX
                val fxY = fx.y * tilePx - camY
                val a = (fx.life / fx.maxLife).coerceIn(0f, 1f)
                if (fx.label != null) {
                    drawContext.canvas.nativeCanvas.drawText(
                        fx.label,
                        fxX,
                        fxY - (1f - a) * 28f,
                        android.graphics.Paint().apply {
                            color = fx.color
                            alpha = (a * 255).toInt()
                            textSize = 24f
                            isFakeBoldText = true
                            textAlign = android.graphics.Paint.Align.CENTER
                            setShadowLayer(3f, 0f, 0f, android.graphics.Color.BLACK)
                        }
                    )
                } else {
                    val s2 = tilePx * (0.18f + (1f - a) * 0.22f)
                    drawRect(
                        color = Color(fx.color).copy(alpha = a * 0.85f),
                        topLeft = Offset(fxX - s2 * 0.5f, fxY - s2 * 0.5f),
                        size = Size(s2, s2)
                    )
                    drawRect(
                        color = Color(0xFFFFFFFF).copy(alpha = a * 0.9f),
                        topLeft = Offset(fxX - s2 * 0.22f, fxY - s2 * 0.22f),
                        size = Size(s2 * 0.44f, s2 * 0.44f)
                    )
                }
            }

            // --- ULTRA ATMOSPHERIC PIXEL ASH/SPORES ---
            if (isUltra && currentInt == null) {
                for (i in 0 until 22) {
                    val seed = i * 97.3f
                    val dx = ((seed * 13.7f + animTime * 22f) % size.width)
                    val dy = ((seed * 7.1f + animTime * (14f + (i % 4) * 5f)) % size.height)
                    val alpha = if (state.clock.phase == TimePhase.NIGHT) 0.42f else 0.22f
                    val col = if (state.clock.phase == TimePhase.NIGHT) Color(0xFFB8D4FF) else Color(0xFFFFD88A)
                    drawRect(col.copy(alpha = alpha), Offset(dx, dy), Size(4f, 4f))
                }
            }

            // --- DAY/NIGHT LIGHTING & FLASHLIGHT ---
            val darkness = if (currentInt != null) maxOf(0.25f, state.clock.darknessAlpha * 0.6f) else state.clock.darknessAlpha
            if (darkness > 0.02f) {
                val tint = when (state.clock.phase) {
                    TimePhase.MORNING -> Color(0xFFFFB273).copy(alpha = darkness * 0.35f)
                    TimePhase.EVENING -> Color(0xFF421C2C).copy(alpha = darkness)
                    TimePhase.NIGHT -> Color(0xFF0A1024).copy(alpha = darkness)
                    TimePhase.DAY -> Color.Transparent
                }
                drawRect(tint)

                if (state.clock.phase == TimePhase.EVENING || state.clock.phase == TimePhase.NIGHT || currentInt != null) {
                    drawRect(
                        color = Color(0x28FFD882),
                        topLeft = Offset(px - tilePx * 1.6f, py - tilePx * 1.6f),
                        size = Size(tilePx * 3.2f, tilePx * 3.2f)
                    )
                    val beamPath = Path().apply {
                        val origin = Offset(px, py - tilePx * 0.25f)
                        moveTo(origin.x, origin.y)
                        val r = tilePx * 4.4f
                        when (state.direction) {
                            Direction.RIGHT -> { lineTo(origin.x + r, origin.y - r * 0.42f); lineTo(origin.x + r, origin.y + r * 0.42f) }
                            Direction.LEFT -> { lineTo(origin.x - r, origin.y - r * 0.42f); lineTo(origin.x - r, origin.y + r * 0.42f) }
                            Direction.BACK -> { lineTo(origin.x - r * 0.42f, origin.y - r); lineTo(origin.x + r * 0.42f, origin.y - r) }
                            Direction.FRONT -> { lineTo(origin.x - r * 0.42f, origin.y + r); lineTo(origin.x + r * 0.42f, origin.y + r) }
                        }
                        close()
                    }
                    drawPath(beamPath, Color(0x28FFF2B2))
                }
            }
        }

        // --- TOP HUD OVERLAY ---
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            // Left: Collapsible Vitals & Weapon Panel (collapses to compact HP bar only!)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Surface(
                    color = ObsidianBg.copy(alpha = 0.84f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .border(1.dp, SteelBorder, RoundedCornerShape(8.dp))
                        .clickable { viewModel.toggleVitalsExpanded() }
                        .testTag("vitals_panel_toggle")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            VitalBar("HP", state.hp, state.maxHp, CrimsonBeacon)
                            AnimatedVisibility(
                                visible = state.vitalsExpanded,
                                enter = expandVertically() + fadeIn(),
                                exit = shrinkVertically() + fadeOut()
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    VitalBar("FD", state.hunger, 100, LanternAmber)
                                    VitalBar("H2O", state.thirst, 100, FrostCyan)
                                    VitalBar("ST", state.stamina, 100, SurvivorMoss)
                                }
                            }
                        }
                        Icon(
                            imageVector = if (state.vitalsExpanded) Icons.Rounded.ChevronLeft else Icons.Rounded.ChevronRight,
                            contentDescription = "Toggle vitals",
                            tint = ParchmentText.copy(alpha = 0.78f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                AnimatedVisibility(
                    visible = state.vitalsExpanded && weaponDef != null,
                    enter = expandHorizontally() + fadeIn(),
                    exit = shrinkHorizontally() + fadeOut()
                ) {
                    weaponDef?.let { w ->
                        Surface(
                            color = ObsidianBg.copy(alpha = 0.8f),
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier.border(1.dp, w.rarity.color.copy(alpha = 0.65f), RoundedCornerShape(6.dp))
                        ) {
                            Text(
                                text = "${w.name}" + if (w.magSize > 0) " • ${state.ammoInMag}/${w.magSize}" else "",
                                style = MaterialTheme.typography.labelSmall,
                                color = ParchmentText,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }

            // Center: Synchronized Clock, Zone & Private Run indicator
            Surface(
                color = ObsidianBg.copy(alpha = 0.82f),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.border(
                    1.dp,
                    if (state.isPrivateLobby) LanternAmber else SteelBorder,
                    RoundedCornerShape(8.dp)
                )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (state.isPrivateLobby) {
                        Text(
                            text = "PRIVATE • NO SAVE",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = LanternAmber
                        )
                    }
                    Text(
                        text = "${String.format("%02d:%02d", state.clock.hour, state.clock.minute)} ${state.clock.phase.name}",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (state.clock.phase == TimePhase.NIGHT) CrimsonBeacon else LanternAmber
                    )
                    Text(
                        text = "• ${state.zoneName} • ${s.playersOnline}: ${state.remotePlayers.size + 1}",
                        style = MaterialTheme.typography.labelSmall,
                        color = ParchmentText
                    )
                }
            }

            // Right: 480x480 Minimap + SMART PAUSE BUTTON (old Home exit button REMOVED!)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
                MinimapCanvas(state = state)
                IconButton(
                    onClick = { viewModel.togglePause(!state.isPaused) },
                    modifier = Modifier
                        .background(
                            if (state.isPaused) CrimsonBeacon else ObsidianBg.copy(alpha = 0.88f),
                            RoundedCornerShape(8.dp)
                        )
                        .border(1.5.dp, if (state.isPaused) ParchmentText else SteelBorder, RoundedCornerShape(8.dp))
                        .testTag("game_pause_button")
                ) {
                    Icon(
                        imageVector = if (state.isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                        contentDescription = "Pause",
                        tint = ParchmentText,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }

        // --- BASE BUILDING BAR ---
        if (showBuildBar) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(bottom = 126.dp)
                    .background(ObsidianBg.copy(alpha = 0.9f), RoundedCornerShape(8.dp))
                    .border(1.dp, LanternAmber, RoundedCornerShape(8.dp))
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                BuildingPieceType.entries.forEach { piece ->
                    val count = state.inventory.filter { it.itemId == piece.itemId }.sumOf { it.qty }
                    val selected = state.selectedBuildPiece == piece
                    Surface(
                        color = if (selected) CrimsonBeacon else SlateSurface,
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier
                            .clickable { viewModel.selectBuildPiece(if (selected) null else piece) }
                            .padding(horizontal = 2.dp)
                    ) {
                        Text(
                            text = "${piece.name.removePrefix("WOOD_").removePrefix("BASE_")} ($count)",
                            style = MaterialTheme.typography.labelSmall,
                            color = ParchmentText,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                        )
                    }
                }
                IconButton(onClick = { showBuildBar = false; viewModel.selectBuildPiece(null) }) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close build bar", tint = ParchmentText, modifier = Modifier.size(18.dp))
                }
            }
        }

        // --- QUICK CLASSIC ITEMS DRAWER (opened by the Arrow beside the 5-slot Hotbar) ---
        AnimatedVisibility(
            visible = showQuickStrip,
            enter = expandVertically(expandFrom = Alignment.Bottom) + fadeIn(),
            exit = shrinkVertically(shrinkTowards = Alignment.Bottom) + fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(bottom = 78.dp)
        ) {
            Surface(
                color = ObsidianBg.copy(alpha = 0.93f),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .border(1.5.dp, LanternAmber.copy(alpha = 0.85f), RoundedCornerShape(8.dp))
                    .testTag("quick_classic_items_drawer")
            ) {
                Row(
                    modifier = Modifier
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val quickItems = state.inventory.take(10)
                    if (quickItems.isEmpty()) {
                        Text(
                            text = s.noItems,
                            style = MaterialTheme.typography.labelSmall,
                            color = ParchmentText.copy(alpha = 0.7f),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)
                        )
                    } else {
                        quickItems.forEachIndexed { idx, stack ->
                            val def = ItemCatalog.get(stack.itemId)
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(SlateSurface)
                                    .border(1.dp, def?.rarity?.color ?: SteelBorder, RoundedCornerShape(6.dp))
                                    .clickable {
                                        viewModel.useInventoryItem(stack.itemId)
                                    }
                                    .testTag("quick_item_$idx"),
                                contentAlignment = Alignment.Center
                            ) {
                                Canvas(modifier = Modifier.size(32.dp)) {
                                    drawItemIcon(stack.itemId)
                                }
                                if (stack.qty > 1) {
                                    Text(
                                        text = "${stack.qty}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                        color = ParchmentText,
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .padding(end = 3.dp, bottom = 1.dp)
                                    )
                                }
                            }
                        }
                    }
                    Surface(
                        color = CrimsonBeacon,
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .clickable {
                                showQuickStrip = false
                                onNavigate(AppScreen.INVENTORY)
                            }
                    ) {
                        Box(modifier = Modifier.padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
                            Text(
                                text = s.crafting,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = ParchmentText
                            )
                        }
                    }
                }
            }
        }

        // --- BOTTOM TOUCH CONTROLS: Left Joystick | Center Arrow + 5-Slot Minecraft Hotbar + Backpack | Right Actions ---
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            // Left: Virtual Joystick
            VirtualJoystick(
                onMove = { x, y ->
                    joyX = x
                    joyY = y
                }
            )

            // Center: Context prompt stacked cleanly above Arrow + 5-Slot Hotbar + Backpack
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                state.nearbyPrompt?.let { prompt ->
                    Surface(
                        color = LanternAmber,
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier
                            .clickable { viewModel.performInteract() }
                            .testTag("game_context_prompt")
                    ) {
                        Text(
                            text = "[E] $prompt",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = ObsidianBg,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }

                // Minecraft-style 5-slot hotbar with Arrow toggle & Backpack button
                Surface(
                    color = ObsidianBg.copy(alpha = 0.86f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.border(1.5.dp, SteelBorder, RoundedCornerShape(8.dp))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        // Arrow button opening classic quick items strip
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (showQuickStrip) LanternAmber else SlateSurface)
                                .border(1.dp, if (showQuickStrip) ParchmentText else SteelBorder, RoundedCornerShape(6.dp))
                                .clickable { showQuickStrip = !showQuickStrip }
                                .testTag("hotbar_arrow_toggle"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (showQuickStrip) Icons.Rounded.KeyboardArrowDown else Icons.Rounded.KeyboardArrowUp,
                                contentDescription = "Toggle items",
                                tint = if (showQuickStrip) ObsidianBg else ParchmentText,
                                modifier = Modifier.size(24.dp)
                            )
                        }

                        // 5 Hotbar slots
                        for (slotIdx in 0 until 5) {
                            val stack = state.inventory.getOrNull(slotIdx)
                            val isSelected = state.selectedHotbarSlot == slotIdx
                            val def = stack?.let { ItemCatalog.get(it.itemId) }
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (isSelected) Color(0xFF2D2528) else Color(0xFF141821))
                                    .border(
                                        width = if (isSelected) 2.dp else 1.dp,
                                        color = if (isSelected) LanternAmber else (def?.rarity?.color?.copy(alpha = 0.6f) ?: SteelBorder),
                                        shape = RoundedCornerShape(6.dp)
                                    )
                                    .clickable { viewModel.selectHotbarSlot(slotIdx) }
                                    .testTag("hotbar_slot_$slotIdx"),
                                contentAlignment = Alignment.Center
                            ) {
                                if (stack != null) {
                                    Canvas(modifier = Modifier.size(30.dp)) {
                                        drawItemIcon(stack.itemId)
                                    }
                                    if (stack.qty > 1) {
                                        Text(
                                            text = "${stack.qty}",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Black
                                            ),
                                            color = ParchmentText,
                                            modifier = Modifier
                                                .align(Alignment.BottomEnd)
                                                .padding(end = 3.dp, bottom = 1.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "${slotIdx + 1}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                                    color = ParchmentText.copy(alpha = 0.45f),
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(start = 3.dp, top = 1.dp)
                                )
                            }
                        }

                        // Backpack button directly beside the hotbar
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(SlateSurface)
                                .border(1.dp, CrimsonBeacon.copy(alpha = 0.8f), RoundedCornerShape(6.dp))
                                .clickable { onNavigate(AppScreen.INVENTORY) }
                                .testTag("game_inv_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Backpack,
                                contentDescription = s.inventory,
                                tint = LanternAmber,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }

            // Right: Action Cluster (build, reload, sprint + interact & attack)
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SmallActionSquare(Icons.Rounded.Build, s.build, { showBuildBar = !showBuildBar }, "game_build_button", active = showBuildBar)
                    SmallActionSquare(Icons.Rounded.Refresh, s.reload, { viewModel.startReload() }, "game_reload_button")
                    SmallActionSquare(
                        Icons.Rounded.DirectionsRun,
                        s.sprint,
                        { viewModel.inputSprint = !viewModel.inputSprint },
                        "game_sprint_button",
                        active = viewModel.inputSprint
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        color = SlateSurface.copy(alpha = 0.9f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .size(54.dp)
                            .border(1.5.dp, LanternAmber, RoundedCornerShape(10.dp))
                            .clickable { viewModel.performInteract() }
                            .testTag("game_interact_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Handyman, contentDescription = s.interact, tint = LanternAmber, modifier = Modifier.size(24.dp))
                        }
                    }
                    Surface(
                        color = CrimsonBeacon,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .size(64.dp)
                            .border(2.dp, Color(0xFFFF8A8C), RoundedCornerShape(12.dp))
                            .clickable { viewModel.performPrimaryAction() }
                            .testTag("game_attack_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.FlashOn, contentDescription = s.attack, tint = ParchmentText, modifier = Modifier.size(30.dp))
                        }
                    }
                }
            }
        }

        // --- SMART PAUSE OVERLAY ---
        if (state.isPaused && !state.isDead) {
            val isLiveMp = state.remotePlayers.isNotEmpty()
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xB8090B10))
                    .testTag("pause_overlay"),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    color = SlateSurface,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .width(340.dp)
                        .border(2.dp, if (isLiveMp) LanternAmber else CrimsonBeacon, RoundedCornerShape(12.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "PAUSED",
                            style = MaterialTheme.typography.displayMedium.copy(
                                fontSize = 26.sp,
                                letterSpacing = 3.sp,
                                fontWeight = FontWeight.Black
                            ),
                            color = ParchmentText
                        )
                        Surface(
                            color = if (isLiveMp) Color(0x33F0A53B) else Color(0x33D9383A),
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier.border(
                                1.dp,
                                if (isLiveMp) LanternAmber else CrimsonBeacon,
                                RoundedCornerShape(6.dp)
                            )
                        ) {
                            Text(
                                text = if (isLiveMp) "MULTIPLAYER — WORLD LIVE" else "SOLO — WORLD FROZEN",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (isLiveMp) LanternAmber else Color(0xFFFF8F90),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }

                        Button(
                            onClick = { viewModel.togglePause(false) },
                            colors = ButtonDefaults.buttonColors(containerColor = CrimsonBeacon),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("pause_resume_button")
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("RESUME", fontWeight = FontWeight.Bold)
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { viewModel.togglePause(false); onNavigate(AppScreen.WARDROBE) },
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Icon(Icons.Rounded.Checkroom, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(s.wardrobe, fontSize = 11.sp)
                            }
                            OutlinedButton(
                                onClick = { viewModel.togglePause(false); onNavigate(AppScreen.INVENTORY) },
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Icon(Icons.Rounded.Backpack, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(s.inventory, fontSize = 11.sp)
                            }
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { viewModel.toggleMusic() },
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Icon(
                                    if (state.musicEnabled) Icons.Rounded.MusicNote else Icons.Rounded.MusicOff,
                                    contentDescription = null,
                                    tint = if (state.musicEnabled) LanternAmber else Color.Gray,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (state.musicEnabled) "MUSIC ON" else "MUSIC OFF", fontSize = 10.sp)
                            }
                            OutlinedButton(
                                onClick = { viewModel.toggleSfx() },
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Icon(
                                    if (state.sfxEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                                    contentDescription = null,
                                    tint = if (state.sfxEnabled) LanternAmber else Color.Gray,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (state.sfxEnabled) "SFX ON" else "SFX OFF", fontSize = 10.sp)
                            }
                        }

                        OutlinedButton(
                            onClick = { viewModel.togglePause(false); onNavigate(AppScreen.SETTINGS) },
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(s.settings, fontSize = 12.sp)
                        }

                        OutlinedButton(
                            onClick = {
                                viewModel.togglePause(false)
                                onExitToMenu()
                            },
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("pause_leave_server_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ExitToApp, contentDescription = null, tint = CrimsonBeacon, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (state.isPrivateLobby) "EXIT PRIVATE LOBBY" else "LEAVE SERVER",
                                color = CrimsonBeacon,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        }

        // --- DEATH OVERLAY ---
        if (state.isDead) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xCC0D0F14)),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    color = SlateSurface,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .border(2.dp, CrimsonBeacon, RoundedCornerShape(14.dp))
                        .padding(24.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Text(s.diedTitle, style = MaterialTheme.typography.displayMedium, color = CrimsonBeacon)
                        Text(s.diedSubtitle, style = MaterialTheme.typography.bodyLarge, color = ParchmentText)
                        Text(s.lootDropped, style = MaterialTheme.typography.bodyMedium, color = SurvivorMoss)
                        Spacer(modifier = Modifier.height(6.dp))
                        Button(
                            onClick = { viewModel.respawnPlayer() },
                            colors = ButtonDefaults.buttonColors(containerColor = CrimsonBeacon),
                            modifier = Modifier.height(48.dp).testTag("respawn_button")
                        ) {
                            Text(s.respawn, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VitalBar(label: String, value: Int, max: Int, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
            color = ParchmentText,
            modifier = Modifier.width(24.dp)
        )
        Box(
            modifier = Modifier
                .width(92.dp)
                .height(7.dp)
                .background(Color(0xFF282E3A))
                .border(1.dp, Color(0xFF0A0C10))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth((value.toFloat() / max.toFloat()).coerceIn(0f, 1f))
                    .height(7.dp)
                    .background(color)
            )
        }
    }
}

@Composable
private fun SmallActionSquare(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    testTag: String,
    active: Boolean = false
) {
    Surface(
        color = if (active) LanternAmber else SlateSurface.copy(alpha = 0.88f),
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier
            .size(48.dp)
            .border(1.dp, if (active) ParchmentText else SteelBorder, RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = label, tint = if (active) ObsidianBg else ParchmentText, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun VirtualJoystick(onMove: (Float, Float) -> Unit) {
    var knobX by remember { mutableFloatStateOf(0f) }
    var knobY by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = Modifier
            .size(108.dp)
            .clip(CircleShape)
            .background(ObsidianBg.copy(alpha = 0.56f))
            .border(2.dp, SteelBorder.copy(alpha = 0.9f), CircleShape)
            .pointerInput(Unit) {
                val maxR = size.width * 0.36f
                detectDragGestures(
                    onDragEnd = { knobX = 0f; knobY = 0f; onMove(0f, 0f) },
                    onDragCancel = { knobX = 0f; knobY = 0f; onMove(0f, 0f) },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        var nx = knobX + dragAmount.x
                        var ny = knobY + dragAmount.y
                        val dist = hypot(nx, ny)
                        if (dist > maxR) {
                            nx = nx / dist * maxR
                            ny = ny / dist * maxR
                        }
                        knobX = nx
                        knobY = ny
                        onMove((nx / maxR).coerceIn(-1f, 1f), (ny / maxR).coerceIn(-1f, 1f))
                    }
                )
            }
            .testTag("virtual_joystick"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(size.width * 0.5f + knobX, size.height * 0.5f + knobY)
            drawCircle(CrimsonBeacon.copy(alpha = 0.78f), radius = size.width * 0.22f, center = c)
            drawCircle(ParchmentText.copy(alpha = 0.45f), radius = size.width * 0.22f, center = c, style = Stroke(2.5f))
        }
    }
}

@Composable
private fun MinimapCanvas(state: SurvivalUiState) {
    Canvas(
        modifier = Modifier
            .size(72.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(Color(0xD90D0F14))
            .border(1.dp, SteelBorder, RoundedCornerShape(6.dp))
    ) {
        val sx = size.width / WORLD_TILES
        val sy = size.height / WORLD_TILES
        // Scaled 480x480 roads
        drawRect(Color(0xFF4F5560), Offset(240f * sx, 0f), Size(maxOf(2f, 5f * sx), size.height))
        drawRect(Color(0xFF4F5560), Offset(0f, 240f * sy), Size(size.width, maxOf(2f, 5f * sy)))
        drawRect(Color(0xFF3E444F), Offset(119f * sx, 0f), Size(maxOf(1.5f, 3f * sx), size.height))
        drawRect(Color(0xFF3E444F), Offset(386f * sx, 0f), Size(maxOf(1.5f, 3f * sx), size.height))
        drawRect(Color(0xFF3E444F), Offset(0f, 313f * sy), Size(size.width, maxOf(1.5f, 3f * sy)))
        // Two rivers
        drawRect(Color(0xFF2B6B8A), Offset(144f * sx, 0f), Size(maxOf(2f, 5f * sx), size.height))
        drawRect(Color(0xFF255B75), Offset(345f * sx, 0f), Size(maxOf(1.5f, 4f * sx), size.height))
        // Pixel POI squares (City, Village, Industrial, Military)
        drawRect(LanternAmber.copy(alpha = 0.78f), Offset(355f * sx - 3f, 125f * sy - 3f), Size(6f, 6f))
        drawRect(SurvivorMoss.copy(alpha = 0.78f), Offset(90f * sx - 3f, 225f * sy - 3f), Size(6f, 6f))
        drawRect(Color(0xFF8C9EB0), Offset(360f * sx - 3f, 355f * sy - 3f), Size(6f, 6f))
        drawRect(CrimsonBeacon.copy(alpha = 0.78f), Offset(92f * sx - 3f, 360f * sy - 3f), Size(6f, 6f))
        // Death bags
        state.deathBags.filter { !it.claimed }.forEach { bag ->
            drawRect(CrimsonBeacon, Offset(bag.posX.toFloat() * sx - 2f, bag.posY.toFloat() * sy - 2f), Size(4f, 4f))
        }
        // Remote players
        state.remotePlayers.forEach { rp ->
            drawRect(FrostCyan, Offset(rp.posX.toFloat() * sx - 2f, rp.posY.toFloat() * sy - 2f), Size(4f, 4f))
        }
        // Local player marker
        drawRect(Color.White, Offset(state.posX * sx - 2.5f, state.posY * sy - 2.5f), Size(5f, 5f))
    }
}

private fun DrawScope.drawTile(
    tile: TileType,
    tx: Int,
    ty: Int,
    sx: Float,
    sy: Float,
    s: Float,
    animTime: Float,
    isUltra: Boolean,
    playerX: Float,
    playerY: Float
) {
    val checker = ((tx + ty) and 1) == 0
    val base = when (tile) {
        TileType.GRASS -> if (checker) Color(0xFF3E6340) else Color(0xFF385A3A)
        TileType.GRASS_FLOWER -> Color(0xFF416843)
        TileType.TALL_GRASS -> Color(0xFF345436)
        TileType.FOREST_FLOOR -> Color(0xFF2F4A31)
        TileType.DIRT -> if (checker) Color(0xFF7D6247) else Color(0xFF735940)
        TileType.ROAD_H, TileType.ROAD_V, TileType.ROAD_CROSS -> Color(0xFF3D434D)
        TileType.BRIDGE -> Color(0xFF6E4E31)
        TileType.WATER -> if (sin(animTime * 2f + tx * 0.7f + ty * 0.4f) > 0f) Color(0xFF2B6785) else Color(0xFF255B75)
        TileType.SAND -> Color(0xFFB5A072)
        TileType.CONCRETE -> if (checker) Color(0xFF616873) else Color(0xFF5A616C)
        TileType.INDUSTRIAL_FLOOR -> if (checker) Color(0xFF4D555E) else Color(0xFF464D57)
        TileType.WOOD_FLOOR_INT -> if (checker) Color(0xFF6E4F33) else Color(0xFF63462C)
        TileType.TILE_FLOOR_INT -> if (checker) Color(0xFF757D8A) else Color(0xFF626A75)
    }
    drawRect(base, Offset(sx, sy), Size(s + 1f, s + 1f))
    when (tile) {
        TileType.GRASS -> {
            if ((tx * 7 + ty * 13) % 5 == 0) {
                drawRect(Color(0xFF2E4D30), Offset(sx + s * 0.3f, sy + s * 0.25f), Size(s * 0.1f, s * 0.1f))
                drawRect(Color(0xFF4B754B), Offset(sx + s * 0.65f, sy + s * 0.68f), Size(s * 0.08f, s * 0.08f))
            }
        }
        TileType.GRASS_FLOWER -> {
            drawRect(Color(0xFFF0A53B), Offset(sx + s * 0.25f, sy + s * 0.35f), Size(s * 0.12f, s * 0.12f))
            drawRect(Color(0xFFE6EDF5), Offset(sx + s * 0.65f, sy + s * 0.62f), Size(s * 0.12f, s * 0.12f))
        }
        TileType.TALL_GRASS -> {
            var bend = 0f
            if (isUltra) {
                bend = sin(animTime * 2.6f + tx * 0.8f + ty * 0.5f) * s * 0.04f
                val dist = hypot(playerX - (tx + 0.5f), playerY - (ty + 0.5f))
                if (dist < 1.35f) {
                    val pushDir = if (tx + 0.5f >= playerX) 1f else -1f
                    bend += pushDir * (1.35f - dist) * s * 0.18f
                }
            }
            drawRect(Color(0xFF4C7A4B), Offset(sx + s * 0.2f + bend, sy + s * 0.28f), Size(s * 0.09f, s * 0.32f))
            drawRect(Color(0xFF5D915B), Offset(sx + s * 0.6f + bend, sy + s * 0.38f), Size(s * 0.09f, s * 0.28f))
            drawRect(Color(0xFF3E6940), Offset(sx + s * 0.4f + bend * 0.7f, sy + s * 0.46f), Size(s * 0.08f, s * 0.22f))
        }
        TileType.ROAD_H -> if (tx % 2 == 0) drawRect(Color(0xFFD1B354), Offset(sx + s * 0.2f, sy + s * 0.47f), Size(s * 0.6f, s * 0.06f))
        TileType.ROAD_V -> if (ty % 2 == 0) drawRect(Color(0xFFD1B354), Offset(sx + s * 0.47f, sy + s * 0.2f), Size(s * 0.06f, s * 0.6f))
        TileType.BRIDGE -> {
            drawRect(Color(0xFF4D341E), Offset(sx, sy + s * 0.48f), Size(s, 3f))
            drawRect(Color(0xFF4D341E), Offset(sx, sy + s * 0.94f), Size(s, 3f))
        }
        TileType.WOOD_FLOOR_INT -> drawRect(Color(0xFF4A331F), Offset(sx, sy + s * 0.48f), Size(s, 2f))
        else -> Unit
    }
}

/**
 * Pure blocky pixel-art world props (ZERO smooth circles/ovals/rounded rectangles!).
 * On ULTRA quality, foliage & crowns gently sway with wind and react to player proximity.
 */
private fun DrawScope.drawWorldObject(
    obj: WorldObject,
    sx: Float,
    sy: Float,
    s: Float,
    animTime: Float,
    isUltra: Boolean,
    playerX: Float,
    playerY: Float
) {
    val cx = sx + s * 0.5f
    val cy = sy + s * 0.5f
    var sway = 0f
    if (isUltra && (obj.type == WorldObjectType.PINE_TREE || obj.type == WorldObjectType.OAK_TREE || obj.type == WorldObjectType.BERRY_BUSH)) {
        sway = sin(animTime * 2.2f + obj.tileX * 0.7f + obj.tileY * 0.4f) * s * 0.03f
        val d = hypot(playerX - (obj.tileX + 0.5f), playerY - (obj.tileY + 0.5f))
        if (d < 1.85f) {
            val push = if (obj.tileX + 0.5f >= playerX) 1f else -1f
            sway += push * (1.85f - d) * s * 0.09f
        }
    }

    when (obj.type) {
        WorldObjectType.PINE_TREE -> {
            // Stepped pixel shadow
            drawRect(Color(0x44000000), Offset(sx + s * 0.16f, sy + s * 0.74f), Size(s * 0.68f, s * 0.16f))
            drawRect(Color(0x33000000), Offset(sx + s * 0.24f, sy + s * 0.68f), Size(s * 0.52f, s * 0.08f))
            // Trunk
            drawRect(Color(0xFF0E1216), Offset(cx - s * 0.12f, cy - s * 0.02f), Size(s * 0.24f, s * 0.46f))
            drawRect(Color(0xFF5C3A21), Offset(cx - s * 0.09f, cy), Size(s * 0.18f, s * 0.42f))
            drawRect(Color(0xFF7D5232), Offset(cx - s * 0.09f, cy), Size(s * 0.06f, s * 0.42f))
            // Pixel tiered pine canopy
            drawRect(Color(0xFF0E1216), Offset(cx - s * 0.42f + sway * 0.4f, cy - s * 0.22f), Size(s * 0.84f, s * 0.34f))
            drawRect(Color(0xFF1A3D23), Offset(cx - s * 0.38f + sway * 0.4f, cy - s * 0.19f), Size(s * 0.76f, s * 0.28f))
            drawRect(Color(0xFF285C35), Offset(cx - s * 0.34f + sway * 0.4f, cy - s * 0.19f), Size(s * 0.58f, s * 0.18f))

            drawRect(Color(0xFF0E1216), Offset(cx - s * 0.32f + sway * 0.75f, cy - s * 0.50f), Size(s * 0.64f, s * 0.34f))
            drawRect(Color(0xFF204C2B), Offset(cx - s * 0.28f + sway * 0.75f, cy - s * 0.47f), Size(s * 0.56f, s * 0.28f))
            drawRect(Color(0xFF347344), Offset(cx - s * 0.24f + sway * 0.75f, cy - s * 0.47f), Size(s * 0.40f, s * 0.16f))

            drawRect(Color(0xFF0E1216), Offset(cx - s * 0.20f + sway, cy - s * 0.74f), Size(s * 0.40f, s * 0.28f))
            drawRect(Color(0xFF2C663B), Offset(cx - s * 0.16f + sway, cy - s * 0.71f), Size(s * 0.32f, s * 0.22f))
            drawRect(Color(0xFF479158), Offset(cx - s * 0.12f + sway, cy - s * 0.71f), Size(s * 0.18f, s * 0.12f))
            drawRect(Color(0xFF5FB070), Offset(cx - s * 0.06f + sway, cy - s * 0.80f), Size(s * 0.12f, s * 0.10f))
        }
        WorldObjectType.OAK_TREE -> {
            // Pure blocky stepped pixel-art oak canopy (NO circles!)
            drawRect(Color(0x44000000), Offset(sx + s * 0.12f, sy + s * 0.74f), Size(s * 0.76f, s * 0.18f))
            drawRect(Color(0xFF0E1216), Offset(cx - s * 0.14f, cy - s * 0.06f), Size(s * 0.28f, s * 0.48f))
            drawRect(Color(0xFF6B4426), Offset(cx - s * 0.10f, cy - s * 0.04f), Size(s * 0.20f, s * 0.44f))
            drawRect(Color(0xFF8C5B35), Offset(cx - s * 0.10f, cy - s * 0.04f), Size(s * 0.07f, s * 0.44f))
            // Outer dark pixel border
            drawRect(Color(0xFF0E1216), Offset(cx - s * 0.44f + sway * 0.6f, cy - s * 0.64f), Size(s * 0.88f, s * 0.54f))
            drawRect(Color(0xFF0E1216), Offset(cx - s * 0.32f + sway, cy - s * 0.76f), Size(s * 0.64f, s * 0.76f))
            // Mid green blocks
            drawRect(Color(0xFF28542B), Offset(cx - s * 0.40f + sway * 0.6f, cy - s * 0.60f), Size(s * 0.80f, s * 0.46f))
            drawRect(Color(0xFF2E5C31), Offset(cx - s * 0.28f + sway, cy - s * 0.72f), Size(s * 0.56f, s * 0.68f))
            // Sunlit pixel clusters
            drawRect(Color(0xFF478244), Offset(cx - s * 0.32f + sway * 0.8f, cy - s * 0.56f), Size(s * 0.34f, s * 0.28f))
            drawRect(Color(0xFF478244), Offset(cx + s * 0.04f + sway * 0.8f, cy - s * 0.44f), Size(s * 0.22f, s * 0.20f))
            drawRect(Color(0xFF5FA359), Offset(cx - s * 0.22f + sway, cy - s * 0.68f), Size(s * 0.26f, s * 0.14f))
        }
        WorldObjectType.ROCK_NODE -> {
            drawRect(Color(0x44000000), Offset(sx + s * 0.14f, sy + s * 0.68f), Size(s * 0.72f, s * 0.18f))
            drawRect(Color(0xFF14181F), Offset(sx + s * 0.14f, sy + s * 0.34f), Size(s * 0.72f, s * 0.42f))
            drawRect(Color(0xFF14181F), Offset(sx + s * 0.24f, sy + s * 0.24f), Size(s * 0.52f, s * 0.16f))
            drawRect(Color(0xFF6E7682), Offset(sx + s * 0.18f, sy + s * 0.38f), Size(s * 0.64f, s * 0.34f))
            drawRect(Color(0xFF838C99), Offset(sx + s * 0.28f, sy + s * 0.28f), Size(s * 0.44f, s * 0.20f))
            drawRect(Color(0xFFABB5C4), Offset(sx + s * 0.28f, sy + s * 0.28f), Size(s * 0.24f, s * 0.10f))
        }
        WorldObjectType.METAL_NODE -> {
            drawRect(Color(0x44000000), Offset(sx + s * 0.14f, sy + s * 0.68f), Size(s * 0.72f, s * 0.18f))
            drawRect(Color(0xFF14181F), Offset(sx + s * 0.12f, sy + s * 0.30f), Size(s * 0.76f, s * 0.44f))
            drawRect(Color(0xFF465361), Offset(sx + s * 0.16f, sy + s * 0.34f), Size(s * 0.68f, s * 0.36f))
            drawRect(Color(0xFFA9C3D9), Offset(sx + s * 0.22f, sy + s * 0.38f), Size(s * 0.24f, s * 0.14f))
            drawRect(Color(0xFFF0A53B), Offset(sx + s * 0.54f, sy + s * 0.50f), Size(s * 0.18f, s * 0.12f))
        }
        WorldObjectType.BERRY_BUSH -> {
            drawRect(Color(0x33000000), Offset(cx - s * 0.30f, cy + s * 0.24f), Size(s * 0.60f, s * 0.14f))
            drawRect(Color(0xFF121814), Offset(cx - s * 0.34f + sway, cy - s * 0.18f), Size(s * 0.68f, s * 0.48f))
            drawRect(Color(0xFF285931), Offset(cx - s * 0.30f + sway, cy - s * 0.14f), Size(s * 0.60f, s * 0.40f))
            drawRect(Color(0xFF3E8048), Offset(cx - s * 0.22f + sway, cy - s * 0.12f), Size(s * 0.34f, s * 0.20f))
            drawRect(CrimsonBeacon, Offset(cx - s * 0.18f + sway, cy - s * 0.04f), Size(s * 0.12f, s * 0.12f))
            drawRect(CrimsonBeacon, Offset(cx + s * 0.10f + sway, cy + s * 0.06f), Size(s * 0.12f, s * 0.12f))
            drawRect(CrimsonBeacon, Offset(cx - s * 0.02f + sway, cy - s * 0.12f), Size(s * 0.10f, s * 0.10f))
        }
        WorldObjectType.STREET_LAMP -> {
            drawRect(Color(0xFF0E1216), Offset(cx - s * 0.09f, cy - s * 0.68f), Size(s * 0.18f, s * 1.12f))
            drawRect(Color(0xFF343B4A), Offset(cx - s * 0.06f, cy - s * 0.65f), Size(s * 0.12f, s * 1.06f))
            drawRect(Color(0x44FFD875), Offset(cx - s * 0.68f, cy - s * 1.15f), Size(s * 1.36f, s * 1.0f))
            drawRect(Color(0xFF262C36), Offset(cx - s * 0.18f, cy - s * 0.74f), Size(s * 0.36f, s * 0.22f))
            drawRect(LanternAmber, Offset(cx - s * 0.12f, cy - s * 0.68f), Size(s * 0.24f, s * 0.14f))
        }
        WorldObjectType.CAMPFIRE_PROP -> {
            val flicker = if (sin(animTime * 14f) > 0f) 1 else 0
            drawRect(Color(0x38FF8F33), Offset(cx - s * 0.95f, cy - s * 0.75f), Size(s * 1.9f, s * 1.5f))
            drawRect(Color(0xFF5C3A21), Offset(cx - s * 0.32f, cy - s * 0.04f), Size(s * 0.64f, s * 0.16f))
            drawRect(Color(0xFF7D4F2C), Offset(cx - s * 0.24f, cy - s * 0.12f), Size(s * 0.48f, s * 0.12f))
            val fh = if (flicker == 1) s * 0.36f else s * 0.28f
            drawRect(Color(0xFFFF6E2E), Offset(cx - s * 0.18f, cy - fh), Size(s * 0.36f, fh))
            drawRect(Color(0xFFFFE57A), Offset(cx - s * 0.10f, cy - fh * 0.7f), Size(s * 0.20f, fh * 0.6f))
        }
        WorldObjectType.CRATE -> {
            drawRect(Color(0xFF14181F), Offset(sx + s * 0.12f, sy + s * 0.14f), Size(s * 0.76f, s * 0.72f))
            drawRect(Color(0xFF8C6239), Offset(sx + s * 0.16f, sy + s * 0.18f), Size(s * 0.68f, s * 0.64f))
            drawRect(Color(0xFF54381E), Offset(sx + s * 0.16f, sy + s * 0.46f), Size(s * 0.68f, s * 0.08f))
            drawRect(Color(0xFF54381E), Offset(sx + s * 0.46f, sy + s * 0.18f), Size(s * 0.08f, s * 0.64f))
        }
        WorldObjectType.BARREL -> {
            drawRect(Color(0xFF14181F), Offset(sx + s * 0.18f, sy + s * 0.12f), Size(s * 0.64f, s * 0.76f))
            drawRect(Color(0xFF932429), Offset(sx + s * 0.22f, sy + s * 0.16f), Size(s * 0.56f, s * 0.68f))
            drawRect(Color(0xFF3E4552), Offset(sx + s * 0.22f, sy + s * 0.30f), Size(s * 0.56f, s * 0.08f))
            drawRect(Color(0xFF3E4552), Offset(sx + s * 0.22f, sy + s * 0.60f), Size(s * 0.56f, s * 0.08f))
        }
        WorldObjectType.CAR_WRECK -> {
            drawRect(Color(0x44000000), Offset(sx - s * 0.16f, sy + s * 0.68f), Size(s * 1.44f, s * 0.22f))
            drawRect(Color(0xFF14181F), Offset(sx - s * 0.22f, sy + s * 0.10f), Size(s * 1.44f, s * 0.74f))
            drawRect(Color(0xFF5C4242), Offset(sx - s * 0.18f, sy + s * 0.14f), Size(s * 1.36f, s * 0.66f))
            drawRect(Color(0xFF28313D), Offset(sx + s * 0.08f, sy + s * 0.22f), Size(s * 0.68f, s * 0.42f))
            drawRect(Color(0xFF181C24), Offset(sx - s * 0.10f, sy + s * 0.72f), Size(s * 0.28f, s * 0.16f))
            drawRect(Color(0xFF181C24), Offset(sx + s * 0.80f, sy + s * 0.72f), Size(s * 0.28f, s * 0.16f))
        }
        WorldObjectType.GAS_PUMP -> {
            drawRect(Color(0xFF14181F), Offset(sx + s * 0.18f, sy + s * 0.06f), Size(s * 0.64f, s * 0.86f))
            drawRect(Color(0xFFD9383A), Offset(sx + s * 0.22f, sy + s * 0.10f), Size(s * 0.56f, s * 0.78f))
            drawRect(Color(0xFFE6EDF5), Offset(sx + s * 0.30f, sy + s * 0.20f), Size(s * 0.40f, s * 0.24f))
        }
        WorldObjectType.SANDBAG -> {
            drawRect(Color(0xFF14181F), Offset(sx + s * 0.06f, sy + s * 0.30f), Size(s * 0.88f, s * 0.44f))
            drawRect(Color(0xFFB59F76), Offset(sx + s * 0.10f, sy + s * 0.34f), Size(s * 0.38f, s * 0.36f))
            drawRect(Color(0xFFA08B63), Offset(sx + s * 0.50f, sy + s * 0.34f), Size(s * 0.40f, s * 0.36f))
        }
        WorldObjectType.SIGNPOST -> {
            drawRect(Color(0xFF5C3A21), Offset(cx - s * 0.06f, cy - s * 0.4f), Size(s * 0.12f, s * 0.8f))
            drawRect(Color(0xFF9C7245), Offset(cx - s * 0.36f, cy - s * 0.36f), Size(s * 0.72f, s * 0.28f))
        }
        WorldObjectType.FENCE -> {
            drawRect(Color(0xFF735032), Offset(sx, sy + s * 0.38f), Size(s, s * 0.2f))
            drawRect(Color(0xFF4D341E), Offset(sx + s * 0.1f, sy + s * 0.22f), Size(s * 0.12f, s * 0.52f))
            drawRect(Color(0xFF4D341E), Offset(sx + s * 0.78f, sy + s * 0.22f), Size(s * 0.12f, s * 0.52f))
        }
    }
}

private fun DrawScope.drawBuilding(b: BuildingPortal, camX: Float, camY: Float, s: Float) {
    val bx = (b.doorTileX - b.width / 2) * s - camX
    val by = (b.doorTileY - b.height + 1) * s - camY
    val bw = b.width * s
    val bh = b.height * s

    drawRect(Color(0x55000000), Offset(bx + 10f, by + 12f), Size(bw, bh))
    drawRect(Color(b.wallColor), Offset(bx, by + bh * 0.55f), Size(bw, bh * 0.45f))
    drawRect(Color(b.roofColor), Offset(bx - 4f, by - 4f), Size(bw + 8f, bh * 0.65f))
    drawRect(Color(0x33FFFFFF), Offset(bx - 4f, by - 4f), Size(bw + 8f, bh * 0.16f))
    drawRect(Color(0xFFF0C76B), Offset(bx + bw * 0.16f, by + bh * 0.68f), Size(s * 0.55f, s * 0.42f))
    drawRect(Color(0xFFF0C76B), Offset(bx + bw * 0.72f, by + bh * 0.68f), Size(s * 0.55f, s * 0.42f))
    val dx = b.doorTileX * s - camX
    val dy = b.doorTileY * s - camY
    drawRect(Color(0xFF2B1C12), Offset(dx + s * 0.14f, dy + s * 0.08f), Size(s * 0.72f, s * 0.92f))
    drawRect(LanternAmber, Offset(dx + s * 0.66f, dy + s * 0.54f), Size(6f, 6f))
    drawContext.canvas.nativeCanvas.drawText(
        b.label,
        bx + bw * 0.5f,
        by + bh * 0.34f,
        android.graphics.Paint().apply {
            color = android.graphics.Color.WHITE
            textSize = 22f
            isFakeBoldText = true
            textAlign = android.graphics.Paint.Align.CENTER
            setShadowLayer(4f, 0f, 0f, android.graphics.Color.BLACK)
        }
    )
}

private fun DrawScope.drawFurniture(f: InteriorFurniture, sx: Float, sy: Float, s: Float, alreadyLooted: Boolean) {
    val w = f.w * s
    val h = f.h * s
    val color = when (f.type) {
        FurnitureType.BED -> Color(0xFF8C3338)
        FurnitureType.TABLE -> Color(0xFF7A5230)
        FurnitureType.WARDROBE -> Color(0xFF5E412A)
        FurnitureType.SHELF -> Color(0xFF6B5D4D)
        FurnitureType.COUNTER -> Color(0xFF4F5966)
        FurnitureType.CRATE_LOOT -> Color(0xFF8C6639)
        FurnitureType.STOVE -> Color(0xFF3E4552)
        FurnitureType.COMPUTER -> Color(0xFF283645)
        FurnitureType.SOFA -> Color(0xFF4A5E52)
    }
    drawRect(Color(0xFF0E1216), Offset(sx + 2f, sy + 2f), Size(w - 4f, h - 4f))
    drawRect(color, Offset(sx + 5f, sy + 5f), Size(w - 10f, h - 10f))
    if (f.lootable && !f.looted && !alreadyLooted) {
        drawRect(LanternAmber, Offset(sx + 4f, sy + 4f), Size(w - 8f, h - 8f), style = Stroke(3f))
    }
}

private fun DrawScope.drawBasePiece(sx: Float, sy: Float, s: Float, type: BuildingPieceType, doorOpen: Boolean, mine: Boolean) {
    val col = when (type) {
        BuildingPieceType.WOOD_FLOOR -> Color(0xFF946B42)
        BuildingPieceType.WOOD_WALL -> Color(0xFF754E2A)
        BuildingPieceType.WOOD_DOOR -> if (doorOpen) Color(0x558F5F35) else Color(0xFF9E6B38)
        BuildingPieceType.WOOD_WINDOW -> Color(0xFF6F563D)
        BuildingPieceType.METAL_WALL -> Color(0xFF637687)
        BuildingPieceType.STORAGE_CRATE -> Color(0xFF8A6136)
        BuildingPieceType.CAMPFIRE -> Color(0xFFF0A53B)
        BuildingPieceType.WORKBENCH -> Color(0xFF5A4B3D)
        BuildingPieceType.TORCH -> Color(0xFFFFD86B)
    }
    drawRect(col, Offset(sx + 2f, sy + 2f), Size(s - 4f, s - 4f))
    if (type == BuildingPieceType.WOOD_WINDOW) {
        drawRect(FrostCyan, Offset(sx + s * 0.25f, sy + s * 0.25f), Size(s * 0.5f, s * 0.5f))
    }
    if (type == BuildingPieceType.CAMPFIRE || type == BuildingPieceType.TORCH) {
        drawRect(Color(0x40FFB84D), Offset(sx - s * 0.5f, sy - s * 0.5f), Size(s * 2f, s * 2f))
    }
    drawRect(if (mine) SurvivorMoss else CrimsonBeacon, Offset(sx + 2f, sy + 2f), Size(s - 4f, s - 4f), style = Stroke(2f))
}
