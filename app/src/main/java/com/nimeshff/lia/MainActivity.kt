package com.nimeshff.lia

import android.Manifest
import android.app.Activity
import android.os.Bundle
import android.webkit.PermissionRequest
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import java.util.UUID

class MainActivity : Activity() {
    private lateinit var web: WebView
    private var speech: SpeechBridge? = null
    private val token = UUID.randomUUID().toString()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO, Manifest.permission.CAMERA, Manifest.permission.POST_NOTIFICATIONS), 1)
        web = WebView(this)
        setContentView(web)
        web.settings.javaScriptEnabled = true
        web.settings.domStorageEnabled = true
        web.settings.mediaPlaybackRequiresUserGesture = false
        val sp = SpeechBridge(this, web, token)
        speech = sp
        web.addJavascriptInterface(sp, "LIANS")
        web.addJavascriptInterface(PhoneBridge(this, token), "LIANP")
        web.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView, url: String?) {
                if (url != null && url.startsWith("http://localhost:8080"))
                    view.evaluateJavascript("window.__LT='" + token + "';", null)
            }
            override fun onReceivedError(v: WebView, r: WebResourceRequest, e: WebResourceError) {
                if (r.isForMainFrame) {
                    val html = "<html><body style='background:#07030f;color:#f3e8ff;font-family:sans-serif;padding:24px'>" +
                        "<h2>LIA सर्वर नहीं मिला</h2>" +
                        "<p>Termux में <b>node server.js</b> चालू करें, फिर ऐप दोबारा खोलें।</p></body></html>"
                    v.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
                }
            }
        }
        web.webChromeClient = object : WebChromeClient() {
            override fun onPermissionRequest(request: PermissionRequest) {
                runOnUiThread {
                    if (request.origin.host == "localhost") request.grant(request.resources) else request.deny()
                }
            }
        }
        web.loadUrl("http://localhost:8080")
    }

    override fun onDestroy() {
        speech?.release()
        super.onDestroy()
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (web.canGoBack()) web.goBack() else super.onBackPressed()
    }
}
