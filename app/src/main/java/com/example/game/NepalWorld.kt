package com.example.game

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

data class HouseDef(
    val x: Float,
    val z: Float,
    val y: Float,
    val w: Float,
    val d: Float,
    val h: Float,
    val yaw: Float,
    val roofColor: Int,
)

data class TreeDef(
    val x: Float,
    val z: Float,
    val y: Float,
    val scale: Float,
    val isRhododendron: Boolean,
)

data class BridgeDef(
    val startX: Float,
    val startZ: Float,
    val endX: Float,
    val endZ: Float,
    val deckY: Float,
    val width: Float,
) {
    val centerX: Float get() = (startX + endX) * 0.5f
    val centerZ: Float get() = (startZ + endZ) * 0.5f
    val length: Float get() = hypot(endX - startX, endZ - startZ)
    val yaw: Float get() = atan2(endX - startX, endZ - startZ)
}

data class VillageDef(
    val name: String,
    val centerX: Float,
    val centerZ: Float,
    val radius: Float,
)

/**
 * Deterministic single-source-of-truth geography for Kailash Valley (Nepal-inspired 3D map).
 * Playable valley covers roughly [-195..195] with surrounding Himalayan peaks out to [-255..255].
 */
object NepalWorld {
    const val WORLD_HALF = 250f
    const val PLAYABLE_HALF = 186f
    const val WATER_LEVEL = 0.25f

    // Mahadev Temple Complex (raised sacred plateau north-center)
    const val TEMPLE_X = -2f
    const val TEMPLE_Z = -48f
    const val TEMPLE_PLATEAU_Y = 9.5f
    const val TEMPLE_RADIUS = 28f

    // Giant Shiva Statue overlooks the valley just north-west behind the temple
    const val SHIVA_X = -18f
    const val SHIVA_Z = -60f
    const val SHIVA_BASE_Y = 10.2f

    // Sacred Recall Altar in front of the pagoda temple
    const val ALTAR_X = 4f
    const val ALTAR_Z = -34f
    const val ALTAR_RADIUS = 6.5f

    val villages = listOf(
        VillageDef("PATAN RIDGE", -72f, -34f, 34f),
        VillageDef("GORKHA HOLLOW", 68f, -16f, 36f),
        VillageDef("POKHARA CROSSING", -38f, 68f, 36f),
    )

    // Winding Himalayan river flowing from NE to SW across the central valley
    fun riverCenterZ(x: Float): Float {
        return 14f + sin(x * 0.022f) * 26f + cos(x * 0.011f + 0.8f) * 14f - x * 0.14f
    }

    fun riverWidthAt(x: Float): Float {
        return 11.5f + sin(x * 0.03f) * 2.5f
    }

    val bridges = listOf(
        run {
            val bx = -12f
            val rz = riverCenterZ(bx)
            val rw = riverWidthAt(bx) + 6f
            BridgeDef(bx, rz - rw, bx, rz + rw, 3.6f, 5.2f)
        },
        run {
            val bx = 48f
            val rz = riverCenterZ(bx)
            val rw = riverWidthAt(bx) + 6f
            BridgeDef(bx, rz - rw, bx, rz + rw, 3.8f, 5.2f)
        },
    )

    val houses: List<HouseDef> by lazy { generateHouses() }
    val trees: List<TreeDef> by lazy { generateTrees() }

