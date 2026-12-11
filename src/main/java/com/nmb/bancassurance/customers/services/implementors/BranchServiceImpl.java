package com.nmb.bancassurance.customers.services.implementors;

import com.nmb.bancassurance.customers.components.BranchBaseComponent;
import com.nmb.bancassurance.customers.dtos.BranchDto;
import com.nmb.bancassurance.customers.dtos.request.BranchBatchItemRequest;
import com.nmb.bancassurance.customers.dtos.request.BranchBatchRequest;
import com.nmb.bancassurance.customers.dtos.request.BranchRequest;
import com.nmb.bancassurance.customers.dtos.response.BranchBatchResponse;
import com.nmb.bancassurance.customers.exceptions.ResourceNotFoundException;
import com.nmb.bancassurance.customers.models.Branch;
import com.nmb.bancassurance.customers.models.BranchEmail;
import com.nmb.bancassurance.customers.models.Zone;
import com.nmb.bancassurance.customers.repository.BranchEmailRepository;
import com.nmb.bancassurance.customers.repository.BranchRepository;
import com.nmb.bancassurance.customers.repository.ZoneRepository;
import com.nmb.bancassurance.customers.services.BranchService;
import com.nmb.bancassurance.shared.dtos.APIResponder;
import com.nmb.bancassurance.shared.dtos.PaginatedData;
import com.nmb.bancassurance.shared.services.implementors.BaseServiceImplementor;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Service
public class BranchServiceImpl extends BaseServiceImplementor implements BranchService {
    private final BranchRepository branchRepository;
    private final BranchEmailRepository branchEmailRepository;
    private final ZoneRepository zoneRepository;

    private static final String DEFAULT_REGION = "Dar es Salaam";

    BranchServiceImpl(BranchBaseComponent branchBaseComponent) {
        super(branchBaseComponent.getBaseServiceComponent());
        this.branchRepository = branchBaseComponent.getBranchRepository();
        this.branchEmailRepository = branchBaseComponent.getBranchEmailRepository();
        this.zoneRepository = branchBaseComponent.getZoneRepository();
    }

    @Override
    public APIResponder<BranchDto> getBranchById(Long id) {
        return handledAPIResponse(() -> {
            Branch branch = getBranchByIdOrNull(id);
            if (branch == null) {
                return APIResponder.error(HttpStatus.NOT_FOUND, "Branch not found");
            }

            return APIResponder.ok("Branch fetched successfully", branch.toDTO());
        });
    }

    @Override
    public APIResponder<BranchDto> getBranchByCode(String code) {
        return handledAPIResponse(() -> {
            Branch branch = branchRepository.findByCode(code);
            if (branch == null) {
                return APIResponder.error(HttpStatus.NOT_FOUND, "Branch not found");
            }

            return APIResponder.ok("Branch fetched successfully", branch.toDTO());
        });
    }

    @Override
    public APIResponder.Paginated<BranchDto> getAllBranches(HttpServletRequest httpServletRequest) {
        return paginatedAPIResponse(() -> {
            PaginatedData.Request request = PaginatedData.Request.fromServlet(httpServletRequest);

            String query = request.getQ() != null ? request.getQ().trim() : "";
            boolean hasTiraCode = shouldFilterBranchesWithTiraCode(httpServletRequest);

            Pageable requestedPage = request.toPageable();
            Pageable alphabeticalPage = PageRequest.of(
                    requestedPage.getPageNumber(),
                    requestedPage.getPageSize(),
                    Sort.by(
                            Sort.Order.asc("name").ignoreCase(),
                            Sort.Order.asc("id")));

            Page<Branch> page = branchRepository.findAll(query, hasTiraCode, alphabeticalPage);

            var paginatedData = request.toPaginatedData(page);

            return APIResponder.ok("Branches fetched successfully", paginatedData);
        });
    }

    private boolean shouldFilterBranchesWithTiraCode(HttpServletRequest httpServletRequest) {
        String hasTiraCode = httpServletRequest.getParameter("hasTiraCode");
        return hasTiraCode != null && hasTiraCode.equalsIgnoreCase("true");
    }

