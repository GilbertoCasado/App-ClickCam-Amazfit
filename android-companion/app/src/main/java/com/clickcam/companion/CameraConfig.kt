package com.clickcam.companion

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

enum class CameraLens(val wireValue: String, val label: String) {
    BACK("back", "Traseira"),
    FRONT("front", "Frontal");

    fun toggle(): CameraLens = if (this == BACK) FRONT else BACK

    companion object {
        fun fromWire(value: String?): CameraLens =
            entries.firstOrNull { it.wireValue == value } ?: BACK
    }
}

enum class FlashSetting(val wireValue: String, val label: String) {
    OFF("off", "Flash: Off"),
    AUTO("auto", "Flash: Auto"),
    ON("on", "Flash: On"),
    TORCH("torch", "Lanterna");

    fun next(): FlashSetting = when (this) {
        OFF -> AUTO
        AUTO -> ON
        ON -> TORCH
        TORCH -> OFF
    }

    companion object {
        fun fromWire(value: String?): FlashSetting =
            entries.firstOrNull { it.wireValue == value } ?: OFF
    }
}

enum class CaptureMode(val wireValue: String, val label: String) {
    VIDEO("video", "Vídeo"),
    PHOTO("photo", "Foto");

    companion object {
        fun fromWire(value: String?): CaptureMode =
            entries.firstOrNull { it.wireValue == value } ?: PHOTO
    }
}

enum class AspectRatioMode(val wireValue: String, val label: String) {
    RATIO_4_3("3:4", "3:4"),
    RATIO_16_9("9:16", "9:16"),
    FULL("full", "Full");

    fun next(): AspectRatioMode = when (this) {
        RATIO_4_3 -> RATIO_16_9
        RATIO_16_9 -> FULL
        FULL -> RATIO_4_3
    }

    companion object {
        fun fromWire(value: String?): AspectRatioMode =
            entries.firstOrNull { it.wireValue == value } ?: RATIO_4_3
    }
}

enum class PhoneTimer(val seconds: Int, val label: String) {
    OFF(0, "Off"),
    SEC_3(3, "3s"),
    SEC_5(5, "5s"),
    SEC_10(10, "10s");

    fun next(): PhoneTimer = when (this) {
        OFF -> SEC_3
        SEC_3 -> SEC_5
        SEC_5 -> SEC_10
        SEC_10 -> OFF
    }

    companion object {
        fun fromSeconds(seconds: Int): PhoneTimer =
            entries.firstOrNull { it.seconds == seconds } ?: OFF
    }
}

data class CaptureResult(
    val ok: Boolean,
    val method: String,
    val detail: String,
    val savedUri: String? = null,
    val recording: Boolean = false
)

object ZoomPresetHelper {
    fun availablePresets(minZoom: Float, maxZoom: Float): List<Float> {
        val list = mutableListOf<Float>()
        if (minZoom <= 0.68f) {
            list.add(0.6f)
        }
        list.add(1.0f)
        if (maxZoom >= 2.0f) {
            list.add(2.0f)
        }
        if (maxZoom >= 5.0f && minZoom > 0.68f) {
            list.add(5.0f)
        }
        return list
    }

    fun formatZoomLabel(zoom: Float, isActive: Boolean): String {
        val rounded = (zoom * 10f).toInt() / 10f
        return when {
            abs(zoom - 0.6f) < 0.08f -> if (isActive) "0.6×" else "0.6"
            abs(zoom - 1.0f) < 0.08f -> "1×"
            abs(zoom - 2.0f) < 0.08f -> if (isActive) "2×" else "2"
            abs(zoom - 5.0f) < 0.08f -> if (isActive) "5×" else "5"
            else -> String.format(Locale.US, "%.1f×", rounded)
        }
    }
}

object OrientationHelper {
    fun toRotationSteps(orientationDegrees: Int): Int? {
        if (orientationDegrees < 0) return null
        val normalized = orientationDegrees % 360
        return when {
            normalized in 45..134 -> 270
            normalized in 135..224 -> 180
            normalized in 225..314 -> 90
            else -> 0
        }
    }

    fun toIconRotationDegrees(rotationSteps: Int): Float = when (rotationSteps) {
        90 -> 90f
        180 -> 180f
        270 -> -90f
        else -> 0f
    }
}

object CameraConfig {
    const val MEDIA_RELATIVE_PATH = "DCIM/Camera"

    fun buildPhotoDisplayName(timestampMs: Long = System.currentTimeMillis()): String {
        val formatter = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US)
        return "ClickCam_${formatter.format(Date(timestampMs))}"
    }

    fun buildVideoDisplayName(timestampMs: Long = System.currentTimeMillis()): String {
        val formatter = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US)
        return "ClickCam_VID_${formatter.format(Date(timestampMs))}"
    }
}
