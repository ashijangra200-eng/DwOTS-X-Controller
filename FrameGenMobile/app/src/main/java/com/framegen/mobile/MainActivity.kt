package com.framegen.mobile

import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Bg = Color(0xFF050505)
private val Panel = Color(0xFF202020)
private val Green = Color(0xFF00C66A)
private val Muted = Color(0xFFAAAAAA)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(
                background = Bg,
                surface = Panel,
                primary = Green,
                onBackground = Color.White,
                onSurface = Color.White
            )) {
                Surface(modifier = Modifier.fillMaxSize(), color = Bg) {
                    FrameGenDashboard()
                }
            }
        }
    }
}

@Composable
private fun FrameGenDashboard() {
    val context = LocalContext.current
    var inputFps by remember { mutableFloatStateOf(90f) }
    var targetFps by remember { mutableFloatStateOf(120f) }
    val displayHz = remember {
        runCatching {
            if (Build.VERSION.SDK_INT >= 30) context.display?.mode?.refreshRate
            else null
        }.getOrNull()
    }
    val generated = (targetFps - inputFps).coerceAtLeast(0f)

    Column(
        modifier = Modifier.fillMaxSize().background(Bg)
            .verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Text("FrameGen Mobile", fontSize = 32.sp, fontWeight = FontWeight.Bold)
        Text(
            "DEVELOPMENT BUILD  •  DEVICE PROFILE",
            color = Green,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            MetricCard("INPUT FPS", inputFps.toInt().toString(), Modifier.weight(1f))
            MetricCard("TARGET FPS", targetFps.toInt().toString(), Modifier.weight(1f))
        }

        SectionTitle("Frame generation target")
        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(20.dp)) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Input frame rate", color = Muted)
                    Text("${inputFps.toInt()} FPS", color = Green, fontWeight = FontWeight.Bold)
                }
                Slider(value = inputFps, onValueChange = { inputFps = it }, valueRange = 30f..120f)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Output target", color = Muted)
                    Text("${targetFps.toInt()} FPS", color = Green, fontWeight = FontWeight.Bold)
                }
                Slider(value = targetFps, onValueChange = { targetFps = it }, valueRange = 30f..144f)
                Text(
                    "Requested extra frames: ${generated.toInt()} per second",
                    color = Color.White,
                    fontSize = 14.sp
                )
                Text(
                    "This is a target calculation only. The app is not generating or inserting frames yet.",
                    color = Muted,
                    fontSize = 12.sp
                )
            }
        }

        SectionTitle("Hardware")
        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(20.dp)) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                InfoRow("Device", Build.MODEL ?: "Unknown")
                InfoRow("Manufacturer", Build.MANUFACTURER ?: "Unknown")
                InfoRow("Android", Build.VERSION.RELEASE ?: "Unknown")
                InfoRow("SDK", Build.VERSION.SDK_INT.toString())
                InfoRow("Display mode", displayHz?.let { "${it.toInt()} Hz reported" } ?: "Unavailable")
                InfoRow("Root requirement", "Not required for this dashboard")
                InfoRow("Frame engine", "Not integrated")
            }
        }

        SectionTitle("Engine status")
        Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF17251D)), shape = RoundedCornerShape(20.dp)) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("NOT ACTIVE", color = Green, fontWeight = FontWeight.Bold)
                Text(
                    "A normal Android app cannot universally intercept a game's rendered frames and insert interpolated frames into its display stream. A real engine needs a supported game/rendering integration or privileged system/vendor support.",
                    color = Color.White,
                    fontSize = 14.sp,
                    lineHeight = 21.sp
                )
            }
        }

        Text(
            "Device profile preset: Poco X6 Pro • Dimensity 8300 Ultra • Mali-G615 MC6",
            color = Muted,
            fontSize = 12.sp
        )
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun MetricCard(label: String, value: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.height(132.dp),
        colors = CardDefaults.cardColors(containerColor = Panel),
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(value, color = Green, fontSize = 38.sp, fontWeight = FontWeight.Bold)
            Text(label, color = Muted, fontSize = 13.sp)
        }
    }
}

@Composable
private fun SectionTitle(value: String) {
    Text(value, fontSize = 22.sp, fontWeight = FontWeight.Bold)
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = Muted, fontSize = 14.sp)
        Text(value, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
    }
}
