package ph.bantaydagat;

// Thrown when an incident tries to skip or reverse a status step
public class InvalidStatusTransitionException extends Exception {
    private static final long serialVersionUID = 1L;

    public InvalidStatusTransitionException(Status from, Status to) {
        super("Cannot move from " + from + " to " + to + ".");
    }
}
