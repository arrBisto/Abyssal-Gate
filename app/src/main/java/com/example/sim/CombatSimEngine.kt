package com.example.sim

import androidx.compose.ui.graphics.Color
import com.example.data.ComputedStats
import com.example.data.CostKind
import com.example.data.GameConstants
import com.example.data.GameSaveState
import com.example.data.GameSettings
import com.example.data.HeroCatalog
import com.example.data.HeroId
import com.example.data.ProgressionMath
import com.example.data.QualityPreset
import com.example.data.SkillDef
import com.example.data.SkillSlot
import com.example.ui.viewmodel.CombatMode
import java.util.Random
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Isolates the 60Hz combat simulation loop so UI stays decoupled
 * and a future C++ NDK implementation can back the same contract.
 */
interface CombatSimEngine {
    fun initRun(save: GameSaveState, stats: ComputedStats, mode: CombatMode, startGate: Int)
    fun updateInput(joyX: Float, joyY: Float)
    fun setAutoBasic(enabled: Boolean)
    fun setChannelingBeam(active: Boolean)
    fun triggerSkill(slot: SkillSlot): Boolean
    fun stepFrame(dtSeconds: Float): List<SimEvent>
    fun advanceToNextGate(): Boolean
    fun snapshotHud(): HudSnapshot
}

class AbyssalSimEngine : CombatSimEngine {
    companion object {
        const val ARENA_HALF_W = 1150f
        const val ARENA_HALF_H = 760f
        const val FIXED_DT = 1f / 60f
        const val MAX_PROJECTILES = 180
        const val MAX_HAZARDS = 64
        const val MAX_BURSTS = 48
        const val MAX_AFTERIMAGES = 32
        const val MAX_PARTICLES = 260
        const val MAX_DROPS = 180
        const val CELL_SIZE = 120f
    }

    var hero: HeroId = HeroId.INFERNO_MAGE
        private set
    var stats: ComputedStats = ProgressionMath.computeStats(GameSaveState())
        private set
    var mode: CombatMode = CombatMode.LADDER
        private set
    var quality: QualityPreset = QualityPreset.HIGH
        private set

    fun updateLiveSettings(settings: GameSettings) {
        quality = settings.qualityPreset
        shakeMultiplier = settings.shakeIntensity
    }

    var gateFloor = 1
        private set
    var template = GateTemplate.OSSUARY_CROSS
        private set
    var affix = GateAffix.NONE
        private set

    // Player simulation state
    var playerX = 0f
    var playerY = 0f
    var playerZ = 0f
    var playerVz = 0f
    var playerFacingRight = true
    var playerDirY = 1f // +1 front, -1 back, 0 side
    var playerIFrames = 0f
    var dashTime = 0f
    var dashVx = 0f
    var dashVy = 0f
    var dashTrailDamage = 0.0
    var dashSlashDamage = 0.0
    var dashTrailTimer = 0f
    val dashHitIds = HashSet<Int>(16)

    var hp = 120.0
    var mana = 100.0
    var stamina = 100.0
    var ultGauge = 0f
    var currentLevel = 1
    var runSouls = 0L
    var runKoins = 0L
    var levelProgressSouls = 0L
    var nextLevelReq = 50L

    var gateKills = 0
    var totalRunKills = 0
    var wardensSlain = 0
    var elapsedSecondsFloat = 0f
    var portalOpen = false
    var portalX = 0f
    var portalY = -120f
    var isDead = false

    // Input & combat timers
    private var joyX = 0f
    private var joyY = 0f
    var autoBasicEnabled = false
        private set
    var channelingBeam = false
        private set
    private var basicFireTimer = 0f
    private var beamTickTimer = 0f
    private var spawnTimer = 0f
    private var cursedGroundTimer = 4f
    private var gunUltTimer = 0f
    private var gunUltShotAcc = 0f
    private var eliteSpawnedThisGate = false
    private var bossSpawnedThisGate = false

    // Camera & game-feel
    var camX = 0f
    var camY = 0f
    var shakeTrauma = 0f
    var hitStopTimer = 0f
    var shakeMultiplier = 0.8f

    // Pools
    val obstacles = mutableListOf<ObstacleRect>()
    val enemies = Array(200) { EnemyEntity() }
    val projectiles = Array(MAX_PROJECTILES) { ProjectileEntity() }
    val hazards = Array(MAX_HAZARDS) { HazardZone() }
    val bursts = Array(MAX_BURSTS) { VisualBurst() }
    val afterimages = Array(MAX_AFTERIMAGES) { AfterimageEntity() }
    val particles = Array(MAX_PARTICLES) { ParticleEntity() }
    val damageNumbers = Array(GameConstants.MAX_DAMAGE_NUMBERS_ON_SCREEN) { DamageNumberEntity() }
    val drops = Array(MAX_DROPS) { LootDrop() }

    private val spatialGrid = HashMap<Int, MutableList<EnemyEntity>>(128)
    private val events = mutableListOf<SimEvent>()
    private val rng = Random()
    private var nextEntityId = 1
    private var accumulator = 0f
    private var damageNumCursor = 0
    private var playerSkills: List<SkillDef> = emptyList()

    override fun initRun(save: GameSaveState, stats: ComputedStats, mode: CombatMode, startGate: Int) {
        this.hero = save.selectedHero
        this.stats = stats
        this.mode = mode
        this.quality = save.settings.qualityPreset
        this.shakeMultiplier = save.settings.shakeIntensity
        this.currentLevel = save.level
        this.levelProgressSouls = save.souls
        this.nextLevelReq = GameConstants.expForNextLevel(save.level)
        this.playerSkills = HeroCatalog.skillsFor(hero)

        hp = stats.maxHp
        mana = stats.maxMana
        stamina = stats.maxStamina
        ultGauge = 0f
        runSouls = 0L
        runKoins = 0L
        totalRunKills = 0
        wardensSlain = 0
        elapsedSecondsFloat = 0f
        isDead = false
        autoBasicEnabled = false
        channelingBeam = false
        hitStopTimer = 0f
        shakeTrauma = 0f

        setupGate(if (mode == CombatMode.LADDER) startGate else 1)
    }

    private fun setupGate(floor: Int) {
        gateFloor = floor
        gateKills = 0
        portalOpen = false
        eliteSpawnedThisGate = false
        bossSpawnedThisGate = false
        playerX = 0f
        playerY = 0f
        playerZ = 0f
        playerVz = 0f
        camX = 0f
        camY = 0f
        dashTime = 0f
        playerIFrames = 0.8f
        gunUltTimer = 0f

        enemies.forEach { it.active = false }
        projectiles.forEach { it.active = false }
        hazards.forEach { it.active = false }
        bursts.forEach { it.active = false }
        afterimages.forEach { it.active = false }
        particles.forEach { it.active = false }
        damageNumbers.forEach { it.active = false }
        drops.forEach { it.active = false }

        // Deterministic seeded procedural template & obstacles per floor
        val floorSeed = floor * 7919L + (if (mode == CombatMode.ENDLESS) 99991L else 17L)
        val genRng = Random(floorSeed)
        template = GateTemplate.entries[genRng.nextInt(GateTemplate.entries.size)]
        affix = if (mode == CombatMode.ENDLESS || floor >= 2) {
            GateAffix.entries[genRng.nextInt(GateAffix.entries.size)]
        } else GateAffix.NONE

        obstacles.clear()
        when (template) {
            GateTemplate.OSSUARY_CROSS -> {
                obstacles.add(ObstacleRect(-360f, -240f, 65f, 45f))
                obstacles.add(ObstacleRect(360f, -240f, 65f, 45f))
                obstacles.add(ObstacleRect(-360f, 240f, 65f, 45f))
                obstacles.add(ObstacleRect(360f, 240f, 65f, 45f))
            }
            GateTemplate.SUNKEN_CHAPEL -> {
                for (i in -1..1 step 2) {
                    obstacles.add(ObstacleRect(i * 260f, -220f, 42f, 42f))
                    obstacles.add(ObstacleRect(i * 260f, 0f, 42f, 42f))
                    obstacles.add(ObstacleRect(i * 260f, 220f, 42f, 42f))
                }
            }
            GateTemplate.GRAVEYARD_RING -> {
                for (k in 0 until 6) {
                    val a = k * (PI * 2.0 / 6.0)
                    obstacles.add(ObstacleRect((cos(a) * 380.0).toFloat(), (sin(a) * 290.0).toFloat(), 44f, 44f))
                }
            }
            GateTemplate.RUINED_NAVE -> {
                obstacles.add(ObstacleRect(-480f, 0f, 55f, 130f))
                obstacles.add(ObstacleRect(480f, 0f, 55f, 130f))
            }
            GateTemplate.BLOOD_COURT -> {
                obstacles.add(ObstacleRect(0f, -310f, 90f, 40f))
                obstacles.add(ObstacleRect(0f, 310f, 90f, 40f))
            }
        }

        // Initial wave burst
        repeat(10) { spawnEnemy(EnemyRank.NORMAL) }
        if (mode == CombatMode.LADDER && floor % 10 == 0) {
            spawnWardenBoss(floor)
        } else if (mode == CombatMode.LADDER && floor % 5 == 0) {
            spawnEnemy(EnemyRank.ELITE)
            eliteSpawnedThisGate = true
        }
    }

