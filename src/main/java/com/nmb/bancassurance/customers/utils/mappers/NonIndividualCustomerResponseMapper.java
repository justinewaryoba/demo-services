package com.nmb.bancassurance.customers.utils.mappers;

import com.nmb.bancassurance.customers.dtos.AccountDto;
import com.nmb.bancassurance.customers.dtos.IdentificationDto;
import com.nmb.bancassurance.customers.dtos.response.NonIndividualCustomerResponseDto;
import com.nmb.bancassurance.customers.enumeration.EmailType;
import com.nmb.bancassurance.customers.enumeration.OrganizationMemberStatus;
import com.nmb.bancassurance.customers.enumeration.PhoneType;
import com.nmb.bancassurance.customers.models.*;
import com.nmb.bancassurance.customers.repository.*;
import com.nmb.bancassurance.customers.services.AccountService;
import com.nmb.bancassurance.customers.utils.DateFormatter;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class NonIndividualCustomerResponseMapper {
    private final AccountService accountService;
    private final PhoneNumberRepository phoneNumberRepository;
    private final EmailAddressRepository emailAddressRepository;
    private final IdentificationRepository identificationRepository;
    private final OrganizationDetailRepository organizationDetailRepository;
    private final ContactPersonRepository contactPersonRepository;
    private final OrganizationMemberRepository organizationMemberRepository;

    public NonIndividualCustomerResponseDto toResponse(Customer customer) {
        Long customerPk = customer.getId();

        List<AccountDto> accounts = Optional.ofNullable(accountService.fetchCustomerAccounts(customerPk))
                .orElse(List.of())
                .stream()
                .map(Account::toDTO)
                .toList();

        List<IdentificationDto> identities = Optional.ofNullable(identificationRepository.findByCustomerId(customerPk))
                .orElse(List.of())
                .stream()
                .map(Identification::toDTO)
                .toList();

        String primaryPhone = phoneNumberRepository
                .findPrimaryPhoneByCustomerId(customerPk, PhoneType.PRIMARY)
                .map(PhoneNumber::getNumber)
                .orElse(null);

        String primaryEmail = emailAddressRepository
                .findByCustomerId(customerPk, EmailType.PRIMARY)
                .map(EmailAddress::getEmail)
                .orElse(null);

        NonIndividualCustomerResponseDto.OrganizationInfoDto organizationInfo = organizationDetailRepository
                .findByCustomerId(customerPk)
                .map(this::mapOrganizationInfo)
                .orElse(null);

        NonIndividualCustomerResponseDto.ContactPersonDto contactPerson = contactPersonRepository
                .findByCustomerId(customerPk)
                .map(this::mapContactPerson)
                .orElse(null);

        return NonIndividualCustomerResponseDto.builder()
                .id(customerPk)
                .customerId(customer.getUserNumber())
                .status(customer.getStatus())
                .clientType(customer.getClientType())
                .organizationName(customer.getOrganizationName())
                .primaryPhone(primaryPhone)
                .primaryEmail(primaryEmail)
                .organizationInfo(organizationInfo)
                .memberCount(organizationMemberRepository.countByOrganizationCustomerIdAndStatus(customerPk, OrganizationMemberStatus.ACTIVE))
                .accounts(accounts)
                .identities(identities)
                .contactPerson(contactPerson)
                .createdAt(customer.getCreatedAt() != null ? DateFormatter.formatToDateTime(customer.getCreatedAt()) : null)
                .updatedAt(customer.getFormattedUpdatedAt())
                .createdBy(customer.getCreatedBy() != null ? customer.getCreatedBy().getFullName() : null)
                .updatedBy(customer.getUpdatedBy())
                .build();
    }

    private NonIndividualCustomerResponseDto.OrganizationInfoDto mapOrganizationInfo(OrganizationDetail detail) {
        return NonIndividualCustomerResponseDto.OrganizationInfoDto.builder()
                .businessType(detail.getBusinessType())
                .vrnNumber(detail.getVrnNumber())
                .registrationNumber(detail.getRegistrationNumber())
                .registrationDate(detail.getRegistrationDate() != null ? DateFormatter.formatToDate(detail.getRegistrationDate()) : null)
                .countryOfRegistration(detail.getCountryOfRegistration() != null ? detail.getCountryOfRegistration().getCountry() : null)
                .build();
    }

    private NonIndividualCustomerResponseDto.ContactPersonDto mapContactPerson(ContactPerson contact) {
        return NonIndividualCustomerResponseDto.ContactPersonDto.builder()
                .fullName(contact.getFullName())
                .phone(contact.getPhone())
                .email(contact.getEmail())
                .build();
    }
}
