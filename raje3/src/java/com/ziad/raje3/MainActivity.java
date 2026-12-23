package com.ziad.raje3;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

public class MainActivity extends Activity {
    /* v17: the plan file lives on his GitHub Pages site. The app reads it,
       keeps the last copy it managed to read, and shows that copy offline. */
    private static final String SCHED_URL = "https://waladsaa-dotcom.github.io/system/raje3/schedule.json";
    private WebView wv;
    private int insTop = 0, insBot = 0, insLeft = 0, insRight = 0;

    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        setupEdgeToEdge();
        wv = new WebView(this);
        wv.setBackgroundColor(Color.parseColor("#FBF6EA"));
        WebSettings s = wv.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setAllowFileAccess(true);
        s.setTextZoom(100);
        s.setSupportZoom(false);
        s.setBuiltInZoomControls(false);
        s.setDisplayZoomControls(false);
        wv.setOverScrollMode(View.OVER_SCROLL_NEVER);
        wv.addJavascriptInterface(new Bridge(), "Raje3");
        wv.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageFinished(WebView view, String url) {
                try {
                    super.onPageFinished(view, url);
                } catch (Throwable ignored) {
                }
                /* v14: the page may not have defined setInsets yet when the
                   window insets arrive, so push them again once the page is
                   ready, and once more shortly after. */
                pushInsets();
                try {
                    new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
                        public void run() {
                            try {
                                pushInsets();
                            } catch (Throwable ignored) {
                            }
                        }
                    }, 250);
                } catch (Throwable ignored) {
                }
            }
        });
        wv.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
            @Override
            public WindowInsets onApplyWindowInsets(View v, WindowInsets ins) {
                try {
                    int t = ins.getSystemWindowInsetTop();
                    int b = ins.getSystemWindowInsetBottom();
                    int l = ins.getSystemWindowInsetLeft();
                    int r = ins.getSystemWindowInsetRight();
                    /* fallback: if the window reports no inset, use the system's
                       own bar heights so the content still clears the bars. */
                    if (t <= 0) t = dimenPx("status_bar_height");
                    if (b <= 0) b = dimenPx("navigation_bar_height");
                    setInsetsPx(t, b, l, r);
                } catch (Throwable ignored) {
                    try {
                        setInsetsPx(dimenPx("status_bar_height"), dimenPx("navigation_bar_height"), 0, 0);
                    } catch (Throwable ignored2) {
                    }
                }
                return ins;
            }
        });
        setContentView(wv);
        wv.requestApplyInsets();
        /* belt and braces: seed the safe-area numbers from the system's own
           bar heights, so the page never ends up with zero padding even if
           the inset callback is slow or never fires. */
        try {
            setInsetsPx(dimenPx("status_bar_height"), dimenPx("navigation_bar_height"), 0, 0);
        } catch (Throwable ignored) {
        }
        String go = getIntent() != null ? getIntent().getStringExtra("go") : null;
        wv.loadUrl("today".equals(go) ? "file:///android_asset/index.html?v=today" : "file:///android_asset/index.html");

        Notifier.ensureChannel(this);
        Notifier.schedule(this);
        askNotifications();
        /* v26: the widget is gone. Clear the shape/length it left behind so an
           old install carries nothing stale forward. */
        try {
            getSharedPreferences("raje3", MODE_PRIVATE).edit()
                    .remove("wDesign").remove("wOrient").remove("chal").apply();
        } catch (Throwable ignored) {
        }
    }

    /* Edge-to-edge, written only against APIs that exist on minSdk 21.
       Everything is best-effort: if any step is unsupported or throws, the app
       keeps running with ordinary system bars instead of crashing. */
    private void setupEdgeToEdge() {
        try {
            Window w = getWindow();
            w.setBackgroundDrawable(new ColorDrawable(0xFFFBF6EA));
            if (Build.VERSION.SDK_INT >= 21) {
                w.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
                /* v13: paint the bars with the app's own colours instead of
                   leaving them transparent. A transparent bar lets the ROM draw
                   its own dark scrim over it (the dark strip on top, the black
                   band under the green bar). Opaque colours cannot be scrimmed,
                   so the cream reaches the top edge and the green reaches the
                   bottom edge on every device. */
                w.setStatusBarColor(0xFFFBF6EA);
                w.setNavigationBarColor(0xFF1E4A3C);
            }
            if (Build.VERSION.SDK_INT >= 28) {
                WindowManager.LayoutParams lp = w.getAttributes();
                lp.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
                w.setAttributes(lp);
            }
            int fl = View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                   | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                   | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION;
            if (Build.VERSION.SDK_INT >= 23) fl |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
            w.getDecorView().setSystemUiVisibility(fl);
        } catch (Throwable ignored) {
        }
    }

    /* Store the safe-area insets in dp and hand them to the page. */
    private void setInsetsPx(int t, int b, int l, int r) {
        final float density = getResources().getDisplayMetrics().density;
        insTop = Math.round(t / density);
        insBot = Math.round(b / density);
        insLeft = Math.round(l / density);
        insRight = Math.round(r / density);
        pushInsets();
    }

    private void pushInsets() {
        final String js = "window.setInsets&&setInsets(" + insTop + "," + insBot + "," + insLeft + "," + insRight + ")";
        if (wv == null) return;
        wv.post(new Runnable() {
            public void run() {
                try {
                    if (wv != null) wv.evaluateJavascript(js, null);
                } catch (Throwable ignored) {
                }
            }
        });
    }

    private int dimenPx(String name) {
        try {
            int id = getResources().getIdentifier(name, "dimen", "android");
            if (id > 0) return getResources().getDimensionPixelSize(id);
        } catch (Throwable ignored) {
        }
        return 0;
    }

    private void askNotifications() {
        if (Build.VERSION.SDK_INT >= 33) {
            if (checkSelfPermission("android.permission.POST_NOTIFICATIONS") != PackageManager.PERMISSION_GRANTED) {
                try {
                    requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 10);
                } catch (Throwable ignored) {
                }
            }
        }
    }

    /* v23: once he answers the notification question, put the alarm back so a
       fresh install starts reminding him straight away. */
    @Override
    public void onRequestPermissionsResult(int code, String[] perms, int[] res) {
        super.onRequestPermissionsResult(code, perms, res);
        try {
            Notifier.schedule(this);
        } catch (Throwable ignored) {
        }
    }

    /* hand a freshly downloaded plan to the page */
    private void pushSchedule(final String json, final long ts) {
        if (wv == null) return;
        final String js;
        try {
            js = "window.onSchedule&&onSchedule(" + org.json.JSONObject.quote(json) + "," + ts + ")";
        } catch (Throwable t) {
            return;
        }
        wv.post(new Runnable() {
            public void run() {
                try {
                    if (wv != null) wv.evaluateJavascript(js, null);
                } catch (Throwable ignored) {
                }
            }
        });
    }

    private static String httpGet(String url) throws Exception {
        java.net.HttpURLConnection c = null;
        java.io.InputStream in = null;
        try {
            c = (java.net.HttpURLConnection) new java.net.URL(url).openConnection();
            c.setConnectTimeout(8000);
            c.setReadTimeout(10000);
            c.setInstanceFollowRedirects(true);
            c.setUseCaches(false);                     /* v22: never answer from the HTTP cache */
            c.setRequestProperty("Accept", "application/json");
            c.setRequestProperty("Cache-Control", "no-cache, no-store, max-age=0");
            c.setRequestProperty("Pragma", "no-cache");
            if (c.getResponseCode() != 200) return null;
            in = c.getInputStream();
            java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream();
            byte[] buf = new byte[4096];
            int n, total = 0;
            while ((n = in.read(buf)) > 0) {
                total += n;
                if (total > 512 * 1024) break;
                bo.write(buf, 0, n);
            }
            return new String(bo.toByteArray(), "UTF-8");
        } finally {
            try { if (in != null) in.close(); } catch (Throwable ignored) {}
            try { if (c != null) c.disconnect(); } catch (Throwable ignored) {}
        }
    }

    public class Bridge {
        private SharedPreferences sp() {
            return getSharedPreferences("raje3", MODE_PRIVATE);
        }

        private Context ctx() {
            return MainActivity.this;
        }

        @JavascriptInterface
        public String insets() {
            return insTop + "," + insBot + "," + insLeft + "," + insRight;
        }

        @JavascriptInterface
        public String load() {
            return sp().getString("data", "");
        }

        @JavascriptInterface
        public void save(String json) {
            sp().edit().putString("data", json).apply();
        }

        /* ---- v17: the schedule file ---- */

        @JavascriptInterface
        public String schedCache() {
            return sp().getString("sched", "");
        }

        @JavascriptInterface
        public long schedAt() {
            return sp().getLong("schedAt", 0L);
        }

        /* v18: the lessons he ticked off. Its own key, so a new schedule
           file never touches them and his lesson data stays as it was. */
        @JavascriptInterface
        public String planDone() {
            return sp().getString("planDone", "");
        }

        @JavascriptInterface
        public void planDoneSave(String json) {
            sp().edit().putString("planDone", json == null ? "" : json).apply();
        }

        /* ---- v23: the daily reminder ---- */

        /* Runs off the UI thread. On any failure it returns quietly and the
           cached copy stays, so a missing file or no internet never breaks
           the schedule page. */
        @JavascriptInterface
        public void schedRefresh() {
            try {
                new Thread(new Runnable() {
                    public void run() {
                        String body = null;
                        try {
                            body = httpGet(SCHED_URL);
                        } catch (Throwable ignored) {
                        }
                        if (body == null || body.length() < 20) return;
                        try {
                            new org.json.JSONObject(body).getJSONArray("days");
                        } catch (Throwable bad) {
                            return;               /* not a schedule file: keep the old copy */
                        }
                        final String ok = body;
                        final long ts = System.currentTimeMillis();
                        try {
                            sp().edit().putString("sched", ok).putLong("schedAt", ts).apply();
                        } catch (Throwable ignored) {
                        }
                        pushSchedule(ok, ts);
                                }
                }).start();
            } catch (Throwable ignored) {
            }
        }
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        if (intent != null && "today".equals(intent.getStringExtra("go")) && wv != null) {
            wv.loadUrl("file:///android_asset/index.html?v=today");
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        Notifier.schedule(this);
        Notifier.ensureChannel(this);
        /* v22: re-read the schedule file every time he comes back to the app,
           so a file published while the app was in the background shows up. */
        if (wv != null) {
            wv.post(new Runnable() {
                public void run() {
                    try {
                        wv.evaluateJavascript("window.schedResume&&schedResume()", null);
                    } catch (Throwable ignored) {
                    }
                }
            });
        }
    }

    @Override
    public void onBackPressed() {
        if (wv != null && wv.canGoBack()) {
            wv.goBack();
        } else {
            super.onBackPressed();
        }
    }
}
