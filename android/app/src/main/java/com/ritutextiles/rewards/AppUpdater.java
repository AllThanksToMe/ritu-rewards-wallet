package com.ritutextiles.rewards;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.Settings;
import android.widget.Toast;

import androidx.core.content.FileProvider;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

public class AppUpdater {

    private static final String LATEST_RELEASE_API =
            "https://api.github.com/repos/AllThanksToMe/ritu-rewards-wallet/releases/latest";

    public static String getCurrentVersionName(Activity activity) {
        try {
            PackageInfo info = activity.getPackageManager().getPackageInfo(activity.getPackageName(), 0);
            return info.versionName != null ? info.versionName : "1.0.0";
        } catch (Exception e) {
            return "1.0.0";
        }
    }

    public static void checkForUpdate(final Activity activity, final boolean silentIfUpToDate) {
        final boolean isStaff = "staff".equalsIgnoreCase(BuildConfig.FLAVOR);
        final String expectedPrefix = isStaff ? "RituStaff-" : "RituRewards-";

        new Thread(() -> {
            HttpURLConnection conn = null;
            try {
                URL url = new URL(LATEST_RELEASE_API);
                conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("GET");
                conn.setConnectTimeout(10000);
                conn.setReadTimeout(10000);
                conn.setRequestProperty("Accept", "application/vnd.github+json");
                conn.setRequestProperty("User-Agent", "RituRewards-Android/" + getCurrentVersionName(activity));
                if (conn.getResponseCode() != 200) return;

                StringBuilder sb = new StringBuilder();
                try (BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream()))) {
                    String line;
                    while ((line = br.readLine()) != null) sb.append(line);
                }

                JSONObject rel = new JSONObject(sb.toString());
                final String tagName = rel.optString("tag_name", "").trim();
                final String cleanRemote = tagName.replaceFirst("^[vV]", "");
                final String currentVer = getCurrentVersionName(activity);

                String apkUrl = null;
                String apkName = expectedPrefix + tagName + ".apk";
                JSONArray assets = rel.optJSONArray("assets");
                if (assets != null) {
                    for (int i = 0; i < assets.length(); i++) {
                        JSONObject a = assets.optJSONObject(i);
                        if (a == null) continue;
                        String name = a.optString("name", "");
                        if (name.startsWith(expectedPrefix) && name.endsWith(".apk")) {
                            apkUrl = a.optString("browser_download_url", "");
                            apkName = name;
                            break;
                        }
                    }
                }

                if (cleanRemote.isEmpty() || apkUrl == null || apkUrl.isEmpty()) return;
                if (compareVersions(cleanRemote, currentVer) <= 0) {
                    if (!silentIfUpToDate) {
                        activity.runOnUiThread(() -> Toast.makeText(activity, "Already up to date (v" + currentVer + ").", Toast.LENGTH_SHORT).show());
                    }
                    return;
                }

                final String finalUrl = apkUrl;
                final String finalName = apkName;
                activity.runOnUiThread(() -> {
                    if (activity.isFinishing()) return;
                    new AlertDialog.Builder(activity)
                            .setTitle("Update Available (" + tagName + ")")
                            .setMessage("A newer version of " + (isStaff ? "Ritu Staff" : "Ritu Rewards") + " is ready.\n\nInstalled: v" + currentVer + "\nLatest: v" + cleanRemote)
                            .setPositiveButton("Download & Install", (d, w) -> downloadAndInstall(activity, finalUrl, finalName))
                            .setNegativeButton("Later", null)
                            .show();
                });
            } catch (Exception ignored) {
            } finally {
                if (conn != null) conn.disconnect();
            }
        }).start();
    }

    private static void downloadAndInstall(final Activity activity, final String apkUrl, final String apkName) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                && !activity.getPackageManager().canRequestPackageInstalls()) {
            Toast.makeText(activity, "Allow installs from this app, then tap update again.", Toast.LENGTH_LONG).show();
            activity.startActivity(new Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:" + activity.getPackageName())
            ));
            return;
        }
        Toast.makeText(activity, "Downloading " + apkName + "...", Toast.LENGTH_LONG).show();
        new Thread(() -> {
            HttpURLConnection conn = null;
            try {
                File dir = activity.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS);
                if (dir == null) dir = activity.getFilesDir();
                if (!dir.exists()) dir.mkdirs();
                File outFile = new File(dir, apkName);
                conn = (HttpURLConnection) new URL(apkUrl).openConnection();
                conn.setInstanceFollowRedirects(true);
                conn.setConnectTimeout(15000);
                conn.setReadTimeout(30000);
                conn.setRequestProperty("User-Agent", "RituRewards-Android/" + getCurrentVersionName(activity));
                if (conn.getResponseCode() != 200) throw new Exception("HTTP " + conn.getResponseCode());
                try (InputStream is = conn.getInputStream(); FileOutputStream fos = new FileOutputStream(outFile)) {
                    byte[] buf = new byte[8192];
                    int len;
                    while ((len = is.read(buf)) != -1) fos.write(buf, 0, len);
                    fos.flush();
                }
                activity.runOnUiThread(() -> {
                    try {
                        Uri uri = FileProvider.getUriForFile(activity, activity.getPackageName() + ".fileprovider", outFile);
                        Intent i = new Intent(Intent.ACTION_VIEW);
                        i.setDataAndType(uri, "application/vnd.android.package-archive");
                        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
                        activity.startActivity(i);
                    } catch (Exception e) {
                        Toast.makeText(activity, "Install error: " + e.getMessage(), Toast.LENGTH_LONG).show();
                    }
                });
            } catch (Exception e) {
                activity.runOnUiThread(() -> Toast.makeText(activity, "Download failed: " + e.getMessage(), Toast.LENGTH_LONG).show());
            } finally {
                if (conn != null) conn.disconnect();
            }
        }).start();
    }

    private static int compareVersions(String r, String l) {
        String[] rp = r.replaceAll("[^0-9.]", "").split("\\.");
        String[] lp = l.replaceAll("[^0-9.]", "").split("\\.");
        int max = Math.max(rp.length, lp.length);
        for (int i = 0; i < max; i++) {
            int rv = i < rp.length && !rp[i].isEmpty() ? Integer.parseInt(rp[i]) : 0;
            int lv = i < lp.length && !lp[i].isEmpty() ? Integer.parseInt(lp[i]) : 0;
            if (rv != lv) return Integer.compare(rv, lv);
        }
        return 0;
    }
}
