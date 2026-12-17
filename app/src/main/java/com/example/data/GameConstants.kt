package com.example.data

import androidx.compose.ui.graphics.Color

object GameConstants {
    // Committed Gothic Palette (Section 3)
    val AbyssNavy = Color(0xFF0A0E17)
    val Charcoal = Color(0xFF131A26)
    val CharcoalElevated = Color(0xFF1B2435)
    val VelvetCrimson = Color(0xFF2D0A16)
    val VelvetCrimsonDeep = Color(0xFF1A050D)
    val Bone = Color(0xFFE8E3D5)
    val BoneMuted = Color(0xFFA7A090)
    val AntiqueGold = Color(0xFFC9A227)
    val AntiqueGoldDark = Color(0xFF7D6214)
    val NecroticGreen = Color(0xFF39FF6A)
    val ArcaneViolet = Color(0xFF8B3DFF)
    val Crimson = Color(0xFFFF2E4D)
    val HotMagenta = Color(0xFFFF2E9A)
    val ManaCyan = Color(0xFF35C7FF)
    val StaminaAmber = Color(0xFFFFB020)
    val SuccessGreen = Color(0xFF46D68C)

    // Combat & Economy Constants (Sections 4.1 - 4.6)
    const val SAVE_VERSION = 1
    const val BASE_HP = 120.0
    const val BASE_STAMINA = 100.0
    const val BASE_MANA = 100.0
    const val HP_PER_ATTR_POINT = 20.0
    const val STAMINA_PER_ATTR_POINT = 10.0
    const val MAGIC_PER_ATTR_POINT = 10.0
    const val ATTR_POINTS_PER_LEVEL = 3

    const val BASE_STAMINA_REGEN = 4.0
    const val BASE_MANA_REGEN = 4.0
    const val BASE_MOVE_SPEED = 240f
    const val BASE_PICKUP_RADIUS = 88f
    const val BASE_CRIT_CHANCE = 0.05
    const val BASE_CRIT_MULTIPLIER = 1.50
    const val RANK_COST_GROWTH = 1.08
    const val REFUND_RATE = 0.90
    const val REMAINDER_FACTOR = 0.995
    const val WHISPER_DISCOUNT = 0.90
    const val SINNER_CARD_STAMPS_REQUIRED = 10

    const val ULT_MAX_GAUGE = 100f
    const val ULT_PER_HIT = 1f
    const val ULT_PER_KILL = 6f
    const val ULT_PER_ELITE_OR_BOSS = 30f

    const val MAX_DAMAGE_NUMBERS_ON_SCREEN = 12
    const val DASH_IFRAME_SECONDS = 0.30f

    fun expForNextLevel(level: Int): Long {
        // Smooth uncapped progression curve
        return (50.0 * Math.pow(1.18, (level - 1).toDouble())).toLong().coerceAtLeast(50L)
    }

    fun gateKillQuota(floor: Int): Int = minOf(40 + 6 * floor, 300)

    fun enemyBaseHp(floor: Int): Double = 20.0 * Math.pow(1.13, floor.toDouble())

    fun enemyBaseDamage(floor: Int): Double = 5.0 * Math.pow(1.10, floor.toDouble())
}
