package com.framegen.mobile

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

private val Bg = Color(0xFF080A0B)
private val Panel = Color(0xFF171B1E)
private val Accent = Color(0xFF69E6A3)
private val Muted = Color(0xFF9AA5A0)
private const val BGMI = "com.pubg.imobile"
private const val PUBG_GLOBAL = "com.tencent.ig"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(
                background = Bg,
                surface = Panel,
                primary = Accent,
                onBackground = Color.White,
                onSurface = Color.White
            )) {
                Surface(Modifier.fillMaxSize(), color = Bg) {
                    FrameGenDashboard()
                }
            }
        }
    }
}

@Composable
private fun FrameGenDashboard() {
    val context = LocalContext.current
    var batteryPercent by remember { mutableStateOf("Reading…") }
    var batteryTemp by remember { mutableStateOf("Reading…") }
    var thermal by remember { mutableStateOf("Checking…") }
    var foregroundGame by remember { mutableStateOf("Not detected") }
    var usageAllowed by remember { mutableStateOf(hasUsageAccess(context)) }
    var displayHz by remember { mutableStateOf(readDisplayHz(context)) }

    val projectionManager = remember { context.getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager }
    val captureLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK && result.data != null) {
            val captureIntent = Intent(context, CaptureService::class.java).apply {
                action = CaptureService.ACTION_START
                putExtra(CaptureService.EXTRA_RESULT_CODE, result.resultCode)
                putExtra(CaptureService.EXTRA_RESULT_DATA, result.data)
            }
            androidx.core.content.ContextCompat.startForegroundService(context, captureIntent)
        }
    }

    LaunchedEffect(Unit) {
        while (true) {
            val battery = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            if (battery != null) {
                val level = battery.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                val scale = battery.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
                batteryPercent = if (level >= 0 && scale > 0) "${(level * 100) / scale}%" else "Unavailable"
                val temp = battery.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, -1)
                batteryTemp = if (temp >= 0) String.format("%.1f °C", temp / 10f) else "Unavailable"
            }
            val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
            thermal = if (Build.VERSION.SDK_INT >= 29) thermalLabel(pm.currentThermalStatus) else "API unavailable"
            displayHz = readDisplayHz(context)
            usageAllowed = hasUsageAccess(context)
            foregroundGame = if (usageAllowed) detectGame(context) else "Permission needed"
            delay(1500)
        }
    }

    Column(
        Modifier.fillMaxSize().background(Bg).verticalScroll(rememberScrollState()).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("FrameGen Mobile", fontSize = 29.sp, fontWeight = FontWeight.Bold, color = Color.White)
        Text("POCO X6 PRO PROFILE  •  NO ADS  •  NO ROOT", color = Accent, fontSize = 11.sp, fontWeight = FontWeight.Bold)

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Metric("INPUT", "90 FPS", Modifier.weight(1f))
            Metric("TARGET", "120 FPS", Modifier.weight(1f))
        }

        PanelCard("BGMI / PUBG launcher") {
            Text("Detected game: $foregroundGame", color = if (foregroundGame == "Not detected") Muted else Accent, fontSize = 14.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { launchGame(context, BGMI) }, colors = ButtonDefaults.buttonColors(containerColor = Accent)) {
                    Text("Open BGMI", color = Color(0xFF07130C))
                }
                Button(onClick = { launchGame(context, PUBG_GLOBAL) }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF303A35))) {
                    Text("PUBG Global", color = Color.White)
                }
            }
            if (!usageAllowed) {
                Text("Allow Usage Access to enable automatic game detection.", color = Muted, fontSize = 12.sp)
                Button(onClick = { context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) }) {
                    Text("Grant Usage Access")
                }
            }
        }

        PanelCard("Live device monitor") {
            InfoRow("Battery", batteryPercent)
            InfoRow("Battery temperature", batteryTemp)
            InfoRow("Android thermal state", thermal)
            InfoRow("Display refresh mode", displayHz)
            InfoRow("CPU cores", Runtime.getRuntime().availableProcessors().toString())
            InfoRow("GPU telemetry", "Not exposed to regular apps")
        }

        PanelCard("Capture diagnostics") {
            Text("User-approved screen capture. Measures captured frames per second, not BGMI render FPS or generated FPS.", color = Muted, fontSize = 12.sp, lineHeight = 18.sp)
            Button(onClick = { captureLauncher.launch(projectionManager.createScreenCaptureIntent()) }, colors = ButtonDefaults.buttonColors(containerColor = Accent)) {
                Text("Start capture diagnostics", color = Color(0xFF07130C))
            }
            Button(onClick = { context.startService(Intent(context, CaptureService::class.java).setAction(CaptureService.ACTION_STOP)) }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF303A35))) {
                Text("Stop capture", color = Color.White)
            }
        }

        PanelCard("Frame & performance controls") {
            StatusPill("LSFG FRAME INTERPOLATION", "ENGINE NOT INTEGRATED")
            Text(
                "This app cannot capture BGMI's private render frames or inject interpolated frames into the system display using public, non-root Android APIs. The 90 → 120 FPS target is not active.",
                color = Color.White, fontSize = 13.sp, lineHeight = 19.sp
            )
            StatusPill("IN-GAME FPS METER", "NOT AVAILABLE")
            Text(
                "Android exposes the display refresh mode, not a reliable per-game FPS counter to ordinary apps. A 120 Hz display does not prove BGMI is rendering at 120 FPS.",
                color = Muted, fontSize = 12.sp, lineHeight = 18.sp
            )
            Button(
                onClick = { context.startActivity(Intent(Settings.ACTION_DISPLAY_SETTINGS)) },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF303A35))
            ) { Text("Open display settings", color = Color.White) }
            Button(
                onClick = { context.startActivity(Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS)) },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF303A35))
            ) { Text("Open battery settings", color = Color.White) }
        }

        Text(
            "Monitoring is best-effort. Battery temperature is the battery sensor, not CPU/GPU temperature. Performance controls that require Xiaomi system privileges are not simulated.",
            color = Muted, fontSize = 11.sp, lineHeight = 16.sp
        )
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun Metric(label: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier.height(104.dp), colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(18.dp)) {
        Column(Modifier.fillMaxSize().padding(15.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Text(value, color = Accent, fontSize = 29.sp, fontWeight = FontWeight.Bold)
            Text(label, color = Muted, fontSize = 11.sp)
        }
    }
}

