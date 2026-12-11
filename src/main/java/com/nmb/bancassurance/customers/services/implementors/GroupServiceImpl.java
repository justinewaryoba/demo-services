package com.nmb.bancassurance.customers.services.implementors;

import com.nmb.bancassurance.customers.components.CustomerRestrictionResolver;
import com.nmb.bancassurance.customers.components.GroupBaseComponent;
import com.nmb.bancassurance.customers.components.MediaServiceClient;
import com.nmb.bancassurance.customers.components.NmbAccountDetailsService;
import com.nmb.bancassurance.customers.constants.GroupTemplateHeader;
import com.nmb.bancassurance.customers.dtos.AccountDto;
import com.nmb.bancassurance.customers.dtos.GroupDto;
import com.nmb.bancassurance.customers.dtos.GroupMemberDto;
import com.nmb.bancassurance.customers.dtos.request.*;
import com.nmb.bancassurance.customers.dtos.response.*;
import com.nmb.bancassurance.customers.enumeration.*;
import com.nmb.bancassurance.customers.events.dto.SendInAppEvent;
import com.nmb.bancassurance.customers.exceptions.InterServiceException;
import com.nmb.bancassurance.customers.exceptions.InvalidArgumentException;
import com.nmb.bancassurance.customers.exceptions.ResourceNotFoundException;
import com.nmb.bancassurance.customers.models.*;
import com.nmb.bancassurance.customers.repository.*;
import com.nmb.bancassurance.customers.repository.projections.CustomerGroupNameProjection;
import com.nmb.bancassurance.customers.services.GroupService;
import com.nmb.bancassurance.customers.services.GroupLifeOnboardingService;
import com.nmb.bancassurance.customers.utils.GroupColumnResolver;
import com.nmb.bancassurance.customers.utils.StatsPeriods;
import com.nmb.bancassurance.customers.utils.WebUtils;
import com.nmb.bancassurance.securitylibrary.dtos.PrincipalUser;
import com.nmb.bancassurance.securitylibrary.utilities.AccessControlUtils;
import com.nmb.bancassurance.shared.dtos.APIResponder;
import com.nmb.bancassurance.shared.dtos.PaginatedData;
import com.nmb.bancassurance.shared.services.implementors.BaseServiceImplementor;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Year;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static com.nmb.bancassurance.customers.constants.AppConstants.EXCEL_MEDIA_TYPE;

@Slf4j
@Service
public class GroupServiceImpl extends BaseServiceImplementor implements GroupService, GroupLifeOnboardingService {
    private static final String GROUP_ACCOUNT_EXISTS_WITH_NUMBER = "Group already exists with account number";
    private static final String GROUP_ACCOUNT_NOT_FOUND_WITH_ID = "Group account not found with ID: ";
    private static final String METADATA_GROUP_ID = "groupId";
    private static final String METADATA_INVALID_MEMBERS_DOCUMENT_URL = "invalidMembersDocumentUrl";
    private static final String METADATA_MEMBERS_IN_OTHER_GROUPS = "membersInOtherGroups";
    private static final String RESTRICTED_MEMBER_EXCLUDED = "This customer is not eligible for cover (blacklisted, has a pending blacklist or whitelist request, is deceased, or has a pending deceased mark-reversal request) and cannot be added to a group cover.";
    private static final String RESTRICTED_GROUP_EXCLUDED =
     "This group is not eligible for cover and cannot be used for a group-life quotation.";

    private final GroupRepository groupRepository;
    private final CustomerRestrictionResolver restrictionResolver;
    private final AccountRepository accountRepository;
    private final BranchRepository branchRepository;
    private final DistrictRepository districtRepository;
    private final WardRepository wardRepository;
    private final CustomerRepository customerRepository;
    private final GroupMemberRepository groupMemberRepository;
    private final PhoneNumberRepository phoneNumberRepository;
    private final IdentificationRepository identificationRepository;
    private final GroupReferenceCounterRepository groupReferenceCounterRepository;

    private final ApplicationEventPublisher eventPublisher;
    private final MediaServiceClient mediaServiceClient;
    private final NmbAccountDetailsService nmbAccountDetailsService;
    private final Executor groupUploadExecutor;
    private final Validator validator;

    public GroupServiceImpl(
     GroupBaseComponent groupBaseComponent,
     @Qualifier("groupUploadExecutor") Executor groupUploadExecutor,
     Validator validator
    ) {
        super(groupBaseComponent.getBaseServiceComponent());
        this.restrictionResolver = groupBaseComponent.getRestrictionResolver();
        this.groupUploadExecutor = groupUploadExecutor;
        this.validator = validator;
        this.eventPublisher = groupBaseComponent.getEventPublisher();
        this.nmbAccountDetailsService = groupBaseComponent.getNmbAccountDetailsService();
        this.groupRepository = groupBaseComponent.getGroupRepository();
        this.accountRepository = groupBaseComponent.getAccountRepository();
        this.branchRepository = groupBaseComponent.getBranchRepository();
        this.mediaServiceClient = groupBaseComponent.getMediaServiceClient();
        this.districtRepository = groupBaseComponent.getDistrictRepository();
        this.wardRepository = groupBaseComponent.getWardRepository();
        this.customerRepository = groupBaseComponent.getCustomerRepository();
        this.groupMemberRepository = groupBaseComponent.getGroupMemberRepository();
        this.phoneNumberRepository = groupBaseComponent.getPhoneNumberRepository();
        this.identificationRepository = groupBaseComponent.getIdentificationRepository();
        this.groupReferenceCounterRepository = groupBaseComponent.getGroupReferenceCounterRepository();
    }

    private static String sanitisePhone(String raw) {
        if (raw == null) return null;
        String digits = raw.replaceAll("\\D", "");
        return digits.isEmpty() ? null : digits;
    }

    private static String normalizePhone(String sanitised) {
        if (sanitised == null) return null;
        if (sanitised.startsWith("0") && sanitised.length() == 10) {
            return "255" + sanitised.substring(1);
        }
        return sanitised;
    }

    private static String sanitiseIdNumber(String raw) {
        if (raw == null) return null;
        return raw.replaceAll("[\\s_\\-]", "");
    }

    @Override
    public APIResponder.Paginated<GroupDto> fetchGroups(HttpServletRequest httpServletRequest) {
        return paginatedAPIResponse(() -> {
            PaginatedData.Request request = PaginatedData.Request.fromServlet(httpServletRequest);
            String query = StringUtils.defaultIfBlank(request.getQ(), null);
            LocalDateTime addedPeriodStart = StatsPeriods.resolveAddedPeriodStart(httpServletRequest.getParameter("addedPeriod"));
            Page<Group> groupPage = findGroups(query, addedPeriodStart, GroupStatus.fromString(request.getStatus()), request.toPageable());
            Map<Long, CustomerStatus> groupRestrictions = restrictionResolver.restrictionsByGroupId(groupPage.getContent());
            PaginatedData<GroupDto> paginatedData = request.toPaginatedData(groupPage,
             group -> restrictionResolver.withCoverEligibility(group.toDTO(), groupRestrictions.get(group.getId())));
            return APIResponder.ok("Groups retrieved successfully", paginatedData);
        });
    }

