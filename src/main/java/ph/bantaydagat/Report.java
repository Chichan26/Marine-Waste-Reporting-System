package ph.bantaydagat;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.UUID;

// Base class for all marine waste incident reports
public abstract class Report implements Reportable, Serializable {
    private static final long serialVersionUID = 1L;
    private final String reportID = UUID.randomUUID().toString();
    private final LocalDateTime timestamp = LocalDateTime.now();
    private final Location location;
    private final Severity severityLevel;
    private final String reporterId;
    private final WasteCategory category;
    private final String description;

    private Status status;
    private ResolutionLog resolutionLog;

    protected Report(Location location, Severity severityLevel, String reporterId,
                     WasteCategory category, String description) {
        this.location = location;
        this.severityLevel = severityLevel;
        this.reporterId = reporterId;
        this.category = category;
        this.description = description;
    }

    // Validates the report and marks it as submitted (can only be called once)
    @Override
    public final void submit() throws InvalidReportException {
        if (status != null) {
            throw new InvalidReportException("This report has already been submitted.");
        }
        validate();
        status = Status.SUBMITTED;
    }

    // Validates fields common to all report types
    protected final void validateFields() throws InvalidReportException {
        if (category == null || severityLevel == null) {
            throw new InvalidReportException("Select a waste category and severity.");
        }
        if (location == null || !location.isValid()) {
            throw new InvalidReportException("Use latitude -90 to 90 and longitude -180 to 180.");
        }
    }

    // Formats the report and any cleanup details as plain text
    @Override
    public String exportReport() {
        String summary = "Report ID: " + reportID + "\nSubmitted: " + timestamp
                + "\nLocation: " + location + "\nCategory: " + category
                + "\nSeverity: " + severityLevel + "\nStatus: " + status
                + "\nReporter: " + (reporterId == null ? "Anonymous" : reporterId)
                + "\nDescription: " + description;
        if (getMediaPath() != null) {
            summary += "\nAttachment: " + getMediaPath();
        }
        return summary + exportResolution();
    }

    private String exportResolution() {
        if (resolutionLog == null) {
            return "";
        }
        return "\nResolved: " + resolutionLog.resolvedAt() + "\nCleanup notes: "
                + resolutionLog.notes() + "\nBefore photo: " + photoLabel(resolutionLog.beforePhotoPath())
                + "\nAfter photo: " + photoLabel(resolutionLog.afterPhotoPath());
    }

    private String photoLabel(String path) {
        return path == null ? "None" : path;
    }

    // Updates status and cleanup log (used by IncidentManager)
    final void setWorkflow(Status status, ResolutionLog resolutionLog) {
        this.status = status;
        this.resolutionLog = resolutionLog;
    }

    public String getMediaPath() { return null; }

    public String getReportID() { return reportID; }
    public LocalDateTime getTimestamp() { return timestamp; }
    public Location getLocation() { return location; }
    public Severity getSeverityLevel() { return severityLevel; }
    public Status getStatus() { return status; }
    public String getReporterId() { return reporterId; }
    public WasteCategory getCategory() { return category; }
    public String getDescription() { return description; }
    public ResolutionLog getResolutionLog() { return resolutionLog; }
}
