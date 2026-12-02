package com.dlsu.bahawatch.model;

import android.content.Context;

import androidx.core.content.ContextCompat;

import com.dlsu.bahawatch.R;

/**
 * The four flood depth levels from the proposal.
 * Stored as plain ints (0-3) so they are easy to save in Firebase later.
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

    // Rough guide for users, loosely based on the MMDA flood gauge
    private static final String[] DESCRIPTIONS = {
            "About 8 in · passable to most vehicles",
            "About 19 in · not passable to light vehicles",
            "About 37 in · not passable to any vehicle",
            "Above the waist · avoid the area"
    };

    private static final int[] COLOR_RES = {
            R.color.depth_ankle, R.color.depth_knee, R.color.depth_waist, R.color.depth_impassable
    };

    private Depth() { }

    public static String label(int depth) {
        return LABELS[depth];
    }

    public static String description(int depth) {
        return DESCRIPTIONS[depth];
    }

    public static int color(Context context, int depth) {
        return ContextCompat.getColor(context, COLOR_RES[depth]);
    }
}
