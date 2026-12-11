package com.nmb.bancassurance.customers.services;

import com.nmb.bancassurance.customers.dtos.BranchDto;
import com.nmb.bancassurance.customers.dtos.request.BranchBatchRequest;
import com.nmb.bancassurance.customers.dtos.request.BranchRequest;
import com.nmb.bancassurance.customers.dtos.response.BranchBatchResponse;
import com.nmb.bancassurance.shared.dtos.APIResponder;
import jakarta.servlet.http.HttpServletRequest;

import java.util.List;

public interface BranchService {
    APIResponder<BranchDto> getBranchById(Long id);

    APIResponder<BranchDto> getBranchByCode(String code);

    APIResponder.Paginated<BranchDto> getAllBranches(HttpServletRequest httpServletRequest);

    APIResponder<BranchDto> findNearestBranchOrDefault(Double latitude, Double longitude);

    APIResponder<BranchDto> findNearestBranchOrDefaultByRegion(Double latitude, Double longitude, String region);

    APIResponder<List<BranchDto>> findNearestBranches(Double latitude, Double longitude, int limit);

    APIResponder<List<BranchDto>> findBranchesWithinRadius(Double latitude, Double longitude, Double radiusKm);

    APIResponder<List<BranchDto>> getBranchesByRegion(String region);

    APIResponder<BranchDto> createBranch(BranchRequest branchRequest);

    APIResponder<BranchBatchResponse> createBranches(BranchBatchRequest branchBatchRequest);

    APIResponder<BranchDto> updateBranchDetails(Long id, BranchRequest branchRequest);
}
