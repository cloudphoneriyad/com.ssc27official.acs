package com.ssc27official.acs;

import android.content.Context;
import android.util.Log;
import android.util.Base64;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.KeyFactory;
import java.security.MessageDigest;
import java.security.Signature;
import java.security.spec.X509EncodedKeySpec;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * Downloads signed HTML content packages from the project's public GitHub repo.
 * Native APK code is never updated by this class. Content is staged privately and
 * activated only at the next app launch; an unsuccessful trial is rolled back.
 */
public final class ContentUpdateManager {
    private static final String TAG = "ACSContentUpdater";
    private static final String OWNER = "cloudphoneriyad";
    private static final String REPO = "com.ssc27official.acs";
    private static final String BUNDLED_VERSION = "1.2.0";
    private static final long MAX_PACKAGE_BYTES = 40L * 1024L * 1024L;
    private static final long MAX_UNZIPPED_BYTES = 60L * 1024L * 1024L;
    private static final int MAX_ENTRIES = 512;
    private static final int MAX_ENTRY_BYTES = 16 * 1024 * 1024;

    public interface UpdateListener {
        void onUpdateStaged(String version);
        void onNoUpdate();
        void onError(String message);
    }

    private final Context context;
    private final File rootDir;
    private final File versionsDir;
    private final ExecutorService executor = Executors.newSingleThreadExecutor(r -> {
        Thread thread = new Thread(r, "acs-content-updater");
        thread.setDaemon(true);
        return thread;
    });

    public ContentUpdateManager(Context context) {
        this.context = context.getApplicationContext();
        this.rootDir = new File(this.context.getFilesDir(), "content");
        this.versionsDir = new File(rootDir, "versions");
        if (!versionsDir.exists()) versionsDir.mkdirs();
    }

    /** Reconciles a previous trial and activates a staged package for this launch. */
    public synchronized String beginLaunch() {
        String trial = readMarker("trial-version");
        if (trial != null) {
            String success = readMarker("last-success-version");
            boolean loaded = trial.equals(success);
            if (!loaded) {
                String previous = readMarker("previous-version");
                writeMarker("active-version", previous);
                deleteMarker("previous-version");
                Log.w(TAG, "Trial content did not confirm successful load; rolled back to " + previous);
            } else {
                cleanupOldVersions();
            }
            deleteMarker("trial-version");
            deleteMarker("last-success-version");
        }

        String pending = readMarker("pending-version");
        if (pending != null) {
            File pendingIndex = isValidVersion(pending) ? new File(new File(versionsDir, pending), "index.html") : null;
            if (pendingIndex != null && pendingIndex.isFile()) {
                String previous = readMarker("active-version");
                writeMarker("previous-version", previous);
                writeMarker("active-version", pending);
                writeMarker("trial-version", pending);
                deleteMarker("last-success-version");
                deleteMarker("pending-version");
                Log.i(TAG, "Activated staged content for trial: " + pending);
            } else {
                deleteMarker("pending-version");
                Log.w(TAG, "Discarded incomplete pending content marker");
            }
        }
        String active = readMarker("active-version");
        return isValidVersion(active) ? active : BUNDLED_VERSION;
    }

    public synchronized String getActiveVersion() {
        String active = readMarker("active-version");
        return isValidVersion(active) ? active : BUNDLED_VERSION;
    }

    public synchronized String getPendingVersion() {
        String pending = readMarker("pending-version");
        return isValidVersion(pending) ? pending : "";
    }

    public synchronized boolean hasPendingUpdate() {
        return !getPendingVersion().isEmpty();
    }

    public synchronized void markContentLoaded() {
        String trial = readMarker("trial-version");
        if (trial != null && trial.equals(readMarker("active-version"))) {
            writeMarker("last-success-version", trial);
            Log.i(TAG, "Content trial loaded successfully: " + trial);
        }
    }

    public String readIndexHtml() throws IOException {
        File activeRoot = getActiveRoot();
        if (activeRoot != null) {
            File index = new File(activeRoot, "index.html");
            if (index.isFile()) return readText(index, 8 * 1024 * 1024);
        }
        try (InputStream input = context.getAssets().open("www/index.html")) {
            return readText(input, 8 * 1024 * 1024);
        }
    }

