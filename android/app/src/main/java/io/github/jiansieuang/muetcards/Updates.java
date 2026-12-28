package io.github.jiansieuang.muetcards;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.widget.Toast;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

/**
 * Asks the study site for the newest version of this app and offers it. It never installs anything:
 * "Update" opens the download in the browser, and Android asks the person before it installs.
 */
final class Updates {
    static final String INFO = "https://jiansieuang.github.io/all-for-muet/public/app.json";
    private static final long HOUR = 3600_000L;

    static final class Version {
        final int code;
        final String name, notes, url;
        Version(int code, String name, String notes, String url) { this.code = code; this.name = name; this.notes = notes; this.url = url; }
    }

    /** Null if the text is not a version of this app with a download from this project's own pages. */
    static Version read(String json) {
        try {
            JSONObject o = new JSONObject(json);
            String url = o.getString("url");
            if (!url.startsWith("https://github.com/JianSieuang/all-for-muet/") && !url.startsWith("https://jiansieuang.github.io/all-for-muet/")) return null;
            return new Version(o.getInt("versionCode"), o.getString("versionName"), o.optString("notes"), url);
        } catch (JSONException e) {
            return null;
        }
    }

    /** At most one look in 12 hours, and after "Later" no pop-up about that version for 3 days. */
    static boolean dueToLook(SharedPreferences p, long now) { return Math.abs(now - p.getLong("looked", 0)) > 12 * HOUR; }
    static boolean dueToTell(SharedPreferences p, Version v, int mine, long now) {
        return v.code > mine && (p.getInt("laterCode", 0) != v.code || Math.abs(now - p.getLong("laterAt", 0)) > 72 * HOUR);
    }

    static int mine(Context context) {
        try {
            return context.getPackageManager().getPackageInfo(context.getPackageName(), 0).versionCode;
        } catch (android.content.pm.PackageManager.NameNotFoundException e) {
            return Integer.MAX_VALUE;
        }
    }

    static void look(Activity activity, boolean asked) {
        SharedPreferences prefs = activity.getSharedPreferences("updates", Context.MODE_PRIVATE);
        if (!asked && !dueToLook(prefs, System.currentTimeMillis())) return;
        new Thread(() -> {
            String text = null;
            try { text = fetch(); } catch (IOException ignored) { }
            Version found = text == null ? null : read(text);
            activity.runOnUiThread(() -> {
                if (activity.isFinishing() || activity.isDestroyed()) return;
                long now = System.currentTimeMillis();
                if (found == null) {
                    if (asked) Toast.makeText(activity, "Could not check. Try again when you are online.", Toast.LENGTH_LONG).show();
                    return;
                }
                prefs.edit().putLong("looked", now).apply();
                if (asked ? found.code > mine(activity) : dueToTell(prefs, found, mine(activity), now)) tell(activity, prefs, found);
                else if (asked) Toast.makeText(activity, "You have the newest version.", Toast.LENGTH_SHORT).show();
            });
        }).start();
    }

    private static String fetch() throws IOException {
        HttpURLConnection c = (HttpURLConnection) new URL(INFO).openConnection();
        try {
            c.setConnectTimeout(8000);
            c.setReadTimeout(8000);
            if (c.getResponseCode() != 200) return null;
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            try (InputStream in = c.getInputStream()) {
                byte[] part = new byte[4096];
                for (int n; (n = in.read(part)) > 0 && out.size() < 65536; ) out.write(part, 0, n);
            }
            return new String(out.toByteArray(), StandardCharsets.UTF_8);
        } finally {
            c.disconnect();
        }
    }

    static AlertDialog tell(Activity activity, SharedPreferences prefs, Version v) {
        return new AlertDialog.Builder(activity)
                .setTitle("Version " + v.name + " is ready")
                .setMessage((v.notes.isEmpty() ? "" : v.notes + "\n\n") + "Update downloads the new app. Open the file to install it. Your known words stay.")
                .setPositiveButton("Update", (d, w) -> {
                    try {
                        activity.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(v.url)));
                    } catch (ActivityNotFoundException e) {
                        Toast.makeText(activity, "No browser found", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Later", (d, w) -> prefs.edit().putInt("laterCode", v.code).putLong("laterAt", System.currentTimeMillis()).apply())
                .show();
    }

    private Updates() { }
}
