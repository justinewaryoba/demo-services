package com.nmb.bancassurance.customers.dtos.request;

import com.nmb.bancassurance.customers.annotations.ValidEmail;
import com.nmb.bancassurance.customers.models.Branch;
import com.nmb.bancassurance.customers.models.BranchEmail;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Collections;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BranchRequest {
    @NotBlank(message = "Branch name is required")
    @Size(min = 3, max = 100, message = "Branch name must be between 3 and 100 characters")
    private String name;

    @NotBlank(message = "Branch code is required")
    @Size(min = 2, max = 4, message = "Branch code must be between 2 and 4 characters")
    private String code;

    @NotBlank(message = "Region is required")
    @Size(min = 3, max = 50, message = "Region must be between 3 and 50 characters")
    private String region;

    @NotBlank(message = "District is required")
    @Size(min = 3, max = 50, message = "District must be between 3 and 50 characters")
    private String district;

    @Min(value = -90, message = "Latitude must be between -90 and 90")
    private Double latitude;

    @Min(value = -180, message = "Longitude must be between -180 and 180")
    private Double longitude;

    @Size(max = 10, message = "Manager emails list cannot contain more than 10 emails")
    private List<@ValidEmail String> managerialEmails;

    @Size(min = 2, message = "Tira Sales Point Code must be at least 2 characters")
    private String tiraSalesPointCode;

    @Size(min = 2, max = 4, message = "Zone code must be between 2 and 4 characters")
    private String zoneCode;

    public Branch toBranch() {
        return Branch.builder()
                .name(name)
                .code(code)
                .region(region)
                .district(district)
                .latitude(latitude)
                .longitude(longitude)
                .tiraSalesPointCode(tiraSalesPointCode)
                .build();
    }

    public List<BranchEmail> toBranchEmails(Branch branch) {
        if (managerialEmails == null) return Collections.emptyList();

        return managerialEmails.stream()
                .filter(email -> email != null && !email.isBlank())
                .map(email -> BranchEmail.of(email, branch))
                .toList();
    }
}