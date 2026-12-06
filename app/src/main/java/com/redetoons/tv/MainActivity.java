package com.redetoons.tv;

import android.annotation.SuppressLint;
import android.graphics.Color;
import android.os.Bundle;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.webkit.CookieManager;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {

    private static final String TARGET_URL = "https://redetoons.co/";
    private WebView webView;
    private FrameLayout rootLayout;
    private View customView;
    private WebChromeClient.CustomViewCallback customViewCallback;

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
        webView.requestFocus();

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
        settings.setUserAgentString("Mozilla/5.0 (Linux; Android 12; Smart TV) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36");

        CookieManager.getInstance().setAcceptCookie(true);
        CookieManager.getInstance().setAcceptThirdPartyCookies(webView, true);

        webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                String url = request.getUrl().toString();
                if (url.contains("redetoons") || url.contains("player") || url.contains("embed")) {
                    return false;
                }
                return true;
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url);
                injectStreamingDpadScript();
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
                webView.requestFocus();
                hideSystemUI();
            }
        });

        rootLayout.addView(webView);
        setContentView(rootLayout);

        webView.loadUrl(TARGET_URL);
    }

    private void injectStreamingDpadScript() {
        String js = "(function() {" +
                "  if (window.__rtDpadInitialized) return;" +
                "  window.__rtDpadInitialized = true;" +
                "  const style = document.createElement('style');" +
                "  style.id = 'rt-tv-focus-style';" +
                "  style.textContent = `" +
                "    .rt-tv-focused {" +
                "      outline: 4px solid #E50914 !important;" +
                "      outline-offset: 3px !important;" +
                "      transform: scale(1.04) !important;" +
                "      transition: transform 0.12s ease, outline-color 0.12s ease !important;" +
                "      z-index: 999999 !important;" +
                "      position: relative;" +
                "    }`;" +
                "  document.head.appendChild(style);" +
                "  let currentEl = null;" +
                "  function getFocusableElements() {" +
                "    const selectors = 'a[href], button, [role="button"], input, select, textarea, video, [tabindex]:not([tabindex="-1"])';" +
                "    return Array.from(document.querySelectorAll(selectors)).filter(el => {" +
                "      const rect = el.getBoundingClientRect();" +
                "      const st = window.getComputedStyle(el);" +
                "      return rect.width > 12 && rect.height > 12 && st.visibility !== 'hidden' && st.display !== 'none';" +
                "    });" +
                "  }" +
                "  function setFocus(el) {" +
                "    if (!el) return;" +
                "    if (currentEl) currentEl.classList.remove('rt-tv-focused');" +
                "    currentEl = el;" +
                "    currentEl.classList.add('rt-tv-focused');" +
                "    currentEl.scrollIntoView({ behavior: 'smooth', block: 'center', inline: 'nearest' });" +
                "  }" +
                "  function moveFocus(dir) {" +
                "    const items = getFocusableElements();" +
                "    if (!items.length) return false;" +
                "    if (!currentEl || !document.body.contains(currentEl)) {" +
                "      const inView = items.find(el => { const r = el.getBoundingClientRect(); return r.top >= 0 && r.top < window.innerHeight * 0.7; });" +
                "      setFocus(inView || items[0]);" +
                "      return true;" +
                "    }" +
                "    const curRect = currentEl.getBoundingClientRect();" +
                "    const cx = curRect.left + curRect.width / 2;" +
                "    const cy = curRect.top + curRect.height / 2;" +
                "    let best = null;" +
                "    let bestScore = Infinity;" +
                "    for (const el of items) {" +
                "      if (el === currentEl) continue;" +
                "      const r = el.getBoundingClientRect();" +
                "      const tx = r.left + r.width / 2;" +
                "      const ty = r.top + r.height / 2;" +
                "      const dx = tx - cx;" +
                "      const dy = ty - cy;" +
                "      if (dir === 'right' && dx <= 4) continue;" +
                "      if (dir === 'left' && dx >= -4) continue;" +
                "      if (dir === 'down' && dy <= 4) continue;" +
                "      if (dir === 'up' && dy >= -4) continue;" +
                "      const primary = (dir === 'left' || dir === 'right') ? Math.abs(dx) : Math.abs(dy);" +
                "      const secondary = (dir === 'left' || dir === 'right') ? Math.abs(dy) : Math.abs(dx);" +
                "      const score = primary + secondary * 2.2;" +
                "      if (score < bestScore) {" +
                "        bestScore = score;" +
                "        best = el;" +
                "      }" +
                "    }" +
                "    if (best) {" +
                "      setFocus(best);" +
                "      return true;" +
                "    }" +
                "    return false;" +
                "  }" +
                "  window.__rtMove = function(dir) {" +
                "    const moved = moveFocus(dir);" +
                "    if (!moved) {" +
                "      if (dir === 'down') window.scrollBy({ top: 360, behavior: 'smooth' });" +
                "      if (dir === 'up') window.scrollBy({ top: -360, behavior: 'smooth' });" +
                "    }" +
                "  };" +
                "  window.__rtClick = function() {" +
                "    if (currentEl && document.body.contains(currentEl)) {" +
                "      currentEl.click();" +
                "      return true;" +
                "    }" +
                "    return false;" +
                "  };" +
                "  setTimeout(() => { if (!currentEl) moveFocus('down'); }, 600);" +
                "})();";
        webView.evaluateJavascript(js, null);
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
            switch (event.getKeyCode()) {
                case KeyEvent.KEYCODE_DPAD_UP:
                    webView.evaluateJavascript("window.__rtMove && window.__rtMove('up');", null);
                    return true;
                case KeyEvent.KEYCODE_DPAD_DOWN:
                    webView.evaluateJavascript("window.__rtMove && window.__rtMove('down');", null);
                    return true;
                case KeyEvent.KEYCODE_DPAD_LEFT:
                    webView.evaluateJavascript("window.__rtMove && window.__rtMove('left');", null);
                    return true;
                case KeyEvent.KEYCODE_DPAD_RIGHT:
                    webView.evaluateJavascript("window.__rtMove && window.__rtMove('right');", null);
                    return true;
                case KeyEvent.KEYCODE_DPAD_CENTER:
                case KeyEvent.KEYCODE_ENTER:
                    webView.evaluateJavascript(
                            "if (!window.__rtClick || !window.__rtClick()) { " +
                            "  const v = document.querySelector('video'); if (v) { v.paused ? v.play() : v.pause(); } " +
                            "}", null);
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
