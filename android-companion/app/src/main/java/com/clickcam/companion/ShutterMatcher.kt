package com.clickcam.companion

import kotlin.math.abs

object ShutterMatcher {
    private val SHUTTER_VIEW_ID_TOKENS = listOf(
        "v9_shutter_button_internal",
        "shutter_button",
        "camera_shutter",
        "capture_button",
        "btn_shutter",
        "take_photo",
        "photo_shutter",
        "shutter_btn",
        "record_shutter"
    )

    private val SHUTTER_DESCRIPTION_TOKENS = listOf(
        "obturador",
        "tirar foto",
        "bater foto",
        "capturar",
        "gravar",
        "shutter",
        "take photo",
        "take picture",
        "capture"
    )

    private val EXCLUDED_TOKENS = listOf(
        "trocar",
        "alternar",
        "switch",
        "flip",
        "flash",
        "timer",
        "temporizador",
        "config",
        "settings",
        "galeria",
        "gallery",
        "thumbnail",
        "miniatura",
        "zoom",
        "filtro",
        "filter"
    )

    fun isShutterCandidate(
        viewIdResourceName: String?,
        contentDescription: String?,
        text: String?
    ): Boolean {
        val idLower = viewIdResourceName.orEmpty().lowercase()
        val descLower = contentDescription.orEmpty().lowercase()
        val textLower = text.orEmpty().lowercase()
        val combined = "$idLower $descLower $textLower"

        if (EXCLUDED_TOKENS.any { combined.contains(it) }) {
            return false
        }

        if (SHUTTER_VIEW_ID_TOKENS.any { idLower.contains(it) }) {
            return true
        }

        return SHUTTER_DESCRIPTION_TOKENS.any { descLower.contains(it) || textLower.contains(it) }
    }

    data class ScreenPoint(val x: Float, val y: Float)

    fun computeTapPoint(
        tapXPercent: Float,
        tapYPercent: Float,
        widthPx: Int,
        heightPx: Int,
        isLandscape: Boolean
    ): ScreenPoint {
        val safeW = widthPx.coerceAtLeast(1)
        val safeH = heightPx.coerceAtLeast(1)
        val clampedX = tapXPercent.coerceIn(0.05f, 0.95f)
        val clampedY = tapYPercent.coerceIn(0.05f, 0.95f)

        val isDefaultPortraitCoords =
            abs(clampedX - ClickCamPrefs.DEFAULT_TAP_X) < 0.01f &&
                abs(clampedY - ClickCamPrefs.DEFAULT_TAP_Y) < 0.01f

        val effectiveXPercent = if (isLandscape && isDefaultPortraitCoords) 0.86f else clampedX
        val effectiveYPercent = if (isLandscape && isDefaultPortraitCoords) 0.50f else clampedY

        return ScreenPoint(
            x = safeW * effectiveXPercent,
            y = safeH * effectiveYPercent
        )
    }
}
