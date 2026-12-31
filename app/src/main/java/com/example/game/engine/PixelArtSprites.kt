package com.example.game.engine

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import com.example.game.model.AnimState
import com.example.game.model.CharacterLoadout
import com.example.game.model.Direction
import com.example.game.model.ItemCatalog
import com.example.game.model.ItemDefinition
import com.example.game.model.WeaponStyle
import com.example.game.model.ZombieType
import kotlin.math.abs
import kotlin.math.sin

/**
 * Pure 32-bit pixel-art procedural renderer (ZERO round ovals/circles on characters or zombies).
 * Features upgraded silhouettes, 4-direction SHOOT / RELOAD / recoil / muzzle-flash animations,
 * expanded layered wardrobe gear, 4 zombie types, and bespoke pixel-art icons for every item.
 */
object PixelArtSprites {

    private fun DrawScope.px(
        x: Float,
        y: Float,
        w: Float,
        h: Float,
        color: Color,
        ox: Float,
        oy: Float,
        u: Float
    ) {
        drawRect(
            color = color,
            topLeft = Offset(ox + x * u, oy + y * u),
            size = Size(w * u, h * u)
        )
    }

    private fun darken(argb: Int, factor: Float = 0.65f): Color {
        val c = Color(argb)
        return Color(
            red = (c.red * factor).coerceIn(0f, 1f),
            green = (c.green * factor).coerceIn(0f, 1f),
            blue = (c.blue * factor).coerceIn(0f, 1f),
            alpha = 1f
        )
    }

    private fun lighten(argb: Int, factor: Float = 1.24f): Color {
        val c = Color(argb)
        return Color(
            red = (c.red * factor).coerceIn(0f, 1f),
            green = (c.green * factor).coerceIn(0f, 1f),
            blue = (c.blue * factor).coerceIn(0f, 1f),
            alpha = 1f
        )
    }

    fun DrawScope.drawCharacter(
        loadout: CharacterLoadout,
        direction: Direction,
        animState: AnimState,
        animTime: Float,
        topLeft: Offset = Offset.Zero,
        boxSize: Size = size,
        hurtFlash: Boolean = false
    ) {
        val unit = minOf(boxSize.width / 26f, boxSize.height / 34f)
        val ox = topLeft.x + (boxSize.width - 26f * unit) * 0.5f
        val oy = topLeft.y + (boxSize.height - 34f * unit) * 0.5f

        val outline = Color(0xFF0A0C10)
        val skinBase = if (hurtFlash) Color(0xFFFF9A9A) else Color(0xFFE3B792)
        val skinShade = if (hurtFlash) Color(0xFFFF4A4E) else Color(0xFFC18C67)
        val hairDark = Color(0xFF2E2019)
        val hairHighlight = Color(0xFF4F382D)
        val eyeColor = Color(0xFF141922)

        val shirtDef = ItemCatalog.get(loadout.shirt)
        val jacketDef = ItemCatalog.get(loadout.jacket)
        val armorDef = ItemCatalog.get(loadout.armor)
        val pantsDef = ItemCatalog.get(loadout.pants)
        val shoesDef = ItemCatalog.get(loadout.shoes)
        val packDef = ItemCatalog.get(loadout.backpack)
        val hatDef = ItemCatalog.get(loadout.hat)
        val helmDef = ItemCatalog.get(loadout.helmet)
        val maskDef = ItemCatalog.get(loadout.mask)
        val accDef = ItemCatalog.get(loadout.accessory)
        val weaponDef = ItemCatalog.get(loadout.weapon)

        val speedMul = when (animState) {
            AnimState.RUN -> 14.5f
            AnimState.WALK -> 8.8f
            AnimState.USE_ITEM -> 19f
            AnimState.SHOOT -> 28f
            AnimState.RELOAD -> 9.5f
            AnimState.INTERACT -> 10f
            else -> 2.8f
        }
        val wave = sin(animTime * speedMul)
        val bob = when (animState) {
            AnimState.IDLE -> if (wave > 0.35f) -0.6f else 0f
            AnimState.WALK -> -abs(wave) * 1.15f
            AnimState.RUN -> -abs(wave) * 2.0f
            AnimState.SHOOT -> 0.55f
            AnimState.RELOAD -> if (wave > 0f) 0.45f else -0.25f
            AnimState.HURT -> -1.1f
            else -> 0f
        }
        val legSwing = when (animState) {
            AnimState.WALK -> wave * 2.2f
            AnimState.RUN -> wave * 3.6f
            else -> 0f
        }
        val armSwing = when (animState) {
            AnimState.WALK -> -wave * 1.6f
            AnimState.RUN -> -wave * 3.0f
            AnimState.INTERACT -> -3.4f
            AnimState.USE_ITEM -> -4.5f + abs(wave) * 3.8f
            AnimState.SHOOT -> -1.4f
            AnimState.RELOAD -> wave * 1.2f
            else -> 0f
        }

        // Pure stepped pixel ground shadow (no smooth ovals)
        px(5.5f, 29.5f, 15f, 3.0f, Color(0x55000000), ox, oy, unit)
        px(7.5f, 28.5f, 11f, 1.2f, Color(0x44000000), ox, oy, unit)

        if (animState == AnimState.DEAD) {
            withTransform({
                rotate(degrees = 90f, pivot = Offset(ox + 13f * unit, oy + 23f * unit))
            }) {
                drawCharacterBody(
                    ox, oy + 3f * unit, unit, Direction.FRONT, 0f, 0f, 0f, 0f, animTime,
                    outline, skinBase, skinShade, hairDark, hairHighlight, eyeColor,
                    shirtDef, jacketDef, armorDef, pantsDef, shoesDef, packDef,
                    hatDef, helmDef, maskDef, accDef, null, AnimState.DEAD
                )
            }
            return
        }

        val recoil = if (animState == AnimState.SHOOT) (1.2f + abs(wave) * 1.0f) else 0f

        drawCharacterBody(
            ox, oy, unit, direction, bob, legSwing, armSwing, recoil, animTime,
            outline, skinBase, skinShade, hairDark, hairHighlight, eyeColor,
            shirtDef, jacketDef, armorDef, pantsDef, shoesDef, packDef,
            hatDef, helmDef, maskDef, accDef, weaponDef, animState
        )
    }

