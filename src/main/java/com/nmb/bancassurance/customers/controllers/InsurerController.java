package com.nmb.bancassurance.customers.controllers;

import com.nmb.bancassurance.customers.dtos.AccountChangeRequestDto;
import com.nmb.bancassurance.customers.dtos.ContactPersonDto;
import com.nmb.bancassurance.customers.dtos.InsurerDto;
import com.nmb.bancassurance.customers.dtos.PartnerAccountDto;
import com.nmb.bancassurance.customers.dtos.request.*;
import com.nmb.bancassurance.customers.dtos.response.InsurerContactPersonDetailDto;
import com.nmb.bancassurance.customers.dtos.response.InsurerDetailsResponseDto;
import com.nmb.bancassurance.customers.dtos.response.InsurerNotificationRecipientDto;
import com.nmb.bancassurance.customers.dtos.response.InsurerStatsResponseDto;
import com.nmb.bancassurance.customers.services.ContactPersonService;
import com.nmb.bancassurance.customers.services.InsurerService;
import com.nmb.bancassurance.customers.utils.permissions.PermissionValues;
import com.nmb.bancassurance.securitylibrary.annotations.RequirePermission;
import com.nmb.bancassurance.shared.dtos.APIResponder;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/insurers")
public class InsurerController {
    private final InsurerService insurerService;
    private final ContactPersonService contactPersonService;

    @PostMapping
    public APIResponder<InsurerDto> createInsurer(@Valid @RequestBody InsurerRequestDto insurerRequestDto) {
        return insurerService.createInsurer(insurerRequestDto);
    }

    @GetMapping
    public APIResponder.Paginated<InsurerDto> getInsurers(HttpServletRequest httpServletRequest) {
        return insurerService.getInsurers(httpServletRequest);
    }

    @GetMapping("nmb/accounts")
    public APIResponder.Paginated<PartnerAccountDto> getNmbAccounts(HttpServletRequest httpServletRequest) {
        return insurerService.getNmbAccounts(httpServletRequest);
    }

    @PostMapping("nmb/accounts")
    @RequirePermission(PermissionValues.CREATE_NMB_ACCOUNT)
    public APIResponder<PartnerAccountDto> createNmbAccount(@Valid @RequestBody PartnerAccountReq nmbAccountReq) {
        return insurerService.createNmbAccount(nmbAccountReq);
    }

    @GetMapping("nmb/accounts/{accountId}")
    public APIResponder<PartnerAccountDto> getNmbAccountDetails(@PathVariable("accountId") Long accountId) {
        return insurerService.getNmbAccountDetails(accountId);
    }

    @PostMapping("nmb/accounts/{accountId}/requests")
    @RequirePermission(PermissionValues.UPDATE_NMB_ACCOUNT_MAKER)
    public APIResponder<AccountChangeRequestDto> submitNMBAccountChangeRequest(@PathVariable("accountId") Long accountId, @Valid @RequestBody AccountChangeRequestReqDto accountChangeRequestReqDto) {
        return insurerService.submitNMBAccountChangeRequest(accountId, accountChangeRequestReqDto);
    }

    @PatchMapping("nmb/accounts/{accountId}/requests")
    @RequirePermission(PermissionValues.UPDATE_NMB_ACCOUNT_CHECKER)
    public APIResponder<AccountChangeRequestDto> updateNMBChangeRequest(@PathVariable("accountId") Long accountId, @Valid @RequestBody UpdateAccountChangeRequest updateAccountChangeRequest) {
        return insurerService.updateNMBAccountChangeRequest(accountId, updateAccountChangeRequest);
    }

    @PostMapping("{id}/accounts")
    public APIResponder<PartnerAccountDto> createInsurerAccount(@PathVariable @Valid @NotNull @Positive Long id, @Valid @RequestBody PartnerAccountReq partnerAccountDto) {
        return insurerService.createInsurerAccount(id, partnerAccountDto);
    }

    @GetMapping("{insurerIdentifier}/accounts")
    public APIResponder.Paginated<PartnerAccountDto> getInsurerAccounts(@PathVariable("insurerIdentifier") @Valid @NotBlank String insurerIdentifier, HttpServletRequest httpServletRequest) {
        return insurerService.getInsurerAccounts(insurerIdentifier, httpServletRequest);
    }

    @GetMapping("{id}/accounts/{accountId}")
    public APIResponder<PartnerAccountDto> getInsurerAccountDetails(@PathVariable("id") Long partnerId, @PathVariable("accountId") Long accountId) {
        return insurerService.getInsurerAccountDetails(partnerId, accountId);
    }

    @PatchMapping("{id}/accounts/{accountId}")
    public APIResponder<PartnerAccountDto> updateAccount(@PathVariable("id") Long partnerId, @PathVariable("accountId") Long accountId, @RequestBody @Valid UpdatePartnerAccountDto partnerAccountReq) {
        return insurerService.updateAccount(partnerId, accountId, partnerAccountReq);
    }

