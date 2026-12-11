package com.nmb.bancassurance.customers.components;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nmb.bancassurance.customers.repository.ContactPersonRepository;
import com.nmb.bancassurance.customers.repository.InsurerRepository;
import com.nmb.bancassurance.shared.components.BaseServiceComponent;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Getter
@Component
@RequiredArgsConstructor
public class ContactPersonComponent {
    private final BaseServiceComponent baseServiceComponent;
    private final InsurerRepository insurerRepository;
    private final ContactPersonRepository contactPersonRepository;
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;
}