    private fun DrawScope.drawCharacterBody(
        ox: Float, oy: Float, u: Float, dir: Direction,
        bob: Float, legSwing: Float, armSwing: Float, recoil: Float, animTime: Float,
        outline: Color, skin: Color, skinShade: Color,
        hair: Color, hairHi: Color, eye: Color,
        shirt: ItemDefinition?, jacket: ItemDefinition?, armor: ItemDefinition?,
        pants: ItemDefinition?, shoes: ItemDefinition?, pack: ItemDefinition?,
        hat: ItemDefinition?, helm: ItemDefinition?, mask: ItemDefinition?,
        acc: ItemDefinition?, weapon: ItemDefinition?, animState: AnimState
    ) {
        val cxOff = 1f // center 24-unit silhouette inside 26-unit box
        val by = bob
        val pantsMain = pants?.let { Color(it.primaryColor) } ?: Color(0xFF3E4552)
        val pantsDark = pants?.let { darken(it.primaryColor, 0.72f) } ?: Color(0xFF282D36)
        val pantsTrim = pants?.let { Color(it.accentColor) } ?: Color(0xFF69748A)
        val shoeMain = shoes?.let { Color(it.primaryColor) } ?: Color(0xFF4D3424)
        val shoeDark = shoes?.let { darken(it.primaryColor, 0.65f) } ?: Color(0xFF2B1C13)
        val shirtMain = shirt?.let { Color(it.primaryColor) } ?: Color(0xFF667387)
        val jacketMain = jacket?.let { Color(it.primaryColor) }
        val jacketDark = jacket?.let { darken(it.primaryColor, 0.70f) }
        val jacketHi = jacket?.let { lighten(it.primaryColor, 1.18f) }
        val jacketTrim = jacket?.let { Color(it.accentColor) }
        val armorMain = armor?.let { Color(it.primaryColor) }
        val armorAccent = armor?.let { Color(it.accentColor) }
        val packMain = pack?.let { Color(it.primaryColor) }
        val packDark = pack?.let { darken(it.primaryColor, 0.68f) }
        val packAccent = pack?.let { Color(it.accentColor) }

        val torsoMain = jacketMain ?: shirtMain
        val torsoDark = jacketDark ?: darken(shirt?.primaryColor ?: 0xFF667387.toInt(), 0.74f)
        val torsoHi = jacketHi ?: lighten(shirt?.primaryColor ?: 0xFF667387.toInt(), 1.16f)

        val isSide = dir == Direction.LEFT || dir == Direction.RIGHT

        // Cloak behind body in FRONT/side views
        if (acc?.id == "acc_cape" && dir != Direction.BACK) {
            px(cxOff + 4.5f, 13.5f + by, 15f, 12.5f, Color(acc.secondaryColor), ox, oy, u)
            px(cxOff + 5.5f, 13.5f + by, 13f, 11.5f, Color(acc.primaryColor), ox, oy, u)
        }

        // Backpack straps behind in FRONT view
        if (pack != null && dir == Direction.FRONT) {
            px(cxOff + 4.2f, 13.5f + by, 2.4f, 8.6f, packDark!!, ox, oy, u)
            px(cxOff + 17.4f, 13.5f + by, 2.4f, 8.6f, packDark, ox, oy, u)
        }

        // Side-view backpack
        if (pack != null && dir == Direction.LEFT) {
            px(cxOff + 15.8f, 12.8f + by, 4.8f, 9.5f, outline, ox, oy, u)
            px(cxOff + 16.3f, 13.4f + by, 3.8f, 8.2f, packMain!!, ox, oy, u)
            px(cxOff + 16.8f, 14.5f + by, 2.6f, 1.5f, packAccent!!, ox, oy, u)
        } else if (pack != null && dir == Direction.RIGHT) {
            px(cxOff + 3.4f, 12.8f + by, 4.8f, 9.5f, outline, ox, oy, u)
            px(cxOff + 3.9f, 13.4f + by, 3.8f, 8.2f, packMain!!, ox, oy, u)
            px(cxOff + 4.4f, 14.5f + by, 2.6f, 1.5f, packAccent!!, ox, oy, u)
        }

        // --- LEGS & PIXEL BOOTS ---
        if (!isSide) {
            val lOff = legSwing * 0.6f
            val rOff = -legSwing * 0.6f
            px(cxOff + 7.2f, 21.8f + by, 4.3f, 7.2f + lOff * 0.3f, outline, ox, oy, u)
            px(cxOff + 7.8f, 21.8f + by, 3.1f, 5.4f + lOff * 0.25f, pantsMain, ox, oy, u)
            px(cxOff + 7.8f, 24.4f + by, 3.1f, 1.1f, pantsTrim, ox, oy, u)
            px(cxOff + 7.0f, 26.8f + by + lOff * 0.45f, 4.5f, 2.9f, outline, ox, oy, u)
            px(cxOff + 7.5f, 27.1f + by + lOff * 0.45f, 3.5f, 1.7f, shoeMain, ox, oy, u)
            px(cxOff + 7.5f, 28.5f + by + lOff * 0.45f, 3.5f, 0.8f, shoeDark, ox, oy, u)

            px(cxOff + 12.5f, 21.8f + by, 4.3f, 7.2f + rOff * 0.3f, outline, ox, oy, u)
            px(cxOff + 13.1f, 21.8f + by, 3.1f, 5.4f + rOff * 0.25f, pantsDark, ox, oy, u)
            px(cxOff + 13.1f, 24.4f + by, 3.1f, 1.1f, pantsTrim, ox, oy, u)
            px(cxOff + 12.5f, 26.8f + by + rOff * 0.45f, 4.5f, 2.9f, outline, ox, oy, u)
            px(cxOff + 13.0f, 27.1f + by + rOff * 0.45f, 3.5f, 1.7f, shoeMain, ox, oy, u)
            px(cxOff + 13.0f, 28.5f + by + rOff * 0.45f, 3.5f, 0.8f, shoeDark, ox, oy, u)
        } else {
            val fOff = legSwing * 0.9f
            val bOff = -legSwing * 0.9f
            px(cxOff + 9.8f + bOff * 0.55f, 21.8f + by, 4.2f, 6.8f, pantsDark, ox, oy, u)
            px(cxOff + 9.4f + bOff * 0.65f, 26.8f + by, 5.2f, 2.8f, shoeDark, ox, oy, u)
            px(cxOff + 9.8f + fOff * 0.55f, 21.8f + by, 4.4f, 6.8f, pantsMain, ox, oy, u)
            px(cxOff + 10.4f + fOff * 0.55f, 24.2f + by, 3.2f, 1.1f, pantsTrim, ox, oy, u)
            px(cxOff + 9.2f + fOff * 0.65f, 26.8f + by, 5.4f, 2.8f, shoeMain, ox, oy, u)
        }

        // --- TORSO (Shaded 32-bit pixel jacket + shirt + armor rig) ---
        if (!isSide) {
            px(cxOff + 6.0f, 12.8f + by, 12.0f, 9.8f, outline, ox, oy, u)
            px(cxOff + 6.6f, 13.4f + by, 10.8f, 8.6f, torsoMain, ox, oy, u)
            // Pixel shoulder highlight
            px(cxOff + 6.8f, 13.4f + by, 10.4f, 1.4f, torsoHi, ox, oy, u)
            // Flannel checkering detail
            if (shirt?.id == "shirt_flannel" && jacket == null) {
                px(cxOff + 9f, 14f + by, 1.4f, 7f, Color(0xFF2E1E1E), ox, oy, u)
                px(cxOff + 13.6f, 14f + by, 1.4f, 7f, Color(0xFF2E1E1E), ox, oy, u)
                px(cxOff + 7f, 16.5f + by, 10f, 1.3f, Color(0xFF2E1E1E), ox, oy, u)
            }
            if (dir == Direction.FRONT && jacket != null) {
                px(cxOff + 10.4f, 13.4f + by, 3.2f, 8.2f, shirtMain, ox, oy, u)
                px(cxOff + 9.4f, 13.4f + by, 1.1f, 8.2f, jacketTrim ?: torsoDark, ox, oy, u)
                px(cxOff + 13.5f, 13.4f + by, 1.1f, 8.2f, jacketTrim ?: torsoDark, ox, oy, u)
            }
            if (armorMain != null) {
                px(cxOff + 7.2f, 13.9f + by, 9.6f, 5.8f, armorMain, ox, oy, u)
                px(cxOff + 8.2f, 15.0f + by, 7.6f, 1.5f, armorAccent ?: Color.LightGray, ox, oy, u)
                px(cxOff + 8.2f, 17.6f + by, 7.6f, 1.1f, darken(armor.primaryColor, 0.7f), ox, oy, u)
            }
            // Tactical belt + brass buckle
            px(cxOff + 6.6f, 20.6f + by, 10.8f, 1.5f, Color(0xFF241C16), ox, oy, u)
            px(cxOff + 10.8f, 20.6f + by, 2.4f, 1.5f, Color(0xFFF0A53B), ox, oy, u)
        } else {
            px(cxOff + 7.8f, 12.8f + by, 8.4f, 9.8f, outline, ox, oy, u)
            px(cxOff + 8.4f, 13.4f + by, 7.2f, 8.6f, torsoMain, ox, oy, u)
            px(cxOff + 8.4f, 13.4f + by, 7.2f, 1.3f, torsoHi, ox, oy, u)
            if (armorMain != null) {
                px(cxOff + 8.4f, 13.9f + by, 7.2f, 5.8f, armorMain, ox, oy, u)
                px(cxOff + 9.0f, 15.2f + by, 6.0f, 1.4f, armorAccent ?: Color.LightGray, ox, oy, u)
            }
            px(cxOff + 8.4f, 20.6f + by, 7.2f, 1.5f, Color(0xFF241C16), ox, oy, u)
        }

        // Scarf / Lantern / Radio accessories
        if (acc?.id == "acc_scarf" && dir != Direction.BACK) {
            px(cxOff + 6.8f, 12.2f + by, 10.4f, 2.4f, Color(acc.primaryColor), ox, oy, u)
            px(cxOff + 8.2f, 14.0f + by, 2.4f, 3.8f, Color(acc.accentColor), ox, oy, u)
        } else if (acc?.id == "acc_lantern" && dir != Direction.BACK) {
            px(cxOff + 15.6f, 20.0f + by, 2.6f, 3.4f, Color(0xFF3E352A), ox, oy, u)
            px(cxOff + 16.2f, 20.8f + by, 1.4f, 1.8f, Color(0xFFFFD86B), ox, oy, u)
        } else if (acc?.id == "acc_radio" && dir == Direction.FRONT) {
            px(cxOff + 7.6f, 14.8f + by, 2.2f, 2.6f, Color(0xFF282E3A), ox, oy, u)
            px(cxOff + 8.0f, 15.3f + by, 1.0f, 0.9f, Color(0xFF4CA66E), ox, oy, u)
        }

        // Backpack ON TOP in BACK view
        if (pack != null && dir == Direction.BACK) {
            px(cxOff + 6.8f, 12.8f + by, 10.4f, 9.8f, outline, ox, oy, u)
            px(cxOff + 7.4f, 13.4f + by, 9.2f, 8.6f, packMain!!, ox, oy, u)
            px(cxOff + 8.4f, 14.2f + by, 7.2f, 2.1f, packDark!!, ox, oy, u)
            px(cxOff + 8.4f, 17.4f + by, 7.2f, 3.0f, packDark, ox, oy, u)
            if (pack.id == "pack_medic") {
                px(cxOff + 11.2f, 14.8f + by, 1.6f, 4.4f, packAccent!!, ox, oy, u)
                px(cxOff + 9.8f, 16.2f + by, 4.4f, 1.6f, packAccent, ox, oy, u)
            } else {
                px(cxOff + 10.8f, 15.6f + by, 2.4f, 1.3f, packAccent!!, ox, oy, u)
            }
        }

        if (acc?.id == "acc_cape" && dir == Direction.BACK) {
            px(cxOff + 5.8f, 12.8f + by, 12.4f, 12.2f, Color(acc.secondaryColor), ox, oy, u)
            px(cxOff + 6.8f, 13.4f + by, 10.4f, 11.0f, Color(acc.primaryColor), ox, oy, u)
            px(cxOff + 10.4f, 13.4f + by, 3.2f, 1.5f, Color(acc.accentColor), ox, oy, u)
        }

        // --- ARMS (with directional SHOOT aim & RELOAD tilt!) ---
        val reloadArmLift = if (animState == AnimState.RELOAD) -2.2f + sin(animTime * 16f) * 1.4f else 0f
        if (!isSide) {
            val aimY = if (animState == AnimState.SHOOT) -1.2f + recoil * 0.45f else 0f
            px(cxOff + 3.6f, 13.4f + by + armSwing * 0.45f + reloadArmLift, 3.2f, 7.6f, outline, ox, oy, u)
            px(cxOff + 4.0f, 13.8f + by + armSwing * 0.45f + reloadArmLift, 2.4f, 5.2f, torsoDark, ox, oy, u)
            px(cxOff + 4.0f, 19.0f + by + armSwing * 0.45f + reloadArmLift, 2.4f, 1.8f, skin, ox, oy, u)

            px(cxOff + 17.2f, 13.4f + by - armSwing * 0.45f + aimY, 3.2f, 7.6f, outline, ox, oy, u)
            px(cxOff + 17.6f, 13.8f + by - armSwing * 0.45f + aimY, 2.4f, 5.2f, torsoMain, ox, oy, u)
            px(cxOff + 17.6f, 19.0f + by - armSwing * 0.45f + aimY, 2.4f, 1.8f, skin, ox, oy, u)
        } else {
            val isShooting = animState == AnimState.SHOOT && weapon != null && weapon.magSize > 0
            if (isShooting) {
                // Extended aiming arm with kickback!
                val ax = if (dir == Direction.LEFT) cxOff + 5.8f + recoil else cxOff + 11.4f - recoil
                px(ax - 0.3f, 14.8f + by, 6.8f, 3.2f, outline, ox, oy, u)
                px(ax + 0.1f, 15.2f + by, 4.4f, 2.4f, torsoMain, ox, oy, u)
                px(ax + if (dir == Direction.LEFT) 0.1f else 4.5f, 15.2f + by, 1.9f, 2.4f, skin, ox, oy, u)
            } else {
                val sideX = if (dir == Direction.LEFT) cxOff + 9.4f else cxOff + 11.4f
                px(sideX - 0.3f, 13.4f + by + armSwing * 0.5f + reloadArmLift * 0.6f, 3.4f, 7.4f, outline, ox, oy, u)
                px(sideX + 0.1f, 13.8f + by + armSwing * 0.5f + reloadArmLift * 0.6f, 2.6f, 5.0f, torsoMain, ox, oy, u)
                px(sideX + 0.1f, 18.8f + by + armSwing * 0.5f + reloadArmLift * 0.6f, 2.6f, 1.8f, skin, ox, oy, u)
            }
        }

        // --- HEAD ---
        val hx = if (!isSide) cxOff + 6.8f else cxOff + 7.6f
        val hw = if (!isSide) 10.4f else 8.8f
        px(hx - 0.6f, 3.4f + by, hw + 1.2f, 9.8f, outline, ox, oy, u)
        px(hx, 4.0f + by, hw, 8.6f, skin, ox, oy, u)
        px(hx, 11.2f + by, hw, 1.4f, skinShade, ox, oy, u)

        when (dir) {
            Direction.FRONT -> {
                px(hx, 3.8f + by, hw, 3.3f, hair, ox, oy, u)
                px(hx + 1.2f, 4.2f + by, hw - 2.4f, 1.2f, hairHi, ox, oy, u)
                px(hx, 6.2f + by, 1.2f, 2.6f, hair, ox, oy, u)
                px(hx + hw - 1.2f, 6.2f + by, 1.2f, 2.6f, hair, ox, oy, u)
                px(hx + 2.0f, 8.3f + by, 1.7f, 1.9f, eye, ox, oy, u)
                px(hx + hw - 3.7f, 8.3f + by, 1.7f, 1.9f, eye, ox, oy, u)
                px(hx + 2.2f, 8.4f + by, 0.7f, 0.7f, Color.White, ox, oy, u)
                px(hx + hw - 3.5f, 8.4f + by, 0.7f, 0.7f, Color.White, ox, oy, u)
                px(hx + 3.8f, 10.8f + by, 2.8f, 0.8f, skinShade, ox, oy, u)
            }
            Direction.BACK -> {
                px(hx, 4.0f + by, hw, 7.6f, hair, ox, oy, u)
                px(hx + 1.5f, 5.0f + by, hw - 3.0f, 2.0f, hairHi, ox, oy, u)
                px(hx, 11.4f + by, hw, 1.2f, skinShade, ox, oy, u)
            }
            Direction.LEFT -> {
                px(hx, 4.0f + by, hw, 3.2f, hair, ox, oy, u)
                px(hx + 4.4f, 6.2f + by, 4.4f, 4.8f, hair, ox, oy, u)
                px(hx + 1.5f, 8.3f + by, 1.6f, 1.9f, eye, ox, oy, u)
                px(hx + 1.6f, 8.4f + by, 0.6f, 0.6f, Color.White, ox, oy, u)
                px(hx + 0.6f, 10.6f + by, 2.0f, 0.9f, skinShade, ox, oy, u)
            }
            Direction.RIGHT -> {
                px(hx, 4.0f + by, hw, 3.2f, hair, ox, oy, u)
                px(hx, 6.2f + by, 4.4f, 4.8f, hair, ox, oy, u)
                px(hx + hw - 3.1f, 8.3f + by, 1.6f, 1.9f, eye, ox, oy, u)
                px(hx + hw - 2.3f, 8.4f + by, 0.6f, 0.6f, Color.White, ox, oy, u)
                px(hx + hw - 2.6f, 10.6f + by, 2.0f, 0.9f, skinShade, ox, oy, u)
            }
        }

        // --- MASK LAYER ---
        if (mask != null && dir != Direction.BACK) {
            val mMain = Color(mask.primaryColor)
            val mDark = Color(mask.secondaryColor)
            val mAcc = Color(mask.accentColor)
            when (mask.id) {
                "mask_gas" -> {
                    px(hx, 7.6f + by, hw, 5.1f, mMain, ox, oy, u)
                    if (dir == Direction.FRONT) {
                        px(hx + 1.2f, 7.8f + by, 2.9f, 2.2f, mAcc, ox, oy, u)
                        px(hx + hw - 4.1f, 7.8f + by, 2.9f, 2.2f, mAcc, ox, oy, u)
                        px(hx + 3.4f, 10.6f + by, 3.6f, 2.2f, mDark, ox, oy, u)
                        px(hx - 0.5f, 10.4f + by, 2.2f, 2.2f, mDark, ox, oy, u)
                        px(hx + hw - 1.7f, 10.4f + by, 2.2f, 2.2f, mDark, ox, oy, u)
                    } else {
                        val fx = if (dir == Direction.LEFT) hx - 0.6f else hx + hw - 2.2f
                        px(fx, 10.2f + by, 2.8f, 2.4f, mDark, ox, oy, u)
                        val ex = if (dir == Direction.LEFT) hx + 0.8f else hx + hw - 3.6f
                        px(ex, 7.9f + by, 2.8f, 2.0f, mAcc, ox, oy, u)
                    }
                }
                "mask_visor" -> {
                    px(hx, 6.8f + by, hw, 5.8f, mMain, ox, oy, u)
                    px(hx + 0.8f, 7.8f + by, hw - 1.6f, 1.9f, mAcc, ox, oy, u)
                }
                "mask_skull" -> {
                    px(hx, 9.2f + by, hw, 3.6f, mMain, ox, oy, u)
                    px(hx + 1.5f, 9.8f + by, hw - 3f, 2.0f, mAcc, ox, oy, u)
                    px(hx + 3.2f, 10.0f + by, 0.9f, 1.6f, mDark, ox, oy, u)
                    px(hx + 5.2f, 10.0f + by, 0.9f, 1.6f, mDark, ox, oy, u)
                    px(hx + 7.2f, 10.0f + by, 0.9f, 1.6f, mDark, ox, oy, u)
                }
                "mask_goggles" -> {
                    px(hx - 0.2f, 7.2f + by, hw + 0.4f, 2.8f, mDark, ox, oy, u)
                    px(hx + 1.0f, 7.6f + by, 3.2f, 2.0f, mAcc, ox, oy, u)
                    px(hx + hw - 4.2f, 7.6f + by, 3.2f, 2.0f, mAcc, ox, oy, u)
                }
                else -> {
                    px(hx, 9.6f + by, hw, 3.2f, mMain, ox, oy, u)
                    px(hx + 1.0f, 10.4f + by, hw - 2.0f, 0.9f, mAcc, ox, oy, u)
                }
            }
        }

        // --- HAT / HELMET LAYER ---
        val topHead = helm ?: hat
        if (topHead != null) {
            val hMain = Color(topHead.primaryColor)
            val hDark = Color(topHead.secondaryColor)
            val hAcc = Color(topHead.accentColor)
            px(hx - 0.9f, 2.2f + by, hw + 1.8f, 4.7f, outline, ox, oy, u)
            px(hx - 0.4f, 2.7f + by, hw + 0.8f, 3.7f, hMain, ox, oy, u)
            when (topHead.id) {
                "hat_cap" -> {
                    px(hx - 0.5f, 5.6f + by, hw + 1.0f, 1.1f, hDark, ox, oy, u)
                    if (dir == Direction.FRONT) px(hx + 0.5f, 6.1f + by, hw - 1.0f, 1.2f, hAcc, ox, oy, u)
                    if (dir == Direction.LEFT) px(hx - 2.8f, 5.6f + by, 3.4f, 1.1f, hDark, ox, oy, u)
                    if (dir == Direction.RIGHT) px(hx + hw - 0.6f, 5.6f + by, 3.4f, 1.1f, hDark, ox, oy, u)
                }
                "hat_cowboy" -> {
                    px(hx - 2.6f, 5.5f + by, hw + 5.2f, 1.3f, hDark, ox, oy, u)
                    px(hx + 1.0f, 4.8f + by, hw - 2.0f, 0.9f, hAcc, ox, oy, u)
                }
                "hat_ushanka" -> {
                    px(hx - 1.2f, 5.0f + by, hw + 2.4f, 1.6f, hAcc, ox, oy, u)
                    px(hx - 1.3f, 6.4f + by, 2.0f, 3.6f, hMain, ox, oy, u)
                    px(hx + hw - 0.7f, 6.4f + by, 2.0f, 3.6f, hMain, ox, oy, u)
                }
                "hat_beret" -> {
                    px(hx + 0.6f, 1.8f + by, hw + 0.8f, 2.8f, hMain, ox, oy, u)
                    px(hx + 2.2f, 4.6f + by, 2.0f, 1.0f, hAcc, ox, oy, u)
                }
                "helm_hazmat" -> {
                    px(hx - 1.0f, 2.4f + by, hw + 2.0f, 10.6f, hMain, ox, oy, u)
                    if (dir != Direction.BACK) {
                        px(hx + 0.8f, 6.0f + by, hw - 1.6f, 4.0f, hAcc, ox, oy, u)
                    }
                }
                "helm_ghillie" -> {
                    px(hx - 1.4f, 2.0f + by, hw + 2.8f, 5.2f, hMain, ox, oy, u)
                    px(hx - 1.0f, 6.4f + by, 2.2f, 2.2f, hAcc, ox, oy, u)
                    px(hx + hw - 1.2f, 6.4f + by, 2.2f, 2.2f, hAcc, ox, oy, u)
                }
                "helm_hardhat", "helm_riot", "helm_crimson" -> {
                    px(hx - 0.7f, 5.2f + by, hw + 1.4f, 1.3f, hDark, ox, oy, u)
                    px(hx + 1.5f, 3.2f + by, hw - 3.0f, 1.2f, hAcc, ox, oy, u)
                    if (dir == Direction.FRONT && topHead.id != "helm_hardhat") {
                        px(hx + 1.0f, 6.6f + by, hw - 2.0f, 1.2f, hAcc, ox, oy, u)
                    }
                }
                else -> {
                    px(hx - 0.4f, 5.3f + by, hw + 0.8f, 1.3f, hAcc, ox, oy, u)
                }
            }
        }

        // --- EQUIPPED TOOL / WEAPON WITH DIRECTIONAL SHOOT, MUZZLE FLASH & RELOAD ---
        if (weapon != null && animState != AnimState.DEAD) {
            drawHeldItem(ox, oy, u, dir, by, armSwing, recoil, animState, animTime, weapon)
        }
    }

