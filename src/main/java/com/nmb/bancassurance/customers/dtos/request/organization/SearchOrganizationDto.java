package com.nmb.bancassurance.customers.dtos.request.organization;

import com.nmb.bancassurance.customers.annotations.ValidEnum;
import com.nmb.bancassurance.customers.constants.AppConstants;
import com.nmb.bancassurance.customers.enumeration.IdType;
import com.nmb.bancassurance.customers.enumeration.SearchType;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class SearchOrganizationDto {
    @NotNull(message = "Search type is required")
    @ValidEnum(enumClass = SearchType.class, message = "Invalid search type")
    private SearchType searchType;

    @NotNull(message = "Id Type is required")
    @ValidEnum(enumClass = IdType.class, message = "Invalid identity type")
    private IdType idType;

    @NotNull(message = "Id number is required")
    @Size(max = 25, message = "ID number can not be more than 25 characters")
    private String idNumber;

    @AssertTrue(message = "Invalid idNumber format for the given idType")
    public boolean hasValidIdNumberForIdType() {
        if (idNumber == null || idNumber.isBlank() || idType == null) {
            return true;
        }

        return switch (idType) {
            case NATIONAL_ID -> idNumber.matches("\\d{20}");
            case TIN -> idNumber.matches(AppConstants.TIN_PATTERN);
            case VOTER_ID -> idNumber.matches("[A-Za-z0-9]{10,15}");
            case PASSPORT -> idNumber.matches("[A-Z]{2,5}\\d{5,10}");
            case DRIVERS_LICENSE -> idNumber.matches("[A-Za-z0-9]{8,12}");
            default -> idNumber.matches("[A-Za-z0-9]{1,25}");
        };
    }

    public String validate() {
        if (searchType != SearchType.OTHERS) {
            return "Only OTHERS search type is supported for organization search.";
        }

        if (idType == null || idNumber == null || idNumber.isBlank()) {
            return "Id Type and Id number are required.";
        }

        return null;
    }
}
