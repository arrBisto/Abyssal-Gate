package com.example

import com.example.data.GameConstants
import com.example.data.GameSaveState
import com.example.data.HeroId
import com.example.data.ProgressionMath
import com.example.data.SkillSlot
import com.example.data.StatId
import com.example.sim.AbyssalSimEngine
import com.example.sim.EnemyRank
import com.example.sim.SimEvent
import com.example.ui.viewmodel.CombatMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AbyssalProgressionAndSimTest {

    @Test
    fun progressionMath_costGrowthRefundSinnerRemainderAndCritOverflow() {
        val rank0Cost = ProgressionMath.nextRankCost(StatId.ATTACK, 0, isWhisperDiscounted = false)
        val rank1Cost = ProgressionMath.nextRankCost(StatId.ATTACK, 1, isWhisperDiscounted = false)
        assertEquals(45L, rank0Cost)
        assertEquals(48L, rank1Cost) // floor(45 * 1.08)

        val refund = ProgressionMath.refundAmountForLastRank(StatId.ATTACK, 1)
        assertEquals(40L, refund) // floor(45 * 0.90)

        // Frequent Sinner: 11th rank (when sinnerStamps == 10) is FREE
        val (freeCost, nextStamps) = ProgressionMath.bulkRankCost(
            stat = StatId.ATTACK,
            currentRank = 5,
            count = 1,
            isWhisperDiscounted = false,
            sinnerStamps = GameConstants.SINNER_CARD_STAMPS_REQUIRED,
        )
        assertEquals(0L, freeCost)
        assertEquals(0, nextStamps)

        // Remainder math: asymptotic, never zero
        val save = GameSaveState(
            ranks = mapOf(
                StatId.MAGIC_COST to 50,
                StatId.CRIT_CHANCE to 400, // 5% base + 200% = 205% -> tier 2 guaranteed crit!
            ),
        )
        val stats = ProgressionMath.computeStats(save)
        assertTrue(stats.magicCostMult > 0.0 && stats.magicCostMult < 1.0)
        val (critDmg, isCrit) = stats.rollDamage(100.0, isSkill = false, isBoss = false, randomUnit = 0.99)
        assertTrue(isCrit)
        // 205% crit chance => at least 2 tiers => 150% * 2 = 300%
        assertTrue(critDmg >= 300.0)
    }

    @Test
    fun combatSim_noCooldowns_resourceGate_basicRestore_and_autoBasicOnly() {
        val save = GameSaveState(selectedHero = HeroId.INFERNO_MAGE)
        val stats = ProgressionMath.computeStats(save)
        val sim = AbyssalSimEngine()
        sim.initRun(save, stats, CombatMode.LADDER, startGate = 1)

        // Drain mana below Hellfire Nova cost (30) and verify skill is denied cleanly
        sim.mana = 5.0
        val castDenied = sim.triggerSkill(SkillSlot.SKILL_1)
        assertFalse(castDenied)

        // Place an enemy directly next to player and fire basic attack; hit restores +4 Magic
        val target = sim.enemies.first { it.active }
        target.x = sim.playerX + 20f
        target.y = sim.playerY
        target.hp = 5000.0
        sim.mana = 10.0
        assertTrue(sim.triggerSkill(SkillSlot.BASIC))

        repeat(15) { sim.stepFrame(1f / 60f) }
        assertTrue("Expected basic attack hit to restore Magic", sim.mana > 13.5)
        assertTrue("Expected Ult gauge to charge on hit", sim.ultGauge >= 1f)

        // AUTO fires basic only, never spends mana on skills
        sim.mana = 80.0
        sim.setAutoBasic(true)
        repeat(60) { sim.stepFrame(1f / 60f) }
        // Mana should stay >= 80 (regenerating + restoring), never dropped by casting a 30+ skill
        assertTrue(sim.mana >= 80.0)
    }

    @Test
    fun ladderGate10_spawnsWardenBoss() {
        val save = GameSaveState(selectedHero = HeroId.SCYTHE_MAIDEN)
        val stats = ProgressionMath.computeStats(save)
        val sim = AbyssalSimEngine()
        sim.initRun(save, stats, CombatMode.LADDER, startGate = 10)
        val hasWarden = sim.enemies.any {
            it.active && (it.rank == EnemyRank.WARDEN_MALAKOR || it.rank == EnemyRank.WARDEN_ARACHNE)
        }
        assertTrue("Gate 10 must spawn a Warden boss", hasWarden)
    }

    @Test
    fun freshSimEngine_hasNoUninitializedProperties() {
        val fresh = AbyssalSimEngine()
        assertEquals(HeroId.INFERNO_MAGE, fresh.hero)
        assertEquals(CombatMode.LADDER, fresh.mode)
        assertTrue(fresh.stats.maxHp > 0.0)
        val hud = fresh.snapshotHud()
        assertEquals(HeroId.INFERNO_MAGE, hud.hero)
    }
}
