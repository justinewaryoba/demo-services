package com.nmb.bancassurance.customers.services;

import com.nmb.bancassurance.customers.dtos.NationalityDto;
import com.nmb.bancassurance.shared.dtos.APIResponder;
import jakarta.servlet.http.HttpServletRequest;

public interface NationalityService {
    APIResponder.Paginated<NationalityDto> fetchAll(HttpServletRequest servletRequest);
}
