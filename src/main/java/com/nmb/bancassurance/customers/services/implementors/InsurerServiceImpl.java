package com.nmb.bancassurance.customers.services.implementors;

import com.nmb.bancassurance.customers.components.InsurerBaseComponent;
import com.nmb.bancassurance.customers.components.MediaServiceClient;
import com.nmb.bancassurance.customers.dtos.AccountChangeRequestDto;
import com.nmb.bancassurance.customers.dtos.InsurerDto;
import com.nmb.bancassurance.customers.dtos.PartnerAccountDto;
import com.nmb.bancassurance.customers.dtos.request.*;
import com.nmb.bancassurance.customers.dtos.response.InsurerDetailsResponseDto;
import com.nmb.bancassurance.customers.dtos.response.InsurerStatsResponseDto;
import com.nmb.bancassurance.customers.dtos.response.MediaUploadResponse;
import com.nmb.bancassurance.customers.enumeration.AccountChangeRequestStatus;
import com.nmb.bancassurance.customers.enumeration.AccountStatus;
import com.nmb.bancassurance.customers.enumeration.PartnerType;
import com.nmb.bancassurance.customers.exceptions.ResourceNotFoundException;
import com.nmb.bancassurance.customers.models.AccountChangeRequest;
import com.nmb.bancassurance.customers.models.NmbAccount;
import com.nmb.bancassurance.customers.models.Partner;
import com.nmb.bancassurance.customers.models.PartnerAccount;
import com.nmb.bancassurance.customers.repository.AccountChangeRequestRepository;
import com.nmb.bancassurance.customers.repository.InsurerAccountRepository;
import com.nmb.bancassurance.customers.repository.InsurerRepository;
import com.nmb.bancassurance.customers.repository.NmbAccountRepository;
import com.nmb.bancassurance.customers.services.InsurerService;
import com.nmb.bancassurance.securitylibrary.utilities.AccessControlUtils;
import com.nmb.bancassurance.shared.dtos.APIResponder;
import com.nmb.bancassurance.shared.dtos.AuditTrailRequest;
import com.nmb.bancassurance.shared.dtos.PaginatedData;
import com.nmb.bancassurance.shared.services.implementors.BaseServiceImplementor;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.transaction.Transactional;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.List;
import java.util.Optional;

import static com.nmb.bancassurance.customers.utils.DateFormatter.formatToDate;
import static com.nmb.bancassurance.customers.utils.DateFormatter.formatToDateTime;

@Slf4j
@Service
@Transactional
public class InsurerServiceImpl extends BaseServiceImplementor implements InsurerService {
    private final InsurerRepository insurerRepository;
    private final MediaServiceClient mediaServiceClient;
    private final NmbAccountRepository nmbAccountRepository;
    private final InsurerAccountRepository insurerAccountRepository;
    private final AccountChangeRequestRepository accountChangeRequestRepository;

    public InsurerServiceImpl(InsurerBaseComponent insurerBaseComponent){
        super(insurerBaseComponent.getBaseServiceComponent());
        this.insurerRepository = insurerBaseComponent.getInsurerRepository();
        this.mediaServiceClient = insurerBaseComponent.getMediaServiceClient();
        this.nmbAccountRepository = insurerBaseComponent.getNmbAccountRepository();
        this.insurerAccountRepository = insurerBaseComponent.getInsurerAccountRepository();
        this.accountChangeRequestRepository = insurerBaseComponent.getAccountChangeRequestRepository();
    }

