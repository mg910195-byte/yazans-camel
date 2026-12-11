package com.sadaqajariya.yazanscamel;

import android.os.Bundle;
import android.webkit.WebView;
import androidx.activity.OnBackPressedCallback;
import com.getcapacitor.BridgeActivity;

public class MainActivity extends BridgeActivity {
    @Override
    public void onCreate(Bundle savedInstanceState) {
        registerPlugin(AdsPlugin.class);
        super.onCreate(savedInstanceState);
        // زرار الرجوع: يرجع جوه اللعبة (من المرحلة للقايمة)، ولو مفيش يقفل زي العادي
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                WebView wv = null;
                try { wv = getBridge().getWebView(); } catch (Throwable ignored) { }
                if (wv != null && wv.canGoBack()) { wv.goBack(); return; }
                setEnabled(false);
                getOnBackPressedDispatcher().onBackPressed();
                setEnabled(true);
            }
        });
    }
}
