package com.nimeshff.lia

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.net.Uri
import android.os.BatteryManager
import android.provider.AlarmClock
import android.webkit.JavascriptInterface
import org.json.JSONObject

class Bridge3(private val act: Activity, private val token: String) {
    private fun ok(t: String) = t == token
    private fun num(s: String) = s.filter { it.isDigit() || it == '+' }

    private fun go(i: Intent): Boolean {
        if (i.resolveActivity(act.packageManager) == null) return false
        act.runOnUiThread { try { act.startActivity(i) } catch (e: Exception) {} }
        return true
    }

    @JavascriptInterface fun timer(t: String, sec: Int, label: String): Boolean {
        if (!ok(t) || sec < 1) return false
        return go(Intent(AlarmClock.ACTION_SET_TIMER)
            .putExtra(AlarmClock.EXTRA_LENGTH, sec)
            .putExtra(AlarmClock.EXTRA_MESSAGE, label.take(60))
            .putExtra(AlarmClock.EXTRA_SKIP_UI, true))
    }

    @JavascriptInterface fun dial(t: String, n: String): Boolean {
        val d = num(n)
        if (!ok(t) || d.length < 3) return false
        return go(Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", d, null)))
    }

    @JavascriptInterface fun sms(t: String, n: String, text: String): Boolean {
        val d = num(n)
        if (!ok(t) || d.length < 3) return false
        return go(Intent(Intent.ACTION_SENDTO, Uri.fromParts("smsto", d, null)).putExtra("sms_body", text.take(1000)))
    }

    @JavascriptInterface fun maps(t: String, q: String, nav: Boolean): Boolean {
        if (!ok(t) || q.isBlank()) return false
        val base = if (nav) "https://www.google.com/maps/dir/?api=1&destination=" else "https://www.google.com/maps/search/?api=1&query="
        return go(Intent(Intent.ACTION_VIEW, Uri.parse(base + Uri.encode(q.take(200)))))
    }

    @JavascriptInterface fun url(t: String, u: String): Boolean {
        if (!ok(t) || !(u.startsWith("https://") || u.startsWith("http://"))) return false
        return go(Intent(Intent.ACTION_VIEW, Uri.parse(u)))
    }

    @JavascriptInterface fun webSearch(t: String, q: String): Boolean {
        if (!ok(t) || q.isBlank()) return false
        return go(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=" + Uri.encode(q.take(200)))))
    }

    @JavascriptInterface fun battery(t: String): String {
        if (!ok(t)) return ""
        val i = act.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED)) ?: return ""
        val level = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = i.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
        val st = i.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        if (level < 0 || scale <= 0) return ""
        val ch = st == BatteryManager.BATTERY_STATUS_CHARGING || st == BatteryManager.BATTERY_STATUS_FULL
        return JSONObject().put("pct", level * 100 / scale).put("charging", ch).toString()
    }

    @JavascriptInterface fun volume(t: String, steps: Int): String {
        if (!ok(t)) return ""
        return try {
            val am = act.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            val dir = if (steps > 0) AudioManager.ADJUST_RAISE else AudioManager.ADJUST_LOWER
            for (k in 0 until minOf(15, Math.abs(steps))) am.adjustStreamVolume(AudioManager.STREAM_MUSIC, dir, 0)
            am.getStreamVolume(AudioManager.STREAM_MUSIC).toString() + "/" + am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        } catch (e: Exception) { "" }
    }
}
