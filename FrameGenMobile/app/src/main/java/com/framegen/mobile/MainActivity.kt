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
import android.widget.Toast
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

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
    var battery by remember { mutableStateOf("…") }
    var temp by remember { mutableStateOf("…") }
    var thermal by remember { mutableStateOf("…") }
    var refresh by remember { mutableStateOf(readDisplayHz(context)) }
    var game by remember { mutableStateOf("BGMI") }
    var usageAllowed by remember { mutableStateOf(hasUsageAccess(context)) }
    var overlayAllowed by remember { mutableStateOf(Settings.canDrawOverlays(context)) }
    var vulkanInfo by remember { mutableStateOf("Checking Vulkan GPU capabilities…") }

    LaunchedEffect(Unit) {
        vulkanInfo = withContext(Dispatchers.IO) { VulkanProbe.run() }
    }

    LaunchedEffect(Unit) {
        while (true) {
            val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            if (intent != null) {
                val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
                battery = if (level >= 0 && scale > 0) "${level * 100 / scale}%" else "Unavailable"
                val t = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, -1)
                temp = if (t >= 0) String.format("%.1f°C", t / 10f) else "Unavailable"
            }
            val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
            thermal = if (Build.VERSION.SDK_INT >= 29) thermalLabel(pm.currentThermalStatus) else "Unavailable"
            refresh = readDisplayHz(context)
            usageAllowed = hasUsageAccess(context)
            overlayAllowed = Settings.canDrawOverlays(context)
            delay(2000)
        }
    }

    Column(
        Modifier.fillMaxSize().background(Bg).verticalScroll(rememberScrollState()).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("🛡", fontSize = 27.sp)
            Column {
                Text("Security X", color = Color.White, fontSize = 27.sp, fontWeight = FontWeight.Bold)
                Text("GAMING CENTER  •  POCO X6 PRO", color = Accent, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
        }
        PanelCard("Game Turbo") {
            Text("Choose your game", color = Muted, fontSize = 12.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { game = "BGMI" }, colors = ButtonDefaults.buttonColors(containerColor = if (game == "BGMI") Accent else Color(0xFF303A35))) {
                    Text("BGMI", color = if (game == "BGMI") Color(0xFF07130C) else Color.White)
                }
                Button(onClick = { game = "PUBG Global" }, colors = ButtonDefaults.buttonColors(containerColor = if (game == "PUBG Global") Accent else Color(0xFF303A35))) {
                    Text("PUBG Global", color = if (game == "PUBG Global") Color(0xFF07130C) else Color.White)
                }
            }
            Button(onClick = { launchGame(context, if (game == "BGMI") BGMI else PUBG_GLOBAL) }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Accent)) {
                Text("LAUNCH $game", color = Color(0xFF07130C), fontWeight = FontWeight.Bold)
            }
        }
        PanelCard("Frame rate & display") {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text("Display refresh", color = Muted, fontSize = 12.sp)
                    Text(refresh, color = Accent, fontSize = 25.sp, fontWeight = FontWeight.Bold)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("Target", color = Muted, fontSize = 12.sp)
                    Text("120 Hz", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Bold)
                }
            }
            Text("A 120 Hz panel does not mean BGMI renders at 120 FPS. Actual game FPS is controlled by the game, device profile and thermal limits.", color = Muted, fontSize = 12.sp, lineHeight = 17.sp)
            Button(onClick = { context.startActivity(Intent(Settings.ACTION_DISPLAY_SETTINGS)) }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF303A35))) {
                Text("OPEN DISPLAY SETTINGS", color = Color.White)
            }
        }
        PanelCard("Performance monitor") {
            InfoRow("Battery", battery)
            InfoRow("Battery temperature", temp)
            InfoRow("Thermal status", thermal)
            InfoRow("CPU cores", Runtime.getRuntime().availableProcessors().toString())
            InfoRow("GPU frequency / load", "Not exposed to normal apps")
            InfoRow("Live game FPS", "Not yet available")
        }
        PanelCard("Gaming optimizations") {
            Text("These shortcuts open Android settings. They do not silently overclock the chipset or change BGMI's FPS limit.", color = Muted, fontSize = 12.sp, lineHeight = 17.sp)
            Button(onClick = { context.startActivity(Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS)) }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF303A35))) {
                Text("BATTERY / POWER SETTINGS", color = Color.White)
            }
            Button(onClick = { context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}"))) }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF303A35))) {
                Text("APP PERMISSIONS", color = Color.White)
            }
            if (!usageAllowed) {
                Button(onClick = { context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) }, modifier = Modifier.fillMaxWidth()) {
                    Text("ENABLE GAME DETECTION")
                }
            } else {
                Text("Game detection permission: enabled", color = Accent, fontSize = 12.sp)
            }
        }
        PanelCard("Floating gaming monitor") {
            Text("Show a compact panel over BGMI with display refresh, battery temperature and thermal status.", color = Muted, fontSize = 12.sp, lineHeight = 17.sp)
            Text("True in-game FPS is not exposed to ordinary non-root apps on this device. The overlay will label it unavailable rather than invent a number.", color = Color(0xFFFFC078), fontSize = 11.sp, lineHeight = 16.sp)
            Button(onClick = {
                if (Settings.canDrawOverlays(context)) {
                    val serviceIntent = Intent(context, OverlayService::class.java).setAction(OverlayService.ACTION_START)
                    if (Build.VERSION.SDK_INT >= 26) context.startForegroundService(serviceIntent) else context.startService(serviceIntent)
                    Toast.makeText(context, "Floating monitor started", Toast.LENGTH_SHORT).show()
                } else {
                    context.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${context.packageName}")))
                }
            }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Accent)) {
                Text(if (overlayAllowed) "START FLOATING MONITOR" else "ALLOW DISPLAY OVER OTHER APPS", color = Color(0xFF07130C), fontWeight = FontWeight.Bold)
            }
            Button(onClick = {
                context.startService(Intent(context, OverlayService::class.java).setAction(OverlayService.ACTION_STOP))
            }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF303A35))) {
                Text("STOP FLOATING MONITOR", color = Color.White)
            }
        }
        PanelCard("Game FPS access (Shizuku)") {
            Text("Install and start Shizuku with Wireless debugging, then grant FrameGen Mobile permission. The overlay will try to read BGMI SurfaceFlinger presented-frame timestamps. Readings marked * are estimates; HyperOS may block this data.", color = Muted, fontSize = 12.sp, lineHeight = 17.sp)
            Button(onClick = {
                runCatching {
                    if (!rikka.shizuku.Shizuku.pingBinder()) context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://shizuku.rikka.app/download/")))
                    else if (rikka.shizuku.Shizuku.checkSelfPermission() != android.content.pm.PackageManager.PERMISSION_GRANTED) rikka.shizuku.Shizuku.requestPermission(1001)
                    else Toast.makeText(context, "Shizuku access is already granted. Restart the floating monitor.", Toast.LENGTH_LONG).show()
                }.onFailure { Toast.makeText(context, "Start Shizuku first", Toast.LENGTH_SHORT).show() }
            }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Accent)) {
                Text("SET UP GAME FPS ACCESS", color = Color(0xFF07130C), fontWeight = FontWeight.Bold)
            }
        }
        PanelCard("Vulkan GPU diagnostic") {
            InfoRow("Device", "${Build.MANUFACTURER} ${Build.MODEL}")
            InfoRow("SoC", Build.SOC_MODEL.takeIf { it.isNotBlank() } ?: "Not reported")
            Text(vulkanInfo, color = Color.White, fontSize = 12.sp, lineHeight = 18.sp)
            Text("This probes Vulkan directly; it does not yet benchmark RIFE or prove live BGMI frame insertion is possible.", color = Muted, fontSize = 11.sp, lineHeight = 16.sp)
        }
        PanelCard("Frame generation") {
            StatusPill("LSFG / FRAME INTERPOLATION", "NOT INTEGRATED")
            Text("No fake FPS switch: generating and inserting frames into BGMI requires a compatible rendering pipeline and device-level support. This build does not claim to do that.", color = Muted, fontSize = 12.sp, lineHeight = 18.sp)
        }
        Text("Security X is an independent companion interface, not a replacement for Xiaomi Security. Keep the original system app installed.", color = Muted, fontSize = 10.sp, lineHeight = 15.sp)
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
    val launch = runCatching { context.packageManager.getLaunchIntentForPackage(packageName) }.getOrNull()
    if (launch == null) {
        val gameName = if (packageName == BGMI) "BGMI" else "PUBG Mobile"
        Toast.makeText(context, "$gameName not found. Check that it is installed and selected correctly.", Toast.LENGTH_LONG).show()
        return
    }
    launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
    runCatching { context.startActivity(launch) }.onFailure {
        Toast.makeText(context, "Couldn't launch game: ${it.localizedMessage ?: "unknown error"}", Toast.LENGTH_LONG).show()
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
