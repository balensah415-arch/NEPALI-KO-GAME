package com.example.game

import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Interleaved vertex layout: [x, y, z, nx, ny, nz, r, g, b] = 9 floats per vertex.
 */
class MeshData(val buffer: FloatBuffer, val vertexCount: Int)

class MeshBuilder {
    private var data = FloatArray(1024 * 9)
    private var count = 0 // vertex count

    private fun ensureCapacity(extraVerts: Int) {
        val needed = (count + extraVerts) * 9
        if (needed > data.size) {
            var newSize = data.size * 2
            while (newSize < needed) newSize *= 2
            data = data.copyOf(newSize)
        }
    }

    fun addVertex(x: Float, y: Float, z: Float, nx: Float, ny: Float, nz: Float, r: Float, g: Float, b: Float) {
        ensureCapacity(1)
        val o = count * 9
        data[o] = x; data[o + 1] = y; data[o + 2] = z
        data[o + 3] = nx; data[o + 4] = ny; data[o + 5] = nz
        data[o + 6] = r; data[o + 7] = g; data[o + 8] = b
        count++
    }

    fun addTri(
        x1: Float, y1: Float, z1: Float,
        x2: Float, y2: Float, z2: Float,
        x3: Float, y3: Float, z3: Float,
        r: Float, g: Float, b: Float,
    ) {
        val ux = x2 - x1; val uy = y2 - y1; val uz = z2 - z1
        val vx = x3 - x1; val vy = y3 - y1; val vz = z3 - z1
        var nx = uy * vz - uz * vy
        var ny = uz * vx - ux * vz
        var nz = ux * vy - uy * vx
        val len = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(0.0001f)
        nx /= len; ny /= len; nz /= len
        addVertex(x1, y1, z1, nx, ny, nz, r, g, b)
        addVertex(x2, y2, z2, nx, ny, nz, r, g, b)
        addVertex(x3, y3, z3, nx, ny, nz, r, g, b)
    }

    fun addQuad(
        x1: Float, y1: Float, z1: Float,
        x2: Float, y2: Float, z2: Float,
        x3: Float, y3: Float, z3: Float,
        x4: Float, y4: Float, z4: Float,
        r: Float, g: Float, b: Float,
    ) {
        addTri(x1, y1, z1, x2, y2, z2, x3, y3, z3, r, g, b)
        addTri(x1, y1, z1, x3, y3, z3, x4, y4, z4, r, g, b)
    }

    fun addBox(cx: Float, cy: Float, cz: Float, sx: Float, sy: Float, sz: Float, hex: Int) {
        val r = ((hex shr 16) and 0xFF) / 255f
        val g = ((hex shr 8) and 0xFF) / 255f
        val b = (hex and 0xFF) / 255f
        val hx = sx * 0.5f; val hy = sy * 0.5f; val hz = sz * 0.5f
        val x0 = cx - hx; val x1 = cx + hx
        val y0 = cy - hy; val y1 = cy + hy
        val z0 = cz - hz; val z1 = cz + hz
        // Front (+Z)
        addQuad(x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, r, g, b)
        // Back (-Z)
        addQuad(x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, r, g, b)
        // Left (-X)
        addQuad(x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, r, g, b)
        // Right (+X)
        addQuad(x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, r, g, b)
        // Top (+Y)
        addQuad(x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0, r, g, b)
        // Bottom (-Y)
        addQuad(x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, r, g, b)
    }

    fun addRotatedBox(
        cx: Float, cy: Float, cz: Float,
        sx: Float, sy: Float, sz: Float,
        yaw: Float, hex: Int,
    ) {
        val c = cos(yaw); val s = sin(yaw)
        val r = ((hex shr 16) and 0xFF) / 255f
        val g = ((hex shr 8) and 0xFF) / 255f
        val b = (hex and 0xFF) / 255f
        val hx = sx * 0.5f; val hy = sy * 0.5f; val hz = sz * 0.5f

        fun tx(lx: Float, lz: Float) = cx + lx * c + lz * s
        fun tz(lx: Float, lz: Float) = cz - lx * s + lz * c

        val p000 = floatArrayOf(tx(-hx, -hz), cy - hy, tz(-hx, -hz))
        val p100 = floatArrayOf(tx(hx, -hz), cy - hy, tz(hx, -hz))
        val p101 = floatArrayOf(tx(hx, hz), cy - hy, tz(hx, hz))
        val p001 = floatArrayOf(tx(-hx, hz), cy - hy, tz(-hx, hz))
        val p010 = floatArrayOf(tx(-hx, -hz), cy + hy, tz(-hx, -hz))
        val p110 = floatArrayOf(tx(hx, -hz), cy + hy, tz(hx, -hz))
        val p111 = floatArrayOf(tx(hx, hz), cy + hy, tz(hx, hz))
        val p011 = floatArrayOf(tx(-hx, hz), cy + hy, tz(-hx, hz))

        addQuad(p001[0], p001[1], p001[2], p101[0], p101[1], p101[2], p111[0], p111[1], p111[2], p011[0], p011[1], p011[2], r, g, b)
        addQuad(p100[0], p100[1], p100[2], p000[0], p000[1], p000[2], p010[0], p010[1], p010[2], p110[0], p110[1], p110[2], r, g, b)
        addQuad(p000[0], p000[1], p000[2], p001[0], p001[1], p001[2], p011[0], p011[1], p011[2], p010[0], p010[1], p010[2], r, g, b)
        addQuad(p101[0], p101[1], p101[2], p100[0], p100[1], p100[2], p110[0], p110[1], p110[2], p111[0], p111[1], p111[2], r, g, b)
        addQuad(p011[0], p011[1], p011[2], p111[0], p111[1], p111[2], p110[0], p110[1], p110[2], p010[0], p010[1], p010[2], r, g, b)
    }

