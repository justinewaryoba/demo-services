package com.nmb.bancassurance.customers.services.implementors;

import com.nmb.bancassurance.customers.dtos.response.AddressResponseDto;
import com.nmb.bancassurance.customers.repository.AddressRepository;
import com.nmb.bancassurance.customers.services.AddressService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class AddressServiceImpl implements AddressService {
    private final AddressRepository addressRepository;

    @Override
    public List<AddressResponseDto> fetchCustomerAddresses(Long customerId) {
        return List.of();
    }
}
