package com.nmb.bancassurance.customers.components;

import com.nmb.bancassurance.customers.repository.AccountRepository;
import com.nmb.bancassurance.customers.repository.CustomerDeceasedStatusRequestRepository;
import com.nmb.bancassurance.customers.repository.CustomerDeceasedStatusRevisionRepository;
import com.nmb.bancassurance.customers.repository.CustomerRepository;
import com.nmb.bancassurance.shared.components.BaseServiceComponent;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

@Getter
@Component
@RequiredArgsConstructor
public class CustomerDeceasedStatusBaseComponent {
    private final CustomerRepository customerRepository;
    private final AccountRepository accountRepository;
    private final CustomerDeceasedStatusRequestRepository deceasedStatusRequestRepository;
    private final CustomerDeceasedStatusRevisionRepository deceasedStatusRevisionRepository;
    private final MediaServiceClient mediaServiceClient;
    private final ApplicationEventPublisher eventPublisher;
    private final BaseServiceComponent baseServiceComponent;
}
