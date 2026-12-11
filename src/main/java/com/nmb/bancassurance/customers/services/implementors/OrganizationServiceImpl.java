package com.nmb.bancassurance.customers.services.implementors;

import com.nmb.bancassurance.customers.components.CustomerRestrictionResolver;
import com.nmb.bancassurance.customers.components.OrganizationBaseComponent;
import com.nmb.bancassurance.customers.constants.AppConstants;
import com.nmb.bancassurance.customers.dtos.AccountDto;
import com.nmb.bancassurance.customers.dtos.organization.*;
import com.nmb.bancassurance.customers.dtos.request.AccountRequestDto;
import com.nmb.bancassurance.customers.dtos.request.CheckMemberRequestDto;
import com.nmb.bancassurance.customers.dtos.request.CreateGroupMemberDto;
import com.nmb.bancassurance.customers.dtos.request.organization.CreateOrganizationDto;
import com.nmb.bancassurance.customers.dtos.request.organization.CreateOrganizationMemberDto;
import com.nmb.bancassurance.customers.dtos.request.organization.SearchOrganizationDto;
import com.nmb.bancassurance.customers.dtos.request.organization.UpdateOrganizationMemberRoleDto;
import com.nmb.bancassurance.customers.dtos.response.BulkStaffUploadResultDto;
import com.nmb.bancassurance.customers.dtos.response.CustomerResponseDto;
import com.nmb.bancassurance.customers.enumeration.*;
import com.nmb.bancassurance.customers.exceptions.InvalidArgumentException;
import com.nmb.bancassurance.customers.exceptions.ResourceNotFoundException;
import com.nmb.bancassurance.customers.models.*;
import com.nmb.bancassurance.customers.repository.*;
import com.nmb.bancassurance.customers.services.CustomerService;
import com.nmb.bancassurance.customers.services.OrganizationService;
import com.nmb.bancassurance.customers.utils.StatsPeriods;
import com.nmb.bancassurance.securitylibrary.dtos.PrincipalUser;
import com.nmb.bancassurance.securitylibrary.utilities.AccessControlUtils;
import com.nmb.bancassurance.shared.dtos.APIResponder;
import com.nmb.bancassurance.shared.dtos.PaginatedData;
import com.nmb.bancassurance.shared.services.implementors.BaseServiceImplementor;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.CellRangeAddressList;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Year;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.*;
import java.util.regex.Pattern;

import static com.nmb.bancassurance.customers.utils.DateFormatter.formatToDateTime;

@Slf4j
@Service
public class OrganizationServiceImpl extends BaseServiceImplementor implements OrganizationService {
    private static final String CUSTOMER_WITH_ID_PREFIX = "Customer with ID ";
    private static final String NOT_A_MEMBER_OF_THIS_ORGANIZATION_SUFFIX = " is not a member of this organization";
    private static final Pattern PHONE_SEARCH_PATTERN = Pattern.compile("^\\+?\\d{10,15}$");
    private static final Pattern ACCOUNT_SEARCH_PATTERN = Pattern.compile("^[A-Za-z0-9][A-Za-z0-9\\-_]{5,34}$");
    private static final String CUSTOMER_TIN_CONFLICT_MESSAGE = "Organization TIN number is already used by customer!";
    private static final String ORGANIZATION_TIN_CONFLICT_MESSAGE = "Organization already exists with TIN";
    private static final String RESTRICTED_MEMBER_EXCLUDED = "This customer is not eligible for cover (blacklisted, has a pending blacklist or whitelist request, is deceased, or has a pending deceased mark-reversal request) and cannot be added to an organisation cover.";

    private final OrganizationRepository organizationRepository;
    private final CustomerRepository customerRepository;
    private final AccountRepository accountRepository;
    private final OrganizationMemberRepository organizationMemberRepository;
    private final OrganizationReferenceCounterRepository organizationReferenceCounterRepository;
    private final IdentificationRepository identificationRepository;
    private final PhoneNumberRepository phoneNumberRepository;
    private final WardRepository wardRepository;
    private final NationalityRepository nationalityRepository;
    private final CustomerService customerService;
    private final CustomerRestrictionResolver restrictionResolver;

    public OrganizationServiceImpl(OrganizationBaseComponent organizationBaseComponent) {
        super(organizationBaseComponent.getBaseServiceComponent());
        this.organizationRepository = organizationBaseComponent.getOrganizationRepository();
        this.customerRepository = organizationBaseComponent.getCustomerRepository();
        this.accountRepository = organizationBaseComponent.getAccountRepository();
        this.organizationMemberRepository = organizationBaseComponent.getOrganizationMemberRepository();
        this.organizationReferenceCounterRepository = organizationBaseComponent.getOrganizationReferenceCounterRepository();
        this.identificationRepository = organizationBaseComponent.getIdentificationRepository();
        this.phoneNumberRepository = organizationBaseComponent.getPhoneNumberRepository();
        this.wardRepository = organizationBaseComponent.getWardRepository();
        this.nationalityRepository = organizationBaseComponent.getNationalityRepository();
        this.customerService = organizationBaseComponent.getCustomerService();
        this.restrictionResolver = organizationBaseComponent.getRestrictionResolver();
    }

    @Override
    @Transactional
    public APIResponder<Object> createOrganization(CreateOrganizationDto dto) {
        return handledAPIResponse(() -> {
            APIResponder<Object> conflict = validateCreateOrganizationConflicts(dto);
            if (conflict != null) {
                return conflict;
            }

            String organizationName = dto.resolveName();
            String registrationNumber = dto.resolveRegistrationNumber();
            String phoneNumber = dto.resolvePhoneNumber();
            String email = dto.resolveEmail();
            String address = dto.resolveAddress();
            Ward residentialWard = resolveWard(dto.resolveWardId());
            Nationality countryOfRegistration = resolveNationality(dto.resolveCountryOfRegistrationId());
            String vrnNumber = dto.resolveVrnNumber();

            Organization organization = Organization.builder()
             .name(organizationName)
             .registrationNumber(registrationNumber)
             .phoneNumber(phoneNumber)
             .email(email)
             .address(address)
             .residentialHouseNumber(dto.resolveHouseNumber())
             .residentialPostalAddress(dto.resolvePostalAddress())
             .residentialWard(residentialWard)
             .businessType(dto.resolveBusinessType())
             .contactPersonFullName(dto.resolveContactPersonFullName())
             .contactPersonPhone(dto.resolveContactPersonPhone())
             .contactPersonEmail(dto.resolveContactPersonEmail())
             .registrationDate(toDate(dto.resolveRegistrationDate()))
             .vrnNumber(vrnNumber)
             .countryOfRegistration(countryOfRegistration)
             .status(OrganizationStatus.ACTIVE)
             .createdBy(AccessControlUtils.getCurrentUsername())
             .reference(generateOrganizationReference())
             .build();

            AccountRequestDto primaryAccount = dto.resolveAccount();
            validateAccountNumberUniqueness(primaryAccount);

            Organization saved = organizationRepository.saveAndFlush(organization);
            persistOrganizationSupportData(saved, dto, primaryAccount);

            if (!dto.resolveMembers().isEmpty()) {
                addMembersInternal(saved.getId(), dto.resolveMembers(), AccessControlUtils.getCurrentUsername());
            }

            return APIResponder.created("Organization created successfully", buildOrganizationDetails(saved));
        });
    }

