package com.nmb.bancassurance.customers.controllers;

import com.nmb.bancassurance.customers.constants.AppConstants;
import com.nmb.bancassurance.customers.dtos.AccountDto;
import com.nmb.bancassurance.customers.dtos.request.AccountRequestDto;
import com.nmb.bancassurance.customers.dtos.organization.BulkOrganizationMemberResultDto;
import com.nmb.bancassurance.customers.dtos.organization.CheckOrganizationMemberResponseDto;
import com.nmb.bancassurance.customers.dtos.organization.OrganizationDetailsDto;
import com.nmb.bancassurance.customers.dtos.organization.OrganizationDto;
import com.nmb.bancassurance.customers.dtos.organization.OrganizationIdentificationSearchResultDto;
import com.nmb.bancassurance.customers.dtos.organization.OrganizationListItemDto;
import com.nmb.bancassurance.customers.dtos.organization.OrganizationMemberDetailDto;
import com.nmb.bancassurance.customers.dtos.organization.OrganizationMemberDto;
import com.nmb.bancassurance.customers.dtos.request.CheckMemberRequestDto;
import com.nmb.bancassurance.customers.dtos.request.organization.CreateOrganizationDto;
import com.nmb.bancassurance.customers.dtos.request.organization.CreateOrganizationMemberDto;
import com.nmb.bancassurance.customers.dtos.request.organization.SearchOrganizationDto;
import com.nmb.bancassurance.customers.dtos.request.organization.UpdateOrganizationMemberRoleDto;
import com.nmb.bancassurance.customers.dtos.response.BulkStaffUploadResultDto;
import com.nmb.bancassurance.customers.services.OrganizationService;
import com.nmb.bancassurance.shared.dtos.APIResponder;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Collections;
import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/customers/organizations")
public class OrganizationController {
    private final OrganizationService organizationService;

    @PostMapping
    public APIResponder<Object> create(@Valid @RequestBody CreateOrganizationDto dto) {
        return organizationService.createOrganization(dto);
    }

    @PutMapping("{organizationId}")
    public APIResponder<Object> update(@PathVariable Long organizationId, @Valid @RequestBody CreateOrganizationDto dto) {
        return organizationService.updateOrganization(organizationId, dto);
    }

    @GetMapping
    public APIResponder.Paginated<OrganizationListItemDto> getOrganizations(HttpServletRequest request) {
        return organizationService.getOrganizations(request);
    }

    @PostMapping("search")
    public APIResponder<OrganizationIdentificationSearchResultDto> searchOrganization(@Valid @RequestBody SearchOrganizationDto requestDto) {
        return organizationService.searchOrganizationByIdentification(requestDto);
    }

    @GetMapping("{organizationId}")
    public APIResponder<OrganizationDetailsDto> getOrganizationDetails(@PathVariable Long organizationId) {
        return organizationService.getOrganizationDetails(organizationId);
    }

    @GetMapping("{organizationId}/accounts")
    public APIResponder.Paginated<AccountDto> getOrganizationAccounts(@PathVariable Long organizationId, HttpServletRequest request) {
        return organizationService.getOrganizationAccounts(organizationId, request);
    }

    @PostMapping("{organizationId}/accounts")
    public APIResponder<AccountDto> addOrganizationAccount(@PathVariable Long organizationId, @Valid @RequestBody AccountRequestDto request) {
        return organizationService.addOrganizationAccount(organizationId, request);
    }

    @DeleteMapping("{organizationId}/accounts/{accountId}")
    public APIResponder<AccountDto> deleteOrganizationAccount(@PathVariable Long organizationId, @PathVariable Long accountId) {
        return organizationService.deleteOrganizationAccount(organizationId, accountId);
    }

    @GetMapping("{organizationId}/members")
    public APIResponder.Paginated<OrganizationMemberDto> getMembers(@PathVariable Long organizationId, HttpServletRequest request) {
        return organizationService.getMembers(organizationId, request);
    }

    @GetMapping("{organizationId}/members/{customerId}")
    public APIResponder<OrganizationMemberDetailDto> getMember(@PathVariable Long organizationId, @PathVariable Long customerId) {
        return organizationService.getMember(organizationId, customerId);
    }

    @PostMapping("{organizationId}/members/check")
    public APIResponder<CheckOrganizationMemberResponseDto> checkOrganizationMember(@PathVariable Long organizationId, @Valid @RequestBody CheckMemberRequestDto request) {
        return organizationService.checkOrganizationMember(organizationId, request);
    }

    @PostMapping("{organizationId}/members")
    public APIResponder<BulkOrganizationMemberResultDto> addMember(@PathVariable Long organizationId, @Valid @RequestBody CreateOrganizationMemberDto dto) {
        return organizationService.addMembers(organizationId, Collections.singletonList(dto));
    }

    @PostMapping("{organizationId}/members/batch")
    public APIResponder<BulkOrganizationMemberResultDto> addMembers(@PathVariable Long organizationId, @Valid @RequestBody List<CreateOrganizationMemberDto> dto) {
        return organizationService.addMembers(organizationId, dto);
    }

    @PatchMapping("{organizationId}/members/{customerId}/role")
    public APIResponder<OrganizationMemberDto> updateRole(@PathVariable Long organizationId, @PathVariable Long customerId, @Valid @RequestBody UpdateOrganizationMemberRoleDto dto) {
        return organizationService.updateMemberRole(organizationId, customerId, dto);
    }

    @DeleteMapping("{organizationId}/members/{customerId}")
    public APIResponder<OrganizationDto> removeMember(@PathVariable Long organizationId, @PathVariable Long customerId) {
        return organizationService.removeMember(organizationId, customerId);
    }

    @PostMapping(value = "{organizationId}/members/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public APIResponder<BulkStaffUploadResultDto> uploadMembers(@PathVariable Long organizationId, @RequestParam("file") MultipartFile file) {
        return organizationService.uploadMembers(organizationId, file);
    }

    @GetMapping(value = "members/template", produces = AppConstants.EXCEL_MEDIA_TYPE)
    public ResponseEntity<byte[]> downloadTemplate() throws IOException {
        byte[] template = organizationService.generateMemberTemplate();
        HttpHeaders headers = new HttpHeaders();
        headers.setContentDisposition(ContentDisposition.attachment().filename("organization_members_template.xlsx").build());
        headers.setContentType(MediaType.parseMediaType(AppConstants.EXCEL_MEDIA_TYPE));
        return ResponseEntity.ok().headers(headers).body(template);
    }
}
