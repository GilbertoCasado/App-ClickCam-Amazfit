package com.clickcam.companion

object MonetizationConfig {
    const val PRODUCT_REMOVE_ADS = "clickcam_remove_ads"
    const val PRIVACY_POLICY_URL =
        "https://gilbertocasado.github.io/App-ClickCam-Amazfit/privacy-policy.html"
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

    fun isProductionAdMobConfig(appId: String, bannerId: String): Boolean {
        return appId.startsWith("ca-app-pub-") &&
            bannerId.startsWith("ca-app-pub-") &&
            appId != TEST_APP_ID &&
            bannerId != TEST_BANNER_ID
    }
}
