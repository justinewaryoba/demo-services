package com.nmb.bancassurance.customers.components;

import com.nmb.bancassurance.customers.repository.AccountChangeRequestRepository;
import com.nmb.bancassurance.customers.repository.InsurerAccountRepository;
import com.nmb.bancassurance.customers.repository.InsurerRepository;
import com.nmb.bancassurance.customers.repository.NmbAccountRepository;
import com.nmb.bancassurance.shared.components.BaseServiceComponent;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Getter
@Component
@RequiredArgsConstructor
public class InsurerBaseComponent {
    private final InsurerRepository insurerRepository;
    private final MediaServiceClient mediaServiceClient;
    private final NmbAccountRepository nmbAccountRepository;
    private final BaseServiceComponent baseServiceComponent;
    private final InsurerAccountRepository insurerAccountRepository;
    private final AccountChangeRequestRepository accountChangeRequestRepository;
}
