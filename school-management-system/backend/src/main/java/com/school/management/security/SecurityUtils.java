package com.school.management.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Optional;

/** Small helper to read the logged-in user anywhere in the service layer. */
public final class SecurityUtils {

    private SecurityUtils() {
    }

    public static Optional<UserPrincipal> currentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof UserPrincipal principal) {
            return Optional.of(principal);
        }
        return Optional.empty();
    }

    /** Username for "created by / marked by" columns; "system" for background jobs. */
    public static String currentUsername() {
        return currentUser().map(UserPrincipal::getUsername).orElse("system");
    }
}
