package com.example.ads

import android.app.Activity
import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.ui.theme.ObsidianCardBorder
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.TextSecondary
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback

object AdMobManager {
    private const val TAG = "PkTvAdMob"

    @Volatile
    private var initialized = false

    fun initialize(activity: Activity) {
        if (initialized) return
        initialized = true
        runCatching {
            MobileAds.initialize(activity.applicationContext) { status ->
                Log.d(TAG, "AdMob initialized: ${status.adapterStatusMap.keys}")
            }
        }.onFailure {
            Log.w(TAG, "AdMob init warning: ${it.message}")
        }
    }

    fun loadAndShowInterstitial(
        activity: Activity,
        adUnitId: String,
        onComplete: () -> Unit,
    ) {
        val unitId = adUnitId.ifBlank { "ca-app-pub-3940256099942544/1033173712" }
        InterstitialAd.load(
            activity,
            unitId,
            AdRequest.Builder().build(),
            object : InterstitialAdLoadCallback() {
                override fun onAdLoaded(interstitialAd: InterstitialAd) {
                    interstitialAd.fullScreenContentCallback = object : FullScreenContentCallback() {
                        override fun onAdDismissedFullScreenContent() {
                            onComplete()
                        }

                        override fun onAdFailedToShowFullScreenContent(error: AdError) {
                            Log.w(TAG, "Interstitial show error: ${error.message}")
                            onComplete()
                        }
                    }
                    interstitialAd.show(activity)
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    Log.w(TAG, "Interstitial load failed (${error.code}): ${error.message}")
                    onComplete()
                }
            },
        )
    }

    fun loadAndShowRewarded(
        activity: Activity,
        adUnitId: String,
        onRewardEarned: (Int) -> Unit,
        onStatusMessage: (String) -> Unit,
    ) {
        val unitId = adUnitId.ifBlank { "ca-app-pub-3940256099942544/5224354917" }
        onStatusMessage("Loading rewarded ad...")
        RewardedAd.load(
            activity,
            unitId,
            AdRequest.Builder().build(),
            object : RewardedAdLoadCallback() {
                override fun onAdLoaded(rewardedAd: RewardedAd) {
                    rewardedAd.fullScreenContentCallback = object : FullScreenContentCallback() {
                        override fun onAdFailedToShowFullScreenContent(error: AdError) {
                            onStatusMessage("Ad unavailable offline: ${error.message}")
                        }
                    }
                    rewardedAd.show(activity) { rewardItem ->
                        val amount = rewardItem.amount.coerceAtLeast(10)
                        onRewardEarned(amount)
                    }
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    Log.w(TAG, "Rewarded ad failed to load: ${error.message}")
                    onStatusMessage("Rewarded ad could not load right now (${error.message}).")
                }
            },
        )
    }
}

@Composable
fun AdMobBannerSlot(
    adUnitId: String,
    modifier: Modifier = Modifier,
) {
    val safeUnitId = adUnitId.ifBlank { "ca-app-pub-3940256099942544/6300978111" }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(ObsidianElevated)
            .border(1.dp, ObsidianCardBorder, RoundedCornerShape(12.dp))
            .height(54.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "SPONSORED",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
            )
            Text(
                text = "AdMob Banner",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
            )
        }
        AndroidView(
            factory = { ctx ->
                AdView(ctx).apply {
                    setAdSize(AdSize.BANNER)
                    this.adUnitId = safeUnitId
                    adListener = object : AdListener() {
                        override fun onAdFailedToLoad(error: LoadAdError) {
                            Log.d("PkTvAdMob", "Banner load note: ${error.message}")
                        }
                    }
                    loadAd(AdRequest.Builder().build())
                }
            },
            modifier = Modifier.fillMaxWidth().height(52.dp),
        )
    }
}