    private Page<Group> findGroups(String query, LocalDateTime addedPeriodStart, GroupStatus status, Pageable pageable) {
        if (status == null) {
            return groupRepository.findAllByQuery(query, addedPeriodStart, pageable);
        }

        CustomerStatus blacklistStatus = CustomerStatus.fromString(status.name());
        if (blacklistStatus != null && blacklistStatus.isCoverRestriction()) {
            return groupRepository.findAllByQueryAndBlacklistState(query, addedPeriodStart, BlacklistCustomerType.GROUP.typeGroup(),
             BlacklistRequestType.blacklistStates(List.of(blacklistStatus)), pageable);
        }

        return groupRepository.findAllByQueryAndStatus(query, addedPeriodStart, status,
         BlacklistCustomerType.GROUP.typeGroup(), BlacklistRequestType.allBlacklistStates(), pageable);
    }

    @Override
    public APIResponder<GroupDto> fetchGroupById(Long groupId) {
        return handledAPIResponse(() -> {
            Group group = findGroupByIdOrThrow(groupId);
            GroupDto groupDto = restrictionResolver.withCoverEligibility(group.toDTO(), group);
            groupDto.setAccount(resolveGroupAccount(group.getId()));
            return APIResponder.ok("Group retrieved successfully", groupDto);
        });
    }

    @Override
    @Transactional
    public APIResponder<GroupDto> createGroup(CreateGroupDto createGroupDto) {
        return handledAPIResponse(() -> {
            String branchCode = createGroupDto.getBranchCode();
            PrincipalUser createdBy = AccessControlUtils.getCurrentUser();

            List<CreateGroupCreationMemberDto> members = createGroupDto.getMembers();
            Group group = createGroupDto.toGroup();
            AccountRequestDto accountRequest = createGroupDto.toAccount();
            validateGroupAccount(accountRequest);

            APIResponder<GroupDto> conflictResponse = validateGroupNameUniqueness(createGroupDto, group);
            if (conflictResponse != null) {
                return conflictResponse;
            }

            if (branchCode != null) {
                Optional<Branch> optionalBranch = branchRepository.findBranchByCode(branchCode);
                optionalBranch.ifPresent(branch -> {
                    group.setBranchCode(branch.getCode());
                    group.setBranchName(branch.getName());
                });
            }

            if (createGroupDto.getDistrictId() != null) {
                districtRepository.findById(createGroupDto.getDistrictId()).ifPresent(group::setDistrict);
            }

            applyGroupWardUpdate(group, createGroupDto.getWardId());

            group.setStatus(GroupStatus.ACTIVE);
            group.setReference(generateGroupReference());
            group.setCreatedBy(AccessControlUtils.getCurrentUsername());
            group.setMemberCount(0L);

            Group savedGroup = groupRepository.saveAndFlush(group);
            AccountDto accountDto = createGroupAccount(savedGroup, accountRequest);

            if (!CollectionUtils.isEmpty(members)) {
                processGroupMembers(members, savedGroup, getCreatedBy(createdBy));
            }

            GroupDto groupDto = restrictionResolver.withCoverEligibility(savedGroup.toDTO(), savedGroup);
            groupDto.setAccount(accountDto);
            return APIResponder.ok("Group created successfully", groupDto);
        });
    }

    @Override
    @Transactional
    public APIResponder<BulkMemberUploadResultDto> addGroupMembers(Long groupId, List<CreateGroupMemberDto> dto) {
        return handledAPIResponse(() -> {
            Group group = findGroupByIdOrThrow(groupId);
            PrincipalUser principalUser = AccessControlUtils.getCurrentUser();
            Customer.Actor actor = getCreatedBy(principalUser);

            if (CollectionUtils.isEmpty(dto)) {
                throw new InvalidArgumentException("Group members cannot be empty");
            }

            List<Customer> customers = resolveGroupMembers(dto, actor);

            List<GroupMember> newMembers = new ArrayList<>();
            int skippedCount = 0;
            int restrictedCount = 0;
            Map<Long, CustomerStatus> memberStatuses =
             restrictionResolver.customerMemberStatusesByCustomerId(customers);

            for (Customer c : customers) {
                if (!restrictionResolver.isEligibleForCover(memberStatuses, c)) {
                    restrictedCount++;
                } else if (groupMemberRepository.existsByGroupIdAndCustomerId(group.getId(), c.getId())) {
                    skippedCount++;
                } else {
                    newMembers.add(GroupMember.builder()
                     .group(group)
                     .customer(c)
                     .addedBy(group.getCreatedBy())
                     .role(GroupMemberRole.MEMBER)
                     .build());
                }
            }

            if (dto.size() == 1 && restrictedCount > 0) {
                throw new InvalidArgumentException(RESTRICTED_MEMBER_EXCLUDED);
            }

            if (dto.size() == 1 && skippedCount > 0) {
                throw new InvalidArgumentException("Member already exists in this group");
            }

            groupMemberRepository.saveAll(newMembers);
            group.setMemberCount(groupMemberRepository.countByGroupId(group.getId()));
            groupRepository.save(group);

            List<Long> requestCustomerIds = customers.stream()
             .map(Customer::getId)
             .filter(Objects::nonNull)
             .distinct()
             .toList();

            List<MemberGroupsDto> membersInOtherGroups = resolveMembersInOtherGroups(requestCustomerIds, group.getId());

            BulkMemberUploadResultDto resultDto = BulkMemberUploadResultDto.builder()
             .totalRows(dto.size())
             .successCount(newMembers.size())
             .reusedCount(skippedCount)
             .restrictedCount(restrictedCount)
             .memberIds(newMembers.stream()
              .map(GroupMember::getCustomer)
              .filter(Objects::nonNull)
              .map(Customer::getId)
              .toList())
             .membersInOtherGroups(membersInOtherGroups)
             .build();

            return APIResponder.ok("Members added successfully", resultDto);
        });
    }

