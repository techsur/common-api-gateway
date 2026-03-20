package com.example.inventoryservice.model;

public record InventoryItem(String sku, String name, int availableQuantity) {
}