    override fun updateInput(joyX: Float, joyY: Float) {
        val len = hypot(joyX, joyY)
        if (len > 1f) {
            this.joyX = joyX / len
            this.joyY = joyY / len
        } else {
            this.joyX = joyX
            this.joyY = joyY
        }
    }

    override fun setAutoBasic(enabled: Boolean) {
        autoBasicEnabled = enabled
    }

    override fun setChannelingBeam(active: Boolean) {
        channelingBeam = active
    }

    /**
     * Single shared targeting helper per Section 4.3:
     * Used by Basic, all offensive Skills, Homing/Orbital effects, and Ults.
     */
    fun findNearestTarget(fromX: Float = playerX, fromY: Float = playerY, maxRange: Float = 1600f): EnemyEntity? {
        var best: EnemyEntity? = null
        var bestDistSq = maxRange * maxRange
        for (e in enemies) {
            if (!e.active) continue
            val dx = e.x - fromX
            val dy = e.y - fromY
            val d2 = dx * dx + dy * dy
            if (d2 < bestDistSq) {
                bestDistSq = d2
                best = e
            }
        }
        return best
    }

    override fun triggerSkill(slot: SkillSlot): Boolean {
        if (isDead) return false
        val skill = playerSkills.firstOrNull { it.slot == slot } ?: return false
        if (slot == SkillSlot.ULT) {
            if (ultGauge < GameConstants.ULT_MAX_GAUGE) {
                events.add(SimEvent.DeniedSkill)
                return false
            }
            ultGauge = 0f
            executeUlt(skill)
            events.add(SimEvent.UltFired)
            events.add(SimEvent.CastSfx(slot, hero))
            return true
        }

        val cost = stats.effectiveSkillCost(skill)
        when (skill.costKind) {
            CostKind.FREE -> Unit
            CostKind.MAGIC -> {
                if (mana < cost) {
                    events.add(SimEvent.DeniedSkill)
                    return false
                }
                mana -= cost
            }
            CostKind.MAGIC_CHANNEL -> {
                if (mana < cost * 0.25) {
                    events.add(SimEvent.DeniedSkill)
                    return false
                }
                channelingBeam = !channelingBeam
                events.add(SimEvent.CastSfx(slot, hero))
                return true
            }
            CostKind.STAMINA -> {
                if (stamina < cost) {
                    events.add(SimEvent.DeniedSkill)
                    return false
                }
                stamina -= cost
            }
            CostKind.ULT_GAUGE -> Unit
        }

        executeSkill(skill)
        events.add(SimEvent.CastSfx(slot, hero))
        return true
    }

