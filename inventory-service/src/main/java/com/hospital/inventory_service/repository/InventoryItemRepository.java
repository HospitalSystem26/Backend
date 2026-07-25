package com.hospital.inventory_service.repository;

import com.hospital.inventory_service.entity.InventoryItem;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface InventoryItemRepository extends JpaRepository<InventoryItem, UUID> {

    Page<InventoryItem> findByCategoryAndNameContainingIgnoreCase(String category, String name, Pageable pageable);

    Page<InventoryItem> findByCategory(String category, Pageable pageable);

    Page<InventoryItem> findByNameContainingIgnoreCase(String name, Pageable pageable);

    @Query("SELECT i FROM InventoryItem i WHERE i.quantity < i.reorderThreshold")
    List<InventoryItem> findLowStockItems();
}
