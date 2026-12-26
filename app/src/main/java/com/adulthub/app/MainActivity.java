package com.adulthub.app;

import android.app.Activity;
import android.os.Bundle;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import androidx.webkit.WebViewAssetLoader;
import org.json.JSONObject;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;

public class MainActivity extends Activity {
    private WebView webView;
    private WebViewAssetLoader assetLoader;

    public class SafetyBridge {
        @JavascriptInterface public String checkUrl(String raw) {
            try {
                URL parsed = new URL(raw);
                if (!"https".equalsIgnoreCase(parsed.getProtocol()) || parsed.getHost() == null)
                    return "{\"status\":\"blocked\",\"message\":\"Разрешены только HTTPS-адреса\"}";
                String host = parsed.getHost().toLowerCase();
                if (host.equals("localhost") || host.endsWith(".local") || host.matches(".*\\\\d+\\\\.\\\\d+\\\\.\\\\d+\\\\.\\\\d+"))
                    return "{\"status\":\"blocked\",\"message\":\"Локальные и IP-адреса запрещены для проверки\"}";
                HttpURLConnection c=(HttpURLConnection)new URL("https://urlhaus-api.abuse.ch/v1/host/").openConnection();
                c.setRequestMethod("POST"); c.setDoOutput(true); c.setConnectTimeout(5000); c.setReadTimeout(7000);
                c.setRequestProperty("Content-Type","application/x-www-form-urlencoded");
                byte[] body=("host="+URLEncoder.encode(host,"UTF-8")).getBytes("UTF-8");
                try(OutputStream os=c.getOutputStream()){os.write(body);}
                int code=c.getResponseCode();
                java.io.InputStream in=code<400?c.getInputStream():c.getErrorStream();
                java.io.ByteArrayOutputStream out=new java.io.ByteArrayOutputStream();
                byte[] buf=new byte[1024]; int n; while((n=in.read(buf))!=-1)out.write(buf,n);
                JSONObject result=new JSONObject(out.toString("UTF-8"));
                String query=result.optString("query_status");
                if("ok".equals(query) && result.optJSONArray("urls")!=null && result.optJSONArray("urls").length()>0)
                    return "{\"status\":\"warning\",\"message\":\"URLhaus сообщает о вредоносных URL на этом хосте. Не открывайте сайт.\"}";
                if("no_results".equals(query))
                    return "{\"status\":\"no_known_threat\",\"message\":\"URLhaus не нашёл известных записей для хоста. Это не гарантия безопасности.\"}";
                return "{\"status\":\"unknown\",\"message\":\"Сервис проверки вернул неопределённый ответ.\"}";
            } catch(Exception e) {
                return "{\"status\":\"unknown\",\"message\":\"Проверка недоступна: сеть или сервис не ответил.\"}";
            }
        }
    }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        assetLoader = new WebViewAssetLoader.Builder().addPathHandler("/assets/", new WebViewAssetLoader.AssetsPathHandler(this)).build();
        webView = new WebView(this); setContentView(webView);
        WebSettings s=webView.getSettings(); s.setJavaScriptEnabled(true); s.setDomStorageEnabled(true);
        s.setAllowFileAccess(false); s.setAllowContentAccess(false); s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW); s.setSupportMultipleWindows(false);
        webView.addJavascriptInterface(new SafetyBridge(),"AndroidSafety");
        webView.setWebChromeClient(new WebChromeClient());
        webView.setWebViewClient(new WebViewClient(){
            @Override public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request){return assetLoader.shouldInterceptRequest(request.getUrl());}
            @Override public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request){
                String scheme=request.getUrl().getScheme(); String host=request.getUrl().getHost();
                return scheme==null || !scheme.equalsIgnoreCase("https") || (host!=null && !host.equals("appassets.androidplatform.net"));
            }
        });
        webView.loadUrl("https://appassets.androidplatform.net/assets/index.html");
    }
    @Override public void onBackPressed(){if(webView!=null&&webView.canGoBack())webView.goBack();else super.onBackPressed();}
    @Override protected void onDestroy(){if(webView!=null)webView.destroy();super.onDestroy();}
}