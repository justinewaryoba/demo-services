package com.nmb.bancassurance.customers.services;

import com.nmb.bancassurance.customers.dtos.AccountChangeRequestDto;
import com.nmb.bancassurance.customers.dtos.InsurerDto;
import com.nmb.bancassurance.customers.dtos.PartnerAccountDto;
import com.nmb.bancassurance.customers.dtos.request.*;
import com.nmb.bancassurance.customers.dtos.response.InsurerDetailsResponseDto;
import com.nmb.bancassurance.customers.dtos.response.InsurerStatsResponseDto;
import com.nmb.bancassurance.shared.dtos.APIResponder;
import jakarta.servlet.http.HttpServletRequest;

public interface InsurerService {
    APIResponder<InsurerDetailsResponseDto> getInsurerByIdentifier(String insurerIdentifier);
    APIResponder<PartnerAccountDto> getNmbAccountDetails(Long accountId);
    APIResponder<InsurerStatsResponseDto> getInsurerStats(Long partnerId);
    APIResponder<PartnerAccountDto> getInsurerPrimaryAccount(Long partnerId);
    APIResponder<InsurerDto> createInsurer(InsurerRequestDto insurerRequestDto);
    APIResponder<PartnerAccountDto> createNmbAccount(PartnerAccountReq nmbAccountReq);
    APIResponder.Paginated<InsurerDto> getInsurers(HttpServletRequest httpServletRequest);
    APIResponder<PartnerAccountDto> getInsurerAccountDetails(Long partnerId, Long accountId);
    APIResponder.Paginated<PartnerAccountDto> getNmbAccounts(HttpServletRequest httpServletRequest);
    APIResponder<PartnerAccountDto> createInsurerAccount(Long id, PartnerAccountReq partnerAccountDto);
    APIResponder<InsurerDetailsResponseDto> updateInsurer(Long id, InsurerRequestDto insurerRequestDto);
    APIResponder<PartnerAccountDto> updateAccount(Long id, Long accountId, UpdatePartnerAccountDto partnerAccountReq);
    APIResponder.Paginated<PartnerAccountDto> getInsurerAccounts(String insurerIdentifier, HttpServletRequest httpServletRequest);
    APIResponder<AccountChangeRequestDto> updateNMBAccountChangeRequest(Long accountId, UpdateAccountChangeRequest updateAccountChangeRequest);
    APIResponder<AccountChangeRequestDto> submitNMBAccountChangeRequest(Long accountId, AccountChangeRequestReqDto accountChangeRequestReqDto);
    APIResponder<AccountChangeRequestDto> updateAccountChangeRequest(Long partnerId, Long accountId, UpdateAccountChangeRequest updateAccountChangeRequest);
    APIResponder<AccountChangeRequestDto> submitInsurerAccountChangeRequest(Long partnerId, Long accountId, AccountChangeRequestReqDto accountChangeRequestReqDto);
}
