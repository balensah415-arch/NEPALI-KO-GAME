package com.example.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.game.MatchMode
import com.example.ui.theme.MistGrey
import com.example.ui.theme.NepalCrimson
import com.example.ui.theme.ObsidianNight
import com.example.ui.theme.SaffronGold
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SnowWhite
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun MatchmakingOverlay(
    mode: MatchMode,
    onMatchReady: () -> Unit,
    onCancel: () -> Unit,
) {
    var playersFound by remember { mutableIntStateOf(6) }
    var countdown by remember { mutableIntStateOf(3) }
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_shiva_temple_art)
    } else null

    val sampleNames = remember {
        listOf("BirGorkha", "Everest_07", "PokharaBoy", "Sagarmatha", "KhukuriX", "LaliGurans", "SherpaKing", "MustangSniper")
    }

    LaunchedEffect(Unit) {
        while (playersFound < 24) {
            delay(180)
            playersFound = (playersFound + 3).coerceAtMost(24)
        }
        while (countdown > 0) {
            delay(500)
            countdown--
        }
        onMatchReady()
    }

    val spin = rememberInfiniteTransition(label = "radar")
    val angle by spin.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(2200, easing = LinearEasing), RepeatMode.Restart),
        label = "angle",
    )

    Box(modifier = Modifier.fillMaxSize().background(ObsidianNight)) {
        AsyncImage(
            model = R.drawable.img_shiva_temple_art,
            contentDescription = "Mahadev Temple matchmaking backdrop",
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(ObsidianNight.copy(alpha = 0.58f), ObsidianNight.copy(alpha = 0.90f)),
                    ),
                ),
        )

        Surface(
            shape = RoundedCornerShape(20.dp),
            color = SlateSurface.copy(alpha = 0.92f),
            border = BorderStroke(1.5.dp, SaffronGold.copy(alpha = 0.65f)),
            modifier = Modifier
                .align(Alignment.Center)
                .width(460.dp),
        ) {
            Row(
                modifier = Modifier.padding(20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                // Animated Himalayan radar ring
                Box(modifier = Modifier.size(110.dp), contentAlignment = Alignment.Center) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val c = Offset(size.width / 2f, size.height / 2f)
                        val r = size.minDimension / 2f - 6f
                        drawCircle(SlateBorder, radius = r, style = Stroke(2.dp.toPx()))
                        drawCircle(SaffronGold.copy(alpha = 0.35f), radius = r * 0.65f, style = Stroke(1.5.dp.toPx()))
                        drawCircle(SaffronGold.copy(alpha = 0.25f), radius = r * 0.32f, style = Stroke(1.dp.toPx()))
                        val rad = Math.toRadians(angle.toDouble())
                        val end = Offset(c.x + (cos(rad) * r).toFloat(), c.y + (sin(rad) * r).toFloat())
                        drawLine(SaffronGold, c, end, strokeWidth = 3.dp.toPx())
                        drawCircle(NepalCrimson, radius = 6.dp.toPx(), center = Offset(c.x + r * 0.38f, c.y - r * 0.25f))
                        drawCircle(SaffronGold, radius = 4.dp.toPx(), center = Offset(c.x - r * 0.28f, c.y + r * 0.42f))
                    }
                    Text(
                        text = "$playersFound/24",
                        style = MaterialTheme.typography.titleLarge,
                        color = SnowWhite,
                    )
                }

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (playersFound < 24) "MATCHMAKING • ${mode.label}" else "BOARDING CARGO PLANE",
                        style = MaterialTheme.typography.titleLarge,
                        color = SaffronGold,
                    )
                    Text(
                        text = "Kailash Valley • Local Arena (Bots + Squad)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MistGrey,
                    )
                    LinearProgressIndicator(
                        progress = { playersFound / 24f },
                        color = SaffronGold,
                        trackColor = SlateBorder,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp),
                    )
                    Text(
                        text = "Joined: ${sampleNames.take((playersFound / 3).coerceAtLeast(1)).joinToString(", ")}",
                        style = MaterialTheme.typography.labelSmall,
                        color = SnowWhite.copy(alpha = 0.85f),
                        maxLines = 1,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = onCancel,
                            border = BorderStroke(1.dp, SlateBorder),
                            modifier = Modifier.height(48.dp).testTag("matchmaking_cancel_button"),
                        ) {
                            Text("CANCEL", color = MistGrey)
                        }
                        Button(
                            onClick = onMatchReady,
                            colors = ButtonDefaults.buttonColors(containerColor = SaffronGold, contentColor = ObsidianNight),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("matchmaking_launch_button"),
                        ) {
                            Text(if (playersFound >= 24) "DROP ($countdown)" else "LAUNCH NOW")
                        }
                    }
                }
            }
        }
    }
}
