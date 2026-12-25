package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AirlineSeatReclineExtra
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.FlightTakeoff
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Healing
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Paragliding
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.TempleHindu
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.BlipType
import com.example.game.GameHudSnapshot
import com.example.game.GameInputState
import com.example.game.MatchPhase
import com.example.game.NepalWorld
import com.example.game.WeaponType
import com.example.ui.theme.ArmorCyan
import com.example.ui.theme.DangerRed
import com.example.ui.theme.HealthGreen
import com.example.ui.theme.MistGrey
import com.example.ui.theme.NepalCrimson
import com.example.ui.theme.ObsidianNight
import com.example.ui.theme.SaffronGold
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SnowWhite
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun GameHudOverlay(
    hud: GameHudSnapshot,
    input: GameInputState,
    onPauseClick: () -> Unit,
    onSwitchWeaponSlot: (Int) -> Unit,
) {
    Box(modifier = Modifier.fillMaxSize()) {
        // FULL-SCREEN TOUCH CAMERA LOOK LAYER (underneath interactive buttons)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        input.addLookDelta(dragAmount.x * 0.0055f, -dragAmount.y * 0.0042f)
                    }
                },
        )

        // DAMAGE & STORM VIGNETTE
        if (hud.damageFlashAlpha > 0.02f || hud.outsideZone) {
            val edgeColor = if (hud.damageFlashAlpha > 0.05f) {
                DangerRed.copy(alpha = hud.damageFlashAlpha * 0.55f)
            } else {
                Color(0xFFFF6D00).copy(alpha = 0.28f)
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colorStops = arrayOf(
                                0.58f to Color.Transparent,
                                1.0f to edgeColor,
                            ),
                        ),
                    ),
            )
        }

        // SNIPER SCOPE OVERLAY when ADS active with Sagarmatha Sniper
        if (hud.adsActive && hud.weapon == WeaponType.SNIPER && hud.phase == MatchPhase.COMBAT) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val r = size.minDimension * 0.42f
                drawCircle(ObsidianNight, radius = size.maxDimension, style = Stroke(width = (size.maxDimension - r) * 1.4f))
                drawCircle(SaffronGold.copy(alpha = 0.85f), radius = r, style = Stroke(2.dp.toPx()))
                drawLine(Color.Black, Offset(cx - r, cy), Offset(cx + r, cy), strokeWidth = 1.5.dp.toPx())
                drawLine(Color.Black, Offset(cx, cy - r), Offset(cx, cy + r), strokeWidth = 1.5.dp.toPx())
                drawCircle(DangerRed, radius = 3.5.dp.toPx(), center = Offset(cx, cy))
            }
        } else if (hud.phase == MatchPhase.COMBAT && hud.drivingVehicleName == null) {
            // Crisp center tactical crosshair + hitmarker
            Canvas(modifier = Modifier.align(Alignment.Center).size(42.dp)) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val gap = if (hud.adsActive) 4.dp.toPx() else 7.dp.toPx()
                val arm = 6.dp.toPx()
                drawLine(SnowWhite, Offset(cx - gap - arm, cy), Offset(cx - gap, cy), strokeWidth = 2.dp.toPx())
                drawLine(SnowWhite, Offset(cx + gap, cy), Offset(cx + gap + arm, cy), strokeWidth = 2.dp.toPx())
                drawLine(SnowWhite, Offset(cx, cy - gap - arm), Offset(cx, cy - gap), strokeWidth = 2.dp.toPx())
                drawLine(SnowWhite, Offset(cx, cy + gap), Offset(cx, cy + gap + arm), strokeWidth = 2.dp.toPx())
                drawCircle(SaffronGold, radius = 1.8.dp.toPx(), center = Offset(cx, cy))

                if (hud.hitMarkerAlpha > 0.05f) {
                    val c = DangerRed.copy(alpha = hud.hitMarkerAlpha)
                    val d1 = 4.dp.toPx()
                    val d2 = 12.dp.toPx()
                    drawLine(c, Offset(cx - d2, cy - d2), Offset(cx - d1, cy - d1), strokeWidth = 2.5.dp.toPx())
                    drawLine(c, Offset(cx + d2, cy - d2), Offset(cx + d1, cy - d1), strokeWidth = 2.5.dp.toPx())
                    drawLine(c, Offset(cx - d2, cy + d2), Offset(cx - d1, cy + d1), strokeWidth = 2.5.dp.toPx())
                    drawLine(c, Offset(cx + d2, cy + d2), Offset(cx + d1, cy + d1), strokeWidth = 2.5.dp.toPx())
                }
            }
        }

        // MAIN SAFE-AREA HUD CONTROLS
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            // TOP-LEFT: Live Kailash Valley Minimap + Alive / Kills
            Row(
                modifier = Modifier.align(Alignment.TopStart),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Top,
            ) {
                LiveMinimap(hud = hud, modifier = Modifier.size(104.dp))
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        HudBadge("ALIVE", "${hud.aliveCount}", SaffronGold)
                        HudBadge("KILLS", "${hud.kills}", NepalCrimson)
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = ObsidianNight.copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, if (hud.outsideZone) DangerRed else SlateBorder),
                    ) {
                        Text(
                            text = if (hud.zoneShrinking) "ZONE ${hud.zonePhase} SHRINK ${hud.zoneTimerSec}s"
                            else "SAFE Z${hud.zonePhase} • ${hud.zoneTimerSec}s",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (hud.outsideZone) DangerRed else SnowWhite,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
            }

            // TOP-CENTER: Compass Bar + Status Banner
            Column(
                modifier = Modifier.align(Alignment.TopCenter),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                CompassStrip(yawRad = hud.playerYaw)
                hud.statusBanner?.let { banner ->
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = ObsidianNight.copy(alpha = 0.80f),
                        border = BorderStroke(1.dp, SaffronGold.copy(alpha = 0.6f)),
                    ) {
                        Text(
                            text = banner,
                            style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.sp),
                            color = SaffronGold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            maxLines = 1,
                        )
                    }
                }
            }

            // TOP-RIGHT: Kill Feed & Pause
            Column(
                modifier = Modifier.align(Alignment.TopEnd),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                IconButton(
                    onClick = onPauseClick,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(SlateSurface.copy(alpha = 0.78f))
                        .border(1.dp, SlateBorder, RoundedCornerShape(10.dp))
                        .testTag("hud_pause_button"),
                ) {
                    Icon(Icons.Default.Pause, contentDescription = "Pause", tint = SnowWhite, modifier = Modifier.size(20.dp))
                }
                hud.killFeed.reversed().take(3).forEach { entry ->
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (entry.isShivaEvent) SaffronGold.copy(alpha = 0.25f) else ObsidianNight.copy(alpha = 0.68f),
                        border = BorderStroke(1.dp, if (entry.isShivaEvent) SaffronGold else SlateBorder.copy(alpha = 0.5f)),
                    ) {
                        Text(
                            text = "${entry.killer}  •  ${entry.weaponName}  •  ${entry.victim}",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = if (entry.isShivaEvent) SaffronGold else SnowWhite,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            maxLines = 1,
                        )
                    }
                }
            }

            // BOTTOM-LEFT: Virtual Joystick (when parachuting, on foot, or driving)
            if (hud.phase == MatchPhase.COMBAT || hud.phase == MatchPhase.PARACHUTE) {
                VirtualJoystick(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 6.dp, bottom = 6.dp),
                    onMove = { mx, my ->
                        input.moveX = mx
                        input.moveY = my
                    },
                )
            }

            // BOTTOM-CENTER: HP / Armor / Weapon Slots & Speedometer
            if (hud.phase == MatchPhase.COMBAT) {
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (hud.drivingVehicleName != null) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = SlateSurface.copy(alpha = 0.85f),
                            border = BorderStroke(1.dp, SaffronGold),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(Icons.Default.Speed, contentDescription = null, tint = SaffronGold, modifier = Modifier.size(18.dp))
                                Text("${hud.drivingVehicleName}  •  ${hud.vehicleSpeedKmh} KM/H", style = MaterialTheme.typography.labelLarge, color = SnowWhite)
                            }
                        }
                    }

                    // Armor + Health Bars
                    Row(
                        modifier = Modifier.width(230.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text("${hud.hp.toInt()}", style = MaterialTheme.typography.labelLarge, color = SnowWhite, modifier = Modifier.width(28.dp))
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            LinearProgressIndicator(
                                progress = { (hud.armor / 100f).coerceIn(0f, 1f) },
                                color = ArmorCyan,
                                trackColor = ObsidianNight.copy(alpha = 0.7f),
                                modifier = Modifier.fillMaxWidth().height(4.dp),
                            )
                            LinearProgressIndicator(
                                progress = { (hud.hp / hud.maxHp).coerceIn(0f, 1f) },
                                color = if (hud.hp < 35f) DangerRed else HealthGreen,
                                trackColor = ObsidianNight.copy(alpha = 0.7f),
                                modifier = Modifier.fillMaxWidth().height(8.dp),
                            )
                        }
                    }

                    // Weapon slots strip
                    if (hud.drivingVehicleName == null) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            val slotLabels = listOf("1 AR", "2 SNIPER", "3 KHUKURI")
                            slotLabels.forEachIndexed { idx, label ->
                                val active = (idx == 0 && (hud.weapon == WeaponType.AK47 || hud.weapon == WeaponType.M4)) ||
                                    (idx == 1 && hud.weapon == WeaponType.SNIPER) ||
                                    (idx == 2 && hud.weapon == WeaponType.KHUKURI)
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (active) SaffronGold.copy(alpha = 0.25f) else ObsidianNight.copy(alpha = 0.72f),
                                    border = BorderStroke(1.dp, if (active) SaffronGold else SlateBorder),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .clickable { onSwitchWeaponSlot(idx) }
                                        .testTag("weapon_slot_$idx"),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 10.dp),
                                        verticalArrangement = Arrangement.Center,
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                    ) {
                                        Text(
                                            text = if (active) hud.weapon.displayName else label,
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                            color = if (active) SaffronGold else MistGrey,
                                            maxLines = 1,
                                        )
                                        if (active && !hud.weapon.isMelee) {
                                            Text(
                                                text = if (hud.reloading) "RELOAD..." else "${hud.ammoInMag}/${hud.reserveAmmo}",
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                                color = SnowWhite,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // BOTTOM-RIGHT: Context-Aware Action Buttons
            when (hud.phase) {
                MatchPhase.PLANE -> {
                    Column(
                        modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "MAHADEV TEMPLE BELOW — PICK YOUR DROP POINT",
                            style = MaterialTheme.typography.labelLarge,
                            color = SnowWhite,
                        )
                        LinearProgressIndicator(
                            progress = { hud.planeProgress },
                            color = SaffronGold,
                            trackColor = SlateSurface,
                            modifier = Modifier.width(240.dp).height(6.dp),
                        )
                        Button(
                            onClick = { input.planeJumpRequested.set(true) },
                            colors = ButtonDefaults.buttonColors(containerColor = SaffronGold, contentColor = ObsidianNight),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.height(54.dp).width(190.dp).testTag("plane_jump_button"),
                        ) {
                            Icon(Icons.Default.FlightTakeoff, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("JUMP [F]", style = MaterialTheme.typography.titleMedium)
                        }
                    }
                }

                MatchPhase.PARACHUTE -> {
                    Column(
                        modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp),
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = ObsidianNight.copy(alpha = 0.78f),
                            border = BorderStroke(1.dp, SaffronGold),
                        ) {
                            Text(
                                text = "ALT ${hud.altitudeMeters}m",
                                style = MaterialTheme.typography.titleLarge,
                                color = SaffronGold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            )
                        }
                        if (!hud.parachuteOpen) {
                            Button(
                                onClick = { input.parachuteToggleRequested.set(true) },
                                colors = ButtonDefaults.buttonColors(containerColor = NepalCrimson, contentColor = SnowWhite),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.height(54.dp).testTag("deploy_parachute_button"),
                            ) {
                                Icon(Icons.Default.Paragliding, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("OPEN CHUTE [SPACE]")
                            }
                        }
                    }
                }

                MatchPhase.COMBAT -> {
                    Column(
                        modifier = Modifier.align(Alignment.BottomEnd),
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        // Contextual Drive / Pickup Banner Button
                        if (hud.drivingVehicleName != null) {
                            ActionPillButton(
                                icon = Icons.Default.AirlineSeatReclineExtra,
                                label = "EXIT [E]",
                                tint = NepalCrimson,
                                testTag = "exit_vehicle_button",
                                onClick = { input.interactRequested.set(true) },
                            )
                        } else if (hud.nearVehicleName != null) {
                            ActionPillButton(
                                icon = Icons.Default.DirectionsCar,
                                label = "DRIVE ${hud.nearVehicleName} [E]",
                                tint = SaffronGold,
                                testTag = "drive_vehicle_button",
                                onClick = { input.interactRequested.set(true) },
                            )
                        } else if (hud.nearLootName != null) {
                            ActionPillButton(
                                icon = Icons.Default.Inventory2,
                                label = "LOOT ${hud.nearLootName} [E]",
                                tint = HealthGreen,
                                testTag = "loot_pickup_button",
                                onClick = { input.interactRequested.set(true) },
                            )
                        }

                        // Secondary row: Shiva Recall + Medkit + Reload
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CircleActionButton(
                                icon = Icons.Default.TempleHindu,
                                label = if (hud.shivaRecallAvailable) "RECALL" else "${hud.shivaRecallCooldownSec}s",
                                color = if (hud.shivaRecallAvailable) SaffronGold else SlateSurface,
                                contentColor = if (hud.shivaRecallAvailable) ObsidianNight else MistGrey,
                                size = 50.dp,
                                testTag = "shiva_recall_button",
                                onClick = { input.shivaRecallRequested.set(true) },
                            )
                            CircleActionButton(
                                icon = Icons.Default.Healing,
                                label = "x${hud.medkits}",
                                color = SlateSurface.copy(alpha = 0.85f),
                                contentColor = HealthGreen,
                                size = 50.dp,
                                testTag = "medkit_button",
                                onClick = { input.healRequested.set(true) },
                            )
                            CircleActionButton(
                                icon = Icons.Default.Refresh,
                                label = "R",
                                color = SlateSurface.copy(alpha = 0.85f),
                                contentColor = SnowWhite,
                                size = 50.dp,
                                testTag = "reload_button",
                                onClick = { input.reloadRequested.set(true) },
                            )
                        }

                        // Primary bottom action row: ADS + Jump + BIG FIRE trigger
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (hud.drivingVehicleName == null) {
                                CircleActionButton(
                                    icon = if (hud.adsActive) Icons.Default.CenterFocusStrong else Icons.Default.GpsFixed,
                                    label = "ADS",
                                    color = if (hud.adsActive) SaffronGold else SlateSurface.copy(alpha = 0.85f),
                                    contentColor = if (hud.adsActive) ObsidianNight else SnowWhite,
                                    size = 54.dp,
                                    testTag = "ads_button",
                                    onClick = { input.adsToggleRequested.set(true) },
                                )
                            }
                            CircleActionButton(
                                icon = Icons.Default.ArrowUpward,
                                label = if (hud.drivingVehicleName != null) "BRAKE" else "JUMP",
                                color = SlateSurface.copy(alpha = 0.85f),
                                contentColor = SnowWhite,
                                size = 54.dp,
                                testTag = "jump_button",
                                onClick = { input.jumpRequested.set(true) },
                            )
                            if (hud.drivingVehicleName == null) {
                                HoldFireButton(
                                    onHoldChanged = { held -> input.fireHeld = held },
                                )
                            }
                        }
                    }
                }

                else -> {}
            }
        }

        // SHIVA RECALL PRAYER FULL-SCREEN SACRED OVERLAY
        if (hud.phase == MatchPhase.SHIVA_PRAYER || hud.phase == MatchPhase.DOWNED_OFFER_RECALL) {
            val isOffer = hud.phase == MatchPhase.DOWNED_OFFER_RECALL
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(SaffronGold.copy(alpha = 0.16f), ObsidianNight.copy(alpha = 0.78f)),
                        ),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = SlateSurface.copy(alpha = 0.90f),
                    border = BorderStroke(2.dp, SaffronGold),
                    modifier = Modifier.width(340.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(68.dp)) {
                            CircularProgressIndicator(
                                progress = { hud.shivaPrayerProgress },
                                color = SaffronGold,
                                trackColor = SlateBorder,
                                strokeWidth = 5.dp,
                                modifier = Modifier.fillMaxSize(),
                            )
                            Icon(Icons.Default.TempleHindu, contentDescription = "Shiva Recall", tint = SaffronGold, modifier = Modifier.size(32.dp))
                        }
                        Text(
                            text = if (isOffer) "SHIVA RECALL AVAILABLE!" else "OM NAMAH SHIVAYA",
                            style = MaterialTheme.typography.titleLarge,
                            color = SaffronGold,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = if (isOffer) "Offer prayer to resurrect at the Mahadev Temple altar with full HP & armor."
                            else "Channeling Lord Shiva's golden blessing...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SnowWhite,
                            textAlign = TextAlign.Center,
                        )
                        if (isOffer) {
                            Button(
                                onClick = { input.shivaRecallRequested.set(true) },
                                colors = ButtonDefaults.buttonColors(containerColor = SaffronGold, contentColor = ObsidianNight),
                                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("resurrect_shiva_button"),
                            ) {
                                Text("SHIVA RECALL PRAYER [P]")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VirtualJoystick(
    modifier: Modifier = Modifier,
    onMove: (Float, Float) -> Unit,
) {
    var knobOffset by remember { mutableStateOf(Offset.Zero) }
    val maxPx = 92f

    Box(
        modifier = modifier
            .size(116.dp)
            .clip(CircleShape)
            .background(ObsidianNight.copy(alpha = 0.42f))
            .border(1.5.dp, SnowWhite.copy(alpha = 0.35f), CircleShape)
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { _ -> },
                    onDragEnd = {
                        knobOffset = Offset.Zero
                        onMove(0f, 0f)
                    },
                    onDragCancel = {
                        knobOffset = Offset.Zero
                        onMove(0f, 0f)
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        val next = knobOffset + dragAmount
                        val len = hypot(next.x, next.y)
                        val clamped = if (len > maxPx) Offset(next.x / len * maxPx, next.y / len * maxPx) else next
                        knobOffset = clamped
                        // Invert Y so dragging UP moves forward (+1)
                        onMove(clamped.x / maxPx, -clamped.y / maxPx)
                    },
                )
            }
            .testTag("virtual_joystick"),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .offset { IntOffset(knobOffset.x.roundToInt(), knobOffset.y.roundToInt()) }
                .size(46.dp)
                .clip(CircleShape)
                .background(SaffronGold.copy(alpha = 0.78f))
                .border(2.dp, SnowWhite, CircleShape),
        )
    }
}

