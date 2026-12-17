package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CostKind
import com.example.data.GameSaveState
import com.example.data.HeroCatalog
import com.example.data.HeroId
import com.example.ui.components.FiligreeCard
import com.example.ui.components.GothicTopBar
import com.example.ui.components.OrnateButton
import com.example.ui.components.WingedPortraitMedallion
import com.example.ui.theme.AbyssNavy
import com.example.ui.theme.AbyssalTypography
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.AntiqueGoldDark
import com.example.ui.theme.Bone
import com.example.ui.theme.BoneMuted
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.NumericTextStyle
import com.example.ui.theme.SuccessGreen

@Composable
fun CharacterSelectScreen(
    save: GameSaveState,
    onSelectHero: (HeroId) -> Unit,
    onToggleMute: () -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)

    var previewHero by remember(save.selectedHero) { mutableIntStateOf(save.selectedHero.ordinal) }
    var poseIndex by remember { mutableIntStateOf(0) } // 0=Front, 1=Side, 2=Back
    val hero = HeroId.entries[previewHero]
    val skills = remember(hero) { HeroCatalog.skillsFor(hero) }
    val spriteRes = when (poseIndex) {
        1 -> hero.sideSpriteRes
        2 -> hero.backSpriteRes
        else -> hero.frontSpriteRes
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(AbyssNavy, Color(0xFF101521))))
            .safeDrawingPadding(),
    ) {
        GothicTopBar(
            title = "CHAMPIONS OF THE GATE",
            koins = save.koins,
            souls = save.souls,
            level = save.level,
            isMuted = save.settings.isMuted,
            onBack = onBack,
            onToggleMute = onToggleMute,
        )

        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Left: 3 Hero Selector Cards
            Column(
                modifier = Modifier.weight(0.28f).fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                HeroId.entries.forEachIndexed { idx, candidate ->
                    val isSelected = candidate == save.selectedHero
                    val isPreview = idx == previewHero
                    FiligreeCard(
                        borderColor = if (isPreview) candidate.accentColor else AntiqueGoldDark,
                        glowColor = if (isPreview) candidate.accentColor else null,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .testTag("select_hero_${candidate.name.lowercase()}")
                            .clickable { previewHero = idx },
                        contentPadding = PaddingValues(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            WingedPortraitMedallion(
                                portraitRes = candidate.portraitRes,
                                contentDescription = candidate.title,
                                accentColor = candidate.accentColor,
                                size = 52.dp,
                            )
                            Spacer(Modifier.width(8.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = candidate.title,
                                    style = AbyssalTypography.titleLarge.copy(fontSize = 13.sp),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = candidate.resourceLabel + " Kit",
                                    style = AbyssalTypography.bodyMedium.copy(
                                        color = candidate.accentColor,
                                        fontSize = 11.sp,
                                    ),
                                )
                                if (isSelected) {
                                    Text(
                                        text = "ACTIVE",
                                        style = NumericTextStyle.copy(color = SuccessGreen, fontSize = 10.sp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Center: Turnaround Showcase + Relic + Equip Button
            FiligreeCard(
                borderColor = hero.accentColor,
                glowColor = hero.accentColor,
                modifier = Modifier.weight(0.34f).fillMaxHeight(),
                contentPadding = PaddingValues(10.dp),
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    // Turnaround Pose Switcher
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        listOf("Front", "Side", "Back").forEachIndexed { idx, label ->
                            val active = poseIndex == idx
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (active) hero.accentColor.copy(alpha = 0.22f) else AbyssNavy)
                                    .border(
                                        1.dp,
                                        if (active) hero.accentColor else AntiqueGoldDark,
                                        RoundedCornerShape(6.dp),
                                    )
                                    .clickable { poseIndex = idx }
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                            ) {
                                Text(
                                    text = label,
                                    style = AbyssalTypography.labelMedium.copy(
                                        color = if (active) Bone else BoneMuted,
                                    ),
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Image(
                            painter = painterResource(spriteRes),
                            contentDescription = "${hero.title} turnaround",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxHeight(0.95f),
                        )
                        Image(
                            painter = painterResource(hero.relicRes),
                            contentDescription = "${hero.title} weapon relic",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(74.dp)
                                .padding(4.dp),
                        )
                    }

                    OrnateButton(
                        text = if (save.selectedHero == hero) "EQUIPPED CHAMPION" else "SELECT ${hero.title.uppercase()}",
                        onClick = { onSelectHero(hero) },
                        accentColor = hero.accentColor,
                        enabled = save.selectedHero != hero,
                        testTag = "confirm_hero_button",
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            // Right: Full Ability Sheet Preview (Basic, 4 Skills, Winged Ult)
            FiligreeCard(
                modifier = Modifier.weight(0.38f).fillMaxHeight(),
                contentPadding = PaddingValues(10.dp),
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Text(
                        text = hero.subtitle.uppercase(),
                        style = AbyssalTypography.titleMedium.copy(color = hero.accentColor),
                    )
                    Text(
                        text = hero.basicRestoreSummary,
                        style = AbyssalTypography.bodyMedium.copy(color = Bone, fontSize = 12.sp),
                    )
                    Spacer(Modifier.height(6.dp))
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        items(skills) { skill ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(CharcoalElevated.copy(alpha = 0.7f))
                                    .border(1.dp, AntiqueGoldDark.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                                    .padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Image(
                                    painter = painterResource(skill.iconRes),
                                    contentDescription = skill.name,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.size(44.dp),
                                )
                                Spacer(Modifier.width(8.dp))
                                Column(Modifier.weight(1f)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            text = skill.name,
                                            style = AbyssalTypography.labelLarge.copy(fontSize = 12.sp),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        val costStr = when (skill.costKind) {
                                            CostKind.FREE -> "FREE"
                                            CostKind.MAGIC -> "${skill.baseCost.toInt()} MAG"
                                            CostKind.MAGIC_CHANNEL -> "${skill.baseCost.toInt()} MAG/s"
                                            CostKind.STAMINA -> "${skill.baseCost.toInt()} STA"
                                            CostKind.ULT_GAUGE -> "ULT 100"
                                        }
                                        Text(
                                            text = costStr,
                                            style = NumericTextStyle.copy(color = AntiqueGold, fontSize = 10.sp),
                                        )
                                    }
                                    Text(
                                        text = "${skill.baseDamage.toInt()} ${skill.damageSuffix} — ${skill.description}",
                                        style = AbyssalTypography.bodyMedium.copy(fontSize = 11.sp, lineHeight = 14.sp),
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
