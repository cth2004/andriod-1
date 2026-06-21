package com.example.trace.util;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.widget.ImageView;

import java.io.InputStream;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class PhotoThumbLoader {

    private static final ExecutorService EXECUTOR = Executors.newFixedThreadPool(2);

    private PhotoThumbLoader() {
    }

    public static void load(ImageView imageView, String contentUri, int targetPx) {
        if (contentUri == null || contentUri.isEmpty()) {
            imageView.setImageDrawable(null);
            return;
        }
        imageView.setTag(contentUri);
        EXECUTOR.execute(() -> {
            Bitmap bitmap = decode(imageView.getContext(), contentUri, targetPx);
            imageView.post(() -> {
                Object tag = imageView.getTag();
                if (tag != null && contentUri.contentEquals(tag.toString())) {
                    imageView.setImageBitmap(bitmap);
                }
            });
        });
    }

    public static void clear(ImageView imageView) {
        imageView.setTag(null);
        imageView.setImageDrawable(null);
    }

    private static Bitmap decode(Context context, String contentUri, int targetPx) {
        try {
            Uri uri = Uri.parse(contentUri);
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            readStream(context, uri, bounds);
            bounds.inJustDecodeBounds = false;
            bounds.inSampleSize = calculateSampleSize(
                    bounds.outWidth, bounds.outHeight, targetPx);
            return readStream(context, uri, bounds);
        } catch (Exception ignored) {
            return null;
        }
    }

    private static Bitmap readStream(Context context, Uri uri, BitmapFactory.Options options)
            throws Exception {
        try (InputStream in = context.getContentResolver().openInputStream(uri)) {
            if (in == null) {
                return null;
            }
            return BitmapFactory.decodeStream(in, null, options);
        }
    }

    private static int calculateSampleSize(int width, int height, int targetPx) {
        if (width <= 0 || height <= 0) {
            return 1;
        }
        int max = Math.max(width, height);
        int sample = 1;
        while (max / sample > targetPx * 2) {
            sample *= 2;
        }
        return sample;
    }
}
