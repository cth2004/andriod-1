package com.example.trace.util;

import com.example.trace.data.local.entity.PhotoEntity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class PhotoClusterHelper {

    public static class Cluster {
        public final String key;
        public final String label;
        public double latitude;
        public double longitude;
        public final List<PhotoEntity> photos = new ArrayList<>();

        public Cluster(String key, String label, double latitude, double longitude) {
            this.key = key;
            this.label = label;
            this.latitude = latitude;
            this.longitude = longitude;
        }
    }

    private PhotoClusterHelper() {
    }

    public static List<Cluster> cluster(List<PhotoEntity> photos) {
        Map<String, Cluster> map = new HashMap<>();
        for (PhotoEntity photo : photos) {
            if (photo.latitude == null || photo.longitude == null) {
                continue;
            }
            String key = clusterKey(photo);
            Cluster cluster = map.get(key);
            if (cluster == null) {
                String label = photo.city != null && !photo.city.isEmpty()
                        ? photo.city : photo.displayName;
                cluster = new Cluster(key, label, photo.latitude, photo.longitude);
                map.put(key, cluster);
            }
            cluster.photos.add(photo);
            cluster.latitude = average(cluster.latitude, photo.latitude, cluster.photos.size());
            cluster.longitude = average(cluster.longitude, photo.longitude, cluster.photos.size());
        }
        return new ArrayList<>(map.values());
    }

    private static double average(double current, double value, int count) {
        return current + (value - current) / count;
    }

    /** 同一地点照片，按拍摄时间从新到旧排列 */
    public static List<PhotoEntity> photosNewestFirst(Cluster cluster) {
        List<PhotoEntity> list = new ArrayList<>(cluster.photos);
        Collections.sort(list, (a, b) -> Long.compare(b.takenAt, a.takenAt));
        return list;
    }

    private static String clusterKey(PhotoEntity photo) {
        if (photo.city != null && !photo.city.isEmpty() && !photo.city.contains("°")) {
            return "city:" + photo.city;
        }
        return String.format(Locale.US, "geo:%.2f,%.2f", photo.latitude, photo.longitude);
    }
}
