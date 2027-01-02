package com.harshika.automobile;

import com.google.zxing.integration.android.IntentIntegrator;
import com.google.zxing.integration.android.IntentResult;
import android.Manifest;
import android.content.pm.PackageManager;
import android.webkit.PermissionRequest;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import android.content.Context;
import android.print.PrintManager;
import android.webkit.WebViewClient;
import android.webkit.ValueCallback;
import android.app.Activity; import android.os.Bundle; import android.webkit.WebView; import android.webkit.WebSettings;  import android.webkit.WebChromeClient; import android.webkit.JavascriptInterface; import android.content.SharedPreferences; import android.content.Intent; import android.net.Uri; import android.util.Base64;
import androidx.core.content.FileProvider;
import android.app.DownloadManager;
import android.os.Environment;
import android.webkit.DownloadListener;
import android.content.ContentValues;
import android.provider.MediaStore;
import java.io.OutputStream;
import java.io.File; import java.io.FileOutputStream;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.pdf.PdfDocument;
import android.graphics.Typeface;
import org.json.JSONObject;
import org.json.JSONArray;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.TextRecognizer;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;
public class MainActivity extends Activity {
    private ValueCallback<Uri[]> filePathCallback;
private static final int FILE_CHOOSER_REQUEST_CODE = 1001;
WebView webView;
    private void scanPurchaseBill(String base64Data) {
    try {

        String cleanBase64 = base64Data.substring(
            base64Data.indexOf(",") + 1
        );

        byte[] imageBytes = android.util.Base64.decode(
            cleanBase64,
            android.util.Base64.DEFAULT
        );

        File imageFile = new File(
            getCacheDir(),
            "purchase_bill_ocr.jpg"
        );

        FileOutputStream output = new FileOutputStream(imageFile);
        output.write(imageBytes);
        output.close();

        InputImage image = InputImage.fromFilePath(
            MainActivity.this,
            Uri.fromFile(imageFile)
        );

        com.google.mlkit.vision.text.TextRecognizer recognizer =
            TextRecognition.getClient(
                TextRecognizerOptions.DEFAULT_OPTIONS
            );

        recognizer.process(image)
            .addOnSuccessListener(result -> {

                String extractedText = result.getText();

                runOnUiThread(() -> {
                    webView.evaluateJavascript(
                        "window.onPurchaseBillScanned(" +
                        org.json.JSONObject.quote(extractedText) +
                        ");",
                        null
                    );
                });

                recognizer.close();
            })
            .addOnFailureListener(e -> {

                recognizer.close();

                runOnUiThread(() -> {
                    android.widget.Toast.makeText(
                        MainActivity.this,
                        "OCR Failed: " + e.getMessage(),
                        android.widget.Toast.LENGTH_LONG
                    ).show();
                });
            });

    } catch (Exception e) {

        android.util.Log.e(
            "PURCHASE_OCR",
            "OCR error",
            e
        );

        android.widget.Toast.makeText(
            MainActivity.this,
            "OCR Error: " + e.getMessage(),
            android.widget.Toast.LENGTH_LONG
        ).show();
    }
}
    private PermissionRequest pendingCameraRequest;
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
webView.setWebChromeClient(new WebChromeClient(){
    @Override
public void onPermissionRequest(final PermissionRequest request) {
    runOnUiThread(() -> {
        if (ContextCompat.checkSelfPermission(
                MainActivity.this,
                Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED) {

            request.grant(new String[]{
                PermissionRequest.RESOURCE_VIDEO_CAPTURE
            });

        } else {
            pendingCameraRequest = request;

            ActivityCompat.requestPermissions(
                MainActivity.this,
                new String[]{Manifest.permission.CAMERA},
                2001
            );
        }
    });
}
@Override
public boolean onShowFileChooser(
    WebView webView,
    ValueCallback<Uri[]> filePathCallback,
    WebChromeClient.FileChooserParams fileChooserParams) {

    if (MainActivity.this.filePathCallback != null) {
        MainActivity.this.filePathCallback.onReceiveValue(null);
    }

    MainActivity.this.filePathCallback = filePathCallback;

    Intent intent = fileChooserParams.createIntent();

    try {
        startActivityForResult(intent, FILE_CHOOSER_REQUEST_CODE);
    } catch (Exception e) {
        MainActivity.this.filePathCallback = null;
        return false;
    }

    return true;
}
    @Override
    public boolean onJsAlert(
        WebView view,
        String url,
        String message,
        android.webkit.JsResult result
    ){
        new android.app.AlertDialog.Builder(MainActivity.this)
            .setTitle("JavaScript Test")
            .setMessage(message)
            .setPositiveButton("OK", (dialog, which)->result.confirm())
            .setOnCancelListener(dialog->result.cancel())
            .show();

        return true;
    }

    @Override
    public boolean onConsoleMessage(
        android.webkit.ConsoleMessage consoleMessage
    ){
        android.util.Log.d(
            "HARSHIKA_JS",
            consoleMessage.message() +
            " Line: " + consoleMessage.lineNumber()
        );

        return true;
    }
});
 webView.setDownloadListener((url, userAgent, contentDisposition, mimeType, contentLength) -> {
    try {
        DownloadManager.Request request =
            new DownloadManager.Request(Uri.parse(url));

        request.setMimeType(mimeType);
        request.addRequestHeader("User-Agent", userAgent);
        request.setTitle("Harshika Automobile Backup");
        request.setDescription("Downloading backup file");

        request.setNotificationVisibility(
            DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED
        );

        request.setDestinationInExternalPublicDir(
            Environment.DIRECTORY_DOWNLOADS,
            "harshika-automobile-backup.json"
        );

        DownloadManager manager =
            (DownloadManager) getSystemService(DOWNLOAD_SERVICE);

        manager.enqueue(request);

    } catch (Exception e) {
        e.printStackTrace();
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
        @JavascriptInterface
public void sharePurchaseOrder(String json) {

    runOnUiThread(() -> {
        PdfDocument document = new PdfDocument();

        try {
            JSONObject po = new JSONObject(json);
            JSONArray items = po.getJSONArray("items");

            int pageNumber = 1;
            int y = 50;

            PdfDocument.PageInfo pageInfo =
                new PdfDocument.PageInfo.Builder(595, 842, pageNumber).create();

            PdfDocument.Page page = document.startPage(pageInfo);
            Canvas canvas = page.getCanvas();

            Paint paint = new Paint();
            paint.setTextSize(12);

            Paint bold = new Paint();
            bold.setTextSize(16);
            bold.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));

            canvas.drawText("HARSHIKA AUTOMOBILE", 40, y, bold);
            y += 25;

            paint.setTextSize(11);
            canvas.drawText("PURCHASE ORDER", 40, y, paint);
            y += 25;

            canvas.drawText("PO Number: " + po.optString("number"), 40, y, paint);
            y += 20;
            canvas.drawText("Date: " + po.optString("date"), 40, y, paint);
            y += 20;
            canvas.drawText("Supplier: " + po.optString("supplier"), 40, y, paint);
            y += 20;
            canvas.drawText("Mobile: " + po.optString("mobile"), 40, y, paint);
            y += 20;
            canvas.drawText("Delivery Date: " + po.optString("deliveryDate"), 40, y, paint);
            y += 30;

            canvas.drawText("Part Number", 40, y, bold);
            canvas.drawText("Product", 140, y, bold);
            canvas.drawText("Qty", 350, y, bold);
            canvas.drawText("Rate", 400, y, bold);
            canvas.drawText("Total", 480, y, bold);
            y += 25;

            for (int i = 0; i < items.length(); i++) {

                if (y > 780) {
                    document.finishPage(page);
                    pageNumber++;

                    pageInfo = new PdfDocument.PageInfo.Builder(
                        595, 842, pageNumber
                    ).create();

                    page = document.startPage(pageInfo);
                    canvas = page.getCanvas();
                    y = 50;
                }

                JSONObject item = items.getJSONObject(i);

                String code = item.optString("code");
                String name = item.optString("name");

                canvas.drawText(code, 40, y, paint);
                canvas.drawText(name.length() > 28 ? name.substring(0, 28) : name, 140, y, paint);
                canvas.drawText(item.optString("qty"), 350, y, paint);
                canvas.drawText(item.optString("rate"), 400, y, paint);

                double total = item.optDouble("qty") * item.optDouble("rate");
                canvas.drawText(String.format(java.util.Locale.US, "%.2f", total), 480, y, paint);

                y += 25;
            }

            y += 25;
            canvas.drawText(
                "Grand Total: Rs. " + po.optString("total"),
                400, y, bold
            );

            document.finishPage(page);

            File folder = new File(getCacheDir(), "purchase_orders");
            folder.mkdirs();

            String poNumber = po.optString("number", "Purchase_Order");
            poNumber = poNumber.replaceAll("[^a-zA-Z0-9_-]", "_");

            File pdfFile = new File(folder, poNumber + ".pdf");

            FileOutputStream output = new FileOutputStream(pdfFile);
            document.writeTo(output);
            output.close();
            document.close();

            Uri pdfUri = FileProvider.getUriForFile(
                MainActivity.this,
                getPackageName() + ".fileprovider",
                pdfFile
            );

            Intent shareIntent = new Intent(Intent.ACTION_SEND);
            shareIntent.setType("application/pdf");
            shareIntent.putExtra(Intent.EXTRA_STREAM, pdfUri);
            shareIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);

            startActivity(Intent.createChooser(
                shareIntent,
                "Share Purchase Order PDF"
            ));

        } catch (Exception e) {
            e.printStackTrace();
            document.close();
        }
    });
}
        @JavascriptInterface
public void scanPurchaseBill(String uri) {
    MainActivity.this.scanPurchaseBill(uri);
}
     @JavascriptInterface
public void saveBackup(String json) {
    try {
        ContentValues values = new ContentValues();
        values.put(MediaStore.MediaColumns.DISPLAY_NAME,
                "harshika-automobile-backup.json");
        values.put(MediaStore.MediaColumns.MIME_TYPE,
                "application/json");
        values.put(MediaStore.MediaColumns.RELATIVE_PATH,
                Environment.DIRECTORY_DOWNLOADS);

        Uri uri = getContentResolver().insert(
                MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);

        if (uri != null) {
            OutputStream output = getContentResolver()
                    .openOutputStream(uri);

            if (output != null) {
                output.write(json.getBytes("UTF-8"));
                output.close();
            }
        }

    } catch (Exception e) {
        android.util.Log.e("HARSHIKA_BACKUP",
                "Backup failed", e);
    }
}
@JavascriptInterface
public void printBill() {
    runOnUiThread(() -> {
        try {
            PrintManager printManager =
                (PrintManager) getSystemService(Context.PRINT_SERVICE);

            String jobName = "Harshika Automobile Bill";

            printManager.print(
                jobName,
                webView.createPrintDocumentAdapter(jobName),
                null
            );

        } catch (Exception e) {
            android.util.Log.e("HARSHIKA_PRINT",
                "Printing failed", e);
        }
    });
}
        @JavascriptInterface
public void startBarcodeScan() {
    runOnUiThread(() -> {
        IntentIntegrator scanner =
            new IntentIntegrator(MainActivity.this);

        scanner.setDesiredBarcodeFormats(
            IntentIntegrator.ALL_CODE_TYPES
        );

        scanner.setPrompt("Scan product QR or Barcode");
        scanner.setBeepEnabled(true);
        scanner.setOrientationLocked(false);
        scanner.initiateScan();
    });
}
    }, "AndroidStorage");

    setContentView(webView);

    webView.loadUrl("file:///android_asset/index.html");
}
    @Override