    @Override
    @Transactional
    public APIResponder<Object> updateOrganization(Long organizationId, CreateOrganizationDto dto) {
        return handledAPIResponse(() -> {
            Organization organization = findOrganizationOrThrow(organizationId);
            OrganizationUpdateValues values = OrganizationUpdateValues.from(dto);

            APIResponder<Object> conflict = validateOrganizationUpdateConflicts(organization, values, dto);
            if (conflict != null) {
                return conflict;
            }

            applyOrganizationUpdates(organization, values);
            organization.setUpdatedBy(AccessControlUtils.getCurrentUsername());
            validatePrimaryAccountForUpdate(values.primaryAccount(), organizationId);

            Organization saved = organizationRepository.save(organization);
            persistOrganizationSupportData(saved, dto, values.primaryAccount());
            return APIResponder.ok("Organization updated successfully", buildOrganizationDetails(saved));
        });
    }

    @Override
    @Transactional
    public APIResponder<BulkOrganizationMemberResultDto> addMembers(Long organizationId, List<CreateOrganizationMemberDto> members) {
        return handledAPIResponse(() -> {
            Organization organization = findOrganizationOrThrow(organizationId);
            if (members == null || members.isEmpty()) {
                throw new InvalidArgumentException("Organization members cannot be empty");
            }

            MemberAdditionOutcome outcome = addMembersInternal(organization.getId(), members, AccessControlUtils.getCurrentUsername());

            if (members.size() == 1 && outcome.restrictedCount() > 0) {
                throw new InvalidArgumentException(RESTRICTED_MEMBER_EXCLUDED);
            }

            if (members.size() == 1 && outcome.duplicateCount() > 0) {
                throw new InvalidArgumentException("Member already exists in this organization");
            }

            BulkOrganizationMemberResultDto resultDto = BulkOrganizationMemberResultDto.builder()
             .totalRows(members.size())
             .successCount(outcome.saved().size())
             .reusedCount(outcome.duplicateCount())
             .restrictedCount(outcome.restrictedCount())
             .members(outcome.saved().stream()
              .map(member -> OrganizationMemberDto.from(
               member,
               restrictionResolver.customerStatusNameFrom(
                outcome.memberStatuses(),
                member.getCustomer())))
              .toList())
             .build();

            return APIResponder.ok("Organization members added successfully", resultDto);
        });
    }

    @Override
    @Transactional(readOnly = true)
    public APIResponder<CheckOrganizationMemberResponseDto> checkOrganizationMember(Long organizationId, CheckMemberRequestDto request) {
        return handledAPIResponse(() -> {
            findOrganizationOrThrow(organizationId);

            String normalizedIdNumber = request.getIdNumber();
            String normalizedPhone = request.getSanitizedPhoneNumber();

            Optional<Customer> phoneCustomerOpt = StringUtils.isBlank(normalizedPhone)
             ? Optional.empty()
             : phoneNumberRepository.findByNumber(normalizedPhone).map(PhoneNumber::getCustomer);
            Optional<Customer> idCustomerOpt = normalizedIdNumber == null
             ? Optional.empty()
             : identificationRepository.findByCustomerIdNumber(normalizedIdNumber).map(Identification::getCustomer);

            Customer phoneCustomer = phoneCustomerOpt.orElse(null);
            Customer idCustomer = idCustomerOpt.orElse(null);

            Boolean isSamePerson = (phoneCustomer != null && idCustomer != null)
             ? phoneCustomer.getId().equals(idCustomer.getId())
             : Boolean.FALSE;

            OrganizationMemberMatchDto phoneMember = phoneCustomer == null ? null : toOrganizationMemberMatch(phoneCustomer, organizationId);
            OrganizationMemberMatchDto idMember = (idCustomer == null || isSamePerson)
             ? null
             : toOrganizationMemberMatch(idCustomer, organizationId);

            CheckOrganizationMemberResponseDto resultDto = CheckOrganizationMemberResponseDto.builder()
             .phoneMatch(phoneCustomer != null)
             .idMatch(idCustomer != null)
             .isSamePerson(isSamePerson)
             .phoneMember(phoneMember)
             .idMember(idMember)
             .build();

            return APIResponder.ok("Member check completed successfully", resultDto);
        });
    }

    private OrganizationMemberMatchDto toOrganizationMemberMatch(Customer customer, Long organizationId) {
        PhoneNumber primaryPhone = phoneNumberRepository
         .findPrimaryPhoneByCustomerId(customer.getId(), PhoneType.PRIMARY)
         .orElse(null);
        Optional<Identification> identification = identificationRepository
         .findByCustomerId(customer.getId())
         .stream()
         .findFirst();

        return OrganizationMemberMatchDto.builder()
         .id(customer.getId())
         .fullName(customer.getFullName())
         .phoneNumber(primaryPhone != null ? primaryPhone.getNumber() : null)
         .idType(identification.map(Identification::getIdType).orElse(null))
         .idNumber(identification.map(Identification::getIdNumber).orElse(null))
         .alreadyInOrganization(organizationMemberRepository.existsByOrganizationIdAndCustomerId(organizationId, customer.getId()))
         .build();
    }

    @Override
    @Transactional(readOnly = true)
    public APIResponder.Paginated<OrganizationMemberDto> getMembers(Long organizationId, HttpServletRequest request) {
        return paginatedAPIResponse(() -> {
            findOrganizationOrThrow(organizationId);
            PaginatedData.Request paginatedRequest = PaginatedData.Request.fromServlet(request);
            String query = resolveMemberSearchQuery(paginatedRequest, request);
            Pageable pageable = paginatedRequest.toPageable();
            if (StringUtils.trimToNull(query) != null && pageable.getPageNumber() > 0) {
                pageable = PageRequest.of(0, pageable.getPageSize(), pageable.getSort());
            }
            Page<OrganizationMember> page = organizationMemberRepository.findOrganizationMembers(organizationId, query, pageable);
            Map<Long, CustomerStatus> memberStatuses = restrictionResolver.customerMemberStatusesByCustomerId(
             page.getContent().stream().map(OrganizationMember::getCustomer).filter(Objects::nonNull).toList());
            PaginatedData<OrganizationMemberDto> data = paginatedRequest.toPaginatedData(
             page,
             member -> OrganizationMemberDto.from(
              member,
              restrictionResolver.customerStatusNameFrom(memberStatuses, member.getCustomer())));
            return APIResponder.ok("Organization members retrieved successfully", data);
        });
    }

    @Override
    @Transactional(readOnly = true)
    public APIResponder<OrganizationMemberDetailDto> getMember(Long organizationId, Long customerId) {
        return handledAPIResponse(() -> {
            findOrganizationOrThrow(organizationId);
            OrganizationMember member = organizationMemberRepository.findByOrganizationIdAndCustomerId(organizationId, customerId)
             .orElseThrow(() -> new ResourceNotFoundException(CUSTOMER_WITH_ID_PREFIX + customerId + NOT_A_MEMBER_OF_THIS_ORGANIZATION_SUFFIX));

            CustomerResponseDto customerDetails = customerService.buildCustomerResponse(customerId);

            OrganizationMemberDetailDto response = OrganizationMemberDetailDto.builder()
             .id(member.getId())
             .orgId(organizationId)
             .memberId(customerId)
             .role(member.getRole())
             .status(customerDetails == null || customerDetails.getStatus() == null
              ? null
              : customerDetails.getStatus().name())
             .joinedAt(member.getCreatedAt() != null ? formatToDateTime(member.getCreatedAt()) : null)
             .leftAt(null)
             .customer(customerDetails)
             .build();

            return APIResponder.ok("Organization member retrieved successfully", response);
        });
    }

