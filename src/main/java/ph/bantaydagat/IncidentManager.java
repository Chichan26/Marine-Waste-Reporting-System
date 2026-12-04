package ph.bantaydagat;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

// Manages reports, user accounts, file uploads, and disk persistence
public final class IncidentManager {
    private final List<Report> reports = new ArrayList<>();
    private final List<User> users = new ArrayList<>();
    private final Path dataFile;
    private final Path uploads;

    private static final List<String> PHOTOS = List.of(".jpg", ".jpeg", ".png", ".gif", ".webp");
    private static final List<String> VIDEOS = List.of(".mp4", ".mov", ".m4v", ".webm");

    // Loads existing data from disk, or seeds demo data on first run
    public IncidentManager(Path directory) throws IOException {
        Files.createDirectories(directory);
        dataFile = directory.resolve("data.ser");
        uploads = directory.resolve("uploads");
        if (Files.exists(dataFile)) {
            load();
        } else {
            DemoData.seed(reports, users);
            save();
        }
    }

    public List<Report> getReports() { return List.copyOf(reports); }
    List<User> getUsers() { return List.copyOf(users); }

    // Returns reports submitted by a specific user (excludes anonymous reports)
    public List<Report> reportsByReporter(String reporterId) {
        if (reporterId == null) {
            return List.of();
        }
        return reports.stream().filter(report -> reporterId.equals(report.getReporterId())).toList();
    }

    // Filters reports (null skips a filter) and sorts them with the given comparator
    public List<Report> filterReports(Severity severity, Status status, WasteCategory category,
                                      Comparator<Report> order) {
        return reports.stream()
                .filter(report -> severity == null || report.getSeverityLevel() == severity)
                .filter(report -> status == null || report.getStatus() == status)
                .filter(report -> category == null || report.getCategory() == category)
                .sorted(order)
                .toList();
    }

    // Adds a user and saves to disk, rolling back if saving fails
    void addUser(User user) throws IOException {
        users.add(user);
        try {
            save();
        } catch (IOException e) {
            users.remove(user);
            throw e;
        }
    }

    // Creates a text or media report, saves it, and cleans up the upload on failure
    public Report submitReport(Location location, Severity severity, String reporterId,
                               WasteCategory category, String description, Path attachment)
            throws IOException, InvalidReportException {
        String mediaPath = copyUpload(attachment, false);
        Report report = mediaPath == null
                ? new TextReport(location, severity, reporterId, category, description)
                : new MediaReport(location, severity, reporterId, category, description, mediaPath);
        try {
            addReport(report);
            return report;
        } catch (IOException | InvalidReportException e) {
            discardUpload(mediaPath, e);
            throw e;
        }
    }

    private void addReport(Report report) throws IOException, InvalidReportException {
        report.submit();
        reports.add(report);
        try {
            save();
        } catch (IOException e) {
            reports.remove(report);
            throw e;
        }
    }

    // Advances a report by one status step (requires cleanup notes when resolving)
    public void updateStatus(Report report, Status target, String notes, Path before, Path after)
            throws IOException, InvalidStatusTransitionException, InvalidReportException {
        if (!reports.contains(report)) {
            throw new IllegalArgumentException("Select an incident from the queue.");
        }
        Status current = report.getStatus();
        if (target == null || current.next() != target) {
            throw new InvalidStatusTransitionException(current, target);
        }
        if (target == Status.RESOLVED) {
            resolve(report, notes, before, after);
        } else {
            persistStatus(report, target, null);
        }
    }

    private void resolve(Report report, String notes, Path before, Path after)
            throws IOException, InvalidReportException {
        if (notes == null || notes.isBlank()) {
            throw new InvalidReportException("Enter cleanup notes before resolving.");
        }
        String beforePath = copyUpload(before, true);
        try {
            saveResolution(report, notes.strip(), beforePath, after);
        } catch (IOException | InvalidReportException e) {
            discardUpload(beforePath, e);
            throw e;
        }
    }

