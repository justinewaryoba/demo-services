package com.nmb.bancassurance.customers.services.implementors;

import com.nmb.bancassurance.customers.components.*;
import com.nmb.bancassurance.customers.constants.AppConstants;
import com.nmb.bancassurance.customers.dtos.*;
import com.nmb.bancassurance.customers.dtos.organization.OrganizationIdentificationSearchResultDto;
import com.nmb.bancassurance.customers.dtos.request.*;
import com.nmb.bancassurance.customers.dtos.response.*;
import com.nmb.bancassurance.customers.enumeration.*;
import com.nmb.bancassurance.customers.exceptions.AmbiguousNmbAccountException;
import com.nmb.bancassurance.customers.exceptions.InterServiceException;
import com.nmb.bancassurance.customers.exceptions.InvalidArgumentException;
import com.nmb.bancassurance.customers.exceptions.ResourceNotFoundException;
import com.nmb.bancassurance.customers.models.*;
import com.nmb.bancassurance.customers.repository.*;
import com.nmb.bancassurance.customers.repository.NmbCustomerLookupRepository.Lookup;
import com.nmb.bancassurance.customers.repository.NmbCustomerLookupRepository.LookupCriteria;
import com.nmb.bancassurance.customers.repository.NmbCustomerLookupRepository.MatchType;
import com.nmb.bancassurance.customers.repository.projections.SegmentTrendStatsProjection;
import com.nmb.bancassurance.customers.services.AccountService;
import com.nmb.bancassurance.customers.services.CustomerService;
import com.nmb.bancassurance.customers.services.LocationService;
import com.nmb.bancassurance.customers.utils.DateFormatter;
import com.nmb.bancassurance.customers.utils.WebUtils;
import com.nmb.bancassurance.securitylibrary.dtos.PrincipalUser;
import com.nmb.bancassurance.securitylibrary.utilities.AccessControlUtils;
import com.nmb.bancassurance.shared.dtos.APIResponder;
import com.nmb.bancassurance.shared.dtos.AuditTrailRequest;
import com.nmb.bancassurance.shared.dtos.PaginatedData;
import com.nmb.bancassurance.shared.services.implementors.BaseServiceImplementor;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.*;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static com.nmb.bancassurance.customers.utils.StatsPeriods.*;

@Slf4j
@Service
@Transactional
public class CustomerServiceImplementor extends BaseServiceImplementor implements CustomerService {
    private static final String EXISTING_NMB_CUSTOMER_MESSAGE = "Customer with the provided NIN, Account Number or Phone Numbers already exists.";
    private static final String CUSTOMER_CONFLICT_MESSAGE_TEMPLATE = "%s is already used by customer: %s (Customer ID: %s).";
    private static final String CUSTOMER_MULTI_CONFLICT_MESSAGE_TEMPLATE = "Account number, phone number and ID number are already used by customer: %s (Customer ID: %s).";
    private static final String ORGANIZATION_CONFLICT_MESSAGE_TEMPLATE = "%s is already used by organization!";
    private static final String PHONE_NUMBER_DELETED_MESSAGE = "Phone number deleted successfully";
    private static final String IDENTIFICATION_DELETED_MESSAGE = "Identification deleted successfully";
    private static final String MATCHED_BY_ACCOUNT_PHONE_ID = "ACCOUNT_PHONE_ID";
    private static final String MATCHED_BY_ACCOUNT = "ACCOUNT";
    private static final String MATCHED_BY_ID = "ID";
    private static final String MATCHED_BY_PHONE = "PHONE";
    private static final String CUSTOMER_NOT_FOUND_ERROR_MESSAGE = "Customer not found";
    private static final String FOREIGNER_CUSTOMER_NOT_FOUND_ERROR_MESSAGE = "Foreigner customer not found";
    private static final String ACCOUNT_NOT_FOUND_WITH_ID = "Account not found with ID: ";
    private static final String FOR_CUSTOMER_ID = " for customer ID: ";
    private static final Pattern PHONE_SEARCH_PATTERN = Pattern.compile("^\\+?\\d{10,15}$");
    private static final Pattern ACCOUNT_SEARCH_PATTERN = Pattern.compile("^[A-Za-z0-9][A-Za-z0-9\\-_]{5,34}$");
    private final GatewayXClient gatewayXClient;
    private final AccountService accountService;
    private final LocationService locationService;
    private final BranchRepository branchRepository;
    private final AddressRepository addressRepository;
    private final CustomerRepository customerRepository;
    private final CustomerRestrictionResolver restrictionResolver;
    private final MediaServiceClient mediaServiceClient;
    private final RelativeRepository relativeRepository;
    private final PaymentServiceClient paymentServiceClient;
    private final GroupRepository groupRepository;
    private final OrganizationRepository organizationRepository;
    private final PhoneNumberRepository phoneNumberRepository;
    private final NationalityRepository nationalityRepository;
    private final EmailAddressRepository emailAddressRepository;
    private final RelationshipRepository relationshipRepository;
    private final IdentificationRepository identificationRepository;
    private final NmbAccountDetailsService nmbAccountDetailsService;
    private final EmploymentInfoRepository employmentInfoRepository;
    private final CustomerDocumentRepository customerDocumentRepository;
    private final ForeignerCustomerMappingRepository foreignerCustomerMappingRepository;
    private final NmbCustomerLookupRepository nmbCustomerLookupRepository;
    @Value("${app.config.platform.source}")
    private String source;
    @Value("${app.config.platform.channel.reference}")
    private String channelReference;
    @Value("${app.config.nmb-customer.batch-max-size:200}")
    private int nmbCustomerBatchMaxSize;

    public CustomerServiceImplementor(
            CustomerBaseComponent customerBaseComponent,
            NmbCustomerLookupRepository nmbCustomerLookupRepository) {
        super(customerBaseComponent.getBaseServiceComponent());
        this.gatewayXClient = customerBaseComponent.getGatewayXClient();
        this.accountService = customerBaseComponent.getAccountService();
        this.locationService = customerBaseComponent.getLocationService();
        this.branchRepository = customerBaseComponent.getBranchRepository();
        this.addressRepository = customerBaseComponent.getAddressRepository();
        this.relativeRepository = customerBaseComponent.getRelativeRepository();
        this.customerRepository = customerBaseComponent.getCustomerRepository();
        this.restrictionResolver = customerBaseComponent.getRestrictionResolver();
        this.mediaServiceClient = customerBaseComponent.getMediaServiceClient();
        this.paymentServiceClient = customerBaseComponent.getPaymentServiceClient();
        this.groupRepository = customerBaseComponent.getGroupRepository();
        this.organizationRepository = customerBaseComponent.getOrganizationRepository();
        this.nationalityRepository = customerBaseComponent.getNationalityRepository();
        this.phoneNumberRepository = customerBaseComponent.getPhoneNumberRepository();
        this.emailAddressRepository = customerBaseComponent.getEmailAddressRepository();
        this.relationshipRepository = customerBaseComponent.getRelationshipRepository();
        this.identificationRepository = customerBaseComponent.getIdentificationRepository();
        this.nmbAccountDetailsService = customerBaseComponent.getNmbAccountDetailsService();
        this.employmentInfoRepository = customerBaseComponent.getEmploymentInfoRepository();
        this.customerDocumentRepository = customerBaseComponent.getCustomerDocumentRepository();
        this.foreignerCustomerMappingRepository = customerBaseComponent.getForeignerCustomerMappingRepository();
        this.nmbCustomerLookupRepository = nmbCustomerLookupRepository;
    }

    private static ExistsBy getExistsBy(SearchCustomerDto searchCustomerDto, List<Account> accounts, List<String> phones) {
        boolean accountMatch = accounts.stream()
         .anyMatch(v -> v.getAccountNumber().equals(searchCustomerDto.getAccountNumber()));
        boolean phoneMatch = phones.contains(searchCustomerDto.getPhoneNumber1());

        if (accountMatch && phoneMatch) {
            return ExistsBy.BOTH;
        }
        if (accountMatch) {
            return ExistsBy.ACCOUNT;
        }
        if (phoneMatch) {
            return ExistsBy.PHONE;
        }
        return null;
    }

    @Override
    @Transactional(readOnly = true, timeoutString = "${app.config.customer-list.transaction-timeout-seconds}")
    public APIResponder.Paginated<CustomerDTO> fetchCustomers(HttpServletRequest servletRequest) {
        return paginatedAPIResponse(() -> {
            RequestQueryParams request = RequestQueryParams.fromRequest(servletRequest);

            String searchQuery = resolveCustomerSearchQuery(request, servletRequest);
            ClientType clientType = ClientType.fromString(request.getType());
            CustomerStatus status = CustomerStatus.fromString(request.getStatus());
            Pageable pageable = request.toPageable();
            boolean searchPresent = trimToNull(searchQuery) != null;
            if (searchPresent && pageable.getPageNumber() > 0) {
                pageable = PageRequest.of(0, pageable.getPageSize(), pageable.getSort());
            }

            log.info(
                    "Fetching customer page: status={}, type={}, addedPeriod={}, page={}, size={}, searchPresent={}, searchLength={}",
                    request.getStatus(), request.getType(), request.getAddedPeriod(), request.getPage(), request.getSize(),
                    searchPresent, searchQuery.length());

            LocalDateTime addedPeriodStart = resolveAddedPeriodStart(request.getAddedPeriod());
            List<ClientType> clientTypes = clientType != null ? List.of(clientType) : List.of(ClientType.values());
            Page<Customer> customers;
            if (CustomerStatus.ACTIVE.equals(status)) {
                customers = customerRepository.findByProfileKycState(searchQuery, clientTypes, List.of(CustomerStatus.ACTIVE), true, addedPeriodStart, pageable);
            } else if (CustomerStatus.PENDING.equals(status)) {
                Slice<Customer> customerSlice = searchPresent
                        ? customerRepository.searchIncompleteProfileCustomers(searchQuery, clientTypes, false, CustomerStatus.PENDING, addedPeriodStart, pageable)
                        : customerRepository.findIncompleteProfileCustomers(clientTypes, false, CustomerStatus.PENDING, addedPeriodStart, pageable);
                customers = toProgressivePage(customerSlice);
            } else if (status != null && status.isCoverRestriction()) {
                customers = findByCoverRestriction(status, searchQuery, clientTypes, addedPeriodStart, pageable);
            } else {
                List<CustomerStatus> statuses = resolveCustomerStatuses(status);
                customers = customerRepository.findAll(searchQuery, clientTypes, statuses, addedPeriodStart, pageable);
            }

            return APIResponder.ok("Customers Fetched Successfully", toCustomerListResponse(request, customers));
        });
    }

    static <T> Page<T> toProgressivePage(Slice<T> slice) {
        Pageable pageable = slice.getPageable();
        long progressiveTotal = pageable.getOffset() + slice.getNumberOfElements();
        if (slice.hasNext()) {
            progressiveTotal++;
        }
        return new PageImpl<>(slice.getContent(), pageable, progressiveTotal);
    }

    private PaginatedData<CustomerDTO> toCustomerListResponse(RequestQueryParams request, Page<Customer> customers) {
        Map<Long, CustomerStatus> listStatusesByCustomerId =
         restrictionResolver.customerListStatusesByCustomerId(customers.getContent());
        return request.toPaginatedData(customers, customer -> toCustomerListDto(customer, listStatusesByCustomerId));
    }


    private Page<Customer> findByCoverRestriction(CustomerStatus status, String searchQuery, List<ClientType> clientTypes, LocalDateTime addedPeriodStart, Pageable pageable) {
        return switch (status) {
            case DECEASED -> customerRepository.findAllDeceased(searchQuery, clientTypes, addedPeriodStart, pageable);
            case PENDING_DECEASED -> customerRepository.findAllPendingDeceased(searchQuery, clientTypes, addedPeriodStart,
             BlacklistCustomerType.CUSTOMER_TYPES, BlacklistRequestType.allBlacklistStates(),
             DeceasedStatusRequestStatus.OPEN_STATUSES, pageable);
            default -> customerRepository.findAllByBlacklistState(searchQuery, clientTypes, addedPeriodStart,
             BlacklistCustomerType.CUSTOMER_TYPES, BlacklistRequestType.blacklistStates(List.of(status)), pageable);
        };
    }

    private List<CustomerStatus> resolveCustomerStatuses(CustomerStatus status) {
        if (status == null) {
            return CustomerStatus.allExcept(CustomerStatus.PENDING);
        }
        return List.of(status);
    }

    private String resolveCustomerSearchQuery(RequestQueryParams request, HttpServletRequest servletRequest) {
        String q = trimToNull(request.getQ());
        if (q != null) {
            return inferSearchQuery(q);
        }

        String accountNumber = firstNonBlankParam(servletRequest,
         "accountNumber");
        if (accountNumber != null) {
            return normalizeAccountValue(accountNumber);
        }

        String phoneNumber = firstNonBlankParam(servletRequest,
         "primaryPhone");
        if (phoneNumber != null) {
            return normalizePhoneValue(phoneNumber);
        }

        String idNumber = firstNonBlankParam(servletRequest,
         "idNumber");
        if (idNumber != null) {
            return normalizeIdValue(idNumber);
        }

        String fullName = firstNonBlankParam(servletRequest,
         "fullName");
        if (fullName != null) {
            return normalizeNameValue(fullName);
        }

        return "";
    }

    private String inferSearchQuery(String rawQuery) {
        String query = trimToNull(rawQuery);
        if (query == null) {
            return "";
        }

        if (PHONE_SEARCH_PATTERN.matcher(query).matches()) {
            return normalizePhoneValue(query);
        }

        if (!query.contains(" ")
         && ACCOUNT_SEARCH_PATTERN.matcher(query).matches()
         && containsDigit(query)) {
            return normalizeAccountValue(query);
        }

        return normalizeNameValue(query);
    }

    private String firstNonBlankParam(HttpServletRequest request, String... keys) {
        for (String key : keys) {
            String value = trimToNull(request.getParameter(key));
            if (value != null) {
                return value;
            }
        }
        return null;
    }

    private String normalizePhoneValue(String phone) {
        return extractDigitsOnly(phone);
    }

    private boolean containsDigit(String value) {
        if (value == null) {
            return false;
        }
        for (int i = 0; i < value.length(); i++) {
            if (Character.isDigit(value.charAt(i))) {
                return true;
            }
        }
        return false;
    }

    private String normalizeAccountValue(String account) {
        if (account == null) {
            return "";
        }
        return account.trim().replaceAll("\\s+", "").replaceAll("[-_]", "");
    }

    private String normalizeIdValue(String id) {
        if (id == null) {
            return "";
        }
        return id.trim().replaceAll("\\s+", "");
    }

    private String normalizeNameValue(String name) {
        if (name == null) {
            return "";
        }
        return name.trim().replaceAll("\\s+", " ").replace(" ", "%");
    }

    private CustomerDTO toCustomerListDto(Customer customer, Map<Long, CustomerStatus> listStatusesByCustomerId) {
        CustomerDTO customerDTO = customer.toDTO();

        customerDTO.setStatus(listStatusesByCustomerId.get(customer.getId()));

        String primaryPhone = Optional.ofNullable(customer.getPhoneNumbers())
         .orElse(List.of())
         .stream()
         .map(PhoneNumber::getNumber)
         .filter(Objects::nonNull)
         .map(String::trim)
         .filter(number -> !number.isEmpty())
         .findFirst()
         .orElse(null);
        customerDTO.setPrimaryPhone(primaryPhone);

        String accountNumber = Optional.ofNullable(customer.getAccounts())
         .orElse(List.of())
         .stream()
         .map(Account::getAccountNumber)
         .filter(Objects::nonNull)
         .map(String::trim)
         .filter(number -> !number.isEmpty())
         .findFirst()
         .orElse(null);
        customerDTO.setAccountNumber(accountNumber);

        return customerDTO;
    }

    private Customer saveCustomer(CustomerRequestDto requestDto, String profileImageUrl, String fileUrl) {
        Customer customer = requestDto.toCustomer();
        Ward ward = fetchWardById(requestDto.getResidentialAddress().getWardId());
        Nationality nationality = getNationalityById(requestDto.getGeneralInfo().getNationality());

        PrincipalUser loggedInUser = AccessControlUtils.getCurrentUser();

        Customer.Actor createdBy = Customer.Actor.builder()
         .fullName(loggedInUser != null ? loggedInUser.getName() : null)
         .username(loggedInUser != null ? loggedInUser.getUsername() : null)
         .businessUnitName(loggedInUser != null ? loggedInUser.getBusinessUnitName() : null)
         .build();

        customer.setIdPdfUrl(fileUrl);
        customer.setCreatedBy(createdBy);
        customer.setNationality(nationality);
        customer.setImageUrl(profileImageUrl);
        customer.setIsVATExempted(requestDto.getVatExemptionFileId() != null);
        customer.setUsername(generateUsername(customer.getFirstName(), customer.getLastName()));

        customerRepository.save(customer);
        saveCustomerAccounts(requestDto, customer);
        saveCustomerPhoneNumbers(requestDto, customer);
        savePrimaryAddress(requestDto, customer, ward);
        saveCustomerIdentification(requestDto, customer);
        saveCustomerEmploymentInfo(requestDto, customer);
        saveEmailAddress(requestDto, customer);
        saveCustomerDocuments(requestDto, customer);
        return customer;
    }

    private void saveCustomerDocuments(CustomerRequestDto requestDto, Customer customer) {
        boolean isVATExempted = requestDto.getVatExemptionFileId() != null;
        if (isVATExempted) {
            String fileUrl = getIdPdfUrl(requestDto.getVatExemptionFileId());
            var existingVatDocOpt = customerDocumentRepository
             .findByCustomerIdAndDocumentType(customer.getId(), CustomerDocumentType.VAT_EXEMPTION);

            if (existingVatDocOpt.isPresent()) {
                CustomerDocument existingVatDoc = existingVatDocOpt.get();
                existingVatDoc.setFileId(requestDto.getVatExemptionFileId());
                existingVatDoc.setFileUrl(fileUrl);
                customerDocumentRepository.save(existingVatDoc);
            } else {
                CustomerDocument customerDocument = CustomerDocument.builder()
                 .customerDocumentType(CustomerDocumentType.VAT_EXEMPTION)
                 .customer(customer)
                 .fileUrl(fileUrl)
                 .fileId(requestDto.getVatExemptionFileId())
                 .build();

                customerDocumentRepository.save(customerDocument);
            }
        }
    }