    @Override
    @Transactional
    public APIResponder<OrganizationMemberDto> updateMemberRole(Long organizationId, Long customerId, UpdateOrganizationMemberRoleDto dto) {
        return handledAPIResponse(() -> {
            findOrganizationOrThrow(organizationId);
            OrganizationMember member = organizationMemberRepository.findByOrganizationIdAndCustomerId(organizationId, customerId)
             .orElseThrow(() -> new ResourceNotFoundException(CUSTOMER_WITH_ID_PREFIX + customerId + NOT_A_MEMBER_OF_THIS_ORGANIZATION_SUFFIX));

            member.setRole(dto.getRole());
            OrganizationMember saved = organizationMemberRepository.save(member);
            return APIResponder.ok(
             "Organization member role updated successfully",
             OrganizationMemberDto.from(saved, restrictionResolver.customerStatusNameOf(saved.getCustomer())));
        });
    }

    @Override
    @Transactional
    public APIResponder<OrganizationDto> removeMember(Long organizationId, Long customerId) {
        return handledAPIResponse(() -> {
            Organization organization = findOrganizationOrThrow(organizationId);
            OrganizationMember member = organizationMemberRepository.findByOrganizationIdAndCustomerId(organizationId, customerId)
             .orElseThrow(() -> new ResourceNotFoundException(CUSTOMER_WITH_ID_PREFIX + customerId + NOT_A_MEMBER_OF_THIS_ORGANIZATION_SUFFIX));

            organizationMemberRepository.delete(member);
            return APIResponder.ok("Organization member removed successfully",
             restrictionResolver.withCoverEligibility(organization.toDTO(), organization));
        });
    }

    @Override
    @Transactional(readOnly = true)
    public APIResponder<OrganizationIdentificationSearchResultDto> searchOrganizationByIdentification(SearchOrganizationDto requestDto) {
        return handledAPIResponse(() -> {
            String validationError = requestDto.validate();
            if (validationError != null) {
                return APIResponder.error(HttpStatus.BAD_REQUEST, validationError);
            }

            String idNumber = requestDto.getIdNumber().trim();
            OrganizationIdentificationMatch match = findOrganizationIdentificationMatch(requestDto.getIdType(), idNumber);
            Organization organization = match.organization();

            OrganizationIdentificationSearchResultDto response = OrganizationIdentificationSearchResultDto.builder()
             .exists(organization != null)
             .idType(requestDto.getIdType())
             .idNumber(idNumber)
             .matchedBy(match.matchedBy())
             .organizationId(organization != null ? organization.getId() : null)
             .organizationName(organization != null ? organization.getName() : null)
             .organizationReference(organization != null ? organization.getReference() : null)
             .build();

            return APIResponder.ok(organization != null ? "Organization identification found" : "Organization identification not found", response);
        });
    }

    @Override
    @Transactional(readOnly = true)
    public APIResponder.Paginated<OrganizationListItemDto> getOrganizations(HttpServletRequest request) {
        return paginatedAPIResponse(() -> {
            PaginatedData.Request paginatedRequest = PaginatedData.Request.fromServlet(request);
            String query = StringUtils.defaultIfBlank(paginatedRequest.getQ(), null);
            LocalDateTime addedPeriodStart = StatsPeriods.resolveAddedPeriodStart(request.getParameter("addedPeriod"));
            Page<Organization> page = findOrganizations(query, addedPeriodStart, OrganizationStatus.fromString(paginatedRequest.getStatus()), paginatedRequest.toPageable());

            Map<Long, CustomerStatus> restrictions = restrictionResolver.restrictionsByOrganisationId(page.getContent());
            PaginatedData<OrganizationListItemDto> data = paginatedRequest.toPaginatedData(page, organization ->
             restrictionResolver.withCoverEligibility(
              OrganizationListItemDto.builder()
               .id(organization.getId())
               .organizationName(organization.getName())
               .reference(organization.getReference())
               .status(organization.getStatus())
               .build(),
              restrictions.get(organization.getId())));

            return APIResponder.ok("Organization details retrieved successfully", data);
        });
    }


    private Page<Organization> findOrganizations(String query, LocalDateTime addedPeriodStart, OrganizationStatus status, Pageable pageable) {
        if (status == null) {
            return organizationRepository.findAllByQuery(query, addedPeriodStart, pageable);
        }

        CustomerStatus blacklistStatus = CustomerStatus.fromString(status.name());
        if (blacklistStatus != null && blacklistStatus.isCoverRestriction()) {
            return organizationRepository.findAllByQueryAndBlacklistState(query, addedPeriodStart, BlacklistCustomerType.ORGANIZATION.typeGroup(),
             BlacklistRequestType.blacklistStates(List.of(blacklistStatus)), pageable);
        }

        return organizationRepository.findAllByQueryAndStatus(query, addedPeriodStart, status,
         BlacklistCustomerType.ORGANIZATION.typeGroup(), BlacklistRequestType.allBlacklistStates(), pageable);
    }


    @Override
    @Transactional(readOnly = true)
    public APIResponder<OrganizationDetailsDto> getOrganizationDetails(Long organizationId) {
        return handledAPIResponse(() -> {
            Organization organization = findOrganizationOrThrow(organizationId);
            return APIResponder.ok("Organization details retrieved successfully", buildOrganizationDetails(organization));
        });
    }

    @Override
    @Transactional(readOnly = true)
    public APIResponder.Paginated<AccountDto> getOrganizationAccounts(Long organizationId, HttpServletRequest request) {
        return paginatedAPIResponse(() -> {
            findOrganizationOrThrow(organizationId);
            PaginatedData.Request paginatedRequest = PaginatedData.Request.fromServlet(request);
            String query = StringUtils.defaultIfBlank(paginatedRequest.getQ(), "");
            Page<Account> accountPage = accountRepository.findOrganizationAccounts(organizationId, query, paginatedRequest.toPageable());
            PaginatedData<AccountDto> data = paginatedRequest.toPaginatedData(accountPage, Account::toDTO);
            return APIResponder.ok("Organization accounts retrieved successfully", data);
        });
    }

    @Override
    @Transactional
    public APIResponder<AccountDto> addOrganizationAccount(Long organizationId, AccountRequestDto request) {
        return handledAPIResponse(() -> {
            Organization organization = findOrganizationOrThrow(organizationId);
            validateAccountNumberUniqueness(request);
            Account savedAccount = accountRepository.save(request.toOrganizationAccount(organization));
            return APIResponder.ok("Organization account added successfully", savedAccount.toDTO());
        });
    }

    @Override
    @Transactional
    public APIResponder<AccountDto> deleteOrganizationAccount(Long organizationId, Long accountId) {
        return handledAPIResponse(() -> {
            findOrganizationOrThrow(organizationId);
            Account account = accountRepository.findByIdAndOrganizationIdAndDeletedAtIsNull(accountId, organizationId)
             .orElseThrow(() -> new ResourceNotFoundException("Organization account not found with ID: " + accountId));

            AccountDto deletedAccount = account.toDTO();
            // Hard delete: physically remove the row instead of soft-deleting via deletedAt.
            accountRepository.delete(account);
            return APIResponder.ok("Organization account deleted successfully", deletedAccount);
        });
    }

