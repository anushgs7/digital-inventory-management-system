package com.stockwise.inventory.user;

import com.stockwise.inventory.common.BusinessException;
import com.stockwise.inventory.common.NotFoundException;
import java.util.List;
import java.util.Locale;
import org.springframework.security.core.session.SessionInformation;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Creating, listing and disabling accounts. */
@Service
@Transactional
public class UserService {

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final SessionRegistry sessionRegistry;

    public UserService(UserRepository users, PasswordEncoder passwordEncoder, SessionRegistry sessionRegistry) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.sessionRegistry = sessionRegistry;
    }

    @Transactional(readOnly = true)
    public List<AppUser> findAll() {
        return users.findAllByOrderByUsername();
    }

    /**
     * Creates an account.
     *
     * @throws BusinessException if the username is taken
     */
    public AppUser create(String username, String rawPassword, Role role) {
        String normalised = username.trim().toLowerCase(Locale.ROOT);
        if (users.existsByUsername(normalised)) {
            throw new BusinessException("The username '" + normalised + "' is already taken.");
        }
        return users.save(new AppUser(normalised, passwordEncoder.encode(rawPassword), role));
    }

    /**
     * Enables or disables an account. A disabled user is also logged out.
     *
     * @param actingUsername the owner making the change
     * @throws BusinessException if someone tries to disable their own account
     */
    public void setEnabled(Long id, boolean enabled, String actingUsername) {
        AppUser user = users.findById(id).orElseThrow(() -> new NotFoundException("User not found"));
        if (!enabled && user.getUsername().equals(actingUsername)) {
            throw new BusinessException("You cannot disable your own account.");
        }
        user.setEnabled(enabled);
        if (!enabled) {
            expireSessions(user.getUsername());
        }
    }

    private void expireSessions(String username) {
        for (Object principal : sessionRegistry.getAllPrincipals()) {
            if (principal instanceof UserDetails details && details.getUsername().equals(username)) {
                sessionRegistry.getAllSessions(principal, false).forEach(SessionInformation::expireNow);
            }
        }
    }
}
