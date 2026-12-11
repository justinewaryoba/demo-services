package com.nmb.bancassurance.customers.seeder;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nmb.bancassurance.customers.models.Nationality;
import com.nmb.bancassurance.customers.repository.NationalityRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.io.InputStream;
import java.util.List;
import java.util.Optional;

@Slf4j
@Component
@Transactional
@RequiredArgsConstructor
public class NationalitySeeder implements CommandLineRunner {
    private final ObjectMapper objectMapper;
    private final NationalityRepository nationalityRepository;

    @Override
    public void run(String... args) {
        seedNationalities();
    }

    public void seedNationalities() {
        try {
            long nationalityCount = nationalityRepository.count();

            if (nationalityCount > 1) {
                log.warn("Nationality seed has already run, Skipping...");
                return;
            }

            InputStream inputStream = getClass().getClassLoader().getResourceAsStream("data/nationalities.json");
            if (inputStream == null) return;
            log.info("Seeding nationalities...");
            List<Nationality> nationalities = objectMapper.readValue(inputStream, new TypeReference<>() { });
            for (Nationality nationality : nationalities) {
                Optional<Nationality> nationalityOptional = nationalityRepository.findByIsoCode(nationality.getIsoCode());

                if (nationalityOptional.isPresent()) {
                    Nationality existingNationality = nationalityOptional.get();
                    existingNationality.setName(nationality.getName());
                    existingNationality.setCode(nationality.getCode());
                    existingNationality.setCountry(nationality.getCountry());
                    existingNationality.setIsoCode(nationality.getIsoCode());
                    nationalityRepository.save(existingNationality);
                    log.info("Successfully Updated nationality: {} ({})", nationality.getName(), nationality.getCode());
                } else {
                    nationalityRepository.save(nationality);
                    log.info("Successfully created nationality: {} ({})", nationality.getName(), nationality.getCode());
                }
            }
        } catch (Exception e) {
            log.info("Failed to seed nationalities: {}", e.getMessage());
        }
    }
}