    private String getIdPdfUrl(long fileId) {
        MediaUploadResponse mediaUploadResponse = mediaServiceClient.getMediaById(fileId);
        if (mediaUploadResponse == null || isInValidMediaType(mediaUploadResponse.getFileType())) {
            throw new IllegalArgumentException("Invalid file type. Only PDF, JPEG, and PNG are allowed.");
        }
        return mediaUploadResponse.getUrl();
    }

    private String resolveMediaUrlOrNull(Long fileId) {
        if (fileId == null) {
            return null;
        }

        try {
            return getIdPdfUrl(fileId);
        } catch (ResourceNotFoundException ex) {
            log.warn("Media lookup failed for file ID {}. Continuing with fileId reference only.", fileId);
            return null;
        }
    }

    private Nationality getNationalityById(Long nationality) {
        return nationalityRepository.findById(nationality).orElseThrow(() -> new ResourceNotFoundException("Nationality Not Found"));
    }

    private Nationality resolveForeignerNationality(String nationality) {
        String rawNationality = trimToNull(nationality);
        if (rawNationality == null) {
            throw new ResourceNotFoundException("Nationality Not Found");
        }

        if (rawNationality.matches("\\d+")) {
            return getNationalityById(Long.parseLong(rawNationality));
        }

        return nationalityRepository.findByNameIgnoreCaseOrIsoCodeOrCode(rawNationality, rawNationality, rawNationality)
         .orElseThrow(() -> new ResourceNotFoundException("Nationality Not Found"));
    }

    private void saveCustomerEmploymentInfo(CustomerRequestDto requestDto, Customer customer) {
        if (requestDto.getEmploymentInfo() != null) {
            EmploymentInfo employmentInfo = requestDto.toEmploymentInfo();
            employmentInfo.setCustomer(customer);
            customer.setEmploymentInfo(employmentInfo);
        }
    }

    private void saveCustomerIdentification(CustomerRequestDto requestDto, Customer customer) {
        List<Identification> identifications = requestDto.getIdentities().stream()
         .map(identity -> identity.toIdentification(customer))
         .toList();
        identificationRepository.saveAll(identifications);
    }

    private void saveCustomerAccounts(CustomerRequestDto requestDto, Customer customer) {
        List<AccountRequestDto> accountRequests = requestDto.getAccounts();

        if (accountRequests == null || accountRequests.isEmpty()) {
            log.warn("No accounts provided in the request for customer: {}", customer.getFullName());
            return;
        }

        List<Account> accounts = accountRequests.stream()
         .map(accountRequestDto -> accountRequestDto.toAccount(customer))
         .toList();

        log.info("Saving accounts for customer: {}", accounts);
        accountService.saveAll(accounts);
    }

    private void saveEmailAddress(CustomerRequestDto requestDto, Customer customer) {
        String primaryEmail = requestDto.getContactInfo().getPrimaryEmail();
        String secondaryEmail = requestDto.getContactInfo().getSecondaryEmail();
        String tertiaryEmail = requestDto.getContactInfo().getTertiaryEmail();

        List<String> allEmails = Stream.of(primaryEmail, secondaryEmail, tertiaryEmail)
         .filter(email -> email != null && !email.isBlank())
         .toList();

        List<EmailAddress> emailAddresses = allEmails.stream()
         .map(email -> EmailAddress.builder()
          .email(email)
          .emailType(allEmails.indexOf(email) == 0 ? EmailType.PRIMARY : EmailType.SECONDARY)
          .customer(customer)
          .build())
         .collect(Collectors.toList());

        emailAddressRepository.saveAll(emailAddresses);
    }

    private void saveCustomerPhoneNumbers(CustomerRequestDto requestDto, Customer customer) {
        savePhoneNumber(customer, requestDto.getContactInfo().getPrimaryPhone(), PhoneType.PRIMARY);
        savePhoneNumber(customer, requestDto.getContactInfo().getSecondaryPhone(), PhoneType.SECONDARY);
        savePhoneNumber(customer, requestDto.getContactInfo().getTertiaryPhone(), PhoneType.OTHER);
    }

    @Override
    public APIResponder<Object> createCustomer(CustomerRequestDto requestDto) {
        return handledAPIResponse(() -> {
            Long fileId = requestDto.getFileId();
            Long profileImageId = requestDto.getProfileImageId();
            String fileUrl = null;
            List<String> allPhoneNumbers = extractAllPhoneNumbers(requestDto);
            List<String> accountNumbers = extractAccountNumbers(requestDto);
            List<String> identificationNumbers = extractIdentificationNumbers(requestDto);

            String branchToUse = getUserBranchOrDefault(requestDto.getBranchCode());

            APIResponder<Object> conflictResponse = resolveCreateCustomerConflict(
             allPhoneNumbers,
             accountNumbers,
             identificationNumbers,
             requestDto.getIdentities()
            );
            if (conflictResponse != null) {
                return conflictResponse;
            }

            if (fileId != null) {
                fileUrl = getIdPdfUrl(fileId);
            }

            String profileImageUrl = getCustomerProfileImageUrl(profileImageId);

            // Reset the branch code to the user's branch if not provided
            requestDto.setBranchCode(branchToUse);

            Customer customer = saveCustomer(requestDto, profileImageUrl, fileUrl);

            // Audit the action
            audit(username -> AuditTrailRequest.create(AccessControlUtils.getCurrentUsername(), customer, "Created a new customer"));

            return APIResponder.created("Customer Created Successfully", customer.toDTO());
        });
    }

    private APIResponder<Object> resolveCreateCustomerConflict(List<String> allPhoneNumbers,
                                                               List<String> accountNumbers,
                                                               List<String> identificationNumbers,
                                                               List<CustomerRequestDto.Identity> identities) {
        Optional<Customer> existingCustomer = findCustomerByAccountPhoneAndId(allPhoneNumbers, accountNumbers, identificationNumbers);
        if (existingCustomer.isPresent()) {
            return buildCustomerConflictResponse(existingCustomer.get(), MATCHED_BY_ACCOUNT_PHONE_ID);
        }

        existingCustomer = findCustomerByAccount(accountNumbers);
        if (existingCustomer.isPresent()) {
            return buildCustomerConflictResponse(existingCustomer.get(), MATCHED_BY_ACCOUNT);
        }

        existingCustomer = findCustomerByIdentification(identificationNumbers);
        if (existingCustomer.isPresent()) {
            return buildCustomerConflictResponse(existingCustomer.get(), MATCHED_BY_ID);
        }

        Optional<OrganizationIdentityConflict> organizationConflict = findOrganizationByIdentification(
         extractIdentityValues(identificationNumbers, identities)
        );
        if (organizationConflict.isPresent()) {
            return buildOrganizationConflictResponse(organizationConflict.get());
        }

        existingCustomer = findCustomerByPhone(allPhoneNumbers);
        if (existingCustomer.isPresent()) {
            return buildCustomerConflictResponse(existingCustomer.get(), MATCHED_BY_PHONE);
        }

        return null;
    }

    @Override
    public APIResponder<Object> createForeignerCustomer(ForeignerCustomerRequestDto requestDto) {
        return handledAPIResponse(() -> {
            ForeignerCustomerRequestDto.Identity identity = requestDto.getIdentity();
            if (identity == null || identity.getIdType() != IdType.PASSPORT) {
                return APIResponder.error(HttpStatus.BAD_REQUEST, "Foreigner identity type must be PASSPORT.");
            }

            String primaryPhone = extractDigitsOnly(requestDto.getPrimaryPhone());
            String identityNumber = Optional.of(identity)
             .map(ForeignerCustomerRequestDto.Identity::getIdNumber)
             .map(String::trim)
             .orElse("");
            String passportFileUrl = getIdPdfUrl(requestDto.getPassportFileId());
            if (passportFileUrl == null) throw new InvalidArgumentException("Invalid passport file ID provided.");

            List<String> allPhoneNumbers = primaryPhone.isEmpty() ? List.of() : List.of(primaryPhone);
            List<String> accountNumbers = List.of();
            List<String> identificationNumbers = identityNumber.isEmpty() ? List.of() : List.of(identityNumber);

            var existingCustomer = customerRepository.findByPhonesAndAccount(allPhoneNumbers, accountNumbers, identificationNumbers);
            if (existingCustomer.isPresent()) {
                return APIResponder.error(HttpStatus.CONFLICT, "Customer already exists with the provided ID Number or Phone Number.");
            }

            Customer customer = buildForeignerCustomer(requestDto, passportFileUrl);
            customerRepository.save(customer);

            saveForeignerContacts(requestDto, customer);
            saveForeignerIdentity(identity, customer);
            saveForeignerDocuments(requestDto, customer, passportFileUrl);
            saveForeignerMapping(requestDto, customer);
            upsertForeignerEmploymentInfo(customer, requestDto.getGeneralInfo().getOccupation());

            audit(username -> AuditTrailRequest.create(AccessControlUtils.getCurrentUsername(), customer, "Created a new foreigner customer"));
            return APIResponder.created("Foreigner Customer Created Successfully", toForeignerStatusResponse(customer));
        });
    }

    @Override
    public APIResponder.Paginated<ForeignResponseDto> fetchForeignerCustomers(HttpServletRequest servletRequest) {
        return paginatedAPIResponse(() -> {
            RequestQueryParams request = RequestQueryParams.fromRequest(servletRequest);
            String searchQuery = resolveCustomerSearchQuery(request, servletRequest);
            ForeignerCustomerStatus status = resolveForeignerStatusFilter(servletRequest);
            Pageable pageable = request.toPageable();

            List<ForeignerCustomerStatus> statuses = status == null
             ? ForeignerCustomerStatus.allExcept(ForeignerCustomerStatus.DELETED)
             : List.of(status);

            LocalDateTime addedPeriodStart = resolveAddedPeriodStart(request.getAddedPeriod());
            CustomerStatus coverRestriction = CustomerStatus.fromString(request.getStatus());
            Page<Customer> customers;
            if (coverRestriction != null && coverRestriction.isCoverRestriction()) {
                customers = findForeignersByCoverRestriction(coverRestriction, searchQuery, statuses, addedPeriodStart, pageable);
            } else {
                customers = trimToNull(searchQuery) == null
                 ? customerRepository.findAllForeignersByStatuses(statuses, addedPeriodStart, pageable)
                 : customerRepository.findAllForeigners(searchQuery, statuses, addedPeriodStart, pageable);
            }
            Map<Long, ForeignerCustomerMapping> mappingByCustomerId = foreignerCustomerMappingRepository.findByCustomerIdIn(
              customers.getContent().stream().map(Customer::getId).toList()
             ).stream()
             .collect(Collectors.toMap(
              mapping -> mapping.getCustomer().getId(),
              mapping -> mapping,
              (left, right) -> left
             ));
            Map<Long, CustomerStatus> displayedStatuses = restrictionResolver.customerListStatusesByCustomerId(customers.getContent());
            PaginatedData<ForeignResponseDto> paginatedData = request.toPaginatedData(
             customers,
             customer -> ForeignResponseDto.from(customer, mappingByCustomerId.get(customer.getId()), displayedStatuses.get(customer.getId()))
            );
            return APIResponder.ok("Foreigner Customers Fetched Successfully", paginatedData);
        });
    }

    @Override
    public APIResponder<ForeignerCustomerDetailsResponseDto> fetchForeignerCustomerById(Long customerId) {
        return handledAPIResponse(() -> {
            Optional<Customer> customerOptional = customerRepository.findByIdAndIsForeignerTrueAndClientType(customerId, ClientType.INDIVIDUAL);
            Optional<ForeignerCustomerMapping> mappingOpt = foreignerCustomerMappingRepository.findByCustomerId(customerId);
            if (customerOptional.isEmpty() || mappingOpt.isEmpty() || ForeignerCustomerStatus.DELETED.equals(mappingOpt.get().getForeignerStatus())) {
                return APIResponder.error(HttpStatus.NOT_FOUND, FOREIGNER_CUSTOMER_NOT_FOUND_ERROR_MESSAGE);
            }
            Customer customer = customerOptional.get();
            CustomerStatus coverRestriction = restrictionResolver.restrictionOf(customer).orElse(null);
            CustomerStatus displayedStatus = restrictionResolver.displayedStatusOf(customer, coverRestriction);
            ForeignerCustomerDetailsResponseDto responseDto = mapToForeignerDetailsResponse(customer, mappingOpt.get(), displayedStatus, coverRestriction);
            return APIResponder.ok("Foreigner Customer Fetched Successfully", responseDto);
        });
    }

    @Override
    public APIResponder<Object> updateForeignerCustomer(Long customerId, ForeignerCustomerRequestDto requestDto) {
        return handledAPIResponse(() -> {
            Optional<Customer> customerOpt = customerRepository.findCustomerWithAllRelations(customerId);
            Optional<ForeignerCustomerMapping> mappingOpt = foreignerCustomerMappingRepository.findByCustomerId(customerId);
            if (isInvalidForeignerForUpdate(customerOpt, mappingOpt)) {
                return APIResponder.error(HttpStatus.NOT_FOUND, FOREIGNER_CUSTOMER_NOT_FOUND_ERROR_MESSAGE);
            }

            ForeignerCustomerRequestDto.Identity identity = requestDto.getIdentity();
            APIResponder<Object> identityValidation = validateForeignerIdentity(identity);
            if (identityValidation != null) {
                return identityValidation;
            }

            String normalizedPhone = extractDigitsOnly(requestDto.getPrimaryPhone());
            String normalizedIdNumber = identity.getIdNumber() == null ? "" : identity.getIdNumber().trim();
            APIResponder<Object> duplicateValidation = validateForeignerDuplicates(customerId, normalizedPhone, normalizedIdNumber);
            if (duplicateValidation != null) {
                return duplicateValidation;
            }

            Customer existing = customerOpt.orElseThrow(() -> new ResourceNotFoundException(FOREIGNER_CUSTOMER_NOT_FOUND_ERROR_MESSAGE));
            String passportFileUrl = resolveMediaUrlOrNull(requestDto.getPassportFileId());
            applyForeignerCoreUpdates(existing, requestDto, passportFileUrl);
            Customer updatedCustomer = customerRepository.save(existing);
            persistForeignerRelatedData(customerId, existing, identity, requestDto, passportFileUrl);

            audit(username -> AuditTrailRequest.update(
             AccessControlUtils.getCurrentUsername(),
             existing,
             "Updated foreigner customer information" + FOR_CUSTOMER_ID + customerId,
             updatedCustomer
            ));

            return APIResponder.ok("Foreigner customer updated successfully", toForeignerStatusResponse(updatedCustomer));
        });
    }

    private boolean isInvalidForeignerForUpdate(Optional<Customer> customerOpt, Optional<ForeignerCustomerMapping> mappingOpt) {
        return customerOpt.isEmpty()
         || !Boolean.TRUE.equals(customerOpt.get().getIsForeigner())
         || customerOpt.get().getClientType() != ClientType.INDIVIDUAL
         || mappingOpt.isEmpty()
         || ForeignerCustomerStatus.DELETED.equals(mappingOpt.get().getForeignerStatus());
    }

    private APIResponder<Object> validateForeignerIdentity(ForeignerCustomerRequestDto.Identity identity) {
        if (identity == null || identity.getIdType() != IdType.PASSPORT) {
            return APIResponder.error(HttpStatus.BAD_REQUEST, "Foreigner identity type must be PASSPORT.");
        }
        return null;
    }

    private APIResponder<Object> validateForeignerDuplicates(Long customerId, String normalizedPhone, String normalizedIdNumber) {
        Optional<Customer> duplicateByPhone = normalizedPhone.isEmpty()
         ? Optional.empty()
         : customerRepository.findByPhoneNumbersExcludingCustomer(List.of(normalizedPhone), customerId);
        if (duplicateByPhone.isPresent()) {
            return APIResponder.error(HttpStatus.CONFLICT, "Phone number already in use.");
        }

        Optional<Customer> duplicateById = normalizedIdNumber.isEmpty()
         ? Optional.empty()
         : customerRepository.findByIdNumbersExcludingCustomer(List.of(normalizedIdNumber), customerId);
        if (duplicateById.isPresent()) {
            return APIResponder.error(HttpStatus.CONFLICT, "Identity number already in use.");
        }

        return null;
    }

    private void applyForeignerCoreUpdates(Customer existing, ForeignerCustomerRequestDto requestDto, String passportFileUrl) {
        existing.setUpdatedBy(Objects.requireNonNull(AccessControlUtils.getCurrentUser()).getName());
        existing.setClientTitle(requestDto.getGeneralInfo().getClientTitle());
        existing.setFirstName(requestDto.getGeneralInfo().getFirstName());
        existing.setMiddleName(requestDto.getGeneralInfo().getMiddleName());
        existing.setLastName(requestDto.getGeneralInfo().getLastName());
        existing.setGender(requestDto.getGeneralInfo().getGender());
        existing.setDateOfBirth(requestDto.getGeneralInfo().getDateOfBirth());
        existing.setMaritalStatus(requestDto.getGeneralInfo().getMaritalStatus());
        existing.setNationality(resolveForeignerNationality(requestDto.getGeneralInfo().getNationality()));
        existing.setPlaceOfBirth(requestDto.getPhysicalAddress());
        existing.setIdPdfUrl(passportFileUrl);
        existing.setStatus(CustomerStatus.ACTIVE);
        existing.setHasCompleteKyc(Boolean.TRUE);
        existing.setIsForeigner(Boolean.TRUE);
        existing.setClientType(ClientType.INDIVIDUAL);
        existing.setUsername(generateUsername(requestDto.getGeneralInfo().getFirstName(), requestDto.getGeneralInfo().getLastName()));
    }

