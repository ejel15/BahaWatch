package com.dlsu.bahawatch.model;

/**
 * One crowdsourced flood report.
 *
 * mapX / mapY are positions (0..1) on the prototype map. When Google Maps is
 * added, replace them with real latitude / longitude.
 */
public class FloodReport {

    /** Reports with zero confirmations disappear after this many minutes. */
    public static final int EXPIRY_MINUTES = 180;

    public final int id;
    public final String street;
    public final String area;
    public final float mapX;
    public final float mapY;
    public final int depth;
    public final long postedAt;        // epoch millis
    public final String note;          // may be empty
    public final String reporterName;  // null when the report is the current user's
    public final boolean mine;

    public int confirmations;          // "still flooded" votes
    public int clears;                 // "cleared" votes
    public int userVote;               // 0 = none, 1 = confirmed, -1 = marked cleared

    public FloodReport(int id, String street, String area, float mapX, float mapY, int depth,
                       long postedAt, String note, int confirmations, int clears,
                       String reporterName, boolean mine) {
        this.id = id;
        this.street = street;
        this.area = area;
        this.mapX = mapX;
        this.mapY = mapY;
        this.depth = depth;
        this.postedAt = postedAt;
        this.note = note;
        this.confirmations = confirmations;
        this.clears = clears;
        this.reporterName = reporterName;
        this.mine = mine;
    }

    public long minutesAgo() {
        return (System.currentTimeMillis() - postedAt) / 60000L;
    }

    public String timeAgo() {
        long m = minutesAgo();
        if (m < 1) return "Just now";
        if (m < 60) return m + " min ago";
        long h = m / 60;
        return h + (h == 1 ? " hr ago" : " hrs ago");
    }

    public boolean isUnconfirmed() {
        return confirmations == 0;
    }

    public boolean isExpired() {
        return isUnconfirmed() && minutesAgo() >= EXPIRY_MINUTES;
    }

    /** e.g. "Unconfirmed · expires in 1h 10m" */
    public String expiryText() {
        long left = EXPIRY_MINUTES - minutesAgo();
        if (left <= 0) return "Expired · no one confirmed it";
        long h = left / 60;
        long m = left % 60;
        return "Unconfirmed · expires in " + (h > 0 ? h + "h " : "") + m + "m";
    }

    public void vote(int vote) {
        userVote = vote;
        if (vote > 0) confirmations++;
        else clears++;
    }
}
