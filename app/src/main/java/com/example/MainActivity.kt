package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.screens.AntechamberHubScreen
import com.example.ui.screens.CharacterSelectScreen
import com.example.ui.screens.CharacterSheetScreen
import com.example.ui.screens.CombatScreen
import com.example.ui.screens.EndlessSetupScreen
import com.example.ui.screens.FarmSelectorScreen
import com.example.ui.screens.KinkyKoinShopScreen
import com.example.ui.screens.RecordsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.theme.AbyssalGateTheme
import com.example.ui.viewmodel.AppRoute
import com.example.ui.viewmodel.GameViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: GameViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AbyssalGateTheme {
                AbyssalGateRoot(viewModel = viewModel)
            }
        }
    }
}

@Composable
private fun AbyssalGateRoot(viewModel: GameViewModel) {
    val save by viewModel.saveState.collectAsStateWithLifecycle()
    val stats by viewModel.computedStats.collectAsStateWithLifecycle()
    val route by viewModel.route.collectAsStateWithLifecycle()
    val runConfig by viewModel.runConfig.collectAsStateWithLifecycle()
    val shopFocusStat by viewModel.shopFocusStat.collectAsStateWithLifecycle()
    val robynLine by viewModel.robynLine.collectAsStateWithLifecycle()
    val robynAnim by viewModel.robynAnim.collectAsStateWithLifecycle()
    val tokenChoices by viewModel.tokenChoices.collectAsStateWithLifecycle()
    val nowPlaying by viewModel.audio.nowPlaying.collectAsStateWithLifecycle()
    val trackCount by viewModel.audio.trackCount.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()

    when (route) {
        AppRoute.SPLASH -> SplashScreen(
            onFinished = viewModel::finishSplash,
        )

        AppRoute.HUB -> AntechamberHubScreen(
            save = save,
            stats = stats,
            doorTeaser = viewModel.doorTeaserLine(),
            onNavigate = { target -> viewModel.navigate(target) },
            onEnterNextGate = { viewModel.startLadder(save.highestGateCleared + 1) },
            onToggleMute = viewModel::toggleMute,
        )

        AppRoute.COMBAT -> CombatScreen(
            save = save,
            stats = stats,
            runConfig = runConfig,
            audio = viewModel.audio,
            haptics = viewModel.haptics,
            nowPlaying = nowPlaying,
            hasCustomPlaylist = trackCount > 0,
            onNextTrack = viewModel.audio::nextTrack,
            onShuffleTracks = viewModel.audio::shuffleTracks,
            onToggleMute = viewModel::toggleMute,
            onUpdateSettings = viewModel::updateSettings,
            onCommitOutcome = viewModel::commitCombatOutcome,
            onExitToHub = viewModel::navigateBackToHub,
        )

        AppRoute.SHEET -> CharacterSheetScreen(
            save = save,
            stats = stats,
            onAllocatePoint = viewModel::allocateAttribute,
            onRespecPoints = viewModel::respecAttributes,
            onTogglePin = viewModel::togglePinStat,
            onJumpToShop = { stat -> viewModel.navigate(AppRoute.SHOP, focusStat = stat) },
            onToggleMute = viewModel::toggleMute,
            onBack = viewModel::navigateBackToHub,
        )

        AppRoute.SELECT -> CharacterSelectScreen(
            save = save,
            onSelectHero = viewModel::selectHero,
            onToggleMute = viewModel::toggleMute,
            onBack = viewModel::navigateBackToHub,
        )

        AppRoute.SHOP -> KinkyKoinShopScreen(
            save = save,
            robynLine = robynLine,
            robynAnim = robynAnim,
            focusStat = shopFocusStat,
            tokenChoices = tokenChoices,
            onBuyStat = viewModel::buyStatRank,
            onRefundStat = viewModel::refundStatRank,
            onBuyOrEquipAura = viewModel::buyOrEquipAura,
            onRollTokenChoices = viewModel::rollTokenChoices,
            onClaimTokenStat = viewModel::claimTokenStat,
            onToggleMute = viewModel::toggleMute,
            onBack = viewModel::navigateBackToHub,
        )

        AppRoute.FARM_SELECTOR -> FarmSelectorScreen(
            save = save,
            onLaunchGate = viewModel::startLadder,
            onToggleMute = viewModel::toggleMute,
            onBack = viewModel::navigateBackToHub,
        )

        AppRoute.ENDLESS_SETUP -> EndlessSetupScreen(
            save = save,
            onLaunchEndless = viewModel::startEndless,
            onToggleMute = viewModel::toggleMute,
            onBack = viewModel::navigateBackToHub,
        )

        AppRoute.RECORDS -> RecordsScreen(
            save = save,
            stats = stats,
            onToggleMute = viewModel::toggleMute,
            onBack = viewModel::navigateBackToHub,
        )

        AppRoute.SETTINGS -> SettingsScreen(
            save = save,
            nowPlaying = nowPlaying,
            trackCount = trackCount,
            statusBanner = statusBanner,
            onUpdateSettings = viewModel::updateSettings,
            onMusicFolderPicked = viewModel::onMusicFolderPicked,
            onClearMusicFolder = viewModel::clearMusicFolder,
            onNextTrack = viewModel.audio::nextTrack,
            onShuffleTracks = viewModel.audio::shuffleTracks,
            onExportSaveJson = viewModel::exportSaveJson,
            onImportSaveJson = viewModel::importSaveJson,
            onToggleMute = viewModel::toggleMute,
            onClearBanner = viewModel::clearBanner,
            onBack = viewModel::navigateBackToHub,
        )
    }
}
