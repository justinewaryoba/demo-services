package com.nmb.bancassurance.customers.repository;

import com.nmb.bancassurance.customers.enumeration.AccountChangeRequestStatus;
import com.nmb.bancassurance.customers.models.AccountChangeRequest;
import com.nmb.bancassurance.customers.models.NmbAccount;
import com.nmb.bancassurance.customers.models.PartnerAccount;
import com.nmb.bancassurance.shared.repositories.BaseRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

@Repository
public interface AccountChangeRequestRepository extends BaseRepository<AccountChangeRequest> {
    @Query("""
        SELECT CASE WHEN COUNT(acr) > 0 THEN true ELSE false END
        FROM AccountChangeRequest acr
        WHERE acr.partnerAccount = :partnerAccount
        AND acr.status = :accountChangeRequestStatus
    """)
    boolean existsPendingPartnerAccountChangeRequest(PartnerAccount partnerAccount, AccountChangeRequestStatus accountChangeRequestStatus);

    AccountChangeRequest findFirstByPartnerAccountAndStatus(PartnerAccount partnerAccount, AccountChangeRequestStatus status);

    AccountChangeRequest findFirstByNmbAccountAndStatus(NmbAccount nmbAccount, AccountChangeRequestStatus status);

    @Query("""
        SELECT CASE WHEN COUNT(acr) > 0 THEN true ELSE false END
        FROM AccountChangeRequest acr
        WHERE acr.nmbAccount = :nmbAccount
        AND acr.status = :accountChangeRequestStatus
    """)
    boolean existsPendingNmbAccountChangeRequest(NmbAccount nmbAccount, AccountChangeRequestStatus accountChangeRequestStatus);
}
