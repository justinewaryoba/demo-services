package com.nmb.bancassurance.customers.repository;

import com.nmb.bancassurance.customers.models.Nationality;
import com.nmb.bancassurance.shared.repositories.BaseRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface NationalityRepository extends BaseRepository<Nationality> {
    boolean existsByCode(String code);

    @Query("""
        SELECT n FROM Nationality n
        WHERE (
            LOWER(n.name) LIKE LOWER(CONCAT('%', :query, '%'))
            OR LOWER(n.code) LIKE LOWER(CONCAT('%', :query, '%'))
            OR LOWER(n.isoCode) LIKE LOWER(CONCAT('%', :query, '%'))
        )
    """)
    Page<Nationality> findAll(String query, Pageable pageable);

    Optional<Nationality> findByIsoCode(String isoCode);

    @Query("""
        SELECT n FROM Nationality n
        WHERE LOWER(n.name) = LOWER(:name)
        OR n.isoCode = :isoCode
        OR n.code = :code
        ORDER BY n.name ASC
        LIMIT 1
    """)
    Optional<Nationality> findByNameIgnoreCaseOrIsoCodeOrCode(String name, String isoCode, String code);
}

