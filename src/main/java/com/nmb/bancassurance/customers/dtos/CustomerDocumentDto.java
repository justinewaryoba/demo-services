package com.nmb.bancassurance.customers.dtos;

import com.nmb.bancassurance.customers.enumeration.CustomerDocumentType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CustomerDocumentDto {
    private Long id;
    private Long fileId;
    private Long customerId;
    private CustomerDocumentType customerDocumentType;
}