    fun addPyramid(cx: Float, baseY: Float, cz: Float, sx: Float, sz: Float, height: Float, yaw: Float, hex: Int) {
        val c = cos(yaw); val s = sin(yaw)
        val r = ((hex shr 16) and 0xFF) / 255f
        val g = ((hex shr 8) and 0xFF) / 255f
        val b = (hex and 0xFF) / 255f
        val hx = sx * 0.5f; val hz = sz * 0.5f
        fun tx(lx: Float, lz: Float) = cx + lx * c + lz * s
        fun tz(lx: Float, lz: Float) = cz - lx * s + lz * c
        val topY = baseY + height
        val p0 = floatArrayOf(tx(-hx, hz), baseY, tz(-hx, hz))
        val p1 = floatArrayOf(tx(hx, hz), baseY, tz(hx, hz))
        val p2 = floatArrayOf(tx(hx, -hz), baseY, tz(hx, -hz))
        val p3 = floatArrayOf(tx(-hx, -hz), baseY, tz(-hx, -hz))
        addTri(p0[0], p0[1], p0[2], p1[0], p1[1], p1[2], cx, topY, cz, r, g, b)
        addTri(p1[0], p1[1], p1[2], p2[0], p2[1], p2[2], cx, topY, cz, r, g, b)
        addTri(p2[0], p2[1], p2[2], p3[0], p3[1], p3[2], cx, topY, cz, r, g, b)
        addTri(p3[0], p3[1], p3[2], p0[0], p0[1], p0[2], cx, topY, cz, r, g, b)
    }

    fun addCylinder(
        cx: Float, baseY: Float, cz: Float,
        radiusBottom: Float, radiusTop: Float, height: Float,
        segments: Int, hex: Int, capTop: Boolean = true,
    ) {
        val r = ((hex shr 16) and 0xFF) / 255f
        val g = ((hex shr 8) and 0xFF) / 255f
        val b = (hex and 0xFF) / 255f
        val topY = baseY + height
        for (i in 0 until segments) {
            val a0 = (i.toFloat() / segments) * (2f * PI.toFloat())
            val a1 = ((i + 1).toFloat() / segments) * (2f * PI.toFloat())
            val x0b = cx + cos(a0) * radiusBottom
            val z0b = cz + sin(a0) * radiusBottom
            val x1b = cx + cos(a1) * radiusBottom
            val z1b = cz + sin(a1) * radiusBottom
            val x0t = cx + cos(a0) * radiusTop
            val z0t = cz + sin(a0) * radiusTop
            val x1t = cx + cos(a1) * radiusTop
            val z1t = cz + sin(a1) * radiusTop
            addQuad(x0b, baseY, z0b, x1b, baseY, z1b, x1t, topY, z1t, x0t, topY, z0t, r, g, b)
            if (capTop && radiusTop > 0.01f) {
                addTri(cx, topY, cz, x0t, topY, z0t, x1t, topY, z1t, r, g, b)
            }
        }
    }

    fun addSphere(cx: Float, cy: Float, cz: Float, radius: Float, rings: Int, sectors: Int, hex: Int) {
        val r = ((hex shr 16) and 0xFF) / 255f
        val g = ((hex shr 8) and 0xFF) / 255f
        val b = (hex and 0xFF) / 255f
        for (i in 0 until rings) {
            val phi0 = (i.toFloat() / rings) * PI.toFloat()
            val phi1 = ((i + 1).toFloat() / rings) * PI.toFloat()
            val y0 = cy + cos(phi0) * radius
            val r0 = sin(phi0) * radius
            val y1 = cy + cos(phi1) * radius
            val r1 = sin(phi1) * radius
            for (j in 0 until sectors) {
                val th0 = (j.toFloat() / sectors) * 2f * PI.toFloat()
                val th1 = ((j + 1).toFloat() / sectors) * 2f * PI.toFloat()
                val x00 = cx + cos(th0) * r0; val z00 = cz + sin(th0) * r0
                val x10 = cx + cos(th1) * r0; val z10 = cz + sin(th1) * r0
                val x11 = cx + cos(th1) * r1; val z11 = cz + sin(th1) * r1
                val x01 = cx + cos(th0) * r1; val z01 = cz + sin(th0) * r1
                addQuad(x00, y0, z00, x01, y1, z01, x11, y1, z11, x10, y0, z10, r, g, b)
            }
        }
    }

