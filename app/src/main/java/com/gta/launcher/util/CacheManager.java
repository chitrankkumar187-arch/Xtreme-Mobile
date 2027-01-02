package com.gta.launcher.util;

import android.content.Context;
import android.util.Log;

import org.json.JSONObject;

import java.io.BufferedInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.MessageDigest;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * Auto cache download/update for BharatVerse RP.
 *
 * Flow: fetch cache-manifest.json from GitHub, compare its
 * cache_version with the local version file. If the cache is
 * missing or outdated, download the cache zip (resumable),
 * verify SHA-256, extract into
 * Android/data/com.gta.game/files/GTA/ and save the version.
 * If the manifest cannot be reached but a cache already exists
 * (new or old location), the player can still play.
 */
public final class CacheManager {

    private static final String TAG = "CacheManager";

    public static final String MANIFEST_URL =
            "https://raw.githubusercontent.com/chitrankkumar187-arch/"
                    + "Xtreme-Mobile/main/cache-manifest.json";

    public static final String OLD_GTA_PATH =
            "/storage/emulated/0/GTA";

    private CacheManager() {
    }

    public interface ProgressListener {
        void onProgress(String stage, int percent, long doneBytes, long totalBytes);
        void onDone(boolean success, String message);
    }

    /** New cache location: Android/data/com.gta.game/files/GTA */
    public static File newGtaDir(Context context) {
        File base = context.getExternalFilesDir(null);
        if (base == null) {
            base = new File("/storage/emulated/0/Android/data/"
                    + context.getPackageName() + "/files");
        }
        return new File(base, "GTA");
    }

    public static boolean cachePresentIn(File gtaDir) {
        String[] formats = {"etc2", "etc", "dxt", "pvr"};
        for (String fmt : formats) {
            File tmb = new File(gtaDir,
                    "texdb/mobile/mobile." + fmt + ".tmb");
            if (tmb.isFile() && tmb.length() > 0) {
                return true;
            }
        }
        return false;
    }

    /** Directory the game should use right now (new wins, old fallback). */
    public static File activeGtaDir(Context context) {
        File fresh = newGtaDir(context);
        if (cachePresentIn(fresh)) {
            return fresh;
        }
        File old = new File(OLD_GTA_PATH);
        if (cachePresentIn(old)) {
            return old;
        }
        return fresh;
    }

    private static File versionFile(Context context) {
        return new File(newGtaDir(context), ".cache_version");
    }

    private static int localVersion(Context context) {
        try {
            File f = versionFile(context);
            if (!f.isFile()) return 0;
            byte[] data = new byte[(int) f.length()];
            FileInputStream in = new FileInputStream(f);
            int read = in.read(data);
            in.close();
            if (read <= 0) return 0;
            return Integer.parseInt(new String(data).trim());
        } catch (Exception e) {
            return 0;
        }
    }

    /**
     * Check for cache updates and download if needed.
     * Runs on a background thread; listener callbacks are NOT
     * on the UI thread.
     */
    public static void ensureCache(Context context, ProgressListener listener) {
        new Thread(() -> {
            try {
                listener.onProgress("Checking game files...", 0, 0, 0);
                JSONObject manifest = fetchManifest();
                int remoteVersion = manifest.optInt("cache_version", 0);
                String zipUrl = manifest.optString("zip_url", "");
                String sha256 = manifest.optString("sha256", "");
                long zipSize = manifest.optLong("zip_size", 0);

                File gtaDir = newGtaDir(context);
                boolean haveNew = cachePresentIn(gtaDir);
                boolean haveOld = cachePresentIn(new File(OLD_GTA_PATH));
                int local = localVersion(context);

                if (haveNew && local >= remoteVersion) {
                    listener.onDone(true, "Cache up to date");
                    return;
                }
                if (zipUrl.isEmpty()) {
                    // No download published yet: play with what exists.
                    if (haveNew || haveOld) {
                        listener.onDone(true, "Using existing cache");
                    } else {
                        listener.onDone(false,
                                "Game cache is not published yet. "
                                        + "Please try again later.");
                    }
                    return;
                }

                File zipFile = new File(context.getExternalFilesDir(null),
                        "cache_download.zip");
                downloadResumable(zipUrl, zipFile, zipSize, listener);

                if (!sha256.isEmpty()) {
                    listener.onProgress("Verifying download...", 100, 0, 0);
                    String actual = sha256Of(zipFile);
                    if (!sha256.equalsIgnoreCase(actual)) {
                        zipFile.delete();
                        listener.onDone(false,
                                "Download corrupted. Please try again.");
                        return;
                    }
                }

                extractZip(zipFile, gtaDir, listener);
                zipFile.delete();

                File vf = versionFile(context);
                FileOutputStream out = new FileOutputStream(vf);
                out.write(String.valueOf(remoteVersion).getBytes());
                out.close();

                listener.onDone(true, "Cache updated");
            } catch (Exception e) {
                Log.e(TAG, "ensureCache failed", e);
                boolean haveAny = cachePresentIn(newGtaDir(context))
                        || cachePresentIn(new File(OLD_GTA_PATH));
                if (haveAny) {
                    // Offline but cache exists: let the player play.
                    listener.onDone(true, "Offline, using existing cache");
                } else {
                    listener.onDone(false,
                            "Could not download game cache. "
                                    + "Check your internet and try again.");
                }
            }
        }).start();
    }