    @Override
    public APIResponder<InsurerDetailsResponseDto> getInsurerByIdentifier(String insurerIdentifier) {
        return handledAPIResponse(()->{
            Optional<Partner> insurerOptional = findInsurerByIdentifierWithAccounts(insurerIdentifier);
            if (insurerOptional.isEmpty()) {
                return APIResponder.error(HttpStatus.NOT_FOUND, "Insurer not found with ID/code: " + insurerIdentifier);
            }
            Partner partner = insurerOptional.get();

            String phoneNumber = getFormattedPhoneNumber(partner.getPhoneNumber());

            InsurerDetailsResponseDto insurerDto = InsurerDetailsResponseDto.builder()
                    .id(partner.getId())
                    .name(partner.getName())
                    .phoneNumber(phoneNumber)
                    .email(partner.getEmail())
                    .status(partner.getStatus())
                    .logoUrl(partner.getLogoUrl())
                    .insurerId(partner.getInsurerCode())
                    .insurerCode(partner.getInsurerCode())
                    .tiraCode(partner.getTiraCode())
                    .lastActivity(formatToDate(new Date()))
                    .registrationNumber(partner.getRegistrationNumber())
                    .registrationDate(formatToDateTime(partner.getRegistrationDate()))
                    .build();

            return APIResponder.ok("Insurer fetched successfully", insurerDto);
        });
    }

    @Override
    public APIResponder<PartnerAccountDto> getNmbAccountDetails(Long accountId) {
        return handledAPIResponse(() -> {
            NmbAccount nmbAccount = findNmbAccountById(accountId);

            PartnerAccountDto nmbAccountDto = nmbAccount.toDTO();
            AccountChangeRequest accountChangeRequest  = accountChangeRequestRepository.findFirstByNmbAccountAndStatus(nmbAccount, AccountChangeRequestStatus.PENDING);
            if (accountChangeRequest != null) {
                nmbAccountDto.setChangeRequest(accountChangeRequest.toDTO());
            }
            return APIResponder.ok("NMB account details fetched successfully", nmbAccountDto);
        });
    }

    @Override
    public APIResponder<PartnerAccountDto> getInsurerPrimaryAccount(Long partnerId) {
        Partner insurerOptional = findInsurerById(partnerId);

        List<PartnerAccount> accounts = insurerAccountRepository.findAllByPartnerId(insurerOptional.getId(), Pageable.unpaged()).getContent();
        PartnerAccount primaryAccount = accounts.stream()
                .findFirst()
                .orElse(null);

        if (primaryAccount == null) {
            log.warn("No primary account found for insurer with ID: {}", partnerId);
            return APIResponder.error(HttpStatus.NOT_FOUND, "No primary account found for insurer with ID: " + partnerId);
        }

        log.info("Primary account fetched successfully for insurer with ID: {}", partnerId);
        return APIResponder.ok("Primary account fetched successfully", primaryAccount.toDTO());
    }

    private Partner findInsurerById(Long id) {
        return insurerRepository.findByIdAndPartnerTypeEquals(id, PartnerType.INSURER).orElseThrow(() -> new ResourceNotFoundException("Insurer not found with ID: " + id));
    }

    private Partner findInsurerByIdentifier(String insurerIdentifier) {
        String normalizedIdentifier = insurerIdentifier.trim();
        Optional<Partner> insurer = Optional.empty();

        if (isNumericIdentifier(normalizedIdentifier)) {
            insurer = insurerRepository.findByIdAndPartnerTypeEquals(Long.valueOf(normalizedIdentifier), PartnerType.INSURER);
        }

        return insurer.or(() -> insurerRepository.findByInsurerCodeAndPartnerTypeEquals(normalizedIdentifier, PartnerType.INSURER))
                .orElseThrow(() -> new ResourceNotFoundException("Insurer not found with ID/code: " + insurerIdentifier));
    }

    private Optional<Partner> findInsurerByIdentifierWithAccounts(String insurerIdentifier) {
        String normalizedIdentifier = insurerIdentifier.trim();
        Optional<Partner> insurer = Optional.empty();

        if (isNumericIdentifier(normalizedIdentifier)) {
            insurer = insurerRepository.findByIdWithAccountsAndPartnerType(Long.valueOf(normalizedIdentifier), PartnerType.INSURER);
        }

        return insurer.or(() -> insurerRepository.findByInsurerCodeWithAccountsAndPartnerType(normalizedIdentifier, PartnerType.INSURER));
    }

