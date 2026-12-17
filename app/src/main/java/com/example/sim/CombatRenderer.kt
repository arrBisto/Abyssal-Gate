package com.example.sim

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.AuraId
import com.example.data.GameConstants
import com.example.data.GameSettings
import com.example.data.HeroId
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

class CombatAssetBank(context: Context) {
    private val res = context.resources

    val cinzelTypeface: Typeface = ResourcesCompat.getFont(context, R.font.cinzel_decorative)
        ?: Typeface.DEFAULT_BOLD

    val stoneTile: ImageBitmap = loadBmp(R.drawable.img_arena_stone_ground_1797476529458)

    val heroSprites: Map<HeroId, Triple<ImageBitmap, ImageBitmap, ImageBitmap>> = mapOf(
        HeroId.INFERNO_MAGE to Triple(
            loadBmp(R.drawable.sprite_mage_front),
            loadBmp(R.drawable.sprite_mage_side),
            loadBmp(R.drawable.sprite_mage_back),
        ),
        HeroId.SCYTHE_MAIDEN to Triple(
            loadBmp(R.drawable.sprite_maiden_front),
            loadBmp(R.drawable.sprite_maiden_side),
            loadBmp(R.drawable.sprite_maiden_back),
        ),
        HeroId.TOMMY_GUNNER to Triple(
            loadBmp(R.drawable.sprite_gunner_front),
            loadBmp(R.drawable.sprite_gunner_side),
            loadBmp(R.drawable.sprite_gunner_back),
        ),
    )

    val malakorFront: ImageBitmap = loadBmp(R.drawable.sprite_malakor_front)
    val arachneFront: ImageBitmap = loadBmp(R.drawable.sprite_arachne_front)

    private fun loadBmp(id: Int): ImageBitmap {
        val opts = BitmapFactory.Options().apply { inPreferredConfig = Bitmap.Config.ARGB_8888 }
        return BitmapFactory.decodeResource(res, id, opts).asImageBitmap()
    }
}

private data class ArenaThemePalette(
    val outerAbyssColor: Color,
    val stoneTint: Color,
    val moonWash: Color,
    val trimGold: Color,
    val brazierCore: Color,
    val brazierGlow: Color,
)

private data class DrawableUnit(
    val ySort: Float,
    val isPlayer: Boolean,
    val enemy: EnemyEntity? = null,
)

class CombatRenderer(private val assets: CombatAssetBank) {
    companion object {
        // Closer heroic 2.5D camera zoom so characters, monsters, stones, and VFX fill the screen like AAA ARPGs
        const val CAMERA_ZOOM = 1.52f
        const val FLOOR_TILE_PX = 360f
    }

    private val ySortedBuffer = ArrayList<DrawableUnit>(210)