    /**
     * Fast continuous terrain elevation (without bridge deck override).
     */
    fun getGroundHeight(x: Float, z: Float): Float {
        val distFromCenter = hypot(x, z)

        // Base undulating foothill terrain
        var h = 3.2f +
            sin(x * 0.028f) * cos(z * 0.026f) * 3.8f +
            sin(x * 0.062f + 1.4f) * sin(z * 0.058f) * 1.4f +
            cos((x + z) * 0.018f) * 2.2f

        // Terraced rice fields on eastern and western mid-slopes
        val eastTerraceDist = hypot(x - 66f, z - 56f)
        val westTerraceDist = hypot(x + 86f, z - 28f)
        if (eastTerraceDist < 42f) {
            val blend = (1f - eastTerraceDist / 42f).coerceIn(0f, 1f)
            val rawSlope = 2.5f + (eastTerraceDist / 42f) * 8.5f
            val stepped = floor(rawSlope / 1.4f) * 1.4f
            h = lerp(h, stepped, blend * 0.88f)
        }
        if (westTerraceDist < 38f) {
            val blend = (1f - westTerraceDist / 38f).coerceIn(0f, 1f)
            val rawSlope = 3.0f + (westTerraceDist / 38f) * 7.8f
            val stepped = floor(rawSlope / 1.4f) * 1.4f
            h = lerp(h, stepped, blend * 0.85f)
        }

        // Flatten village plateaus slightly for clean house foundations
        for (v in villages) {
            val d = hypot(x - v.centerX, z - v.centerZ)
            if (d < v.radius) {
                val t = smoothstep(v.radius, v.radius * 0.55f, d)
                val targetY = if (v.name.startsWith("PATAN")) 6.4f else if (v.name.startsWith("GORKHA")) 5.2f else 4.6f
                h = lerp(h, targetY, t * 0.82f)
            }
        }

        // Flatten the sacred Mahadev Temple & Giant Shiva Statue plateau
        val dTemple = hypot(x - (TEMPLE_X - 5f), z - (TEMPLE_Z - 4f))
        if (dTemple < TEMPLE_RADIUS + 14f) {
            val t = smoothstep(TEMPLE_RADIUS + 14f, TEMPLE_RADIUS - 3f, dTemple)
            h = lerp(h, TEMPLE_PLATEAU_Y, t)
        }

        // Carve winding river gorge
        val rZ = riverCenterZ(x)
        val rW = riverWidthAt(x)
        val dRiver = abs(z - rZ)
        if (dRiver < rW + 10f && abs(x) < 225f) {
            val t = smoothstep(rW + 10f, rW * 0.55f, dRiver)
            h = lerp(h, -1.6f, t)
        }

        // Surrounding majestic Himalayan mountain wall ring
        if (distFromCenter > 152f) {
            val ring = ((distFromCenter - 152f) / 96f).coerceIn(0f, 1.35f)
            val angle = atan2(z, x)
            val peakMod = 0.68f +
                0.34f * abs(sin(angle * 3.0f + 0.5f)) +
                0.22f * abs(cos(angle * 7.0f - 0.8f)) +
                0.15f * sin(angle * 13.0f)
            // Make north peaks behind Mahadev Temple extra grand like Everest & Ama Dablam!
            val northBoost = if (z < -60f) 1.35f else 1.0f
            h += ring.pow(1.45f) * 78f * peakMod * northBoost
        }

        return h
    }

    /**
     * Walkable surface elevation including suspension bridge decks and Mahadev temple plinth.
     */
    fun getWalkableHeight(x: Float, z: Float): Float {
        var h = getGroundHeight(x, z)
        // Check suspension bridges
        for (b in bridges) {
            val halfW = b.width * 0.5f + 0.35f
            if (abs(x - b.startX) <= halfW) {
                val minZ = min(b.startZ, b.endZ)
                val maxZ = max(b.startZ, b.endZ)
                if (z >= minZ && z <= maxZ) {
                    val t = (z - minZ) / (maxZ - minZ).coerceAtLeast(1f)
                    // Slight authentic suspension catenary arch
                    val sag = sin(t * PI.toFloat()) * 0.55f
                    val bridgeY = b.deckY - sag
                    if (bridgeY > h) h = bridgeY
                }
            }
        }
        return h
    }

    fun getNormal(x: Float, z: Float, eps: Float = 1.6f): FloatArray {
        val hL = getGroundHeight(x - eps, z)
        val hR = getGroundHeight(x + eps, z)
        val hD = getGroundHeight(x, z - eps)
        val hU = getGroundHeight(x, z + eps)
        val nx = hL - hR
        val ny = 2f * eps
        val nz = hD - hU
        val len = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(0.001f)
        return floatArrayOf(nx / len, ny / len, nz / len)
    }

    fun isNearWater(x: Float, z: Float, pad: Float = 2f): Boolean {
        val d = abs(z - riverCenterZ(x))
        return d < riverWidthAt(x) + pad
    }

    fun isOnTerrace(x: Float, z: Float): Boolean {
        return hypot(x - 66f, z - 56f) < 38f || hypot(x + 86f, z - 28f) < 34f
    }

    fun isNearTempleAltar(x: Float, z: Float): Boolean {
        return hypot(x - ALTAR_X, z - ALTAR_Z) <= ALTAR_RADIUS
    }

    fun isBlockedByBuilding(x: Float, z: Float, radius: Float = 0.65f): Boolean {
        // Temple core plinth collision
        val dxT = abs(x - TEMPLE_X)
        val dzT = abs(z - TEMPLE_Z)
        if (dxT < 6.4f + radius && dzT < 6.4f + radius) return true
        // Giant Shiva lotus pedestal collision
        if (hypot(x - SHIVA_X, z - SHIVA_Z) < 7.2f + radius) return true
        // Houses
        for (h in houses) {
            val dx = x - h.x
            val dz = z - h.z
            val maxR = max(h.w, h.d) * 0.56f + radius
            if (abs(dx) < maxR && abs(dz) < maxR) {
                val c = cos(-h.yaw)
                val s = sin(-h.yaw)
                val lx = dx * c - dz * s
                val lz = dx * s + dz * c
                if (abs(lx) < h.w * 0.5f + radius && abs(lz) < h.d * 0.5f + radius) {
                    return true
                }
            }
        }
        return false
    }

