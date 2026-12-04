package ph.bantaydagat;

// Thrown when a report fails validation
public class InvalidReportException extends Exception {
    private static final long serialVersionUID = 1L;

    public InvalidReportException(String message) {
        super(message);
    }
}
