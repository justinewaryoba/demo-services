package com.nmb.bancassurance.customers.dtos.response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.nmb.bancassurance.customers.dtos.NationalityDto;
import com.nmb.bancassurance.customers.enumeration.ClientType;
import com.nmb.bancassurance.customers.enumeration.Gender;
import com.nmb.bancassurance.customers.enumeration.IdType;
import com.nmb.bancassurance.customers.utils.DateFormatter;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import static com.nmb.bancassurance.customers.utils.WebUtils.formatPhoneNumber;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class NmbAccountResponse {
    private int statusCode;
    private String message;
    private NmbCustomerData body;

    public boolean isSuccessful() { return statusCode == 600; }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class NmbCustomerData {
        @JsonProperty("custAcNo")
        private String accountNumber;
        @JsonProperty("branchCode")
        private String branchCode;
        @JsonProperty("branchName")
        private String branchName;
        @JsonProperty("currency")
        private String currency;
        @JsonProperty("mobileNumber")
        private String primaryPhone;
        @JsonProperty("custNo")
        private String customerNumber;
        @JsonProperty("accountStatus")
        private String accountStatus;
        @JsonProperty("accountType")
        private String accountType;
        @JsonProperty("acDesciption")
        private String accountDescription;
        @JsonProperty("firstName")
        private String firstName;
        @JsonProperty("middleName")
        private String middleName;
        @JsonProperty("lastName")
        private String lastName;
        @JsonProperty("kycRefNo")
        private String kycRefNo;
        @JsonProperty("customerCategory")
        private String customerCategory;
        @JsonProperty("customerType")
        private String customerType;
        @JsonProperty("accountClass")
        private String accountClass;
        @JsonProperty("signStatus")
        private String signStatus;
        @JsonProperty("sigId")
        private String sigId;
        @JsonProperty("signature")
        private String signature;
        @JsonProperty("imageStatus")
        private String imageStatus;
        @JsonProperty("imageId")
        private String imageId;
        @JsonProperty("photo")
        private String imageUrl;
        @JsonProperty("recordStatus")
        private String recordStatus;
        @JsonProperty("spendToSaveStatus")
        private String spendToSaveStatus;
        @JsonProperty("spendToPercent")
        private String spendToPercent;
        @JsonProperty("isoDob")
        private String isoDob;
        @JsonProperty("gender")
        private String gender;
        @JsonProperty("nationalityCountryIsoCode")
        private String nationalityCountryIsoCode;
        @JsonProperty("countryOfBirthIsoCode")
        private String countryOfBirthIsoCode;
        @JsonProperty("idType")
        private String idType;
        @JsonProperty("city")
        private String city;
        @JsonProperty("countryIsoCode")
        private String countryIsoCode;
        @JsonProperty("idCountryIsoCode")
        private String idCountryIsoCode;
        @JsonProperty("idNumber")
        private String idNumber;
        @JsonProperty("occupation")
        private String occupation;
        @JsonProperty("provinceState")
        private String provinceState;

        @Builder.Default
        @JsonProperty("isBancassuranceCustomer")
        private boolean isBancassuranceCustomer = false;

        public NmbAccountData toMappedAccountData() {
            return NmbAccountData.builder()
                    .accountNumber(accountNumber)
                    .branchCode(branchCode)
                    .branchName(branchName)
                    .currency(currency)
                    .primaryPhone(formatPhoneNumber(primaryPhone))
                    .customerNumber(customerNumber)
                    .accountStatus(accountStatus)
                    .accountType(accountType)
                    .accountDescription(accountDescription)
                    .firstName(firstName)
                    .middleName(middleName)
                    .lastName(lastName)
                    .kycRefNo(kycRefNo)
                    .customerCategory(customerCategory)
                    .customerType(getMappedClientType(customerType))
                    .accountClass(accountClass)
                    .signStatus(signStatus)
                    .sigId(sigId)
                    .signature(signature)
                    .isoDob(isoDob)
                    .dateOfBirth(DateFormatter.parseDateToString(isoDob))
                    .imageUrl(imageUrl)
                    .gender(toMappedGender(gender))
                    .countryOfBirthIsoCode(countryOfBirthIsoCode)
                    .idType(toMappedIdType(idType))
                    .city(city)
                    .countryIsoCode(countryIsoCode)
                    .idCountryIsoCode(idCountryIsoCode)
                    .nationalityCountryIsoCode(nationalityCountryIsoCode)
                    .idNumber(idNumber)
                    .occupation(occupation)
                    .provinceState(provinceState)
                    .isBancassuranceCustomer(isBancassuranceCustomer)
                    .build();
        }

        public IdType toMappedIdType(String idTypeValue){

            if (idTypeValue == null || idTypeValue.isEmpty()) {
                return null;
            }
            if (idTypeValue.toLowerCase().contains("nation")) {
                return IdType.NATIONAL_ID;
            } else if (idTypeValue.toLowerCase().contains("passport")) {
                return IdType.PASSPORT;
            } else if (idTypeValue.toLowerCase().contains("voter")) {
                return IdType.VOTER_ID;
            } else if (idTypeValue.toLowerCase().contains("driving")) {
                return IdType.DRIVERS_LICENSE;
            } else if (idTypeValue.toLowerCase().contains("birth")) {
                return IdType.BIRTH_CERTIFICATE;
            } else if (idTypeValue.toLowerCase().contains("business")) {
                return IdType.BUSINESS_LICENSE;
            } else if (idTypeValue.toLowerCase().contains("zanzibar")) {
                return IdType.ZANZIBAR_ID;
            } else if (idTypeValue.toLowerCase().contains("tin")) {
                return IdType.TIN;
            }

            return IdType.OTHER;
        }

        public ClientType getMappedClientType(String customerType) {
            if (customerType == null || customerType.isEmpty()) {
                return null;
            }
            return customerType.equals(ClientType.INDIVIDUAL.name()) ? ClientType.INDIVIDUAL : ClientType.NON_INDIVIDUAL;
        }

        public Gender toMappedGender(String genderValue ) {

            if (genderValue == null || genderValue.isEmpty()) {
                return null;
            }

            return genderValue.toUpperCase().contains("F") ? Gender.FEMALE : Gender.MALE;
        }

    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class NmbAccountData {
        private String accountNumber;
        private String branchCode;
        private String branchName;
        private String currency;
        private String primaryPhone;
        private String customerNumber;
        private String accountStatus;
        private String accountType;
        private String accountDescription;
        private String firstName;
        private String middleName;
        private String lastName;
        private String kycRefNo;
        private String customerCategory;
        private ClientType customerType;
        private String accountClass;
        private String signStatus;
        private String sigId;
        private String signature;
        private String imageStatus;
        private String imageId;
        private String imageUrl;
        private String recordStatus;
        private String spendToSaveStatus;
        private String spendToPercent;
        private String isoDob;
        private Gender gender;
        private String nationalityCountryIsoCode;
        private String countryOfBirthIsoCode;
        private IdType idType;
        private String city;
        private String dateOfBirth;
        private String countryIsoCode;
        private String idCountryIsoCode;
        private String idNumber;
        private String occupation;
        private String provinceState;
        private NationalityDto nationality;

        @Builder.Default
        @JsonProperty("isBancassuranceCustomer")
        private boolean isBancassuranceCustomer = false;
    }
}
