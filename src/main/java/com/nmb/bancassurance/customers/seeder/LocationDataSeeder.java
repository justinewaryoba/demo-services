package com.nmb.bancassurance.customers.seeder;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nmb.bancassurance.customers.models.District;
import com.nmb.bancassurance.customers.models.Region;
import com.nmb.bancassurance.customers.models.Ward;
import com.nmb.bancassurance.customers.repository.DistrictRepository;
import com.nmb.bancassurance.customers.repository.RegionRepository;
import com.nmb.bancassurance.customers.repository.WardRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.io.InputStream;
import java.util.List;
import java.util.Optional;

@Slf4j
@Component
@RequiredArgsConstructor
public class LocationDataSeeder implements CommandLineRunner {
    private final ObjectMapper objectMapper;
    private final WardRepository wardRepository;
    private final RegionRepository regionRepository;
    private final DistrictRepository districtRepository;

    @Override
    public void run(String... args) {
        seedLocations();
    }

    private void seedLocations() {
        InputStream inputStream = getClass().getClassLoader().getResourceAsStream("data/locations.json");
        if (inputStream == null) return;

        try {
            List<Region> regions = objectMapper.readValue(inputStream, new TypeReference<>() {});

            log.info("Seeding {} locations... ", regions.size());
            for (Region region : regions) {
                List<District> districts = region.getDistricts();
                region.setDistricts(null);
                Region savedRegion = saveOrUpdateRegion(region);

                processDistricts(districts, savedRegion);
            }
        } catch (Exception e) {
            log.error("Failed to seed locations: {}", e.getMessage());
        }
    }

    private Region saveOrUpdateRegion(Region region) {
        Optional<Region> existingRegion = regionRepository.findByNapaId(region.getNapaId());
        if (existingRegion.isPresent()) {
            Region regionToUpdate = existingRegion.get();
            regionToUpdate.setTiraCode(region.getTiraCode());
            Region updatedRegion = regionRepository.save(regionToUpdate);
            log.info("Updated region {}", updatedRegion.getName());
            return updatedRegion;
        }

        Region savedRegion = regionRepository.save(region);
        log.info("Created region {}", savedRegion.getName());
        return savedRegion;
    }

    private void processDistricts(List<District> districts, Region savedRegion) {
        if (districts != null) {
            for (District district : districts) {
                List<Ward> wards = district.getWards();
                district.setWards(null);
                District savedDistrict = saveOrUpdateDistrict(district, savedRegion);

                processWards(wards, savedDistrict);
            }
        }
    }

    private District saveOrUpdateDistrict(District district, Region savedRegion) {
        Optional<District> existingDistrict = districtRepository.findByNapaId(district.getNapaId());
        if (existingDistrict.isPresent()) {
            District districtToUpdate = existingDistrict.get();
            districtToUpdate.setTiraCode(district.getTiraCode());
            districtToUpdate.setRegion(savedRegion);
            District updatedDistrict = districtRepository.save(districtToUpdate);
            log.info("Updated district {}", updatedDistrict.getName());
            return updatedDistrict;
        }

        district.setRegion(savedRegion);
        District savedDistrict = districtRepository.save(district);
        log.info("Created district {}", savedDistrict.getName());
        return savedDistrict;
    }

    private void processWards(List<Ward> wards, District savedDistrict) {
        if (wards != null) {
            for (Ward ward : wards) {
                if (!wardRepository.existsByNapaId(ward.getNapaId())) {
                    ward.setDistrict(savedDistrict);
                    wardRepository.save(ward);
                    log.info("Created ward {}", ward.getName());
                } else {
                    log.info("Skipping existing ward {}", ward.getName());
                }
            }
        }
    }

}
