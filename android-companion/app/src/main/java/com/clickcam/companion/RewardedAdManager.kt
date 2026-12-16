package com.clickcam.companion

import android.app.Activity
import android.content.Context
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback

/**
 * Preloads and displays AdMob Rewarded Ads to grant camera credits.
 */
class RewardedAdManager {

    private var rewardedAd: RewardedAd? = null
    private var loading = false

    val isReady: Boolean
        get() = rewardedAd != null

    fun preload(context: Context) {
        if (loading || rewardedAd != null) return
        loading = true
        val appContext = context.applicationContext
        val request = AdRequest.Builder().build()
        RewardedAd.load(
            appContext,
            BuildConfig.ADMOB_REWARDED_ID,
            request,
            object : RewardedAdLoadCallback() {
                override fun onAdLoaded(ad: RewardedAd) {
                    loading = false
                    rewardedAd = ad
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    loading = false
                    rewardedAd = null
                }
            }
        )
    }

    fun show(
        activity: Activity,
        onRewardEarned: () -> Unit,
        onUnavailable: () -> Unit,
        onDismissed: () -> Unit = {}
    ) {
        val ad = rewardedAd
        if (ad == null) {
            preload(activity)
            onUnavailable()
            return
        }

        var rewarded = false
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                rewardedAd = null
                preload(activity)
                onDismissed()
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                rewardedAd = null
                preload(activity)
                if (!rewarded) {
                    onUnavailable()
                }
            }
        }

        ad.show(activity) {
            rewarded = true
            onRewardEarned()
        }
    }

    fun destroy() {
        rewardedAd = null
        loading = false
    }
}
