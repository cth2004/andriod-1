package com.example.trace.data.scanner;

import android.content.ContentUris;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.provider.MediaStore;

import com.example.trace.data.local.PhotoFileStore;
import com.example.trace.data.local.entity.PhotoEntity;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class PhotoScanner {

    public interface ScanCallback {
        void onComplete(int added, int refreshed, int total);

        void onError(String message);
    }

    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor();

    private PhotoScanner() {
    }

    public static void scan(Context context, ScanCallback callback) {
        EXECUTOR.execute(() -> {
            try {
                ScanResult result = scanSync(context);
                callback.onComplete(result.added, result.refreshed, result.total);
            } catch (Exception e) {
                callback.onError(e.getMessage() != null ? e.getMessage() : "扫描相册失败");
            }
        });
    }

    public static ScanResult scanSync(Context context) {
        PhotoFileStore store = PhotoFileStore.getInstance(context);
        int removed = removeJunkFromStore(store);
        int added = importNewPhotos(context, store);
        int refreshed = refreshExistingMetadata(context, store);
        int total = store.count();
        return new ScanResult(added, refreshed, removed, total);
    }

    private static int removeJunkFromStore(PhotoFileStore store) {
        List<PhotoEntity> all = store.getAll();
        int removed = 0;
        for (PhotoEntity photo : all) {
            if (PhotoFilter.shouldExclude(photo.displayName, photo.relativePath)) {
                store.deleteById(photo.id);
                removed++;
            }
        }
        return removed;
    }

    private static int importNewPhotos(Context context, PhotoFileStore store) {
        Set<Long> existing = new HashSet<>(store.getAllMediaIds());
        int added = 0;

        Uri collection = MediaStore.Images.Media.EXTERNAL_CONTENT_URI;
        List<String> projection = new ArrayList<>();
        projection.add(MediaStore.Images.Media._ID);
        projection.add(MediaStore.Images.Media.DISPLAY_NAME);
        projection.add(MediaStore.Images.Media.DATE_TAKEN);
        projection.add(MediaStore.Images.Media.WIDTH);
        projection.add(MediaStore.Images.Media.HEIGHT);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            projection.add(MediaStore.Images.Media.RELATIVE_PATH);
        }
        String sort = MediaStore.Images.Media.DATE_TAKEN + " DESC";

        try (Cursor cursor = context.getContentResolver().query(
                collection, projection.toArray(new String[0]), null, null, sort)) {
            if (cursor == null) {
                return 0;
            }
            int idCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID);
            int nameCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME);
            int dateCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_TAKEN);
            int widthCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.WIDTH);
            int heightCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.HEIGHT);
            int pathCol = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
                    ? cursor.getColumnIndex(MediaStore.Images.Media.RELATIVE_PATH) : -1;

            while (cursor.moveToNext()) {
                long mediaId = cursor.getLong(idCol);
                if (existing.contains(mediaId)) {
                    continue;
                }

                String displayName = cursor.getString(nameCol);
                String relativePath = pathCol >= 0 ? cursor.getString(pathCol) : "";
                if (PhotoFilter.shouldExclude(displayName, relativePath)) {
                    continue;
                }

                Uri uri = ContentUris.withAppendedId(collection, mediaId);
                PhotoEntity photo = new PhotoEntity();
                photo.mediaId = mediaId;
                photo.contentUri = uri.toString();
                photo.displayName = displayName;
                photo.relativePath = relativePath;
                photo.takenAt = cursor.getLong(dateCol);
                photo.width = cursor.getInt(widthCol);
                photo.height = cursor.getInt(heightCol);
                if (photo.takenAt <= 0) {
                    photo.takenAt = System.currentTimeMillis();
                }

                ExifGpsReader.fillFromExif(context, uri, photo);
                applyCity(context, photo);

                if (store.insert(photo) != -1) {
                    added++;
                    existing.add(mediaId);
                }
            }
        }
        return added;
    }

    /** 对已入库照片重新读取原始 EXIF（解决小米等机型首次未用 setRequireOriginal 导致 GPS 丢失） */
    private static int refreshExistingMetadata(Context context, PhotoFileStore store) {
        int refreshed = 0;
        for (PhotoEntity photo : store.getAll()) {
            if (PhotoFilter.shouldExclude(photo.displayName, photo.relativePath)) {
                store.deleteById(photo.id);
                continue;
            }
            Uri uri = Uri.parse(photo.contentUri);
            Double oldLat = photo.latitude;
            Double oldLng = photo.longitude;
            ExifGpsReader.fillFromExif(context, uri, photo);
            if (photo.latitude != null && photo.longitude != null) {
                applyCity(context, photo);
            }
            if (!sameCoord(oldLat, photo.latitude) || !sameCoord(oldLng, photo.longitude)
                    || needsCityRefresh(photo)) {
                store.update(photo);
                refreshed++;
            }
        }
        return refreshed;
    }

    private static void applyCity(Context context, PhotoEntity photo) {
        if (photo.latitude != null && photo.longitude != null) {
            photo.city = GeocodeHelper.resolveCity(context, photo.latitude, photo.longitude);
        }
    }

    private static boolean needsCityRefresh(PhotoEntity photo) {
        return photo.latitude != null
                && (photo.city == null || photo.city.isEmpty() || photo.city.contains("°"));
    }

    private static boolean sameCoord(Double a, Double b) {
        if (a == null && b == null) {
            return true;
        }
        if (a == null || b == null) {
            return false;
        }
        return Math.abs(a - b) < 0.00001;
    }

    public static class ScanResult {
        public final int added;
        public final int refreshed;
        public final int removed;
        public final int total;

        public ScanResult(int added, int refreshed, int removed, int total) {
            this.added = added;
            this.refreshed = refreshed;
            this.removed = removed;
            this.total = total;
        }
    }
}
