package com.example

import android.app.Activity
import android.app.Application
import android.os.Bundle
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import com.example.ads.AppOpenAdManager
import com.example.ads.RewardedAdManager
import com.google.android.gms.ads.AdActivity
import com.google.android.gms.ads.MobileAds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class TigreDaSorteApp : Application(), Application.ActivityLifecycleCallbacks {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val appOpenAdManager = AppOpenAdManager()
    private val rewardedAdManager = RewardedAdManager()

    private var currentActivity: Activity? = null
    private var initialSplashCompleted: Boolean = false

    @Volatile
    private var mobileAdsInitialized: Boolean = false

    private val processLifecycleObserver = object : DefaultLifecycleObserver {
        override fun onStart(owner: LifecycleOwner) {
            if (!initialSplashCompleted || !mobileAdsInitialized) return
            val activity = currentActivity ?: return
            appOpenAdManager.showAdIfAvailable(activity)
        }
    }

    override fun onCreate() {
        super.onCreate()
        registerActivityLifecycleCallbacks(this)
        ProcessLifecycleOwner.get().lifecycle.addObserver(processLifecycleObserver)

        appScope.launch {
            try {
                MobileAds.initialize(this@TigreDaSorteApp) {
                    mobileAdsInitialized = true
                    appScope.launch(Dispatchers.Main) {
                        appOpenAdManager.loadAd(this@TigreDaSorteApp)
                            rewardedAdManager.loadAd(this@TigreDaSorteApp)
                    }
                }
            } catch (e: Exception) {
                // AdMob initialization failure must not block the game.
                // App open ads simply won't be shown; the rest of the app works normally.
                mobileAdsInitialized = false
            }
        }
    }

    /**
     * Called when the in-app splash animation finishes on cold launch.
     * Shows a preloaded App Open Ad if available, then invokes [onComplete].
     */
    fun onInitialSplashFinished(activity: Activity, onComplete: () -> Unit) {
        initialSplashCompleted = true
        if (mobileAdsInitialized) {
            appOpenAdManager.showAdIfAvailable(activity, onComplete)
        } else {
            onComplete()
        }
    }

    /**
     * Shows a preloaded App Open Ad if available, otherwise loads one and invokes [onComplete].
     * Intended to be called from the Activity layer (e.g. every N spins).
     */
    fun showAppOpenAd(activity: Activity, onComplete: () -> Unit = {}) {
        appOpenAdManager.showAdIfAvailable(activity, onComplete)
    }

    /**
     * Exibe o anúncio premiado (rewarded). A recompensa só é entregue via [onUserEarnedReward]
     * depois que o usuário assiste o anúncio até o final.
     */
    fun showRewardedAd(
        activity: Activity,
        onUserEarnedReward: (Int) -> Unit,
        onComplete: () -> Unit = {}
    ) {
        rewardedAdManager.showAd(activity, onUserEarnedReward, onComplete)
    }

    override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit

    override fun onActivityStarted(activity: Activity) {
        if (!appOpenAdManager.isShowingAd && activity !is AdActivity) {
            currentActivity = activity
        }
    }

    override fun onActivityResumed(activity: Activity) {
        if (!appOpenAdManager.isShowingAd && activity !is AdActivity) {
            currentActivity = activity
        }
    }

    override fun onActivityPaused(activity: Activity) = Unit

    override fun onActivityStopped(activity: Activity) = Unit

    override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit

    override fun onActivityDestroyed(activity: Activity) {
        if (currentActivity === activity) {
            currentActivity = null
        }
    }
}
