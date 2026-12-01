package com.nimeshff.lia

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.TextView
import kotlin.math.abs

class BubbleService : Service() {
    companion object { @Volatile var running = false }
    private var wm: WindowManager? = null
    private var bubble: View? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == "STOP") { stopSelf(); return START_NOT_STICKY }
        startForeground(7, buildNote())
        if (bubble == null) {
            try { addBubble() } catch (e: Exception) { stopSelf(); return START_NOT_STICKY }
        }
        running = true
        return START_NOT_STICKY
    }

    private fun openIntent() = Intent(this, MainActivity::class.java)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)

    private fun buildNote(): Notification {
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel("lia_bubble", "LIA बबल", NotificationManager.IMPORTANCE_LOW))
        val f = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        val open = PendingIntent.getActivity(this, 1, openIntent(), f)
        val stop = PendingIntent.getService(this, 2, Intent(this, BubbleService::class.java).setAction("STOP"), f)
        return Notification.Builder(this, "lia_bubble")
            .setContentTitle("LIA AI का बबल चालू है")
            .setContentText("खोलने के लिए टैप करें")
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setContentIntent(open)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "बंद करें", stop)
            .setOngoing(true).build()
    }

    private fun addBubble() {
        val d = resources.displayMetrics.density
        val size = (56 * d).toInt()
        val v = TextView(this)
        v.text = "L"; v.gravity = Gravity.CENTER; v.setTextColor(Color.WHITE); v.textSize = 20f
        val bg = GradientDrawable()
        bg.shape = GradientDrawable.OVAL
        bg.setColor(Color.parseColor("#7C3AED"))
        bg.setStroke((2 * d).toInt(), Color.parseColor("#C4B5FD"))
        v.background = bg
        val lp = WindowManager.LayoutParams(size, size, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, PixelFormat.TRANSLUCENT)
        lp.gravity = Gravity.TOP or Gravity.START
        lp.x = 0; lp.y = (200 * d).toInt()
        var sx = 0; var sy = 0; var tx = 0f; var ty = 0f; var moved = false
        v.setOnTouchListener { _, e ->
            when (e.action) {
                MotionEvent.ACTION_DOWN -> { sx = lp.x; sy = lp.y; tx = e.rawX; ty = e.rawY; moved = false; true }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (e.rawX - tx).toInt(); val dy = (e.rawY - ty).toInt()
                    if (abs(dx) > 10 || abs(dy) > 10) moved = true
                    lp.x = sx + dx; lp.y = sy + dy
                    wm?.updateViewLayout(v, lp)
                    true
                }
                MotionEvent.ACTION_UP -> { if (!moved) { if (ScreenService.active) { try { ScreenService.lastShot = ScreenService.capture() } catch (ex: Exception) {} }; startActivity(openIntent().putExtra("bubble", true)) }; true }
                else -> false
            }
        }
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        wm?.addView(v, lp)
        bubble = v
    }

    override fun onDestroy() {
        try { bubble?.let { wm?.removeView(it) } } catch (e: Exception) {}
        bubble = null; running = false
        super.onDestroy()
    }
}
