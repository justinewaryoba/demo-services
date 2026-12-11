package com.nmb.bancassurance.customers.services;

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
import com.nmb.bancassurance.shared.dtos.APIResponder;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

public interface OrganizationService {
    APIResponder<Object> createOrganization(CreateOrganizationDto dto);
    APIResponder<Object> updateOrganization(Long organizationId, CreateOrganizationDto dto);
    APIResponder<BulkOrganizationMemberResultDto> addMembers(Long organizationId, List<CreateOrganizationMemberDto> members);
    APIResponder<CheckOrganizationMemberResponseDto> checkOrganizationMember(Long organizationId, CheckMemberRequestDto request);
    APIResponder.Paginated<OrganizationMemberDto> getMembers(Long organizationId, HttpServletRequest request);
    APIResponder<OrganizationMemberDetailDto> getMember(Long organizationId, Long customerId);
    APIResponder<OrganizationMemberDto> updateMemberRole(Long organizationId, Long customerId, UpdateOrganizationMemberRoleDto dto);
    APIResponder<OrganizationDto> removeMember(Long organizationId, Long customerId);
    APIResponder<BulkStaffUploadResultDto> uploadMembers(Long organizationId, MultipartFile file);
    APIResponder<OrganizationIdentificationSearchResultDto> searchOrganizationByIdentification(SearchOrganizationDto requestDto);
    APIResponder.Paginated<OrganizationListItemDto> getOrganizations(HttpServletRequest request);
    APIResponder<OrganizationDetailsDto> getOrganizationDetails(Long organizationId);
    APIResponder.Paginated<AccountDto> getOrganizationAccounts(Long organizationId, HttpServletRequest request);
    APIResponder<AccountDto> addOrganizationAccount(Long organizationId, AccountRequestDto request);
    APIResponder<AccountDto> deleteOrganizationAccount(Long organizationId, Long accountId);
    byte[] generateMemberTemplate() throws IOException;
}
