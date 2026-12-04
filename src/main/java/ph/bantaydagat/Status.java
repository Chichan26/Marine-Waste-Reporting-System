package ph.bantaydagat;

// Incident lifecycle states
public enum Status {
    SUBMITTED("Submitted"), UNDER_REVIEW("Under Review"),
    DISPATCHED("Dispatched"), RESOLVED("Resolved");

    private final String label;

    Status(String label) {
        this.label = label;
    }

    // Returns the next allowed status, or null if already resolved
    public Status next() {
        return switch (this) {
            case SUBMITTED -> UNDER_REVIEW;
            case UNDER_REVIEW -> DISPATCHED;
            case DISPATCHED -> RESOLVED;
            case RESOLVED -> null;
        };
    }

    @Override
    public String toString() {
        return label;
    }
}
