package ph.bantaydagat;

// Text-only report without a photo or video attachment
public final class TextReport extends Report {
    private static final long serialVersionUID = 1L;

    public TextReport(Location location, Severity severity, String reporterId,
                      WasteCategory category, String description) {
        super(location, severity, reporterId, category, description);
    }

    @Override
    public void validate() throws InvalidReportException {
        validateFields();
        if (getDescription() == null || getDescription().isBlank()) {
            throw new InvalidReportException("Enter a description.");
        }
    }
}
