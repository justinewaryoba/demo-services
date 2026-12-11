package com.nmb.bancassurance.customers.services.implementors;

import com.nmb.bancassurance.customers.components.BranchBaseComponent;
import com.nmb.bancassurance.customers.dtos.BranchDto;
import com.nmb.bancassurance.customers.dtos.request.BranchRequest;
import com.nmb.bancassurance.customers.exceptions.ResourceNotFoundException;
import com.nmb.bancassurance.customers.models.Branch;
import com.nmb.bancassurance.customers.models.Zone;
import com.nmb.bancassurance.customers.repository.BranchEmailRepository;
import com.nmb.bancassurance.customers.repository.BranchRepository;
import com.nmb.bancassurance.customers.repository.ZoneRepository;
import com.nmb.bancassurance.shared.components.BaseServiceComponent;
import com.nmb.bancassurance.shared.dtos.APIResponder;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class BranchServiceImplZoneTest {

    private BranchServiceImpl branchService;
    private BranchRepository branchRepository;
    private ZoneRepository zoneRepository;

    @BeforeEach
    void setUp() {
        branchRepository = mock(BranchRepository.class);
        BranchEmailRepository branchEmailRepository = mock(BranchEmailRepository.class);
        zoneRepository = mock(ZoneRepository.class);
        BaseServiceComponent baseServiceComponent = mock(BaseServiceComponent.class);

        BranchBaseComponent component = mock(BranchBaseComponent.class);
        when(component.getBranchRepository()).thenReturn(branchRepository);
        when(component.getBranchEmailRepository()).thenReturn(branchEmailRepository);
        when(component.getZoneRepository()).thenReturn(zoneRepository);
        when(component.getBaseServiceComponent()).thenReturn(baseServiceComponent);
        branchService = new BranchServiceImpl(component);

        when(branchRepository.existsByCode(any())).thenReturn(false);
        when(branchRepository.save(any(Branch.class))).thenAnswer(invocation -> invocation.getArgument(0));
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(new MockHttpServletRequest()));
    }

    @AfterEach
    void tearDown() {
        RequestContextHolder.resetRequestAttributes();
    }

    private BranchRequest branchRequest(String zoneCode) {
        return BranchRequest.builder()
                .name("Sample Branch")
                .code("999")
                .region("Dar es Salaam")
                .district("Ilala")
                .zoneCode(zoneCode)
                .build();
    }

    @Test
    void createBranch_linksTheZone_whenZoneCodeResolves() {
        Zone zone = Zone.builder().code("200").name("Dar Es Salaam Zone").build();
        when(zoneRepository.findByCode("200")).thenReturn(zone);

        APIResponder<BranchDto> response = branchService.createBranch(branchRequest("200"));

        ArgumentCaptor<Branch> saved = ArgumentCaptor.forClass(Branch.class);
        verify(branchRepository).save(saved.capture());
        assertSame(zone, saved.getValue().getZone());
        assertEquals(HttpStatus.CREATED, response.getStatusCode());
    }

    @Test
    void createBranch_leavesZoneNull_whenZoneCodeIsMissing() {
        APIResponder<BranchDto> response = branchService.createBranch(branchRequest(null));

        ArgumentCaptor<Branch> saved = ArgumentCaptor.forClass(Branch.class);
        verify(branchRepository).save(saved.capture());
        assertNull(saved.getValue().getZone());
        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        verifyNoInteractions(zoneRepository);
    }

    @Test
    void createBranch_throwsNotFound_whenZoneCodeIsUnknown() {
        when(zoneRepository.findByCode("999")).thenReturn(null);
        BranchRequest request = branchRequest("999");

        assertThrows(ResourceNotFoundException.class, () -> branchService.createBranch(request));

        verify(branchRepository, never()).save(any(Branch.class));
    }
}
