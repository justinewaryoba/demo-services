package com.nmb.bancassurance.customers.seeder;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nmb.bancassurance.customers.models.Zone;
import com.nmb.bancassurance.customers.repository.ZoneRepository;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.io.InputStream;
import java.util.List;

@Slf4j
@Order(1)
@Component
@RequiredArgsConstructor
public class ZoneDataSeeder implements CommandLineRunner {
    private final ObjectMapper objectMapper;
    private final ZoneRepository zoneRepository;

    @Value("${app.config.seeders.branches.enabled}")
    public boolean branchSeedingEnabled;

    @Override
    public void run(String... args) throws Exception {
        if (branchSeedingEnabled) {
            seedZones();
        } else {
            log.info("Zone seeding is disabled. Skipping...");
        }
    }

    private void seedZones() {
        log.info("Seeding zones...");
        try {
            InputStream inputStream = this.getClass().getClassLoader().getResourceAsStream("data/zones.json");

            if (inputStream == null) {
                log.error("zones.json file not found in resources/data/");
                return;
            }

            List<ZoneSeedDto> zones = objectMapper.readValue(inputStream, new TypeReference<>() {});

            for (ZoneSeedDto zoneData : zones) {
                Zone existingZone = zoneRepository.findByCode(zoneData.getCode());

                if (existingZone != null) {
                    existingZone.setName(trimOrNull(zoneData.getName()));
                    zoneRepository.save(existingZone);

                    log.info("Updated zone: {}", zoneData.getName());
                } else {
                    Zone zone = Zone.builder()
                            .code(zoneData.getCode())
                            .name(trimOrNull(zoneData.getName()))
                            .build();
                    zoneRepository.save(zone);

                    log.info("Seeded zone: {}", zoneData.getName());
                }
            }

            log.info("Zone seeding completed. Total: {} zones", zones.size());

        } catch (Exception e) {
            log.error("Error seeding zones: {}", e.getMessage(), e);
        }
    }

    private String trimOrNull(String value) {
        return value != null ? value.trim() : null;
    }

    @Data
    private static class ZoneSeedDto {
        private String code;
        private String name;
    }
}
