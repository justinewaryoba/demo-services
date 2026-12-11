package com.nmb.bancassurance.customers.seeder;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nmb.bancassurance.customers.enumeration.AccountStatus;
import com.nmb.bancassurance.customers.enumeration.PartnerStatus;
import com.nmb.bancassurance.customers.enumeration.PartnerType;
import com.nmb.bancassurance.customers.models.NmbAccount;
import com.nmb.bancassurance.customers.models.Partner;
import com.nmb.bancassurance.customers.models.PartnerAccount;
import com.nmb.bancassurance.customers.repository.InsurerAccountRepository;
import com.nmb.bancassurance.customers.repository.InsurerRepository;
import com.nmb.bancassurance.customers.repository.NmbAccountRepository;
import lombok.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.io.InputStream;
import java.util.Date;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class InsurerDataSeeder implements CommandLineRunner {
    private final ObjectMapper objectMapper;
    private final InsurerRepository insurerRepository;
    private final NmbAccountRepository nmbAccountRepository;
    private final InsurerAccountRepository insurerAccountRepository;

    @Override
    public void run(String... args) {
        seedInsurers();
        seedNmbAccounts();
    }

    private void seedInsurers() {
        try {
            InputStream inputStream = this.getClass().getClassLoader().getResourceAsStream("data/insurers.json");

            if (inputStream == null) {
                log.info("insurers.json file not found in resources/data/");
                return;
            }

            List<InsurerSeederDto> insurers = objectMapper.readValue(inputStream, new TypeReference<>() {});

            for (InsurerSeederDto insurerDto : insurers) {
                Partner partner = insurerRepository.findByInsurerCodeOrRegistrationNumber(insurerDto.getCode(), insurerDto.getRegistrationNumber());

                if (partner == null) {

                    Partner insurer = Partner.builder()
                            .name(insurerDto.getName())
                            .status(PartnerStatus.ACTIVE)
                            .registrationDate(new Date())
                            .partnerType(PartnerType.INSURER)
                            .insurerCode(insurerDto.getCode())
                            .tiraCode(insurerDto.getTiraCode())
                            .registrationNumber(insurerDto.getRegistrationNumber())
                            .build();

                    Partner savedInsurer = insurerRepository.save(insurer);
                    log.info("Seeded insurer: {}", savedInsurer.getName());

                    if (insurerDto.getAccounts() != null && !insurerDto.getAccounts().isEmpty()) {
                        processInsurerAccounts(insurerDto.getAccounts(), savedInsurer);
                    }
                } else {
                    log.info("Insurer already exists, skipping: {}", insurerDto.getName());
                    if (insurerDto.getAccounts() != null && !insurerDto.getAccounts().isEmpty()) {
                        processInsurerAccounts(insurerDto.getAccounts(), partner);
                    }
                }
            }

        } catch (Exception e) {
            log.info("Error seeding insurers: {}", e.getMessage());
        }
    }

    private void processInsurerAccounts(List<PartnerAccount> accounts, Partner savedInsurer) {
        for (PartnerAccount account : accounts) {
            if (!insurerAccountRepository.existsByAccountAndPartnerId(account.getAccountNumber(), savedInsurer.getId())) {
                account.setPartner(savedInsurer);
                account.setStatus(AccountStatus.ACTIVE);
                insurerAccountRepository.save(account);
                log.info("Seeded account: {} for insurer: {}", account.getAccountNumber(), savedInsurer.getName());
            } else {
                log.info("Account already exists for {}, skipping: {}", savedInsurer.getName(), account.getAccountNumber());
            }
        }
    }

    private void seedNmbAccounts() {
        try {
            InputStream inputStream = this.getClass().getClassLoader().getResourceAsStream("data/nmb_accounts.json");

            if (inputStream == null) {
                log.info("nmb_accounts.json file not found in resources/data/");
                return;
            }

            List<NmbAccount> nmbAccounts = objectMapper.readValue(inputStream, new TypeReference<>() {});

            for (NmbAccount account : nmbAccounts) {
                if (!nmbAccountRepository.existsByAccountNumber(account.getAccountNumber())) {
                    account.setStatus(AccountStatus.ACTIVE);
                    nmbAccountRepository.save(account);
                    log.info("Seeded NMB account: {}", account.getAccountNumber());
                } else {
                    log.info("NMB account already exists, skipping: {}", account.getAccountNumber());
                }
            }

        } catch (Exception e) {
            log.info("Error seeding NMB accounts: {}", e.getMessage());
        }
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class InsurerSeederDto {
        private String name;
        private String code;
        private String tiraCode;
        private String registrationNumber;
        private List<PartnerAccount> accounts;
    }
}