    private void persistForeignerRelatedData(Long customerId,
                                             Customer customer,
                                             ForeignerCustomerRequestDto.Identity identity,
                                             ForeignerCustomerRequestDto requestDto,
                                             String passportFileUrl) {
        updateOrCreatePhoneNumbers(customerId, customer, PhoneType.PRIMARY, requestDto.getPrimaryPhone());
        updateOrCreateEmailAddress(customerId, customer, EmailType.PRIMARY, requestDto.getEmailAddress());
        updateForeignerIdentity(customer, identity, passportFileUrl);
        upsertForeignerDocuments(customerId, customer, requestDto, passportFileUrl);
        upsertForeignerMapping(customer, requestDto);
        upsertForeignerEmploymentInfo(customer, requestDto.getGeneralInfo().getOccupation());
    }

    private Customer buildForeignerCustomer(ForeignerCustomerRequestDto requestDto, String passportFileUrl) {
        ForeignerCustomerRequestDto.GeneralInfoDto generalInfo = requestDto.getGeneralInfo();
        Nationality nationality = resolveForeignerNationality(generalInfo.getNationality());
        PrincipalUser loggedInUser = AccessControlUtils.getCurrentUser();

        Customer.Actor createdBy = Customer.Actor.builder()
         .fullName(loggedInUser != null ? loggedInUser.getName() : null)
         .username(loggedInUser != null ? loggedInUser.getUsername() : null)
         .businessUnitName(loggedInUser != null ? loggedInUser.getBusinessUnitName() : null)
         .build();

        return Customer.builder()
         .clientTitle(generalInfo.getClientTitle())
         .firstName(generalInfo.getFirstName())
         .middleName(generalInfo.getMiddleName())
         .lastName(generalInfo.getLastName())
         .dateOfBirth(generalInfo.getDateOfBirth())
         .gender(generalInfo.getGender())
         .maritalStatus(generalInfo.getMaritalStatus())
         .nationality(nationality)
         .clientType(ClientType.INDIVIDUAL)
         .status(CustomerStatus.ACTIVE)
         .isNmbCustomer(Boolean.TRUE)
         .hasCompleteKyc(Boolean.TRUE)
         .isForeigner(Boolean.TRUE)
         .idPdfUrl(passportFileUrl)
         .createdBy(createdBy)
         .branchCode(AccessControlUtils.getCurrentBusinessUnitCode())
         .language(Language.SWAHILI)
         .username(generateUsername(generalInfo.getFirstName(), generalInfo.getLastName()))
         .build();
    }

    private void saveForeignerContacts(ForeignerCustomerRequestDto requestDto, Customer customer) {
        PhoneNumber primaryPhone = PhoneNumber.builder()
         .number(extractDigitsOnly(requestDto.getPrimaryPhone()))
         .phoneType(PhoneType.PRIMARY)
         .customer(customer)
         .build();
        phoneNumberRepository.save(primaryPhone);

        if (requestDto.getEmailAddress() != null && !requestDto.getEmailAddress().isBlank()) {
            EmailAddress emailAddress = EmailAddress.builder()
             .email(requestDto.getEmailAddress().trim())
             .emailType(EmailType.PRIMARY)
             .customer(customer)
             .build();
            emailAddressRepository.save(emailAddress);
        }
    }

    private void saveForeignerIdentity(ForeignerCustomerRequestDto.Identity identity, Customer customer) {
        Identification identification = Identification.builder()
         .idType(identity.getIdType())
         .idUrl(customer.getIdPdfUrl())
         .idNumber(identity.getIdNumber() == null ? null : identity.getIdNumber().trim().replaceAll("\\s+", ""))
         .customer(customer)
         .build();
        identificationRepository.save(identification);
    }

    private void saveForeignerDocuments(ForeignerCustomerRequestDto requestDto, Customer customer, String passportFileUrl) {
        List<CustomerDocument> documents = new ArrayList<>();
        documents.add(CustomerDocument.builder()
         .customer(customer)
         .customerDocumentType(CustomerDocumentType.PASSPORT_COPY)
         .fileId(requestDto.getPassportFileId())
         .fileUrl(passportFileUrl)
         .build());

        addForeignerDocumentIfPresent(documents, customer, CustomerDocumentType.VISA, requestDto.getVisaFileId());
        addForeignerDocumentIfPresent(documents, customer, CustomerDocumentType.WORK_PERMIT, requestDto.getWorkPermitFileId());
        addForeignerDocumentIfPresent(documents, customer, CustomerDocumentType.LOCAL_SPONSOR_DETAILS, requestDto.getLocalSponsorDetailsFileId());

        customerDocumentRepository.saveAll(documents);
    }

    private void addForeignerDocumentIfPresent(List<CustomerDocument> documents,
                                               Customer customer,
                                               CustomerDocumentType type,
                                               Long fileId) {
        if (fileId == null) {
            return;
        }
        documents.add(CustomerDocument.builder()
         .customer(customer)
         .customerDocumentType(type)
         .fileId(fileId)
         .fileUrl(resolveMediaUrlOrNull(fileId))
         .build());
    }

    private void saveForeignerMapping(ForeignerCustomerRequestDto requestDto, Customer customer) {
        ForeignerCustomerMapping mapping = ForeignerCustomerMapping.builder()
         .customer(customer)
         .durationOfStay(requestDto.getDurationOfStay())
         .physicalAddress(requestDto.getPhysicalAddress())
         .localContactName(requestDto.getLocalContactName())
         .localContactPhone(requestDto.getLocalContactPhone())
         .foreignerStatus(
          requestDto.getForeignerStatus() == null
           ? ForeignerCustomerStatus.ACTIVE
           : requestDto.getForeignerStatus()
         )
         .build();
        foreignerCustomerMappingRepository.save(mapping);
    }

    private void upsertForeignerMapping(Customer customer, ForeignerCustomerRequestDto requestDto) {
        ForeignerCustomerMapping mapping = foreignerCustomerMappingRepository.findByCustomerId(customer.getId())
         .orElseGet(() -> ForeignerCustomerMapping.builder().customer(customer).build());
        mapping.setDurationOfStay(requestDto.getDurationOfStay());
        mapping.setPhysicalAddress(requestDto.getPhysicalAddress());
        mapping.setLocalContactName(requestDto.getLocalContactName());
        mapping.setLocalContactPhone(requestDto.getLocalContactPhone());
        if (requestDto.getForeignerStatus() != null) {
            mapping.setForeignerStatus(requestDto.getForeignerStatus());
        } else if (mapping.getForeignerStatus() == null) {
            mapping.setForeignerStatus(ForeignerCustomerStatus.ACTIVE);
        }
        foreignerCustomerMappingRepository.save(mapping);
    }

    private void upsertForeignerEmploymentInfo(Customer customer, String occupation) {
        EmploymentInfo employmentInfo = customer.getEmploymentInfo();
        if (employmentInfo == null) {
            employmentInfo = EmploymentInfo.builder()
             .customer(customer)
             .build();
        }
        employmentInfo.setOccupation(trimToNull(occupation));
        employmentInfoRepository.save(employmentInfo);
        customer.setEmploymentInfo(employmentInfo);
    }

    private void updateForeignerIdentity(Customer customer, ForeignerCustomerRequestDto.Identity identityDto, String passportFileUrl) {
        Identification identification = Optional.ofNullable(customer.getIdentifications())
         .orElse(List.of())
         .stream()
         .findFirst()
         .orElse(null);

        if (identification == null) {
            identification = Identification.builder()
             .idType(identityDto.getIdType())
             .idUrl(passportFileUrl)
             .idNumber(identityDto.getIdNumber() == null ? null : identityDto.getIdNumber().trim().replaceAll("\\s+", ""))
             .customer(customer)
             .build();
        } else {
            identification.setIdType(identityDto.getIdType());
            identification.setIdNumber(identityDto.getIdNumber());
            identification.setIdUrl(passportFileUrl);
        }
        identificationRepository.save(identification);
    }

    private void upsertForeignerDocuments(Long customerId,
                                          Customer customer,
                                          ForeignerCustomerRequestDto requestDto,
                                          String passportFileUrl) {
        upsertCustomerDocument(customerId, customer, CustomerDocumentType.PASSPORT_COPY, requestDto.getPassportFileId(), passportFileUrl);
        if (requestDto.getVisaFileId() != null) {
            upsertCustomerDocument(customerId, customer, CustomerDocumentType.VISA, requestDto.getVisaFileId(), resolveMediaUrlOrNull(requestDto.getVisaFileId()));
        }
        if (requestDto.getWorkPermitFileId() != null) {
            upsertCustomerDocument(customerId, customer, CustomerDocumentType.WORK_PERMIT, requestDto.getWorkPermitFileId(), resolveMediaUrlOrNull(requestDto.getWorkPermitFileId()));
        }
        if (requestDto.getLocalSponsorDetailsFileId() != null) {
            upsertCustomerDocument(
             customerId,
             customer,
             CustomerDocumentType.LOCAL_SPONSOR_DETAILS,
             requestDto.getLocalSponsorDetailsFileId(),
             resolveMediaUrlOrNull(requestDto.getLocalSponsorDetailsFileId())
            );
        }
    }

    private void upsertCustomerDocument(Long customerId,
                                        Customer customer,
                                        CustomerDocumentType type,
                                        Long fileId,
                                        String fileUrl) {
        CustomerDocument document = customerDocumentRepository.findByCustomerIdAndDocumentType(customerId, type)
         .orElseGet(() -> CustomerDocument.builder()
          .customer(customer)
          .customerDocumentType(type)
          .build());
        document.setFileId(fileId);
        document.setFileUrl(fileUrl);
        customerDocumentRepository.save(document);
    }

    private String resolveForeignerDurationOfStay(Customer customer) {
        if (customer == null || !customer.isForeigner()) {
            return null;
        }
        return foreignerCustomerMappingRepository.findByCustomerId(customer.getId())
         .map(ForeignerCustomerMapping::getDurationOfStay)
         .orElse(null);
    }

    private ForeignerCustomerStatus resolveForeignerStatus(Customer customer) {
        if (customer == null || !customer.isForeigner()) {
            return null;
        }
        return foreignerCustomerMappingRepository.findByCustomerId(customer.getId())
         .map(ForeignerCustomerMapping::getForeignerStatus)
         .orElse(null);
    }

    private Page<Customer> findForeignersByCoverRestriction(CustomerStatus status, String searchQuery,
                                                            List<ForeignerCustomerStatus> statuses,
                                                            LocalDateTime addedPeriodStart, Pageable pageable) {
        return switch (status) {
            case DECEASED -> customerRepository.findAllForeignersDeceased(searchQuery, statuses, addedPeriodStart, pageable);
            case PENDING_DECEASED -> customerRepository.findAllForeignersPendingDeceased(searchQuery, statuses, addedPeriodStart,
             BlacklistCustomerType.CUSTOMER_TYPES, BlacklistRequestType.allBlacklistStates(),
             DeceasedStatusRequestStatus.OPEN_STATUSES, pageable);
            default -> customerRepository.findAllForeignersByBlacklistState(searchQuery, statuses, addedPeriodStart,
             BlacklistCustomerType.CUSTOMER_TYPES, BlacklistRequestType.blacklistStates(List.of(status)), pageable);
        };
    }

    private ForeignerCustomerStatus resolveForeignerStatusFilter(HttpServletRequest servletRequest) {
        String foreignerStatusParam = trimToNull(servletRequest.getParameter("foreignerStatus"));
        if (foreignerStatusParam != null) {
            return ForeignerCustomerStatus.fromString(foreignerStatusParam);
        }
        RequestQueryParams request = RequestQueryParams.fromRequest(servletRequest);
        return ForeignerCustomerStatus.fromString(request.getStatus());
    }

    private ForeignerCustomerDetailsResponseDto mapToForeignerDetailsResponse(Customer customer, ForeignerCustomerMapping mapping, CustomerStatus displayedStatus, CustomerStatus coverRestriction) {
        String primaryPhone = Optional.ofNullable(customer.getPhoneNumbers())
         .orElse(List.of())
         .stream()
         .filter(phone -> PhoneType.PRIMARY.equals(phone.getPhoneType()))
         .map(PhoneNumber::getNumber)
         .findFirst()
         .orElse(null);

        String primaryEmail = Optional.ofNullable(customer.getEmailAddresses())
         .orElse(List.of())
         .stream()
         .filter(email -> EmailType.PRIMARY.equals(email.getEmailType()))
         .map(EmailAddress::getEmail)
         .findFirst()
         .orElse(null);

        Identification passportIdentity = Optional.ofNullable(customer.getIdentifications())
         .orElse(List.of())
         .stream()
         .filter(i -> IdType.PASSPORT.equals(i.getIdType()))
         .findFirst()
         .orElse(null);

        CustomerDocument passportDocument = findCustomerDocument(customer, CustomerDocumentType.PASSPORT_COPY);
        CustomerDocument visaDocument = findCustomerDocument(customer, CustomerDocumentType.VISA);
        CustomerDocument workPermitDocument = findCustomerDocument(customer, CustomerDocumentType.WORK_PERMIT);
        CustomerDocument localSponsorDocument = findCustomerDocument(customer, CustomerDocumentType.LOCAL_SPONSOR_DETAILS);
        Customer.Actor createdBy = customer.getCreatedBy();
        String creatorFullName = null;
        if (createdBy != null) {
            creatorFullName = trimToNull(createdBy.getFullName());
            if (creatorFullName == null) {
                creatorFullName = createdBy.getUsername();
            }
        }
        CreatorDto creatorDto = CreatorDto.builder()
         .position(createdBy != null ? createdBy.getBusinessUnitName() : null)
         .fullName(creatorFullName)
         .imageUrl(null)
         .build();

        return ForeignerCustomerDetailsResponseDto.builder()
         .id(customer.getId())
         .customerId(customer.getUserNumber())
         .status(displayedStatus)
         .eligibleForCover(restrictionResolver.isEligibleForCover(displayedStatus))
         .coverRestriction(coverRestriction)
         .foreignerStatus(mapping.getForeignerStatus())
         .deceased(customer.isDeceased())
         .fullName(customer.getFullName())
         .dateOfBirth(Optional.ofNullable(customer.getDateOfBirth()).map(DateFormatter::formatToDate).orElse(null))
         .gender(customer.getGender())
         .maritalStatus(customer.getMaritalStatus())
         .nationality(Optional.ofNullable(customer.getNationality()).map(Nationality::getName).orElse(null))
         .physicalAddress(mapping.getPhysicalAddress())
         .primaryPhone(primaryPhone)
         .emailAddress(primaryEmail)
         .identity(ForeignerCustomerDetailsResponseDto.Identity.builder()
          .idType(passportIdentity != null ? passportIdentity.getIdType() : null)
          .idNumber(passportIdentity != null ? passportIdentity.getIdNumber() : null)
          .build())
         .passportFileUrl(passportDocument != null ? passportDocument.getFileUrl() : null)
         .visaFileUrl(visaDocument != null ? visaDocument.getFileUrl() : null)
         .workPermitFileUrl(workPermitDocument != null ? workPermitDocument.getFileUrl() : null)
         .localContactName(mapping.getLocalContactName())
         .localContactPhone(mapping.getLocalContactPhone())
         .localSponsorDetailsFileUrl(localSponsorDocument != null ? localSponsorDocument.getFileUrl() : null)
         .durationOfStay(mapping.getDurationOfStay())
         .contactPersonName(mapping.getLocalContactName())
         .clientTitle(customer.getClientTitle() != null ? customer.getClientTitle().name() : null)
         .occupation(customer.getEmploymentInfo() != null ? customer.getEmploymentInfo().getOccupation() : null)
         .contactPersonMobileNumber(mapping.getLocalContactPhone())
         .createdAt(Optional.ofNullable(customer.getCreatedAt()).map(DateFormatter::formatToDateTime).orElse(null))
         .createdBy(creatorDto)
         .build();
    }

    private CustomerDocument findCustomerDocument(Customer customer, CustomerDocumentType type) {
        return Optional.ofNullable(customer.getCustomerDocuments())
         .orElse(List.of())
         .stream()
         .filter(document -> type.equals(document.getCustomerDocumentType()))
         .findFirst()
         .orElse(null);
    }

    private ForeignerCustomerStatusResponseDto toForeignerStatusResponse(Customer customer) {
        CustomerStatus coverRestriction = restrictionResolver.restrictionOf(customer).orElse(null);
        CustomerStatus displayedStatus = restrictionResolver.displayedStatusOf(customer, coverRestriction);
        ForeignerCustomerStatus storedForeignerStatus = resolveForeignerStatus(customer);
        return ForeignerCustomerStatusResponseDto.builder()
         .id(customer.getId())
         .customerId(customer.getUserNumber())
         .fullName(customer.getFullName())
         .durationOfStay(resolveForeignerDurationOfStay(customer))
         .status(displayedStatus)
         .eligibleForCover(restrictionResolver.isEligibleForCover(displayedStatus))
         .coverRestriction(coverRestriction)
         .foreignerStatus(storedForeignerStatus)
         .build();
    }

    private String getCustomerProfileImageUrl(Long profileImageId) {
        if (profileImageId == null) return null;

        MediaUploadResponse mediaUploadResponse = mediaServiceClient.getMediaById(profileImageId);
        if (mediaUploadResponse == null || isInvalidProfileImage(mediaUploadResponse.getFileType())) {
            throw new IllegalArgumentException("Invalid profile image type. Only JPEG, PNG, and WEBP are allowed.");
        }
        return mediaUploadResponse.getUrl();
    }

