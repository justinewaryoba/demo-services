package com.nmb.bancassurance.customers.repository;

import com.nmb.bancassurance.customers.enumeration.RelationType;
import com.nmb.bancassurance.customers.models.Relationship;
import com.nmb.bancassurance.shared.repositories.BaseRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface RelationshipRepository extends BaseRepository<Relationship> {
    @Query("""
        SELECT DISTINCT r FROM Relationship r
        WHERE LOWER(r.name) LIKE LOWER(CONCAT('%', :searchQuery, '%'))
        AND (r.relationType IS NULL OR LOWER(r.relationType) LIKE LOWER(CONCAT('%', :relationType, '%')))
        AND (:filtered IS NULL OR r.name IN :filtered)
        AND (:nhif = false OR (r.nhifID IS NOT NULL AND r.nhifID <> ''))
    """)
    Page<Relationship> findAllRelationships(String searchQuery, List<String> filtered, boolean nhif, String relationType, Pageable pageable);

    Optional<Relationship> findByNameIgnoreCase(String name);

    @Query("""
        SELECT r FROM Relationship r
        WHERE LOWER(r.name) = LOWER(:name)
        AND r.nhifID = :nhifID
        AND r.relationType = :relationType
        ORDER BY r.nhifID ASC
        LIMIT 1
    """)
    Optional<Relationship> findByNameIgnoreCaseAndNHIFIdAndRelationType(String name, RelationType relationType, Long nhifID);

    @Query("""
        SELECT CASE WHEN COUNT(r) > 0 THEN true ELSE false END
        FROM Relationship r
        WHERE LOWER(r.name) = LOWER(:relation)
        AND r.relationType = :relationType
    """)
    boolean existsByNameIgnoreCaseAndRelationType(String relation, RelationType relationType);
}
