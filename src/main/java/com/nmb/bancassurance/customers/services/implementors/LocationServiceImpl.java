package com.nmb.bancassurance.customers.services.implementors;

import com.nmb.bancassurance.customers.dtos.response.DistrictResponseDto;
import com.nmb.bancassurance.customers.dtos.response.RegionResponseDto;
import com.nmb.bancassurance.customers.dtos.response.WardResponseDto;
import com.nmb.bancassurance.customers.models.District;
import com.nmb.bancassurance.customers.models.Region;
import com.nmb.bancassurance.customers.models.Ward;
import com.nmb.bancassurance.customers.repository.DistrictRepository;
import com.nmb.bancassurance.customers.repository.RegionRepository;
import com.nmb.bancassurance.customers.repository.WardRepository;
import com.nmb.bancassurance.customers.services.LocationService;
import com.nmb.bancassurance.shared.components.BaseServiceComponent;
import com.nmb.bancassurance.shared.dtos.APIResponder;
import com.nmb.bancassurance.shared.dtos.PaginatedData;
import com.nmb.bancassurance.shared.services.implementors.BaseServiceImplementor;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Slf4j
@Service
public class LocationServiceImpl extends BaseServiceImplementor implements LocationService {
    private final RegionRepository regionRepository;
    private final DistrictRepository districtRepository;
    private final WardRepository wardRepository;

    public LocationServiceImpl(BaseServiceComponent baseServiceComponent, RegionRepository regionRepository, DistrictRepository districtRepository, WardRepository wardRepository) {
        super(baseServiceComponent);
        this.regionRepository = regionRepository;
        this.districtRepository = districtRepository;
        this.wardRepository = wardRepository;
    }

    @Override
    public APIResponder.Paginated<RegionResponseDto> fetchRegions(HttpServletRequest servletRequest) {
        return paginatedAPIResponse(() -> {
            PaginatedData.Request request = PaginatedData.Request.fromServlet(servletRequest);
            String searchQuery = request.getQ() == null ? "" : request.getQ();
            Page<Region> regions = regionRepository.findAllRegions(searchQuery, request.toPageable());

            PaginatedData<RegionResponseDto> paginatedData = request.toPaginatedData(regions);
            return APIResponder.ok("Regions Fetched Successfully", paginatedData);
        });
    }

    @Override
    public APIResponder.Paginated<DistrictResponseDto> findDistrictsByRegionId(HttpServletRequest httpServletRequest, Long regionId) {
        return paginatedAPIResponse(() -> {
            PaginatedData.Request request = PaginatedData.Request.fromServlet(httpServletRequest);
            String searchQuery = request.getQ() == null ? "" : request.getQ();
            Page<District> districts = districtRepository.findAllDistrictsByRegionId(regionId, searchQuery, request.toPageable());

            PaginatedData<DistrictResponseDto> paginatedData = request.toPaginatedData(districts);
            return APIResponder.ok("Districts Fetched Successfully", paginatedData);
        });
    }

    @Override
    public APIResponder.Paginated<WardResponseDto> findWardsByDistrictId(HttpServletRequest httpServletRequest, Long districtId) {
        return paginatedAPIResponse(() -> {
            PaginatedData.Request request = PaginatedData.Request.fromServlet(httpServletRequest);
            String searchQuery = request.getQ() == null ? "" : request.getQ();
            Page<Ward> wards = wardRepository.findAllWardsByDistrictId(districtId, searchQuery, request.toPageable());

            PaginatedData<WardResponseDto> paginatedData = request.toPaginatedData(wards);
            return APIResponder.ok("Wards Fetched Successfully", paginatedData);
        });
    }

    @Override
    public Optional<Ward> findWardById(Long wardId) {
        return wardRepository.findById(wardId);
    }

    @Override
    public Optional<Region> findRegionById(Long regionId) {
        return regionRepository.findById(regionId);
    }

    @Override
    public Optional<District> findDistrictById(Long districtId) {
        return districtRepository.findById(districtId);
    }

    @Override
    public Optional<Ward> findWardByName(String wardName) {
        return wardRepository.findByNameIgnoreCase(wardName);
    }
}