    @Override
    @Transactional
    public APIResponder<BulkStaffUploadResultDto> uploadMembers(Long organizationId, MultipartFile file) {
        return handledAPIResponse(() -> {
            validateExcelFile(file);
            Organization organization = findOrganizationOrThrow(organizationId);
            String addedBy = AccessControlUtils.getCurrentUsername();

            int totalRows;
            int successCount = 0;
            int failureCount = 0;
            int restrictedCount = 0;
            List<String> skippedIdentifiers = new ArrayList<>();

            try (Workbook workbook = WorkbookFactory.create(file.getInputStream())) {
                List<CreateGroupMemberDto> rows = readMembersFromExcel(workbook.getSheetAt(0));
                totalRows = rows.size();

                List<OrganizationMember> toSave = new ArrayList<>();
                Set<Long> queuedCustomerIds = new HashSet<>();
                UploadMemberContext uploadContext =
                 new UploadMemberContext(buildCreatedBy(AccessControlUtils.getCurrentUser()), addedBy);
                for (CreateGroupMemberDto row : rows) {
                    UploadMemberOutcome outcome = buildUploadMember(
                     row,
                     organization,
                     uploadContext,
                     queuedCustomerIds
                    );
                    if (outcome.member().isPresent()) {
                        OrganizationMember member = outcome.member().orElseThrow();
                        toSave.add(member);
                        queuedCustomerIds.add(member.getCustomer().getId());
                    } else {
                        failureCount++;
                        outcome.identifier().ifPresent(skippedIdentifiers::add);
                    }
                    if (outcome.restricted()) {
                        restrictedCount++;
                    }
                }

                if (!toSave.isEmpty()) {
                    organizationMemberRepository.saveAll(toSave);
                    successCount = toSave.size();
                }
            } catch (IOException e) {
                log.error("Failed to parse organization members Excel file", e);
                return APIResponder.error(HttpStatus.BAD_REQUEST, "Failed to parse Excel file: " + e.getMessage());
            }

            BulkStaffUploadResultDto result = BulkStaffUploadResultDto.builder()
             .totalRows(totalRows)
             .successCount(successCount)
             .failureCount(failureCount)
             .restrictedCount(restrictedCount)
             .skippedIdentifiers(skippedIdentifiers)
             .build();
            return APIResponder.ok("Bulk member upload completed", result);
        });
    }

    @Override
    public byte[] generateMemberTemplate() throws IOException {
        Workbook workbook = new XSSFWorkbook();

        Sheet sheet = workbook.createSheet("Members");
        Sheet lookupSheet = workbook.createSheet("Lookups");

        Row header = sheet.createRow(0);
        String[] headers = {
         "FIRST_NAME", "MIDDLE_NAME", "LAST_NAME", "GENDER", "ID_TYPE",
         "ID_NUMBER", "DATE_OF_BIRTH", "PHONE", "EMAIL"
        };

        CellStyle headerStyle = workbook.createCellStyle();
        Font font = workbook.createFont();
        font.setBold(true);
        headerStyle.setFont(font);

        for (int i = 0; i < headers.length; i++) {
            Cell cell = header.createCell(i);
            cell.setCellValue(headers[i]);
            cell.setCellStyle(headerStyle);
            sheet.autoSizeColumn(i);
        }

        Row sample = sheet.createRow(1);
        sample.createCell(0).setCellValue("John");
        sample.createCell(2).setCellValue("Doe");
        sample.createCell(3).setCellValue("MALE");
        sample.createCell(4).setCellValue("NATIONAL_ID");
        sample.createCell(5).setCellValue("19900101123456789012");
        sample.createCell(6).setCellValue("1990-01-01");
        sample.createCell(7).setCellValue("255712345678");
        sample.createCell(8).setCellValue("john@email.com");

        String[] genders = {"MALE", "FEMALE"};
        for (int i = 0; i < genders.length; i++) {
            lookupSheet.createRow(i).createCell(0).setCellValue(genders[i]);
        }

        String[] ids = {"NATIONAL_ID", "PASSPORT", "DRIVERS_LICENSE", "VOTER_ID", "ZANZIBAR_ID", "TIN"};
        for (int i = 0; i < ids.length; i++) {
            Row r = lookupSheet.getRow(i);
            if (r == null) r = lookupSheet.createRow(i);
            r.createCell(1).setCellValue(ids[i]);
        }

        DataValidationHelper helper = sheet.getDataValidationHelper();
        sheet.addValidationData(helper.createValidation(
         helper.createFormulaListConstraint("Lookups!$A$1:$A$2"),
         new CellRangeAddressList(1, 5000, 3, 3)
        ));
        sheet.addValidationData(helper.createValidation(
         helper.createFormulaListConstraint("Lookups!$B$1:$B$6"),
         new CellRangeAddressList(1, 5000, 4, 4)
        ));

        workbook.setSheetHidden(workbook.getSheetIndex(lookupSheet), true);
        return workbookToByteArray(workbook);
    }

    private MemberAdditionOutcome addMembersInternal(Long organizationId,
                                                     List<CreateOrganizationMemberDto> members,
                                                     String addedBy) {
        Organization organization = findOrganizationOrThrow(organizationId);
        List<OrganizationMember> toSave = new ArrayList<>();
        Set<Long> queuedCustomerIds = new HashSet<>();
        Customer.Actor actor = buildCreatedBy(AccessControlUtils.getCurrentUser());
        int duplicateCount = 0;
        int restrictedCount = 0;
        List<Customer> customers = members.stream()
         .map(member -> getOrCreateMember(member.getMember(), actor))
         .toList();
        Map<Long, CustomerStatus> memberStatuses =
         restrictionResolver.customerMemberStatusesByCustomerId(customers);

        for (Customer customer : customers) {
            if (!restrictionResolver.isEligibleForCover(memberStatuses, customer)) {
                restrictedCount++;
            } else if (organizationMemberRepository.existsByOrganizationIdAndCustomerId(organizationId, customer.getId())
             || queuedCustomerIds.contains(customer.getId())) {
                duplicateCount++;
            } else {
                queuedCustomerIds.add(customer.getId());
                toSave.add(OrganizationMember.builder()
                 .organization(organization)
                 .customer(customer)
                 .role(com.nmb.bancassurance.customers.enumeration.OrganizationRole.STAFF)
                 .addedBy(addedBy)
                 .build());
            }
        }

        return new MemberAdditionOutcome(
         organizationMemberRepository.saveAll(toSave),
         duplicateCount,
         restrictedCount,
         memberStatuses
        );
    }

    private Organization findOrganizationOrThrow(Long organizationId) {
        return organizationRepository.findById(organizationId)
         .orElseThrow(() -> new ResourceNotFoundException("Organization not found with ID: " + organizationId));
    }

    private String resolveExistingTin(Organization organization) {
        return identificationRepository.findByOrganizationId(organization.getId()).stream()
         .filter(i -> i.getIdType() == IdType.TIN)
         .map(Identification::getIdNumber)
         .findFirst()
         .orElse(null);
    }

    private OrganizationIdentificationMatch findOrganizationIdentificationMatch(IdType idType, String idNumber) {
        Organization organization = findOrganizationByIdentification(idType, idNumber);
        if (organization == null) {
            return new OrganizationIdentificationMatch(null, null);
        }
        String matchedBy = idType == IdType.TIN ? "TIN" : "ORGANIZATION_IDENTIFICATION";
        return buildIdentificationMatch(organization, matchedBy);
    }

    private Organization findOrganizationByIdentification(IdType idType, String idNumber) {
        return identificationRepository
         .findByOrganizationIdNumber(idType, idNumber)
         .map(Identification::getOrganization)
         .orElse(null);
    }

    private OrganizationIdentificationMatch buildIdentificationMatch(Organization organization, String matchedBy) {
        return new OrganizationIdentificationMatch(organization, organization != null ? matchedBy : null);
    }

