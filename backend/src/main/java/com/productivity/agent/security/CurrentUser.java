package com.productivity.agent.security;

import com.productivity.agent.model.User;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * Helper to get the currently authenticated user from the security context.
 */
public final class CurrentUser {

    private CurrentUser() {}

    public static User get() {
        try {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth != null && auth.getPrincipal() instanceof User) {
                return (User) auth.getPrincipal();
            }
        } catch (Exception ignored) {
            // principal may be wrong type or context not ready
        }
        return null;
    }

    public static Long getIdOrNull() {
        User user = get();
        return user != null ? user.getId() : null;
    }

    /** @throws IllegalStateException if no user is authenticated */
    public static Long requireId() {
        Long id = getIdOrNull();
        if (id == null) {
            throw new IllegalStateException("Authentication required");
        }
        return id;
    }
}
