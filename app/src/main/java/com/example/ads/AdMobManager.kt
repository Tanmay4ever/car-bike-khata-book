package com.example.ads

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.SystemClock
import android.util.Log
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean

object AdMobManager {
    private const val TAG = "AdMobManager"
    private const val INTERSTITIAL_COOLDOWN_MS = 180_000L // 3 minutes minimum between full-screen ads
    private const val ACTIONS_PER_INTERSTITIAL = 3 // Never interrupt every single ride/expense save

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val initStarted = AtomicBoolean(false)
    @Volatile
    private var isSdkReady = false

    @Volatile
    private var interstitialAd: InterstitialAd? = null
    @Volatile
    private var isLoadingInterstitial = false
    private var completedActions = 0
    private var lastInterstitialShownElapsedMs = 0L
    private var lastInterstitialLoadAttemptMs = 0L

    fun initialize(context: Context) {
        if (!initStarted.compareAndSet(false, true)) return
        val appContext = context.applicationContext
        scope.launch {
            runCatching {
                MobileAds.initialize(appContext) {
                    isSdkReady = true
                    preloadInterstitial(appContext)
                }
            }.onFailure { err ->
                Log.w(TAG, "AdMob initialization skipped or failed safely: ${err.message}")
            }
        }
    }

    fun isOnline(context: Context): Boolean {
        return runCatching {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return false
            val network = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(network) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        }.getOrDefault(false)
    }

    fun preloadInterstitial(context: Context) {
        val appContext = context.applicationContext
        if (!isSdkReady || interstitialAd != null || isLoadingInterstitial || !isOnline(appContext)) {
            return
        }
        val now = SystemClock.elapsedRealtime()
        if (now - lastInterstitialLoadAttemptMs < 30_000L) return
        lastInterstitialLoadAttemptMs = now
        isLoadingInterstitial = true

        CoroutineScope(Dispatchers.Main.immediate).launch {
            runCatching {
                val unitId = appContext.getString(R.string.admob_interstitial_ad_unit_id)
                InterstitialAd.load(
                    appContext,
                    unitId,
                    AdRequest.Builder().build(),
                    object : InterstitialAdLoadCallback() {
                        override fun onAdLoaded(ad: InterstitialAd) {
                            isLoadingInterstitial = false
                            interstitialAd = ad
                        }

                        override fun onAdFailedToLoad(error: LoadAdError) {
                            isLoadingInterstitial = false
                            interstitialAd = null
                            Log.d(TAG, "Interstitial preload skipped: ${error.message}")
                        }
                    }
                )
            }.onFailure {
                isLoadingInterstitial = false
                interstitialAd = null
            }
        }
    }

    /**
     * Records a completed user flow (e.g., saved ride, saved expense, exported report) and shows
     * a preloaded interstitial only when frequency & cooldown rules allow. Always invokes
     * [onFinished] immediately if offline, not loaded, or within cooldown.
     */
    fun onNaturalPauseAction(
        activity: Activity?,
        forceCountAsEligible: Boolean = false,
        onFinished: () -> Unit = {}
    ) {
        if (activity == null || activity.isFinishing || activity.isDestroyed) {
            onFinished()
            return
        }
        completedActions += 1
        val now = SystemClock.elapsedRealtime()
        val cooldownSatisfied = lastInterstitialShownElapsedMs == 0L ||
            (now - lastInterstitialShownElapsedMs) >= INTERSTITIAL_COOLDOWN_MS
        val countSatisfied = completedActions >= ACTIONS_PER_INTERSTITIAL ||
            (forceCountAsEligible && completedActions >= 2)

        if (!cooldownSatisfied || !countSatisfied || !isOnline(activity)) {
            preloadInterstitial(activity)
            onFinished()
            return
        }

        val readyAd = interstitialAd
        if (readyAd == null) {
            preloadInterstitial(activity)
            onFinished()
            return
        }

        interstitialAd = null
        completedActions = 0
        lastInterstitialShownElapsedMs = now

        readyAd.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                preloadInterstitial(activity)
                onFinished()
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                preloadInterstitial(activity)
                onFinished()
            }
        }

        runCatching {
            readyAd.show(activity)
        }.onFailure {
            preloadInterstitial(activity)
            onFinished()
        }
    }
}

tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
private fun rememberIsNetworkOnline(): Boolean {
    val context = LocalContext.current.applicationContext
    var online by remember { mutableStateOf(AdMobManager.isOnline(context)) }

    DisposableEffect(context) {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        if (cm == null) {
            return@DisposableEffect onDispose {}
        }
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                online = true
            }

            override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
                online = capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                    capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
            }

            override fun onLost(network: Network) {
                online = AdMobManager.isOnline(context)
            }
        }

        val registered = runCatching {
            val request = NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build()
            cm.registerNetworkCallback(request, callback)
            true
        }.getOrDefault(false)

        onDispose {
            if (registered) {
                runCatching { cm.unregisterNetworkCallback(callback) }
            }
        }
    }

    return online
}

/**
 * Smooth, offline-safe anchored adaptive banner ad.
 * Keeps the underlying AdView attached at 0.dp height while offline or loading so users never
 * see empty boxes, then expands smoothly above the bottom navigation bar once ready.
 */
@Composable
fun AdBannerBar(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val isOnline = rememberIsNetworkOnline()
    var isAdLoaded by remember { mutableStateOf(false) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize()
            .testTag("admob_banner_container")
    ) {
        val adWidthDp = maxWidth.value.toInt().coerceAtLeast(320)
        val adView = remember(adWidthDp) {
            runCatching {
                AdView(context).apply {
                    adUnitId = context.getString(R.string.admob_banner_ad_unit_id)
                    setAdSize(
                        AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(
                            context,
                            adWidthDp
                        )
                    )
                    adListener = object : AdListener() {
                        override fun onAdLoaded() {
                            isAdLoaded = true
                        }

                        override fun onAdFailedToLoad(error: LoadAdError) {
                            isAdLoaded = false
                        }
                    }
                }
            }.getOrNull()
        }

        LaunchedEffect(adView, isOnline) {
            if (adView != null && isOnline) {
                runCatching {
                    adView.loadAd(AdRequest.Builder().build())
                }
            } else if (!isOnline) {
                isAdLoaded = false
            }
        }

        if (adView != null) {
            DisposableEffect(lifecycleOwner, adView) {
                val observer = LifecycleEventObserver { _, event ->
                    when (event) {
                        Lifecycle.Event.ON_RESUME -> runCatching { adView.resume() }
                        Lifecycle.Event.ON_PAUSE -> runCatching { adView.pause() }
                        else -> Unit
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose {
                    lifecycleOwner.lifecycle.removeObserver(observer)
                    runCatching { adView.destroy() }
                }
            }

            val showBanner = isOnline && isAdLoaded
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (showBanner) Modifier.wrapContentHeight() else Modifier.height(0.dp))
                    .alpha(if (showBanner) 1f else 0f)
                    .background(MaterialTheme.colorScheme.surface)
            ) {
                if (showBanner) {
                    HorizontalDivider(
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.outlineVariant
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = if (showBanner) 2.dp else 0.dp),
                    contentAlignment = Alignment.Center
                ) {
                    AndroidView(
                        factory = { adView },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}
