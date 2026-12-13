package com.saadouezzani.jarvismobile

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.provider.Settings
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

class MainActivity : Activity(), TextToSpeech.OnInitListener {
    private lateinit var webView: WebView
    private var textToSpeech: TextToSpeech? = null
    private var textToSpeechReady = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        textToSpeech = TextToSpeech(this, this)

        webView = WebView(this).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.allowFileAccess = true
            settings.allowContentAccess = false
            settings.allowFileAccessFromFileURLs = false
            settings.allowUniversalAccessFromFileURLs = false
            webViewClient = WebViewClient()
            addJavascriptInterface(AndroidBridge(), "JarvisAndroid")
            loadUrl("file:///android_asset/www/index.html")
        }
        setContentView(webView)
        showFirstRunPermissions()
    }

    private fun showFirstRunPermissions() {
        val preferences = getSharedPreferences(PREFERENCES, MODE_PRIVATE)
        if (preferences.getBoolean(PERMISSIONS_INTRO_SHOWN, false)) return

        preferences.edit().putBoolean(PERMISSIONS_INTRO_SHOWN, true).apply()
        AlertDialog.Builder(this)
            .setTitle("Autorisations Jarvis")
            .setMessage(
                "Pour la dictée, Android peut demander l’accès au microphone. " +
                    "Pour afficher tes notifications, Android exige une activation séparée dans ses paramètres. " +
                    "Tu peux refuser ou modifier ces accès à tout moment."
            )
            .setNegativeButton("Plus tard", null)
            .setPositiveButton("Continuer") { _, _ ->
                if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                    showNotificationAccessPrompt()
                } else {
                    requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), REQUEST_AUDIO_SETUP)
                }
            }
            .show()
    }

    private fun showNotificationAccessPrompt() {
        if (isNotificationAccessEnabled()) return
        AlertDialog.Builder(this)
            .setTitle("Accès aux notifications")
            .setMessage(
                "Pour les afficher dans Jarvis, Android doit t’envoyer dans ses paramètres afin que tu actives cet accès. " +
                    "Jarvis ne lira les notifications que lorsque tu le demanderas."
            )
            .setNegativeButton("Pas maintenant", null)
            .setPositiveButton("Ouvrir les paramètres") { _, _ -> openNotificationSettings() }
            .show()
    }

    private fun openNotificationSettings() {
        startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
    }

    override fun onInit(status: Int) {
        textToSpeechReady = status == TextToSpeech.SUCCESS &&
            (textToSpeech?.setLanguage(Locale.FRENCH) ?: TextToSpeech.ERROR) >= TextToSpeech.LANG_AVAILABLE
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQUEST_AUDIO || requestCode == REQUEST_AUDIO_SETUP) {
            if (grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED) {
                if (requestCode == REQUEST_AUDIO) {
                    startSpeechRecognition()
                } else {
                    showNotificationAccessPrompt()
                }
            } else {
                if (requestCode == REQUEST_AUDIO) {
                    sendSpeechError("Autorise le microphone dans Android pour utiliser la dictée.")
                } else {
                    showNotificationAccessPrompt()
                }
            }
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != REQUEST_SPEECH) return
        if (resultCode == RESULT_OK) {
            val transcript = data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
            if (!transcript.isNullOrBlank()) {
                webView.post {
                    webView.evaluateJavascript("window.onNativeSpeechResult(${JSONObject.quote(transcript)})", null)
                }
            } else {
                sendSpeechError("Aucune parole n’a été reconnue.")
            }
        } else {
            sendSpeechError("La dictée a été annulée.")
        }
    }

    private fun startSpeechRecognition() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "fr-FR")
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Parle à Jarvis")
        }
        try {
            startActivityForResult(intent, REQUEST_SPEECH)
            webView.evaluateJavascript("document.querySelector('#notice').textContent='Je t’écoute…'", null)
        } catch (_: android.content.ActivityNotFoundException) {
            sendSpeechError("Aucun service de reconnaissance vocale n’est installé.")
        }
    }

    private fun sendSpeechError(message: String) {
        webView.post {
            webView.evaluateJavascript("window.onNativeSpeechError(${JSONObject.quote(message)})", null)
        }
    }

    private fun launcherApps(): List<Pair<String, String>> {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return packageManager.queryIntentActivities(intent, 0)
            .map { it.activityInfo.packageName to it.loadLabel(packageManager).toString() }
            .distinctBy { it.first }
            .sortedBy { it.second.lowercase(Locale.getDefault()) }
    }

    private fun isNotificationAccessEnabled(): Boolean {
        val enabledListeners = Settings.Secure.getString(
            contentResolver,
            "enabled_notification_listeners"
        ).orEmpty()
        val component = ComponentName(this, JarvisNotificationListener::class.java)
        return enabledListeners.split(':').any {
            it == component.flattenToString() || it == component.flattenToShortString()
        }
    }

    private inner class AndroidBridge {
        @JavascriptInterface
        fun listen() {
            runOnUiThread {
                if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                    startSpeechRecognition()
                } else {
                    requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), REQUEST_AUDIO)
                }
            }
        }

        @JavascriptInterface
        fun speak(text: String) {
            val safeText = text.take(MAX_SPEECH_LENGTH)
            runOnUiThread {
                if (textToSpeechReady) {
                    textToSpeech?.speak(safeText, TextToSpeech.QUEUE_FLUSH, null, "jarvis-response")
                } else {
                    Toast.makeText(this@MainActivity, "La synthèse vocale n’est pas disponible.", Toast.LENGTH_SHORT).show()
                }
            }
        }

        @JavascriptInterface
        fun getLaunchableApps(): String {
            val apps = JSONArray()
            launcherApps().forEach { (packageName, label) ->
                apps.put(JSONObject().put("packageName", packageName).put("label", label))
            }
            return apps.toString()
        }

        @JavascriptInterface
        fun launchApp(packageName: String): Boolean {
            if (launcherApps().none { it.first == packageName }) return false
            val launchIntent = packageManager.getLaunchIntentForPackage(packageName) ?: return false
            runOnUiThread { startActivity(launchIntent) }
            return true
        }

        @JavascriptInterface
        fun openNotificationSettings() {
            runOnUiThread {
                this@MainActivity.openNotificationSettings()
            }
        }

        @JavascriptInterface
        fun getActiveNotifications(): String {
            val enabled = isNotificationAccessEnabled()
            val items = JSONArray()
            if (enabled) {
                JarvisNotificationListener.current?.activeNotifications?.forEach { active ->
                    val extras = active.notification.extras
                    items.put(
                        JSONObject()
                            .put("app", active.packageName)
                            .put("title", extras.getCharSequence("android.title")?.toString().orEmpty())
                            .put("text", extras.getCharSequence("android.text")?.toString().orEmpty())
                    )
                }
            }
            return JSONObject().put("enabled", enabled).put("items", items).toString()
        }
    }

    override fun onDestroy() {
        textToSpeech?.stop()
        textToSpeech?.shutdown()
        webView.destroy()
        super.onDestroy()
    }

    companion object {
        private const val REQUEST_AUDIO = 10
        private const val REQUEST_SPEECH = 11
        private const val REQUEST_AUDIO_SETUP = 12
        private const val MAX_SPEECH_LENGTH = 500
        private const val PREFERENCES = "jarvis_preferences"
        private const val PERMISSIONS_INTRO_SHOWN = "permissions_intro_shown"
    }
}