    private boolean isNumericIdentifier(String identifier) {
        return identifier.matches("\\d+");
    }

    @Override
    public APIResponder<InsurerDto> createInsurer(InsurerRequestDto insurerRequestDto) {
        return handledAPIResponse(()->{
            boolean insurerExists = getExistingInsurer(insurerRequestDto);

            if(insurerExists){
                return APIResponder.error(HttpStatus.CONFLICT, "An insurer with the same registration number, email, or phone number already exists");
            }

            String insurerCode = getNextInsurerCode();
            Long fileId = insurerRequestDto.getFileId();

            Partner insurer = insurerRequestDto.toInsurerModel();

            if (fileId != null) {
                MediaUploadResponse mediaUploadResponse = mediaServiceClient.getMediaById(fileId);

                if (mediaUploadResponse != null) {
                    insurer.setLogoUrl(mediaUploadResponse.getUrl());
                } else {
                    log.warn("Media not found with ID: {}", fileId);
                }
            }

            insurer.setInsurerCode(insurerCode);

            insurerRepository.save(insurer);

            // Audit the action
            audit(username -> AuditTrailRequest.create(AccessControlUtils.getCurrentUsername(), insurer, "Create An Insurer"));

            return APIResponder.created("Insurer created successfully", insurer.toDTO());
        });
    }

    @Override
    public APIResponder<PartnerAccountDto> createNmbAccount(PartnerAccountReq nmbAccountReq) {
        return handledAPIResponse(() -> {
            NmbAccount nmbAccount = nmbAccountReq.toNmbAccount();

            boolean exists = nmbAccountRepository.existsByAccountNumber(nmbAccount.getAccountNumber());

            if (exists) return APIResponder.error(HttpStatus.CONFLICT, "NMB account with this number already exists");

            nmbAccountRepository.save(nmbAccount);

            // Audit the action
            audit(username -> AuditTrailRequest.create(AccessControlUtils.getCurrentUsername(), nmbAccount, "Add new NMB Account"));

            return APIResponder.created("NMB account created successfully", nmbAccount.toDTO());
        });
    }

    private boolean getExistingInsurer(InsurerRequestDto insurerRequestDto){
        Partner insurerModel = insurerRequestDto.toInsurerModel();
        String registrationNumber = insurerModel.getRegistrationNumber();
        String email = insurerModel.getEmail();
        String phoneNumber = insurerModel.getPhoneNumber();

        return insurerRepository.findByRegistrationNumberOrPhoneNumberOrEmail(registrationNumber, phoneNumber, email);
    }

    @Override
    public APIResponder.Paginated<InsurerDto> getInsurers(HttpServletRequest httpServletRequest) {
        return paginatedAPIResponse(()->{
            PaginatedData.Request request = PaginatedData.Request.fromServlet(httpServletRequest);
            String searchQuery = request.getQ() == null ? "" : request.getQ();
            Long insurerId = currentInsurerId();
            Page<Partner> insurersPage = insurerId == null
                    ? insurerRepository.findAllByPartnerType(PartnerType.INSURER, searchQuery, request.toPageable())
                    : findCurrentInsurerPage(insurerId, searchQuery, request.toPageable());

            PaginatedData<InsurerDto> paginatedData = request.toPaginatedData(insurersPage);
            return APIResponder.ok("Insurers fetched successfully", paginatedData);
        });
    }

    private Page<Partner> findCurrentInsurerPage(Long insurerId, String searchQuery, Pageable pageable) {
        return insurerRepository.findByIdAndPartnerType(insurerId, PartnerType.INSURER, searchQuery, pageable);
    }

    private Long currentInsurerId() {
        var principalUser = AccessControlUtils.getCurrentUser();
        return principalUser == null ? null : principalUser.getInsurerId();
    }

