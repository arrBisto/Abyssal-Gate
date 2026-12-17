package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ComputedStats
import com.example.data.CostKind
import com.example.data.GameConstants
import com.example.data.GameSaveState
import com.example.data.HeroCatalog
import com.example.data.ProgressionMath
import com.example.data.SkillDef
import com.example.data.StatCategory
import com.example.data.StatId
import com.example.ui.components.FiligreeCard
import com.example.ui.components.GothicScrollbar
import com.example.ui.components.GothicTopBar
import com.example.ui.components.OrnateButton
import com.example.ui.components.WingedPortraitMedallion
import com.example.ui.components.formatCompact
import com.example.ui.theme.AbyssNavy
import com.example.ui.theme.AbyssalTypography
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.AntiqueGoldDark
import com.example.ui.theme.ArcaneViolet
import com.example.ui.theme.Bone
import com.example.ui.theme.BoneMuted
import com.example.ui.theme.Charcoal
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.Crimson
import com.example.ui.theme.HotMagenta
import com.example.ui.theme.ManaCyan
import com.example.ui.theme.NumericTextStyle
import com.example.ui.theme.StaminaAmber
import com.example.ui.theme.SuccessGreen

enum class SheetSort(val label: String) {
    DEFAULT("Default"),
    A_Z("A-Z"),
    COST("Cost"),
    MOST_OWNED("Owned"),
}