    fun addPrayerFlags(x1: Float, y1: Float, z1: Float, x2: Float, y2: Float, z2: Float, sag: Float, flagCount: Int) {
        val colors = intArrayOf(0xFF1D4ED8.toInt(), 0xFFFFFFFF.toInt(), 0xFFDC2626.toInt(), 0xFF16A34A.toInt(), 0xFFFACC15.toInt())
        val dx = x2 - x1; val dz = z2 - z1
        val len = hypot(dx, dz).coerceAtLeast(0.1f)
        val stepX = dx / flagCount; val stepZ = dz / flagCount
        for (i in 0 until flagCount) {
            val t0 = i.toFloat() / flagCount
            val t1 = (i + 0.72f) / flagCount
            val px0 = x1 + stepX * i
            val pz0 = z1 + stepZ * i
            val py0 = y1 + (y2 - y1) * t0 - sin(t0 * PI.toFloat()) * sag
            val px1 = x1 + dx * t1
            val pz1 = z1 + dz * t1
            val py1 = y1 + (y2 - y1) * t1 - sin(t1 * PI.toFloat()) * sag
            val hex = colors[i % colors.size]
            val r = ((hex shr 16) and 0xFF) / 255f
            val g = ((hex shr 8) and 0xFF) / 255f
            val b = (hex and 0xFF) / 255f
            val drop = (len / flagCount).coerceIn(0.45f, 1.05f)
            addTri(px0, py0, pz0, px1, py1, pz1, (px0 + px1) * 0.5f, (py0 + py1) * 0.5f - drop, (pz0 + pz1) * 0.5f, r, g, b)
            // Backface so prayer flags show from every angle
            addTri(px1, py1, pz1, px0, py0, pz0, (px0 + px1) * 0.5f, (py0 + py1) * 0.5f - drop, (pz0 + pz1) * 0.5f, r, g, b)
        }
    }

    fun build(): MeshData {
        val bb = ByteBuffer.allocateDirect(count * 9 * 4)
        bb.order(ByteOrder.nativeOrder())
        val fb = bb.asFloatBuffer()
        fb.put(data, 0, count * 9)
        fb.position(0)
        return MeshData(fb, count)
    }
}

object NepalGeometry {

    fun buildTerrainMesh(stepScale: Int): MeshData {
        val mb = MeshBuilder()
        val cell = 6f * stepScale.coerceIn(1, 3)
        val half = NepalWorld.WORLD_HALF
        val steps = ((half * 2f) / cell).toInt()
        for (iz in 0 until steps) {
            val z0 = -half + iz * cell
            val z1 = z0 + cell
            for (ix in 0 until steps) {
                val x0 = -half + ix * cell
                val x1 = x0 + cell
                val h00 = NepalWorld.getGroundHeight(x0, z0)
                val h10 = NepalWorld.getGroundHeight(x1, z0)
                val h11 = NepalWorld.getGroundHeight(x1, z1)
                val h01 = NepalWorld.getGroundHeight(x0, z1)
                val cx = (x0 + x1) * 0.5f
                val cz = (z0 + z1) * 0.5f
                val cy = (h00 + h10 + h11 + h01) * 0.25f
                val n = NepalWorld.getNormal(cx, cz)
                val col = NepalWorld.getVertexColorForTerrain(cx, cy, cz, n[1])

                // Triangle 1
                mb.addVertex(x0, h00, z0, n[0], n[1], n[2], col[0], col[1], col[2])
                mb.addVertex(x0, h01, z1, n[0], n[1], n[2], col[0], col[1], col[2])
                mb.addVertex(x1, h11, z1, n[0], n[1], n[2], col[0], col[1], col[2])
                // Triangle 2
                mb.addVertex(x0, h00, z0, n[0], n[1], n[2], col[0], col[1], col[2])
                mb.addVertex(x1, h11, z1, n[0], n[1], n[2], col[0], col[1], col[2])
                mb.addVertex(x1, h10, z0, n[0], n[1], n[2], col[0], col[1], col[2])
            }
        }
        return mb.build()
    }

    fun buildStaticLandmarksMesh(): MeshData {
        val mb = MeshBuilder()
        buildMahadevTemple(mb)
        buildGiantShivaStatue(mb)
        buildSuspensionBridges(mb)
        buildVillages(mb)
        buildForests(mb)
        return mb.build()
    }

