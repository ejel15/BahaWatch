package com.dlsu.bahawatch.views;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.dlsu.bahawatch.R;
import com.dlsu.bahawatch.data.MockData;
import com.dlsu.bahawatch.model.Depth;
import com.dlsu.bahawatch.model.FloodReport;
import com.dlsu.bahawatch.model.SavedPlace;

import java.util.ArrayList;
import java.util.List;

/**
 * A hand-drawn stand-in for Google Maps so the prototype works without an API key.
 * Draws a simplified Manila (bay, Pasig River, major roads), saved-place alert
 * circles, the user's location, and one colored pin per flood report.
 *
 * Later: swap this view for a SupportMapFragment and add a Marker per report.
 */
public class FloodMapView extends View {

    public interface OnPinClickListener {
        /** Called with the tapped report, or null when empty map space is tapped. */
        void onPinClick(@Nullable FloodReport report);
    }

    // Road lines as {x1, y1, x2, y2} in 0..1 map coordinates
    private static final float[][] ROADS = {
            {0.30f, 0.48f, 0.30f, 1.00f},
            {0.32f, 0.00f, 0.32f, 0.47f},
            {0.20f, 0.45f, 0.72f, 0.15f},
            {0.44f, 0.38f, 0.92f, 0.00f},
            {0.12f, 0.49f, 0.14f, 1.00f},
            {0.62f, 0.00f, 0.63f, 0.52f},
            {0.13f, 0.66f, 0.92f, 0.62f},
    };
    private static final String[] ROAD_NAMES = {
            "Taft Ave", "Rizal Ave", "España Blvd", "Quezon Ave",
            "Roxas Blvd", "Araneta Ave", "Pres. Quirino Ave"
    };

    private final List<FloodReport> reports = new ArrayList<>();
    private final List<SavedPlace> places = new ArrayList<>();
    private OnPinClickListener listener;
    private FloodReport selected;

    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final float dp;

    private final int cLand, cGrid, cWater, cWaterLabel, cRoad, cRoadOutline, cLabel, cUser, cPlace;

    public FloodMapView(Context context) {
        this(context, null);
    }

    public FloodMapView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        dp = getResources().getDisplayMetrics().density;
        cLand = ContextCompat.getColor(context, R.color.map_land);
        cGrid = ContextCompat.getColor(context, R.color.map_grid);
        cWater = ContextCompat.getColor(context, R.color.map_water);
        cWaterLabel = ContextCompat.getColor(context, R.color.map_water_label);
        cRoad = ContextCompat.getColor(context, R.color.map_road);
        cRoadOutline = ContextCompat.getColor(context, R.color.map_road_outline);
        cLabel = ContextCompat.getColor(context, R.color.map_label);
        cUser = ContextCompat.getColor(context, R.color.user_blue);
        cPlace = ContextCompat.getColor(context, R.color.brand_blue);

