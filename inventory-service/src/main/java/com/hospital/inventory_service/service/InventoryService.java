package com.hospital.inventory_service.service;

import com.hospital.inventory_service.dto.InventoryItemRequest;
import com.hospital.inventory_service.dto.InventoryItemResponse;
import com.hospital.inventory_service.entity.InventoryItem;
import com.hospital.inventory_service.exception.ResourceNotFoundException;
import com.hospital.inventory_service.repository.InventoryItemRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class InventoryService {

    private final InventoryItemRepository repository;

    @Transactional(readOnly = true)
    public Page<InventoryItemResponse> getAllItems(String category, String name, Pageable pageable) {
        Page<InventoryItem> page;
        if (category != null && !category.isBlank() && name != null && !name.isBlank()) {
            page = repository.findByCategoryAndNameContainingIgnoreCase(category, name, pageable);
        } else if (category != null && !category.isBlank()) {
            page = repository.findByCategory(category, pageable);
        } else if (name != null && !name.isBlank()) {
            page = repository.findByNameContainingIgnoreCase(name, pageable);
        } else {
            page = repository.findAll(pageable);
        }
        return page.map(this::mapToResponse);
    }

    @Transactional(readOnly = true)
    public InventoryItemResponse getItemById(UUID id) {
        InventoryItem item = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Inventory item not found with ID: " + id));
        return mapToResponse(item);
    }

    @Transactional
    public InventoryItemResponse createItem(InventoryItemRequest request) {
        log.info("Creating inventory item: {}", request.name());
        InventoryItem item = InventoryItem.builder()
                .name(request.name())
                .category(request.category())
                .quantity(request.quantity())
                .unit(request.unit())
                .reorderThreshold(request.reorderThreshold())
                .supplier(request.supplier())
                .build();
        return mapToResponse(repository.save(item));
    }

    @Transactional
    public InventoryItemResponse updateItem(UUID id, InventoryItemRequest request) {
        log.info("Updating inventory item with ID: {}", id);
        InventoryItem item = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Inventory item not found with ID: " + id));

        item.setName(request.name());
        item.setCategory(request.category());
        item.setQuantity(request.quantity());
        item.setUnit(request.unit());
        item.setReorderThreshold(request.reorderThreshold());
        item.setSupplier(request.supplier());

        return mapToResponse(repository.save(item));
    }

    @Transactional
    public void deleteItem(UUID id) {
        log.info("Deleting inventory item with ID: {}", id);
        InventoryItem item = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Inventory item not found with ID: " + id));
        repository.delete(item);
    }

    @Transactional(readOnly = true)
    public List<InventoryItemResponse> getLowStockItems() {
        return repository.findLowStockItems().stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Transactional
    public InventoryItemResponse restockItem(UUID id, Integer quantityAdded) {
        log.info("Restocking item ID: {} with quantity: {}", id, quantityAdded);
        InventoryItem item = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Inventory item not found with ID: " + id));

        item.setQuantity(item.getQuantity() + quantityAdded);
        item.setLastRestockedDate(LocalDate.now());

        return mapToResponse(repository.save(item));
    }

    private InventoryItemResponse mapToResponse(InventoryItem item) {
        return new InventoryItemResponse(
                item.getId(),
                item.getName(),
                item.getCategory(),
                item.getQuantity(),
                item.getUnit(),
                item.getReorderThreshold(),
                item.getSupplier(),
                item.getLastRestockedDate(),
                item.getCreatedAt(),
                item.getUpdatedAt()
        );
    }
}
