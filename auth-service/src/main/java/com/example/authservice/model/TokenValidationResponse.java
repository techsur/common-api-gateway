package com.example.authservice.model;

import java.time.OffsetDateTime;
import java.util.List;

public record TokenValidationResponse(
        boolean valid,
        String subject,
        List<String> roles,
        OffsetDateTime expiresAt) {
}
