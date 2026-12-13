package com.buildproof.config;

import java.util.UUID;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

public final class CurrentUser {
    private CurrentUser() {}

    /** The signed-in user's id, or null for visitors on public endpoints. */
    public static UUID idOrNull(Authentication auth) {
        if (auth instanceof JwtAuthenticationToken && auth.isAuthenticated()) {
            return UUID.fromString(auth.getName());
        }
        return null;
    }

    public static UUID id(Authentication auth) {
        UUID id = idOrNull(auth);
        if (id == null) throw new IllegalStateException("No authenticated user");
        return id;
    }
}
