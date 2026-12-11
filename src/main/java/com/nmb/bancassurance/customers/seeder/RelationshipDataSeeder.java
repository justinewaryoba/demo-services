package com.nmb.bancassurance.customers.seeder;

import com.nmb.bancassurance.customers.enumeration.RelationType;
import com.nmb.bancassurance.customers.models.Relationship;
import com.nmb.bancassurance.customers.repository.RelationshipRepository;
import com.nmb.bancassurance.customers.services.RelativeService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class RelationshipDataSeeder implements CommandLineRunner {
    private final RelationshipRepository relationshipRepository;
    private final RelativeService relativeService;

    @Value("${app.config.sync.relationship.enabled}")
    private boolean syncFromNhif;

    @Override
    public void run(String... args) throws Exception {
        seedPredefinedRelationships();

        if (syncFromNhif) {
            saveRelationsFromNhif();
        }
    }

    private void seedPredefinedRelationships() {
        List<String> predefinedRelations = Arrays.asList(
                "Mother",
                "Father",
                "Child",
                "Brother",
                "Grand Father",
                "Grand Mother",
                "Spouse",
                "Sister",
                "Brother in law",
                "Sister in law",
                "Mother in law",
                "Father in law",
                "Employee",
                "Employer",
                "Neighbour",
                "Nominee"
        );

        for (String relation : predefinedRelations) {
            boolean exists = relationshipRepository.existsByNameIgnoreCaseAndRelationType(relation, RelationType.OTHER);
            if (!exists) {
                Relationship newRelation = Relationship.builder()
                        .name(relation)
                        .relationType(RelationType.OTHER)
                        .build();

                relationshipRepository.saveAndFlush(newRelation);
                log.info("Seeded predefined relationship: {}", relation);
            }
        }
    }

    private void saveRelationsFromNhif() {
        relativeService.processNhifRelations();
    }
}
