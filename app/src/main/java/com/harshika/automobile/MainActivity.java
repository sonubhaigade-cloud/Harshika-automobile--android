package com.harshika.automobile;
import android.app.Activity; import android.os.Bundle; import android.webkit.WebView; import android.webkit.WebSettings; import android.webkit.JavascriptInterface; import android.content.SharedPreferences;
public class MainActivity extends Activity {
WebView webView;
SharedPreferences storage;

@Override
protected void onCreate(Bundle savedInstanceState) {
    super.onCreate(savedInstanceState);

    storage = getSharedPreferences("HarshikaData", MODE_PRIVATE);

    webView = new WebView(this);

    WebSettings settings = webView.getSettings();
    settings.setJavaScriptEnabled(true);
    settings.setDomStorageEnabled(true);
    settings.setAllowFileAccess(true);
    settings.setDatabaseEnabled(true);

    webView.addJavascriptInterface(new Object() {

        @JavascriptInterface
        public String getData(String key) {
            return storage.getString(key, null);
        }

        @JavascriptInterface
        public void saveData(String key, String value) {
            storage.edit().putString(key, value).apply();
        }

    }, "AndroidStorage");

    setContentView(webView);

    webView.loadUrl("file:///android_asset/index.html");
}
}