public void onRequestPermissionsResult(
        int requestCode,
        String[] permissions,
        int[] grantResults) {

    super.onRequestPermissionsResult(
        requestCode, permissions, grantResults);

    if (requestCode == 2001 && pendingCameraRequest != null) {

        if (grantResults.length > 0 &&
            grantResults[0] == PackageManager.PERMISSION_GRANTED) {

            pendingCameraRequest.grant(new String[]{
                PermissionRequest.RESOURCE_VIDEO_CAPTURE
            });

        } else {
            pendingCameraRequest.deny();
        }

        pendingCameraRequest = null;
    }
}
   @Override
protected void onActivityResult(
        int requestCode,
        int resultCode,
        Intent data) {

    super.onActivityResult(requestCode, resultCode, data);
IntentResult scanResult =
    IntentIntegrator.parseActivityResult(
        requestCode, resultCode, data
    );

if (scanResult != null) {
    if (scanResult.getContents() != null) {
        String barcode = scanResult.getContents();

        webView.evaluateJavascript(
            "if(window.onBarcodeScanned){" +
            "window.onBarcodeScanned(" +
            org.json.JSONObject.quote(barcode) +
            ");}",
            null
        );
    }
    return;
}
    if (requestCode == FILE_CHOOSER_REQUEST_CODE) {
        if (filePathCallback != null) {
            Uri[] results = null;

            if (resultCode == RESULT_OK && data != null) {
                Uri uri = data.getData();

                if (uri != null) {
                    results = new Uri[]{uri};
                }
            }

            filePathCallback.onReceiveValue(results);
            filePathCallback = null;
        }
    }
} 
}
