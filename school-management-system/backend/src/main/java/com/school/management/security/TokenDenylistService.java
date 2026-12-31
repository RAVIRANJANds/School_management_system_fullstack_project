package com.school.management.security;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;

/**
 * JWTs are stateless: once issued they stay valid until they expire.
 * To make "logout" take effect immediately, we store the token's id (jti)
 * in Redis until its expiry time. The filter rejects any token found here.
 *
 * Redis fits perfectly: fast lookups and automatic expiry (TTL), so the
 * deny-list cleans itself up.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TokenDenylistService {

    private static final String PREFIX = "jwt:denylist:";

    private final StringRedisTemplate redisTemplate;

    public void deny(String jti, Instant expiresAt) {
        Duration ttl = Duration.between(Instant.now(), expiresAt);
        if (ttl.isNegative() || ttl.isZero()) {
            return; // already expired - nothing to block
        }
        try {
            redisTemplate.opsForValue().set(PREFIX + jti, "1", ttl);
        } catch (Exception ex) {
            log.warn("Could not add token to Redis deny-list (is Redis running?): {}", ex.getMessage());
        }
    }

    /**
     * Trade-off: if Redis is down we "fail open" (treat the token as valid) so
     * that a cache outage does not log out every user. Access tokens are
     * short-lived (15 min), which limits the risk. A bank would fail closed.
     */
    public boolean isDenied(String jti) {
        try {
            return Boolean.TRUE.equals(redisTemplate.hasKey(PREFIX + jti));
        } catch (Exception ex) {
            log.warn("Redis deny-list check failed, allowing token: {}", ex.getMessage());
            return false;
        }
    }
}
