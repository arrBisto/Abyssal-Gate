package com.example.ui.viewmodel

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.SfxType
import com.example.audio.SynthAudioEngine
import com.example.data.AuraId
import com.example.data.BarkContext
import com.example.data.ComputedStats
import com.example.data.GameConstants
import com.example.data.GameSaveState
import com.example.data.GameSettings
import com.example.data.HeroId
import com.example.data.ProgressionMath
import com.example.data.RobynAnimationState
import com.example.data.RobynBarkEngine
import com.example.data.StatId
import com.example.haptics.HapticsController
import com.example.save.SaveRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AppRoute {
    SPLASH,
    HUB,
    COMBAT,
    SHEET,
    SELECT,
    SHOP,
    FARM_SELECTOR,
    ENDLESS_SETUP,
    SETTINGS,
    RECORDS,
}

enum class CombatMode {
    LADDER,
    ENDLESS,
}

data class ActiveRunConfig(
    val mode: CombatMode = CombatMode.LADDER,
    val startingGate: Int = 1,
)

class GameViewModel(application: Application) : AndroidViewModel(application) {
    private val saveRepo = SaveRepository(application)
    val audio = SynthAudioEngine(application)
    val haptics = HapticsController(application)
    private val barkEngine = RobynBarkEngine()

    private val _saveState = MutableStateFlow(GameSaveState())
    val saveState: StateFlow<GameSaveState> = _saveState.asStateFlow()

    val computedStats: StateFlow<ComputedStats> = _saveState
        .map { ProgressionMath.computeStats(it) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, ProgressionMath.computeStats(GameSaveState()))

    private val _route = MutableStateFlow(AppRoute.SPLASH)
    val route: StateFlow<AppRoute> = _route.asStateFlow()

    private val _runConfig = MutableStateFlow(ActiveRunConfig())
    val runConfig: StateFlow<ActiveRunConfig> = _runConfig.asStateFlow()

    private val _shopFocusStat = MutableStateFlow<StatId?>(null)
    val shopFocusStat: StateFlow<StatId?> = _shopFocusStat.asStateFlow()

    private val _robynLine = MutableStateFlow("Welcome to Kinky Koin, sugar.")
    val robynLine: StateFlow<String> = _robynLine.asStateFlow()

    private val _robynAnim = MutableStateFlow(RobynAnimationState.IDLE)
    val robynAnim: StateFlow<RobynAnimationState> = _robynAnim.asStateFlow()

    private val _tokenChoices = MutableStateFlow<List<StatId>>(emptyList())
    val tokenChoices: StateFlow<List<StatId>> = _tokenChoices.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    init {
        viewModelScope.launch {
            val loaded = saveRepo.load()
            _saveState.value = loaded
            haptics.updateSettings(loaded.settings)
            audio.updateSettings(loaded.settings)
            audio.start()
        }
    }

    fun clearBanner() {
        _statusBanner.value = null
    }

    fun navigate(target: AppRoute, focusStat: StatId? = null) {
        haptics.menuNavTick()
        audio.playSfx(SfxType.UI_TICK)
        if (_route.value == AppRoute.SHOP && target != AppRoute.SHOP) {
            val (line, anim) = barkEngine.nextBark(BarkContext.LEAVING)
            _robynLine.value = line
            _robynAnim.value = anim
        }
        _shopFocusStat.value = focusStat
        if (target == AppRoute.SHOP) {
            enterShop()
        }
        _route.value = target
    }

    fun finishSplash() {
        if (_route.value == AppRoute.SPLASH) {
            _route.value = AppRoute.HUB
        }
    }

    fun navigateBackToHub() {
        navigate(AppRoute.HUB)
    }

    fun startLadder(gate: Int) {
        haptics.menuNavTick()
        audio.playSfx(SfxType.PORTAL_HUM)
        _runConfig.value = ActiveRunConfig(CombatMode.LADDER, gate.coerceAtLeast(1))
        _route.value = AppRoute.COMBAT
    }