    @Override
    public APIResponder<PartnerAccountDto> getInsurerAccountDetails(Long partnerId, Long accountId) {
        return handledAPIResponse(()->{
            Partner insurer = findInsurerById(partnerId);

            PartnerAccount partnerAccount = getPartnerAccountByIdAndPartnerId(accountId, insurer.getId());

            PartnerAccountDto partnerAccountDto = partnerAccount.toDTO();

            AccountChangeRequest accountChangeRequest  = accountChangeRequestRepository.findFirstByPartnerAccountAndStatus(partnerAccount, AccountChangeRequestStatus.PENDING);

            if (accountChangeRequest != null) {
                partnerAccountDto.setChangeRequest(accountChangeRequest.toDTO());
            }

            return APIResponder.ok("Insurer account details fetched successfully", partnerAccountDto);
        });
    }

    private PartnerAccount getPartnerAccountByIdAndPartnerId(Long accountId, Long insurerId) {
        return insurerAccountRepository.findByIdAndPartnerId(accountId, insurerId).orElseThrow(() -> new ResourceNotFoundException("Account not found with ID" + accountId + " for insurer ID: " + insurerId));
    }

    @Override
    public APIResponder.Paginated<PartnerAccountDto> getNmbAccounts(HttpServletRequest httpServletRequest) {
        return paginatedAPIResponse(()->{
            PaginatedData.Request request = PaginatedData.Request.fromServlet(httpServletRequest);
            String searchQuery = request.getQ() == null ? "" : request.getQ();
            Page<NmbAccount> accountsPage = nmbAccountRepository.findAll(searchQuery, request.toPageable());

            PaginatedData<PartnerAccountDto> paginatedData = request.toPaginatedData(accountsPage);
            return APIResponder.ok("NMB accounts fetched successfully", paginatedData);
        });
    }

    @Override
    public APIResponder<PartnerAccountDto> createInsurerAccount(Long id, PartnerAccountReq partnerAccountDto) {
        return handledAPIResponse(()->{
            Partner insurer = findInsurerById(id);

            PartnerAccount partnerAccount = partnerAccountDto.toPartnerAccount();

            boolean exists = insurerAccountRepository.existsByPartnerIdAndAccountNumber(id, partnerAccount.getAccountNumber());

            if (exists) return APIResponder.error(HttpStatus.CONFLICT, "An account with this number already exists for this insurer");

            partnerAccount.setPartner(insurer);
            insurerAccountRepository.save(partnerAccount);

            // Audit the action
            audit(username -> AuditTrailRequest.create(AccessControlUtils.getCurrentUsername(), partnerAccount, "Add new Account for Insurer: "+ insurer.getName()));

            return APIResponder.created("Insurer account created successfully", partnerAccount.toDTO());
        });
    }