    @Override
    @Transactional
    public APIResponder<GroupLifeOnboardingResponse> onboard(GroupLifeOnboardingRequest request) {
        Group group = findOrCreateOnboardingGroup(request.getGroup().toCreateGroupDto());
        Customer.Actor actor = getCreatedBy(AccessControlUtils.getCurrentUser());
        List<GroupLifeOnboardingResponse.Person> people = new ArrayList<>();
        Set<Long> customerIds = new HashSet<>();

        for (GroupLifeOnboardingRequest.Person person : request.getPeople()) {
            Customer customer = getOrCreateMember(person.getCustomer(), actor);
            if (!customerIds.add(customer.getId())) {
                throw new InvalidArgumentException(
                 "Each group-life onboarding person must resolve to a different customer");
            }
            if (!restrictionResolver.isEligibleForCover(customer)) {
                throw new InvalidArgumentException(RESTRICTED_MEMBER_EXCLUDED);
            }

            GroupMember membership = upsertOnboardingMembership(group, customer, person.getRole());
            people.add(GroupLifeOnboardingResponse.Person.builder()
             .reference(person.getReference())
             .customerId(customer.getId())
             .role(membership.getRole())
             .build());
        }

        group.setMemberCount(groupMemberRepository.countByGroupId(group.getId()));
        groupRepository.save(group);

        return APIResponder.ok(
         "Group-life customers onboarded successfully",
         GroupLifeOnboardingResponse.builder()
          .groupId(group.getId())
          .people(people)
          .build());
    }

    private Group findOrCreateOnboardingGroup(CreateGroupDto request) {
        String groupName = request.getName().trim();
        Group group = groupRepository.findFirstByNameIgnoreCaseAndDeletedAtIsNull(groupName)
         .orElseGet(() -> createOnboardingGroup(request, groupName));
        validateOnboardingGroupEligibility(group);
        return group;
    }

    private void validateOnboardingGroupEligibility(Group group) {
        CustomerStatus restriction = restrictionResolver.restrictionOf(group).orElse(null);
        if (!GroupStatus.ACTIVE.equals(group.getStatus())
         || (restriction != null && !restrictionResolver.isEligibleForCover(restriction))) {
            throw new InvalidArgumentException(RESTRICTED_GROUP_EXCLUDED);
        }
    }

    private Group createOnboardingGroup(CreateGroupDto request, String groupName) {
        Group group = request.toGroup();
        group.setName(groupName);

        if (request.getBranchCode() != null) {
            branchRepository.findBranchByCode(request.getBranchCode()).ifPresent(branch -> {
                group.setBranchCode(branch.getCode());
                group.setBranchName(branch.getName());
            });
        }

        District district = districtRepository.findById(request.getDistrictId())
         .orElseThrow(() -> new ResourceNotFoundException(
          "District not found with ID: " + request.getDistrictId()));
        group.setDistrict(district);
        group.setStatus(GroupStatus.ACTIVE);
        group.setReference(generateGroupReference());
        group.setCreatedBy(AccessControlUtils.getCurrentUsername());
        group.setMemberCount(0L);
        return groupRepository.saveAndFlush(group);
    }

    private GroupMember upsertOnboardingMembership(
     Group group, Customer customer, GroupMemberRole requestedRole
    ) {
        if (GroupMemberRole.CHAIRPERSON.equals(requestedRole)) {
            groupMemberRepository.findByGroupIdAndRole(group.getId(), GroupMemberRole.CHAIRPERSON)
             .filter(existing -> !existing.getCustomer().getId().equals(customer.getId()))
             .ifPresent(existingChair -> {
                 existingChair.setRole(GroupMemberRole.MEMBER);
                 groupMemberRepository.save(existingChair);
             });
        }

        GroupMember membership = groupMemberRepository.findByGroupIdAndCustomerId(group.getId(), customer.getId())
         .orElseGet(() -> GroupMember.builder()
          .group(group)
          .customer(customer)
          .addedBy(group.getCreatedBy())
          .build());
        membership.setRole(requestedRole);
        return groupMemberRepository.save(membership);
    }

    private List<Customer> resolveGroupMembers(List<CreateGroupMemberDto> members, Customer.Actor actor) {
        return members.stream()
         .filter(this::hasMemberNames)
         .map(member -> getOrCreateMember(member, actor))
         .toList();
    }

    private boolean hasMemberNames(CreateGroupMemberDto member) {
        return StringUtils.isNotBlank(StringUtils.trimToNull(member.getFirstName()))
         && StringUtils.isNotBlank(StringUtils.trimToNull(member.getLastName()));
    }

    @Override
    @Transactional(readOnly = true)
    public APIResponder<CheckMemberResponseDto> checkGroupMember(Long groupId, CheckMemberRequestDto request) {
        return handledAPIResponse(() -> {
            Group group = findGroupByIdOrThrow(groupId);

            String normalizedPhone = sanitisePhone(request.getPhoneNumber());
            String normalizedIdNumber = StringUtils.trimToNull(request.getIdNumber());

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
             : null;

            MemberMatchDto phoneMember = phoneCustomer == null ? null : toMemberMatch(phoneCustomer, group.getId());
            MemberMatchDto idMember = (idCustomer == null || Boolean.TRUE.equals(isSamePerson))
             ? null
             : toMemberMatch(idCustomer, group.getId());

            CheckMemberResponseDto resultDto = CheckMemberResponseDto.builder()
             .phoneMatch(phoneCustomer != null)
             .idMatch(idCustomer != null)
             .isSamePerson(isSamePerson)
             .phoneMember(phoneMember)
             .idMember(idMember)
             .build();

            return APIResponder.ok("Member check completed successfully", resultDto);
        });
    }

    private MemberMatchDto toMemberMatch(Customer customer, Long groupId) {
        PhoneNumber primaryPhone = phoneNumberRepository
         .findPrimaryPhoneByCustomerId(customer.getId(), PhoneType.PRIMARY)
         .orElse(null);
        Identification identification = identificationRepository
         .findByCustomerId(customer.getId())
         .stream()
         .findFirst()
         .orElse(null);

        return MemberMatchDto.builder()
         .fullName(customer.getFullName())
         .phoneNumber(primaryPhone != null ? primaryPhone.getNumber() : null)
         .idType(identification != null ? identification.getIdType() : null)
         .idNumber(identification != null ? identification.getIdNumber() : null)
         .alreadyInGroup(groupMemberRepository.existsByGroupIdAndCustomerId(groupId, customer.getId()))
         .build();
    }

    private Customer.Actor getCreatedBy(PrincipalUser principalUser) {
        if (principalUser == null) return null;

        return Customer.Actor.builder()
         .businessUnitName(principalUser.getBusinessUnitName())
         .fullName(principalUser.getName())
         .username(principalUser.getUsername())
         .build();
    }

    @Override
    @Transactional
    public APIResponder<GroupDto> removeGroupMember(Long groupId, Long customerId) {
        return handledAPIResponse(() -> {
            Group group = findGroupByIdOrThrow(groupId);

            GroupMember groupMember = groupMemberRepository.findByGroupIdAndCustomerId(groupId, customerId)
             .orElseThrow(() -> new ResourceNotFoundException(
              "Customer with ID " + customerId + " is not a member of this group"));

            if (GroupMemberRole.CHAIRPERSON.equals(groupMember.getRole())
             && groupMemberRepository.countByGroupId(groupId) > 1) {
                throw new InvalidArgumentException("Cannot remove chairperson before assigning another chairperson");
            }
            groupMemberRepository.delete(groupMember);
            group.setMemberCount(groupMemberRepository.countByGroupId(groupId));
            groupRepository.save(group);

            GroupDto groupDto = restrictionResolver.withCoverEligibility(group.toDTO(), group);
            groupDto.setAccount(resolveGroupAccount(group.getId()));
            return APIResponder.ok("Member removed successfully", groupDto);
        });
    }

