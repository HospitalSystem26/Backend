package com.hospital.inventory_service.config;

import com.hospital.inventory_service.entity.InventoryItem;
import com.hospital.inventory_service.repository.InventoryItemRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class InventorySeeder implements CommandLineRunner {

    private final InventoryItemRepository repository;

    @Override
    public void run(String... args) {
        long count = repository.count();
        if (count > 0) {
            log.info("Inventory table already seeded (count={}), skipping InventorySeeder.", count);
            return;
        }

        log.info("Seeding initial inventory items...");
        List<InventoryItem> items = new ArrayList<>();

        // Category: PPE
        items.add(InventoryItem.builder()
                .name("Surgical Masks (N95)")
                .category("PPE")
                .quantity(1500)
                .unit("boxes")
                .reorderThreshold(500)
                .supplier("Medline Industries")
                .lastRestockedDate(LocalDate.now().minusDays(15))
                .build());

        items.add(InventoryItem.builder()
                .name("Latex Gloves (Medium)")
                .category("PPE")
                .quantity(120) // LOW STOCK
                .unit("boxes")
                .reorderThreshold(300)
                .supplier("SafeSkin Healthcare")
                .lastRestockedDate(LocalDate.now().minusDays(20))
                .build());

        items.add(InventoryItem.builder()
                .name("Protective Gowns")
                .category("PPE")
                .quantity(450)
                .unit("units")
                .reorderThreshold(100)
                .supplier("SafeSkin Healthcare")
                .lastRestockedDate(LocalDate.now().minusDays(10))
                .build());

        // Category: Consumables
        items.add(InventoryItem.builder()
                .name("Syringes (5ml)")
                .category("Consumables")
                .quantity(2500)
                .unit("units")
                .reorderThreshold(500)
                .supplier("Becton Dickinson")
                .lastRestockedDate(LocalDate.now().minusDays(5))
                .build());

        items.add(InventoryItem.builder()
                .name("Elastic Bandages (4 inch)")
                .category("Consumables")
                .quantity(80) // LOW STOCK
                .unit("packs")
                .reorderThreshold(200)
                .supplier("3M Health Care")
                .lastRestockedDate(LocalDate.now().minusDays(25))
                .build());

        items.add(InventoryItem.builder()
                .name("IV Saline Bags (500ml)")
                .category("Consumables")
                .quantity(600)
                .unit("bags")
                .reorderThreshold(150)
                .supplier("Baxter International")
                .lastRestockedDate(LocalDate.now().minusDays(8))
                .build());

        items.add(InventoryItem.builder()
                .name("Cotton Swabs")
                .category("Consumables")
                .quantity(15) // LOW STOCK
                .unit("packs")
                .reorderThreshold(50)
                .supplier("3M Health Care")
                .lastRestockedDate(LocalDate.now().minusDays(30))
                .build());

        items.add(InventoryItem.builder()
                .name("Alcohol Prep Pads")
                .category("Consumables")
                .quantity(8000)
                .unit("units")
                .reorderThreshold(1000)
                .supplier("Medline Industries")
                .lastRestockedDate(LocalDate.now().minusDays(12))
                .build());

        // Category: Equipment
        items.add(InventoryItem.builder()
                .name("Digital Thermometers")
                .category("Equipment")
                .quantity(35)
                .unit("units")
                .reorderThreshold(15)
                .supplier("Welch Allyn")
                .lastRestockedDate(LocalDate.now().minusDays(40))
                .build());

        items.add(InventoryItem.builder()
                .name("Blood Pressure Cuffs")
                .category("Equipment")
                .quantity(8) // LOW STOCK
                .unit("units")
                .reorderThreshold(10)
                .supplier("Welch Allyn")
                .lastRestockedDate(LocalDate.now().minusDays(45))
                .build());

        items.add(InventoryItem.builder()
                .name("Pulse Oximeters")
                .category("Equipment")
                .quantity(20)
                .unit("units")
                .reorderThreshold(5)
                .supplier("Nonin Medical")
                .lastRestockedDate(LocalDate.now().minusDays(18))
                .build());

        // Category: Surgical Supplies
        items.add(InventoryItem.builder()
                .name("Surgical Sutures (3-0)")
                .category("Surgical Supplies")
                .quantity(140)
                .unit("packs")
                .reorderThreshold(50)
                .supplier("Ethicon")
                .lastRestockedDate(LocalDate.now().minusDays(7))
                .build());

        items.add(InventoryItem.builder()
                .name("Disposable Scalpels (#10)")
                .category("Surgical Supplies")
                .quantity(12) // LOW STOCK
                .unit("boxes")
                .reorderThreshold(25)
                .supplier("Ethicon")
                .lastRestockedDate(LocalDate.now().minusDays(22))
                .build());

        items.add(InventoryItem.builder()
                .name("Surgical Scissors")
                .category("Surgical Supplies")
                .quantity(45)
                .unit("units")
                .reorderThreshold(10)
                .supplier("Integra LifeSciences")
                .lastRestockedDate(LocalDate.now().minusDays(50))
                .build());

        items.add(InventoryItem.builder()
                .name("Sterile Gauze Pads (4x4)")
                .category("Surgical Supplies")
                .quantity(50) // LOW STOCK
                .unit("boxes")
                .reorderThreshold(100)
                .supplier("3M Health Care")
                .lastRestockedDate(LocalDate.now().minusDays(14))
                .build());

        repository.saveAll(items);
        log.info("Successfully seeded {} inventory items across PPE, Consumables, Equipment, and Surgical Supplies.", items.size());
    }
}
