package com.clickcam.companion

object MonetizationConfig {
    const val PRODUCT_REMOVE_ADS = "clickcam_remove_ads"
    const val PRIVACY_POLICY_URL =
        "https://gilbertocasado.github.io/App-ClickCam-Amazfit/privacy-policy.html"
}

object AdVisibilityPolicy {
    fun shouldShowAds(isAdsRemoved: Boolean, isRecordingVideo: Boolean): Boolean =
        !isAdsRemoved && !isRecordingVideo
}
