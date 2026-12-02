package dz.sf.carnet;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.KeyEvent;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.JavascriptInterface;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import androidx.appcompat.app.AppCompatActivity;
import androidx.webkit.WebViewAssetLoader;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

/**
 * Carnet de stage — sage-femme.
 * L'application est entièrement hors-ligne : la page est servie depuis les assets
 * via WebViewAssetLoader, ce qui donne une origine https stable et un localStorage fiable.
 */
public class MainActivity extends AppCompatActivity {

    private static final String START_URL =
            "https://appassets.androidplatform.net/assets/www/index.html";

    private String routeFrom(Intent i) {
        return i == null ? null : i.getStringExtra("route");
    }

    private String urlFor(String route) {
        return START_URL + (route == null || route.isEmpty() ? "" : "#" + route);
    }

    /** Pont minimal : l'app web pousse la DPA retenue, le widget la lit. */
    public class Bridge {
        @JavascriptInterface
        public void syncDates(String iso) {
            try {
                SimpleDateFormat f = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
                f.setTimeZone(TimeZone.getTimeZone("UTC"));
                Date d = f.parse(iso);
                if (d == null) return;
                SharedPreferences sp = getSharedPreferences(CarnetWidgetProvider.PREFS, MODE_PRIVATE);
                sp.edit().putLong("dpa", d.getTime()).putLong("datesAt", System.currentTimeMillis()).putBoolean("saved", true).apply();
                CarnetWidgetProvider.updateAll(MainActivity.this);
            } catch (Exception ignored) {}
        }

        @JavascriptInterface
        public void syncTasks(String json) {
            try {
                getSharedPreferences(CarnetWidgetProvider.PREFS, MODE_PRIVATE)
                        .edit().putString("tasks", json)
                        .putLong("tasksAt", System.currentTimeMillis()).apply();
                TaskWidgetProvider.updateAll(MainActivity.this);
            } catch (Exception ignored) {}
        }

        /** Renvoie l'état édité depuis le widget : {dpa, tasks, tasksAt, datesAt}. */
        @JavascriptInterface
        public String pullState() {
            SharedPreferences sp = getSharedPreferences(CarnetWidgetProvider.PREFS, MODE_PRIVATE);
            long dpa = sp.getLong("dpa", 0L);
            String iso = "";
            if (dpa > 0) {
                SimpleDateFormat f = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
                f.setTimeZone(TimeZone.getTimeZone("UTC"));
                iso = f.format(new Date(dpa));
            }
            org.json.JSONObject o = new org.json.JSONObject();
            try {
                o.put("dpa", iso);
                o.put("tasks", new org.json.JSONArray(sp.getString("tasks", "[]")));
                o.put("tasksAt", sp.getLong("tasksAt", 0L));
                o.put("datesAt", sp.getLong("datesAt", 0L));
            } catch (Exception ignored) {}
            return o.toString();
        }

        @JavascriptInterface
        public void clearDates() {
            getSharedPreferences(CarnetWidgetProvider.PREFS, MODE_PRIVATE)
                    .edit().remove("dpa").apply();
            CarnetWidgetProvider.updateAll(MainActivity.this);
        }
    }

    private WebView web;

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);

        web = new WebView(this);
        setContentView(web);

        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setAllowFileAccess(true);
        s.setAllowContentAccess(true);
        s.setLoadWithOverviewMode(false);
        s.setUseWideViewPort(false);
        s.setSupportZoom(false);
        s.setBuiltInZoomControls(false);
        s.setTextZoom(100);
        web.addJavascriptInterface(new Bridge(), "AndroidCarnet");

        final WebViewAssetLoader loader = new WebViewAssetLoader.Builder()
                .addPathHandler("/assets/", new WebViewAssetLoader.AssetsPathHandler(this))
                .build();

        web.setWebViewClient(new WebViewClient() {
            @Override
            public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
                return loader.shouldInterceptRequest(request.getUrl());
            }
        });

        if (state == null) {
            web.loadUrl(urlFor(routeFrom(getIntent())));
        } else {
            web.restoreState(state);
        }
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        String r = routeFrom(intent);
        if (web != null && r != null) web.loadUrl(urlFor(r));
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        if (web != null) web.saveState(out);
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_BACK && web != null && web.canGoBack()) {
            web.goBack();
            return true;
        }
        return super.onKeyDown(keyCode, event);
    }

    @Override
    protected void onDestroy() {
        if (web != null) web.destroy();
        super.onDestroy();
    }
}