    private fun executeSkill(skill: SkillDef) {
        val target = findNearestTarget()
        val aimAngle = if (target != null) {
            atan2(target.y - playerY, target.x - playerX)
        } else {
            if (playerFacingRight) 0f else PI.toFloat()
        }
        if (target != null) {
            playerFacingRight = target.x >= playerX
        }

        when (hero) {
            HeroId.INFERNO_MAGE -> when (skill.slot) {
                SkillSlot.BASIC -> {
                    spawnProjectile(
                        kind = ProjectileKind.MAGE_SKULL,
                        isBasic = true,
                        x = playerX,
                        y = playerY,
                        angle = aimAngle,
                        speed = 540f,
                        radius = 16f,
                        baseDamage = skill.baseDamage,
                        aoeDamage = skill.baseDamage,
                        aoeRadius = 78f * stats.aoeMult.toFloat(),
                        pierce = 0,
                        maxLife = 2.0f,
                        homing = true,
                        color = GameConstants.NecroticGreen,
                    )
                }
                SkillSlot.SKILL_1 -> {
                    // Hellfire Nova: expanding 3m->6m ring around self
                    val r = 210f * stats.aoeMult.toFloat()
                    spawnBurst(VisualBurstKind.HELLFIRE_NOVA, playerX, playerY, radius = r, color = GameConstants.NecroticGreen, maxLife = 0.45f)
                    damageEnemiesInRadius(playerX, playerY, r, skill.baseDamage, isSkill = true, isBasic = false)
                    shakeTrauma = (shakeTrauma + 0.3f).coerceAtMost(1f)
                }
                SkillSlot.SKILL_2 -> Unit // Channel toggled
                SkillSlot.SKILL_3 -> {
                    // Soulfire Meteor: sigil at nearest target, 1.2s delay, 4m AoE
                    val tx = target?.x ?: (playerX + cos(aimAngle) * 180f)
                    val ty = target?.y ?: (playerY + sin(aimAngle) * 180f)
                    val h = acquireHazard() ?: return
                    h.active = true
                    h.kind = HazardKind.METEOR_SIGIL
                    h.isPlayer = true
                    h.x = tx; h.y = ty
                    h.radius = 165f * stats.aoeMult.toFloat()
                    h.damage = skill.baseDamage
                    h.life = 0f; h.maxLife = 1.2f
                    h.meteorHeight = 320f
                    h.triggered = false
                }
                SkillSlot.SKILL_4 -> {
                    // Demonic Dash: 6m dash + 0.3s i-frames + fire trail
                    startDash(distance = 240f, duration = 0.22f, trailDmg = skill.baseDamage, slashDmg = 0.0, color = GameConstants.NecroticGreen)
                }
                SkillSlot.ULT -> Unit
            }

            HeroId.TOMMY_GUNNER -> when (skill.slot) {
                SkillSlot.BASIC -> {
                    // Cursed Barrage: 3-bullet cone at nearest, pierces 2
                    for (offset in -1..1) {
                        spawnProjectile(
                            kind = ProjectileKind.GUNNER_BULLET,
                            isBasic = true,
                            x = playerX,
                            y = playerY,
                            angle = aimAngle + offset * 0.11f,
                            speed = 820f,
                            radius = 10f,
                            baseDamage = skill.baseDamage,
                            aoeDamage = 0.0,
                            aoeRadius = 0f,
                            pierce = 2,
                            maxLife = 1.15f,
                            homing = false,
                            color = GameConstants.ArcaneViolet,
                        )
                    }
                }
                SkillSlot.SKILL_1 -> {
                    // Bullet Tempest: 360-degree hail of 12 bullets
                    for (i in 0 until 12) {
                        val ang = (i * (2.0 * PI / 12.0)).toFloat()
                        spawnProjectile(
                            kind = ProjectileKind.GUNNER_BULLET,
                            isBasic = false,
                            x = playerX,
                            y = playerY,
                            angle = ang,
                            speed = 760f,
                            radius = 11f,
                            baseDamage = skill.baseDamage,
                            aoeDamage = 0.0,
                            aoeRadius = 0f,
                            pierce = 1,
                            maxLife = 1.25f,
                            homing = false,
                            color = GameConstants.ArcaneViolet,
                        )
                    }
                    shakeTrauma = (shakeTrauma + 0.25f).coerceAtMost(1f)
                }
                SkillSlot.SKILL_2 -> {
                    // Hex Snipe: lock-on piercing rail-round + 80 detonation
                    val tx = target?.x ?: (playerX + cos(aimAngle) * 520f)
                    val ty = target?.y ?: (playerY + sin(aimAngle) * 520f)
                    spawnBurst(VisualBurstKind.SNIPE_LINE, playerX, playerY, tx = tx, ty = ty, color = GameConstants.Crimson, maxLife = 0.28f)
                    spawnProjectile(
                        kind = ProjectileKind.GUNNER_SNIPE,
                        isBasic = false,
                        x = playerX,
                        y = playerY,
                        angle = aimAngle,
                        speed = 1180f,
                        radius = 14f,
                        baseDamage = skill.baseDamage,
                        aoeDamage = 80.0,
                        aoeRadius = 90f * stats.aoeMult.toFloat(),
                        pierce = 4,
                        maxLife = 0.9f,
                        homing = false,
                        color = GameConstants.Crimson,
                    )
                    shakeTrauma = (shakeTrauma + 0.35f).coerceAtMost(1f)
                }
                SkillSlot.SKILL_3 -> {
                    // Rose Mine Trap: 3 mines at nearest cluster, 0.6s arm fuse, 2.5m bloom
                    val cx = target?.x ?: (playerX + cos(aimAngle) * 140f)
                    val cy = target?.y ?: (playerY + sin(aimAngle) * 140f)
                    for (m in 0 until 3) {
                        val a = m * (2.0 * PI / 3.0)
                        val h = acquireHazard() ?: break
                        h.active = true
                        h.kind = HazardKind.ROSE_MINE
                        h.isPlayer = true
                        h.x = cx + (cos(a) * 54.0).toFloat()
                        h.y = cy + (sin(a) * 54.0).toFloat()
                        h.radius = 115f * stats.aoeMult.toFloat()
                        h.damage = skill.baseDamage
                        h.life = 0f
                        h.maxLife = 8.0f
                        h.armTime = 0.6f
                        h.triggered = false
                    }
                }
                SkillSlot.SKILL_4 -> {
                    // Phantom Step: evasive dash + 4 suppressing shots
                    startDash(distance = 220f, duration = 0.20f, trailDmg = 0.0, slashDmg = 0.0, color = GameConstants.HotMagenta)
                    for (s in -1..2) {
                        spawnProjectile(
                            kind = ProjectileKind.GUNNER_BULLET,
                            isBasic = false,
                            x = playerX,
                            y = playerY,
                            angle = aimAngle + s * 0.14f,
                            speed = 800f,
                            radius = 10f,
                            baseDamage = skill.baseDamage,
                            aoeDamage = 0.0,
                            aoeRadius = 0f,
                            pierce = 1,
                            maxLife = 1.0f,
                            homing = false,
                            color = GameConstants.HotMagenta,
                        )
                    }
                }
                SkillSlot.ULT -> Unit
            }

            HeroId.SCYTHE_MAIDEN -> when (skill.slot) {
                SkillSlot.BASIC -> {
                    // Reaper's Cleave: 120-degree arc facing nearest
                    val arcR = 148f * stats.aoeMult.toFloat()
                    spawnBurst(VisualBurstKind.REAPER_CLEAVE_ARC, playerX, playerY, radius = arcR, angle = aimAngle, color = GameConstants.ArcaneViolet, maxLife = 0.24f)
                    damageEnemiesInCone(playerX, playerY, arcR, aimAngle, halfConeRad = (PI / 3.0).toFloat(), baseDmg = skill.baseDamage, isSkill = false, isBasic = true)
                }
                SkillSlot.SKILL_1 -> {
                    // Death Vortex: 4m pull & shred for 3s
                    val h = acquireHazard() ?: return
                    h.active = true
                    h.kind = HazardKind.DEATH_VORTEX
                    h.isPlayer = true
                    h.x = playerX; h.y = playerY
                    h.radius = 165f * stats.aoeMult.toFloat()
                    h.damage = skill.baseDamage
                    h.life = 0f; h.maxLife = 3.0f
                    h.tickTimer = 0f
                }
                SkillSlot.SKILL_2 -> {
                    // Phantom Pull: chains nearest 3 targets, reels in
                    val nearest3 = enemies.asSequence()
                        .filter { it.active }
                        .sortedBy { (it.x - playerX) * (it.x - playerX) + (it.y - playerY) * (it.y - playerY) }
                        .take(3)
                        .toList()
                    nearest3.forEach { e ->
                        spawnBurst(VisualBurstKind.PHANTOM_CHAIN, playerX, playerY, tx = e.x, ty = e.y, color = GameConstants.HotMagenta, maxLife = 0.30f)
                        applyHitToEnemy(e, skill.baseDamage, isSkill = true, isBasic = false)
                        if (e.active) {
                            val dx = playerX - e.x
                            val dy = playerY - e.y
                            val dist = hypot(dx, dy).coerceAtLeast(1f)
                            val pull = min(dist * 0.65f, 160f)
                            e.x += (dx / dist) * pull
                            e.y += (dy / dist) * pull
                        }
                    }
                }
                SkillSlot.SKILL_3 -> {
                    // Abyssal Slam: leap with Z height to nearest -> 3.5m eruption
                    val tx = target?.x ?: (playerX + cos(aimAngle) * 140f)
                    val ty = target?.y ?: (playerY + sin(aimAngle) * 140f)
                    val dx = tx - playerX
                    val dy = ty - playerY
                    val d = hypot(dx, dy).coerceAtMost(240f)
                    val ang = atan2(dy, dx)
                    playerX = (playerX + cos(ang) * d).coerceIn(-ARENA_HALF_W + 40f, ARENA_HALF_W - 40f)
                    playerY = (playerY + sin(ang) * d).coerceIn(-ARENA_HALF_H + 40f, ARENA_HALF_H - 40f)
                    playerZ = 68f
                    playerVz = -260f
                    playerIFrames = max(playerIFrames, 0.28f)
                    val slamR = 150f * stats.aoeMult.toFloat()
                    spawnBurst(VisualBurstKind.ABYSSAL_SLAM_RING, playerX, playerY, radius = slamR, color = GameConstants.HotMagenta, maxLife = 0.42f)
                    damageEnemiesInRadius(playerX, playerY, slamR, skill.baseDamage, isSkill = true, isBasic = false)
                    shakeTrauma = (shakeTrauma + 0.48f).coerceAtMost(1f)
                }
                SkillSlot.SKILL_4 -> {
                    // Reaper's Rush: 7m slash-through dash
                    startDash(distance = 270f, duration = 0.24f, trailDmg = 0.0, slashDmg = skill.baseDamage, color = GameConstants.ArcaneViolet)
                }
                SkillSlot.ULT -> Unit
            }
        }
    }

    private fun executeUlt(skill: SkillDef) {
        hitStopTimer = 0.08f
        shakeTrauma = 0.9f
        val target = findNearestTarget()
        when (hero) {
            HeroId.INFERNO_MAGE -> {
                // 5 pursuing orbital skulls for 8s
                for (i in 0 until 5) {
                    val p = acquireProjectile() ?: break
                    p.active = true
                    p.kind = ProjectileKind.MAGE_ORBIT_SKULL
                    p.isPlayer = true
                    p.isBasic = false
                    p.orbitAngle = (i * (2.0 * PI / 5.0)).toFloat()
                    p.x = playerX + cos(p.orbitAngle) * 75f
                    p.y = playerY + sin(p.orbitAngle) * 75f
                    p.radius = 20f
                    p.damage = skill.baseDamage
                    p.aoeDamage = 0.0
                    p.pierceLeft = 999
                    p.life = 0f
                    p.maxLife = 8.0f
                    p.color = GameConstants.NecroticGreen
                    p.hitIds.clear()
                }
            }
            HeroId.TOMMY_GUNNER -> {
                // 6s spectral gatling torrent (8 shots/s)
                gunUltTimer = 6.0f
                gunUltShotAcc = 0f
            }
            HeroId.SCYTHE_MAIDEN -> {
                // Reaper avatar colossal cross-slash at nearest
                val cx = target?.x ?: playerX
                val cy = target?.y ?: playerY
                val r = 240f * stats.aoeMult.toFloat()
                spawnBurst(VisualBurstKind.ABYSSAL_HARVEST_CROSS, cx, cy, radius = r, color = GameConstants.HotMagenta, maxLife = 0.65f)
                damageEnemiesInRadius(cx, cy, r, skill.baseDamage, isSkill = true, isBasic = false)
            }
        }
    }

    private fun startDash(distance: Float, duration: Float, trailDmg: Double, slashDmg: Double, color: Color) {
        val target = findNearestTarget()
        val angle = if (hypot(joyX, joyY) > 0.15f) {
            atan2(joyY, joyX)
        } else if (target != null) {
            atan2(target.y - playerY, target.x - playerX)
        } else {
            if (playerFacingRight) 0f else PI.toFloat()
        }
        val speed = distance / duration
        dashVx = cos(angle) * speed
        dashVy = sin(angle) * speed
        dashTime = duration
        playerIFrames = max(playerIFrames, GameConstants.DASH_IFRAME_SECONDS)
        dashTrailDamage = trailDmg
        dashSlashDamage = slashDmg
        dashTrailTimer = 0f
        dashHitIds.clear()
        spawnParticles(playerX, playerY, 12, color)
    }

