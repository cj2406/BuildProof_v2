package com.buildproof.web;

import com.buildproof.dto.UserDtos.AuthResponse;
import com.buildproof.dto.UserDtos.DevLoginRequest;
import com.buildproof.dto.UserDtos.GoogleSignInRequest;
import com.buildproof.service.AuthService;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService auth;

    public AuthController(AuthService auth) {
        this.auth = auth;
    }

    /** The browser gets a Google ID token from Google's button and sends it here in exchange for our JWT. */
    @PostMapping("/google")
    public AuthResponse google(@Valid @RequestBody GoogleSignInRequest req) {
        return auth.signInWithGoogle(req.idToken());
    }

    /** Disabled (404) unless DEV_LOGIN_ENABLED=true. For local development only. */
    @PostMapping("/dev-login")
    public AuthResponse devLogin(@Valid @RequestBody DevLoginRequest req) {
        return auth.devLogin(req.email(), req.name());
    }

    @PostMapping("/refresh")
    public AuthResponse refresh(Authentication authentication) {
        JwtAuthenticationToken token = (JwtAuthenticationToken) authentication;
        Number authTime = token.getToken().getClaim("auth_time");
        long at = authTime == null ? 0L : authTime.longValue();
        return auth.refresh(UUID.fromString(token.getName()), at);
    }
}