    /** Resolves same-origin WebView resources from the active package, then bundled assets. */
    public InputStream openResource(String rawPath) throws IOException {
        String path = sanitizeRelativePath(rawPath == null ? "" : rawPath);
        if (path.isEmpty()) path = "index.html";
        File activeRoot = getActiveRoot();
        if (activeRoot != null) {
            File file = new File(activeRoot, path);
            if (isInside(activeRoot, file) && file.isFile()) return new FileInputStream(file);
        }
        try {
            return context.getAssets().open("www/" + path);
        } catch (IOException ignored) {
            return null;
        }
    }

    public static String mimeTypeForPath(String path) {
        String lower = path == null ? "" : path.toLowerCase(Locale.ROOT);
        if (lower.endsWith(".html")) return "text/html";
        if (lower.endsWith(".css")) return "text/css";
        if (lower.endsWith(".js")) return "application/javascript";
        if (lower.endsWith(".json")) return "application/json";
        if (lower.endsWith(".svg")) return "image/svg+xml";
        if (lower.endsWith(".png")) return "image/png";
        if (lower.endsWith(".jpg") || lower.endsWith(".jpeg")) return "image/jpeg";
        if (lower.endsWith(".webp")) return "image/webp";
        if (lower.endsWith(".woff2")) return "font/woff2";
        if (lower.endsWith(".woff")) return "font/woff";
        if (lower.endsWith(".ttf")) return "font/ttf";
        if (lower.endsWith(".ico")) return "image/x-icon";
        return "application/octet-stream";
    }

    public void checkForUpdates(String channel, UpdateListener listener) {
        executor.execute(() -> {
            try {
                checkForUpdatesInternal(channel);
                if (listener != null) listener.onUpdateStaged(readMarker("pending-version"));
            } catch (NoUpdateException ignored) {
                if (listener != null) listener.onNoUpdate();
            } catch (Exception exception) {
                Log.w(TAG, "Content update check failed", exception);
                if (listener != null) listener.onError(exception.getMessage() == null ? "Update check failed" : exception.getMessage());
            }
        });
    }

    private void checkForUpdatesInternal(String channel) throws Exception {
        if (!("stable".equals(channel) || "beta".equals(channel))) throw new IOException("Unknown update channel");
        String manifestUrl = "https://raw.githubusercontent.com/" + OWNER + "/" + REPO + "/main/update/" + channel + ".json";
        byte[] manifestBytes = fetchBytes(manifestUrl, 256 * 1024);
        JSONObject manifest = new JSONObject(new String(manifestBytes, StandardCharsets.UTF_8));

        int schema = manifest.optInt("schemaVersion", -1);
        String manifestChannel = manifest.optString("channel", "");
        String version = manifest.optString("contentVersion", "");
        int minimumApp = manifest.optInt("minimumAppVersionCode", Integer.MAX_VALUE);
        String packageUrl = manifest.optString("packageUrl", "");
        String expectedSha = manifest.optString("sha256", "").toLowerCase(Locale.ROOT);
        long expectedSize = manifest.optLong("sizeBytes", -1);
        String notes = manifest.optString("releaseNotes", "");
        String signature = manifest.optString("signature", "");

        // An empty template manifest is an intentional no-update state.
        if (packageUrl.isEmpty() || signature.isEmpty()) throw new NoUpdateException();
        if (schema != 1 || !channel.equals(manifestChannel) || !isValidVersion(version)) throw new IOException("Invalid update manifest");
        if (minimumApp > BuildConfig.VERSION_CODE) throw new IOException("This content requires a newer app version");
        if (expectedSize <= 0 || expectedSize > MAX_PACKAGE_BYTES || !expectedSha.matches("[a-f0-9]{64}")) {
            throw new IOException("Invalid package size or checksum");
        }
        if (!verifyManifestSignature(schema, channel, version, minimumApp, packageUrl, expectedSha, expectedSize, notes, signature)) {
            throw new IOException("Manifest signature is invalid");
        }
        if (compareVersions(version, getActiveVersion()) <= 0) throw new NoUpdateException();

        File downloadedPackage = new File(rootDir, "content-download.zip");
        try {
            downloadPackage(requireHttps(packageUrl), downloadedPackage, expectedSize, expectedSha);
        } catch (Exception exception) {
            deleteRecursively(downloadedPackage);
            throw exception;
        }

        File stage = new File(versionsDir, version + ".staging");
        deleteRecursively(stage);
        if (!stage.mkdirs() && !stage.isDirectory()) throw new IOException("Could not create staging directory");
        try {
            unzipSafely(downloadedPackage, stage);
            validateContentPackage(stage, version, channel);
            deleteRecursively(downloadedPackage);
            File finalDir = new File(versionsDir, version);
            deleteRecursively(finalDir);
            moveDirectory(stage, finalDir);
            writeMarker("pending-version", version);
            Log.i(TAG, "Staged verified content version " + version + " (" + notes + ")");
        } catch (Exception exception) {
            deleteRecursively(stage);
            deleteRecursively(downloadedPackage);
            throw exception;
        }
    }