    @Override
    public APIResponder<BranchDto> findNearestBranchOrDefault(Double latitude, Double longitude) {
        return findNearestBranchOrDefaultByRegion(latitude, longitude, DEFAULT_REGION);
    }

    @Override
    public APIResponder<BranchDto> findNearestBranchOrDefaultByRegion(Double latitude, Double longitude, String region) {
        return handledAPIResponse(() -> {

            String searchRegion = (region != null && !region.isBlank()) ? region.trim() : DEFAULT_REGION;

            if (latitude != null && longitude != null) {
                Optional<Branch> nearestBranch = branchRepository.findNearestBranch(latitude, longitude);
                if (nearestBranch.isPresent()) {
                    return APIResponder.ok("Nearest branch found", nearestBranch.get().toDTO());
                }
            }

            Optional<Branch> defaultBranch = branchRepository.findRandomByRegionOrDistrict(searchRegion);

            if (defaultBranch.isPresent()) {
                return APIResponder.ok("Default branch found in region " + searchRegion, defaultBranch.get().toDTO());
            }

            Optional<Branch> defaultDarBranch = branchRepository.findRandomByRegionOrDistrict(DEFAULT_REGION);

            return defaultDarBranch.map(branch ->
                    APIResponder.ok("Default branch found in region " + DEFAULT_REGION, branch.toDTO())
            ).orElseGet(() ->
                    APIResponder.error(HttpStatus.NOT_FOUND, "No branches found in the specified region or default region")
            );
        });
    }

    @Override
    public APIResponder<List<BranchDto>> findNearestBranches(Double latitude, Double longitude, int limit) {
        return handledAPIResponse(() -> {
            if (latitude == null || longitude == null) {
                return APIResponder.error(HttpStatus.BAD_REQUEST, "Latitude and longitude are required");
            }

            List<Branch> branches = branchRepository.findNearestBranches(latitude, longitude, limit);
            List<BranchDto> branchDtos = branches.stream().map(Branch::toDTO).toList();

            return APIResponder.ok("Nearest branches found", branchDtos);
        });
    }

    @Override
    public APIResponder<List<BranchDto>> findBranchesWithinRadius(Double latitude, Double longitude, Double radiusKm) {
        return handledAPIResponse(() -> {
            if (latitude == null || longitude == null) {
                return APIResponder.error(HttpStatus.BAD_REQUEST, "Latitude and longitude are required");
            }

            if (radiusKm == null || radiusKm <= 0) {
                return APIResponder.error(HttpStatus.BAD_REQUEST, "Valid radius is required");
            }

            List<Branch> branches = branchRepository.findBranchesWithinRadius(latitude, longitude, radiusKm);
            List<BranchDto> branchDtos = branches.stream().map(Branch::toDTO).toList();

            return APIResponder.ok("Branches within radius found", branchDtos);
        });
    }

    @Override
    public APIResponder<List<BranchDto>> getBranchesByRegion(String region) {
        return handledAPIResponse(() -> {
            if (region == null || region.isBlank()) {
                return APIResponder.error(HttpStatus.BAD_REQUEST, "Region is required");
            }

            List<Branch> branches = branchRepository.findByRegion(region);
            List<BranchDto> branchDtos = branches.stream().map(Branch::toDTO).toList();

            return APIResponder.ok("Branches in region found", branchDtos);
        });
    }

    @Override
    public APIResponder<BranchDto> createBranch(BranchRequest branchRequest) {
        return handledAPIResponse(() -> {
            boolean existsByCode = branchRepository.existsByCode(branchRequest.getCode());

            if (existsByCode) {
                return APIResponder.error(HttpStatus.CONFLICT, "Branch with code " + branchRequest.getCode() + " already exists");
            }

            Branch branch = branchRequest.toBranch();
            branch.setZone(resolveZone(branchRequest.getZoneCode()));

            Branch savedBranch = branchRepository.save(branch);

            List<BranchEmail> branchEmails = branchRequest.toBranchEmails(savedBranch);

            if (branchEmails != null && !branchEmails.isEmpty()) {
                branchEmailRepository.saveAll(branchEmails);
            }

            return APIResponder.created("Branch created successfully", savedBranch.toDTO());
        });
    }

