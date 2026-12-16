package com.clickcam.companion

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CameraConfigTest {

    @Test
    fun togglesLensAndCyclesFlashRatioAndTimer() {
        assertEquals(CameraLens.FRONT, CameraLens.BACK.toggle())
        assertEquals(CameraLens.BACK, CameraLens.FRONT.toggle())
        assertEquals(CameraLens.BACK, CameraLens.fromWire("unknown"))

        assertEquals(FlashSetting.AUTO, FlashSetting.OFF.next())
        assertEquals(FlashSetting.ON, FlashSetting.AUTO.next())
        assertEquals(FlashSetting.TORCH, FlashSetting.ON.next())
        assertEquals(FlashSetting.OFF, FlashSetting.TORCH.next())
        assertEquals(FlashSetting.OFF, FlashSetting.fromWire(null))

        assertEquals(AspectRatioMode.RATIO_16_9, AspectRatioMode.RATIO_4_3.next())
        assertEquals(AspectRatioMode.FULL, AspectRatioMode.RATIO_16_9.next())
        assertEquals(AspectRatioMode.RATIO_4_3, AspectRatioMode.FULL.next())

        assertEquals(PhoneTimer.SEC_3, PhoneTimer.OFF.next())
        assertEquals(PhoneTimer.SEC_5, PhoneTimer.SEC_3.next())
        assertEquals(PhoneTimer.SEC_10, PhoneTimer.SEC_5.next())
        assertEquals(PhoneTimer.OFF, PhoneTimer.SEC_10.next())

        assertEquals(CaptureMode.VIDEO, CaptureMode.fromWire("video"))
        assertEquals(CaptureMode.PHOTO, CaptureMode.fromWire("invalid"))
    }

    @Test
    fun computesZoomPresetsAndDisplayNames() {
        assertEquals(listOf(0.6f, 1.0f, 2.0f), ZoomPresetHelper.availablePresets(0.6f, 10.0f))
        assertEquals(listOf(1.0f, 2.0f, 5.0f), ZoomPresetHelper.availablePresets(1.0f, 8.0f))
        assertEquals("0.6", ZoomPresetHelper.formatZoomLabel(0.6f, false))
        assertEquals("1×", ZoomPresetHelper.formatZoomLabel(1.0f, true))
        assertEquals("2×", ZoomPresetHelper.formatZoomLabel(2.0f, true))
        assertEquals("1.4×", ZoomPresetHelper.formatZoomLabel(1.4f, true))

        val photoName = CameraConfig.buildPhotoDisplayName(1734361200000L)
        assertTrue(photoName.startsWith("ClickCam_"))
        assertEquals("ClickCam_yyyyMMdd_HHmmss".length, photoName.length)

        val videoName = CameraConfig.buildVideoDisplayName(1734361200000L)
        assertTrue(videoName.startsWith("ClickCam_VID_"))
        assertEquals("DCIM/Camera", CameraConfig.MEDIA_RELATIVE_PATH)
    }

    @Test
    fun mapsAccelerometerOrientationToRotationAndIconAngle() {
        assertEquals(null, OrientationHelper.toRotationSteps(-1))
        assertEquals(0, OrientationHelper.toRotationSteps(0))
        assertEquals(0, OrientationHelper.toRotationSteps(350))
        assertEquals(270, OrientationHelper.toRotationSteps(90))
        assertEquals(180, OrientationHelper.toRotationSteps(180))
        assertEquals(90, OrientationHelper.toRotationSteps(270))

        assertEquals(0f, OrientationHelper.toIconRotationDegrees(0), 0.01f)
        assertEquals(90f, OrientationHelper.toIconRotationDegrees(90), 0.01f)
        assertEquals(180f, OrientationHelper.toIconRotationDegrees(180), 0.01f)
        assertEquals(-90f, OrientationHelper.toIconRotationDegrees(270), 0.01f)
    }
}
