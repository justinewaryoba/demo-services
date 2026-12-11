package com.nmb.bancassurance.customers.repository.projections;

import com.nmb.bancassurance.customers.enumeration.CustomerStatus;
import com.nmb.bancassurance.customers.enumeration.OrganizationMemberRole;
import com.nmb.bancassurance.customers.enumeration.OrganizationMemberStatus;
import com.nmb.bancassurance.customers.enumeration.Gender;

import java.time.LocalDateTime;

public interface OrganizationMemberSummaryProjection {
    Long getId();
    Long getOrgId();
    Long getMemberId();
    String getFullName();
    String getCustomerNumber();
    Gender getGender();
    String getPhoneNumber();
    String getPrimaryEmail();
    OrganizationMemberRole getRole();
    OrganizationMemberStatus getStatus();
    CustomerStatus getCustomerStatus();
    Boolean getCustomerHasCompleteKyc();
    LocalDateTime getJoinedAt();
}
