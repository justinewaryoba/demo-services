package com.nmb.bancassurance.customers.repository;

import com.nmb.bancassurance.customers.models.Branch;
import com.nmb.bancassurance.shared.repositories.BaseRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.Set;

@Repository
public interface BranchRepository extends BaseRepository<Branch> {
    boolean existsByCode(String code);

    @Query("SELECT b FROM Branch b WHERE UPPER(b.code) IN :codes")
    List<Branch> findAllByNormalizedCodeIn(@Param("codes") Set<String> codes);

    @Query("""
        SELECT b FROM Branch b
        WHERE (
            LOWER(b.name) LIKE LOWER(CONCAT('%', :query, '%'))
            OR LOWER(b.region) LIKE LOWER(CONCAT('%', :query, '%'))
            OR LOWER(b.district) LIKE LOWER(CONCAT('%', :query, '%'))
            OR LOWER(b.code) LIKE LOWER(CONCAT('%', :query, '%'))
        )
        AND (
            :hasTiraCode = FALSE
            OR (b.tiraSalesPointCode IS NOT NULL AND TRIM(b.tiraSalesPointCode) <> '')
        )
        ORDER BY b.name
    """)
    Page<Branch> findAll(@Param("query") String query, @Param("hasTiraCode") boolean hasTiraCode, Pageable pageable);

    @Query("""
        SELECT b FROM Branch b
        LEFT JOIN FETCH b.managerEmails
        WHERE LOWER(b.code) = LOWER(:code)
    """)
    Branch findByCode(String code);

    Optional<Branch> findBranchByCode(String code);

    List<Branch> findByRegion(String region);

    @Query("""
        SELECT b FROM Branch b
        WHERE LOWER(b.region) = LOWER(:region) OR LOWER(b.district) = LOWER(:region)
        ORDER BY FUNCTION('RANDOM')
        LIMIT 1
    """)
    Optional<Branch> findRandomByRegionOrDistrict(String region);

    @Query(value = """
        SELECT *, (
            6371 * acos(
                cos(radians(:lat)) * cos(radians(latitude)) *
                cos(radians(longitude) - radians(:lng)) +
                sin(radians(:lat)) * sin(radians(latitude))
            )
        ) AS distance_km
        FROM branches
        WHERE latitude IS NOT NULL AND longitude IS NOT NULL
        ORDER BY distance_km
        LIMIT 1
    """, nativeQuery = true)
    Optional<Branch> findNearestBranch(@Param("lat") Double latitude, @Param("lng") Double longitude);

    @Query(value = """
        SELECT *, (
            6371 * acos(
                cos(radians(:lat)) * cos(radians(latitude)) *
                cos(radians(longitude) - radians(:lng)) +
                sin(radians(:lat)) * sin(radians(latitude))
            )
        ) AS distance_km
        FROM branches
        WHERE latitude IS NOT NULL AND longitude IS NOT NULL
        ORDER BY distance_km
        LIMIT :limit
    """, nativeQuery = true)
    List<Branch> findNearestBranches(@Param("lat") Double latitude, @Param("lng") Double longitude, @Param("limit") int limit);

    @Query(value = """
        SELECT * FROM branches
        WHERE latitude IS NOT NULL AND longitude IS NOT NULL
        AND (
            6371 * acos(
                cos(radians(:lat)) * cos(radians(latitude)) *
                cos(radians(longitude) - radians(:lng)) +
                sin(radians(:lat)) * sin(radians(latitude))
            )
        ) <= :radiusKm
        ORDER BY (
            6371 * acos(
                cos(radians(:lat)) * cos(radians(latitude)) *
                cos(radians(longitude) - radians(:lng)) +
                sin(radians(:lat)) * sin(radians(latitude))
            )
        )
    """, nativeQuery = true)
    List<Branch> findBranchesWithinRadius(@Param("lat") Double latitude, @Param("lng") Double longitude, @Param("radiusKm") Double radiusKm);

    @Query("""
        SELECT b FROM Branch b
        LEFT JOIN FETCH b.managerEmails
        WHERE b.id = :id
    """)
    Optional<Branch> findBranchById(Long id);
}