    fun clampToPlayable(x: Float, z: Float): Pair<Float, Float> {
        return x.coerceIn(-PLAYABLE_HALF, PLAYABLE_HALF) to z.coerceIn(-PLAYABLE_HALF, PLAYABLE_HALF)
    }

    private fun generateHouses(): List<HouseDef> {
        val list = mutableListOf<HouseDef>()
        val rng = Random(4207)
        val roofs = intArrayOf(0xFF9E3A2B.toInt(), 0xFF4C5764.toInt(), 0xFF8A3E2F.toInt(), 0xFF5D534A.toInt())

        for (v in villages) {
            val count = 7
            for (i in 0 until count) {
                val angle = (i.toFloat() / count) * (2f * PI.toFloat()) + rng.nextFloat() * 0.35f
                val dist = 10f + rng.nextFloat() * (v.radius - 12f)
                val hx = v.centerX + cos(angle) * dist
                val hz = v.centerZ + sin(angle) * dist
                if (isNearWater(hx, hz, 6f)) continue
                val hy = getGroundHeight(hx, hz)
                val w = 5.4f + rng.nextFloat() * 2.8f
                val d = 4.8f + rng.nextFloat() * 2.4f
                val h = 4.0f + rng.nextFloat() * 2.6f
                list.add(
                    HouseDef(
                        x = hx,
                        z = hz,
                        y = hy - 0.5f,
                        w = w,
                        d = d,
                        h = h,
                        yaw = angle + PI.toFloat() * 0.5f,
                        roofColor = roofs[i % roofs.size],
                    ),
                )
            }
        }
        // Extra solitary mountain guardhouses overlooking the suspension bridges
        bridges.forEachIndexed { idx, b ->
            val gx = b.centerX + 8.5f
            val gz = b.startZ - 9f
            list.add(
                HouseDef(
                    x = gx,
                    z = gz,
                    y = getGroundHeight(gx, gz) - 0.4f,
                    w = 5.0f,
                    d = 4.5f,
                    h = 3.8f,
                    yaw = if (idx == 0) 0.1f else -0.2f,
                    roofColor = roofs[idx % roofs.size],
                ),
            )
        }
        return list
    }

    private fun generateTrees(): List<TreeDef> {
        val list = mutableListOf<TreeDef>()
        val rng = Random(9911)
        var attempts = 0
        while (list.size < 185 && attempts < 900) {
            attempts++
            val tx = (rng.nextFloat() * 2f - 1f) * 195f
            val tz = (rng.nextFloat() * 2f - 1f) * 195f
            if (hypot(tx, tz) > 192f) continue
            if (isNearWater(tx, tz, 4.5f)) continue
            if (hypot(tx - TEMPLE_X, tz - TEMPLE_Z) < 35f) continue
            if (hypot(tx - SHIVA_X, tz - SHIVA_Z) < 22f) continue
            if (villages.any { hypot(tx - it.centerX, tz - it.centerZ) < it.radius * 0.72f }) continue
            if (isOnTerrace(tx, tz)) continue
            if (bridges.any { hypot(tx - it.centerX, tz - it.centerZ) < 16f }) continue
            val ty = getGroundHeight(tx, tz)
            if (ty < WATER_LEVEL + 0.8f || ty > 28f) continue
            val isRhodo = rng.nextFloat() < 0.24f
            list.add(TreeDef(tx, tz, ty - 0.2f, 0.82f + rng.nextFloat() * 0.78f, isRhodo))
        }
        return list
    }

    fun generateLootSpawns(): MutableList<LootItem> {
        val items = mutableListOf<LootItem>()
        var nextId = 1
        val rng = Random(System.currentTimeMillis())

        fun addLoot(kind: LootKind, x: Float, z: Float) {
            val y = getWalkableHeight(x, z) + 0.55f
            items.add(LootItem(nextId++, kind, x, y, z))
        }

        // Temple sacred high-tier loot
        addLoot(LootKind.WEAPON_SNIPER, TEMPLE_X + 9f, TEMPLE_Z + 11f)
        addLoot(LootKind.WEAPON_M4, TEMPLE_X - 9f, TEMPLE_Z + 11f)
        addLoot(LootKind.ARMOR, ALTAR_X + 4.5f, ALTAR_Z + 1f)
        addLoot(LootKind.MEDKIT, ALTAR_X - 4.5f, ALTAR_Z + 1f)

        // Village loot
        for (v in villages) {
            val kinds = listOf(
                LootKind.WEAPON_AK47,
                LootKind.WEAPON_M4,
                LootKind.WEAPON_SNIPER,
                LootKind.MEDKIT,
                LootKind.ARMOR,
                LootKind.AMMO,
                LootKind.AMMO,
            )
            for (k in kinds) {
                val a = rng.nextFloat() * 2f * PI.toFloat()
                val r = 4f + rng.nextFloat() * (v.radius * 0.65f)
                val lx = v.centerX + cos(a) * r
                val lz = v.centerZ + sin(a) * r
                if (!isNearWater(lx, lz, 3f) && !isBlockedByBuilding(lx, lz, 1.0f)) {
                    addLoot(k, lx, lz)
                }
            }
        }

        // Bridge & road caches
        for (b in bridges) {
            addLoot(LootKind.ARMOR, b.centerX + 4.5f, b.endZ + 5.5f)
            addLoot(LootKind.WEAPON_M4, b.centerX - 4.5f, b.startZ - 5.5f)
            addLoot(LootKind.MEDKIT, b.centerX, b.centerZ)
        }

        return items
    }

