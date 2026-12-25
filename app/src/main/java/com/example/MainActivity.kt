package com.example

import android.content.pm.ActivityInfo
import android.opengl.GLSurfaceView
import android.os.Build
import android.os.Bundle
import android.view.KeyEvent
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.example.game.AppScreen
import com.example.game.GameAudioEngine
import com.example.game.GameHudSnapshot
import com.example.game.GameInputState
import com.example.game.GamePreferences
import com.example.game.MatchMode
import com.example.game.MatchPhase
import com.example.game.NepalEngine
import com.example.game.NepalGlRenderer
import com.example.ui.GameHudOverlay
import com.example.ui.LobbyScreen
import com.example.ui.MatchmakingOverlay
import com.example.ui.ResultsScreen
import com.example.ui.SettingsDialog
import com.example.ui.theme.MistGrey
import com.example.ui.theme.NepalCrimson
import com.example.ui.theme.NepaliRoyaleTheme
import com.example.ui.theme.ObsidianNight
import com.example.ui.theme.SaffronGold
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SnowWhite

class MainActivity : ComponentActivity() {

    private lateinit var preferences: GamePreferences
    private lateinit var audioEngine: GameAudioEngine
    private lateinit var inputState: GameInputState
    private lateinit var gameEngine: NepalEngine

    private val pressedKeys = mutableSetOf<Int>()
    private var activeScreenState = mutableStateOf(AppScreen.LOBBY)
    private var glSurfaceView: GLSurfaceView? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        // Enforce landscape-first full-screen gaming layout
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes.layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        enterImmersiveMode()

        preferences = GamePreferences(this)
        val initialProfile = preferences.load()
        audioEngine = GameAudioEngine().apply { enabled = initialProfile.audioEnabled }
        inputState = GameInputState().apply { sensitivity = initialProfile.sensitivity }

        val hudState = mutableStateOf(GameHudSnapshot())
        val profileState = mutableStateOf(initialProfile)
        val modeState = mutableStateOf(MatchMode.SOLO)

        gameEngine = NepalEngine(
            input = inputState,
            audio = audioEngine,
            onMatchFinished = { finalSnap ->
                runOnUiThread {
                    val cur = profileState.value
                    val updated = cur.copy(
                        matchesPlayed = cur.matchesPlayed + 1,
                        wins = cur.wins + if (finalSnap.phase == MatchPhase.VICTORY) 1 else 0,
                        totalKills = cur.totalKills + finalSnap.kills,
                    )
                    profileState.value = updated
                    preferences.save(updated)
                    hudState.value = finalSnap
                    activeScreenState.value = AppScreen.RESULTS
                }
            },
        )