    private static JSONObject fetchManifest() throws Exception {
        HttpURLConnection conn = (HttpURLConnection)
                new URL(MANIFEST_URL).openConnection();
        conn.setConnectTimeout(10000);
        conn.setReadTimeout(10000);
        conn.setRequestProperty("Cache-Control", "no-cache");
        InputStream in = new BufferedInputStream(conn.getInputStream());
        byte[] buf = new byte[8192];
        StringBuilder sb = new StringBuilder();
        int n;
        while ((n = in.read(buf)) > 0) {
            sb.append(new String(buf, 0, n, "UTF-8"));
        }
        in.close();
        conn.disconnect();
        return new JSONObject(sb.toString());
    }

    private static void downloadResumable(String url, File dest,
                                          long expectedSize,
                                          ProgressListener listener)
            throws Exception {
        // Parallel range download: GitHub release assets are slow on a
        // single connection from some networks; 8 connections fix that.
        final int PARTS = 8;
        if (expectedSize <= 0) {
            downloadSingle(url, dest, expectedSize, listener);
            return;
        }
        File[] partFiles = new File[PARTS];
        long[] partDone = new long[PARTS];
        Thread[] threads = new Thread[PARTS];
        final Exception[] error = new Exception[1];
        long chunk = (expectedSize + PARTS - 1) / PARTS;

        for (int i = 0; i < PARTS; i++) {
            final int idx = i;
            final long start = i * chunk;
            final long end = Math.min(expectedSize - 1, start + chunk - 1);
            partFiles[i] = new File(dest.getAbsolutePath() + ".part" + i);
            if (partFiles[i].isFile() && partFiles[i].length() > end - start + 1) {
                partFiles[i].delete();
            }
            partDone[i] = partFiles[i].isFile() ? partFiles[i].length() : 0;
            threads[i] = new Thread(() -> {
                try {
                    long have = partDone[idx];
                    if (have >= end - start + 1) return;
                    HttpURLConnection conn = (HttpURLConnection)
                            new URL(url).openConnection();
                    conn.setConnectTimeout(15000);
                    conn.setReadTimeout(60000);
                    conn.setInstanceFollowRedirects(true);
                    conn.setRequestProperty("Range",
                            "bytes=" + (start + have) + "-" + end);
                    int code = conn.getResponseCode();
                    if (code != 206) {
                        throw new java.io.IOException(
                                "Range download not supported: " + code);
                    }
                    InputStream in = new BufferedInputStream(
                            conn.getInputStream(), 262144);
                    FileOutputStream out = new FileOutputStream(
                            partFiles[idx], have > 0);
                    byte[] buf = new byte[262144];
                    int n;
                    while ((n = in.read(buf)) > 0) {
                        out.write(buf, 0, n);
                        partDone[idx] += n;
                    }
                    out.close();
                    in.close();
                    conn.disconnect();
                } catch (Exception e) {
                    synchronized (error) {
                        if (error[0] == null) error[0] = e;
                    }
                }
            });
            threads[i].start();
        }

        long lastReport = 0;
        boolean alive = true;
        while (alive) {
            alive = false;
            long done = 0;
            for (int i = 0; i < PARTS; i++) {
                done += partDone[i];
                if (threads[i].isAlive()) alive = true;
            }
            long now = System.currentTimeMillis();
            if (now - lastReport > 300) {
                lastReport = now;
                int pct = (int) (done * 100 / expectedSize);
                listener.onProgress("Downloading game cache...",
                        pct, done, expectedSize);
            }
            if (alive) Thread.sleep(200);
        }
        if (error[0] != null) throw error[0];

        // Merge parts
        FileOutputStream out = new FileOutputStream(dest);
        byte[] buf = new byte[262144];
        for (int i = 0; i < PARTS; i++) {
            InputStream in = new BufferedInputStream(
                    new FileInputStream(partFiles[i]), 262144);
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            in.close();
            partFiles[i].delete();
        }
        out.close();
        listener.onProgress("Downloading game cache...", 100,
                expectedSize, expectedSize);
    }

