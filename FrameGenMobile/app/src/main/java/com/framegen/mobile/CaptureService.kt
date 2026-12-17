package com.framegen.mobile
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.IBinder
import android.util.DisplayMetrics
import android.view.WindowManager
import androidx.core.app.NotificationCompat

/** Counts frames delivered to a user-consented MediaProjection capture surface. */
class CaptureService : Service() {
    companion object {
        const val ACTION_START = "com.framegen.mobile.action.START_CAPTURE"
        const val ACTION_STOP = "com.framegen.mobile.action.STOP_CAPTURE"
        const val EXTRA_RESULT_CODE = "result_code"
        const val EXTRA_RESULT_DATA = "result_data"
        private const val CHANNEL_ID = "framegen_capture"
        private const val NOTIFICATION_ID = 42
    }
    private var projection: MediaProjection? = null
    private var virtualDisplay: VirtualDisplay? = null
    private var reader: ImageReader? = null
    private var frames = 0L
    private var previousFrames = 0L
    private var previousTime = 0L
    override fun onBind(intent: Intent?): IBinder? = null
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> stopCapture()
            ACTION_START -> startCapture(intent)
        }
        return START_NOT_STICKY
    }
    private fun startCapture(intent: Intent) {
        if (projection != null) return
        val code = intent.getIntExtra(EXTRA_RESULT_CODE, 0)
        @Suppress("DEPRECATION")
        val data: Intent? = if (Build.VERSION.SDK_INT >= 33) intent.getParcelableExtra(EXTRA_RESULT_DATA, Intent::class.java) else intent.getParcelableExtra(EXTRA_RESULT_DATA)
        if (code == 0 || data == null) { stopSelf(); return }
        createChannel()
        val note = notification("Screen capture diagnostics active")
        if (Build.VERSION.SDK_INT >= 29) startForeground(NOTIFICATION_ID, note, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION) else startForeground(NOTIFICATION_ID, note)
        try {
            val mgr = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
            projection = mgr.getMediaProjection(code, data)
            val dm = DisplayMetrics()
            @Suppress("DEPRECATION")
            (getSystemService(Context.WINDOW_SERVICE) as WindowManager).defaultDisplay.getRealMetrics(dm)
            val w = dm.widthPixels.coerceAtLeast(1)
            val h = dm.heightPixels.coerceAtLeast(1)
            reader = ImageReader.newInstance(w, h, PixelFormat.RGBA_8888, 3)
            reader?.setOnImageAvailableListener({ source ->
                val image = source.acquireLatestImage()
                if (image != null) { frames++; image.close(); reportRate() }
            }, null)
            projection?.registerCallback(object : MediaProjection.Callback() {
                override fun onStop() { stopCapture() }
            }, null)
            virtualDisplay = projection?.createVirtualDisplay("FrameGenCapture", w, h, dm.densityDpi, DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR, reader?.surface, null, null)
            if (virtualDisplay == null) stopCapture()
        } catch (_: Exception) { stopCapture() }
    }
    private fun reportRate() {
        val now = System.currentTimeMillis()
        if (previousTime == 0L) { previousTime = now; previousFrames = frames; return }
        val elapsed = now - previousTime
        if (elapsed >= 2000) {
            val fps = (frames - previousFrames) * 1000.0 / elapsed
            getSystemService(NotificationManager::class.java).notify(NOTIFICATION_ID, notification("Captured " + String.format("%.1f", fps) + " frames/s (not game FPS)"))
            previousTime = now; previousFrames = frames
        }
    }
    private fun notification(message: String): Notification =
        NotificationCompat.Builder(this, CHANNEL_ID).setContentTitle("FrameGen Mobile").setContentText(message).setSmallIcon(android.R.drawable.ic_menu_camera).setOngoing(true).setOnlyAlertOnce(true).build()
    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= 26) getSystemService(NotificationManager::class.java).createNotificationChannel(NotificationChannel(CHANNEL_ID, "Capture diagnostics", NotificationManager.IMPORTANCE_LOW))
    }
    private fun stopCapture() {
        virtualDisplay?.release(); virtualDisplay = null
        reader?.close(); reader = null
        projection?.stop(); projection = null
        stopForeground(STOP_FOREGROUND_REMOVE); stopSelf()
    }
    override fun onDestroy() {
        virtualDisplay?.release(); reader?.close(); projection?.stop(); projection = null
        super.onDestroy()
    }
}
