package com.nmb.bancassurance.customers.services;

import com.nmb.bancassurance.customers.dtos.*;
import com.nmb.bancassurance.customers.dtos.request.*;
import com.nmb.bancassurance.customers.dtos.response.CustomerComprehensiveResponseDto;
import com.nmb.bancassurance.customers.dtos.response.CustomerOnboardingConflictResponseDto;
import com.nmb.bancassurance.customers.dtos.response.CustomerResponseDto;
import com.nmb.bancassurance.customers.dtos.response.CustomersStatsResponseDto;
import com.nmb.bancassurance.customers.dtos.response.ForeignerCustomerDetailsResponseDto;
import com.nmb.bancassurance.customers.dtos.response.ForeignResponseDto;
import com.nmb.bancassurance.customers.dtos.response.NmbCustomerBatchItemResponse;
import com.nmb.bancassurance.shared.dtos.APIResponder;
import jakarta.servlet.http.HttpServletRequest;

import java.util.List;

@SuppressWarnings({"unused"})
public interface CustomerService {
    String FETCH_CUSTOMERS_TOPIC = "fetch-customers";

    APIResponder.Paginated<CustomerDTO> fetchCustomers(HttpServletRequest servletRequest);

    APIResponder<Object> createCustomer(CustomerRequestDto requestDto);
    APIResponder<Object> createForeignerCustomer(ForeignerCustomerRequestDto requestDto);
    APIResponder.Paginated<ForeignResponseDto> fetchForeignerCustomers(HttpServletRequest servletRequest);
    APIResponder<ForeignerCustomerDetailsResponseDto> fetchForeignerCustomerById(Long customerId);
    APIResponder<Object> updateForeignerCustomer(Long customerId, ForeignerCustomerRequestDto requestDto);


    APIResponder<CustomerResponseDto> fetchCustomerById(Long customerId);
    CustomerResponseDto buildCustomerResponse(Long customerId);
    CustomerOnboardingConflictResponseDto buildCustomerOnboardingConflictResponse(Long customerId, String matchedBy);

    APIResponder<CustomerComprehensiveResponseDto> fetchCustomerComprehensive(Long customerId);

    APIResponder<Object> searchCustomer(SearchCustomerDto searchCustomerDto);
    APIResponder<Object> searchCustomersFromNmb(SearchCustomerDto searchCustomerDto);

    APIResponder<CustomersStatsResponseDto> getCustomersStatistics();

    APIResponder<CustomersStatsResponseDto.CustomerTypeStatsDto> getCustomerSegmentStatistics(String segment);

    APIResponder<List<AccountDto>> fetchCustomerAccounts(Long customerId);

    APIResponder<AccountDto> createCustomerAccount(Long customerId, AccountRequestDto accountRequestDto);

    APIResponder<AccountDto> updateCustomerAccount(Long customerId, Long accountId, AccountRequestDto accountRequestDto);

    APIResponder<AccountDto> refreshCustomerAccount(Long customerId, Long accountId);

    APIResponder<Object> verifyCustomerAccount(Long customerId, Long accountId, AccountVerificationRequest accountVerificationRequest);

    APIResponder<Object> updateCustomerInformation(Long customerId, CustomerRequestDto requestDto);

    APIResponder.Paginated<RelativeDto> fetchCustomerRelatives(HttpServletRequest servletRequest, Long customerId);

    APIResponder<Object> deleteCustomerAccount(Long customerId, Long accountId);
    APIResponder<Object> deleteCustomerPhoneNumber(Long customerId, String phoneNumber);
    APIResponder<Object> deleteCustomerIdentification(Long customerId, String idNumber);

    APIResponder.Paginated<RelationshipDto> fetchAllRelationships(HttpServletRequest servletRequest);

    APIResponder<CustomerDTO> createCustomerFromNMB(CreateNMBCustomerReq requestDto);

    APIResponder<List<NmbCustomerBatchItemResponse>> createCustomersFromNMB(
            NmbCustomerBatchRequest requestDto);

    APIResponder<Object> retrieveAuthCodeUserDetails(AuthCodeDetailsReq requestDto);

    APIResponder<CustomerDTO> updateCustomerMinimalInformation(Long customerId, UpdateCustomerMinimalRequestDto patchDto);
}
