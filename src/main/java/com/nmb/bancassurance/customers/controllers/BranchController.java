package com.nmb.bancassurance.customers.controllers;

import com.nmb.bancassurance.customers.dtos.BranchDto;
import com.nmb.bancassurance.customers.dtos.request.BranchBatchRequest;
import com.nmb.bancassurance.customers.dtos.request.BranchRequest;
import com.nmb.bancassurance.customers.dtos.response.BranchBatchResponse;
import com.nmb.bancassurance.customers.services.BranchService;
import com.nmb.bancassurance.customers.utils.permissions.PermissionValues;
import com.nmb.bancassurance.securitylibrary.annotations.RequirePermission;
import com.nmb.bancassurance.shared.dtos.APIResponder;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/branches")
public class BranchController {
    private final BranchService branchService;

    @GetMapping
    public APIResponder.Paginated<BranchDto> getAllBranches(HttpServletRequest httpServletRequest) {
        return branchService.getAllBranches(httpServletRequest);
    }

    @GetMapping("code/{code}")
    public APIResponder<BranchDto> getBranchByCode(@PathVariable String code) {
        return branchService.getBranchByCode(code);
    }

    @GetMapping("nearest")
    public APIResponder<BranchDto> findNearestBranchOrDefault(
            @RequestParam(name = "lat", required = false) Double latitude,
            @RequestParam(name = "lng", required = false) Double longitude,
            @RequestParam(name = "region", required = false) String region
    ) {
        return branchService.findNearestBranchOrDefaultByRegion(latitude, longitude, region);
    }

    @GetMapping("{id}")
    @RequirePermission(PermissionValues.MANAGE_BRANCHES)
    public APIResponder<BranchDto> getBranchById(@PathVariable Long id) {
        return branchService.getBranchById(id);
    }

    @PostMapping
    @RequirePermission(PermissionValues.MANAGE_BRANCHES)
    public APIResponder<BranchDto> createBranch(@Valid @RequestBody BranchRequest branchRequest) {
        return branchService.createBranch(branchRequest);
    }

    @PostMapping("batch")
    @RequirePermission(PermissionValues.MANAGE_BRANCHES)
    public APIResponder<BranchBatchResponse> createBranches(
            @Valid @RequestBody BranchBatchRequest branchBatchRequest) {
        return branchService.createBranches(branchBatchRequest);
    }

    @PutMapping("{id}")
    @RequirePermission(PermissionValues.MANAGE_BRANCHES)
    public APIResponder<BranchDto> updateBranch(@PathVariable Long id, @Valid @RequestBody BranchRequest branchRequest) {
        return branchService.updateBranchDetails(id, branchRequest);
    }
}
