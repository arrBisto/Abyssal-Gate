package com.example.data

import androidx.compose.ui.graphics.Color

enum class AuraId(
    val title: String,
    val costKoins: Long,
    val ownerHero: HeroId?, // null = universal
    val primaryColor: Color,
    val secondaryColor: Color,
    val description: String,
) {
    FAINT_GLOW(
        title = "Faint Glow",
        costKoins = 500L,
        ownerHero = null,
        primaryColor = GameConstants.AntiqueGold,
        secondaryColor = GameConstants.Bone,
        description = "Soft golden-bone shimmer at your feet.",
    ),
    RUNE_CIRCLE(
        title = "Rune Circle",
        costKoins = 2500L,
        ownerHero = null,
        primaryColor = GameConstants.AntiqueGold,
        secondaryColor = GameConstants.ArcaneViolet,
        description = "Rotating gothic sigil ring etched in warm gold.",
    ),
    EMBER_STORM(
        title = "Ember Storm",
        costKoins = 8000L,
        ownerHero = null,
        primaryColor = GameConstants.Crimson,
        secondaryColor = GameConstants.StaminaAmber,
        description = "Whirling vortex of incandescent abyssal embers.",
    ),
    WINGED_HALO(
        title = "Winged Halo",
        costKoins = 20000L,
        ownerHero = null,
        primaryColor = GameConstants.AntiqueGold,
        secondaryColor = GameConstants.HotMagenta,
        description = "Twin radiant angel-demon wings rotating beneath your crown.",
    ),
    SOULFIRE_RING(
        title = "Soulfire Ring",
        costKoins = 1800L,
        ownerHero = HeroId.INFERNO_MAGE,
        primaryColor = GameConstants.NecroticGreen,
        secondaryColor = GameConstants.ManaCyan,
        description = "Mage exclusive: emerald hellfire glyphs orbit your pedestal.",
    ),
    SKULL_ORBIT(
        title = "Skull Orbit",
        costKoins = 5500L,
        ownerHero = HeroId.INFERNO_MAGE,
        primaryColor = GameConstants.NecroticGreen,
        secondaryColor = GameConstants.Bone,
        description = "Mage exclusive: ghostly emerald skulls drift in a slow orbit.",
    ),
    ROSE_PETAL_DRIFT(
        title = "Rose Petal Drift",
        costKoins = 1800L,
        ownerHero = HeroId.TOMMY_GUNNER,
        primaryColor = GameConstants.HotMagenta,
        secondaryColor = GameConstants.Crimson,
        description = "Gunner exclusive: cursed crimson rose petals swirl around your boots.",
    ),
    MUZZLE_EMBER(
        title = "Muzzle Ember",
        costKoins = 5500L,
        ownerHero = HeroId.TOMMY_GUNNER,
        primaryColor = GameConstants.ArcaneViolet,
        secondaryColor = GameConstants.StaminaAmber,
        description = "Gunner exclusive: arcane spent casings and violet sparks.",
    ),
    REAPER_MIST(
        title = "Reaper Mist",
        costKoins = 1800L,
        ownerHero = HeroId.SCYTHE_MAIDEN,
        primaryColor = GameConstants.ArcaneViolet,
        secondaryColor = GameConstants.CharcoalElevated,
        description = "Maiden exclusive: chilling violet soul-fog clings to the ground.",
    ),
    CRESCENT_RING(
        title = "Crescent Ring",
        costKoins = 6000L,
        ownerHero = HeroId.SCYTHE_MAIDEN,
        primaryColor = GameConstants.HotMagenta,
        secondaryColor = GameConstants.ArcaneViolet,
        description = "Maiden exclusive: twin spectral scythe crescents spin in rhythm.",
    );

    fun availableFor(hero: HeroId): Boolean = ownerHero == null || ownerHero == hero
}
