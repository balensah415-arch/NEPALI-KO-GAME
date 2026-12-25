package com.example.game

import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import java.nio.ByteBuffer
import java.nio.ByteOrder
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.cos
import kotlin.math.sin

/**
 * High-performance OpenGL ES 2.0 renderer tailored for smooth low-end Android & emulator gameplay.
 * Uses directional Himalayan morning light + atmospheric horizon fog + clean vertex colors.
 */
class NepalGlRenderer(
    private val engine: NepalEngine,
    private val onHudSnapshot: (GameHudSnapshot) -> Unit,
) : GLSurfaceView.Renderer {

    private var program = 0
    private var uMvp = 0
    private var uModel = 0
    private var uTint = 0
    private var uFogColor = 0
    private var uFogStart = 0
    private var uFogEnd = 0
    private var uAlpha = 0
    private var aPos = 0
    private var aNormal = 0
    private var aColor = 0

    private lateinit var terrainMesh: MeshData
    private lateinit var landmarksMesh: MeshData
    private lateinit var waterMesh: MeshData
    private lateinit var stormMesh: MeshData
    private lateinit var recallBeamMesh: MeshData
    private lateinit var planeMesh: MeshData
    private lateinit var parachuteMesh: MeshData
    private lateinit var jeepMesh: MeshData
    private lateinit var bikeMesh: MeshData
    private lateinit var tempoMesh: MeshData
    private lateinit var cubeMesh: MeshData

    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)

    private var aspect = 16f / 9f
    private var lastFrameNs = System.nanoTime()
    private var hudEmitAccum = 0f

    // Warm crisp Himalayan morning sky color
    private val skyR = 0.56f
    private val skyG = 0.74f
    private val skyB = 0.90f

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glClearColor(skyR, skyG, skyB, 1.0f)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)

        val vs = compileShader(GLES20.GL_VERTEX_SHADER, VERTEX_SHADER)
        val fs = compileShader(GLES20.GL_FRAGMENT_SHADER, FRAGMENT_SHADER)
        program = GLES20.glCreateProgram().also {
            GLES20.glAttachShader(it, vs)
            GLES20.glAttachShader(it, fs)
            GLES20.glLinkProgram(it)
        }

        uMvp = GLES20.glGetUniformLocation(program, "uMvp")
        uModel = GLES20.glGetUniformLocation(program, "uModel")
        uTint = GLES20.glGetUniformLocation(program, "uTint")
        uFogColor = GLES20.glGetUniformLocation(program, "uFogColor")
        uFogStart = GLES20.glGetUniformLocation(program, "uFogStart")
        uFogEnd = GLES20.glGetUniformLocation(program, "uFogEnd")
        uAlpha = GLES20.glGetUniformLocation(program, "uAlpha")
        aPos = GLES20.glGetAttribLocation(program, "aPos")
        aNormal = GLES20.glGetAttribLocation(program, "aNormal")
        aColor = GLES20.glGetAttribLocation(program, "aColor")

        terrainMesh = NepalGeometry.buildTerrainMesh(engine.graphicsQuality.terrainStep)
        landmarksMesh = NepalGeometry.buildStaticLandmarksMesh()
        waterMesh = NepalGeometry.buildWaterPlane()
        stormMesh = NepalGeometry.buildStormWallMesh()
        recallBeamMesh = NepalGeometry.buildRecallBeamMesh()
        planeMesh = NepalGeometry.buildPlaneMesh()
        parachuteMesh = NepalGeometry.buildParachuteMesh()
        jeepMesh = NepalGeometry.buildVehicleMesh(VehicleKind.JEEP)
        bikeMesh = NepalGeometry.buildVehicleMesh(VehicleKind.BIKE)
        tempoMesh = NepalGeometry.buildVehicleMesh(VehicleKind.TEMPO)
        cubeMesh = NepalGeometry.buildUnitCube()

        lastFrameNs = System.nanoTime()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES20.glViewport(0, 0, width, height)
        aspect = width.toFloat() / height.coerceAtLeast(1).toFloat()
    }

    override fun onDrawFrame(gl: GL10?) {
        val now = System.nanoTime()
        val dt = ((now - lastFrameNs) / 1_000_000_000.0).toFloat().coerceIn(0.001f, 0.05f)
        lastFrameNs = now

        engine.update(dt)

        hudEmitAccum += dt
        if (hudEmitAccum >= 0.05f) {
            hudEmitAccum = 0f
            onHudSnapshot(engine.buildHudSnapshot())
        }

        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)
        GLES20.glUseProgram(program)

        val fogFar = engine.graphicsQuality.fogFar
        GLES20.glUniform3f(uFogColor, skyR, skyG, skyB)
        GLES20.glUniform1f(uFogStart, fogFar * 0.36f)
        GLES20.glUniform1f(uFogEnd, fogFar)

        Matrix.perspectiveM(projMatrix, 0, engine.camFov, aspect, 0.6f, fogFar + 180f)
        Matrix.setLookAtM(
            viewMatrix, 0,
            engine.camPosX, engine.camPosY, engine.camPosZ,
            engine.camLookX, engine.camLookY, engine.camLookZ,
            0f, 1f, 0f,
        )
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        GLES20.glEnableVertexAttribArray(aPos)
        GLES20.glEnableVertexAttribArray(aNormal)
        GLES20.glEnableVertexAttribArray(aColor)

        // 1. Static Nepal Terrain & Landmarks (Mahadev Temple, Giant Shiva Statue, Villages, Bridges, Forests)
        Matrix.setIdentityM(modelMatrix, 0)
        drawMesh(terrainMesh, 1f, 1f, 1f, 1f)
        drawMesh(landmarksMesh, 1f, 1f, 1f, 1f)

        // 2. Winding River Water Surface (subtle turquoise shimmer)
        val shimmer = 0.94f + sin(engine.worldTime * 2.1f) * 0.06f
        Matrix.setIdentityM(modelMatrix, 0)
        drawMesh(waterMesh, shimmer, shimmer, 1.0f, 0.84f)

        // 3. Vehicles (Jeep, Royal Bike, Tempo)
        for (v in engine.vehicles) {
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, v.x, v.y, v.z)
            Matrix.rotateM(modelMatrix, 0, Math.toDegrees(v.yaw.toDouble()).toFloat(), 0f, 1f, 0f)
            val mesh = when (v.kind) {
                VehicleKind.JEEP -> jeepMesh
                VehicleKind.BIKE -> bikeMesh
                VehicleKind.TEMPO -> tempoMesh
            }
            drawMesh(mesh, 1f, 1f, 1f, 1f)
        }

        // 4. Loot Crates / Pickups (gentle floating spin)
        for (loot in engine.lootItems) {
            if (loot.collected) continue
            val bob = sin(engine.worldTime * 3.5f + loot.id) * 0.22f
            val (r, g, b) = when (loot.kind) {
                LootKind.MEDKIT -> Triple(0.20f, 0.92f, 0.45f)
                LootKind.ARMOR -> Triple(0.22f, 0.72f, 0.98f)
                LootKind.WEAPON_SNIPER -> Triple(1.0f, 0.72f, 0.08f)
                LootKind.WEAPON_M4 -> Triple(0.95f, 0.48f, 0.14f)
                else -> Triple(0.88f, 0.88f, 0.92f)
            }
            drawBox(loot.x, loot.y + bob, loot.z, 0.85f, 0.65f, 0.85f, engine.worldTime * 55f, r, g, b, 1f)
        }

        // 5. Cargo Plane flying over valley
        if (engine.planeProgress < 1.12f) {
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, engine.planeX, engine.planeY, engine.planeZ)
            Matrix.rotateM(modelMatrix, 0, Math.toDegrees(engine.planeYaw.toDouble()).toFloat(), 0f, 1f, 0f)
            drawMesh(planeMesh, 1f, 1f, 1f, 1f)
        }

        // 6. Fighters (animated third-person Nepali warriors!)
        for (f in engine.fighters) {
            if (!f.alive || f.inPlane || f.vehicleId != null) continue
            drawFighter(f)
        }

        // 7. Tracers
        for (tr in engine.tracers) {
            val mx = (tr.startX + tr.endX) * 0.5f
            val my = (tr.startY + tr.endY) * 0.5f
            val mz = (tr.startZ + tr.endZ) * 0.5f
            val alpha = (tr.life / tr.maxLife).coerceIn(0f, 1f)
            val dx = tr.endX - tr.startX
            val dz = tr.endZ - tr.startZ
            val yawDeg = Math.toDegrees(kotlin.math.atan2(dx.toDouble(), dz.toDouble())).toFloat()
            val len = kotlin.math.hypot(dx, dz).coerceIn(0.4f, 45f)
            if (tr.isPlayerShot) {
                drawBox(mx, my, mz, 0.12f, 0.12f, len * 0.45f, yawDeg, 1.0f, 0.86f, 0.25f, alpha)
            } else {
                drawBox(mx, my, mz, 0.10f, 0.10f, len * 0.40f, yawDeg, 1.0f, 0.45f, 0.20f, alpha)
            }
        }

        // 8. Particles (dust, blood/sparks, golden Shiva lotus petals)
        for (pt in engine.particles) {
            val a = (pt.life / pt.maxLife).coerceIn(0f, 1f)
            drawBox(pt.x, pt.y, pt.z, pt.size, pt.size, pt.size, 0f, pt.r, pt.g, pt.b, a)
        }

        // 9. Sacred Altar Golden Beacon Pillar (always softly glows at Mahadev Temple!)
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, NepalWorld.ALTAR_X, NepalWorld.getGroundHeight(NepalWorld.ALTAR_X, NepalWorld.ALTAR_Z), NepalWorld.ALTAR_Z)
        Matrix.scaleM(modelMatrix, 0, 1.15f, 0.55f, 1.15f)
        drawMesh(recallBeamMesh, 1.0f, 0.82f, 0.25f, 0.16f + sin(engine.worldTime * 3f) * 0.06f)

        // 10. Active Shiva Recall Prayer Pillar of Golden Light
        if (engine.activeRecallBeamAlpha > 0.02f) {
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, engine.activeRecallBeamX, engine.activeRecallBeamY, engine.activeRecallBeamZ)
            val pulse = 1.1f + sin(engine.worldTime * 7f) * 0.2f
            Matrix.scaleM(modelMatrix, 0, pulse, 1.3f, pulse)
            drawMesh(recallBeamMesh, 1.0f, 0.86f, 0.22f, engine.activeRecallBeamAlpha * 0.42f)
        }

        // 11. Shrinking Safe Zone Storm Wall (glowing saffron-crimson cylinder)
        GLES20.glDepthMask(false)
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, engine.zoneCenterX, 0f, engine.zoneCenterZ)
        Matrix.scaleM(modelMatrix, 0, engine.zoneRadius, 1f, engine.zoneRadius)
        drawMesh(stormMesh, 1.0f, 0.28f, 0.12f, 0.24f)
        GLES20.glDepthMask(true)

        GLES20.glDisableVertexAttribArray(aPos)
        GLES20.glDisableVertexAttribArray(aNormal)
        GLES20.glDisableVertexAttribArray(aColor)
    }

    private fun drawFighter(f: Fighter) {
        val yawDeg = Math.toDegrees(f.yaw.toDouble()).toFloat()
        val hex = f.hero.primaryColorHex
        val pr = ((hex shr 16) and 0xFF) / 255f
        val pg = ((hex shr 8) and 0xFF) / 255f
        val pb = (hex and 0xFF) / 255f

        val aHex = f.hero.accentColorHex
        val ar = ((aHex shr 16) and 0xFF) / 255f
        val ag = ((aHex shr 8) and 0xFF) / 255f
        val ab = (aHex and 0xFF) / 255f

        val flash = f.hitFlashTimer > 0f
        val swing = sin(f.walkCycle) * 0.28f
        val bodyY = if (f.isPraying) f.y + 0.55f else f.y + 1.05f

        // Torso
        drawBox(f.x, bodyY, f.z, 0.68f, 0.85f, 0.42f, yawDeg, if (flash) 1f else pr, if (flash) 0.25f else pg, if (flash) 0.25f else pb, 1f)
        // Tactical Nepali sash/accent
        drawBox(f.x, bodyY + 0.18f, f.z, 0.72f, 0.22f, 0.45f, yawDeg, ar, ag, ab, 1f)
        // Head + Dhaka topi hat accent
        drawBox(f.x, bodyY + 0.68f, f.z, 0.44f, 0.44f, 0.44f, yawDeg, 0.88f, 0.70f, 0.54f, 1f)
        drawBox(f.x, bodyY + 0.94f, f.z, 0.48f, 0.18f, 0.48f, yawDeg, ar, ag, ab, 1f)
        // Animated Legs
        val rightX = cos(f.yaw) * 0.18f
        val rightZ = -sin(f.yaw) * 0.18f
        val fwdX = sin(f.yaw)
        val fwdZ = cos(f.yaw)
        drawBox(f.x - rightX + fwdX * swing, f.y + 0.36f, f.z - rightZ + fwdZ * swing, 0.24f, 0.72f, 0.24f, yawDeg, 0.18f, 0.22f, 0.26f, 1f)
        drawBox(f.x + rightX - fwdX * swing, f.y + 0.36f, f.z + rightZ - fwdZ * swing, 0.24f, 0.72f, 0.24f, yawDeg, 0.18f, 0.22f, 0.26f, 1f)
        // Weapon held forward
        drawBox(f.x + fwdX * 0.55f + rightX * 0.8f, bodyY + 0.08f, f.z + fwdZ * 0.55f + rightZ * 0.8f, 0.14f, 0.18f, 0.95f, yawDeg, 0.16f, 0.18f, 0.22f, 1f)
        // Muzzle flash
        if (f.muzzleFlashTimer > 0f) {
            drawBox(f.x + fwdX * 1.15f, bodyY + 0.1f, f.z + fwdZ * 1.15f, 0.42f, 0.42f, 0.42f, yawDeg, 1.0f, 0.88f, 0.25f, 0.92f)
        }
        // Parachute canopy overhead
        if (f.parachuting && f.parachuteOpen) {
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, f.x, f.y + 0.8f, f.z)
            Matrix.rotateM(modelMatrix, 0, yawDeg, 0f, 1f, 0f)
            drawMesh(parachuteMesh, 1f, 1f, 1f, 1f)
        }
        // Glowing indicator badge above teammates / Shiva blessed aura
        if (f.isTeammate) {
            drawBox(f.x, f.y + 2.55f, f.z, 0.28f, 0.28f, 0.28f, engine.worldTime * 90f, 0.22f, 0.92f, 0.45f, 0.95f)
        }
        if (f.shivaAuraTimer > 0f) {
            drawBox(f.x, f.y + 1.05f, f.z, 1.35f, 2.25f, 1.35f, engine.worldTime * 110f, 1.0f, 0.82f, 0.22f, 0.24f)
        }
    }

    private fun drawBox(
        x: Float, y: Float, z: Float,
        sx: Float, sy: Float, sz: Float,
        yawDeg: Float,
        r: Float, g: Float, b: Float, alpha: Float,
    ) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x, y, z)
        if (yawDeg != 0f) Matrix.rotateM(modelMatrix, 0, yawDeg, 0f, 1f, 0f)
        Matrix.scaleM(modelMatrix, 0, sx, sy, sz)
        drawMesh(cubeMesh, r, g, b, alpha)
    }

    private fun drawMesh(mesh: MeshData, tr: Float, tg: Float, tb: Float, alpha: Float) {
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(uMvp, 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(uModel, 1, false, modelMatrix, 0)
        GLES20.glUniform3f(uTint, tr, tg, tb)
        GLES20.glUniform1f(uAlpha, alpha)

        val stride = 9 * 4
        mesh.buffer.position(0)
        GLES20.glVertexAttribPointer(aPos, 3, GLES20.GL_FLOAT, false, stride, mesh.buffer)
        mesh.buffer.position(3)
        GLES20.glVertexAttribPointer(aNormal, 3, GLES20.GL_FLOAT, false, stride, mesh.buffer)
        mesh.buffer.position(6)
        GLES20.glVertexAttribPointer(aColor, 3, GLES20.GL_FLOAT, false, stride, mesh.buffer)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, mesh.vertexCount)
    }

    private fun compileShader(type: Int, src: String): Int {
        val id = GLES20.glCreateShader(type)
        GLES20.glShaderSource(id, src)
        GLES20.glCompileShader(id)
        return id
    }

    companion object {
        private const val VERTEX_SHADER = """
            uniform mat4 uMvp;
            uniform mat4 uModel;
            attribute vec3 aPos;
            attribute vec3 aNormal;
            attribute vec3 aColor;
            varying vec3 vColor;
            varying vec3 vNormal;
            varying float vDepth;
            void main() {
                vec4 worldPos = uModel * vec4(aPos, 1.0);
                gl_Position = uMvp * vec4(aPos, 1.0);
                vNormal = mat3(uModel) * aNormal;
                vColor = aColor;
                vDepth = gl_Position.z;
            }
        """

        private const val FRAGMENT_SHADER = """
            precision mediump float;
            uniform vec3 uTint;
            uniform vec3 uFogColor;
            uniform float uFogStart;
            uniform float uFogEnd;
            uniform float uAlpha;
            varying vec3 vColor;
            varying vec3 vNormal;
            varying float vDepth;
            void main() {
                vec3 n = normalize(vNormal);
                vec3 sunDir = normalize(vec3(0.45, 0.80, 0.38));
                float diff = max(dot(n, sunDir), 0.0);
                // Warm Himalayan morning key light + cool alpine sky fill
                float ambient = 0.56 + 0.14 * n.y;
                vec3 lit = vColor * uTint * (ambient + diff * 0.52);
                float fogFactor = clamp((vDepth - uFogStart) / (uFogEnd - uFogStart), 0.0, 1.0);
                vec3 finalColor = mix(lit, uFogColor, fogFactor);
                gl_FragColor = vec4(finalColor, uAlpha);
            }
        """
    }
}