    fun generateVehicles(): MutableList<Vehicle> {
        val list = mutableListOf<Vehicle>()
        fun addVeh(id: Int, kind: VehicleKind, x: Float, z: Float, yaw: Float) {
            val y = getWalkableHeight(x, z)
            list.add(Vehicle(id, kind, x, y, z, yaw))
        }
        // Valley Jeep near Mahadev approach
        addVeh(1, VehicleKind.JEEP, 18f, -24f, 0.3f)
        // Royal Bike in Patan Ridge
        addVeh(2, VehicleKind.BIKE, -58f, -22f, 1.1f)
        // Tempo near Pokhara Crossing
        addVeh(3, VehicleKind.TEMPO, -24f, 56f, -0.5f)
        // Jeep in Gorkha Hollow
        addVeh(4, VehicleKind.JEEP, 58f, -28f, -1.2f)
        // Bike overlooking east terrace
        addVeh(5, VehicleKind.BIKE, 46f, 44f, 2.1f)
        // Jeep near west bridge south approach
        addVeh(6, VehicleKind.JEEP, -22f, 24f, 0.0f)
        return list
    }

    fun getVertexColorForTerrain(x: Float, y: Float, z: Float, slopeY: Float): FloatArray {
        val dTemple = hypot(x - (TEMPLE_X - 5f), z - (TEMPLE_Z - 4f))
        if (dTemple < 24f) {
            // Warm carved stone temple courtyard flagstones
            val tile = if (((x.toInt() + z.toInt()) and 2) == 0) 0.05f else 0f
            return floatArrayOf(0.58f + tile, 0.50f + tile, 0.42f + tile)
        }
        // Riverbed sand & pebbles
        if (y < WATER_LEVEL + 0.3f) {
            return floatArrayOf(0.46f, 0.43f, 0.35f)
        }
        if (y < WATER_LEVEL + 1.3f) {
            return floatArrayOf(0.56f, 0.51f, 0.38f)
        }
        // High Himalayan snow caps
        if (y > 32f && slopeY > 0.48f) {
            return floatArrayOf(0.93f, 0.96f, 0.99f)
        }
        if (y > 22f) {
            val snowBlend = ((y - 22f) / 14f).coerceIn(0f, 1f) * (slopeY * 1.15f).coerceIn(0f, 1f)
            val rx = lerp(0.44f, 0.92f, snowBlend)
            val gy = lerp(0.46f, 0.95f, snowBlend)
            val bz = lerp(0.50f, 0.99f, snowBlend)
            return floatArrayOf(rx, gy, bz)
        }
        // Steep slate rock cliffs
        if (slopeY < 0.72f) {
            return floatArrayOf(0.43f, 0.41f, 0.40f)
        }
        // Terraced emerald & golden rice paddies
        if (isOnTerrace(x, z)) {
            val band = ((floor(y / 1.4f)).toInt() and 1) == 0
            return if (band) {
                floatArrayOf(0.32f, 0.58f, 0.22f)
            } else {
                floatArrayOf(0.52f, 0.66f, 0.24f)
            }
        }
        // Village beaten earth
        if (villages.any { hypot(x - it.centerX, z - it.centerZ) < it.radius * 0.7f }) {
            return floatArrayOf(0.52f, 0.45f, 0.34f)
        }
        // Lush alpine meadows
        val patch = (sin(x * 0.08f) * cos(z * 0.07f)) * 0.06f
        return floatArrayOf(0.24f + patch * 0.5f, 0.48f + patch, 0.22f + patch * 0.3f)
    }

    private fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t

    private fun smoothstep(edge0: Float, edge1: Float, x: Float): Float {
        val t = ((x - edge0) / (edge1 - edge0)).coerceIn(0f, 1f)
        return t * t * (3f - 2f * t)
    }
}
