 package com.harshika.automobile;
import android.app.Activity; import android.os.Bundle; import android.webkit.WebView; import android.webkit.WebSettings; import android.webkit.JavascriptInterface; import android.content.SharedPreferences; import android.content.Intent; import android.net.Uri; import android.util.Base64;
import androidx.core.content.FileProvider;
import java.io.File; import java.io.FileOutputStream;
public class MainActivity extends Activity {
WebView webView;
SharedPreferences storage;

@Override
protected void onCreate(Bundle savedInstanceState) {
    super.onCreate(savedInstanceState);

    storage = getSharedPreferences("HarshikaData", MODE_PRIVATE);

    webView = new WebView(this);
 
webView.setWebViewClient(new android.webkit.WebViewClient(){
    @Override
    public boolean shouldOverrideUrlLoading(WebView view, String url){
        if(url.startsWith("whatsapp://")){
            try{
                Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
                startActivity(intent);
            }catch(Exception e){
                e.printStackTrace();
            }
            return true;
        }
        return false;
    }
});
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

        @JavascriptInterface
        public void shareJPG(String base64Image) {
            runOnUiThread(() -> {
                try {
                    byte[] imageBytes = Base64.decode(base64Image, Base64.DEFAULT);

                    File folder = new File(getCacheDir(), "bills");
                    folder.mkdirs();

                    File imageFile = new File(folder, "Harshika_Bill.jpg");

                    FileOutputStream output = new FileOutputStream(imageFile);
                    output.write(imageBytes);
                    output.close();

                    Uri imageUri = FileProvider.getUriForFile(
                        MainActivity.this,
                        getPackageName() + ".fileprovider",
                        imageFile
                    );

                    Intent shareIntent = new Intent(Intent.ACTION_SEND);
                    shareIntent.setType("image/jpeg");
                    shareIntent.putExtra(Intent.EXTRA_STREAM, imageUri);
                    shareIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);

                    startActivity(Intent.createChooser(
                        shareIntent, "Share Bill"
                    ));

                } catch (Exception e) {
                    e.printStackTrace();
                }
            });
        }

    }, "AndroidStorage");

    setContentView(webView);

    webView.loadUrl("file:///android_asset/index.html");
}
}
