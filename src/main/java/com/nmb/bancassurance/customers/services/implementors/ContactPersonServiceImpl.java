package com.nmb.bancassurance.customers.services.implementors;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nmb.bancassurance.customers.components.AuthServiceClient;
import com.nmb.bancassurance.customers.dtos.ContactPersonDto;
import com.nmb.bancassurance.customers.dtos.request.ContactPersonRequestDto;
import com.nmb.bancassurance.customers.dtos.request.InsurerPortalContactPersonDto;
import com.nmb.bancassurance.customers.dtos.response.AccountDetailDto;
import com.nmb.bancassurance.customers.dtos.response.InsurerContactPersonDetailDto;
import com.nmb.bancassurance.customers.dtos.response.InsurerNotificationRecipientDto;
import com.nmb.bancassurance.customers.enumeration.ContactPersonStatus;
import com.nmb.bancassurance.customers.events.dto.ContactPersonEventDto;
import com.nmb.bancassurance.customers.models.ContactPerson;
import com.nmb.bancassurance.customers.models.Partner;
import com.nmb.bancassurance.customers.repository.ContactPersonRepository;
import com.nmb.bancassurance.customers.repository.InsurerRepository;
import com.nmb.bancassurance.customers.services.ContactPersonService;
import com.nmb.bancassurance.customers.utils.DateFormatter;
import com.nmb.bancassurance.securitylibrary.utilities.AccessControlUtils;
import com.nmb.bancassurance.shared.dtos.APIResponder;
import com.nmb.bancassurance.shared.dtos.PaginatedData;
import com.nmb.bancassurance.shared.services.implementors.BaseServiceImplementor;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Slf4j
@Service
public class ContactPersonServiceImpl extends BaseServiceImplementor implements ContactPersonService {
    private final InsurerRepository insurerRepository;
    private final ContactPersonRepository contactPersonRepository;
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;
    private static final String CONTACT_PERSON_NOT_FOUND = "Contact person not found";
    private static final String CONTACT_PERSON_ALREADY_EXISTS = "Contact person with this email already exists";
    private static final String FORBIDDEN_ACCESS_MESSAGE = "You are not authorized to access this resource";

    private final AuthServiceClient authServiceClient;

    @Value("${app.config.kafka.topics.contact-person-events:contact-person-events}")
    private String contactPersonTopic;

    public ContactPersonServiceImpl(com.nmb.bancassurance.customers.components.ContactPersonComponent component, AuthServiceClient authServiceClient) {
        super(component.getBaseServiceComponent());
        this.insurerRepository = component.getInsurerRepository();
        this.contactPersonRepository = component.getContactPersonRepository();
        this.kafkaTemplate = component.getKafkaTemplate();
        this.objectMapper = component.getObjectMapper();
        this.authServiceClient = authServiceClient;
    }

    @Override
    public APIResponder<ContactPersonDto> createContact(ContactPersonRequestDto contactPersonRequestDto) {
        return this.handledAPIResponse(() -> {
            Optional<Partner> partnerOptional = insurerRepository.findById(contactPersonRequestDto.getPartnerId());
            if (partnerOptional.isEmpty()) {
                return APIResponder.error(HttpStatus.NOT_FOUND, "Partner not found");
            }

            String email = contactPersonRequestDto.getEmail().trim().toLowerCase();
            if (Boolean.TRUE.equals(contactPersonRepository.existsByEmail(email))) {
                return APIResponder.error(HttpStatus.CONFLICT, CONTACT_PERSON_ALREADY_EXISTS);
            }

            boolean phoneNumberExists = contactPersonRepository.isPhoneNumberExists(contactPersonRequestDto.getPhoneNumber());
            if (phoneNumberExists) {
                return APIResponder.error(HttpStatus.BAD_REQUEST, "Phone number already exists.");
            }

            ContactPerson contact = ContactPerson.builder()
                .fullName(contactPersonRequestDto.getFullName())
                .email(email)
                .phone(contactPersonRequestDto.getPhoneNumber())
                .partner(partnerOptional.get())
                .build();

            ContactPerson saved = contactPersonRepository.save(contact);

            try {
                ContactPersonEventDto event = ContactPersonEventDto.builder()
                    .id(saved.getId())
                    .fullName(saved.getFullName())
                    .email(saved.getEmail())
                    .phoneNumber(saved.getPhone())
                    .roleId(null)
                    .partner(saved.getPartner())
                    .build();
                String payload = objectMapper.writeValueAsString(event);
                kafkaTemplate.send(contactPersonTopic, payload);
                log.info("Published contact person to topic '{}': {}", contactPersonTopic, saved.getEmail());
            } catch (Exception e) {
                log.error("Failed to publish contact person event to Kafka", e);
            }

            return APIResponder.created("Contact person created", saved.toDTO());
        });
    }