    private APIResponder<Object> validateOrganizationUpdateConflicts(Organization organization,
                                                                     OrganizationUpdateValues values,
                                                                     CreateOrganizationDto dto) {
        if (hasOrganizationNameConflict(organization, values.organizationName())) {
            return APIResponder.error(HttpStatus.CONFLICT, "Organization already exists with name");
        }

        if (hasRegistrationNumberConflict(organization, values.registrationNumber())) {
            return APIResponder.error(HttpStatus.CONFLICT, "Organization already exists with registration number");
        }

        Optional<Customer> customerWithTin = findCustomerByTin(values.tinNumber());
        if (hasCustomerTinConflict(organization, values.tinNumber(), customerWithTin)) {
            return buildCustomerTinConflictResponse(customerWithTin.orElseThrow());
        }

        if (hasTinConflict(organization, values.tinNumber())) {
            return APIResponder.error(HttpStatus.CONFLICT, ORGANIZATION_TIN_CONFLICT_MESSAGE);
        }

        return validateOrganizationIdentityConflicts(
         resolveOrganizationIdentifications(dto),
         organization.getId()
        );
    }

    private boolean hasOrganizationNameConflict(Organization organization, String organizationName) {
        return StringUtils.isNotBlank(organizationName)
         && !organizationName.equalsIgnoreCase(organization.getName())
         && organizationRepository.existsByNameIgnoreCase(organizationName);
    }

    private boolean hasRegistrationNumberConflict(Organization organization, String registrationNumber) {
        return StringUtils.isNotBlank(registrationNumber)
         && !registrationNumber.equalsIgnoreCase(StringUtils.defaultString(organization.getRegistrationNumber()))
         && organizationRepository.existsByRegistrationNumberIgnoreCase(registrationNumber);
    }

    private boolean hasTinConflict(Organization organization, String tinNumber) {
        return StringUtils.isNotBlank(tinNumber)
         && !tinNumber.equalsIgnoreCase(resolveExistingTin(organization))
         && identificationRepository.existsByOrganizationIdNumber(IdType.TIN, tinNumber);
    }

    private boolean hasCustomerTinConflict(Organization organization, String tinNumber, Optional<Customer> customerWithTin) {
        return StringUtils.isNotBlank(tinNumber)
         && !tinNumber.equalsIgnoreCase(resolveExistingTin(organization))
         && customerWithTin.isPresent();
    }

    private void applyOrganizationUpdates(Organization organization, OrganizationUpdateValues values) {
        applyOrganizationIdentityUpdates(organization, values);
        applyOrganizationContactUpdates(organization, values);
        applyOrganizationAddressUpdates(organization, values);
        applyOrganizationBusinessUpdates(organization, values);
    }

    private void applyOrganizationIdentityUpdates(Organization organization, OrganizationUpdateValues values) {
        if (values.organizationName() != null) {
            organization.setName(values.organizationName());
        }
        if (values.registrationNumber() != null) {
            organization.setRegistrationNumber(values.registrationNumber());
        }
        if (values.registrationDate() != null) {
            organization.setRegistrationDate(toDate(values.registrationDate()));
        }
        if (values.vrnNumber() != null) {
            organization.setVrnNumber(values.vrnNumber());
        }
        if (values.countryOfRegistrationId() != null) {
            organization.setCountryOfRegistration(resolveNationality(values.countryOfRegistrationId()));
        }
    }

    private void applyOrganizationContactUpdates(Organization organization, OrganizationUpdateValues values) {
        if (values.phoneNumber() != null) {
            organization.setPhoneNumber(values.phoneNumber());
        }
        if (values.email() != null) {
            organization.setEmail(values.email());
        }
        if (values.contactPersonFullName() != null) {
            organization.setContactPersonFullName(values.contactPersonFullName());
        }
        if (values.contactPersonPhone() != null) {
            organization.setContactPersonPhone(values.contactPersonPhone());
        }
        if (values.contactPersonEmail() != null) {
            organization.setContactPersonEmail(values.contactPersonEmail());
        }
    }

    private void applyOrganizationAddressUpdates(Organization organization, OrganizationUpdateValues values) {
        if (values.address() != null) {
            organization.setAddress(values.address());
        }
        if (values.houseNumber() != null) {
            organization.setResidentialHouseNumber(values.houseNumber());
        }
        if (values.postalAddress() != null) {
            organization.setResidentialPostalAddress(values.postalAddress());
        }
        if (values.wardId() != null) {
            organization.setResidentialWard(resolveWard(values.wardId()));
        }
    }

    private void applyOrganizationBusinessUpdates(Organization organization, OrganizationUpdateValues values) {
        if (values.businessType() != null) {
            organization.setBusinessType(values.businessType());
        }
    }

    @SuppressWarnings("java:S2143")
    // legacy persistence boundary: Organization.registrationDate still uses java.util.Date
    private Date toDate(LocalDate localDate) {
        return localDate != null
         ? Date.from(localDate.atStartOfDay(ZoneId.systemDefault()).toInstant())
         : null;
    }

    private void validatePrimaryAccountForUpdate(AccountRequestDto primaryAccount, Long organizationId) {
        validateAccountNumberUniqueness(primaryAccount, organizationId);
    }

    private APIResponder<Object> validateCreateOrganizationConflicts(CreateOrganizationDto dto) {
        String organizationName = dto.resolveName();
        String registrationNumber = dto.resolveRegistrationNumber();
        String tinNumber = dto.resolveTinNumber();

        if (StringUtils.isNotBlank(organizationName)
         && organizationRepository.existsByNameIgnoreCase(organizationName)) {
            return APIResponder.error(HttpStatus.CONFLICT, "Organization already exists with name");
        }

        if (StringUtils.isNotBlank(registrationNumber)
         && organizationRepository.existsByRegistrationNumberIgnoreCase(registrationNumber)) {
            return APIResponder.error(HttpStatus.CONFLICT, "Organization already exists with registration number");
        }

        Optional<Customer> customerWithTin = findCustomerByTin(tinNumber);
        if (StringUtils.isNotBlank(tinNumber) && customerWithTin.isPresent()) {
            return buildCustomerTinConflictResponse(customerWithTin.orElseThrow());
        }

        if (StringUtils.isNotBlank(tinNumber)
         && identificationRepository.existsByOrganizationIdNumber(IdType.TIN, tinNumber)) {
            return APIResponder.error(HttpStatus.CONFLICT, ORGANIZATION_TIN_CONFLICT_MESSAGE);
        }

        return validateOrganizationIdentityConflicts(
         resolveOrganizationIdentifications(dto),
         null
        );
    }

    private APIResponder<Object> validateOrganizationIdentityConflicts(List<OrganizationIdentityValue> identities,
                                                                       Long excludeOrganizationId) {
        for (OrganizationIdentityValue identity : identities) {
            Organization matchedOrganization = findOrganizationByIdentification(identity.idType(), identity.idNumber());
            boolean isConflictingOrganization = matchedOrganization != null
             && (excludeOrganizationId == null || !excludeOrganizationId.equals(matchedOrganization.getId()));
            if (isConflictingOrganization) {
                return APIResponder.error(HttpStatus.CONFLICT, organizationIdentityConflictMessage(identity.idType()));
            }
        }

        return null;
    }

    private Optional<Customer> findCustomerByTin(String tinNumber) {
        return identificationRepository.findByCustomerIdNumber(tinNumber)
         .map(Identification::getCustomer)
         .filter(obj -> true);
    }

    private APIResponder<Object> buildCustomerTinConflictResponse(Customer customerWithTin) {
        return APIResponder.ok(
         CUSTOMER_TIN_CONFLICT_MESSAGE,
         customerService.buildCustomerOnboardingConflictResponse(customerWithTin.getId(), "ID")
        );
    }

    private String organizationIdentityConflictMessage(IdType idType) {
        return idType == IdType.TIN
         ? ORGANIZATION_TIN_CONFLICT_MESSAGE
         : "Organization already exists with identification";
    }