    /** Debug-only local import. Caller must only expose this method in preview builds. */
    public String importPreviewPackage(InputStream source) throws IOException {
        File tempZip = new File(rootDir, "preview-import.zip");
        if (!rootDir.exists() && !rootDir.mkdirs()) throw new IOException("Cannot create preview storage");
        try (FileOutputStream out = new FileOutputStream(tempZip)) {
            copyLimited(source, out, MAX_PACKAGE_BYTES);
        }
        String previewVersion = null;
        File stage = null;
        try {
            JSONObject versionJson;
            stage = new File(versionsDir, "preview.staging");
            deleteRecursively(stage);
            if (!stage.mkdirs()) throw new IOException("Cannot create preview staging directory");
            unzipSafely(tempZip, stage);
            versionJson = validateContentPackage(stage, null, null);
            previewVersion = versionJson.optString("contentVersion", "");
            if (!isValidVersion(previewVersion)) throw new IOException("Preview package version is invalid");
            if (previewVersion.equals(getActiveVersion())) {
                throw new IOException("This content version is already active. Increase the preview content version before importing it again.");
            }
            File finalDir = new File(versionsDir, previewVersion);
            if (finalDir.exists()) {
                throw new IOException("This content version already exists in local storage. Use a new higher content version.");
            }
            moveDirectory(stage, finalDir);
            writeMarker("pending-version", previewVersion);
            return previewVersion;
        } catch (JSONException exception) {
            throw new IOException("Preview package metadata is invalid", exception);
        } finally {
            deleteRecursively(tempZip);
            if (stage != null) deleteRecursively(stage);
        }
    }

    private JSONObject validateContentPackage(File directory, String expectedVersion, String expectedChannel) throws IOException, JSONException {
        File index = new File(directory, "index.html");
        File metadata = new File(directory, "content-version.json");
        File english = new File(directory, "fonts/google_sans_flex.ttf");
        File optionalBengali = new File(directory, "fonts/acs_bengali.ttf");
        if (!index.isFile() || index.length() == 0 || !metadata.isFile() || !english.isFile()) {
            throw new IOException("Content package is missing index.html, content-version.json or Google Sans Flex");
        }
        // ACS Bengali is optional until its redistribution permission is confirmed.
        // When present, the CSS @font-face can use fonts/acs_bengali.ttf; otherwise
        // the HTML font stack falls back to the device's Bengali system font.
        if (optionalBengali.exists() && !optionalBengali.isFile()) {
            throw new IOException("Optional ACS Bengali font asset is not a regular file");
        }
        JSONObject versionJson = new JSONObject(readText(metadata, 64 * 1024));
        String actualVersion = versionJson.optString("contentVersion", "");
        String actualChannel = versionJson.optString("channel", "");
        if (!isValidVersion(actualVersion) || (expectedVersion != null && !expectedVersion.equals(actualVersion))) {
            throw new IOException("Content package version does not match its manifest");
        }
        if (expectedChannel != null && !expectedChannel.equals(actualChannel)) {
            throw new IOException("Content package channel does not match its manifest");
        }
        return versionJson;
    }

