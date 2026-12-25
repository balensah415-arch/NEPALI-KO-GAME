package com.example.game

import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

/**
 * Lock-free input state shared between Compose touch/keyboard handlers and the GL game loop.
 */
class GameInputState {
    @Volatile var moveX: Float = 0f
    @Volatile var moveY: Float = 0f // +1 forward, -1 backward

    @Volatile var keyMoveX: Float = 0f
    @Volatile var keyMoveY: Float = 0f
    @Volatile var keyTurnLeft: Boolean = false
    @Volatile var keyTurnRight: Boolean = false

    @Volatile var sprintHeld: Boolean = false
    @Volatile var fireHeld: Boolean = false
    @Volatile var adsHeld: Boolean = false

    private val lookLock = Any()
    private var pendingYawDelta: Float = 0f
    private var pendingPitchDelta: Float = 0f

    val jumpRequested = AtomicBoolean(false)
    val reloadRequested = AtomicBoolean(false)
    val interactRequested = AtomicBoolean(false) // vehicle enter/exit or pickup
    val healRequested = AtomicBoolean(false)
    val shivaRecallRequested = AtomicBoolean(false)
    val parachuteToggleRequested = AtomicBoolean(false)
    val planeJumpRequested = AtomicBoolean(false)
    val adsToggleRequested = AtomicBoolean(false)
    val weaponSlotRequested = AtomicInteger(-1) // 0..3 or -2 for next
    val pauseToggleRequested = AtomicBoolean(false)

    @Volatile var sensitivity: Float = 1.0f

    fun addLookDelta(dx: Float, dy: Float) {
        synchronized(lookLock) {
            pendingYawDelta += dx * sensitivity
            pendingPitchDelta += dy * sensitivity
        }
    }

    fun consumeYawDelta(): Float {
        synchronized(lookLock) {
            val v = pendingYawDelta
            pendingYawDelta = 0f
            return v
        }
    }

    fun consumePitchDelta(): Float {
        synchronized(lookLock) {
            val v = pendingPitchDelta
            pendingPitchDelta = 0f
            return v
        }
    }

    fun resetAll() {
        moveX = 0f
        moveY = 0f
        keyMoveX = 0f
        keyMoveY = 0f
        keyTurnLeft = false
        keyTurnRight = false
        sprintHeld = false
        fireHeld = false
        adsHeld = false
        synchronized(lookLock) {
            pendingYawDelta = 0f
            pendingPitchDelta = 0f
        }
        jumpRequested.set(false)
        reloadRequested.set(false)
        interactRequested.set(false)
        healRequested.set(false)
        shivaRecallRequested.set(false)
        parachuteToggleRequested.set(false)
        planeJumpRequested.set(false)
        adsToggleRequested.set(false)
        weaponSlotRequested.set(-1)
    }
}
