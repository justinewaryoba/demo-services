package com.nmb.bancassurance.customers.services;

import com.nmb.bancassurance.customers.events.dtos.CustomerNHIFUpdateEvent;
import com.nmb.bancassurance.customers.events.dtos.RelativeRequestDto;

import java.util.List;

public interface RelativeService {
    void processNhifRelations();
    void createRelativeFromEvent(List<RelativeRequestDto> relativeRequestDto);
    void createDependentFromEvent(CustomerNHIFUpdateEvent relativeRequestDto);
}
