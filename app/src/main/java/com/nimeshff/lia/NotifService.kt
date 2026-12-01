package com.nimeshff.lia

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import org.json.JSONArray
import org.json.JSONObject

class NotifService : NotificationListenerService() {
    companion object {
        private val items = ArrayList<JSONObject>()
        fun snapshot(): String = synchronized(items) { JSONArray(items).toString() }
        fun clear() { synchronized(items) { items.clear() } }
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (sbn.packageName == packageName) return
        val n = sbn.notification
        if ((n.flags and Notification.FLAG_GROUP_SUMMARY) != 0) return
        val title = n.extras.getCharSequence(Notification.EXTRA_TITLE)?.toString() ?: ""
        val text = n.extras.getCharSequence(Notification.EXTRA_TEXT)?.toString() ?: ""
        if (title.isEmpty() && text.isEmpty()) return
        val label = try {
            packageManager.getApplicationLabel(packageManager.getApplicationInfo(sbn.packageName, 0)).toString()
        } catch (e: Exception) { sbn.packageName }
        val o = JSONObject().put("app", label).put("pkg", sbn.packageName)
            .put("title", title.take(120)).put("text", text.take(300)).put("time", sbn.postTime)
        synchronized(items) {
            items.add(0, o)
            while (items.size > 30) items.removeAt(items.size - 1)
        }
    }
}
