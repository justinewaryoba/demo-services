package com.nmb.bancassurance.customers.utils.mappers;

import com.nmb.bancassurance.customers.components.OrganizationCustomerResponseComponent;
import com.nmb.bancassurance.customers.dtos.AccountDto;
import com.nmb.bancassurance.customers.dtos.CreatorDto;
import com.nmb.bancassurance.customers.dtos.IdentificationDto;
import com.nmb.bancassurance.customers.dtos.response.OrganizationCustomerResponseDto;
import com.nmb.bancassurance.customers.enumeration.EmailType;
import com.nmb.bancassurance.customers.enumeration.PhoneType;
import com.nmb.bancassurance.customers.models.*;
import com.nmb.bancassurance.customers.utils.DateFormatter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Slf4j
@Component
public class OrganizationCustomerResponseMapper {
    private final OrganizationCustomerResponseComponent component;

    public OrganizationCustomerResponseMapper(OrganizationCustomerResponseComponent component) {
        this.component = component;
    }

    public OrganizationCustomerResponseDto toResponse(Customer customer) {
        Long customerId = customer.getId();

        List<AccountDto> accounts = Optional.ofNullable(component.getAccountService().fetchCustomerAccounts(customerId))
                .orElse(List.of())
                .stream()
                .map(Account::toDTO)
                .toList();

        List<IdentificationDto> identities = Optional.ofNullable(component.getIdentificationRepository().findByCustomerId(customerId))
                .orElse(List.of())
                .stream()
                .map(Identification::toDTO)
                .toList();

        String primaryPhone = component.getPhoneNumberRepository()
                .findPrimaryPhoneByCustomerId(customerId, PhoneType.PRIMARY)
                .map(PhoneNumber::getNumber)
                .orElse(null);

        String primaryEmail = component.getEmailAddressRepository()
                .findByCustomerId(customerId, EmailType.PRIMARY)
                .map(EmailAddress::getEmail)
                .orElse(null);

        OrganizationCustomerResponseDto.OrganizationInfoDto organizationInfo = component.getOrganizationDetailRepository()
                .findByCustomerId(customerId)
                .map(this::mapOrganizationInfo)
                .orElse(null);

        OrganizationCustomerResponseDto.ContactPersonInfoDto contactPerson = component.getContactPersonRepository()
                .findByCustomerId(customerId)
                .map(this::mapContactPerson)
                .orElse(null);

        CreatorDto createdBy = customer.getCreatedBy() == null
                ? null
                : CreatorDto.builder()
                .fullName(customer.getCreatedBy().getFullName())
                .position(customer.getCreatedBy().getBusinessUnitName())
                .imageUrl(null)
                .build();

        return OrganizationCustomerResponseDto.builder()
                .id(customer.getId())
                .customerId(customer.getUserNumber())
                .status(customer.getStatus())
                .clientType(customer.getClientType())
                .organizationName(customer.getOrganizationName())
                .primaryPhone(primaryPhone)
                .primaryEmail(primaryEmail)
                .accounts(accounts)
                .identities(identities)
                .organizationInfo(organizationInfo)
                .contactPerson(contactPerson)
                .createdBy(createdBy)
                .updatedBy(customer.getUpdatedBy())
                .createdAt(customer.getCreatedAt() != null ? DateFormatter.formatToDateTime(customer.getCreatedAt()) : null)
                .updatedAt(customer.getFormattedUpdatedAt())
                .build();
    }

    private OrganizationCustomerResponseDto.OrganizationInfoDto mapOrganizationInfo(OrganizationDetail detail) {
        return OrganizationCustomerResponseDto.OrganizationInfoDto.builder()
                .businessType(detail.getBusinessType())
                .vrnNumber(detail.getVrnNumber())
                .registrationNumber(detail.getRegistrationNumber())
                .registrationDate(detail.getRegistrationDate() != null ? DateFormatter.formatToDate(detail.getRegistrationDate()) : null)
                .countryOfRegistration(detail.getCountryOfRegistration() != null ? detail.getCountryOfRegistration().getCountry() : null)
                .build();
    }

    private OrganizationCustomerResponseDto.ContactPersonInfoDto mapContactPerson(ContactPerson contactPerson) {
        return OrganizationCustomerResponseDto.ContactPersonInfoDto.builder()
                .fullName(contactPerson.getFullName())
                .phone(contactPerson.getPhone())
                .email(contactPerson.getEmail())
                .build();
    }
}

