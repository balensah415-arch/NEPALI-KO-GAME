package com.example.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.TempleHindu
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.game.HeroClass
import com.example.game.MatchMode
import com.example.game.PlayerProfile
import com.example.ui.theme.MistGrey
import com.example.ui.theme.NepalCrimson
import com.example.ui.theme.ObsidianNight
import com.example.ui.theme.SaffronGold
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SnowWhite

@Composable
fun LobbyScreen(
    profile: PlayerProfile,
    selectedMode: MatchMode,
    onSelectHero: (HeroClass) -> Unit,
    onSelectMode: (MatchMode) -> Unit,
    onToggleAudio: () -> Unit,
    onOpenSettings: () -> Unit,
    onDeployClick: () -> Unit,
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_nepal_lobby_bg)
    } else {
        null
    }

    Box(modifier = Modifier.fillMaxSize().background(ObsidianNight)) {
        // Full-bleed Nepal Himalayan Valley background art
        AsyncImage(
            model = R.drawable.img_nepal_lobby_bg,
            contentDescription = "Kailash Valley Mahadev Temple and Shiva Statue",
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )

        // Subtle directional vignette for razor-sharp UI readability
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        colorStops = arrayOf(
                            0.0f to ObsidianNight.copy(alpha = 0.88f),
                            0.34f to ObsidianNight.copy(alpha = 0.42f),
                            0.66f to ObsidianNight.copy(alpha = 0.36f),
                            1.0f to ObsidianNight.copy(alpha = 0.88f),
                        ),
                    ),
                ),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to ObsidianNight.copy(alpha = 0.72f),
                            0.25f to Color.Transparent,
                            0.78f to Color.Transparent,
                            1.0f to ObsidianNight.copy(alpha = 0.82f),
                        ),
                    ),
                ),
        )

        // Landscape HUD-aligned main layout
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // TOP HEADER BAR
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(NepalCrimson)
                            .border(1.5.dp, SaffronGold, RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Default.TempleHindu,
                            contentDescription = "Mahadev emblem",
                            tint = SaffronGold,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "NEPALI BATTLE ROYALE",
                            style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp),
                            color = SnowWhite,
                            maxLines = 1,
                        )
                        Text(
                            text = "KAILASH VALLEY • 3D ARENA",
                            style = MaterialTheme.typography.labelSmall,
                            color = SaffronGold,
                            maxLines = 1,
                        )
                    }
                }

                // Career Stats + Audio & Settings
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    StatChip(Icons.Default.EmojiEvents, "${profile.wins} WINS", SaffronGold)
                    StatChip(Icons.Default.LocalFireDepartment, "${profile.totalKills} KILLS", NepalCrimson)
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = SlateSurface.copy(alpha = 0.82f),
                        border = BorderStroke(1.dp, SlateBorder),
                    ) {
                        Row {
                            IconButton(
                                onClick = onToggleAudio,
                                modifier = Modifier.testTag("lobby_audio_toggle"),
                            ) {
                                Icon(
                                    imageVector = if (profile.audioEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                                    contentDescription = "Toggle Audio",
                                    tint = if (profile.audioEnabled) SaffronGold else MistGrey,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            IconButton(
                                onClick = onOpenSettings,
                                modifier = Modifier.testTag("lobby_settings_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Settings,
                                    contentDescription = "Settings",
                                    tint = SnowWhite,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }
            }

            // MAIN 3-COLUMN LANDSCAPE ARENA
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // LEFT: Character Selection
                Column(
                    modifier = Modifier
                        .width(236.dp)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = "SELECT WARRIOR",
                        style = MaterialTheme.typography.labelLarge,
                        color = SaffronGold,
                        modifier = Modifier.padding(bottom = 6.dp),
                    )
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f, fill = false),
                    ) {
                        items(HeroClass.entries) { hero ->
                            val selected = hero == profile.selectedHero
                            val borderColor by animateColorAsState(
                                targetValue = if (selected) SaffronGold else SlateBorder.copy(alpha = 0.7f),
                                label = "hero_border",
                            )
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) SlateSurface.copy(alpha = 0.94f) else ObsidianNight.copy(alpha = 0.74f),
                                border = BorderStroke(if (selected) 2.dp else 1.dp, borderColor),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelectHero(hero) }
                                    .testTag("hero_card_${hero.id}"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(Color(hero.primaryColorHex))
                                            .border(2.dp, Color(hero.accentColorHex), CircleShape),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = hero.displayName.take(1),
                                            style = MaterialTheme.typography.titleMedium,
                                            color = SnowWhite,
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = hero.displayName,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = if (selected) SaffronGold else SnowWhite,
                                                maxLines = 1,
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = hero.title,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MistGrey,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        Text(
                                            text = hero.perkText,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = SnowWhite.copy(alpha = 0.85f),
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // CENTER: Clean Scenic Showcase + Landmark Callouts
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .padding(horizontal = 12.dp),
                    verticalArrangement = Arrangement.Bottom,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ObsidianNight.copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, SaffronGold.copy(alpha = 0.45f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            MiniStat(Icons.Default.Shield, "${profile.selectedHero.maxHp.toInt()} HP / ${profile.selectedHero.startArmor.toInt()} SH")
                            MiniStat(Icons.Default.Speed, "${(profile.selectedHero.moveSpeedMult * 100).toInt()}% SPD")
                            MiniStat(Icons.Default.TempleHindu, "Shiva Recall")
                        }
                    }
                }

                // RIGHT: Multiplayer Lobby, Mode Selector & Deploy Button
                Column(
                    modifier = Modifier
                        .width(236.dp)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.Center,
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = SlateSurface.copy(alpha = 0.88f),
                        border = BorderStroke(1.dp, SlateBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = "MATCH LOBBY",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = SaffronGold,
                                )
                                Text(
                                    text = profile.graphics.label + " GFX",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MistGrey,
                                )
                            }

                            // Solo / Duo / Squad selector
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                MatchMode.entries.forEach { mode ->
                                    val active = mode == selectedMode
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (active) NepalCrimson else ObsidianNight.copy(alpha = 0.7f),
                                        border = BorderStroke(1.dp, if (active) SaffronGold else SlateBorder),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .clickable { onSelectMode(mode) }
                                            .testTag("mode_${mode.name.lowercase()}"),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = mode.label,
                                                style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.sp),
                                                color = SnowWhite,
                                                maxLines = 1,
                                            )
                                        }
                                    }
                                }
                            }

                            // Active Squad Preview
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Default.Group,
                                        contentDescription = null,
                                        tint = MistGrey,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "${selectedMode.squadSize} SQUAD • 24 FIGHTERS",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MistGrey,
                                    )
                                }
                                Text(
                                    text = "1. ${profile.callsign} (YOU)",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                    color = SnowWhite,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (selectedMode.squadSize > 1) {
                                    Text(
                                        text = "+ ${selectedMode.squadSize - 1} Nepali AI Squadmates",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SaffronGold,
                                    )
                                }
                            }

                            // Primary DEPLOY Button
                            Button(
                                onClick = onDeployClick,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = SaffronGold,
                                    contentColor = ObsidianNight,
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("deploy_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(22.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "DEPLOY NOW",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                )
                            }
                        }
                    }
                }
            }

            // BOTTOM COMPACT FOOTER (Controls hint)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Mahadev Temple • Giant Shiva Statue • Suspension Bridges • Terraced Fields • Vehicles",
                    style = MaterialTheme.typography.labelSmall,
                    color = SnowWhite.copy(alpha = 0.78f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "Touch & PC WASD Supported",
                    style = MaterialTheme.typography.labelSmall,
                    color = SaffronGold.copy(alpha = 0.9f),
                )
            }
        }
    }
}

@Composable
private fun StatChip(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String, accent: Color) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = SlateSurface.copy(alpha = 0.84f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
            Text(text, style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.sp), color = SnowWhite, maxLines = 1)
        }
    }
}

@Composable
private fun MiniStat(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Icon(icon, contentDescription = null, tint = SaffronGold, modifier = Modifier.size(14.dp))
        Text(text, style = MaterialTheme.typography.labelSmall, color = SnowWhite, maxLines = 1)
    }
}
