package com.nmb.bancassurance.customers.repository;

import com.nmb.bancassurance.customers.models.Region;
import com.nmb.bancassurance.shared.repositories.BaseRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface RegionRepository extends BaseRepository<Region> {
    @Query("SELECT r FROM Region r WHERE LOWER(r.name) LIKE LOWER(CONCAT('%', :name, '%')) ORDER BY r.name ASC")
    Page<Region> findAllRegions(@Param("name") String name, Pageable pageable);

    boolean existsByNameEqualsIgnoreCase(String name);

    @Query("SELECT r FROM Region r WHERE LOWER(r.name) = LOWER(:regionName)")
    Optional<Region> findByNameEqualsIgnoreCase(String regionName);

    boolean existsByNapaId(String napaId);

    Optional<Region> findByNapaId(String napaId);
}
