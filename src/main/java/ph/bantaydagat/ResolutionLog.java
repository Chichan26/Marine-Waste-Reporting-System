package ph.bantaydagat;

import java.io.Serializable;
import java.time.LocalDateTime;

// Cleanup details recorded when an incident is marked resolved
public record ResolutionLog(LocalDateTime resolvedAt, String notes,
                            String beforePhotoPath, String afterPhotoPath) implements Serializable {
    private static final long serialVersionUID = 1L;
}