@Composable
fun CharacterSheetScreen(
    save: GameSaveState,
    stats: ComputedStats,
    onAllocatePoint: (String) -> Unit,
    onRespecPoints: () -> Unit,
    onTogglePin: (StatId) -> Unit,
    onJumpToShop: (StatId) -> Unit,
    onToggleMute: () -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)

    var searchQuery by remember { mutableStateOf("") }
    var sortMode by remember { mutableStateOf(SheetSort.DEFAULT) }
    var expandedSkillSlot by remember { mutableStateOf<String?>(null) }

    val hero = save.selectedHero
    val skills = remember(hero) { HeroCatalog.skillsFor(hero) }

    val filteredStats = remember(searchQuery, sortMode, save.pinnedStats, save.ranks, save.whisperStat) {
        val q = searchQuery.trim().lowercase()
        val base = StatId.entries.filter {
            q.isEmpty() || it.displayName.lowercase().contains(q) || it.description.lowercase().contains(q)
        }
        val sorted = when (sortMode) {
            SheetSort.DEFAULT -> base
            SheetSort.A_Z -> base.sortedBy { it.displayName }
            SheetSort.COST -> base.sortedBy {
                ProgressionMath.nextRankCost(it, save.ranks[it] ?: 0, save.whisperStat == it)
            }
            SheetSort.MOST_OWNED -> base.sortedByDescending { save.ranks[it] ?: 0 }
        }
        // Pinned favorites float to top while preserving chosen sort within groups
        sorted.sortedByDescending { save.pinnedStats.contains(it) }
    }

    val listState = rememberLazyListState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(AbyssNavy, Color(0xFF0E1420))))
            .safeDrawingPadding(),
    ) {
        GothicTopBar(
            title = "THE SHEET — ${hero.title.uppercase()}",
            koins = save.koins,
            souls = save.souls,
            level = save.level,
            isMuted = save.settings.isMuted,
            onBack = onBack,
            onToggleMute = onToggleMute,
            trailingContent = {
                Text(
                    text = "POWER ${formatCompact(stats.powerScore)}",
                    style = NumericTextStyle.copy(color = HotMagenta, fontSize = 13.sp),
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
            // Left Pane: Portrait, Attribute Allocation, and Expandable Skill Cards (info-only)
            Column(
                modifier = Modifier
                    .weight(0.42f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FiligreeCard(
                    borderColor = hero.accentColor,
                    contentPadding = PaddingValues(10.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            WingedPortraitMedallion(
                                portraitRes = hero.portraitRes,
                                contentDescription = hero.title,
                                accentColor = hero.accentColor,
                                size = 58.dp,
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(hero.title, style = AbyssalTypography.titleLarge)
                                Text(
                                    "Next LV: ${formatCompact(save.souls)} / ${formatCompact(save.nextLevelSoulsRequired)} Souls",
                                    style = NumericTextStyle.copy(color = ManaCyan, fontSize = 11.sp),
                                )
                                Text(
                                    "Total Ranks: ${stats.totalRanks}  ·  Tokens: ${stats.totalTokens}",
                                    style = NumericTextStyle.copy(color = AntiqueGold, fontSize = 11.sp),
                                )
                            }
                        }

                        // Attribute Points Allocation
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "ATTRIBUTE POINTS: ${save.unspentAttributePoints}",
                                style = NumericTextStyle.copy(
                                    color = if (save.unspentAttributePoints > 0) HotMagenta else BoneMuted,
                                    fontSize = 12.sp,
                                ),
                            )
                            OrnateButton(
                                text = "RESPEC",
                                onClick = onRespecPoints,
                                enabled = (save.healthPoints + save.staminaPoints + save.magicPoints) > 0,
                                accentColor = BoneMuted,
                                testTag = "respec_button",
                            )
                        }

                        AttributeRow(
                            label = "Health (+20 HP)",
                            points = save.healthPoints,
                            poolTotal = "${stats.maxHp.toInt()} HP",
                            color = Crimson,
                            canSpend = save.unspentAttributePoints > 0,
                            testTag = "alloc_health",
                            onAdd = { onAllocatePoint("health") },
                        )
                        AttributeRow(
                            label = "Stamina (+10)",
                            points = save.staminaPoints,
                            poolTotal = "${stats.maxStamina.toInt()} STA",
                            color = StaminaAmber,
                            canSpend = save.unspentAttributePoints > 0,
                            testTag = "alloc_stamina",
                            onAdd = { onAllocatePoint("stamina") },
                        )
                        AttributeRow(
                            label = "Magic (+10)",
                            points = save.magicPoints,
                            poolTotal = "${stats.maxMana.toInt()} MAG",
                            color = ManaCyan,
                            canSpend = save.unspentAttributePoints > 0,
                            testTag = "alloc_magic",
                            onAdd = { onAllocatePoint("magic") },
                        )
                    }
                }

                // Live Computed Skill Cards (tap to expand math)
                Text(
                    text = "KIT & LIVE MATH (TAP TO EXPAND)",
                    style = AbyssalTypography.labelMedium.copy(color = AntiqueGold),
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
                skills.forEach { skill ->
                    SkillMathCard(
                        skill = skill,
                        stats = stats,
                        expanded = expandedSkillSlot == skill.slot.name,
                        accent = hero.accentColor,
                        onToggle = {
                            expandedSkillSlot = if (expandedSkillSlot == skill.slot.name) null else skill.slot.name
                        },
                    )
                }
            }

            // Right Pane: Flat 27-Row Ledger (no tabs, info-only, cart icon jumps to Shop)
            FiligreeCard(
                modifier = Modifier
                    .weight(0.58f)
                    .fillMaxHeight(),
                contentPadding = PaddingValues(10.dp),
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Search + Sort Bar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(AbyssNavy)
                                .border(1.dp, AntiqueGoldDark, RoundedCornerShape(8.dp))
                                .padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Default.Search, contentDescription = "Search Stats", tint = AntiqueGold, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Box(modifier = Modifier.weight(1f)) {
                                if (searchQuery.isEmpty()) {
                                    Text("Search 27 stats...", style = AbyssalTypography.bodyMedium)
                                }
                                BasicTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    singleLine = true,
                                    textStyle = AbyssalTypography.bodyLarge.copy(color = Bone),
                                    cursorBrush = SolidColor(AntiqueGold),
                                    modifier = Modifier.fillMaxWidth().testTag("sheet_search_input"),
                                )
                            }
                        }

                        SheetSort.entries.forEach { mode ->
                            val active = sortMode == mode
                            Box(
                                modifier = Modifier
                                    .height(42.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (active) AntiqueGold.copy(alpha = 0.22f) else AbyssNavy)
                                    .border(
                                        1.dp,
                                        if (active) AntiqueGold else AntiqueGoldDark.copy(alpha = 0.45f),
                                        RoundedCornerShape(6.dp),
                                    )
                                    .clickable { sortMode = mode }
                                    .padding(horizontal = 10.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = mode.label,
                                    style = AbyssalTypography.labelMedium.copy(
                                        color = if (active) AntiqueGold else BoneMuted,
                                    ),
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(6.dp))

                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize().padding(end = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            items(filteredStats, key = { it.name }) { stat ->
                                val rank = save.ranks[stat] ?: 0
                                val tok = save.tokenRanks[stat] ?: 0
                                val isPinned = save.pinnedStats.contains(stat)
                                val isWhisper = save.whisperStat == stat
                                val nextCost = ProgressionMath.nextRankCost(stat, rank, isWhisper)
                                val mastery = ProgressionMath.masteryTier(rank)
                                val frameColor = when (mastery) {
                                    4 -> HotMagenta
                                    3 -> Crimson
                                    2 -> AntiqueGold
                                    1 -> ManaCyan
                                    else -> AntiqueGoldDark.copy(alpha = 0.45f)
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (mastery > 0) CharcoalElevated else AbyssNavy.copy(alpha = 0.78f))
                                        .border(if (mastery >= 2) 1.5.dp else 1.dp, frameColor, RoundedCornerShape(8.dp))
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = when (stat.category) {
                                            StatCategory.OFFENSE -> Icons.Default.WhatshotSafe(stat)
                                            StatCategory.DEFENSE -> Icons.Default.Shield
                                            StatCategory.RESOURCE -> Icons.Default.Bolt
                                            StatCategory.UTILITY -> Icons.Default.Speed
                                        },
                                        contentDescription = stat.category.name,
                                        tint = frameColor.takeIf { mastery > 0 } ?: AntiqueGold,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = stat.displayName,
                                                style = AbyssalTypography.labelLarge.copy(fontSize = 13.sp),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            if (rank > 0) {
                                                Spacer(Modifier.width(6.dp))
                                                Text(
                                                    text = "R$rank",
                                                    style = NumericTextStyle.copy(color = AntiqueGold, fontSize = 11.sp),
                                                )
                                            }
                                            if (tok > 0) {
                                                Spacer(Modifier.width(4.dp))
                                                Text(
                                                    text = "+${tok}T",
                                                    style = NumericTextStyle.copy(color = HotMagenta, fontSize = 10.sp),
                                                )
                                            }
                                            if (isWhisper) {
                                                Spacer(Modifier.width(4.dp))
                                                Text(
                                                    text = "-10%",
                                                    style = NumericTextStyle.copy(color = SuccessGreen, fontSize = 10.sp),
                                                )
                                            }
                                        }
                                        Text(
                                            text = stat.description,
                                            style = AbyssalTypography.bodyMedium.copy(fontSize = 11.sp),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }

                                    Column(
                                        horizontalAlignment = Alignment.End,
                                        modifier = Modifier.padding(horizontal = 6.dp),
                                    ) {
                                        Text(
                                            text = ProgressionMath.formatStatValue(stat, save),
                                            style = NumericTextStyle.copy(color = Bone, fontSize = 13.sp),
                                        )
                                        Text(
                                            text = "Next ${stat.deltaLabel} · ${formatCompact(nextCost)}K",
                                            style = NumericTextStyle.copy(color = AntiqueGold, fontSize = 10.sp),
                                        )
                                    }

                                    IconButton(
                                        onClick = { onTogglePin(stat) },
                                        modifier = Modifier.testTag("pin_${stat.name.lowercase()}"),
                                    ) {
                                        Icon(
                                            imageVector = if (isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                                            contentDescription = if (isPinned) "Unpin Stat" else "Pin Stat",
                                            tint = if (isPinned) HotMagenta else BoneMuted,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }

                                    IconButton(
                                        onClick = { onJumpToShop(stat) },
                                        modifier = Modifier.testTag("cart_${stat.name.lowercase()}"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ShoppingCart,
                                            contentDescription = "Buy ${stat.displayName} in Kinky Koin",
                                            tint = AntiqueGold,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }
                            }
                        }

                        GothicScrollbar(
                            listState = listState,
                            modifier = Modifier.align(Alignment.CenterEnd),
                        )
                    }
                }
            }
        }
    }
}

