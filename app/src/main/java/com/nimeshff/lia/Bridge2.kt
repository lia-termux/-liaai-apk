package com.nimeshff.lia

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.provider.AlarmClock
import android.provider.Settings
import android.webkit.JavascriptInterface

class Bridge2(private val act: Activity, private val token: String) {
    private fun ok(t: String) = t == token

    @JavascriptInterface fun version(t: String): String = if (ok(t)) "0.4.0" else ""

    @JavascriptInterface fun startScreen(t: String): Boolean {
        if (!ok(t)) return false
        act.runOnUiThread { (act as MainActivity).askScreen() }
        return true
    }

    @JavascriptInterface fun stopScreen(t: String) {
        if (!ok(t) || !ScreenService.active) return
        act.runOnUiThread { act.startService(Intent(act, ScreenService::class.java).setAction("STOP")) }
    }

    @JavascriptInterface fun screenActive(t: String): Boolean = ok(t) && ScreenService.active

    @JavascriptInterface fun takeShot(t: String): String {
        if (!ok(t)) return ""
        val s = ScreenService.lastShot
        ScreenService.lastShot = null
        return s ?: ""
    }

    @JavascriptInterface fun torch(t: String, on: Boolean): Boolean {
        if (!ok(t)) return false
        return try {
            val cm = act.getSystemService(Context.CAMERA_SERVICE) as CameraManager
            val id = cm.cameraIdList.firstOrNull {
                cm.getCameraCharacteristics(it).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
            if (id == null) false else { cm.setTorchMode(id, on); true }
        } catch (e: Exception) { false }
    }

    @JavascriptInterface fun setAlarm(t: String, h: Int, m: Int, label: String): Boolean {
        if (!ok(t)) return false
        val i = Intent(AlarmClock.ACTION_SET_ALARM)
            .putExtra(AlarmClock.EXTRA_HOUR, h)
            .putExtra(AlarmClock.EXTRA_MINUTES, m)
            .putExtra(AlarmClock.EXTRA_MESSAGE, label.take(60))
            .putExtra(AlarmClock.EXTRA_SKIP_UI, true)
        if (i.resolveActivity(act.packageManager) == null) return false
        act.runOnUiThread { try { act.startActivity(i) } catch (e: Exception) {} }
        return true
    }

    @JavascriptInterface fun openSettings(t: String, which: String): Boolean {
        if (!ok(t)) return false
        val a = when (which) {
            "wifi" -> Settings.ACTION_WIFI_SETTINGS
            "bluetooth" -> Settings.ACTION_BLUETOOTH_SETTINGS
            "battery" -> Settings.ACTION_BATTERY_SAVER_SETTINGS
            "display" -> Settings.ACTION_DISPLAY_SETTINGS
            "sound" -> Settings.ACTION_SOUND_SETTINGS
            "location" -> Settings.ACTION_LOCATION_SOURCE_SETTINGS
            else -> return false
        }
        act.runOnUiThread { try { act.startActivity(Intent(a)) } catch (e: Exception) {} }
        return true
    }

    @JavascriptInterface fun shareText(t: String, text: String) {
        if (!ok(t)) return
        act.runOnUiThread {
            val i = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text.take(8000))
            act.startActivity(Intent.createChooser(i, "शेयर करें"))
        }
    }

    @JavascriptInterface fun shareWhatsApp(t: String, text: String): Boolean {
        if (!ok(t)) return false
        act.runOnUiThread {
            val base = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text.take(4000))
            try { act.startActivity(Intent(base).setPackage("com.whatsapp")) }
            catch (e: Exception) {
                try { act.startActivity(Intent(base).setPackage("com.whatsapp.w4b")) }
                catch (e2: Exception) { act.startActivity(Intent.createChooser(base, "भेजने का ऐप चुनें")) }
            }
        }
        return true
    }
}
