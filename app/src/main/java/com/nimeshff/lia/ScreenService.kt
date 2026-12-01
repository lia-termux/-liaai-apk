package com.nimeshff.lia

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.Image
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.util.Base64
import java.io.ByteArrayOutputStream

class ScreenService : Service() {
    companion object {
        @Volatile var active = false
        @Volatile var lastShot: String? = null
        private val lock = Any()
        private var proj: MediaProjection? = null
        private var reader: ImageReader? = null
        private var vd: VirtualDisplay? = null
        private var held: Image? = null
        private var w = 0
        private var h = 0

        fun capture(): String? {
            for (i in 0 until 10) {
                val s = grab()
                if (s != null) return s
                Thread.sleep(100)
            }
            return null
        }

        private fun grab(): String? = synchronized(lock) {
            val im = held ?: return@synchronized null
            try {
                val pl = im.planes[0]
                val pw = pl.rowStride / pl.pixelStride
                val bmp = Bitmap.createBitmap(pw, im.height, Bitmap.Config.ARGB_8888)
                bmp.copyPixelsFromBuffer(pl.buffer)
                val crop = Bitmap.createBitmap(bmp, 0, 0, im.width, im.height)
                val bos = ByteArrayOutputStream()
                crop.compress(Bitmap.CompressFormat.JPEG, 70, bos)
                "data:image/jpeg;base64," + Base64.encodeToString(bos.toByteArray(), Base64.NO_WRAP)
            } catch (e: Exception) { null }
        }

        fun teardown() {
            synchronized(lock) {
                try { held?.close() } catch (e: Exception) {}
                held = null
                try { vd?.release() } catch (e: Exception) {}
                vd = null
                try { reader?.close() } catch (e: Exception) {}
                reader = null
                val p = proj
                proj = null
                try { p?.stop() } catch (e: Exception) {}
                active = false
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun buildNote(): Notification {
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel("lia_screen", "LIA स्क्रीन शेयर", NotificationManager.IMPORTANCE_LOW))
        val stop = PendingIntent.getService(this, 3, Intent(this, ScreenService::class.java).setAction("STOP"),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        return Notification.Builder(this, "lia_screen")
            .setContentTitle("LIA स्क्रीन शेयर चालू है")
            .setContentText("रोकने के लिए बटन दबाएँ")
            .setSmallIcon(android.R.drawable.ic_menu_view)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "रोकें", stop)
            .setOngoing(true).build()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == "STOP") { stopSelf(); return START_NOT_STICKY }
        val n = buildNote()
        if (Build.VERSION.SDK_INT >= 29) startForeground(8, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION)
        else startForeground(8, n)
        val code = intent?.getIntExtra("code", 0) ?: 0
        @Suppress("DEPRECATION") val data = intent?.getParcelableExtra<Intent>("data")
        if (data == null) { stopSelf(); return START_NOT_STICKY }
        try {
            val mgr = getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
            val p = mgr.getMediaProjection(code, data)
            p.registerCallback(object : MediaProjection.Callback() {
                override fun onStop() { teardown() }
            }, Handler(Looper.getMainLooper()))
            val dm = resources.displayMetrics
            val sc = minOf(1f, 720f / dm.widthPixels)
            w = (dm.widthPixels * sc).toInt()
            h = (dm.heightPixels * sc).toInt()
            val r = ImageReader.newInstance(w, h, PixelFormat.RGBA_8888, 3)
            r.setOnImageAvailableListener({ rd ->
                val im = try { rd.acquireLatestImage() } catch (e: Exception) { null }
                if (im != null) synchronized(lock) { held?.close(); held = im }
            }, Handler(Looper.getMainLooper()))
            vd = p.createVirtualDisplay("lia-screen", w, h, dm.densityDpi,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR, r.surface, null, null)
            proj = p
            reader = r
            active = true
        } catch (e: Exception) { teardown(); stopSelf() }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        teardown()
        super.onDestroy()
    }
}
