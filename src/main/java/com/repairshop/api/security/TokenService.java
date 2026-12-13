package com.repairshop.api.security;

import com.auth0.jwt.JWT;
import com.auth0.jwt.JWTVerifier;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.exceptions.JWTVerificationException;
import com.repairshop.model.User;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.OptionalInt;

/**
 * Creates and checks login tokens (JWT, signed with HMAC-SHA256).
 * <p>
 * The token only proves WHO the user is (their id). It is signed with JWT_SECRET, so a client
 * cannot change the id inside it without the signature check failing. The user's role and
 * organization are NOT trusted from the token: they are loaded from the database on every request.
 */
@Component
public class TokenService {

    private static final String ISSUER = "repair-order-api";
    private static final int MINIMUM_SECRET_LENGTH = 32;

    private final Algorithm algorithm;
    private final JWTVerifier verifier;
    private final Duration lifetime;

    public TokenService(@Value("${repair.jwt-secret}") String secret,
                        @Value("${repair.jwt-ttl-minutes}") long lifetimeMinutes) {
        if (secret == null || secret.length() < MINIMUM_SECRET_LENGTH) {
            throw new IllegalStateException("Set the JWT_SECRET environment variable to a random text of at least "
                    + MINIMUM_SECRET_LENGTH + " characters (see .env.example).");
        }
        this.algorithm = Algorithm.HMAC256(secret);
        this.verifier = JWT.require(algorithm).withIssuer(ISSUER).build();
        this.lifetime = Duration.ofMinutes(lifetimeMinutes);
    }

    public String createToken(User user) {
        Instant now = Instant.now();
        return JWT.create()
                .withIssuer(ISSUER)
                .withSubject(String.valueOf(user.id()))
                .withIssuedAt(now)
                .withExpiresAt(now.plus(lifetime))
                .sign(algorithm);
    }

    public long lifetimeSeconds() {
        return lifetime.toSeconds();
    }

    /** The user id inside a valid token; empty if the token is forged, expired or broken. */
    public OptionalInt verify(String token) {
        try {
            return OptionalInt.of(Integer.parseInt(verifier.verify(token).getSubject()));
        } catch (JWTVerificationException | NumberFormatException e) {
            return OptionalInt.empty();
        }
    }
}
