package com.nmb.bancassurance.customers.services;

import com.nmb.bancassurance.customers.dtos.response.DistrictResponseDto;
import com.nmb.bancassurance.customers.dtos.response.RegionResponseDto;
import com.nmb.bancassurance.customers.dtos.response.WardResponseDto;
import com.nmb.bancassurance.customers.models.District;
import com.nmb.bancassurance.customers.models.Region;
import com.nmb.bancassurance.customers.models.Ward;
import com.nmb.bancassurance.shared.dtos.APIResponder;
import jakarta.servlet.http.HttpServletRequest;

import java.util.Optional;

public interface LocationService {
    APIResponder.Paginated<RegionResponseDto> fetchRegions(HttpServletRequest servletRequest);

    APIResponder.Paginated<DistrictResponseDto> findDistrictsByRegionId(HttpServletRequest httpServletRequest, Long regionId);

    APIResponder.Paginated<WardResponseDto> findWardsByDistrictId(HttpServletRequest httpServletRequest, Long districtId);

    Optional<Ward> findWardById(Long wardId);
    Optional<Region> findRegionById(Long regionId);
    Optional<District> findDistrictById(Long districtId);

    Optional<Ward> findWardByName(String wardName);
}
