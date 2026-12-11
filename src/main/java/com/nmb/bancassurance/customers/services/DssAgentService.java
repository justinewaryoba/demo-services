package com.nmb.bancassurance.customers.services;

import com.nmb.bancassurance.customers.dtos.response.DssLocationResponse;
import com.nmb.bancassurance.shared.dtos.APIResponder;

import java.util.List;

public interface DssAgentService {
    APIResponder<List<DssLocationResponse>> getRegions();

    APIResponder<List<DssLocationResponse>> getDistrictsByRegionId(Long regionId);

    APIResponder<List<DssLocationResponse>> getWardsByDistrictId(Long districtId);
}