@Composable
private fun HoldFireButton(
    onHoldChanged: (Boolean) -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    LaunchedEffect(pressed) { onHoldChanged(pressed) }
    DisposableEffect(Unit) { onDispose { onHoldChanged(false) } }

    Surface(
        shape = CircleShape,
        color = if (pressed) SaffronGold else NepalCrimson.copy(alpha = 0.90f),
        border = BorderStroke(2.5.dp, if (pressed) SnowWhite else SaffronGold),
        modifier = Modifier
            .size(72.dp)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {},
            )
            .testTag("fire_button"),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = "FIRE",
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp, fontWeight = FontWeight.Bold),
                color = if (pressed) ObsidianNight else SnowWhite,
            )
        }
    }
}

@Composable
private fun CircleActionButton(
    icon: ImageVector,
    label: String,
    color: Color,
    contentColor: Color,
    size: Dp,
    testTag: String,
    onClick: () -> Unit,
) {
    Surface(
        shape = CircleShape,
        color = color,
        border = BorderStroke(1.2.dp, contentColor.copy(alpha = 0.55f)),
        modifier = Modifier
            .size(size.coerceAtLeast(48.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(icon, contentDescription = label, tint = contentColor, modifier = Modifier.size(18.dp))
            Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = contentColor, maxLines = 1)
        }
    }
}