    private fun buildMahadevTemple(mb: MeshBuilder) {
        val tx = NepalWorld.TEMPLE_X
        val tz = NepalWorld.TEMPLE_Z
        val baseY = NepalWorld.TEMPLE_PLATEAU_Y

        // 2-tier carved stone plinth steps
        mb.addBox(tx, baseY + 0.5f, tz, 15.6f, 1.0f, 15.6f, 0xFF8E8275.toInt())
        mb.addBox(tx, baseY + 1.35f, tz, 12.6f, 0.7f, 12.6f, 0xFFA29587.toInt())
        // Entry stairway on south side facing the altar
        mb.addBox(tx, baseY + 0.55f, tz + 8.5f, 4.2f, 0.9f, 2.0f, 0xFF9E9284.toInt())

        // Main brick-red pagoda sanctuary walls (Newari architecture)
        mb.addBox(tx, baseY + 4.4f, tz, 9.2f, 5.4f, 9.2f, 0xFF9E2B25.toInt())
        // Dark carved wooden door frames
        mb.addBox(tx, baseY + 3.2f, tz + 4.65f, 2.2f, 3.0f, 0.25f, 0xFF3E2723.toInt())
        mb.addBox(tx, baseY + 3.2f, tz - 4.65f, 2.2f, 3.0f, 0.25f, 0xFF3E2723.toInt())
        mb.addBox(tx + 4.65f, baseY + 3.2f, tz, 0.25f, 3.0f, 2.2f, 0xFF3E2723.toInt())
        mb.addBox(tx - 4.65f, baseY + 3.2f, tz, 0.25f, 3.0f, 2.2f, 0xFF3E2723.toInt())

        // Tier 1 golden-bronze pagoda roof
        mb.addPyramid(tx, baseY + 6.9f, tz, 14.2f, 14.2f, 2.5f, 0f, 0xFFB86B22.toInt())
        // Tier 2 sanctuary + roof
        mb.addBox(tx, baseY + 10.2f, tz, 6.2f, 3.4f, 6.2f, 0xFF8C241E.toInt())
        mb.addPyramid(tx, baseY + 11.7f, tz, 10.8f, 10.8f, 2.2f, 0f, 0xFFCD853F.toInt())
        // Tier 3 upper shrine + gleaming gilded roof
        mb.addBox(tx, baseY + 14.4f, tz, 3.8f, 2.6f, 3.8f, 0xFF7D201A.toInt())
        mb.addPyramid(tx, baseY + 15.5f, tz, 7.2f, 7.2f, 2.3f, 0f, 0xFFFFB703.toInt())
        // Sacred Gajur spire (golden pinnacle)
        mb.addCylinder(tx, baseY + 17.5f, tz, 0.7f, 0.14f, 3.4f, 8, 0xFFFFD166.toInt())
        mb.addSphere(tx, baseY + 18.6f, tz, 0.55f, 5, 8, 0xFFFFDF73.toInt())

        // Corner brass diya lamps & pillar torches
        val corners = listOf(-6.8f to 6.8f, 6.8f to 6.8f, -6.8f to -6.8f, 6.8f to -6.8f)
        for ((ox, oz) in corners) {
            mb.addCylinder(tx + ox, baseY + 1.0f, tz + oz, 0.35f, 0.25f, 2.6f, 6, 0xFF6B5B4E.toInt())
            mb.addSphere(tx + ox, baseY + 3.85f, tz + oz, 0.42f, 4, 6, 0xFFFF9F1C.toInt())
        }

        // Sacred Recall Altar ring in front of the temple
        val ax = NepalWorld.ALTAR_X
        val az = NepalWorld.ALTAR_Z
        val ay = NepalWorld.getGroundHeight(ax, az)
        mb.addCylinder(ax, ay, az, 3.8f, 3.4f, 0.65f, 12, 0xFF9C8973.toInt())
        mb.addCylinder(ax, ay + 0.65f, az, 2.2f, 2.0f, 0.35f, 12, 0xFFFFB703.toInt())
        // Sacred Shiva Linga on altar
        mb.addCylinder(ax, ay + 1.0f, az, 0.55f, 0.50f, 1.15f, 10, 0xFF2B303A.toInt())
        mb.addSphere(ax, ay + 2.15f, az, 0.50f, 5, 8, 0xFF2B303A.toInt())

        // Prayer flag lines radiating from the Mahadev Temple across the courtyard
        mb.addPrayerFlags(tx, baseY + 12.2f, tz, NepalWorld.SHIVA_X + 2f, NepalWorld.SHIVA_BASE_Y + 9.5f, NepalWorld.SHIVA_Z + 2f, 2.2f, 14)
        mb.addPrayerFlags(tx + 5f, baseY + 8.5f, tz + 5f, ax + 5f, ay + 4.8f, az + 2f, 1.6f, 12)
        mb.addPrayerFlags(tx - 5f, baseY + 8.5f, tz + 5f, ax - 6f, ay + 4.8f, az + 2f, 1.6f, 12)
    }

