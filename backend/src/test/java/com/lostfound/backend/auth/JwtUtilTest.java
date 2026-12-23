package com.lostfound.backend.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.lostfound.backend.common.BusinessException;
import com.lostfound.backend.config.AppProperties;
import org.junit.jupiter.api.Test;

class JwtUtilTest {

    private static final String SECRET = "0123456789abcdef0123456789abcdef";

    private JwtUtil create(int expireHours) {
        AppProperties properties = new AppProperties();
        properties.getJwt().setSecret(SECRET);
        properties.getJwt().setExpireHours(expireHours);
        return new JwtUtil(properties);
    }

    @Test
    void generateAndParse() {
        JwtUtil jwtUtil = create(2);
        String token = jwtUtil.generate(7L, "lu_chaoyue", "ADMIN");

        JwtUtil.Claims claims = jwtUtil.parse(token);

        assertEquals(7L, claims.userId());
        assertEquals("lu_chaoyue", claims.username());
        assertEquals("ADMIN", claims.role());
        assertNotNull(token);
    }

    @Test
    void tamperedTokenRejected() {
        JwtUtil jwtUtil = create(2);
        String token = jwtUtil.generate(7L, "lu_chaoyue", "USER");
        String[] parts = token.split("\\.");
        String tamperedPayload = java.util.Base64.getUrlEncoder().withoutPadding()
                .encodeToString("{\"sub\":\"1\",\"username\":\"hacker\",\"role\":\"ADMIN\",\"iat\":0,\"exp\":9999999999}"
                        .getBytes(java.nio.charset.StandardCharsets.UTF_8));
        String tampered = parts[0] + "." + tamperedPayload + "." + parts[2];

        BusinessException exception = assertThrows(BusinessException.class, () -> jwtUtil.parse(tampered));
        assertEquals(401, exception.getCode());
    }

    @Test
    void expiredTokenRejected() {
        JwtUtil jwtUtil = create(0);
        String token = jwtUtil.generate(1L, "someone", "USER");

        BusinessException exception = assertThrows(BusinessException.class, () -> jwtUtil.parse(token));
        assertEquals(401, exception.getCode());
    }

    @Test
    void malformedTokenRejected() {
        JwtUtil jwtUtil = create(2);
        assertThrows(BusinessException.class, () -> jwtUtil.parse("not-a-token"));
        assertThrows(BusinessException.class, () -> jwtUtil.parse("a.b.c"));
        assertThrows(BusinessException.class, () -> jwtUtil.parse(""));
    }

    @Test
    void shortSecretRejected() {
        AppProperties properties = new AppProperties();
        properties.getJwt().setSecret("too-short");
        assertThrows(IllegalStateException.class, () -> new JwtUtil(properties));
    }
}