    override fun stepFrame(dtSeconds: Float): List<SimEvent> {
        events.clear()
        if (isDead) return events

        val clamped = dtSeconds.coerceIn(0f, 0.05f)
        accumulator += clamped
        while (accumulator >= FIXED_DT) {
            fixedStep(FIXED_DT)
            accumulator -= FIXED_DT
        }
        return events
    }

    private fun fixedStep(dt: Float) {
        if (hitStopTimer > 0f) {
            hitStopTimer -= dt
            shakeTrauma = (shakeTrauma - dt * 1.4f).coerceAtLeast(0f)
            return
        }

        elapsedSecondsFloat += dt
        shakeTrauma = (shakeTrauma - dt * 1.6f).coerceAtLeast(0f)
        if (playerIFrames > 0f) playerIFrames = (playerIFrames - dt).coerceAtLeast(0f)

        // Vertical leap settle
        if (playerZ > 0f || playerVz != 0f) {
            playerZ += playerVz * dt
            playerVz -= 780f * dt
            if (playerZ <= 0f) {
                playerZ = 0f
                playerVz = 0f
            }
        }

        // Continuous passive regen (no spend-delay penalty)
        hp = min(stats.maxHp, hp + stats.hpRegenPerSec * stats.healingReceivedMult * dt)
        mana = min(stats.maxMana, mana + stats.manaRegenPerSec * dt)
        stamina = min(stats.maxStamina, stamina + stats.staminaRegenPerSec * dt)

        // Movement or Dash
        if (dashTime > 0f) {
            dashTime -= dt
            movePlayerWithObstacles(dashVx * dt, dashVy * dt)
            dashTrailTimer -= dt
            if (dashTrailTimer <= 0f) {
                dashTrailTimer = 0.045f
                spawnAfterimage(if (hero == HeroId.INFERNO_MAGE) GameConstants.NecroticGreen else GameConstants.HotMagenta)
                if (dashTrailDamage > 0.0) {
                    val h = acquireHazard()
                    if (h != null) {
                        h.active = true
                        h.kind = HazardKind.FIRE_TRAIL
                        h.isPlayer = true
                        h.x = playerX; h.y = playerY
                        h.radius = 52f * stats.aoeMult.toFloat()
                        h.damage = dashTrailDamage
                        h.life = 0f; h.maxLife = 1.4f; h.tickTimer = 0f
                    }
                }
            }
            if (dashSlashDamage > 0.0) {
                for (e in enemies) {
                    if (!e.active || dashHitIds.contains(e.id)) continue
                    if (hypot(e.x - playerX, e.y - playerY) <= e.radius + 48f) {
                        dashHitIds.add(e.id)
                        applyHitToEnemy(e, dashSlashDamage, isSkill = true, isBasic = false)
                    }
                }
            }
        } else {
            val moveSpeed = GameConstants.BASE_MOVE_SPEED * stats.moveSpeedMult.toFloat()
            val mx = joyX * moveSpeed * dt
            val my = joyY * moveSpeed * dt
            if (hypot(joyX, joyY) > 0.08f) {
                movePlayerWithObstacles(mx, my)
                if (kotlin.math.abs(joyX) > 0.25f) playerFacingRight = joyX > 0f
                playerDirY = when {
                    joyY < -0.45f -> -1f
                    joyY > 0.45f -> 1f
                    else -> 0f
                }
            }
        }

        // Smooth follow camera
        camX += (playerX - camX) * 0.14f
        camY += (playerY - camY) * 0.14f

        // Mage Cursed Flame Beam continuous channel
        if (channelingBeam && hero == HeroId.INFERNO_MAGE) {
            val beamSkill = playerSkills[2]
            val costPerSec = stats.effectiveSkillCost(beamSkill)
            if (mana >= costPerSec * dt) {
                mana -= costPerSec * dt
                beamTickTimer -= dt
                val target = findNearestTarget()
                val aimAngle = if (target != null) atan2(target.y - playerY, target.x - playerX)
                else if (playerFacingRight) 0f else PI.toFloat()
                val bx = playerX + cos(aimAngle) * 520f
                val by = playerY + sin(aimAngle) * 520f
                if (beamTickTimer <= 0f) {
                    beamTickTimer = 0.20f / stats.castSpeedMult.toFloat()
                    spawnBurst(VisualBurstKind.FLAME_BEAM, playerX, playerY, tx = bx, ty = by, color = GameConstants.NecroticGreen, maxLife = 0.20f)
                    damageEnemiesAlongSegment(playerX, playerY, bx, by, width = 34f * stats.aoeMult.toFloat(), baseDmg = beamSkill.baseDamage * 0.20)
                }
            } else {
                channelingBeam = false
                events.add(SimEvent.DeniedSkill)
            }
        } else {
            channelingBeam = false
        }

        // Gunner Crimson Doomsday Ult torrent (8 shots/s for 6s)
        if (gunUltTimer > 0f) {
            gunUltTimer -= dt
            gunUltShotAcc += dt * 8f * stats.castSpeedMult.toFloat()
            val ultSkill = playerSkills.last()
            while (gunUltShotAcc >= 1f) {
                gunUltShotAcc -= 1f
                val target = findNearestTarget()
                val ang = if (target != null) atan2(target.y - playerY, target.x - playerX)
                else if (playerFacingRight) 0f else PI.toFloat()
                spawnProjectile(
                    kind = ProjectileKind.GUNNER_GATLING,
                    isBasic = false,
                    x = playerX,
                    y = playerY,
                    angle = ang + (rng.nextFloat() - 0.5f) * 0.14f,
                    speed = 920f,
                    radius = 12f,
                    baseDamage = ultSkill.baseDamage,
                    aoeDamage = 0.0,
                    aoeRadius = 0f,
                    pierce = 2,
                    maxLife = 1.1f,
                    homing = false,
                    color = GameConstants.Crimson,
                )
                events.add(SimEvent.CastSfx(SkillSlot.BASIC, HeroId.TOMMY_GUNNER))
            }
        }

        // AUTO fires basic attack at nearest target ONLY (never skills or ults)
        basicFireTimer -= dt
        if (autoBasicEnabled && basicFireTimer <= 0f) {
            val target = findNearestTarget(maxRange = 760f)
            if (target != null) {
                triggerSkill(SkillSlot.BASIC)
                val baseCadence = when (hero) {
                    HeroId.INFERNO_MAGE -> 0.44f
                    HeroId.TOMMY_GUNNER -> 0.22f
                    HeroId.SCYTHE_MAIDEN -> 0.40f
                }
                basicFireTimer = (baseCadence / stats.castSpeedMult.toFloat()).coerceAtLeast(0.08f)
            }
        }

        // Affix: Cursed Ground periodic hazard
        if (affix == GateAffix.CURSED_GROUND) {
            cursedGroundTimer -= dt
            if (cursedGroundTimer <= 0f) {
                cursedGroundTimer = 4.5f
                val h = acquireHazard()
                if (h != null) {
                    h.active = true
                    h.kind = HazardKind.CURSED_GROUND_SIGIL
                    h.isPlayer = false
                    h.x = playerX + (rng.nextFloat() - 0.5f) * 260f
                    h.y = playerY + (rng.nextFloat() - 0.5f) * 220f
                    h.radius = 65f
                    h.damage = GameConstants.enemyBaseDamage(gateFloor) * 1.3
                    h.life = 0f; h.maxLife = 1.5f; h.triggered = false
                }
            }
        }

        // Spawner (continues even after portal opens: greed is a strategy!)
        updateSpawner(dt)

        // Spatial Hash rebuild for fast 60Hz enemy collisions
        rebuildSpatialGrid()

        // Update Projectiles, Hazards, Enemies, Drops, Bursts, Particles, Afterimages, Damage Numbers
        updateProjectiles(dt)
        updateHazards(dt)
        updateEnemies(dt)
        updateDrops(dt)
        updateCosmetics(dt)

        // Check Portal Entry in Ladder Mode
        if (mode == CombatMode.LADDER && portalOpen) {
            if (hypot(playerX - portalX, playerY - portalY) <= 56f) {
                events.add(SimEvent.GateCleared)
            }
        }
    }

