package de.fokusfreund.app;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.graphics.Insets;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.speech.RecognizerIntent;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.webkit.JavascriptInterface;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.window.OnBackInvokedDispatcher;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;

public class MainActivity extends Activity {
    static volatile boolean warn = true;
    private static final int REQ_SPEECH = 11, REQ_SAVE = 12, REQ_FILE = 13, REQ_NOTIF = 14;

    private WebView web;
    private FrameLayout root;
    private boolean loaded;
    private String pendingShare, pendingSave, theme = "auto";
    private ValueCallback<Uri[]> fileCb;
    private int insT, insB, insL, insR;

    @SuppressLint({"SetJavaScriptEnabled", "AddJavascriptInterface"})
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Notif.ensure(this);
        if (Build.VERSION.SDK_INT >= 30) getWindow().setDecorFitsSystemWindows(false);

        root = new FrameLayout(this);
        web = new WebView(this);
        web.setBackgroundColor(isNight() ? 0xFF14121C : 0xFFFFFFFF);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setAllowFileAccess(true);
        web.addJavascriptInterface(new Bridge(), "FF");
        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                Uri u = r.getUrl();
                if ("file".equals(u.getScheme())) return false;
                try { startActivity(new Intent(Intent.ACTION_VIEW, u)); } catch (ActivityNotFoundException ignored) { }
                return true;
            }
            @Override
            public void onPageFinished(WebView v, String url) {
                loaded = true;
                pushInsets();
                if (pendingShare != null) { deliverShare(pendingShare); pendingShare = null; }
            }
        });
        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onShowFileChooser(WebView v, ValueCallback<Uri[]> cb, FileChooserParams p) {
                if (fileCb != null) fileCb.onReceiveValue(null);
                fileCb = cb;
                try { startActivityForResult(p.createIntent(), REQ_FILE); }
                catch (ActivityNotFoundException e) { fileCb = null; return false; }
                return true;
            }
        });
        root.addView(web, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        if (Build.VERSION.SDK_INT >= 30) {
            root.setOnApplyWindowInsetsListener((view, ins) -> {
                Insets bars = ins.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                int ime = ins.getInsets(WindowInsets.Type.ime()).bottom;
                insT = bars.top; insL = bars.left; insR = bars.right;
                insB = ime > 0 ? 0 : bars.bottom;
                FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) web.getLayoutParams();
                if (lp.bottomMargin != ime) { lp.bottomMargin = ime; web.setLayoutParams(lp); }
                pushInsets();
                return ins;
            });
        }
        setContentView(root);
        applyBars();

        if (Build.VERSION.SDK_INT >= 33) {
            getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
                    OnBackInvokedDispatcher.PRIORITY_DEFAULT, this::handleBack);
        }

        handleIntent(getIntent());
        if (savedInstanceState != null) web.restoreState(savedInstanceState);
        else web.loadUrl("file:///android_asset/index.html");
        Alarms.restoreAll(this);
    }

    private boolean isNight() {
        if ("dark".equals(theme)) return true;
        if ("light".equals(theme)) return false;
        return (getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
    }

    private void applyBars() {
        boolean night = isNight();
        web.setBackgroundColor(night ? 0xFF14121C : 0xFFFFFFFF);
        if (Build.VERSION.SDK_INT >= 30) {
            WindowInsetsController c = getWindow().getInsetsController();
            if (c != null) {
                int mask = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
                c.setSystemBarsAppearance(night ? 0 : mask, mask);
            }
        }
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        applyBars();
    }

    private void pushInsets() {
        if (!loaded || Build.VERSION.SDK_INT < 30) return;
        float d = getResources().getDisplayMetrics().density;
        String js = "(function(){var s=document.documentElement.style;"
                + "s.setProperty('--sat','" + (insT / d) + "px');"
                + "s.setProperty('--sab','" + (insB / d) + "px');"
                + "s.setProperty('--sal','" + (insL / d) + "px');"
                + "s.setProperty('--sar','" + (insR / d) + "px');})()";
        web.evaluateJavascript(js, null);
    }

    private void handleBack() {
        web.evaluateJavascript("window.ffBack?window.ffBack():false", r -> {
            if (!"true".equals(r)) finish();
        });
    }

    @SuppressWarnings("deprecation")
    @Override
    public void onBackPressed() {
        if (Build.VERSION.SDK_INT >= 33) { super.onBackPressed(); return; }
        handleBack();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        handleIntent(intent);
    }

    private void handleIntent(Intent i) {
        if (i == null || !Intent.ACTION_SEND.equals(i.getAction())) return;
        String text = i.getStringExtra(Intent.EXTRA_TEXT);
        if (text == null || text.trim().isEmpty()) return;
        if (loaded) deliverShare(text); else pendingShare = text;
    }

    private void deliverShare(String text) {
        web.evaluateJavascript("window.ffShared&&ffShared(" + JSONObject.quote(text) + ")", null);
    }

    private void js(String fn, String arg) {
        runOnUiThread(() -> web.evaluateJavascript("window." + fn + "&&" + fn + "(" + JSONObject.quote(arg) + ")", null));
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        web.saveState(out);
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req == REQ_FILE) {
            if (fileCb != null) fileCb.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(res, data));
            fileCb = null;
        } else if (req == REQ_SPEECH && res == RESULT_OK && data != null) {
            ArrayList<String> r = data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
            if (r != null && !r.isEmpty()) js("ffSpeech", r.get(0));
        } else if (req == REQ_SAVE) {
            if (res == RESULT_OK && data != null && data.getData() != null && pendingSave != null) {
                try (OutputStream os = getContentResolver().openOutputStream(data.getData())) {
                    os.write(pendingSave.getBytes(StandardCharsets.UTF_8));
                    js("ffToast", "Sicherung gespeichert");
                } catch (Exception e) {
                    js("ffToast", "Speichern ging nicht");
                }
            }
            pendingSave = null;
        }
    }

    /** Schnittstelle für die Web-App (window.FF). */
    private class Bridge {
        @JavascriptInterface
        public void startTimer(double endAt, int durSec, String title) {
            long end = (long) endAt;
            Intent i = new Intent(MainActivity.this, TimerService.class)
                    .putExtra("end", end).putExtra("dur", durSec).putExtra("title", title);
            runOnUiThread(() -> {
                try { startForegroundService(i); } catch (Exception ignored) { }
            });
            boolean pause = title != null && title.startsWith("Pause");
            Alarms.schedule(MainActivity.this, "timer-end", end,
                    pause ? "Pause vorbei" : "Fokus-Runde geschafft",
                    pause ? "Bereit für die nächste Runde?" : "Erledigt? Kurz in der App antworten, dann 5 Minuten Pause.", false);
        }

        @JavascriptInterface
        public void stopTimer() {
            stopService(new Intent(MainActivity.this, TimerService.class));
            Alarms.cancel(MainActivity.this, "timer-end");
        }

        @JavascriptInterface
        public void schedule(String id, double at, String title, String text, boolean daily) {
            Alarms.schedule(MainActivity.this, id, (long) at, title, text, daily);
        }

        @JavascriptInterface
        public void cancel(String id) {
            Alarms.cancel(MainActivity.this, id);
        }

        @JavascriptInterface
        public void vibrate(String csv) {
            try {
                String[] p = csv.split(",");
                long[] w = new long[p.length + 1];
                for (int k = 0; k < p.length; k++) w[k + 1] = Long.parseLong(p[k].trim());
                Native.vibrate(MainActivity.this, w);
            } catch (Exception ignored) { }
        }

        @JavascriptInterface
        public void widget(String title, String step) {
            FocusWidget.save(MainActivity.this, title, step);
        }

        @JavascriptInterface
        public void requestNotifications() {
            if (Build.VERSION.SDK_INT >= 33
                    && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                runOnUiThread(() -> requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, REQ_NOTIF));
            }
        }

        @JavascriptInterface
        public void listen() {
            runOnUiThread(() -> {
                Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                        .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                        .putExtra(RecognizerIntent.EXTRA_LANGUAGE, "de-DE")
                        .putExtra(RecognizerIntent.EXTRA_PROMPT, "Was geht dir durch den Kopf?");
                try { startActivityForResult(i, REQ_SPEECH); }
                catch (ActivityNotFoundException e) { js("ffToast", "Keine Spracherkennung auf dem Gerät gefunden"); }
            });
        }

        @JavascriptInterface
        public void saveFile(String name, String content) {
            runOnUiThread(() -> {
                pendingSave = content;
                Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT)
                        .addCategory(Intent.CATEGORY_OPENABLE)
                        .setType("application/json")
                        .putExtra(Intent.EXTRA_TITLE, name);
                try { startActivityForResult(i, REQ_SAVE); }
                catch (ActivityNotFoundException e) { js("ffToast", "Speichern ging nicht"); }
            });
        }

        @JavascriptInterface
        public void setTheme(String t) {
            theme = t == null ? "auto" : t;
            runOnUiThread(MainActivity.this::applyBars);
        }

        @JavascriptInterface
        public void setWarn(boolean on) {
            warn = on;
        }

        /**
         * HTTP-Anfrage an Todoist (nur api.todoist.com). Antwort kommt asynchron
         * über window.ffHttp(id, status, text) zurück. Status 0 = kein Netz.
         */
        @JavascriptInterface
        public void http(String id, String method, String url, String token, String body) {
            new Thread(() -> {
                int status = 0;
                String text = "";
                HttpURLConnection c = null;
                try {
                    if (url == null || !url.startsWith("https://api.todoist.com/")) throw new IllegalArgumentException("host");
                    c = (HttpURLConnection) new URL(url).openConnection();
                    c.setConnectTimeout(15000);
                    c.setReadTimeout(20000);
                    c.setRequestMethod("POST".equals(method) ? "POST" : "GET");
                    if (token != null && !token.isEmpty()) c.setRequestProperty("Authorization", "Bearer " + token);
                    if ("POST".equals(method)) {
                        c.setDoOutput(true);
                        c.setRequestProperty("Content-Type", "application/json");
                        byte[] b = (body == null ? "" : body).getBytes(StandardCharsets.UTF_8);
                        try (OutputStream os = c.getOutputStream()) { os.write(b); }
                    }
                    status = c.getResponseCode();
                    InputStream in = status >= 400 ? c.getErrorStream() : c.getInputStream();
                    if (in != null) {
                        try (InputStream is = in) {
                            ByteArrayOutputStream bo = new ByteArrayOutputStream();
                            byte[] buf = new byte[8192];
                            int n;
                            while ((n = is.read(buf)) > 0) bo.write(buf, 0, n);
                            text = bo.toString("UTF-8");
                        }
                    }
                } catch (Exception e) {
                    status = 0;
                } finally {
                    if (c != null) c.disconnect();
                }
                final String call = "window.ffHttp&&ffHttp(" + JSONObject.quote(id) + "," + status + "," + JSONObject.quote(text) + ")";
                runOnUiThread(() -> web.evaluateJavascript(call, null));
            }).start();
        }
    }
}