    @Override
    @Transactional(readOnly = true)
    public APIResponder.Paginated<GroupMemberDto> getGroupMembers(Long groupId, HttpServletRequest httpServletRequest) {
        return paginatedAPIResponse(() -> {
            findGroupByIdOrThrow(groupId);

            PaginatedData.Request request = PaginatedData.Request.fromServlet(httpServletRequest);
            String query = StringUtils.defaultIfBlank(request.getQ(), "");

            Page<GroupMember> memberPage = groupMemberRepository.findGroupMembers(groupId, query, request.toPageable());
            List<Customer> memberCustomers = memberPage.getContent().stream()
             .map(GroupMember::getCustomer).filter(Objects::nonNull).toList();
            Map<Long, CustomerStatus> memberStatuses = restrictionResolver.customerMemberStatusesByCustomerId(memberCustomers);
            PaginatedData<GroupMemberDto> paginatedData = request.toPaginatedData(memberPage,
             member -> GroupMemberDto.from(
              member,
              restrictionResolver.customerStatusNameFrom(memberStatuses, member.getCustomer()),
              restrictionResolver.isEligibleForCover(memberStatuses, member.getCustomer())));

            return APIResponder.ok("Group members retrieved successfully", paginatedData);
        });
    }

    @Override
    @Transactional(readOnly = true)
    public APIResponder.Paginated<AccountDto> getGroupAccounts(Long groupId, HttpServletRequest httpServletRequest) {
        return paginatedAPIResponse(() -> {
            findGroupByIdOrThrow(groupId);

            PaginatedData.Request request = PaginatedData.Request.fromServlet(httpServletRequest);
            String query = StringUtils.defaultIfBlank(request.getQ(), "");

            Page<Account> accountPage = accountRepository.findGroupAccounts(groupId, query, request.toPageable());
            PaginatedData<AccountDto> paginatedData = request.toPaginatedData(accountPage, Account::toDTO);

            return APIResponder.ok("Group accounts retrieved successfully", paginatedData);
        });
    }

    @Override
    @Transactional
    public APIResponder<AccountDto> addGroupAccount(Long groupId, AccountRequestDto request) {
        return handledAPIResponse(() -> {
            Group group = findGroupByIdOrThrow(groupId);
            validateGroupAccount(request);

            Account savedAccount = accountRepository.save(request.toGroupAccount(group));
            return APIResponder.ok("Group account added successfully", savedAccount.toDTO());
        });
    }

    @Override
    @Transactional
    public APIResponder<AccountDto> updateGroupAccount(Long groupId, Long accountId, AccountRequestDto request) {
        return handledAPIResponse(() -> {
            Group group = findGroupByIdOrThrow(groupId);
            Account account = accountRepository.findGroupAccountById(groupId, accountId)
             .orElseThrow(() -> new ResourceNotFoundException(GROUP_ACCOUNT_NOT_FOUND_WITH_ID + accountId));

            validateGroupAccount(request, accountId);
            applyGroupAccountFields(group, account, request);

            Account savedAccount = accountRepository.save(account);
            return APIResponder.ok("Group account updated successfully", savedAccount.toDTO());
        });
    }

    @Override
    public APIResponder<AccountDto> refreshGroupAccount(Long groupId, Long accountId) {
        return handledAPIResponse(() -> {
            findGroupByIdOrThrow(groupId);
            Account account = accountRepository.findGroupAccountById(groupId, accountId)
             .orElseThrow(() -> new ResourceNotFoundException(GROUP_ACCOUNT_NOT_FOUND_WITH_ID + accountId));

            String accountNumber = StringUtils.trimToNull(account.getAccountNumber());
            if (accountNumber == null) {
                return APIResponder.error(HttpStatus.BAD_REQUEST, "Account has no account number to refresh");
            }

            NmbAccountResponse.NmbCustomerData nmbAccount;
            try {
                nmbAccount = nmbAccountDetailsService.getAccountDetailsRequest(accountNumber);
            } catch (ResourceNotFoundException | InterServiceException ex) {
                log.warn("Failed to refresh group account {} from NMB: {}", accountNumber, ex.getMessage());
                return nmbLookupError(ex);
            }

            applyRefreshedAccountDetails(account, nmbAccount);
            Account savedAccount = accountRepository.save(account);
            return APIResponder.ok("Group account refreshed successfully", savedAccount.toDTO());
        });
    }

    @Override
    public APIResponder<String> uploadGroupMembers(Long groupId, MultipartFile file) {
        return handledAPIResponse(() -> {
            validateExcelFile(file);
            findGroupByIdOrThrow(groupId);

            byte[] fileBytes = resolveExcelFile(file);
            String submittedBy = AccessControlUtils.getCurrentUsername();
            Customer.Actor actor = getCreatedBy(AccessControlUtils.getCurrentUser());

            CompletableFuture.runAsync(
             () -> processGroupUpload(groupId, fileBytes, submittedBy, actor),
             groupUploadExecutor
            );

            return APIResponder.ok("Upload is being processed. You will be notified once complete.");
        });
    }

    private byte[] resolveExcelFile(MultipartFile file) {
        try {
            return file.getBytes();
        } catch (IOException e) {
            throw new InvalidArgumentException("Failed to read Excel file: " + e.getMessage());
        }
    }

