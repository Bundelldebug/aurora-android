package com.oneuibook.aurora;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;

/** GitHub Releases in-app update checker for Aurora Android (Bundelldebug/aurora-android). */
final class Updater {
    private Updater() {}
    private static final String REPO = "Bundelldebug/aurora-android";
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    static void check(Activity a, boolean userTriggered) {
        ExtensionManager.IO.execute(() -> {
            try {
                HttpURLConnection c = (HttpURLConnection) new URL("https://api.github.com/repos/" + REPO + "/releases/latest").openConnection();
                c.setConnectTimeout(10000);
                c.setReadTimeout(10000);
                c.setRequestProperty("Accept", "application/vnd.github+json");
                c.setRequestProperty("User-Agent", "Aurora/" + MainActivity.VERSION);
                if (c.getResponseCode() != 200) {
                    if (userTriggered) MAIN.post(() -> Toast.makeText(a, "최신 버전을 사용 중입니다 (" + MainActivity.VERSION + ")", Toast.LENGTH_SHORT).show());
                    return;
                }
                ByteArrayOutputStream bos = new ByteArrayOutputStream();
                try (InputStream is = c.getInputStream()) {
                    byte[] b = new byte[4096]; int n;
                    while ((n = is.read(b)) > 0) bos.write(b, 0, n);
                }
                JSONObject o = new JSONObject(bos.toString("UTF-8"));
                String tag = displayVersion(o.optString("tag_name", ""));
                String notes = o.optString("body", "").replaceAll("(?m)^#+\\s*", "").replace("**", "");
                String url = o.optString("html_url", "https://github.com/" + REPO + "/releases");
                JSONArray assets = o.optJSONArray("assets");
                if (assets != null) {
                    for (int i = 0; i < assets.length(); i++) {
                        JSONObject as = assets.optJSONObject(i);
                        if (as != null && as.optString("name").endsWith(".apk")) {
                            url = as.optString("browser_download_url", url);
                            break;
                        }
                    }
                }
                final String dlUrl = isTrustedReleaseUrl(url) ? url : ("https://github.com/" + REPO + "/releases");
                if (newer(tag, MainActivity.VERSION)) {
                    MAIN.post(() -> new AlertDialog.Builder(a)
                            .setTitle("오로라 " + tag + " 업데이트")
                            .setMessage(notes.isEmpty() ? "새 버전이 출시되었습니다." : notes)
                            .setPositiveButton("다운로드", (d, w) -> {
                                try { a.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(dlUrl))); } catch (Throwable ignored) {}
                            })
                            .setNegativeButton("나중에", null)
                            .show());
                } else if (userTriggered) {
                    MAIN.post(() -> Toast.makeText(a, "최신 버전입니다 (" + MainActivity.VERSION + ")", Toast.LENGTH_SHORT).show());
                }
            } catch (Throwable t) {
                if (userTriggered) MAIN.post(() -> Toast.makeText(a, "업데이트 확인 실패", Toast.LENGTH_SHORT).show());
            }
        });
    }

    /** Validates that release download URLs strictly belong to this project's GitHub Releases over HTTPS. */
    static boolean isTrustedReleaseUrl(String url) {
        if (url == null || !url.startsWith("https://")) return false;
        try {
            Uri u = Uri.parse(url);
            String host = u.getHost();
            if (host == null) return false;
            String h = host.toLowerCase(java.util.Locale.ROOT);
            if ("github.com".equals(h)) {
                String p = u.getPath();
                return p != null && p.toLowerCase(java.util.Locale.ROOT).startsWith("/" + REPO.toLowerCase(java.util.Locale.ROOT) + "/");
            }
            return "objects.githubusercontent.com".equals(h) || "release-assets.githubusercontent.com".equals(h);
        } catch (Throwable ignored) {
            return false;
        }
    }

    /*
     * Next-gen suite version naming ("9.5.8" -> "9.5 A1A1" -> "9.5 A1A2" ... "9.5 A1A9" -> "9.5 A1B1"
     * -> "9.5 A2A1" -> "9.5 B1A1"). Every code version is strictly newer than every "9.5.N".
     * Tags on GitHub cannot hold spaces, so "v9.5-A1A1", "9.5_A1A1", "9.5.A1A1", and "9.5A1A1" normalize to "9.5 A1A1".
     */
    private static final java.util.regex.Pattern CODE_VER =
            java.util.regex.Pattern.compile("^[vV]?(\\d+)\\.(\\d+)[\\s._\\-]*([A-Za-z])([1-9])([A-Za-z])([1-9])$");
    private static final java.util.regex.Pattern NUM_VER =
            java.util.regex.Pattern.compile("^[vV]?(\\d+)\\.(\\d+)(?:\\.(\\d+))?.*$");

    static long[] parseVersion(String v) {
        if (v == null || v.trim().isEmpty()) return null;
        String s = v.trim();
        java.util.regex.Matcher m = CODE_VER.matcher(s);
        if (m.matches()) {
            return new long[]{
                    Long.parseLong(m.group(1)),
                    Long.parseLong(m.group(2)),
                    1L,
                    codeOrdinal(m.group(3).charAt(0), m.group(4).charAt(0), m.group(5).charAt(0), m.group(6).charAt(0))
            };
        }
        m = NUM_VER.matcher(s);
        if (m.matches()) {
            return new long[]{
                    Long.parseLong(m.group(1)),
                    Long.parseLong(m.group(2)),
                    0L,
                    m.group(3) == null ? 0L : Long.parseLong(m.group(3))
            };
        }
        return null;
    }

    static long codeOrdinal(char l1, char d1, char l2, char d2) {
        int a = Character.toUpperCase(l1) - 'A';
        int b = d1 - '1';
        int c = Character.toUpperCase(l2) - 'A';
        int d = d2 - '1';
        return (((long) a * 9 + b) * 26 + c) * 9 + d;
    }

    static String codeOf(long n) {
        int d = (int) (n % 9); n /= 9;
        int c = (int) (n % 26); n /= 26;
        int b = (int) (n % 9); n /= 9;
        int a = (int) n;
        return "" + (char) ('A' + a) + (char) ('1' + b) + (char) ('A' + c) + (char) ('1' + d);
    }

    static String nextVersion(String v) {
        long[] p = parseVersion(v);
        if (p == null) return null;
        if (p[2] == 0) return p[0] + "." + p[1] + " A1A1";
        long n = p[3] + 1;
        if (n >= 26L * 9 * 26 * 9) return null;
        return p[0] + "." + p[1] + " " + codeOf(n);
    }

    static String displayVersion(String v) {
        if (v == null) return "";
        String t = v.trim();
        if (t.isEmpty()) return "";
        java.util.regex.Matcher m = CODE_VER.matcher(t);
        if (m.matches()) {
            return m.group(1) + "." + m.group(2) + " "
                    + ("" + m.group(3) + m.group(4) + m.group(5) + m.group(6)).toUpperCase(java.util.Locale.ROOT);
        }
        return t.replaceFirst("^[vV]", "");
    }

    static boolean newer(String latest, String installed) {
        if (latest == null || latest.isEmpty()) return false;
        if (installed == null || installed.isEmpty()) return true;
        long[] x = parseVersion(latest);
        long[] y = parseVersion(installed);
        if (x != null && y != null) {
            for (int i = 0; i < 4; i++) {
                if (x[i] != y[i]) return x[i] > y[i];
            }
            return false;
        }
        return false;
    }

    static boolean isNewer(String remote, String local) {
        return newer(remote, local);
    }
}
