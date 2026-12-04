package ph.bantaydagat;

import java.util.List;

// Directory of official emergency and marine response hotlines
public final class HotlinesDirectory {
    public record Hotline(String service, String number, String source) {}

    // National emergency and environmental contacts
    private static final Hotline EMERGENCY = new Hotline("National Emergency", "911",
            "https://ehotlines.e.gov.ph/");
    private static final Hotline COAST_GUARD = new Hotline("Philippine Coast Guard", "(02) 8527-3877",
            "https://ehotlines.e.gov.ph/");
    private static final Hotline EMB = new Hotline("DENR-EMB CALABARZON (pollution)", "(02) 8653-3496",
            "https://calabarzon.emb.gov.ph/contact-us/");

    // Local government and maritime rescue contacts
    private static final Hotline CALAMBA = new Hotline("Calamba City Public Order and Safety",
            "0917-148-9813", "https://gad.calambacity.gov.ph/hotlines/");
    private static final Hotline BATANGAS = new Hotline("Batangas City CDRRMO", "(043) 702-3902",
            "https://batangascity.gov.ph/web/cdrrmoprofile");
    private static final Hotline MARINE_RESCUE = new Hotline("PCG Maritime Search and Rescue Group",
            "0992-016-0892", "https://www.coastguard.gov.ph/images/2024/ARTA/PCG_CITIZENS_CHARTER_2024.pdf");

    public List<Hotline> getHotlines() {
        return List.of(EMERGENCY, COAST_GUARD, EMB, CALAMBA, BATANGAS, MARINE_RESCUE);
    }
}
