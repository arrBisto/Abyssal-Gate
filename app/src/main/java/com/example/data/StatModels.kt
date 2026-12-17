package com.example.data

import kotlin.math.floor
import kotlin.math.pow

enum class StatRule { ADDITIVE_PCT, REMAINDER_PCT, FLAT_PER_RANK }

enum class StatCategory { OFFENSE, DEFENSE, RESOURCE, UTILITY }

enum class StatId(
    val displayName: String,
    val category: StatCategory,
    val rule: StatRule,
    val perRankDelta: Double,
    val baseCost: Double,
    val deltaLabel: String,
    val description: String,
) {
    ATTACK("Attack", StatCategory.OFFENSE, StatRule.ADDITIVE_PCT, 0.005, 45.0, "+0.5%", "Multiplies all basic and skill damage."),
    SKILL_DAMAGE("Skill Damage", StatCategory.OFFENSE, StatRule.ADDITIVE_PCT, 0.005, 50.0, "+0.5%", "Bonus multiplier applied to skill and ultimate damage."),
    ATTACK_SPEED("Attack / Cast Speed", StatCategory.OFFENSE, StatRule.ADDITIVE_PCT, 0.004, 55.0, "+0.4%", "Speeds up basic cadence, channels, and cast animations."),
    AOE_SIZE("AoE Size", StatCategory.OFFENSE, StatRule.ADDITIVE_PCT, 0.005, 50.0, "+0.5%", "Expands blast, nova, vortex, cleave, and mine radii."),
    CRIT_CHANCE("Crit Chance", StatCategory.OFFENSE, StatRule.ADDITIVE_PCT, 0.005, 65.0, "+0.5%", "Over 100% overflows into ×2, ×3... crit tiers."),
    CRIT_DAMAGE("Crit Damage", StatCategory.OFFENSE, StatRule.ADDITIVE_PCT, 0.010, 55.0, "+1.0%", "Raises base 150% critical strike multiplier."),
    BOSS_DAMAGE("Boss Damage", StatCategory.OFFENSE, StatRule.ADDITIVE_PCT, 0.005, 60.0, "+0.5%", "Extra multiplier against Elites and Wardens."),
    LIFESTEAL("Lifesteal", StatCategory.DEFENSE, StatRule.ADDITIVE_PCT, 0.003, 75.0, "+0.3%", "Restores HP equal to a share of damage dealt."),
    HEALING_RECEIVED("Healing Received", StatCategory.DEFENSE, StatRule.ADDITIVE_PCT, 0.005, 45.0, "+0.5%", "Amplifies lifesteal, regen, and orb healing."),
    HP_REGEN("HP Regen", StatCategory.DEFENSE, StatRule.FLAT_PER_RANK, 0.2, 40.0, "+0.2/s", "Continuous health restored every second."),
    STAMINA_ON_HIT("Stamina on Hit", StatCategory.RESOURCE, StatRule.FLAT_PER_RANK, 0.2, 60.0, "+0.2", "Extra Stamina restored on any enemy hit."),
    MAGIC_ON_HIT("Magic on Hit", StatCategory.RESOURCE, StatRule.FLAT_PER_RANK, 0.2, 60.0, "+0.2", "Extra Magic restored on any enemy hit."),
    ARMOUR("Armour", StatCategory.DEFENSE, StatRule.FLAT_PER_RANK, 2.0, 40.0, "+2", "Reduces incoming damage by armour/(armour+100+10×floor)."),
    DODGE("Dodge", StatCategory.DEFENSE, StatRule.REMAINDER_PCT, 0.004, 65.0, "+0.4%", "Asymptotic evasion chance (remainder math)."),
    THORNS("Thorns", StatCategory.DEFENSE, StatRule.FLAT_PER_RANK, 1.0, 35.0, "+1", "Reflects flat arcane damage to melee attackers."),
    MAX_STAMINA("Max Stamina", StatCategory.RESOURCE, StatRule.ADDITIVE_PCT, 0.005, 40.0, "+0.5%", "Increases total Stamina pool."),
    MAX_MANA("Max Mana", StatCategory.RESOURCE, StatRule.ADDITIVE_PCT, 0.005, 40.0, "+0.5%", "Increases total Magic pool."),
    STAMINA_REGEN("Stamina Regen", StatCategory.RESOURCE, StatRule.ADDITIVE_PCT, 0.005, 45.0, "+0.5%", "Increases passive Stamina recovery per second."),
    MANA_REGEN("Mana Regen", StatCategory.RESOURCE, StatRule.ADDITIVE_PCT, 0.005, 45.0, "+0.5%", "Increases passive Magic recovery per second."),
    STAMINA_COST("Stamina Cost", StatCategory.RESOURCE, StatRule.REMAINDER_PCT, 0.005, 70.0, "-0.5%", "Asymptotically lowers Stamina skill costs (×0.995/rank)."),
    MAGIC_COST("Magic Cost", StatCategory.RESOURCE, StatRule.REMAINDER_PCT, 0.005, 70.0, "-0.5%", "Asymptotically lowers Magic skill costs (×0.995/rank)."),
    ULT_CHARGE("Ult Charge", StatCategory.RESOURCE, StatRule.ADDITIVE_PCT, 0.005, 65.0, "+0.5%", "Multiplies Ult gauge earned on hits and kills."),
    MOVE_SPEED("Move Speed", StatCategory.UTILITY, StatRule.ADDITIVE_PCT, 0.003, 50.0, "+0.3%", "Increases movement velocity in all Gates."),
    PICKUP_RADIUS("Pickup Radius", StatCategory.UTILITY, StatRule.ADDITIVE_PCT, 0.005, 35.0, "+0.5%", "Pulls Souls and Koins from farther away."),
    KOIN_GAIN("Koin Gain", StatCategory.UTILITY, StatRule.ADDITIVE_PCT, 0.005, 55.0, "+0.5%", "Increases Koins dropped by slain enemies."),
    EXP_GAIN("EXP Gain", StatCategory.UTILITY, StatRule.ADDITIVE_PCT, 0.005, 55.0, "+0.5%", "Increases Souls earned for faster leveling."),
    LUCK("Luck", StatCategory.UTILITY, StatRule.FLAT_PER_RANK, 0.5, 50.0, "+0.5", "Boosts elite/boss drop quality and Koin jackpots.");
}