    @Override
    public APIResponder<InsurerDetailsResponseDto> updateInsurer(Long id, InsurerRequestDto insurerRequestDto) {
        return handledAPIResponse(()->{
            Partner insurer = findInsurerById(id);

            Long fileId = insurerRequestDto.getFileId();
            String registrationNumber = insurerRequestDto.getRegistrationNumber();

            Partner existingInsurer = insurerRepository.findByRegistrationNumberAndIdNot(registrationNumber, id);

            if (existingInsurer != null) {
                return APIResponder.error(HttpStatus.CONFLICT, "Another insurer with this registration number already exists");
            }

            insurer.setName(insurerRequestDto.getName());
            insurer.setEmail(insurerRequestDto.getEmail());
            insurer.setRegistrationNumber(registrationNumber);
            insurer.setPhoneNumber(insurerRequestDto.getPhoneNumber());
            insurer.setRegistrationDate(insurerRequestDto.getRegistrationDate());
            insurer.setTiraCode(insurerRequestDto.getTiraCode());

            if (fileId != null) {
                MediaUploadResponse mediaUploadResponse = mediaServiceClient.getMediaById(fileId);

                if (mediaUploadResponse != null) {
                    insurer.setLogoUrl(mediaUploadResponse.getUrl());
                } else {
                    log.warn("Media Not found with ID: {}", fileId);
                }
            }

            insurerRepository.save(insurer);

            InsurerDetailsResponseDto insurerDto = InsurerDetailsResponseDto.builder()
                    .id(insurer.getId())
                    .name(insurer.getName())
                    .email(insurer.getEmail())
                    .status(insurer.getStatus())
                    .logoUrl(insurer.getLogoUrl())
                    .insurerId(insurer.getInsurerCode())
                    .insurerCode(insurer.getInsurerCode())
                    .tiraCode(insurer.getTiraCode())
                    .phoneNumber(insurer.getPhoneNumber())
                    .lastActivity(formatToDate(new Date()))
                    .registrationNumber(insurer.getRegistrationNumber())
                    .registrationDate(formatToDateTime(insurer.getRegistrationDate()))
                    .build();

            // Audit the action
            audit(username -> AuditTrailRequest.update(AccessControlUtils.getCurrentUsername(), insurer, "Update Insurer Details", insurer));

            return APIResponder.ok("Insurer updated successfully", insurerDto);
        });
    }

    @Override
    public APIResponder<PartnerAccountDto> updateAccount(Long partnerId, Long accountId, UpdatePartnerAccountDto partnerAccountReq) {
        return handledAPIResponse(()->{
            Partner insurer = findInsurerById(partnerId);
            boolean isSuspension = partnerAccountReq.getStatus().equals(AccountStatus.SUSPENDED);

            PartnerAccount partnerAccount = getPartnerAccountByIdAndPartnerId(accountId, insurer.getId());

            if (partnerAccount.getStatus().equals(partnerAccountReq.getStatus())){
                return APIResponder.error(HttpStatus.BAD_REQUEST, "Account status is already set to " + partnerAccountReq.getStatus());
            }

            if (isSuspension){
                partnerAccount.setRemarks(partnerAccountReq.getReason());
            }

            partnerAccount.setStatus(partnerAccountReq.getStatus());
            insurerAccountRepository.save(partnerAccount);

            // Audit the action
            audit(username -> AuditTrailRequest.update(AccessControlUtils.getCurrentUsername(), partnerAccount, "Update Account Status to "+ partnerAccountReq.getStatus(), partnerAccount));

            return APIResponder.ok("Insurer account updated successfully", partnerAccount.toDTO());
        });
    }

    @Override
    public APIResponder.Paginated<PartnerAccountDto> getInsurerAccounts(String insurerIdentifier, HttpServletRequest httpServletRequest) {
        return paginatedAPIResponse(()->{
            Partner insurer = findInsurerByIdentifier(insurerIdentifier);
            PaginatedData.Request request = PaginatedData.Request.fromServlet(httpServletRequest);
            String searchQuery = request.getQ() == null ? "" : request.getQ();
            Page<PartnerAccount> accountsPage = insurerAccountRepository.findAllSearchableByPartnerId(insurer.getId(), searchQuery, request.toPageable());

            PaginatedData<PartnerAccountDto> paginatedData = request.toPaginatedData(accountsPage);
            return APIResponder.ok("Insurer accounts fetched successfully", paginatedData);
        });
    }

