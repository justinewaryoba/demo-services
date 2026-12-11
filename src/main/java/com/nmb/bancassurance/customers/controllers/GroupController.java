package com.nmb.bancassurance.customers.controllers;

import com.nmb.bancassurance.customers.constants.AppConstants;
import com.nmb.bancassurance.customers.dtos.AccountDto;
import com.nmb.bancassurance.customers.dtos.GroupDto;
import com.nmb.bancassurance.customers.dtos.GroupMemberDto;
import com.nmb.bancassurance.customers.dtos.request.AccountRequestDto;
import com.nmb.bancassurance.customers.dtos.request.CheckMemberRequestDto;
import com.nmb.bancassurance.customers.dtos.request.CreateGroupDto;
import com.nmb.bancassurance.customers.dtos.request.CreateGroupMemberDto;
import com.nmb.bancassurance.customers.dtos.request.GroupMemberFilterRequestDto;
import com.nmb.bancassurance.customers.dtos.request.UpdateGroupMemberRoleDto;
import com.nmb.bancassurance.customers.dtos.response.BulkMemberUploadResultDto;
import com.nmb.bancassurance.customers.dtos.response.CheckMemberResponseDto;
import com.nmb.bancassurance.customers.dtos.response.GroupMemberFilterResponseDto;
import com.nmb.bancassurance.customers.services.GroupService;
import com.nmb.bancassurance.customers.utils.permissions.PermissionValues;
import com.nmb.bancassurance.securitylibrary.annotations.RequirePermission;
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
@RequestMapping("/api/v1/customers/groups")
public class GroupController {
    private final GroupService groupService;

    @GetMapping
    public APIResponder.Paginated<GroupDto> fetchGroups(HttpServletRequest request) {
        return groupService.fetchGroups(request);
    }

    @PostMapping
    public APIResponder<GroupDto> createGroup(@Valid @RequestBody CreateGroupDto createGroupDto) {
        return groupService.createGroup(createGroupDto);
    }

    @PostMapping("members/filter")
    public APIResponder<List<GroupMemberFilterResponseDto>> fetchMembersByFilter(@Valid @RequestBody GroupMemberFilterRequestDto requestDto) {
        return groupService.fetchMembersByGroupAndMemberIds(requestDto);
    }

    @PutMapping("{groupId}")
    public APIResponder<GroupDto> updateGroup(@PathVariable Long groupId, @RequestBody CreateGroupDto createGroupDto) {
        return groupService.updateGroup(groupId, createGroupDto);
    }

    @GetMapping("{groupId}/members")
    public APIResponder.Paginated<GroupMemberDto> getGroupMembers(@PathVariable Long groupId, HttpServletRequest request) {
        return groupService.getGroupMembers(groupId, request);
    }

    @GetMapping("{groupId}/accounts")
    public APIResponder.Paginated<AccountDto> getGroupAccounts(@PathVariable Long groupId, HttpServletRequest request) {
        return groupService.getGroupAccounts(groupId, request);
    }

    @PostMapping("{groupId}/accounts")
    public APIResponder<AccountDto> addGroupAccount(@PathVariable Long groupId, @Valid @RequestBody AccountRequestDto request) {
        return groupService.addGroupAccount(groupId, request);
    }

    @PutMapping("{groupId}/accounts/{accountId}")
    public APIResponder<AccountDto> updateGroupAccount(
            @PathVariable Long groupId,
            @PathVariable Long accountId,
            @Valid @RequestBody AccountRequestDto request) {
        return groupService.updateGroupAccount(groupId, accountId, request);
    }

    @PutMapping("{groupId}/accounts/{accountId}/refresh")
    @RequirePermission({ PermissionValues.UPDATE_CUSTOMER_MAKER })
    public APIResponder<AccountDto> refreshGroupAccount(
            @PathVariable Long groupId,
            @PathVariable Long accountId) {
        return groupService.refreshGroupAccount(groupId, accountId);
    }

    @PostMapping("{groupId}/members/check")
    @RequirePermission({ PermissionValues.VIEW_CUSTOMERS_LIST })
    public APIResponder<CheckMemberResponseDto> checkGroupMember(
            @PathVariable Long groupId,
            @Valid @RequestBody CheckMemberRequestDto request) {
        return groupService.checkGroupMember(groupId, request);
    }

    @PostMapping("{groupId}/members")
    public APIResponder<BulkMemberUploadResultDto> addGroupMember(@PathVariable Long groupId, @Valid @RequestBody CreateGroupMemberDto dto) {
        return groupService.addGroupMembers(groupId, Collections.singletonList(dto));
    }

    @PostMapping("{groupId}/members/batch")
    public APIResponder<BulkMemberUploadResultDto> addGroupMembers(@PathVariable Long groupId, @Valid @RequestBody List<CreateGroupMemberDto> dto) {
        return groupService.addGroupMembers(groupId, dto);
    }

    @DeleteMapping("{groupId}/members/{customerId}")
    public APIResponder<GroupDto> removeGroupMember(@PathVariable Long groupId, @PathVariable Long customerId) {
        return groupService.removeGroupMember(groupId, customerId);
    }

    @PatchMapping("{groupId}/members/{customerId}/role")
    public APIResponder<GroupMemberDto> updateMemberRole(
            @PathVariable Long groupId,
            @PathVariable Long customerId,
            @Valid @RequestBody UpdateGroupMemberRoleDto dto
    ) {
        return groupService.updateMemberRole(groupId, customerId, dto);
    }

    @PostMapping(value = "{groupId}/members/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public APIResponder<String> uploadGroupMembers(@PathVariable Long groupId, @RequestParam("file") MultipartFile file) {
        return groupService.uploadGroupMembers(groupId, file);
    }

    @GetMapping(value = "members/template", produces = AppConstants.EXCEL_MEDIA_TYPE)
    public ResponseEntity<byte[]> downloadCustomerTemplate() throws IOException {
        byte[] template = groupService.generateCustomerTemplate();
        HttpHeaders headers = new HttpHeaders();
        headers.setContentDisposition(ContentDisposition.attachment().filename("group_members_template.xlsx").build());
        headers.setContentType(MediaType.parseMediaType(AppConstants.EXCEL_MEDIA_TYPE));
        return ResponseEntity.ok().headers(headers).body(template);
    }

    @GetMapping("{groupId}/members/ids")
    public APIResponder<List<Long>> fetchGroupMemberIds(@PathVariable Long groupId, HttpServletRequest request) {
        return groupService.fetchGroupMemberIds(groupId, request);
    }

    @GetMapping("{groupId}")
    public APIResponder<GroupDto> fetchGroupById(@PathVariable Long groupId) {
        return groupService.fetchGroupById(groupId);
    }
}
