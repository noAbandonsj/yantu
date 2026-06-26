package com.yantu.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "yantu.jwt")
public record JwtProperties(String secret, long expiresMinutes) {
}
