package com.mahafocusstudy.app

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.content.Intent
import android.speech.tts.TextToSpeech
import android.view.accessibility.AccessibilityEvent
import android.widget.Toast
import java.util.Locale

class FocusGuardAccessibilityService : AccessibilityService(), TextToSpeech.OnInitListener {

    private var tts: TextToSpeech? = null
    private var lastBlockTime = 0L

    private val allowedPackages = setOf(
        "com.mahafocusstudy.app",
        "com.android.systemui",
        "com.android.settings",
        "com.android.phone",
        "com.android.dialer",
        "com.google.android.dialer",
        "com.android.incallui",
        "com.samsung.android.dialer",
        "com.google.android.inputmethod.latin",
        "com.android.launcher",
        "com.android.launcher3",
        "com.miui.home",
        "com.sec.android.app.launcher",
        "com.oppo.launcher",
        "com.bbk.launcher2"
    )

    private val motivations = listOf(
        "रुको चैंपियन! अभी फोकस मोड चालू है। इस ऐप को बंद करो और अपने सपने पूरा करने के लिए पढ़ाई पर वापस आओ!",
        "ध्यान मत भटकाओ! बोर्ड और करियर का सपना इंतज़ार कर रहा है — चलिए वापस महा फोकस स्टडी पर!",
        "शाबाश, खुद पर काबू रखो! अभी फोकस लॉक एक्टिव है, पहले आज का टास्क पूरा करो!"
    )

    override fun onServiceConnected() {
        super.onServiceConnected()
        tts = TextToSpeech(this, this)
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            tts?.language = Locale("hi", "IN")
            tts?.setSpeechRate(0.96f)
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null || event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val prefs = getSharedPreferences("mfs_focus_prefs", Context.MODE_PRIVATE)
        val isFocusActive = prefs.getBoolean("focus_active", false)
        if (!isFocusActive) return

        val pkg = event.packageName?.toString() ?: return
        if (allowedPackages.contains(pkg) || pkg.contains("launcher") || pkg.contains("inputmethod")) return

        val now = System.currentTimeMillis()
        if (now - lastBlockTime < 2200) return
        lastBlockTime = now

        val msg = motivations[(now % motivations.size).toInt()]
        Toast.makeText(this, "🔒 Focus Mode ON! पढ़ाई पर वापस लौटें!", Toast.LENGTH_LONG).show()
        tts?.speak(msg, TextToSpeech.QUEUE_FLUSH, null, "mfs_block_warn")

        // Immediately close/leave distracting app & bring MahaFocusStudy back to front!
        performGlobalAction(GLOBAL_ACTION_HOME)
        val backIntent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        startActivity(backIntent)
    }

    override fun onInterrupt() {}

    override fun onDestroy() {
        tts?.stop()
        tts?.shutdown()
        super.onDestroy()
    }
}
