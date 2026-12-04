package ph.bantaydagat;

import java.io.Serializable;
import java.util.Locale;

// Geographic coordinate pair stored with each report
public record Location(double latitude, double longitude) implements Serializable {
    private static final long serialVersionUID = 1L;

    // Checks that coordinates are finite and within valid earth bounds
    public boolean isValid() {
        return Double.isFinite(latitude) && latitude >= -90 && latitude <= 90
                && Double.isFinite(longitude) && longitude >= -180 && longitude <= 180;
    }

    @Override
    public String toString() {
        return String.format(Locale.ROOT, "%.6f, %.6f", latitude, longitude);
    }
}
