package com.example.ads

import android.app.Activity
import android.content.Context
import android.util.Log
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.rewarded.RewardItem
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback

private const val TAG = "RewardedAdManager"

/**
 * Carrega e exibe anúncios premiados (Rewarded Ads) do AdMob.
 *
 * O anúncio só concede o crédito depois de assistido até o final, via callback
 * de recompensa do [RewardedAd.show], evitando creditar saldo sem a
 * visualização obrigatória.
 */
class RewardedAdManager(
    private val adUnitId: String = AdMobConfig.rewardedAdUnitId
) {
    private var rewardedAd: RewardedAd? = null
    private var isLoadingAd: Boolean = false
    private var context: Context? = null

    @Volatile
    var isShowingAd: Boolean = false
        private set

    fun loadAd(context: Context) {
        if (isLoadingAd || rewardedAd != null) {
            return
        }

        this.context = context.applicationContext
        isLoadingAd = true
        val request = AdRequest.Builder().build()
        RewardedAd.load(
            context,
            adUnitId,
            request,
            object : RewardedAdLoadCallback() {
                override fun onAdLoaded(ad: RewardedAd) {
                    rewardedAd = ad
                    isLoadingAd = false
                    Log.d(TAG, "Rewarded ad loaded.")
                }

                override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                    isLoadingAd = false
                    Log.w(TAG, "Rewarded ad failed to load: ${loadAdError.message}")
                }
            }
        )
    }

    fun showAd(
        activity: Activity,
        onUserEarnedReward: (Int) -> Unit,
        onShowComplete: () -> Unit = {}
    ) {
        if (isShowingAd || activity.isFinishing || activity.isDestroyed) {
            onShowComplete()
            return
        }

        val adToShow = rewardedAd
        if (adToShow == null) {
            isShowingAd = false
            onShowComplete()
            context?.let { loadAd(it) }
            return
        }

        adToShow.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                rewardedAd = null
                isShowingAd = false
                onShowComplete()
                context?.let { loadAd(it) }
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                rewardedAd = null
                isShowingAd = false
                Log.w(TAG, "Rewarded ad failed to show: ${adError.message}")
                onShowComplete()
                context?.let { loadAd(it) }
            }

            override fun onAdShowedFullScreenContent() {
                Log.d(TAG, "Rewarded ad shown.")
            }
        }

        isShowingAd = true
        adToShow.show(activity) { reward: RewardItem ->
            onUserEarnedReward(reward.amount)
        }
    }
}
