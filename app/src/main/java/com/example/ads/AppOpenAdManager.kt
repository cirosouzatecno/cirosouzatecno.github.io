package com.example.ads

import android.app.Activity
import android.content.Context
import android.util.Log
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.appopen.AppOpenAd
import java.util.Date

/**
 * Loads, caches (up to 4 hours per AdMob guidance), and displays App Open Ads.
 */
class AppOpenAdManager(
    private val adUnitId: String = AdMobConfig.appOpenAdUnitId
) {
    private var appOpenAd: AppOpenAd? = null
    private var isLoadingAd: Boolean = false
    private var loadTime: Long = 0L

    @Volatile
    var isShowingAd: Boolean = false
        private set

    fun loadAd(context: Context) {
        if (isLoadingAd || isAdAvailable()) {
            return
        }

        isLoadingAd = true
        val request = AdRequest.Builder().build()
        AppOpenAd.load(
            context.applicationContext,
            adUnitId,
            request,
            object : AppOpenAd.AppOpenAdLoadCallback() {
                override fun onAdLoaded(ad: AppOpenAd) {
                    appOpenAd = ad
                    isLoadingAd = false
                    loadTime = Date().time
                    Log.d(TAG, "App Open ad loaded.")
                }

                override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                    isLoadingAd = false
                    Log.w(TAG, "App Open ad failed to load: ${loadAdError.message}")
                }
            }
        )
    }

    fun showAdIfAvailable(
        activity: Activity,
        onShowAdComplete: () -> Unit = {}
    ) {
        if (isShowingAd || activity.isFinishing || activity.isDestroyed) {
            onShowAdComplete()
            return
        }

        val adToShow = appOpenAd
        if (adToShow == null || !isAdNotExpired()) {
            appOpenAd = null
            onShowAdComplete()
            loadAd(activity)
            return
        }

        adToShow.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                appOpenAd = null
                isShowingAd = false
                onShowAdComplete()
                loadAd(activity)
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                appOpenAd = null
                isShowingAd = false
                Log.w(TAG, "App Open ad failed to show: ${adError.message}")
                onShowAdComplete()
                loadAd(activity)
            }

            override fun onAdShowedFullScreenContent() {
                Log.d(TAG, "App Open ad shown.")
            }
        }

        isShowingAd = true
        adToShow.show(activity)
    }

    private fun isAdAvailable(): Boolean {
        return appOpenAd != null && isAdNotExpired()
    }

    private fun isAdNotExpired(): Boolean {
        val elapsedMillis = Date().time - loadTime
        val expirationMillis = MILLIS_PER_HOUR * AD_EXPIRATION_HOURS
        return elapsedMillis < expirationMillis
    }

    private companion object {
        const val TAG = "AppOpenAdManager"
        const val AD_EXPIRATION_HOURS = 4L
        const val MILLIS_PER_HOUR = 3_600_000L
    }
}
