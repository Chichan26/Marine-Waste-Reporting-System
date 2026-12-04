package ph.bantaydagat;

// Report with a photo or video attachment stored in uploads/
public final class MediaReport extends Report {
    private static final long serialVersionUID = 1L;
    private final String mediaPath;

    public MediaReport(Location location, Severity severity, String reporterId,
                       WasteCategory category, String description, String mediaPath) {
        super(location, severity, reporterId, category, description);
        this.mediaPath = mediaPath;
    }

    // Media reports require both a description and a saved upload path
    @Override
    public void validate() throws InvalidReportException {
        validateFields();
        if (getDescription() == null || getDescription().isBlank()) {
            throw new InvalidReportException("Enter a description for the attachment.");
        }
        if (mediaPath == null || !mediaPath.startsWith("uploads/") || mediaPath.length() <= 8) {
            throw new InvalidReportException("Choose a photo or video to attach.");
        }
    }

    @Override
    public String getMediaPath() { return mediaPath; }
}