    private fun buildGiantShivaStatue(mb: MeshBuilder) {
        val sx = NepalWorld.SHIVA_X
        val sz = NepalWorld.SHIVA_Z
        val by = NepalWorld.SHIVA_BASE_Y

        // Stone cliff base & sacred golden lotus pedestal
        mb.addCylinder(sx, by - 0.8f, sz, 7.6f, 6.8f, 3.2f, 12, 0xFF5D6673.toInt())
        mb.addCylinder(sx, by + 2.4f, sz, 6.2f, 5.2f, 1.4f, 12, 0xFF9E6B52.toInt())
        // Lotus petal rim
        for (i in 0 until 12) {
            val a = (i.toFloat() / 12f) * (2f * PI.toFloat())
            val px = sx + cos(a) * 5.6f
            val pz = sz + sin(a) * 5.6f
            mb.addPyramid(px, by + 2.7f, pz, 2.1f, 1.8f, 2.0f, -a, 0xFFE9A84C.toInt())
        }

        val shivaBlue = 0xFF5F89B8.toInt()
        val shivaDark = 0xFF3E618C.toInt()
        val gold = 0xFFFFC107.toInt()
        val tigerWrap = 0xFFCC7722.toInt()

        // Crossed meditative legs (Padmasana)
        mb.addBox(sx, by + 5.1f, sz + 0.5f, 9.6f, 2.6f, 5.2f, tigerWrap)
        mb.addCylinder(sx - 3.0f, by + 4.6f, sz + 2.2f, 1.65f, 1.4f, 2.0f, 8, shivaBlue)
        mb.addCylinder(sx + 3.0f, by + 4.6f, sz + 2.2f, 1.65f, 1.4f, 2.0f, 8, shivaBlue)

        // Heroic seated torso
        mb.addCylinder(sx, by + 6.3f, sz, 3.3f, 4.3f, 7.6f, 10, shivaBlue)
        // Broad shoulders
        mb.addBox(sx, by + 13.0f, sz, 9.6f, 2.8f, 3.8f, shivaBlue)
        // Rudraksha garland & serpent necklace accent
        mb.addCylinder(sx, by + 12.1f, sz + 0.6f, 2.8f, 3.2f, 1.0f, 10, 0xFF6D4C41.toInt())

        // Arms in calm meditation pose + blessing gesture
        mb.addBox(sx - 4.9f, by + 9.6f, sz + 0.8f, 1.9f, 5.8f, 1.9f, shivaBlue)
        mb.addBox(sx + 4.9f, by + 9.6f, sz + 0.8f, 1.9f, 5.8f, 1.9f, shivaBlue)
        mb.addBox(sx - 3.8f, by + 7.2f, sz + 2.8f, 2.0f, 1.6f, 3.8f, shivaBlue)
        mb.addBox(sx + 3.8f, by + 7.2f, sz + 2.8f, 2.0f, 1.6f, 3.8f, shivaBlue)

        // Neck & Serene Head
        mb.addCylinder(sx, by + 14.3f, sz, 1.45f, 1.35f, 1.8f, 8, shivaDark)
        mb.addSphere(sx, by + 18.0f, sz + 0.2f, 2.65f, 7, 10, shivaBlue)

        // Sacred Jata (topknot bun) + glowing Crescent Moon
        mb.addCylinder(sx, by + 20.1f, sz - 0.1f, 2.0f, 1.4f, 2.6f, 8, 0xFF233042.toInt())
        mb.addSphere(sx, by + 22.7f, sz - 0.1f, 1.45f, 5, 8, 0xFF233042.toInt())
        // Crescent Moon emblem
        mb.addBox(sx + 1.55f, by + 21.8f, sz + 1.1f, 1.1f, 1.2f, 0.45f, 0xFFF8FAFC.toInt())
        // Golden third-eye tilak
        mb.addBox(sx, by + 18.6f, sz + 2.8f, 0.35f, 0.85f, 0.2f, 0xFFFFB703.toInt())

        // Radiant Golden Halo Ring behind Shiva's head (12 glowing wedges)
        for (i in 0 until 16) {
            val a = (i.toFloat() / 16f) * (2f * PI.toFloat())
            val hx = sx + cos(a) * 5.8f
            val hy = by + 18.4f + sin(a) * 5.8f
            mb.addBox(hx, hy, sz - 2.3f, 0.9f, 0.9f, 0.4f, 0xFFFFD166.toInt())
        }

        // Colossal Golden Trishul (Trident) & Damaru drum standing beside Shiva
        val tx = sx + 6.9f
        val tz = sz + 1.6f
        mb.addCylinder(tx, by + 3.6f, tz, 0.34f, 0.28f, 21.5f, 8, gold)
        // Center spear tip
        mb.addPyramid(tx, by + 24.8f, tz, 1.0f, 0.6f, 3.8f, 0f, gold)
        // Left & right trident prongs
        mb.addBox(tx - 1.55f, by + 23.0f, tz, 3.1f, 0.55f, 0.55f, gold)
        mb.addBox(tx + 1.55f, by + 23.0f, tz, 3.1f, 0.55f, 0.55f, gold)
        mb.addPyramid(tx - 2.2f, by + 23.2f, tz, 0.85f, 0.55f, 3.6f, 0f, gold)
        mb.addPyramid(tx + 2.2f, by + 23.2f, tz, 0.85f, 0.55f, 3.6f, 0f, gold)
        // Damaru hourglass drum
        mb.addCylinder(tx - 0.95f, by + 19.6f, tz, 0.7f, 0.25f, 0.9f, 6, 0xFFBC6C25.toInt())
        mb.addCylinder(tx + 0.95f, by + 19.6f, tz, 0.7f, 0.25f, 0.9f, 6, 0xFFBC6C25.toInt())
    }

