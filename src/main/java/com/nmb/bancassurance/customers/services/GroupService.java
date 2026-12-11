package com.nmb.bancassurance.customers.services;

import com.nmb.bancassurance.customers.dtos.AccountDto;
import com.nmb.bancassurance.customers.dtos.GroupDto;
import com.nmb.bancassurance.customers.dtos.GroupMemberDto;
import com.nmb.bancassurance.customers.dtos.request.AccountRequestDto;
import com.nmb.bancassurance.customers.dtos.request.CreateGroupDto;
import com.nmb.bancassurance.customers.dtos.request.CreateGroupMemberDto;
import com.nmb.bancassurance.customers.dtos.request.GroupMemberFilterRequestDto;
import com.nmb.bancassurance.customers.dtos.request.CheckMemberRequestDto;
import com.nmb.bancassurance.customers.dtos.request.UpdateGroupMemberRoleDto;
import com.nmb.bancassurance.customers.dtos.response.BulkMemberUploadResultDto;
import com.nmb.bancassurance.customers.dtos.response.CheckMemberResponseDto;
import com.nmb.bancassurance.customers.dtos.response.GroupMemberFilterResponseDto;
import com.nmb.bancassurance.shared.dtos.APIResponder;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

public interface GroupService {
    APIResponder<GroupDto> fetchGroupById(Long groupId);
    APIResponder<GroupDto> createGroup(CreateGroupDto createGroupDto);
    APIResponder.Paginated<GroupDto> fetchGroups(HttpServletRequest request);

    APIResponder<GroupDto> removeGroupMember(Long groupId, Long customerId);
    APIResponder<String> uploadGroupMembers(Long groupId, MultipartFile file);
    APIResponder.Paginated<GroupMemberDto> getGroupMembers(Long groupId, HttpServletRequest request);
    APIResponder.Paginated<AccountDto> getGroupAccounts(Long groupId, HttpServletRequest request);
    APIResponder<AccountDto> addGroupAccount(Long groupId, AccountRequestDto request);
    APIResponder<AccountDto> updateGroupAccount(Long groupId, Long accountId, AccountRequestDto request);
    APIResponder<AccountDto> refreshGroupAccount(Long groupId, Long accountId);
    APIResponder<BulkMemberUploadResultDto> addGroupMembers(Long groupId, List<CreateGroupMemberDto> dto);
    APIResponder<CheckMemberResponseDto> checkGroupMember(Long groupId, CheckMemberRequestDto request);
    APIResponder<GroupMemberDto> updateMemberRole(Long groupId, Long customerId, UpdateGroupMemberRoleDto dto);

    byte[] generateCustomerTemplate() throws IOException;
    APIResponder<List<Long>> fetchGroupMemberIds(Long groupId, HttpServletRequest request);
    APIResponder<GroupDto> updateGroup(Long groupId, CreateGroupDto createGroupDto);
    APIResponder<List<GroupMemberFilterResponseDto>> fetchMembersByGroupAndMemberIds(GroupMemberFilterRequestDto requestDto);
}
