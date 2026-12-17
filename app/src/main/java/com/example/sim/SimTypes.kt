package com.example.sim

import androidx.compose.ui.graphics.Color
import com.example.data.GameConstants
import com.example.data.HeroId
import com.example.data.SkillSlot
import com.example.ui.viewmodel.CombatMode

enum class GateTemplate(val title: String) {
    OSSUARY_CROSS("Ossuary Cross"),
    SUNKEN_CHAPEL("Sunken Chapel"),
    GRAVEYARD_RING("Graveyard Ring"),
    RUINED_NAVE("Ruined Nave"),
    BLOOD_COURT("Blood Court"),
}

enum class GateAffix(val title: String, val desc: String) {
    NONE("Clear Abyss", "Standard gate conditions"),
    BLOOD_MOON("Blood Moon", "Foes move 20% faster under crimson sky"),
    BLACK_FOG("Black Fog", "Dense abyssal mist closes around the lantern"),
    CURSED_GROUND("Cursed Ground", "Void sigils erupt periodically beneath footfalls"),
    IRON_SKIN("Iron Skin", "Horde endurance fortified (+25% enemy HP)"),
}

enum class EnemyFamily(val label: String, val baseRadius: Float, val speedMul: Float, val isFlying: Boolean) {
    SKELETON("Skeleton", 18f, 1.0f, false),
    IMP("Imp", 16f, 1.25f, true),
    BAT("Abyssal Bat", 15f, 1.48f, true),
    SPIDER("Venom Spider", 20f, 1.18f, false),
    ABYSSAL_MONSTER("Abyssal Monster", 26f, 0.88f, false),
}

enum class EnemyRank { NORMAL, ELITE, WARDEN_MALAKOR, WARDEN_ARACHNE }

data class ObstacleRect(
    val x: Float,
    val y: Float,
    val halfW: Float,
    val halfH: Float,
)

class EnemyEntity {
    var active = false
    var id = 0
    var x = 0f
    var y = 0f
    var z = 0f
    var vx = 0f
    var vy = 0f
    var radius = 18f
    var hp = 20.0
    var maxHp = 20.0
    var damage = 5.0
    var speed = 90f
    var family = EnemyFamily.SKELETON
    var rank = EnemyRank.NORMAL
    var hitFlash = 0f
    var animPhase = 0f
    var attackTimer = 0f
    var facingRight = true
    var specialTimer = 2.5f
}

enum class ProjectileKind {
    MAGE_SKULL,
    MAGE_ORBIT_SKULL,
    GUNNER_BULLET,
    GUNNER_SNIPE,
    GUNNER_GATLING,
    ENEMY_EMBER,
    ENEMY_WEB,
}

class ProjectileEntity {
    var active = false
    var kind = ProjectileKind.MAGE_SKULL
    var isPlayer = true
    var isBasic = true
    var x = 0f
    var y = 0f
    var vx = 0f
    var vy = 0f
    var radius = 10f
    var damage = 10.0
    var aoeDamage = 0.0
    var aoeRadius = 0f
    var pierceLeft = 0
    var life = 0f
    var maxLife = 2f
    var homing = false
    var orbitAngle = 0f
    var color = GameConstants.NecroticGreen
    val hitIds = HashSet<Int>(8)
}

enum class HazardKind {
    METEOR_SIGIL,
    FIRE_TRAIL,
    DEATH_VORTEX,
    ROSE_MINE,
    BOSS_SLASH_WAVE,
    BOSS_HELLFIRE_PILLAR,
    BOSS_VENOM_WEB,
    BOSS_EGG_SAC,
    CURSED_GROUND_SIGIL,
}

class HazardZone {
    var active = false
    var kind = HazardKind.FIRE_TRAIL
    var isPlayer = true
    var x = 0f
    var y = 0f
    var vx = 0f
    var vy = 0f
    var radius = 60f
    var damage = 20.0
    var life = 0f
    var maxLife = 1f
    var armTime = 0f
    var tickTimer = 0f
    var triggered = false
    var meteorHeight = 0f
}

enum class VisualBurstKind {
    HELLFIRE_NOVA,
    REAPER_CLEAVE_ARC,
    ABYSSAL_HARVEST_CROSS,
    PHANTOM_CHAIN,
    METEOR_EXPLOSION,
    ABYSSAL_SLAM_RING,
    FLAME_BEAM,
    SNIPE_LINE,
}

class VisualBurst {
    var active = false
    var kind = VisualBurstKind.HELLFIRE_NOVA
    var x = 0f
    var y = 0f
    var tx = 0f
    var ty = 0f
    var radius = 80f
    var angle = 0f
    var life = 0f
    var maxLife = 0.4f
    var color = GameConstants.NecroticGreen
}

class AfterimageEntity {
    var active = false
    var x = 0f
    var y = 0f
    var z = 0f
    var facingRight = true
    var life = 0f
    var maxLife = 0.35f
    var color = GameConstants.NecroticGreen
}

class ParticleEntity {
    var active = false
    var x = 0f
    var y = 0f
    var vx = 0f
    var vy = 0f
    var size = 4f
    var life = 0f
    var maxLife = 0.4f
    var color = Color.White
}

class DamageNumberEntity {
    var active = false
    var x = 0f
    var y = 0f
    var vy = -45f
    var text = ""
    var isCrit = false
    var life = 0f
    var maxLife = 0.75f
}

enum class DropKind { SOUL, KOIN, HEAL_ORB }

class LootDrop {
    var active = false
    var kind = DropKind.SOUL
    var x = 0f
    var y = 0f
    var amount = 1L
    var life = 0f
}

sealed interface SimEvent {
    data class CastSfx(val slot: SkillSlot, val hero: HeroId) : SimEvent
    data object DeniedSkill : SimEvent
    data object HitConfirm : SimEvent
    data object PortalOpened : SimEvent
    data object WardenSlain : SimEvent
    data object LevelUp : SimEvent
    data object GateCleared : SimEvent
    data object PlayerDied : SimEvent
    data object UltFired : SimEvent
}

data class HudSnapshot(
    val hero: HeroId = HeroId.INFERNO_MAGE,
    val level: Int = 1,
    val hp: Double = 120.0,
    val maxHp: Double = 120.0,
    val mana: Double = 100.0,
    val maxMana: Double = 100.0,
    val stamina: Double = 100.0,
    val maxStamina: Double = 100.0,
    val ultGauge: Float = 0f,
    val gateFloor: Int = 1,
    val mode: CombatMode = CombatMode.LADDER,
    val template: GateTemplate = GateTemplate.OSSUARY_CROSS,
    val affix: GateAffix = GateAffix.NONE,
    val kills: Int = 0,
    val totalRunKills: Int = 0,
    val quota: Int = 46,
    val portalOpen: Boolean = false,
    val nearPortal: Boolean = false,
    val elapsedSeconds: Int = 0,
    val soulsEarned: Long = 0L,
    val koinsEarned: Long = 0L,
    val wardensSlain: Int = 0,
    val autoBasic: Boolean = false,
    val beamChannelActive: Boolean = false,
    val activeBossName: String? = null,
    val activeBossHpFraction: Float = 0f,
    val isPlayerDead: Boolean = false,
)