    fun advanceToNextGateInternal() {
        setupGate(gateFloor + 1)
    }

    override fun advanceToNextGate(): Boolean {
        if (mode != CombatMode.LADDER || !portalOpen) return false
        advanceToNextGateInternal()
        return true
    }

    private fun updateSpawner(dt: Float) {
        val activeCount = enemies.count { it.active }
        val maxCap = quality.maxEnemies
        val intensity = if (mode == CombatMode.ENDLESS) 1f + totalRunKills / 50f else 1f + gateKills / 65f
        val interval = (1.15f / intensity).coerceAtLeast(0.22f)
        spawnTimer -= dt
        if (spawnTimer <= 0f && activeCount < maxCap) {
            spawnTimer = interval
            val pack = if (mode == CombatMode.ENDLESS) (2 + (totalRunKills / 45)).coerceAtMost(6) else 2
            repeat(pack) {
                if (enemies.count { e -> e.active } < maxCap) {
                    spawnEnemy(EnemyRank.NORMAL)
                }
            }
        }
    }

    private fun spawnEnemy(rank: EnemyRank) {
        val e = enemies.firstOrNull { !it.active } ?: return
        val angle = rng.nextFloat() * (2f * PI.toFloat())
        val dist = 520f + rng.nextFloat() * 190f
        val sx = (playerX + cos(angle) * dist).coerceIn(-ARENA_HALF_W + 40f, ARENA_HALF_W - 40f)
        val sy = (playerY + sin(angle) * dist).coerceIn(-ARENA_HALF_H + 40f, ARENA_HALF_H - 40f)

        val tier = (gateFloor - 1) / 10
        val availableFamilies = when {
            mode == CombatMode.ENDLESS -> EnemyFamily.entries
            tier == 0 -> listOf(EnemyFamily.SKELETON, EnemyFamily.IMP, EnemyFamily.BAT, EnemyFamily.SPIDER)
            else -> EnemyFamily.entries
        }
        val family = availableFamilies[rng.nextInt(availableFamilies.size)]

        val effFloor = if (mode == CombatMode.ENDLESS) 1 + totalRunKills / 25 else gateFloor
        var hpVal = GameConstants.enemyBaseHp(effFloor)
        var dmgVal = GameConstants.enemyBaseDamage(effFloor)
        if (affix == GateAffix.IRON_SKIN) hpVal *= 1.25
        if (rank == EnemyRank.ELITE) {
            hpVal *= 4.8
            dmgVal *= 1.65
        }
        val speedMul = family.speedMul * (if (affix == GateAffix.BLOOD_MOON) 1.20f else 1f)

        e.active = true
        e.id = nextEntityId++
        e.x = sx; e.y = sy
        e.z = if (family.isFlying) 24f else 0f
        e.vx = 0f; e.vy = 0f
        e.family = family
        e.rank = rank
        e.radius = if (rank == EnemyRank.ELITE) family.baseRadius * 1.45f else family.baseRadius
        e.hp = hpVal
        e.maxHp = hpVal
        e.damage = dmgVal
        e.speed = 92f * speedMul
        e.hitFlash = 0f
        e.animPhase = rng.nextFloat() * 6.28f
        e.attackTimer = 0.5f
        e.specialTimer = 2.6f
    }

    private fun spawnWardenBoss(floor: Int) {
        val e = enemies.firstOrNull { !it.active } ?: return
        val isArachne = (floor / 10) % 2 == 0
        val hpVal = GameConstants.enemyBaseHp(floor) * 18.0
        val dmgVal = GameConstants.enemyBaseDamage(floor) * 2.4

        e.active = true
        e.id = nextEntityId++
        e.x = playerX
        e.y = (playerY - 380f).coerceIn(-ARENA_HALF_H + 80f, ARENA_HALF_H - 80f)
        e.z = 0f
        e.family = EnemyFamily.ABYSSAL_MONSTER
        e.rank = if (isArachne) EnemyRank.WARDEN_ARACHNE else EnemyRank.WARDEN_MALAKOR
        e.radius = 48f
        e.hp = hpVal
        e.maxHp = hpVal
        e.damage = dmgVal
        e.speed = 104f
        e.hitFlash = 0f
        e.animPhase = 0f
        e.attackTimer = 0.8f
        e.specialTimer = 3.2f
        bossSpawnedThisGate = true
    }

    private fun rebuildSpatialGrid() {
        spatialGrid.values.forEach { it.clear() }
        for (e in enemies) {
            if (!e.active) continue
            val key = cellKey(e.x, e.y)
            spatialGrid.getOrPut(key) { ArrayList(8) }.add(e)
        }
    }

    private fun cellKey(x: Float, y: Float): Int {
        val cx = kotlin.math.floor(x / CELL_SIZE).toInt() + 100
        val cy = kotlin.math.floor(y / CELL_SIZE).toInt() + 100
        return (cx shl 12) or (cy and 0xFFF)
    }

    private fun queryNearbyEnemies(x: Float, y: Float, radius: Float): List<EnemyEntity> {
        val minCx = kotlin.math.floor((x - radius) / CELL_SIZE).toInt() + 100
        val maxCx = kotlin.math.floor((x + radius) / CELL_SIZE).toInt() + 100
        val minCy = kotlin.math.floor((y - radius) / CELL_SIZE).toInt() + 100
        val maxCy = kotlin.math.floor((y + radius) / CELL_SIZE).toInt() + 100
        val out = ArrayList<EnemyEntity>(16)
        for (cx in minCx..maxCx) {
            for (cy in minCy..maxCy) {
                spatialGrid[(cx shl 12) or (cy and 0xFFF)]?.let { out.addAll(it) }
            }
        }
        return out
    }

    private fun updateProjectiles(dt: Float) {
        for (p in projectiles) {
            if (!p.active) continue
            p.life += dt
            if (p.life >= p.maxLife) {
                p.active = false
                continue
            }

            if (p.kind == ProjectileKind.MAGE_ORBIT_SKULL) {
                p.orbitAngle += dt * 4.2f * stats.castSpeedMult.toFloat()
                val target = findNearestTarget(p.x, p.y, 450f)
                if (target != null && hypot(target.x - playerX, target.y - playerY) < 340f) {
                    val ang = atan2(target.y - p.y, target.x - p.x)
                    p.x += cos(ang) * 320f * dt
                    p.y += sin(ang) * 320f * dt
                } else {
                    val ox = playerX + cos(p.orbitAngle) * 105f
                    val oy = playerY + sin(p.orbitAngle) * 105f
                    p.x += (ox - p.x) * 8f * dt
                    p.y += (oy - p.y) * 8f * dt
                }
                for (e in queryNearbyEnemies(p.x, p.y, p.radius + 32f)) {
                    if (!e.active) continue
                    if (hypot(e.x - p.x, e.y - p.y) <= e.radius + p.radius && !p.hitIds.contains(e.id)) {
                        p.hitIds.add(e.id)
                        applyHitToEnemy(e, p.damage, isSkill = true, isBasic = false)
                        if (p.hitIds.size > 20) p.hitIds.clear()
                    }
                }
                continue
            }

            if (p.homing && p.isPlayer) {
                val target = findNearestTarget(p.x, p.y, 520f)
                if (target != null) {
                    val curSpeed = hypot(p.vx, p.vy).coerceAtLeast(1f)
                    val desired = atan2(target.y - p.y, target.x - p.x)
                    val cur = atan2(p.vy, p.vx)
                    var diff = desired - cur
                    while (diff > PI) diff -= (2 * PI).toFloat()
                    while (diff < -PI) diff += (2 * PI).toFloat()
                    val nextAng = cur + diff.coerceIn(-4.2f * dt, 4.2f * dt)
                    p.vx = cos(nextAng) * curSpeed
                    p.vy = sin(nextAng) * curSpeed
                }
            }

            p.x += p.vx * dt
            p.y += p.vy * dt

            if (p.isPlayer) {
                for (e in queryNearbyEnemies(p.x, p.y, p.radius + 36f)) {
                    if (!e.active || p.hitIds.contains(e.id)) continue
                    if (hypot(e.x - p.x, e.y - p.y) <= e.radius + p.radius) {
                        p.hitIds.add(e.id)
                        applyHitToEnemy(e, p.damage, isSkill = !p.isBasic, isBasic = p.isBasic)
                        if (p.aoeDamage > 0.0) {
                            spawnParticles(p.x, p.y, 10, p.color)
                            damageEnemiesInRadius(p.x, p.y, p.aoeRadius, p.aoeDamage, isSkill = !p.isBasic, isBasic = false)
                        }
                        if (p.pierceLeft > 0) {
                            p.pierceLeft -= 1
                        } else {
                            p.active = false
                            break
                        }
                    }
                }
            } else {
                if (hypot(p.x - playerX, p.y - playerY) <= p.radius + 20f) {
                    p.active = false
                    damagePlayer(p.damage)
                }
            }
        }
    }

