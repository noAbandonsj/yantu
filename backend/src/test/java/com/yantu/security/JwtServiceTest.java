package com.yantu.security;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class JwtServiceTest {
    @Test
    void createsAndParsesToken() {
        JwtProperties properties = new JwtProperties("yantu-dev-jwt-secret-20260626-32bytes", 120);
        JwtService service = new JwtService(properties);

        String token = service.createToken(7L, "alice", "STUDENT");

        LoginUser user = service.parse(token);
        assertThat(user.id()).isEqualTo(7L);
        assertThat(user.username()).isEqualTo("alice");
        assertThat(user.role()).isEqualTo("STUDENT");
    }
}
