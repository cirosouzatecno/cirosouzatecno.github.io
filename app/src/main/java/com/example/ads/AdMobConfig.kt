package com.example.ads

import com.example.BuildConfig

/**
 * Centralizes AdMob identifiers for Tigre da Sorte.
 *
 * Debug builds automatically use Google's official test Ad Unit IDs to prevent
 * invalid-traffic policy issues during development, while release builds use
 * the production Ad Unit IDs registered in AdMob.
 */
object AdMobConfig {
    const val APP_ID: String = "ca-app-pub-8451606340225228~1296987255"

    const val PROD_BANNER_AD_UNIT_ID: String = "ca-app-pub-8451606340225228/2499076640"
    const val PROD_APP_OPEN_AD_UNIT_ID: String = "ca-app-pub-8451606340225228/2883676294"
    const val PROD_REWARDED_AD_UNIT_ID: String = "ca-app-pub-8451606340225228/2313876836"

    private const val TEST_BANNER_AD_UNIT_ID: String = "ca-app-pub-3940256099942544/9214589741"
    private const val TEST_APP_OPEN_AD_UNIT_ID: String = "ca-app-pub-3940256099942544/9257395921"
    private const val TEST_REWARDED_AD_UNIT_ID: String = "ca-app-pub-3940256099942544/5224354917"

    val bannerAdUnitId: String
        get() = if (BuildConfig.DEBUG) TEST_BANNER_AD_UNIT_ID else PROD_BANNER_AD_UNIT_ID

    val appOpenAdUnitId: String
        get() = if (BuildConfig.DEBUG) TEST_APP_OPEN_AD_UNIT_ID else PROD_APP_OPEN_AD_UNIT_ID

    val rewardedAdUnitId: String
        get() = if (BuildConfig.DEBUG) TEST_REWARDED_AD_UNIT_ID else PROD_REWARDED_AD_UNIT_ID
}
