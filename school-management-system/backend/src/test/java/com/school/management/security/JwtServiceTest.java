package com.school.management.security;

import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.Base64;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtServiceTest {

    private static final String SECRET = Base64.getEncoder().encodeToString(new byte[48]);

    private JwtService service(Duration ttl) {
        return new JwtService(new JwtProperties(SECRET, "school-management", ttl, Duration.ofDays(7),
                "SMS_REFRESH", false));
    }

    @Test
    void tokenRoundTripKeepsUserAndRoles() {
        JwtService jwt = service(Duration.ofMinutes(15));
        UserPrincipal user = new UserPrincipal(42L, "asha", "", true, Set.of("STUDENT"));

        UserPrincipal parsed = jwt.toPrincipal(jwt.parse(jwt.generateAccessToken(user)));

        assertThat(parsed.getId()).isEqualTo(42L);
        assertThat(parsed.getUsername()).isEqualTo("asha");
        assertThat(parsed.getRoles()).containsExactly("STUDENT");
        assertThat(parsed.getAuthorities()).extracting(Object::toString).containsExactly("ROLE_STUDENT");
    }

    @Test
    void tamperedTokenIsRejected() {
        JwtService jwt = service(Duration.ofMinutes(15));
        String token = jwt.generateAccessToken(new UserPrincipal(1L, "asha", "", true, Set.of("STUDENT")));
        String[] parts = token.split("\\.");
        // replace the payload with one claiming ADMIN - the signature no longer matches
        String fakePayload = Base64.getUrlEncoder().withoutPadding()
                .encodeToString("{\"sub\":\"asha\",\"roles\":[\"ADMIN\"],\"iss\":\"school-management\"}".getBytes());
        String forged = parts[0] + "." + fakePayload + "." + parts[2];

        assertThatThrownBy(() -> jwt.parse(forged)).isInstanceOf(JwtException.class);
    }

    @Test
    void expiredTokenIsRejected() {
        JwtService jwt = service(Duration.ofSeconds(-5)); // already expired when created
        String token = jwt.generateAccessToken(new UserPrincipal(1L, "asha", "", true, Set.of("STUDENT")));

        assertThatThrownBy(() -> jwt.parse(token)).isInstanceOf(ExpiredJwtException.class);
    }

    @Test
    void shortSecretIsRefusedAtStartup() {
        String shortSecret = Base64.getEncoder().encodeToString(new byte[10]);
        assertThatThrownBy(() -> new JwtService(new JwtProperties(shortSecret, "x", Duration.ofMinutes(1),
                Duration.ofDays(1), "c", false))).isInstanceOf(IllegalStateException.class);
    }
}
