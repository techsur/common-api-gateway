package com.example.orderservice.model;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

public record CreateOrderRequest(
        @NotBlank(message = "must not be blank") String userId,
        @NotBlank(message = "must not be blank") String productCode,
        @Min(value = 1, message = "must be greater than zero") int quantity) {
}
