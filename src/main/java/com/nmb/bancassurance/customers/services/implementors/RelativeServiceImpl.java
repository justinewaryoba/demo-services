package com.nmb.bancassurance.customers.services.implementors;

import com.nmb.bancassurance.customers.components.GatewayXClient;
import com.nmb.bancassurance.customers.dtos.response.NHIFRelationResponse;
import com.nmb.bancassurance.customers.enumeration.IdType;
import com.nmb.bancassurance.customers.enumeration.RelationType;
import com.nmb.bancassurance.customers.events.dtos.CustomerNHIFUpdateEvent;
import com.nmb.bancassurance.customers.events.dtos.RelativeRequestDto;
import com.nmb.bancassurance.customers.models.Customer;
import com.nmb.bancassurance.customers.models.Identification;
import com.nmb.bancassurance.customers.models.Relationship;
import com.nmb.bancassurance.customers.models.Relative;
import com.nmb.bancassurance.customers.repository.CustomerRepository;
import com.nmb.bancassurance.customers.repository.IdentificationRepository;
import com.nmb.bancassurance.customers.repository.RelationshipRepository;
import com.nmb.bancassurance.customers.repository.RelativeRepository;
import com.nmb.bancassurance.customers.services.RelativeService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class RelativeServiceImpl implements RelativeService {
    private final GatewayXClient gatewayXClient;
    private final RelativeRepository relativeRepository;
    private final CustomerRepository customerRepository;
    private final RelationshipRepository relationshipRepository;
    private final IdentificationRepository identificationRepository;

    @Override
    public void createRelativeFromEvent(List<RelativeRequestDto> relativeRequestDtoList) {
        for (RelativeRequestDto relativeRequestDto : relativeRequestDtoList) {
            Relative relative = relativeRequestDto.toRelativeModel();
            long customerId = relativeRequestDto.getCustomerId();
            String relationshipName = relativeRequestDto.getRelationToOwner();

            String validationErrors = relativeRequestDto.validate();

            if (validationErrors != null) {
                log.error("Validation errors for Relative creation: {}. Skipping creation for Customer ID {}", validationErrors, customerId);
                continue;
            }

            Relationship relationship;

            if (isLongValue(relationshipName)) {
                long relationshipId = Long.parseLong(relationshipName);
                relationship = relationshipRepository.findById(relationshipId).orElse(null);
            } else {
                relationship = relationshipRepository.findByNameIgnoreCase(relationshipName).orElse(null);
            }

            Customer customer = customerRepository.findById(customerId).orElse(null);

            if (customer == null) {
                log.error("Customer with ID {} not found. Cannot create relative.", customerId);
                return;
            }

            relative.setCustomer(customer);
            relative.setRelationship(relationship);

            boolean exists = relativeRepository.existsByCustomerIdPhoneNumberAndIdNumber(customerId, relative.getIdNumber(), relative.getPhoneNumber(), relative.getDependentNumber());

            if (!exists) {
                relativeRepository.save(relative);
                log.info("Relative created for Customer ID {}: {}", customerId, relative);
            }
        }
    }

    @Override
    public void createDependentFromEvent(CustomerNHIFUpdateEvent relativeRequestDto) {
        try {
            Long customerId = relativeRequestDto.getCustomerId();
            Customer customer = customerRepository.findById(customerId).orElse(null);
            List<RelativeRequestDto> dependents = relativeRequestDto.getDependents();

            if (customer == null) {
                log.error("Customer with ID {} not found. Cannot create dependent.", customerId);
                return;
            }

            if (dependents != null && !dependents.isEmpty()) {
                dependents.forEach(dependent -> dependent.setCustomerId(1L));
                createRelativeFromEvent(dependents);
            }

            if (relativeRequestDto.getNationalId() == null || relativeRequestDto.getNationalId().isEmpty()) {
                log.info("No National ID provided in NHIF update event for Customer ID {}. Skipping identification creation.", customerId);
                return;
            }

            // Update customer details with those from NHIF
            customer.setLastName(relativeRequestDto.getLastName());
            customer.setFirstName(relativeRequestDto.getFirstName());
            customer.setMiddleName(relativeRequestDto.getMiddleName());

            Optional<Identification> identificationOpt = identificationRepository.findByCustomerIdNumber(relativeRequestDto.getNationalId());

            if (identificationOpt.isEmpty()) {
                Identification identification = Identification.builder()
                        .idType(IdType.NATIONAL_ID)
                        .idNumber(relativeRequestDto.getNationalId())
                        .customer(customer)
                        .build();

                identificationRepository.save(identification);
                log.info("Created new Identification for Customer ID {}: {}", customerId, identification);
            }
            customerRepository.save(customer);
            log.info("Updated customer details for Customer ID {}: {}", customerId, customer);

        } catch (Exception e) {
            log.info("Failed to create dependents from event. Error: {}", e.getMessage());
        }
    }

    @Override
    @Transactional
    public void processNhifRelations() {
        try {
            List<NHIFRelationResponse.NHIFRelationDto> nhifTotoRelations = fetchNhifTotoRelations();
            List<NHIFRelationResponse.NHIFRelationDto> nhifVifurushiRelations = fetchNhifVifurushiRelations();

            if (!nhifTotoRelations.isEmpty()) {
                persistNHIFRelations(nhifTotoRelations, RelationType.TOTO);
            }

            if (!nhifVifurushiRelations.isEmpty()) {
                persistNHIFRelations(nhifVifurushiRelations, RelationType.VIFURUSHI);
            }
        } catch (Exception e) {
            log.error("Error processing NHIF relations: {}", e.getMessage());
        }
    }

    private List<NHIFRelationResponse.NHIFRelationDto> fetchNhifVifurushiRelations() {
        var response = gatewayXClient.getVifurushiRelationships(NHIFRelationResponse.class);
        if (response != null && response.isSuccessful()) {
            return response.getData();
        } else {
            log.error("Failed to fetch NHIF Vifurushi relations or response is null");
            return List.of();
        }
    }

    private void persistNHIFRelations(List<NHIFRelationResponse.NHIFRelationDto> nhifRelations, RelationType relationType) {
        for (NHIFRelationResponse.NHIFRelationDto nhifRelationDto : nhifRelations) {
            Long nhifRelationID = nhifRelationDto.getRelationshipID();
            String relationName = nhifRelationDto.getRelationshipName();

            Relationship existingRelationship = relationshipRepository.findByNameIgnoreCaseAndNHIFIdAndRelationType(relationName, relationType, nhifRelationID).orElse(null);

            if (existingRelationship != null) {
                log.info("Relationship '{}' already exists. Skipping.", relationName);
                continue;
            }

            Relationship newRelationship = Relationship.builder()
                    .name(relationName)
                    .relationType(relationType)
                    .nhifID(String.valueOf(nhifRelationID))
                    .build();

            relationshipRepository.save(newRelationship);
            log.info("Saved new NHIF relationship: {}", newRelationship);
        }
    }

    private List<NHIFRelationResponse.NHIFRelationDto> fetchNhifTotoRelations() {
        var response = gatewayXClient.getTotoRelationships(NHIFRelationResponse.class);
        if (response != null && response.isSuccessful() && response.isValid()) {
            return response.getData();
        } else {
            log.error("Failed to fetch NHIF Toto relations or response is null");
            return List.of();
        }
    }

    private boolean isLongValue(String value) {
        try {
            Long.parseLong(value);
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }
}
