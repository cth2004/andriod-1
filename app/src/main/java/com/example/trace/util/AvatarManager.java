package com.example.trace.util;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.widget.ImageView;

import com.example.trace.R;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;

public final class AvatarManager {

    private static final int AVATAR_SIZE = 256;
    private static final int JPEG_QUALITY = 85;

    private AvatarManager() {
    }

    public static File getAvatarFile(Context context) {
        long userId = TokenManager.getUserId();
        String name = userId > 0 ? "avatar_" + userId + ".jpg" : "avatar_guest.jpg";
        return new File(context.getFilesDir(), name);
    }

    public static void loadInto(ImageView imageView, Context context) {
        imageView.setScaleType(ImageView.ScaleType.CENTER_CROP);
        File file = getAvatarFile(context);
        if (file.exists()) {
            imageView.setBackground(null);
            imageView.setImageDrawable(null);
            Bitmap bitmap = BitmapFactory.decodeFile(file.getAbsolutePath());
            if (bitmap != null) {
                imageView.setImageBitmap(bitmap);
            }
        } else {
            imageView.setImageBitmap(null);
            imageView.setBackgroundResource(R.drawable.bg_avatar_ring);
            imageView.setImageResource(R.drawable.ic_avatar_placeholder);
        }
    }

    public static boolean saveFromUri(Context context, Uri uri) {
        try (InputStream in = context.getContentResolver().openInputStream(uri)) {
            if (in == null) {
                return false;
            }
            Bitmap decoded = BitmapFactory.decodeStream(in);
            if (decoded == null) {
                return false;
            }
            Bitmap square = cropSquare(decoded);
            Bitmap scaled = Bitmap.createScaledBitmap(square, AVATAR_SIZE, AVATAR_SIZE, true);
            if (square != decoded) {
                square.recycle();
            }
            if (scaled != square) {
                decoded.recycle();
            }
            File outFile = getAvatarFile(context);
            if (outFile.exists()) {
                // 先删再写，避免部分机型缓存同一文件路径的图片
                //noinspection ResultOfMethodCallIgnored
                outFile.delete();
            }
            try (FileOutputStream fos = new FileOutputStream(outFile)) {
                scaled.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, fos);
            }
            scaled.recycle();
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    public static String toBase64(Context context) {
        File file = getAvatarFile(context);
        if (!file.exists()) {
            return null;
        }
        Bitmap bitmap = BitmapFactory.decodeFile(file.getAbsolutePath());
        if (bitmap == null) {
            return null;
        }
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, bos);
        bitmap.recycle();
        return android.util.Base64.encodeToString(bos.toByteArray(), android.util.Base64.NO_WRAP);
    }

    public static void saveFromBase64(Context context, String base64) {
        if (base64 == null || base64.isEmpty()) {
            return;
        }
        byte[] bytes = android.util.Base64.decode(base64, android.util.Base64.DEFAULT);
        File file = getAvatarFile(context);
        try (FileOutputStream fos = new FileOutputStream(file)) {
            fos.write(bytes);
        } catch (IOException ignored) {
        }
    }

    private static Bitmap cropSquare(Bitmap source) {
        int size = Math.min(source.getWidth(), source.getHeight());
        int x = (source.getWidth() - size) / 2;
        int y = (source.getHeight() - size) / 2;
        return Bitmap.createBitmap(source, x, y, size, size);
    }
}
