package com.familyquiz.tv;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.graphics.Color;
import android.os.Bundle;
import android.view.KeyEvent;
import android.view.View;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;

public class MainActivity extends Activity {

    private WebView webView;
    private volatile boolean textInputMode = false;
    private long lastBackPressTime = 0;

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Keep TV screen awake during family discussions
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        applyImmersiveFullscreen();

        webView = new WebView(this);
        webView.setBackgroundColor(Color.parseColor("#070b16"));
        webView.setFocusable(true);
        webView.setFocusableInTouchMode(true);

        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setAllowFileAccess(true);
        settings.setMediaPlaybackRequiresUserGesture(false);
        settings.setUseWideViewPort(true);
        settings.setLoadWithOverviewMode(true);
        settings.setBuiltInZoomControls(false);
        settings.setDisplayZoomControls(false);

        webView.setWebChromeClient(new WebChromeClient());
        webView.setWebViewClient(new WebViewClient());
        webView.addJavascriptInterface(new TvBridge(), "AndroidBridge");

        setContentView(webView);
        webView.loadUrl("file:///android_asset/index.html");
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) {
            applyImmersiveFullscreen();
        }
    }

    @SuppressWarnings("deprecation")
    private void applyImmersiveFullscreen() {
        View decor = getWindow().getDecorView();
        decor.setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                        | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
        );
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        int code = event.getKeyCode();
        int action = event.getAction();

        // Allow on-screen keyboard typing when editing a custom URL
        if (textInputMode && code != KeyEvent.KEYCODE_BACK && code != KeyEvent.KEYCODE_ESCAPE) {
            return super.dispatchKeyEvent(event);
        }

        String jsKey = null;
        switch (code) {
            case KeyEvent.KEYCODE_DPAD_UP:
                jsKey = "ArrowUp";
                break;
            case KeyEvent.KEYCODE_DPAD_DOWN:
                jsKey = "ArrowDown";
                break;
            case KeyEvent.KEYCODE_DPAD_LEFT:
                jsKey = "ArrowLeft";
                break;
            case KeyEvent.KEYCODE_DPAD_RIGHT:
                jsKey = "ArrowRight";
                break;
            case KeyEvent.KEYCODE_DPAD_CENTER:
            case KeyEvent.KEYCODE_ENTER:
            case KeyEvent.KEYCODE_NUMPAD_ENTER:
            case KeyEvent.KEYCODE_BUTTON_A:
                jsKey = "Enter";
                break;
            case KeyEvent.KEYCODE_MENU:
            case KeyEvent.KEYCODE_INFO:
            case KeyEvent.KEYCODE_PROG_YELLOW:
            case KeyEvent.KEYCODE_Q:
                jsKey = "KeyQ";
                break;
            case KeyEvent.KEYCODE_BACK:
            case KeyEvent.KEYCODE_ESCAPE:
            case KeyEvent.KEYCODE_BUTTON_B:
                if (action == KeyEvent.ACTION_DOWN) {
                    handleBackButton();
                }
                return true;
            default:
                break;
        }

        if (jsKey != null) {
            if (action == KeyEvent.ACTION_DOWN) {
                final String keyArg = jsKey;
                webView.evaluateJavascript("window.onTvKey && window.onTvKey('" + keyArg + "');", null);
            }
            return true;
        }

        return super.dispatchKeyEvent(event);
    }

    private void handleBackButton() {
        webView.evaluateJavascript("window.onTvBack ? window.onTvBack() : 'exit'", value -> {
            if (value != null && value.contains("exit")) {
                long now = System.currentTimeMillis();
                if (now - lastBackPressTime < 2200) {
                    finish();
                } else {
                    lastBackPressTime = now;
                    Toast.makeText(MainActivity.this, "Нажмите «Назад» ещё раз для выхода", Toast.LENGTH_SHORT).show();
                }
            }
        });
    }

    public class TvBridge {
        @JavascriptInterface
        public void setInputMode(boolean active) {
            textInputMode = active;
        }

        @JavascriptInterface
        public void exitApp() {
            runOnUiThread(() -> finish());
        }
    }
}
