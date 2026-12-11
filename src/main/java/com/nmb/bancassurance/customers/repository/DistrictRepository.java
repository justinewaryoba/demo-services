package com.nmb.bancassurance.customers.repository;

import com.nmb.bancassurance.customers.models.District;
import com.nmb.bancassurance.shared.repositories.BaseRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DistrictRepository extends BaseRepository<District> {
    @Query("SELECT d FROM District d WHERE d.region.id = :regionId AND LOWER(d.name) LIKE LOWER(CONCAT('%', :searchQuery, '%'))")
    Page<District> findAllDistrictsByRegionId(@Param("regionId") Long regionId, @Param("searchQuery") String searchQuery, Pageable pageable);

    List<District> findByRegionId(Long regionId);

    boolean existsByNameEqualsIgnoreCase(String name);

    @Query("SELECT d FROM District d WHERE LOWER(d.name) = LOWER(:districtName)")
    Optional<District> findByNameEqualsIgnoreCase(String districtName);

    boolean existsByNapaId(String napaId);

    Optional<District> findByNapaId(String napaId);
}