@Composable
private fun ActionPillButton(
    icon: ImageVector,
    label: String,
    tint: Color,
    testTag: String,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = SlateSurface.copy(alpha = 0.92f),
        border = BorderStroke(1.5.dp, tint),
        modifier = Modifier
            .height(48.dp)
            .clickable(onClick = onClick)
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(18.dp))
            Text(label, style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.sp), color = SnowWhite, maxLines = 1)
        }
    }
}

@Composable
private fun HudBadge(label: String, value: String, accent: Color) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = ObsidianNight.copy(alpha = 0.78f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.6f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = MistGrey)
            Text(value, style = MaterialTheme.typography.titleMedium, color = accent)
        }
    }
}

@Composable
private fun CompassStrip(yawRad: Float) {
    val deg = (((Math.toDegrees(yawRad.toDouble()) % 360) + 360) % 360).toInt()
    val cardinal = when {
        deg < 23 || deg >= 338 -> "N"
        deg < 68 -> "NE"
        deg < 113 -> "E"
        deg < 158 -> "SE"
        deg < 203 -> "S"
        deg < 248 -> "SW"
        deg < 293 -> "W"
        else -> "NW"
    }
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = ObsidianNight.copy(alpha = 0.68f),
        border = BorderStroke(1.dp, SlateBorder),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 3.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("$cardinal", style = MaterialTheme.typography.labelLarge, color = SaffronGold)
            Text("$deg°", style = MaterialTheme.typography.labelSmall, color = SnowWhite)
        }
    }
}

