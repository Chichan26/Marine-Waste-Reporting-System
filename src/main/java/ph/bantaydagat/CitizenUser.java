package ph.bantaydagat;

import java.util.List;

// Citizen account with permission to submit reports and view their own history
public final class CitizenUser extends User {
    private static final long serialVersionUID = 1L;

    public CitizenUser(String username, String password) {
        super(username, password);
    }

    @Override
    public List<String> getPermissions() {
        return List.of(REPORT, MY_REPORTS);
    }
}