    @PostMapping("{id}/accounts/{accountId}/requests")
    @RequirePermission(PermissionValues.UPDATE_INSURER_ACCOUNT_MAKER)
    public APIResponder<AccountChangeRequestDto> submitInsurerAccountChangeRequest(@PathVariable("id") Long partnerId, @PathVariable("accountId") Long accountId, @Valid @RequestBody AccountChangeRequestReqDto accountChangeRequestReqDto) {
        return insurerService.submitInsurerAccountChangeRequest(partnerId, accountId, accountChangeRequestReqDto);
    }

    @PatchMapping("{id}/accounts/{accountId}/requests")
    @RequirePermission(PermissionValues.UPDATE_INSURER_ACCOUNT_CHECKER)
    public APIResponder<AccountChangeRequestDto> updateChangeRequest(@PathVariable("id") Long partnerId, @PathVariable("accountId") Long accountId, @Valid @RequestBody UpdateAccountChangeRequest updateAccountChangeRequest) {
        return insurerService.updateAccountChangeRequest(partnerId, accountId, updateAccountChangeRequest);
    }

    @GetMapping("{id}/accounts/primary")
    public APIResponder<PartnerAccountDto> getInsurerPrimaryAccount(@PathVariable @Valid @NotNull @Positive Long id) {
        return insurerService.getInsurerPrimaryAccount(id);
    }

    @GetMapping("{insurerIdentifier}")
    public APIResponder<InsurerDetailsResponseDto> getInsurerByIdentifier(@PathVariable("insurerIdentifier") @Valid @NotBlank String insurerIdentifier) {
        return insurerService.getInsurerByIdentifier(insurerIdentifier);
    }

    @PutMapping("{id}")
    public APIResponder<InsurerDetailsResponseDto> updateInsurer(@PathVariable @Valid @NotNull @Positive Long id, @RequestBody @Valid InsurerRequestDto insurerRequestDto) {
        return insurerService.updateInsurer(id, insurerRequestDto);
    }

    @GetMapping("{id}/stats")
    public APIResponder<InsurerStatsResponseDto> getInsurerStats(@Valid @NotNull @Positive @PathVariable("id") Long partnerId){
        return insurerService.getInsurerStats(partnerId);
    }

    @PostMapping("contacts")
    public APIResponder<ContactPersonDto> createContact(@RequestBody @Validated ContactPersonRequestDto contactPersonRequestDto) {
        return contactPersonService.createContact(contactPersonRequestDto);
    }

    @GetMapping("contacts/email/{email:.+}")
    public APIResponder<ContactPersonDto> getContactByEmail(@PathVariable("email") @NotNull String email) {
        return contactPersonService.fetchContactByEmail(email);
    }

    @GetMapping("{id}/contacts")
    public APIResponder.Paginated<ContactPersonDto> getContactsByInsurer(@PathVariable("id") @NotNull Long id, HttpServletRequest httpServletRequest) {
        return contactPersonService.fetchContactsByInsurer(id, httpServletRequest);
    }

    @GetMapping("{id}/notification-recipients")
    public APIResponder<List<InsurerNotificationRecipientDto>> getNotificationRecipients(@PathVariable("id") @NotNull Long id) {
        return contactPersonService.fetchInsurerNotificationRecipients(id);
    }

    @GetMapping("contacts/{id}")
    public APIResponder<ContactPersonDto> getContact(@PathVariable("id") @NotNull Long id) {
        return contactPersonService.fetchContactById(id);
    }

    @GetMapping("portal/users")
    public APIResponder.Paginated<ContactPersonDto> fetchInsurerContactPersons(HttpServletRequest httpServletRequest) {
        return contactPersonService.fetchInsurerContactPersons(httpServletRequest);
    }

    @PostMapping("portal/users")
    public APIResponder<InsurerPortalContactPersonDto> createContactPersonInsurerPortal(@RequestBody @Validated InsurerPortalContactPersonDto insurerPortalContactPersonDto) {
        return contactPersonService.createContactPersonInsurerPortal(insurerPortalContactPersonDto);
    }

    @GetMapping("portal/users/{id}")
    public APIResponder<InsurerContactPersonDetailDto> fetchInsurerContactPersonById(@PathVariable @NotNull Long id) {
        return contactPersonService.fetchInsurerContactPersonById(id);
    }

    @PutMapping("portal/users/{userId}")
    public APIResponder<InsurerPortalContactPersonDto> updateContactPersonForInsurer(@PathVariable @NotNull Long userId, @RequestBody @Validated InsurerPortalContactPersonDto insurerPortalContactPersonDto) {
        return contactPersonService.updateContactPersonForInsurer(userId, insurerPortalContactPersonDto);
    }

}
