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
        assertFalse(
            AdMobReleaseValidator.isProductionAdMobConfig(
                "ca-app-pub-1234567890123456~1111111111",
                "ca-app-pub-1234567890123456/2222222222",
                AdMobReleaseValidator.TEST_REWARDED_ID
            )
        )
        assertTrue(
            AdMobReleaseValidator.isProductionAdMobConfig(
                "ca-app-pub-1234567890123456~1111111111",
                "ca-app-pub-1234567890123456/2222222222",
                "ca-app-pub-1234567890123456/3333333333"
            )
        )
    }

    @Test
    fun enforcesCreditPolicy() {
        assertEquals(10, MonetizationConfig.INITIAL_CREDITS)
        assertEquals(5, MonetizationConfig.REWARDED_AD_CREDITS)

        assertTrue(CreditPolicy.canCapture(credits = 1, isPro = false))
        assertFalse(CreditPolicy.canCapture(credits = 0, isPro = false))
        assertTrue(CreditPolicy.canCapture(credits = 0, isPro = false, isStoppingVideo = true))
        assertTrue(CreditPolicy.canCapture(credits = 0, isPro = true))

        assertEquals(9, CreditPolicy.creditsAfterCapture(credits = 10, isPro = false))
        assertEquals(0, CreditPolicy.creditsAfterCapture(credits = 0, isPro = false))
        assertEquals(5, CreditPolicy.creditsAfterCapture(credits = 5, isPro = false, isStoppingVideo = true))
        assertEquals(5, CreditPolicy.creditsAfterCapture(credits = 5, isPro = true))

        assertEquals(5, CreditPolicy.creditsAfterReward(credits = 0))
        assertEquals(15, CreditPolicy.creditsAfterReward(credits = 10))
        assertEquals(MonetizationConfig.MAX_CREDITS, CreditPolicy.creditsAfterReward(credits = 998))

        assertEquals("PRO ∞", CreditPolicy.formatBadgeLabel(credits = 0, isPro = true))
        assertEquals("10 cr", CreditPolicy.formatBadgeLabel(credits = 10, isPro = false))
    }

    @Test
    fun exposesValidProductAndPrivacyUrl() {
        assertEquals("clickcam_remove_ads", MonetizationConfig.PRODUCT_REMOVE_ADS)
        assertTrue(MonetizationConfig.PRIVACY_POLICY_URL.startsWith("https://"))
        assertTrue(MonetizationConfig.PRIVACY_POLICY_URL.endsWith("privacy-policy.html"))
    }
}
