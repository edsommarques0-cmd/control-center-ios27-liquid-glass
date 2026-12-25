package com.liquidglass.controlcenter;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Context;
import android.graphics.Color;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraManager;
import android.media.AudioManager;
import android.os.Build;
import android.os.Bundle;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.util.Log;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.view.Window;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.webkit.RenderProcessGoneDetail;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.ScrollView;
import android.widget.TextView;

public class MainActivity extends Activity {

    private static final String TAG = "ControlCenter";
    private WebView webView;
    private String torchCameraId = null;
    private boolean torchChecked = false;

    @SuppressLint({"SetJavaScriptEnabled", "AddJavascriptInterface"})
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        try {
            webView = new WebView(this);
            webView.setBackgroundColor(Color.parseColor("#090d16"));
            webView.setOverScrollMode(View.OVER_SCROLL_NEVER);
            webView.setVerticalScrollBarEnabled(false);
            webView.setHorizontalScrollBarEnabled(false);

            WebSettings settings = webView.getSettings();
            settings.setJavaScriptEnabled(true);
            settings.setDomStorageEnabled(true);
            settings.setLoadWithOverviewMode(true);
            settings.setUseWideViewPort(true);
            settings.setBuiltInZoomControls(false);
            settings.setDisplayZoomControls(false);
            settings.setSupportZoom(false);
            settings.setMediaPlaybackRequiresUserGesture(false);
            settings.setCacheMode(WebSettings.LOAD_NO_CACHE);

            webView.setWebViewClient(Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                    ? new SafeWebViewClientApi26()
                    : new SafeWebViewClient());
            webView.setWebChromeClient(new WebChromeClient());
            webView.addJavascriptInterface(new AndroidBridge(this), "AndroidBridge");

            setContentView(webView);
            configureEdgeToEdgeSafe();
            webView.loadUrl("file:///android_asset/index.html");
        } catch (Throwable t) {
            Log.e(TAG, "Failed to initialize WebView", t);
            showErrorFallback(t);
        }
    }

    private void configureEdgeToEdgeSafe() {
        try {
            final Window window = getWindow();
            if (window == null) return;
            window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
            window.setStatusBarColor(Color.TRANSPARENT);
            window.setNavigationBarColor(Color.TRANSPARENT);

            final View decor = window.getDecorView();
            if (decor == null) return;

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                decor.post(() -> {
                    try {
                        EdgeToEdgeApi30.apply(window);
                    } catch (Throwable t) {
                        Log.w(TAG, "Edge-to-edge API30 failed", t);
                    }
                });
            } else {
                decor.setSystemUiVisibility(
                        View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                                | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                                | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                );
            }
        } catch (Throwable t) {
            Log.w(TAG, "Edge-to-edge setup skipped", t);
        }
    }

    private static final class EdgeToEdgeApi30 {
        static void apply(Window window) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                window.setDecorFitsSystemWindows(false);
                WindowInsetsController controller = window.getInsetsController();
                if (controller != null) {
                    controller.setSystemBarsAppearance(
                            0,
                            WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                                    | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS
                    );
                }
            }
        }
    }

    private void showErrorFallback(Throwable t) {
        try {
            ScrollView scroll = new ScrollView(this);
            scroll.setBackgroundColor(Color.parseColor("#0b0f17"));
            TextView tv = new TextView(this);
            tv.setTextColor(Color.WHITE);
            tv.setTextSize(14f);
            tv.setPadding(48, 96, 48, 96);
            tv.setTextIsSelectable(true);
            tv.setText("Erro ao iniciar o app:\n\n" + Log.getStackTraceString(t));
            scroll.addView(tv);
            setContentView(scroll);
        } catch (Throwable ignored) {
        }
    }

    private String getTorchCameraId() {
        if (torchChecked) return torchCameraId;
        torchChecked = true;
        try {
            CameraManager cm = (CameraManager) getSystemService(Context.CAMERA_SERVICE);
            if (cm == null) return null;
            for (String id : cm.getCameraIdList()) {
                CameraCharacteristics c = cm.getCameraCharacteristics(id);
                Boolean hasFlash = c.get(CameraCharacteristics.FLASH_INFO_AVAILABLE);
                Integer facing = c.get(CameraCharacteristics.LENS_FACING);
                if (Boolean.TRUE.equals(hasFlash) && facing != null
                        && facing == CameraCharacteristics.LENS_FACING_BACK) {
                    torchCameraId = id;
                    return id;
                }
            }
        } catch (Throwable t) {
            Log.w(TAG, "Torch detection failed", t);
        }
        return null;
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onBackPressed() {
        try {
            if (webView == null) {
                super.onBackPressed();
                return;
            }
            webView.evaluateJavascript(
                    "window.__handleAndroidBack ? window.__handleAndroidBack() : false",
                    value -> {
                        if (!"true".equals(value)) {
                            try {
                                MainActivity.super.onBackPressed();
                            } catch (Throwable ignored) {
                                finish();
                            }
                        }
                    }
            );
        } catch (Throwable ignored) {
            finish();
        }
    }

    @Override
    protected void onDestroy() {
        try {
            if (webView != null) {
                webView.destroy();
                webView = null;
            }
        } catch (Throwable ignored) {
        }
        super.onDestroy();
    }

    private class SafeWebViewClient extends WebViewClient {
        @Override
        public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
            Log.w(TAG, "WebView error: " + (error != null ? error.getDescription() : "unknown"));
        }
    }

    private final class SafeWebViewClientApi26 extends SafeWebViewClient {
        @Override
        public boolean onRenderProcessGone(WebView view, RenderProcessGoneDetail detail) {
            Log.e(TAG, "WebView render process gone, recreating activity");
            try {
                if (webView != null) {
                    webView.destroy();
                    webView = null;
                }
                recreate();
            } catch (Throwable ignored) {
                finish();
            }
            return true;
        }
    }

    private final class AndroidBridge {
        private final Context context;

        AndroidBridge(Context context) {
            this.context = context;
        }

        @JavascriptInterface
        public void setBrightness(final int percent) {
            final int clamped = Math.max(0, Math.min(100, percent));
            runOnUiThread(() -> {
                try {
                    Window w = getWindow();
                    if (w == null) return;
                    WindowManager.LayoutParams lp = w.getAttributes();
                    lp.screenBrightness = 0.08f + (clamped / 100f) * 0.92f;
                    w.setAttributes(lp);
                } catch (Throwable ignored) {
                }
            });
        }

        @JavascriptInterface
        public void setVolume(int percent) {
            try {
                AudioManager am = (AudioManager) context.getSystemService(Context.AUDIO_SERVICE);
                if (am == null) return;
                int max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC);
                int clamped = Math.max(0, Math.min(100, percent));
                int target = Math.round((clamped / 100f) * max);
                am.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0);
            } catch (Throwable ignored) {
            }
        }

        @JavascriptInterface
        public int getVolume() {
            try {
                AudioManager am = (AudioManager) context.getSystemService(Context.AUDIO_SERVICE);
                if (am == null) return 56;
                int max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC);
                int cur = am.getStreamVolume(AudioManager.STREAM_MUSIC);
                if (max <= 0) return 56;
                return Math.round((cur * 100f) / max);
            } catch (Throwable ignored) {
                return 56;
            }
        }

        @JavascriptInterface
        public boolean setFlashlight(boolean on) {
            String camId = getTorchCameraId();
            if (camId == null) return false;
            try {
                CameraManager cm = (CameraManager) context.getSystemService(Context.CAMERA_SERVICE);
                if (cm == null) return false;
                cm.setTorchMode(camId, on);
                return true;
            } catch (Throwable ignored) {
                return false;
            }
        }

        @JavascriptInterface
        public void haptic(String kind) {
            runOnUiThread(() -> {
                try {
                    if (webView != null) {
                        webView.performHapticFeedback(
                                "heavy".equals(kind)
                                        ? HapticFeedbackConstants.LONG_PRESS
                                        : HapticFeedbackConstants.VIRTUAL_KEY
                        );
                    }
                    Vibrator v = (Vibrator) context.getSystemService(Context.VIBRATOR_SERVICE);
                    if (v != null && v.hasVibrator()) {
                        long ms = "heavy".equals(kind) ? 35 : ("medium".equals(kind) ? 18 : 10);
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                            int amp = "heavy".equals(kind) ? 180 : ("medium".equals(kind) ? 110 : 60);
                            v.vibrate(VibrationEffect.createOneShot(ms, amp));
                        } else {
                            v.vibrate(ms);
                        }
                    }
                } catch (Throwable ignored) {
                }
            });
        }
    }
}
