package com.example.data

enum class QualityPreset(val label: String, val maxEnemies: Int, val particleScale: Float, val enableGrain: Boolean) {
    LOW("Low", 90, 0.45f, false),
    MEDIUM("Medium", 145, 0.75f, true),
    HIGH("High", 200, 1.0f, true),
}

enum class DamageNumberSize(val label: String, val scale: Float) {
    COMPACT("Small", 0.85f),
    STANDARD("Medium", 1.0f),
    BOLD("Large", 1.25f),
}

data class GameSettings(
    val qualityPreset: QualityPreset = QualityPreset.HIGH,
    val shakeIntensity: Float = 0.8f,
    val showDamageNumbers: Boolean = true,
    val damageNumberSize: DamageNumberSize = DamageNumberSize.STANDARD,
    val hapticsEnabled: Boolean = true,
    val hapticsIntensity: Float = 0.85f,
    val musicVolume: Float = 0.65f,
    val sfxVolume: Float = 0.80f,
    val isMuted: Boolean = false,
    val leftHandMode: Boolean = false,
    val customMusicUri: String? = null,
)

data class EndlessRecords(
    val bestKills: Int = 0,
    val bestWaves: Int = 0,
    val bestSeconds: Int = 0,
)

data class GameSaveState(
    val version: Int = GameConstants.SAVE_VERSION,
    val selectedHero: HeroId = HeroId.INFERNO_MAGE,
    val souls: Long = 0L,
    val level: Int = 1,
    val unspentAttributePoints: Int = 0,
    val healthPoints: Int = 0,
    val staminaPoints: Int = 0,
    val magicPoints: Int = 0,
    val koins: Long = 250L,
    val unspentWardenTokens: Int = 0,
    val sinnerStamps: Int = 0,
    val ranks: Map<StatId, Int> = emptyMap(),
    val tokenRanks: Map<StatId, Int> = emptyMap(),
    val pinnedStats: Set<StatId> = emptySet(),
    val ownedAuras: Set<AuraId> = emptySet(),
    val equippedAura: AuraId? = null,
    val whisperStat: StatId = StatId.ATTACK,
    val highestGateCleared: Int = 0,
    val totalKills: Long = 0L,
    val totalRuns: Int = 0,
    val totalWardensSlain: Int = 0,
    val fastestGate10Seconds: Int? = null,
    val endlessRecords: EndlessRecords = EndlessRecords(),
    val hasVisitedShop: Boolean = false,
    val refundCount: Int = 0,
    val justBeatBossForShop: Boolean = false,
    val settings: GameSettings = GameSettings(),
) {
    val nextLevelSoulsRequired: Long
        get() = GameConstants.expForNextLevel(level)
}
