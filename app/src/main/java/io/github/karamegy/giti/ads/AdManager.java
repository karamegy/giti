package io.github.karamegy.giti.ads;

import android.app.Activity;
import android.content.Context;
import android.view.Gravity;
import android.widget.FrameLayout;

import androidx.annotation.NonNull;

import com.google.android.gms.ads.AdError;
import com.google.android.gms.ads.AdRequest;
import com.google.android.gms.ads.AdSize;
import com.google.android.gms.ads.AdView;
import com.google.android.gms.ads.FullScreenContentCallback;
import com.google.android.gms.ads.LoadAdError;
import com.google.android.gms.ads.MobileAds;
import com.google.android.gms.ads.RequestConfiguration;
import com.google.android.gms.ads.interstitial.InterstitialAd;
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback;

import io.github.karamegy.giti.R;

/**
 * Family-safe AdMob Manager (Banner in Hub + Rate-limited Interstitial after Game Over).
 */
public class AdManager {
    private static boolean initialized = false;
    private static InterstitialAd cachedInterstitial = null;
    private static boolean loadingInterstitial = false;
    private static long lastInterstitialTime = 0L;
    private static final long MIN_INTERSTITIAL_INTERVAL_MS = 90_000L; // 90s cooldown

    public static synchronized void init(Context context, boolean isKidsAccount) {
        if (initialized) return;
        initialized = true;
        Context appCtx = context.getApplicationContext();

        RequestConfiguration.Builder cfg = new RequestConfiguration.Builder()
                .setMaxAdContentRating(RequestConfiguration.MAX_AD_CONTENT_RATING_G);
        if (isKidsAccount) {
            cfg.setTagForChildDirectedTreatment(RequestConfiguration.TAG_FOR_CHILD_DIRECTED_TREATMENT_TRUE);
        }
        MobileAds.setRequestConfiguration(cfg.build());

        new Thread(() -> {
            try {
                MobileAds.initialize(appCtx, initializationStatus -> {});
            } catch (Exception ignored) {}
        }).start();
    }

    public static AdView attachBanner(Activity activity, FrameLayout container) {
        if (activity == null || container == null) return null;
        try {
            container.removeAllViews();
            AdView adView = new AdView(activity);
            adView.setAdUnitId(activity.getString(R.string.admob_banner_id));
            adView.setAdSize(AdSize.BANNER);

            FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.WRAP_CONTENT,
                    FrameLayout.LayoutParams.WRAP_CONTENT,
                    Gravity.CENTER
            );
            container.addView(adView, lp);
            adView.loadAd(new AdRequest.Builder().build());
            return adView;
        } catch (Exception e) {
            return null;
        }
    }

    public static void preloadInterstitial(Context context) {
        if (context == null || cachedInterstitial != null || loadingInterstitial) return;
        loadingInterstitial = true;
        Context appCtx = context.getApplicationContext();
        String unitId = appCtx.getString(R.string.admob_interstitial_id);

        InterstitialAd.load(appCtx, unitId, new AdRequest.Builder().build(),
                new InterstitialAdLoadCallback() {
                    @Override
                    public void onAdLoaded(@NonNull InterstitialAd interstitialAd) {
                        cachedInterstitial = interstitialAd;
                        loadingInterstitial = false;
                    }

                    @Override
                    public void onAdFailedToLoad(@NonNull LoadAdError loadAdError) {
                        cachedInterstitial = null;
                        loadingInterstitial = false;
                    }
                });
    }

    public static void showInterstitialIfReady(Activity activity) {
        if (activity == null || activity.isFinishing()) return;
        long now = System.currentTimeMillis();
        if (cachedInterstitial == null || (now - lastInterstitialTime) < MIN_INTERSTITIAL_INTERVAL_MS) {
            preloadInterstitial(activity);
            return;
        }
        InterstitialAd ad = cachedInterstitial;
        cachedInterstitial = null;
        lastInterstitialTime = now;

        ad.setFullScreenContentCallback(new FullScreenContentCallback() {
            @Override
            public void onAdDismissedFullScreenContent() {
                preloadInterstitial(activity);
            }

            @Override
            public void onAdFailedToShowFullScreenContent(@NonNull AdError adError) {
                preloadInterstitial(activity);
            }
        });
        ad.show(activity);
    }
}
