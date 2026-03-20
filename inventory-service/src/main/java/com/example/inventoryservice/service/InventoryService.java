package com.example.inventoryservice.service;

import com.example.inventoryservice.exception.NotFoundException;
import com.example.inventoryservice.model.InventoryItem;
import com.example.inventoryservice.model.ReserveInventoryRequest;
import jakarta.annotation.PostConstruct;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Service;

@Service
public class InventoryService {

    private final Map<String, InventoryItem> inventory = new ConcurrentHashMap<>();

    @PostConstruct
    void loadSeedData() {
        inventory.put("SKU-100", new InventoryItem("SKU-100", "Mechanical Keyboard", 12));
        inventory.put("SKU-200", new InventoryItem("SKU-200", "Wireless Mouse", 35));
        inventory.put("SKU-300", new InventoryItem("SKU-300", "USB-C Dock", 8));
    }

    public List<InventoryItem> findAll() {
        return inventory.values().stream()
                .sorted(Comparator.comparing(InventoryItem::sku))
                .toList();
    }

    public InventoryItem findBySku(String sku) {
        InventoryItem item = inventory.get(sku);
        if (item == null) {
            throw new NotFoundException("Inventory item with sku %s was not found.".formatted(sku));
        }
        return item;
    }

    public InventoryItem reserve(ReserveInventoryRequest request) {
        InventoryItem existing = findBySku(request.sku());
        if (existing.availableQuantity() < request.quantity()) {
            throw new IllegalArgumentException(
                    "Insufficient inventory for sku %s. Available quantity is %d."
                            .formatted(request.sku(), existing.availableQuantity()));
        }
        InventoryItem updated = new InventoryItem(
                existing.sku(),
                existing.name(),
                existing.availableQuantity() - request.quantity());
        inventory.put(existing.sku(), updated);
        return updated;
    }
}
