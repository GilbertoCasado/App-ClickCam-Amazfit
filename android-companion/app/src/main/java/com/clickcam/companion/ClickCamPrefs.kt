package com.clickcam.companion

import android.content.Context
import android.content.SharedPreferences
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class TriggerMode(val wireValue: String) {
    AUTO_THEN_TAP("AUTO_THEN_TAP"),
    FIXED_TAP("FIXED_TAP");

    companion object {
        fun fromWire(value: String?): TriggerMode =
            entries.firstOrNull { it.wireValue == value } ?: AUTO_THEN_TAP
    }
}

object ClickCamPrefs {
    private const val PREFS_NAME = "clickcam_prefs"
    private const val KEY_PORT = "port"
    private const val KEY_MODE = "trigger_mode"
    private const val KEY_TAP_X = "tap_x_percent"
    private const val KEY_TAP_Y = "tap_y_percent"

    const val DEFAULT_PORT = 8765
    const val DEFAULT_TAP_X = 0.50f
    const val DEFAULT_TAP_Y = 0.86f
    private const val MAX_EVENTS = 10

    private val eventLock = Any()
    private val recentEvents = ArrayDeque<String>(MAX_EVENTS)
    private val listeners = mutableSetOf<() -> Unit>()

    private fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getPort(context: Context): Int =
        prefs(context).getInt(KEY_PORT, DEFAULT_PORT)

    fun getTriggerMode(context: Context): TriggerMode =
        TriggerMode.fromWire(prefs(context).getString(KEY_MODE, TriggerMode.AUTO_THEN_TAP.wireValue))

    fun setTriggerMode(context: Context, mode: TriggerMode) {
        prefs(context).edit().putString(KEY_MODE, mode.wireValue).apply()
    }

    fun getTapXPercent(context: Context): Float =
        prefs(context).getFloat(KEY_TAP_X, DEFAULT_TAP_X).coerceIn(0.05f, 0.95f)

    fun getTapYPercent(context: Context): Float =
        prefs(context).getFloat(KEY_TAP_Y, DEFAULT_TAP_Y).coerceIn(0.05f, 0.95f)

    fun setTapCoordinates(context: Context, xPercent: Float, yPercent: Float) {
        prefs(context).edit()
            .putFloat(KEY_TAP_X, xPercent.coerceIn(0.05f, 0.95f))
            .putFloat(KEY_TAP_Y, yPercent.coerceIn(0.05f, 0.95f))
            .apply()
    }

    fun resetTapCoordinates(context: Context) {
        setTapCoordinates(context, DEFAULT_TAP_X, DEFAULT_TAP_Y)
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
