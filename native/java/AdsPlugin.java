package com.sadaqajariya.yazanscamel;

import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;
import com.google.android.gms.ads.AdError;
import com.google.android.gms.ads.AdRequest;
import com.google.android.gms.ads.FullScreenContentCallback;
import com.google.android.gms.ads.LoadAdError;
import com.google.android.gms.ads.MobileAds;
import com.google.android.gms.ads.RequestConfiguration;
import com.google.android.gms.ads.interstitial.InterstitialAd;
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback;
import com.google.android.gms.ads.rewarded.RewardedAd;
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback;
import com.google.android.ump.ConsentInformation;
import com.google.android.ump.ConsentRequestParameters;
import com.google.android.ump.UserMessagingPlatform;

// إعلانات AdMob للعبة لكل الأعمار (Google Play Families، جمهور مختلط):
// - اللعبة بتسأل سنة الميلاد بشكل محايد قبل أي إعلان.
// - أقل من 13 (أو مش متأكدين): إعلانات موجهة للأطفال، تصنيف G، من غير إعلانات مخصصة ومن غير معرّف الإعلانات.
// - 13 وأكبر: إعلانات عادية لحد تصنيف T، وفي أوروبا وبريطانيا بتظهر شاشة موافقة جوجل (UMP) الأول.
@CapacitorPlugin(name = "Ads")
public class AdsPlugin extends Plugin {
    private RewardedAd rewarded;
    private InterstitialAd inter;
    private boolean started = false;

    @PluginMethod
    public void init(PluginCall call) {
        final boolean child = call.getBoolean("child", true);
        try {
            RequestConfiguration.Builder b = MobileAds.getRequestConfiguration().toBuilder();
            if (child) {
                b.setTagForChildDirectedTreatment(RequestConfiguration.TAG_FOR_CHILD_DIRECTED_TREATMENT_TRUE)
                 .setTagForUnderAgeOfConsent(RequestConfiguration.TAG_FOR_UNDER_AGE_OF_CONSENT_TRUE)
                 .setMaxAdContentRating(RequestConfiguration.MAX_AD_CONTENT_RATING_G);
            } else {
                b.setTagForChildDirectedTreatment(RequestConfiguration.TAG_FOR_CHILD_DIRECTED_TREATMENT_FALSE)
                 .setTagForUnderAgeOfConsent(RequestConfiguration.TAG_FOR_UNDER_AGE_OF_CONSENT_FALSE)
                 .setMaxAdContentRating(RequestConfiguration.MAX_AD_CONTENT_RATING_T);
            }
            MobileAds.setRequestConfiguration(b.build());
        } catch (Throwable e) { }
        getActivity().runOnUiThread(() -> {
            if (child) { startAds(call); return; }
            try {
                final ConsentInformation ci = UserMessagingPlatform.getConsentInformation(getContext());
                ConsentRequestParameters params = new ConsentRequestParameters.Builder().setTagForUnderAgeOfConsent(false).build();
                ci.requestConsentInfoUpdate(getActivity(), params,
                    () -> UserMessagingPlatform.loadAndShowConsentFormIfRequired(getActivity(), err -> startAds(call)),
                    err -> startAds(call));
            } catch (Throwable e) { startAds(call); }
        });
    }

    private void startAds(PluginCall call) {
        if (started) { call.resolve(); return; }
        started = true;
        try { MobileAds.initialize(getContext(), status -> call.resolve()); } catch (Throwable e) { call.resolve(); }
    }

    private AdRequest req() { return new AdRequest.Builder().build(); }

    @PluginMethod
    public void loadRewarded(PluginCall call) {
        final String id = call.getString("id");
        getActivity().runOnUiThread(() -> {
            try {
                RewardedAd.load(getContext(), id, req(), new RewardedAdLoadCallback() {
                    @Override public void onAdLoaded(RewardedAd ad) { rewarded = ad; ok(call, true); }
                    @Override public void onAdFailedToLoad(LoadAdError e) { rewarded = null; ok(call, false); }
                });
            } catch (Throwable e) { ok(call, false); }
        });
    }

    @PluginMethod
    public void showRewarded(PluginCall call) {
        getActivity().runOnUiThread(() -> {
            final RewardedAd ad = rewarded;
            if (ad == null) { done(call, false, false); return; }
            rewarded = null;
            final boolean[] got = {false};
            ad.setFullScreenContentCallback(new FullScreenContentCallback() {
                @Override public void onAdDismissedFullScreenContent() { done(call, true, got[0]); }
                @Override public void onAdFailedToShowFullScreenContent(AdError e) { done(call, false, false); }
            });
            try { ad.show(getActivity(), item -> got[0] = true); } catch (Throwable e) { done(call, false, false); }
        });
    }

    @PluginMethod
    public void loadInterstitial(PluginCall call) {
        final String id = call.getString("id");
        getActivity().runOnUiThread(() -> {
            try {
                InterstitialAd.load(getContext(), id, req(), new InterstitialAdLoadCallback() {
                    @Override public void onAdLoaded(InterstitialAd ad) { inter = ad; ok(call, true); }
                    @Override public void onAdFailedToLoad(LoadAdError e) { inter = null; ok(call, false); }
                });
            } catch (Throwable e) { ok(call, false); }
        });
    }

    @PluginMethod
    public void showInterstitial(PluginCall call) {
        getActivity().runOnUiThread(() -> {
            final InterstitialAd ad = inter;
            if (ad == null) { done(call, false, false); return; }
            inter = null;
            ad.setFullScreenContentCallback(new FullScreenContentCallback() {
                @Override public void onAdDismissedFullScreenContent() { done(call, true, false); }
                @Override public void onAdFailedToShowFullScreenContent(AdError e) { done(call, false, false); }
            });
            try { ad.show(getActivity()); } catch (Throwable e) { done(call, false, false); }
        });
    }

    private void ok(PluginCall call, boolean loaded) { JSObject r = new JSObject(); r.put("loaded", loaded); call.resolve(r); }
    private void done(PluginCall call, boolean shown, boolean reward) { JSObject r = new JSObject(); r.put("shown", shown); r.put("rewarded", reward); call.resolve(r); }
}
