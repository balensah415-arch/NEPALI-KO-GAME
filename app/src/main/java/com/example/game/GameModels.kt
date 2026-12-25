package com.example.game

import androidx.annotation.Keep

enum class AppScreen {
    LOBBY,
    MATCHMAKING,
    IN_GAME,
    RESULTS,
}

enum class MatchMode(val label: String, val squadSize: Int) {
    SOLO("SOLO", 1),
    DUO("DUO", 2),
    SQUAD("SQUAD", 4),
}

enum class GraphicsQuality(
    val label: String,
    val fogFar: Float,
    val terrainStep: Int,
    val maxParticles: Int,
) {
    LOW("LOW", 175f, 3, 28),
    BALANCED("MED", 240f, 2, 56),
    HIGH("HIGH", 330f, 1, 90),
}

enum class MatchPhase {
    PLANE,
    PARACHUTE,
    COMBAT,
    SHIVA_PRAYER,
    DOWNED_OFFER_RECALL,
    VICTORY,
    DEFEATED,
}

enum class WeaponType(
    val displayName: String,
    val damage: Float,
    val fireRateSec: Float,
    val magSize: Int,
    val reloadSec: Float,
    val spreadRad: Float,
    val range: Float,
    val isMelee: Boolean = false,
    val adsFov: Float = 44f,
) {
    AK47("AK-47 HIMAL", 24f, 0.125f, 30, 1.8f, 0.028f, 145f, false, 44f),
    M4("M4 GORKHA", 20f, 0.095f, 32, 1.5f, 0.018f, 155f, false, 42f),
    SNIPER("SAGARMATHA", 76f, 0.95f, 5, 2.4f, 0.004f, 240f, false, 20f),
    KHUKURI("KHUKURI", 58f, 0.42f, 1, 0f, 0.25f, 4.4f, true, 58f),
}

enum class HeroClass(
    val id: String,
    val displayName: String,
    val title: String,
    val moveSpeedMult: Float,
    val maxHp: Float,
    val startArmor: Float,
    val spreadMult: Float,
    val primaryColorHex: Int,
    val accentColorHex: Int,
    val perkText: String,
) {
    GORKHA(
        id = "gorkha",
        displayName = "GORKHA",
        title = "Vanguard",
        moveSpeedMult = 1.0f,
        maxHp = 105f,
        startArmor = 25f,
        spreadMult = 0.95f,
        primaryColorHex = 0xFF4F5D3A.toInt(),
        accentColorHex = 0xFFDC143C.toInt(),
        perkText = "+5% HP & Balanced",
    ),
    SHERPA(
        id = "sherpa",
        displayName = "SHERPA",
        title = "Alpine Scout",
        moveSpeedMult = 1.14f,
        maxHp = 98f,
        startArmor = 15f,
        spreadMult = 1.0f,
        primaryColorHex = 0xFF1E6091.toInt(),
        accentColorHex = 0xFFFFB703.toInt(),
        perkText = "+14% Sprint & Glide",
    ),
    MUSTANG(
        id = "mustang",
        displayName = "MUSTANG",
        title = "Marksman",
        moveSpeedMult = 1.02f,
        maxHp = 100f,
        startArmor = 20f,
        spreadMult = 0.72f,
        primaryColorHex = 0xFF5A4E4D.toInt(),
        accentColorHex = 0xFFFB8500.toInt(),
        perkText = "+28% Aim Precision",
    ),
    PATAN(
        id = "patan",
        displayName = "PATAN",
        title = "Guardian",
        moveSpeedMult = 0.95f,
        maxHp = 110f,
        startArmor = 50f,
        spreadMult = 1.0f,
        primaryColorHex = 0xFF7B2D26.toInt(),
        accentColorHex = 0xFFE9C46A.toInt(),
        perkText = "+50 Start Shield",
    ),
}

enum class VehicleKind(
    val displayName: String,
    val maxSpeed: Float,
    val accel: Float,
    val turnRate: Float,
    val bodyColor: Long,
    val width: Float,
    val length: Float,
    val height: Float,
) {
    JEEP("HIMAL JEEP", 25f, 15f, 2.0f, 0xFF4A5D3F, 2.2f, 4.1f, 1.85f),
    BIKE("ROYAL BIKE", 30f, 22f, 2.9f, 0xFFB83227, 0.95f, 2.3f, 1.25f),
    TEMPO("VALLEY TEMPO", 20f, 12f, 2.3f, 0xFF219EBC, 1.85f, 3.2f, 1.7f),
}

enum class LootKind(val label: String) {
    WEAPON_AK47("AK-47 Himal"),
    WEAPON_M4("M4 Gorkha"),
    WEAPON_SNIPER("Sagarmatha Sniper"),
    MEDKIT("Chiya Medkit"),
    ARMOR("Himal Armor"),
    AMMO("Ammo Pack"),
}

data class LootItem(
    val id: Int,
    val kind: LootKind,
    val x: Float,
    val y: Float,
    val z: Float,
    var collected: Boolean = false,
)

data class Vehicle(
    val id: Int,
    val kind: VehicleKind,
    var x: Float,
    var y: Float,
    var z: Float,
    var yaw: Float,
    var speed: Float = 0f,
    var hp: Float = 160f,
    var wheelAngle: Float = 0f,
    var driverId: Int? = null,
)

