package com.repairshop.api.security;

import com.repairshop.api.RepairSystemProvider;
import com.repairshop.model.User;
import com.repairshop.model.UserCredentials;
import com.repairshop.service.PasswordHasher;
import org.springframework.stereotype.Component;

import java.util.Optional;

/** Checks a username and password and returns the user if they are correct. */
@Component
public class LoginService {

    private final RepairSystemProvider system;
    private final PasswordHasher hasher = new PasswordHasher();
    /** Checked when the username does not exist, so a wrong username takes as long as a wrong password. */
    private final String dummyHash = hasher.hash("no-such-user");

    public LoginService(RepairSystemProvider system) {
        this.system = system;
    }

    /** The user, or empty if the username or password is wrong (the caller does not learn which one). */
    public Optional<User> login(String username, String password) {
        Optional<UserCredentials> credentials = system.findCredentials(username);
        String storedHash = credentials.map(UserCredentials::passwordHash).orElse(dummyHash);
        boolean passwordCorrect = hasher.matches(password, storedHash);
        if (credentials.isEmpty() || !passwordCorrect) {
            return Optional.empty();
        }
        return system.findUser(credentials.get().userId());
    }
}
