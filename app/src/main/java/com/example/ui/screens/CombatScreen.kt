package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.SfxType
import com.example.audio.SynthAudioEngine
import com.example.data.ComputedStats
import com.example.data.CostKind
import com.example.data.GameConstants
import com.example.data.GameSaveState
import com.example.data.GameSettings
import com.example.data.HeroCatalog
import com.example.data.HeroId
import com.example.data.QualityPreset
import com.example.data.SkillDef
import com.example.data.SkillSlot
import com.example.haptics.HapticsController
import com.example.sim.AbyssalSimEngine
import com.example.sim.CombatAssetBank
import com.example.sim.CombatRenderer
import com.example.sim.EnemyRank
import com.example.sim.HudSnapshot
import com.example.sim.SimEvent
import com.example.ui.components.FiligreeCard
import com.example.ui.components.OrnateButton
import com.example.ui.components.WingedPortraitMedallion
import com.example.ui.components.formatCompact
import com.example.ui.components.formatDuration
import com.example.ui.theme.AbyssNavy
import com.example.ui.theme.AbyssalTypography
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.AntiqueGoldDark
import com.example.ui.theme.Bone
import com.example.ui.theme.BoneMuted
import com.example.ui.theme.Charcoal
import com.example.ui.theme.Crimson
import com.example.ui.theme.HotMagenta
import com.example.ui.theme.ManaCyan
import com.example.ui.theme.NumericTextStyle
import com.example.ui.theme.StaminaAmber
import com.example.ui.theme.SuccessGreen
import com.example.ui.viewmodel.ActiveRunConfig
import com.example.ui.viewmodel.CombatMode
import kotlin.math.hypot

