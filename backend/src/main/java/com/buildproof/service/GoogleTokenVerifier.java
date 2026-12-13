package com.buildproof.service;

import com.buildproof.config.AppProperties;
import com.buildproof.web.ApiException;
import com.google.api.client.googleapis.auth.oauth2.GoogleIdToken;
import com.google.api.client.googleapis.auth.oauth2.GoogleIdTokenVerifier;
import com.google.api.client.http.javanet.NetHttpTransport;
import com.google.api.client.json.gson.GsonFactory;
import java.io.IOException;
import java.security.GeneralSecurityException;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

/** Verifies a Google ID token (signature, issuer, audience, expiry) using Google's published keys. */
@Component
public class GoogleTokenVerifier {

    public record GoogleIdentity(String subject, String email, boolean emailVerified, String name,
                                 String pictureUrl) {}

    private static final Logger log = LoggerFactory.getLogger(GoogleTokenVerifier.class);

    private final String clientId;
    private volatile GoogleIdTokenVerifier verifier;

    public GoogleTokenVerifier(AppProperties props) {
        this.clientId = props.google().clientId();
    }

    public GoogleIdentity verify(String idToken) {
        if (clientId == null || clientId.isBlank()) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "GOOGLE_NOT_CONFIGURED",
                    "Google sign-in is not configured on the server");
        }
        try {
            GoogleIdToken token = verifier().verify(idToken);
            if (token == null) {
                throw new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_GOOGLE_TOKEN",
                        "Google sign-in could not be verified");
            }
            GoogleIdToken.Payload p = token.getPayload();
            String name = p.get("name") instanceof String s && !s.isBlank() ? s : p.getEmail();
            String picture = p.get("picture") instanceof String s ? s : null;
            return new GoogleIdentity(p.getSubject(), p.getEmail(), Boolean.TRUE.equals(p.getEmailVerified()),
                    name, picture);
        } catch (GeneralSecurityException | IOException | IllegalArgumentException e) {
            log.warn("Google token verification failed: {}", e.toString());
            throw new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_GOOGLE_TOKEN",
                    "Google sign-in could not be verified");
        }
    }

    private GoogleIdTokenVerifier verifier() throws GeneralSecurityException, IOException {
        GoogleIdTokenVerifier v = verifier;
        if (v == null) {
            v = new GoogleIdTokenVerifier.Builder(new NetHttpTransport(), GsonFactory.getDefaultInstance())
                    .setAudience(List.of(clientId))
                    .build();
            verifier = v;
        }
        return v;
    }
}
