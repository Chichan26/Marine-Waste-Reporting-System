package ph.bantaydagat;

import java.io.IOException;
import java.util.Locale;
import java.util.Optional;

// Handles citizen registration and user sign-in
public final class AuthService {
    private final IncidentManager manager;

    public AuthService(IncidentManager manager) {
        this.manager = manager;
    }

    // Validates credentials and saves a new citizen account
    public CitizenUser register(String username, String password) throws IOException {
        String name = normalize(username);
        if (!name.matches("[a-z0-9_]{3,24}")) {
            throw new IllegalArgumentException("Use 3-24 letters, digits or underscores for the username.");
        }
        if (password == null || password.length() < 8 || password.length() > 128) {
            throw new IllegalArgumentException("Use 8-128 characters for the password.");
        }
        if (findUser(name).isPresent()) {
            throw new IllegalArgumentException("That username is already taken.");
        }
        CitizenUser citizen = new CitizenUser(name, password);
        manager.addUser(citizen);
        return citizen;
    }

    // Checks username and password, returning the matching account if valid
    public Optional<User> login(String username, String password) {
        return findUser(normalize(username)).filter(user -> user.matchesPassword(password));
    }

    private Optional<User> findUser(String name) {
        return manager.getUsers().stream().filter(user -> user.getUsername().equals(name)).findFirst();
    }

    private String normalize(String username) {
        return username == null ? "" : username.strip().toLowerCase(Locale.ROOT);
    }
}
