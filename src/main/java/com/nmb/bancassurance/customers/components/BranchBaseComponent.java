package com.nmb.bancassurance.customers.components;

import com.nmb.bancassurance.customers.repository.BranchEmailRepository;
import com.nmb.bancassurance.customers.repository.BranchRepository;
import com.nmb.bancassurance.customers.repository.ZoneRepository;
import com.nmb.bancassurance.shared.components.BaseServiceComponent;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Getter
@Component
@RequiredArgsConstructor
public class BranchBaseComponent {
    private final BranchRepository branchRepository;
    private final BaseServiceComponent baseServiceComponent;
    private final BranchEmailRepository branchEmailRepository;
    private final ZoneRepository zoneRepository;
}