    private void unzipSafely(File zipFile, File destination) throws IOException {
        long total = 0;
        int entries = 0;
        try (ZipInputStream zip = new ZipInputStream(new FileInputStream(zipFile))) {
            ZipEntry entry;
            byte[] buffer = new byte[8192];
            while ((entry = zip.getNextEntry()) != null) {
                if (++entries > MAX_ENTRIES) throw new IOException("Content package contains too many files");
                String name = sanitizeRelativePath(entry.getName());
                if (name.isEmpty()) throw new IOException("Invalid empty ZIP path");
                File target = new File(destination, name);
                if (!isInside(destination, target)) throw new IOException("Unsafe ZIP entry path");
                if (entry.isDirectory()) {
                    if (!target.exists() && !target.mkdirs()) throw new IOException("Cannot create package directory");
                    continue;
                }
                if (!allowedContentFile(name)) throw new IOException("Unsupported file in content package: " + name);
                File parent = target.getParentFile();
                if (parent != null && !parent.exists() && !parent.mkdirs()) throw new IOException("Cannot create package folder");
                try (FileOutputStream out = new FileOutputStream(target)) {
                    int count;
                    long entryBytes = 0;
                    while ((count = zip.read(buffer)) != -1) {
                        entryBytes += count;
                        total += count;
                        if (entryBytes > MAX_ENTRY_BYTES || total > MAX_UNZIPPED_BYTES) throw new IOException("Content package expands beyond the allowed size");
                        out.write(buffer, 0, count);
                    }
                }
                zip.closeEntry();
            }
        }
        if (entries == 0) throw new IOException("Content package is empty");
    }

    private boolean allowedContentFile(String name) {
        String lower = name.toLowerCase(Locale.ROOT);
        return lower.endsWith(".html") || lower.endsWith(".css") || lower.endsWith(".js")
                || lower.endsWith(".json") || lower.endsWith(".png") || lower.endsWith(".jpg")
                || lower.endsWith(".jpeg") || lower.endsWith(".webp") || lower.endsWith(".svg")
                || lower.endsWith(".ttf") || lower.endsWith(".woff") || lower.endsWith(".woff2")
                || lower.endsWith(".ico") || lower.equals("licenses/google-sans-flex-ofl.txt");
    }

    private void downloadPackage(String address, File destination, long expectedSize, String expectedSha) throws Exception {
        URL url = new URL(requireHttps(address));
        HttpURLConnection connection = (HttpURLConnection) url.openConnection();
        connection.setConnectTimeout(12_000);
        connection.setReadTimeout(25_000);
        connection.setInstanceFollowRedirects(true);
        connection.setRequestProperty("User-Agent", "ACS-SSC27Official-Android/" + BuildConfig.VERSION_NAME);
        long total = 0;
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        try {
            int status = connection.getResponseCode();
            if (status < 200 || status >= 300) throw new IOException("Package server returned HTTP " + status);
            URL finalUrl = connection.getURL();
            if (!"https".equalsIgnoreCase(finalUrl.getProtocol())) throw new IOException("Package redirected to a non-HTTPS URL");
            String host = finalUrl.getHost().toLowerCase(Locale.ROOT);
            if (!(host.equals("github.com") || host.equals("release-assets.githubusercontent.com")
                    || host.equals("objects.githubusercontent.com"))) throw new IOException("Package redirected to an unapproved host");
            if (connection.getContentLength() > MAX_PACKAGE_BYTES) throw new IOException("Package is too large");
            if (!rootDir.exists() && !rootDir.mkdirs()) throw new IOException("Could not create update storage");
            try (InputStream input = connection.getInputStream(); FileOutputStream output = new FileOutputStream(destination)) {
                byte[] buffer = new byte[16 * 1024];
                int count;
                while ((count = input.read(buffer)) != -1) {
                    total += count;
                    if (total > MAX_PACKAGE_BYTES) throw new IOException("Package exceeds the allowed size");
                    digest.update(buffer, 0, count);
                    output.write(buffer, 0, count);
                }
                output.getFD().sync();
            }
        } finally {
            connection.disconnect();
        }
        if (total != expectedSize) throw new IOException("Downloaded package size does not match the manifest");
        if (!hex(digest.digest()).equals(expectedSha)) throw new IOException("Downloaded package checksum does not match");
    }

