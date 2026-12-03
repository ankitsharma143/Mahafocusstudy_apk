package com.mahafocusstudy.app

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import android.webkit.*
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import org.json.JSONObject
import java.util.Locale

class MainActivity : AppCompatActivity(), TextToSpeech.OnInitListener {

    companion object {
        private const val LIVE_APP_URL = "https://ankitsharma143.github.io/MahaStudyFocus/index.html"
    }

    private lateinit var webView: WebView
    private lateinit var swipeRefresh: SwipeRefreshLayout
    private var fileUploadCallback: ValueCallback<Array<Uri>>? = null
    private var pendingWebPermission: PermissionRequest? = null
    private var nativeTts: TextToSpeech? = null
    private var ttsReady = false

    private val filePickerLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val callback = fileUploadCallback
        fileUploadCallback = null
        if (callback == null) return@registerForActivityResult
        if (result.resultCode == Activity.RESULT_OK && result.data != null) {
            val data = result.data!!
            val uris = mutableListOf<Uri>()
            data.data?.let { uris.add(it) }
            data.clipData?.let { clip ->
                for (i in 0 until clip.itemCount) uris.add(clip.getItemAt(i).uri)
            }
            callback.onReceiveValue(if (uris.isNotEmpty()) uris.toTypedArray() else null)
        } else {
            callback.onReceiveValue(null)
        }
    }

    private val voiceInputLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK && result.data != null) {
            val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val spoken = matches?.firstOrNull()?.trim() ?: return@registerForActivityResult
            val quoted = JSONObject.quote(spoken)
            webView.post {
                webView.evaluateJavascript("window.__onNativeVoiceResult && window.__onNativeVoiceResult($quoted);", null)
            }
        }
    }

    private val runtimePermLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        pendingWebPermission?.let { req ->
            req.grant(req.resources)
            pendingWebPermission = null
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        nativeTts = TextToSpeech(this, this)
        swipeRefresh = findViewById(R.id.swipeRefresh)
        webView = findViewById(R.id.webView)

        WindowInsetsControllerCompat(window, window.decorView).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
        }
        ViewCompat.setOnApplyWindowInsetsListener(swipeRefresh) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.ime())
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        val settings = webView.settings
        settings.javaScriptEnabled = true
        settings.domStorageEnabled = true
        settings.databaseEnabled = true
        settings.allowFileAccess = true
        settings.allowContentAccess = true
        settings.mediaPlaybackRequiresUserGesture = false
        settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
        settings.useWideViewPort = true
        settings.loadWithOverviewMode = true
        settings.cacheMode = if (isOnline()) WebSettings.LOAD_DEFAULT else WebSettings.LOAD_CACHE_ELSE_NETWORK

        // Expose Native Android Bridge (Clear Boy/Girl TTS + Native Mic + Background Focus App Blocker!)
        webView.addJavascriptInterface(AndroidBridge(), "AndroidNative")

        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                val url = request?.url?.toString() ?: return false
                if (url.startsWith("tel:") || url.startsWith("mailto:") || url.startsWith("whatsapp:") || url.contains("wa.me")) {
                    try { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) } catch (_: Exception) {}
                    return true
                }
                val liveHost = Uri.parse(LIVE_APP_URL).host ?: ""
                if (liveHost.isNotEmpty() && !url.contains(liveHost) && url.startsWith("http")) {
                    try { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) } catch (_: Exception) {}
                    return true
                }
                return false
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                swipeRefresh.isRefreshing = false
            }
        }

        webView.webChromeClient = object : WebChromeClient() {
            override fun onPermissionRequest(request: PermissionRequest?) {
                if (request == null) return
                val needed = mutableListOf<String>()
                if (ContextCompat.checkSelfPermission(this@MainActivity, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                    needed.add(Manifest.permission.RECORD_AUDIO)
                }
                if (ContextCompat.checkSelfPermission(this@MainActivity, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
                    needed.add(Manifest.permission.CAMERA)
                }
                if (needed.isEmpty()) request.grant(request.resources)
                else {
                    pendingWebPermission = request
                    runtimePermLauncher.launch(needed.toTypedArray())
                }
            }

            override fun onShowFileChooser(
                webView: WebView?,
                filePathCallback: ValueCallback<Array<Uri>>?,
                fileChooserParams: FileChooserParams?
            ): Boolean {
                fileUploadCallback?.onReceiveValue(null)
                fileUploadCallback = filePathCallback
                return try {
                    val intent = fileChooserParams?.createIntent() ?: Intent(Intent.ACTION_GET_CONTENT).apply {
                        addCategory(Intent.CATEGORY_OPENABLE)
                        type = "*/*"
                    }
                    filePickerLauncher.launch(intent)
                    true
                } catch (e: Exception) {
                    fileUploadCallback = null
                    false
                }
            }
        }

        swipeRefresh.setOnRefreshListener {
            loadLatestGitHubApp()
        }

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (webView.canGoBack()) {
                    webView.goBack()
                } else {
                    webView.evaluateJavascript("(function(){ var b = document.querySelector('[data-mfs-exit]'); if(b) b.click(); })();", null)
                }
            }
        })

        loadLatestGitHubApp()
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            ttsReady = true
            nativeTts?.language = Locale("hi", "IN")
        }
    }

    inner class AndroidBridge {
        @JavascriptInterface
        fun speak(text: String, gender: String, rate: Float) {
            runOnUiThread {
                val tts = nativeTts ?: return@runOnUiThread
                if (!ttsReady) return@runOnUiThread
                tts.stop()
                val hasHindi = text.any { it in 'ऀ'..'ॿ' }
                val loc = if (hasHindi) Locale("hi", "IN") else Locale("en", "IN")
                tts.language = loc
                // Select crisp natural Boy (Male) or Girl (Female) voice from installed Google TTS voices
                try {
                    val isGirl = gender == "girl"
                    val voices = tts.voices?.filter { it.locale.language == loc.language } ?: emptyList()
                    val picked = if (isGirl) {
                        voices.firstOrNull { it.name.contains("hie", true) || it.name.contains("female", true) || it.name.contains("hia", true) || it.name.contains("hid", true) }
                    } else {
                        voices.firstOrNull { it.name.contains("hib", true) || it.name.contains("hic", true) || it.name.contains("male", true) || it.name.contains("ind", true) }
                    }
                    if (picked != null) tts.voice = picked
                    tts.setPitch(if (isGirl) 1.08f else 0.88f)
                    tts.setSpeechRate(rate.coerceIn(0.8f, 1.15f))
                } catch (_: Exception) {}

                // Speak FULL text in clean 350-char chunks so Android NEVER cuts off!
                val chunks = text.chunked(350)
                chunks.forEachIndexed { idx, part ->
                    val mode = if (idx == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
                    tts.speak(part, mode, null, "mfs_tts_$idx")
                }
            }
        }

        @JavascriptInterface
        fun stopSpeaking() {
            runOnUiThread { nativeTts?.stop() }
        }

        @JavascriptInterface
        fun startVoiceInput(langCode: String) {
            runOnUiThread {
                try {
                    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                        putExtra(RecognizerIntent.EXTRA_LANGUAGE, if (langCode.isNotBlank()) langCode else "hi-IN")
                        putExtra(RecognizerIntent.EXTRA_PROMPT, "बोलिए... (Ankit Sir / Mahu Maim सुन रहे हैं)")
                    }
                    voiceInputLauncher.launch(intent)
                } catch (_: Exception) {
                    Toast.makeText(this@MainActivity, "Voice Recognizer इस फोन पर उपलब्ध नहीं है", Toast.LENGTH_SHORT).show()
                }
            }
        }

        @JavascriptInterface
        fun setFocusLock(active: Boolean, subject: String) {
            runOnUiThread {
                val prefs = getSharedPreferences("mfs_focus_prefs", Context.MODE_PRIVATE)
                prefs.edit().putBoolean("focus_active", active).putString("focus_subject", subject).apply()

                val svcIntent = Intent(this@MainActivity, FocusForegroundService::class.java).apply {
                    putExtra("subject", subject)
                }
                if (active) {
                    try {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) startForegroundService(svcIntent)
                        else startService(svcIntent)
                    } catch (_: Exception) {}

                    // If Accessibility Focus Guard isn't enabled yet, open Accessibility Settings so user enables it in 1 tap!
                    if (!isFocusGuardEnabled()) {
                        Toast.makeText(
                            this@MainActivity,
                            "🔒 अन्य ऐप्स ब्लॉक करने के लिए 'MahaFocusStudy Focus Guard' ON करें!",
                            Toast.LENGTH_LONG
                        ).show()
                        try {
                            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                        } catch (_: Exception) {}
                    } else {
                        Toast.makeText(this@MainActivity, "🔒 Focus Lock ON — अन्य ऐप्स अब ब्लॉक रहेंगे!", Toast.LENGTH_SHORT).show()
                    }
                } else {
                    stopService(svcIntent)
                    Toast.makeText(this@MainActivity, "🔓 Focus Lock बंद किया गया", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun loadLatestGitHubApp() {
        if (isOnline()) {
            webView.clearCache(true)
            webView.settings.cacheMode = WebSettings.LOAD_NO_CACHE
            webView.loadUrl("$LIVE_APP_URL?v=${System.currentTimeMillis()}")
        } else {
            webView.settings.cacheMode = WebSettings.LOAD_CACHE_ELSE_NETWORK
            webView.loadUrl(LIVE_APP_URL)
            swipeRefresh.isRefreshing = false
        }
    }

    private fun isFocusGuardEnabled(): Boolean {
        val enabled = Settings.Secure.getString(contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES) ?: return false
        return enabled.contains(packageName, ignoreCase = true)
    }

    private fun isOnline(): Boolean {
        val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val net = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(net) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    override fun onDestroy() {
        nativeTts?.stop()
        nativeTts?.shutdown()
        super.onDestroy()
    }
}
