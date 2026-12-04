package ph.bantaydagat;

import java.util.List;

// Administrator account with permission to manage the incident queue
public final class AdminUser extends User {
    private static final long serialVersionUID = 1L;

    public AdminUser(String username, String password) {
        super(username, password);
    }

    @Override
    public List<String> getPermissions() {
        return List.of(MANAGE);
    }
}