    private fun DrawScope.drawHeldItem(
        ox: Float, oy: Float, u: Float, dir: Direction,
        bob: Float, armSwing: Float, recoil: Float, animState: AnimState, animTime: Float, item: ItemDefinition
    ) {
        val main = Color(item.primaryColor)
        val sec = Color(item.secondaryColor)
        val acc = Color(item.accentColor)
        val cxOff = 1f
        val rxShift = when (dir) {
            Direction.LEFT -> recoil
            Direction.RIGHT -> -recoil
            else -> 0f
        }
        val ryShift = when (dir) {
            Direction.BACK -> recoil * 0.8f
            Direction.FRONT -> -recoil * 0.4f
            else -> 0f
        }
        val reloadTilt = if (animState == AnimState.RELOAD) sin(animTime * 16f) * 1.4f else 0f

        val hx = when (dir) {
            Direction.FRONT -> cxOff + 18.6f
            Direction.BACK -> cxOff + 3.6f
            Direction.LEFT -> cxOff + 6.8f + rxShift
            Direction.RIGHT -> cxOff + 15.8f + rxShift
        }
        val hy = 17.5f + bob - armSwing * 0.55f + ryShift + reloadTilt
        val flip = dir == Direction.LEFT || dir == Direction.BACK
        val showFlash = animState == AnimState.SHOOT && item.magSize > 0 && sin(animTime * 55f) > -0.2f

        when (item.weaponStyle) {
            WeaponStyle.AXE -> {
                px(hx, hy - 5.2f, 1.4f, 8.4f, sec, ox, oy, u)
                val bladeX = if (flip) hx - 2.8f else hx + 1.0f
                px(bladeX, hy - 5.4f, 3.0f, 3.0f, main, ox, oy, u)
                px(bladeX + (if (flip) 0f else 1.9f), hy - 5.2f, 1.1f, 2.6f, acc, ox, oy, u)
            }
            WeaponStyle.PICKAXE -> {
                px(hx, hy - 5.2f, 1.4f, 8.4f, sec, ox, oy, u)
                px(hx - 2.4f, hy - 5.4f, 6.0f, 1.7f, main, ox, oy, u)
                px(hx - 3.0f, hy - 4.4f, 1.5f, 1.7f, acc, ox, oy, u)
                px(hx + 2.8f, hy - 4.4f, 1.5f, 1.7f, acc, ox, oy, u)
            }
            WeaponStyle.BAT -> {
                px(hx, hy - 6.8f, 1.7f, 8.5f, main, ox, oy, u)
                px(hx, hy + 0.5f, 1.7f, 2.0f, acc, ox, oy, u)
            }
            WeaponStyle.KNIFE -> {
                px(hx, hy - 3.8f, 1.3f, 4.2f, acc, ox, oy, u)
                px(hx - 0.3f, hy, 1.9f, 2.0f, sec, ox, oy, u)
            }
            WeaponStyle.PISTOL -> {
                val gx = if (flip) hx - 3.6f else hx
                px(gx, hy - 1.3f, 4.4f, 1.9f, main, ox, oy, u)
                px(if (flip) hx - 1f else hx, hy + 0.2f, 1.6f, 2.3f, sec, ox, oy, u)
                px(if (flip) hx - 3.6f else hx + 3.4f, hy - 1.1f, 1.0f, 1.0f, acc, ox, oy, u)
                if (animState == AnimState.RELOAD) {
                    px(if (flip) hx - 1.0f else hx + 0.2f, hy + 2.5f + abs(reloadTilt) * 1.1f, 1.3f, 2.2f, Color(0xFF9AA3B2), ox, oy, u)
                }
                if (showFlash) drawMuzzleFlash(if (flip) gx - 3.2f else gx + 4.4f, hy - 1.6f, ox, oy, u, 2.8f)
            }
            WeaponStyle.SHOTGUN -> {
                val gx = if (flip) hx - 6.4f else hx - 1.0f
                px(gx, hy - 1.4f, 7.6f, 2.0f, main, ox, oy, u)
                px(if (flip) gx + 4.6f else gx, hy - 0.4f, 3.0f, 2.2f, sec, ox, oy, u)
                px(if (flip) gx else gx + 6.5f, hy - 1.4f, 1.3f, 1.3f, acc, ox, oy, u)
                if (animState == AnimState.RELOAD) {
                    px(gx + 3.2f, hy + 1.4f + abs(reloadTilt), 1.4f, 1.2f, Color(0xFFD9383A), ox, oy, u)
                }
                if (showFlash) drawMuzzleFlash(if (flip) gx - 5.2f else gx + 7.6f, hy - 2.4f, ox, oy, u, 4.8f)
            }
            WeaponStyle.RIFLE -> {
                val gx = if (flip) hx - 7.4f else hx - 1.2f
                px(gx, hy - 1.6f, 8.8f, 2.1f, main, ox, oy, u)
                val magDrop = if (animState == AnimState.RELOAD) 2.4f + abs(reloadTilt) else 0f
                px(gx + 3.2f, hy + 0.4f + magDrop, 1.7f, 2.6f, acc, ox, oy, u)
                px(if (flip) gx else gx + 7.6f, hy - 1.2f, 1.3f, 1.3f, Color(0xFFF0A53B), ox, oy, u)
                if (showFlash) drawMuzzleFlash(if (flip) gx - 4.0f else gx + 8.8f, hy - 2.0f, ox, oy, u, 3.6f)
            }
            WeaponStyle.NONE -> Unit
        }
    }

