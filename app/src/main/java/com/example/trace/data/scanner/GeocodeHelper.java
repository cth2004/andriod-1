package com.example.trace.data.scanner;

import android.content.Context;
import android.location.Geocoder;
import android.os.Build;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class GeocodeHelper {

    private static final Map<String, String> CACHE = new HashMap<>();

    private GeocodeHelper() {
    }

    public static String resolveCity(Context context, double latitude, double longitude) {
        String key = String.format(Locale.US, "%.3f,%.3f", latitude, longitude);
        if (CACHE.containsKey(key)) {
            return CACHE.get(key);
        }
        if (!Geocoder.isPresent()) {
            return formatFallback(latitude, longitude);
        }
        try {
            Geocoder geocoder = new Geocoder(context.getApplicationContext(), Locale.CHINA);
            List<android.location.Address> addresses;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                // 同步场景下使用 getFromLocation，低版本 API 仍可用
                addresses = geocoder.getFromLocation(latitude, longitude, 1);
            } else {
                addresses = geocoder.getFromLocation(latitude, longitude, 1);
            }
            if (addresses != null && !addresses.isEmpty()) {
                android.location.Address address = addresses.get(0);
                String city = pickCityName(address);
                if (city != null && !city.isEmpty()) {
                    CACHE.put(key, city);
                    return city;
                }
            }
        } catch (IOException ignored) {
        }
        return formatFallback(latitude, longitude);
    }

    private static String pickCityName(android.location.Address address) {
        String locality = address.getLocality();
        if (locality != null && !locality.isEmpty()) {
            return locality;
        }
        String subAdmin = address.getSubAdminArea();
        if (subAdmin != null && !subAdmin.isEmpty()) {
            return subAdmin;
        }
        String admin = address.getAdminArea();
        if (admin != null && !admin.isEmpty()) {
            return admin;
        }
        return address.getFeatureName();
    }

    private static String formatFallback(double latitude, double longitude) {
        return String.format(Locale.CHINA, "%.2f°, %.2f°", latitude, longitude);
    }
}
