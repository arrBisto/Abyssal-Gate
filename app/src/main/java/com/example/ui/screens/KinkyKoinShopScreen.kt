package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AuraId
import com.example.data.GameConstants
import com.example.data.GameSaveState
import com.example.data.ProgressionMath
import com.example.data.RobynAnimationState
import com.example.data.StatId
import com.example.ui.components.FiligreeCard
import com.example.ui.components.GothicScrollbar
import com.example.ui.components.GothicTopBar
import com.example.ui.components.OrnateButton
import com.example.ui.components.formatCompact
import com.example.ui.theme.AbyssNavy
import com.example.ui.theme.AbyssalTypography
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.AntiqueGoldDark
import com.example.ui.theme.Bone
import com.example.ui.theme.BoneMuted
import com.example.ui.theme.Charcoal
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.Crimson
import com.example.ui.theme.HotMagenta
import com.example.ui.theme.NumericTextStyle
import com.example.ui.theme.SuccessGreen
import kotlin.math.PI
import kotlin.math.sin

private enum class ShopTab(val label: String) {
    STATS("RANK LEDGER"),
    AURAS("AURA SALON"),
    TOKENS("WARDEN TOKENS"),
}

@Composable
fun KinkyKoinShopScreen(
    save: GameSaveState,
    robynLine: String,
    robynAnim: RobynAnimationState,
    focusStat: StatId?,
    tokenChoices: List<StatId>,
    onBuyStat: (StatId, Int) -> Unit,
    onRefundStat: (StatId) -> Unit,
    onBuyOrEquipAura: (AuraId) -> Unit,
    onRollTokenChoices: () -> Unit,
    onClaimTokenStat: (StatId) -> Unit,
    onToggleMute: () -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)

    var activeTab by remember { mutableIntStateOf(0) }
    var bulkCount by remember { mutableIntStateOf(1) }
    val listState = rememberLazyListState()

    LaunchedEffect(focusStat) {
        if (focusStat != null) {
            activeTab = 0
            val idx = StatId.entries.indexOf(focusStat)
            if (idx >= 0) listState.animateScrollToItem(idx)
        }
    }

    val inf = rememberInfiniteTransition(label = "shop_motes")
    val motePhase by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing), RepeatMode.Restart),
        label = "mote",
    )
    val breathe by inf.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "breathe",
    )

    val robynScale by animateFloatAsState(
        targetValue = when (robynAnim) {
            RobynAnimationState.LEAN_IN, RobynAnimationState.WINK -> 1.07f
            RobynAnimationState.FAINT -> 0.94f
            else -> 1.0f
        },
        animationSpec = spring(),
        label = "robyn_scale",
    )
    val robynTilt by animateFloatAsState(
        targetValue = when (robynAnim) {
            RobynAnimationState.FAINT -> -10f
            RobynAnimationState.WINK -> 4f
            RobynAnimationState.SIGH -> -3f
            else -> 0f
        },
        animationSpec = spring(),
        label = "robyn_tilt",
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(GameConstants.VelvetCrimsonDeep, GameConstants.VelvetCrimson, AbyssNavy)
                )
            ),
    ) {
        // Velvet Crimson Boudoir Backdrop + Floating Coin Motes + Skull-Bead Abacus Frame
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            // Velvet curtain vertical folds
            for (i in 0..8) {
                val x = (i / 8f) * w
                drawRect(
                    brush = Brush.horizontalGradient(
                        listOf(Color.Transparent, Color(0x33100208), Color.Transparent),
                        startX = x - 40f,
                        endX = x + 40f,
                    ),
                    topLeft = Offset(x - 40f, 0f),
                    size = androidx.compose.ui.geometry.Size(80f, h),
                )
            }
            // Floating gold coin motes
            for (i in 0 until 20) {
                val xn = ((i * 53) % 100) / 100f
                val yn = 1f - ((motePhase * (0.4f + (i % 4) * 0.2f) + i * 0.17f) % 1f)
                val x = xn * w + sin((motePhase * 2f * PI + i).toDouble()).toFloat() * 16f
                val y = yn * h
                drawCircle(
                    color = AntiqueGold.copy(alpha = 0.35f),
                    radius = (2f + (i % 3)).dp.toPx(),
                    center = Offset(x, y),
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding(),
        ) {
            GothicTopBar(
                title = "KINKY KOIN — COUNTING HOUSE",
                koins = save.koins,
                souls = save.souls,
                level = save.level,
                isMuted = save.settings.isMuted,
                onBack = onBack,
                onToggleMute = onToggleMute,
                trailingContent = {
                    Text(
                        text = "TOKENS ${save.unspentWardenTokens}",
                        style = NumericTextStyle.copy(color = HotMagenta, fontSize = 12.sp),
                    )
                },
            )

            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Left Pane: Full-Height Anime Succubus Portrait + Bottom Speech Overlay
                Box(
                    modifier = Modifier
                        .weight(0.36f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(10.dp))
                        .border(1.5.dp, AntiqueGold, RoundedCornerShape(10.dp)),
                ) {
                    // Full-bleed portrait anchored to TopCenter so face, eyes & horns are never cropped!
                    Image(
                        painter = painterResource(R.drawable.img_robyn_succubus_1797476507818),
                        contentDescription = "Robyn Ewe Succubus Hostess",
                        contentScale = ContentScale.Crop,
                        alignment = Alignment.TopCenter,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                val reactionScale = when (robynAnim) {
                                    RobynAnimationState.LEAN_IN, RobynAnimationState.WINK -> 1.05f
                                    RobynAnimationState.FAINT -> 0.99f
                                    else -> 1.01f
                                }
                                scaleX = reactionScale * robynScale
                                scaleY = reactionScale * robynScale
                                rotationZ = robynTilt * 0.55f
                                translationY = breathe * 3f
                            },
                    )

                    // Top + Bottom Gradient Vignettes + Gold Sparkle Shimmer
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawRect(
                            brush = Brush.verticalGradient(
                                0.0f to Color(0xAA0A040A),
                                0.16f to Color.Transparent,
                                0.56f to Color.Transparent,
                                0.78f to Color(0xCC12030A),
                                1.0f to Color(0xEE090206),
                            )
                        )
                        if (robynAnim == RobynAnimationState.WINK || robynAnim == RobynAnimationState.LEAN_IN) {
                            drawCircle(
                                color = AntiqueGold.copy(alpha = 0.28f),
                                radius = size.minDimension * 0.32f,
                                center = Offset(size.width * 0.74f, size.height * 0.34f),
                                blendMode = BlendMode.Plus,
                            )
                        }
                    }

                    // Top Sign Banner overlaid lightly at upper curtain edge
                    Text(
                        text = "\"${stringResource(R.string.kinky_koin_sign)}\"",
                        style = AbyssalTypography.bodyMedium.copy(
                            color = AntiqueGold.copy(alpha = 0.92f),
                            fontStyle = FontStyle.Italic,
                            fontSize = 10.sp,
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(horizontal = 8.dp, vertical = 5.dp),
                    )

                    // Overlaid Dialogue at the bottom of the Succubus portrait
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                    ) {
                        Text(
                            text = "ROBYN EWE · ${robynAnim.name.replace('_', ' ')}",
                            style = AbyssalTypography.labelMedium.copy(
                                color = HotMagenta,
                                fontSize = 10.sp,
                            ),
                        )
                        Text(
                            text = "\"$robynLine\"",
                            style = AbyssalTypography.bodyMedium.copy(
                                color = Bone,
                                fontSize = 12.sp,
                                lineHeight = 15.sp,
                            ),
                            modifier = Modifier.testTag("robyn_speech_text"),
                        )
                    }
                }

                // Right Pane: Tabs + Relocated Frequent Sinner 10-Purchase Tracker + Stat Ledger
                FiligreeCard(
                    borderColor = AntiqueGold,
                    modifier = Modifier.weight(0.64f).fillMaxHeight(),
                    contentPadding = PaddingValues(10.dp),
                ) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        // Top Tab + Bulk Controls
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            ShopTab.entries.forEachIndexed { idx, tab ->
                                val active = activeTab == idx
                                Box(
                                    modifier = Modifier
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(if (active) CharcoalElevated else Color.Transparent)
                                        .drawBehind {
                                            if (active) {
                                                drawLine(
                                                    AntiqueGold,
                                                    Offset(6.dp.toPx(), size.height - 2.dp.toPx()),
                                                    Offset(size.width - 6.dp.toPx(), size.height - 2.dp.toPx()),
                                                    2.dp.toPx(),
                                                )
                                            }
                                        }
                                        .clickable { activeTab = idx }
                                        .padding(horizontal = 12.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = if (tab == ShopTab.TOKENS && save.unspentWardenTokens > 0)
                                            "${tab.label} (${save.unspentWardenTokens})"
                                        else tab.label,
                                        style = AbyssalTypography.labelMedium.copy(
                                            color = if (active) AntiqueGold else BoneMuted,
                                        ),
                                    )
                                }
                            }
                            Spacer(Modifier.weight(1f))
                            if (activeTab == 0) {
                                listOf(1, 5, 10).forEach { cnt ->
                                    val active = bulkCount == cnt
                                    Box(
                                        modifier = Modifier
                                            .height(48.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(if (active) AntiqueGold.copy(alpha = 0.22f) else AbyssNavy.copy(alpha = 0.65f))
                                            .border(1.dp, if (active) AntiqueGold else AntiqueGoldDark, RoundedCornerShape(6.dp))
                                            .clickable { bulkCount = cnt }
                                            .padding(horizontal = 16.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = "×$cnt",
                                            style = NumericTextStyle.copy(color = if (active) AntiqueGold else BoneMuted, fontSize = 12.sp),
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(6.dp))

                        // Frequent Sinner 10-Purchase Meter & Whisper Discount Strip (Relocated to Right Pane)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("sinner_tracker_bar")
                                .clip(RoundedCornerShape(8.dp))
                                .background(AbyssNavy.copy(alpha = 0.78f))
                                .border(1.dp, AntiqueGoldDark.copy(alpha = 0.7f), RoundedCornerShape(8.dp))
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = if (save.sinnerStamps >= GameConstants.SINNER_CARD_STAMPS_REQUIRED)
                                        "SINNER FREE RANK!"
                                    else
                                        "SINNER ${save.sinnerStamps}/10",
                                    style = NumericTextStyle.copy(
                                        color = if (save.sinnerStamps >= 10) SuccessGreen else AntiqueGold,
                                        fontSize = 10.sp,
                                    ),
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                    for (i in 0 until 10) {
                                        val stamped = i < save.sinnerStamps
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(if (stamped) HotMagenta else Charcoal)
                                                .border(1.dp, AntiqueGoldDark, CircleShape),
                                        )
                                    }
                                }
                            }
                            Text(
                                text = "Whisper (-10%): ${save.whisperStat.displayName}",
                                style = AbyssalTypography.bodyMedium.copy(color = SuccessGreen, fontSize = 11.sp),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        Spacer(Modifier.height(6.dp))

                        when (activeTab) {
                            0 -> {
                                // 27 Uncapped Stat Ranks with Bulk Buy + 90% Refund
                                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                    LazyColumn(
                                        state = listState,
                                        modifier = Modifier.fillMaxSize().padding(end = 12.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        items(StatId.entries, key = { it.name }) { stat ->
                                            val rank = save.ranks[stat] ?: 0
                                            val isWhisper = save.whisperStat == stat
                                            val (buyCost, _) = ProgressionMath.bulkRankCost(
                                                stat = stat,
                                                currentRank = rank,
                                                count = bulkCount,
                                                isWhisperDiscounted = isWhisper,
                                                sinnerStamps = save.sinnerStamps,
                                            )
                                            val refund = ProgressionMath.refundAmountForLastRank(stat, rank)
                                            val canBuy = save.koins >= buyCost
                                            val highlighted = focusStat == stat

                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(if (highlighted) CharcoalElevated else AbyssNavy.copy(alpha = 0.8f))
                                                    .border(
                                                        width = if (highlighted || isWhisper) 1.5.dp else 1.dp,
                                                        color = when {
                                                            highlighted -> HotMagenta
                                                            isWhisper -> SuccessGreen
                                                            else -> AntiqueGoldDark.copy(alpha = 0.5f)
                                                        },
                                                        shape = RoundedCornerShape(8.dp),
                                                    )
                                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                                        Text(stat.displayName, style = AbyssalTypography.labelLarge.copy(fontSize = 13.sp))
                                                        Spacer(Modifier.width(6.dp))
                                                        Text("R$rank", style = NumericTextStyle.copy(color = AntiqueGold, fontSize = 11.sp))
                                                        if (isWhisper) {
                                                            Spacer(Modifier.width(6.dp))
                                                            Text("WHISPER -10%", style = NumericTextStyle.copy(color = SuccessGreen, fontSize = 10.sp))
                                                        }
                                                    }
                                                    Text(
                                                        text = "${ProgressionMath.formatStatValue(stat, save)} (${stat.deltaLabel}/rank)",
                                                        style = NumericTextStyle.copy(color = BoneMuted, fontSize = 11.sp),
                                                    )
                                                }

                                                OrnateButton(
                                                    text = "-1 (+${formatCompact(refund)}K)",
                                                    onClick = { onRefundStat(stat) },
                                                    enabled = rank > 0,
                                                    accentColor = Crimson,
                                                    testTag = "refund_${stat.name.lowercase()}",
                                                    modifier = Modifier.height(48.dp),
                                                )
                                                Spacer(Modifier.width(6.dp))
                                                OrnateButton(
                                                    text = if (buyCost == 0L) "FREE!" else "+$bulkCount (${formatCompact(buyCost)}K)",
                                                    onClick = { onBuyStat(stat, bulkCount) },
                                                    enabled = canBuy,
                                                    accentColor = if (buyCost == 0L) SuccessGreen else AntiqueGold,
                                                    testTag = "buy_${stat.name.lowercase()}",
                                                    modifier = Modifier.height(48.dp),
                                                )
                                            }
                                        }
                                    }
                                    GothicScrollbar(listState = listState, modifier = Modifier.align(Alignment.CenterEnd))
                                }
                            }

                            1 -> {
                                // Aura Salon (Universal + Per-Character)
                                val auras = AuraId.entries.filter { it.availableFor(save.selectedHero) }
                                LazyColumn(
                                    modifier = Modifier.weight(1f).fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    items(auras, key = { it.name }) { aura ->
                                        val owned = save.ownedAuras.contains(aura)
                                        val equipped = save.equippedAura == aura
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(AbyssNavy.copy(alpha = 0.85f))
                                                .border(
                                                    1.5.dp,
                                                    if (equipped) aura.primaryColor else AntiqueGoldDark,
                                                    RoundedCornerShape(8.dp),
                                                )
                                                .padding(10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(34.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        Brush.radialGradient(listOf(aura.primaryColor, aura.secondaryColor.copy(alpha = 0.25f)))
                                                    )
                                                    .border(1.5.dp, aura.primaryColor, CircleShape),
                                            )
                                            Spacer(Modifier.width(10.dp))
                                            Column(Modifier.weight(1f)) {
                                                Text(
                                                    text = aura.title + if (aura.ownerHero != null) " (${aura.ownerHero.title})" else " (Universal)",
                                                    style = AbyssalTypography.labelLarge.copy(color = Bone),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                Text(aura.description, style = AbyssalTypography.bodyMedium.copy(fontSize = 11.sp))
                                            }
                                            OrnateButton(
                                                text = when {
                                                    equipped -> "EQUIPPED"
                                                    owned -> "EQUIP"
                                                    else -> "BUY ${formatCompact(aura.costKoins)}K"
                                                },
                                                onClick = { onBuyOrEquipAura(aura) },
                                                enabled = owned || save.koins >= aura.costKoins,
                                                accentColor = if (equipped) SuccessGreen else aura.primaryColor,
                                                testTag = "aura_${aura.name.lowercase()}",
                                            )
                                        }
                                    }
                                }
                            }

                            else -> {
                                // Warden Token Altar: Choose 1 of 5 random stats, +0.5% permanent, no refund
                                Column(
                                    modifier = Modifier.weight(1f).fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                ) {
                                    Text(
                                        text = "UNSPENT WARDEN TOKENS: ${save.unspentWardenTokens}",
                                        style = NumericTextStyle.copy(color = HotMagenta, fontSize = 16.sp),
                                    )
                                    Text(
                                        text = "Each Warden drops 1 Token. Choose 1 of 5 stats for a permanent +0.5% blessing (no refunds).",
                                        style = AbyssalTypography.bodyMedium,
                                    )
                                    Spacer(Modifier.height(12.dp))
                                    if (tokenChoices.isEmpty()) {
                                        OrnateButton(
                                            text = "PRESENT 5 DOORS OF DESTINY",
                                            onClick = onRollTokenChoices,
                                            enabled = save.unspentWardenTokens > 0,
                                            accentColor = HotMagenta,
                                            testTag = "roll_token_button",
                                        )
                                    } else {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            tokenChoices.forEach { stat ->
                                                FiligreeCard(
                                                    borderColor = HotMagenta,
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .clickable { onClaimTokenStat(stat) }
                                                        .testTag("token_choice_${stat.name.lowercase()}"),
                                                    contentPadding = PaddingValues(10.dp),
                                                ) {
                                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                        Text(
                                                            text = stat.displayName,
                                                            style = AbyssalTypography.labelLarge.copy(fontSize = 12.sp),
                                                            maxLines = 2,
                                                        )
                                                        Spacer(Modifier.height(6.dp))
                                                        Text(
                                                            text = "+0.5% PERM",
                                                            style = NumericTextStyle.copy(color = HotMagenta, fontSize = 11.sp),
                                                        )
                                                        Spacer(Modifier.height(4.dp))
                                                        Text(
                                                            text = "Owned: ${save.tokenRanks[stat] ?: 0}",
                                                            style = NumericTextStyle.copy(color = BoneMuted, fontSize = 10.sp),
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
        }
    }
}
