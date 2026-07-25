package com.hospital.inventory_service.controller;

import com.hospital.inventory_service.dto.InventoryItemRequest;
import com.hospital.inventory_service.dto.InventoryItemResponse;
import com.hospital.inventory_service.dto.RestockRequest;
import com.hospital.inventory_service.service.InventoryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping({"/inventory", "/api/v1/inventory"})
@RequiredArgsConstructor
public class InventoryController {

    private final InventoryService service;

    @GetMapping
    public ResponseEntity<Page<InventoryItemResponse>> getAllItems(
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String name,
            Pageable pageable) {
        return ResponseEntity.ok(service.getAllItems(category, name, pageable));
    }

    @GetMapping("/low-stock")
    public ResponseEntity<List<InventoryItemResponse>> getLowStockItems() {
        return ResponseEntity.ok(service.getLowStockItems());
    }

    @GetMapping("/{id}")
    public ResponseEntity<InventoryItemResponse> getItemById(@PathVariable UUID id) {
        return ResponseEntity.ok(service.getItemById(id));
    }

    @PostMapping
    public ResponseEntity<InventoryItemResponse> createItem(@Valid @RequestBody InventoryItemRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.createItem(request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<InventoryItemResponse> updateItem(
            @PathVariable UUID id,
            @Valid @RequestBody InventoryItemRequest request) {
        return ResponseEntity.ok(service.updateItem(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteItem(@PathVariable UUID id) {
        service.deleteItem(id);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/restock")
    public ResponseEntity<InventoryItemResponse> restockItem(
            @PathVariable UUID id,
            @Valid @RequestBody RestockRequest request) {
        return ResponseEntity.ok(service.restockItem(id, request.quantityAdded()));
    }
}