    private static void downloadSingle(String url, File dest,
                                       long expectedSize,
                                       ProgressListener listener)
            throws Exception {
        File part = new File(dest.getAbsolutePath() + ".part");
        long existing = part.isFile() ? part.length() : 0;

        HttpURLConnection conn = (HttpURLConnection)
                new URL(url).openConnection();
        conn.setConnectTimeout(15000);
        conn.setReadTimeout(30000);
        conn.setInstanceFollowRedirects(true);
        if (existing > 0) {
            conn.setRequestProperty("Range", "bytes=" + existing + "-");
        }
        int code = conn.getResponseCode();
        boolean append = (code == 206 && existing > 0);
        if (!append) {
            existing = 0;
        }
        long total = expectedSize > 0 ? expectedSize
                : existing + conn.getContentLengthLong();

        InputStream in = new BufferedInputStream(conn.getInputStream());
        FileOutputStream out = new FileOutputStream(part, append);
        byte[] buf = new byte[65536];
        long done = existing;
        int n;
        long lastReport = 0;
        while ((n = in.read(buf)) > 0) {
            out.write(buf, 0, n);
            done += n;
            long now = System.currentTimeMillis();
            if (now - lastReport > 300) {
                lastReport = now;
                int pct = total > 0 ? (int) (done * 100 / total) : 0;
                listener.onProgress("Downloading game cache...",
                        pct, done, total);
            }
        }
        out.close();
        in.close();
        conn.disconnect();

        if (dest.exists()) dest.delete();
        if (!part.renameTo(dest)) {
            throw new java.io.IOException("Could not finalize download");
        }
    }

    private static String sha256Of(File file) throws Exception {
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        InputStream in = new BufferedInputStream(new FileInputStream(file));
        byte[] buf = new byte[65536];
        int n;
        while ((n = in.read(buf)) > 0) {
            md.update(buf, 0, n);
        }
        in.close();
        StringBuilder sb = new StringBuilder();
        for (byte b : md.digest()) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }

    private static void extractZip(File zipFile, File gtaDir,
                                   ProgressListener listener)
            throws Exception {
        if (!gtaDir.exists()) gtaDir.mkdirs();
        String destPath = gtaDir.getCanonicalPath();
        ZipInputStream zis = new ZipInputStream(
                new BufferedInputStream(new FileInputStream(zipFile)));
        ZipEntry entry;
        long done = 0;
        long total = zipFile.length();
        byte[] buf = new byte[65536];
        while ((entry = zis.getNextEntry()) != null) {
            String name = entry.getName();
            // Cache zip may wrap everything in files/ or GTA/
            if (name.startsWith("files/")) {
                name = name.substring("files/".length());
            } else if (name.startsWith("GTA/")) {
                name = name.substring("GTA/".length());
            }
            if (name.isEmpty()) continue;
            File outFile = new File(gtaDir, name);
            if (!outFile.getCanonicalPath().startsWith(destPath)) {
                continue; // zip-slip guard
            }
            if (entry.isDirectory()) {
                outFile.mkdirs();
            } else {
                File parent = outFile.getParentFile();
                if (parent != null && !parent.exists()) parent.mkdirs();
                FileOutputStream out = new FileOutputStream(outFile);
                int n;
                while ((n = zis.read(buf)) > 0) {
                    out.write(buf, 0, n);
                }
                out.close();
            }
            done += Math.max(0, entry.getCompressedSize());
            int pct = total > 0 ? (int) Math.min(100, done * 100 / total) : 0;
            listener.onProgress("Installing game cache...", pct, done, total);
            zis.closeEntry();
        }
        zis.close();
    }
}
