package com.nmb.bancassurance.customers.services.implementors;

import com.nmb.bancassurance.customers.dtos.response.DssLocationResponse;
import com.nmb.bancassurance.customers.repository.DistrictRepository;
import com.nmb.bancassurance.customers.repository.RegionRepository;
import com.nmb.bancassurance.customers.repository.WardRepository;
import com.nmb.bancassurance.customers.services.DssAgentService;
import com.nmb.bancassurance.shared.components.BaseServiceComponent;
import com.nmb.bancassurance.shared.dtos.APIResponder;
import com.nmb.bancassurance.shared.services.implementors.BaseServiceImplementor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class DssAgentServiceImpl extends BaseServiceImplementor implements DssAgentService {
    private final RegionRepository regionRepository;
    private final DistrictRepository districtRepository;
    private final WardRepository wardRepository;

    public DssAgentServiceImpl(BaseServiceComponent baseServiceComponent,
            RegionRepository regionRepository,
            DistrictRepository districtRepository,
            WardRepository wardRepository) {
        super(baseServiceComponent);
        this.regionRepository = regionRepository;
        this.districtRepository = districtRepository;
        this.wardRepository = wardRepository;
    }

    @Override
    public APIResponder<List<DssLocationResponse>> getRegions() {
        return handledAPIResponse(() -> {
            List<DssLocationResponse> regions = regionRepository.findAll().stream()
                    .map(DssLocationResponse::fromRegion)
                    .toList();
            return APIResponder.ok("Regions fetched successfully", regions);
        });
    }

    @Override
    public APIResponder<List<DssLocationResponse>> getDistrictsByRegionId(Long regionId) {
        return handledAPIResponse(() -> {
            List<DssLocationResponse> districts = districtRepository.findByRegionId(regionId).stream()
                    .map(DssLocationResponse::fromDistrict)
                    .toList();
            return APIResponder.ok("Districts fetched successfully", districts);
        });
    }

    @Override
    public APIResponder<List<DssLocationResponse>> getWardsByDistrictId(Long districtId) {
        return handledAPIResponse(() -> {
            List<DssLocationResponse> wards = wardRepository.findByDistrictId(districtId).stream()
                    .map(DssLocationResponse::fromWard)
                    .toList();
            return APIResponder.ok("Wards fetched successfully", wards);
        });
    }
}