        stroke.setStyle(Paint.Style.STROKE);
        stroke.setStrokeCap(Paint.Cap.ROUND);
        text.setTextAlign(Paint.Align.CENTER);
        setContentDescription("Flood map");
    }

    public void setReports(List<FloodReport> list) {
        reports.clear();
        reports.addAll(list);
        if (selected != null && !reports.contains(selected)) selected = null;
        invalidate();
    }

    public void setSavedPlaces(List<SavedPlace> list) {
        places.clear();
        places.addAll(list);
        invalidate();
    }

    public void setSelected(@Nullable FloodReport report) {
        selected = report;
        invalidate();
    }

    public void setOnPinClickListener(OnPinClickListener l) {
        listener = l;
    }

    @Override
    protected void onDraw(Canvas c) {
        super.onDraw(c);
        float w = getWidth();
        float h = getHeight();
        if (w == 0 || h == 0) return;

        // Land + light street grid
        c.drawColor(cLand);
        stroke.setPathEffect(null);
        stroke.setColor(cGrid);
        stroke.setStrokeWidth(dp);
        for (int i = 1; i < 10; i++) c.drawLine(w * i / 10f, 0, w * i / 10f, h, stroke);
        for (int i = 1; i < 12; i++) c.drawLine(0, h * i / 12f, w, h * i / 12f, stroke);

        // Manila Bay on the left edge
        fill.setColor(cWater);
        path.reset();
        path.moveTo(0, 0);
        path.lineTo(w * 0.08f, 0);
        path.cubicTo(w * 0.06f, h * 0.3f, w * 0.10f, h * 0.6f, w * 0.07f, h);
        path.lineTo(0, h);
        path.close();
        c.drawPath(path, fill);

        // Pasig River across the middle
        stroke.setColor(cWater);
        stroke.setStrokeWidth(10 * dp);
        path.reset();
        path.moveTo(w * 0.07f, h * 0.50f);
        path.cubicTo(w * 0.35f, h * 0.43f, w * 0.60f, h * 0.58f, w, h * 0.47f);
        c.drawPath(path, stroke);

        // Roads: outline first, then white fill
        for (float[] r : ROADS) {
            stroke.setColor(cRoadOutline);
            stroke.setStrokeWidth(8 * dp);
            c.drawLine(r[0] * w, r[1] * h, r[2] * w, r[3] * h, stroke);
        }
        for (float[] r : ROADS) {
            stroke.setColor(cRoad);
            stroke.setStrokeWidth(5 * dp);
            c.drawLine(r[0] * w, r[1] * h, r[2] * w, r[3] * h, stroke);
        }

        // Road labels, rotated along each road
        text.setColor(cLabel);
        text.setTextSize(10 * dp);
        text.setTypeface(Typeface.DEFAULT);
        for (int i = 0; i < ROADS.length; i++) {
            float[] r = ROADS[i];
            float x1 = r[0] * w, y1 = r[1] * h, x2 = r[2] * w, y2 = r[3] * h;
            float angle = (float) Math.toDegrees(Math.atan2(y2 - y1, x2 - x1));
            if (angle > 90) angle -= 180;
            if (angle < -90) angle += 180;
            float t = 0.62f; // place label a bit past the middle so it avoids pins
            float mx = x1 + (x2 - x1) * t;
            float my = y1 + (y2 - y1) * t;
            c.save();
            c.rotate(angle, mx, my);
            c.drawText(ROAD_NAMES[i], mx, my - 6 * dp, text);
            c.restore();
        }

        // Water labels
        text.setColor(cWaterLabel);
        text.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.ITALIC));
        c.drawText("Pasig River", w * 0.80f, h * 0.53f, text);
        c.save();
        c.rotate(-90, w * 0.035f, h * 0.3f);
        c.drawText("Manila Bay", w * 0.035f, h * 0.3f + 4 * dp, text);
        c.restore();

        // Saved places: dashed alert radius circles
        text.setTypeface(Typeface.DEFAULT_BOLD);
        for (SavedPlace p : places) {
            float px = p.mapX * w, py = p.mapY * h;
            float radius = p.radiusKm / MockData.MAP_KM * w;
            fill.setColor((cPlace & 0x00FFFFFF) | 0x14000000);
            c.drawCircle(px, py, radius, fill);
            stroke.setColor((cPlace & 0x00FFFFFF) | 0x99000000);
            stroke.setStrokeWidth(1.5f * dp);
            stroke.setPathEffect(new DashPathEffect(new float[]{6 * dp, 4 * dp}, 0));
            c.drawCircle(px, py, radius, stroke);
            stroke.setPathEffect(null);
            text.setColor(cPlace);
            c.drawText(p.name, px, py - radius - 4 * dp, text);
        }

        // You are here
        float ux = MockData.USER_X * w, uy = MockData.USER_Y * h;
        fill.setColor((cUser & 0x00FFFFFF) | 0x33000000);
        c.drawCircle(ux, uy, 14 * dp, fill);
        fill.setColor(0xFFFFFFFF);
        c.drawCircle(ux, uy, 8 * dp, fill);
        fill.setColor(cUser);
        c.drawCircle(ux, uy, 6 * dp, fill);

        // Pins (selected one last so it sits on top)
        for (FloodReport r : reports) {
            if (r != selected) drawPin(c, r.mapX * w, r.mapY * h, Depth.color(getContext(), r.depth), false);
        }
        if (selected != null) {
            drawPin(c, selected.mapX * w, selected.mapY * h, Depth.color(getContext(), selected.depth), true);
        }
    }

    private void drawPin(Canvas c, float x, float y, int color, boolean big) {
        float r = (big ? 13 : 9) * dp;
        float cy = y - r * 1.6f;
        // shadow
        fill.setColor(0x33000000);
        c.drawOval(x - r * 0.6f, y - r * 0.2f, x + r * 0.6f, y + r * 0.2f, fill);
        // body
        fill.setColor(color);
        path.reset();
        path.moveTo(x, y);
        path.lineTo(x - r * 0.8f, cy + r * 0.55f);
        path.lineTo(x + r * 0.8f, cy + r * 0.55f);
        path.close();
        c.drawPath(path, fill);
        c.drawCircle(x, cy, r, fill);
        // white border + center dot
        stroke.setColor(0xFFFFFFFF);
        stroke.setStrokeWidth(2 * dp);
        c.drawCircle(x, cy, r, stroke);
        fill.setColor(0xFFFFFFFF);
        c.drawCircle(x, cy, r * 0.38f, fill);
    }

    @Nullable
    private FloodReport findPinAt(float tx, float ty) {
        float w = getWidth(), h = getHeight();
        float touchRadius = 24 * dp;
        FloodReport best = null;
        double bestDist = Double.MAX_VALUE;
        for (FloodReport r : reports) {
            float px = r.mapX * w;
            float py = r.mapY * h - 14 * dp; // center of the pin head
            double d = Math.hypot(tx - px, ty - py);
            if (d < touchRadius && d < bestDist) {
                bestDist = d;
                best = r;
            }
        }
        return best;
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (event.getAction() == MotionEvent.ACTION_DOWN) return true;
        if (event.getAction() == MotionEvent.ACTION_UP) {
            FloodReport hit = findPinAt(event.getX(), event.getY());
            performClick();
            setSelected(hit);
            if (listener != null) listener.onPinClick(hit);
            return true;
        }
        return super.onTouchEvent(event);
    }

    @Override
    public boolean performClick() {
        return super.performClick();
    }
}
