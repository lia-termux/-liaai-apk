package com.nimeshff.lia

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.webkit.JavascriptInterface
import android.webkit.WebView
import org.json.JSONObject
import java.util.Locale

class SpeechBridge(private val act: Activity, private val web: WebView, private val token: String) {
    private var rec: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false

    init {
        tts = TextToSpeech(act) { st ->
            ttsReady = (st == TextToSpeech.SUCCESS)
            if (ttsReady) tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(id: String?) {}
                override fun onDone(id: String?) { fin(id) }
                override fun onError(id: String?) { fin(id) }
                override fun onError(id: String?, code: Int) { fin(id) }
            })
        }
    }

    private fun ok(t: String) = t == token
    private fun js(code: String) { web.post { web.evaluateJavascript(code, null) } }
    private fun stt(type: String, text: String) =
        js("window.onNativeStt&&window.onNativeStt('" + type + "'," + JSONObject.quote(text) + ")")
    private fun fin(id: String?) {
        val n = id?.toIntOrNull() ?: return
        js("window.onNativeTts&&window.onNativeTts($n)")
    }

    @JavascriptInterface fun startListening(t: String, lang: String) {
        if (!ok(t)) return
        act.runOnUiThread {
            if (act.checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                stt("error", "not-allowed"); stt("end", ""); return@runOnUiThread
            }
            if (!SpeechRecognizer.isRecognitionAvailable(act)) {
                stt("error", "service-not-allowed"); stt("end", ""); return@runOnUiThread
            }
            rec?.destroy()
            val r = SpeechRecognizer.createSpeechRecognizer(act)
            rec = r
            r.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(p: Bundle?) { stt("start", "") }
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(v: Float) {}
                override fun onBufferReceived(b: ByteArray?) {}
                override fun onEndOfSpeech() {}
                override fun onEvent(a: Int, b: Bundle?) {}
                override fun onPartialResults(b: Bundle?) {
                    val s = b?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                    if (!s.isNullOrEmpty()) stt("partial", s)
                }
                override fun onResults(b: Bundle?) {
                    val s = b?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                    if (!s.isNullOrEmpty()) stt("final", s) else stt("error", "no-speech")
                    stt("end", "")
                }
                override fun onError(code: Int) {
                    val m = when (code) {
                        SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "no-speech"
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "not-allowed"
                        SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "network"
                        else -> "error-" + code
                    }
                    stt("error", m); stt("end", "")
                }
            })
            val i = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, lang)
            i.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            i.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            i.putExtra("android.speech.extra.SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS", 1200L)
            i.putExtra("android.speech.extra.SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS", 900L)
            r.startListening(i)
        }
    }

    @JavascriptInterface fun stopListening(t: String) { if (ok(t)) act.runOnUiThread { rec?.stopListening() } }
    @JavascriptInterface fun cancelListening(t: String) { if (ok(t)) act.runOnUiThread { rec?.cancel() } }

    private fun split(s: String): List<String> {
        val out = ArrayList<String>()
        val sb = StringBuilder()
        for (ch in s) {
            sb.append(ch)
            val end = (ch == '.' || ch == '!' || ch == '?' || ch == '।' || ch == '\n')
            if ((end && sb.length > 40) || sb.length > 400) { out.add(sb.toString().trim()); sb.setLength(0) }
        }
        if (sb.isNotBlank()) out.add(sb.toString().trim())
        return out.filter { it.isNotEmpty() }
    }

    @JavascriptInterface fun speak(t: String, text: String, lang: String, rate: Double, pitch: Double, id: Int): Boolean {
        if (!ok(t)) return false
        val e = tts
        if (!ttsReady || e == null) { js("window.onNativeTts&&window.onNativeTts($id)"); return false }
        val r = e.setLanguage(Locale.forLanguageTag(lang))
        val langOk = r != TextToSpeech.LANG_MISSING_DATA && r != TextToSpeech.LANG_NOT_SUPPORTED
        e.setSpeechRate(rate.toFloat())
        e.setPitch(pitch.toFloat())
        val parts = split(text)
        if (parts.isEmpty()) { js("window.onNativeTts&&window.onNativeTts($id)"); return true }
        e.stop()
        parts.forEachIndexed { i, p ->
            val uid = if (i == parts.size - 1) id.toString() else "$id-$i"
            e.speak(p, if (i == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD, null, uid)
        }
        return langOk
    }

    @JavascriptInterface fun stopSpeak(t: String) { if (ok(t)) tts?.stop() }

    fun release() {
        rec?.destroy()
        tts?.stop()
        tts?.shutdown()
    }
}
