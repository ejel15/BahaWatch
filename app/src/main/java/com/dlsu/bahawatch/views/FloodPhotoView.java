package com.dlsu.bahawatch.views;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.Nullable;

import java.util.Random;

/**
 * Placeholder for a report photo: a rainy street scene with water drawn at the
 * report's depth (water rises against the street sign pole). Replace with an
 * ImageView loading the real photo from Firebase Storage later.
 */
public class FloodPhotoView extends View {

    // Water surface position as a fraction of the height, per depth level
    private static final float[] WATER_TOP = {0.86f, 0.74f, 0.62f, 0.50f};
    private static final int[] BUILDING_COLORS = {0xFF5B6773, 0xFF6C7884, 0xFF4F5B66, 0xFF77838F};

    private int depth = -1;      // -1 = no water
    private long seed = 1;       // makes each report's "photo" look a little different
    private float cornerRadius;

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final RectF rect = new RectF();
    private final float dp;

    public FloodPhotoView(Context context) {
        this(context, null);
    }

    public FloodPhotoView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        dp = getResources().getDisplayMetrics().density;
        cornerRadius = 10 * dp;
    }

    public void setDepth(int depth) {
        this.depth = depth;
        invalidate();
    }

    public void setSeed(long seed) {
        this.seed = seed;
        invalidate();
    }

    public void setCornerRadiusDp(float radius) {
        cornerRadius = radius * dp;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas c) {
        super.onDraw(c);
        float w = getWidth();
        float h = getHeight();
        if (w == 0 || h == 0) return;

        c.save();
        path.reset();
        rect.set(0, 0, w, h);
        path.addRoundRect(rect, cornerRadius, cornerRadius, Path.Direction.CW);
        c.clipPath(path);

        Random rnd = new Random(seed);
        float horizon = h * 0.52f;

        // Grey rainy sky
        paint.setShader(new LinearGradient(0, 0, 0, horizon, 0xFF8A97A6, 0xFFB9C3CD, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, w, horizon, paint);
        paint.setShader(null);

        // Buildings with lit windows
        float x = -w * 0.03f;
        while (x < w) {
            float bw = w * (0.12f + rnd.nextFloat() * 0.16f);
            float bh = h * (0.16f + rnd.nextFloat() * 0.30f);
            paint.setColor(BUILDING_COLORS[rnd.nextInt(BUILDING_COLORS.length)]);
            c.drawRect(x, horizon - bh, x + bw, horizon, paint);
            paint.setColor(0x40FFF3C4);
            float win = Math.max(2 * dp, bw / 9f);
            for (float wy = horizon - bh + win; wy < horizon - win * 2; wy += win * 2.2f) {
                for (float wx = x + win; wx < x + bw - win; wx += win * 2.2f) {
                    if (rnd.nextFloat() < 0.6f) c.drawRect(wx, wy, wx + win, wy + win, paint);
                }
            }
            x += bw + w * 0.01f;
        }

        // Road
        paint.setColor(0xFF3E444A);
        c.drawRect(0, horizon, w, h, paint);
        // Center lane dashes, wider towards the bottom (fake perspective)
        paint.setColor(0xFFD9D2B0);
        for (float y = horizon + 4 * dp; y < h; y += 14 * dp) {
            float t = (y - horizon) / (h - horizon);
            float half = dp * (0.6f + t * 2.2f);
            c.drawRect(w / 2f - half, y, w / 2f + half, y + 6 * dp * (0.5f + t), paint);
        }

        // Street sign pole — water level against it shows depth
        float px = w * 0.74f;
        paint.setColor(0xFFCDD3D8);
        c.drawRect(px - 2 * dp, h * 0.30f, px + 2 * dp, h * 0.97f, paint);
        paint.setColor(0xFF2E7D32);
        c.drawRoundRect(px - 16 * dp, h * 0.30f, px + 16 * dp, h * 0.30f + 11 * dp, 2 * dp, 2 * dp, paint);

        // Flood water with a wavy surface
        if (depth >= 0 && depth < WATER_TOP.length) {
            float top = h * WATER_TOP[depth];
            float amp = 3 * dp;
            float step = w / 8f;
            path.reset();
            path.moveTo(0, top);
            int i = 0;
            for (float wx = 0; wx < w; wx += step) {
                path.quadTo(wx + step / 2f, top + (i % 2 == 0 ? -amp : amp), wx + step, top);
                i++;
            }
            path.lineTo(w, h);
            path.lineTo(0, h);
            path.close();
            paint.setColor(0xE0587B98);
            c.drawPath(path, paint);
            // reflections
            paint.setColor(0x40FFFFFF);
            for (int k = 0; k < 6; k++) {
                float ry = top + (h - top) * (0.2f + rnd.nextFloat() * 0.7f);
                float rx = rnd.nextFloat() * w;
                c.drawRect(rx, ry, rx + w * 0.12f, ry + dp, paint);
            }
        }

        // Rain streaks
        paint.setColor(0x50FFFFFF);
        paint.setStrokeWidth(dp);
        for (int k = 0; k < 70; k++) {
            float rx = rnd.nextFloat() * w;
            float ry = rnd.nextFloat() * h;
            c.drawLine(rx, ry, rx - 3 * dp, ry + 10 * dp, paint);
        }

        c.restore();
    }
}
