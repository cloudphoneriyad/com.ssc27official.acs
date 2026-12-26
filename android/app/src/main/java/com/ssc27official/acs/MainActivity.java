package com.ssc27official.acs;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Message;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.webkit.CookieManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.widget.Toast;

import org.json.JSONObject;

import androidx.webkit.WebViewAssetLoader;

import java.io.ByteArrayInputStream;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Collections;

/**
 * Main activity based on the simple WebView lifecycle used by the earlier
 * stable build. System bars are handled by padding the WebView itself; no
 * extra root-container hierarchy or asynchronous WebView startup is used.
 */
public class MainActivity extends Activity {
    private static final String APP_ID = "com.ssc27official.acs";
    private static final String APP_BASE_URL = "https://" + APP_ID + "/";
    private static final int APP_BACKGROUND = Color.rgb(17, 19, 25);
    private static final int APP_LIGHT_BACKGROUND = Color.rgb(251, 247, 240);
    private static final int IMPORT_CONTENT_REQUEST = 4182;

    private WebView webView;
    private boolean playerOpen = false;
    private String currentPage = "home";
    private View customView;
    private WebChromeClient.CustomViewCallback customViewCallback;
    private int previousSystemUiVisibility;
    private boolean currentDarkTheme = true;
    private ContentUpdateManager contentUpdateManager;
    private WebViewAssetLoader assetLoader;
    private long lastPreviewTapAt = 0L;
    private int previewTapCount = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        contentUpdateManager = new ContentUpdateManager(this);
        contentUpdateManager.beginLaunch();
        assetLoader = new WebViewAssetLoader.Builder()
                .setDomain(APP_ID)
                .addPathHandler("/", new ContentPathHandler())
                .build();
        configureSystemBars();
        createAndLoadWebView();
    }

    private void configureSystemBars() {
        Window window = getWindow();
        window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            // Draw behind transparent system bars, then inset the WebView content.
            window.setDecorFitsSystemWindows(false);
            window.setStatusBarColor(Color.TRANSPARENT);
            window.setNavigationBarColor(Color.TRANSPARENT);
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.setNavigationBarContrastEnforced(false);
            window.setStatusBarContrastEnforced(false);
        }
        applyNativeTheme(true);
    }

    @SuppressLint({"SetJavaScriptEnabled", "JavascriptInterface"})
    private void createAndLoadWebView() {
        webView = new WebView(this);
        webView.setBackgroundColor(APP_BACKGROUND);
        webView.setOverScrollMode(View.OVER_SCROLL_NEVER);
        webView.setScrollBarStyle(View.SCROLLBARS_INSIDE_OVERLAY);
        setContentView(webView);
        applySystemBarInsets();

        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setDatabaseEnabled(true);
        settings.setMediaPlaybackRequiresUserGesture(false);
        settings.setLoadsImagesAutomatically(true);
        settings.setJavaScriptCanOpenWindowsAutomatically(true);
        settings.setSupportMultipleWindows(true);
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(false);
        settings.setTextZoom(100);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            settings.setSafeBrowsingEnabled(true);
        }

        CookieManager cookies = CookieManager.getInstance();
        cookies.setAcceptCookie(true);
        cookies.setAcceptThirdPartyCookies(webView, true);

        webView.addJavascriptInterface(new NativeBridge(), "SSC27Android");
        webView.setWebViewClient(new LibraryWebViewClient());
        webView.setWebChromeClient(new LibraryChromeClient());

        try {
            String html = contentUpdateManager.readIndexHtml();
            // Keep the stable synthetic HTTPS origin required by YouTube's embedded player.
            webView.loadDataWithBaseURL(APP_BASE_URL, html, "text/html", "UTF-8", APP_BASE_URL);
            // Content checks run in the background after the last working library is displayed.
            checkForContentUpdates(true);
        } catch (IOException exception) {
            Toast.makeText(this, "Could not load the class library.", Toast.LENGTH_LONG).show();
            android.util.Log.e("ACSContentUpdater", "Bundled or active HTML could not be opened", exception);
        }
    }

    private void checkForContentUpdates(boolean notifyWhenReady) {
        if (contentUpdateManager == null) return;
        emitUpdateStatus("checking", "Checking the " + BuildConfig.CONTENT_CHANNEL + " content channel.");
        contentUpdateManager.checkForUpdates(BuildConfig.CONTENT_CHANNEL, new ContentUpdateManager.UpdateListener() {
            @Override public void onUpdateStaged(String version) {
                if (version == null || isFinishing()) return;
                String message = "Content " + version + " has been downloaded and verified. Restart to try it.";
                emitUpdateStatus("ready", message);
                if (notifyWhenReady) runOnUiThread(() -> Toast.makeText(MainActivity.this,
                        "Content update " + version + " is ready. Restart to apply it.", Toast.LENGTH_LONG).show());
            }
            @Override public void onNoUpdate() {
                emitUpdateStatus("current", "Content " + contentUpdateManager.getActiveVersion() + " is the latest available version on this channel.");
            }
            @Override public void onError(String message) {
                android.util.Log.w("ACSContentUpdater", message);
                emitUpdateStatus("error", "The current library is safe. " + (message == null ? "Try again later." : message));
            }
        });
    }

    private void emitUpdateStatus(String status, String detail) {
        runOnUiThread(() -> {
            if (webView == null || isFinishing()) return;
            String js = "window.acsUpdateStatus&&window.acsUpdateStatus("
                    + JSONObject.quote(status) + "," + JSONObject.quote(detail == null ? "" : detail) + ");";
            webView.evaluateJavascript(js, null);
        });
    }

    /**
     * Android 11+ enforces edge-to-edge for this target SDK. Padding the WebView
     * itself keeps fixed HTML headers/footers inside the usable screen area,
     * without a second FrameLayout and manual margin calculations.
     */
    private void applySystemBarInsets() {
        if (webView == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return;
        webView.setOnApplyWindowInsetsListener((view, insets) -> {
            int types = WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout();
            android.graphics.Insets bars = insets.getInsets(types);
            android.graphics.Insets ime = insets.getInsets(WindowInsets.Type.ime());
            view.setPadding(bars.left, bars.top, bars.right, Math.max(bars.bottom, ime.bottom));
            return insets;
        });
        webView.requestApplyInsets();
    }

    private void applyNativeTheme(boolean dark) {
        applyNativeTheme(dark, dark ? APP_BACKGROUND : APP_LIGHT_BACKGROUND);
    }

    private void applyNativeTheme(boolean dark, String cssBackground) {
        int fallback = dark ? APP_BACKGROUND : APP_LIGHT_BACKGROUND;
        int color = fallback;
        if (cssBackground != null && cssBackground.matches("#[0-9A-Fa-f]{6}")) {
            try { color = Color.parseColor(cssBackground); } catch (IllegalArgumentException ignored) { }
        }
        applyNativeTheme(dark, color);
    }

    private void applyNativeTheme(boolean dark, int barBackground) {
        currentDarkTheme = dark;
        Window window = getWindow();
        View decor = window.getDecorView();
        decor.setBackgroundColor(barBackground);
        if (webView != null) webView.setBackgroundColor(barBackground);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            window.setStatusBarColor(Color.TRANSPARENT);
            window.setNavigationBarColor(Color.TRANSPARENT);
            WindowInsetsController controller = window.getInsetsController();
            if (controller != null) {
                int appearance = dark ? 0 : WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                        | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
                controller.setSystemBarsAppearance(appearance,
                        WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                                | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS);
            }
        } else {
            window.setStatusBarColor(barBackground);
            // Android 7.x cannot request dark navigation icons; keep that bar dark.
            window.setNavigationBarColor(Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                    ? barBackground : APP_BACKGROUND);
            int visibility = dark ? 0 : View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
            if (!dark && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                visibility |= View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
            }
            decor.setSystemUiVisibility(visibility);
        }
    }


    private boolean isAppOrigin(Uri uri) {
        return uri != null && "https".equalsIgnoreCase(uri.getScheme())
                && APP_ID.equalsIgnoreCase(uri.getHost());
    }


    private boolean isEmbeddedMediaHost(Uri uri) {
        if (uri == null || uri.getHost() == null) return false;
        String host = uri.getHost().toLowerCase(Locale.ROOT);
        return host.equals("iframe.mediadelivery.net")
                || host.equals("player.mediadelivery.net")
                || host.equals("youtube.com")
                || host.endsWith(".youtube.com")
                || host.equals("youtube-nocookie.com")
                || host.endsWith(".youtube-nocookie.com");
    }

    private void openExternal(Uri uri) {
        if (uri == null) return;
        String scheme = uri.getScheme();
        if (!"https".equalsIgnoreCase(scheme) && !"http".equalsIgnoreCase(scheme)) return;
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, uri));
        } catch (ActivityNotFoundException exception) {
            Toast.makeText(this, "No browser can open this link.", Toast.LENGTH_SHORT).show();
        }
    }

    private int systemColorId(String resourceName) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return 0;
        return getResources().getIdentifier(resourceName, "color", "android");
    }

    private void putSystemRole(JSONObject target, String role, String resourceName) throws Exception {
        int id = systemColorId(resourceName);
        if (id == 0) throw new IllegalStateException("Android system color is unavailable: " + resourceName);
        int value = getResources().getColor(id);
        target.put(role, String.format(Locale.ROOT, "#%06X", value & 0x00FFFFFF));
    }

    private final class NativeBridge {
        @JavascriptInterface
        public void playerState(boolean open) {
            runOnUiThread(() -> playerOpen = open);
        }

        @JavascriptInterface
        public void pageState(String page) {
            if (page == null) return;
            runOnUiThread(() -> {
                if ("home".equals(page) || "course".equals(page) || "subject".equals(page)) {
                    currentPage = page;
                }
            });
        }

        @JavascriptInterface
        public void themeState(boolean dark, String backgroundColor) {
            runOnUiThread(() -> applyNativeTheme(dark, backgroundColor));
        }

        @JavascriptInterface
        public boolean supportsDynamicColors() {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return false;
            return systemColorId("system_accent1_600") != 0 && systemColorId("system_neutral1_10") != 0;
        }

        /** Returns Android 12+ wallpaper-derived tonal roles for the web theme. */
        @JavascriptInterface
        public String dynamicColors(boolean dark) {
            if (!supportsDynamicColors()) return "";
            try {
                JSONObject colors = new JSONObject();
                putSystemRole(colors, "primary", "system_accent1_" + (dark ? "200" : "600"));
                putSystemRole(colors, "on-primary", "system_accent1_" + (dark ? "800" : "0"));
                putSystemRole(colors, "primary-container", "system_accent1_" + (dark ? "800" : "100"));
                putSystemRole(colors, "on-primary-container", "system_accent1_" + (dark ? "100" : "900"));
                putSystemRole(colors, "secondary", "system_accent2_" + (dark ? "200" : "600"));
                putSystemRole(colors, "on-secondary", "system_accent2_" + (dark ? "800" : "0"));
                putSystemRole(colors, "secondary-container", "system_accent2_" + (dark ? "800" : "100"));
                putSystemRole(colors, "on-secondary-container", "system_accent2_" + (dark ? "100" : "900"));
                putSystemRole(colors, "tertiary", "system_accent3_" + (dark ? "200" : "600"));
                putSystemRole(colors, "on-tertiary", "system_accent3_" + (dark ? "800" : "0"));
                putSystemRole(colors, "tertiary-container", "system_accent3_" + (dark ? "800" : "100"));
                putSystemRole(colors, "on-tertiary-container", "system_accent3_" + (dark ? "100" : "900"));
                putSystemRole(colors, "bg", "system_neutral1_" + (dark ? "900" : "10"));
                putSystemRole(colors, "bg-grad", "system_neutral1_" + (dark ? "800" : "50"));
                putSystemRole(colors, "surface", "system_neutral1_" + (dark ? "900" : "10"));
                putSystemRole(colors, "surface-low", "system_neutral1_" + (dark ? "900" : "50"));
                putSystemRole(colors, "surface-container", "system_neutral1_" + (dark ? "800" : "100"));
                putSystemRole(colors, "surface-high", "system_neutral1_" + (dark ? "700" : "200"));
                putSystemRole(colors, "surface-highest", "system_neutral1_" + (dark ? "600" : "300"));
                putSystemRole(colors, "text", "system_neutral1_" + (dark ? "100" : "900"));
                putSystemRole(colors, "muted", "system_neutral2_" + (dark ? "200" : "700"));
                putSystemRole(colors, "subtle", "system_neutral2_" + (dark ? "300" : "600"));
                putSystemRole(colors, "outline", "system_neutral2_" + (dark ? "400" : "500"));
                return colors.toString();
            } catch (Exception exception) {
                android.util.Log.w("ACSTheme", "Could not resolve Android dynamic color roles", exception);
                return "";
            }
        }

        @JavascriptInterface
        public boolean isPreviewBuild() {
            return BuildConfig.DEBUG;
        }

        @JavascriptInterface
        public String getUpdateInfo() {
            try {
                JSONObject info = new JSONObject();
                info.put("channel", BuildConfig.CONTENT_CHANNEL);
                info.put("activeVersion", contentUpdateManager == null ? "1.2.0" : contentUpdateManager.getActiveVersion());
                info.put("pendingVersion", contentUpdateManager == null ? "" : contentUpdateManager.getPendingVersion());
                info.put("appVersion", BuildConfig.VERSION_NAME);
                info.put("preview", BuildConfig.DEBUG);
                return info.toString();
            } catch (Exception exception) {
                return "{}";
            }
        }

        @JavascriptInterface
        public void checkForUpdates() {
            runOnUiThread(() -> checkForContentUpdates(false));
        }

        @JavascriptInterface
        public void restartWithStagedContent() {
            runOnUiThread(() -> {
                if (contentUpdateManager != null && contentUpdateManager.hasPendingUpdate()) {
                    Toast.makeText(MainActivity.this, "Opening the staged class library…", Toast.LENGTH_SHORT).show();
                    recreate();
                } else {
                    Toast.makeText(MainActivity.this, "No staged content update is waiting.", Toast.LENGTH_SHORT).show();
                }
            });
        }

        @JavascriptInterface
        public void importContentPackage() {
            if (!BuildConfig.DEBUG) return;
            runOnUiThread(MainActivity.this::openContentImporter);
        }

        @JavascriptInterface
        public void contentLoaded() {
            if (contentUpdateManager != null) contentUpdateManager.markContentLoaded();
        }

        @JavascriptInterface
        public void previewTap() {
            if (!BuildConfig.DEBUG) return;
            runOnUiThread(() -> {
                long now = SystemClock.uptimeMillis();
                if (now - lastPreviewTapAt > 2200L) previewTapCount = 0;
                lastPreviewTapAt = now;
                previewTapCount++;
                if (previewTapCount >= 7) {
                    previewTapCount = 0;
                    openContentImporter();
                }
            });
        }
    }

    private final class ContentPathHandler implements WebViewAssetLoader.PathHandler {
        @Override
        public WebResourceResponse handle(String path) {
            try {
                InputStream stream = contentUpdateManager.openResource(path);
                if (stream == null) {
                    return new WebResourceResponse("text/plain", "UTF-8", 404, "Not Found",
                            Collections.emptyMap(), new ByteArrayInputStream(new byte[0]));
                }
                return new WebResourceResponse(ContentUpdateManager.mimeTypeForPath(path), "UTF-8", stream);
            } catch (IOException exception) {
                return new WebResourceResponse("text/plain", "UTF-8", 404, "Not Found",
                        Collections.emptyMap(), new ByteArrayInputStream(new byte[0]));
            }
        }
    }

    private void openContentImporter() {
        if (!BuildConfig.DEBUG) return;
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("application/zip");
        try {
            startActivityForResult(intent, IMPORT_CONTENT_REQUEST);
        } catch (ActivityNotFoundException exception) {
            Toast.makeText(this, "No file picker is available on this device.", Toast.LENGTH_LONG).show();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != IMPORT_CONTENT_REQUEST || resultCode != RESULT_OK || data == null || data.getData() == null) return;
        Uri selected = data.getData();
        new Thread(() -> {
            try (InputStream input = getContentResolver().openInputStream(selected)) {
                if (input == null) throw new IOException("Selected file could not be opened");
                String version = contentUpdateManager.importPreviewPackage(input);
                runOnUiThread(() -> {
                    Toast.makeText(MainActivity.this,
                            "Preview " + version + " imported. Restarting into preview…", Toast.LENGTH_LONG).show();
                    webView.postDelayed(MainActivity.this::recreate, 700L);
                });
            } catch (Exception exception) {
                android.util.Log.e("ACSContentUpdater", "Preview import failed", exception);
                runOnUiThread(() -> Toast.makeText(MainActivity.this,
                        "Import failed: " + exception.getMessage(), Toast.LENGTH_LONG).show());
            }
        }, "acs-preview-import").start();
    }

    private final class LibraryWebViewClient extends WebViewClient {

        @Override
        public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
            Uri uri = request.getUrl();
            // Embedded media iframes stay in WebView; normal top-level links open externally.
            if (!request.isForMainFrame() || isAppOrigin(uri) || isEmbeddedMediaHost(uri)) return false;
            String scheme = uri.getScheme();
            if ("https".equalsIgnoreCase(scheme) || "http".equalsIgnoreCase(scheme)) openExternal(uri);
            return true;
        }

        @Override
        public boolean shouldOverrideUrlLoading(WebView view, String url) {
            Uri uri = Uri.parse(url);
            if (isAppOrigin(uri) || isEmbeddedMediaHost(uri)) return false;
            String scheme = uri.getScheme();
            if ("https".equalsIgnoreCase(scheme) || "http".equalsIgnoreCase(scheme)) openExternal(uri);
            return true;
        }

        @Override
        public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
            Uri uri = request.getUrl();
            if (isAppOrigin(uri)) return assetLoader.shouldInterceptRequest(uri);
            return super.shouldInterceptRequest(view, request);
        }

        @Override
        public WebResourceResponse shouldInterceptRequest(WebView view, String url) {
            Uri uri = Uri.parse(url);
            if (isAppOrigin(uri)) return assetLoader.shouldInterceptRequest(uri);
            return super.shouldInterceptRequest(view, url);
        }

        @Override
        public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
            super.onReceivedError(view, request, error);
            if (request.isForMainFrame()) {
                Toast.makeText(MainActivity.this,
                        "Connection issue. Check your internet and try again.", Toast.LENGTH_LONG).show();
            }
        }
    }

    private final class LibraryChromeClient extends WebChromeClient {
        @Override
        public boolean onCreateWindow(WebView view, boolean isDialog, boolean isUserGesture, Message resultMsg) {
            if (!isUserGesture) return false;
            WebView popup = new WebView(MainActivity.this);
            popup.setWebViewClient(new WebViewClient() {
                @Override
                public boolean shouldOverrideUrlLoading(WebView popupView, WebResourceRequest request) {
                    if (request.isForMainFrame()) openExternal(request.getUrl());
                    popupView.post(popupView::destroy);
                    return true;
                }

                @Override
                public boolean shouldOverrideUrlLoading(WebView popupView, String url) {
                    openExternal(Uri.parse(url));
                    popupView.post(popupView::destroy);
                    return true;
                }
            });
            WebView.WebViewTransport transport = (WebView.WebViewTransport) resultMsg.obj;
            transport.setWebView(popup);
            resultMsg.sendToTarget();
            return true;
        }

        @Override
        public void onShowCustomView(View view, CustomViewCallback callback) {
            if (customView != null) {
                callback.onCustomViewHidden();
                return;
            }
            customView = view;
            customViewCallback = callback;
            previousSystemUiVisibility = getWindow().getDecorView().getSystemUiVisibility();
            FrameLayout decor = (FrameLayout) getWindow().getDecorView();
            decor.addView(customView, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            webView.setVisibility(View.GONE);
            getWindow().getDecorView().setSystemUiVisibility(
                    View.SYSTEM_UI_FLAG_FULLSCREEN
                            | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                            | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                            | View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
        }

        @Override
        public void onHideCustomView() {
            hideCustomView();
        }
    }

    private void hideCustomView() {
        if (customView == null) return;
        FrameLayout decor = (FrameLayout) getWindow().getDecorView();
        decor.removeView(customView);
        customView = null;
        if (webView != null) webView.setVisibility(View.VISIBLE);
        if (customViewCallback != null) {
            customViewCallback.onCustomViewHidden();
            customViewCallback = null;
        }
        applyNativeTheme(currentDarkTheme);
        applySystemBarInsets();
    }

    @Override
    public void onBackPressed() {
        if (customView != null) {
            hideCustomView();
            return;
        }
        if (playerOpen) {
            if (webView != null) webView.evaluateJavascript("if (window.closePlayer) window.closePlayer();", null);
            playerOpen = false;
            return;
        }
        if ("subject".equals(currentPage)) {
            if (webView != null) webView.evaluateJavascript("window.ssc27GoBack && window.ssc27GoBack();", null);
            currentPage = "course";
            return;
        }
        if ("course".equals(currentPage)) {
            if (webView != null) webView.evaluateJavascript("window.ssc27GoBack && window.ssc27GoBack();", null);
            currentPage = "home";
            return;
        }
        super.onBackPressed();
    }

    @Override
    protected void onPause() {
        if (webView != null) webView.onPause();
        super.onPause();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (webView != null) webView.onResume();
    }

    @Override
    protected void onDestroy() {
        if (webView != null) {
            webView.stopLoading();
            webView.removeJavascriptInterface("SSC27Android");
            webView.loadUrl("about:blank");
            webView.destroy();
            webView = null;
        }
        super.onDestroy();
    }
}