    private boolean verifyManifestSignature(int schema, String channel, String version, int minimumApp,
                                            String packageUrl, String sha, long size, String notes,
                                            String signatureBase64) throws Exception {
        String payload = schema + "\n" + channel + "\n" + version + "\n" + minimumApp + "\n"
                + packageUrl + "\n" + sha + "\n" + size + "\n" + notes.replace('\n', ' ').replace('\r', ' ');
        String keyText;
        try (InputStream input = context.getAssets().open("update/content-public-key.der.b64")) {
            keyText = new String(readBytes(input, 16 * 1024), StandardCharsets.US_ASCII).trim();
        }
        byte[] keyBytes = Base64.decode(keyText, Base64.NO_WRAP);
        java.security.PublicKey publicKey = KeyFactory.getInstance("RSA").generatePublic(new X509EncodedKeySpec(keyBytes));
        Signature verifier = Signature.getInstance("SHA256withRSA");
        verifier.initVerify(publicKey);
        verifier.update(payload.getBytes(StandardCharsets.UTF_8));
        return verifier.verify(Base64.decode(signatureBase64, Base64.NO_WRAP));
    }

    private byte[] fetchBytes(String address, int maxBytes) throws IOException {
        URL url = new URL(requireHttps(address));
        HttpURLConnection connection = (HttpURLConnection) url.openConnection();
        connection.setConnectTimeout(12_000);
        connection.setReadTimeout(20_000);
        connection.setInstanceFollowRedirects(true);
        connection.setRequestProperty("User-Agent", "ACS-SSC27Official-Android/" + BuildConfig.VERSION_NAME);
        connection.setRequestProperty("Accept", "application/octet-stream, application/json;q=0.9, */*;q=0.8");
        try {
            int status = connection.getResponseCode();
            if (status < 200 || status >= 300) throw new IOException("Update server returned HTTP " + status);
            if (!"https".equalsIgnoreCase(connection.getURL().getProtocol())) throw new IOException("Update redirected to a non-HTTPS URL");
            String finalHost = connection.getURL().getHost().toLowerCase(Locale.ROOT);
            if (!(finalHost.equals("raw.githubusercontent.com") || finalHost.equals("github.com")
                    || finalHost.equals("release-assets.githubusercontent.com") || finalHost.equals("objects.githubusercontent.com"))) {
                throw new IOException("Update redirected to an unapproved host");
            }
            int declared = connection.getContentLength();
            if (declared > maxBytes) throw new IOException("Downloaded file is too large");
            try (InputStream input = connection.getInputStream()) {
                return readBytes(input, maxBytes);
            }
        } finally {
            connection.disconnect();
        }
    }

    private String requireHttps(String address) throws IOException {
        URL url = new URL(address);
        if (!"https".equalsIgnoreCase(url.getProtocol())) throw new IOException("Only HTTPS update URLs are allowed");
        String host = url.getHost().toLowerCase(Locale.ROOT);
        if (!(host.equals("raw.githubusercontent.com") || host.equals("github.com")
                || host.equals("release-assets.githubusercontent.com") || host.equals("objects.githubusercontent.com"))) {
            throw new IOException("Update URL host is not approved");
        }
        return address;
    }

    private static byte[] readBytes(InputStream input, int maxBytes) throws IOException {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        copyLimited(input, output, maxBytes);
        return output.toByteArray();
    }

    private static void copyLimited(InputStream input, java.io.OutputStream output, long maxBytes) throws IOException {
        byte[] buffer = new byte[8192];
        long total = 0;
        int count;
        while ((count = input.read(buffer)) != -1) {
            total += count;
            if (total > maxBytes) throw new IOException("File exceeds the allowed size");
            output.write(buffer, 0, count);
        }
    }

    private static byte[] readFileBytes(File file, int maxBytes) throws IOException {
        try (InputStream input = new FileInputStream(file)) { return readBytes(input, maxBytes); }
    }

    private static String readText(File file, int maxBytes) throws IOException {
        return new String(readFileBytes(file, maxBytes), StandardCharsets.UTF_8);
    }

    private static String readText(InputStream input, int maxBytes) throws IOException {
        try (InputStream closeable = input) { return new String(readBytes(closeable, maxBytes), StandardCharsets.UTF_8); }
    }