    private fun buildSuspensionBridges(mb: MeshBuilder) {
        for (b in NepalWorld.bridges) {
            val minZ = minOf(b.startZ, b.endZ)
            val maxZ = maxOf(b.startZ, b.endZ)
            val span = maxZ - minZ
            val segments = 16
            val plankLen = span / segments

            // Deck planks along catenary sag
            for (i in 0 until segments) {
                val t = (i + 0.5f) / segments
                val z = minZ + t * span
                val sag = sin(t * PI.toFloat()) * 0.55f
                val y = b.deckY - sag
                val plankColor = if (i % 2 == 0) 0xFF7F5539.toInt() else 0xFF6B462D.toInt()
                mb.addBox(b.centerX, y - 0.14f, z, b.width, 0.28f, plankLen * 0.94f, plankColor)
                // Side wire mesh railings
                mb.addBox(b.centerX - b.width * 0.5f, y + 0.65f, z, 0.14f, 1.3f, plankLen, 0xFF475569.toInt())
                mb.addBox(b.centerX + b.width * 0.5f, y + 0.65f, z, 0.14f, 1.3f, plankLen, 0xFF475569.toInt())
            }

            // Tall steel suspension towers at both riverbanks
            for (tz in listOf(minZ, maxZ)) {
                val gY = NepalWorld.getGroundHeight(b.centerX, tz)
                val topY = b.deckY + 6.8f
                val towerH = (topY - gY).coerceAtLeast(6.5f)
                mb.addBox(b.centerX - b.width * 0.55f, gY + towerH * 0.5f, tz, 0.85f, towerH, 0.85f, 0xFF334155.toInt())
                mb.addBox(b.centerX + b.width * 0.55f, gY + towerH * 0.5f, tz, 0.85f, towerH, 0.85f, 0xFF334155.toInt())
                mb.addBox(b.centerX, topY - 0.35f, tz, b.width * 1.3f, 0.7f, 0.9f, 0xFFDC143C.toInt())
            }

            // Colorful prayer flags draped along BOTH sides of the suspension bridge!
            mb.addPrayerFlags(
                b.centerX - b.width * 0.55f, b.deckY + 6.2f, minZ,
                b.centerX - b.width * 0.55f, b.deckY + 6.2f, maxZ,
                3.9f, 18,
            )
            mb.addPrayerFlags(
                b.centerX + b.width * 0.55f, b.deckY + 6.2f, minZ,
                b.centerX + b.width * 0.55f, b.deckY + 6.2f, maxZ,
                3.9f, 18,
            )
        }
    }

    private fun buildVillages(mb: MeshBuilder) {
        for (h in NepalWorld.houses) {
            // Traditional stone ground floor + warm ochre mud-brick upper floor
            mb.addRotatedBox(h.x, h.y + h.h * 0.35f, h.z, h.w, h.h * 0.7f, h.d, h.yaw, 0xFF8C8275.toInt())
            mb.addRotatedBox(h.x, h.y + h.h * 0.82f, h.z, h.w * 0.96f, h.h * 0.4f, h.d * 0.96f, h.yaw, 0xFFD9C5A3.toInt())
            // Timber doorway / window trim
            mb.addRotatedBox(h.x, h.y + h.h * 0.52f, h.z, h.w * 1.03f, 0.32f, h.d * 1.03f, h.yaw, 0xFF4A2E1B.toInt())
            // Pitched slate or terracotta Nepali roof
            mb.addPyramid(h.x, h.y + h.h, h.z, h.w + 1.3f, h.d + 1.3f, 2.3f, h.yaw, h.roofColor)
        }
    }