    private void persistOrganizationSupportData(Organization organization, CreateOrganizationDto dto, AccountRequestDto primaryAccount) {
        Long organizationId = organization.getId();

        List<Identification> existingIdentifications = identificationRepository.findByOrganizationId(organizationId);
        if (!existingIdentifications.isEmpty()) {
            identificationRepository.deleteAll(existingIdentifications);
            identificationRepository.flush();
        }
        resolveOrganizationIdentifications(dto).forEach(identity ->
         identificationRepository.save(Identification.builder()
          .organization(organization)
          .idType(identity.idType())
          .idNumber(identity.idNumber())
          .build()));

        List<Account> existingAccounts = accountRepository.findByOrganizationIdAndDeletedAtIsNull(organizationId);
        if (!existingAccounts.isEmpty()) {
            accountRepository.deleteAll(existingAccounts);
        }

        List<AccountRequestDto> accountsToPersist = dto.getAccounts();
        if (accountsToPersist == null || accountsToPersist.isEmpty()) {
            accountsToPersist = primaryAccount != null ? List.of(primaryAccount) : List.of();
        }

        accountsToPersist.stream()
         .filter(a -> a != null
          && a.getCurrency() != null
          && a.getAccountType() != null
          && StringUtils.isNotBlank(a.getAccountNumber()))
         .forEach(a -> accountRepository.save(a.toOrganizationAccount(organization)));
    }

    private void validateAccountNumberUniqueness(AccountRequestDto account) {
        if (account != null && StringUtils.isNotBlank(account.getAccountNumber())
         && accountRepository.existsActiveOrganizationAccountByAccountNumber(account.getAccountNumber())) {
            throw new InvalidArgumentException("Organization already exists with account number");
        }
    }

    private void validateAccountNumberUniqueness(AccountRequestDto account, Long excludeOrganizationId) {
        if (account != null && StringUtils.isNotBlank(account.getAccountNumber())
         && accountRepository.existsActiveOrganizationAccountByAccountNumberExcludingOrganizationId(account.getAccountNumber(), excludeOrganizationId)) {
            throw new InvalidArgumentException("Organization already exists with account number");
        }
    }

    private String generateOrganizationReference() {
        String year = String.format("%02d", Year.now(ZoneId.systemDefault()).getValue() % 100);
        Long nextValue = organizationReferenceCounterRepository.nextValueForYear(year);
        return String.format("ORG-%s-%04d", year, nextValue);
    }

    private OrganizationDetailsDto buildOrganizationDetails(Organization organization) {
        Long organizationId = organization.getId();
        long memberCount = organizationMemberRepository.countByOrganizationId(organizationId);
        List<OrganizationIdentificationDto> identifications = mapOrganizationIdentifications(organizationId);
        Ward ward = organization.getResidentialWard();
        com.nmb.bancassurance.customers.models.District district = ward != null ? ward.getDistrict() : null;
        com.nmb.bancassurance.customers.models.Region region = district != null ? district.getRegion() : null;
        return OrganizationDetailsDto.builder()
         .organization(restrictionResolver.withCoverEligibility(organization.toDTO(), organization))
         .memberCount(memberCount)
         .contactInfo(OrganizationDetailsDto.ContactInfoDto.builder()
          .primaryEmail(organization.getEmail())
          .primaryPhone(organization.getPhoneNumber())
          .build())
         .residentialAddress(OrganizationDetailsDto.ResidentialAddressDto.builder()
          .street(organization.getAddress())
          .houseNumber(organization.getResidentialHouseNumber())
          .postalAddress(organization.getResidentialPostalAddress())
          .ward(toLocationDto(ward != null ? ward.getId() : null, ward != null ? ward.getName() : null, null))
          .district(toLocationDto(district != null ? district.getId() : null, district != null ? district.getName() : null, district != null ? district.getTiraCode() : null))
          .region(toLocationDto(region != null ? region.getId() : null, region != null ? region.getName() : null, region != null ? region.getTiraCode() : null))
          .build())
         .contactPerson(OrganizationDetailsDto.ContactPersonDto.builder()
          .fullName(organization.getContactPersonFullName())
          .phone(organization.getContactPersonPhone())
          .email(organization.getContactPersonEmail())
          .build())
         .identifications(identifications)
         .accounts(accountRepository.findByOrganizationIdAndDeletedAtIsNull(organizationId).stream()
          .map(a -> OrganizationAccountDto.builder()
           .currency(a.getCurrencyType())
           .accountNumber(a.getAccountNumber())
           .bankName(a.getBankName())
           .accountClass(a.getAccountClass())
           .accountHolderName(a.getAccountHolderName())
           .accountType(a.getAccountType())
           .build())
          .toList())
         .build();
    }

    private List<OrganizationIdentificationDto> mapOrganizationIdentifications(Long organizationId) {
        return identificationRepository.findByOrganizationId(organizationId).stream()
         .map(i -> new OrganizationRawIdentification(i.getIdType(), normalizeIdentityValue(i.getIdNumber())))
         .filter(i -> i.idType() != null && StringUtils.isNotBlank(i.idNumber()))
         .filter(i -> isValidIdentification(i.idType(), i.idNumber()))
         .distinct()
         .sorted(Comparator.comparing((OrganizationRawIdentification i) -> i.idType() == IdType.TIN ? 0 : 1)
          .thenComparing(i -> i.idType().name())
          .thenComparing(OrganizationRawIdentification::idNumber))
         .limit(1)
         .map(i -> OrganizationIdentificationDto.builder()
          .idType(i.idType())
          .idNumber(i.idNumber())
          .build())
         .toList();
    }

    private List<OrganizationIdentityValue> resolveOrganizationIdentifications(CreateOrganizationDto dto) {
        Map<String, OrganizationIdentityValue> uniqueIdentities = new LinkedHashMap<>();

        if (dto.getIdentities() != null) {
            dto.getIdentities().stream()
             .filter(i -> i != null && i.getIdType() != null && StringUtils.isNotBlank(i.getIdNumber()))
             .forEach(i -> putIdentity(uniqueIdentities, i.getIdType(), i.getIdNumber()));
        }

        String tinNumber = dto.resolveTinNumber();
        if (StringUtils.isNotBlank(tinNumber)) {
            putIdentity(uniqueIdentities, IdType.TIN, tinNumber);
        }

        return new ArrayList<>(uniqueIdentities.values());
    }

    private void putIdentity(Map<String, OrganizationIdentityValue> uniqueIdentities, IdType idType, String idNumber) {
        String normalizedIdNumber = normalizeIdentityValue(idNumber);
        if (idType == null || normalizedIdNumber == null) {
            return;
        }

        uniqueIdentities.putIfAbsent(
         idType.name() + ":" + normalizedIdNumber,
         new OrganizationIdentityValue(idType, normalizedIdNumber)
        );
    }

    private String normalizeIdentityValue(String value) {
        String normalized = StringUtils.trimToNull(value);
        return normalized != null ? normalized.toUpperCase(Locale.ROOT) : null;
    }

    private boolean isValidIdentification(IdType idType, String idNumber) {
        return switch (idType) {
            case NATIONAL_ID -> idNumber.matches("\\d{20}");
            case TIN -> idNumber.matches(AppConstants.TIN_PATTERN);
            case VOTER_ID -> idNumber.matches("[A-Za-z0-9]{10,15}");
            case PASSPORT -> idNumber.matches("[A-Z]{2,5}\\d{5,10}");
            case DRIVERS_LICENSE -> idNumber.matches("[A-Za-z0-9]{8,12}");
            default -> idNumber.matches("[A-Za-z0-9]{1,25}");
        };
    }

    private Ward resolveWard(Long wardId) {
        if (wardId == null) {
            return null;
        }
        return wardRepository.findById(wardId)
         .orElseThrow(() -> new InvalidArgumentException("Ward not found with ID: " + wardId));
    }

