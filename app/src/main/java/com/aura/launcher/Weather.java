package com.aura.launcher;

import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.json.JSONArray;
import org.json.JSONObject;

final class Weather {
    private static final long TTL = 30 * 60_000L;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final SharedPreferences prefs;
    private boolean pending, closed;
    private String inFlight, failed;
    private long failedAt;

    Weather(SharedPreferences prefs) { this.prefs = prefs; }

    String city() { return prefs.getString("weatherCity", "Rio de Janeiro"); }

    void setCity(String city) { prefs.edit().putString("weatherCity", city).apply(); }

    String caption() {
        if (city().equals(prefs.getString("weatherResultCity", "")))
            return prefs.getInt("weatherTemp", 0) + " °C · " + city();
        if (pending) return "Consultando clima…";
        return city().equals(failed) ? "Clima no disponible" : "Clima · " + city();
    }

    void request(boolean force, Runnable update) {
        String city = city();
        if (closed || pending && city.equals(inFlight)) return;
        long age = System.currentTimeMillis() - prefs.getLong("weatherTime", 0);
        if (!force && city.equals(prefs.getString("weatherResultCity", "")) && age >= 0 && age < TTL) return;
        if (!force && city.equals(failed) && System.currentTimeMillis() - failedAt < 5 * 60_000L) return;
        pending = true;
        inFlight = city;
        executor.execute(() -> {
            Integer temperature = null;
            try {
                temperature = loadTemperature(city);
            } catch (Exception ignored) {
                // Retain the last successful temperature for this city.
            }
            Integer result = temperature;
            handler.post(() -> {
                if (closed || !city.equals(inFlight)) return;
                pending = false;
                if (!city.equals(city())) return;
                if (result != null) {
                    prefs.edit().putString("weatherResultCity", city).putInt("weatherTemp", result)
                        .putLong("weatherTime", System.currentTimeMillis()).apply();
                    failed = null;
                } else {
                    failed = city;
                    failedAt = System.currentTimeMillis();
                }
                update.run();
            });
        });
    }

    private int loadTemperature(String city) throws Exception {
        double lat = -22.90642, lon = -43.18223;
        if (!city.equalsIgnoreCase("Rio de Janeiro")) {
            JSONArray results = read("https://geocoding-api.open-meteo.com/v1/search?count=5&language=pt&name="
                + Uri.encode(city)).optJSONArray("results");
            if (results == null || results.length() == 0) throw new IOException("No matching city");
            JSONObject location = results.getJSONObject(0);
            for (int i = 0; i < results.length(); i++) {
                JSONObject candidate = results.getJSONObject(i);
                if (candidate.optString("country_code").equalsIgnoreCase("BR")) {
                    location = candidate;
                    break;
                }
            }
            lat = location.getDouble("latitude");
            lon = location.getDouble("longitude");
        }
        double temperature = read("https://api.open-meteo.com/v1/forecast?latitude=" + lat + "&longitude=" + lon
            + "&current=temperature_2m&temperature_unit=celsius").getJSONObject("current").getDouble("temperature_2m");
        if (!Double.isFinite(temperature)) throw new IOException("Invalid temperature");
        return (int) Math.round(temperature);
    }

    private JSONObject read(String address) throws Exception {
        HttpURLConnection connection = (HttpURLConnection) new URL(address).openConnection();
        connection.setConnectTimeout(6000);
        connection.setReadTimeout(6000);
        connection.setInstanceFollowRedirects(false);
        try (InputStream in = connection.getInputStream(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            byte[] bytes = new byte[4096];
            int count;
            while ((count = in.read(bytes)) >= 0) {
                if (out.size() + count > 256 * 1024) throw new IOException("Response too large");
                out.write(bytes, 0, count);
            }
            return new JSONObject(new String(out.toByteArray(), StandardCharsets.UTF_8));
        } finally {
            connection.disconnect();
        }
    }

    void close() {
        closed = true;
        executor.shutdownNow();
        handler.removeCallbacksAndMessages(null);
    }
}