data class ComputedStats(
    val maxHp: Double,
    val maxStamina: Double,
    val maxMana: Double,
    val attackMult: Double,
    val skillDamageMult: Double,
    val castSpeedMult: Double,
    val aoeMult: Double,
    val critChance: Double,
    val critDamageMult: Double,
    val bossDamageMult: Double,
    val lifesteal: Double,
    val healingReceivedMult: Double,
    val hpRegenPerSec: Double,
    val staminaOnHit: Double,
    val magicOnHit: Double,
    val armour: Double,
    val dodgeChance: Double,
    val thorns: Double,
    val staminaRegenPerSec: Double,
    val manaRegenPerSec: Double,
    val staminaCostMult: Double,
    val magicCostMult: Double,
    val ultChargeMult: Double,
    val moveSpeedMult: Double,
    val pickupRadiusMult: Double,
    val koinGainMult: Double,
    val expGainMult: Double,
    val luck: Double,
    val totalRanks: Int,
    val totalTokens: Int,
    val powerScore: Long,
) {
    fun armorReduction(floor: Int): Double = armour / (armour + 100.0 + 10.0 * floor)

    fun effectiveSkillCost(skill: SkillDef): Double = when (skill.costKind) {
        CostKind.MAGIC, CostKind.MAGIC_CHANNEL -> (skill.baseCost * magicCostMult).coerceAtLeast(1.0)
        CostKind.STAMINA -> (skill.baseCost * staminaCostMult).coerceAtLeast(1.0)
        CostKind.FREE, CostKind.ULT_GAUGE -> 0.0
    }

    fun expectedSkillDamage(skill: SkillDef, isBoss: Boolean = false): Double {
        val skillFactor = if (skill.slot == SkillSlot.BASIC) 1.0 else skillDamageMult
        val bossFactor = if (isBoss) bossDamageMult else 1.0
        return skill.baseDamage * attackMult * skillFactor * bossFactor
    }

    fun rollDamage(
        baseDamage: Double,
        isSkill: Boolean,
        isBoss: Boolean,
        randomUnit: Double,
    ): Pair<Double, Boolean> {
        val skillFactor = if (isSkill) skillDamageMult else 1.0
        val bossFactor = if (isBoss) bossDamageMult else 1.0
        // Crit overflow tiers: each 100% over 100% adds a guaranteed tier multiplying crit dmg x2, x3...
        val guaranteedTiers = floor(critChance).toInt()
        val fractional = critChance - guaranteedTiers
        val extraTier = if (randomUnit < fractional) 1 else 0
        val totalTiers = guaranteedTiers + extraTier
        val isCrit = totalTiers > 0
        val critMult = if (totalTiers <= 0) 1.0 else critDamageMult * totalTiers.toDouble()
        val dmg = baseDamage * attackMult * skillFactor * critMult * bossFactor
        return dmg to isCrit
    }
}

