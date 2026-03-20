package com.example.authservice.model;

import java.time.OffsetDateTime;
import java.util.List;

public record LoginResponse(
        String accessToken,
        String tokenType,
        String subject,
        List<String> roles,
        OffsetDateTime expiresAt) {
}