private fun Icons.Filled.WhatshotSafe(stat: StatId) = when (stat) {
    StatId.CRIT_CHANCE, StatId.CRIT_DAMAGE -> Icons.Default.Star
    else -> Icons.Default.Bolt
}

@Composable
private fun AttributeRow(
    label: String,
    points: Int,
    poolTotal: String,
    color: Color,
    canSpend: Boolean,
    testTag: String,
    onAdd: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(AbyssNavy.copy(alpha = 0.8f))
            .border(1.dp, color.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
            .padding(horizontal = 8.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Default.Favorite, contentDescription = null, tint = color, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            style = AbyssalTypography.bodyMedium.copy(color = Bone),
            modifier = Modifier.weight(1f),
        )
        Text(
            text = "$points pts ($poolTotal)",
            style = NumericTextStyle.copy(color = color, fontSize = 11.sp),
        )
        IconButton(
            onClick = onAdd,
            enabled = canSpend,
            modifier = Modifier.testTag(testTag),
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = "Add point to $label",
                tint = if (canSpend) AntiqueGold else BoneMuted.copy(alpha = 0.35f),
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun SkillMathCard(
    skill: SkillDef,
    stats: ComputedStats,
    expanded: Boolean,
    accent: Color,
    onToggle: () -> Unit,
) {
    val computedDmg = stats.expectedSkillDamage(skill)
    val effectiveCost = stats.effectiveSkillCost(skill)
    val costText = when (skill.costKind) {
        CostKind.FREE -> "FREE (+resource on hit)"
        CostKind.MAGIC -> "${effectiveCost.toInt()} Magic"
        CostKind.MAGIC_CHANNEL -> "${effectiveCost.toInt()} Magic/s"
        CostKind.STAMINA -> "${effectiveCost.toInt()} Stamina"
        CostKind.ULT_GAUGE -> "100 Ult Gauge"
    }

    FiligreeCard(
        borderColor = accent.copy(alpha = 0.65f),
        contentPadding = PaddingValues(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle),
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(skill.iconRes),
                    contentDescription = skill.name,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(38.dp),
                )
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Text(skill.name, style = AbyssalTypography.labelLarge.copy(fontSize = 12.sp))
                    Text(costText, style = NumericTextStyle.copy(color = AntiqueGold, fontSize = 11.sp))
                }
                Text(
                    text = "${computedDmg.toInt()} dmg",
                    style = NumericTextStyle.copy(color = Bone, fontSize = 13.sp),
                )
            }
            AnimatedVisibility(visible = expanded) {
                Column(modifier = Modifier.padding(top = 6.dp)) {
                    Text(skill.description, style = AbyssalTypography.bodyMedium.copy(fontSize = 11.sp))
                    Spacer(Modifier.height(3.dp))
                    val skillFactorStr = if (skill.slot.name == "BASIC") "1.00×" else String.format(java.util.Locale.US, "%.2f×", stats.skillDamageMult)
                    Text(
                        text = "Math: Base ${skill.baseDamage.toInt()} × Atk ${String.format(java.util.Locale.US, "%.2f×", stats.attackMult)} × Skill $skillFactorStr = ${computedDmg.toInt()} (${skill.damageSuffix}) · Crit ${String.format(java.util.Locale.US, "%.1f%%", stats.critChance * 100)} @ ${String.format(java.util.Locale.US, "%.0f%%", stats.critDamageMult * 100)}",
                        style = NumericTextStyle.copy(color = ManaCyan, fontSize = 10.sp),
                    )
                }
            }
        }
    }
}