object ProgressionMath {
    fun nextRankCost(stat: StatId, currentRank: Int, isWhisperDiscounted: Boolean): Long {
        val raw = stat.baseCost * GameConstants.RANK_COST_GROWTH.pow(currentRank.toDouble())
        val finalCost = if (isWhisperDiscounted) raw * GameConstants.WHISPER_DISCOUNT else raw
        return floor(finalCost).toLong().coerceAtLeast(1L)
    }

    fun bulkRankCost(
        stat: StatId,
        currentRank: Int,
        count: Int,
        isWhisperDiscounted: Boolean,
        sinnerStamps: Int,
    ): Pair<Long, Int> {
        var total = 0L
        var stamps = sinnerStamps
        for (i in 0 until count) {
            if (stamps >= GameConstants.SINNER_CARD_STAMPS_REQUIRED) {
                // 11th rank is free!
                stamps = 0
            } else {
                total += nextRankCost(stat, currentRank + i, isWhisperDiscounted)
                stamps += 1
            }
        }
        return total to stamps
    }

    fun refundAmountForLastRank(stat: StatId, currentRank: Int): Long {
        if (currentRank <= 0) return 0L
        val lastCost = stat.baseCost * GameConstants.RANK_COST_GROWTH.pow((currentRank - 1).toDouble())
        return floor(lastCost * GameConstants.REFUND_RATE).toLong().coerceAtLeast(1L)
    }

    fun masteryTier(rank: Int): Int = when {
        rank >= 100 -> 4
        rank >= 50 -> 3
        rank >= 25 -> 2
        rank >= 10 -> 1
        else -> 0
    }

