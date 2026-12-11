package com.nmb.bancassurance.customers.seeder;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nmb.bancassurance.customers.models.Branch;
import com.nmb.bancassurance.customers.models.Zone;
import com.nmb.bancassurance.customers.repository.BranchRepository;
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
@Order(2)
@Component
@RequiredArgsConstructor
public class BranchDataSeeder implements CommandLineRunner {
    private final ObjectMapper objectMapper;
    private final BranchRepository branchRepository;
    private final ZoneRepository zoneRepository;

    @Value("${app.config.seeders.branches.enabled}")
    public boolean branchSeedingEnabled;

    @Override
    public void run(String... args) throws Exception {
        if (branchSeedingEnabled) {
            seedBranches();
        } else {
            log.info("Branch seeding is disabled. Skipping...");
        }
    }

    private void seedBranches() {
        log.info("Seeding branches...");
        try {
            InputStream inputStream = this.getClass().getClassLoader().getResourceAsStream("data/branches.json");

            if (inputStream == null) {
                log.error("branches.json file not found in resources/data/");
                return;
            }

            List<BranchSeedDto> branches = objectMapper.readValue(inputStream, new TypeReference<>() {});

            for (BranchSeedDto branchData : branches) {
                String code = String.valueOf(branchData.getBranchCode());
                Branch existingBranch = branchRepository.findByCode(code);

                if (existingBranch != null) {

                    existingBranch.setName(trimOrNull(branchData.getBranchName()));
                    existingBranch.setRegion(trimOrNull(branchData.getRegion()));
                    existingBranch.setDistrict(trimOrNull(branchData.getDistrict()));
                    existingBranch.setTiraSalesPointCode(branchData.getTiraSalesPointCode());
                    existingBranch.setLatitude(branchData.getLatitude());
                    existingBranch.setLongitude(branchData.getLongitude());
                    existingBranch.setZone(resolveZone(branchData.getZoneCode()));
                    branchRepository.save(existingBranch);

                    log.info("Updated branch: {}", branchData.getBranchName());
                } else {

                    Branch branch = Branch.builder()
                            .name(trimOrNull(branchData.getBranchName()))
                            .code(code)
                            .region(trimOrNull(branchData.getRegion()))
                            .district(trimOrNull(branchData.getDistrict()))
                            .tiraSalesPointCode(branchData.getTiraSalesPointCode())
                            .latitude(branchData.getLatitude())
                            .longitude(branchData.getLongitude())
                            .zone(resolveZone(branchData.getZoneCode()))
                            .build();
                    branchRepository.save(branch);

                    log.info("Seeded branch: {}", branchData.getBranchName());
                }
            }

            log.info("Branch seeding completed. Total: {} branches", branches.size());

        } catch (Exception e) {
            log.error("Error seeding branches: {}", e.getMessage(), e);
        }
    }

    private String trimOrNull(String value) {
        return value != null ? value.trim() : null;
    }

    private Zone resolveZone(Integer zoneCode) {
        if (zoneCode == null) {
            return null;
        }
        Zone zone = zoneRepository.findByCode(String.valueOf(zoneCode));
        if (zone == null) {
            log.warn("Zone {} referenced by a branch was not found; leaving the branch unzoned", zoneCode);
        }
        return zone;
    }

    @Data
    private static class BranchSeedDto {
        private String branchName;
        private Integer branchCode;
        private String region;
        private String district;
        private String tiraSalesPointCode;
        private Double latitude;
        private Double longitude;
        private Integer zoneCode;
    }
}