    private boolean isInvalidProfileImage(String fileType) {
        return !Objects.equals(fileType, MediaType.IMAGE_JPEG_VALUE) &&
         !Objects.equals(fileType, "image/webp") &&
         !Objects.equals(fileType, MediaType.IMAGE_PNG_VALUE);
    }

    private String getUserBranchOrDefault(String branchCode) {
        if (branchCode == null) return AccessControlUtils.getCurrentBusinessUnitCode();

        Branch branch = branchRepository.findByCode(branchCode);

        if (branch == null) {
            throw new ResourceNotFoundException("Invalid branch code provided.");
        }

        return branch.getCode();
    }

    @Override
    public APIResponder<CustomerResponseDto> fetchCustomerById(Long customerId) {
        return handledAPIResponse(() -> {
            CustomerResponseDto responseDto = buildCustomerResponse(customerId);
            if (responseDto == null) {
                return APIResponder.error(HttpStatus.NOT_FOUND, "No Customer found");
            }
            return APIResponder.ok("Customer Fetched Successfully", responseDto);
        });
    }

    @Override
    public CustomerResponseDto buildCustomerResponse(Long customerId) {
        Optional<Customer> customer = customerRepository.findById(customerId);
        if (customer.isEmpty()) {
            return null;
        }

        var customerDetails = customer.get();
        List<Account> customerAccounts = accountService.fetchCustomerAccounts(customerId);

        PhoneNumber primaryPhone = phoneNumberRepository.findPrimaryPhoneByCustomerId(customerId, PhoneType.PRIMARY).orElse(null);
        Address address = addressRepository.findByCustomerId(customerId, AddressType.PRIMARY).orElse(null);
        String emailAddress = Optional.ofNullable(customerDetails.getEmailAddresses()).orElse(List.of())
         .stream()
         .filter(e -> e.getEmailType().equals(EmailType.PRIMARY))
         .map(EmailAddress::getEmail)
         .findFirst()
         .orElse(null);

        Identification identity = Optional.ofNullable(customerDetails.getIdentifications()).orElse(List.of())
         .stream()
         .findFirst()
         .orElse(null);

        Customer.Actor createdBy = customerDetails.getCreatedBy();

        String district = null;
        String region = null;
        String districtTiraCode = null;
        String regionTiraCode = null;
        if (address != null) {
            district = address.getWard().getDistrict().getName();
            region = address.getWard().getDistrict().getRegion().getName();
            districtTiraCode = address.getWard().getDistrict().getTiraCode();
            regionTiraCode = address.getWard().getDistrict().getRegion().getTiraCode();
        }

        CreatorDto creatorDto = CreatorDto.builder()
         .position(createdBy != null ? createdBy.getBusinessUnitName() : null)
         .fullName(createdBy != null ? createdBy.getFullName() : null)
         .imageUrl(null)
         .build();

        EmploymentInfo employmentInfo = customerDetails.getEmploymentInfo();

        ContactDto contactDto = ContactDto.builder()
         .email(emailAddress)
         .mobile(Optional.ofNullable(primaryPhone).map(PhoneNumber::getNumber).orElse(null))
         .address(Optional.ofNullable(address).map(Address::getStreet).orElse(null))
         .postcode(Optional.ofNullable(address).map(Address::getWard).map(Ward::getPostcode).orElse(null))
         .district(district)
         .region(region)
         .districtTiraCode(districtTiraCode)
         .regionTiraCode(regionTiraCode)
         .build();

        Integer ageNextBirthday = getAgeNextBirthday(customerDetails.getDateOfBirth());
        IdType idType = identity != null ? identity.getIdType() : null;
        String idNumber = identity != null ? identity.getIdNumber() : null;

        IndividualResponseContext individualContext = new IndividualResponseContext(
         customerAccounts,
         contactDto,
         creatorDto,
         employmentInfo,
         ageNextBirthday,
         idType,
         idNumber,
         emailAddress
        );

        CustomerStatus coverRestriction = restrictionResolver.restrictionOf(customerDetails).orElse(null);
        CustomerStatus displayedStatus = restrictionResolver.displayedStatusOf(customerDetails, coverRestriction);
        CustomerResponseDto response = mapToIndividualResponse(customerDetails, individualContext, displayedStatus);
        response.setCoverRestriction(coverRestriction);
        response.setEligibleForCover(restrictionResolver.isEligibleForCover(displayedStatus));
        return response;
    }

    private CustomerResponseDto mapToIndividualResponse(Customer customerDetails,
                                                        IndividualResponseContext context,
                                                        CustomerStatus displayedStatus) {
        List<Identification> customerIdentifications = Optional.ofNullable(customerDetails.getIdentifications()).orElse(List.of());
        List<PhoneNumberDto> customerPhoneNumbers = Optional.ofNullable(customerDetails.getPhoneNumbers())
         .orElse(List.of())
         .stream()
         .map(this::toPhoneNumberDto)
         .toList();
        CustomerResponseDto responseDto = CustomerResponseDto.builder()
         .idType(context.idType())
         .id(customerDetails.getId())
         .status(displayedStatus)
         .deceased(customerDetails.isDeceased())
         .primaryEmail(context.emailAddress())
         .organizationName(customerDetails.getOrganizationName())
         .firstName(customerDetails.getFirstName())
         .middleName(customerDetails.getMiddleName())
         .lastName(customerDetails.getLastName())
         .updatedBy(customerDetails.getUpdatedBy())
         .updatedAt(customerDetails.getFormattedUpdatedAt())
         .placeOfBirth(customerDetails.getPlaceOfBirth())
         .gender(Optional.ofNullable(customerDetails.getGender()).map(Enum::name).orElse(null))
         .dateOfBirth(Optional.ofNullable(customerDetails.getDateOfBirth())
          .map(DateFormatter::formatToDateTime)
          .orElse(null))
         .imageUrl(customerDetails.getImageUrl())
         .nationality(Optional.ofNullable(customerDetails.getNationality()).map(Nationality::getName).orElse(null))
         .clientType(customerDetails.getClientType())
         .createdAt(DateFormatter.formatToDateTime(customerDetails.getCreatedAt()))
         .fullName(customerDetails.getFullName())
         .primaryPhone(context.contactDto().getMobile())
         .language(customerDetails.getLanguage())
         .customerId(customerDetails.getUserNumber())
         .lastEngagementDate(DateFormatter.formatToDateTime(customerDetails.getUpdatedAt()))
         .ageNextBirthday(context.ageNextBirthday())
         .idNumber(context.idNumber())
         .maritalStatus(Optional.ofNullable(customerDetails.getMaritalStatus()).map(Enum::name).orElse(null))
         .accounts(context.customerAccounts().stream().map(Account::toDTO).toList())
         .identities(customerIdentifications.stream().map(Identification::toDTO).toList())
         .phoneNumbers(customerPhoneNumbers)
         .isBancassuranceCustomer(true)
         .contacts(context.contactDto())
         .createdBy(context.creatorDto())
         .isVATExempted(customerDetails.getIsVATExempted())
         .hasIncompleteKyc(!customerDetails.hasCompleteKyc())
         .build();

        if (context.employmentInfo() != null) {
            responseDto.setOccupation(context.employmentInfo().getOccupation());
            responseDto.setEmployerName(context.employmentInfo().getEmployerName());
            responseDto.setEmployerContact(context.employmentInfo().getEmployerContact());
            responseDto.setEmploymentStatus(context.employmentInfo().getEmploymentStatus());
            responseDto.setEmploymentDuration(context.employmentInfo().getEmploymentDuration());
        }

        return responseDto;
    }

    private Integer getAgeNextBirthday(Date dateOfBirth) {
        if (dateOfBirth == null) return null;

        int currentAge = DateFormatter.calculateAgeFromDate(dateOfBirth);
        return currentAge + 1;
    }

    @Override
    public APIResponder<CustomerComprehensiveResponseDto> fetchCustomerComprehensive(Long customerId) {
        return handledAPIResponse(() -> {
            Optional<Customer> customerOptional = customerRepository.findById(customerId);
            if (customerOptional.isEmpty()) {
                return APIResponder.error(HttpStatus.NOT_FOUND, "No customer found");
            }

            // vat exemption document
            Optional<CustomerDocument> customerDocumentVAT = customerDocumentRepository.findByCustomerIdAndDocumentType(customerId, CustomerDocumentType.VAT_EXEMPTION);
            Long vatExemptionFileId = customerDocumentVAT.map(customerDocument -> customerDocument.toDTO().getFileId()).orElse(null);

            Customer customer = customerOptional.get();
            CustomerComprehensiveResponseDto responseDto = CustomerComprehensiveResponseDto.builder()
             .accounts(mapToAccountDtos(customer.getAccounts()))
             .additionalInfo(mapToAdditionalInfoDto(customer))
             .contactInfo(mapToContactInfoDto(customer))
             .employmentInfo(mapToEmploymentInfoDto(customer))
             .generalInfo(mapToGeneralInfoDto(customer))
             .identities(mapToIdentityDtos(customer.getIdentifications()))
             .residentialAddress(mapToResidentialAddressDto(customer))
             .isVATExempted(customer.getIsVATExempted())
             .vatExemptionFileId(vatExemptionFileId)
             .build();

            return APIResponder.ok("Customer comprehensive data fetched successfully", responseDto);
        });
    }

    @Override
    public APIResponder<Object> searchCustomer(SearchCustomerDto searchCustomerDto) {
        return handledAPIResponse(() -> {
            Customer customer;
            String validationError = searchCustomerDto.validate();
            if (validationError != null) {
                return APIResponder.error(HttpStatus.BAD_REQUEST, validationError);
            }

            Optional<Customer> customerOptional = searchCustomerFromDB(searchCustomerDto);
            if (customerOptional.isPresent()) {
                customer = customerOptional.get();
                List<PhoneNumber> phoneNumbers = customer.getPhoneNumbers();
                List<Account> accounts = customer.getAccounts();
                List<String> phones = phoneNumbers.stream().map(PhoneNumber::getNumber).toList();

                Optional<PhoneNumber> primaryPhoneOpt = phoneNumbers.stream().findFirst();
                Optional<Account> primaryAccountOpt = accounts.stream().filter(account -> account.getAccountNumber().equals(searchCustomerDto.getAccountNumber())).findAny();
                CustomerDTO customerDTO = customer.toDTO();
                customerDTO.setBancassuranceCustomer(true);

                ExistsBy existsBy = getExistsBy(searchCustomerDto, accounts, phones);

                primaryAccountOpt.ifPresent(account -> customerDTO.setAccountNumber(account.getAccountNumber()));

                primaryPhoneOpt.ifPresent(phone -> customerDTO.setPrimaryPhone(WebUtils.formatPhoneNumber(phone.getNumber())));

                customerDTO.setExistsBy(existsBy);

                return APIResponder.ok("Customer Found", customerDTO);
            }

            log.info("No customer found in the database, proceeding to external search.");
            return searchCustomerExternallyInternal(searchCustomerDto, true);
        });
    }

    @Override
    public APIResponder<Object> searchCustomersFromNmb(SearchCustomerDto searchCustomerDto) {
        return handledAPIResponse(() -> {
            String validationError = searchCustomerDto.validate();
            if (validationError != null) {
                return APIResponder.error(HttpStatus.BAD_REQUEST, validationError);
            }

            return searchCustomerExternallyInternal(searchCustomerDto, false);
        });
    }

    private APIResponder<Object> searchCustomerExternallyInternal(SearchCustomerDto searchCustomerDto, boolean allowOthersNotFoundResponse) {
        SearchType searchType = searchCustomerDto.getSearchType();

        switch (searchType) {
            case NMB -> {
                log.info("Searching customer directly from NMB using external lookup for account number: {}", searchCustomerDto.getAccountNumber());
                return buildNmbAccountResponse(searchCustomerDto.getAccountNumber());
            }
            case NIDA -> {
                log.info("Searching customer directly from NIDA using external lookup for NIN: {}", searchCustomerDto.getNin());
                var nidaPersonData = searchCustomerDetailsFromNida(searchCustomerDto);
                if (nidaPersonData != null) {
                    log.info("Customer found from NIDA with details: {}", nidaPersonData);
                    return APIResponder.ok("Customer Found from NIDA", nidaPersonData);
                }
                return APIResponder.error(HttpStatus.NOT_FOUND, "NIN not found from NIDA.");
            }
            case OTHERS -> {
                if (!allowOthersNotFoundResponse) {
                    return APIResponder.error(HttpStatus.BAD_REQUEST, "External search is only supported for NMB and NIDA search types.");
                }

                log.info("OTHERS search completed - customer not found in database. idType: {}, idNumber: {}, phoneNumber: {}",
                 searchCustomerDto.getIdType(), searchCustomerDto.getIdNumber(), searchCustomerDto.getPhoneNumber1());

                CustomerDTO notFoundResponse = CustomerDTO.builder()
                 .isBancassuranceCustomer(false)
                 .build();

                return APIResponder.ok("Customer not found in bancassurance system", notFoundResponse);
            }
            default -> throw new IllegalStateException("Unexpected value: " + searchType);
        }
    }

    @Override
    public APIResponder<CustomersStatsResponseDto> getCustomersStatistics() {
        return handledAPIResponse(() -> {
            LocalDateTime monthStart = startOfCurrentMonth();
            LocalDateTime quarterStart = startOfCurrentQuarter();

            CustomersStatsResponseDto customersStats = CustomersStatsResponseDto.builder()
             .residents(buildSegmentStats(CustomerSegment.RESIDENTS, monthStart, quarterStart))
             .foreigners(buildSegmentStats(CustomerSegment.FOREIGNERS, monthStart, quarterStart))
             .incompleteKyc(buildSegmentStats(CustomerSegment.INCOMPLETE_KYC, monthStart, quarterStart))
             .groups(buildSegmentStats(CustomerSegment.GROUPS, monthStart, quarterStart))
             .organizations(buildSegmentStats(CustomerSegment.ORGANIZATIONS, monthStart, quarterStart))
             .build();
            return APIResponder.ok("Statistics retrieved successfully", customersStats);
        });
    }

    @Override
    public APIResponder<CustomersStatsResponseDto.CustomerTypeStatsDto> getCustomerSegmentStatistics(String segment) {
        return handledAPIResponse(() -> {
            CustomerSegment customerSegment = CustomerSegment.fromString(segment);
            if (customerSegment == null) {
                return APIResponder.error(HttpStatus.BAD_REQUEST, "Invalid customer segment");
            }

            return APIResponder.ok("Statistics retrieved successfully",
             buildSegmentStats(customerSegment, startOfCurrentMonth(), startOfCurrentQuarter()));
        });
    }

    private CustomersStatsResponseDto.CustomerTypeStatsDto buildSegmentStats(CustomerSegment segment, LocalDateTime monthStart, LocalDateTime quarterStart) {
        SegmentTrendStatsProjection trend = resolveSegmentTrend(segment, monthStart, quarterStart);
        return CustomersStatsResponseDto.CustomerTypeStatsDto.builder()
         .totalCustomers(trend.getTotalCustomers())
         .totalCustomersAddedThisMonth(trend.getTotalCustomersAddedThisMonth())
         .totalCustomersAddedThisQuarter(trend.getTotalCustomersAddedThisQuarter())
         .build();
    }

    private SegmentTrendStatsProjection resolveSegmentTrend(CustomerSegment segment, LocalDateTime monthStart, LocalDateTime quarterStart) {
        return switch (segment) {
            case RESIDENTS ->
             customerRepository.completeIndividualTrend(ClientType.INDIVIDUAL, false, CustomerStatus.ACTIVE, monthStart, quarterStart);
            case FOREIGNERS ->
             customerRepository.completeIndividualTrend(ClientType.INDIVIDUAL, true, CustomerStatus.ACTIVE, monthStart, quarterStart);
            case INCOMPLETE_KYC ->
             customerRepository.incompleteIndividualTrend(ClientType.INDIVIDUAL, CustomerStatus.PENDING, monthStart, quarterStart);
            case GROUPS -> groupRepository.groupTrend(monthStart, quarterStart);
            case ORGANIZATIONS -> organizationRepository.organizationTrend(monthStart, quarterStart);
        };
    }

    @Override
    public APIResponder<List<AccountDto>> fetchCustomerAccounts(Long customerId) {
        return handledAPIResponse(() -> {
            findCustomerById(customerId);

            List<Account> accounts = accountService.fetchCustomerAccounts(customerId);

            List<AccountDto> accountDtoList = accounts.stream().map(Account::toDTO).toList();

            return APIResponder.ok("Accounts fetched successfully", accountDtoList);
        });
    }

    @Override
    public APIResponder<AccountDto> createCustomerAccount(Long customerId, AccountRequestDto accountRequestDto) {
        return handledAPIResponse(() -> {
            Customer existingCustomer = findCustomerById(customerId);

            Optional<Account> existingAccount = accountService.findByAccountNumber(accountRequestDto.getAccountNumber());

            if (existingAccount.isPresent()) {
                return APIResponder.error(HttpStatus.CONFLICT, "Account with this account number already exists.");
            }

            Account account = accountRequestDto.toAccount(existingCustomer);
            account.setCustomer(existingCustomer);

            Account savedAccount = accountService.save(account);

            // Audit the action
            audit(username -> AuditTrailRequest.create(AccessControlUtils.getCurrentUsername(), savedAccount, "Created a new account" + FOR_CUSTOMER_ID + customerId));

            return APIResponder.created("Account created successfully", savedAccount.toDTO());
        });
    }