    private Nationality resolveNationality(Long nationalityId) {
        if (nationalityId == null) {
            return null;
        }
        return nationalityRepository.findById(nationalityId)
         .orElseThrow(() -> new InvalidArgumentException("Country of registration not found with ID: " + nationalityId));
    }

    private OrganizationDetailsDto.LocationDto toLocationDto(Long id, String name, String tiraCode) {
        if (id == null || name == null) {
            return null;
        }
        return OrganizationDetailsDto.LocationDto.builder()
         .id(id)
         .name(name)
         .tiraCode(tiraCode)
         .build();
    }

    private List<CreateGroupMemberDto> readMembersFromExcel(Sheet sheet) {
        List<CreateGroupMemberDto> members = new ArrayList<>();
        int lastRow = sheet.getLastRowNum();

        for (int i = 1; i <= lastRow; i++) {
            Row row = sheet.getRow(i);
            if (row != null) {
                String firstName = getCellString(row, 0);
                String middleName = getCellString(row, 1);
                String lastName = getCellString(row, 2);
                String genderStr = getCellString(row, 3);
                String idTypeStr = getCellString(row, 4);
                String idNumber = getCellString(row, 5);
                String dobStr = getCellString(row, 6);
                String phone = getCellString(row, 7);
                String email = getCellString(row, 8);

                firstName = StringUtils.trimToNull(firstName);
                middleName = StringUtils.trimToNull(middleName);
                lastName = StringUtils.trimToNull(lastName);
                if (StringUtils.isNotBlank(firstName) && StringUtils.isNotBlank(lastName)) {
                    CreateGroupMemberDto memberDto = CreateGroupMemberDto.builder()
                     .firstName(firstName)
                     .middleName(middleName)
                     .lastName(lastName)
                     .gender(Gender.fromString(StringUtils.upperCase(StringUtils.trimToEmpty(genderStr))))
                     .idType(IdType.fromString(StringUtils.upperCase(StringUtils.trimToEmpty(idTypeStr))))
                     .idNumber(sanitiseIdNumber(idNumber))
                     .dateOfBirth(parseDateSilently(dobStr))
                     .phoneNumber(StringUtils.trimToNull(phone))
                     .email(StringUtils.trimToNull(email))
                     .build();

                    validateBulkRow(memberDto);
                    members.add(memberDto);
                }
            }
        }
        return members;
    }

    // Member onboarding never rejects outright: it always resolves to reuse-existing or create-new.
    // - phone + ID both match the same customer -> reuse as-is (findExistingMember)
    // - only one of phone/ID matches an existing customer -> reuse that customer and attach the
    //   other, newly-submitted identifier to their profile (attachIdentification/attachPhoneNumber)
    // - phone matches customer A but ID matches a different customer B -> still rejected
    //   (findExistingMember throws): this is a genuine two-different-people conflict, not a
    //   duplicate, and silently picking a side would risk merging distinct customers.
    private Customer getOrCreateMember(CreateGroupMemberDto memberDto, Customer.Actor actor) {
        Optional<Customer> exactCustomer = findExistingMember(memberDto.getPhoneNumber(), memberDto.getIdNumber());
        if (exactCustomer.isPresent()) {
            return exactCustomer.get();
        }

        Optional<Customer> phoneCustomer = findCustomerByPhone(memberDto.getPhoneNumber());
        if (phoneCustomer.isPresent()) {
            Customer customer = phoneCustomer.get();
            return restrictionResolver.isEligibleForCover(customer) ? attachIdentification(customer, memberDto) : customer;
        }

        Optional<Customer> idCustomer = findCustomerByIdentification(memberDto.getIdNumber());
        if (idCustomer.isPresent()) {
            Customer customer = idCustomer.get();
            return restrictionResolver.isEligibleForCover(customer) ? attachPhoneNumber(customer, memberDto) : customer;
        }

        return saveMember(memberDto, actor);
    }

    private Customer attachIdentification(Customer customer, CreateGroupMemberDto memberDto) {
        if (StringUtils.isNotBlank(memberDto.getIdNumber())) {
            identificationRepository.save(memberDto.toIdentificationModel(customer));
        }
        return customer;
    }

    private Customer attachPhoneNumber(Customer customer, CreateGroupMemberDto memberDto) {
        if (StringUtils.isNotBlank(memberDto.getPhoneNumber())) {
            boolean hasPrimaryPhone = phoneNumberRepository
             .findPrimaryPhoneByCustomerId(customer.getId(), PhoneType.PRIMARY)
             .isPresent();

            PhoneNumber phoneNumber = PhoneNumber.builder()
             .customer(customer)
             .number(memberDto.getPhoneNumber())
             .phoneType(hasPrimaryPhone ? PhoneType.SECONDARY : PhoneType.PRIMARY)
             .build();
            phoneNumberRepository.save(phoneNumber);
        }
        return customer;
    }

    private Optional<Customer> findExistingMember(String phoneNumber, String idNumber) {
        Customer phoneCustomer = findCustomerByPhone(phoneNumber).orElse(null);
        Customer idCustomer = findCustomerByIdentification(idNumber).orElse(null);

        if (phoneCustomer != null && idCustomer != null
         && !phoneCustomer.getId().equals(idCustomer.getId())) {
            throw new InvalidArgumentException(
             "Phone number %s already belongs to %s, while ID number %s belongs to %s. Please correct the member details so both identify the same person."
              .formatted(phoneNumber, phoneCustomer.getFullName(), idNumber, idCustomer.getFullName()));
        }

        if (phoneCustomer != null && idCustomer != null) {
            return Optional.of(phoneCustomer);
        }

        return Optional.empty();
    }

    private Optional<Customer> findCustomerByPhone(String phoneNumber) {
        return StringUtils.isBlank(phoneNumber)
         ? Optional.empty()
         : phoneNumberRepository.findCustomerByNumber(phoneNumber);
    }

    private Optional<Customer> findCustomerByIdentification(String idNumber) {
        return StringUtils.isBlank(idNumber)
         ? Optional.empty()
         : identificationRepository.findCustomerByIdNumber(idNumber);
    }

    private UploadMemberOutcome buildUploadMember(CreateGroupMemberDto row,
                                                  Organization organization,
                                                  UploadMemberContext context,
                                                  Set<Long> queuedCustomerIds) {
        try {
            Customer customer = getOrCreateMember(row, context.actor());
            String rowIdentifier = resolveRowIdentifier(row);

            if (!restrictionResolver.isEligibleForCover(customer)) {
                return UploadMemberOutcome.excludedByRestriction(rowIdentifier);
            }

            if (organizationMemberRepository.existsByOrganizationIdAndCustomerId(organization.getId(), customer.getId())
             || queuedCustomerIds.contains(customer.getId())) {
                return UploadMemberOutcome.skipped(rowIdentifier);
            }

            return UploadMemberOutcome.included(OrganizationMember.builder()
             .organization(organization)
             .customer(customer)
             .role(com.nmb.bancassurance.customers.enumeration.OrganizationRole.STAFF)
             .addedBy(context.addedBy())
             .build());
        } catch (RuntimeException e) {
            log.warn("Skipped organization member upload row [{}]: {}", resolveRowIdentifier(row), e.getMessage());
            return UploadMemberOutcome.skipped(resolveRowIdentifier(row));
        }
    }

