package com.nmb.bancassurance.customers.dtos;

import com.nmb.bancassurance.customers.enumeration.IdType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class IdentificationDto {
    private Long id;
    private String idUrl;
    private IdType idType;
    private String idNumber;
}
