package com.clickcam.companion

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MonetizationConfigTest {

    @Test
    fun evaluatesAdVisibilityPolicy() {
        assertTrue(AdVisibilityPolicy.shouldShowAds(isAdsRemoved = false, isRecordingVideo = false))
        assertFalse(AdVisibilityPolicy.shouldShowAds(isAdsRemoved = true, isRecordingVideo = false))
        assertFalse(AdVisibilityPolicy.shouldShowAds(isAdsRemoved = false, isRecordingVideo = true))
        assertFalse(AdVisibilityPolicy.shouldShowAds(isAdsRemoved = true, isRecordingVideo = true))
    }

    @Test
    fun exposesValidProductAndPrivacyUrl() {
        assertEquals("clickcam_remove_ads", MonetizationConfig.PRODUCT_REMOVE_ADS)
        assertTrue(MonetizationConfig.PRIVACY_POLICY_URL.startsWith("https://"))
        assertTrue(MonetizationConfig.PRIVACY_POLICY_URL.endsWith("privacy-policy.html"))
    }
}
