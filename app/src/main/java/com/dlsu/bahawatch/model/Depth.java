package com.dlsu.bahawatch.model;

import android.content.Context;

import androidx.core.content.ContextCompat;

import com.dlsu.bahawatch.R;

/**
 * The four standardized flood depth levels based on the MMDA flood gauge.
 * Stored as plain ints (0-3) in Room SQLite for compact persistence and filtering.
 */
public final class Depth {

    public static final int ANKLE = 0;
    public static final int KNEE = 1;
    public static final int WAIST = 2;
    public static final int IMPASSABLE = 3;

    public static final int COUNT = 4;

    private static final String[] LABELS = {
            "Ankle-deep", "Knee-deep", "Waist-deep", "Impassable"
    };

    private static final String[] DESCRIPTIONS = {
            "About 8 in (20 cm) · Passable to all vehicles",
            "About 19 in (48 cm) · Not passable to light vehicles",
            "About 37 in (94 cm) · Not passable to any vehicle",
            "Chest-deep & above · Dangerous current, avoid area"
    };

    private static final String[] VEHICLE_GUIDES = {
            "Sedans, motorcycles, jeepneys, and buses can pass cautiously.",
            "Avoid driving sedans or motorcycles. High-clearance SUVs/trucks only.",
            "Road closed to all types of vehicles. Do not attempt to wade.",
            "Extreme hazard. Seek higher ground or proceed to nearest evacuation center."
    };

    private static final int[] COLOR_RES = {
            R.color.depth_ankle, R.color.depth_knee, R.color.depth_waist, R.color.depth_impassable
    };

    private Depth() { }

    public static int clamp(int depth) {
        return Math.max(0, Math.min(COUNT - 1, depth));
    }

    public static String label(int depth) {
        return LABELS[clamp(depth)];
    }

    public static String description(int depth) {
        return DESCRIPTIONS[clamp(depth)];
    }

    public static String vehicleGuide(int depth) {
        return VEHICLE_GUIDES[clamp(depth)];
    }

    public static int color(Context context, int depth) {
        return ContextCompat.getColor(context, COLOR_RES[clamp(depth)]);
    }
}