    @Override
    @Transactional
    public APIResponder<BranchBatchResponse> createBranches(BranchBatchRequest branchBatchRequest) {
        return handledAPIResponse(() -> {
            Map<String, String> requestedBranches = new LinkedHashMap<>();
            for (BranchBatchItemRequest item : branchBatchRequest.branches()) {
                String code = normalizeCode(item.code());
                String name = item.name().trim();
                String previousName = requestedBranches.putIfAbsent(code, name);
                if (previousName != null && !previousName.equals(name)) {
                    return APIResponder.error(
                            HttpStatus.BAD_REQUEST,
                            "Conflicting names supplied for branch code " + code);
                }
            }

            Set<String> existingCodes = branchRepository
                    .findAllByNormalizedCodeIn(requestedBranches.keySet())
                    .stream()
                    .map(Branch::getCode)
                    .map(BranchServiceImpl::normalizeCode)
                    .collect(Collectors.toSet());

            List<Branch> branchesToCreate = requestedBranches.entrySet().stream()
                    .filter(entry -> !existingCodes.contains(entry.getKey()))
                    .<Branch>map(entry -> Branch.builder()
                            .code(entry.getKey())
                            .name(entry.getValue())
                            .build())
                    .toList();
            if (!branchesToCreate.isEmpty()) {
                branchRepository.saveAllAndFlush(branchesToCreate);
            }

            List<String> createdCodes = branchesToCreate.stream()
                    .map(Branch::getCode)
                    .toList();
            List<String> alreadyExistingCodes = requestedBranches.keySet().stream()
                    .filter(existingCodes::contains)
                    .toList();

            return APIResponder.created(
                    "Branches batch processed successfully",
                    new BranchBatchResponse(createdCodes, alreadyExistingCodes));
        });
    }

    private static String normalizeCode(String code) {
        return code.trim().toUpperCase(Locale.ROOT);
    }

    @Override
    public APIResponder<BranchDto> updateBranchDetails(Long id, BranchRequest branchRequest) {
        return handledAPIResponse(() -> {
            Branch existingBranch = getBranchByIdOrThrow(id);

            if (!existingBranch.getCode().equals(branchRequest.getCode())) {
                boolean existsByCode = branchRepository.existsByCode(branchRequest.getCode());
                if (existsByCode) {
                    return APIResponder.error(HttpStatus.CONFLICT, "Branch with code " + branchRequest.getCode() + " already exists");
                }
            }

            existingBranch.setName(branchRequest.getName());
            existingBranch.setCode(branchRequest.getCode());
            existingBranch.setRegion(branchRequest.getRegion());
            existingBranch.setDistrict(branchRequest.getDistrict());
            existingBranch.setLatitude(branchRequest.getLatitude());
            existingBranch.setLongitude(branchRequest.getLongitude());
            existingBranch.setTiraSalesPointCode(branchRequest.getTiraSalesPointCode());
            existingBranch.setZone(resolveZone(branchRequest.getZoneCode()));

            branchRepository.save(existingBranch);

            branchEmailRepository.deleteByBranchId(existingBranch.getId());

            List<BranchEmail> newBranchEmails = branchRequest.toBranchEmails(existingBranch);

            if (newBranchEmails != null && !newBranchEmails.isEmpty()) {
                branchEmailRepository.saveAllAndFlush(newBranchEmails);
            }

            return APIResponder.ok("Branch updated successfully");
        });
    }

    private Branch getBranchByIdOrNull(Long id) {
        return findBranchById(id).orElse(null);
    }

    private Branch getBranchByIdOrThrow(Long id) {
        return findBranchById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Branch with id " + id + " not found"));
    }

    private Zone resolveZone(String zoneCode) {
        if (zoneCode == null || zoneCode.isBlank()) {
            return null;
        }
        Zone zone = zoneRepository.findByCode(zoneCode.trim());
        if (zone == null) {
            throw new ResourceNotFoundException("Zone with code " + zoneCode + " not found");
        }
        return zone;
    }

    private Optional<Branch> findBranchById(Long id) {
        return branchRepository.findBranchById(id);
    }
}
