package com.nmb.bancassurance.customers.dtos.request;

import com.nmb.bancassurance.customers.enumeration.IdType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.apache.commons.lang3.StringUtils;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CheckMemberRequestDto {

    @NotBlank(message = "Phone number must be provided")
    private String phoneNumber;

    @NotNull(message = "Id type must be provided")
    private IdType idType;

    @NotBlank(message = "Id number must be provided")
    private String idNumber;

    public String getIdNumber() {
        return StringUtils.trimToNull(this.idNumber);
    }

    public String getSanitizedPhoneNumber() {
        if (phoneNumber == null) return null;
        String digits = phoneNumber.replaceAll("\\D", "");
        return digits.isEmpty() ? null : digits;
    }
}