    fun startEndless() {
        haptics.menuNavTick()
        audio.playSfx(SfxType.PORTAL_HUM)
        _runConfig.value = ActiveRunConfig(CombatMode.ENDLESS, 1)
        _route.value = AppRoute.COMBAT
    }

    fun toggleMute() {
        val current = _saveState.value
        val updated = current.copy(settings = current.settings.copy(isMuted = !current.settings.isMuted))
        applyAndSave(updated)
    }

    fun updateSettings(transform: (GameSettings) -> GameSettings) {
        val current = _saveState.value
        val updated = current.copy(settings = transform(current.settings))
        applyAndSave(updated)
    }

    fun onMusicFolderPicked(uri: Uri) {
        val ctx = getApplication<Application>()
        runCatching {
            val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION
            ctx.contentResolver.takePersistableUriPermission(uri, flags)
        }
        updateSettings { it.copy(customMusicUri = uri.toString()) }
        _statusBanner.value = "Music folder linked"
    }

    fun clearMusicFolder() {
        updateSettings { it.copy(customMusicUri = null) }
        _statusBanner.value = "Switched to synthesized organ drone"
    }

    fun selectHero(hero: HeroId) {
        haptics.menuNavTick()
        audio.playSfx(SfxType.UI_TICK)
        val cur = _saveState.value
        val equipped = cur.equippedAura?.takeIf { it.availableFor(hero) }
        applyAndSave(cur.copy(selectedHero = hero, equippedAura = equipped))
    }

    fun allocateAttribute(kind: String) {
        val cur = _saveState.value
        if (cur.unspentAttributePoints <= 0) {
            haptics.denyTick()
            audio.playSfx(SfxType.DENY_TICK)
            return
        }
        haptics.menuNavTick()
        audio.playSfx(SfxType.UI_TICK)
        val updated = when (kind) {
            "health" -> cur.copy(
                unspentAttributePoints = cur.unspentAttributePoints - 1,
                healthPoints = cur.healthPoints + 1,
            )
            "stamina" -> cur.copy(
                unspentAttributePoints = cur.unspentAttributePoints - 1,
                staminaPoints = cur.staminaPoints + 1,
            )
            else -> cur.copy(
                unspentAttributePoints = cur.unspentAttributePoints - 1,
                magicPoints = cur.magicPoints + 1,
            )
        }
        applyAndSave(updated)
    }

    fun respecAttributes() {
        val cur = _saveState.value
        val spent = cur.healthPoints + cur.staminaPoints + cur.magicPoints
        if (spent <= 0) return
        haptics.purchaseDoubleTick()
        audio.playSfx(SfxType.COIN_CHIME)
        applyAndSave(
            cur.copy(
                unspentAttributePoints = cur.unspentAttributePoints + spent,
                healthPoints = 0,
                staminaPoints = 0,
                magicPoints = 0,
            )
        )
    }

    fun togglePinStat(stat: StatId) {
        haptics.menuNavTick()
        val cur = _saveState.value
        val next = cur.pinnedStats.toMutableSet()
        if (!next.add(stat)) next.remove(stat)
        applyAndSave(cur.copy(pinnedStats = next))
    }

    private fun enterShop() {
        val cur = _saveState.value
        val (line, anim) = barkEngine.contextualGreeting(cur)
        _robynLine.value = line
        _robynAnim.value = anim
        if (!cur.hasVisitedShop || cur.justBeatBossForShop) {
            applyAndSave(cur.copy(hasVisitedShop = true, justBeatBossForShop = false))
        }
    }

    fun doorTeaserLine(): String? = barkEngine.doorTeaserLine(_saveState.value)

