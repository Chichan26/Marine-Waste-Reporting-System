package ph.bantaydagat;

// Categories of marine waste used in forms, filters, and charts
public enum WasteCategory {
    PLASTIC("Plastic"), FISHING_GEAR("Fishing gear"), OIL_CHEMICAL("Oil / chemical"),
    GLASS_METAL("Glass / metal"), ORGANIC("Organic"), OTHER("Other");

    private final String label;

    WasteCategory(String label) {
        this.label = label;
    }

    @Override
    public String toString() {
        return label;
    }
}
