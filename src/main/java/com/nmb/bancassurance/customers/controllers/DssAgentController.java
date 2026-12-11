package com.nmb.bancassurance.customers.controllers;

import com.nmb.bancassurance.customers.dtos.response.DssLocationResponse;
import com.nmb.bancassurance.customers.services.DssAgentService;
import com.nmb.bancassurance.shared.dtos.APIResponder;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("api/v1/customers/dss")
public class DssAgentController {
    private final DssAgentService dssAgentService;

    @GetMapping("locations/regions")
    public APIResponder<List<DssLocationResponse>> getRegions() {
        return dssAgentService.getRegions();
    }

    @GetMapping("locations/districts/{regionId}")
    public APIResponder<List<DssLocationResponse>> getDistricts(@PathVariable Long regionId) {
        return dssAgentService.getDistrictsByRegionId(regionId);
    }

    @GetMapping("locations/wards/{districtId}")
    public APIResponder<List<DssLocationResponse>> getWards(@PathVariable Long districtId) {
        return dssAgentService.getWardsByDistrictId(districtId);
    }
}
