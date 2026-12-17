package com.javier.christmastv

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.KeyEvent
import android.view.View
import android.view.WindowManager
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

class MainActivity : Activity() {

    companion object {
        /**
         * OTA UPDATE URL (GitHub Pages):
         * After you push this repo to GitHub and enable GitHub Pages (from /docs),
         * replace YOUR_GITHUB_USERNAME below with your GitHub username.
         * Example: "https://javiercarrion.github.io/christmas-morning-tv/"
         * Leave as-is if you want purely offline mode for now.
         */
        private const val OTA_BASE_URL = "https://trolino.github.io/christmas-morning-tv/"
        private const val BUNDLED_VERSION = 1
        private const val PREFS_NAME = "christmas_tv_ota"
        private const val KEY_VERSION = "installed_version"
        private const val OTA_CHECK_INTERVAL_MS = 60L * 60L * 1000L // Check every 60 minutes
    }

    private lateinit var webView: WebView
    private val ioExecutor = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())

    private val periodicOtaCheck = object : Runnable {
        override fun run() {
            checkForOtaUpdate()
            mainHandler.postDelayed(this, OTA_CHECK_INTERVAL_MS)
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Keep Sony TV screen awake during the morning routine
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        hideSystemUi()

        webView = WebView(this).apply {
            setBackgroundColor(Color.parseColor("#0A0C18"))
            isFocusable = true
            isFocusableInTouchMode = true
            webViewClient = WebViewClient()
            webChromeClient = WebChromeClient()
            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                allowFileAccess = true
                allowContentAccess = true
                mediaPlaybackRequiresUserGesture = false // Auto-play lo-fi Christmas carols at 6:50 AM!
                cacheMode = WebSettings.LOAD_DEFAULT
                useWideViewPort = true
                loadWithOverviewMode = true
            }
        }

        setContentView(webView)
        loadBestAvailableDashboard()

        // Start background OTA update check (never slows down startup)
        mainHandler.postDelayed(periodicOtaCheck, 3000L)
    }

    private fun getOtaHtmlFile(): File {
        val dir = File(filesDir, "ota")
        if (!dir.exists()) dir.mkdirs()
        return File(dir, "index.html")
    }

    private fun loadBestAvailableDashboard() {
        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val installedVersion = prefs.getInt(KEY_VERSION, BUNDLED_VERSION)
        val otaFile = getOtaHtmlFile()

        if (otaFile.exists() && otaFile.length() > 10_000 && installedVersion >= BUNDLED_VERSION) {
            webView.loadUrl("file://${otaFile.absolutePath}")
        } else {
            webView.loadUrl("file:///android_asset/index.html")
        }
        webView.requestFocus()
    }

    private fun checkForOtaUpdate() {
        if (OTA_BASE_URL.contains("YOUR_GITHUB_USERNAME")) return

        ioExecutor.execute {
            try {
                val versionJsonText = httpGetText(OTA_BASE_URL + "version.json?t=" + System.currentTimeMillis())
                val remoteVersion = JSONObject(versionJsonText).optInt("version", 0)
                val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                val currentVersion = prefs.getInt(KEY_VERSION, BUNDLED_VERSION)

                if (remoteVersion > currentVersion) {
                    val newHtml = httpGetText(OTA_BASE_URL + "index.html?v=" + remoteVersion)
                    if (newHtml.contains("SCENES") && newHtml.length > 50_000) {
                        val target = getOtaHtmlFile()
                        val tmp = File(target.parentFile, "index.html.tmp")
                        tmp.writeText(newHtml, Charsets.UTF_8)
                        if (tmp.renameTo(target)) {
                            prefs.edit().putInt(KEY_VERSION, remoteVersion).apply()
                            mainHandler.post {
                                webView.loadUrl("file://${target.absolutePath}")
                            }
                        }
                    }
                }
            } catch (_: Exception) {
                // Offline or unreachable — silently keep running cached/bundled version
            }
        }
    }

    private fun httpGetText(urlStr: String): String {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            connectTimeout = 8000
            readTimeout = 20000
            useCaches = false
        }
        return try {
            if (conn.responseCode !in 200..299) throw RuntimeException("HTTP ${conn.responseCode}")
            conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideSystemUi()
    }

    private fun hideSystemUi() {
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility = (
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                or View.SYSTEM_UI_FLAG_FULLSCREEN
            )
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_DOWN) {
            val jsKey = when (event.keyCode) {
                KeyEvent.KEYCODE_DPAD_LEFT -> "ArrowLeft"
                KeyEvent.KEYCODE_DPAD_RIGHT -> "ArrowRight"
                KeyEvent.KEYCODE_DPAD_UP -> "ArrowUp"
                KeyEvent.KEYCODE_DPAD_DOWN -> "ArrowDown"
                KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER -> "Enter"
                KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> "MediaPlayPause"
                KeyEvent.KEYCODE_BACK -> "Escape"
                else -> null
            }
            if (jsKey != null) {
                webView.evaluateJavascript(
                    "document.dispatchEvent(new KeyboardEvent('keydown', { key: '$jsKey', bubbles: true }));",
                    null
                )
                return true
            }
        }
        return super.dispatchKeyEvent(event)
    }

    override fun onDestroy() {
        mainHandler.removeCallbacks(periodicOtaCheck)
        ioExecutor.shutdownNow()
        webView.destroy()
        super.onDestroy()
    }
}