    @Override
    public APIResponder<AccountChangeRequestDto> updateNMBAccountChangeRequest(Long accountId, UpdateAccountChangeRequest changeRequest) {
        return handledAPIResponse(() -> {
            NmbAccount nmbAccount = findNmbAccountById(accountId);

            boolean isApproval = AccountChangeRequestStatus.APPROVED.equals(changeRequest.getStatus());
            String message;

            AccountChangeRequest accountChangeRequest = accountChangeRequestRepository.findFirstByNmbAccountAndStatus(nmbAccount, AccountChangeRequestStatus.PENDING);

            if (accountChangeRequest == null) {
                return APIResponder.error(HttpStatus.NOT_FOUND, "No pending change request found for this NMB account.");
            }
            if (AccessControlUtils.isSameUser(accountChangeRequest.getCreatedBy())) {
                return APIResponder.error(HttpStatus.FORBIDDEN, "Checker must be different from maker.");
            }

            accountChangeRequest.setStatus(changeRequest.getStatus());
            accountChangeRequest.setReviewedBy(AccessControlUtils.getCurrentUsername());

            if (isApproval) {
                message = "NMB account change request approved successfully";
                nmbAccount.setCurrency(accountChangeRequest.getCurrency());
                nmbAccount.setAccountName(accountChangeRequest.getAccountName());
                nmbAccount.setAccountNumber(accountChangeRequest.getAccountNumber());
                nmbAccount.setAccountNature(accountChangeRequest.getAccountNature());

                nmbAccountRepository.save(nmbAccount);
            } else {
                accountChangeRequest.setRemarks(changeRequest.getRemarks());
                message = "NMB account change request rejected successfully";
            }

            accountChangeRequestRepository.save(accountChangeRequest);
            return APIResponder.ok(message, accountChangeRequest.toDTO());
        });
    }

    @Override
    public APIResponder<AccountChangeRequestDto> submitNMBAccountChangeRequest(Long accountId, AccountChangeRequestReqDto accountChangeRequestReqDto) {
        return handledAPIResponse(() -> {
            NmbAccount nmbAccount = findNmbAccountById(accountId);

            boolean accountNumberExists = nmbAccountRepository.existsByAccountNumberAndIdNot(accountChangeRequestReqDto.getAccountNumber(), accountId);

            if (accountNumberExists) {
                return APIResponder.error(HttpStatus.CONFLICT, "The account number is already in use by another NMB account.");
            }

            boolean hasNotChanged = accountChangeRequestReqDto.nothingToUpdateToNmbAccount(nmbAccount);

            if (hasNotChanged) {
                return APIResponder.error(HttpStatus.BAD_REQUEST, "No changes detected in the account details.");
            }

            boolean hasPendingRequest = accountChangeRequestRepository.existsPendingNmbAccountChangeRequest(nmbAccount, AccountChangeRequestStatus.PENDING);

            if (hasPendingRequest) {
                return APIResponder.error(HttpStatus.CONFLICT, "There is already a pending change request for this NMB account.");
            }

            AccountChangeRequest accountChangeRequest = accountChangeRequestReqDto.toModel();

            accountChangeRequest.setNmbAccount(nmbAccount);
            accountChangeRequestRepository.save(accountChangeRequest);

            return APIResponder.created("NMB account change request submitted successfully", accountChangeRequest.toDTO());
        });
    }

    private NmbAccount findNmbAccountById(Long accountId) {
        return nmbAccountRepository.findById(accountId).orElseThrow(() -> new ResourceNotFoundException("NMB Account not found with ID: " + accountId));
    }

