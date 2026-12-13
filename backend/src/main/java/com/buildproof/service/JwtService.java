package com.buildproof.service;

import com.buildproof.config.AppProperties;
import com.buildproof.domain.AppUser;
import java.time.Duration;
import java.time.Instant;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

@Service
public class JwtService {

    public record IssuedToken(String token, long expiresInSeconds) {}

    private final JwtEncoder encoder;
    private final AppProperties props;

    public JwtService(JwtEncoder encoder, AppProperties props) {
        this.encoder = encoder;
        this.props = props;
    }

    /** authTime = when the user last proved who they are with Google; it caps how long refreshes can chain. */
    public IssuedToken issue(AppUser user, Instant authTime) {
        Instant now = Instant.now();
        Duration ttl = Duration.ofMinutes(props.jwt().accessTokenMinutes());
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("buildproof")
                .subject(user.getId().toString())
                .issuedAt(now)
                .expiresAt(now.plus(ttl))
                .claim("auth_time", authTime.getEpochSecond())
                .build();
        String token = encoder.encode(
                JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
        return new IssuedToken(token, ttl.toSeconds());
    }
}