    @Override
    public APIResponder<ContactPersonDto> fetchContactByEmail(String email) {
        log.info("Fetching contact person with email: {}", email);
        Optional<ContactPerson> contactPerson = this.contactPersonRepository.findByEmailWithQuery(email);
        return contactPerson
                .map(contact -> APIResponder.ok("Contact person found", contact.toDTO()))
                .orElse(APIResponder.error(HttpStatus.NOT_FOUND, CONTACT_PERSON_NOT_FOUND));
    }

    @Override
    public APIResponder<ContactPersonDto> fetchContactById(Long id) {
        log.info("Fetching contact person with id: {}", id);
        Optional<ContactPerson> contact = this.contactPersonRepository.findById(id);
        return contact
                .map(c -> APIResponder.ok("Contact person found", c.toDTO()))
                .orElse(APIResponder.error(HttpStatus.NOT_FOUND, CONTACT_PERSON_NOT_FOUND));
    }

    @Override
    public APIResponder.Paginated<ContactPersonDto> fetchContactsByInsurer(Long id, HttpServletRequest httpServletRequest) {
        return paginatedAPIResponse(() -> {
            PaginatedData.Request request = PaginatedData.Request.fromServlet(httpServletRequest);

            String searchQuery = Optional.ofNullable(request.getQ()).orElse("").trim();
            Page<ContactPerson> contactPersonPage = this.contactPersonRepository.findAllByInsurerId(id, searchQuery, request.toPageable());

            List<String> userEmails = contactPersonPage.getContent()
                    .stream()
                    .map(ContactPerson::getEmail)
                    .toList();

            List<AccountDetailDto> contactPersonsAccounts = authServiceClient.getInsurerAccountDetailsList(userEmails);

            contactPersonPage.getContent().forEach(contactPerson -> contactPersonsAccounts.stream()
                    .filter(account -> account.getEmail().equalsIgnoreCase(contactPerson.getEmail()))
                    .findFirst().ifPresent(accountDetail -> {
                        contactPerson.setStatus(resolveAccountStatus(accountDetail));
                        contactPerson.setRole(accountDetail.getRole());
                    }));

            PaginatedData<ContactPersonDto> paginatedData = request.toPaginatedData(contactPersonPage);
            return APIResponder.ok("Contacts fetched successfully", paginatedData);
        });
    }

    @Override
    public APIResponder.Paginated<ContactPersonDto> fetchInsurerContactPersons(HttpServletRequest httpServletRequest) {
        return paginatedAPIResponse(() -> {
            PaginatedData.Request request = PaginatedData.Request.fromServlet(httpServletRequest);
            String searchQuery = Optional.ofNullable(request.getQ()).orElse("").trim();
            Long insurerId = AccessControlUtils.getCurrentUser().getInsurerId();

            if (insurerId == null) return APIResponder.paginateError(HttpStatus.FORBIDDEN, FORBIDDEN_ACCESS_MESSAGE);

            Page<ContactPerson> contactPersonPage = this.contactPersonRepository.fetchByInsurerIdContactPersons(insurerId, searchQuery, request.toPageable());
            PaginatedData<ContactPersonDto> paginatedData = request.toPaginatedData(contactPersonPage);
            return APIResponder.ok("Contacts fetched successfully", paginatedData);
        });
    }

