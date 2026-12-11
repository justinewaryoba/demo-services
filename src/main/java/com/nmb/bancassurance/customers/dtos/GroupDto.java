package com.nmb.bancassurance.customers.dtos;

import com.nmb.bancassurance.customers.dtos.response.DistrictResponseDto;
import com.nmb.bancassurance.customers.dtos.response.RegionResponseDto;
import com.nmb.bancassurance.customers.dtos.response.WardResponseDto;
import com.nmb.bancassurance.customers.enumeration.CustomerStatus;
import com.nmb.bancassurance.customers.enumeration.GroupStatus;
import com.nmb.bancassurance.customers.models.Customer;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
public class GroupDto {
    private Long id;
    private String name;
    private String street;
    private String email;
    private String reference;
    private String createdAt;
    private String updatedAt;
    private String updatedBy;
    private String phoneNumber;
    private GroupStatus status;
    private boolean eligibleForCover;
    private CustomerStatus coverRestriction;
    private Long numberOfMembers;
    private RegionResponseDto region;
    private Customer.Actor createdBy;
    private DistrictResponseDto district;
    private WardResponseDto ward;

    private AccountDto account;
}