    private void processGroupUpload(Long groupId, byte[] fileBytes, String submittedBy, Customer.Actor actor) {
        try {
            Group group = findGroupByIdOrThrow(groupId);

            int totalRows = 0;
            int added = 0;
            int skipped = 0;
            int reused = 0;
            int restricted = 0;
            int failed = 0;
            List<FailedGroupRowEntry> failedRows = new ArrayList<>();
            Set<Long> queuedCustomerIds = new HashSet<>();

            try (Workbook workbook = WorkbookFactory.create(new ByteArrayInputStream(fileBytes))) {
                Sheet sheet = workbook.getSheetAt(0);
                Map<String, Integer> cols = GroupColumnResolver.resolveColumns(sheet.getRow(0));
                int lastRow = sheet.getLastRowNum();
                List<GroupMember> newMembers = new ArrayList<>();

                for (int i = 1; i <= lastRow; i++) {
                    Row row = sheet.getRow(i);

                    RowOutcome outcome = processUploadRow(row, cols, group, newMembers, queuedCustomerIds, actor, i);
                    if (outcome.type() == RowResultType.BLANK) continue;
                    totalRows++;
                    switch (outcome.type()) {
                        case SKIPPED -> skipped++;
                        case RESTRICTED -> restricted++;
                        case ADDED_REUSED -> {
                            added++;
                            reused++;
                        }
                        case ADDED_NEW -> added++;
                        default -> {
                            failed++;
                            failedRows.add(outcome.failedEntry());
                        }
                    }

                    if (newMembers.size() >= 10) {
                        groupMemberRepository.saveAll(newMembers);
                        group.setMemberCount(groupMemberRepository.countByGroupId(group.getId()));
                        groupRepository.save(group);
                        newMembers.clear();
                    }
                }

                if (!newMembers.isEmpty()) {
                    groupMemberRepository.saveAll(newMembers);
                    newMembers.clear();
                }
                group.setMemberCount(groupMemberRepository.countByGroupId(group.getId()));
                groupRepository.save(group);
            }

            String errorsFileUrl = processFailedRows(failedRows);
            List<MemberGroupsDto> membersInOtherGroups = resolveMembersInOtherGroups(queuedCustomerIds, groupId);

            String summary = "Total rows: %d | Added: %d | Skipped (already member): %d | Reused existing customers: %d | Restricted (blacklisted/pending): %d | Failed: %d"
             .formatted(totalRows, added, skipped, reused, restricted, failed);

            Map<String, Object> metadata = new HashMap<>();
            metadata.put(METADATA_GROUP_ID, groupId);
            if (errorsFileUrl != null) metadata.put(METADATA_INVALID_MEMBERS_DOCUMENT_URL, errorsFileUrl);
            if (!membersInOtherGroups.isEmpty()) metadata.put(METADATA_MEMBERS_IN_OTHER_GROUPS, membersInOtherGroups);
            eventPublisher.publishEvent(new SendInAppEvent(
             submittedBy,
             "Group Member Upload Complete",
             summary,
             InAppNotificationType.CUSTOMER,
             metadata
            ));

        } catch (Exception ex) {
            log.error("Background group upload failed for groupId={}: {}", groupId, ex.getMessage());
            eventPublisher.publishEvent(new SendInAppEvent(
             submittedBy,
             "Group Member Upload Failed",
             "Upload for group " + groupId + " failed. Please check the file and try again.",
             InAppNotificationType.CUSTOMER,
             Map.of(METADATA_GROUP_ID, groupId)
            ));
        }
    }

    private String processFailedRows(List<FailedGroupRowEntry> failedRows) {
        String errorsFileUrl = null;
        if (!failedRows.isEmpty()) {
            try {
                byte[] errorBytes = buildGroupErrorExcelFile(failedRows);
                String filename = "upload-errors-group-" + System.currentTimeMillis() + ".xlsx";
                MediaUploadResponse uploaded = mediaServiceClient.uploadExcel(errorBytes, filename);
                errorsFileUrl = uploaded != null ? uploaded.getUrl() : null;
            } catch (Exception e) {
                log.error("Failed to upload error file for group {}", e.getMessage());
            }
        }
        return errorsFileUrl;
    }

