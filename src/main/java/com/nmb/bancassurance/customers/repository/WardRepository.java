package com.nmb.bancassurance.customers.repository;

import com.nmb.bancassurance.customers.models.Ward;
import com.nmb.bancassurance.shared.repositories.BaseRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface WardRepository extends BaseRepository<Ward> {
    @Query("""
            SELECT w FROM Ward w
            WHERE w.district.id = :districtId
            AND LOWER(w.name) LIKE LOWER(CONCAT('%', :searchQuery, '%'))
            ORDER BY w.name ASC
    """)
    Page<Ward> findAllWardsByDistrictId(Long districtId, String searchQuery, Pageable pageable);

    List<Ward> findByDistrictId(Long districtId);

    boolean existsByNameEqualsIgnoreCase(String wardName);

    boolean existsByNapaId(String napaId);

    @Query("""
        SELECT w FROM Ward w
        WHERE LOWER(w.name) = LOWER(:wardName)
        ORDER BY w.createdAt
        LIMIT 1
    """)
    Optional<Ward> findByNameIgnoreCase(String wardName);
}
