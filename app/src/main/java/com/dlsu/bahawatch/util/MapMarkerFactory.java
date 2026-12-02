package com.dlsu.bahawatch.util;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;

import androidx.core.content.ContextCompat;

import com.dlsu.bahawatch.R;

/**
 * Generates crisp, density-scaled Drawable map markers for OpenStreetMap (osmdroid):
 * flood depth pins, user GPS location dot, and evacuation shelter shields.
 */
public final class MapMarkerFactory {

    private MapMarkerFactory() { }

    /** Creates a colored teardrop pin for a flood report. */
    public static Drawable floodPin(Context context, int color, boolean selected) {
        float dp = context.getResources().getDisplayMetrics().density;
        float radius = (selected ? 14f : 10f) * dp;
        int w = (int) Math.ceil(radius * 2.6f);
        int h = (int) Math.ceil(radius * 3.2f);

        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
        stroke.setStyle(Paint.Style.STROKE);

        float cx = w / 2f;
        float tipY = h - 2 * dp;
        float cy = tipY - radius * 1.65f;

        // Ground shadow
        fill.setColor(0x44000000);
        c.drawOval(cx - radius * 0.55f, tipY - 2 * dp, cx + radius * 0.55f, tipY + 1.5f * dp, fill);

        // Pin tail + circle
        fill.setColor(color);
        Path tail = new Path();
        tail.moveTo(cx, tipY);
        tail.lineTo(cx - radius * 0.82f, cy + radius * 0.5f);
        tail.lineTo(cx + radius * 0.82f, cy + radius * 0.5f);
        tail.close();
        c.drawPath(tail, fill);
        c.drawCircle(cx, cy, radius, fill);

        // Crisp white border & inner dot
        stroke.setColor(0xFFFFFFFF);
        stroke.setStrokeWidth(2.2f * dp);
        c.drawCircle(cx, cy, radius, stroke);

        fill.setColor(0xFFFFFFFF);
        c.drawCircle(cx, cy, radius * 0.36f, fill);

        return new BitmapDrawable(context.getResources(), bmp);
    }

    /** Creates a blue halo dot representing the user's current GPS position. */
    public static Drawable userLocationDot(Context context) {
        float dp = context.getResources().getDisplayMetrics().density;
        int size = (int) Math.ceil(32 * dp);
        Bitmap bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        float center = size / 2f;

        int blue = ContextCompat.getColor(context, R.color.user_blue);
        p.setColor((blue & 0x00FFFFFF) | 0x38000000);
        c.drawCircle(center, center, 14 * dp, p);

        p.setColor(0xFFFFFFFF);
        c.drawCircle(center, center, 8 * dp, p);

        p.setColor(blue);
        c.drawCircle(center, center, 6 * dp, p);

        return new BitmapDrawable(context.getResources(), bmp);
    }

    /** Creates a teal rounded badge pin for an evacuation shelter / safe zone. */
    public static Drawable shelterPin(Context context) {
        float dp = context.getResources().getDisplayMetrics().density;
        int size = (int) Math.ceil(30 * dp);
        Bitmap bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        float center = size / 2f;

        int teal = ContextCompat.getColor(context, R.color.shelter_green);
        p.setColor(0xFFFFFFFF);
        c.drawCircle(center, center, 13 * dp, p);

        p.setColor(teal);
        c.drawCircle(center, center, 11 * dp, p);

        // White "+" safety cross inside the shelter badge
        p.setColor(0xFFFFFFFF);
        float barW = 2.6f * dp;
        float barLen = 6.2f * dp;
        c.drawRect(center - barW / 2f, center - barLen, center + barW / 2f, center + barLen, p);
        c.drawRect(center - barLen, center - barW / 2f, center + barLen, center + barW / 2f, p);

        return new BitmapDrawable(context.getResources(), bmp);
    }
}
