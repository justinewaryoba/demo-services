package com.nmb.bancassurance.customers.dtos.response;

import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.SuperBuilder;
import com.nmb.bancassurance.customers.dtos.InsurerDto;
import com.nmb.bancassurance.customers.dtos.PartnerAccountDto;

import java.util.List;

@Data
@SuperBuilder
@EqualsAndHashCode(callSuper = true)
public class InsurerDetailsResponseDto extends InsurerDto {
    private String lastActivity;
    private List<PartnerAccountDto> accounts;
}
