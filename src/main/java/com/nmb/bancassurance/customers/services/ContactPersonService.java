package com.nmb.bancassurance.customers.services;

import com.nmb.bancassurance.customers.dtos.ContactPersonDto;
import com.nmb.bancassurance.customers.dtos.request.ContactPersonRequestDto;
import com.nmb.bancassurance.customers.dtos.request.InsurerPortalContactPersonDto;
import com.nmb.bancassurance.customers.dtos.response.InsurerContactPersonDetailDto;
import com.nmb.bancassurance.customers.dtos.response.InsurerNotificationRecipientDto;
import com.nmb.bancassurance.shared.dtos.APIResponder;
import jakarta.servlet.http.HttpServletRequest;

import java.util.List;

public interface ContactPersonService {
    APIResponder<ContactPersonDto> createContact(ContactPersonRequestDto contactPersonRequestDto);
    APIResponder<ContactPersonDto> fetchContactByEmail(String email);
    APIResponder<ContactPersonDto> fetchContactById(Long id);
    APIResponder.Paginated<ContactPersonDto> fetchContactsByInsurer(Long id, HttpServletRequest httpServletRequest);
    APIResponder.Paginated<ContactPersonDto> fetchInsurerContactPersons(HttpServletRequest httpServletRequest);
    APIResponder<List<InsurerNotificationRecipientDto>> fetchInsurerNotificationRecipients(Long insurerId);
    APIResponder<InsurerPortalContactPersonDto> createContactPersonInsurerPortal(InsurerPortalContactPersonDto insurerPortalContactPersonDto);
    APIResponder<InsurerContactPersonDetailDto> fetchInsurerContactPersonById(Long id);
    APIResponder<InsurerPortalContactPersonDto> updateContactPersonForInsurer(Long userId, InsurerPortalContactPersonDto insurerPortalContactPersonDto);
}