    fun formatStatValue(stat: StatId, save: GameSaveState): String {
        val stats = computeStats(save)
        return when (stat) {
            StatId.ATTACK -> "+${pct((stats.attackMult - 1.0) * 100)}%"
            StatId.SKILL_DAMAGE -> "+${pct((stats.skillDamageMult - 1.0) * 100)}%"
            StatId.ATTACK_SPEED -> "+${pct((stats.castSpeedMult - 1.0) * 100)}%"
            StatId.AOE_SIZE -> "+${pct((stats.aoeMult - 1.0) * 100)}%"
            StatId.CRIT_CHANCE -> "${pct(stats.critChance * 100)}%"
            StatId.CRIT_DAMAGE -> "${pct(stats.critDamageMult * 100)}%"
            StatId.BOSS_DAMAGE -> "+${pct((stats.bossDamageMult - 1.0) * 100)}%"
            StatId.LIFESTEAL -> "${pct(stats.lifesteal * 100)}%"
            StatId.HEALING_RECEIVED -> "+${pct((stats.healingReceivedMult - 1.0) * 100)}%"
            StatId.HP_REGEN -> "${pct(stats.hpRegenPerSec)}/s"
            StatId.STAMINA_ON_HIT -> "+${pct(stats.staminaOnHit)}"
            StatId.MAGIC_ON_HIT -> "+${pct(stats.magicOnHit)}"
            StatId.ARMOUR -> "${stats.armour.toInt()}"
            StatId.DODGE -> "${pct(stats.dodgeChance * 100)}%"
            StatId.THORNS -> "${stats.thorns.toInt()}"
            StatId.MAX_STAMINA -> "${stats.maxStamina.toInt()}"
            StatId.MAX_MANA -> "${stats.maxMana.toInt()}"
            StatId.STAMINA_REGEN -> "${pct(stats.staminaRegenPerSec)}/s"
            StatId.MANA_REGEN -> "${pct(stats.manaRegenPerSec)}/s"
            StatId.STAMINA_COST -> "${pct(stats.staminaCostMult * 100)}%"
            StatId.MAGIC_COST -> "${pct(stats.magicCostMult * 100)}%"
            StatId.ULT_CHARGE -> "+${pct((stats.ultChargeMult - 1.0) * 100)}%"
            StatId.MOVE_SPEED -> "+${pct((stats.moveSpeedMult - 1.0) * 100)}%"
            StatId.PICKUP_RADIUS -> "+${pct((stats.pickupRadiusMult - 1.0) * 100)}%"
            StatId.KOIN_GAIN -> "+${pct((stats.koinGainMult - 1.0) * 100)}%"
            StatId.EXP_GAIN -> "+${pct((stats.expGainMult - 1.0) * 100)}%"
            StatId.LUCK -> "${pct(stats.luck)}"
        }
    }

    private fun pct(v: Double): String = String.format(java.util.Locale.US, "%.1f", v)

