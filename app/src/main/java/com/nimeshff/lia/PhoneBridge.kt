package com.nimeshff.lia

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import android.webkit.JavascriptInterface
import org.json.JSONArray
import org.json.JSONObject

class PhoneBridge(private val act: Activity, private val token: String) {
    private fun ok(t: String) = t == token

    @JavascriptInterface fun listApps(t: String): String {
        if (!ok(t)) return "[]"
        val pm = act.packageManager
        val q = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val seen = HashSet<String>()
        val arr = JSONArray()
        pm.queryIntentActivities(q, 0)
            .map { Pair(it.activityInfo.packageName, it.loadLabel(pm).toString()) }
            .filter { it.first != act.packageName && seen.add(it.first) }
            .sortedBy { it.second.lowercase() }
            .forEach { arr.put(JSONObject().put("pkg", it.first).put("name", it.second)) }
        return arr.toString()
    }

    @JavascriptInterface fun openApp(t: String, pkg: String): Boolean {
        if (!ok(t)) return false
        val i = act.packageManager.getLaunchIntentForPackage(pkg) ?: return false
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        act.runOnUiThread { act.startActivity(i) }
        return true
    }

    @JavascriptInterface fun status(t: String): String {
        if (!ok(t)) return "{}"
        fun g(p: String) = act.checkSelfPermission(p) == PackageManager.PERMISSION_GRANTED
        val en = Settings.Secure.getString(act.contentResolver, "enabled_notification_listeners") ?: ""
        return JSONObject()
            .put("mic", g(Manifest.permission.RECORD_AUDIO))
            .put("camera", g(Manifest.permission.CAMERA))
            .put("overlay", Settings.canDrawOverlays(act))
            .put("notif", en.contains(act.packageName))
            .put("bubble", BubbleService.running).toString()
    }

    @JavascriptInterface fun startBubble(t: String): Boolean {
        if (!ok(t) || !Settings.canDrawOverlays(act)) return false
        act.runOnUiThread { act.startForegroundService(Intent(act, BubbleService::class.java)) }
        return true
    }

    @JavascriptInterface fun stopBubble(t: String) {
        if (!ok(t)) return
        act.runOnUiThread { act.startService(Intent(act, BubbleService::class.java).setAction("STOP")) }
    }

    @JavascriptInterface fun openOverlaySettings(t: String) {
        if (!ok(t)) return
        act.runOnUiThread { act.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + act.packageName))) }
    }

    @JavascriptInterface fun openNotifSettings(t: String) {
        if (!ok(t)) return
        act.runOnUiThread { act.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
    }

    @JavascriptInterface fun openAppInfo(t: String) {
        if (!ok(t)) return
        act.runOnUiThread { act.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + act.packageName))) }
    }

    @JavascriptInterface fun notifs(t: String): String = if (ok(t)) NotifService.snapshot() else "[]"

    @JavascriptInterface fun clearNotifs(t: String) { if (ok(t)) NotifService.clear() }
}
