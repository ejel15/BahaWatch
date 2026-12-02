package com.dlsu.bahawatch.model;

import androidx.annotation.Nullable;

/**
 * Domain model representing a crowdsourced flood report with real GPS coordinates,
 * optional captured photo file path, community verification counts, and expiry logic.
 */
public class FloodReport {

    /** Unconfirmed reports expire automatically after 3 hours (180 minutes). */
    public static final int EXPIRY_MINUTES = 180;

    public final int id;
    public final String street;
    public final String area;
    public final double latitude;
    public final double longitude;
    public int depth;
    public final long postedAt;
    public String note;
    @Nullable
    public final String photoPath;
    public final String reporterEmail;
    public final String reporterName;
    public final boolean mine;

    public int confirmations;
    public int clears;
    /** 0 = no vote by current user, 1 = confirmed still flooded, -1 = marked cleared. */
    public int userVote;

    public FloodReport(int id, String street, String area, double latitude, double longitude,
                       int depth, long postedAt, String note, @Nullable String photoPath,
                       String reporterEmail, String reporterName, boolean mine,
                       int confirmations, int clears, int userVote) {
        this.id = id;
        this.street = street;
        this.area = area;
        this.latitude = latitude;
        this.longitude = longitude;
        this.depth = depth;
        this.postedAt = postedAt;
        this.note = note == null ? "" : note;
        this.photoPath = photoPath;
        this.reporterEmail = reporterEmail == null ? "" : reporterEmail;
        this.reporterName = reporterName;
        this.mine = mine;
        this.confirmations = confirmations;
        this.clears = clears;
        this.userVote = userVote;
    }

    public long minutesAgo() {
        return Math.max(0, (System.currentTimeMillis() - postedAt) / 60000L);
    }

    public String timeAgo() {
        long m = minutesAgo();
        if (m < 1) return "Just now";
        if (m < 60) return m + " min ago";
        long h = m / 60;
        if (h < 24) return h + (h == 1 ? " hr ago" : " hrs ago");
        long d = h / 24;
        return d + (d == 1 ? " day ago" : " days ago");
    }

    public boolean isUnconfirmed() {
        return confirmations == 0;
    }

    public boolean isExpired() {
        return isUnconfirmed() && minutesAgo() >= EXPIRY_MINUTES;
    }

    /** Formats remaining validity time for unconfirmed reports. */
    public String expiryText() {
        long left = EXPIRY_MINUTES - minutesAgo();
        if (left <= 0) return "Expired · no one confirmed it";
        long h = left / 60;
        long m = left % 60;
        return "Unconfirmed · expires in " + (h > 0 ? h + "h " : "") + m + "m";
    }
}
