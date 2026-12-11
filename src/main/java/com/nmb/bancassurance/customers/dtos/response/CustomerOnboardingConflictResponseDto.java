package com.nmb.bancassurance.customers.dtos.response;

import com.nmb.bancassurance.customers.dtos.AccountDto;
import com.nmb.bancassurance.customers.dtos.IdentificationDto;
import com.nmb.bancassurance.customers.enumeration.ClientType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CustomerOnboardingConflictResponseDto {
    private boolean accountMatch;
    private boolean phoneMatch;
    private boolean idMatch;
    private String matchedBy;
    private ExistingCustomerDto customer;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ExistingCustomerDto {
        private Long existingCustomerId;
        private String customerNumber;
        private ClientType customerType;
        private String fullName;
        private String primaryPhone;
        private List<String> phoneNumbers;
        private List<AccountDto> accounts;
        private List<IdentificationDto> identities;
    }
}
