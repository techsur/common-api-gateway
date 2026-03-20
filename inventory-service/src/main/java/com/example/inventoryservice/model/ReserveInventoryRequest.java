package com.example.inventoryservice.model;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

public record ReserveInventoryRequest(
        @NotBlank(message = "must not be blank") String sku,
        @Min(value = 1, message = "must be greater than zero") int quantity) {
}