    private fun buildForests(mb: MeshBuilder) {
        for (t in NepalWorld.trees) {
            val s = t.scale
            // Bark trunk
            mb.addCylinder(t.x, t.y, t.z, 0.42f * s, 0.25f * s, 3.2f * s, 5, 0xFF5C4033.toInt(), capTop = false)
            if (t.isRhododendron) {
                // Nepal's national flower — Lali Gurans (crimson rhododendron tree!)
                mb.addSphere(t.x, t.y + 4.3f * s, t.z, 2.15f * s, 4, 6, 0xFF2D5A27.toInt())
                mb.addSphere(t.x + 0.8f * s, t.y + 5.0f * s, t.z + 0.5f * s, 1.0f * s, 3, 5, 0xFFDC143C.toInt())
                mb.addSphere(t.x - 0.7f * s, t.y + 4.7f * s, t.z - 0.6f * s, 0.95f * s, 3, 5, 0xFFE63946.toInt())
                mb.addSphere(t.x, t.y + 5.6f * s, t.z, 0.85f * s, 3, 5, 0xFFFF4D6D.toInt())
            } else {
                // Layered Himalayan Deodar Pine
                mb.addCylinder(t.x, t.y + 2.4f * s, t.z, 2.5f * s, 0.1f, 3.6f * s, 6, 0xFF1F4E35.toInt(), capTop = false)
                mb.addCylinder(t.x, t.y + 4.4f * s, t.z, 2.0f * s, 0.1f, 3.4f * s, 6, 0xFF2A6242.toInt(), capTop = false)
                mb.addCylinder(t.x, t.y + 6.3f * s, t.z, 1.35f * s, 0.08f, 2.9f * s, 5, 0xFF33734E.toInt(), capTop = false)
            }
        }
    }

    fun buildUnitCube(): MeshData {
        val mb = MeshBuilder()
        mb.addBox(0f, 0f, 0f, 1f, 1f, 1f, 0xFFFFFFFF.toInt())
        return mb.build()
    }

    fun buildWaterPlane(): MeshData {
        val mb = MeshBuilder()
        val y = NepalWorld.WATER_LEVEL
        val half = NepalWorld.WORLD_HALF
        mb.addQuad(-half, y, -half, -half, y, half, half, y, half, half, y, -half, 0.14f, 0.56f, 0.72f)
        return mb.build()
    }

    fun buildStormWallMesh(): MeshData {
        val mb = MeshBuilder()
        val segs = 40
        val h = 95f
        for (i in 0 until segs) {
            val a0 = (i.toFloat() / segs) * 2f * PI.toFloat()
            val a1 = ((i + 1).toFloat() / segs) * 2f * PI.toFloat()
            val x0 = cos(a0); val z0 = sin(a0)
            val x1 = cos(a1); val z1 = sin(a1)
            // Outer & inner wall so visible from both inside and outside zone
            mb.addQuad(x0, -8f, z0, x1, -8f, z1, x1, h, z1, x0, h, z0, 0.98f, 0.32f, 0.12f)
            mb.addQuad(x1, -8f, z1, x0, -8f, z0, x0, h, z0, x1, h, z1, 0.98f, 0.32f, 0.12f)
        }
        return mb.build()
    }

    fun buildRecallBeamMesh(): MeshData {
        val mb = MeshBuilder()
        val segs = 16
        val h = 65f
        for (i in 0 until segs) {
            val a0 = (i.toFloat() / segs) * 2f * PI.toFloat()
            val a1 = ((i + 1).toFloat() / segs) * 2f * PI.toFloat()
            val x0 = cos(a0) * 1.6f; val z0 = sin(a0) * 1.6f
            val x1 = cos(a1) * 1.6f; val z1 = sin(a1) * 1.6f
            mb.addQuad(x0, 0f, z0, x1, 0f, z1, x1, h, z1, x0, h, z0, 1.0f, 0.78f, 0.18f)
            mb.addQuad(x1, 0f, z1, x0, 0f, z0, x0, h, z0, x1, h, z1, 1.0f, 0.78f, 0.18f)
        }
        return mb.build()
    }

    fun buildPlaneMesh(): MeshData {
        val mb = MeshBuilder()
        // Fuselage (military Himalayan transport)
        mb.addBox(0f, 0f, 0f, 3.6f, 3.2f, 16.5f, 0xFF4B5563.toInt())
        mb.addBox(0f, 0.5f, 9.2f, 2.8f, 2.1f, 3.2f, 0xFF6B7280.toInt())
        // High wing
        mb.addBox(0f, 1.55f, 0.8f, 24.5f, 0.5f, 4.0f, 0xFF374151.toInt())
        // Nepal Crimson stripes on wingtips
        mb.addBox(-11.2f, 1.6f, 0.8f, 2.2f, 0.54f, 4.04f, 0xFFDC143C.toInt())
        mb.addBox(11.2f, 1.6f, 0.8f, 2.2f, 0.54f, 4.04f, 0xFFDC143C.toInt())
        // Tail stabilizer & vertical fin
        mb.addBox(0f, 1.1f, -7.2f, 9.2f, 0.45f, 2.5f, 0xFF4B5563.toInt())
        mb.addBox(0f, 3.2f, -7.2f, 0.55f, 4.6f, 3.4f, 0xFFDC143C.toInt())
        // 4 Engine nacelles
        for (ex in floatArrayOf(-7.2f, -3.8f, 3.8f, 7.2f)) {
            mb.addCylinder(ex, 0.75f, 2.3f, 0.65f, 0.65f, 2.2f, 8, 0xFF1F2937.toInt())
            mb.addBox(ex, 1.1f, 3.45f, 2.8f, 0.25f, 0.14f, 0xFFFFB703.toInt())
        }
        return mb.build()
    }