    @Override
    public APIResponder<AccountDto> updateCustomerAccount(Long customerId, Long accountId, AccountRequestDto accountRequestDto) {
        return handledAPIResponse(() -> {
            Customer customer = findCustomerById(customerId);
            Account targetAccount = accountService.fetchCustomerAccountById(customerId, accountId)
             .orElseThrow(() -> new ResourceNotFoundException(ACCOUNT_NOT_FOUND_WITH_ID + accountId));

            String accountNumber = normalizedAccountNumber(accountRequestDto);
            if (accountNumber == null) {
                return APIResponder.error(HttpStatus.BAD_REQUEST, "Account number cannot be blank");
            }

            APIResponder<Object> conflictError = validateAccountOwnership(customerId, accountNumber, targetAccount);
            if (conflictError != null) {
                return APIResponder.error(HttpStatus.CONFLICT, "Account number already in use.");
            }

            updateAccount(targetAccount, accountRequestDto, customer, accountNumber);

            audit(username -> AuditTrailRequest.create(
             AccessControlUtils.getCurrentUsername(),
             targetAccount,
             "Updated account ID: " + accountId + FOR_CUSTOMER_ID + customerId
            ));

            return APIResponder.ok("Account updated successfully", targetAccount.toDTO());
        });
    }

    @Override
    public APIResponder<AccountDto> refreshCustomerAccount(Long customerId, Long accountId) {
        return handledAPIResponse(() -> {
            findCustomerById(customerId);
            Account targetAccount = accountService.fetchCustomerAccountById(customerId, accountId)
             .orElseThrow(() -> new ResourceNotFoundException(ACCOUNT_NOT_FOUND_WITH_ID + accountId));

            String accountNumber = trimToNull(targetAccount.getAccountNumber());
            if (accountNumber == null) {
                return APIResponder.error(HttpStatus.BAD_REQUEST, "Account has no account number to refresh");
            }

            NmbAccountResponse.NmbCustomerData nmbAccount;
            try {
                nmbAccount = nmbAccountDetailsService.getAccountDetailsRequest(accountNumber);
            } catch (ResourceNotFoundException | InterServiceException ex) {
                log.warn("Failed to refresh account {} from NMB: {}", accountNumber, ex.getMessage());
                return nmbLookupError(ex);
            }
            applyRefreshedAccountDetails(targetAccount, nmbAccount);
            accountService.save(targetAccount);

            audit(username -> AuditTrailRequest.create(
             AccessControlUtils.getCurrentUsername(),
             targetAccount,
             "Refreshed account ID: " + accountId + FOR_CUSTOMER_ID + customerId
            ));

            return APIResponder.ok("Account refreshed successfully", targetAccount.toDTO());
        });
    }

    private void applyRefreshedAccountDetails(Account targetAccount, NmbAccountResponse.NmbCustomerData nmbAccount) {
        targetAccount.setAccountNumber(nmbAccount.getAccountNumber());
        targetAccount.setBranchCode(nmbAccount.getBranchCode());
        targetAccount.setBankName("NMB");
        targetAccount.setAccountClass(nmbAccount.getAccountClass());

        String accountHolderName = Stream.of(
          nmbAccount.getFirstName(),
          nmbAccount.getMiddleName(),
          nmbAccount.getLastName()
         )
         .filter(org.springframework.util.StringUtils::hasText)
         .map(String::trim)
         .collect(Collectors.joining(" "));
        if (org.springframework.util.StringUtils.hasText(accountHolderName)) {
            targetAccount.setAccountHolderName(accountHolderName);
        }
    }

    private Customer findCustomerById(Long customerId) {
        return customerRepository.findById(customerId)
         .orElseThrow(() -> new ResourceNotFoundException("Customer not found with ID: " + customerId));
    }

    @Override
    public APIResponder<Object> verifyCustomerAccount(Long customerId, Long accountId, AccountVerificationRequest accountVerificationRequest) {
        return handledAPIResponse(() -> {
            log.info("Verifying account for customer with ID: {} and account ID: {}", customerId, accountId);
            Optional<Customer> customer = customerRepository.findById(customerId);

            if (customer.isEmpty()) {
                return APIResponder.error(HttpStatus.NOT_FOUND, "Customer not found with ID: " + customerId);
            }

            Optional<Account> account = accountService.fetchCustomerAccountById(customerId, accountId);

            if (account.isEmpty()) {
                return APIResponder.error(HttpStatus.NOT_FOUND, ACCOUNT_NOT_FOUND_WITH_ID + accountId);
            }

            Account existingAccount = account.get();

            if (existingAccount.isVerified()) {
                return APIResponder.error(HttpStatus.BAD_REQUEST, "Account is already verified.");
            }

            String accountNumber = existingAccount.getAccountNumber();

            Map<String, Object> bodyContent = accountVerificationRequest.toVerificationReq(accountNumber);

            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("source", source);
            requestBody.put("channelReference", channelReference);
            requestBody.put("body", bodyContent);

            var response = gatewayXClient.verifyAccountNumber(requestBody, GatewayXClientResponse.class);

            if (response == null || !response.isSuccessful()) {
                throw new InterServiceException("Failed to verify account number: " + accountNumber);
            }

            existingAccount.setVerified(Boolean.TRUE);
            accountService.save(existingAccount);

            // Audit the action
            audit(username -> AuditTrailRequest.create(AccessControlUtils.getCurrentUsername(), existingAccount, "Verified account ID: " + accountId + FOR_CUSTOMER_ID + customerId));

            return APIResponder.ok("Account verified successfully");
        });
    }

    @Override
    public APIResponder<Object> updateCustomerInformation(Long customerId, CustomerRequestDto customerRequestDto) {
        Optional<Customer> customer = customerRepository.findCustomerWithAllRelations(customerId);
        if (customer.isEmpty()) return APIResponder.error(HttpStatus.NOT_FOUND, CUSTOMER_NOT_FOUND_ERROR_MESSAGE);

        Long fileId = customerRequestDto.getFileId();
        String idFileUrl;

        APIResponder<Object> validationError = validateUniqueness(customerId, customerRequestDto);
        if (validationError != null) return validationError;

        Customer existingCustomer = customer.get();

        boolean isIdNumberChanged = !Objects.equals(existingCustomer.getIdentifications().stream().findFirst().map(Identification::getIdNumber).orElse(null),
         customerRequestDto.getIdentities().stream().findFirst().map(CustomerRequestDto.Identity::getIdNumber).orElse(null));

        boolean isNameChanged = !Objects.equals(existingCustomer.getFirstName(), customerRequestDto.getGeneralInfo().getFirstName()) ||
         !Objects.equals(existingCustomer.getLastName(), customerRequestDto.getGeneralInfo().getLastName()) ||
         !Objects.equals(existingCustomer.getMiddleName(), customerRequestDto.getGeneralInfo().getMiddleName());

        if ((isNameChanged || isIdNumberChanged) && fileId == null) {
            return APIResponder.error(HttpStatus.EXPECTATION_FAILED, "Customer information cannot be updated, please provide id proof.");
        }

        Ward ward = fetchWardById(customerRequestDto.getResidentialAddress().getWardId());
        Nationality nationality = getNationalityById(customerRequestDto.getGeneralInfo().getNationality());
        boolean isVATExemption = customerRequestDto.getVatExemptionFileId() != null;

        // customer basic info
        existingCustomer.setUpdatedBy(Objects.requireNonNull(AccessControlUtils.getCurrentUser()).getName());
        existingCustomer.setFirstName(customerRequestDto.getGeneralInfo().getFirstName());
        existingCustomer.setMiddleName(customerRequestDto.getGeneralInfo().getMiddleName());
        existingCustomer.setLastName(customerRequestDto.getGeneralInfo().getLastName());
        existingCustomer.setClientTitle(customerRequestDto.getGeneralInfo().getClientTitle());
        existingCustomer.setMaritalStatus(customerRequestDto.getGeneralInfo().getMaritalStatus());
        existingCustomer.setGender(customerRequestDto.getGeneralInfo().getGender());
        existingCustomer.setNationality(nationality);
        existingCustomer.setStatus(CustomerStatus.ACTIVE);
        existingCustomer.setHasCompleteKyc(Boolean.TRUE);
        existingCustomer.setIsVATExempted(isVATExemption);
        existingCustomer.setPlaceOfBirth(customerRequestDto.getAdditionalInfo().getPlaceOfBirth());
        existingCustomer.setDateOfBirth(toDate(customerRequestDto.getGeneralInfo().getDateOfBirth()));
        existingCustomer.setDisabilityStatus(customerRequestDto.getAdditionalInfo().getDisabilityStatus());
        existingCustomer.setRelatedPartyAndRelationship(customerRequestDto.getAdditionalInfo().getRelatedPartyAndRelationship());

        if (fileId == null) {
            idFileUrl = existingCustomer.getIdPdfUrl();
        } else {
            MediaUploadResponse mediaUploadResponse = mediaServiceClient.getMediaById(fileId);
            if (isInValidMediaType(mediaUploadResponse.getFileType())) {
                return APIResponder.error(HttpStatus.BAD_REQUEST, "Invalid file type. Only PDF, JPEG, and PNG are allowed.");
            }
            idFileUrl = mediaUploadResponse.getUrl();
        }

        existingCustomer.setIdPdfUrl(idFileUrl);

        if (isNameChanged) {
            String newUsername = generateUsername(customerRequestDto.getGeneralInfo().getFirstName(), customerRequestDto.getGeneralInfo().getLastName());
            existingCustomer.setUsername(newUsername);
        }
        var updatedCustomer = customerRepository.save(existingCustomer);

        // customer employment info
        EmploymentInfo existingEmpInfo = existingCustomer.getEmploymentInfo();

        if (existingEmpInfo == null) {
            existingEmpInfo = new EmploymentInfo();
            existingEmpInfo.setCustomer(existingCustomer);
        }

        EmploymentInfo updatedEmploymentInfo = customerRequestDto.toEmploymentInfo();
        existingEmpInfo.setOccupation(updatedEmploymentInfo.getOccupation());
        existingEmpInfo.setEmployerName(updatedEmploymentInfo.getEmployerName());
        existingEmpInfo.setEmploymentStatus(updatedEmploymentInfo.getEmploymentStatus());
        existingEmpInfo.setEmploymentDuration(updatedEmploymentInfo.getEmploymentDuration());
        existingEmpInfo.setEmployerContact(updatedEmploymentInfo.getEmployerContact());
        employmentInfoRepository.save(existingEmpInfo);

        CustomerRequestDto.ResidentialAddressDto residentialAddress = customerRequestDto.getResidentialAddress();
        Address address = existingCustomer.getAddresses().stream().filter(a -> a.getAddressType().equals(AddressType.PRIMARY)).findFirst().orElse(null);

        if (address != null) {
            address.setPostalAddress(residentialAddress.getPostalAddress());
            address.setHouseNumber(residentialAddress.getHouseNumber());
            address.setStreet(residentialAddress.getStreet());
            address.setWard(ward);
            addressRepository.save(address);
        } else {
            Address newAddress = residentialAddress.toAddress();
            newAddress.setCustomer(existingCustomer);
            newAddress.setWard(ward);

            addressRepository.save(newAddress);
        }

        // customer email addresses
        updateOrCreateEmailAddress(customerId, existingCustomer, EmailType.PRIMARY, customerRequestDto.getContactInfo().getPrimaryEmail());
        updateOrCreateEmailAddress(customerId, existingCustomer, EmailType.SECONDARY, customerRequestDto.getContactInfo().getSecondaryEmail());
        updateOrCreateEmailAddress(customerId, existingCustomer, EmailType.OTHER, customerRequestDto.getContactInfo().getTertiaryEmail());

        // customer phone numbers
        updateOrCreatePhoneNumbers(customerId, existingCustomer, PhoneType.PRIMARY, customerRequestDto.getContactInfo().getPrimaryPhone());
        updateOrCreatePhoneNumbers(customerId, existingCustomer, PhoneType.SECONDARY, customerRequestDto.getContactInfo().getSecondaryPhone());
        updateOrCreatePhoneNumbers(customerId, existingCustomer, PhoneType.OTHER, customerRequestDto.getContactInfo().getTertiaryPhone());

        // customer accounts
        APIResponder<Object> accountUpdateError = updateOrCreateCustomerAccounts(customerId, existingCustomer, customerRequestDto.getAccounts());
        if (accountUpdateError != null) {
            return accountUpdateError;
        }

        // customer information
        CustomerRequestDto.Identity identity = customerRequestDto.getIdentities().stream().findFirst().orElse(null);
        Identification identification = existingCustomer.getIdentifications().stream()
         .findFirst()
         .orElse(null);

        updateCustomerIds(identity, identification, idFileUrl, existingCustomer);

        // Audit the action
        audit(username -> AuditTrailRequest.update(AccessControlUtils.getCurrentUsername(), existingCustomer, "Updated customer information" + FOR_CUSTOMER_ID + customerId, updatedCustomer));

        return APIResponder.ok("Customer information updated successfully", existingCustomer.toDTO());
    }

    private APIResponder<Object> updateOrCreateCustomerAccounts(Long customerId, Customer customer, List<AccountRequestDto> accountRequests) {
        if (accountRequests == null || accountRequests.isEmpty()) {
            return null;
        }

        List<Account> existingAccounts = accountService.fetchCustomerAccounts(customerId);
        APIResponder<Object> duplicateAccountsError = validateUniqueAccountNumbers(accountRequests);
        if (duplicateAccountsError != null) {
            return duplicateAccountsError;
        }

        Map<Long, Account> byId = mapAccountsById(existingAccounts);
        Map<String, Account> byNumber = mapAccountsByNumber(existingAccounts);

        for (AccountRequestDto request : accountRequests) {
            APIResponder<Object> processingError = processSingleAccountRequest(
             customerId,
             customer,
             request,
             byId,
             byNumber
            );
            if (processingError != null) {
                return processingError;
            }
        }

        return null;
    }

    private APIResponder<Object> processSingleAccountRequest(Long customerId,
                                                             Customer customer,
                                                             AccountRequestDto request,
                                                             Map<Long, Account> byId,
                                                             Map<String, Account> byNumber) {
        String accountNumber = normalizedAccountNumber(request);
        if (accountNumber == null) {
            return null;
        }

        Account targetAccount = resolveTargetAccount(request, byId, byNumber);
        APIResponder<Object> targetValidationError = validateAccountTarget(request, targetAccount);
        if (targetValidationError != null) {
            return targetValidationError;
        }

        APIResponder<Object> conflictError = validateAccountOwnership(customerId, accountNumber, targetAccount);
        if (conflictError != null) {
            return conflictError;
        }

        persistAccountChange(customer, request, accountNumber, targetAccount, byId, byNumber);
        return null;
    }

    private APIResponder<Object> validateAccountTarget(AccountRequestDto request, Account targetAccount) {
        if (request.getId() != null && targetAccount == null) {
            return APIResponder.error(HttpStatus.NOT_FOUND, ACCOUNT_NOT_FOUND_WITH_ID + request.getId());
        }
        return null;
    }

    private void persistAccountChange(Customer customer,
                                      AccountRequestDto request,
                                      String accountNumber,
                                      Account targetAccount,
                                      Map<Long, Account> byId,
                                      Map<String, Account> byNumber) {
        if (targetAccount == null) {
            Account saved = createCustomerAccount(customer, request);
            trackSavedAccount(byId, byNumber, saved);
            return;
        }

        updateAccount(targetAccount, request, customer, accountNumber);
    }

    private APIResponder<Object> validateUniqueAccountNumbers(List<AccountRequestDto> accountRequests) {
        Set<String> accountNumbers = new HashSet<>();
        for (AccountRequestDto request : accountRequests) {
            String accountNumber = normalizedAccountNumber(request);
            if (accountNumber != null && !accountNumbers.add(accountNumber)) {
                return APIResponder.error(HttpStatus.BAD_REQUEST, "Accounts must have unique account numbers");
            }
        }
        return null;
    }

    private Map<Long, Account> mapAccountsById(List<Account> accounts) {
        return accounts.stream()
         .collect(Collectors.toMap(Account::getId, account -> account, (left, right) -> left));
    }

    private Map<String, Account> mapAccountsByNumber(List<Account> accounts) {
        return accounts.stream()
         .filter(account -> account.getAccountNumber() != null)
         .collect(Collectors.toMap(Account::getAccountNumber, account -> account, (left, right) -> left));
    }

    private String normalizedAccountNumber(AccountRequestDto request) {
        if (request == null || request.getAccountNumber() == null) {
            return null;
        }
        String normalized = request.getAccountNumber().trim();
        return normalized.isBlank() ? null : normalized;
    }

    private Account resolveTargetAccount(AccountRequestDto request, Map<Long, Account> accountsById, Map<String, Account> accountsByNumber) {
        if (request.getId() != null) {
            return accountsById.get(request.getId());
        }
        return accountsByNumber.get(request.getAccountNumber().trim());
    }

    private APIResponder<Object> validateAccountOwnership(Long customerId, String accountNumber, Account targetAccount) {
        Optional<Account> accountWithSameNumber = accountService.findByAccountNumber(accountNumber);
        if (accountWithSameNumber.isEmpty()) {
            return null;
        }

        Account matched = accountWithSameNumber.get();
        boolean belongsToCurrentCustomer = matched.getCustomer() != null
         && Objects.equals(matched.getCustomer().getId(), customerId);
        boolean sameAccountRecord = targetAccount != null && Objects.equals(matched.getId(), targetAccount.getId());
        if (belongsToCurrentCustomer || sameAccountRecord) {
            return null;
        }

        return APIResponder.error(HttpStatus.CONFLICT, "Account number already in use.");
    }

    private Account createCustomerAccount(Customer customer, AccountRequestDto request) {
        Account newAccount = request.toAccount(customer);
        newAccount.setCustomer(customer);
        return accountService.save(newAccount);
    }

    private void trackSavedAccount(Map<Long, Account> accountsById, Map<String, Account> accountsByNumber, Account saved) {
        accountsById.put(saved.getId(), saved);
        accountsByNumber.put(saved.getAccountNumber(), saved);
    }

    private void updateAccount(Account targetAccount, AccountRequestDto request, Customer customer, String accountNumber) {
        targetAccount.setAccountNumber(accountNumber);
        targetAccount.setAccountType(request.getAccountType());
        targetAccount.setCurrencyType(request.getCurrency());
        targetAccount.setAccountClass(defaultIfBlank(request.getAccountClass(), targetAccount.getAccountClass()));
        targetAccount.setBankName(defaultIfBlank(request.getBankName(), targetAccount.getBankName()));
        targetAccount.setAccountHolderName(
         request.getAccountHolderName() == null || request.getAccountHolderName().isBlank()
          ? customer.getFullName()
          : request.getAccountHolderName()
        );
        accountService.save(targetAccount);
    }

