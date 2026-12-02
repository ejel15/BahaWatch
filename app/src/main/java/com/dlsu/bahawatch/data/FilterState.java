package com.dlsu.bahawatch.data;

import com.dlsu.bahawatch.model.Depth;
import com.dlsu.bahawatch.model.FloodReport;

import java.util.Locale;

/** Current filters on the Floods tab, including Verified-Only anti-fake-news mode. */
public final class FilterState {

    public static final boolean[] depths = {true, true, true, true};
    /** 0 = any time, otherwise only reports posted within this many minutes. */
    public static int withinMinutes = 0;
    /** When true, hides unverified and disputed reports so only community-verified floods show. */
    public static boolean verifiedOnly = false;
    public static boolean showList = false;

    private FilterState() { }

    public static void reset() {
        for (int i = 0; i < depths.length; i++) depths[i] = true;
        withinMinutes = 0;
        verifiedOnly = false;
    }

    public static int activeCount() {
        int count = 0;
        for (boolean d : depths) {
            if (!d) { count++; break; }
        }
        if (withinMinutes > 0) count++;
        if (verifiedOnly) count++;
        return count;
    }

    public static boolean matches(FloodReport r, String query) {
        if (!depths[r.depth]) return false;
        if (withinMinutes > 0 && r.minutesAgo() > withinMinutes) return false;
        if (verifiedOnly && !r.isVerified()) return false;
        if (query != null && !query.trim().isEmpty()) {
            String q = query.trim().toLowerCase(Locale.ROOT);
            return r.street.toLowerCase(Locale.ROOT).contains(q)
                    || r.area.toLowerCase(Locale.ROOT).contains(q);
        }
        return true;
    }

    /** Formats a short summary of active filters for the Flood Dashboard subtitle. */
    public static String summary() {
        StringBuilder sb = new StringBuilder();
        boolean allDepths = true;
        for (boolean d : depths) allDepths &= d;
        if (!allDepths) {
            for (int i = 0; i < Depth.COUNT; i++) {
                if (depths[i]) {
                    if (sb.length() > 0) sb.append(", ");
                    sb.append(Depth.label(i));
                }
            }
            if (sb.length() == 0) sb.append("No depths selected");
        }
        if (withinMinutes > 0) {
            if (sb.length() > 0) sb.append(" · ");
            sb.append(withinMinutes == 60 ? "last hour" : "last " + (withinMinutes / 60) + " hours");
        }
        if (verifiedOnly) {
            if (sb.length() > 0) sb.append(" · ");
            sb.append("Verified only");
        }
        return sb.toString();
    }
}
