package pt.henrique.bettermotds.ping;

public record MotdEntry(String line1, String line2, String icon) {
    public MotdEntry {
        line1 = line1 == null ? "" : line1;
        line2 = line2 == null ? "" : line2;
        // icon can be null (use default)
    }

    // Constructor for backward compatibility (no icon)
    public MotdEntry(String line1, String line2) {
        this(line1, line2, null);
    }
}

