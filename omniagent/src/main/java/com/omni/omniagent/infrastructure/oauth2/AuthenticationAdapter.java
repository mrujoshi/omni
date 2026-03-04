package com.omni.omniagent.infrastructure.oauth2;

import com.omni.omniagent.domain.model.User;
import com.omni.omniagent.domain.port.AuthenticationPort;
import com.omni.omniagent.domain.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Infrastructure adapter implementing {@link AuthenticationPort}.
 * Handles find-or-create logic for User entities.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class AuthenticationAdapter implements AuthenticationPort {

    private final UserRepository userRepository;

    @Override
    @Transactional
    public User findOrCreateUser(String email, String displayName) {
        return userRepository.findByEmail(email)
                .map(existingUser -> {
                    // Update display name if it changed
                    if (displayName != null && !displayName.equals(existingUser.getDisplayName())) {
                        existingUser.setDisplayName(displayName);
                        log.debug("Updated display name for user={}", email);
                    }
                    return existingUser;
                })
                .orElseGet(() -> {
                    log.info("Creating new user for email={}", email);
                    User newUser = new User();
                    newUser.setEmail(email);
                    newUser.setDisplayName(displayName);
                    return userRepository.save(newUser);
                });
    }
}