@Composable
private fun LiveMinimap(hud: GameHudSnapshot, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xCC16241B))
            .border(1.5.dp, SaffronGold.copy(alpha = 0.65f), RoundedCornerShape(12.dp)),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val scale = size.minDimension / (NepalWorld.PLAYABLE_HALF * 2f)
            val cx = size.width / 2f
            val cy = size.height / 2f
            fun mx(wx: Float) = cx + wx * scale
            fun my(wz: Float) = cy + wz * scale

            // River spline
            val riverPath = Path()
            for (i in -18..18) {
                val rx = i * 10f
                val rz = NepalWorld.riverCenterZ(rx)
                if (i == -18) riverPath.moveTo(mx(rx), my(rz))
                else riverPath.lineTo(mx(rx), my(rz))
            }
            drawPath(riverPath, color = Color(0xFF219EBC), style = Stroke(width = 4.dp.toPx()))

            // Bridges
            for (b in NepalWorld.bridges) {
                drawLine(Color(0xFF9C6644), Offset(mx(b.startX), my(b.startZ)), Offset(mx(b.endX), my(b.endZ)), strokeWidth = 3.dp.toPx())
            }

            // Village dots
            for (v in NepalWorld.villages) {
                drawCircle(Color(0xFF8C7A6B).copy(alpha = 0.5f), radius = v.radius * scale * 0.6f, center = Offset(mx(v.centerX), my(v.centerZ)))
            }

            // Next Safe Zone (white dashed-style thin circle)
            drawCircle(
                SnowWhite.copy(alpha = 0.85f),
                radius = hud.nextZoneRadius * scale,
                center = Offset(mx(hud.nextZoneCenterX), my(hud.nextZoneCenterZ)),
                style = Stroke(1.2.dp.toPx()),
            )
            // Current Storm Wall (crimson-orange ring)
            drawCircle(
                DangerRed,
                radius = hud.zoneRadius * scale,
                center = Offset(mx(hud.zoneCenterX), my(hud.zoneCenterZ)),
                style = Stroke(2.dp.toPx()),
            )

            // Blips
            for (blip in hud.blips) {
                val pos = Offset(mx(blip.x), my(blip.z))
                when (blip.type) {
                    BlipType.TEMPLE -> drawCircle(SaffronGold, radius = 4.dp.toPx(), center = pos)
                    BlipType.VEHICLE -> drawCircle(Color(0xFF8ECAE6), radius = 2.4.dp.toPx(), center = pos)
                    BlipType.TEAMMATE -> drawCircle(HealthGreen, radius = 3.dp.toPx(), center = pos)
                    BlipType.ENEMY -> drawCircle(DangerRed, radius = 3.dp.toPx(), center = pos)
                    BlipType.LOOT -> drawCircle(Color.Yellow, radius = 1.8.dp.toPx(), center = pos)
                }
            }

            // Player directional marker
            val px = mx(hud.playerX)
            val py = my(hud.playerZ)
            val tipX = px + sin(hud.playerYaw) * 7.dp.toPx()
            val tipY = py + cos(hud.playerYaw) * 7.dp.toPx()
            drawCircle(SnowWhite, radius = 3.5.dp.toPx(), center = Offset(px, py))
            drawLine(SaffronGold, Offset(px, py), Offset(tipX, tipY), strokeWidth = 2.dp.toPx())
        }
    }
}
