package com.example.trace.data.scanner;

import android.content.Context;
import android.net.Uri;
import android.os.Build;
import android.provider.MediaStore;

import androidx.exifinterface.media.ExifInterface;

import com.example.trace.data.local.entity.PhotoEntity;

import java.io.InputStream;

final class ExifGpsReader {

    private ExifGpsReader() {
    }

    static void fillFromExif(Context context, Uri uri, PhotoEntity photo) {
        Uri readUri = uri;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            try {
                readUri = MediaStore.setRequireOriginal(uri);
            } catch (UnsupportedOperationException ignored) {
                readUri = uri;
            }
        }

        try (InputStream in = context.getContentResolver().openInputStream(readUri)) {
            if (in == null) {
                return;
            }
            ExifInterface exif = new ExifInterface(in);

            float[] latLong = new float[2];
            if (exif.getLatLong(latLong)) {
                photo.latitude = (double) latLong[0];
                photo.longitude = (double) latLong[1];
            } else {
                readGpsManual(exif, photo);
            }

            long exifTime = ExifTimeParser.parse(exif.getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL));
            if (exifTime <= 0) {
                exifTime = ExifTimeParser.parse(exif.getAttribute(ExifInterface.TAG_DATETIME));
            }
            if (exifTime <= 0) {
                exifTime = ExifTimeParser.parse(exif.getAttribute(ExifInterface.TAG_GPS_DATESTAMP));
            }
            if (exifTime > 0) {
                photo.takenAt = exifTime;
            }
        } catch (Exception ignored) {
        }
    }

    private static void readGpsManual(ExifInterface exif, PhotoEntity photo) {
        String lat = exif.getAttribute(ExifInterface.TAG_GPS_LATITUDE);
        String latRef = exif.getAttribute(ExifInterface.TAG_GPS_LATITUDE_REF);
        String lon = exif.getAttribute(ExifInterface.TAG_GPS_LONGITUDE);
        String lonRef = exif.getAttribute(ExifInterface.TAG_GPS_LONGITUDE_REF);
        if (lat == null || lon == null) {
            return;
        }
        try {
            photo.latitude = convertToDegree(lat, latRef);
            photo.longitude = convertToDegree(lon, lonRef);
        } catch (Exception ignored) {
        }
    }

    /** 解析 EXIF 度分秒格式，如 "31/1,14/1,1234/100" */
    private static double convertToDegree(String value, String ref) {
        String[] parts = value.split(",");
        double degree = rational(parts, 0);
        double minute = rational(parts, 1);
        double second = rational(parts, 2);
        double result = degree + minute / 60.0 + second / 3600.0;
        if ("S".equalsIgnoreCase(ref) || "W".equalsIgnoreCase(ref)) {
            result = -result;
        }
        return result;
    }

    private static double rational(String[] parts, int index) {
        if (index >= parts.length) {
            return 0;
        }
        String[] frac = parts[index].trim().split("/");
        if (frac.length == 2) {
            double den = Double.parseDouble(frac[1]);
            if (den == 0) {
                return 0;
            }
            return Double.parseDouble(frac[0]) / den;
        }
        return Double.parseDouble(parts[index]);
    }
}