    private APIResponder<Object> validateUniqueness(Long customerId, CustomerRequestDto customerRequestDto) {
        List<String> allPhoneNumbers = extractAllPhoneNumbers(customerRequestDto);
        var existingCustomerWithPhone = customerRepository.findByPhoneNumbersExcludingCustomer(allPhoneNumbers, customerId);
        if (existingCustomerWithPhone.isPresent()) {
            return buildCustomerConflictResponse(existingCustomerWithPhone.get(), MATCHED_BY_PHONE);
        }

        List<String> identificationNumbers = extractIdentificationNumbers(customerRequestDto);
        var existingCustomerWithId = customerRepository.findByIdNumbersExcludingCustomer(identificationNumbers, customerId);
        if (existingCustomerWithId.isPresent()) {
            return buildCustomerConflictResponse(existingCustomerWithId.get(), MATCHED_BY_ID);
        }

        Optional<OrganizationIdentityConflict> organizationConflict = findOrganizationByIdentification(
         extractIdentityValues(identificationNumbers, customerRequestDto.getIdentities())
        );
        if (organizationConflict.isPresent()) {
            return buildOrganizationConflictResponse(organizationConflict.get());
        }

        List<String> accountNumbers = extractAccountNumbers(customerRequestDto);
        var existingCustomerWithAccount = customerRepository.findByAccountNumbersExcludingCustomer(accountNumbers, customerId);
        return existingCustomerWithAccount.map(customer -> buildCustomerConflictResponse(customer, MATCHED_BY_ACCOUNT)).orElse(null);

    }

    private void savePhoneNumber(Customer customer, String rawPhoneNumber, PhoneType phoneType) {
        String phoneNumber = extractDigitsOnly(rawPhoneNumber);
        if (phoneNumber.isEmpty()) {
            return;
        }

        PhoneNumber phone = PhoneNumber.builder()
         .number(phoneNumber)
         .phoneType(phoneType)
         .customer(customer)
         .build();
        phoneNumberRepository.save(phone);
    }

    private List<String> extractAllPhoneNumbers(CustomerRequestDto customerRequestDto) {
        String primaryPhone = extractDigitsOnly(customerRequestDto.getContactInfo().getPrimaryPhone());
        String secondaryPhone = extractDigitsOnly(customerRequestDto.getContactInfo().getSecondaryPhone());
        String tertiaryPhone = extractDigitsOnly(customerRequestDto.getContactInfo().getTertiaryPhone());

        return Stream.of(primaryPhone, secondaryPhone, tertiaryPhone)
         .filter(p -> !p.isEmpty())
         .toList();
    }

    private List<String> extractIdentificationNumbers(CustomerRequestDto customerRequestDto) {
        return customerRequestDto.getIdentities().stream()
         .map(CustomerRequestDto.Identity::getIdNumber)
         .map(this::normalizeIdentityNumber)
         .filter(Objects::nonNull)
         .toList();
    }

    private List<IdentityValue> extractIdentityValues(List<String> normalizedIdentityNumbers,
                                                      List<CustomerRequestDto.Identity> identities) {
        if (identities == null || identities.isEmpty()) {
            return List.of();
        }

        List<IdentityValue> identityValues = new ArrayList<>();
        for (CustomerRequestDto.Identity identity : identities) {
            String normalizedIdNumber = identity == null ? null : normalizeIdentityNumber(identity.getIdNumber());
            boolean isTrackedIdentity = identity != null
             && identity.getIdType() != null
             && normalizedIdNumber != null
             && normalizedIdentityNumbers.contains(normalizedIdNumber);
            if (isTrackedIdentity) {
                identityValues.add(new IdentityValue(identity.getIdType(), normalizedIdNumber));
            }
        }

        return identityValues;
    }

    private List<String> extractAccountNumbers(CustomerRequestDto customerRequestDto) {
        return customerRequestDto.getAccounts().stream()
         .map(AccountRequestDto::getAccountNumber)
         .filter(Objects::nonNull)
         .map(String::trim)
         .filter(accountNumber -> !accountNumber.isBlank())
         .toList();
    }

    private Optional<Customer> findCustomerByIdentification(List<String> identificationNumbers) {
        for (String identificationNumber : identificationNumbers) {
            Optional<Customer> matchedCustomer = identificationRepository.findCustomerByIdNumber(identificationNumber);
            if (matchedCustomer.isPresent()) {
                return matchedCustomer;
            }
        }
        return Optional.empty();
    }

    private Optional<Customer> findCustomerByPhone(List<String> phoneNumbers) {
        for (String phoneNumber : phoneNumbers) {
            Optional<Customer> matchedCustomer = phoneNumberRepository.findCustomerByNumber(phoneNumber);
            if (matchedCustomer.isPresent()) {
                return matchedCustomer;
            }
        }
        return Optional.empty();
    }

    private Optional<OrganizationIdentityConflict> findOrganizationByIdentification(List<IdentityValue> identities) {
        for (IdentityValue identity : identities) {
            Optional<Identification> matchedIdentification = identificationRepository.findByOrganizationIdNumber(
             identity.idType(),
             identity.idNumber()
            );
            if (matchedIdentification.isPresent() && matchedIdentification.get().getOrganization() != null) {
                return Optional.of(new OrganizationIdentityConflict(matchedIdentification.get().getOrganization(), identity));
            }
        }
        return Optional.empty();
    }

    private String normalizeIdentityNumber(String idNumber) {
        if (idNumber == null) {
            return null;
        }

        String normalized = idNumber.trim().replaceAll("\\s+", "");
        return normalized.isBlank() ? null : normalized;
    }

    @SuppressWarnings("java:S2143") // boundary adapter: Customer.dateOfBirth is still java.util.Date
    private Date toDate(LocalDate localDate) {
        return localDate != null
         ? Date.from(localDate.atStartOfDay(ZoneId.systemDefault()).toInstant())
         : null;
    }

    private APIResponder<Object> buildCustomerConflictResponse(Customer customer, String matchedBy) {
        return APIResponder.ok(
         buildCustomerConflictMessage(customer, matchedBy),
         buildCustomerOnboardingConflictResponse(customer.getId(), matchedBy)
        );
    }

    private APIResponder<Object> buildOrganizationConflictResponse(OrganizationIdentityConflict conflict) {
        Organization organization = conflict.organization();
        IdentityValue identity = conflict.identity();

        return APIResponder.ok(
         buildOrganizationConflictMessage(identity.idType()),
         OrganizationIdentificationSearchResultDto.builder()
          .exists(true)
          .idType(identity.idType())
          .idNumber(identity.idNumber())
          .matchedBy(identity.idType() == IdType.TIN ? "TIN" : "ORGANIZATION_IDENTIFICATION")
          .organizationId(organization.getId())
          .organizationName(organization.getName())
          .organizationReference(organization.getReference())
          .build()
        );
    }

    private String buildCustomerConflictMessage(Customer customer, String matchedBy) {
        String customerName = valueOrDefault(trimToNull(customer.getFullName()));
        String customerNumber = valueOrDefault(trimToNull(customer.getUserNumber()));

        if (MATCHED_BY_ACCOUNT_PHONE_ID.equals(matchedBy)) {
            return String.format(CUSTOMER_MULTI_CONFLICT_MESSAGE_TEMPLATE, customerName, customerNumber);
        }

        String fieldLabel = switch (matchedBy) {
            case MATCHED_BY_ACCOUNT -> "Account number";
            case MATCHED_BY_PHONE -> "Phone number";
            case MATCHED_BY_ID -> "ID number";
            default -> "Customer details";
        };

        return String.format(CUSTOMER_CONFLICT_MESSAGE_TEMPLATE, fieldLabel, customerName, customerNumber);
    }

    private String buildOrganizationConflictMessage(IdType idType) {
        String fieldLabel = idType == IdType.TIN ? "TIN number" : "ID number";
        return String.format(ORGANIZATION_CONFLICT_MESSAGE_TEMPLATE, fieldLabel);
    }

    @Override
    public CustomerOnboardingConflictResponseDto buildCustomerOnboardingConflictResponse(Long customerId, String matchedBy) {
        Customer customer = findCustomerById(customerId);
        CustomerResponseDto customerResponse = buildCustomerResponse(customerId);
        List<String> phoneNumbers = customerResponse != null && customerResponse.getPhoneNumbers() != null
         ? customerResponse.getPhoneNumbers().stream()
         .map(PhoneNumberDto::getPhoneNumber)
         .toList()
         : List.of();
        List<AccountDto> accounts = customerResponse != null && customerResponse.getAccounts() != null
         ? customerResponse.getAccounts()
         : List.of();
        List<IdentificationDto> identities = customerResponse != null && customerResponse.getIdentities() != null
         ? customerResponse.getIdentities()
         : List.of();

        return CustomerOnboardingConflictResponseDto.builder()
         .accountMatch(hasAccountMatch(matchedBy))
         .phoneMatch(hasPhoneMatch(matchedBy))
         .idMatch(hasIdMatch(matchedBy))
         .matchedBy(matchedBy)
         .customer(CustomerOnboardingConflictResponseDto.ExistingCustomerDto.builder()
          .existingCustomerId(customerId)
          .customerNumber(customer.getUserNumber())
          .customerType(customer.getClientType())
          .fullName(customer.getFullName())
          .primaryPhone(customerResponse != null ? customerResponse.getPrimaryPhone() : null)
          .phoneNumbers(phoneNumbers)
          .accounts(accounts)
          .identities(identities)
          .build())
         .build();
    }

    private boolean hasAccountMatch(String matchedBy) {
        return MATCHED_BY_ACCOUNT.equals(matchedBy) || MATCHED_BY_ACCOUNT_PHONE_ID.equals(matchedBy);
    }

    private boolean hasPhoneMatch(String matchedBy) {
        return MATCHED_BY_PHONE.equals(matchedBy) || MATCHED_BY_ACCOUNT_PHONE_ID.equals(matchedBy);
    }

    private boolean hasIdMatch(String matchedBy) {
        return MATCHED_BY_ID.equals(matchedBy) || MATCHED_BY_ACCOUNT_PHONE_ID.equals(matchedBy);
    }

    private PhoneNumberDto toPhoneNumberDto(PhoneNumber phoneNumber) {
        PhoneNumberDto dto = phoneNumber.toDTO();
        dto.setPhoneNumber(phoneNumber.getNumber());
        return dto;
    }

    private String currentAuditBranchDetails() {
        PrincipalUser currentUser = AccessControlUtils.getCurrentUser();
        if (currentUser == null) {
            return "";
        }

        String branchCode = trimToNull(currentUser.getBusinessUnitCode());
        String branchName = trimToNull(currentUser.getBusinessUnitName());
        if (branchCode == null && branchName == null) {
            return "";
        }

        return " [branchCode=" + valueOrDefault(branchCode) + ", branchName=" + valueOrDefault(branchName) + "]";
    }

    private String valueOrDefault(String value) {
        return value != null ? value : "-";
    }

    @Override
    @Transactional
    public APIResponder<CustomerDTO> updateCustomerMinimalInformation(Long customerId, UpdateCustomerMinimalRequestDto patchDto) {

        Customer existingCustomer = customerRepository.findById(customerId).orElse(null);
        if (existingCustomer == null) {
            return APIResponder.error(HttpStatus.NOT_FOUND, CUSTOMER_NOT_FOUND_ERROR_MESSAGE);
        }

        if (Objects.nonNull(patchDto.getDateOfBirth())) {
            existingCustomer.setDateOfBirth(patchDto.getDateOfBirth());
        }
        if (Objects.nonNull(patchDto.getGender())) {
            existingCustomer.setGender(patchDto.getGender());
        }
        if (Objects.nonNull(patchDto.getFirstName())) {
            existingCustomer.setFirstName(patchDto.getFirstName());
        }
        if (Objects.nonNull(patchDto.getLastName())) {
            existingCustomer.setLastName(patchDto.getLastName());
        }
        if (Objects.nonNull(patchDto.getMiddleName())) {
            existingCustomer.setMiddleName(patchDto.getMiddleName());
        }

        Customer updatedCustomer = customerRepository.save(existingCustomer);

        audit(username -> AuditTrailRequest.update(username, existingCustomer, "Updated Customer Details", updatedCustomer
        ));
        return APIResponder.ok("Customer updated successfully", updatedCustomer.toDTO());
    }

    @Override
    public APIResponder.Paginated<RelativeDto> fetchCustomerRelatives(HttpServletRequest servletRequest, Long customerId) {
        return paginatedAPIResponse(() -> {
            RequestQueryParams request = RequestQueryParams.fromRequest(servletRequest);

            String searchQuery = request.getQ() != null ? request.getQ().trim() : "";
            String relationType = request.getRelation();

            Page<Relative> relatives = relativeRepository.findCustomerRelatives(customerId, searchQuery, relationType, request.toPageable());

            PaginatedData<RelativeDto> paginatedData = request.toPaginatedData(relatives);

            return APIResponder.ok("Customer relatives fetched successfully", paginatedData);
        });
    }

    @Override
    public APIResponder<Object> deleteCustomerAccount(Long customerId, Long accountId) {
        return handledAPIResponse(() -> {
            boolean existsById = customerRepository.existsById(customerId);

            if (!existsById) {
                return APIResponder.error(HttpStatus.NOT_FOUND, "Customer not available with ID: " + customerId);
            }

            Optional<Account> account = accountService.fetchCustomerAccountById(customerId, accountId);

            if (account.isEmpty()) {
                return APIResponder.error(HttpStatus.NOT_FOUND, "Account not available with ID: " + accountId);
            }

            Account customerAccount = account.get();

            AccountCheckResponseDto policyAccountCheckResponseDto = paymentServiceClient.checkAccountDeletableFromPolicy(customerAccount.getAccountNumber());
            AccountCheckResponseDto accountCheckResponseDto = paymentServiceClient.checkAccountDeletable(customerAccount.getAccountNumber());

            if (!policyAccountCheckResponseDto.deletable()) {
                return APIResponder.error(HttpStatus.BAD_REQUEST, "Account cannot be deleted - " + policyAccountCheckResponseDto.info());
            }

            if (!accountCheckResponseDto.deletable()) {
                return APIResponder.error(HttpStatus.BAD_REQUEST, "Account cannot be deleted - " + accountCheckResponseDto.info());
            }

            accountService.deleteAccount(customerAccount);

            // Audit the action
            audit(username -> AuditTrailRequest.delete(
             AccessControlUtils.getCurrentUsername(),
             account.get(),
             "Deleted account ID: " + accountId + FOR_CUSTOMER_ID + customerId + currentAuditBranchDetails()
            ));

            return APIResponder.ok("Account deleted successfully", customerAccount.toDTO());
        });
    }

    @Override
    public APIResponder<Object> deleteCustomerPhoneNumber(Long customerId, String phoneNumber) {
        return handledAPIResponse(() -> {
            Customer customer = findCustomerById(customerId);
            String normalizedPhoneNumber = extractDigitsOnly(phoneNumber);
            if (normalizedPhoneNumber.isEmpty()) {
                return APIResponder.error(HttpStatus.BAD_REQUEST, "Phone number cannot be blank");
            }

            Optional<PhoneNumber> existingPhoneNumber = phoneNumberRepository.findByCustomerIdAndNumber(customerId, normalizedPhoneNumber);
            if (existingPhoneNumber.isEmpty()) {
                return APIResponder.error(HttpStatus.NOT_FOUND, "Phone number not found for customer ID: " + customerId);
            }

            phoneNumberRepository.delete(existingPhoneNumber.get());
            resequenceCustomerPhoneNumbers(customerId);
            markProfileIncompleteWhenNoPhoneNumbers(customer);
            audit(username -> AuditTrailRequest.delete(
             AccessControlUtils.getCurrentUsername(),
             existingPhoneNumber.get(),
             "Deleted phone number " + WebUtils.formatPhoneNumber(normalizedPhoneNumber) + FOR_CUSTOMER_ID + customerId + currentAuditBranchDetails()
            ));

            return APIResponder.ok(PHONE_NUMBER_DELETED_MESSAGE, customer.toDTO());
        });
    }

    private void resequenceCustomerPhoneNumbers(Long customerId) {
        List<PhoneNumber> remainingPhones = phoneNumberRepository.findByCustomerId(customerId).stream()
         .sorted(Comparator.comparingInt(phone -> phone.getPhoneType().ordinal()))
         .toList();

        List<PhoneType> orderedTypes = List.of(PhoneType.PRIMARY, PhoneType.SECONDARY, PhoneType.OTHER);
        List<PhoneNumber> resequencedPhones = new ArrayList<>();
        for (int index = 0; index < remainingPhones.size() && index < orderedTypes.size(); index++) {
            PhoneNumber phone = remainingPhones.get(index);
            PhoneType targetType = orderedTypes.get(index);
            if (phone.getPhoneType() != targetType) {
                phone.setPhoneType(targetType);
                resequencedPhones.add(phone);
            }
        }

        if (!resequencedPhones.isEmpty()) {
            phoneNumberRepository.saveAll(resequencedPhones);
        }
    }

    private void markProfileIncompleteWhenNoPhoneNumbers(Customer customer) {
        if (!ClientType.INDIVIDUAL.equals(customer.getClientType()) || !customer.hasCompleteKyc()) {
            return;
        }

        if (!phoneNumberRepository.findByCustomerId(customer.getId()).isEmpty()) {
            return;
        }

        customer.setHasCompleteKyc(Boolean.FALSE);
        customer.setStatus(CustomerStatus.PENDING);
        customerRepository.save(customer);
    }

