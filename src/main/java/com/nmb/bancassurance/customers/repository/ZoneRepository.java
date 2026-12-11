package com.nmb.bancassurance.customers.repository;

import com.nmb.bancassurance.customers.models.Zone;
import com.nmb.bancassurance.shared.repositories.BaseRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ZoneRepository extends BaseRepository<Zone> {
    Zone findByCode(String code);
}