    private val dmgTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = assets.cinzelTypeface
        textAlign = Paint.Align.CENTER
        style = Paint.Style.FILL
    }
    private val dmgStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = assets.cinzelTypeface
        textAlign = Paint.Align.CENTER
        style = Paint.Style.STROKE
        strokeJoin = Paint.Join.ROUND
        color = android.graphics.Color.BLACK
    }

    private fun themeFor(template: GateTemplate, affix: GateAffix): ArenaThemePalette {
        val base = when (template) {
            GateTemplate.OSSUARY_CROSS -> ArenaThemePalette(
                outerAbyssColor = Color(0xFF151E2E),
                stoneTint = Color(0xFF9BB4D4),
                moonWash = Color(0xFF284266),
                trimGold = GameConstants.AntiqueGold,
                brazierCore = Color(0xFFFFB830),
                brazierGlow = Color(0xFFFF6A1A),
            )
            GateTemplate.SUNKEN_CHAPEL -> ArenaThemePalette(
                outerAbyssColor = Color(0xFF102124),
                stoneTint = Color(0xFF7FBCA8),
                moonWash = Color(0xFF1C4646),
                trimGold = Color(0xFF8FB8A4),
                brazierCore = Color(0xFF66FFB2),
                brazierGlow = GameConstants.NecroticGreen,
            )
            GateTemplate.BLOOD_COURT -> ArenaThemePalette(
                outerAbyssColor = Color(0xFF22111D),
                stoneTint = Color(0xFFC68A9A),
                moonWash = Color(0xFF4D1A2B),
                trimGold = GameConstants.AntiqueGold,
                brazierCore = Color(0xFFFF5566),
                brazierGlow = GameConstants.Crimson,
            )
            GateTemplate.GRAVEYARD_RING -> ArenaThemePalette(
                outerAbyssColor = Color(0xFF17132C),
                stoneTint = Color(0xFFA795D8),
                moonWash = Color(0xFF33265C),
                trimGold = GameConstants.AntiqueGold,
                brazierCore = Color(0xFFD578FF),
                brazierGlow = GameConstants.ArcaneViolet,
            )
            GateTemplate.RUINED_NAVE -> ArenaThemePalette(
                outerAbyssColor = Color(0xFF1F1815),
                stoneTint = Color(0xFFC29C84),
                moonWash = Color(0xFF472C20),
                trimGold = Color(0xFFD49A4A),
                brazierCore = Color(0xFFFFC145),
                brazierGlow = Color(0xFFFF5522),
            )
        }
        return if (affix == GateAffix.BLOOD_MOON) {
            base.copy(
                outerAbyssColor = Color(0xFF240E18),
                moonWash = Color(0xFF5A1628),
                brazierGlow = GameConstants.Crimson,
            )
        } else base
    }

    fun render(
        scope: DrawScope,
        sim: AbyssalSimEngine,
        equippedAura: AuraId?,
        settings: GameSettings,
        animTime: Float,
    ) = with(scope) {
        val w = size.width
        val h = size.height
        val theme = themeFor(sim.template, sim.affix)

        // Screen shake scaled by user setting
        val shakeMag = sim.shakeTrauma * sim.shakeTrauma * 16f * settings.shakeIntensity
        val shakeX = if (shakeMag > 0.2f) sin(animTime * 68f) * shakeMag else 0f
        val shakeY = if (shakeMag > 0.2f) cos(animTime * 83f) * shakeMag else 0f

        val camOffsetX = w * 0.5f - sim.camX + shakeX
        val camOffsetY = h * 0.5f - sim.camY + shakeY
        val visHalfW = (w * 0.5f) / CAMERA_ZOOM + 160f
        val visHalfH = (h * 0.5f) / CAMERA_ZOOM + 160f

        fun toScreen(wx: Float, wy: Float, wz: Float = 0f): Offset =
            Offset(wx + camOffsetX, wy + camOffsetY - wz)

        // 0. Moonlit Twilight Backdrop (never solid pitch-black void)
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(theme.moonWash, theme.outerAbyssColor),
                center = Offset(w * 0.5f, h * 0.35f),
                radius = maxOf(w, h) * 0.85f,
            ),
        )

        // Zoomed 2.5D World Pass
        withTransform({
            scale(CAMERA_ZOOM, CAMERA_ZOOM, pivot = Offset(w * 0.5f, h * 0.5f))
        }) {
            // 1. Textured 2.5D Stone Flagstone Courtyard + Theme Trim + Perimeter Fence & Fire Braziers
            drawThemedCourtyard(sim, theme, camOffsetX, camOffsetY, w, h, visHalfW, visHalfH, animTime)

            // 2. Sculpted Gothic Pillars / Tombstones / Obstacles & Portal
            for (ob in sim.obstacles) {
                val sc = toScreen(ob.x, ob.y)
                if (sc.x < w * 0.5f - visHalfW || sc.x > w * 0.5f + visHalfW ||
                    sc.y < h * 0.5f - visHalfH || sc.y > h * 0.5f + visHalfH
                ) continue
                // Ground shadow
                drawOval(
                    color = Color.Black.copy(alpha = 0.56f),
                    topLeft = Offset(sc.x - ob.halfW * 1.12f, sc.y - ob.halfH * 0.65f + 12f),
                    size = Size(ob.halfW * 2.24f, ob.halfH * 1.5f),
                )
                // 2.5D Carved Stone Tomb/Buttress Pillar
                drawRect(
                    brush = Brush.verticalGradient(
                        listOf(Color(0xFF283344), Color(0xFF171E2A)),
                        startY = sc.y - ob.halfH - 26f,
                        endY = sc.y + ob.halfH,
                    ),
                    topLeft = Offset(sc.x - ob.halfW, sc.y - ob.halfH - 26f),
                    size = Size(ob.halfW * 2f, ob.halfH * 2f + 26f),
                )
                // Beveled Top Cap & Bronze Crest
                drawRect(
                    color = Color(0xFF344156),
                    topLeft = Offset(sc.x - ob.halfW + 3f, sc.y - ob.halfH - 23f),
                    size = Size(ob.halfW * 2f - 6f, ob.halfH * 1.6f),
                )
                drawRect(
                    color = theme.trimGold.copy(alpha = 0.72f),
                    topLeft = Offset(sc.x - ob.halfW, sc.y - ob.halfH - 26f),
                    size = Size(ob.halfW * 2f, ob.halfH * 2f),
                    style = Stroke(width = 2f),
                )
            }

            // Portal Gate when Quota Reached
            if (sim.portalOpen) {
                val pc = toScreen(sim.portalX, sim.portalY)
                val pulse = 0.86f + 0.14f * sin(animTime * 4.5f)
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(GameConstants.ManaCyan.copy(alpha = 0.85f), GameConstants.ArcaneViolet.copy(alpha = 0.55f), Color.Transparent),
                        center = pc,
                        radius = 78f * pulse,
                    ),
                    center = pc,
                    radius = 78f * pulse,
                    blendMode = BlendMode.Plus,
                )
                drawCircle(
                    color = GameConstants.AntiqueGold,
                    center = pc,
                    radius = 44f,
                    style = Stroke(width = 3.5f),
                )
            }

            // 3. Rotating Arcane Summoning Rune Circle beneath Player (like AAA combat screenshot!)
            drawPlayerRuneRing(sim, toScreen(sim.playerX, sim.playerY, 0f), equippedAura, animTime)

            // 4. Ground Hazards (Sigils, Vortexes, Rose Mines, Webs, Fire Trails)
            drawHazards(sim, ::toScreen, w, h, visHalfW, visHalfH, animTime)

            // 5. Crystalline Loot Drops (Faceted Soul Shards, Gold Coins, Heal Orbs)
            for (d in sim.drops) {
                if (!d.active) continue
                val sc = toScreen(d.x, d.y)
                if (sc.x < w * 0.5f - visHalfW || sc.x > w * 0.5f + visHalfW ||
                    sc.y < h * 0.5f - visHalfH || sc.y > h * 0.5f + visHalfH
                ) continue
                val bob = sin(animTime * 5f + d.x) * 3f
                val cy = sc.y + bob
                when (d.kind) {
                    DropKind.SOUL -> {
                        drawCircle(GameConstants.ManaCyan.copy(alpha = 0.28f), 14f, Offset(sc.x, cy), blendMode = BlendMode.Plus)
                        val gem = Path().apply {
                            moveTo(sc.x, cy - 8f)
                            lineTo(sc.x + 5.5f, cy)
                            lineTo(sc.x, cy + 8f)
                            lineTo(sc.x - 5.5f, cy)
                            close()
                        }
                        drawPath(gem, GameConstants.ManaCyan)
                        drawPath(gem, Color.White.copy(alpha = 0.7f), style = Stroke(1.1f))
                    }
                    DropKind.KOIN -> {
                        drawCircle(GameConstants.AntiqueGold.copy(alpha = 0.30f), 13f, Offset(sc.x, cy), blendMode = BlendMode.Plus)
                        drawCircle(GameConstants.AntiqueGold, 6.5f, Offset(sc.x, cy))
                        drawCircle(Color.White.copy(alpha = 0.75f), 2.5f, Offset(sc.x - 1.5f, cy - 1.5f))
                    }
                    DropKind.HEAL_ORB -> {
                        drawCircle(GameConstants.SuccessGreen.copy(alpha = 0.34f), 14f, Offset(sc.x, cy), blendMode = BlendMode.Plus)
                        drawCircle(GameConstants.SuccessGreen, 6.5f, Offset(sc.x, cy))
                        drawCircle(Color.White, 2.8f, Offset(sc.x, cy))
                    }
                }
            }

            // 6. Dash Afterimages
            for (a in sim.afterimages) {
                if (!a.active) continue
                val alpha = (1f - a.life / a.maxLife).coerceIn(0f, 1f) * 0.52f
                val sc = toScreen(a.x, a.y, a.z)
                drawOval(
                    color = a.color.copy(alpha = alpha),
                    topLeft = Offset(sc.x - 19f, sc.y - 74f),
                    size = Size(38f, 76f),
                    blendMode = BlendMode.Plus,
                )
            }

            // 7. Elliptical Ground Shadows for Player & Enemies
            val playerShadow = toScreen(sim.playerX, sim.playerY, 0f)
            val shadowScale = (1f - sim.playerZ / 220f).coerceIn(0.45f, 1f)
            drawOval(
                color = Color.Black.copy(alpha = 0.56f * shadowScale),
                topLeft = Offset(playerShadow.x - 26f * shadowScale, playerShadow.y - 9f * shadowScale),
                size = Size(52f * shadowScale, 18f * shadowScale),
            )
            for (e in sim.enemies) {
                if (!e.active) continue
                val es = toScreen(e.x, e.y, 0f)
                if (es.x < w * 0.5f - visHalfW || es.x > w * 0.5f + visHalfW ||
                    es.y < h * 0.5f - visHalfH || es.y > h * 0.5f + visHalfH
                ) continue
                val fScale = (1f - e.z / 160f).coerceIn(0.5f, 1f)
                drawOval(
                    color = Color.Black.copy(alpha = 0.52f * fScale),
                    topLeft = Offset(es.x - e.radius * fScale, es.y - e.radius * 0.36f * fScale),
                    size = Size(e.radius * 2f * fScale, e.radius * 0.72f * fScale),
                )
            }

            // 8. 2.5D Y-Sorted Entities (Hero + Rich Multi-Part Gothic Enemies + Bosses)
            ySortedBuffer.clear()
            ySortedBuffer.add(DrawableUnit(sim.playerY, isPlayer = true))
            for (e in sim.enemies) {
                if (!e.active) continue
                val sc = toScreen(e.x, e.y)
                if (sc.x < w * 0.5f - visHalfW || sc.x > w * 0.5f + visHalfW ||
                    sc.y < h * 0.5f - visHalfH || sc.y > h * 0.5f + visHalfH
                ) continue
                ySortedBuffer.add(DrawableUnit(e.y, isPlayer = false, enemy = e))
            }
            ySortedBuffer.sortBy { it.ySort }

            for (u in ySortedBuffer) {
                if (u.isPlayer) {
                    drawPlayer(sim, ::toScreen, animTime)
                } else {
                    u.enemy?.let { drawEnemy(it, ::toScreen, animTime) }
                }
            }

            // 9. Projectiles, Beams, Crescent Sweeps & Additive Bursts
            drawProjectilesAndBursts(sim, ::toScreen, w, h, visHalfW, visHalfH)

            // 10. Additive Sparks & Particles
            for (p in sim.particles) {
                if (!p.active) continue
                val sc = toScreen(p.x, p.y)
                val alpha = (1f - p.life / p.maxLife).coerceIn(0f, 1f)
                drawCircle(
                    color = p.color.copy(alpha = alpha),
                    radius = p.size,
                    center = sc,
                    blendMode = BlendMode.Plus,
                )
            }

            // 11. Pooled World-Space Floating Damage Numbers (crisp & zoomed with combat)
            if (settings.showDamageNumbers) {
                drawIntoCanvas { canvas ->
                    val nc = canvas.nativeCanvas
                    val textSizeBase = 18f * settings.damageNumberSize.scale
                    for (dn in sim.damageNumbers) {
                        if (!dn.active) continue
                        val sc = toScreen(dn.x, dn.y)
                        val alpha = ((1f - dn.life / dn.maxLife) * 255f).toInt().coerceIn(0, 255)
                        val sz = if (dn.isCrit) textSizeBase * 1.38f else textSizeBase
                        dmgStrokePaint.textSize = sz
                        dmgStrokePaint.strokeWidth = sz * 0.19f
                        dmgStrokePaint.alpha = alpha

                        dmgTextPaint.textSize = sz
                        dmgTextPaint.color = if (dn.isCrit) GameConstants.Crimson.toArgb() else android.graphics.Color.WHITE
                        dmgTextPaint.alpha = alpha

                        nc.drawText(dn.text, sc.x + 1.5f, sc.y + 2.5f, dmgStrokePaint)
                        nc.drawText(dn.text, sc.x, sc.y, dmgStrokePaint)
                        nc.drawText(dn.text, sc.x, sc.y, dmgTextPaint)
                    }
                }
            }
        }

        // 12. Subtle Edge Mist & Vignette outside zoom transform (never blacks out center!)
        val fogAlpha = if (sim.affix == GateAffix.BLACK_FOG) 0.62f else 0.34f
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(Color.Transparent, Color.Transparent, theme.outerAbyssColor.copy(alpha = fogAlpha)),
                center = Offset(w * 0.5f, h * 0.5f),
                radius = maxOf(w, h) * 0.70f,
            ),
        )
    }

    private fun DrawScope.drawThemedCourtyard(
        sim: AbyssalSimEngine,
        theme: ArenaThemePalette,
        camX: Float,
        camY: Float,
        w: Float,
        h: Float,
        visHalfW: Float,
        visHalfH: Float,
        animTime: Float,
    ) {
        val minWx = (-camX + w * 0.5f - visHalfW).coerceAtLeast(-AbyssalSimEngine.ARENA_HALF_W)
        val maxWx = (-camX + w * 0.5f + visHalfW).coerceAtMost(AbyssalSimEngine.ARENA_HALF_W)
        val minWy = (-camY + h * 0.5f - visHalfH).coerceAtLeast(-AbyssalSimEngine.ARENA_HALF_H)
        val maxWy = (-camY + h * 0.5f + visHalfH).coerceAtMost(AbyssalSimEngine.ARENA_HALF_H)

        val tile = FLOOR_TILE_PX
        val startX = floor(minWx / tile) * tile
        val startY = floor(minWy / tile) * tile
        val colorFilter = ColorFilter.tint(theme.stoneTint, BlendMode.Modulate)

        // Tiled painted gothic flagstones inside arena bounds
        var ty = startY
        while (ty < maxWy) {
            var tx = startX
            while (tx < maxWx) {
                val drawLeft = maxOf(tx, -AbyssalSimEngine.ARENA_HALF_W)
                val drawTop = maxOf(ty, -AbyssalSimEngine.ARENA_HALF_H)
                val drawRight = minOf(tx + tile, AbyssalSimEngine.ARENA_HALF_W)
                val drawBot = minOf(ty + tile, AbyssalSimEngine.ARENA_HALF_H)
                val dw = (drawRight - drawLeft).toInt()
                val dh = (drawBot - drawTop).toInt()
                if (dw > 0 && dh > 0) {
                    drawImage(
                        image = assets.stoneTile,
                        srcOffset = IntOffset(
                            ((drawLeft - tx) / tile * assets.stoneTile.width).toInt().coerceIn(0, assets.stoneTile.width - 1),
                            ((drawTop - ty) / tile * assets.stoneTile.height).toInt().coerceIn(0, assets.stoneTile.height - 1),
                        ),
                        srcSize = IntSize(
                            (dw / tile * assets.stoneTile.width).toInt().coerceAtLeast(1),
                            (dh / tile * assets.stoneTile.height).toInt().coerceAtLeast(1),
                        ),
                        dstOffset = IntOffset((drawLeft + camX).toInt(), (drawTop + camY).toInt()),
                        dstSize = IntSize(dw + 1, dh + 1),
                        colorFilter = colorFilter,
                    )
                }
                tx += tile
            }
            ty += tile
        }

        // Theme Centerpiece Architectural Ornament
        val center = Offset(camX, camY)
        when (sim.template) {
            GateTemplate.BLOOD_COURT -> {
                // Velvet crimson cathedral runner carpet
                drawRect(
                    brush = Brush.verticalGradient(listOf(Color(0x66781022), Color(0x88520A18), Color(0x66781022))),
                    topLeft = Offset(camX - 110f, -AbyssalSimEngine.ARENA_HALF_H + camY),
                    size = Size(220f, AbyssalSimEngine.ARENA_HALF_H * 2f),
                )
            }
            GateTemplate.GRAVEYARD_RING -> {
                drawCircle(
                    color = GameConstants.ArcaneViolet.copy(alpha = 0.25f),
                    radius = 290f,
                    center = center,
                    style = Stroke(width = 3f),
                )
            }
            GateTemplate.RUINED_NAVE -> {
                // Subtle glowing ember fissures around courtyard
                for (i in -2..2) {
                    drawLine(
                        color = theme.brazierGlow.copy(alpha = 0.24f),
                        start = Offset(camX + i * 210f, camY - 120f),
                        end = Offset(camX + i * 240f + 55f, camY + 110f),
                        strokeWidth = 2.5f,
                        blendMode = BlendMode.Plus,
                    )
                }
            }
            else -> {
                drawCircle(
                    color = theme.trimGold.copy(alpha = 0.16f),
                    radius = 210f,
                    center = center,
                    style = Stroke(width = 2f),
                )
            }
        }

        // Wrought-Iron & Stone Perimeter Courtyard Fence + Flickering Fire Braziers
        val left = -AbyssalSimEngine.ARENA_HALF_W + camX
        val top = -AbyssalSimEngine.ARENA_HALF_H + camY
        val arenaW = AbyssalSimEngine.ARENA_HALF_W * 2f
        val arenaH = AbyssalSimEngine.ARENA_HALF_H * 2f

        drawRect(
            color = Color(0xFF2B3548),
            topLeft = Offset(left - 12f, top - 12f),
            size = Size(arenaW + 24f, arenaH + 24f),
            style = Stroke(width = 16f),
        )
        drawRect(
            color = theme.trimGold.copy(alpha = 0.72f),
            topLeft = Offset(left, top),
            size = Size(arenaW, arenaH),
            style = Stroke(width = 3.2f),
        )

        // Glowing Fire Braziers placed at gothic perimeter intervals
        val flicker = 0.85f + 0.15f * sin(animTime * 11f)
        val brazierSpots = listOf(
            Offset(-650f, -680f), Offset(0f, -680f), Offset(650f, -680f),
            Offset(-650f, 680f), Offset(0f, 680f), Offset(650f, 680f),
            Offset(-1060f, -260f), Offset(-1060f, 260f),
            Offset(1060f, -260f), Offset(1060f, 260f),
        )
        for (b in brazierSpots) {
            val bs = Offset(b.x + camX, b.y + camY)
            if (bs.x < w * 0.5f - visHalfW - 180f || bs.x > w * 0.5f + visHalfW + 180f ||
                bs.y < h * 0.5f - visHalfH - 180f || bs.y > h * 0.5f + visHalfH + 180f
            ) continue
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(theme.brazierGlow.copy(alpha = 0.42f * flicker), Color.Transparent),
                    center = bs,
                    radius = 165f * flicker,
                ),
                center = bs,
                radius = 165f * flicker,
                blendMode = BlendMode.Plus,
            )
            drawCircle(Color(0xFF1F2633), 15f, bs)
            drawCircle(theme.brazierGlow, 10f * flicker, Offset(bs.x, bs.y - 3f), blendMode = BlendMode.Plus)
            drawCircle(theme.brazierCore, 5.5f * flicker, Offset(bs.x, bs.y - 5f), blendMode = BlendMode.Plus)
        }
    }

    private fun DrawScope.drawPlayerRuneRing(
        sim: AbyssalSimEngine,
        center: Offset,
        equippedAura: AuraId?,
        animTime: Float,
    ) {
        val ringCol = equippedAura?.primaryColor ?: sim.hero.accentColor
        val subCol = equippedAura?.secondaryColor ?: GameConstants.AntiqueGold
        val radius = 78f

        // Soft glowing magic circle cast onto the flagstones beneath hero
        drawCircle(
            brush = Brush.radialGradient(
                listOf(ringCol.copy(alpha = 0.22f), Color.Transparent),
                center = center,
                radius = radius * 1.25f,
            ),
            center = center,
            radius = radius * 1.25f,
            blendMode = BlendMode.Plus,
        )

        rotate(degrees = animTime * 22f, pivot = center) {
            drawCircle(
                color = ringCol.copy(alpha = 0.55f),
                center = center,
                radius = radius,
                style = Stroke(width = 2.0f),
                blendMode = BlendMode.Plus,
            )
            drawCircle(
                color = subCol.copy(alpha = 0.40f),
                center = center,
                radius = radius * 0.78f,
                style = Stroke(width = 1.2f),
            )
            for (k in 0 until 6) {
                val a = k * (PI / 3.0)
                val px = center.x + (cos(a) * radius).toFloat()
                val py = center.y + (sin(a) * radius).toFloat()
                drawCircle(subCol.copy(alpha = 0.8f), 3.2f, Offset(px, py), blendMode = BlendMode.Plus)
            }
        }
    }

    private fun DrawScope.drawPlayer(
        sim: AbyssalSimEngine,
        toScreen: (Float, Float, Float) -> Offset,
        animTime: Float,
    ) {
        val triple = assets.heroSprites[sim.hero] ?: return
        val bmp = when {
            sim.playerDirY < -0.35f -> triple.third
            sim.playerDirY > 0.35f -> triple.first
            else -> triple.second
        }
        val pos = toScreen(sim.playerX, sim.playerY, sim.playerZ)
        val bob = sin(animTime * 6f) * 2.5f
        val spriteH = 114
        val spriteW = ((bmp.width.toFloat() / bmp.height.toFloat()) * spriteH).toInt().coerceAtLeast(48)

        drawCircle(
            brush = Brush.radialGradient(
                listOf(sim.hero.accentColor.copy(alpha = 0.34f), Color.Transparent),
                center = Offset(pos.x, pos.y - spriteH * 0.5f + bob),
                radius = 62f,
            ),
            center = Offset(pos.x, pos.y - spriteH * 0.5f + bob),
            radius = 62f,
            blendMode = BlendMode.Plus,
        )

        drawImage(
            image = bmp,
            dstOffset = IntOffset((pos.x - spriteW / 2f).toInt(), (pos.y - spriteH + bob).toInt()),
            dstSize = IntSize(spriteW, spriteH),
            alpha = if (sim.playerIFrames > 0f && ((animTime * 20f).toInt() % 2 == 0)) 0.65f else 1f,
        )

        // Overhead compact Hero HP bar matching reference screenshot
        val hpFrac = (sim.hp / sim.stats.maxHp.coerceAtLeast(1.0)).toFloat().coerceIn(0f, 1f)
        val bw = 56f
        val barTop = pos.y - spriteH - 8f
        drawRect(Color.Black.copy(alpha = 0.72f), Offset(pos.x - bw / 2f, barTop), Size(bw, 5f))
        drawRect(GameConstants.SuccessGreen, Offset(pos.x - bw / 2f, barTop), Size(bw * hpFrac, 5f))
        drawRect(GameConstants.AntiqueGoldDark, Offset(pos.x - bw / 2f, barTop), Size(bw, 5f), style = Stroke(1f))
    }

    private fun DrawScope.drawEnemy(
        e: EnemyEntity,
        toScreen: (Float, Float, Float) -> Offset,
        animTime: Float,
    ) {
        val pos = toScreen(e.x, e.y, e.z)
        if (e.rank == EnemyRank.WARDEN_MALAKOR || e.rank == EnemyRank.WARDEN_ARACHNE) {
            val bmp = if (e.rank == EnemyRank.WARDEN_MALAKOR) assets.malakorFront else assets.arachneFront
            val hPx = 164
            val wPx = ((bmp.width.toFloat() / bmp.height.toFloat()) * hPx).toInt().coerceAtLeast(88)
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(GameConstants.Crimson.copy(alpha = 0.42f), Color.Transparent),
                    center = Offset(pos.x, pos.y - hPx * 0.5f),
                    radius = 96f,
                ),
                center = Offset(pos.x, pos.y - hPx * 0.5f),
                radius = 96f,
                blendMode = BlendMode.Plus,
            )
            drawImage(
                image = bmp,
                dstOffset = IntOffset((pos.x - wPx / 2f).toInt(), (pos.y - hPx).toInt()),
                dstSize = IntSize(wPx, hPx),
            )
            return
        }

        val flash = e.hitFlash > 0f
        val r = e.radius * 1.15f
        val bob = sin(e.animPhase) * 3f
        val walkSwing = cos(e.animPhase) * 4.5f
        val cy = pos.y - r * 1.1f + bob
        val dir = if (e.facingRight) 1f else -1f

        if (e.rank == EnemyRank.ELITE) {
            drawCircle(
                color = GameConstants.AntiqueGold.copy(alpha = 0.65f),
                center = Offset(pos.x, pos.y),
                radius = r * 1.45f,
                style = Stroke(width = 2.4f),
            )
        }

        when (e.family) {
            EnemyFamily.SKELETON -> {
                val bone = if (flash) Color.White else Color(0xFFDCD6C6)
                val armor = if (flash) Color.White else Color(0xFF394252)
                // Striding legs
                drawLine(bone, Offset(pos.x - 5f, cy + r * 0.45f), Offset(pos.x - 7f + walkSwing, pos.y - 2f), 3.2f)
                drawLine(bone, Offset(pos.x + 5f, cy + r * 0.45f), Offset(pos.x + 7f - walkSwing, pos.y - 2f), 3.2f)
                // Armored torso & shoulder pauldrons
                drawOval(armor, Offset(pos.x - r * 0.52f, cy - r * 0.08f), Size(r * 1.04f, r * 0.92f))
                drawOval(Color(0xFF6B778D), Offset(pos.x - r * 0.65f, cy - r * 0.14f), Size(r * 0.42f, r * 0.34f))
                drawOval(Color(0xFF6B778D), Offset(pos.x + r * 0.23f, cy - r * 0.14f), Size(r * 0.42f, r * 0.34f))
                // Rib lines
                drawLine(bone.copy(alpha = 0.7f), Offset(pos.x - r * 0.26f, cy + 2f), Offset(pos.x + r * 0.26f, cy + 2f), 1.6f)
                drawLine(bone.copy(alpha = 0.7f), Offset(pos.x - r * 0.22f, cy + 7f), Offset(pos.x + r * 0.22f, cy + 7f), 1.6f)
                // Skull + iron helm rim + crimson sockets
                drawCircle(bone, r * 0.46f, Offset(pos.x, cy - r * 0.46f))
                drawArc(armor, 185f, 170f, true, Offset(pos.x - r * 0.48f, cy - r * 0.94f), Size(r * 0.96f, r * 0.62f))
                drawCircle(GameConstants.Crimson, 2.4f, Offset(pos.x + dir * 2f - 3.8f, cy - r * 0.44f))
                drawCircle(GameConstants.Crimson, 2.4f, Offset(pos.x + dir * 2f + 3.8f, cy - r * 0.44f))
                // Steel broadsword
                drawLine(Color(0xFFC8D4E6), Offset(pos.x + dir * r * 0.48f, cy + 4f), Offset(pos.x + dir * r * 1.32f, cy - r * 0.72f), 3.4f, StrokeCap.Round)
            }
            EnemyFamily.IMP -> {
                val bodyCol = if (flash) Color.White else Color(0xFFA81C38)
                val wingCol = if (flash) Color.White else Color(0xFF561026)
                val flap = sin(animTime * 15f + e.id) * 9f
                val wings = Path().apply {
                    moveTo(pos.x, cy - 2f)
                    lineTo(pos.x - r * 1.45f, cy - r * 0.9f + flap)
                    lineTo(pos.x - r * 0.9f, cy + r * 0.25f)
                    close()
                    moveTo(pos.x, cy - 2f)
                    lineTo(pos.x + r * 1.45f, cy - r * 0.9f + flap)
                    lineTo(pos.x + r * 0.9f, cy + r * 0.25f)
                    close()
                }
                drawPath(wings, wingCol)
                drawPath(wings, GameConstants.Crimson.copy(alpha = 0.6f), style = Stroke(1.6f))
                drawOval(bodyCol, Offset(pos.x - r * 0.55f, cy - r * 0.35f), Size(r * 1.1f, r * 1.15f))
                // Curved horns
                drawLine(Color(0xFF1A0910), Offset(pos.x - 4f, cy - r * 0.45f), Offset(pos.x - 11f, cy - r * 1.05f), 3.5f, StrokeCap.Round)
                drawLine(Color(0xFF1A0910), Offset(pos.x + 4f, cy - r * 0.45f), Offset(pos.x + 11f, cy - r * 1.05f), 3.5f, StrokeCap.Round)
                drawCircle(GameConstants.StaminaAmber, 2.7f, Offset(pos.x - 4f, cy - r * 0.1f))
                drawCircle(GameConstants.StaminaAmber, 2.7f, Offset(pos.x + 4f, cy - r * 0.1f))
            }
            EnemyFamily.BAT -> {
                val batCol = if (flash) Color.White else Color(0xFF472566)
                val flap = sin(animTime * 20f + e.id) * 11f
                val wingPath = Path().apply {
                    moveTo(pos.x, cy)
                    quadraticTo(pos.x - r * 1.05f, cy - r * 1.1f + flap, pos.x - r * 1.75f, cy - 2f + flap * 0.5f)
                    lineTo(pos.x - r * 1.0f, cy + r * 0.45f)
                    lineTo(pos.x, cy + r * 0.25f)
                    lineTo(pos.x + r * 1.0f, cy + r * 0.45f)
                    lineTo(pos.x + r * 1.75f, cy - 2f + flap * 0.5f)
                    quadraticTo(pos.x + r * 1.05f, cy - r * 1.1f + flap, pos.x, cy)
                    close()
                }
                drawPath(wingPath, batCol)
                drawPath(wingPath, GameConstants.ArcaneViolet.copy(alpha = 0.7f), style = Stroke(1.4f))
                drawCircle(Color(0xFF28123D), r * 0.44f, Offset(pos.x, cy))
                drawCircle(GameConstants.HotMagenta, 2.6f, Offset(pos.x - 3.5f, cy - 2f))
                drawCircle(GameConstants.HotMagenta, 2.6f, Offset(pos.x + 3.5f, cy - 2f))
            }
            EnemyFamily.SPIDER -> {
                val spCol = if (flash) Color.White else Color(0xFF241536)
                for (leg in -1..1) {
                    val swing = sin(e.animPhase + leg * 1.3f) * 4.5f
                    // Articulated knees
                    val lx = pos.x - r * 0.75f
                    val rx = pos.x + r * 0.75f
                    val ky = cy - r * 0.35f + leg * 5f + swing
                    drawLine(GameConstants.ArcaneViolet, Offset(pos.x - 4f, cy), Offset(lx, ky), 2.5f)
                    drawLine(GameConstants.ArcaneViolet, Offset(lx, ky), Offset(pos.x - r * 1.38f, cy + leg * 9f + 6f), 2.2f)
                    drawLine(GameConstants.ArcaneViolet, Offset(pos.x + 4f, cy), Offset(rx, ky), 2.5f)
                    drawLine(GameConstants.ArcaneViolet, Offset(rx, ky), Offset(pos.x + r * 1.38f, cy + leg * 9f + 6f), 2.2f)
                }
                // Bulbous venom abdomen + head
                drawOval(spCol, Offset(pos.x - r * 0.72f, cy - r * 0.72f), Size(r * 1.44f, r * 1.05f))
                drawCircle(GameConstants.Crimson.copy(alpha = 0.85f), 4f, Offset(pos.x, cy - r * 0.25f))
                drawCircle(Color(0xFF150B21), r * 0.45f, Offset(pos.x, cy + r * 0.25f))
                drawCircle(GameConstants.Crimson, 2.2f, Offset(pos.x - 4f, cy + r * 0.32f))
                drawCircle(GameConstants.Crimson, 2.2f, Offset(pos.x + 4f, cy + r * 0.32f))
            }
            EnemyFamily.ABYSSAL_MONSTER -> {
                val hide = if (flash) Color.White else Color(0xFF23132B)
                val plate = if (flash) Color.White else Color(0xFF43214F)
                // Legs & heavy silhouette
                drawLine(hide, Offset(pos.x - 8f, cy + r * 0.5f), Offset(pos.x - 10f + walkSwing, pos.y), 6f)
                drawLine(hide, Offset(pos.x + 8f, cy + r * 0.5f), Offset(pos.x + 10f - walkSwing, pos.y), 6f)
                drawOval(hide, Offset(pos.x - r * 0.92f, cy - r * 0.65f), Size(r * 1.84f, r * 1.45f))
                drawOval(plate, Offset(pos.x - r * 0.98f, cy - r * 0.55f), Size(r * 0.68f, r * 0.52f))
                drawOval(plate, Offset(pos.x + r * 0.30f, cy - r * 0.55f), Size(r * 0.68f, r * 0.52f))
                drawOval(GameConstants.Crimson, Offset(pos.x - r * 0.92f, cy - r * 0.65f), Size(r * 1.84f, r * 1.45f), style = Stroke(2.0f))
                // Great curved ivory horns
                drawLine(GameConstants.Bone, Offset(pos.x - r * 0.38f, cy - r * 0.62f), Offset(pos.x - r * 0.92f, cy - r * 1.38f), 4.5f, StrokeCap.Round)
                drawLine(GameConstants.Bone, Offset(pos.x + r * 0.38f, cy - r * 0.62f), Offset(pos.x + r * 0.92f, cy - r * 1.38f), 4.5f, StrokeCap.Round)
                // Glowing necrotic eyes + rune scar
                drawCircle(GameConstants.NecroticGreen, 3.6f, Offset(pos.x - 6f, cy - r * 0.25f))
                drawCircle(GameConstants.NecroticGreen, 3.6f, Offset(pos.x + 6f, cy - r * 0.25f))
            }
        }

        if (e.hp < e.maxHp) {
            val frac = (e.hp / e.maxHp).toFloat().coerceIn(0f, 1f)
            val bw = r * 1.7f
            drawRect(Color.Black.copy(alpha = 0.72f), Offset(pos.x - bw / 2f, cy - r - 12f), Size(bw, 4f))
            drawRect(GameConstants.Crimson, Offset(pos.x - bw / 2f, cy - r - 12f), Size(bw * frac, 4f))
        }
    }

    private fun DrawScope.drawHazards(
        sim: AbyssalSimEngine,
        toScreen: (Float, Float, Float) -> Offset,
        w: Float,
        h: Float,
        visHalfW: Float,
        visHalfH: Float,
        animTime: Float,
    ) {
        for (hz in sim.hazards) {
            if (!hz.active) continue
            val sc = toScreen(hz.x, hz.y, 0f)
            if (sc.x < w * 0.5f - visHalfW - hz.radius || sc.x > w * 0.5f + visHalfW + hz.radius ||
                sc.y < h * 0.5f - visHalfH - hz.radius || sc.y > h * 0.5f + visHalfH + hz.radius
            ) continue

            when (hz.kind) {
                HazardKind.METEOR_SIGIL -> {
                    val prog = (hz.life / hz.maxLife).coerceIn(0f, 1f)
                    drawCircle(GameConstants.NecroticGreen.copy(alpha = 0.30f), hz.radius * prog, sc)
                    drawCircle(GameConstants.NecroticGreen, hz.radius, sc, style = Stroke(width = 2.5f))
                    val mPos = toScreen(hz.x, hz.y, hz.meteorHeight)
                    drawCircle(
                        brush = Brush.radialGradient(listOf(Color.White, GameConstants.NecroticGreen, Color.Transparent), center = mPos, radius = 44f),
                        center = mPos,
                        radius = 44f,
                        blendMode = BlendMode.Plus,
                    )
                }
                HazardKind.DEATH_VORTEX -> {
                    drawCircle(
                        brush = Brush.radialGradient(listOf(GameConstants.ArcaneViolet.copy(alpha = 0.48f), Color.Transparent), center = sc, radius = hz.radius),
                        center = sc,
                        radius = hz.radius,
                        blendMode = BlendMode.Plus,
                    )
                    drawCircle(GameConstants.HotMagenta.copy(alpha = 0.75f), hz.radius * (0.4f + 0.6f * ((animTime * 2f) % 1f)), sc, style = Stroke(width = 3f))
                }
                HazardKind.ROSE_MINE -> {
                    val armed = hz.life >= hz.armTime
                    drawCircle(if (armed) GameConstants.HotMagenta else GameConstants.BoneMuted, 12f, sc)
                    drawCircle(GameConstants.Crimson.copy(alpha = if (armed) 0.45f else 0.16f), hz.radius * 0.45f, sc, style = Stroke(1.6f))
                }
                HazardKind.FIRE_TRAIL -> {
                    val a = (1f - hz.life / hz.maxLife).coerceIn(0f, 1f)
                    drawCircle(GameConstants.NecroticGreen.copy(alpha = 0.34f * a), hz.radius * 0.65f, sc, blendMode = BlendMode.Plus)
                }
                HazardKind.BOSS_SLASH_WAVE -> {
                    drawCircle(GameConstants.Crimson.copy(alpha = 0.7f), hz.radius, sc, style = Stroke(width = 5f), blendMode = BlendMode.Plus)
                }
                HazardKind.BOSS_HELLFIRE_PILLAR, HazardKind.CURSED_GROUND_SIGIL -> {
                    val p = (hz.life / hz.maxLife).coerceIn(0f, 1f)
                    drawCircle(GameConstants.Crimson.copy(alpha = 0.30f), hz.radius * p, sc)
                    drawCircle(GameConstants.Crimson, hz.radius, sc, style = Stroke(width = 2.5f))
                }
                HazardKind.BOSS_VENOM_WEB -> {
                    drawCircle(GameConstants.ArcaneViolet.copy(alpha = 0.30f), hz.radius, sc)
                    drawCircle(GameConstants.HotMagenta.copy(alpha = 0.65f), hz.radius, sc, style = Stroke(width = 2f))
                }
                HazardKind.BOSS_EGG_SAC -> {
                    drawCircle(GameConstants.ArcaneViolet, hz.radius, sc)
                    drawCircle(GameConstants.HotMagenta, hz.radius * 0.55f, sc)
                }
            }
        }
    }

    private fun DrawScope.drawProjectilesAndBursts(
        sim: AbyssalSimEngine,
        toScreen: (Float, Float, Float) -> Offset,
        w: Float,
        h: Float,
        visHalfW: Float,
        visHalfH: Float,
    ) {
        for (p in sim.projectiles) {
            if (!p.active) continue
            val sc = toScreen(p.x, p.y, 18f)
            if (sc.x < w * 0.5f - visHalfW || sc.x > w * 0.5f + visHalfW ||
                sc.y < h * 0.5f - visHalfH || sc.y > h * 0.5f + visHalfH
            ) continue
            drawCircle(
                color = p.color.copy(alpha = 0.42f),
                radius = p.radius * 2.0f,
                center = sc,
                blendMode = BlendMode.Plus,
            )
            drawCircle(color = Color.White, radius = p.radius * 0.55f, center = sc)
            drawCircle(color = p.color, radius = p.radius, center = sc, style = Stroke(width = 2.2f))
        }

        for (b in sim.bursts) {
            if (!b.active) continue
            val t = (b.life / b.maxLife).coerceIn(0f, 1f)
            val alpha = (1f - t).coerceIn(0f, 1f)
            val sc = toScreen(b.x, b.y, 14f)
            when (b.kind) {
                VisualBurstKind.HELLFIRE_NOVA, VisualBurstKind.METEOR_EXPLOSION, VisualBurstKind.ABYSSAL_SLAM_RING -> {
                    drawCircle(
                        color = b.color.copy(alpha = alpha * 0.85f),
                        radius = b.radius * (0.25f + 0.75f * t),
                        center = sc,
                        style = Stroke(width = 9f * alpha),
                        blendMode = BlendMode.Plus,
                    )
                }
                VisualBurstKind.REAPER_CLEAVE_ARC -> {
                    val degStart = Math.toDegrees(b.angle.toDouble()).toFloat() - 60f
                    drawArc(
                        color = b.color.copy(alpha = alpha * 0.92f),
                        startAngle = degStart,
                        sweepAngle = 120f,
                        useCenter = false,
                        topLeft = Offset(sc.x - b.radius, sc.y - b.radius),
                        size = Size(b.radius * 2f, b.radius * 2f),
                        style = Stroke(width = 16f * alpha, cap = StrokeCap.Round),
                        blendMode = BlendMode.Plus,
                    )
                }
                VisualBurstKind.ABYSSAL_HARVEST_CROSS -> {
                    val r = b.radius * (0.5f + 0.5f * t)
                    drawLine(b.color.copy(alpha = alpha), Offset(sc.x - r, sc.y - r), Offset(sc.x + r, sc.y + r), strokeWidth = 18f * alpha, cap = StrokeCap.Round, blendMode = BlendMode.Plus)
                    drawLine(b.color.copy(alpha = alpha), Offset(sc.x + r, sc.y - r), Offset(sc.x - r, sc.y + r), strokeWidth = 18f * alpha, cap = StrokeCap.Round, blendMode = BlendMode.Plus)
                }
                VisualBurstKind.PHANTOM_CHAIN, VisualBurstKind.FLAME_BEAM, VisualBurstKind.SNIPE_LINE -> {
                    val end = toScreen(b.tx, b.ty, 14f)
                    val sw = if (b.kind == VisualBurstKind.FLAME_BEAM) 16f else 8f
                    drawLine(
                        color = b.color.copy(alpha = alpha),
                        start = sc,
                        end = end,
                        strokeWidth = sw * alpha,
                        cap = StrokeCap.Round,
                        blendMode = BlendMode.Plus,
                    )
                    drawLine(
                        color = Color.White.copy(alpha = alpha),
                        start = sc,
                        end = end,
                        strokeWidth = sw * 0.35f * alpha,
                        cap = StrokeCap.Round,
                    )
                }
            }
        }
    }
}
