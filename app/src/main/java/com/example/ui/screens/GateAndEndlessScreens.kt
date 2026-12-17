package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ComputedStats
import com.example.data.GameConstants
import com.example.data.GameSaveState
import com.example.sim.GateAffix
import com.example.sim.GateTemplate
import com.example.ui.components.FiligreeCard
import com.example.ui.components.GothicTopBar
import com.example.ui.components.OrnateButton
import com.example.ui.components.formatCompact
import com.example.ui.components.formatDuration
import com.example.ui.theme.AbyssNavy
import com.example.ui.theme.AbyssalTypography
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.AntiqueGoldDark
import com.example.ui.theme.Bone
import com.example.ui.theme.BoneMuted
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.Crimson
import com.example.ui.theme.HotMagenta
import com.example.ui.theme.ManaCyan
import com.example.ui.theme.NumericTextStyle
import java.util.Random

@Composable
fun FarmSelectorScreen(
    save: GameSaveState,
    onLaunchGate: (Int) -> Unit,
    onToggleMute: () -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)

    val maxUnlocked = save.highestGateCleared + 1
    var selectedGate by remember { mutableIntStateOf(maxUnlocked) }
    val gateList = remember(maxUnlocked) { (1..maxUnlocked).toList().reversed() }

    val previewRng = remember(selectedGate) { Random(selectedGate * 7919L + 17L) }
    val template = remember(selectedGate) { GateTemplate.entries[previewRng.nextInt(GateTemplate.entries.size)] }
    val affix = remember(selectedGate) {
        if (selectedGate >= 2) GateAffix.entries[previewRng.nextInt(GateAffix.entries.size)] else GateAffix.NONE
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(AbyssNavy, Color(0xFF101521))))
            .safeDrawingPadding(),
    ) {
        GothicTopBar(
            title = "LADDER GATES — FARM SELECTOR",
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
            FiligreeCard(
                modifier = Modifier.weight(0.62f).fillMaxHeight(),
                contentPadding = PaddingValues(10.dp),
            ) {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 110.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(gateList) { floor ->
                        val active = floor == selectedGate
                        val isBoss = floor % 10 == 0
                        val isElite = !isBoss && floor % 5 == 0
                        val accent = when {
                            isBoss -> Crimson
                            isElite -> HotMagenta
                            else -> AntiqueGold
                        }
                        Box(
                            modifier = Modifier
                                .height(66.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (active) accent.copy(alpha = 0.22f) else AbyssNavy)
                                .border(if (active) 2.dp else 1.dp, accent.copy(alpha = if (active) 1f else 0.55f), RoundedCornerShape(8.dp))
                                .clickable { selectedGate = floor }
                                .padding(8.dp)
                                .testTag("gate_tile_$floor"),
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text("GATE $floor", style = NumericTextStyle.copy(color = Bone, fontSize = 13.sp))
                                Text(
                                    text = when {
                                        isBoss -> "WARDEN BOSS"
                                        isElite -> "ELITE"
                                        floor == maxUnlocked -> "NEW PUSH"
                                        else -> "CLEARED"
                                    },
                                    style = NumericTextStyle.copy(color = accent, fontSize = 10.sp),
                                )
                            }
                        }
                    }
                }
            }

            FiligreeCard(
                borderColor = if (selectedGate % 10 == 0) Crimson else AntiqueGold,
                modifier = Modifier.weight(0.38f).fillMaxHeight(),
                contentPadding = PaddingValues(14.dp),
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("GATE $selectedGate", style = AbyssalTypography.headlineLarge)
                        Text("Template: ${template.title}", style = AbyssalTypography.bodyLarge)
                        Text("Affix: ${affix.title} — ${affix.desc}", style = AbyssalTypography.bodyMedium)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Portal Quota: ${GameConstants.gateKillQuota(selectedGate)} kills",
                            style = NumericTextStyle.copy(color = ManaCyan, fontSize = 13.sp),
                        )
                        Text(
                            "Enemy Base HP: ${formatCompact(GameConstants.enemyBaseHp(selectedGate).toLong())}",
                            style = NumericTextStyle.copy(color = Crimson, fontSize = 12.sp),
                        )
                        if (selectedGate % 10 == 0) {
                            val wardenName = if ((selectedGate / 10) % 2 == 0) "Arachne-Lilith, The Crimson Widow" else "Malakor, the Abyssal Usurper"
                            Text(
                                "WARDEN: $wardenName (Drops Warden Token)",
                                style = NumericTextStyle.copy(color = HotMagenta, fontSize = 12.sp),
                            )
                        } else if (selectedGate % 5 == 0) {
                            Text("ELITE ENCOUNTER GUARANTEED", style = NumericTextStyle.copy(color = HotMagenta, fontSize = 12.sp))
                        }
                    }
                    OrnateButton(
                        text = "OPEN GATE $selectedGate",
                        onClick = { onLaunchGate(selectedGate) },
                        accentColor = AntiqueGold,
                        testTag = "launch_selected_gate",
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@Composable
fun EndlessSetupScreen(
    save: GameSaveState,
    onLaunchEndless: () -> Unit,
    onToggleMute: () -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(AbyssNavy, Color(0xFF1A0913))))
            .safeDrawingPadding(),
    ) {
        GothicTopBar(
            title = "ENDLESS ABYSS",
            koins = save.koins,
            souls = save.souls,
            level = save.level,
            isMuted = save.settings.isMuted,
            onBack = onBack,
            onToggleMute = onToggleMute,
        )
        Box(
            modifier = Modifier.weight(1f).fillMaxWidth().padding(16.dp),
            contentAlignment = Alignment.Center,
        ) {
            FiligreeCard(
                borderColor = Crimson,
                glowColor = Crimson,
                modifier = Modifier.width(560.dp),
                contentPadding = PaddingValues(18.dp),
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text("THE ENDLESS ARENA", style = AbyssalTypography.headlineLarge.copy(color = Crimson))
                    Text(
                        "One gothic arena, continuous intensifying waves (Intensity = 1 + Kills / 50). No timers, no quotas, no portals. Retreat anytime or fall in battle — every Soul and Koin is kept.",
                        style = AbyssalTypography.bodyLarge,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        RecordStatBox("BEST KILLS", "${save.endlessRecords.bestKills}", Crimson)
                        RecordStatBox("BEST WAVES", "${save.endlessRecords.bestWaves}", AntiqueGold)
                        RecordStatBox("BEST TIME", formatDuration(save.endlessRecords.bestSeconds), ManaCyan)
                    }
                    OrnateButton(
                        text = "ENTER ENDLESS ABYSS",
                        onClick = onLaunchEndless,
                        accentColor = Crimson,
                        testTag = "launch_endless_button",
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@Composable
fun RecordsScreen(
    save: GameSaveState,
    stats: ComputedStats,
    onToggleMute: () -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(AbyssNavy, Color(0xFF0E1320))))
            .safeDrawingPadding(),
    ) {
        GothicTopBar(
            title = "ABYSSAL LEDGER — RECORDS",
            koins = save.koins,
            souls = save.souls,
            level = save.level,
            isMuted = save.settings.isMuted,
            onBack = onBack,
            onToggleMute = onToggleMute,
        )
        Row(
            modifier = Modifier.weight(1f).fillMaxWidth().padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            FiligreeCard(
                borderColor = AntiqueGold,
                modifier = Modifier.weight(1f).fillMaxHeight(),
                contentPadding = PaddingValues(14.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("LADDER & LIFETIME", style = AbyssalTypography.headlineMedium)
                    RecordRow("Power Score", formatCompact(stats.powerScore), HotMagenta)
                    RecordRow("Highest Gate Cleared", "${save.highestGateCleared}", AntiqueGold)
                    RecordRow("Total Enemies Slain", formatCompact(save.totalKills), Bone)
                    RecordRow("Wardens Vanquished", "${save.totalWardensSlain}", Crimson)
                    RecordRow("Fastest Gate 10 Clear", save.fastestGate10Seconds?.let { formatDuration(it) } ?: "—", ManaCyan)
                    RecordRow("Total Expeditions", "${save.totalRuns}", BoneMuted)
                }
            }
            FiligreeCard(
                borderColor = Crimson,
                modifier = Modifier.weight(1f).fillMaxHeight(),
                contentPadding = PaddingValues(14.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("ENDLESS & ECONOMY", style = AbyssalTypography.headlineMedium.copy(color = Crimson))
                    RecordRow("Endless Best Kills", "${save.endlessRecords.bestKills}", Crimson)
                    RecordRow("Endless Best Waves", "${save.endlessRecords.bestWaves}", AntiqueGold)
                    RecordRow("Endless Longest Survival", formatDuration(save.endlessRecords.bestSeconds), ManaCyan)
                    RecordRow("Total Stat Ranks Owned", "${stats.totalRanks}", Bone)
                    RecordRow("Permanent Warden Tokens", "${stats.totalTokens}", HotMagenta)
                    RecordRow("Auras Collected", "${save.ownedAuras.size}", AntiqueGold)
                }
            }
        }
    }
}

@Composable
private fun RecordStatBox(label: String, value: String, color: Color) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(CharcoalElevated)
            .border(1.dp, AntiqueGoldDark, RoundedCornerShape(8.dp))
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Text(label, style = AbyssalTypography.labelMedium.copy(fontSize = 10.sp))
        Text(value, style = NumericTextStyle.copy(color = color, fontSize = 18.sp))
    }
}

@Composable
private fun RecordRow(label: String, value: String, color: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(AbyssNavy.copy(alpha = 0.78f))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = AbyssalTypography.bodyLarge)
        Text(value, style = NumericTextStyle.copy(color = color, fontSize = 14.sp))
    }
}
