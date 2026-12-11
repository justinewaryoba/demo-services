package com.nmb.bancassurance.customers.repository;

import com.nmb.bancassurance.customers.enumeration.EmailType;
import com.nmb.bancassurance.customers.models.EmailAddress;
import com.nmb.bancassurance.shared.repositories.BaseRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface EmailAddressRepository extends BaseRepository<EmailAddress> {
    @Query("""
            SELECT e FROM EmailAddress e
            WHERE e.emailType = :emailType AND e.customer.id = :customerId
            ORDER BY e.id DESC
            LIMIT 1
    """)
    Optional<EmailAddress> findByCustomerId(Long customerId, EmailType emailType);
}
