package com.nmb.bancassurance.customers.repository;

import com.nmb.bancassurance.customers.models.NmbAccount;
import com.nmb.bancassurance.shared.repositories.BaseRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

@Repository
public interface NmbAccountRepository extends BaseRepository<NmbAccount> {
    @Query("""
            SELECT CASE WHEN COUNT(n) > 0 THEN true ELSE false END
            FROM NmbAccount n
            WHERE n.accountNumber = :accountNumber
    """)
    boolean existsByAccountNumber(String accountNumber);

    @Query("""
            SELECT na FROM NmbAccount na
            WHERE LOWER(na.accountName) LIKE LOWER(CONCAT('%', :searchQuery, '%'))
            OR LOWER(na.accountName) LIKE LOWER(CONCAT('%', :searchQuery, '%'))
    """)
    Page<NmbAccount> findAll(String searchQuery, Pageable pageable);

    @Query("""
            SELECT CASE WHEN COUNT(n) > 0 THEN true ELSE false END
            FROM NmbAccount n
            WHERE n.accountNumber = :accountNumber
            AND n.id <> :accountId
    """)
    boolean existsByAccountNumberAndIdNot(String accountNumber, Long accountId);
}
