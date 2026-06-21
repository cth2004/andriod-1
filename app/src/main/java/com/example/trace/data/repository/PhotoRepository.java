package com.example.trace.data.repository;

import android.content.Context;

import com.example.trace.data.local.PhotoFileStore;
import com.example.trace.data.local.entity.PhotoEntity;
import com.example.trace.data.model.BackupPayload;
import com.google.gson.Gson;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class PhotoRepository {

    private static PhotoRepository instance;
    private final PhotoFileStore store;
    private final Gson gson = new Gson();
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    private PhotoRepository(Context context) {
        store = PhotoFileStore.getInstance(context);
    }

    public static synchronized PhotoRepository getInstance(Context context) {
        if (instance == null) {
            instance = new PhotoRepository(context.getApplicationContext());
        }
        return instance;
    }

    public interface DataCallback<T> {
        void onResult(T data);
    }

    public interface VoidCallback {
        void onComplete();

        void onError(Exception e);
    }

    public void getAllPhotos(DataCallback<List<PhotoEntity>> callback) {
        executor.execute(() -> callback.onResult(store.getAll()));
    }

    public void getPhotoCount(DataCallback<Integer> callback) {
        executor.execute(() -> callback.onResult(store.count()));
    }

    public void getPhotosSince(long fromTime, DataCallback<List<PhotoEntity>> callback) {
        executor.execute(() -> callback.onResult(store.getSince(fromTime)));
    }

    public void getGeoPhotosSince(long fromTime, DataCallback<List<PhotoEntity>> callback) {
        executor.execute(() -> callback.onResult(store.getGeoSince(fromTime)));
    }

    public void getMemoryPhotos(DataCallback<List<PhotoEntity>> callback) {
        executor.execute(() -> {
            Calendar today = Calendar.getInstance();
            int month = today.get(Calendar.MONTH);
            int day = today.get(Calendar.DAY_OF_MONTH);
            int year = today.get(Calendar.YEAR);

            List<PhotoEntity> memories = new ArrayList<>();
            for (PhotoEntity photo : store.getAll()) {
                Calendar cal = Calendar.getInstance();
                cal.setTimeInMillis(photo.takenAt);
                if (cal.get(Calendar.MONTH) == month
                        && cal.get(Calendar.DAY_OF_MONTH) == day
                        && cal.get(Calendar.YEAR) < year) {
                    memories.add(photo);
                }
            }
            callback.onResult(memories);
        });
    }

    public void getStats(DataCallback<PhotoStats> callback) {
        executor.execute(() -> {
            List<PhotoEntity> all = store.getAll();
            PhotoStats stats = new PhotoStats();
            stats.totalPhotos = all.size();
            stats.geoPhotos = store.countGeo();
            Set<String> months = new HashSet<>();
            for (PhotoEntity p : all) {
                Calendar cal = Calendar.getInstance();
                cal.setTimeInMillis(p.takenAt);
                months.add(cal.get(Calendar.YEAR) + "-" + (cal.get(Calendar.MONTH) + 1));
            }
            stats.activeMonths = months.size();
            stats.monthlyCounts = buildMonthlyCounts(all);
            fillCityStats(all, stats);
            fillPeakMonth(stats);
            callback.onResult(stats);
        });
    }

    private void fillPeakMonth(PhotoStats stats) {
        int peak = 0;
        int peakCount = 0;
        for (int i = 0; i < 12; i++) {
            if (stats.monthlyCounts[i] > peakCount) {
                peakCount = stats.monthlyCounts[i];
                peak = i;
            }
        }
        stats.peakMonth = peak;
        stats.peakMonthCount = peakCount;
    }

    private void fillCityStats(List<PhotoEntity> all, PhotoStats stats) {
        Map<String, Integer> cityMap = new HashMap<>();
        for (PhotoEntity photo : all) {
            if (photo.city != null && !photo.city.isEmpty() && !photo.city.contains("°")) {
                Integer count = cityMap.get(photo.city);
                cityMap.put(photo.city, count == null ? 1 : count + 1);
            }
        }
        stats.cityCount = cityMap.size();
        List<CityCount> sorted = new ArrayList<>();
        for (Map.Entry<String, Integer> entry : cityMap.entrySet()) {
            CityCount cc = new CityCount();
            cc.city = entry.getKey();
            cc.count = entry.getValue();
            sorted.add(cc);
        }
        Collections.sort(sorted, new Comparator<CityCount>() {
            @Override
            public int compare(CityCount a, CityCount b) {
                return Integer.compare(b.count, a.count);
            }
        });
        int limit = Math.min(5, sorted.size());
        stats.topCities = sorted.subList(0, limit);
        if (!sorted.isEmpty()) {
            stats.topCity = sorted.get(0).city;
            stats.topCityCount = sorted.get(0).count;
        }
    }

    private int[] buildMonthlyCounts(List<PhotoEntity> all) {
        int[] counts = new int[12];
        Calendar cal = Calendar.getInstance();
        int currentYear = cal.get(Calendar.YEAR);
        for (PhotoEntity p : all) {
            cal.setTimeInMillis(p.takenAt);
            if (cal.get(Calendar.YEAR) == currentYear) {
                counts[cal.get(Calendar.MONTH)]++;
            }
        }
        return counts;
    }

    public BackupPayload exportPayload() {
        BackupPayload payload = new BackupPayload();
        payload.photos = store.getAll();
        return payload;
    }

    public String exportPayloadJson() {
        return gson.toJson(exportPayload());
    }

    public void importPayloadJson(String json, VoidCallback callback) {
        executor.execute(() -> {
            try {
                BackupPayload payload = gson.fromJson(json, BackupPayload.class);
                if (payload == null || payload.photos == null) {
                    callback.onError(new IllegalStateException("备份数据为空"));
                    return;
                }
                store.replaceAll(payload.photos);
                callback.onComplete();
            } catch (Exception e) {
                callback.onError(e);
            }
        });
    }

    public static class PhotoStats {
        public int totalPhotos;
        public int geoPhotos;
        public int activeMonths;
        public int cityCount;
        public String topCity = "";
        public int topCityCount;
        public int peakMonth;
        public int peakMonthCount;
        public List<CityCount> topCities = new ArrayList<>();
        public int[] monthlyCounts = new int[12];
    }

    public static class CityCount {
        public String city;
        public int count;
    }
}
