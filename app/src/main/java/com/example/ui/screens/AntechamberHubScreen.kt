package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DoorFront
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocalAtm
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PersonSearch
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.ComputedStats
import com.example.data.GameSaveState
import com.example.ui.components.CurrencyPill
import com.example.ui.components.MuteControlButton
import com.example.ui.components.OrnateButton
import com.example.ui.components.WingedPortraitMedallion
import com.example.ui.components.formatCompact
import com.example.ui.theme.AbyssNavy
import com.example.ui.theme.AbyssalTypography
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.AntiqueGoldDark
import com.example.ui.theme.Bone
import com.example.ui.theme.BoneMuted
import com.example.ui.theme.CinzelDecorativeFamily
import com.example.ui.theme.HotMagenta
import com.example.ui.theme.ManaCyan
import com.example.ui.theme.NumericTextStyle
import com.example.ui.viewmodel.AppRoute
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class EmberSpec(val x: Float, val speed: Float, val phase: Float, val radius: Float, val isGold: Boolean)

@Composable
fun AntechamberHubScreen(
    save: GameSaveState,
    stats: ComputedStats,
    doorTeaser: String?,
    onNavigate: (AppRoute) -> Unit,
    onEnterNextGate: () -> Unit,
    onToggleMute: () -> Unit,
) {
    var revealed by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { revealed = true }

    val inf = rememberInfiniteTransition(label = "hub_drift")
    val cameraDrift by inf.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(11000, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "drift",
    )
    val emberProgress by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(11000, easing = LinearEasing), RepeatMode.Restart),
        label = "embers",
    )
    val pulseGlow by inf.animateFloat(
        initialValue = 0.50f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(2600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "glow",
    )
    val daisRotation by inf.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(22000, easing = LinearEasing), RepeatMode.Restart),
        label = "dais_spin",
    )

    val embers = remember {
        List(32) { idx ->
            EmberSpec(
                x = ((idx * 37 + 11) % 100) / 100f,
                speed = 0.55f + (idx % 5) * 0.24f,
                phase = (idx * 0.13f) % 1f,
                radius = 1.4f + (idx % 3) * 1.1f,
                isGold = idx % 3 != 1,
            )
        }
    }

    val hero = save.selectedHero

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AbyssNavy),
    ) {
        // Layer 1: Painterly Gothic Antechamber Cathedral Hall Artwork with Smooth Camera Sway
        Image(
            painter = painterResource(R.drawable.img_antechamber_hall_1797476508899),
            contentDescription = "Abyssal Gate Antechamber Cathedral",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = 1.07f
                    scaleY = 1.07f
                    translationX = cameraDrift * 16f
                },
        )

        // Subtle dark atmospheric depth wash so foreground bronze UI & hero pop cleanly
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            Color(0x66060912),
                            Color(0x33080C16),
                            Color(0x88070B14),
                        )
                    )
                ),
        )

        // Layer 2: Volumetric Rose-Window God-Rays + Drifting Candlelight Embers
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val driftPx = cameraDrift * 16f
            val roseCenter = Offset(w * 0.56f + driftPx * 0.4f, h * 0.18f)

            for (ray in -2..2) {
                val spread = ray * 0.14f
                val path = Path().apply {
                    moveTo(roseCenter.x + ray * 18f, roseCenter.y)
                    lineTo(w * (0.52f + spread) - w * 0.08f + driftPx, h)
                    lineTo(w * (0.52f + spread) + w * 0.08f + driftPx, h)
                    close()
                }
                drawPath(
                    path = path,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            AntiqueGold.copy(alpha = 0.08f * pulseGlow),
                            hero.accentColor.copy(alpha = 0.03f),
                            Color.Transparent,
                        ),
                    ),
                    blendMode = BlendMode.Plus,
                )
            }

            embers.forEach { e ->
                val yNorm = 1f - ((emberProgress * e.speed + e.phase) % 1f)
                val sway = sin((emberProgress * 2f * PI + e.phase * 10f).toDouble()).toFloat() * 14f
                val ex = e.x * w + sway + driftPx * 0.5f
                val ey = yNorm * h
                val col = if (e.isGold) AntiqueGold else hero.accentColor
                drawCircle(
                    color = col.copy(alpha = 0.25f * (1f - yNorm * 0.4f)),
                    radius = (e.radius * 2.4f).dp.toPx(),
                    center = Offset(ex, ey),
                    blendMode = BlendMode.Plus,
                )
                drawCircle(
                    color = col.copy(alpha = 0.72f * (1f - yNorm * 0.5f)),
                    radius = e.radius.dp.toPx(),
                    center = Offset(ex, ey),
                    blendMode = BlendMode.Plus,
                )
            }
        }

        // Layer 3: Sculpted Landscape Antechamber Interface (No noisy colored boundary boxes)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            // Top Bar: Crest Logo, Wrought-Iron Currency Tags, Mute
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = AbyssalTypography.displayLarge.copy(
                            fontSize = 32.sp,
                            lineHeight = 34.sp,
                            color = AntiqueGold,
                            shadow = Shadow(Color.Black, Offset(0f, 3f), 8f),
                        ),
                    )
                    Text(
                        text = stringResource(R.string.hub_subtitle),
                        style = AbyssalTypography.labelMedium.copy(
                            color = BoneMuted,
                            letterSpacing = 2.2.sp,
                        ),
                    )
                }
                Spacer(Modifier.weight(1f))
                CurrencyPill(label = "POWER", value = formatCompact(stats.powerScore), color = HotMagenta)
                Spacer(Modifier.width(6.dp))
                CurrencyPill(label = "GATE", value = "${save.highestGateCleared + 1}", color = AntiqueGold)
                Spacer(Modifier.width(6.dp))
                CurrencyPill(label = "LV", value = "${save.level}", color = Bone)
                Spacer(Modifier.width(6.dp))
                CurrencyPill(label = "SOULS", value = formatCompact(save.souls), color = ManaCyan)
                Spacer(Modifier.width(6.dp))
                CurrencyPill(label = "KOINS", value = "${formatCompact(save.koins)}K", color = AntiqueGold)
                Spacer(Modifier.width(4.dp))
                MuteControlButton(
                    isMuted = save.settings.isMuted,
                    onToggleMute = onToggleMute,
                )
            }

            Spacer(Modifier.height(6.dp))

            // Main Split: Open-Air Hero Sanctuary Dais (Left) | Carved Bronze Portal Plaques (Right)
            AnimatedVisibility(
                visible = revealed,
                enter = fadeIn(tween(550)) + slideInVertically(tween(550)) { it / 12 },
                modifier = Modifier.weight(1f),
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // Left: Hero standing directly in cathedral hall (NO colored box around her)
                    Column(
                        modifier = Modifier
                            .weight(0.37f)
                            .fillMaxHeight(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            WingedPortraitMedallion(
                                portraitRes = hero.portraitRes,
                                contentDescription = hero.title,
                                accentColor = AntiqueGold,
                                size = 54.dp,
                            )
                            Spacer(Modifier.width(8.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = hero.title,
                                    style = AbyssalTypography.titleLarge.copy(
                                        color = Bone,
                                        shadow = Shadow(Color.Black, Offset(0f, 2f), 6f),
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = hero.basicRestoreSummary,
                                    style = AbyssalTypography.bodyMedium.copy(
                                        color = AntiqueGold,
                                        fontSize = 11.sp,
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (save.unspentAttributePoints > 0 || save.unspentWardenTokens > 0) {
                                    Text(
                                        text = buildString {
                                            if (save.unspentAttributePoints > 0) append("${save.unspentAttributePoints} Attr Pts  ")
                                            if (save.unspentWardenTokens > 0) append("${save.unspentWardenTokens} Warden Tokens")
                                        },
                                        style = NumericTextStyle.copy(color = HotMagenta, fontSize = 11.sp),
                                    )
                                }
                            }
                        }

                        // Open-floor Hero Sprite + Rotating Glowing Rune Summon Circle
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentAlignment = Alignment.Center,
                        ) {
                            val aura = save.equippedAura
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val c = Offset(size.width * 0.5f, size.height * 0.85f)
                                val rx = size.width * 0.40f
                                val ry = size.height * 0.13f

                                drawOval(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            (aura?.primaryColor ?: hero.accentColor).copy(alpha = 0.45f * pulseGlow),
                                            AntiqueGold.copy(alpha = 0.16f),
                                            Color.Transparent,
                                        ),
                                        center = c,
                                        radius = rx * 1.4f,
                                    ),
                                    topLeft = Offset(c.x - rx * 1.4f, c.y - ry * 1.8f),
                                    size = Size(rx * 2.8f, ry * 3.6f),
                                    blendMode = BlendMode.Plus,
                                )

                                // Sculpted multi-ring summoning dais
                                drawOval(
                                    color = AntiqueGold.copy(alpha = 0.78f),
                                    topLeft = Offset(c.x - rx, c.y - ry),
                                    size = Size(rx * 2f, ry * 2f),
                                    style = Stroke(width = 2.dp.toPx()),
                                )
                                drawOval(
                                    color = (aura?.secondaryColor ?: hero.accentColor).copy(alpha = 0.65f * pulseGlow),
                                    topLeft = Offset(c.x - rx * 0.78f, c.y - ry * 0.78f),
                                    size = Size(rx * 1.56f, ry * 1.56f),
                                    style = Stroke(width = 1.4.dp.toPx()),
                                )
                                // Orbiting sigil nodes
                                for (k in 0 until 6) {
                                    val ang = Math.toRadians((daisRotation + k * 60f).toDouble())
                                    val nx = c.x + (cos(ang) * rx).toFloat()
                                    val ny = c.y + (sin(ang) * ry).toFloat()
                                    drawCircle(
                                        color = AntiqueGold,
                                        radius = 2.5.dp.toPx(),
                                        center = Offset(nx, ny),
                                        blendMode = BlendMode.Plus,
                                    )
                                }
                            }
                            Image(
                                painter = painterResource(hero.frontSpriteRes),
                                contentDescription = hero.title,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxHeight(0.95f)
                                    .padding(bottom = 10.dp),
                            )
                        }

                        OrnateButton(
                            text = "ENTER GATE ${save.highestGateCleared + 1}",
                            subtitle = if ((save.highestGateCleared + 1) % 10 == 0) "WARDEN BOSS GATE"
                            else if ((save.highestGateCleared + 1) % 5 == 0) "ELITE GATE"
                            else "LADDER CLIMB",
                            onClick = onEnterNextGate,
                            accentColor = AntiqueGold,
                            testTag = "enter_gate_button",
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    // Right: Compact Frosted-Glass Door Tiles with Mixed Red / Green / Blue Tints
                    Column(
                        modifier = Modifier
                            .weight(0.63f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.Bottom,
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 2.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            // Row 1: Primary Combat & Shop Portals
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                AntechamberDoorCard(
                                    title = "LADDER GATES",
                                    subtitle = "Cleared: ${save.highestGateCleared} · Push",
                                    badge = "GATE ${save.highestGateCleared + 1}",
                                    icon = Icons.Default.DoorFront,
                                    glassTint = Color(0xFF2B6CB0), // Sapphire Blue Frosted Tint
                                    emblemTint = ManaCyan,
                                    pulse = pulseGlow,
                                    testTag = "door_ladder",
                                    onClick = { onNavigate(AppRoute.FARM_SELECTOR) },
                                    modifier = Modifier.weight(1f).height(104.dp),
                                )
                                AntechamberDoorCard(
                                    title = "ENDLESS ABYSS",
                                    subtitle = "Best: ${save.endlessRecords.bestKills} kills",
                                    badge = "NO LIMIT",
                                    icon = Icons.Default.Whatshot,
                                    glassTint = Color(0xFFB8243E), // Crimson Red Frosted Tint
                                    emblemTint = Color(0xFFFF6B7D),
                                    pulse = pulseGlow,
                                    testTag = "door_endless",
                                    onClick = { onNavigate(AppRoute.ENDLESS_SETUP) },
                                    modifier = Modifier.weight(1f).height(104.dp),
                                )
                                AntechamberDoorCard(
                                    title = "KINKY KOIN",
                                    subtitle = doorTeaser ?: "Robyn Ewe · Tokens",
                                    badge = if (save.unspentWardenTokens > 0) "${save.unspentWardenTokens} TOKEN" else "${save.sinnerStamps}/10",
                                    icon = Icons.Default.LocalAtm,
                                    glassTint = Color(0xFF1F7A5C), // Emerald Green Frosted Tint
                                    emblemTint = Color(0xFF5EE8A8),
                                    pulse = pulseGlow,
                                    testTag = "door_shop",
                                    isHighlighted = doorTeaser != null || save.unspentWardenTokens > 0,
                                    onClick = { onNavigate(AppRoute.SHOP) },
                                    modifier = Modifier.weight(1f).height(104.dp),
                                )
                            }

                            // Row 2: Build, Roster, Records, Settings
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                AntechamberDoorCard(
                                    title = "THE SHEET",
                                    subtitle = "27 Uncapped Stats",
                                    badge = if (save.unspentAttributePoints > 0) "+${save.unspentAttributePoints} PTS" else "PWR ${formatCompact(stats.powerScore)}",
                                    icon = Icons.Default.MenuBook,
                                    glassTint = Color(0xFF1E7088), // Cyan-Blue Frosted Tint
                                    emblemTint = ManaCyan,
                                    pulse = pulseGlow,
                                    testTag = "door_sheet",
                                    isHighlighted = save.unspentAttributePoints > 0,
                                    onClick = { onNavigate(AppRoute.SHEET) },
                                    modifier = Modifier.weight(1f).height(92.dp),
                                )
                                AntechamberDoorCard(
                                    title = "CHAMPIONS",
                                    subtitle = "Mage · Maiden · Gun",
                                    badge = hero.title.split(" ").last().uppercase(),
                                    icon = Icons.Default.PersonSearch,
                                    glassTint = Color(0xFF288055), // Forest Green Frosted Tint
                                    emblemTint = Color(0xFF6EF59E),
                                    pulse = pulseGlow,
                                    testTag = "door_select",
                                    onClick = { onNavigate(AppRoute.SELECT) },
                                    modifier = Modifier.weight(1f).height(92.dp),
                                )
                                AntechamberDoorCard(
                                    title = "RECORDS",
                                    subtitle = "${formatCompact(save.totalKills)} slain",
                                    badge = "LEDGER",
                                    icon = Icons.Default.EmojiEvents,
                                    glassTint = Color(0xFF9C2948), // Ruby Red Frosted Tint
                                    emblemTint = AntiqueGold,
                                    pulse = pulseGlow,
                                    testTag = "door_records",
                                    onClick = { onNavigate(AppRoute.RECORDS) },
                                    modifier = Modifier.weight(0.86f).height(92.dp),
                                )
                                AntechamberDoorCard(
                                    title = "SETTINGS",
                                    subtitle = "MP3 · Audio · Save",
                                    badge = save.settings.qualityPreset.label.uppercase(),
                                    icon = Icons.Default.Settings,
                                    glassTint = Color(0xFF344C7A), // Deep Slate Blue Frosted Tint
                                    emblemTint = Bone,
                                    pulse = pulseGlow,
                                    testTag = "door_settings",
                                    onClick = { onNavigate(AppRoute.SETTINGS) },
                                    modifier = Modifier.weight(0.86f).height(92.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AntechamberDoorCard(
    title: String,
    subtitle: String,
    badge: String,
    icon: ImageVector,
    glassTint: Color,
    emblemTint: Color,
    pulse: Float,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isHighlighted: Boolean = false,
) {
    Box(
        modifier = modifier
            .testTag(testTag)
            .clip(RoundedCornerShape(10.dp))
            .background(
                Brush.verticalGradient(
                    listOf(
                        glassTint.copy(alpha = 0.28f),
                        Color(0x660B101C),
                        glassTint.copy(alpha = 0.18f),
                    )
                )
            )
            .drawBehind {
                // Frosted glass white specular sheen wash across top half
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = 0.13f),
                            Color.White.copy(alpha = 0.03f),
                            Color.Transparent,
                        )
                    ),
                    cornerRadius = CornerRadius(10.dp.toPx()),
                )
                // Crisp translucent frosted-glass rim tinted by card color
                drawRoundRect(
                    color = if (isHighlighted) {
                        AntiqueGold.copy(alpha = 0.55f + 0.35f * pulse)
                    } else {
                        Color.White.copy(alpha = 0.20f)
                    },
                    cornerRadius = CornerRadius(10.dp.toPx()),
                    style = Stroke(width = 1.1.dp.toPx()),
                )
                // Subtle colored frosted inner glow line along top edge
                drawLine(
                    brush = Brush.horizontalGradient(
                        listOf(Color.Transparent, glassTint.copy(alpha = 0.85f), Color.Transparent)
                    ),
                    start = Offset(size.width * 0.15f, 1.5.dp.toPx()),
                    end = Offset(size.width * 0.85f, 1.5.dp.toPx()),
                    strokeWidth = 1.8.dp.toPx(),
                )
            }
            .clickable(onClick = onClick)
            .padding(9.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier.size(28.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawCircle(
                            color = Color.White.copy(alpha = 0.09f),
                            radius = size.minDimension * 0.46f,
                        )
                        drawCircle(
                            color = glassTint.copy(alpha = 0.65f),
                            radius = size.minDimension * 0.46f,
                            style = Stroke(1.1.dp.toPx()),
                        )
                    }
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = emblemTint,
                        modifier = Modifier.size(15.dp),
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (isHighlighted) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(HotMagenta.copy(alpha = 0.65f + 0.35f * pulse)),
                        )
                        Spacer(Modifier.width(4.dp))
                    }
                    Text(
                        text = badge,
                        style = NumericTextStyle.copy(
                            color = if (isHighlighted) AntiqueGold else Bone,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            shadow = Shadow(Color.Black, Offset(0f, 1f), 3f),
                        ),
                        maxLines = 1,
                    )
                }
            }

            Column {
                Text(
                    text = title,
                    style = AbyssalTypography.titleLarge.copy(
                        fontFamily = CinzelDecorativeFamily,
                        color = Bone,
                        fontSize = 12.5.sp,
                        shadow = Shadow(Color.Black, Offset(0f, 1f), 4f),
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(1.dp))
                Text(
                    text = subtitle,
                    style = AbyssalTypography.bodyMedium.copy(
                        color = if (isHighlighted) AntiqueGold else BoneMuted,
                        fontSize = 10.sp,
                        lineHeight = 12.sp,
                        shadow = Shadow(Color.Black, Offset(0f, 1f), 3f),
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