    fun computeStats(save: GameSaveState): ComputedStats {
        fun r(id: StatId): Int = save.ranks[id] ?: 0
        fun tokBonus(id: StatId): Double = (save.tokenRanks[id] ?: 0) * 0.005

        // Remainder math: 1 - (0.995^ranks), asymptotic never zero
        val dodgeRanks = r(StatId.DODGE)
        val dodge = 1.0 - (1.0 - StatId.DODGE.perRankDelta).pow(dodgeRanks.toDouble()) + tokBonus(StatId.DODGE) * 0.5
        val stamCostMult = GameConstants.REMAINDER_FACTOR.pow(r(StatId.STAMINA_COST).toDouble()) * (1.0 - tokBonus(StatId.STAMINA_COST)).coerceAtLeast(0.1)
        val magicCostMult = GameConstants.REMAINDER_FACTOR.pow(r(StatId.MAGIC_COST).toDouble()) * (1.0 - tokBonus(StatId.MAGIC_COST)).coerceAtLeast(0.1)

        val maxHp = GameConstants.BASE_HP + save.healthPoints * GameConstants.HP_PER_ATTR_POINT
        val maxStamina = (GameConstants.BASE_STAMINA + save.staminaPoints * GameConstants.STAMINA_PER_ATTR_POINT) *
            (1.0 + r(StatId.MAX_STAMINA) * StatId.MAX_STAMINA.perRankDelta + tokBonus(StatId.MAX_STAMINA))
        val maxMana = (GameConstants.BASE_MANA + save.magicPoints * GameConstants.MAGIC_PER_ATTR_POINT) *
            (1.0 + r(StatId.MAX_MANA) * StatId.MAX_MANA.perRankDelta + tokBonus(StatId.MAX_MANA))

        val totalRanks = save.ranks.values.sum()
        val totalTokens = save.tokenRanks.values.sum()
        val powerScore = totalRanks.toLong() + save.level.toLong() * 10L + totalTokens.toLong() * 5L

        return ComputedStats(
            maxHp = maxHp,
            maxStamina = maxStamina,
            maxMana = maxMana,
            attackMult = 1.0 + r(StatId.ATTACK) * StatId.ATTACK.perRankDelta + tokBonus(StatId.ATTACK),
            skillDamageMult = 1.0 + r(StatId.SKILL_DAMAGE) * StatId.SKILL_DAMAGE.perRankDelta + tokBonus(StatId.SKILL_DAMAGE),
            castSpeedMult = 1.0 + r(StatId.ATTACK_SPEED) * StatId.ATTACK_SPEED.perRankDelta + tokBonus(StatId.ATTACK_SPEED),
            aoeMult = 1.0 + r(StatId.AOE_SIZE) * StatId.AOE_SIZE.perRankDelta + tokBonus(StatId.AOE_SIZE),
            critChance = GameConstants.BASE_CRIT_CHANCE + r(StatId.CRIT_CHANCE) * StatId.CRIT_CHANCE.perRankDelta + tokBonus(StatId.CRIT_CHANCE),
            critDamageMult = GameConstants.BASE_CRIT_MULTIPLIER + r(StatId.CRIT_DAMAGE) * StatId.CRIT_DAMAGE.perRankDelta + tokBonus(StatId.CRIT_DAMAGE),
            bossDamageMult = 1.0 + r(StatId.BOSS_DAMAGE) * StatId.BOSS_DAMAGE.perRankDelta + tokBonus(StatId.BOSS_DAMAGE),
            lifesteal = r(StatId.LIFESTEAL) * StatId.LIFESTEAL.perRankDelta + tokBonus(StatId.LIFESTEAL),
            healingReceivedMult = 1.0 + r(StatId.HEALING_RECEIVED) * StatId.HEALING_RECEIVED.perRankDelta + tokBonus(StatId.HEALING_RECEIVED),
            hpRegenPerSec = r(StatId.HP_REGEN) * StatId.HP_REGEN.perRankDelta + tokBonus(StatId.HP_REGEN) * 10.0,
            staminaOnHit = r(StatId.STAMINA_ON_HIT) * StatId.STAMINA_ON_HIT.perRankDelta + tokBonus(StatId.STAMINA_ON_HIT) * 10.0,
            magicOnHit = r(StatId.MAGIC_ON_HIT) * StatId.MAGIC_ON_HIT.perRankDelta + tokBonus(StatId.MAGIC_ON_HIT) * 10.0,
            armour = r(StatId.ARMOUR) * StatId.ARMOUR.perRankDelta + tokBonus(StatId.ARMOUR) * 100.0,
            dodgeChance = dodge.coerceAtMost(0.95),
            thorns = r(StatId.THORNS) * StatId.THORNS.perRankDelta + tokBonus(StatId.THORNS) * 50.0,
            staminaRegenPerSec = GameConstants.BASE_STAMINA_REGEN * (1.0 + r(StatId.STAMINA_REGEN) * StatId.STAMINA_REGEN.perRankDelta + tokBonus(StatId.STAMINA_REGEN)),
            manaRegenPerSec = GameConstants.BASE_MANA_REGEN * (1.0 + r(StatId.MANA_REGEN) * StatId.MANA_REGEN.perRankDelta + tokBonus(StatId.MANA_REGEN)),
            staminaCostMult = stamCostMult,
            magicCostMult = magicCostMult,
            ultChargeMult = 1.0 + r(StatId.ULT_CHARGE) * StatId.ULT_CHARGE.perRankDelta + tokBonus(StatId.ULT_CHARGE),
            moveSpeedMult = 1.0 + r(StatId.MOVE_SPEED) * StatId.MOVE_SPEED.perRankDelta + tokBonus(StatId.MOVE_SPEED),
            pickupRadiusMult = 1.0 + r(StatId.PICKUP_RADIUS) * StatId.PICKUP_RADIUS.perRankDelta + tokBonus(StatId.PICKUP_RADIUS),
            koinGainMult = 1.0 + r(StatId.KOIN_GAIN) * StatId.KOIN_GAIN.perRankDelta + tokBonus(StatId.KOIN_GAIN),
            expGainMult = 1.0 + r(StatId.EXP_GAIN) * StatId.EXP_GAIN.perRankDelta + tokBonus(StatId.EXP_GAIN),
            luck = r(StatId.LUCK) * StatId.LUCK.perRankDelta + tokBonus(StatId.LUCK) * 100.0,
            totalRanks = totalRanks,
            totalTokens = totalTokens,
            powerScore = powerScore,
        )
    }
}
