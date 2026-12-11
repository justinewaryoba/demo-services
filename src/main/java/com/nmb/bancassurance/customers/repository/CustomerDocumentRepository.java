package com.nmb.bancassurance.customers.repository;

import com.nmb.bancassurance.customers.enumeration.CustomerDocumentType;
import com.nmb.bancassurance.customers.models.CustomerDocument;
import com.nmb.bancassurance.shared.repositories.BaseRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface CustomerDocumentRepository extends BaseRepository<CustomerDocument> {
    @Query("SELECT d FROM CustomerDocument d WHERE d.customerDocumentType = :type and d.customer.id = :customerId")
    Optional<CustomerDocument> findByCustomerIdAndDocumentType(@Param("customerId") Long customerId, @Param("type") CustomerDocumentType type);
}