    private fun updateHazards(dt: Float) {
        for (h in hazards) {
            if (!h.active) continue
            h.life += dt

            when (h.kind) {
                HazardKind.METEOR_SIGIL -> {
                    val progress = (h.life / h.maxLife).coerceIn(0f, 1f)
                    h.meteorHeight = 320f * (1f - progress * progress)
                    if (h.life >= h.maxLife) {
                        spawnBurst(VisualBurstKind.METEOR_EXPLOSION, h.x, h.y, radius = h.radius, color = GameConstants.NecroticGreen, maxLife = 0.45f)
                        spawnParticles(h.x, h.y, 18, GameConstants.NecroticGreen)
                        damageEnemiesInRadius(h.x, h.y, h.radius, h.damage, isSkill = true, isBasic = false)
                        shakeTrauma = (shakeTrauma + 0.5f).coerceAtMost(1f)
                        h.active = false
                    }
                }
                HazardKind.FIRE_TRAIL -> {
                    h.tickTimer -= dt
                    if (h.tickTimer <= 0f) {
                        h.tickTimer = 0.35f
                        damageEnemiesInRadius(h.x, h.y, h.radius, h.damage * 0.35, isSkill = true, isBasic = false)
                    }
                    if (h.life >= h.maxLife) h.active = false
                }
                HazardKind.DEATH_VORTEX -> {
                    h.x += (playerX - h.x) * 4f * dt
                    h.y += (playerY - h.y) * 4f * dt
                    h.tickTimer -= dt
                    for (e in queryNearbyEnemies(h.x, h.y, h.radius * 1.3f)) {
                        if (!e.active) continue
                        val dx = h.x - e.x
                        val dy = h.y - e.y
                        val dist = hypot(dx, dy).coerceAtLeast(1f)
                        if (dist <= h.radius * 1.25f) {
                            e.x += (dx / dist) * 140f * dt
                            e.y += (dy / dist) * 140f * dt
                        }
                    }
                    if (h.tickTimer <= 0f) {
                        h.tickTimer = 0.25f / stats.castSpeedMult.toFloat()
                        damageEnemiesInRadius(h.x, h.y, h.radius, h.damage * 0.25, isSkill = true, isBasic = false)
                    }
                    if (h.life >= h.maxLife) h.active = false
                }
                HazardKind.ROSE_MINE -> {
                    if (h.life >= h.armTime && !h.triggered) {
                        val near = queryNearbyEnemies(h.x, h.y, 48f).firstOrNull { it.active }
                        if (near != null) {
                            h.triggered = true
                            spawnBurst(VisualBurstKind.HELLFIRE_NOVA, h.x, h.y, radius = h.radius, color = GameConstants.HotMagenta, maxLife = 0.32f)
                            spawnParticles(h.x, h.y, 14, GameConstants.HotMagenta)
                            damageEnemiesInRadius(h.x, h.y, h.radius, h.damage, isSkill = true, isBasic = false)
                            h.active = false
                        }
                    }
                    if (h.life >= h.maxLife) h.active = false
                }
                HazardKind.BOSS_SLASH_WAVE -> {
                    h.x += h.vx * dt
                    h.y += h.vy * dt
                    if (!h.triggered && hypot(h.x - playerX, h.y - playerY) <= h.radius) {
                        h.triggered = true
                        damagePlayer(h.damage)
                    }
                    if (h.life >= h.maxLife) h.active = false
                }
                HazardKind.BOSS_HELLFIRE_PILLAR, HazardKind.CURSED_GROUND_SIGIL -> {
                    if (h.life >= h.maxLife * 0.72f && !h.triggered) {
                        h.triggered = true
                        spawnParticles(h.x, h.y, 12, GameConstants.Crimson)
                        if (hypot(playerX - h.x, playerY - h.y) <= h.radius) {
                            damagePlayer(h.damage)
                        }
                    }
                    if (h.life >= h.maxLife) h.active = false
                }
                HazardKind.BOSS_VENOM_WEB -> {
                    if (hypot(playerX - h.x, playerY - h.y) <= h.radius) {
                        h.tickTimer -= dt
                        if (h.tickTimer <= 0f) {
                            h.tickTimer = 0.7f
                            damagePlayer(h.damage * 0.45)
                        }
                    }
                    if (h.life >= h.maxLife) h.active = false
                }
                HazardKind.BOSS_EGG_SAC -> {
                    if (h.life >= h.maxLife) {
                        repeat(2) { spawnEnemy(EnemyRank.NORMAL) }
                        spawnParticles(h.x, h.y, 10, GameConstants.ArcaneViolet)
                        h.active = false
                    }
                }
            }
        }
    }

    private fun updateEnemies(dt: Float) {
        for (e in enemies) {
            if (!e.active) continue
            e.animPhase += dt * 7f
            if (e.hitFlash > 0f) e.hitFlash = (e.hitFlash - dt).coerceAtLeast(0f)
            if (e.attackTimer > 0f) e.attackTimer -= dt

            // Flying creatures bob vertically separating from their ground shadow
            if (e.family.isFlying) {
                e.z = 22f + sin(e.animPhase) * 8f
            } else {
                e.z = 0f
            }

            val dx = playerX - e.x
            val dy = playerY - e.y
            val dist = hypot(dx, dy).coerceAtLeast(1f)
            e.facingRight = dx >= 0f

            val moveStep = e.speed * dt
            e.x = (e.x + (dx / dist) * moveStep).coerceIn(-ARENA_HALF_W + e.radius, ARENA_HALF_W - e.radius)
            e.y = (e.y + (dy / dist) * moveStep).coerceIn(-ARENA_HALF_H + e.radius, ARENA_HALF_H - e.radius)

            // Soft separation from immediate neighbors
            for (other in queryNearbyEnemies(e.x, e.y, e.radius * 2f)) {
                if (other === e || !other.active) continue
                val ox = e.x - other.x
                val oy = e.y - other.y
                val od = hypot(ox, oy)
                val minD = e.radius + other.radius
                if (od in 0.5f..minD) {
                    val push = (minD - od) * 0.25f
                    e.x += (ox / od) * push
                    e.y += (oy / od) * push
                }
            }

            // Ranged Imps / Spiders & Boss signature attacks
            e.specialTimer -= dt
            if (e.specialTimer <= 0f) {
                when (e.rank) {
                    EnemyRank.WARDEN_MALAKOR -> {
                        e.specialTimer = 2.8f
                        val ang = atan2(dy, dx)
                        val wave = acquireHazard()
                        if (wave != null) {
                            wave.active = true
                            wave.kind = HazardKind.BOSS_SLASH_WAVE
                            wave.isPlayer = false
                            wave.x = e.x; wave.y = e.y
                            wave.vx = cos(ang) * 340f; wave.vy = sin(ang) * 340f
                            wave.radius = 58f; wave.damage = e.damage * 1.4
                            wave.life = 0f; wave.maxLife = 1.8f; wave.triggered = false
                        }
                        val pillar = acquireHazard()
                        if (pillar != null) {
                            pillar.active = true
                            pillar.kind = HazardKind.BOSS_HELLFIRE_PILLAR
                            pillar.isPlayer = false
                            pillar.x = playerX; pillar.y = playerY
                            pillar.radius = 74f; pillar.damage = e.damage * 1.3
                            pillar.life = 0f; pillar.maxLife = 1.15f; pillar.triggered = false
                        }
                    }
                    EnemyRank.WARDEN_ARACHNE -> {
                        e.specialTimer = 3.1f
                        val web = acquireHazard()
                        if (web != null) {
                            web.active = true
                            web.kind = HazardKind.BOSS_VENOM_WEB
                            web.isPlayer = false
                            web.x = playerX; web.y = playerY
                            web.radius = 85f; web.damage = e.damage
                            web.life = 0f; web.maxLife = 4.0f; web.tickTimer = 0.2f
                        }
                        val sac = acquireHazard()
                        if (sac != null) {
                            sac.active = true
                            sac.kind = HazardKind.BOSS_EGG_SAC
                            sac.isPlayer = false
                            sac.x = e.x + 70f; sac.y = e.y
                            sac.radius = 28f; sac.damage = 0.0
                            sac.life = 0f; sac.maxLife = 2.4f
                        }
                    }
                    else -> {
                        e.specialTimer = 3.4f
                        if ((e.family == EnemyFamily.IMP || e.family == EnemyFamily.SPIDER) && dist in 130f..440f) {
                            val ang = atan2(dy, dx)
                            val p = acquireProjectile()
                            if (p != null) {
                                p.active = true
                                p.kind = if (e.family == EnemyFamily.IMP) ProjectileKind.ENEMY_EMBER else ProjectileKind.ENEMY_WEB
                                p.isPlayer = false
                                p.x = e.x; p.y = e.y
                                p.vx = cos(ang) * 290f; p.vy = sin(ang) * 290f
                                p.radius = 9f; p.damage = e.damage * 0.85
                                p.life = 0f; p.maxLife = 1.8f; p.homing = false
                                p.color = if (e.family == EnemyFamily.IMP) GameConstants.Crimson else GameConstants.ArcaneViolet
                            }
                        }
                    }
                }
            }

            // Melee contact damage + Thorns reflect
            if (dist <= e.radius + 22f && e.attackTimer <= 0f) {
                e.attackTimer = 0.85f
                damagePlayer(e.damage)
                if (stats.thorns > 0.0 && e.active) {
                    applyHitToEnemy(e, stats.thorns, isSkill = false, isBasic = false, allowOnHitRestore = false)
                }
            }
        }
    }

