package com.adulthub.app;

import android.app.Activity;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.content.Context;
import android.webkit.CookieManager;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.webkit.WebViewAssetLoader;

public class MainActivity extends Activity {
    private static final String HOME = "https://appassets.androidplatform.net/assets/index.html";
    private WebView webView;
    private WebViewAssetLoader assetLoader;
    private LinearLayout browserBar;
    private EditText address;
    private Button backButton;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(Color.rgb(13, 8, 18));
        getWindow().setNavigationBarColor(Color.rgb(13, 8, 18));
        assetLoader = new WebViewAssetLoader.Builder()
            .addPathHandler("/assets/", new WebViewAssetLoader.AssetsPathHandler(this)).build();

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.rgb(9, 7, 15));

        browserBar = new LinearLayout(this);
        browserBar.setOrientation(LinearLayout.HORIZONTAL);
        browserBar.setGravity(android.view.Gravity.CENTER_VERTICAL);
        browserBar.setPadding(dp(7), dp(6), dp(7), dp(6));
        browserBar.setBackgroundColor(Color.rgb(22, 14, 31));
        browserBar.setVisibility(View.GONE);

        backButton = makeButton("‹");
        backButton.setOnClickListener(v -> { if (webView.canGoBack()) webView.goBack(); });
        Button homeButton = makeButton("⌂");
        homeButton.setOnClickListener(v -> webView.loadUrl(HOME));
        address = new EditText(this);
        address.setSingleLine(true);
        address.setTextColor(Color.WHITE);
        address.setHintTextColor(Color.LTGRAY);
        address.setHint("https://");
        address.setTextSize(13);
        address.setPadding(dp(10), 0, dp(10), 0);
        address.setBackgroundColor(Color.rgb(39, 27, 49));
        address.setInputType(android.text.InputType.TYPE_TEXT_VARIATION_URI);
        address.setImeOptions(EditorInfo.IME_ACTION_GO);
        address.setOnEditorActionListener((v, action, event) -> {
            if (action == EditorInfo.IME_ACTION_GO) {
                String value = address.getText().toString().trim();
                if (!value.matches("(?i)^https://.*")) value = "https://" + value;
                webView.loadUrl(value);
                ((InputMethodManager)getSystemService(Context.INPUT_METHOD_SERVICE))
                    .hideSoftInputFromWindow(address.getWindowToken(), 0);
                return true;
            }
            return false;
        });
        Button reloadButton = makeButton("↻");
        reloadButton.setOnClickListener(v -> webView.reload());

        browserBar.addView(backButton, new LinearLayout.LayoutParams(dp(38), dp(42)));
        browserBar.addView(address, new LinearLayout.LayoutParams(0, dp(42), 1));
        browserBar.addView(reloadButton, new LinearLayout.LayoutParams(dp(42), dp(42)));
        browserBar.addView(homeButton, new LinearLayout.LayoutParams(dp(42), dp(42)));
        root.addView(browserBar, new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        webView = new WebView(this);
        root.addView(webView, new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));
        setContentView(root);

        WebSettings s = webView.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setJavaScriptCanOpenWindowsAutomatically(false);
        s.setSupportMultipleWindows(false);
        s.setLoadsImagesAutomatically(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setAllowFileAccess(false);
        s.setAllowContentAccess(false);
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        if (Build.VERSION.SDK_INT >= 26) s.setSafeBrowsingEnabled(true);

        CookieManager cookies = CookieManager.getInstance();
        cookies.setAcceptCookie(true);
        cookies.setAcceptThirdPartyCookies(webView, true);

        webView.setWebChromeClient(new WebChromeClient());
        webView.setWebViewClient(new WebViewClient() {
            @Override public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
                return assetLoader.shouldInterceptRequest(request.getUrl());
            }
            @Override public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                String scheme = request.getUrl().getScheme();
                return scheme == null || !scheme.equalsIgnoreCase("https");
            }
            @Override public void onPageStarted(WebView view, String url, android.graphics.Bitmap favicon) {
                boolean external = url != null && !url.startsWith("https://appassets.androidplatform.net/");
                browserBar.setVisibility(external ? View.VISIBLE : View.GONE);
                if (external) address.setText(url);
                backButton.setEnabled(view.canGoBack());
            }
            @Override public void onPageFinished(WebView view, String url) {
                if (url != null && !url.startsWith("https://appassets.androidplatform.net/")) address.setText(url);
                backButton.setEnabled(view.canGoBack());
                CookieManager.getInstance().flush();
            }
        });
        webView.loadUrl(HOME);
    }

    private Button makeButton(String label) {
        Button b = new Button(this);
        b.setText(label);
        b.setTextColor(Color.WHITE);
        b.setTextSize(18);
        b.setPadding(0, 0, 0, 0);
        b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.rgb(63, 31, 75)));
        return b;
    }
    private int dp(int value) { return (int)(value * getResources().getDisplayMetrics().density + 0.5f); }

    @Override public void onBackPressed() {
        if (webView != null && webView.canGoBack()) webView.goBack();
        else if (browserBar != null && browserBar.getVisibility() == View.VISIBLE) webView.loadUrl(HOME);
        else super.onBackPressed();
    }
    @Override protected void onDestroy() {
        if (webView != null) { webView.stopLoading(); webView.destroy(); }
        super.onDestroy();
    }
}