    @Override
    public APIResponder<Object> deleteCustomerIdentification(Long customerId, String idNumber) {
        return handledAPIResponse(() -> {
            Customer customer = findCustomerById(customerId);
            String normalizedIdNumber = normalizeIdentityNumber(idNumber);
            if (normalizedIdNumber == null) {
                return APIResponder.error(HttpStatus.BAD_REQUEST, "ID number cannot be blank");
            }

            Optional<Identification> existingIdentification = identificationRepository.findByCustomerIdAndIdNumber(customerId, normalizedIdNumber);
            if (existingIdentification.isEmpty()) {
                return APIResponder.error(HttpStatus.NOT_FOUND, "ID number not found for customer ID: " + customerId);
            }

            identificationRepository.delete(existingIdentification.get());
            audit(username -> AuditTrailRequest.delete(
             AccessControlUtils.getCurrentUsername(),
             existingIdentification.get(),
             "Deleted identification " + normalizedIdNumber + FOR_CUSTOMER_ID + customerId + currentAuditBranchDetails()
            ));

            return APIResponder.ok(IDENTIFICATION_DELETED_MESSAGE, customer.toDTO());
        });
    }

    @Override
    public APIResponder.Paginated<RelationshipDto> fetchAllRelationships(HttpServletRequest servletRequest) {
        return paginatedAPIResponse(() -> {
            RequestQueryParams request = RequestQueryParams.fromRequest(servletRequest);

            List<String> filtered;

            String searchQuery = request.getQ() != null ? request.getQ().trim() : "";
            String relationType = request.getRelationshipType();
            String product = request.getProduct();
            boolean isNhif = request.isNhif();

            if (Objects.equals(product, AppConstants.FARAJA_CODE)) {
                filtered = new ArrayList<>(List.of("Spouse", "Child", "Mother", "Father", "Mother in law", "Father in law"));
            } else {
                filtered = null;
            }

            Page<Relationship> relatives = relationshipRepository.findAllRelationships(searchQuery, filtered, isNhif, relationType, request.toPageable());

            PaginatedData<RelationshipDto> paginatedData = request.toPaginatedData(relatives);

            return APIResponder.ok("All relationships fetched successfully", paginatedData);
        });
    }

    @Override
    public APIResponder<CustomerDTO> createCustomerFromNMB(CreateNMBCustomerReq requestDto) {
        return handledAPIResponse(() -> {
            lockNmbCustomers(List.of(requestDto));
            Lookup lookup = findNmbCustomer(requestDto);
            if (lookup != null && lookup.isAmbiguous()) {
                throw new AmbiguousNmbAccountException();
            }
            NmbReconciliationResult result = reconcileNmbCustomer(requestDto, lookup, null);
            return APIResponder.ok(
                    result.message(),
                    toNmbCustomerDto(result.customer(), result.primaryPhone()));
        });
    }

    private Lookup findNmbCustomer(CreateNMBCustomerReq requestDto) {
        return nmbCustomerLookupRepository.find(
                    listFromSingle(requestDto.getAccountNumber()),
                    extractAllPhones(requestDto),
                    listFromSingle(requestDto.getIdNumber()));
    }

    private List<Lookup> findNmbCustomers(List<CreateNMBCustomerReq> requests) {
        return nmbCustomerLookupRepository.findAll(requests.stream()
                .map(this::toLookupCriteria)
                .toList());
    }

    private LookupCriteria toLookupCriteria(CreateNMBCustomerReq requestDto) {
        return new LookupCriteria(
                listFromSingle(requestDto.getAccountNumber()),
                extractAllPhones(requestDto),
                listFromSingle(requestDto.getIdNumber()));
    }

    @Override
    public APIResponder<List<NmbCustomerBatchItemResponse>> createCustomersFromNMB(
            NmbCustomerBatchRequest requestDto) {
        int maximumBatchSize = Math.max(1, nmbCustomerBatchMaxSize);
        List<CreateNMBCustomerReq> requests = requestDto.getCustomers();
        if (requests.size() > maximumBatchSize) {
            return APIResponder.error(
                    HttpStatus.BAD_REQUEST,
                    "NMB customer batch size cannot exceed " + maximumBatchSize);
        }
        return handledAPIResponse(() -> APIResponder.ok(
                "NMB customers processed successfully",
                reconcileNmbCustomerBatch(requests, requestDto.getPipelineRunId())));
    }

    private List<NmbCustomerBatchItemResponse> reconcileNmbCustomerBatch(
            List<CreateNMBCustomerReq> requests,
            UUID pipelineRunId) {
        lockNmbCustomers(requests);
        List<Lookup> initialLookups = findNmbCustomers(requests);
        Map<String, NmbReconciliationResult> accountResults = new HashMap<>();
        Map<String, NmbReconciliationResult> phoneResults = new HashMap<>();
        Map<String, NmbReconciliationResult> identificationResults = new HashMap<>();
        List<NmbCustomerBatchItemResponse> responses = new ArrayList<>(requests.size());
        for (int index = 0; index < requests.size(); index++) {
            CreateNMBCustomerReq request = requests.get(index);
            Lookup lookup = findNmbCustomerInBatch(
                    request,
                    initialLookups.get(index),
                    accountResults,
                    phoneResults,
                    identificationResults);
            if (lookup.isAmbiguous()) {
                responses.add(batchResponse(index, HttpStatus.CONFLICT, null));
                continue;
            }
            NmbReconciliationResult result = reconcileNmbCustomer(request, lookup, pipelineRunId);
            rememberNmbBatchResult(request, result, accountResults, phoneResults, identificationResults);
            responses.add(batchResponse(index, HttpStatus.OK, result));
        }
        return responses;
    }

    private Lookup findNmbCustomerInBatch(
            CreateNMBCustomerReq request,
            Lookup initialLookup,
            Map<String, NmbReconciliationResult> accountResults,
            Map<String, NmbReconciliationResult> phoneResults,
            Map<String, NmbReconciliationResult> identificationResults) {
        NmbReconciliationResult accountResult = accountResults.get(trimToNull(request.getAccountNumber()));
        if (accountResult != null) {
            return lookupFromBatchResult(accountResult, MatchType.ACCOUNT);
        }
        if (initialLookup.isAmbiguous() || MatchType.ACCOUNT.equals(initialLookup.matchType())) {
            return initialLookup;
        }

        Lookup batchPhoneAndIdLookup = findBatchPhoneAndIdLookup(request, phoneResults, identificationResults);
        if (batchPhoneAndIdLookup.isAmbiguous()) {
            return batchPhoneAndIdLookup;
        }
        if (initialLookup.shouldAttachAccount() && batchPhoneAndIdLookup.hasCustomer()) {
            return sameCustomer(initialLookup.customer(), batchPhoneAndIdLookup.customer())
                    ? initialLookup
                    : Lookup.ambiguous();
        }
        if (initialLookup.shouldAttachAccount()) {
            return initialLookup;
        }
        if (batchPhoneAndIdLookup.hasCustomer()) {
            return batchPhoneAndIdLookup;
        }

        return Lookup.unmatched(
                initialLookup.phoneExists() || batchPhoneAndIdLookup.phoneExists(),
                initialLookup.identificationExists() || batchPhoneAndIdLookup.identificationExists());
    }

    private Lookup findBatchPhoneAndIdLookup(
            CreateNMBCustomerReq request,
            Map<String, NmbReconciliationResult> phoneResults,
            Map<String, NmbReconciliationResult> identificationResults) {
        Map<Long, NmbReconciliationResult> phoneMatches = matchingBatchResults(
                extractAllPhones(request),
                phoneResults);
        Map<Long, NmbReconciliationResult> identificationMatches = matchingBatchResults(
                listFromSingle(request.getIdNumber()),
                identificationResults);
        Set<Long> resolvedCustomerIds = new LinkedHashSet<>(phoneMatches.keySet());
        resolvedCustomerIds.retainAll(identificationMatches.keySet());
        if (resolvedCustomerIds.size() > 1) {
            return Lookup.ambiguous();
        }
        if (resolvedCustomerIds.size() == 1) {
            Long customerId = resolvedCustomerIds.iterator().next();
            return lookupFromBatchResult(phoneMatches.get(customerId), MatchType.PHONE_AND_IDENTIFICATION);
        }
        return Lookup.unmatched(!phoneMatches.isEmpty(), !identificationMatches.isEmpty());
    }

    Map<Long, NmbReconciliationResult> matchingBatchResults(
            List<String> keys,
            Map<String, NmbReconciliationResult> resultsByKey) {
        return keys.stream()
                .map(resultsByKey::get)
                .filter(Objects::nonNull)
                .collect(Collectors.toMap(
                        result -> result.customer().getId(),
                        result -> result,
                        (first, ignored) -> first,
                        LinkedHashMap::new));
    }

    private Lookup lookupFromBatchResult(
            NmbReconciliationResult result,
            MatchType matchType) {
        return Lookup.matched(result.customer(), matchType, result.primaryPhone());
    }

    private boolean sameCustomer(Customer first, Customer second) {
        if (first == second) {
            return true;
        }
        return first != null
                && second != null
                && first.getId() != null
                && first.getId().equals(second.getId());
    }

    private void rememberNmbBatchResult(
            CreateNMBCustomerReq request,
            NmbReconciliationResult result,
            Map<String, NmbReconciliationResult> accountResults,
            Map<String, NmbReconciliationResult> phoneResults,
            Map<String, NmbReconciliationResult> identificationResults) {
        String accountNumber = trimToNull(request.getAccountNumber());
        if (accountNumber != null) {
            accountResults.put(accountNumber, result);
        }
        if (result.primaryPhone() != null) {
            phoneResults.put(result.primaryPhone(), result);
        }
        if (result.identificationNumber() != null) {
            identificationResults.put(result.identificationNumber(), result);
        }
    }

    private void lockNmbCustomers(List<CreateNMBCustomerReq> requests) {
        nmbCustomerLookupRepository.lockAll(
                requests.stream()
                        .flatMap(request -> listFromSingle(request.getAccountNumber()).stream())
                        .toList(),
                requests.stream().flatMap(request -> extractAllPhones(request).stream()).toList(),
                requests.stream()
                        .flatMap(request -> listFromSingle(request.getIdNumber()).stream())
                        .toList());
    }

    private NmbReconciliationResult reconcileNmbCustomer(
            CreateNMBCustomerReq requestDto,
            Lookup lookup,
            UUID pipelineRunId) {
        if (lookup.hasCustomer()) {
            Customer customer = lookup.customer();
            if (lookup.shouldAttachAccount()) {
                attachAccountToExistingCustomer(requestDto, customer);
            }
            return new NmbReconciliationResult(
                    customer,
                    customer.wasCreatedByPipelineRun(pipelineRunId),
                    lookup.primaryPhone(),
                    null,
                    EXISTING_NMB_CUSTOMER_MESSAGE);
        }

        return createNmbCustomer(
                requestDto,
                !lookup.phoneExists(),
                !lookup.identificationExists(),
                pipelineRunId);
    }

    private NmbCustomerBatchItemResponse batchResponse(
            int index,
            HttpStatus status,
            NmbReconciliationResult result) {
        boolean successful = result != null;
        return NmbCustomerBatchItemResponse.builder()
                .index(index)
                .statusCode(status.value())
                .message(successful
                        ? result.message()
                        : new AmbiguousNmbAccountException().getMessage())
                .created(successful && result.created())
                .customer(successful
                        ? toNmbCustomerDto(result.customer(), result.primaryPhone())
                        : null)
                .build();
    }

    private List<String> extractAllPhones(CreateNMBCustomerReq requestDto) {
        String primaryPhone = extractDigitsOnly(requestDto.getPrimaryPhone());
        String secondaryPhone = extractDigitsOnly(requestDto.getSecondaryPhone());
        String tertiaryPhone = extractDigitsOnly(requestDto.getTertiaryPhone());
        return Stream.of(primaryPhone, secondaryPhone, tertiaryPhone)
         .filter(p -> !p.isEmpty())
         .toList();
    }

    private List<String> listFromSingle(String value) {
        return Stream.of(value)
         .filter(Objects::nonNull)
         .map(String::trim)
         .filter(v -> !v.isBlank())
         .toList();
    }

    private NmbReconciliationResult createNmbCustomer(
            CreateNMBCustomerReq requestDto,
            boolean shouldPersistPhoneNumber,
            boolean shouldPersistIdentification,
            UUID pipelineRunId) {
        Customer customerModal = buildCustomerModalFromNmb(requestDto);
        customerModal.setPipelineCreationRunId(pipelineRunId);
        customerRepository.save(customerModal);

        Customer customer = processOtherCustomerDetailsFromNMB(
                requestDto,
                customerModal,
                getWardByName(requestDto.getWard()),
                shouldPersistPhoneNumber,
                shouldPersistIdentification);

        activateCustomerIfValidKyc(customer);

        return new NmbReconciliationResult(
                customer,
                true,
                shouldPersistPhoneNumber
                        ? extractDigitsOnly(requestDto.getPrimaryPhone())
                        : null,
                shouldPersistIdentification
                        ? trimToNull(requestDto.getIdNumber())
                        : null,
                "Customer created successfully");
    }

    private Customer buildCustomerModalFromNmb(CreateNMBCustomerReq requestDto) {
        Customer customerModal = requestDto.toCustomerModal();
        customerModal.setCreatedBy(buildCreatedBy());
        customerModal.setNationality(findNationalityFromNmb(requestDto.getNationality()));
        customerModal.setUsername(generateUsername(customerModal.getFirstName(), customerModal.getLastName()));
        return customerModal;
    }

    private Nationality findNationalityFromNmb(String nationality) {
        return nationalityRepository.findByNameIgnoreCaseOrIsoCodeOrCode(
         nationality,
         nationality,
         nationality
        ).orElse(null);
    }

    private void activateCustomerIfValidKyc(Customer customer) {
        if (!hasValidNMBKyc(customer)) {
            return;
        }
        customer.setHasCompleteKyc(Boolean.TRUE);
        customer.setStatus(CustomerStatus.ACTIVE);
        customerRepository.save(customer);
    }

    private boolean hasValidNMBKyc(Customer customer) {
        return customer != null &&
         customer.getDateOfBirth() != null &&
         validData(customer.getFirstName()) &&
         validData(customer.getLastName()) &&
         validAge(customer.getDateOfBirth()) &&
         customer.getGender() != null &&
         customer.getMaritalStatus() != null &&
         customer.getNationality() != null &&
         validData(customer.getPlaceOfBirth()) &&
         validData(customer.getDisabilityStatus()) &&
         customer.getAddresses() != null && (
         customer.getAddresses().stream().anyMatch(address -> address.getWard() != null) &&
          customer.getAddresses().stream().anyMatch(address -> validData(address.getStreet())) &&
          customer.getAddresses().stream().anyMatch(address -> validData(address.getPostalAddress()))) &&
         validData(customer.getRelatedPartyAndRelationship()) &&
         validData(customer.getClientTitle() != null ? customer.getClientTitle().name() : null) &&
         (customer.getPhoneNumbers() != null && customer.getPhoneNumbers().stream().anyMatch(phone -> validData(phone.getNumber())));
    }

    private CustomerDTO toNmbCustomerDto(Customer customer, String persistedPrimaryPhone) {
        CustomerDTO customerDTO = customer.toDTO();
        if (customer.getId() == null) {
            return customerDTO;
        }
        if (persistedPrimaryPhone != null) {
            customerDTO.setPrimaryPhone(formatPersistedPhone(persistedPrimaryPhone));
        }
        return customerDTO;
    }

    private static String formatPersistedPhone(String phoneNumber) {
        return phoneNumber.startsWith("255") ? "+" + phoneNumber : phoneNumber;
    }

    public boolean validAge(Date dateOfBirth) {
        if (dateOfBirth == null) return false;

        int age = DateFormatter.calculateAgeFromDate(dateOfBirth);
        return age >= AppConstants.ADULT_AGE;
    }

    private boolean validData(String data) {
        return data != null && !data.isBlank();
    }