    private Customer saveMember(CreateGroupMemberDto dto, Customer.Actor actor) {
        Customer customer = dto.toMemberModel();
        customer.setCreatedBy(actor);
        customer.setUsername(generateMemberUsername(dto.getFirstName(), dto.getLastName()));
        customerRepository.save(customer);

        Identification identification = dto.toIdentificationModel(customer);
        String idNumber = StringUtils.trimToNull(identification.getIdNumber());
        if (idNumber == null || identificationRepository.findByCustomerIdNumber(idNumber).isEmpty()) {
            identificationRepository.save(identification);
        }

        if (StringUtils.isNotBlank(dto.getPhoneNumber())) {
            PhoneNumber phoneNumber = dto.toPhoneNumberModel(customer);
            phoneNumberRepository.save(phoneNumber);
        }
        return customer;
    }

    private String sanitiseIdNumber(String raw) {
        if (raw == null) {
            return null;
        }
        String sanitised = raw.replaceAll("[\\s_\\-]", "");
        return sanitised.isEmpty() ? null : sanitised;
    }

    private String resolveRowIdentifier(CreateGroupMemberDto row) {
        if (StringUtils.isNotBlank(row.getIdNumber())) {
            return row.getIdNumber();
        }
        if (StringUtils.isNotBlank(row.getPhoneNumber())) {
            return row.getPhoneNumber();
        }
        return row.getFullName();
    }

    private void validateBulkRow(CreateGroupMemberDto memberDto) {
        Validator validator = Validation.buildDefaultValidatorFactory().getValidator();
        Set<ConstraintViolation<CreateGroupMemberDto>> violations = validator.validate(memberDto);
        if (!violations.isEmpty()) {
            String errorMessage = violations.iterator().next().getMessage();
            throw new InvalidArgumentException(errorMessage + " For member: " + memberDto.getFullName());
        }
    }

    private void validateExcelFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new InvalidArgumentException("File must not be empty");
        }
        if (file.getContentType() == null || !AppConstants.EXCEL_MEDIA_TYPE.equals(file.getContentType())) {
            throw new InvalidArgumentException("Invalid file type. Expected Excel (.xlsx) file");
        }
    }

    private String getCellString(Row row, int colIndex) {
        Cell cell = row.getCell(colIndex, Row.MissingCellPolicy.RETURN_BLANK_AS_NULL);
        if (cell == null) return null;
        return switch (cell.getCellType()) {
            case STRING -> cell.getStringCellValue().trim();
            case NUMERIC -> String.valueOf((long) cell.getNumericCellValue());
            case BOOLEAN -> String.valueOf(cell.getBooleanCellValue());
            default -> null;
        };
    }

    private LocalDate parseDateSilently(String dateStr) {
        if (StringUtils.isBlank(dateStr)) return null;
        for (String fmt : List.of("yyyy-MM-dd", "dd/MM/yyyy", "dd-MM-yyyy")) {
            try {
                return LocalDate.parse(dateStr.trim(), DateTimeFormatter.ofPattern(fmt));
            } catch (DateTimeParseException ignored) {
                // Try the next supported date format.
            }
        }
        return null;
    }

    private String generateMemberUsername(String firstName, String lastName) {
        return (firstName + "." + lastName + System.nanoTime()).trim().toLowerCase();
    }

    private byte[] workbookToByteArray(Workbook workbook) throws IOException {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            workbook.write(out);
            workbook.close();
            return out.toByteArray();
        }
    }

    private Customer.Actor buildCreatedBy(PrincipalUser principalUser) {
        return Customer.Actor.builder()
         .fullName(principalUser != null ? principalUser.getName() : null)
         .username(principalUser != null ? principalUser.getUsername() : null)
         .businessUnitName(principalUser != null ? principalUser.getBusinessUnitName() : null)
         .build();
    }

    private String resolveMemberSearchQuery(PaginatedData.Request paginatedRequest, HttpServletRequest request) {
        String query = StringUtils.trimToNull(paginatedRequest.getQ());
        if (query != null) {
            return inferMemberSearchQuery(query);
        }
        for (String key : List.of("q", "query", "search", "keyword")) {
            String value = StringUtils.trimToNull(request.getParameter(key));
            if (value != null) {
                return inferMemberSearchQuery(value);
            }
        }
        return "";
    }

    private String inferMemberSearchQuery(String rawQuery) {
        String query = StringUtils.trimToNull(rawQuery);
        if (query == null) {
            return "";
        }
        if (PHONE_SEARCH_PATTERN.matcher(query).matches()) {
            return extractDigitsOnly(query);
        }
        if (!query.contains(" ") && ACCOUNT_SEARCH_PATTERN.matcher(query).matches() && containsDigit(query)) {
            return normalizeAccountValue(query);
        }
        return normalizeNameValue(query);
    }

    private String extractDigitsOnly(String input) {
        if (input == null || input.isEmpty()) return "";
        return input.trim().replaceAll("\\D", "");
    }

    private boolean containsDigit(String value) {
        if (value == null) return false;
        for (int i = 0; i < value.length(); i++) {
            if (Character.isDigit(value.charAt(i))) return true;
        }
        return false;
    }

    private String normalizeAccountValue(String account) {
        if (account == null) return "";
        return account.trim().replaceAll("\\s+", "").replaceAll("[-_]", "");
    }

    private String normalizeNameValue(String name) {
        if (name == null) return "";
        return name.trim().replaceAll("\\s+", " ").replace(" ", "%");
    }

    private record MemberAdditionOutcome(List<OrganizationMember> saved,
                                         int duplicateCount,
                                         int restrictedCount,
                                         Map<Long, CustomerStatus> memberStatuses) {
    }

    private record UploadMemberContext(Customer.Actor actor, String addedBy) {
    }

    private record UploadMemberOutcome(Optional<OrganizationMember> member,
                                       boolean restricted,
                                       Optional<String> identifier) {
        private static UploadMemberOutcome included(OrganizationMember member) {
            return new UploadMemberOutcome(
             Optional.of(member),
             false,
             Optional.empty()
            );
        }

        private static UploadMemberOutcome excludedByRestriction(String identifier) {
            return new UploadMemberOutcome(
             Optional.empty(),
             true,
             Optional.ofNullable(identifier)
            );
        }

        private static UploadMemberOutcome skipped(String identifier) {
            return new UploadMemberOutcome(
             Optional.empty(),
             false,
             Optional.ofNullable(identifier)
            );
        }
    }

    private record OrganizationIdentityValue(IdType idType, String idNumber) {
    }

    private record OrganizationRawIdentification(IdType idType, String idNumber) {
    }

    private record OrganizationIdentificationMatch(Organization organization, String matchedBy) {
    }

    private record OrganizationUpdateValues(String organizationName,
                                            String registrationNumber,
                                            String phoneNumber,
                                            String email,
                                            String address,
                                            String houseNumber,
                                            String postalAddress,
                                            Long wardId,
                                            String businessType,
                                            String contactPersonFullName,
                                            String contactPersonPhone,
                                            String contactPersonEmail,
                                            LocalDate registrationDate,
                                            Long countryOfRegistrationId,
                                            String vrnNumber,
                                            String tinNumber,
                                            AccountRequestDto primaryAccount) {
        private static OrganizationUpdateValues from(CreateOrganizationDto dto) {
            return new OrganizationUpdateValues(
             dto.resolveName(),
             dto.resolveRegistrationNumber(),
             dto.resolvePhoneNumber(),
             dto.resolveEmail(),
             dto.resolveAddress(),
             dto.resolveHouseNumber(),
             dto.resolvePostalAddress(),
             dto.resolveWardId(),
             dto.resolveBusinessType(),
             dto.resolveContactPersonFullName(),
             dto.resolveContactPersonPhone(),
             dto.resolveContactPersonEmail(),
             dto.resolveRegistrationDate(),
             dto.resolveCountryOfRegistrationId(),
             dto.resolveVrnNumber(),
             dto.resolveTinNumber(),
             dto.resolveAccount()
            );
        }
    }

}
