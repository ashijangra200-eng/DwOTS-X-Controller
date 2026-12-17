package com.framegen.mobile

import android.content.Context
import android.content.pm.PackageManager
import rikka.shizuku.Shizuku

/** Best-effort SurfaceFlinger presented-frame estimate. Requires Shizuku ADB permission. */
object SurfaceFlingerFps {
    fun read(context: Context): String {
        return try {
            if (!Shizuku.pingBinder()) return "Start Shizuku"
            if (Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) return "Grant Shizuku"
            val pkg = listOf("com.pubg.imobile", "com.tencent.ig").firstOrNull { installed(context, it) } ?: return "Game not installed"
            val layers = command("dumpsys SurfaceFlinger --list").lineSequence().filter { it.contains(pkg, true) }.sortedByDescending { if (it.contains("SurfaceView", true)) 2 else 1 }.take(4).toList()
            for (layer in layers) {
                val rows = command("dumpsys SurfaceFlinger --latency \"$layer\"").lineSequence().drop(1)
                val times = rows.mapNotNull { it.trim().split(Regex("\\s+")).getOrNull(1)?.toLongOrNull()?.takeIf { n -> n > 0L } }.distinct().toList()
                if (times.size >= 3) {
                    val first = times.first(); val last = times.last()
                    val recent = times.filter { last - it <= 2_000_000_000L }
                    if (recent.size >= 3) {
                        val fps = (recent.size - 1) * 1_000_000_000.0 / (recent.last() - recent.first()).coerceAtLeast(1L)
                        if (fps in 1.0..240.0) return String.format("%.0f FPS*", fps)
                    }
                }
            }
            "No frame data"
        } catch (_: SecurityException) { "Grant Shizuku" } catch (_: Exception) { "Probe unavailable" }
    }
    private fun command(command: String): String {
        val method = Shizuku::class.java.getDeclaredMethod("newProcess", Array<String>::class.java, Array<String>::class.java, String::class.java)
        method.isAccessible = true
        val p = method.invoke(null, arrayOf("sh", "-c", command), null, null) as Process
        val output = p.inputStream.bufferedReader().use { it.readText() }
        runCatching { p.waitFor() }
        return output
    }
    private fun installed(c: Context, p: String) = runCatching { c.packageManager.getPackageInfo(p, 0); true }.getOrDefault(false)
}