@Composable
private fun PanelCard(title: String, content: @Composable () -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(18.dp)) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
            Text(title, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
            content()
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = Muted, fontSize = 13.sp)
        Text(value, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun StatusPill(label: String, status: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        Text(status, color = Color(0xFFFFC078), fontSize = 10.sp, fontWeight = FontWeight.Bold)
    }
}

private fun hasUsageAccess(context: Context): Boolean {
    val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
    val mode = if (Build.VERSION.SDK_INT >= 29) {
        appOps.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, android.os.Process.myUid(), context.packageName)
    } else {
        @Suppress("DEPRECATION")
        appOps.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, android.os.Process.myUid(), context.packageName)
    }
    return mode == AppOpsManager.MODE_ALLOWED
}

private fun detectGame(context: Context): String {
    val manager = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
    val now = System.currentTimeMillis()
    val events = manager.queryEvents(now - 12_000, now)
    val event = UsageEvents.Event()
    var found: String? = null
    while (events.hasNextEvent()) {
        events.getNextEvent(event)
        val isForeground = if (Build.VERSION.SDK_INT >= 29) {
            event.eventType == UsageEvents.Event.ACTIVITY_RESUMED
        } else {
            @Suppress("DEPRECATION")
            event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND
        }
        if (isForeground && (event.packageName == BGMI || event.packageName == PUBG_GLOBAL)) {
            found = event.packageName
        }
    }
    return when (found) {
        BGMI -> "BGMI is in foreground"
        PUBG_GLOBAL -> "PUBG Mobile is in foreground"
        else -> "Not detected"
    }
}

private fun launchGame(context: Context, packageName: String) {
    val launch = context.packageManager.getLaunchIntentForPackage(packageName)
    if (launch != null) {
        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(launch)
    } else {
        val market = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$packageName"))
        market.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(market) }
    }
}

private fun readDisplayHz(context: Context): String {
    return runCatching {
        val rate = if (Build.VERSION.SDK_INT >= 30) context.display?.mode?.refreshRate else null
        rate?.let { String.format("%.0f Hz", it) } ?: "Unavailable"
    }.getOrDefault("Unavailable")
}

private fun thermalLabel(status: Int): String = when (status) {
    PowerManager.THERMAL_STATUS_NONE -> "Normal"
    PowerManager.THERMAL_STATUS_LIGHT -> "Light"
    PowerManager.THERMAL_STATUS_MODERATE -> "Moderate"
    PowerManager.THERMAL_STATUS_SEVERE -> "Severe"
    PowerManager.THERMAL_STATUS_CRITICAL -> "Critical"
    PowerManager.THERMAL_STATUS_EMERGENCY -> "Emergency"
    PowerManager.THERMAL_STATUS_SHUTDOWN -> "Shutdown"
    else -> "Unknown"
}