    @Override
    public APIResponder<List<InsurerNotificationRecipientDto>> fetchInsurerNotificationRecipients(Long insurerId) {
        return handledAPIResponse(() -> {
            Optional<Partner> partnerOptional = insurerRepository.findById(insurerId);
            if (partnerOptional.isEmpty()) {
                return APIResponder.error(HttpStatus.NOT_FOUND, "Partner not found with ID: " + insurerId);
            }

            List<ContactPerson> contacts = contactPersonRepository.findNotificationContactsByInsurerId(insurerId);
            Map<String, InsurerNotificationRecipientDto> recipientsByEmail = new LinkedHashMap<>();

            for (ContactPerson contact : contacts) {
                String email = normalizeEmail(contact.getEmail());
                if (email != null) {
                    AccountDetailDto accountDetail = authServiceClient.getInsurerAccountDetails(email);
                    if (isActivePortalAccount(accountDetail)) {
                        recipientsByEmail.putIfAbsent(email, InsurerNotificationRecipientDto.builder()
                                .userId(email)
                                .email(email)
                                .fullName(contact.getFullName())
                                .role(accountDetail.getRole())
                                .roleId(accountDetail.getRoleId())
                                .partnerId(insurerId)
                                .build());
                    }
                }
            }

            return APIResponder.ok("Insurer notification recipients fetched successfully",
                    List.copyOf(recipientsByEmail.values()));
        });
    }

    @Override
    public APIResponder<InsurerPortalContactPersonDto> createContactPersonInsurerPortal(InsurerPortalContactPersonDto insurerPortalContactPersonDto) {
        return this.handledAPIResponse(() -> {
            Long insurerId = AccessControlUtils.getCurrentUser().getInsurerId();
            if (insurerId == null) return APIResponder.error(HttpStatus.FORBIDDEN, FORBIDDEN_ACCESS_MESSAGE);

            Optional<Partner> partnerOptional = insurerRepository.findById(insurerId);
            if (partnerOptional.isEmpty()) {
                return APIResponder.error(HttpStatus.NOT_FOUND, "Partner not found");
            }

            String email = insurerPortalContactPersonDto.getEmail().trim().toLowerCase();
            if (Boolean.TRUE.equals(contactPersonRepository.existsByEmail(email))) {
                return APIResponder.error(HttpStatus.CONFLICT, CONTACT_PERSON_ALREADY_EXISTS);
            }

            ContactPerson contact = ContactPerson.builder()
                    .fullName(insurerPortalContactPersonDto.getFullName())
                    .email(email)
                    .phone(insurerPortalContactPersonDto.getPhoneNumber())
                    .partner(partnerOptional.get())
                    .build();

            ContactPerson saved = contactPersonRepository.save(contact);
            publishContactPersonEvent(saved, insurerPortalContactPersonDto.getRoleId());

            return APIResponder.created("Contact person created", insurerPortalContactPersonDto);
        });
    }

