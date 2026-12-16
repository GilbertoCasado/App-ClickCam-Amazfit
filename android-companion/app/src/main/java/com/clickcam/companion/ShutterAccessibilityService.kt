package com.clickcam.companion

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.res.Configuration
import android.graphics.Path
import android.graphics.Rect
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.DisplayMetrics
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityWindowInfo
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

data class ShutterResult(
    val ok: Boolean,
    val method: String,
    val detail: String
)

class ShutterAccessibilityService : AccessibilityService() {

    private val mainHandler = Handler(Looper.getMainLooper())

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        ClickCamPrefs.appendEvent("Acessibilidade conectada")
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Triggered only on demand via triggerShutter()
    }

    override fun onInterrupt() {
        // No continuous state to clean up
    }

    override fun onUnbind(intent: android.content.Intent?): Boolean {
        if (instance === this) {
            instance = null
        }
        ClickCamPrefs.appendEvent("Acessibilidade desconectada")
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        if (instance === this) {
            instance = null
        }
        super.onDestroy()
    }

    fun triggerShutter(
        mode: TriggerMode,
        tapXPercent: Float,
        tapYPercent: Float
    ): ShutterResult {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            return executeTriggerOnMainThread(mode, tapXPercent, tapYPercent)
        }

        val latch = CountDownLatch(1)
        var result = ShutterResult(false, "timeout", "Timeout aguardando main thread")
        mainHandler.post {
            try {
                result = executeTriggerOnMainThread(mode, tapXPercent, tapYPercent)
            } finally {
                latch.countDown()
            }
        }
        latch.await(2500, TimeUnit.MILLISECONDS)
        return result
    }

    private fun executeTriggerOnMainThread(
        mode: TriggerMode,
        tapXPercent: Float,
        tapYPercent: Float
    ): ShutterResult {
        if (mode == TriggerMode.AUTO_THEN_TAP) {
            val candidate = findShutterNode()
            if (candidate != null) {
                val clicked = performClickableAction(candidate)
                if (clicked) {
                    return ShutterResult(
                        ok = true,
                        method = "accessibility_click",
                        detail = "Obturador acionado via nó da câmera"
                    )
                }

                val bounds = Rect()
                candidate.getBoundsInScreen(bounds)
                if (!bounds.isEmpty) {
                    val dispatched = dispatchTap(bounds.exactCenterX(), bounds.exactCenterY())
                    if (dispatched) {
                        return ShutterResult(
                            ok = true,
                            method = "accessibility_bounds_tap",
                            detail = "Toque no obturador (${bounds.centerX()}, ${bounds.centerY()})"
                        )
                    }
                }
            }
        }

        val (widthPx, heightPx) = getScreenSizePx()
        val isLandscape = resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        val point = ShutterMatcher.computeTapPoint(
            tapXPercent = tapXPercent,
            tapYPercent = tapYPercent,
            widthPx = widthPx,
            heightPx = heightPx,
            isLandscape = isLandscape
        )
        val tapped = dispatchTap(point.x, point.y)
        return if (tapped) {
            ShutterResult(
                ok = true,
                method = "gesture_tap",
                detail = "Toque simulado em (${point.x.toInt()}, ${point.y.toInt()})"
            )
        } else {
            ShutterResult(
                ok = false,
                method = "gesture_failed",
                detail = "Falha ao despachar gesto de toque"
            )
        }
    }

    private fun findShutterNode(): AccessibilityNodeInfo? {
        val root = rootInActiveWindow
        if (root != null) {
            searchNodeRecursive(root)?.let { return it }
        }

        val windowList = windows ?: return null
        for (window in windowList) {
            if (window.type == AccessibilityWindowInfo.TYPE_APPLICATION) {
                val winRoot = window.root ?: continue
                searchNodeRecursive(winRoot)?.let { return it }
            }
        }
        return null
    }

    private fun searchNodeRecursive(node: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        if (ShutterMatcher.isShutterCandidate(
                viewIdResourceName = node.viewIdResourceName,
                contentDescription = node.contentDescription?.toString(),
                text = node.text?.toString()
            )
        ) {
            return node
        }

        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            val match = searchNodeRecursive(child)
            if (match != null) {
                return match
            }
        }
        return null
    }

    private fun performClickableAction(node: AccessibilityNodeInfo): Boolean {
        var current: AccessibilityNodeInfo? = node
        var depth = 0
        while (current != null && depth < 4) {
            if (current.isClickable && current.isEnabled) {
                if (current.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
                    return true
                }
            }
            current = current.parent
            depth += 1
        }
        return node.performAction(AccessibilityNodeInfo.ACTION_CLICK)
    }

    private fun dispatchTap(x: Float, y: Float): Boolean {
        val path = Path().apply {
            moveTo(x, y)
        }
        val stroke = GestureDescription.StrokeDescription(path, 0L, 60L)
        val gesture = GestureDescription.Builder()
            .addStroke(stroke)
            .build()
        return dispatchGesture(gesture, null, null)
    }

    private fun getScreenSizePx(): Pair<Int, Int> {
        val wm = getSystemService(WINDOW_SERVICE) as WindowManager
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val bounds = wm.currentWindowMetrics.bounds
            Pair(bounds.width(), bounds.height())
        } else {
            @Suppress("DEPRECATION")
            val metrics = DisplayMetrics()
            @Suppress("DEPRECATION")
            wm.defaultDisplay.getRealMetrics(metrics)
            Pair(metrics.widthPixels, metrics.heightPixels)
        }
    }

    companion object {
        @Volatile
        var instance: ShutterAccessibilityService? = null
            private set

        fun isConnected(): Boolean = instance != null
    }
}
