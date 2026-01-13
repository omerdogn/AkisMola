package com.appventures.donotscroll.service

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import com.appventures.donotscroll.data.Prefs
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import android.view.WindowManager
import android.view.Gravity
import android.view.WindowManager.LayoutParams
import android.view.WindowManager.LayoutParams.*
import android.widget.FrameLayout
import android.view.View
import android.content.Context
import androidx.compose.ui.platform.ComposeView
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.foundation.layout.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.Alignment
import java.time.LocalDate
import org.json.JSONObject
import java.time.LocalTime
import java.time.DayOfWeek
import com.appventures.donotscroll.data.LimitSettings
import com.appventures.donotscroll.data.TimeRange
import com.appventures.donotscroll.data.WeekSchedule

enum class OverlayMode { BREAK, BLOCK }

class FocusGuardAccessibilityService : AccessibilityService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private lateinit var prefs: Prefs
    private var wm: WindowManager? = null
    private var overlayView: View? = null
    private var overlayMode: OverlayMode = OverlayMode.BREAK

    private var currentPkg: String? = null
    private var ticker: Job? = null
    private var secondsInApp = 0
    private var usage = mutableMapOf<String, Int>() // minutes per app
    private var today = LocalDate.now().toString()

    override fun onServiceConnected() {
        prefs = Prefs(this)
        wm = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        scope.launch { loadUsage() }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED &&
            event?.eventType != AccessibilityEvent.TYPE_VIEW_SCROLLED) return

        val pkg = event.packageName?.toString() ?: return
        if (pkg == currentPkg) return

        stopTick()
        currentPkg = pkg
        secondsInApp = 0

        scope.launch {
            val st = prefs.settingsFlow().first()
            val nowBlocked = isBlockedNow(st.schedule)

            if (st.enabled && st.targets.contains(pkg)) {
                if (nowBlocked) {
                    overlayMode = OverlayMode.BLOCK
                    showOverlay(st.breakMinutes)
                } else {
                    overlayMode = OverlayMode.BREAK
                    startTick(st)
                }
            } else {
                hideOverlay()
            }
        }
    }

    private fun startTick(st: LimitSettings) {
        ticker = scope.launch {
            while (isActive) {
                delay(1000)
                secondsInApp++

                // her saniye plan değişti mi bak
                if (isBlockedNow(st.schedule)) {
                    overlayMode = OverlayMode.BLOCK
                    showOverlay(st.breakMinutes)
                    continue
                }

                val minutes = secondsInApp / 60
                val usedToday = usage.getOrDefault(currentPkg!!, 0)
                val totalToday = usedToday + (secondsInApp / 60)

                val hitSession = st.sessionMinutes > 0 && minutes >= st.sessionMinutes
                val hitDaily = st.dailyMinutes > 0 && totalToday >= st.dailyMinutes

                if (hitSession || hitDaily) {
                    overlayMode = OverlayMode.BREAK
                    showOverlay(st.breakMinutes)
                } else {
                    hideOverlay()
                }
            }
        }
    }

    private fun stopTick() {
        ticker?.cancel()
        ticker = null
        currentPkg?.let { pkg ->
            usage[pkg] = usage.getOrDefault(pkg, 0) + (secondsInApp / 60)
            scope.launch { saveUsage() }
        }
    }

    private suspend fun loadUsage() {
        val (date, json) = prefs.usageFlow().first()
        today = date
        usage = JSONObject(json).let { jo ->
            val map = mutableMapOf<String, Int>()
            jo.keys().forEach { k -> map[k] = jo.getInt(k) }
            map
        }
    }

    private suspend fun saveUsage() {
        val jo = JSONObject()
        usage.forEach { (k,v) -> jo.put(k,v) }
        prefs.writeUsage(today, jo.toString())
    }

    private fun showOverlay(breakMin: Int) {
        if (overlayView != null) return
        val lp = LayoutParams(
            MATCH_PARENT, MATCH_PARENT,
            TYPE_ACCESSIBILITY_OVERLAY,
            FLAG_LAYOUT_IN_SCREEN or FLAG_FULLSCREEN or FLAG_NOT_FOCUSABLE,
            android.graphics.PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.CENTER }

        val container = FrameLayout(this)
        val compose = ComposeView(this).apply {
            setContent {
                MaterialTheme {
                    Box(Modifier.fillMaxSize().padding(24.dp)) {
                        Surface(
                            modifier = Modifier.fillMaxSize(),
                            tonalElevation = 8.dp
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize().padding(24.dp),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                val isBlock = overlayMode == OverlayMode.BLOCK
                                Text(
                                    if (isBlock) "Bu Saatte Kullanım Kapalı" else "Mola Zamanı",
                                    style = MaterialTheme.typography.headlineMedium
                                )
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    if (isBlock) "Zaman planına göre şu an kısa videolar engelli."
                                    else "Kısa videolarda belirlediğin süre doldu."
                                )
                                Spacer(Modifier.height(20.dp))
                                if (!isBlock) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                        Button(onClick = { hideOverlay(); secondsInApp = 0 }) {
                                            Text("Devam (1 dk sonra)")
                                        }
                                        Button(onClick = { hideOverlay(); secondsInApp = -breakMin * 60 }) {
                                            Text("${breakMin} dk mola")
                                        }
                                    }
                                } else {
                                    // Block kipinde buton yok
                                }
                            }
                        }
                    }
                }
            }
        }
        container.addView(compose)
        wm?.addView(container, lp)
        overlayView = container
    }

    private fun hideOverlay() {
        overlayView?.let { wm?.removeView(it); overlayView = null }
    }

    override fun onInterrupt() {
        stopTick(); hideOverlay()
    }

    override fun onDestroy() {
        stopTick(); hideOverlay()
        scope.cancel()
        super.onDestroy()
    }


    // --- helper: schedule kontrolü ---
    private fun isBlockedNow(s: WeekSchedule): Boolean {
        if (!s.enabled) return false
        val now = LocalTime.now()
        val day = DayOfWeek.from(java.time.LocalDate.now()).value
        val ranges = s.blocks[day] ?: emptyList()
        return ranges.any { inRange(now, it) }
    }

    private fun inRange(now: LocalTime, tr: TimeRange): Boolean {
        val start = LocalTime.parse(tr.start)
        val end = LocalTime.parse(tr.end)
        return if (start <= end) {
            now >= start && now <= end
        } else {
            // geceden sabaha taşan aralık (22:00-07:00 gibi)
            now >= start || now <= end
        }
    }
}