    fun buyStatRank(stat: StatId, count: Int = 1) {
        val cur = _saveState.value
        val currentRank = cur.ranks[stat] ?: 0
        val isWhisper = cur.whisperStat == stat
        val (cost, nextStamps) = ProgressionMath.bulkRankCost(
            stat = stat,
            currentRank = currentRank,
            count = count,
            isWhisperDiscounted = isWhisper,
            sinnerStamps = cur.sinnerStamps,
        )
        if (cur.koins < cost) {
            haptics.denyTick()
            audio.playSfx(SfxType.DENY_TICK)
            val (line, anim) = barkEngine.nextBark(BarkContext.BROKE)
            _robynLine.value = line
            _robynAnim.value = anim
            return
        }
        haptics.purchaseDoubleTick()
        audio.playSfx(SfxType.COIN_CHIME)
        val nextRanks = cur.ranks.toMutableMap()
        nextRanks[stat] = currentRank + count

        val barkCtx = when {
            count > 1 -> BarkContext.BUY_BULK
            stat == StatId.CRIT_CHANCE || stat == StatId.CRIT_DAMAGE -> BarkContext.BUY_CRIT
            stat == StatId.LIFESTEAL -> BarkContext.BUY_LIFESTEAL
            else -> BarkContext.BUY_SINGLE
        }
        val (line, anim) = barkEngine.nextBark(barkCtx)
        _robynLine.value = line
        _robynAnim.value = anim

        applyAndSave(
            cur.copy(
                koins = cur.koins - cost,
                ranks = nextRanks,
                sinnerStamps = nextStamps,
            )
        )
    }

    fun refundStatRank(stat: StatId) {
        val cur = _saveState.value
        val currentRank = cur.ranks[stat] ?: 0
        if (currentRank <= 0) {
            haptics.denyTick()
            audio.playSfx(SfxType.DENY_TICK)
            return
        }
        val refund = ProgressionMath.refundAmountForLastRank(stat, currentRank)
        haptics.menuNavTick()
        audio.playSfx(SfxType.COIN_CHIME)

        val nextRanks = cur.ranks.toMutableMap()
        if (currentRank == 1) nextRanks.remove(stat) else nextRanks[stat] = currentRank - 1

        val barkCtx = if (cur.refundCount == 0) BarkContext.FIRST_REFUND else BarkContext.REFUND
        val (line, anim) = barkEngine.nextBark(barkCtx)
        _robynLine.value = line
        _robynAnim.value = anim

        applyAndSave(
            cur.copy(
                koins = cur.koins + refund,
                ranks = nextRanks,
                refundCount = cur.refundCount + 1,
            )
        )
    }

    fun buyOrEquipAura(aura: AuraId) {
        val cur = _saveState.value
        if (!aura.availableFor(cur.selectedHero)) {
            haptics.denyTick()
            return
        }
        if (cur.ownedAuras.contains(aura)) {
            haptics.menuNavTick()
            audio.playSfx(SfxType.UI_TICK)
            val nextEquipped = if (cur.equippedAura == aura) null else aura
            applyAndSave(cur.copy(equippedAura = nextEquipped))
            return
        }
        if (cur.koins < aura.costKoins) {
            haptics.denyTick()
            audio.playSfx(SfxType.DENY_TICK)
            val (line, anim) = barkEngine.nextBark(BarkContext.BROKE)
            _robynLine.value = line
            _robynAnim.value = anim
            return
        }
        haptics.purchaseDoubleTick()
        audio.playSfx(SfxType.COIN_CHIME)
        val (line, anim) = barkEngine.nextBark(BarkContext.AURA)
        _robynLine.value = line
        _robynAnim.value = anim
        applyAndSave(
            cur.copy(
                koins = cur.koins - aura.costKoins,
                ownedAuras = cur.ownedAuras + aura,
                equippedAura = aura,
            )
        )
    }

    fun rollTokenChoices() {
        val cur = _saveState.value
        if (cur.unspentWardenTokens <= 0) {
            haptics.denyTick()
            return
        }
        if (_tokenChoices.value.isEmpty()) {
            _tokenChoices.value = StatId.entries.shuffled().take(5)
        }
    }

