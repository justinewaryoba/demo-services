package com.nmb.bancassurance.customers.dtos.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AuthCodeDetailsReq {
    @NotBlank(message = "Auth code must not be blank")
    @Size(min = 5, message = "Auth code must be at least 5 characters long")
    private String authCode;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class AuthCodeDetailsRes {
        private String email;
        private String lastName;
        private String firstName;
        private String phoneNumber;
        private String accountNumber;
    }
}