data class Fighter(
    val id: Int,
    val name: String,
    val isPlayer: Boolean,
    val hero: HeroClass,
    var x: Float,
    var y: Float,
    var z: Float,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var vz: Float = 0f,
    var yaw: Float = 0f,
    var pitch: Float = 0.14f,
    var hp: Float = hero.maxHp,
    var maxHp: Float = hero.maxHp,
    var armor: Float = hero.startArmor,
    var alive: Boolean = true,
    var inPlane: Boolean = true,
    var parachuting: Boolean = false,
    var parachuteOpen: Boolean = false,
    var onGround: Boolean = false,
    var sprinting: Boolean = false,
    var crouching: Boolean = false,
    var walkCycle: Float = 0f,
    var kills: Int = 0,
    var weapon: WeaponType = WeaponType.AK47,
    var ammoInMag: Int = WeaponType.AK47.magSize,
    var reserveAmmo: Int = 90,
    var medkits: Int = 2,
    var fireCooldown: Float = 0f,
    var reloadTimer: Float = 0f,
    var muzzleFlashTimer: Float = 0f,
    var hitFlashTimer: Float = 0f,
    var vehicleId: Int? = null,
    var hasShivaBlessing: Boolean = true,
    var shivaAuraTimer: Float = 0f,
    var isPraying: Boolean = false,
    var isTeammate: Boolean = false,
    // AI fields
    var aiTargetX: Float = 0f,
    var aiTargetZ: Float = 0f,
    var aiJumpTime: Float = 4f,
    var aiDecisionTimer: Float = 0f,
    var aiStrafeDir: Float = 1f,
)

data class Tracer(
    val startX: Float,
    val startY: Float,
    val startZ: Float,
    val endX: Float,
    val endY: Float,
    val endZ: Float,
    var life: Float,
    val maxLife: Float,
    val isPlayerShot: Boolean,
)

data class Particle(
    var x: Float,
    var y: Float,
    var z: Float,
    var vx: Float,
    var vy: Float,
    var vz: Float,
    var r: Float,
    var g: Float,
    var b: Float,
    var size: Float,
    var life: Float,
    var maxLife: Float,
)

data class KillFeedEntry(
    val id: Long,
    val killer: String,
    val victim: String,
    val weaponName: String,
    val isShivaEvent: Boolean = false,
    val timestampMs: Long = System.currentTimeMillis(),
)

data class MinimapBlip(
    val x: Float,
    val z: Float,
    val type: BlipType,
)

enum class BlipType {
    ENEMY,
    TEAMMATE,
    VEHICLE,
    TEMPLE,
    LOOT,
}

@Keep
data class GameHudSnapshot(
    val phase: MatchPhase = MatchPhase.PLANE,
    val aliveCount: Int = 24,
    val totalFighters: Int = 24,
    val kills: Int = 0,
    val hp: Float = 100f,
    val maxHp: Float = 100f,
    val armor: Float = 25f,
    val weapon: WeaponType = WeaponType.AK47,
    val ammoInMag: Int = 30,
    val reserveAmmo: Int = 90,
    val medkits: Int = 2,
    val reloading: Boolean = false,
    val reloadProgress: Float = 0f,
    val adsActive: Boolean = false,
    val playerX: Float = 0f,
    val playerY: Float = 0f,
    val playerZ: Float = 0f,
    val playerYaw: Float = 0f,
    val zoneCenterX: Float = 0f,
    val zoneCenterZ: Float = 0f,
    val zoneRadius: Float = 220f,
    val nextZoneCenterX: Float = 0f,
    val nextZoneCenterZ: Float = 0f,
    val nextZoneRadius: Float = 150f,
    val zonePhase: Int = 1,
    val zoneTimerSec: Int = 35,
    val zoneShrinking: Boolean = false,
    val outsideZone: Boolean = false,
    val nearVehicleName: String? = null,
    val drivingVehicleName: String? = null,
    val vehicleSpeedKmh: Int = 0,
    val nearLootName: String? = null,
    val nearTempleAltar: Boolean = false,
    val shivaRecallAvailable: Boolean = true,
    val shivaRecallCooldownSec: Int = 0,
    val shivaPrayerProgress: Float = 0f,
    val shivaAuraActive: Boolean = false,
    val parachuteOpen: Boolean = false,
    val altitudeMeters: Int = 65,
    val planeProgress: Float = 0f,
    val hitMarkerAlpha: Float = 0f,
    val damageFlashAlpha: Float = 0f,
    val killFeed: List<KillFeedEntry> = emptyList(),
    val blips: List<MinimapBlip> = emptyList(),
    val placement: Int = 24,
    val damageDealt: Int = 0,
    val survivalSec: Int = 0,
    val recalledOnce: Boolean = false,
    val statusBanner: String? = null,
    val matchMode: MatchMode = MatchMode.SOLO,
)

data class PlayerProfile(
    val callsign: String = "GorkhaWarrior",
    val selectedHero: HeroClass = HeroClass.GORKHA,
    val graphics: GraphicsQuality = GraphicsQuality.BALANCED,
    val audioEnabled: Boolean = true,
    val sensitivity: Float = 1.0f,
    val matchesPlayed: Int = 0,
    val wins: Int = 0,
    val totalKills: Int = 0,
)