    @Override
    public APIResponder<AccountChangeRequestDto> updateAccountChangeRequest(Long partnerId, Long accountId, UpdateAccountChangeRequest changeRequest) {
        return handledAPIResponse(() -> {
            Partner partner = findInsurerById(partnerId);

            String message;

            boolean isApproval = AccountChangeRequestStatus.APPROVED.equals(changeRequest.getStatus());

            PartnerAccount partnerAccount = getPartnerAccountByIdAndPartnerId(accountId, partner.getId());

            AccountChangeRequest accountChangeRequest = accountChangeRequestRepository.findFirstByPartnerAccountAndStatus(partnerAccount, AccountChangeRequestStatus.PENDING);

            if (accountChangeRequest == null) {
                return APIResponder.error(HttpStatus.NOT_FOUND, "No pending change request found for this insurer account.");
            }
            if (AccessControlUtils.isSameUser(accountChangeRequest.getCreatedBy())) {
                return APIResponder.error(HttpStatus.FORBIDDEN, "Checker must be different from maker.");
            }

            accountChangeRequest.setStatus(changeRequest.getStatus());
            accountChangeRequest.setReviewedBy(AccessControlUtils.getCurrentUsername());

            if (isApproval) {
                message = "Insurer account change request approved successfully";
                partnerAccount.setCurrency(accountChangeRequest.getCurrency());
                partnerAccount.setAccountName(accountChangeRequest.getAccountName());
                partnerAccount.setAccountNumber(accountChangeRequest.getAccountNumber());
                partnerAccount.setAccountNature(accountChangeRequest.getAccountNature());
                partnerAccount.setAccountDescription(accountChangeRequest.getAccountDescription());

                insurerAccountRepository.save(partnerAccount);
            } else {
                accountChangeRequest.setRemarks(changeRequest.getRemarks());
                message = "Insurer account change request rejected successfully";
            }

            accountChangeRequestRepository.save(accountChangeRequest);

            return APIResponder.ok(message, accountChangeRequest.toDTO());
        });
    }

    @Override
    public APIResponder<AccountChangeRequestDto> submitInsurerAccountChangeRequest(Long partnerId, Long accountId, AccountChangeRequestReqDto changeRequestReqDto) {
        return handledAPIResponse(() -> {
            Partner partner = findInsurerById(partnerId);
            String accountNumber = changeRequestReqDto.getAccountNumber();

            PartnerAccount partnerAccount = getPartnerAccountByIdAndPartnerId(accountId, partner.getId());

            boolean hasNotChanged = changeRequestReqDto.nothingToUpdateToInsurerAccount(partnerAccount);

            if (hasNotChanged) {
                return APIResponder.error(HttpStatus.BAD_REQUEST, "No changes detected in the account details.");
            }

            boolean accountNumberExists = insurerAccountRepository.existsByAccountNumberAndStatusAndPartnerIdNot(accountNumber, AccountStatus.ACTIVE, partner.getId());

            if (accountNumberExists) {
                return APIResponder.error(HttpStatus.CONFLICT, "The account number is already in use by another active insurer account.");
            }

            boolean hasPendingRequest = accountChangeRequestRepository.existsPendingPartnerAccountChangeRequest(partnerAccount, AccountChangeRequestStatus.PENDING);

            if (hasPendingRequest) {
                return APIResponder.error(HttpStatus.CONFLICT, "There is already a pending change request for this insurer account.");
            }

            AccountChangeRequest accountChangeRequest = changeRequestReqDto.toModel();

            accountChangeRequest.setPartnerAccount(partnerAccount);
            accountChangeRequestRepository.save(accountChangeRequest);

            return APIResponder.ok("Insurer account change request submitted successfully", accountChangeRequest.toDTO());
        });
    }

    @Override
    public APIResponder<InsurerStatsResponseDto> getInsurerStats(Long partnerId) {
        return handledAPIResponse(()->{
            findInsurerById(partnerId);

            InsurerStatsResponseDto insurerStats = InsurerStatsResponseDto.builder()
                    .claimsProcessed(0L)
                    .policiesIssued(0L)
                    .premiumsCollected(0L)
                    .build();

            return APIResponder.ok("Insurer stats fetched successfully" , insurerStats);
        });
    }

    private String getNextInsurerCode() {
        String lastInsurerCode = insurerRepository.findLastInsurerCode();
        if (lastInsurerCode == null) {
            return "INS00001";
        }
        int lastNumber = Integer.parseInt(lastInsurerCode.replaceAll("\\D", ""));
        return String.format("INS%05d", lastNumber + 1);
    }

    private String getFormattedPhoneNumber(String phoneNumber) {
        if (phoneNumber == null || phoneNumber.isEmpty()) { return phoneNumber; }
        return phoneNumber.startsWith("255") ? "+" + phoneNumber : phoneNumber;
    }

}
