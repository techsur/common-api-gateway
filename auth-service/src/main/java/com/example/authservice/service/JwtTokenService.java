package com.example.authservice.service;

import com.example.authservice.exception.InvalidCredentialsException;
import com.example.authservice.model.LoginResponse;
import com.example.authservice.model.PlatformUser;
import com.example.authservice.model.TokenValidationResponse;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Date;
import java.util.List;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class JwtTokenService {

    private final SecretKey secretKey;
    private final long expirationSeconds;

    public JwtTokenService(
            @Value("${JWT_SECRET:local-development-jwt-secret-key-for-common-api-gateway}") String secret,
            @Value("${app.jwt.expiration-seconds:3600}") long expirationSeconds) {
        this.secretKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.expirationSeconds = expirationSeconds;
    }

    public LoginResponse createToken(PlatformUser user) {
        Instant now = Instant.now();
        Instant expiresAt = now.plusSeconds(expirationSeconds);

        String token = Jwts.builder()
                .subject(user.username())
                .issuer("auth-service")
                .issuedAt(Date.from(now))
                .expiration(Date.from(expiresAt))
                .claim("roles", user.roles())
                .signWith(secretKey)
                .compact();

        return new LoginResponse(
                token,
                "Bearer",
                user.username(),
                user.roles(),
                OffsetDateTime.ofInstant(expiresAt, ZoneOffset.UTC));
    }

    public TokenValidationResponse validateToken(String token) {
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(secretKey)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();

            @SuppressWarnings("unchecked")
            List<String> roles = claims.get("roles", List.class);

            return new TokenValidationResponse(
                    true,
                    claims.getSubject(),
                    roles,
                    OffsetDateTime.ofInstant(claims.getExpiration().toInstant(), ZoneOffset.UTC));
        } catch (JwtException | IllegalArgumentException ex) {
            throw new InvalidCredentialsException("JWT is invalid or expired.");
        }
    }
}