    private File getActiveRoot() {
        String active = readMarker("active-version");
        if (!isValidVersion(active)) return null;
        File directory = new File(versionsDir, active);
        return directory.isDirectory() ? directory : null;
    }

    private static String sanitizeRelativePath(String raw) throws IOException {
        String path = raw.replace('\\', '/');
        while (path.startsWith("/")) path = path.substring(1);
        if (path.isEmpty()) return "";
        String[] segments = path.split("/");
        for (String segment : segments) {
            if (segment.isEmpty() || segment.equals(".") || segment.equals("..") || segment.contains(":")) {
                throw new IOException("Unsafe content path");
            }
        }
        return path;
    }

    private static boolean isInside(File root, File candidate) throws IOException {
        String rootPath = root.getCanonicalPath() + File.separator;
        String candidatePath = candidate.getCanonicalPath();
        return candidatePath.startsWith(rootPath);
    }

    private static boolean isValidVersion(String version) {
        return version != null && version.matches("[0-9]+\\.[0-9]+\\.[0-9]+(?:-[A-Za-z0-9.-]+)?") && version.length() <= 40;
    }

    private static int compareVersions(String first, String second) {
        String a = first.split("-", 2)[0], b = second.split("-", 2)[0];
        String[] aa = a.split("\\."), bb = b.split("\\.");
        for (int i = 0; i < 3; i++) {
            long av = i < aa.length ? Long.parseLong(aa[i]) : 0;
            long bv = i < bb.length ? Long.parseLong(bb[i]) : 0;
            if (av != bv) return av < bv ? -1 : 1;
        }
        if (first.equals(second)) return 0;
        return first.contains("-") ? -1 : 1;
    }

    private String readMarker(String name) {
        File marker = new File(rootDir, name + ".txt");
        if (!marker.isFile()) return null;
        try { return readText(marker, 256).trim(); } catch (IOException ignored) { return null; }
    }

    private void writeMarker(String name, String value) {
        if (value == null || value.isEmpty()) { deleteMarker(name); return; }
        if (!rootDir.exists()) rootDir.mkdirs();
        File target = new File(rootDir, name + ".txt");
        File temp = new File(rootDir, name + ".tmp");
        try (FileOutputStream output = new FileOutputStream(temp)) {
            output.write(value.getBytes(StandardCharsets.UTF_8));
            output.getFD().sync();
        } catch (IOException exception) {
            Log.e(TAG, "Could not write marker " + name, exception);
            return;
        }
        if (target.exists() && !target.delete()) {
            Log.e(TAG, "Could not replace marker " + name);
            return;
        }
        if (!temp.renameTo(target)) {
            Log.e(TAG, "Could not commit marker " + name);
        }
    }

    private void deleteMarker(String name) { new File(rootDir, name + ".txt").delete(); }

    private static void moveDirectory(File from, File to) throws IOException {
        if (to.exists()) deleteRecursively(to);
        if (!from.renameTo(to)) throw new IOException("Could not move verified content into its version folder");
    }

    private void cleanupOldVersions() {
        String active = readMarker("active-version");
        String previous = readMarker("previous-version");
        String pending = readMarker("pending-version");
        File[] directories = versionsDir.listFiles();
        if (directories == null) return;
        for (File directory : directories) {
            if (!directory.isDirectory() || directory.getName().endsWith(".staging")) {
                if (directory.getName().endsWith(".staging")) deleteRecursively(directory);
                continue;
            }
            String name = directory.getName();
            if (!name.equals(active) && !name.equals(previous) && !name.equals(pending)) {
                deleteRecursively(directory);
            }
        }
    }

    private static void deleteRecursively(File file) {
        if (file == null || !file.exists()) return;
        if (file.isDirectory()) {
            File[] children = file.listFiles();
            if (children != null) for (File child : children) deleteRecursively(child);
        }
        file.delete();
    }

    private static String hex(byte[] bytes) {
        StringBuilder result = new StringBuilder(bytes.length * 2);
        for (byte value : bytes) result.append(String.format(Locale.ROOT, "%02x", value & 0xff));
        return result.toString();
    }

    private static final class NoUpdateException extends Exception { }
}
