package com.example.trace.util;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;

import com.amap.api.maps.model.BitmapDescriptor;
import com.amap.api.maps.model.BitmapDescriptorFactory;

public final class MapMarkerHelper {

    private static BitmapDescriptor cachedIcon;

    private MapMarkerHelper() {
    }

    public static BitmapDescriptor icon(Context context) {
        if (cachedIcon == null) {
            cachedIcon = BitmapDescriptorFactory.fromBitmap(createBitmap(context));
        }
        return cachedIcon;
    }

    private static Bitmap createBitmap(Context context) {
        float density = context.getResources().getDisplayMetrics().density;
        int width = (int) (36 * density);
        int height = (int) (48 * density);
        Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);

        float cx = width / 2f;
        float headRadius = width * 0.34f;
        float headCy = headRadius + 3 * density;
        Path pin = buildPinPath(cx, headCy, headRadius, height, density);

        Paint shadow = new Paint(Paint.ANTI_ALIAS_FLAG);
        shadow.setColor(Color.parseColor("#55000000"));
        shadow.setStyle(Paint.Style.FILL);
        canvas.save();
        canvas.translate(0, density * 1.2f);
        canvas.drawPath(pin, shadow);
        canvas.restore();

        Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        fill.setStyle(Paint.Style.FILL);
        fill.setShader(new LinearGradient(
                cx, headCy - headRadius,
                cx, height,
                new int[]{
                        Color.parseColor("#9DC4EF"),
                        Color.parseColor("#6B9BD1"),
                        Color.parseColor("#4A7BB5")
                },
                new float[]{0f, 0.55f, 1f},
                Shader.TileMode.CLAMP));
        canvas.drawPath(pin, fill);

        Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
        stroke.setStyle(Paint.Style.STROKE);
        stroke.setColor(Color.parseColor("#E8EEF5"));
        stroke.setStrokeWidth(Math.max(1.5f * density, 2f));
        canvas.drawPath(pin, stroke);

        Paint inner = new Paint(Paint.ANTI_ALIAS_FLAG);
        inner.setColor(Color.parseColor("#CCFFFFFF"));
        inner.setStyle(Paint.Style.FILL);
        canvas.drawCircle(cx, headCy - headRadius * 0.15f, headRadius * 0.28f, inner);

        return bitmap;
    }

    private static Path buildPinPath(float cx, float headCy, float headRadius,
                                     float height, float density) {
        Path path = new Path();
        float tipY = height - 1.5f * density;
        float joinY = headCy + headRadius * 0.55f;

        path.moveTo(cx, tipY);
        path.cubicTo(
                cx - headRadius * 0.15f, tipY - headRadius * 0.9f,
                cx - headRadius * 1.05f, joinY,
                cx - headRadius * 0.82f, headCy - headRadius * 0.15f);
        RectF oval = new RectF(
                cx - headRadius, headCy - headRadius,
                cx + headRadius, headCy + headRadius);
        path.arcTo(oval, 195f, 150f, false);
        path.cubicTo(
                cx + headRadius * 1.05f, joinY,
                cx + headRadius * 0.15f, tipY - headRadius * 0.9f,
                cx, tipY);
        path.close();
        return path;
    }
}