    fun buildParachuteMesh(): MeshData {
        val mb = MeshBuilder()
        // Iconic Nepali Crimson-Blue-Gold arched canopy
        val panels = 7
        for (i in 0 until panels) {
            val t0 = (i.toFloat() / panels) - 0.5f
            val t1 = ((i + 1).toFloat() / panels) - 0.5f
            val x0 = t0 * 6.0f; val x1 = t1 * 6.0f
            val y0 = 3.6f - t0 * t0 * 2.4f
            val y1 = 3.6f - t1 * t1 * 2.4f
            val col = when (i % 3) {
                0 -> 0xFFDC143C.toInt()
                1 -> 0xFF1D4ED8.toInt()
                else -> 0xFFFFB703.toInt()
            }
            val r = ((col shr 16) and 0xFF) / 255f
            val g = ((col shr 8) and 0xFF) / 255f
            val b = (col and 0xFF) / 255f
            mb.addQuad(x0, y0, -1.5f, x1, y1, -1.5f, x1, y1, 1.5f, x0, y0, 1.5f, r, g, b)
            mb.addQuad(x1, y1, 1.5f, x0, y0, 1.5f, x0, y0, -1.5f, x1, y1, -1.5f, r, g, b)
        }
        return mb.build()
    }

    fun buildVehicleMesh(kind: VehicleKind): MeshData {
        val mb = MeshBuilder()
        val body = kind.bodyColor.toInt()
        when (kind) {
            VehicleKind.JEEP -> {
                mb.addBox(0f, 0.8f, 0f, 2.2f, 0.95f, 4.1f, body)
                mb.addBox(0f, 1.58f, -0.35f, 1.95f, 0.72f, 2.2f, 0xFF2D3748.toInt())
                mb.addBox(0f, 1.95f, -0.35f, 2.02f, 0.14f, 2.3f, 0xFF3A4A30.toInt())
                // Headlights
                mb.addBox(-0.7f, 0.95f, 2.06f, 0.36f, 0.25f, 0.12f, 0xFFFFF3B0.toInt())
                mb.addBox(0.7f, 0.95f, 2.06f, 0.36f, 0.25f, 0.12f, 0xFFFFF3B0.toInt())
                // 4 Wheels
                for (wx in floatArrayOf(-1.12f, 1.12f)) {
                    for (wz in floatArrayOf(-1.35f, 1.35f)) {
                        mb.addBox(wx, 0.42f, wz, 0.42f, 0.84f, 0.84f, 0xFF14181F.toInt())
                    }
                }
            }
            VehicleKind.BIKE -> {
                mb.addBox(0f, 0.72f, 0f, 0.48f, 0.45f, 1.9f, body)
                mb.addBox(0f, 1.05f, 0.55f, 0.95f, 0.15f, 0.15f, 0xFFD1D5DB.toInt())
                mb.addBox(0f, 0.95f, 0.82f, 0.24f, 0.22f, 0.2f, 0xFFFFF3B0.toInt())
                // Two chunky wheels
                mb.addBox(0f, 0.38f, 0.85f, 0.28f, 0.76f, 0.76f, 0xFF14181F.toInt())
                mb.addBox(0f, 0.38f, -0.85f, 0.28f, 0.76f, 0.76f, 0xFF14181F.toInt())
            }
            VehicleKind.TEMPO -> {
                mb.addBox(0f, 0.78f, 0f, 1.85f, 0.82f, 3.1f, body)
                mb.addBox(0f, 1.52f, -0.25f, 1.72f, 0.78f, 2.3f, 0xFF023047.toInt())
                mb.addBox(0f, 1.92f, -0.2f, 1.8f, 0.12f, 2.5f, 0xFFFFB703.toInt())
                mb.addBox(0f, 0.36f, 1.2f, 0.32f, 0.72f, 0.72f, 0xFF14181F.toInt())
                mb.addBox(-0.92f, 0.36f, -1.0f, 0.34f, 0.72f, 0.72f, 0xFF14181F.toInt())
                mb.addBox(0.92f, 0.36f, -1.0f, 0.34f, 0.72f, 0.72f, 0xFF14181F.toInt())
            }
        }
        return mb.build()
    }
}