    fun claimTokenStat(stat: StatId) {
        val cur = _saveState.value
        if (cur.unspentWardenTokens <= 0) return
        haptics.ultHeavyPulse()
        audio.playSfx(SfxType.LEVEL_UP)
        val nextTok = cur.tokenRanks.toMutableMap()
        nextTok[stat] = (nextTok[stat] ?: 0) + 1
        _tokenChoices.value = emptyList()
        val (line, anim) = barkEngine.nextBark(BarkContext.TOKEN)
        _robynLine.value = line
        _robynAnim.value = anim
        applyAndSave(
            cur.copy(
                unspentWardenTokens = cur.unspentWardenTokens - 1,
                tokenRanks = nextTok,
            )
        )
    }

    fun commitCombatOutcome(
        soulsEarned: Long,
        koinsEarned: Long,
        kills: Int,
        gateCleared: Int,
        wardenSlain: Int,
        elapsedSeconds: Int,
        isEndless: Boolean,
        endlessWaves: Int,
        endRun: Boolean,
    ) {
        val cur = _saveState.value
        var newSouls = cur.souls + soulsEarned
        var newLevel = cur.level
        var newAttrPts = cur.unspentAttributePoints

        while (newSouls >= GameConstants.expForNextLevel(newLevel)) {
            newSouls -= GameConstants.expForNextLevel(newLevel)
            newLevel += 1
            newAttrPts += GameConstants.ATTR_POINTS_PER_LEVEL
        }

        val nextWhisper = if (wardenSlain > 0) {
            StatId.entries.filter { it != cur.whisperStat }.random()
        } else cur.whisperStat

        val newFastest10 = if (!isEndless && gateCleared >= 10 && wardenSlain > 0) {
            val prev = cur.fastestGate10Seconds
            if (prev == null || elapsedSeconds < prev) elapsedSeconds else prev
        } else cur.fastestGate10Seconds

        val newEndless = if (isEndless) {
            cur.endlessRecords.copy(
                bestKills = maxOf(cur.endlessRecords.bestKills, kills),
                bestWaves = maxOf(cur.endlessRecords.bestWaves, endlessWaves),
                bestSeconds = maxOf(cur.endlessRecords.bestSeconds, elapsedSeconds),
            )
        } else cur.endlessRecords

        val updated = cur.copy(
            souls = newSouls,
            level = newLevel,
            unspentAttributePoints = newAttrPts,
            koins = cur.koins + koinsEarned,
            unspentWardenTokens = cur.unspentWardenTokens + wardenSlain,
            highestGateCleared = maxOf(cur.highestGateCleared, gateCleared),
            totalKills = cur.totalKills + kills,
            totalRuns = cur.totalRuns + if (endRun) 1 else 0,
            totalWardensSlain = cur.totalWardensSlain + wardenSlain,
            fastestGate10Seconds = newFastest10,
            endlessRecords = newEndless,
            whisperStat = nextWhisper,
            justBeatBossForShop = cur.justBeatBossForShop || wardenSlain > 0,
        )
        applyAndSave(updated)
    }

    fun exportSaveJson(): String = saveRepo.exportJson(_saveState.value)

    fun importSaveJson(raw: String): Boolean {
        val result = saveRepo.importJson(raw)
        return result.fold(
            onSuccess = { loaded ->
                applyAndSave(loaded)
                _statusBanner.value = "Save restored successfully"
                true
            },
            onFailure = {
                _statusBanner.value = "Invalid save file"
                false
            },
        )
    }

    private fun applyAndSave(updated: GameSaveState) {
        _saveState.value = updated
        haptics.updateSettings(updated.settings)
        audio.updateSettings(updated.settings)
        viewModelScope.launch {
            saveRepo.save(updated)
        }
    }

    override fun onCleared() {
        super.onCleared()
        audio.release()
    }
}
