package com.pvlm.av.downloader.ui.component

import android.app.Activity
import android.content.Context
import android.view.Gravity
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback

object AdManager {
    const val BANNER_AD_UNIT = "ca-app-pub-5027219837565863/8655066703"
    const val INTERSTITIAL_AD_UNIT = "ca-app-pub-5027219837565863/5270742507"

    private var interstitialAd: InterstitialAd? = null
    private var lastShownMs: Long = 0L
    private var completedCount: Int = 0
    private const val COOLDOWN_MS: Long = 3 * 60 * 1000L // 3 min cooldown

    fun init(context: Context) {
        try {
            MobileAds.initialize(context) {}
            loadInterstitial(context)
        } catch (_: Exception) {}
    }

    fun loadInterstitial(context: Context) {
        if (interstitialAd != null) return
        InterstitialAd.load(
            context,
            INTERSTITIAL_AD_UNIT,
            AdRequest.Builder().build(),
            object : InterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: InterstitialAd) {
                    interstitialAd = ad
                }

                override fun onAdFailedToLoad(err: LoadAdError) {
                    interstitialAd = null
                }
            },
        )
    }

    fun showInterstitial(activity: Activity) {
        completedCount++
        val now = System.currentTimeMillis()
        if (completedCount % 2 != 0 || (now - lastShownMs) < COOLDOWN_MS) return
        val ad = interstitialAd ?: return
        interstitialAd = null
        lastShownMs = now
        ad.show(activity)
        loadInterstitial(activity)
    }
}

@Composable
fun AdBanner(modifier: Modifier = Modifier, applyNavBarsPadding: Boolean = true) {
    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.background)
                .then(if (applyNavBarsPadding) Modifier.navigationBarsPadding() else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        AndroidView(
            factory = { context ->
                FrameLayout(context).apply {
                    val adView =
                        AdView(context).apply {
                            setAdSize(AdSize.BANNER)
                            adUnitId = AdManager.BANNER_AD_UNIT
                            loadAd(AdRequest.Builder().build())
                        }
                    addView(
                        adView,
                        FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.WRAP_CONTENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT,
                            Gravity.CENTER_HORIZONTAL,
                        ),
                    )
                }
            }
        )
    }
}
