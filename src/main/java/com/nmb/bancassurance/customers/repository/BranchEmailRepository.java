package com.nmb.bancassurance.customers.repository;

import com.nmb.bancassurance.customers.models.BranchEmail;
import com.nmb.bancassurance.shared.repositories.BaseRepository;
import jakarta.transaction.Transactional;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

@Repository
public interface BranchEmailRepository extends BaseRepository<BranchEmail> {

    @Modifying
    @Transactional
    @Query("DELETE FROM BranchEmail  be WHERE be.branch.id = :branchId")
    void deleteByBranchId(Long branchId);
}
