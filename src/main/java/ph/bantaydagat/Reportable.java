package ph.bantaydagat;

// Contract for submitting, validating, and exporting a report
public interface Reportable {
    void submit() throws InvalidReportException;
    void validate() throws InvalidReportException;
    String exportReport();
}