    private fun DrawScope.drawMuzzleFlash(x: Float, y: Float, ox: Float, oy: Float, u: Float, sz: Float) {
        px(x, y, sz, sz * 0.72f, Color(0xFFFF8C24), ox, oy, u)
        px(x + sz * 0.22f, y + sz * 0.14f, sz * 0.56f, sz * 0.44f, Color(0xFFFFF0A6), ox, oy, u)
        px(x + sz * 0.35f, y - sz * 0.28f, sz * 0.3f, sz * 1.28f, Color(0xFFFFD86B), ox, oy, u)
    }

    /**
     * Pure pixel-art zombies (zero circles/ovals) with tattered outlines & glowing eyes.
     */
    fun DrawScope.drawZombie(
        type: ZombieType,
        direction: Direction,
        animTime: Float,
        topLeft: Offset,
        boxSize: Size,
        hurtFlash: Boolean = false
    ) {
        val unit = minOf(boxSize.width / 24f, boxSize.height / 32f) * when (type) {
            ZombieType.BRUTE -> 1.20f
            ZombieType.RUNNER -> 0.94f
            else -> 1f
        }
        val ox = topLeft.x + (boxSize.width - 24f * unit) * 0.5f
        val oy = topLeft.y + (boxSize.height - 32f * unit) * 0.5f
        val bob = sin(animTime * (if (type == ZombieType.RUNNER) 14f else 6.2f)) * 1.15f

        val outline = Color(0xFF0A0D0E)
        val skin = when {
            hurtFlash -> Color(0xFFFFE5E5)
            type == ZombieType.SHAMBLER -> Color(0xFF7B9971)
            type == ZombieType.RUNNER -> Color(0xFF8AA87E)
            type == ZombieType.BRUTE -> Color(0xFF567364)
            else -> Color(0xFF4F5D75)
        }
        val clothes = when (type) {
            ZombieType.SHAMBLER -> Color(0xFF4E5461)
            ZombieType.RUNNER -> Color(0xFF7A3A3D)
            ZombieType.BRUTE -> Color(0xFF3A4237)
            ZombieType.STALKER -> Color(0xFF221E2E)
        }
        val eyeGlow = when (type) {
            ZombieType.STALKER -> Color(0xFFFF5A5C)
            ZombieType.BRUTE -> Color(0xFFF0A53B)
            ZombieType.RUNNER -> Color(0xFFFFD86B)
            else -> Color(0xFF9EE670)
        }

        // Pixel stepped shadow
        px(5f, 27.6f, 14f, 2.8f, Color(0x55000000), ox, oy, unit)

        val lWave = sin(animTime * 8.5f) * 1.9f
        px(7.4f, 21f + bob, 3.8f, 6.8f + lWave * 0.25f, Color(0xFF2E333B), ox, oy, unit)
        px(12.8f, 21f + bob, 3.8f, 6.8f - lWave * 0.25f, Color(0xFF252A30), ox, oy, unit)

        val tw = if (type == ZombieType.BRUTE) 13.4f else 10.6f
        val tx = 12f - tw * 0.5f
        px(tx - 0.6f, 12.4f + bob, tw + 1.2f, 9.6f, outline, ox, oy, unit)
        px(tx, 13f + bob, tw, 8.4f, clothes, ox, oy, unit)
        // Tattered blood/moss stains on torso
        px(tx + 2f, 16f + bob, 2.4f, 2.4f, Color(0xFF6E2226), ox, oy, unit)

        val reach = if (direction == Direction.LEFT) -2.8f else if (direction == Direction.RIGHT) 2.8f else 0f
        px(tx - 2.8f + reach * 0.35f, 14f + bob, 3.1f, 6.2f, outline, ox, oy, unit)
        px(tx - 2.4f + reach * 0.35f, 14.4f + bob, 2.3f, 5.4f, skin, ox, oy, unit)
        px(tx + tw - 0.3f + reach * 0.35f, 14f + bob, 3.1f, 6.2f, outline, ox, oy, unit)
        px(tx + tw + 0.1f + reach * 0.35f, 14.4f + bob, 2.3f, 5.4f, skin, ox, oy, unit)

        px(6.6f, 3.6f + bob, 10.8f, 9.6f, outline, ox, oy, unit)
        px(7.2f, 4.2f + bob, 9.6f, 8.4f, skin, ox, oy, unit)
        if (direction != Direction.BACK) {
            val eyeY = 7.7f + bob
            if (direction == Direction.FRONT) {
                px(8.7f, eyeY, 2.1f, 1.9f, eyeGlow, ox, oy, unit)
                px(13.2f, eyeY, 2.1f, 1.9f, eyeGlow, ox, oy, unit)
                px(10.0f, 10.4f + bob, 4.0f, 1.0f, Color(0xFF28181A), ox, oy, unit)
            } else if (direction == Direction.LEFT) {
                px(8.2f, eyeY, 2.1f, 1.9f, eyeGlow, ox, oy, unit)
            } else {
                px(13.7f, eyeY, 2.1f, 1.9f, eyeGlow, ox, oy, unit)
            }
        }
    }