    private void saveResolution(Report report, String notes, String beforePath, Path after)
            throws IOException, InvalidReportException {
        String afterPath = copyUpload(after, true);
        try {
            ResolutionLog log = new ResolutionLog(LocalDateTime.now(), notes, beforePath, afterPath);
            persistStatus(report, Status.RESOLVED, log);
        } catch (IOException e) {
            discardUpload(afterPath, e);
            throw e;
        }
    }

    // Updates status and saves to disk, restoring the previous state if saving fails
    private void persistStatus(Report report, Status target, ResolutionLog log) throws IOException {
        Status previous = report.getStatus();
        ResolutionLog previousLog = report.getResolutionLog();
        report.setWorkflow(target, log);
        try {
            save();
        } catch (IOException e) {
            report.setWorkflow(previous, previousLog);
            throw e;
        }
    }

    // Copies an optional upload into uploads/ with a random UUID filename
    private String copyUpload(Path source, boolean photoOnly) throws IOException, InvalidReportException {
        if (source == null) {
            return null;
        }
        String extension = uploadExtension(source, photoOnly);
        Files.createDirectories(uploads);
        String name = UUID.randomUUID() + extension;
        String storedPath = "uploads/" + name;
        try {
            Files.copy(source, uploads.resolve(name));
        } catch (IOException e) {
            discardUpload(storedPath, e);
            throw e;
        }
        return storedPath;
    }

    // Validates the file exists and has a supported photo or video extension
    private String uploadExtension(Path source, boolean photoOnly) throws InvalidReportException {
        String name = source.getFileName().toString().toLowerCase(Locale.ROOT);
        int dot = name.lastIndexOf('.');
        String extension = dot < 0 ? "" : name.substring(dot);
        if (!Files.isRegularFile(source)
                || (!PHOTOS.contains(extension) && (photoOnly || !VIDEOS.contains(extension)))) {
            throw new InvalidReportException(photoOnly ? "Choose a supported photo."
                    : "Choose a supported photo or video.");
        }
        return extension;
    }

    // Resolves a stored relative upload path to its full path on disk
    public Path attachmentPath(String storedPath) {
        return dataFile.resolveSibling(storedPath);
    }

    private void discardUpload(String storedPath, Exception failure) {
        if (storedPath != null) {
            try {
                Files.deleteIfExists(attachmentPath(storedPath));
            } catch (IOException cleanupFailure) {
                failure.addSuppressed(cleanupFailure);
            }
        }
    }

    // Writes data to a temp file first, then atomically replaces data.ser
    private void save() throws IOException {
        Path temporary = Files.createTempFile(dataFile.toAbsolutePath().getParent(), "bantaydagat-", ".tmp");
        try {
            writeLists(temporary);
            replaceSave(temporary);
        } catch (IOException e) {
            try {
                Files.deleteIfExists(temporary);
            } catch (IOException cleanupFailure) {
                e.addSuppressed(cleanupFailure);
            }
            throw e;
        }
    }

    private void writeLists(Path temporary) throws IOException {
        try (ObjectOutputStream out = new ObjectOutputStream(Files.newOutputStream(temporary))) {
            out.writeObject(reports);
            out.writeObject(users);
        }
    }

    private void replaceSave(Path temporary) throws IOException {
        try {
            Files.move(temporary, dataFile, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(temporary, dataFile, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    // Reads reports and users back in the same order they were saved
    private void load() throws IOException {
        try (ObjectInputStream in = new ObjectInputStream(Files.newInputStream(dataFile))) {
            readList(in.readObject(), Report.class, reports);
            readList(in.readObject(), User.class, users);
        } catch (ClassNotFoundException | ClassCastException e) {
            throw new IOException("The saved data has an incompatible format.", e);
        }
    }

    private <T> void readList(Object object, Class<T> type, List<T> destination) {
        for (Object entry : (List<?>) object) {
            destination.add(type.cast(entry));
        }
    }
}
