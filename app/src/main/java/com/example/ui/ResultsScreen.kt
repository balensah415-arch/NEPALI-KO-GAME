package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.game.GameHudSnapshot
import com.example.game.MatchPhase
import com.example.ui.theme.MistGrey
import com.example.ui.theme.NepalCrimson
import com.example.ui.theme.ObsidianNight
import com.example.ui.theme.SaffronGold
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SnowWhite

@Composable
fun ResultsScreen(
    snapshot: GameHudSnapshot,
    onPlayAgain: () -> Unit,
    onReturnLobby: () -> Unit,
) {
    val victory = snapshot.phase == MatchPhase.VICTORY
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_shiva_temple_art)
    } else null

    Box(modifier = Modifier.fillMaxSize().background(ObsidianNight)) {
        AsyncImage(
            model = R.drawable.img_shiva_temple_art,
            contentDescription = "Mahadev Temple victory artwork",
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(ObsidianNight.copy(alpha = 0.65f), ObsidianNight.copy(alpha = 0.88f)),
                    ),
                ),
        )

        Surface(
            shape = RoundedCornerShape(20.dp),
            color = SlateSurface.copy(alpha = 0.90f),
            border = BorderStroke(2.dp, if (victory) SaffronGold else NepalCrimson),
            modifier = Modifier
                .align(Alignment.Center)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .width(500.dp),
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "#${snapshot.placement} / ${snapshot.totalFighters}",
                    style = MaterialTheme.typography.headlineMedium,
                    color = if (victory) SaffronGold else NepalCrimson,
                )
                Text(
                    text = if (victory) "SAGARMATHA CHAMPION!" else "FALLEN IN KAILASH VALLEY",
                    style = MaterialTheme.typography.displayLarge.copy(fontSize = MaterialTheme.typography.headlineMedium.fontSize),
                    color = SnowWhite,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ResultStat("KILLS", "${snapshot.kills}", Modifier.weight(1f))
                    ResultStat("DAMAGE", "${snapshot.damageDealt}", Modifier.weight(1f))
                    ResultStat("SURVIVED", "${snapshot.survivalSec / 60}m ${snapshot.survivalSec % 60}s", Modifier.weight(1f))
                    ResultStat("SHIVA RECALL", if (snapshot.recalledOnce) "USED" else "BLESSED", Modifier.weight(1f))
                }

                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OutlinedButton(
                        onClick = onReturnLobby,
                        border = BorderStroke(1.dp, SlateBorder),
                        modifier = Modifier.weight(1f).height(50.dp).testTag("results_lobby_button"),
                    ) {
                        Text("LOBBY", color = MistGrey)
                    }
                    Button(
                        onClick = onPlayAgain,
                        colors = ButtonDefaults.buttonColors(containerColor = SaffronGold, contentColor = ObsidianNight),
                        modifier = Modifier.weight(1.3f).height(50.dp).testTag("results_play_again_button"),
                    ) {
                        Text("PLAY AGAIN")
                    }
                }
            }
        }
    }
}

@Composable
private fun ResultStat(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = ObsidianNight.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, SlateBorder),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MistGrey)
            Text(value, style = MaterialTheme.typography.titleLarge, color = SaffronGold)
        }
    }
}
