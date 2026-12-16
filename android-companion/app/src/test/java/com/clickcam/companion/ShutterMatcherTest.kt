package com.clickcam.companion

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ShutterMatcherTest {

    @Test
    fun matchesXiaomiAndStandardShutterViewIds() {
        assertTrue(
            ShutterMatcher.isShutterCandidate(
                viewIdResourceName = "com.android.camera:id/v9_shutter_button_internal",
                contentDescription = null,
                text = null
            )
        )
        assertTrue(
            ShutterMatcher.isShutterCandidate(
                viewIdResourceName = "com.google.android.GoogleCamera:id/shutter_button",
                contentDescription = null,
                text = null
            )
        )
    }

    @Test
    fun matchesPortugueseAndEnglishDescriptions() {
        assertTrue(
            ShutterMatcher.isShutterCandidate(
                viewIdResourceName = null,
                contentDescription = "Botão do obturador",
                text = null
            )
        )
        assertTrue(
            ShutterMatcher.isShutterCandidate(
                viewIdResourceName = null,
                contentDescription = "Take photo",
                text = null
            )
        )
    }

    @Test
    fun rejectsNonShutterCameraControls() {
        assertFalse(
            ShutterMatcher.isShutterCandidate(
                viewIdResourceName = "com.android.camera:id/switch_camera_button",
                contentDescription = "Trocar câmera",
                text = null
            )
        )
        assertFalse(
            ShutterMatcher.isShutterCandidate(
                viewIdResourceName = "com.android.camera:id/flash_button",
                contentDescription = "Flash",
                text = null
            )
        )
        assertFalse(
            ShutterMatcher.isShutterCandidate(
                viewIdResourceName = "com.android.camera:id/thumbnail_button",
                contentDescription = "Galeria",
                text = null
            )
        )
    }

    @Test
    fun computesPortraitAndLandscapeDefaultCoordinates() {
        val portrait = ShutterMatcher.computeTapPoint(
            tapXPercent = 0.50f,
            tapYPercent = 0.86f,
            widthPx = 1080,
            heightPx = 2400,
            isLandscape = false
        )
        assertEquals(540f, portrait.x, 0.5f)
        assertEquals(2064f, portrait.y, 0.5f)

        val landscape = ShutterMatcher.computeTapPoint(
            tapXPercent = 0.50f,
            tapYPercent = 0.86f,
            widthPx = 2400,
            heightPx = 1080,
            isLandscape = true
        )
        assertEquals(2064f, landscape.x, 0.5f)
        assertEquals(540f, landscape.y, 0.5f)
    }
}
