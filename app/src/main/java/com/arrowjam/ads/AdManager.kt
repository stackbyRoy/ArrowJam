package com.arrowjam.ads

import android.app.Activity
import android.content.Context
import android.os.Build
import android.util.Log
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class FallbackAdType {
    NONE,
    INTERSTITIAL,
    REWARDED
}

class AdManager private constructor() {

    private var interstitialAd: InterstitialAd? = null
    private var rewardedAd: RewardedAd? = null

    private var isInterstitialLoading = false
    private var isRewardedLoading = false

    @Volatile
    private var isAdMobSupported = false

    // State for in-app fallback ad dialog if AdMob is unavailable or fails to load
    private val _fallbackAdType = MutableStateFlow(FallbackAdType.NONE)
    val fallbackAdType: StateFlow<FallbackAdType> = _fallbackAdType.asStateFlow()

    private var pendingRewardCallback: (() -> Unit)? = null
    private var pendingDismissCallback: (() -> Unit)? = null

    private fun isGooglePlayServicesAvailable(context: Context): Boolean {
        return try {
            val availability = GoogleApiAvailability.getInstance()
            val resultCode = availability.isGooglePlayServicesAvailable(context)
            resultCode == ConnectionResult.SUCCESS
        } catch (t: Throwable) {
            Log.w(TAG, "Google Play Services check failed", t)
            false
        }
    }

    fun initialize(context: Context) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val isAmazon = Build.MANUFACTURER.equals("Amazon", ignoreCase = true)
                if (isAmazon) {
                    Log.i(TAG, "Amazon Fire OS detected: Bypassing AdMob to prevent Google Play Services crashes. In-app fallback ads active.")
                    isAdMobSupported = false
                    return@launch
                }

                if (!isGooglePlayServicesAvailable(context)) {
                    Log.i(TAG, "Google Play Services unavailable on this device: Bypassing AdMob to prevent crashes. In-app fallback ads active.")
                    isAdMobSupported = false
                    return@launch
                }

                isAdMobSupported = true
                MobileAds.initialize(context) {
                    loadInterstitial(context)
                    loadRewarded(context)
                }
            } catch (t: Throwable) {
                Log.w(TAG, "AdMob initialization failed or not supported on this device, falling back to simulated ads", t)
                isAdMobSupported = false
            }
        }
    }

    fun loadInterstitial(context: Context) {
        if (!isAdMobSupported) return
        if (interstitialAd != null || isInterstitialLoading) return
        isInterstitialLoading = true

        try {
            val adRequest = AdRequest.Builder().build()
            InterstitialAd.load(
                context,
                INTERSTITIAL_AD_UNIT_ID,
                adRequest,
                object : InterstitialAdLoadCallback() {
                    override fun onAdLoaded(ad: InterstitialAd) {
                        interstitialAd = ad
                        isInterstitialLoading = false
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        interstitialAd = null
                        isInterstitialLoading = false
                    }
                }
            )
        } catch (t: Throwable) {
            Log.w(TAG, "Failed to load interstitial ad via AdMob", t)
            interstitialAd = null
            isInterstitialLoading = false
        }
    }

    fun showInterstitial(
        activity: Activity,
        onDismiss: () -> Unit
    ) {
        val currentAd = interstitialAd
        if (isAdMobSupported && currentAd != null) {
            try {
                currentAd.fullScreenContentCallback = object : FullScreenContentCallback() {
                    override fun onAdDismissedFullScreenContent() {
                        interstitialAd = null
                        loadInterstitial(activity)
                        onDismiss()
                    }

                    override fun onAdFailedToShowFullScreenContent(error: AdError) {
                        interstitialAd = null
                        loadInterstitial(activity)
                        onDismiss()
                    }
                }
                currentAd.show(activity)
            } catch (t: Throwable) {
                Log.w(TAG, "Failed to show AdMob interstitial, falling back to simulated ad", t)
                interstitialAd = null
                pendingDismissCallback = onDismiss
                _fallbackAdType.value = FallbackAdType.INTERSTITIAL
            }
        } else {
            // Fallback: show interactive in-app interstitial
            pendingDismissCallback = onDismiss
            _fallbackAdType.value = FallbackAdType.INTERSTITIAL
            if (isAdMobSupported) {
                loadInterstitial(activity)
            }
        }
    }

    fun loadRewarded(context: Context) {
        if (!isAdMobSupported) return
        if (rewardedAd != null || isRewardedLoading) return
        isRewardedLoading = true

        try {
            val adRequest = AdRequest.Builder().build()
            RewardedAd.load(
                context,
                REWARDED_AD_UNIT_ID,
                adRequest,
                object : RewardedAdLoadCallback() {
                    override fun onAdLoaded(ad: RewardedAd) {
                        rewardedAd = ad
                        isRewardedLoading = false
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        rewardedAd = null
                        isRewardedLoading = false
                    }
                }
            )
        } catch (t: Throwable) {
            Log.w(TAG, "Failed to load rewarded ad via AdMob", t)
            rewardedAd = null
            isRewardedLoading = false
        }
    }

    fun showRewarded(
        activity: Activity,
        onRewardEarned: () -> Unit,
        onDismiss: () -> Unit = {}
    ) {
        val currentAd = rewardedAd
        if (isAdMobSupported && currentAd != null) {
            try {
                currentAd.fullScreenContentCallback = object : FullScreenContentCallback() {
                    override fun onAdDismissedFullScreenContent() {
                        rewardedAd = null
                        loadRewarded(activity)
                        onDismiss()
                    }

                    override fun onAdFailedToShowFullScreenContent(error: AdError) {
                        rewardedAd = null
                        loadRewarded(activity)
                        // If showing failed, trigger fallback
                        pendingRewardCallback = onRewardEarned
                        pendingDismissCallback = onDismiss
                        _fallbackAdType.value = FallbackAdType.REWARDED
                    }
                }
                currentAd.show(activity) { _ ->
                    onRewardEarned()
                }
            } catch (t: Throwable) {
                Log.w(TAG, "Failed to show AdMob rewarded ad, falling back to simulated ad", t)
                rewardedAd = null
                pendingRewardCallback = onRewardEarned
                pendingDismissCallback = onDismiss
                _fallbackAdType.value = FallbackAdType.REWARDED
            }
        } else {
            // Fallback: show interactive in-app rewarded ad
            pendingRewardCallback = onRewardEarned
            pendingDismissCallback = onDismiss
            _fallbackAdType.value = FallbackAdType.REWARDED
            if (isAdMobSupported) {
                loadRewarded(activity)
            }
        }
    }

    fun dismissFallbackAd(rewardEarned: Boolean = false) {
        if (rewardEarned) {
            pendingRewardCallback?.invoke()
        }
        pendingDismissCallback?.invoke()
        pendingRewardCallback = null
        pendingDismissCallback = null
        _fallbackAdType.value = FallbackAdType.NONE
    }

    companion object {
        private const val TAG = "ArrowJamAdManager"

        // Production AdMob Ad Unit IDs
        private const val INTERSTITIAL_AD_UNIT_ID = "ca-app-pub-7078357897210794/7431706338"
        private const val REWARDED_AD_UNIT_ID = "ca-app-pub-7078357897210794/6689470301"

        val instance: AdManager by lazy { AdManager() }
    }
}
