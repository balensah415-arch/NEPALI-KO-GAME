package com.example.game

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Authoritative real-time 3D battle royale simulation running inside the GL thread.
 */
class NepalEngine(
    val input: GameInputState,
    private val audio: GameAudioEngine,
    private val onMatchFinished: (GameHudSnapshot) -> Unit,
) {
    private val lock = Any()
    private val rng = Random(System.currentTimeMillis())

    val fighters = mutableListOf<Fighter>()
    val vehicles = mutableListOf<Vehicle>()
    val lootItems = mutableListOf<LootItem>()
    val tracers = mutableListOf<Tracer>()
    val particles = mutableListOf<Particle>()
    val killFeed = mutableListOf<KillFeedEntry>()

    @Volatile var phase: MatchPhase = MatchPhase.PLANE
    @Volatile var matchMode: MatchMode = MatchMode.SOLO
    @Volatile var graphicsQuality: GraphicsQuality = GraphicsQuality.BALANCED
    @Volatile var paused: Boolean = false

    // Plane trajectory passing dramatically over Mahadev Temple & river
    var planeX: Float = -180f
    var planeY: Float = 72f
    var planeZ: Float = -135f
    val planeStartX = -170f
    val planeStartZ = -145f
    val planeEndX = 165f
    val planeEndZ = 135f
    val planeYaw: Float = atan2(planeEndX - planeStartX, planeEndZ - planeStartZ)
    var planeProgress: Float = 0f
    var worldTime: Float = 0f
    var survivalTime: Float = 0f
    var propAngle: Float = 0f

    // Safe Zone (5 shrinking phases)
    var zoneCenterX: Float = 0f
    var zoneCenterZ: Float = -12f
    var zoneRadius: Float = 215f
    var nextZoneCenterX: Float = -6f
    var nextZoneCenterZ: Float = -38f
    var nextZoneRadius: Float = 130f
    var zonePhase: Int = 1
    var zoneTimer: Float = 28f
    var zoneShrinking: Boolean = false
    private var stormDamageAccum: Float = 0f

    // Shiva Recall Prayer state
    var shivaPrayerTimer: Float = 0f
    val shivaPrayerDuration: Float = 3.2f
    var shivaRecallCooldown: Float = 0f
    var recalledOnce: Boolean = false
    var activeRecallBeamX: Float = 0f
    var activeRecallBeamY: Float = 0f
    var activeRecallBeamZ: Float = 0f
    var activeRecallBeamAlpha: Float = 0f

    // Feedback indicators
    var adsActive: Boolean = false
    var hitMarkerAlpha: Float = 0f
    var damageFlashAlpha: Float = 0f
    var damageDealt: Int = 0
    var statusBanner: String? = null
    var statusBannerTimer: Float = 0f
    private var killFeedIdSeq: Long = 1L
    private var finishReported = false
    private var lastNearVehicle: Vehicle? = null
    private var lastNearLoot: LootItem? = null

    // Weapon inventory slots for player
    val inventorySlots = mutableListOf(WeaponType.AK47, WeaponType.SNIPER, WeaponType.KHUKURI)
    var activeSlot: Int = 0

    // Camera target (read by renderer)
    var camPosX: Float = -170f
    var camPosY: Float = 82f
    var camPosZ: Float = -165f
    var camLookX: Float = 0f
    var camLookY: Float = 12f
    var camLookZ: Float = -48f
    var camFov: Float = 56f

    private var playerRef: Fighter? = null

    private val botNames = listOf(
        "Everest_07", "KhukuriX", "PokharaBoy", "BirGorkha", "LaliGurans",
        "Sagarmatha", "Annapurna", "KathmanduPro", "MustangSniper", "PatanKnight",
        "GorkhaScout", "SherpaKing", "LumbiniAce", "ChitwanFox", "RaraLake",
        "Langtang", "BoudhaVibe", "Nagarkot", "Bandipur", "IlamiTea",
        "Pashupati", "PhewaWave", "Manaslu", "Dhaulagiri",
    )

    fun startNewMatch(profile: PlayerProfile, mode: MatchMode) {
        synchronized(lock) {
            matchMode = mode
            graphicsQuality = profile.graphics
            paused = false
            finishReported = false
            fighters.clear()
            vehicles.clear()
            lootItems.clear()
            tracers.clear()
            particles.clear()
            killFeed.clear()

            vehicles.addAll(NepalWorld.generateVehicles())
            lootItems.addAll(NepalWorld.generateLootSpawns())

            planeProgress = 0f
            planeX = planeStartX
            planeZ = planeStartZ
            planeY = 72f
            worldTime = 0f
            survivalTime = 0f

            // Safe zone often converges toward Mahadev Temple or central valley
            zoneCenterX = 0f
            zoneCenterZ = -10f
            zoneRadius = 210f
            nextZoneCenterX = (rng.nextFloat() * 44f - 22f)
            nextZoneCenterZ = -32f + (rng.nextFloat() * 44f - 22f)
            nextZoneRadius = 122f
            zonePhase = 1
            zoneTimer = 26f
            zoneShrinking = false

            shivaPrayerTimer = 0f
            shivaRecallCooldown = 0f
            recalledOnce = false
            activeRecallBeamAlpha = 0f
            adsActive = false
            hitMarkerAlpha = 0f
            damageFlashAlpha = 0f
            damageDealt = 0
            showBanner("FLYING OVER KAILASH VALLEY — TAP JUMP", 3.5f)

            inventorySlots.clear()
            inventorySlots.addAll(listOf(WeaponType.AK47, WeaponType.SNIPER, WeaponType.KHUKURI))
            activeSlot = 0

            // Spawn player
            val p = Fighter(
                id = 0,
                name = profile.callsign.ifBlank { "GorkhaWarrior" },
                isPlayer = true,
                hero = profile.selectedHero,
                x = planeStartX,
                y = planeY - 2f,
                z = planeStartZ,
                yaw = planeYaw,
                pitch = 0.20f,
                weapon = inventorySlots[0],
                ammoInMag = inventorySlots[0].magSize,
                reserveAmmo = 120,
                medkits = 2,
                hasShivaBlessing = true,
            )
            fighters.add(p)
            playerRef = p

            // Spawn 23 AI fighters (with optional teammates in Duo/Squad!)
            val shuffledNames = botNames.shuffled(rng)
            val teammateCount = (mode.squadSize - 1).coerceAtLeast(0)
            for (i in 1..23) {
                val hero = HeroClass.entries[i % HeroClass.entries.size]
                val isMate = i <= teammateCount
                val startWep = when (i % 4) {
                    0 -> WeaponType.AK47
                    1 -> WeaponType.M4
                    2 -> WeaponType.SNIPER
                    else -> WeaponType.AK47
                }
                val bot = Fighter(
                    id = i,
                    name = shuffledNames[(i - 1) % shuffledNames.size],
                    isPlayer = false,
                    hero = hero,
                    x = planeStartX,
                    y = planeY - 2f,
                    z = planeStartZ,
                    yaw = planeYaw,
                    weapon = startWep,
                    ammoInMag = startWep.magSize,
                    reserveAmmo = 180,
                    maxHp = if (isMate) 115f else 78f + (i % 3) * 8f,
                    hp = if (isMate) 115f else 78f + (i % 3) * 8f,
                    armor = if (isMate) 35f else 15f,
                    isTeammate = isMate,
                    aiJumpTime = 1.6f + rng.nextFloat() * 14f,
                    aiTargetX = (rng.nextFloat() * 2f - 1f) * 95f,
                    aiTargetZ = -50f + rng.nextFloat() * 115f,
                )
                fighters.add(bot)
            }

            phase = MatchPhase.PLANE
            input.resetAll()
        }
    }

    fun getPlayer(): Fighter? = playerRef

    fun update(rawDt: Float) {
        val dt = rawDt.coerceIn(0.001f, 0.05f)
        synchronized(lock) {
            if (paused) return

            worldTime += dt
            propAngle += dt * 36f
            if (phase != MatchPhase.VICTORY && phase != MatchPhase.DEFEATED) {
                survivalTime += dt
            }

            hitMarkerAlpha = (hitMarkerAlpha - dt * 3.8f).coerceAtLeast(0f)
            damageFlashAlpha = (damageFlashAlpha - dt * 2.5f).coerceAtLeast(0f)
            if (statusBannerTimer > 0f) {
                statusBannerTimer -= dt
                if (statusBannerTimer <= 0f) statusBanner = null
            }
            if (shivaRecallCooldown > 0f) {
                shivaRecallCooldown = (shivaRecallCooldown - dt).coerceAtLeast(0f)
            }
            if (activeRecallBeamAlpha > 0f && phase != MatchPhase.SHIVA_PRAYER) {
                activeRecallBeamAlpha = (activeRecallBeamAlpha - dt * 0.45f).coerceAtLeast(0f)
            }

            // Update plane flight across map
            if (planeProgress < 1.15f) {
                planeProgress += dt * 0.048f
                planeX = lerp(planeStartX, planeEndX, planeProgress)
                planeZ = lerp(planeStartZ, planeEndZ, planeProgress)
                planeY = 72f + sin(worldTime * 0.7f) * 1.1f
            }

            val player = playerRef
            if (player != null) {
                updatePlayer(player, dt)
            }

            updateBots(dt)
            updateSafeZone(dt)
            updateTracersAndParticles(dt)
            updateCamera(dt)
            checkMatchEnd()
        }
    }

    private fun updatePlayer(p: Fighter, dt: Float) {
        // Consume camera look deltas from touch or mouse
        val yawDelta = input.consumeYawDelta()
        val pitchDelta = input.consumePitchDelta()
        val keyTurn = (if (input.keyTurnLeft) -1f else 0f) + (if (input.keyTurnRight) 1f else 0f)
        p.yaw += yawDelta + keyTurn * 2.1f * dt
        p.pitch = (p.pitch + pitchDelta).coerceIn(-0.62f, 0.78f)

        if (p.shivaAuraTimer > 0f) {
            p.shivaAuraTimer = (p.shivaAuraTimer - dt).coerceAtLeast(0f)
            if (rng.nextFloat() < 0.45f) {
                spawnParticle(
                    p.x + (rng.nextFloat() - 0.5f) * 2.2f,
                    p.y + rng.nextFloat() * 2.0f,
                    p.z + (rng.nextFloat() - 0.5f) * 2.2f,
                    0f, 2.2f, 0f,
                    1.0f, 0.80f, 0.2f, 0.35f, 0.8f,
                )
            }
        }

        when (phase) {
            MatchPhase.PLANE -> {
                p.x = planeX
                p.y = planeY - 2f
                p.z = planeZ
                if (input.planeJumpRequested.getAndSet(false) || planeProgress >= 0.88f) {
                    jumpFromPlane(p)
                }
                return
            }

            MatchPhase.SHIVA_PRAYER -> {
                shivaPrayerTimer -= dt
                p.isPraying = true
                activeRecallBeamX = p.x
                activeRecallBeamY = p.y
                activeRecallBeamZ = p.z
                activeRecallBeamAlpha = 0.9f
                // Golden lotus spiral particles around praying warrior
                if (rng.nextFloat() < 0.9f) {
                    val a = worldTime * 6f + rng.nextFloat() * 6.28f
                    spawnParticle(
                        p.x + cos(a) * 1.9f,
                        p.y + 0.3f,
                        p.z + sin(a) * 1.9f,
                        cos(a) * 0.6f, 4.5f + rng.nextFloat() * 2f, sin(a) * 0.6f,
                        1.0f, 0.76f + rng.nextFloat() * 0.2f, 0.16f, 0.45f, 1.1f,
                    )
                }
                if (shivaPrayerTimer <= 0f) {
                    completeShivaPrayer(p)
                }
                return
            }

            MatchPhase.DOWNED_OFFER_RECALL -> {
                // Player has 10 seconds to activate Shiva Recall Prayer or surrender
                shivaPrayerTimer -= dt
                if (input.shivaRecallRequested.getAndSet(false)) {
                    triggerShivaResurrection(p)
                } else if (shivaPrayerTimer <= 0f) {
                    p.alive = false
                    phase = MatchPhase.DEFEATED
                    recordKill("Himalayan Battle", p.name, "Defeat")
                    notifyFinished()
                }
                return
            }

            MatchPhase.VICTORY, MatchPhase.DEFEATED -> return

            MatchPhase.PARACHUTE -> {
                p.inPlane = false
                p.parachuting = true
                val fwdX = sin(p.yaw)
                val fwdZ = cos(p.yaw)
                val rightX = cos(p.yaw)
                val rightZ = -sin(p.yaw)
                val mx = (input.moveX + input.keyMoveX).coerceIn(-1f, 1f)
                val my = (input.moveY + input.keyMoveY).coerceIn(-1f, 1f)

                if (input.parachuteToggleRequested.getAndSet(false) || input.jumpRequested.getAndSet(false)) {
                    if (!p.parachuteOpen) {
                        p.parachuteOpen = true
                        audio.playParachuteDeploy()
                        showBanner("PARACHUTE DEPLOYED", 1.8f)
                    }
                }
                val groundY = NepalWorld.getWalkableHeight(p.x, p.z)
                if (!p.parachuteOpen && p.y - groundY < 20f) {
                    p.parachuteOpen = true
                    audio.playParachuteDeploy()
                }

                val horizSpeed = if (p.parachuteOpen) 16.5f * p.hero.moveSpeedMult else 24f
                val sinkSpeed = if (p.parachuteOpen) 6.4f else 19f
                p.x += (fwdX * (my + if (p.parachuteOpen) 0.25f else 0.4f) + rightX * mx) * horizSpeed * dt
                p.z += (fwdZ * (my + if (p.parachuteOpen) 0.25f else 0.4f) + rightZ * mx) * horizSpeed * dt
                p.y -= sinkSpeed * dt

                val clamped = NepalWorld.clampToPlayable(p.x, p.z)
                p.x = clamped.first
                p.z = clamped.second

                if (p.y <= groundY + 0.05f) {
                    p.y = groundY
                    p.parachuting = false
                    p.parachuteOpen = false
                    p.onGround = true
                    phase = MatchPhase.COMBAT
                    showBanner("LOOT & REACH THE SAFE ZONE", 2.5f)
                    spawnDustBurst(p.x, p.y, p.z, 8)
                }
                return
            }

            MatchPhase.COMBAT -> {
                // Handle Shiva Recall Prayer button
                if (input.shivaRecallRequested.getAndSet(false)) {
                    tryStartShivaPrayer(p)
                    return
                }

                // Handle weapon slots
                val reqSlot = input.weaponSlotRequested.getAndSet(-1)
                if (reqSlot == -2) {
                    switchSlot(p, (activeSlot + 1) % inventorySlots.size)
                } else if (reqSlot in 0 until inventorySlots.size) {
                    switchSlot(p, reqSlot)
                }

                // Handle ADS toggle
                if (input.adsToggleRequested.getAndSet(false)) {
                    adsActive = !adsActive
                }

                // Handle Medkit
                if (input.healRequested.getAndSet(false) && p.medkits > 0 && p.hp < p.maxHp) {
                    p.medkits--
                    p.hp = (p.hp + 48f).coerceAtMost(p.maxHp)
                    audio.playPickup()
                    showBanner("+48 HP CHIYA MEDKIT", 1.5f)
                    spawnParticleBurst(p.x, p.y + 1.2f, p.z, 10, 0.2f, 0.95f, 0.5f)
                }

                // Handle Reload
                if (input.reloadRequested.getAndSet(false)) {
                    startReload(p)
                }
                if (p.reloadTimer > 0f) {
                    p.reloadTimer -= dt
                    if (p.reloadTimer <= 0f) {
                        finishReload(p)
                    }
                }
                if (p.fireCooldown > 0f) p.fireCooldown -= dt
                if (p.muzzleFlashTimer > 0f) p.muzzleFlashTimer -= dt
                if (p.hitFlashTimer > 0f) p.hitFlashTimer -= dt

                // Detect nearby vehicle and loot
                lastNearVehicle = findNearestVehicle(p.x, p.z, 5.2f)
                lastNearLoot = findNearestLoot(p.x, p.z, 4.2f)

                // Handle auto-pickup for ammo / medkits / armor when walking right over them
                val veryCloseLoot = findNearestLoot(p.x, p.z, 2.2f)
                if (veryCloseLoot != null) {
                    collectLoot(p, veryCloseLoot)
                }

                // Handle Interact (Enter/Exit Vehicle or Pick Up Loot)
                if (input.interactRequested.getAndSet(false)) {
                    if (p.vehicleId != null) {
                        exitVehicle(p)
                    } else if (lastNearLoot != null) {
                        collectLoot(p, lastNearLoot!!)
                    } else if (lastNearVehicle != null) {
                        enterVehicle(p, lastNearVehicle!!)
                    }
                }

                // Driving vs On-Foot movement
                val activeVehicle = vehicles.firstOrNull { it.id == p.vehicleId }
                if (activeVehicle != null) {
                    updateVehicleDriving(p, activeVehicle, dt)
                } else {
                    updateOnFootMovement(p, dt)
                }

                // Firing (allowed on foot or passenger)
                if (input.fireHeld && activeVehicle == null) {
                    tryFireWeapon(p)
                }
            }
        }
    }

    private fun updateOnFootMovement(p: Fighter, dt: Float) {
        val fwdX = sin(p.yaw)
        val fwdZ = cos(p.yaw)
        val rightX = cos(p.yaw)
        val rightZ = -sin(p.yaw)

        val mx = (input.moveX + input.keyMoveX).coerceIn(-1f, 1f)
        val my = (input.moveY + input.keyMoveY).coerceIn(-1f, 1f)
        val mag = hypot(mx, my).coerceAtMost(1f)
        p.sprinting = (input.sprintHeld || my > 0.85f) && !adsActive && mag > 0.1f

        val baseSpeed = 8.4f * p.hero.moveSpeedMult
        val speed = when {
            adsActive -> baseSpeed * 0.62f
            p.sprinting -> baseSpeed * 1.48f
            else -> baseSpeed
        }

        val moveWorldX = (fwdX * my + rightX * mx)
        val moveWorldZ = (fwdZ * my + rightZ * mx)
        val mLen = hypot(moveWorldX, moveWorldZ)
        val targetVx = if (mLen > 0.01f) (moveWorldX / mLen) * speed * mag else 0f
        val targetVz = if (mLen > 0.01f) (moveWorldZ / mLen) * speed * mag else 0f

        p.vx = lerp(p.vx, targetVx, (dt * 12f).coerceAtMost(1f))
        p.vz = lerp(p.vz, targetVz, (dt * 12f).coerceAtMost(1f))

        val nextX = p.x + p.vx * dt
        val nextZ = p.z + p.vz * dt
        if (!NepalWorld.isBlockedByBuilding(nextX, p.z, 0.7f)) p.x = nextX
        if (!NepalWorld.isBlockedByBuilding(p.x, nextZ, 0.7f)) p.z = nextZ

        val clamped = NepalWorld.clampToPlayable(p.x, p.z)
        p.x = clamped.first
        p.z = clamped.second

        // Gravity & ground / bridge height
        val groundY = max(NepalWorld.getWalkableHeight(p.x, p.z), NepalWorld.WATER_LEVEL - 0.55f)
        if (input.jumpRequested.getAndSet(false) && p.onGround) {
            p.vy = 9.4f
            p.onGround = false
        }
        p.vy -= 24f * dt
        p.y += p.vy * dt
        if (p.y <= groundY) {
            p.y = groundY
            p.vy = 0f
            p.onGround = true
        }

        // Walk cycle animation
        val hSpeed = hypot(p.vx, p.vz)
        if (hSpeed > 0.4f && p.onGround) {
            p.walkCycle += hSpeed * dt * 1.35f
        }
    }

    private fun updateVehicleDriving(p: Fighter, v: Vehicle, dt: Float) {
        val throttle = (input.moveY + input.keyMoveY).coerceIn(-1f, 1f)
        val steer = (input.moveX + input.keyMoveX).coerceIn(-1f, 1f)
        val boost = if (input.sprintHeld) 1.32f else 1.0f

        val targetSpeed = throttle * v.kind.maxSpeed * boost
        val rate = if (abs(throttle) > 0.05f) v.kind.accel else 11f
        v.speed = moveToward(v.speed, targetSpeed, rate * dt)
        if (input.jumpRequested.getAndSet(false)) {
            // Handbrake
            v.speed = moveToward(v.speed, 0f, 32f * dt)
        }

        val speedFactor = (abs(v.speed) / 6f).coerceIn(0f, 1f) * (if (v.speed >= 0f) 1f else -1f)
        v.yaw += steer * v.kind.turnRate * speedFactor * dt
        v.wheelAngle += v.speed * dt * 2.2f

        val nx = v.x + sin(v.yaw) * v.speed * dt
        val nz = v.z + cos(v.yaw) * v.speed * dt
        if (!NepalWorld.isBlockedByBuilding(nx, nz, 1.4f)) {
            v.x = nx; v.z = nz
        } else {
            v.speed *= -0.3f
        }
        val clamped = NepalWorld.clampToPlayable(v.x, v.z)
        v.x = clamped.first
        v.z = clamped.second
        v.y = max(NepalWorld.getWalkableHeight(v.x, v.z), NepalWorld.WATER_LEVEL - 0.1f)

        p.x = v.x
        p.y = v.y + 0.3f
        p.z = v.z
        p.yaw = v.yaw

        if (abs(v.speed) > 5f && rng.nextFloat() < 0.4f) {
            spawnParticle(
                v.x - sin(v.yaw) * 1.9f + (rng.nextFloat() - 0.5f) * 1.2f,
                v.y + 0.25f,
                v.z - cos(v.yaw) * 1.9f + (rng.nextFloat() - 0.5f) * 1.2f,
                0f, 1.2f, 0f,
                0.68f, 0.58f, 0.44f, 0.45f, 0.55f,
            )
        }
    }

    private fun jumpFromPlane(p: Fighter) {
        p.inPlane = false
        p.parachuting = true
        p.parachuteOpen = false
        p.x = planeX
        p.y = planeY - 3f
        p.z = planeZ
        phase = MatchPhase.PARACHUTE
        audio.playPlaneJump()
        showBanner("SKYDIVING — TAP CHUTE OR WASD", 2.6f)
    }

    private fun enterVehicle(p: Fighter, v: Vehicle) {
        if (v.driverId != null) return
        v.driverId = p.id
        p.vehicleId = v.id
        adsActive = false
        audio.playPickup()
        showBanner("DRIVING ${v.kind.displayName}", 1.8f)
    }

    private fun exitVehicle(p: Fighter) {
        val v = vehicles.firstOrNull { it.id == p.vehicleId }
        if (v != null) {
            v.driverId = null
            p.x = v.x + cos(v.yaw) * 2.6f
            p.z = v.z - sin(v.yaw) * 2.6f
            p.y = NepalWorld.getWalkableHeight(p.x, p.z)
        }
        p.vehicleId = null
    }

    private fun collectLoot(p: Fighter, loot: LootItem) {
        if (loot.collected) return
        loot.collected = true
        audio.playPickup()
        when (loot.kind) {
            LootKind.WEAPON_AK47 -> {
                if (!inventorySlots.contains(WeaponType.AK47)) inventorySlots[0] = WeaponType.AK47
                p.reserveAmmo += 45
                switchSlot(p, 0)
            }
            LootKind.WEAPON_M4 -> {
                inventorySlots[0] = WeaponType.M4
                p.reserveAmmo += 50
                switchSlot(p, 0)
            }
            LootKind.WEAPON_SNIPER -> {
                if (inventorySlots.size > 1) inventorySlots[1] = WeaponType.SNIPER
                p.reserveAmmo += 15
                switchSlot(p, 1)
            }
            LootKind.MEDKIT -> p.medkits = (p.medkits + 1).coerceAtMost(6)
            LootKind.ARMOR -> p.armor = (p.armor + 50f).coerceAtMost(100f)
            LootKind.AMMO -> p.reserveAmmo += 60
        }
        showBanner("LOOTED ${loot.kind.label.uppercase()}", 1.4f)
        spawnParticleBurst(loot.x, loot.y, loot.z, 8, 1.0f, 0.85f, 0.25f)
    }

    private fun switchSlot(p: Fighter, slot: Int) {
        if (slot < 0 || slot >= inventorySlots.size) return
        activeSlot = slot
        p.weapon = inventorySlots[slot]
        p.reloadTimer = 0f
        if (p.ammoInMag > p.weapon.magSize || p.weapon.isMelee) {
            p.ammoInMag = p.weapon.magSize
        }
        adsActive = false
    }

    private fun startReload(p: Fighter) {
        if (p.weapon.isMelee || p.reloadTimer > 0f || p.ammoInMag >= p.weapon.magSize || p.reserveAmmo <= 0) return
        p.reloadTimer = p.weapon.reloadSec
    }

    private fun finishReload(p: Fighter) {
        val needed = p.weapon.magSize - p.ammoInMag
        val take = min(needed, p.reserveAmmo)
        p.ammoInMag += take
        p.reserveAmmo -= take
    }

    private fun tryStartShivaPrayer(p: Fighter) {
        val atAltar = NepalWorld.isNearTempleAltar(p.x, p.z)
        val canUse = p.hasShivaBlessing || (atAltar && shivaRecallCooldown <= 0f)
        if (!canUse) {
            showBanner("SHIVA BLESSING RECHARGING", 1.8f)
            return
        }
        phase = MatchPhase.SHIVA_PRAYER
        shivaPrayerTimer = shivaPrayerDuration
        p.isPraying = true
        p.vx = 0f
        p.vz = 0f
        audio.playShivaTempleBell()
        showBanner("OM NAMAH SHIVAYA • PRAYING...", shivaPrayerDuration)
    }

    private fun triggerShivaResurrection(p: Fighter) {
        p.hasShivaBlessing = false
        recalledOnce = true
        // Respawn in a golden divine pillar right in front of the Giant Shiva Statue & Mahadev Temple!
        p.x = NepalWorld.ALTAR_X
        p.z = NepalWorld.ALTAR_Z + 2.5f
        p.y = NepalWorld.getWalkableHeight(p.x, p.z)
        p.hp = p.maxHp
        p.armor = 65f
        p.shivaAuraTimer = 6.5f
        p.isPraying = true
        phase = MatchPhase.SHIVA_PRAYER
        shivaPrayerTimer = 2.6f
        audio.playShivaTempleBell()
        recordKill("LORD SHIVA", p.name, "DIVINE RECALL", isShiva = true)
        showBanner("SHIVA RECALL RESURRECTION!", 3.0f)
    }

    private fun completeShivaPrayer(p: Fighter) {
        p.isPraying = false
        p.hp = p.maxHp
        p.armor = (p.armor + 60f).coerceAtMost(100f)
        p.reserveAmmo += 45
        p.shivaAuraTimer = 6.0f
        if (!NepalWorld.isNearTempleAltar(p.x, p.z)) {
            p.hasShivaBlessing = false
        }
        shivaRecallCooldown = 45f
        phase = MatchPhase.COMBAT
        spawnParticleBurst(p.x, p.y + 1.4f, p.z, 22, 1.0f, 0.80f, 0.20f)
        showBanner("BLESSED BY MAHADEV • FULL HP & SHIELD", 2.6f)
    }

    private fun tryFireWeapon(shooter: Fighter) {
        if (shooter.fireCooldown > 0f || shooter.reloadTimer > 0f || !shooter.alive) return
        val wep = shooter.weapon
        if (!wep.isMelee && shooter.ammoInMag <= 0) {
            startReload(shooter)
            return
        }

        shooter.fireCooldown = wep.fireRateSec
        if (!wep.isMelee) shooter.ammoInMag--
        shooter.muzzleFlashTimer = 0.08f

        if (shooter.isPlayer) {
            audio.playGunshot(wep)
        }

        val spread = wep.spreadRad * shooter.hero.spreadMult * (if (shooter.isPlayer && adsActive) 0.35f else 1.0f)
        val yaw = shooter.yaw + (rng.nextFloat() * 2f - 1f) * spread
        val pitch = shooter.pitch + (rng.nextFloat() * 2f - 1f) * spread * 0.7f

        val ox = shooter.x
        val oy = shooter.y + 1.45f
        val oz = shooter.z

        val dirX = sin(yaw) * cos(pitch)
        val dirY = sin(pitch)
        val dirZ = cos(yaw) * cos(pitch)

        var bestT = wep.range
        var hitTarget: Fighter? = null

        for (target in fighters) {
            if (!target.alive || target.id == shooter.id || target.inPlane) continue
            if (shooter.isPlayer && target.isTeammate) continue
            if (shooter.isTeammate && target.isPlayer) continue
            val tx = target.x - ox
            val ty = (target.y + 1.05f) - oy
            val tz = target.z - oz
            val proj = tx * dirX + ty * dirY + tz * dirZ
            if (proj <= 0.3f || proj > bestT) continue
            val cx = tx - dirX * proj
            val cy = ty - dirY * proj
            val cz = tz - dirZ * proj
            val distSq = cx * cx + cy * cy + cz * cz
            val hitRadius = if (wep.isMelee) 1.75f else 1.08f
            if (distSq <= hitRadius * hitRadius) {
                bestT = proj
                hitTarget = target
            }
        }

        val endX = ox + dirX * bestT
        val endY = oy + dirY * bestT
        val endZ = oz + dirZ * bestT
        tracers.add(Tracer(ox, oy, oz, endX, endY, endZ, 0.14f, 0.14f, shooter.isPlayer))

        if (hitTarget != null) {
            applyDamage(hitTarget, wep.damage, shooter, wep.displayName)
            spawnParticleBurst(endX, endY, endZ, 6, 1.0f, 0.38f, 0.22f)
            if (shooter.isPlayer) {
                damageDealt += wep.damage.toInt()
                hitMarkerAlpha = 1.0f
                audio.playHitMarker(!hitTarget.alive)
            }
        } else if (!wep.isMelee) {
            spawnParticleBurst(endX, endY, endZ, 3, 0.85f, 0.80f, 0.65f)
        }
    }

    private fun applyDamage(victim: Fighter, amount: Float, attacker: Fighter?, weaponLabel: String) {
        if (!victim.alive || victim.shivaAuraTimer > 0f && amount < 30f) return
        val dmg = if (victim.shivaAuraTimer > 0f) amount * 0.4f else amount
        var remain = dmg
        if (victim.armor > 0f) {
            val absorbed = min(victim.armor, remain * 0.55f)
            victim.armor -= absorbed
            remain -= absorbed
        }
        victim.hp -= remain
        victim.hitFlashTimer = 0.18f

        if (victim.isPlayer) {
            damageFlashAlpha = (damageFlashAlpha + 0.55f).coerceAtMost(0.95f)
        }

        if (victim.hp <= 0f) {
            victim.hp = 0f
            if (victim.isPlayer && victim.hasShivaBlessing && !recalledOnce) {
                // Offer sacred Shiva Recall Prayer resurrection!
                phase = MatchPhase.DOWNED_OFFER_RECALL
                shivaPrayerTimer = 10f
                audio.playShivaTempleBell()
                showBanner("TAP SHIVA RECALL TO RESURRECT!", 10f)
                return
            }
            victim.alive = false
            if (attacker != null && attacker.id != victim.id) {
                attacker.kills++
            }
            recordKill(attacker?.name ?: "Himalayan Storm", victim.name, weaponLabel)
            if (victim.isPlayer) {
                phase = MatchPhase.DEFEATED
                notifyFinished()
            }
        }
    }

    private fun updateBots(dt: Float) {
        val player = playerRef
        for (bot in fighters) {
            if (bot.isPlayer || !bot.alive) continue

            if (bot.inPlane) {
                bot.x = planeX
                bot.y = planeY - 2f
                bot.z = planeZ
                if (worldTime >= bot.aiJumpTime || planeProgress >= 0.85f) {
                    bot.inPlane = false
                    bot.parachuting = true
                    bot.parachuteOpen = false
                }
                continue
            }

            if (bot.parachuting) {
                val gY = NepalWorld.getWalkableHeight(bot.x, bot.z)
                if (!bot.parachuteOpen && bot.y - gY < 22f) bot.parachuteOpen = true
                val sink = if (bot.parachuteOpen) 6.8f else 17f
                val dx = bot.aiTargetX - bot.x
                val dz = bot.aiTargetZ - bot.z
                val d = hypot(dx, dz).coerceAtLeast(1f)
                val spd = if (bot.parachuteOpen) 11f else 17f
                bot.x += (dx / d) * spd * dt
                bot.z += (dz / d) * spd * dt
                bot.y -= sink * dt
                bot.yaw = atan2(dx, dz)
                if (bot.y <= gY + 0.1f) {
                    bot.y = gY
                    bot.parachuting = false
                    bot.parachuteOpen = false
                    bot.onGround = true
                }
                continue
            }

            if (bot.fireCooldown > 0f) bot.fireCooldown -= dt
            if (bot.reloadTimer > 0f) {
                bot.reloadTimer -= dt
                if (bot.reloadTimer <= 0f) finishReload(bot)
            }
            if (bot.muzzleFlashTimer > 0f) bot.muzzleFlashTimer -= dt
            if (bot.hitFlashTimer > 0f) bot.hitFlashTimer -= dt

            bot.aiDecisionTimer -= dt

            // Find closest enemy fighter
            var nearestEnemy: Fighter? = null
            var nearestDist = 92f
            for (other in fighters) {
                if (!other.alive || other.id == bot.id || other.inPlane || other.parachuting) continue
                if (bot.isTeammate && other.isPlayer) continue
                if (other.isTeammate && bot.isPlayer) continue
                val d = hypot(other.x - bot.x, other.z - bot.z)
                if (d < nearestDist) {
                    nearestDist = d
                    nearestEnemy = other
                }
            }

            val distFromZone = hypot(bot.x - zoneCenterX, bot.z - zoneCenterZ)
            val mustRotate = distFromZone > zoneRadius * 0.84f

            if (mustRotate || bot.aiDecisionTimer <= 0f) {
                bot.aiDecisionTimer = 2.0f + rng.nextFloat() * 2.5f
                bot.aiStrafeDir = if (rng.nextBoolean()) 1f else -1f
                if (mustRotate) {
                    bot.aiTargetX = nextZoneCenterX + (rng.nextFloat() * 34f - 17f)
                    bot.aiTargetZ = nextZoneCenterZ + (rng.nextFloat() * 34f - 17f)
                } else if (bot.isTeammate && player != null && player.alive) {
                    bot.aiTargetX = player.x + (rng.nextFloat() * 14f - 7f)
                    bot.aiTargetZ = player.z + (rng.nextFloat() * 14f - 7f)
                } else {
                    val a = rng.nextFloat() * 6.28f
                    val r = rng.nextFloat() * nextZoneRadius * 0.8f
                    bot.aiTargetX = nextZoneCenterX + cos(a) * r
                    bot.aiTargetZ = nextZoneCenterZ + sin(a) * r
                }
            }

            // Engage nearby opponent OR rotate toward safe zone
            if (nearestEnemy != null && nearestDist < 58f && !mustRotate) {
                val dx = nearestEnemy.x - bot.x
                val dz = nearestEnemy.z - bot.z
                bot.yaw = atan2(dx, dz)
                bot.pitch = atan2(nearestEnemy.y - bot.y, nearestDist).coerceIn(-0.4f, 0.4f)

                val strafeX = cos(bot.yaw) * bot.aiStrafeDir * 4.2f
                val strafeZ = -sin(bot.yaw) * bot.aiStrafeDir * 4.2f
                val nx = bot.x + strafeX * dt
                val nz = bot.z + strafeZ * dt
                if (!NepalWorld.isBlockedByBuilding(nx, nz, 0.7f)) {
                    bot.x = nx; bot.z = nz
                }
                bot.walkCycle += 4.5f * dt

                // Bot accuracy tuned fairly so gameplay feels thrilling and fair
                if (bot.fireCooldown <= 0f && rng.nextFloat() < 0.35f) {
                    val oldSpread = bot.hero.spreadMult
                    tryFireWeapon(bot)
                    if (bot.ammoInMag <= 0) startReload(bot)
                }
            } else {
                val dx = bot.aiTargetX - bot.x
                val dz = bot.aiTargetZ - bot.z
                val d = hypot(dx, dz).coerceAtLeast(0.1f)
                val spd = 6.2f * bot.hero.moveSpeedMult
                if (d > 2.5f) {
                    val nx = bot.x + (dx / d) * spd * dt
                    val nz = bot.z + (dz / d) * spd * dt
                    if (!NepalWorld.isBlockedByBuilding(nx, nz, 0.7f)) {
                        bot.x = nx; bot.z = nz
                    } else {
                        bot.x -= (dz / d) * spd * dt * 0.6f
                        bot.z += (dx / d) * spd * dt * 0.6f
                    }
                    bot.yaw = atan2(dx, dz)
                    bot.walkCycle += spd * dt * 1.25f
                }
            }

            val clamped = NepalWorld.clampToPlayable(bot.x, bot.z)
            bot.x = clamped.first
            bot.z = clamped.second
            bot.y = max(NepalWorld.getWalkableHeight(bot.x, bot.z), NepalWorld.WATER_LEVEL - 0.5f)
        }
    }

    private fun updateSafeZone(dt: Float) {
        if (phase == MatchPhase.PLANE) return
        if (!zoneShrinking) {
            zoneTimer -= dt
            if (zoneTimer <= 0f) {
                zoneShrinking = true
                zoneTimer = 26f
                showBanner("HIMALAYAN STORM SHRINKING!", 2.5f)
            }
        } else {
            val shrinkRate = (zoneRadius - nextZoneRadius) / zoneTimer.coerceAtLeast(1f)
            zoneRadius = (zoneRadius - shrinkRate * dt).coerceAtLeast(nextZoneRadius)
            zoneCenterX = lerp(zoneCenterX, nextZoneCenterX, dt * 0.14f)
            zoneCenterZ = lerp(zoneCenterZ, nextZoneCenterZ, dt * 0.14f)
            zoneTimer -= dt
            if (zoneTimer <= 0f || zoneRadius <= nextZoneRadius + 0.5f) {
                zoneShrinking = false
                zonePhase = (zonePhase + 1).coerceAtMost(5)
                nextZoneRadius = when (zonePhase) {
                    2 -> 76f
                    3 -> 44f
                    4 -> 22f
                    else -> 8f
                }
                nextZoneCenterX = zoneCenterX + (rng.nextFloat() * 16f - 8f)
                nextZoneCenterZ = zoneCenterZ + (rng.nextFloat() * 16f - 8f)
                zoneTimer = 22f
            }
        }

        // Apply storm damage periodically
        stormDamageAccum += dt
        if (stormDamageAccum >= 1.0f) {
            stormDamageAccum = 0f
            val stormDps = 2.8f + zonePhase * 1.9f
            for (f in fighters) {
                if (!f.alive || f.inPlane || f.parachuting) continue
                val d = hypot(f.x - zoneCenterX, f.z - zoneCenterZ)
                if (d > zoneRadius) {
                    applyDamage(f, stormDps, null, "Storm Zone")
                }
            }
        }
    }

    private fun updateTracersAndParticles(dt: Float) {
        val tIt = tracers.iterator()
        while (tIt.hasNext()) {
            val tr = tIt.next()
            tr.life -= dt
            if (tr.life <= 0f) tIt.remove()
        }

        val pIt = particles.iterator()
        while (pIt.hasNext()) {
            val pt = pIt.next()
            pt.life -= dt
            if (pt.life <= 0f) {
                pIt.remove()
                continue
            }
            pt.x += pt.vx * dt
            pt.y += pt.vy * dt
            pt.z += pt.vz * dt
            pt.vy -= 4.5f * dt
        }
    }

    private fun updateCamera(dt: Float) {
        val p = playerRef ?: return
        val follow = (dt * 11f).coerceAtMost(1f)

        val targetPosX: Float
        val targetPosY: Float
        val targetPosZ: Float
        val targetLookX: Float
        val targetLookY: Float
        val targetLookZ: Float
        val targetFov: Float

        when (phase) {
            MatchPhase.PLANE -> {
                targetPosX = planeX - sin(planeYaw) * 28f + 12f
                targetPosY = planeY + 11f
                targetPosZ = planeZ - cos(planeYaw) * 28f
                targetLookX = planeX + sin(planeYaw) * 18f
                targetLookY = planeY - 20f
                targetLookZ = planeZ + cos(planeYaw) * 18f
                targetFov = 62f
            }
            MatchPhase.PARACHUTE -> {
                val dist = if (p.parachuteOpen) 11.5f else 9.0f
                targetPosX = p.x - sin(p.yaw) * dist
                targetPosY = p.y + 6.5f
                targetPosZ = p.z - cos(p.yaw) * dist
                targetLookX = p.x + sin(p.yaw) * 12f
                targetLookY = p.y - 6f
                targetLookZ = p.z + cos(p.yaw) * 12f
                targetFov = 64f
            }
            MatchPhase.SHIVA_PRAYER, MatchPhase.DOWNED_OFFER_RECALL -> {
                val orbit = worldTime * 0.65f
                targetPosX = p.x + cos(orbit) * 10.5f
                targetPosY = p.y + 6.2f
                targetPosZ = p.z + sin(orbit) * 10.5f
                targetLookX = p.x
                targetLookY = p.y + 2.2f
                targetLookZ = p.z
                targetFov = 54f
            }
            else -> {
                val driving = p.vehicleId != null
                val dist = when {
                    driving -> 10.5f
                    adsActive -> 1.6f
                    else -> 6.8f
                }
                val height = when {
                    driving -> 4.3f
                    adsActive -> 1.65f
                    else -> 2.85f
                }
                val shoulderOffset = if (adsActive || driving) 0f else 0.95f
                val lookDist = if (adsActive) 45f else 18f
                targetPosX = p.x - sin(p.yaw) * dist + cos(p.yaw) * shoulderOffset
                targetPosY = (p.y + height - sin(p.pitch) * dist * 0.45f).coerceAtLeast(NepalWorld.getWalkableHeight(p.x, p.z) + 1.1f)
                targetPosZ = p.z - cos(p.yaw) * dist - sin(p.yaw) * shoulderOffset
                targetLookX = p.x + sin(p.yaw) * lookDist + cos(p.yaw) * (shoulderOffset * 0.3f)
                targetLookY = p.y + 1.6f + sin(p.pitch) * lookDist
                targetLookZ = p.z + cos(p.yaw) * lookDist - sin(p.yaw) * (shoulderOffset * 0.3f)
                targetFov = if (adsActive) p.weapon.adsFov else if (driving) 64f else 56f
            }
        }

        camPosX = lerp(camPosX, targetPosX, follow)
        camPosY = lerp(camPosY, targetPosY, follow)
        camPosZ = lerp(camPosZ, targetPosZ, follow)
        camLookX = lerp(camLookX, targetLookX, follow)
        camLookY = lerp(camLookY, targetLookY, follow)
        camLookZ = lerp(camLookZ, targetLookZ, follow)
        camFov = lerp(camFov, targetFov, follow)
    }

    private fun checkMatchEnd() {
        val player = playerRef ?: return
        val aliveEnemies = fighters.count { it.alive && !it.isPlayer && !it.isTeammate }
        if (player.alive && aliveEnemies == 0 && phase == MatchPhase.COMBAT) {
            phase = MatchPhase.VICTORY
            audio.playVictoryFanfare()
            notifyFinished()
        }
    }

    private fun notifyFinished() {
        if (finishReported) return
        finishReported = true
        onMatchFinished(buildHudSnapshot())
    }

    fun buildHudSnapshot(): GameHudSnapshot {
        synchronized(lock) {
            val p = playerRef ?: return GameHudSnapshot()
            val aliveCount = fighters.count { it.alive }
            val driving = vehicles.firstOrNull { it.id == p.vehicleId }
            val dZone = hypot(p.x - zoneCenterX, p.z - zoneCenterZ)
            val groundY = NepalWorld.getWalkableHeight(p.x, p.z)
            val blips = mutableListOf<MinimapBlip>()
            blips.add(MinimapBlip(NepalWorld.TEMPLE_X, NepalWorld.TEMPLE_Z, BlipType.TEMPLE))
            for (v in vehicles) {
                blips.add(MinimapBlip(v.x, v.z, BlipType.VEHICLE))
            }
            for (f in fighters) {
                if (!f.alive || f.isPlayer) continue
                if (f.isTeammate) {
                    blips.add(MinimapBlip(f.x, f.z, BlipType.TEAMMATE))
                } else if (f.muzzleFlashTimer > 0f || hypot(f.x - p.x, f.z - p.z) < 42f) {
                    blips.add(MinimapBlip(f.x, f.z, BlipType.ENEMY))
                }
            }

            return GameHudSnapshot(
                phase = phase,
                aliveCount = aliveCount,
                totalFighters = fighters.size,
                kills = p.kills,
                hp = p.hp,
                maxHp = p.maxHp,
                armor = p.armor,
                weapon = p.weapon,
                ammoInMag = p.ammoInMag,
                reserveAmmo = p.reserveAmmo,
                medkits = p.medkits,
                reloading = p.reloadTimer > 0f,
                reloadProgress = if (p.weapon.reloadSec > 0f && p.reloadTimer > 0f) {
                    (1f - p.reloadTimer / p.weapon.reloadSec).coerceIn(0f, 1f)
                } else 0f,
                adsActive = adsActive,
                playerX = p.x,
                playerY = p.y,
                playerZ = p.z,
                playerYaw = p.yaw,
                zoneCenterX = zoneCenterX,
                zoneCenterZ = zoneCenterZ,
                zoneRadius = zoneRadius,
                nextZoneCenterX = nextZoneCenterX,
                nextZoneCenterZ = nextZoneCenterZ,
                nextZoneRadius = nextZoneRadius,
                zonePhase = zonePhase,
                zoneTimerSec = zoneTimer.toInt().coerceAtLeast(0),
                zoneShrinking = zoneShrinking,
                outsideZone = dZone > zoneRadius,
                nearVehicleName = if (driving == null) lastNearVehicle?.kind?.displayName else null,
                drivingVehicleName = driving?.kind?.displayName,
                vehicleSpeedKmh = driving?.let { (abs(it.speed) * 3.8f).toInt() } ?: 0,
                nearLootName = if (driving == null) lastNearLoot?.kind?.label else null,
                nearTempleAltar = NepalWorld.isNearTempleAltar(p.x, p.z),
                shivaRecallAvailable = p.hasShivaBlessing || (NepalWorld.isNearTempleAltar(p.x, p.z) && shivaRecallCooldown <= 0f),
                shivaRecallCooldownSec = shivaRecallCooldown.toInt().coerceAtLeast(0),
                shivaPrayerProgress = if (phase == MatchPhase.SHIVA_PRAYER) {
                    (1f - shivaPrayerTimer / shivaPrayerDuration).coerceIn(0f, 1f)
                } else if (phase == MatchPhase.DOWNED_OFFER_RECALL) {
                    (shivaPrayerTimer / 10f).coerceIn(0f, 1f)
                } else 0f,
                shivaAuraActive = p.shivaAuraTimer > 0f,
                parachuteOpen = p.parachuteOpen,
                altitudeMeters = (p.y - groundY).toInt().coerceAtLeast(0),
                planeProgress = planeProgress.coerceIn(0f, 1f),
                hitMarkerAlpha = hitMarkerAlpha,
                damageFlashAlpha = damageFlashAlpha,
                killFeed = killFeed.takeLast(4),
                blips = blips,
                placement = if (phase == MatchPhase.VICTORY) 1 else (aliveCount + 1).coerceAtMost(fighters.size),
                damageDealt = damageDealt,
                survivalSec = survivalTime.toInt(),
                recalledOnce = recalledOnce,
                statusBanner = statusBanner,
                matchMode = matchMode,
            )
        }
    }

    private fun recordKill(killer: String, victim: String, weapon: String, isShiva: Boolean = false) {
        killFeed.add(KillFeedEntry(killFeedIdSeq++, killer, victim, weapon, isShiva))
        if (killFeed.size > 12) killFeed.removeAt(0)
    }

    private fun findNearestVehicle(x: Float, z: Float, maxDist: Float): Vehicle? {
        var best: Vehicle? = null
        var bestD = maxDist
        for (v in vehicles) {
            if (v.driverId != null) continue
            val d = hypot(v.x - x, v.z - z)
            if (d < bestD) { bestD = d; best = v }
        }
        return best
    }

    private fun findNearestLoot(x: Float, z: Float, maxDist: Float): LootItem? {
        var best: LootItem? = null
        var bestD = maxDist
        for (l in lootItems) {
            if (l.collected) continue
            val d = hypot(l.x - x, l.z - z)
            if (d < bestD) { bestD = d; best = l }
        }
        return best
    }

    private fun spawnDustBurst(x: Float, y: Float, z: Float, count: Int) {
        spawnParticleBurst(x, y + 0.3f, z, count, 0.72f, 0.62f, 0.45f)
    }

    private fun spawnParticleBurst(x: Float, y: Float, z: Float, count: Int, r: Float, g: Float, b: Float) {
        val allowed = (graphicsQuality.maxParticles - particles.size).coerceAtLeast(0)
        val n = min(count, allowed)
        repeat(n) {
            spawnParticle(
                x, y, z,
                (rng.nextFloat() * 2f - 1f) * 4.5f,
                1.5f + rng.nextFloat() * 4.0f,
                (rng.nextFloat() * 2f - 1f) * 4.5f,
                r, g, b, 0.32f + rng.nextFloat() * 0.25f, 0.55f + rng.nextFloat() * 0.4f,
            )
        }
    }

    private fun spawnParticle(
        x: Float, y: Float, z: Float,
        vx: Float, vy: Float, vz: Float,
        r: Float, g: Float, b: Float,
        size: Float, life: Float,
    ) {
        if (particles.size >= graphicsQuality.maxParticles) return
        particles.add(Particle(x, y, z, vx, vy, vz, r, g, b, size, life, life))
    }

    private fun showBanner(text: String, duration: Float) {
        statusBanner = text
        statusBannerTimer = duration
    }

    private fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t
    private fun moveToward(current: Float, target: Float, maxDelta: Float): Float {
        return if (abs(target - current) <= maxDelta) target else current + if (target > current) maxDelta else -maxDelta
    }
}
