package com.example.motogo.data;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;

import com.example.motogo.BuildConfig;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Lightweight Supabase Auth & PostgREST HTTP client configured from .env via BuildConfig.
 * Uses only the public publishable key in the Android client; never embeds the secret key.
 */
public final class SupabaseClient {

    private static final String PREFS_NAME = "motogo_supabase_session";
    private static final String KEY_ACCESS_TOKEN = "access_token";
    private static final String KEY_REFRESH_TOKEN = "refresh_token";

    private static final ExecutorService EXECUTOR = Executors.newCachedThreadPool();
    private static final Handler MAIN_HANDLER = new Handler(Looper.getMainLooper());

    private static SharedPreferences prefs;
    private static String accessToken = "";
    private static String refreshToken = "";

    public static final class HttpResult {
        public final int statusCode;
        public final String body;

        public HttpResult(int statusCode, String body) {
            this.statusCode = statusCode;
            this.body = body;
        }

        public boolean isSuccessful() {
            return statusCode >= 200 && statusCode < 300;
        }

        public String extractErrorMessage() {
            try {
                JSONObject json = new JSONObject(body);
                if (json.has("error_description")) {
                    return json.optString("error_description");
                }
                if (json.has("msg")) {
                    return json.optString("msg");
                }
                if (json.has("message")) {
                    return json.optString("message");
                }
                if (json.has("error")) {
                    return json.optString("error");
                }
            } catch (Exception ignored) {
                // Fall through to raw body or HTTP code.
            }
            return body != null && !body.trim().isEmpty()
                    ? body.trim()
                    : "Request failed (HTTP " + statusCode + ")";
        }
    }

    private SupabaseClient() {
        // Static utility.
    }

    public static void init(Context context) {
        if (prefs == null) {
            prefs = context.getApplicationContext()
                    .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
            accessToken = prefs.getString(KEY_ACCESS_TOKEN, "");
            refreshToken = prefs.getString(KEY_REFRESH_TOKEN, "");
        }
    }

    public static boolean isConfigured() {
        return BuildConfig.SUPABASE_URL != null && !BuildConfig.SUPABASE_URL.isEmpty()
                && BuildConfig.SUPABASE_PUBLISHABLE_KEY != null
                && !BuildConfig.SUPABASE_PUBLISHABLE_KEY.isEmpty();
    }

    public static String getBaseUrl() {
        String url = BuildConfig.SUPABASE_URL == null ? "" : BuildConfig.SUPABASE_URL.trim();
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }

    public static String getPublishableKey() {
        return BuildConfig.SUPABASE_PUBLISHABLE_KEY == null
                ? "" : BuildConfig.SUPABASE_PUBLISHABLE_KEY.trim();
    }

    public static String getAccessToken() {
        return accessToken;
    }

    public static boolean hasSession() {
        return accessToken != null && !accessToken.isEmpty();
    }

    public static void saveSession(String newAccessToken, String newRefreshToken) {
        accessToken = newAccessToken == null ? "" : newAccessToken;
        refreshToken = newRefreshToken == null ? "" : newRefreshToken;
        if (prefs != null) {
            prefs.edit()
                    .putString(KEY_ACCESS_TOKEN, accessToken)
                    .putString(KEY_REFRESH_TOKEN, refreshToken)
                    .apply();
        }
    }

    public static void clearSession() {
        accessToken = "";
        refreshToken = "";
        if (prefs != null) {
            prefs.edit().clear().apply();
        }
    }

    public static void executeAsync(Runnable work) {
        EXECUTOR.execute(work);
    }

    public static void postMain(Runnable action) {
        MAIN_HANDLER.post(action);
    }

    /** Performs an HTTP request against Supabase Auth or PostgREST. */
    public static HttpResult request(String method, String path, String jsonBody,
                                     boolean preferRepresentation) throws Exception {
        if (!isConfigured()) {
            throw new IllegalStateException(
                    "Supabase is not configured. Check NEXT_PUBLIC_SUPABASE_URL and "
                            + "NEXT_PUBLIC_SUPABASE_PUBLISHABLE_KEY in .env");
        }

        URL url = new URL(getBaseUrl() + path);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setConnectTimeout(15000);
        conn.setReadTimeout(15000);

        conn.setRequestMethod(method);

        conn.setRequestProperty("apikey", getPublishableKey());
        conn.setRequestProperty("Accept", "application/json");
        if (accessToken != null && !accessToken.isEmpty()) {
            conn.setRequestProperty("Authorization", "Bearer " + accessToken);
        }
        if (preferRepresentation) {
            conn.setRequestProperty("Prefer", "return=representation");
        }

        if (jsonBody != null) {
            conn.setRequestProperty("Content-Type", "application/json");
            conn.setDoOutput(true);
            byte[] payload = jsonBody.getBytes(StandardCharsets.UTF_8);
            try (OutputStream os = conn.getOutputStream()) {
                os.write(payload);
            }
        }

        int code = conn.getResponseCode();
        InputStream stream = code >= 200 && code < 400 ? conn.getInputStream() : conn.getErrorStream();
        String responseBody = readStream(stream);
        conn.disconnect();
        return new HttpResult(code, responseBody);
    }

    public static JSONObject firstObjectOrNull(String body) {
        try {
            if (body == null || body.trim().isEmpty()) {
                return null;
            }
            String trimmed = body.trim();
            if (trimmed.startsWith("[")) {
                JSONArray array = new JSONArray(trimmed);
                return array.length() > 0 ? array.getJSONObject(0) : null;
            }
            return new JSONObject(trimmed);
        } catch (Exception e) {
            return null;
        }
    }

    private static String readStream(InputStream stream) throws Exception {
        if (stream == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line);
            }
        }
        return sb.toString();
    }
}
