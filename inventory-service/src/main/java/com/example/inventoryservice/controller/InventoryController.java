package com.example.inventoryservice.controller;

import com.example.inventoryservice.model.InventoryItem;
import com.example.inventoryservice.model.ReserveInventoryRequest;
import com.example.inventoryservice.service.InventoryService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/inventory")
public class InventoryController {

    private final InventoryService inventoryService;

    public InventoryController(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    @GetMapping
    public List<InventoryItem> getInventory() {
        return inventoryService.findAll();
    }

    @GetMapping("/{sku}")
    public InventoryItem getInventoryItem(@PathVariable String sku) {
        return inventoryService.findBySku(sku);
    }

    @PostMapping("/reserve")
    public InventoryItem reserveInventory(@Valid @RequestBody ReserveInventoryRequest request) {
        return inventoryService.reserve(request);
    }
}