    private fun damagePlayer(rawDamage: Double) {
        if (playerIFrames > 0f || isDead) return
        if (rng.nextDouble() < stats.dodgeChance) {
            spawnDamageNumber(playerX, playerY - 30f, "DODGE", isCrit = false)
            return
        }
        val dr = stats.armorReduction(gateFloor)
        val finalDmg = (rawDamage * (1.0 - dr)).coerceAtLeast(1.0)
        hp -= finalDmg
        playerIFrames = 0.25f
        shakeTrauma = (shakeTrauma + 0.22f).coerceAtMost(1f)
        if (hp <= 0.0) {
            hp = 0.0
            isDead = true
            events.add(SimEvent.PlayerDied)
        }
    }

    private fun damageEnemiesInRadius(cx: Float, cy: Float, radius: Float, baseDmg: Double, isSkill: Boolean, isBasic: Boolean) {
        for (e in queryNearbyEnemies(cx, cy, radius + 48f)) {
            if (!e.active) continue
            if (hypot(e.x - cx, e.y - cy) <= radius + e.radius) {
                applyHitToEnemy(e, baseDmg, isSkill = isSkill, isBasic = isBasic)
            }
        }
    }

    private fun damageEnemiesInCone(
        cx: Float,
        cy: Float,
        radius: Float,
        dirAngle: Float,
        halfConeRad: Float,
        baseDmg: Double,
        isSkill: Boolean,
        isBasic: Boolean,
    ) {
        for (e in queryNearbyEnemies(cx, cy, radius + 48f)) {
            if (!e.active) continue
            val dx = e.x - cx
            val dy = e.y - cy
            val dist = hypot(dx, dy)
            if (dist <= radius + e.radius) {
                val ang = atan2(dy, dx)
                var diff = ang - dirAngle
                while (diff > PI) diff -= (2 * PI).toFloat()
                while (diff < -PI) diff += (2 * PI).toFloat()
                if (kotlin.math.abs(diff) <= halfConeRad + 0.22f) {
                    applyHitToEnemy(e, baseDmg, isSkill = isSkill, isBasic = isBasic)
                }
            }
        }
    }

    private fun damageEnemiesAlongSegment(x0: Float, y0: Float, x1: Float, y1: Float, width: Float, baseDmg: Double) {
        val sx = x1 - x0
        val sy = y1 - y0
        val lenSq = (sx * sx + sy * sy).coerceAtLeast(1f)
        for (e in enemies) {
            if (!e.active) continue
            val t = (((e.x - x0) * sx + (e.y - y0) * sy) / lenSq).coerceIn(0f, 1f)
            val px = x0 + t * sx
            val py = y0 + t * sy
            if (hypot(e.x - px, e.y - py) <= width + e.radius) {
                applyHitToEnemy(e, baseDmg, isSkill = true, isBasic = false)
            }
        }
    }

    private fun applyHitToEnemy(
        e: EnemyEntity,
        baseDamage: Double,
        isSkill: Boolean,
        isBasic: Boolean,
        allowOnHitRestore: Boolean = true,
    ) {
        val isBoss = e.rank != EnemyRank.NORMAL
        val (dmg, isCrit) = stats.rollDamage(baseDamage, isSkill, isBoss, rng.nextDouble())
        e.hp -= dmg
        e.hitFlash = 0.12f
        events.add(SimEvent.HitConfirm)

        // Lifesteal heal = dmg * lifesteal * (1 + HealingReceived)
        if (stats.lifesteal > 0.0) {
            val heal = dmg * stats.lifesteal * stats.healingReceivedMult
            hp = min(stats.maxHp, hp + heal)
        }

        // Section 4.3 Basic Attack Restore + Sheet on-hit restore + Ult charge
        if (allowOnHitRestore) {
            if (isBasic) {
                when (hero) {
                    HeroId.INFERNO_MAGE -> mana = min(stats.maxMana, mana + 4.0)
                    HeroId.TOMMY_GUNNER -> stamina = min(stats.maxStamina, stamina + 2.0)
                    HeroId.SCYTHE_MAIDEN -> {
                        stamina = min(stats.maxStamina, stamina + 2.0)
                        mana = min(stats.maxMana, mana + 2.0)
                    }
                }
            }
            if (stats.staminaOnHit > 0.0) stamina = min(stats.maxStamina, stamina + stats.staminaOnHit)
            if (stats.magicOnHit > 0.0) mana = min(stats.maxMana, mana + stats.magicOnHit)
            ultGauge = min(GameConstants.ULT_MAX_GAUGE, ultGauge + GameConstants.ULT_PER_HIT * stats.ultChargeMult.toFloat())
        }

        spawnDamageNumber(e.x, e.y - e.z - 22f, dmg.toLong().toString(), isCrit)
        spawnParticles(e.x, e.y - e.z, 3, if (isCrit) GameConstants.Crimson else hero.accentColor)

        if (e.hp <= 0.0) {
            onEnemyKilled(e)
        }
    }

    private fun onEnemyKilled(e: EnemyEntity) {
        e.active = false
        gateKills += 1
        totalRunKills += 1
        spawnParticles(e.x, e.y, 10, GameConstants.Crimson)

        val isEliteOrBoss = e.rank != EnemyRank.NORMAL
        val ultBonus = if (isEliteOrBoss) GameConstants.ULT_PER_ELITE_OR_BOSS else GameConstants.ULT_PER_KILL
        ultGauge = min(GameConstants.ULT_MAX_GAUGE, ultGauge + ultBonus * stats.ultChargeMult.toFloat())

        if (e.rank == EnemyRank.WARDEN_MALAKOR || e.rank == EnemyRank.WARDEN_ARACHNE) {
            wardensSlain += 1
            events.add(SimEvent.WardenSlain)
            shakeTrauma = 1.0f
            hitStopTimer = 0.09f
        }

        // Drops: Souls + Koins (+ luck bonus)
        val soulVal = ((if (isEliteOrBoss) 38 else 7) * (1.0 + gateFloor * 0.14) * stats.expGainMult).toLong().coerceAtLeast(1L)
        val koinVal = ((if (isEliteOrBoss) 85 else 9) * (1.0 + gateFloor * 0.16) * stats.koinGainMult * (1.0 + stats.luck * 0.01)).toLong().coerceAtLeast(1L)
        spawnDrop(DropKind.SOUL, e.x - 10f, e.y, soulVal)
        spawnDrop(DropKind.KOIN, e.x + 10f, e.y, koinVal)
        if (rng.nextFloat() < 0.08f + (stats.luck * 0.002f).toFloat()) {
            spawnDrop(DropKind.HEAL_ORB, e.x, e.y + 8f, (stats.maxHp * 0.10 * stats.healingReceivedMult).toLong().coerceAtLeast(8L))
        }

        // Check Ladder Quota -> Portal opens
        if (mode == CombatMode.LADDER && !portalOpen && gateKills >= GameConstants.gateKillQuota(gateFloor)) {
            portalOpen = true
            portalX = 0f
            portalY = -120f
            events.add(SimEvent.PortalOpened)
        }
    }

