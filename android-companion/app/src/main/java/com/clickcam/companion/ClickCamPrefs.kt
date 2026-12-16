package com.clickcam.companion

import android.content.Context
import android.content.SharedPreferences
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ClickCamPrefs {
    private const val PREFS_NAME = "clickcam_prefs"
    private const val KEY_PORT = "port"
    private const val KEY_LENS = "camera_lens"
    private const val KEY_FLASH = "camera_flash"
    private const val KEY_CAPTURE_MODE = "capture_mode"
    private const val KEY_ASPECT_RATIO = "aspect_ratio"
    private const val KEY_PHONE_TIMER = "phone_timer"
    private const val KEY_GRID_ENABLED = "grid_enabled"
    private const val KEY_SHUTTER_SOUND = "shutter_sound"
    private const val KEY_LAST_URI = "last_saved_uri"
    private const val KEY_LAST_MIME = "last_saved_mime"
    private const val KEY_ADS_REMOVED = "ads_removed"
    private const val KEY_CREDITS = "capture_credits"

    const val DEFAULT_PORT = 8765
    private const val MAX_EVENTS = 10

    private val eventLock = Any()
    private val recentEvents = ArrayDeque<String>(MAX_EVENTS)
    private val listeners = mutableSetOf<() -> Unit>()

    private fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getPort(context: Context): Int =
        prefs(context).getInt(KEY_PORT, DEFAULT_PORT)

    fun getLens(context: Context): CameraLens =
        CameraLens.fromWire(prefs(context).getString(KEY_LENS, CameraLens.BACK.wireValue))

    fun setLens(context: Context, lens: CameraLens) {
        prefs(context).edit().putString(KEY_LENS, lens.wireValue).apply()
    }

    fun getFlash(context: Context): FlashSetting =
        FlashSetting.fromWire(prefs(context).getString(KEY_FLASH, FlashSetting.OFF.wireValue))

    fun setFlash(context: Context, flash: FlashSetting) {
        prefs(context).edit().putString(KEY_FLASH, flash.wireValue).apply()
    }

    fun getCaptureMode(context: Context): CaptureMode =
        CaptureMode.fromWire(prefs(context).getString(KEY_CAPTURE_MODE, CaptureMode.PHOTO.wireValue))

    fun setCaptureMode(context: Context, mode: CaptureMode) {
        prefs(context).edit().putString(KEY_CAPTURE_MODE, mode.wireValue).apply()
    }

    fun getAspectRatio(context: Context): AspectRatioMode =
        AspectRatioMode.fromWire(prefs(context).getString(KEY_ASPECT_RATIO, AspectRatioMode.RATIO_4_3.wireValue))

    fun setAspectRatio(context: Context, ratio: AspectRatioMode) {
        prefs(context).edit().putString(KEY_ASPECT_RATIO, ratio.wireValue).apply()
    }

    fun getPhoneTimer(context: Context): PhoneTimer =
        PhoneTimer.fromSeconds(prefs(context).getInt(KEY_PHONE_TIMER, 0))

    fun setPhoneTimer(context: Context, timer: PhoneTimer) {
        prefs(context).edit().putInt(KEY_PHONE_TIMER, timer.seconds).apply()
    }

    fun isGridEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_GRID_ENABLED, false)

    fun setGridEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_GRID_ENABLED, enabled).apply()
    }

    fun isShutterSoundEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_SHUTTER_SOUND, true)

    fun setShutterSoundEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_SHUTTER_SOUND, enabled).apply()
    }

    fun getLastSavedUri(context: Context): String? =
        prefs(context).getString(KEY_LAST_URI, null)

    fun getLastSavedMime(context: Context): String =
        prefs(context).getString(KEY_LAST_MIME, "image/jpeg") ?: "image/jpeg"

    fun setLastSavedMedia(context: Context, uri: String?, mimeType: String) {
        prefs(context).edit()
            .putString(KEY_LAST_URI, uri)
            .putString(KEY_LAST_MIME, mimeType)
            .apply()
    }

    fun isAdsRemoved(context: Context): Boolean =
        prefs(context).getBoolean(KEY_ADS_REMOVED, false)

    fun setAdsRemoved(context: Context, removed: Boolean) {
        prefs(context).edit().putBoolean(KEY_ADS_REMOVED, removed).apply()
    }

    fun getCredits(context: Context): Int {
        val sp = prefs(context)
        if (!sp.contains(KEY_CREDITS)) {
            sp.edit().putInt(KEY_CREDITS, MonetizationConfig.INITIAL_CREDITS).apply()
            return MonetizationConfig.INITIAL_CREDITS
        }
        return sp.getInt(KEY_CREDITS, MonetizationConfig.INITIAL_CREDITS).coerceAtLeast(0)
    }

    fun setCredits(context: Context, value: Int) {
        prefs(context).edit()
            .putInt(KEY_CREDITS, value.coerceIn(0, MonetizationConfig.MAX_CREDITS))
            .apply()
    }

    fun consumeCreditIfNeeded(context: Context, isStoppingVideo: Boolean = false): Boolean {
        val isPro = isAdsRemoved(context)
        val current = getCredits(context)
        if (!CreditPolicy.canCapture(current, isPro, isStoppingVideo)) {
            return false
        }
        val next = CreditPolicy.creditsAfterCapture(current, isPro, isStoppingVideo)
        if (next != current) {
            setCredits(context, next)
        }
        return true
    }

    fun addRewardCredits(
        context: Context,
        amount: Int = MonetizationConfig.REWARDED_AD_CREDITS
    ): Int {
        val next = CreditPolicy.creditsAfterReward(getCredits(context), amount)
        setCredits(context, next)
        return next
    }

    fun appendEvent(message: String) {
        val time = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
        val line = "[$time] $message"
        val snapshot: List<() -> Unit>
        synchronized(eventLock) {
            if (recentEvents.size >= MAX_EVENTS) {
                recentEvents.removeLast()
            }
            recentEvents.addFirst(line)
            snapshot = listeners.toList()
        }
        snapshot.forEach { it.invoke() }
    }

    fun getRecentEvents(): List<String> =
        synchronized(eventLock) { recentEvents.toList() }

    fun addEventListener(listener: () -> Unit) {
        synchronized(eventLock) { listeners.add(listener) }
    }

    fun removeEventListener(listener: () -> Unit) {
        synchronized(eventLock) { listeners.remove(listener) }
    }
}
