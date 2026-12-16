package com.clickcam.companion

object MonetizationConfig {
    const val PRODUCT_REMOVE_ADS = "clickcam_remove_ads"
    const val PRIVACY_POLICY_URL =
        "https://gilbertocasado.github.io/App-ClickCam-Amazfit/privacy-policy.html"
    const val INITIAL_CREDITS = 10
    const val REWARDED_AD_CREDITS = 5
    const val MAX_CREDITS = 999
}

object CreditPolicy {
    fun canCapture(credits: Int, isPro: Boolean, isStoppingVideo: Boolean = false): Boolean =
        isPro || isStoppingVideo || credits > 0

    fun creditsAfterCapture(
        credits: Int,
        isPro: Boolean,
        isStoppingVideo: Boolean = false
    ): Int = if (isPro || isStoppingVideo) credits else (credits - 1).coerceAtLeast(0)

    fun creditsAfterReward(
        credits: Int,
        rewardAmount: Int = MonetizationConfig.REWARDED_AD_CREDITS
    ): Int = (credits + rewardAmount.coerceAtLeast(0)).coerceAtMost(MonetizationConfig.MAX_CREDITS)

    fun formatBadgeLabel(credits: Int, isPro: Boolean): String =
        if (isPro) "PRO ∞" else "$credits cr"
}

object AdVisibilityPolicy {
    fun shouldShowAds(
        isAdsRemoved: Boolean,
        isRecordingVideo: Boolean,
        canRequestAds: Boolean = true
    ): Boolean = !isAdsRemoved && !isRecordingVideo && canRequestAds
}

object AdMobReleaseValidator {
    const val TEST_APP_ID = "ca-app-pub-3940256099942544~3347511713"
    const val TEST_BANNER_ID = "ca-app-pub-3940256099942544/6300978111"
    const val TEST_REWARDED_ID = "ca-app-pub-3940256099942544/5224354917"

    fun isProductionAdMobConfig(appId: String, bannerId: String): Boolean {
        return appId.startsWith("ca-app-pub-") &&
            bannerId.startsWith("ca-app-pub-") &&
            appId != TEST_APP_ID &&
            bannerId != TEST_BANNER_ID
    }

    fun isProductionAdMobConfig(appId: String, bannerId: String, rewardedId: String): Boolean {
        return isProductionAdMobConfig(appId, bannerId) &&
            rewardedId.startsWith("ca-app-pub-") &&
            rewardedId != TEST_REWARDED_ID
    }
}
