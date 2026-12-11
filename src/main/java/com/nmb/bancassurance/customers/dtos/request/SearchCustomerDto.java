package com.nmb.bancassurance.customers.dtos.request;

import com.nmb.bancassurance.customers.annotations.ValidEnum;
import com.nmb.bancassurance.customers.enumeration.FingerType;
import com.nmb.bancassurance.customers.enumeration.IdType;
import com.nmb.bancassurance.customers.enumeration.SearchType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

@Data
@Valid
public class SearchCustomerDto {
    @NotNull(message = "Search type is required")
    @ValidEnum(enumClass = SearchType.class, message = "Invalid search type")
    private SearchType searchType;

    @Pattern(regexp = "^\\+?\\d{10,15}$", message = "Phone number must be between 10 and 15 digits and may start with +")
    private String phoneNumber1;

    @Pattern(regexp = "^\\d{10,20}$", message = "Account number must be between 10 and 20 digits")
    private String accountNumber;

    @Pattern(regexp = "^\\+?\\d{10,15}$", message = "Phone number must be between 10 and 15 digits and may start with +")
    private String phoneNumber2;

    @Pattern(regexp = "^\\d{20}$", message = "NIN must be exactly 20 digits")
    private String nin;

    private String fingerImage;
    private IdType idType;
    private String idCopy;

    @Pattern(regexp = "^\\d{6,20}$", message = "ID number must be between 6 and 20 digits")
    private String idNumber;

    @ValidEnum(enumClass = FingerType.class)
    private FingerType fingerType;

    public String validate() {
        String nidaValidationError = validateNidaSearch();

        if (nidaValidationError != null) {
            return nidaValidationError;
        }

        String nmbValidationError = validateNmbSearch();

        if (nmbValidationError != null) {
            return nmbValidationError;
        }

        if (searchType.equals(SearchType.OTHERS) && (idType == null || idNumber == null)) {
            return "Id Type and Id number are required for OTHERS search types.";
        }

        return null;
    }

    private String validateNidaSearch() {
        if (searchType.equals(SearchType.NIDA) && (nin == null || fingerType == null || fingerImage == null)) {
                return "NIN, finger type, and finger image are required for NIDA search type.";
            }

        return null;
    }

    private String validateNmbSearch(){
        if (searchType.equals(SearchType.NMB) && accountNumber == null) {
            return "At least one phone number and account number is required for NMB search type.";
        }

        return null;
    }

    public NidaVerificationRequest toNidaVerificationRequest() {
        return NidaVerificationRequest.builder()
                .nin(nin)
                .fimg(fingerImage)
                .fcode(fingerType)
                .build();
    }

}
