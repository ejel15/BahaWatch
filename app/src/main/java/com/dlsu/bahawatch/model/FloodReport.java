package com.dlsu.bahawatch.model;

import androidx.annotation.Nullable;

/**
 * Domain model representing a crowdsourced flood report with real GPS coordinates,
 * photo provenance, weather cross-check metadata, community votes, and anti-fake-news trust status.
 */
public class FloodReport {

    /** Unconfirmed reports expire automatically after 3 hours (180 minutes). */
    public static final int EXPIRY_MINUTES = 180;
    /** Number of community fake-report flags required to auto-hide a report from the map. */
    public static final int AUTO_HIDE_FLAGS = 3;

    public static final int TRUST_UNVERIFIED = 0;
    public static final int TRUST_VERIFIED = 1;
    public static final int TRUST_DISPUTED = 2;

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
    public final boolean liveCameraPhoto;
    public final float rainfallAtReportMmH;
    public final String reporterEmail;
    public final String reporterName;
    public final boolean mine;

    public int confirmations;
    public int clears;
    public int flags;
    public final String lastFlagReason;
    /** 0 = no vote by current user, 1 = confirmed still flooded, -1 = marked cleared. */
    public int userVote;
    /** True if the currently logged-in user has already flagged this report as fake/misleading. */
    public boolean userFlagged;

    public FloodReport(int id, String street, String area, double latitude, double longitude,
                       int depth, long postedAt, String note, @Nullable String photoPath,
                       boolean liveCameraPhoto, float rainfallAtReportMmH,
                       String reporterEmail, String reporterName, boolean mine,
                       int confirmations, int clears, int flags, String lastFlagReason,
                       int userVote, boolean userFlagged) {
        this.id = id;
        this.street = street;
        this.area = area;
        this.latitude = latitude;
        this.longitude = longitude;
        this.depth = depth;
        this.postedAt = postedAt;
        this.note = note == null ? "" : note;
        this.photoPath = photoPath;
        this.liveCameraPhoto = liveCameraPhoto;
        this.rainfallAtReportMmH = rainfallAtReportMmH;
        this.reporterEmail = reporterEmail == null ? "" : reporterEmail;
        this.reporterName = reporterName;
        this.mine = mine;
        this.confirmations = confirmations;
        this.clears = clears;
        this.flags = flags;
        this.lastFlagReason = lastFlagReason == null ? "" : lastFlagReason;
        this.userVote = userVote;
        this.userFlagged = userFlagged;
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

    /** True if the report has been confirmed by at least 2 nearby users without being disputed. */
    public boolean isVerified() {
        return getTrustStatus() == TRUST_VERIFIED;
    }

    /** True if the report was submitted during dry weather (< 0.5 mm/h) and lacks 2+ confirms. */
    public boolean hasWeatherMismatch() {
        return rainfallAtReportMmH >= 0f && rainfallAtReportMmH < 0.5f && confirmations < 2;
    }

    /** Computes community trust classification used across badges and filters. */
    public int getTrustStatus() {
        if (flags >= 1 || clears >= confirmations + 2) {
            return TRUST_DISPUTED;
        }
        if (confirmations >= 2 && confirmations > clears) {
            return TRUST_VERIFIED;
        }
        return TRUST_UNVERIFIED;
    }

    public String getTrustLabel() {
        switch (getTrustStatus()) {
            case TRUST_VERIFIED:
                return "✓ Verified";
            case TRUST_DISPUTED:
                return "⚠ Disputed";
            default:
                return "Unverified";
        }
    }

    /** True when community fake flags or overwhelming "Cleared" votes hide the report from the map. */
    public boolean isSuppressedAsFakeOrCleared() {
        return flags >= AUTO_HIDE_FLAGS || (clears >= 3 && clears >= confirmations * 2);
    }

    public boolean isExpired() {
        return (isUnconfirmed() && minutesAgo() >= EXPIRY_MINUTES) || isSuppressedAsFakeOrCleared();
    }

    /** Formats remaining validity time or suppression status for the UI. */
    public String expiryText() {
        if (flags >= AUTO_HIDE_FLAGS) {
            return "Hidden · flagged as fake by " + flags + " users";
        }
        if (clears >= 3 && clears >= confirmations * 2) {
            return "Hidden · community marked area as cleared";
        }
        long left = EXPIRY_MINUTES - minutesAgo();
        if (left <= 0) return "Expired · no one confirmed it";
        long h = left / 60;
        long m = left % 60;
        return "Unconfirmed · expires in " + (h > 0 ? h + "h " : "") + m + "m";
    }
}
