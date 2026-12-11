package com.nmb.bancassurance.customers.services;

import com.nmb.bancassurance.customers.dtos.response.AddressResponseDto;

import java.util.List;

public interface AddressService {
    List<AddressResponseDto> fetchCustomerAddresses(Long customerId);
}
