package com.buildproof.service;

import com.buildproof.config.AppProperties;
import com.buildproof.domain.AppUser;
import com.buildproof.domain.Role;
import com.buildproof.dto.UserDtos.AuthResponse;
import com.buildproof.dto.UserDtos.UserDto;
import com.buildproof.repo.UserRepository;
import com.buildproof.service.GoogleTokenVerifier.GoogleIdentity;
import com.buildproof.web.ApiException;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    private final UserRepository users;
    private final GoogleTokenVerifier google;
    private final JwtService jwt;
    private final AppProperties props;

    public AuthService(UserRepository users, GoogleTokenVerifier google, JwtService jwt, AppProperties props) {
        this.users = users;
        this.google = google;
        this.jwt = jwt;
        this.props = props;
        if (props.auth().devLoginEnabled()) {
            log.warn("DEV LOGIN IS ENABLED. Anyone can sign in as any email. Never run like this in production.");
        }
    }

    @Transactional
    public AuthResponse signInWithGoogle(String idToken) {
        GoogleIdentity id = google.verify(idToken);
        if (!id.emailVerified()) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "EMAIL_NOT_VERIFIED",
                    "Your Google email address is not verified");
        }
        return respond(upsert("google:" + id.subject(), id.email(), id.name(), id.pictureUrl()), Instant.now());
    }

    @Transactional
    public AuthResponse devLogin(String email, String name) {
        if (!props.auth().devLoginEnabled()) {
            throw ApiException.notFound("Resource");
        }
        String display = name == null || name.isBlank() ? email : name;
        return respond(upsert("dev:" + email.toLowerCase(Locale.ROOT), email, display, null), Instant.now());
    }

    /** Swap a still-valid token for a fresh one, but never beyond the maximum session length. */
    @Transactional(readOnly = true)
    public AuthResponse refresh(UUID userId, long authTimeEpochSeconds) {
        Instant authTime = Instant.ofEpochSecond(authTimeEpochSeconds);
        if (Duration.between(authTime, Instant.now()).toHours() >= props.jwt().maxSessionHours()) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "SESSION_EXPIRED",
                    "Your session has expired. Please sign in again.");
        }
        AppUser user = users.findById(userId).orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED,
                "SESSION_EXPIRED", "Your session has expired. Please sign in again."));
        return respond(user, authTime);
    }

    private AppUser upsert(String sub, String email, String name, String picture) {
        boolean bootstrapAdmin = props.auth().adminEmails() != null && props.auth().adminEmails().stream()
                .anyMatch(e -> e.trim().equalsIgnoreCase(email));
        AppUser user = users.findByGoogleSub(sub).orElse(null);
        if (user == null) {
            user = new AppUser(sub, email, name, picture, bootstrapAdmin ? Role.ADMIN : Role.LEARNER);
        } else {
            user.setEmail(email);
            user.setName(name);
            user.setPictureUrl(picture);
            // The allow-list can only ever promote; demotion is done by an admin in the app.
            if (bootstrapAdmin && user.getRole() != Role.ADMIN) user.setRole(Role.ADMIN);
        }
        return users.save(user);
    }

    private AuthResponse respond(AppUser user, Instant authTime) {
        JwtService.IssuedToken t = jwt.issue(user, authTime);
        return new AuthResponse(t.token(), "Bearer", t.expiresInSeconds(), UserDto.of(user));
    }
}