        setContent {
            NepaliRoyaleTheme {
                var screen by activeScreenState
                var profile by profileState
                var selectedMode by modeState
                var hud by hudState
                var showSettings by remember { mutableStateOf(false) }
                var showPauseMenu by remember { mutableStateOf(false) }

                when (screen) {
                    AppScreen.LOBBY -> {
                        LobbyScreen(
                            profile = profile,
                            selectedMode = selectedMode,
                            onSelectHero = { hero ->
                                val next = profile.copy(selectedHero = hero)
                                profile = next
                                preferences.save(next)
                            },
                            onSelectMode = { selectedMode = it },
                            onToggleAudio = {
                                val next = profile.copy(audioEnabled = !profile.audioEnabled)
                                profile = next
                                audioEngine.enabled = next.audioEnabled
                                preferences.save(next)
                            },
                            onOpenSettings = { showSettings = true },
                            onDeployClick = { screen = AppScreen.MATCHMAKING },
                        )
                    }

                    AppScreen.MATCHMAKING -> {
                        BackHandler { screen = AppScreen.LOBBY }
                        MatchmakingOverlay(
                            mode = selectedMode,
                            onMatchReady = {
                                gameEngine.startNewMatch(profile, selectedMode)
                                hud = gameEngine.buildHudSnapshot()
                                showPauseMenu = false
                                screen = AppScreen.IN_GAME
                            },
                            onCancel = { screen = AppScreen.LOBBY },
                        )
                    }

                    AppScreen.IN_GAME -> {
                        BackHandler {
                            showPauseMenu = !showPauseMenu
                            gameEngine.paused = showPauseMenu
                        }
                        Box(modifier = Modifier.fillMaxSize().background(ObsidianNight)) {
                            AndroidView(
                                modifier = Modifier.fillMaxSize(),
                                factory = { ctx ->
                                    GLSurfaceView(ctx).apply {
                                        setEGLContextClientVersion(2)
                                        setEGLConfigChooser(8, 8, 8, 8, 16, 0)
                                        setRenderer(
                                            NepalGlRenderer(gameEngine) { snap ->
                                                hudState.value = snap
                                            },
                                        )
                                        renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
                                        glSurfaceView = this
                                    }
                                },
                            )

                            DisposableEffect(Unit) {
                                onDispose {
                                    glSurfaceView?.onPause()
                                    glSurfaceView = null
                                }
                            }

                            GameHudOverlay(
                                hud = hud,
                                input = inputState,
                                onPauseClick = {
                                    showPauseMenu = true
                                    gameEngine.paused = true
                                },
                                onSwitchWeaponSlot = { slot ->
                                    inputState.weaponSlotRequested.set(slot)
                                },
                            )

                            if (showPauseMenu) {
                                PauseMenuDialog(
                                    onResume = {
                                        showPauseMenu = false
                                        gameEngine.paused = false
                                    },
                                    onSettings = { showSettings = true },
                                    onExitToLobby = {
                                        showPauseMenu = false
                                        gameEngine.paused = false
                                        inputState.resetAll()
                                        screen = AppScreen.LOBBY
                                    },
                                )
                            }
                        }
                    }

                    AppScreen.RESULTS -> {
                        BackHandler { screen = AppScreen.LOBBY }
                        ResultsScreen(
                            snapshot = hud,
                            onPlayAgain = {
                                gameEngine.startNewMatch(profile, selectedMode)
                                hud = gameEngine.buildHudSnapshot()
                                screen = AppScreen.IN_GAME
                            },
                            onReturnLobby = { screen = AppScreen.LOBBY },
                        )
                    }
                }

                if (showSettings) {
                    SettingsDialog(
                        profile = profile,
                        onSave = { updated ->
                            profile = updated
                            audioEngine.enabled = updated.audioEnabled
                            inputState.sensitivity = updated.sensitivity
                            gameEngine.graphicsQuality = updated.graphics
                            preferences.save(updated)
                            showSettings = false
                        },
                        onDismiss = { showSettings = false },
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        enterImmersiveMode()
        glSurfaceView?.onResume()
    }

    override fun onPause() {
        super.onPause()
        glSurfaceView?.onPause()
        inputState.resetAll()
        pressedKeys.clear()
    }

    override fun onDestroy() {
        super.onDestroy()
        audioEngine.release()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) enterImmersiveMode()
    }

    // Full PC Keyboard Support for ChromeOS / Emulator / Desktop Android builds
    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (activeScreenState.value != AppScreen.IN_GAME) return super.onKeyDown(keyCode, event)
        pressedKeys.add(keyCode)
        syncKeyboardAxes()

        when (keyCode) {
            KeyEvent.KEYCODE_SPACE -> {
                if (gameEngine.phase == MatchPhase.PARACHUTE) {
                    inputState.parachuteToggleRequested.set(true)
                } else {
                    inputState.jumpRequested.set(true)
                }
                return true
            }
            KeyEvent.KEYCODE_F -> {
                if (gameEngine.phase == MatchPhase.PLANE) {
                    inputState.planeJumpRequested.set(true)
                } else {
                    inputState.fireHeld = true
                }
                return true
            }
            KeyEvent.KEYCODE_E -> {
                inputState.interactRequested.set(true)
                return true
            }
            KeyEvent.KEYCODE_R -> {
                inputState.reloadRequested.set(true)
                return true
            }
            KeyEvent.KEYCODE_H -> {
                inputState.healRequested.set(true)
                return true
            }
            KeyEvent.KEYCODE_P -> {
                inputState.shivaRecallRequested.set(true)
                return true
            }
            KeyEvent.KEYCODE_Z -> {
                inputState.adsToggleRequested.set(true)
                return true
            }
            KeyEvent.KEYCODE_1 -> {
                inputState.weaponSlotRequested.set(0)
                return true
            }
            KeyEvent.KEYCODE_2 -> {
                inputState.weaponSlotRequested.set(1)
                return true
            }
            KeyEvent.KEYCODE_3 -> {
                inputState.weaponSlotRequested.set(2)
                return true
            }
            KeyEvent.KEYCODE_SHIFT_LEFT, KeyEvent.KEYCODE_SHIFT_RIGHT -> {
                inputState.sprintHeld = true
                return true
            }
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent?): Boolean {
        pressedKeys.remove(keyCode)
        syncKeyboardAxes()
        when (keyCode) {
            KeyEvent.KEYCODE_F -> inputState.fireHeld = false
            KeyEvent.KEYCODE_SHIFT_LEFT, KeyEvent.KEYCODE_SHIFT_RIGHT -> inputState.sprintHeld = false
        }
        return super.onKeyUp(keyCode, event)
    }

    private fun syncKeyboardAxes() {
        var kx = 0f
        var ky = 0f
        if (KeyEvent.KEYCODE_W in pressedKeys || KeyEvent.KEYCODE_DPAD_UP in pressedKeys) ky += 1f
        if (KeyEvent.KEYCODE_S in pressedKeys || KeyEvent.KEYCODE_DPAD_DOWN in pressedKeys) ky -= 1f
        if (KeyEvent.KEYCODE_D in pressedKeys || KeyEvent.KEYCODE_DPAD_RIGHT in pressedKeys) kx += 1f
        if (KeyEvent.KEYCODE_A in pressedKeys || KeyEvent.KEYCODE_DPAD_LEFT in pressedKeys) kx -= 1f
        inputState.keyMoveX = kx.coerceIn(-1f, 1f)
        inputState.keyMoveY = ky.coerceIn(-1f, 1f)
        inputState.keyTurnLeft = KeyEvent.KEYCODE_Q in pressedKeys
        inputState.keyTurnRight = KeyEvent.KEYCODE_C in pressedKeys
    }

    private fun enterImmersiveMode() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
    }
}

@Composable
private fun PauseMenuDialog(
    onResume: () -> Unit,
    onSettings: () -> Unit,
    onExitToLobby: () -> Unit,
) {
    Box(
        modifier = Modifier.fillMaxSize().background(ObsidianNight.copy(alpha = 0.65f)),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = SlateSurface,
            border = BorderStroke(1.5.dp, SaffronGold.copy(alpha = 0.6f)),
            modifier = Modifier.width(300.dp),
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("PAUSED", style = MaterialTheme.typography.headlineMedium, color = SaffronGold)
                Button(
                    onClick = onResume,
                    colors = ButtonDefaults.buttonColors(containerColor = SaffronGold, contentColor = ObsidianNight),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("pause_resume_button"),
                ) {
                    Text("RESUME MATCH")
                }
                OutlinedButton(
                    onClick = onSettings,
                    border = BorderStroke(1.dp, SlateBorder),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("pause_settings_button"),
                ) {
                    Text("SETTINGS & PC KEYS", color = SnowWhite)
                }
                OutlinedButton(
                    onClick = onExitToLobby,
                    border = BorderStroke(1.dp, NepalCrimson),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("pause_lobby_button"),
                ) {
                    Text("LEAVE TO LOBBY", color = MistGrey)
                }
            }
        }
    }
}
