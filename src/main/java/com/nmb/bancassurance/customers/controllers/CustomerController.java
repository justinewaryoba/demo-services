package com.nmb.bancassurance.customers.controllers;

import com.nmb.bancassurance.customers.dtos.*;
import com.nmb.bancassurance.customers.dtos.request.*;
import com.nmb.bancassurance.customers.dtos.response.CustomerComprehensiveResponseDto;
import com.nmb.bancassurance.customers.dtos.response.CustomerResponseDto;
import com.nmb.bancassurance.customers.dtos.response.CustomersStatsResponseDto;
import com.nmb.bancassurance.customers.dtos.response.ForeignerCustomerDetailsResponseDto;
import com.nmb.bancassurance.customers.dtos.response.ForeignResponseDto;
import com.nmb.bancassurance.customers.dtos.response.NmbCustomerBatchItemResponse;
import com.nmb.bancassurance.customers.services.CustomerService;
import com.nmb.bancassurance.customers.services.NationalityService;
import com.nmb.bancassurance.customers.services.RelativeService;
import com.nmb.bancassurance.customers.utils.permissions.PermissionValues;
import com.nmb.bancassurance.securitylibrary.annotations.RequirePermission;
import com.nmb.bancassurance.shared.dtos.APIResponder;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@Validated
@RestController
@RequestMapping("/api/v1/customers")
@RequiredArgsConstructor
public class CustomerController {
    private final CustomerService customerService;
    private final RelativeService relativeService;
    private final NationalityService nationalityService;

    @GetMapping
    public APIResponder.Paginated<CustomerDTO> fetchCustomers(HttpServletRequest servletRequest) {
        return customerService.fetchCustomers(servletRequest);
    }

    @PostMapping
    @RequirePermission(PermissionValues.CREATE_CUSTOMER_MAKER)
    public APIResponder<Object> createCustomer(@Valid @RequestBody CustomerRequestDto requestDto) {
        return customerService.createCustomer(requestDto);
    }

    @PostMapping("foreigner")
    @RequirePermission(PermissionValues.CREATE_CUSTOMER_MAKER)
    public APIResponder<Object> createForeignerCustomer(@Valid @RequestBody ForeignerCustomerRequestDto requestDto) {
        return customerService.createForeignerCustomer(requestDto);
    }

    @GetMapping("foreigner")
    public APIResponder.Paginated<ForeignResponseDto> fetchForeignerCustomers(HttpServletRequest servletRequest) {
        return customerService.fetchForeignerCustomers(servletRequest);
    }

    @GetMapping("foreigner/{customerId}")
    public APIResponder<ForeignerCustomerDetailsResponseDto> fetchForeignerCustomerById(@Valid @Positive @NotNull @PathVariable Long customerId) {
        return customerService.fetchForeignerCustomerById(customerId);
    }

    @PutMapping("foreigner/{customerId}")
    @RequirePermission({ PermissionValues.UPDATE_CUSTOMER_MAKER })
    public APIResponder<Object> updateForeignerCustomer(
            @Valid @Positive @NotNull @PathVariable Long customerId,
            @Valid @RequestBody ForeignerCustomerRequestDto requestDto
    ) {
        return customerService.updateForeignerCustomer(customerId, requestDto);
    }

    @PostMapping("nmb")
    public APIResponder<CustomerDTO> processNMBCustomer(@Valid @RequestBody CreateNMBCustomerReq requestDto) {
        return customerService.createCustomerFromNMB(requestDto);
    }

    @PostMapping("nmb/batch")
    public APIResponder<List<NmbCustomerBatchItemResponse>> processNMBCustomers(
            @Valid @RequestBody NmbCustomerBatchRequest requestDto) {
        return customerService.createCustomersFromNMB(requestDto);
    }

    @PostMapping("nmb/auth-code")
    public APIResponder<Object> getAuthCodeUserDetails(@Valid @RequestBody AuthCodeDetailsReq requestDto) {
        return customerService.retrieveAuthCodeUserDetails(requestDto);
    }

    @GetMapping("relationships")
    public APIResponder.Paginated<RelationshipDto> fetchRelationships(HttpServletRequest servletRequest) {
        return customerService.fetchAllRelationships(servletRequest);
    }

    @PostMapping("relationships/sync")
    public APIResponder<Object> syncRelationships() {
        relativeService.processNhifRelations();
        return APIResponder.ok("Relationships synchronization initiated successfully");
    }

    @GetMapping("nationalities")
    public APIResponder.Paginated<NationalityDto> fetchNationalities(HttpServletRequest servletRequest) {
        return nationalityService.fetchAll(servletRequest);
    }

    @GetMapping("stats")
    public APIResponder<CustomersStatsResponseDto> getCustomersStatistics() {
        return customerService.getCustomersStatistics();
    }

    @GetMapping("stats/{segment}")
    public APIResponder<CustomersStatsResponseDto.CustomerTypeStatsDto> getCustomerSegmentStatistics(@PathVariable String segment) {
        return customerService.getCustomerSegmentStatistics(segment);
    }

