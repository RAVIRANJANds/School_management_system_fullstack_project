package com.school.management.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Creates and validates JWT access tokens.
 *
 * A JWT has three Base64 parts: header.payload.signature
 *  - payload ("claims") holds: sub (username), uid, roles, iat, exp, jti
 *  - signature = HMAC-SHA256(header + payload, secret). If anyone edits the
 *    payload (e.g. adds ADMIN to roles) the signature no longer matches.
 * The payload is only encoded, NOT encrypted - never put secrets in it.
 */
@Service
public class JwtService {

    private final JwtProperties properties;
    private final SecretKey signingKey;

    public JwtService(JwtProperties properties) {
        this.properties = properties;
        byte[] keyBytes = Decoders.BASE64.decode(properties.secret());
        if (keyBytes.length < 32) {
            throw new IllegalStateException("app.jwt.secret must be a Base64 value of at least 256 bits (32 bytes)");
        }
        this.signingKey = Keys.hmacShaKeyFor(keyBytes);
    }

    public String generateAccessToken(UserPrincipal user) {
        Instant now = Instant.now();
        return Jwts.builder()
                .id(UUID.randomUUID().toString())
                .issuer(properties.issuer())
                .subject(user.getUsername())
                .claim("uid", user.getId())
                .claim("roles", List.copyOf(user.getRoles()))
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(properties.accessTokenExpiration())))
                .signWith(signingKey)
                .compact();
    }

    /**
     * Verifies signature, issuer and expiry. Throws ExpiredJwtException,
     * MalformedJwtException, SignatureException ... (all extend JwtException).
     */
    public Claims parse(String token) throws JwtException {
        return Jwts.parser()
                .verifyWith(signingKey)
                .requireIssuer(properties.issuer())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    @SuppressWarnings("unchecked")
    public UserPrincipal toPrincipal(Claims claims) {
        List<String> roles = claims.get("roles", List.class);
        Long userId = claims.get("uid", Long.class);
        return new UserPrincipal(userId, claims.getSubject(), "", true, Set.copyOf(roles));
    }

    public long accessTokenTtlSeconds() {
        return properties.accessTokenExpiration().toSeconds();
    }
}
