package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DamageNumberSize
import com.example.data.GameSaveState
import com.example.data.GameSettings
import com.example.data.QualityPreset
import com.example.ui.components.FiligreeCard
import com.example.ui.components.GothicTopBar
import com.example.ui.components.OrnateButton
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
import com.example.ui.theme.SuccessGreen

@Composable
fun SettingsScreen(
    save: GameSaveState,
    nowPlaying: String,
    trackCount: Int,
    statusBanner: String?,
    onUpdateSettings: ((GameSettings) -> GameSettings) -> Unit,
    onMusicFolderPicked: (Uri) -> Unit,
    onClearMusicFolder: () -> Unit,
    onNextTrack: () -> Unit,
    onShuffleTracks: () -> Unit,
    onExportSaveJson: () -> String,
    onImportSaveJson: (String) -> Boolean,
    onToggleMute: () -> Unit,
    onClearBanner: () -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val settings = save.settings

    val folderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) onMusicFolderPicked(uri)
    }

    val importPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val text = runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()
            if (text != null) onImportSaveJson(text)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(AbyssNavy, Color(0xFF0E131F))))
            .safeDrawingPadding(),
    ) {
        GothicTopBar(
            title = "SANCTUM SETTINGS",
            koins = save.koins,
            souls = save.souls,
            level = save.level,
            isMuted = settings.isMuted,
            onBack = onBack,
            onToggleMute = onToggleMute,
            trailingContent = {
                if (statusBanner != null) {
                    Text(
                        text = statusBanner,
                        style = AbyssalTypography.labelMedium.copy(color = SuccessGreen),
                        modifier = Modifier.clickable { onClearBanner() },
                    )
                }
            },
        )

        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Left: Visuals, Controls, Haptics
            FiligreeCard(
                modifier = Modifier.weight(1f).fillMaxHeight(),
                contentPadding = PaddingValues(12.dp),
            ) {
                Column(
                    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text("GRAPHICS & CONTROLS", style = AbyssalTypography.titleLarge.copy(color = AntiqueGold))

                    Text("Quality Preset (Enemy Cap & Particles)", style = AbyssalTypography.bodyMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        QualityPreset.entries.forEach { preset ->
                            val active = settings.qualityPreset == preset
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
                                Text(preset.label, style = AbyssalTypography.labelLarge.copy(color = if (active) AntiqueGold else BoneMuted))
                            }
                        }
                    }

                    SliderRow("Camera Shake", settings.shakeIntensity) { v ->
                        onUpdateSettings { it.copy(shakeIntensity = v) }
                    }

                    ToggleRow("Damage Numbers", settings.showDamageNumbers) { on ->
                        onUpdateSettings { it.copy(showDamageNumbers = on) }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        DamageNumberSize.entries.forEach { sz ->
                            val active = settings.damageNumberSize == sz
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (active) Crimson.copy(alpha = 0.24f) else AbyssNavy)
                                    .border(1.dp, if (active) Crimson else AntiqueGoldDark, RoundedCornerShape(6.dp))
                                    .clickable { onUpdateSettings { it.copy(damageNumberSize = sz) } },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(sz.label, style = AbyssalTypography.labelMedium.copy(color = if (active) Bone else BoneMuted))
                            }
                        }
                    }

                    ToggleRow("Left-Hand HUD Mirror", settings.leftHandMode) { on ->
                        onUpdateSettings { it.copy(leftHandMode = on) }
                    }

                    ToggleRow("Haptics Vibration", settings.hapticsEnabled) { on ->
                        onUpdateSettings { it.copy(hapticsEnabled = on) }
                    }
                    SliderRow("Haptics Intensity", settings.hapticsIntensity) { v ->
                        onUpdateSettings { it.copy(hapticsIntensity = v) }
                    }
                }
            }

            // Right: Audio, SAF MP3 Folder, Atomic JSON Save Export/Import
            FiligreeCard(
                modifier = Modifier.weight(1f).fillMaxHeight(),
                contentPadding = PaddingValues(12.dp),
            ) {
                Column(
                    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text("AUDIO & CUSTOM MP3 FOLDER", style = AbyssalTypography.titleLarge.copy(color = AntiqueGold))

                    SliderRow("Music Volume", settings.musicVolume) { v ->
                        onUpdateSettings { it.copy(musicVolume = v) }
                    }
                    SliderRow("SFX Volume", settings.sfxVolume) { v ->
                        onUpdateSettings { it.copy(sfxVolume = v) }
                    }
                    ToggleRow("Global Mute", settings.isMuted) { on ->
                        onUpdateSettings { it.copy(isMuted = on) }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(AbyssNavy)
                            .border(1.dp, AntiqueGoldDark, RoundedCornerShape(8.dp))
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text("NOW PLAYING ($trackCount MP3s)", style = AbyssalTypography.labelMedium.copy(color = ManaCyan))
                        Text(nowPlaying, style = AbyssalTypography.bodyLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OrnateButton(
                                text = "PICK MP3 FOLDER",
                                onClick = { folderPicker.launch(null) },
                                accentColor = ManaCyan,
                                testTag = "pick_music_folder_button",
                                modifier = Modifier.weight(1f),
                            )
                            if (settings.customMusicUri != null) {
                                OrnateButton(
                                    text = "NEXT",
                                    onClick = onNextTrack,
                                    accentColor = AntiqueGold,
                                )
                                OrnateButton(
                                    text = "SHUFFLE",
                                    onClick = onShuffleTracks,
                                    accentColor = AntiqueGold,
                                )
                                OrnateButton(
                                    text = "DRONE",
                                    onClick = onClearMusicFolder,
                                    accentColor = BoneMuted,
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(4.dp))
                    Text("ATOMIC SAVE EXPORT / IMPORT", style = AbyssalTypography.titleLarge.copy(color = HotMagenta))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OrnateButton(
                            text = "EXPORT JSON",
                            onClick = {
                                val json = onExportSaveJson()
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "application/json"
                                    putExtra(Intent.EXTRA_SUBJECT, "Abyssal Gate Save Backup")
                                    putExtra(Intent.EXTRA_TEXT, json)
                                }
                                context.startActivity(Intent.createChooser(intent, "Export Abyssal Gate Save"))
                            },
                            accentColor = AntiqueGold,
                            testTag = "export_save_button",
                            modifier = Modifier.weight(1f),
                        )
                        OrnateButton(
                            text = "IMPORT JSON",
                            onClick = { importPicker.launch(arrayOf("application/json", "text/plain", "*/*")) },
                            accentColor = HotMagenta,
                            testTag = "import_save_button",
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SliderRow(label: String, value: Float, onValueChange: (Float) -> Unit) {
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = AbyssalTypography.bodyLarge)
            Text("${(value * 100).toInt()}%", style = NumericTextStyle.copy(color = AntiqueGold, fontSize = 12.sp))
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            colors = SliderDefaults.colors(
                thumbColor = AntiqueGold,
                activeTrackColor = AntiqueGold,
                inactiveTrackColor = Charcoal,
            ),
        )
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = AbyssalTypography.bodyLarge)
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = AbyssNavy,
                checkedTrackColor = AntiqueGold,
                uncheckedThumbColor = BoneMuted,
                uncheckedTrackColor = Charcoal,
            ),
        )
    }
}