    @GetMapping("{customerId}/relatives")
    public APIResponder.Paginated<RelativeDto> fetchCustomerRelatives(HttpServletRequest servletRequest, @Valid @Positive @NotNull @PathVariable Long customerId) {
        return customerService.fetchCustomerRelatives(servletRequest, customerId);
    }

    @GetMapping("{customerId}/accounts")
    public APIResponder<List<AccountDto>> fetchCustomerAccounts(@Valid @Positive @NotNull @PathVariable Long customerId) {
        return customerService.fetchCustomerAccounts(customerId);
    }

    @DeleteMapping("{customerId}/accounts/{accountId}")
    @RequirePermission({PermissionValues.DELETE_CUSTOMER_ACCOUNT})
    public APIResponder<Object> deleteCustomerAccount(@Valid @Positive @NotNull @PathVariable Long accountId, @Valid @Positive @NotNull @PathVariable Long customerId) {
        return customerService.deleteCustomerAccount(customerId, accountId);
    }

    @DeleteMapping("{customerId}/phone-numbers")
    @RequirePermission({PermissionValues.UPDATE_CUSTOMER_MAKER})
    public APIResponder<Object> deleteCustomerPhoneNumber(
            @Valid @Positive @NotNull @PathVariable Long customerId,
            @RequestParam String phoneNumber) {
        return customerService.deleteCustomerPhoneNumber(customerId, phoneNumber);
    }

    @DeleteMapping("{customerId}/identifications")
    @RequirePermission({PermissionValues.UPDATE_CUSTOMER_MAKER})
    public APIResponder<Object> deleteCustomerIdentification(
            @Valid @Positive @NotNull @PathVariable Long customerId,
            @RequestParam String idNumber) {
        return customerService.deleteCustomerIdentification(customerId, idNumber);
    }

    @PostMapping("{customerId}/accounts/{accountId}/verify")
    public APIResponder<Object> verifyCustomerAccount(
            @Valid @RequestBody AccountVerificationRequest accountVerificationRequest,
            @Valid @Positive @NotNull @PathVariable Long accountId,
            @Valid @Positive @NotNull @PathVariable Long customerId
    ) {
        return customerService.verifyCustomerAccount(customerId, accountId, accountVerificationRequest);
    }

    @PostMapping("{customerId}/accounts")
    public APIResponder<AccountDto> createCustomerAccount(@Valid @Positive @NotNull @PathVariable Long customerId, @Valid @RequestBody AccountRequestDto accountRequestDto) {
        return customerService.createCustomerAccount(customerId, accountRequestDto);
    }

    @PutMapping("{customerId}/accounts/{accountId}")
    @RequirePermission({PermissionValues.UPDATE_CUSTOMER_MAKER})
    public APIResponder<AccountDto> updateCustomerAccount(
            @Valid @Positive @NotNull @PathVariable Long customerId,
            @Valid @Positive @NotNull @PathVariable Long accountId,
            @Valid @RequestBody AccountRequestDto accountRequestDto) {
        return customerService.updateCustomerAccount(customerId, accountId, accountRequestDto);
    }

    @PutMapping("{customerId}/accounts/{accountId}/refresh")
    @RequirePermission({PermissionValues.UPDATE_CUSTOMER_MAKER})
    public APIResponder<AccountDto> refreshCustomerAccount(
            @Valid @Positive @NotNull @PathVariable Long customerId,
            @Valid @Positive @NotNull @PathVariable Long accountId) {
        return customerService.refreshCustomerAccount(customerId, accountId);
    }

    @GetMapping("{customerId}")
    public APIResponder<CustomerResponseDto> fetchCustomerById(@Valid @Positive @NotNull @PathVariable Long customerId) {
        return customerService.fetchCustomerById(customerId);
    }

    @GetMapping("{customerId}/comprehensive")
    public APIResponder<CustomerComprehensiveResponseDto> fetchCustomerComprehensive(@Valid @Positive @NotNull @PathVariable Long customerId) {
        return customerService.fetchCustomerComprehensive(customerId);
    }

    @PutMapping("{customerId}")
    @RequirePermission({PermissionValues.UPDATE_CUSTOMER_MAKER})
    public APIResponder<Object> updateCustomerInformation(@Valid @Positive @NotNull @PathVariable Long customerId, @Valid @RequestBody CustomerRequestDto requestDto) {
        return customerService.updateCustomerInformation(customerId, requestDto);
    }

    @PatchMapping("{customerId}")
    @RequirePermission({PermissionValues.UPDATE_CUSTOMER_MAKER})
    public APIResponder<CustomerDTO> updateMinimalCustomerInformation(
            @Valid @Positive @NotNull @PathVariable Long customerId,
            @Valid @RequestBody UpdateCustomerMinimalRequestDto patchDto
    ) {
        return customerService.updateCustomerMinimalInformation(customerId, patchDto);
    }

    @PostMapping("search")
    public APIResponder<Object> searchCustomers(@Valid @RequestBody SearchCustomerDto requestDto) {
        return customerService.searchCustomer(requestDto);
    }

    @PostMapping("search/nmb")
    public APIResponder<Object> searchCustomersFromNmb(@Valid @RequestBody SearchCustomerDto requestDto) {
        return customerService.searchCustomersFromNmb(requestDto);
    }
}