    /**
     * Bespoke pure pixel-art icon painter for EVERY item in ItemCatalog.
     */
    fun DrawScope.drawItemIcon(itemId: String, topLeft: Offset = Offset.Zero, boxSize: Size = size) {
        val item = ItemCatalog.get(itemId) ?: return
        val u = minOf(boxSize.width, boxSize.height) / 16f
        val ox = topLeft.x + (boxSize.width - 16f * u) * 0.5f
        val oy = topLeft.y + (boxSize.height - 16f * u) * 0.5f
        val main = Color(item.primaryColor)
        val sec = Color(item.secondaryColor)
        val acc = Color(item.accentColor)
        val outline = Color(0xFF0A0D12)

        when {
            itemId == "wood" -> {
                px(1f, 5f, 14f, 6f, outline, ox, oy, u)
                px(2f, 6f, 12f, 4f, main, ox, oy, u)
                px(2f, 7f, 10f, 1.2f, sec, ox, oy, u)
                px(12f, 6f, 2f, 4f, acc, ox, oy, u)
                px(3f, 3f, 10f, 4f, outline, ox, oy, u)
                px(4f, 4f, 8f, 2.5f, main, ox, oy, u)
            }
            itemId == "stone" -> {
                px(2f, 6f, 12f, 7f, outline, ox, oy, u)
                px(3f, 5f, 10f, 7f, main, ox, oy, u)
                px(4f, 6f, 5f, 3f, acc, ox, oy, u)
                px(9f, 9f, 4f, 3f, sec, ox, oy, u)
            }
            itemId == "metal" -> {
                px(2f, 4f, 12f, 8f, outline, ox, oy, u)
                px(3f, 5f, 10f, 6f, main, ox, oy, u)
                px(4f, 6f, 8f, 1.5f, acc, ox, oy, u)
                px(4f, 9.5f, 8f, 1.2f, sec, ox, oy, u)
            }
            itemId == "cloth" -> {
                px(2f, 4f, 12f, 9f, outline, ox, oy, u)
                px(3f, 5f, 10f, 7f, main, ox, oy, u)
                px(3f, 8f, 10f, 1.2f, sec, ox, oy, u)
                px(6f, 5f, 2f, 7f, acc, ox, oy, u)
            }
            itemId == "scrap" -> {
                px(3f, 3f, 10f, 10f, outline, ox, oy, u)
                px(4f, 4f, 8f, 8f, main, ox, oy, u)
                px(6f, 6f, 4f, 4f, sec, ox, oy, u)
                px(7f, 2f, 2f, 12f, main, ox, oy, u)
                px(2f, 7f, 12f, 2f, main, ox, oy, u)
                px(6.5f, 6.5f, 3f, 3f, acc, ox, oy, u)
            }
            itemId == "ammo_box" -> {
                px(2f, 4f, 12f, 9f, outline, ox, oy, u)
                px(3f, 5f, 10f, 7f, main, ox, oy, u)
                px(3f, 5f, 10f, 2f, sec, ox, oy, u)
                px(5f, 8f, 6f, 2.2f, acc, ox, oy, u)
            }
            itemId == "gold_relic" -> {
                px(4f, 2f, 8f, 12f, outline, ox, oy, u)
                px(5f, 3f, 6f, 10f, main, ox, oy, u)
                px(6f, 4f, 4f, 4f, acc, ox, oy, u)
                px(6f, 9f, 4f, 3f, sec, ox, oy, u)
            }
            itemId == "berries" -> {
                px(4f, 6f, 4f, 4f, main, ox, oy, u)
                px(8f, 7f, 4f, 4f, main, ox, oy, u)
                px(6f, 9f, 4f, 4f, main, ox, oy, u)
                px(5f, 7f, 1.5f, 1.5f, acc, ox, oy, u)
                px(9f, 8f, 1.5f, 1.5f, acc, ox, oy, u)
                px(5f, 3f, 6f, 3f, sec, ox, oy, u)
            }
            itemId == "canned_food" -> {
                px(4f, 3f, 8f, 10f, outline, ox, oy, u)
                px(5f, 4f, 6f, 8f, main, ox, oy, u)
                px(4.5f, 3.5f, 7f, 1.8f, sec, ox, oy, u)
                px(4.5f, 11f, 7f, 1.8f, sec, ox, oy, u)
                px(5.5f, 6.5f, 5f, 3f, acc, ox, oy, u)
            }
            itemId == "water_bottle" -> {
                px(6f, 2f, 4f, 2f, sec, ox, oy, u)
                px(4f, 4f, 8f, 10f, outline, ox, oy, u)
                px(5f, 5f, 6f, 8f, main, ox, oy, u)
                px(5.5f, 6f, 2f, 5f, acc, ox, oy, u)
            }
            itemId == "bandage" -> {
                px(2f, 5f, 12f, 6f, outline, ox, oy, u)
                px(3f, 6f, 10f, 4f, main, ox, oy, u)
                px(7f, 6.4f, 2f, 3.2f, acc, ox, oy, u)
                px(6.4f, 7.2f, 3.2f, 1.6f, acc, ox, oy, u)
            }
            itemId == "medkit" -> {
                px(2f, 4f, 12f, 10f, outline, ox, oy, u)
                px(3f, 5f, 10f, 8f, main, ox, oy, u)
                px(6f, 2.5f, 4f, 2f, sec, ox, oy, u)
                px(7f, 6.5f, 2f, 5f, acc, ox, oy, u)
                px(5.5f, 8f, 5f, 2f, acc, ox, oy, u)
            }
            item.weaponStyle == WeaponStyle.AXE -> {
                px(6.5f, 3f, 2.6f, 11f, sec, ox, oy, u)
                px(4f, 2.5f, 7.5f, 5f, outline, ox, oy, u)
                px(4.8f, 3.2f, 6f, 3.6f, main, ox, oy, u)
                px(3.8f, 3.2f, 1.5f, 3.6f, acc, ox, oy, u)
            }
            item.weaponStyle == WeaponStyle.PICKAXE -> {
                px(7f, 4f, 2f, 10f, sec, ox, oy, u)
                px(2.5f, 3f, 11f, 2.6f, main, ox, oy, u)
                px(2f, 4.5f, 2.2f, 2.2f, acc, ox, oy, u)
                px(11.8f, 4.5f, 2.2f, 2.2f, acc, ox, oy, u)
            }
            item.weaponStyle == WeaponStyle.BAT -> {
                px(6.8f, 2f, 2.8f, 11.5f, main, ox, oy, u)
                px(6.8f, 10.5f, 2.8f, 3f, acc, ox, oy, u)
                px(6.2f, 13f, 4f, 1.4f, sec, ox, oy, u)
            }
            item.weaponStyle == WeaponStyle.KNIFE -> {
                px(7f, 2f, 2.4f, 8f, acc, ox, oy, u)
                px(5f, 9.5f, 6f, 1.5f, main, ox, oy, u)
                px(7f, 10.8f, 2.2f, 3.5f, sec, ox, oy, u)
            }
            item.weaponStyle == WeaponStyle.PISTOL -> {
                px(2.5f, 4.5f, 11f, 4f, outline, ox, oy, u)
                px(3f, 5f, 10f, 3f, main, ox, oy, u)
                px(4f, 8f, 3.5f, 4.5f, sec, ox, oy, u)
                px(11f, 5.2f, 2f, 1.5f, acc, ox, oy, u)
            }
            item.weaponStyle == WeaponStyle.SHOTGUN -> {
                px(1.5f, 5.5f, 13f, 3.2f, main, ox, oy, u)
                px(2f, 7.5f, 5f, 2.8f, sec, ox, oy, u)
                px(12.2f, 5.5f, 2.4f, 1.8f, acc, ox, oy, u)
            }
            item.weaponStyle == WeaponStyle.RIFLE -> {
                px(1f, 5f, 14f, 3.5f, main, ox, oy, u)
                px(6f, 8.2f, 2.4f, 4.2f, acc, ox, oy, u)
                px(2f, 7.5f, 3.5f, 3f, sec, ox, oy, u)
                px(6f, 3.8f, 3f, 1.5f, acc, ox, oy, u)
            }
            itemId.startsWith("hat_") || itemId.startsWith("helm_") -> {
                px(2f, 5f, 12f, 7f, outline, ox, oy, u)
                px(3f, 4f, 10f, 7f, main, ox, oy, u)
                px(2f, 9f, 12f, 2.4f, sec, ox, oy, u)
                px(5f, 5.5f, 6f, 2f, acc, ox, oy, u)
            }
            itemId.startsWith("mask_") -> {
                px(2.5f, 4.5f, 11f, 8f, outline, ox, oy, u)
                px(3.5f, 5.5f, 9f, 6f, main, ox, oy, u)
                px(4.5f, 6.5f, 3f, 2.2f, acc, ox, oy, u)
                px(8.5f, 6.5f, 3f, 2.2f, acc, ox, oy, u)
                px(6.5f, 9.5f, 3f, 2f, sec, ox, oy, u)
            }
            itemId.startsWith("shirt_") || itemId.startsWith("jacket_") || itemId.startsWith("armor_") -> {
                px(2f, 3f, 12f, 10f, outline, ox, oy, u)
                px(3f, 4f, 10f, 8.5f, main, ox, oy, u)
                px(1.5f, 4f, 2.5f, 5.5f, sec, ox, oy, u)
                px(12f, 4f, 2.5f, 5.5f, sec, ox, oy, u)
                px(6f, 4f, 4f, 2f, acc, ox, oy, u)
                px(5f, 7f, 6f, 1.5f, acc, ox, oy, u)
            }
            itemId.startsWith("pants_") -> {
                px(3.5f, 2.5f, 9f, 11f, outline, ox, oy, u)
                px(4.5f, 3.2f, 7f, 3.5f, main, ox, oy, u)
                px(4.5f, 6.7f, 3f, 6f, main, ox, oy, u)
                px(8.5f, 6.7f, 3f, 6f, sec, ox, oy, u)
                px(4.5f, 8f, 3f, 1.2f, acc, ox, oy, u)
            }
            itemId.startsWith("shoes_") -> {
                px(2.5f, 7f, 11f, 5.5f, outline, ox, oy, u)
                px(3.5f, 4.5f, 5f, 7f, main, ox, oy, u)
                px(3.5f, 8f, 9f, 3.5f, main, ox, oy, u)
                px(3.5f, 10.5f, 9f, 1.5f, sec, ox, oy, u)
            }
            itemId.startsWith("pack_") -> {
                px(3f, 2.5f, 10f, 11.5f, outline, ox, oy, u)
                px(4f, 3.5f, 8f, 9.5f, main, ox, oy, u)
                px(4.5f, 7f, 7f, 4f, sec, ox, oy, u)
                if (itemId == "pack_medic") {
                    px(7f, 4.2f, 2f, 5f, acc, ox, oy, u)
                    px(5.5f, 5.7f, 5f, 2f, acc, ox, oy, u)
                } else {
                    px(7f, 5.2f, 2f, 2f, acc, ox, oy, u)
                }
            }
            itemId.startsWith("acc_") -> {
                px(4f, 3f, 8f, 10f, outline, ox, oy, u)
                px(5f, 4f, 6f, 8f, main, ox, oy, u)
                px(6f, 6f, 4f, 4f, acc, ox, oy, u)
            }
            itemId.startsWith("base_") -> {
                px(2f, 2f, 12f, 12f, outline, ox, oy, u)
                px(3f, 3f, 10f, 10f, main, ox, oy, u)
                px(3f, 6f, 10f, 1.5f, sec, ox, oy, u)
                px(3f, 10f, 10f, 1.5f, sec, ox, oy, u)
                if (itemId.contains("window") || itemId.contains("campfire") || itemId.contains("torch") || itemId.contains("door")) {
                    px(5.5f, 4.5f, 5f, 6.5f, acc, ox, oy, u)
                }
            }
            else -> {
                px(3f, 3f, 10f, 10f, main, ox, oy, u)
                px(5f, 5f, 6f, 6f, acc, ox, oy, u)
            }
        }
    }
}