    private fun updateDrops(dt: Float) {
        val pullRadius = GameConstants.BASE_PICKUP_RADIUS * stats.pickupRadiusMult.toFloat()
        for (d in drops) {
            if (!d.active) continue
            d.life += dt
            val dx = playerX - d.x
            val dy = playerY - d.y
            val dist = hypot(dx, dy).coerceAtLeast(1f)
            if (dist <= pullRadius) {
                val pullSpeed = 480f
                d.x += (dx / dist) * pullSpeed * dt
                d.y += (dy / dist) * pullSpeed * dt
            }
            if (dist <= 28f) {
                d.active = false
                when (d.kind) {
                    DropKind.SOUL -> {
                        runSouls += d.amount
                        levelProgressSouls += d.amount
                        while (levelProgressSouls >= nextLevelReq) {
                            levelProgressSouls -= nextLevelReq
                            currentLevel += 1
                            nextLevelReq = GameConstants.expForNextLevel(currentLevel)
                            hp = stats.maxHp
                            events.add(SimEvent.LevelUp)
                        }
                    }
                    DropKind.KOIN -> runKoins += d.amount
                    DropKind.HEAL_ORB -> hp = min(stats.maxHp, hp + d.amount.toDouble())
                }
            }
        }
    }

    private fun updateCosmetics(dt: Float) {
        for (b in bursts) {
            if (!b.active) continue
            b.life += dt
            if (b.life >= b.maxLife) b.active = false
        }
        for (a in afterimages) {
            if (!a.active) continue
            a.life += dt
            if (a.life >= a.maxLife) a.active = false
        }
        for (p in particles) {
            if (!p.active) continue
            p.life += dt
            p.x += p.vx * dt
            p.y += p.vy * dt
            if (p.life >= p.maxLife) p.active = false
        }
        for (dn in damageNumbers) {
            if (!dn.active) continue
            dn.life += dt
            dn.y += dn.vy * dt
            dn.vy *= 0.94f
            if (dn.life >= dn.maxLife) dn.active = false
        }
    }

    private fun movePlayerWithObstacles(dx: Float, dy: Float) {
        val nextX = (playerX + dx).coerceIn(-ARENA_HALF_W + 26f, ARENA_HALF_W - 26f)
        val nextY = (playerY + dy).coerceIn(-ARENA_HALF_H + 26f, ARENA_HALF_H - 26f)
        var blockedX = false
        var blockedY = false
        val r = 22f
        for (ob in obstacles) {
            if (kotlin.math.abs(nextX - ob.x) < ob.halfW + r && kotlin.math.abs(playerY - ob.y) < ob.halfH + r) blockedX = true
            if (kotlin.math.abs(playerX - ob.x) < ob.halfW + r && kotlin.math.abs(nextY - ob.y) < ob.halfH + r) blockedY = true
        }
        if (!blockedX) playerX = nextX
        if (!blockedY) playerY = nextY
    }

    private fun spawnProjectile(
        kind: ProjectileKind,
        isBasic: Boolean,
        x: Float,
        y: Float,
        angle: Float,
        speed: Float,
        radius: Float,
        baseDamage: Double,
        aoeDamage: Double,
        aoeRadius: Float,
        pierce: Int,
        maxLife: Float,
        homing: Boolean,
        color: Color,
    ) {
        val p = acquireProjectile() ?: return
        p.active = true
        p.kind = kind
        p.isPlayer = true
        p.isBasic = isBasic
        p.x = x; p.y = y
        p.vx = cos(angle) * speed
        p.vy = sin(angle) * speed
        p.radius = radius
        p.damage = baseDamage
        p.aoeDamage = aoeDamage
        p.aoeRadius = aoeRadius
        p.pierceLeft = pierce
        p.life = 0f
        p.maxLife = maxLife
        p.homing = homing
        p.color = color
        p.hitIds.clear()
    }

    private fun spawnBurst(
        kind: VisualBurstKind,
        x: Float,
        y: Float,
        tx: Float = x,
        ty: Float = y,
        radius: Float = 80f,
        angle: Float = 0f,
        color: Color,
        maxLife: Float,
    ) {
        val b = bursts.firstOrNull { !it.active } ?: return
        b.active = true
        b.kind = kind
        b.x = x; b.y = y; b.tx = tx; b.ty = ty
        b.radius = radius; b.angle = angle
        b.color = color; b.life = 0f; b.maxLife = maxLife
    }

    private fun spawnAfterimage(color: Color) {
        val a = afterimages.firstOrNull { !it.active } ?: return
        a.active = true
        a.x = playerX; a.y = playerY; a.z = playerZ
        a.facingRight = playerFacingRight
        a.life = 0f; a.maxLife = 0.32f; a.color = color
    }

    private fun spawnParticles(x: Float, y: Float, count: Int, color: Color) {
        val scaled = max(1, (count * quality.particleScale).toInt())
        repeat(scaled) {
            val p = particles.firstOrNull { !it.active } ?: return
            val ang = rng.nextFloat() * 6.283f
            val spd = 45f + rng.nextFloat() * 140f
            p.active = true
            p.x = x; p.y = y
            p.vx = cos(ang) * spd; p.vy = sin(ang) * spd
            p.size = 3f + rng.nextFloat() * 4f
            p.life = 0f; p.maxLife = 0.25f + rng.nextFloat() * 0.25f
            p.color = color
        }
    }

    private fun spawnDamageNumber(x: Float, y: Float, text: String, isCrit: Boolean) {
        // Strictly capped at 12 active on screen
        val dn = damageNumbers.firstOrNull { !it.active } ?: damageNumbers[damageNumCursor % damageNumbers.size].also {
            damageNumCursor++
        }
        dn.active = true
        dn.x = x + (rng.nextFloat() - 0.5f) * 20f
        dn.y = y
        dn.vy = if (isCrit) -72f else -48f
        dn.text = text
        dn.isCrit = isCrit
        dn.life = 0f
        dn.maxLife = if (isCrit) 0.85f else 0.68f
    }

    private fun spawnDrop(kind: DropKind, x: Float, y: Float, amount: Long) {
        val d = drops.firstOrNull { !it.active } ?: return
        d.active = true
        d.kind = kind
        d.x = x; d.y = y
        d.amount = amount
        d.life = 0f
    }

    private fun acquireProjectile(): ProjectileEntity? = projectiles.firstOrNull { !it.active }
    private fun acquireHazard(): HazardZone? = hazards.firstOrNull { !it.active }

    override fun snapshotHud(): HudSnapshot {
        val boss = enemies.firstOrNull { it.active && (it.rank == EnemyRank.WARDEN_MALAKOR || it.rank == EnemyRank.WARDEN_ARACHNE) }
        val bossName = when (boss?.rank) {
            EnemyRank.WARDEN_MALAKOR -> "Malakor, the Abyssal Usurper"
            EnemyRank.WARDEN_ARACHNE -> "Arachne-Lilith, The Crimson Widow"
            else -> null
        }
        return HudSnapshot(
            hero = hero,
            level = currentLevel,
            hp = hp,
            maxHp = stats.maxHp,
            mana = mana,
            maxMana = stats.maxMana,
            stamina = stamina,
            maxStamina = stats.maxStamina,
            ultGauge = ultGauge,
            gateFloor = gateFloor,
            mode = mode,
            template = template,
            affix = affix,
            kills = gateKills,
            totalRunKills = totalRunKills,
            quota = GameConstants.gateKillQuota(gateFloor),
            portalOpen = portalOpen,
            nearPortal = portalOpen && hypot(playerX - portalX, playerY - portalY) <= 130f,
            elapsedSeconds = elapsedSecondsFloat.toInt(),
            soulsEarned = runSouls,
            koinsEarned = runKoins,
            wardensSlain = wardensSlain,
            autoBasic = autoBasicEnabled,
            beamChannelActive = channelingBeam,
            activeBossName = bossName,
            activeBossHpFraction = if (boss != null) (boss.hp / boss.maxHp).toFloat().coerceIn(0f, 1f) else 0f,
            isPlayerDead = isDead,
        )
    }
}