    private byte[] buildGroupErrorExcelFile(List<FailedGroupRowEntry> failedRows) throws IOException {
        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("Validation Errors");

            CellStyle headerStyle = workbook.createCellStyle();
            Font font = workbook.createFont();
            font.setBold(true);
            headerStyle.setFont(font);

            String[] headers = GroupTemplateHeader.HEADER_WITH_ERROR.toArray(new String[0]);

            Row headerRow = sheet.createRow(0);
            for (int i = 0; i < headers.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(headers[i]);
                cell.setCellStyle(headerStyle);
            }

            int rowIdx = 1;
            for (FailedGroupRowEntry entry : failedRows) {
                Row row = sheet.createRow(rowIdx++);
                row.createCell(0).setCellValue(StringUtils.defaultString(entry.firstName()));
                row.createCell(1).setCellValue(StringUtils.defaultString(entry.middleName()));
                row.createCell(2).setCellValue(StringUtils.defaultString(entry.lastName()));
                row.createCell(3).setCellValue(StringUtils.defaultString(entry.gender()));
                row.createCell(4).setCellValue(StringUtils.defaultString(entry.idType()));
                row.createCell(5).setCellValue(StringUtils.defaultString(entry.idNumber()));
                row.createCell(6).setCellValue(StringUtils.defaultString(entry.dateOfBirth()));
                row.createCell(7).setCellValue(StringUtils.defaultString(entry.phone()));
                row.createCell(8).setCellValue(StringUtils.defaultString(entry.email()));
                row.createCell(9).setCellValue(StringUtils.defaultString(entry.errorReason()));
            }

            for (int i = 0; i < headers.length; i++) {
                sheet.autoSizeColumn(i);
            }

            workbook.write(out);
            return out.toByteArray();
        }
    }

    private RowOutcome processUploadRow(
     Row row, Map<String, Integer> cols,
     Group group,
     List<GroupMember> newMembers,
     Set<Long> queuedCustomerIds,
     Customer.Actor actor, int rowIndex
    ) {
        if (row == null) return RowOutcome.blank();

        String firstName = StringUtils.trimToNull(getCellString(row, cols.getOrDefault("FIRST_NAME", -1)));
        String middleName = StringUtils.trimToNull(getCellString(row, cols.getOrDefault("MIDDLE_NAME", -1)));
        String lastName = StringUtils.trimToNull(getCellString(row, cols.getOrDefault("LAST_NAME", -1)));
        String genderStr = getCellString(row, cols.getOrDefault("GENDER", -1));
        String idTypeStr = getCellString(row, cols.getOrDefault("ID_TYPE", -1));
        String idNumber = sanitiseIdNumber(getCellString(row, cols.getOrDefault("ID_NUMBER", -1)));
        String dobStr = getCellString(row, cols.getOrDefault("DATE_OF_BIRTH", -1));
        String phone = normalizePhone(sanitisePhone(getCellString(row, cols.getOrDefault("PHONE", -1))));
        String email = StringUtils.trimToNull(getCellString(row, cols.getOrDefault("EMAIL", -1)));

        if (StringUtils.isBlank(firstName) || StringUtils.isBlank(lastName)) return RowOutcome.blank();

        if (phone != null && phone.startsWith("255") && !phone.matches("^255[67]\\d{8}$")) {
            return RowOutcome.error(new FailedGroupRowEntry(
             firstName, middleName, lastName, genderStr, idTypeStr,
             idNumber, dobStr, phone, email,
             "Invalid Tanzanian phone number: " + phone
            ));
        }

        try {
            CreateGroupMemberDto memberDto = CreateGroupMemberDto.builder()
             .firstName(firstName).middleName(middleName).lastName(lastName)
             .gender(Gender.fromString(StringUtils.upperCase(StringUtils.trimToNull(genderStr))))
             .idType(IdType.fromString(StringUtils.upperCase(StringUtils.trimToEmpty(idTypeStr))))
             .idNumber(idNumber).dateOfBirth(parseDateSilently(dobStr))
             .phoneNumber(phone).email(email)
             .build();

            validateBulkRow(memberDto);

            Optional<Customer> existing = findExistingMember(phone, idNumber);
            boolean isReused = existing.isPresent();

            // Only a reused existing customer can carry a restriction; a freshly created one cannot.
            if (isReused && !restrictionResolver.isEligibleForCover(existing.get())) {
                return RowOutcome.restricted();
            }

            Customer customer = existing.orElseGet(() -> saveMember(memberDto, actor));

            if (queuedCustomerIds.contains(customer.getId())
             || (isReused && groupMemberRepository.existsByGroupIdAndCustomerId(group.getId(), customer.getId()))) {
                return RowOutcome.skipped();
            }

            queuedCustomerIds.add(customer.getId());
            newMembers.add(GroupMember.builder()
             .group(group).customer(customer).addedBy(actor.getUsername()).role(GroupMemberRole.MEMBER)
             .build());
            return isReused ? RowOutcome.addedReused() : RowOutcome.addedNew();

        } catch (Exception e) {
            log.warn("Skipping member row {}: {}", rowIndex, e.getMessage());
            return RowOutcome.error(new FailedGroupRowEntry(
             firstName, middleName, lastName,
             genderStr, idTypeStr, idNumber,
             dobStr, phone, email,
             e.getMessage()
            ));
        }
    }

    private Customer getOrCreateMember(CreateGroupMemberDto memberDto, Customer.Actor actor) {
        Optional<Customer> exactCustomer = findExistingMember(memberDto.getPhoneNumber(), memberDto.getIdNumber());
        if (exactCustomer.isPresent()) {
            return exactCustomer.get();
        }

        Optional<Customer> phoneCustomer = findCustomerByPhone(memberDto.getPhoneNumber());
        if (phoneCustomer.isPresent()) {
            Customer customer = phoneCustomer.get();
            // A restricted customer is excluded from cover, so never mutate their profile here.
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

    private List<MemberGroupsDto> resolveMembersInOtherGroups(Collection<Long> customerIds, Long currentGroupId) {
        if (CollectionUtils.isEmpty(customerIds)) {
            return List.of();
        }

        List<CustomerGroupNameProjection> rows = groupMemberRepository
         .findOtherGroupNamesForCustomers(new ArrayList<>(customerIds), currentGroupId);
        if (rows.isEmpty()) {
            return List.of();
        }

        Map<Long, List<String>> groupsByCustomer = new LinkedHashMap<>();
        for (CustomerGroupNameProjection row : rows) {
            groupsByCustomer.computeIfAbsent(row.getCustomerId(), key -> new ArrayList<>())
             .add(row.getGroupName());
        }

        Map<Long, String> namesByCustomer = customerRepository.findAllById(groupsByCustomer.keySet())
         .stream()
         .collect(Collectors.toMap(Customer::getId, Customer::getFullName));

        return groupsByCustomer.entrySet().stream()
         .map(entry -> MemberGroupsDto.builder()
          .customerId(entry.getKey())
          .fullName(namesByCustomer.get(entry.getKey()))
          .otherGroups(entry.getValue())
          .build())
         .toList();
    }

    private Optional<Customer> findExistingMember(String phoneNumber, String idNumber) {
        Customer phoneCustomer = findCustomerByPhone(phoneNumber).orElse(null);
        Customer idCustomer = findCustomerByIdentification(idNumber).orElse(null);

        if (phoneCustomer != null && idCustomer != null
         && !phoneCustomer.getId().equals(idCustomer.getId())) {
            throw new InvalidArgumentException(
             "Phone number %s already belongs to %s, while ID number %s belongs to %s. Please correct the member details so both identify the same person."
              .formatted(WebUtils.formatPhoneNumber(phoneNumber), phoneCustomer.getFullName(),
               idNumber, idCustomer.getFullName()));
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

    private void validateExcelFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("File must not be empty");
        }

        if (file.getContentType() == null || !EXCEL_MEDIA_TYPE.equals(file.getContentType())) {
            throw new IllegalArgumentException("Invalid file type. Expected Excel (.xlsx) file");
        }
    }

    private void processGroupMembers(List<CreateGroupCreationMemberDto> members, Group group, Customer.Actor actor) {
        List<GroupMember> groupMembers = new ArrayList<>();

        for (CreateGroupCreationMemberDto member : members) {
            try {
                Customer customer = getOrCreateMember(member, actor);
                if (!restrictionResolver.isEligibleForCover(customer)) {
                    continue;
                }
                if (!groupMemberRepository.existsByGroupIdAndCustomerId(group.getId(), customer.getId())) {
                    groupMembers.add(GroupMember.builder()
                     .group(group)
                     .customer(customer)
                     .addedBy(group.getCreatedBy())
                     .role(resolveGroupMemberRole(member.getRole()))
                     .build());
                }
            } catch (Exception e) {
                log.warn("Failed to save group member: {}", e.getMessage());
            }
        }

        if (!groupMembers.isEmpty()) {
            groupMemberRepository.saveAll(groupMembers);
            group.setMemberCount(groupMemberRepository.countByGroupId(group.getId()));
            groupRepository.saveAndFlush(group);
        }
    }

    private Customer saveMember(CreateGroupMemberDto dto, Customer.Actor actor) {
        Customer customer = dto.toMemberModel();

        customer.setCreatedBy(actor);
        customer.setUsername(generateMemberUsername(dto.getFirstName(), dto.getLastName()));
        customerRepository.save(customer);

        Identification identification = dto.toIdentificationModel(customer);
        identificationRepository.save(identification);

        if (StringUtils.isNotBlank(dto.getPhoneNumber())) {
            PhoneNumber phoneNumber = dto.toPhoneNumberModel(customer);
            phoneNumberRepository.save(phoneNumber);
        }

        return customer;
    }

    private void validateGroupAccount(AccountRequestDto account) {
        if (account == null) {
            return;
        }

        String accountNumber = normalizedAccountNumber(account);
        if (accountNumber != null
         && accountRepository.existsActiveGroupAccountByAccountNumber(accountNumber)) {
            throw new InvalidArgumentException(GROUP_ACCOUNT_EXISTS_WITH_NUMBER);
        }
    }

    private void validateGroupAccount(AccountRequestDto account, Long accountId) {
        if (account == null) {
            return;
        }

        String accountNumber = normalizedAccountNumber(account);
        if (accountNumber != null
         && accountRepository.existsActiveGroupAccountByAccountNumberExcludingId(accountNumber, accountId)) {
            throw new InvalidArgumentException(GROUP_ACCOUNT_EXISTS_WITH_NUMBER);
        }
    }

    private AccountDto createGroupAccount(Group group, AccountRequestDto account) {
        if (account == null
         || (StringUtils.isBlank(account.getAccountNumber())
         && StringUtils.isBlank(account.getAccountHolderName()))) {
            return null;
        }

        Account savedAccount = accountRepository.save(account.toGroupAccount(group));
        return savedAccount.toDTO();
    }

    private AccountDto resolveGroupAccount(Long groupId) {
        return accountRepository.findFirstByGroupIdAndDeletedAtIsNull(groupId)
         .map(Account::toDTO)
         .orElse(null);
    }

    private APIResponder<GroupDto> validateGroupNameUniqueness(CreateGroupDto createGroupDto, Group group) {
        if (StringUtils.isBlank(createGroupDto.getName())) {
            return null;
        }

        if (groupRepository.existsByNameIgnoreCase(group.getName())) {
            return APIResponder.error(HttpStatus.CONFLICT,
             "A group named \"" + group.getName() + "\" already exists.");
        }

        return null;
    }

    private void validateBulkRow(CreateGroupMemberDto memberDto) {
        Set<ConstraintViolation<CreateGroupMemberDto>> violations = validator.validate(memberDto);
        if (!violations.isEmpty()) {
            String errorMessage = violations.iterator().next().getMessage();
            throw new InvalidArgumentException(errorMessage);
        }
    }

    private String getCellString(Row row, int colIndex) {
        Cell cell = row.getCell(colIndex, Row.MissingCellPolicy.RETURN_BLANK_AS_NULL);
        if (cell == null) return null;
        return switch (cell.getCellType()) {
            case STRING -> cell.getStringCellValue().trim();
            case NUMERIC -> DateUtil.isCellDateFormatted(cell)
             ? cell.getLocalDateTimeCellValue().toLocalDate().toString()
             : String.valueOf((long) cell.getNumericCellValue());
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
                // try next format
            }
        }
        return null;
    }

    private String generateGroupReference() {
        String year = String.format("%02d", Year.now(ZoneId.systemDefault()).getValue() % 100);
        Long nextValue = groupReferenceCounterRepository.nextValueForYear(year);
        return String.format("GP-%s-%04d", year, nextValue);
    }

    private GroupMemberRole resolveGroupMemberRole(GroupMemberRole role) {
        return role == null ? GroupMemberRole.MEMBER : role;
    }

    private String generateMemberUsername(String firstName, String lastName) {
        return (firstName + "." + lastName + System.nanoTime()).trim().toLowerCase();
    }

    private Group findGroupByIdOrThrow(Long groupId) {
        return groupRepository.findByGroupId(groupId)
         .orElseThrow(() -> new ResourceNotFoundException("Group not found with ID: " + groupId));
    }

    @Override
    public byte[] generateCustomerTemplate() throws IOException {
        Workbook workbook = new XSSFWorkbook();

        Sheet sheet = workbook.createSheet("Group Members");

        Row header = sheet.createRow(0);

        String[] headers = {
         "FIRST_NAME",
         "MIDDLE_NAME",
         "LAST_NAME",
         "GENDER",
         "ID_TYPE",
         "ID_NUMBER",
         "DATE_OF_BIRTH",
         "PHONE",
         "EMAIL"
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

        CellStyle textStyle = workbook.createCellStyle();
        DataFormat format = workbook.createDataFormat();
        textStyle.setDataFormat(format.getFormat("@"));
        sheet.setDefaultColumnStyle(5, textStyle); // ID
        sheet.setDefaultColumnStyle(7, textStyle); // Phone

        return workbookToByteArray(workbook);
    }

    @Override
    public APIResponder<GroupDto> updateGroup(Long groupId, CreateGroupDto request) {
        return handledAPIResponse(() -> {
            Group group = findGroupByIdOrThrow(groupId);

            APIResponder<GroupDto> conflict = validateGroupUpdateRequest(request, groupId);
            if (conflict != null) {
                return conflict;
            }

            applyGroupUpdate(group, request);
            groupRepository.save(group);

            GroupDto groupDto = restrictionResolver.withCoverEligibility(group.toDTO(), group);
            groupDto.setAccount(resolveGroupAccount(group.getId()));
            return APIResponder.ok("Group updated successfully", groupDto);
        });
    }

    private APIResponder<GroupDto> validateGroupUpdateRequest(CreateGroupDto request, Long groupId) {
        if (Objects.nonNull(request.getName())
         && groupRepository.existsByNameIgnoreCaseAndIdNot(request.getName(), groupId)) {
            return APIResponder.error(HttpStatus.CONFLICT,
             "A group named \"" + request.getName() + "\" already exists.");
        }
        return null;
    }

    private void applyGroupUpdate(Group group, CreateGroupDto request) {
        applyBasicGroupFields(group, request);
        applyGroupAccountUpdate(group, request);
        applyGroupDistrictUpdate(group, request.getDistrictId());
        applyGroupWardUpdate(group, request.getWardId());
    }

    private void applyBasicGroupFields(Group group, CreateGroupDto request) {
        if (Objects.nonNull(request.getName())) {
            group.setName(request.getName());
        }
        if (Objects.nonNull(request.getDescription())) {
            group.setDescription(request.getDescription());
        }
        if (Objects.nonNull(request.getEmail())) {
            group.setEmail(request.getEmail());
        }
        if (Objects.nonNull(request.getPhoneNumber())) {
            group.setPhoneNumber(request.getPhoneNumber());
        }
        if (Objects.nonNull(request.getStreet())) {
            group.setStreet(request.getStreet());
        }
    }

    private void applyGroupAccountUpdate(Group group, CreateGroupDto request) {
        String accountNumber;
        String accountHolderName;

        if (Objects.nonNull(request.getAccount())) {
            accountNumber = request.getAccount().getAccountNumber();
            accountHolderName = request.getAccount().getAccountHolderName();
        } else if (request.getAccountNumber() != null || request.getAccountHolderName() != null) {
            accountNumber = request.getAccountNumber();
            accountHolderName = request.getAccountHolderName();
        } else {
            return;
        }

        Account account = accountRepository.findFirstByGroupIdAndDeletedAtIsNull(group.getId())
         .orElseGet(() -> Account.builder()
          .group(group)
          .bankName("NMB BANK")
          .currencyType(CurrencyType.TZS)
          .accountType(AccountType.JOINT)
          .isVerified(Boolean.FALSE)
          .build());

        account.setAccountNumber(accountNumber);
        account.setAccountHolderName(StringUtils.isBlank(accountHolderName) ? group.getName() : accountHolderName);
        accountRepository.save(account);
    }

    private void applyGroupAccountFields(Group group, Account account, @NonNull AccountRequestDto request) {
        account.setAccountNumber(normalizedAccountNumber(request));
        account.setAccountType(request.getAccountType());
        account.setCurrencyType(request.getCurrency());
        account.setAccountClass(StringUtils.defaultIfBlank(request.getAccountClass(), account.getAccountClass()));
        account.setBankName(StringUtils.defaultIfBlank(
         request.getBankName(),
         StringUtils.defaultIfBlank(account.getBankName(), "NMB BANK")
        ));
        account.setAccountHolderName(
         StringUtils.isBlank(request.getAccountHolderName())
          ? group.getName()
          : request.getAccountHolderName()
        );
    }

    private void applyRefreshedAccountDetails(Account account, NmbAccountResponse.NmbCustomerData nmbAccount) {
        account.setAccountNumber(nmbAccount.getAccountNumber());
        account.setBranchCode(nmbAccount.getBranchCode());
        account.setBankName("NMB");
        account.setAccountClass(nmbAccount.getAccountClass());

        String accountHolderName = Stream.of(
          nmbAccount.getFirstName(),
          nmbAccount.getMiddleName(),
          nmbAccount.getLastName()
         )
         .filter(org.springframework.util.StringUtils::hasText)
         .map(String::trim)
         .collect(Collectors.joining(" "));
        if (org.springframework.util.StringUtils.hasText(accountHolderName)) {
            account.setAccountHolderName(accountHolderName);
        }
    }

    private <T> APIResponder<T> nmbLookupError(RuntimeException ex) {
        HttpStatus status = ex instanceof ResourceNotFoundException
         ? HttpStatus.NOT_FOUND
         : HttpStatus.UNPROCESSABLE_ENTITY;
        return APIResponder.error(status, ex.getMessage());
    }

    private String normalizedAccountNumber(AccountRequestDto account) {
        if (account == null) {
            return null;
        }
        return StringUtils.trimToNull(account.getAccountNumber());
    }

    private void applyGroupWardUpdate(Group group, Long wardId) {
        if (Objects.isNull(wardId)) {
            return;
        }

        Ward ward = wardRepository.findById(wardId)
                .orElseThrow(() -> new ResourceNotFoundException("Ward not found with ID: " + wardId));

        District district = group.getDistrict();
        if (district != null && ward.getDistrict() != null && !district.getId().equals(ward.getDistrict().getId())) {
            throw new InvalidArgumentException("Ward with ID: " + wardId + " does not belong to district with ID: " + district.getId());
        }

        group.setWard(ward);
    }

    private void applyGroupDistrictUpdate(Group group, Long districtId) {
        if (Objects.isNull(districtId)) {
            return;
        }

        District district = districtRepository.findById(districtId)
         .orElseThrow(() -> new ResourceNotFoundException("District not found with ID: " + districtId));
        group.setDistrict(district);
    }

    @Override
    public APIResponder<List<GroupMemberFilterResponseDto>> fetchMembersByGroupAndMemberIds(GroupMemberFilterRequestDto requestDto) {
        List<Long> membersId = requestDto.getMembersId();

        List<GroupMember> members = groupMemberRepository.findMembersByGroupAndMemberIds(requestDto.getGroupId(), membersId, GroupMemberRole.CHAIRPERSON);
        Map<Long, CustomerStatus> memberStatuses = restrictionResolver.customerMemberStatusesByCustomerId(
         members.stream().map(GroupMember::getCustomer).filter(Objects::nonNull).toList());

        List<GroupMemberFilterResponseDto> groupMembers = members.stream()
         .map(member -> GroupMemberFilterResponseDto.from(
          member,
          restrictionResolver.isEligibleForCover(memberStatuses, member.getCustomer())))
         .toList();

        return APIResponder.ok("Group members retrieved successfully", groupMembers);
    }

    @Override
    @Transactional(readOnly = true)
    public APIResponder<List<Long>> fetchGroupMemberIds(Long groupId, HttpServletRequest request) {
        return handledAPIResponse(() -> {
            findGroupByIdOrThrow(groupId);

            Integer minAge = WebUtils.resolveAgeFilter(request.getParameter("minAge"));
            Integer maxAge = WebUtils.resolveAgeFilter(request.getParameter("maxAge"));

            List<Long> memberIds = (minAge == null && maxAge == null)
             ? groupMemberRepository.findAllMemberIdsByGroupId(groupId)
             : groupMemberRepository.findMemberIdsByGroupIdAndAgeRange(groupId, minAge, maxAge);

            return APIResponder.ok("Group member IDs retrieved successfully", memberIds);
        });
    }

    @Override
    @Transactional
    public APIResponder<GroupMemberDto> updateMemberRole(Long groupId, Long customerId, UpdateGroupMemberRoleDto dto) {
        return handledAPIResponse(() -> {
            findGroupByIdOrThrow(groupId);
            GroupMember member = groupMemberRepository.findByGroupIdAndCustomerId(groupId, customerId)
             .orElseThrow(() -> new ResourceNotFoundException("Customer with ID " + customerId + " is not a member of this group"));

            GroupMemberRole newRole = resolveGroupMemberRole(dto.getRole());
            if (GroupMemberRole.CHAIRPERSON.equals(newRole)) {
                groupMemberRepository.findByGroupIdAndRole(groupId, GroupMemberRole.CHAIRPERSON)
                 .filter(existing -> !existing.getCustomer().getId().equals(customerId))
                 .ifPresent(existingChair -> {
                     existingChair.setRole(GroupMemberRole.MEMBER);
                     groupMemberRepository.save(existingChair);
                 });
            }

            member.setRole(newRole);
            GroupMember updated = groupMemberRepository.save(member);
            CustomerStatus restriction =
             restrictionResolver.restrictionOf(updated.getCustomer()).orElse(null);
            return APIResponder.ok("Group member role updated successfully",
             GroupMemberDto.from(
              updated,
              restrictionResolver.customerStatusNameOf(updated.getCustomer(), restriction),
              restrictionResolver.isEligibleForCover(restriction)));
        });
    }

    private byte[] workbookToByteArray(Workbook workbook) throws IOException {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            workbook.write(out);
            workbook.close();
            return out.toByteArray();
        }
    }

    private record FailedGroupRowEntry(
     String firstName, String middleName, String lastName,
     String gender, String idType, String idNumber,
     String dateOfBirth, String phone, String email,
     String errorReason
    ) {
    }

    private record RowOutcome(RowResultType type, FailedGroupRowEntry failedEntry) {
        static RowOutcome blank() {
            return new RowOutcome(RowResultType.BLANK, null);
        }

        static RowOutcome skipped() {
            return new RowOutcome(RowResultType.SKIPPED, null);
        }

        static RowOutcome restricted() {
            return new RowOutcome(RowResultType.RESTRICTED, null);
        }

        static RowOutcome addedNew() {
            return new RowOutcome(RowResultType.ADDED_NEW, null);
        }

        static RowOutcome addedReused() {
            return new RowOutcome(RowResultType.ADDED_REUSED, null);
        }

        static RowOutcome error(FailedGroupRowEntry entry) {
            return new RowOutcome(RowResultType.ERROR, entry);
        }
    }
}
