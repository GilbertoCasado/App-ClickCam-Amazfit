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
        assertFalse(
            AdVisibilityPolicy.shouldShowAds(
                isAdsRemoved = false,
                isRecordingVideo = false,
                canRequestAds = false
            )
        )
    }

    @Test
    fun validatesProductionAdMobIds() {
        assertFalse(
            AdMobReleaseValidator.isProductionAdMobConfig(
                AdMobReleaseValidator.TEST_APP_ID,
                AdMobReleaseValidator.TEST_BANNER_ID
            )
        )
        assertFalse(
            AdMobReleaseValidator.isProductionAdMobConfig(
                "invalid",
                "ca-app-pub-1234567890123456/0987654321"
            )
        )
        assertTrue(
            AdMobReleaseValidator.isProductionAdMobConfig(
                "ca-app-pub-1234567890123456~1111111111",
                "ca-app-pub-1234567890123456/2222222222"
            )
        )
    }

    @Test
    fun exposesValidProductAndPrivacyUrl() {
        assertEquals("clickcam_remove_ads", MonetizationConfig.PRODUCT_REMOVE_ADS)
        assertTrue(MonetizationConfig.PRIVACY_POLICY_URL.startsWith("https://"))
        assertTrue(MonetizationConfig.PRIVACY_POLICY_URL.endsWith("privacy-policy.html"))
    }
}
