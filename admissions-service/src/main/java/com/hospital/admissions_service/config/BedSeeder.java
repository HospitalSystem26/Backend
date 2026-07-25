package com.hospital.admissions_service.config;

import com.hospital.admissions_service.domain.entity.Bed;
import com.hospital.admissions_service.domain.enums.BedStatus;
import com.hospital.admissions_service.repository.BedRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class BedSeeder implements CommandLineRunner {

    private final BedRepository bedRepository;

    @Override
    public void run(String... args) {
        long count = bedRepository.count();
        if (count > 0) {
            log.info("Beds table already seeded (count={}), skipping BedSeeder.", count);
            return;
        }

        log.info("Seeding initial beds dataset...");
        List<Bed> beds = new ArrayList<>();

        // General Ward: 10 beds (B01–B10)
        for (int i = 1; i <= 10; i++) {
            beds.add(Bed.builder()
                    .ward("General Ward")
                    .bedNumber(String.format("B%02d", i))
                    .status(BedStatus.AVAILABLE)
                    .build());
        }

        // ICU: 4 beds (ICU01–ICU04)
        for (int i = 1; i <= 4; i++) {
            beds.add(Bed.builder()
                    .ward("ICU")
                    .bedNumber(String.format("ICU%02d", i))
                    .status(BedStatus.AVAILABLE)
                    .build());
        }

        // Maternity: 4 beds (M01–M04)
        for (int i = 1; i <= 4; i++) {
            beds.add(Bed.builder()
                    .ward("Maternity")
                    .bedNumber(String.format("M%02d", i))
                    .status(BedStatus.AVAILABLE)
                    .build());
        }

        // Emergency: 2 beds (E01–E02)
        for (int i = 1; i <= 2; i++) {
            beds.add(Bed.builder()
                    .ward("Emergency")
                    .bedNumber(String.format("E%02d", i))
                    .status(BedStatus.AVAILABLE)
                    .build());
        }

        bedRepository.saveAll(beds);
        log.info("Successfully seeded {} initial beds across General Ward, ICU, Maternity, Emergency.", beds.size());
    }
}