    @Override
    public APIResponder<Object> retrieveAuthCodeUserDetails(AuthCodeDetailsReq requestDto) {
        return handledAPIResponse(() -> {
            GatewayXClientResponse<?> response = gatewayXClient.getNmbAuthCodeDetails(requestDto, GatewayXClientResponse.class);

            if (response == null) {
                return APIResponder.error(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to retrieve auth code user details from external source");
            }

            if (!response.isSuccessful()) {
                log.error("Error retrieving auth code user details: {}", response.getMessage());
                return APIResponder.error(HttpStatus.BAD_REQUEST, "Error: " + response.getMessage());
            }

            return APIResponder.ok("Auth code user details retrieved successfully", response.getBody());
        });
    }

    private String trimToNull(String value) {
        if (value == null) return null;
        String v = value.trim();
        return v.isEmpty() ? null : v;
    }

    private String defaultIfBlank(String value, String fallback) {
        String trimmed = trimToNull(value);
        return trimmed == null ? fallback : trimmed;
    }

    private Customer.Actor buildCreatedBy() {
        PrincipalUser principalUser = AccessControlUtils.getCurrentUser();
        return Customer.Actor.builder()
         .fullName(principalUser != null ? principalUser.getName() : null)
         .username(principalUser != null ? principalUser.getUsername() : null)
         .businessUnitName(principalUser != null ? principalUser.getBusinessUnitName() : null)
         .build();
    }

    private Customer processOtherCustomerDetailsFromNMB(
            CreateNMBCustomerReq requestDto,
            Customer customerModal,
            Ward ward,
            boolean shouldPersistPhoneNumber,
            boolean shouldPersistIdentification) {
        PhoneNumber primaryPhoneNumber = requestDto.toPrimaryPhoneNumber();

        if (shouldPersistPhoneNumber && primaryPhoneNumber != null) {
            primaryPhoneNumber.setNumber(extractDigitsOnly(primaryPhoneNumber.getNumber()));
            primaryPhoneNumber.setCustomer(customerModal);
            phoneNumberRepository.save(primaryPhoneNumber);
        }

        Address address = requestDto.toPrimaryAddress();

        if (address != null && ward != null) {
            address.setWard(ward);
            address.setCustomer(customerModal);
            addressRepository.save(address);
        }

        EmploymentInfo employmentInfo = requestDto.toEmploymentInfo();

        if (employmentInfo != null) {
            employmentInfo.setCustomer(customerModal);
            employmentInfoRepository.save(employmentInfo);
        }

        Account account = requestDto.toCustomerAccount();

        Identification identification = requestDto.toIdentification();

        if (account != null) {
            account.setAccountHolderName(customerModal.getFullName());
            account.setCustomer(customerModal);
            accountService.save(account);
        }

        if (shouldPersistIdentification && identification != null) {
            identification.setCustomer(customerModal);
            identificationRepository.save(identification);
        }

        String primaryEmail = requestDto.getPrimaryEmail();
        String tertiaryEmail = requestDto.getTertiaryEmail();
        String secondaryEmail = requestDto.getSecondaryEmail();

        List<String> allCustomerEmails = Stream.of(primaryEmail, secondaryEmail, tertiaryEmail)
         .filter(Objects::nonNull)
         .filter(email -> !email.isBlank())
         .toList();

        List<EmailAddress> emailAddresses = allCustomerEmails.stream()
         .map(email -> EmailAddress.builder()
          .email(email)
          .emailType(allCustomerEmails.indexOf(email) == 0 ? EmailType.PRIMARY : EmailType.SECONDARY)
          .customer(customerModal)
          .build())
         .collect(Collectors.toList());

        emailAddressRepository.saveAll(emailAddresses);

        return customerModal;
    }

    record NmbReconciliationResult(
            Customer customer,
            boolean created,
            String primaryPhone,
            String identificationNumber,
            String message) {
    }

    private Optional<Customer> findCustomerByAccountPhoneAndId(
     List<String> phones,
     List<String> accounts,
     List<String> ids) {
        if (phones.isEmpty() || accounts.isEmpty() || ids.isEmpty()) {
            return Optional.empty();
        }

        Optional<Customer> accountCustomer = findCustomerByAccount(accounts);
        if (accountCustomer.isEmpty()) {
            return Optional.empty();
        }

        Customer customer = accountCustomer.get();
        boolean phoneMatches = customerHasMatchingPhone(customer, phones);
        if (!phoneMatches) {
            return Optional.empty();
        }

        boolean identificationMatches = customerHasMatchingIdentification(customer, ids);

        return identificationMatches ? Optional.of(customer) : Optional.empty();
    }

    private Optional<Customer> findCustomerByAccount(List<String> accounts) {
        for (String accountNumber : accounts) {
            Optional<Account> account = accountService.findByAccountNumber(accountNumber);
            if (account.isPresent() && account.get().getCustomer() != null) {
                Customer customer = account.get().getCustomer();
                if (customerHasMatchingAccount(customer, accounts)) {
                    return Optional.of(customer);
                }
            }
        }
        return Optional.empty();
    }

    private boolean customerHasMatchingPhone(Customer customer, List<String> phones) {
        return customerRepository.findCustomerWithPhoneNumbers(customer.getId())
         .map(Customer::getPhoneNumbers)
         .stream()
         .flatMap(Collection::stream)
         .map(PhoneNumber::getNumber)
         .filter(Objects::nonNull)
         .map(this::extractDigitsOnly)
         .anyMatch(phones::contains);
    }

    private boolean customerHasMatchingIdentification(Customer customer, List<String> ids) {
        return identificationRepository.findByCustomerId(customer.getId())
         .stream()
         .map(Identification::getIdNumber)
         .filter(Objects::nonNull)
         .anyMatch(ids::contains);
    }

    private boolean customerHasMatchingAccount(Customer customer, List<String> accounts) {
        return accountService.fetchCustomerAccounts(customer.getId())
         .stream()
         .map(Account::getAccountNumber)
         .filter(Objects::nonNull)
         .anyMatch(accounts::contains);
    }

    private void attachAccountToExistingCustomer(CreateNMBCustomerReq requestDto, Customer existingCustomer) {
        Account account = requestDto.toCustomerAccount();
        if (account == null) {
            return;
        }

        account.setAccountHolderName(existingCustomer.getFullName());
        account.setCustomer(existingCustomer);
        accountService.save(account);
    }

    private Ward getWardByName(String ward) {
        return locationService.findWardByName(ward).orElse(null);
    }

    private void updateCustomerIds(CustomerRequestDto.Identity identity, Identification identification, String idFileUrl, Customer existingCustomer) {
        if (identity != null) {
            if (identification != null) {
                identification.setIdNumber(identity.getIdNumber());
                identification.setIdUrl(idFileUrl);
                identification.setIdType(identity.getIdType());
                identificationRepository.save(identification);
            } else {
                Identification newIdentification = Identification.builder()
                 .idNumber(identity.getIdNumber())
                 .idUrl(idFileUrl)
                 .idType(identity.getIdType())
                 .customer(existingCustomer)
                 .build();
                identificationRepository.save(newIdentification);
            }
        }
    }

    private boolean isInValidMediaType(String fileType) {
        return !Objects.equals(fileType, MediaType.APPLICATION_PDF_VALUE) &&
         !Objects.equals(fileType, MediaType.IMAGE_JPEG_VALUE) &&
         !Objects.equals(fileType, "image/webp") &&
         !Objects.equals(fileType, MediaType.IMAGE_PNG_VALUE);
    }

    private void updateOrCreateEmailAddress(Long customerId, Customer customer, EmailType emailType, String email) {
        if (email == null || email.isBlank()) {
            return;
        }

        EmailAddress existingEmail = emailAddressRepository.findByCustomerId(customerId, emailType).orElse(null);

        if (existingEmail != null) {
            existingEmail.setEmail(email.toLowerCase());
            emailAddressRepository.save(existingEmail);
        } else {
            EmailAddress newEmail = EmailAddress.builder()
             .email(email.toLowerCase())
             .emailType(emailType)
             .customer(customer)
             .build();
            emailAddressRepository.save(newEmail);
        }
    }

    private void updateOrCreatePhoneNumbers(Long customerId, Customer customer, PhoneType phoneType, String phone) {
        if (phone == null || phone.isBlank()) {
            log.info("Phone number is null or blank for phone type: {}, skipping update.", phoneType);
            return;
        }

        Optional<PhoneNumber> existingPhoneNumber = phoneNumberRepository.findPrimaryPhoneByCustomerId(customerId, phoneType);

        if (existingPhoneNumber.isPresent()) {
            PhoneNumber existingPhone = existingPhoneNumber.get();
            existingPhone.setNumber(extractDigitsOnly(phone));
            phoneNumberRepository.save(existingPhone);
        } else {
            PhoneNumber newPhone = PhoneNumber.builder()
             .number(extractDigitsOnly(phone))
             .phoneType(phoneType)
             .customer(customer)
             .build();
            phoneNumberRepository.save(newPhone);
        }
    }

    private Optional<Customer> searchCustomerFromDB(SearchCustomerDto searchCustomerDto) {
        String phoneNumber1 = extractDigitsOnly(searchCustomerDto.getPhoneNumber1());
        String phoneNumber2 = extractDigitsOnly(searchCustomerDto.getPhoneNumber2());
        String accountNumber = extractDigitsOnly(searchCustomerDto.getAccountNumber());

        List<String> allPhones = Stream.of(phoneNumber1, phoneNumber2)
         .filter(p -> !p.isBlank())
         .toList();

        List<String> allAccounts = Stream.of(accountNumber)
         .filter(a -> !a.isBlank())
         .toList();

        List<String> allIdNumbers = Stream.of(searchCustomerDto.getNin(), searchCustomerDto.getIdNumber())
         .filter(id -> id != null && !id.isBlank())
         .toList();

        return customerRepository.findByPhonesAndAccount(allPhones, allAccounts, allIdNumbers);
    }

    private String extractDigitsOnly(String input) {
        if (input == null || input.isEmpty()) {
            return "";
        }
        return input.trim().replaceAll("\\D", "");
    }

    private NidaResponse.NidaPersonData searchCustomerDetailsFromNida(SearchCustomerDto searchCustomerDto) {
        // Create a request payload for NIDA verification
        log.info("Searching customer details from NIDA with details: {}", searchCustomerDto);
        NidaVerificationRequest requestPayload = searchCustomerDto.toNidaVerificationRequest();

        // Call the NIDA service to verify the customer details
        NidaResponse nidaResponse = gatewayXClient.requestNidaVerification(requestPayload, NidaResponse.class);

        log.info("NIDA verification response: {}", nidaResponse);

        if (nidaResponse == null || !nidaResponse.isSuccessful()) {
            log.error("NIDA verification failed or returned an error response: {}", nidaResponse);
            throw new InvalidArgumentException("NIDA verification failed");
        }

        NidaResponse.PersonData data = nidaResponse.getData();

        if (data == null) {
            log.error("NIDA response data is empty or null: {}", nidaResponse);
            return null;
        }

        return NidaResponse.getPersonData(data);
    }

    private NmbAccountResponse.NmbCustomerData searchCustomerDetailsFromNmb(String accountNumber) {
        log.info("Searching customer details from NMB for account number: {}", accountNumber);
        return nmbAccountDetailsService.getAccountDetailsRequest(accountNumber);
    }

    private APIResponder<Object> buildNmbAccountResponse(String accountNumber) {
        NmbAccountResponse.NmbCustomerData nmbCustomerResponse;
        try {
            nmbCustomerResponse = searchCustomerDetailsFromNmb(accountNumber);
        } catch (ResourceNotFoundException | InterServiceException ex) {
            return nmbLookupError(ex);
        }
        var nmbCustomerData = nmbCustomerResponse.toMappedAccountData();

        Optional<Nationality> nationality = nationalityRepository.findByIsoCode(nmbCustomerData.getNationalityCountryIsoCode());

        nationality.ifPresent(value -> nmbCustomerData.setNationality(value.toDTO()));

        log.info("Customer found from NMB with details: {}", nmbCustomerData);
        return APIResponder.ok("Details Retrieved successfully", nmbCustomerData);
    }

    private <T> APIResponder<T> nmbLookupError(RuntimeException ex) {
        HttpStatus status = ex instanceof ResourceNotFoundException
         ? HttpStatus.NOT_FOUND
         : HttpStatus.UNPROCESSABLE_ENTITY;
        return APIResponder.error(status, ex.getMessage());
    }

    private Ward fetchWardById(Long wardId) {
        return locationService.findWardById(wardId).orElseThrow(() ->
         new ResourceNotFoundException("Ward not found with ID: " + wardId)
        );
    }

    private void savePrimaryAddress(CustomerRequestDto requestDto, Customer customer, Ward ward) {
        Address address = requestDto.toPrimaryAddress();
        address.setCustomer(customer);
        address.setWard(ward);
        addressRepository.save(address);
    }

    private String generateUsername(String firstName, String lastName) {
        // Add Logic to generate a unique username based on first and last name
        return (firstName + "." + lastName + System.nanoTime()).trim().toLowerCase();
    }

    private List<CustomerComprehensiveResponseDto.AccountDto> mapToAccountDtos(List<Account> accounts) {
        return accounts.stream()
         .map(account -> CustomerComprehensiveResponseDto.AccountDto.builder()
          .id(account.getId())
          .accountHolderName(account.getAccountHolderName())
          .accountNumber(account.getAccountNumber())
          .accountType(account.getAccountType().name())
          .bankName(account.getBankName())
          .currency(account.getCurrencyType().name())
          .build())
         .toList();
    }

    private CustomerComprehensiveResponseDto.AdditionalInfoDto mapToAdditionalInfoDto(Customer customer) {
        return CustomerComprehensiveResponseDto.AdditionalInfoDto.builder()
         .clientSubClass("OTHERS")
         .disabilityStatus(customer.getDisabilityStatus())
         .placeOfBirth(customer.getPlaceOfBirth() != null ? customer.getPlaceOfBirth() : null)
         .relatedPartyAndRelationship(customer.getRelatedPartyAndRelationship())
         .build();
    }

    private CustomerComprehensiveResponseDto.ContactInfoDto mapToContactInfoDto(Customer customer) {
        List<PhoneNumber> phoneNumbers = customer.getPhoneNumbers();
        List<EmailAddress> emailAddresses = customer.getEmailAddresses();

        String primaryPhone = phoneNumbers.stream()
         .filter(p -> p.getPhoneType() == PhoneType.PRIMARY)
         .map(PhoneNumber::getNumber)
         .findFirst().orElse(null);

        String secondaryPhone = phoneNumbers.stream()
         .filter(p -> p.getPhoneType() == PhoneType.SECONDARY)
         .map(PhoneNumber::getNumber)
         .findFirst().orElse(null);

        String tertiaryPhone = phoneNumbers.stream()
         .filter(p -> p.getPhoneType() == PhoneType.OTHER)
         .map(PhoneNumber::getNumber)
         .findFirst().orElse(null);

        String primaryEmail = emailAddresses.stream()
         .filter(e -> e.getEmailType() == EmailType.PRIMARY)
         .map(EmailAddress::getEmail)
         .findFirst().orElse(null);

        String secondaryEmail = emailAddresses.stream()
         .filter(e -> e.getEmailType() == EmailType.SECONDARY)
         .map(EmailAddress::getEmail)
         .findFirst().orElse(null);

        String tertiaryEmail = emailAddresses.stream()
         .filter(e -> e.getEmailType() == EmailType.OTHER)
         .map(EmailAddress::getEmail)
         .findFirst().orElse(null);

        return CustomerComprehensiveResponseDto.ContactInfoDto.builder()
         .primaryPhone(primaryPhone)
         .secondaryPhone(secondaryPhone)
         .tertiaryPhone(tertiaryPhone)
         .primaryEmail(primaryEmail)
         .secondaryEmail(secondaryEmail)
         .tertiaryEmail(tertiaryEmail)
         .build();
    }

    private CustomerComprehensiveResponseDto.EmploymentInfoDto mapToEmploymentInfoDto(Customer customer) {
        var employmentInfo = customer.getEmploymentInfo();

        String occupation = employmentInfo != null && employmentInfo.getOccupation() != null ? employmentInfo.getOccupation() : null;
        String employerName = employmentInfo != null && employmentInfo.getEmployerName() != null ? employmentInfo.getEmployerName() : null;
        String employerContact = employmentInfo != null && employmentInfo.getEmployerContact() != null ? employmentInfo.getEmployerContact() : null;
        String employmentDuration = employmentInfo != null && employmentInfo.getEmploymentDuration() != null ? employmentInfo.getEmploymentDuration() : null;
        EmploymentStatus employmentStatus = employmentInfo != null && employmentInfo.getEmploymentStatus() != null ? employmentInfo.getEmploymentStatus() : null;

        return CustomerComprehensiveResponseDto.EmploymentInfoDto.builder()
         .occupation(occupation)
         .employerName(employerName)
         .employerContact(employerContact)
         .employmentStatus(employmentStatus)
         .employmentDuration(employmentDuration)
         .build();
    }

    private CustomerComprehensiveResponseDto.GeneralInfoDto mapToGeneralInfoDto(Customer customer) {
        return CustomerComprehensiveResponseDto.GeneralInfoDto.builder()
         .clientTitle(customer.getClientTitle() != null ? customer.getClientTitle().name() : null)
         .dateOfBirth(customer.getDateOfBirth() != null ? DateFormatter.formatToDateTime(customer.getDateOfBirth()) : null)
         .firstName(customer.getFirstName())
         .gender(customer.getGender() != null ? customer.getGender().name() : null)
         .lastName(customer.getLastName())
         .maritalStatus(customer.getMaritalStatus() != null ? customer.getMaritalStatus().name() : null)
         .middleName(customer.getMiddleName())
         .nationality(customer.getNationality() != null ? CustomerComprehensiveResponseDto.Location.builder()
          .id(customer.getNationality().getId())
          .name(customer.getNationality().getName())
          .build() : null)
         .build();

    }

    private List<CustomerComprehensiveResponseDto.IdentityDto> mapToIdentityDtos(List<Identification> identifications) {
        return identifications.stream()
         .map(identification -> CustomerComprehensiveResponseDto.IdentityDto.builder()
          .idNumber(identification.getIdNumber())
          .idType(identification.getIdType())
          .build())
         .toList();
    }

    private CustomerComprehensiveResponseDto.ResidentialAddressDto mapToResidentialAddressDto(Customer customer) {
        Address primaryAddress = customer.getAddresses().stream()
         .filter(address -> address.getAddressType() == AddressType.PRIMARY)
         .findFirst().orElse(null);

        if (primaryAddress == null) return null;

        Ward ward = primaryAddress.getWard();
        District district = ward != null ? ward.getDistrict() : null;

        return CustomerComprehensiveResponseDto.ResidentialAddressDto.builder()
         .district(district != null ? CustomerComprehensiveResponseDto.Location.builder()
          .id(district.getId())
          .name(district.getName())
          .build() : null)
         .houseNumber(primaryAddress.getHouseNumber())
         .postalAddress(primaryAddress.getPostalAddress())
         .region(district != null ? CustomerComprehensiveResponseDto.Location.builder()
          .id(district.getRegion().getId())
          .name(district.getRegion().getName())
          .build() : null)
         .street(primaryAddress.getStreet())
         .ward(ward != null ? CustomerComprehensiveResponseDto.Location.builder()
          .id(ward.getId())
          .name(ward.getName())
          .build() : null)
         .build();
    }

    private record IndividualResponseContext(List<Account> customerAccounts, ContactDto contactDto,
                                             CreatorDto creatorDto, EmploymentInfo employmentInfo,
                                             Integer ageNextBirthday, IdType idType, String idNumber,
                                             String emailAddress) {
    }

    private record IdentityValue(IdType idType, String idNumber) {
    }

    private record OrganizationIdentityConflict(Organization organization, IdentityValue identity) {
    }
}
