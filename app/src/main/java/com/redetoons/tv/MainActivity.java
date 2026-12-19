package com.redetoons.tv;

import android.annotation.SuppressLint;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.webkit.CookieManager;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {

    private static final String PREFS_NAME = "redetoons_prefs";
    private static final String KEY_SAVED_URL = "saved_base_url";
    private static final String DEFAULT_URL = "https://redetoons.co/";
    private String currentBaseHost = "redetoons.co";
    private boolean fallbackAttempted = false;

    private WebView webView;
    private FrameLayout rootLayout;
    private View customView;
    private WebChromeClient.CustomViewCallback customViewCallback;

    private View cursorView;
    private float cursorX = 640f;
    private float cursorY = 360f;
    private static final float CURSOR_STEP = 38f;
    private static final int CURSOR_SIZE = 44;

    private String getSavedUrl() {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        String saved = prefs.getString(KEY_SAVED_URL, DEFAULT_URL);
        Uri uri = Uri.parse(saved);
        if (uri.getHost() != null && !uri.getHost().isEmpty()) {
            currentBaseHost = uri.getHost().replaceFirst("^www\\.", "");
        }
        return saved;
    }

    private void clearSavedUrl() {
        getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
                .edit()
                .remove(KEY_SAVED_URL)
                .apply();
        currentBaseHost = "redetoons.co";
    }

    private void saveUrl(String url) {
        if (url == null || url.isEmpty()) return;
        if (!url.startsWith("http://") && !url.startsWith("https://")) return;

        Uri uri = Uri.parse(url);
        String host = uri.getHost();
        if (host == null || host.isEmpty()) return;

        String lower = url.toLowerCase();
        if (lower.contains("/embed")
                || lower.contains("player")
                || lower.contains("doubleclick")
                || lower.contains("googlesyndication")
                || lower.contains("adservice")) {
            return;
        }

        currentBaseHost = host.replaceFirst("^www\\.", "");
        String rootUrl = uri.getScheme() + "://" + uri.getHost() + "/";

        getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
                .edit()
                .putString(KEY_SAVED_URL, rootUrl)
                .apply();
    }

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        hideSystemUI();

        rootLayout = new FrameLayout(this);
        rootLayout.setBackgroundColor(Color.BLACK);

        webView = new WebView(this);
        webView.setLayoutParams(new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
        ));
        webView.setFocusable(true);
        webView.setFocusableInTouchMode(true);

        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setDatabaseEnabled(true);
        settings.setMediaPlaybackRequiresUserGesture(false);
        settings.setLoadWithOverviewMode(true);
        settings.setUseWideViewPort(true);
        settings.setAllowFileAccess(true);
        settings.setJavaScriptCanOpenWindowsAutomatically(false);
        settings.setSupportMultipleWindows(false);
        settings.setUserAgentString("Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36");

        CookieManager.getInstance().setAcceptCookie(true);
        CookieManager.getInstance().setAcceptThirdPartyCookies(webView, true);

        webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                Uri uri = request.getUrl();
                String scheme = uri.getScheme();
                if (scheme == null || (!scheme.equals("http") && !scheme.equals("https"))) {
                    return true;
                }

                String lower = uri.toString().toLowerCase();
                if (lower.contains("doubleclick.net")
                        || lower.contains("googlesyndication.com")
                        || lower.contains("popads")
                        || lower.contains("exoclick")) {
                    return true;
                }

                // Permite redirecionamentos HTTP/HTTPS de troca de domínio e rotas internas
                return false;
            }

            @Override
            public void onPageStarted(WebView view, String url, Bitmap favicon) {
                super.onPageStarted(view, url, favicon);
                saveUrl(url);
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url);
                saveUrl(url);
            }

            @Override
            public void doUpdateVisitedHistory(WebView view, String url, boolean isReload) {
                super.doUpdateVisitedHistory(view, url, isReload);
                saveUrl(url);
            }

            @Override
            public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
                super.onReceivedError(view, request, error);
                if (request != null && request.isForMainFrame() && !fallbackAttempted) {
                    fallbackAttempted = true;
                    clearSavedUrl();
                    view.loadUrl(DEFAULT_URL);
                }
            }
        });

        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onShowCustomView(View view, CustomViewCallback callback) {
                if (customView != null) {
                    callback.onCustomViewHidden();
                    return;
                }
                customView = view;
                customViewCallback = callback;
                webView.setVisibility(View.GONE);
                cursorView.setVisibility(View.GONE);
                rootLayout.addView(customView, new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                ));
                hideSystemUI();
            }

            @Override
            public void onHideCustomView() {
                if (customView == null) return;
                rootLayout.removeView(customView);
                customView = null;
                customViewCallback.onCustomViewHidden();
                webView.setVisibility(View.VISIBLE);
                cursorView.setVisibility(View.VISIBLE);
                hideSystemUI();
            }
        });

        rootLayout.addView(webView);
        setupVirtualCursor();
        setContentView(rootLayout);

        webView.loadUrl(getSavedUrl());
    }

    private void setupVirtualCursor() {
        cursorView = new View(this);
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(CURSOR_SIZE, CURSOR_SIZE);
        cursorView.setLayoutParams(params);
        cursorView.setBackgroundResource(R.drawable.cursor_black_ball);
        cursorView.setElevation(16f);
        cursorView.setX(cursorX);
        cursorView.setY(cursorY);
        rootLayout.addView(cursorView);
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        if (customView != null) {
            if (event.getKeyCode() == KeyEvent.KEYCODE_BACK && event.getAction() == KeyEvent.ACTION_DOWN) {
                webView.getWebChromeClient().onHideCustomView();
                return true;
            }
            return super.dispatchKeyEvent(event);
        }

        if (event.getAction() == KeyEvent.ACTION_DOWN) {
            int maxWidth = rootLayout.getWidth() > 0 ? rootLayout.getWidth() - CURSOR_SIZE : 1240;
            int maxHeight = rootLayout.getHeight() > 0 ? rootLayout.getHeight() - CURSOR_SIZE : 680;

            switch (event.getKeyCode()) {
                case KeyEvent.KEYCODE_DPAD_UP:
                    cursorY = Math.max(0, cursorY - CURSOR_STEP);
                    updateCursorPosition();
                    return true;
                case KeyEvent.KEYCODE_DPAD_DOWN:
                    cursorY = Math.min(maxHeight, cursorY + CURSOR_STEP);
                    updateCursorPosition();
                    return true;
                case KeyEvent.KEYCODE_DPAD_LEFT:
                    cursorX = Math.max(0, cursorX - CURSOR_STEP);
                    updateCursorPosition();
                    return true;
                case KeyEvent.KEYCODE_DPAD_RIGHT:
                    cursorX = Math.min(maxWidth, cursorX + CURSOR_STEP);
                    updateCursorPosition();
                    return true;
                case KeyEvent.KEYCODE_DPAD_CENTER:
                case KeyEvent.KEYCODE_ENTER:
                    animateClickFeedback();
                    simulateTouch(cursorX + (CURSOR_SIZE / 2f), cursorY + (CURSOR_SIZE / 2f));
                    return true;
                case KeyEvent.KEYCODE_BACK:
                    if (webView.canGoBack()) {
                        webView.goBack();
                        return true;
                    }
                    break;
            }
        }
        return super.dispatchKeyEvent(event);
    }

    private void animateClickFeedback() {
        cursorView.animate().cancel();
        cursorView.setScaleX(0.78f);
        cursorView.setScaleY(0.78f);
        cursorView.animate()
                .scaleX(1.0f)
                .scaleY(1.0f)
                .setDuration(130)
                .start();
    }

    private void updateCursorPosition() {
        cursorView.setX(cursorX);
        cursorView.setY(cursorY);
        if (cursorY >= rootLayout.getHeight() - 70) {
            webView.scrollBy(0, 130);
        } else if (cursorY <= 50) {
            webView.scrollBy(0, -130);
        }
    }

    private void simulateTouch(float x, float y) {
        long downTime = SystemClock.uptimeMillis();
        MotionEvent downEvent = MotionEvent.obtain(downTime, downTime, MotionEvent.ACTION_DOWN, x, y, 0);
        MotionEvent upEvent = MotionEvent.obtain(downTime, downTime + 55, MotionEvent.ACTION_UP, x, y, 0);
        webView.dispatchTouchEvent(downEvent);
        webView.dispatchTouchEvent(upEvent);
        downEvent.recycle();
        upEvent.recycle();
    }

    private void hideSystemUI() {
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                        | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                        | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_FULLSCREEN
        );
    }
}
