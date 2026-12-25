package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.game.GraphicsQuality
import com.example.game.PlayerProfile
import com.example.ui.theme.MistGrey
import com.example.ui.theme.NepalCrimson
import com.example.ui.theme.ObsidianNight
import com.example.ui.theme.SaffronGold
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SnowWhite

@Composable
fun SettingsDialog(
    profile: PlayerProfile,
    onSave: (PlayerProfile) -> Unit,
    onDismiss: () -> Unit,
) {
    var callsign by remember { mutableStateOf(profile.callsign) }
    var graphics by remember { mutableStateOf(profile.graphics) }
    var audio by remember { mutableStateOf(profile.audioEnabled) }
    var sens by remember { mutableFloatStateOf(profile.sensitivity) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = SlateSurface,
            border = BorderStroke(1.5.dp, SaffronGold.copy(alpha = 0.55f)),
            modifier = Modifier.width(520.dp),
        ) {
            Row(
                modifier = Modifier.padding(18.dp),
                horizontalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("GAME SETTINGS", style = MaterialTheme.typography.titleLarge, color = SaffronGold)
                    OutlinedTextField(
                        value = callsign,
                        onValueChange = { callsign = it.take(16) },
                        label = { Text("Callsign") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("settings_callsign_input"),
                    )
                    Text("Graphics Preset (Low-End Optimization)", style = MaterialTheme.typography.labelSmall, color = MistGrey)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        GraphicsQuality.entries.forEach { q ->
                            val active = q == graphics
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (active) NepalCrimson else ObsidianNight,
                                border = BorderStroke(1.dp, if (active) SaffronGold else SlateBorder),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clickable { graphics = q }
                                    .testTag("gfx_${q.name.lowercase()}"),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(q.label, style = MaterialTheme.typography.labelLarge, color = SnowWhite)
                                }
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("Game Audio", style = MaterialTheme.typography.bodyLarge, color = SnowWhite)
                        Switch(checked = audio, onCheckedChange = { audio = it })
                    }
                    Column {
                        Text("Look Sensitivity: ${(sens * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = MistGrey)
                        Slider(
                            value = sens,
                            onValueChange = { sens = it },
                            valueRange = 0.4f..2.2f,
                            colors = SliderDefaults.colors(thumbColor = SaffronGold, activeTrackColor = SaffronGold),
                        )
                    }
                }

                // Right column: PC Keyboard & Mouse Controls Guide + Save
                Column(modifier = Modifier.weight(0.85f), verticalArrangement = Arrangement.SpaceBetween) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("PC & MOUSE CONTROLS", style = MaterialTheme.typography.labelLarge, color = SaffronGold)
                        KeyRow("WASD / Arrows", "Move / Drive")
                        KeyRow("Mouse Drag / Q,C", "Look Around")
                        KeyRow("F / Left Click", "Fire / Jump Plane")
                        KeyRow("Space", "Jump / Chute")
                        KeyRow("Shift", "Sprint / Boost")
                        KeyRow("E", "Drive / Pickup")
                        KeyRow("R", "Reload")
                        KeyRow("Z / Right Click", "Scope / ADS")
                        KeyRow("1 / 2 / 3", "Switch Weapon")
                        KeyRow("H", "Medkit")
                        KeyRow("P", "Shiva Recall")
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = {
                            onSave(
                                profile.copy(
                                    callsign = callsign.ifBlank { "GorkhaWarrior" },
                                    graphics = graphics,
                                    audioEnabled = audio,
                                    sensitivity = sens,
                                ),
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = SaffronGold, contentColor = ObsidianNight),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("settings_save_button"),
                    ) {
                        Text("SAVE & APPLY")
                    }
                }
            }
        }
    }
}

@Composable
private fun KeyRow(key: String, desc: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(key, style = MaterialTheme.typography.labelSmall, color = SnowWhite)
        Text(desc, style = MaterialTheme.typography.labelSmall, color = MistGrey)
    }
}
