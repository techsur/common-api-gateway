package com.example.authservice.model;

import jakarta.validation.constraints.NotBlank;

public record TokenValidationRequest(@NotBlank(message = "must not be blank") String token) {
}