    @Override
    public APIResponder<InsurerContactPersonDetailDto> fetchInsurerContactPersonById(Long id) {
        Long insurerId = AccessControlUtils.getCurrentUser().getInsurerId();
        if (insurerId == null) return APIResponder.error(HttpStatus.FORBIDDEN, FORBIDDEN_ACCESS_MESSAGE);

        Optional<ContactPerson> contactPerson = contactPersonRepository.findContactPersonByInsurerIdAndId(insurerId,id);
        if (contactPerson.isEmpty()) return APIResponder.error(HttpStatus.NOT_FOUND, CONTACT_PERSON_NOT_FOUND);

        AccountDetailDto accountDetailDto = authServiceClient.getInsurerAccountDetails(contactPerson.get().getEmail());
        if (accountDetailDto == null) {
            return APIResponder.error(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to fetch insurer account details");
        }

        ContactPerson contactPersonDto = contactPerson.get();
        InsurerContactPersonDetailDto insurerContactPersonDetailDto = InsurerContactPersonDetailDto.builder()
                .id(contactPersonDto.getId())
                .authId(accountDetailDto.getId())
                .roleId(accountDetailDto.getRoleId())
                .fullName(contactPerson.get().getFullName())
                .role(accountDetailDto.getRole())
                .phoneNumber(contactPerson.get().getPhone())
                .email(contactPerson.get().getEmail())
                .lastActivity(DateFormatter.formatToDateTime(Date.from(Instant.now())))
                .permissions(accountDetailDto.getPermissions())
                .status(accountDetailDto.isLocked() ? ContactPersonStatus.INACTIVE.name() : ContactPersonStatus.ACTIVE.name())
                .build();
        return APIResponder.ok("Contact person fetched successfully", insurerContactPersonDetailDto);
    }

    @Override
    public APIResponder<InsurerPortalContactPersonDto> updateContactPersonForInsurer(Long userId, InsurerPortalContactPersonDto insurerPortalContactPersonDto) {
        return this.handledAPIResponse(() -> {
            Optional<ContactPerson> contactPersonOptional = contactPersonRepository.findById(userId);
            if (contactPersonOptional.isEmpty()) {
                return APIResponder.error(HttpStatus.NOT_FOUND, CONTACT_PERSON_NOT_FOUND);
            }

            ContactPerson contactPerson = contactPersonOptional.get();

            Long insurerId = AccessControlUtils.getCurrentUser().getInsurerId();
            if (insurerId == null || !insurerId.equals(contactPerson.getPartner().getId())) {
                return APIResponder.error(HttpStatus.FORBIDDEN, FORBIDDEN_ACCESS_MESSAGE);
            }

            String email = insurerPortalContactPersonDto.getEmail().trim().toLowerCase();
            if (!contactPerson.getEmail().equals(email) && Boolean.TRUE.equals(contactPersonRepository.existsByEmail(email))) {
                return APIResponder.error(HttpStatus.CONFLICT, CONTACT_PERSON_ALREADY_EXISTS);
            }

            contactPerson.setFullName(insurerPortalContactPersonDto.getFullName());
            contactPerson.setEmail(email);
            contactPerson.setPhone(insurerPortalContactPersonDto.getPhoneNumber());
            ContactPerson savedContactPerson = contactPersonRepository.save(contactPerson);
            publishContactPersonEvent(savedContactPerson, insurerPortalContactPersonDto.getRoleId());

            return APIResponder.ok("Contact person updated successfully");
        });
    }

    private void publishContactPersonEvent(ContactPerson contactPerson, Long roleId) {
        try {
        ContactPersonEventDto event = ContactPersonEventDto.builder()
                .id(contactPerson.getId())
                .fullName(contactPerson.getFullName())
                .email(contactPerson.getEmail())
                .phoneNumber(contactPerson.getPhone())
                .roleId(roleId)
                .partner(contactPerson.getPartner())
                .build();
        String payload = objectMapper.writeValueAsString(event);
        kafkaTemplate.send(contactPersonTopic, payload);
        log.info("Published contact person to topic: '{}': {}", contactPersonTopic, event.getEmail());
    } catch (Exception e) {
        log.error("Failed to publish contact person event to Kafka", e);}
    }

    private String resolveAccountStatus(AccountDetailDto accountDetailDto) {
        if (accountDetailDto == null || !accountDetailDto.isActive()) {
            return ContactPersonStatus.INACTIVE.name();
        }
        // note: temporary solution to handle the case account status
        return ContactPersonStatus.ACTIVE.name();
    }

    private boolean isActivePortalAccount(AccountDetailDto accountDetail) {
        return accountDetail != null && accountDetail.isActive() && !accountDetail.isLocked();
    }

    private String normalizeEmail(String email) {
        if (email == null || email.isBlank()) {
            return null;
        }
        return email.trim().toLowerCase();
    }
}