@Composable
fun CombatScreen(
    save: GameSaveState,
    stats: ComputedStats,
    runConfig: ActiveRunConfig,
    audio: SynthAudioEngine,
    haptics: HapticsController,
    nowPlaying: String,
    hasCustomPlaylist: Boolean,
    onNextTrack: () -> Unit,
    onShuffleTracks: () -> Unit,
    onToggleMute: () -> Unit,
    onUpdateSettings: ((GameSettings) -> GameSettings) -> Unit,
    onCommitOutcome: (souls: Long, koins: Long, kills: Int, gateCleared: Int, wardens: Int, secs: Int, endless: Boolean, waves: Int, endRun: Boolean) -> Unit,
    onExitToHub: () -> Unit,
) {
    val context = LocalContext.current
    val assets = remember(context) { CombatAssetBank(context) }
    val renderer = remember(assets) { CombatRenderer(assets) }
    val sim = remember(runConfig) {
        AbyssalSimEngine().apply {
            initRun(save, stats, runConfig.mode, runConfig.startingGate)
        }
    }

    var hud by remember(sim) { mutableStateOf(sim.snapshotHud()) }
    var isPaused by remember { mutableStateOf(false) }
    var showSettingsOverlay by remember { mutableStateOf(false) }
    var showOutcomeModal by remember { mutableStateOf(false) }
    var outcomeTitle by remember { mutableStateOf("") }
    var animTick by remember { mutableFloatStateOf(0f) }
    var committedGate by remember { mutableIntStateOf(0) }
    var committedSouls by remember { mutableStateOf(0L) }
    var committedKoins by remember { mutableStateOf(0L) }
    var committedKills by remember { mutableIntStateOf(0) }
    var committedWardens by remember { mutableIntStateOf(0) }

    fun flushDeltaProgress(gateCleared: Int, endRun: Boolean) {
        val snap = sim.snapshotHud()
        val dSouls = (snap.soulsEarned - committedSouls).coerceAtLeast(0L)
        val dKoins = (snap.koinsEarned - committedKoins).coerceAtLeast(0L)
        val dKills = (snap.totalRunKills - committedKills).coerceAtLeast(0)
        val dWardens = (snap.wardensSlain - committedWardens).coerceAtLeast(0)
        committedSouls = snap.soulsEarned
        committedKoins = snap.koinsEarned
        committedKills = snap.totalRunKills
        committedWardens = snap.wardensSlain
        committedGate = maxOf(committedGate, gateCleared)
        onCommitOutcome(
            dSouls,
            dKoins,
            dKills,
            committedGate,
            dWardens,
            snap.elapsedSeconds,
            runConfig.mode == CombatMode.ENDLESS,
            1 + snap.totalRunKills / 25,
            endRun,
        )
    }

    LaunchedEffect(save.settings) {
        sim.updateLiveSettings(save.settings)
    }

    BackHandler {
        when {
            showSettingsOverlay -> showSettingsOverlay = false
            !showOutcomeModal -> isPaused = !isPaused
        }
    }

    // 60Hz Fixed-Timestep Simulation Loop synced to Display VSync
    LaunchedEffect(isPaused, showSettingsOverlay, showOutcomeModal) {
        var lastNanos = 0L
        while (!isPaused && !showSettingsOverlay && !showOutcomeModal) {
            withFrameNanos { frameNanos ->
                if (lastNanos == 0L) lastNanos = frameNanos
                val dt = ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                lastNanos = frameNanos
                animTick += dt

                val events = sim.stepFrame(dt)
                for (ev in events) {
                    when (ev) {
                        is SimEvent.CastSfx -> {
                            when (ev.hero) {
                                HeroId.INFERNO_MAGE -> audio.playSfx(SfxType.SKULL_WHOOSH)
                                HeroId.TOMMY_GUNNER -> audio.playSfx(SfxType.GATLING_RIP)
                                HeroId.SCYTHE_MAIDEN -> {
                                    if (ev.slot == SkillSlot.SKILL_2) audio.playSfx(SfxType.CHAIN_REEL)
                                    else audio.playSfx(SfxType.SCYTHE_RING)
                                }
                            }
                            if (ev.slot != SkillSlot.BASIC) haptics.skillCastPulse()
                        }
                        SimEvent.DeniedSkill -> {
                            audio.playSfx(SfxType.DENY_TICK)
                            haptics.denyTick()
                        }
                        SimEvent.HitConfirm -> audio.playSfx(SfxType.HIT_THUD)
                        SimEvent.UltFired -> {
                            audio.playSfx(SfxType.ULT_BOOM)
                            haptics.ultHeavyPulse()
                        }
                        SimEvent.PortalOpened -> {
                            audio.playSfx(SfxType.PORTAL_HUM)
                            haptics.portalOpenRumble()
                            flushDeltaProgress(gateCleared = sim.gateFloor, endRun = false)
                        }
                        SimEvent.WardenSlain -> {
                            audio.playSfx(SfxType.ULT_BOOM)
                            haptics.wardenKillRumble()
                        }
                        SimEvent.LevelUp -> audio.playSfx(SfxType.LEVEL_UP)
                        SimEvent.GateCleared -> {
                            audio.playSfx(SfxType.PORTAL_HUM)
                            flushDeltaProgress(gateCleared = sim.gateFloor, endRun = false)
                            sim.advanceToNextGate()
                        }
                        SimEvent.PlayerDied -> {
                            flushDeltaProgress(gateCleared = committedGate, endRun = true)
                            outcomeTitle = "FALLEN IN THE ABYSS"
                            showOutcomeModal = true
                        }
                    }
                }
                hud = sim.snapshotHud()
            }
        }
    }

    val skills = remember(hud.hero) { HeroCatalog.skillsFor(hud.hero) }

    Box(modifier = Modifier.fillMaxSize().background(AbyssNavy)) {
        // 1. Dedicated 2.5D Render Surface
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .testTag("combat_canvas"),
        ) {
            val t = animTick
            renderer.render(
                scope = this,
                sim = sim,
                equippedAura = save.equippedAura,
                settings = save.settings,
                animTime = t,
            )
        }

        // 2. Box-Free Concept-Art Gothic HUD Overlay
        Box(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 10.dp, vertical = 6.dp),
        ) {
            // TOP-LEFT: Floating Winged Portrait + Tapered Beveled Gauges + Relic Strip (Zero box container)
            Row(
                modifier = Modifier.align(Alignment.TopStart),
                verticalAlignment = Alignment.Top,
            ) {
                Box(contentAlignment = Alignment.BottomCenter) {
                    WingedPortraitMedallion(
                        portraitRes = hud.hero.portraitRes,
                        contentDescription = hud.hero.title,
                        accentColor = AntiqueGold,
                        size = 66.dp,
                    )
                    // Sculpted LV Shield Badge
                    Box(
                        modifier = Modifier
                            .offset(y = 4.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xEE101520))
                            .border(1.2.dp, AntiqueGold, RoundedCornerShape(6.dp))
                            .padding(horizontal = 6.dp, vertical = 1.dp),
                    ) {
                        Text(
                            text = "LV ${hud.level}",
                            style = NumericTextStyle.copy(color = AntiqueGold, fontSize = 10.sp, fontWeight = FontWeight.Bold),
                        )
                    }
                }

                Spacer(Modifier.width(4.dp))

                Column(
                    modifier = Modifier.padding(top = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    TaperedGothicBar(
                        label = "HP ${hud.hp.toInt()} / ${hud.maxHp.toInt()}",
                        fraction = (hud.hp / hud.maxHp.coerceAtLeast(1.0)).toFloat(),
                        fillColors = listOf(Color(0xFFB31932), Crimson),
                        widthDp = 152,
                        heightDp = 14,
                    )
                    TaperedGothicBar(
                        label = "${hud.mana.toInt()} / ${hud.maxMana.toInt()}",
                        fraction = (hud.mana / hud.maxMana.coerceAtLeast(1.0)).toFloat(),
                        fillColors = listOf(Color(0xFF196DB8), ManaCyan),
                        widthDp = 134,
                        heightDp = 11,
                    )
                    TaperedGothicBar(
                        label = "${hud.stamina.toInt()} / ${hud.maxStamina.toInt()}",
                        fraction = (hud.stamina / hud.maxStamina.coerceAtLeast(1.0)).toFloat(),
                        fillColors = listOf(Color(0xFF288B8C), StaminaAmber),
                        widthDp = 118,
                        heightDp = 10,
                    )

                    Spacer(Modifier.height(1.dp))

                    // Relic + Equipped Aura mini slots (matches Weapon & Passive Slots in concept mockup)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        HudPassiveSlot(
                            iconRes = hud.hero.relicRes,
                            contentDescription = "${hud.hero.title} Relic",
                            accent = AntiqueGold,
                        )
                        if (save.equippedAura != null) {
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(Color(0xCC0D121D))
                                    .border(1.dp, save.equippedAura.primaryColor, RoundedCornerShape(4.dp)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(save.equippedAura.primaryColor),
                                )
                            }
                        }
                    }
                }
            }

            // TOP-CENTER: Sculpted Filigree Crest Banner (Timer + Kill Counter + Gate Banner + Boss HP)
            Column(
                modifier = Modifier.align(Alignment.TopCenter),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .width(216.dp)
                        .height(54.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height
                        val crest = Path().apply {
                            moveTo(0f, 3f)
                            lineTo(w, 3f)
                            lineTo(w * 0.86f, h * 0.54f)
                            lineTo(w * 0.72f, h * 0.92f)
                            lineTo(w * 0.5f, h)
                            lineTo(w * 0.28f, h * 0.92f)
                            lineTo(w * 0.14f, h * 0.54f)
                            close()
                        }
                        drawPath(
                            crest,
                            Brush.verticalGradient(listOf(Color(0xE6141A28), Color(0xEC090D16))),
                        )
                        drawPath(crest, AntiqueGold.copy(alpha = 0.85f), style = Stroke(1.6.dp.toPx()))
                        // Cyan diamond keystone at top
                        val dx = w * 0.5f
                        val dy = 4.dp.toPx()
                        val dia = Path().apply {
                            moveTo(dx, dy - 4.dp.toPx())
                            lineTo(dx + 4.dp.toPx(), dy)
                            lineTo(dx, dy + 4.dp.toPx())
                            lineTo(dx - 4.dp.toPx(), dy)
                            close()
                        }
                        drawPath(dia, ManaCyan)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = formatDuration(hud.elapsedSeconds),
                            style = NumericTextStyle.copy(
                                fontSize = 18.sp,
                                color = Bone,
                                shadow = Shadow(Color.Black, Offset(0f, 2f), 4f),
                            ),
                        )
                        Text(
                            text = if (hud.mode == CombatMode.LADDER) {
                                "G${hud.gateFloor} · KILL ${hud.kills}/${hud.quota}"
                            } else {
                                "ENDLESS · KILL ${hud.totalRunKills}"
                            },
                            style = NumericTextStyle.copy(
                                fontSize = 10.sp,
                                color = if (hud.portalOpen) SuccessGreen else AntiqueGold,
                            ),
                        )
                    }
                }
                Text(
                    text = "${hud.template.title} · ${hud.affix.title}",
                    style = AbyssalTypography.bodyMedium.copy(
                        fontSize = 9.sp,
                        color = BoneMuted,
                        shadow = Shadow(Color.Black, Offset(0f, 1f), 4f),
                    ),
                )

                if (hud.activeBossName != null) {
                    Spacer(Modifier.height(4.dp))
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .width(236.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xD80A0D16))
                            .border(1.2.dp, Crimson, RoundedCornerShape(6.dp))
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                    ) {
                        Text(
                            text = hud.activeBossName!!.uppercase(),
                            style = AbyssalTypography.labelMedium.copy(color = Crimson, fontSize = 10.sp),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(Charcoal),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(hud.activeBossHpFraction)
                                    .fillMaxHeight()
                                    .background(Brush.horizontalGradient(listOf(Crimson, HotMagenta))),
                            )
                        }
                    }
                }
            }

            // TOP-RIGHT: Ornate Bronze Minimap + Orbiting Circular Pause/Settings/Mute Medallions
            Row(
                modifier = Modifier.align(Alignment.TopEnd),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                // Circular Bronze Radar Minimap
                Box(
                    modifier = Modifier
                        .size(78.dp)
                        .clip(CircleShape)
                        .background(Color(0xDD0B101B))
                        .border(2.dp, AntiqueGold, CircleShape),
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val cx = size.width * 0.5f
                        val cy = size.height * 0.5f
                        drawCircle(
                            color = AntiqueGoldDark.copy(alpha = 0.45f),
                            radius = size.minDimension * 0.44f,
                            style = Stroke(1.dp.toPx()),
                        )
                        val scaleX = (size.width * 0.44f) / AbyssalSimEngine.ARENA_HALF_W
                        val scaleY = (size.height * 0.44f) / AbyssalSimEngine.ARENA_HALF_H
                        if (sim.portalOpen) {
                            drawCircle(
                                ManaCyan,
                                4.5f,
                                Offset(cx + sim.portalX * scaleX, cy + sim.portalY * scaleY),
                            )
                        }
                        for (e in sim.enemies) {
                            if (!e.active) continue
                            val col = when (e.rank) {
                                EnemyRank.WARDEN_MALAKOR, EnemyRank.WARDEN_ARACHNE -> HotMagenta
                                EnemyRank.ELITE -> AntiqueGold
                                else -> Crimson
                            }
                            drawCircle(
                                col,
                                if (e.rank == EnemyRank.NORMAL) 2f else 4f,
                                Offset(cx + e.x * scaleX, cy + e.y * scaleY),
                            )
                        }
                        drawCircle(Color.White, 3.5f, Offset(cx + sim.playerX * scaleX, cy + sim.playerY * scaleY))
                    }
                }

                // Floating Metallic Circular Utility Buttons (Pause, Settings, Mute)
                Column(verticalArrangement = Arrangement.spacedBy((-6).dp)) {
                    Row {
                        HudCircleUtilityButton(
                            icon = Icons.Default.Pause,
                            tint = AntiqueGold,
                            contentDescription = "Pause",
                            testTag = "combat_pause_button",
                            onClick = { isPaused = true },
                        )
                        HudCircleUtilityButton(
                            icon = if (save.settings.isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                            tint = if (save.settings.isMuted) Crimson else AntiqueGold,
                            contentDescription = if (save.settings.isMuted) "Unmute Audio" else "Mute Audio",
                            testTag = "mute_button",
                            onClick = onToggleMute,
                        )
                    }
                    HudCircleUtilityButton(
                        icon = Icons.Default.Settings,
                        tint = Bone,
                        contentDescription = "Settings",
                        testTag = "combat_settings_button",
                        onClick = { showSettingsOverlay = true },
                    )
                }
            }

            // BOTTOM CONTROLS: Respects Left-Hand Mirror Mode cleanly
            val joystickBlock: @Composable () -> Unit = {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (hud.mode == CombatMode.ENDLESS) {
                        OrnateButton(
                            text = "RETREAT",
                            onClick = {
                                flushDeltaProgress(gateCleared = committedGate, endRun = true)
                                outcomeTitle = "RETREATED WITH SPOILS"
                                showOutcomeModal = true
                            },
                            accentColor = SuccessGreen,
                            testTag = "endless_retreat_button",
                        )
                    } else if (hud.portalOpen) {
                        OrnateButton(
                            text = "NEXT GATE",
                            onClick = {
                                audio.playSfx(SfxType.PORTAL_HUM)
                                flushDeltaProgress(gateCleared = sim.gateFloor, endRun = false)
                                sim.advanceToNextGate()
                            },
                            accentColor = ManaCyan,
                            testTag = "enter_portal_button",
                        )
                    }

                    RunicVirtualJoystick(
                        accent = hud.hero.accentColor,
                        onVectorChange = { vx, vy -> sim.updateInput(vx, vy) },
                    )
                }
            }

            val radialSkillsBlock: @Composable () -> Unit = {
                RadialSkillCluster(
                    skills = skills,
                    hud = hud,
                    stats = stats,
                    mirrored = save.settings.leftHandMode,
                    onToggleAuto = { sim.setAutoBasic(!hud.autoBasic) },
                    onCast = { slot -> sim.triggerSkill(slot) },
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                if (save.settings.leftHandMode) {
                    radialSkillsBlock()
                    joystickBlock()
                } else {
                    joystickBlock()
                    radialSkillsBlock()
                }
            }
        }

        // 3. Pause Modal with MP3 Now Playing & Controls
        if (isPaused && !showSettingsOverlay && !showOutcomeModal) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(AbyssNavy.copy(alpha = 0.78f))
                    .clickable(enabled = false) {},
                contentAlignment = Alignment.Center,
            ) {
                FiligreeCard(
                    borderColor = AntiqueGold,
                    modifier = Modifier.width(420.dp),
                    contentPadding = PaddingValues(16.dp),
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text("PAUSED", style = AbyssalTypography.headlineMedium)
                        Text(
                            text = "Earned this run: ${formatCompact(hud.soulsEarned)} Souls · ${formatCompact(hud.koinsEarned)}K · ${hud.totalRunKills} Kills",
                            style = NumericTextStyle.copy(color = ManaCyan, fontSize = 12.sp),
                            textAlign = TextAlign.Center,
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(AbyssNavy)
                                .border(1.dp, AntiqueGoldDark, RoundedCornerShape(8.dp))
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text("NOW PLAYING", style = AbyssalTypography.labelMedium.copy(fontSize = 9.sp, color = AntiqueGold))
                                Text(nowPlaying, style = AbyssalTypography.bodyMedium.copy(color = Bone), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            if (hasCustomPlaylist) {
                                IconButton(onClick = onShuffleTracks) {
                                    Icon(Icons.Default.Shuffle, contentDescription = "Shuffle MP3s", tint = AntiqueGold)
                                }
                                IconButton(onClick = onNextTrack) {
                                    Icon(Icons.Default.SkipNext, contentDescription = "Next Track", tint = AntiqueGold)
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OrnateButton(
                                text = "RESUME",
                                onClick = { isPaused = false },
                                accentColor = AntiqueGold,
                                modifier = Modifier.weight(1f),
                            )
                            OrnateButton(
                                text = "RETURN TO HUB",
                                onClick = {
                                    flushDeltaProgress(gateCleared = committedGate, endRun = true)
                                    onExitToHub()
                                },
                                accentColor = Crimson,
                                testTag = "pause_exit_button",
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }

        // 3B. In-Combat Quick Settings Overlay (preserves active arena state)
        if (showSettingsOverlay && !showOutcomeModal) {
            val s = save.settings
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(AbyssNavy.copy(alpha = 0.80f))
                    .clickable(enabled = false) {},
                contentAlignment = Alignment.Center,
            ) {
                FiligreeCard(
                    borderColor = AntiqueGold,
                    modifier = Modifier.width(460.dp),
                    contentPadding = PaddingValues(16.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("COMBAT SETTINGS", style = AbyssalTypography.headlineMedium)

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            QualityPreset.entries.forEach { preset ->
                                val active = s.qualityPreset == preset
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(if (active) AntiqueGold.copy(alpha = 0.24f) else AbyssNavy)
                                        .border(1.dp, if (active) AntiqueGold else AntiqueGoldDark, RoundedCornerShape(6.dp))
                                        .clickable { onUpdateSettings { it.copy(qualityPreset = preset) } },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = preset.label,
                                        style = AbyssalTypography.labelLarge.copy(color = if (active) AntiqueGold else BoneMuted),
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Camera Shake ${(s.shakeIntensity * 100).toInt()}%", style = AbyssalTypography.bodyMedium)
                            Slider(
                                value = s.shakeIntensity,
                                onValueChange = { v -> onUpdateSettings { it.copy(shakeIntensity = v) } },
                                modifier = Modifier.width(210.dp),
                                colors = SliderDefaults.colors(
                                    thumbColor = AntiqueGold,
                                    activeTrackColor = AntiqueGold,
                                    inactiveTrackColor = Charcoal,
                                ),
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Music ${(s.musicVolume * 100).toInt()}%", style = AbyssalTypography.bodyMedium)
                            Slider(
                                value = s.musicVolume,
                                onValueChange = { v -> onUpdateSettings { it.copy(musicVolume = v) } },
                                modifier = Modifier.width(210.dp),
                                colors = SliderDefaults.colors(
                                    thumbColor = ManaCyan,
                                    activeTrackColor = ManaCyan,
                                    inactiveTrackColor = Charcoal,
                                ),
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Left-Hand HUD Mirror", style = AbyssalTypography.bodyMedium)
                            Switch(
                                checked = s.leftHandMode,
                                onCheckedChange = { on -> onUpdateSettings { it.copy(leftHandMode = on) } },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = AbyssNavy,
                                    checkedTrackColor = AntiqueGold,
                                    uncheckedThumbColor = BoneMuted,
                                    uncheckedTrackColor = Charcoal,
                                ),
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Damage Numbers", style = AbyssalTypography.bodyMedium)
                            Switch(
                                checked = s.showDamageNumbers,
                                onCheckedChange = { on -> onUpdateSettings { it.copy(showDamageNumbers = on) } },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = AbyssNavy,
                                    checkedTrackColor = AntiqueGold,
                                    uncheckedThumbColor = BoneMuted,
                                    uncheckedTrackColor = Charcoal,
                                ),
                            )
                        }

                        OrnateButton(
                            text = "BACK TO BATTLE",
                            onClick = { showSettingsOverlay = false },
                            accentColor = AntiqueGold,
                            testTag = "combat_settings_close",
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }

        // 4. Death or Retreat Outcome Modal (Everything Earned Is Kept!)
        if (showOutcomeModal) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(AbyssNavy.copy(alpha = 0.84f)),
                contentAlignment = Alignment.Center,
            ) {
                FiligreeCard(
                    borderColor = if (outcomeTitle.contains("FALLEN")) Crimson else SuccessGreen,
                    modifier = Modifier.width(420.dp),
                    contentPadding = PaddingValues(18.dp),
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(outcomeTitle, style = AbyssalTypography.headlineMedium)
                        Text(
                            text = "Death never taxes — every Soul, Koin, and Warden Token is kept.",
                            style = AbyssalTypography.bodyMedium,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = "+${formatCompact(hud.soulsEarned)} Souls   ·   +${formatCompact(hud.koinsEarned)}K   ·   ${hud.totalRunKills} Kills",
                            style = NumericTextStyle.copy(color = AntiqueGold, fontSize = 14.sp),
                        )
                        if (hud.wardensSlain > 0) {
                            Text(
                                text = "+${hud.wardensSlain} WARDEN TOKEN(S) EARNED!",
                                style = NumericTextStyle.copy(color = HotMagenta, fontSize = 13.sp),
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        OrnateButton(
                            text = "RETURN TO ANTECHAMBER",
                            onClick = onExitToHub,
                            accentColor = AntiqueGold,
                            testTag = "outcome_return_hub",
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TaperedGothicBar(
    label: String,
    fraction: Float,
    fillColors: List<Color>,
    widthDp: Int,
    heightDp: Int,
) {
    val clamped = fraction.coerceIn(0f, 1f)
    Box(
        modifier = Modifier
            .width(widthDp.dp)
            .height(heightDp.dp),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val skew = h * 0.55f
            val shell = Path().apply {
                moveTo(0f, 0f)
                lineTo(w, 0f)
                lineTo((w - skew).coerceAtLeast(0f), h)
                lineTo(0f, h)
                close()
            }
            drawPath(shell, Color(0xDD090C14))
            clipPath(shell) {
                val fw = w * clamped
                if (fw > 1f) {
                    drawRect(
                        brush = Brush.horizontalGradient(fillColors),
                        size = androidx.compose.ui.geometry.Size(fw, h),
                    )
                    // Top metallic highlight shimmer
                    drawRect(
                        color = Color.White.copy(alpha = 0.22f),
                        size = androidx.compose.ui.geometry.Size(fw, h * 0.26f),
                    )
                }
            }
            drawPath(shell, AntiqueGold.copy(alpha = 0.78f), style = Stroke(1.3.dp.toPx()))
        }
        Text(
            text = label,
            style = NumericTextStyle.copy(
                fontSize = (heightDp - 4).coerceAtLeast(8).sp,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                shadow = Shadow(Color.Black, Offset(0f, 1f), 3f),
            ),
        )
    }
}

@Composable
private fun HudPassiveSlot(
    iconRes: Int,
    contentDescription: String,
    accent: Color,
) {
    Box(
        modifier = Modifier
            .size(24.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(Color(0xD40A0E17))
            .border(1.1.dp, accent.copy(alpha = 0.85f), RoundedCornerShape(4.dp))
            .padding(2.dp),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(iconRes),
            contentDescription = contentDescription,
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@Composable
private fun HudCircleUtilityButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    contentDescription: String,
    testTag: String,
    onClick: () -> Unit,
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier.testTag(testTag),
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(Color(0xD80A0E17))
                .border(1.5.dp, AntiqueGold, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(19.dp),
            )
        }
    }
}

@Composable
private fun RunicVirtualJoystick(
    accent: Color,
    onVectorChange: (Float, Float) -> Unit,
) {
    var knobOffset by remember { mutableStateOf(Offset.Zero) }
    val maxRadiusPx = 110f

    Box(
        modifier = Modifier
            .size(126.dp)
            .testTag("virtual_joystick")
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { },
                    onDragEnd = {
                        knobOffset = Offset.Zero
                        onVectorChange(0f, 0f)
                    },
                    onDragCancel = {
                        knobOffset = Offset.Zero
                        onVectorChange(0f, 0f)
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        val next = knobOffset + dragAmount
                        val dist = hypot(next.x, next.y)
                        knobOffset = if (dist > maxRadiusPx) {
                            Offset(next.x / dist * maxRadiusPx, next.y / dist * maxRadiusPx)
                        } else next
                        onVectorChange(knobOffset.x / maxRadiusPx, knobOffset.y / maxRadiusPx)
                    },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(size.width / 2f, size.height / 2f)
            val r = size.minDimension * 0.44f
            drawCircle(AbyssNavy.copy(alpha = 0.50f), r, c)
            drawCircle(AntiqueGold.copy(alpha = 0.80f), r, c, style = Stroke(2.2.dp.toPx()))
            drawCircle(accent.copy(alpha = 0.45f), r * 0.72f, c, style = Stroke(1.5.dp.toPx()))
            for (dir in listOf(Offset(0f, -r), Offset(r, 0f), Offset(0f, r), Offset(-r, 0f))) {
                drawCircle(ManaCyan, 3.dp.toPx(), c + dir)
            }
            val thumbCenter = c + Offset(
                (knobOffset.x / maxRadiusPx) * r * 0.65f,
                (knobOffset.y / maxRadiusPx) * r * 0.65f,
            )
            drawCircle(
                brush = Brush.radialGradient(listOf(AntiqueGold, Charcoal), center = thumbCenter, radius = 24.dp.toPx()),
                radius = 22.dp.toPx(),
                center = thumbCenter,
            )
            drawCircle(AntiqueGold, 22.dp.toPx(), thumbCenter, style = Stroke(1.5.dp.toPx()))
        }
    }
}

@Composable
private fun RadialSkillCluster(
    skills: List<SkillDef>,
    hud: HudSnapshot,
    stats: ComputedStats,
    mirrored: Boolean,
    onToggleAuto: () -> Unit,
    onCast: (SkillSlot) -> Unit,
) {
    val clusterW = 264.dp
    fun px(x: Dp, width: Dp): Dp = if (mirrored) (clusterW - x - width) else x

    Box(
        modifier = Modifier
            .width(clusterW)
            .height(216.dp),
    ) {
        val basic = skills[0]
        val s1 = skills[1]
        val s2 = skills[2]
        val s3 = skills[3]
        val s4 = skills[4]
        val ult = skills[5]

        // Winged Ultimate perched above the radial arc
        Box(modifier = Modifier.offset(x = px(6.dp, 88.dp), y = 4.dp)) {
            WingedUltButton(
                skill = ult,
                gauge = hud.ultGauge,
                accent = hud.hero.accentColor,
                onCast = { onCast(SkillSlot.ULT) },
            )
        }

        // Radial Arc of 4 Skills orbiting the Basic Attack Medallion
        // S4 (Top-Right over Basic)
        Box(modifier = Modifier.offset(x = px(188.dp, 56.dp), y = 14.dp)) {
            SkillActionButton(s4, hud, stats, sizeDp = 54) { onCast(SkillSlot.SKILL_4) }
        }
        // S3 (Upper-Center-Left of Basic)
        Box(modifier = Modifier.offset(x = px(114.dp, 56.dp), y = 24.dp)) {
            SkillActionButton(s3, hud, stats, sizeDp = 54) { onCast(SkillSlot.SKILL_3) }
        }
        // S2 (Mid-Left of Basic)
        Box(modifier = Modifier.offset(x = px(60.dp, 56.dp), y = 78.dp)) {
            SkillActionButton(s2, hud, stats, sizeDp = 54) { onCast(SkillSlot.SKILL_2) }
        }
        // S1 (Lower-Left of Basic)
        Box(modifier = Modifier.offset(x = px(44.dp, 56.dp), y = 142.dp)) {
            SkillActionButton(s1, hud, stats, sizeDp = 54) { onCast(SkillSlot.SKILL_1) }
        }

        // Heroic Large Basic Attack Medallion anchored bottom-corner
        Box(modifier = Modifier.offset(x = px(124.dp, 80.dp), y = 112.dp)) {
            SkillActionButton(
                skill = basic,
                hud = hud,
                stats = stats,
                sizeDp = 78,
                onCast = { onCast(SkillSlot.BASIC) },
            )
        }

        // Circular Metallic AUTO Toggle tucked cleanly beside Basic (concept art layout)
        val autoOn = hud.autoBasic
        Box(
            modifier = Modifier
                .offset(x = px(212.dp, 48.dp), y = 152.dp)
                .size(48.dp)
                .clip(CircleShape)
                .background(if (autoOn) Color(0xE8261D0B) else Color(0xDD0B101B))
                .border(1.8.dp, if (autoOn) AntiqueGold else AntiqueGoldDark, CircleShape)
                .clickable(onClick = onToggleAuto)
                .testTag("auto_basic_button"),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = if (autoOn) "AUTO\nON" else "AUTO",
                style = NumericTextStyle.copy(
                    color = if (autoOn) AntiqueGold else BoneMuted,
                    fontSize = 9.sp,
                    lineHeight = 10.sp,
                    fontWeight = FontWeight.Bold,
                ),
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun SkillActionButton(
    skill: SkillDef,
    hud: HudSnapshot,
    stats: ComputedStats,
    sizeDp: Int = 56,
    onCast: () -> Unit,
) {
    val effCost = stats.effectiveSkillCost(skill)
    val affordable = when (skill.costKind) {
        CostKind.FREE -> true
        CostKind.MAGIC -> hud.mana >= effCost
        CostKind.MAGIC_CHANNEL -> hud.mana >= effCost * 0.25
        CostKind.STAMINA -> hud.stamina >= effCost
        CostKind.ULT_GAUGE -> hud.ultGauge >= GameConstants.ULT_MAX_GAUGE
    }
    val channelActive = skill.costKind == CostKind.MAGIC_CHANNEL && hud.beamChannelActive
    val costColor = when (skill.costKind) {
        CostKind.MAGIC, CostKind.MAGIC_CHANNEL -> ManaCyan
        CostKind.STAMINA -> StaminaAmber
        else -> AntiqueGold
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(sizeDp.dp)
            .testTag("skill_btn_${skill.slot.name.lowercase()}")
            .clickable(onClick = onCast),
    ) {
        Box(
            modifier = Modifier
                .size(sizeDp.dp)
                .alpha(if (affordable) 1f else 0.42f)
                .border(
                    width = if (channelActive) 2.5.dp else 1.2.dp,
                    color = if (channelActive) HotMagenta else Color.Transparent,
                    shape = CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = painterResource(skill.iconRes),
                contentDescription = skill.name,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize(),
            )
        }
        if (skill.costKind != CostKind.FREE) {
            Text(
                text = if (skill.costKind == CostKind.MAGIC_CHANNEL) "${effCost.toInt()}/s" else "${effCost.toInt()}",
                style = NumericTextStyle.copy(
                    fontSize = 9.sp,
                    color = if (affordable) costColor else Crimson,
                    shadow = Shadow(Color.Black, Offset(0f, 1f), 3f),
                ),
            )
        }
    }
}

@Composable
private fun WingedUltButton(
    skill: SkillDef,
    gauge: Float,
    accent: Color,
    onCast: () -> Unit,
) {
    val ready = gauge >= GameConstants.ULT_MAX_GAUGE
    val pct = (gauge / GameConstants.ULT_MAX_GAUGE).coerceIn(0f, 1f)
    Box(
        modifier = Modifier
            .size(width = 88.dp, height = 62.dp)
            .testTag("skill_btn_ult")
            .clickable(onClick = onCast),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(skill.iconRes),
            contentDescription = skill.name,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .alpha(if (ready) 1f else 0.48f),
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .clip(RoundedCornerShape(4.dp))
                .background(Color(0xE00A0E17))
                .border(1.dp, if (ready) accent else AntiqueGoldDark, RoundedCornerShape(4.dp))
                .padding(horizontal = 6.dp, vertical = 1.dp),
        ) {
            Text(
                text = if (ready) "IGNITED!" else "${(pct * 100).toInt()}%",
                style = NumericTextStyle.copy(
                    color = if (ready) accent else Bone,
                    fontSize = 9.sp,
                ),
            )
        }
    }
}
