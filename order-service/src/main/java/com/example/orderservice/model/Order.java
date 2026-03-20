package com.example.orderservice.model;

public record Order(Long id, String userId, String productCode, int quantity, String status) {
}
