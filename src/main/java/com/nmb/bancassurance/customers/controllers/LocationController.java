package com.nmb.bancassurance.customers.controllers;

import com.nmb.bancassurance.customers.dtos.response.DistrictResponseDto;
import com.nmb.bancassurance.customers.dtos.response.RegionResponseDto;
import com.nmb.bancassurance.customers.dtos.response.WardResponseDto;
import com.nmb.bancassurance.customers.services.LocationService;
import com.nmb.bancassurance.shared.dtos.APIResponder;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/locations")
@RequiredArgsConstructor
public class LocationController {
    private final LocationService locationService;

    @GetMapping("regions")
    public APIResponder.Paginated<RegionResponseDto> fetchAllRegions(HttpServletRequest httpServletRequest){
        return  locationService.fetchRegions(httpServletRequest);
    }

    @GetMapping("districts/{regionId}")
    public APIResponder.Paginated<DistrictResponseDto> fetchDistrictsByRegionId(HttpServletRequest httpServletRequest, @PathVariable(name = "regionId") Long regionId) {
        return locationService.findDistrictsByRegionId(httpServletRequest, regionId);
    }

    @GetMapping("wards/{districtId}")
    public APIResponder.Paginated<WardResponseDto> fetchWardsByDistrictId(HttpServletRequest httpServletRequest, @PathVariable(name = "districtId") Long districtId) {
        return locationService.findWardsByDistrictId(httpServletRequest, districtId);
    }
}
