package ph.bantaydagat;

// Incident severity levels (ordered from lowest to highest for sorting)
public enum Severity {
    LOW("Low"), MEDIUM("Medium"), HIGH("High"), CRITICAL("Critical");

    private final String label;

    Severity(String label) {
        this.label = label;
    }

    @Override
    public String toString() {
        return label;
    }
}
