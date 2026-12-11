package com.nmb.bancassurance.customers.dtos.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.nmb.bancassurance.customers.enumeration.IdType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class NidaResponse {
    @JsonProperty("status_code")
    private String statusCode;

    private String message;

    private PersonData data;

    public boolean isSuccessful() {
        return "00".equals(statusCode) || "SUCCESS".equalsIgnoreCase(message);
    }

    // This method just maps the CRAZY NIDA response map to our NidaPersonData object.
    public static NidaPersonData getPersonData(PersonData personDataMap) {
        return NidaPersonData.builder()
                .dateOfBirth(personDataMap.getDateOfBirth())
                .firstName(personDataMap.firstName)
                .lastName(personDataMap.lastName)
                .middleName(personDataMap.middleName)
                .residentialAddressWard(personDataMap.residentialAddressWard)
                .residentialAddressStreet(personDataMap.residentialAddressStreet)
                .residentialAddressRegion(personDataMap.residentialAddressRegion)
                .residentialAddressVillage(personDataMap.residentialAddressVillage)
                .residentialAddressDistrict(personDataMap.residentialAddressDistrict)
                .idType(IdType.NATIONAL_ID)
                .imageUrl(personDataMap.photo)
                .gender(personDataMap.getSex())
                .postcode(personDataMap.postcode)
                .isBancassuranceCustomer(false)
                .signature(personDataMap.signature)
                .occupation(personDataMap.occupation)
                .nationality(personDataMap.nationality)
                .placeOfBirth(personDataMap.placeOfBirth)
                .postalAddress(personDataMap.postalAddress)
                .maritalStatus(personDataMap.maritalStatus)
                .primaryPhone(personDataMap.getPhoneNumber())
                .idNumber(personDataMap.getNationalIDNumber())
                .placeOfBirthWard(personDataMap.placeOfBirthWard)
                .placeOfBirthRegion(personDataMap.placeOfBirthRegion)
                .placeOfBirthCountry(personDataMap.placeOfBirthCountry)
                .placeOfBirthDistrict(personDataMap.placeOfBirthDistrict)
                .residentialAddressHouseNumber(personDataMap.residentialAddressHouseNumber)
                .build();
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class PersonData {
        @JsonProperty("Sex")
        private String sex;
        @JsonProperty("Photo")
        private String photo;
        @JsonProperty("ResidentialAddressWard")
        private String residentialAddressWard;
        @JsonProperty("PlaceOfBirth")
        private String placeOfBirth;
        @JsonProperty("ResidentialAddressStreet")
        private String residentialAddressStreet;
        @JsonProperty("PlaceOfBirthDistrict")
        private String placeOfBirthDistrict;
        @JsonProperty("ResidentialAddressHouseNumber")
        private String residentialAddressHouseNumber;
        @JsonProperty("FirstName")
        private String firstName;
        @JsonProperty("MiddleName")
        private String middleName;
        @JsonProperty("ResidentialAddressDistrict")
        private String residentialAddressDistrict;
        @JsonProperty("Postcode")
        private String postcode;
        @JsonProperty("Nationality")
        private String nationality;
        @JsonProperty("PostalAddress")
        private String postalAddress;
        @JsonProperty("MaritalStatus")
        private String maritalStatus;
        @JsonProperty("Occupation")
        private String occupation;
        @JsonProperty("ResidentialAddressRegion")
        private String residentialAddressRegion;
        @JsonProperty("PlaceOfBirthCountry")
        private String placeOfBirthCountry;
        @JsonProperty("PlaceOfBirthRegion")
        private String placeOfBirthRegion;
        @JsonProperty("Signature")
        private String signature;
        @JsonProperty("PhoneNumber")
        private String phoneNumber;
        @JsonProperty("ResidentialAddressVillage")
        private String residentialAddressVillage;
        @JsonProperty("LastName")
        private String lastName;
        @JsonProperty("DateofBirth")
        private String dateOfBirth;
        @JsonProperty("NationalIDNumber")
        private String nationalIDNumber;
        @JsonProperty("PlaceOfBirthWard")
        private String placeOfBirthWard;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class NidaPersonData {
        private String gender;
        private String imageUrl;
        private String residentialAddressWard;
        private String placeOfBirth;
        private String residentialAddressStreet;
        private String placeOfBirthDistrict;
        private String residentialAddressHouseNumber;
        private String firstName;
        private String middleName;
        private String residentialAddressDistrict;
        private String postcode;
        private String nationality;
        private String postalAddress;
        private String maritalStatus;
        private String occupation;
        private String residentialAddressRegion;
        private String placeOfBirthCountry;
        private String placeOfBirthRegion;
        private String signature;
        private String primaryPhone;
        private String residentialAddressVillage;
        private String lastName;
        private String dateOfBirth;
        private IdType idType;
        private String idNumber;
        private String placeOfBirthWard;
        @JsonProperty("isBancassuranceCustomer")
        private boolean isBancassuranceCustomer;
    }
}